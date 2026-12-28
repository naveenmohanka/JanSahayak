"""Daily persistent catalogue supervisor, with bounded batches and safe publication."""
import argparse
import hashlib
import json
import os
import time
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone, timedelta
from pathlib import Path
from zoneinfo import ZoneInfo

from scripts.autonomous_agent import analyze, verify_access, AgentUnavailable
from scripts.candidate_research import candidate_urls, evidence_priority, diversify, is_placeholder
from scripts.agent_retry_policy import RETRYABLE
from scripts.normalize_catalogue import persist_records, stable_content_hash, source_reference

ENGINE = "autonomous-v1"
MAX_BATCH = 100
MAX_DAILY = 500
INDIA_TZ = ZoneInfo("Asia/Kolkata")
WORKERS = 1
MAX_CONSECUTIVE_FAILURES = 3
MAX_TOTAL_PROVIDER_FAILURES = 6
MAX_BATCH_RETRIES = 20


def as_record(value):
    return json.loads(value) if isinstance(value, str) else value


def attempt_time(previous):
    try:
        attempted = datetime.fromisoformat(previous.get("last_attempt", ""))
        return attempted if attempted.tzinfo else attempted.replace(tzinfo=timezone.utc)
    except (TypeError, ValueError):
        return None


def daily_budget(rows, now):
    """Use persisted attempts across scheduled, push and manual batches.

    A quota stop without a retry hint pauses research for the rest of the
    Indian calendar day. Explicit provider wait hints also survive midnight.
    """
    day = now.astimezone(INDIA_TZ).date()
    attempted_today = 0
    provider_pause = False
    for row in rows:
        previous = row.get("analysis") or {}
        if previous.get("engine") != ENGINE:
            continue
        attempted = attempt_time(previous)
        if attempted is None or attempted > now:
            continue
        same_day = attempted.astimezone(INDIA_TZ).date() == day
        attempted_today += int(same_day)
        failure = (previous.get("diagnostics") or {}).get("provider_failure") or {}
        if previous.get("result") != "provider_unavailable" or not failure.get("stop_batch"):
            continue
        retry_after = failure.get("retry_after_seconds")
        if isinstance(retry_after, int) and retry_after > 0:
            provider_pause |= (now - attempted).total_seconds() < retry_after
        elif failure.get("kind") == "rate_limited":
            provider_pause |= same_day
    return attempted_today, provider_pause


