"""Safe, bounded route metadata shared by the API and persistent catalogue worker."""
import json
import time
from collections import Counter

ROUTE_HEADER = "X-Scheme-Agent-Route"
COOLDOWN_HEADER = "X-Scheme-Agent-Cooldowns"
FAMILY_HEADER = "X-Scheme-Agent-Extract-Families"
EXTRACT_ROUTES_HEADER = "X-Scheme-Agent-Extract-Routes"
ROUTES = ("gemini_hydrogen", "gemini_flash_lite", "groq_gpt_oss",
          "cloudflare_gpt_oss", "openrouter_free", "gemini_helium")
FAMILIES = {"gemini", "gpt_oss", "qwen", "other"}
SCRIPTS = {"english", "devanagari", "gujarati", "bengali", "tamil", "telugu", "kannada",
           "malayalam", "odia", "gurmukhi", "mixed", "unknown"}
KINDS = {"ok", "rate_limited", "transient", "configuration",
         "request_rejected", "invalid_response", "transport_unknown",
         "json_validate_failed", "context_length_exceeded"}
# Worker is a single sequential process. State is restored from committed candidates.
active_cooldowns = {}


def compact(value):
    return json.dumps(value, ensure_ascii=True, separators=(",", ":"))


def read_header(value):
    if not isinstance(value, str) or len(value) > 6000:
        return {}
    try:
        return json.loads(value)
    except (ValueError, TypeError):
        return {}


def clean_cooldowns(value, now=None):
    now = int(time.time() if now is None else now)
    if not isinstance(value, dict):
        return {}
    return {key: until for key, until in value.items()
            if key in ROUTES and type(until) is int and now < until <= now + 366 * 86400}


def merge_cooldowns(*maps, now=None):
    combined = {}
    for values in maps:
        for key, until in clean_cooldowns(values, now).items():
            combined[key] = max(combined.get(key, 0), until)
    return combined


def restore_cooldowns(rows):
    active_cooldowns.clear()
    for row in rows:
        diagnostics = (row.get("analysis") or {}).get("diagnostics") or {}
        active_cooldowns.update(merge_cooldowns(
            active_cooldowns, diagnostics.get("route_cooldowns")))


def request_headers(stage, diagnostics):
    headers = {COOLDOWN_HEADER: compact(clean_cooldowns(active_cooldowns))}
    if stage == "verify" and diagnostics:
        families = sorted({event["family"] for event in diagnostics.get("route_events", [])
                           if event.get("stage") == "extract" and event.get("kind") == "ok"
                           and event.get("family") in FAMILIES})
        headers[FAMILY_HEADER] = compact(families)
        prior = sorted({event["route"] for event in diagnostics.get("route_events", [])
                        if event.get("stage") == "extract" and event.get("kind") == "ok"
                        and event.get("route") in ROUTES})
        headers[EXTRACT_ROUTES_HEADER] = compact(prior)
    return headers


def observe_route(headers, stage, diagnostics):
    raw = (headers or {}).get(ROUTE_HEADER)
    if not raw:
        return
    value = read_header(raw)
    if not isinstance(value, dict):
        return
    active_cooldowns.update(merge_cooldowns(active_cooldowns, value.get("cooldowns")))
    if diagnostics is None:
        return
    diagnostics["route_cooldowns"] = clean_cooldowns(active_cooldowns)
    events = value.get("attempts")
    if not isinstance(events, list):
        return
    for event in events[:len(ROUTES)]:
        if not isinstance(event, dict):
            continue
        route, family, kind, ms = (event.get(k) for k in ("route", "family", "kind", "elapsed_ms"))
        if route in ROUTES and family in FAMILIES and kind in KINDS and type(ms) is int and 0 <= ms <= 120000:
            record = {"stage": stage, "route": route, "family": family, "kind": kind, "elapsed_ms": ms}
            if value.get("script") in SCRIPTS:
                record["script"] = value["script"]
            diagnostics.setdefault("route_events", []).append(record)


def model_key(route):
    # Groq and Cloudflare host the same GPT-OSS-120B model; a provider change
    # alone is not an independently trained reviewer. Dynamic OpenRouter
    # identity cannot be established from the route ID alone.
    return "gpt_oss_120b" if route in {"groq_gpt_oss", "cloudflare_gpt_oss"} else route


def review_relationship(event, prior):
    if not prior:
        return "no_recorded_model_extraction"
    if any(model_key(e["route"]) == model_key(event["route"]) for e in prior):
        return "same_model_route_or_known_alias"
    family = event.get("family")
    families = {e.get("family") for e in prior}
    if family not in FAMILIES - {"other"} or not families <= FAMILIES - {"other"}:
        return "model_family_unknown"
    if family in families:
        return "same_family_different_route"
    return "different_known_family"


def route_summary(records):
    results = {}
    for row in records:
        analysis = row.get("analysis") or {}
        events = (analysis.get("diagnostics") or {}).get("route_events") or []
        prior = []
        for event in events:
            route = event.get("route")
            if route not in ROUTES:
                continue
            counts = results.setdefault(route, Counter())
            counts["calls"] += 1
            counts[event["kind"]] += 1
            counts["elapsed_ms"] += event["elapsed_ms"]
            if event.get("script") in SCRIPTS:
                counts["script:" + event["script"] + ":" + event["kind"]] += 1
            if event["kind"] == "ok":
                counts[event["stage"] + "_ok"] += 1
                if event["stage"] == "extract":
                    prior.append(event)
                elif event["stage"] == "verify":
                    counts["review:" + review_relationship(event, prior)] += 1
        # Count a publication once, by the final successful verification route.
        verifications = [event for event in events if event.get("stage") == "verify"
                         and event.get("kind") == "ok" and event.get("route") in ROUTES]
        if verifications and analysis.get("result") == "approved":
            results[verifications[-1]["route"]]["published"] += 1
    return {route: dict(counts) for route, counts in results.items()}
