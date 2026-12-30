"""Persistent daily budget and evidence-aware candidate scheduling."""
import json
import os
from collections import Counter
from datetime import datetime, timezone
from zoneinfo import ZoneInfo

from scripts.candidate_research import (candidate_urls, evidence_priority, diversify,
    is_placeholder, new_evidence_urls, core_evidence_count)
from scripts.agent_retry_policy import RETRYABLE
from scripts.ai_route_state import restore_cooldowns
from scripts.evidence_repair import eligible_for_revision_retry

ENGINE = "autonomous-v1"
MAX_BATCH = 100
MAX_DAILY = 500
PRIMARY_HOURS_IST = (4, 8, 13, 18, 23)
INDIA_TZ = ZoneInfo("Asia/Kolkata")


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
    # An explicit provider cutover invalidates old provider-wide pauses only.
    # Daily candidate attempts still count across the cutover.
    cutover = None
    raw_cutover = os.getenv("CATALOGUE_PROVIDER_CUTOVER")
    if raw_cutover:
        cutover = datetime.fromisoformat(raw_cutover)
        if cutover.tzinfo is None:
            raise ValueError("Provider cutover must include timezone")
    for row in rows:
        previous = row.get("analysis") or {}
        if previous.get("engine") != ENGINE:
            continue
        attempted = attempt_time(previous)
        if attempted is None or attempted > now:
            continue
        same_day = attempted.astimezone(INDIA_TZ).date() == day
        attempted_today += int(same_day)
        if cutover and attempted < cutover:
            continue
        failure = (previous.get("diagnostics") or {}).get("provider_failure") or {}
        if previous.get("result") != "provider_unavailable" or not failure.get("stop_batch"):
            continue
        retry_after = failure.get("retry_after_seconds")
        if isinstance(retry_after, int) and retry_after > 0:
            provider_pause |= (now - attempted).total_seconds() < retry_after
        elif failure.get("kind") == "rate_limited":
            provider_pause |= same_day
    return attempted_today, provider_pause


def select_queue(db, limit, diagnostics=None, *, catch_up=False):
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
    restore_cooldowns(rows)
    attempted_today, provider_pause = daily_budget(rows, now)
    remaining = max(0, MAX_DAILY - attempted_today)
    stats = Counter({"daily_cap": MAX_DAILY, "attempted_today": attempted_today,
                     "daily_remaining": remaining, "requested_limit": limit})
    local = now.astimezone(INDIA_TZ)
    stats["budget_date"] = local.date().isoformat()
    limit = min(limit, remaining)
    if catch_up:
        # Never borrow attempts from a later window. Count push and manual
        # work too, including failures. Delayed dispatch uses the current IST day.
        due = sum(hour <= local.hour for hour in PRIMARY_HOURS_IST) * MAX_BATCH
        gap = max(0, min(MAX_DAILY, due) - attempted_today)
        stats["catch_up_target"] = due
        stats["catch_up_gap"] = gap
        limit = min(limit, gap)
    stats["effective_limit"] = 0 if provider_pause else limit
    if provider_pause or not limit:
        stats["budget_stop_reason"] = ("provider_cooldown" if provider_pause else
                                       "daily_cap" if not remaining else "caught_up")
        if diagnostics is not None:
            diagnostics.update(stats)
        return []
    refresh, backlog, revision_due, hf_first = [], [], [], []
    accelerated_ids = set()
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
        # The cap counts one persisted attempt per record per India day.
        # Never accelerate a same-day attempt, a verified refresh, or a provider cooldown.
        urls = None
        revision_retry = False
        if elapsed < cooldown:
            if (not verified and attempted and attempted <= now
                    and attempted.astimezone(INDIA_TZ).date() < now.astimezone(INDIA_TZ).date()):
                urls = candidate_urls(row)
                if new_evidence_urls(row, urls):
                    accelerated_ids.add(row["canonical_id"])
                elif eligible_for_revision_retry(row, previous):
                    revision_retry = True
            if row["canonical_id"] not in accelerated_ids and not revision_retry:
                stats["cooldown"] += 1
                continue
        if not verified and is_placeholder(row):
            stats["placeholder_title"] += 1
            accelerated_ids.discard(row["canonical_id"])
            continue
        urls = urls if urls is not None else candidate_urls(row)
        # Every HF lead gets one first pass, including leads with no permitted
        # source. The agent records the missing-source reason without calling AI.
        if (not verified and row.get("hf_import")
                and previous.get("engine") != ENGINE):
            if not urls:
                # Pending verification is synchronized separately. Do not spend
                # research slots on leads with no permitted source.
                stats["hf_first_without_source"] += 1
                stats["no_permitted_source"] += 1
                continue
            hf_first.append((True, row))
            continue
        if not urls:
            stats["no_permitted_source"] += 1
            continue
        (refresh if verified else revision_due if revision_retry else backlog).append(row)

    def age(row):
        previous = row.get("analysis") or {}
        return previous.get("last_attempt") or "", row["canonical_id"]

    def quality(row):
        fields, detail = evidence_priority(row)
        return -int(row["canonical_id"] in accelerated_ids), -core_evidence_count(row), -fields, -detail, *age(row)

    # Keep verified refreshes and older candidates progressing. Spend remaining
    # capacity on candidates with more useful evidence signals and varied publishers.
    refresh.sort(key=age)
    reserved = min(len(refresh), max(1, limit // 4))
    capacity = limit - reserved
    # Source-ready leads go first, then unsearched HF leads. No-source leads
    # remain private and are recorded for later source discovery.
    hf_first.sort(key=lambda item: (not item[0], item[1]["canonical_id"]))
    first_selected = [row for _, row in hf_first[:capacity]]
    capacity -= len(first_selected)
    # One-time next-day rechecks use a small share, without starving fresh leads.
    revision_selected = diversify(sorted(revision_due, key=quality),
                                  min(capacity, max(1, limit // 10)))
    capacity -= len(revision_selected)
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
    chosen = refresh[:reserved] + first_selected + revision_selected + hf_priority + priority + oldest
    chosen += refresh[reserved:reserved + limit - len(chosen)]
    stats.update({"refresh_due": len(refresh), "backlog_due": len(backlog),
                  "selected_refresh": sum(row["classification"] == "VERIFIED_SCHEME" for row in chosen),
                  "selected_priority": len(priority), "selected_oldest": len(oldest),
                  "hf_first_due": len(hf_first), "selected_hf_first": len(first_selected),
                  "selected_hf_priority": len(hf_priority) + sum(ready for ready, _ in hf_first[:len(first_selected)]),
                  "revision_retry_due": len(revision_due),
                  "selected_revision_retry": len(revision_selected),
                  "new_evidence_retry_due": len(accelerated_ids),
                  "selected_new_evidence_retry": sum(row["canonical_id"] in accelerated_ids for row in chosen),
                  "hf_source_ready": sum(bool(row.get("hf_import")) for row in backlog) + sum(ready for ready, _ in hf_first)})
    if diagnostics is not None:
        diagnostics.update(stats)
    return chosen