def select_queue(db, limit, diagnostics=None):
    if not 1 <= limit <= MAX_BATCH:
        raise ValueError("Invalid batch size")
    rows = db.execute("""
        SELECT record FROM jansahayak.normalized_schemes
        WHERE canonical_id LIKE %s
          AND classification IN ('DISCOVERY_CANDIDATE', 'NEEDS_REVIEW', 'VERIFIED_SCHEME')
          AND (classification <> 'VERIFIED_SCHEME' OR record->'analysis'->>'engine' = %s)
        ORDER BY coalesce(record->'analysis'->>'last_attempt', ''), canonical_id
    """, ("DISC-%", ENGINE)).fetchall()
    now = datetime.now(timezone.utc)
    rows = [as_record(value) for (value,) in rows]
    attempted_today, provider_pause = daily_budget(rows, now)
    remaining = max(0, MAX_DAILY - attempted_today)
    stats = Counter({"daily_cap": MAX_DAILY, "attempted_today": attempted_today,
                     "daily_remaining": remaining, "requested_limit": limit})
    limit = min(limit, remaining)
    stats["effective_limit"] = 0 if provider_pause else limit
    if provider_pause or not limit:
        stats["budget_stop_reason"] = "provider_cooldown" if provider_pause else "daily_cap"
        if diagnostics is not None:
            diagnostics.update(stats)
        return []
    refresh, backlog = [], []
    for row in rows:
        stats["records_examined"] += 1
        previous = row.get("analysis") or {}
        attempted = attempt_time(previous)
        elapsed = (now - attempted).total_seconds() if attempted else float("inf")
        verified = row["classification"] == "VERIFIED_SCHEME"
        cooldown = (14 if verified else 7) * 86400
        failure = (previous.get("diagnostics") or {}).get("provider_failure") or {}
        if previous.get("result") == "provider_unavailable" and failure.get("kind") in RETRYABLE:
            retry_after = failure.get("retry_after_seconds")
            cooldown = max(86400, retry_after if isinstance(retry_after, int) else 0)
        if elapsed < cooldown:
            stats["cooldown"] += 1
            continue
        if not verified and is_placeholder(row):
            stats["placeholder_title"] += 1
            continue
        if not candidate_urls(row):
            stats["no_permitted_source"] += 1
            continue
        (refresh if verified else backlog).append(row)

    def age(row):
        previous = row.get("analysis") or {}
        return previous.get("last_attempt") or "", row["canonical_id"]

    def quality(row):
        fields, detail = evidence_priority(row)
        return -fields, -detail, *age(row)

    # Keep verified refreshes and older candidates progressing. Spend remaining
    # capacity on candidates with more useful evidence signals and varied publishers.
    refresh.sort(key=age)
    reserved = min(len(refresh), max(1, limit // 4))
    capacity = limit - reserved
    oldest = sorted(backlog, key=age)[:capacity // 4]
    old_ids = {row["canonical_id"] for row in oldest}
    ranked = sorted((row for row in backlog if row["canonical_id"] not in old_ids), key=quality)
    # Reserve a share of real source-ready research slots for the HF backlog.
    # Existing cooldown, source approval, oldest and refresh quotas still apply.
    hf_capacity = min(capacity - len(oldest), max(1, limit // 3))
    hf_priority = diversify([row for row in ranked if row.get("hf_import")], hf_capacity)
    hf_ids = {r["canonical_id"] for r in hf_priority}
    priority = diversify([r for r in ranked if r["canonical_id"] not in hf_ids],
                         capacity - len(oldest) - len(hf_priority))
    chosen = refresh[:reserved] + hf_priority + priority + oldest
    chosen += refresh[reserved:reserved + limit - len(chosen)]
    stats.update({"refresh_due": len(refresh), "backlog_due": len(backlog),
                  "selected_refresh": sum(row["classification"] == "VERIFIED_SCHEME" for row in chosen),
                  "selected_priority": len(priority), "selected_oldest": len(oldest),
                  "selected_hf_priority": len(hf_priority),
                  "hf_source_ready": sum(bool(row.get("hf_import")) for row in backlog)})
    if diagnostics is not None:
        diagnostics.update(stats)
    return chosen


def compatible_scope(left, right):
    a = set(left.get("applicable_states") or [])
    b = set(right.get("applicable_states") or [])
    a, b = {v.casefold() for v in a}, {v.casefold() for v in b}
    return not a or not b or "all" in a or "all" in b or bool(a & b)


def is_duplicate(row, existing):
    from scripts.candidate_research import text_key

    def keys(value):
        return {text_key(name) for name in [value["canonical_name"], *value.get("alternate_names", [])] if name}

    from scripts.mp_scheme_evidence import approved_detail_id
    titles = keys(row)
    mp_id = approved_detail_id(row.get("official_information_url"))
    return next((other["canonical_id"] for other in existing
                 if other["canonical_id"] != row["canonical_id"]
                 and (bool(keys(other) & titles) or
                      (mp_id and mp_id == approved_detail_id(other.get("official_information_url"))))
                 and compatible_scope(row, other)), None)


def process(candidate, today, retry_allowance=None):
    diagnostics = {"_retry_allowance": retry_allowance}
    try:
        facts, reason, document = analyze(candidate, today, diagnostics=diagnostics)
        return candidate, facts, reason, document, diagnostics
    except AgentUnavailable as error:
        diagnostics["provider_failure"] = error.diagnostic()
        reason = "agent_request_rejected" if error.kind == "request_rejected" else "provider_unavailable"
        return candidate, None, reason, None, diagnostics
    except Exception as error:
        # Record a safe type only; arbitrary exception strings can contain secrets.
        diagnostics["worker_failure"] = {"kind": "worker_error", "exception": type(error).__name__}
        return candidate, None, "source_or_provider_unavailable", None, diagnostics
    finally:
        diagnostics.pop("_retry_allowance", None)


def apply_result(candidate, facts, reason, document, reviewed, today, now, diagnostics=None):
    record = dict(candidate)
    record["analysis"] = {"engine": ENGINE, "last_attempt": now, "result": reason}
    if diagnostics:
        record["analysis"]["diagnostics"] = diagnostics
    if facts:
        updated = {**record, **facts}
        duplicate = is_duplicate(updated, reviewed)
        if duplicate:
            record["analysis"].update(result="possible_duplicate", related_id=duplicate)
            if candidate["classification"] != "VERIFIED_SCHEME":
                record["classification"] = "NEEDS_REVIEW"
        else:
            record.update(facts)
            record["classification"] = "VERIFIED_SCHEME"
            record["verification_method"] = "AI_SOURCE_CHECKED"
            record["last_verified_at"] = today.isoformat()
            record["eligibility_conditions"] = []
            record["eligibility_rule_groups"] = []
            record["analysis"]["evidence_sha256"] = hashlib.sha256(document["text"].encode()).hexdigest()
            record["analysis"]["last_success"] = now
            evidence = {"identity": facts["identity_evidence"], "geography": facts["geographic_evidence"],
                        "benefits": facts["benefits"], "eligibility": facts["eligibility_evidence"],
                        "documents": facts["required_documents"], "application_steps": facts["application_steps"],
                        "application_window": facts["application_window"], "validation": ENGINE}
            ref = source_reference(document["url"], "Official scheme source", "scheme_detail", evidence,
                                   last_seen=today.isoformat())
            if ref:
                existing = [item for item in record.get("source_references", []) if item["url"] != ref["url"]]
                record["source_references"] = existing + [ref]
            if document.get("pdf_page") and ref:
                ref["evidence"]["pdf_page"] = document["pdf_page"]
            # Store evidence URLs for each merged field; the main official link stays
            # the original source, and supplementary links remain separately visible.
            for item in document.get("verified_sources", []):
                url = item["url"]
                if url == document["url"]:
                    if item.get("pdf_page") and ref:
                        ref["evidence"]["pdf_page"] = item["pdf_page"]
                    continue
                fields = {field: facts.get(field) for field, source in
                          facts.get("field_source_urls", {}).items() if source == url}
                supplement = source_reference(url, "Official supplemental scheme source", "scheme_detail",
                    {"validation": ENGINE, "fields": fields, "pdf_page": item.get("pdf_page")},
                    last_seen=today.isoformat())
                if supplement:
                    record["source_references"] = [x for x in record["source_references"] if x["url"] != url] + [supplement]
            if facts.get("field_source_urls") and ref:
                ref["evidence"]["field_source_urls"] = facts["field_source_urls"]
            reviewed.append(record)
    elif (candidate["classification"] != "VERIFIED_SCHEME"
          and reason not in ("source_or_provider_unavailable", "provider_unavailable", "agent_request_rejected")):
        record["classification"] = "NEEDS_REVIEW"
    # Preserve the last successful verification on a failed refresh.
    if not record["analysis"].get("last_success"):
        previous = candidate.get("analysis") or {}
        if previous.get("last_success"):
            record["analysis"]["last_success"] = previous["last_success"]
        if candidate["classification"] == "VERIFIED_SCHEME" and previous.get("evidence_sha256"):
            record["analysis"]["evidence_sha256"] = previous["evidence_sha256"]
    record["content_hash"] = stable_content_hash(record)
    return record


def run(db, limit, time_budget):
    queue_stats = {}
    queue = select_queue(db, limit, queue_stats)
    reviewed = [as_record(row[0]) for row in db.execute(
        "SELECT record FROM jansahayak.normalized_schemes WHERE classification='VERIFIED_SCHEME'"
    ).fetchall()]
    db.commit()
    start = time.monotonic()
    today = datetime.now(INDIA_TZ).date()
    counts = Counter()
    transitions = Counter()
    records = []
    consecutive = 0
    retries = 0
    recovered = 0
    failure_kinds = Counter()
    stop_reason = queue_stats.get("budget_stop_reason")
    retry_budget = min(MAX_BATCH_RETRIES, max(3, limit // 5))
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        for index in range(0, len(queue), WORKERS):
            if stop_reason is not None:
                break
            if time.monotonic() - start >= time_budget:
                stop_reason = "time_budget"
                break
            for candidate, facts, reason, doc, diagnostics in pool.map(lambda row: process(row, today, retry_budget - retries),
                                                            queue[index:index + WORKERS]):
                now = datetime.now(timezone.utc).isoformat()
                record = apply_result(candidate, facts, reason, doc, reviewed, today, now, diagnostics)
                records.append(record)
                counts[record["analysis"]["result"]] += 1
                retries += sum(event.get("retry_scheduled") is True
                               for event in diagnostics.get("provider_events", []))
                recovered += diagnostics.get("recovered_provider_calls", 0)
                failure = diagnostics.get("provider_failure", {})
                if failure:
                    failure_kinds[failure["kind"]] += 1
                if reason == "provider_unavailable":
                    consecutive += 1
                    if failure.get("stop_batch"):
                        stop_reason = "provider_" + failure["kind"]
                    elif consecutive >= MAX_CONSECUTIVE_FAILURES:
                        stop_reason = "consecutive_provider_failures"
                    elif counts["provider_unavailable"] >= MAX_TOTAL_PROVIDER_FAILURES:
                        stop_reason = "total_provider_failures"
                elif reason not in ("agent_request_rejected", "source_or_provider_unavailable",
                                    "source_policy_blocked", "no_official_source"):
                    consecutive = 0
                if stop_reason is None and retries >= retry_budget:
                    stop_reason = "retry_budget"

                if record["analysis"]["result"] == "approved":
                    kind = ("verified_refreshes" if candidate["classification"] == "VERIFIED_SCHEME"
                            else "newly_verified")
                    transitions[kind] += 1
            # Checkpoint each batch: interruption cannot lose earlier analyses.
            batch = records[-min(WORKERS, len(queue) - index):]
            persist_records(batch, [], {"input_sightings": len(batch),
                            "possible_duplicate_groups": 0, "source_failures_by_type": {}}, db)
            db.commit()
    return {"engine": ENGINE, "queued": len(queue), "processed": len(records),
            "queue_stats": queue_stats,
            "outcomes": dict(counts), "published": counts["approved"],
            "newly_verified": transitions["newly_verified"],
            "verified_refreshes": transitions["verified_refreshes"],
            "provider_failure_kinds": dict(failure_kinds), "provider_retries": retries,
            "provider_calls_recovered": recovered, "retry_budget": retry_budget,
            "stop_reason": stop_reason or "queue_complete",
            "deferred": len(queue) - len(records),
            "decisions": [{"id": row["canonical_id"], "result": row["analysis"]["result"],
                           **({"diagnostics": row["analysis"]["diagnostics"]}
                              if row["analysis"].get("diagnostics") else {})}
                          for row in records]}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--limit", type=int, default=100)
    parser.add_argument("--time-budget", type=int, default=1100)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    if not 1 <= args.limit <= MAX_BATCH or not 60 <= args.time_budget <= 1500:
        raise SystemExit("Invalid configured budget")
    if not os.environ.get("ACTIONS_ID_TOKEN_REQUEST_URL"):
        raise SystemExit("GitHub OIDC unavailable; refusing unauthenticated AI usage")
    try:
        verify_access()
    except AgentUnavailable as error:
        report = {"engine": ENGINE, "queued": 0, "processed": 0, "published": 0,
                  "stop_reason": "readiness_failed", "readiness_failure": error.diagnostic()}
        args.out.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print(json.dumps(report))
        raise SystemExit("Catalogue agent readiness failed") from None
    from catalogue_tls import connect
    with connect(os.environ["CATALOGUE_INGEST_URL"], timeout=10) as db:
        if db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
            raise SystemExit("Unexpected database role")
        report = run(db, args.limit, args.time_budget)
    args.out.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report))


if __name__ == "__main__":
    main()
