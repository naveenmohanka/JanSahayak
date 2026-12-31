"""Bounded five-route failover for authenticated, public-source catalogue calls."""
import time
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from zoneinfo import ZoneInfo

from scripts.ai_route_state import FAMILIES, ROUTES, clean_cooldowns, merge_cooldowns, model_key

# Conservative rolling windows for the two confirmed Gemini free-model quotas.
# Actual provider quotas remain authoritative (including shared/project limits).
RPM_CAPS = {"gemini_hydrogen": 5, "gemini_flash_lite": 15, "gemini_helium": 5}
RPM_WINDOW = 62

@dataclass
class RouteFailure(Exception):
    kind: str
    status: int | None = None
    retry_after: int | None = None
    model_specific: bool = False
    technical_code: str | None = None


class RouterFailure(Exception):
    def __init__(self, failure, metadata):
        self.failure = failure
        self.metadata = metadata


def next_midnight(now, zone):
    local = datetime.fromtimestamp(now, zone)
    day = local.date() + timedelta(days=1)
    return int(datetime.combine(day, datetime.min.time(), zone).timestamp())


def pause_until(failure, provider, now):
    if failure.retry_after is not None:
        return now + max(60, failure.retry_after)
    if failure.kind == "rate_limited":
        # Gemini RPD resets at midnight Pacific; Cloudflare neurons at UTC midnight.
        # Unknown quota dimension/provider: conservatively allow a full 24h.
        if provider == "gemini":
            return next_midnight(now, ZoneInfo("America/Los_Angeles"))
        if provider == "cloudflare":
            return next_midnight(now, timezone.utc)
        return now + 86400
    return now + (43200 if failure.kind == "configuration" else 90)


class ModelRouter:
    def __init__(self):
        self.cooldowns = {}
        self.call_times = {}

    def reserve_rate_slot(self, route, now):
        cap = RPM_CAPS.get(route.id)
        if cap is None:
            return True
        recent = [stamp for stamp in self.call_times.get(route.id, [])
                  if now - stamp < RPM_WINDOW]
        self.call_times[route.id] = recent
        if len(recent) >= cap:
            self.cooldowns[route.id] = max(self.cooldowns.get(route.id, 0),
                                            recent[0] + RPM_WINDOW)
            return False
        recent.append(now)
        return True

    def run(self, routes, invoke, *, stage, incoming=None, extracted_families=(),
            extracted_routes=(), clock=time.time, monotonic=time.monotonic):
        start = monotonic()
        self.cooldowns = merge_cooldowns(self.cooldowns, incoming, now=int(clock()))
        attempts = []
        def meta():
            return {"attempts": attempts, "cooldowns": clean_cooldowns(self.cooldowns, int(clock()))}

        if not routes:
            raise RouterFailure(RouteFailure("configuration"), meta())
        if stage == "verify":
            # Prefer a different known model family when available. The order
            # stays stable within each group. Do not pretend an unknown model is
            # an independent family, and retain the original reviewer prompt.
            prior = set(extracted_families) & FAMILIES
            prior_models = {model_key(r) for r in extracted_routes if r in ROUTES}
            routes = sorted(routes, key=lambda r: (
                r.family in prior or r.family == "other", model_key(r.id) in prior_models))
        last = None
        gemini_recovery = False
        for route in routes:
            if gemini_recovery and route.provider != "gemini":
                continue
            now = int(clock())
            if self.cooldowns.get(route.id, 0) > now:
                continue
            remaining = 68 - (monotonic() - start)
            if remaining < 10:
                break
            if not self.reserve_rate_slot(route, now):
                continue
            call_start = monotonic()
            try:
                result = invoke(route, min(55, remaining - 2))
            except RouteFailure as failure:
                last = failure
                attempts.append({"route": route.id, "family": route.family,
                                 "kind": failure.kind,
                                 "elapsed_ms": min(120000, round((monotonic()-call_start)*1000))})
                # One eligible Gemini extraction after a known Groq format/size
                # failure. Never replay a verdict or an unclassified 400.
                if (stage == "extract" and route.provider == "groq"
                        and failure.kind == "request_rejected" and failure.status == 400
                        and failure.technical_code in ("json_validate_failed", "context_length_exceeded")):
                    attempts[-1]["kind"] = failure.technical_code
                    gemini_recovery = True
                    continue
                # Never replay an ambiguous transport failure, invalid model result
                # or candidate-specific rejection. Fail closed rather than model-shop.
                if failure.kind not in {"rate_limited", "transient", "configuration"}:
                    raise RouterFailure(failure, meta()) from None
                until = pause_until(failure, route.provider, int(clock()))
                # A Gemini project-level or unknown 429 may affect both models.
                affected = [route]
                if failure.kind == "rate_limited" and not failure.model_specific:
                    affected = [r for r in routes if r.provider == route.provider]
                for affected_route in affected:
                    self.cooldowns[affected_route.id] = max(
                        self.cooldowns.get(affected_route.id, 0), until)
                if gemini_recovery:
                    raise RouterFailure(failure, meta()) from None
                continue
            attempts.append({"route": route.id, "family": route.family, "kind": "ok",
                             "elapsed_ms": min(120000, round((monotonic()-call_start)*1000))})
            # Model's claims/verdict are returned as-is; no fallbacks on approved:false.
            return result, meta()

        now = int(clock())
        waits = [self.cooldowns[r.id]-now for r in routes if self.cooldowns.get(r.id, 0) > now]
        if len(waits) == len(routes):
            if attempts and all(event["kind"] == "configuration" for event in attempts):
                raise RouterFailure(RouteFailure("configuration", last.status), meta())
            kind = ("rate_limited" if not attempts or any(event["kind"] == "rate_limited"
                    for event in attempts) else "transient")
            raise RouterFailure(RouteFailure(kind, 429 if kind == "rate_limited" else 503,
                                             max(1, min(waits))), meta())
        raise RouterFailure(last or RouteFailure("transient", 503), meta())
