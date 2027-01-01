"""Daily persistent catalogue supervisor, with bounded batches and safe publication."""
import argparse
import hashlib
import json
import os
import time
import sys
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from pathlib import Path

from scripts.autonomous_agent import analyze, verify_access, AgentUnavailable
from scripts.application_directions import reconcile_steps
from scripts.candidate_research import source_fingerprints
from scripts.dic_sections import PUBLISHER as DIC_PUBLISHER
from scripts.catalogue_duplicates import is_duplicate, review_pairs
from scripts.ai_route_state import route_summary
from scripts.evidence_gap_report import summarize_gaps
from scripts.evidence_repair import EXTRACTION_REVISION, MAX_REPAIRS, repair_summary
from scripts.autonomous_queue import (ENGINE, MAX_BATCH, MAX_DAILY, INDIA_TZ,
    as_record, attempt_time, daily_budget, select_queue)
from scripts.normalize_catalogue import persist_records, stable_content_hash, source_reference
from scripts.pending_verification import sync_pending, pending_count

WORKERS = 1
MAX_CONSECUTIVE_FAILURES = 3
MAX_TOTAL_PROVIDER_FAILURES = 6
MAX_BATCH_RETRIES = 20
MAX_TRANSIENT_PAUSES = 1
MAX_TRANSIENT_PAUSE_SECONDS = 120
MAX_QUOTA_PAUSES = 2
MAX_QUOTA_PAUSE_SECONDS = 120


def transient_pause(stop_reason, failures, pauses, remaining_seconds):
    """Resume only after the full advertised transient cooldown, once per batch."""
    if stop_reason != "provider_transient" or pauses >= MAX_TRANSIENT_PAUSES or not failures:
        return 0
    if any(f.get("kind") != "transient" for f in failures):
        return 0
    waits = [f.get("retry_after_seconds") for f in failures]
    if any(not isinstance(w, int) or w <= 0 for w in waits):
        return 0
    wait = max(waits)
    return wait if wait <= MAX_TRANSIENT_PAUSE_SECONDS and remaining_seconds >= wait + 180 else 0


def quota_pause(stop_reason, failures, pauses, remaining_seconds):
    """Wait for an explicit quota reset, within the batch's time and pause budgets."""
    if stop_reason != "provider_rate_limited" or pauses >= MAX_QUOTA_PAUSES or not failures:
        return 0
    if any(f.get("kind") != "rate_limited" for f in failures):
        return 0
    waits = [f.get("retry_after_seconds") for f in failures]
    if any(type(w) is not int or w <= 0 for w in waits):
        return 0
    wait = max(waits)
    return wait if wait <= MAX_QUOTA_PAUSE_SECONDS and remaining_seconds >= wait + 180 else 0


def process(candidate, today, retry_allowance=None, repair_allowance=0):
    diagnostics = {"_retry_allowance": retry_allowance, "_repair_allowance": repair_allowance}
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
        diagnostics.pop("_repair_allowance", None)


def apply_result(candidate, facts, reason, document, reviewed, today, now, diagnostics=None):
    record = dict(candidate)
    record["analysis"] = {"engine": ENGINE, "last_attempt": now, "result": reason,
                          "source_url_fingerprints": source_fingerprints(candidate),
                          "extraction_revision": EXTRACTION_REVISION}
    from scripts.structured_mp_evidence import eligible_source
    if eligible_source(candidate) and reason not in (
            "provider_unavailable", "source_or_provider_unavailable", "agent_request_rejected"):
        record["analysis"]["structured_mp_revision"] = "mp-labelled-v1"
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
            publisher = (DIC_PUBLISHER if document["url"].startswith("https://dic.py.gov.in/")
                         else "Official scheme source")
            ref = source_reference(document["url"], publisher, "scheme_detail", evidence,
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


def run(db, limit, time_budget, *, catch_up=False):
    queue_stats = {}
    if catch_up:
        queue = select_queue(db, limit, queue_stats, catch_up=True)
        db.commit()
        if not queue:
            return {"engine": ENGINE, "queued": 0, "processed": 0, "published": 0,
                    "queue_stats": queue_stats, "decisions": [],
                    "stop_reason": queue_stats.get("budget_stop_reason", "no_due_candidates")}
        verify_access()
    else:
        queue = select_queue(db, limit, queue_stats)
    reviewed = [as_record(row[0]) for row in db.execute(
        "SELECT record FROM jansahayak.normalized_schemes WHERE classification='VERIFIED_SCHEME'"
    ).fetchall()]
    corrected = reconcile_steps(db, reviewed)
    if corrected:
        # A failed refresh must retain the corrected version too.
        queue = [corrected.get(row["canonical_id"], row) for row in queue]
        reviewed = [corrected.get(row["canonical_id"], row) for row in reviewed]
    db.commit()
    start = time.monotonic()
    audit = review_pairs(reviewed)
    today = datetime.now(INDIA_TZ).date()
    budget_date = queue_stats.get("budget_date", today.isoformat())
    counts = Counter()
    transitions = Counter()
    records = []
    consecutive = 0
    retries = repairs = recovered = pauses = quota_pauses = 0
    failure_kinds = Counter()
    stop_reason = queue_stats.get("budget_stop_reason")
    retry_budget = min(MAX_BATCH_RETRIES, max(3, limit // 5))
    repair_budget = min(MAX_REPAIRS, max(1, (limit + 3) // 4))
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        for index in range(0, len(queue), WORKERS):
            if stop_reason is not None:
                break
            if datetime.now(INDIA_TZ).date().isoformat() != budget_date:
                stop_reason = "india_day_changed"
                break
            if time.monotonic() - start >= time_budget:
                stop_reason = "time_budget"
                break
            can_repair = (repairs < repair_budget and consecutive == 0
                          and counts["provider_unavailable"] < 3 and retry_budget - retries >= 3
                          and time_budget - (time.monotonic() - start) >= 180)
            batch_failures = []
            for candidate, facts, reason, doc, diagnostics in pool.map(
                    lambda row: process(row, today, retry_budget - retries, int(can_repair)),
                    queue[index:index + WORKERS]):
                now = datetime.now(timezone.utc).isoformat()
                record = apply_result(candidate, facts, reason, doc, reviewed, today, now, diagnostics)
                records.append(record)
                counts[record["analysis"]["result"]] += 1
                retries += sum(event.get("retry_scheduled") is True
                               for event in diagnostics.get("provider_events", []))
                recovered += diagnostics.get("recovered_provider_calls", 0)
                repairs += int(diagnostics.get("repair_attempted") is True)
                failure = diagnostics.get("provider_failure", {})
                if failure:
                    batch_failures.append(failure)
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
            wait = transient_pause(stop_reason, batch_failures, pauses,
                                   time_budget - (time.monotonic() - start))
            quota_wait = quota_pause(stop_reason, batch_failures, quota_pauses,
                                     time_budget - (time.monotonic() - start))
            if quota_wait and index + WORKERS < len(queue):
                quota_pauses += 1
                print(json.dumps({"provider_quota_pause_seconds": quota_wait}), file=sys.stderr, flush=True)
                time.sleep(quota_wait)
                stop_reason = None
                consecutive = 0
            if wait and index + WORKERS < len(queue):
                pauses += 1
                print(json.dumps({"provider_pause_seconds": wait}), file=sys.stderr, flush=True)
                time.sleep(wait)
                stop_reason = None
                consecutive = 0
            if len(records) % 10 == 0 or stop_reason or len(records) == len(queue):
                print(json.dumps({"catalogue_progress": {"processed": len(records),
                    "queued": len(queue), "newly_verified": transitions["newly_verified"],
                    "outcomes": dict(counts), "stop_reason": stop_reason}}),
                    file=sys.stderr, flush=True)
    return {"engine": ENGINE, "queued": len(queue), "processed": len(records),
            "queue_stats": queue_stats, "published_duplicate_review": audit,
            "application_steps_corrected": len(corrected),
            "outcomes": dict(counts), "published": counts["approved"],
            "restored_fields": dict(Counter(
                field for row in records
                for field in row["analysis"].get("diagnostics", {}).get("restored_fields", []))),
            "validation_gap_counts": summarize_gaps(records), **repair_summary(records, repair_budget),
            "model_routes": route_summary(records),
            "newly_verified": transitions["newly_verified"],
            "verified_refreshes": transitions["verified_refreshes"],
            "provider_failure_kinds": dict(failure_kinds), "provider_retries": retries,
            "provider_calls_recovered": recovered, "provider_transient_pauses": pauses,
            "provider_quota_pauses": quota_pauses,
            "retry_budget": retry_budget,
            "stop_reason": stop_reason or "queue_complete",
            "deferred": len(queue) - len(records),
            "decisions": [{"id": row["canonical_id"], "result": row["analysis"]["result"],
                           **({"diagnostics": row["analysis"]["diagnostics"]}
                              if row["analysis"].get("diagnostics") else {})}
                          for row in records]}


def execute_batch(args):
    if not args.catch_up:
        verify_access()
    from catalogue_tls import connect
    with connect(os.environ["CATALOGUE_INGEST_URL"], timeout=10) as db:
        if db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
            raise SystemExit("Unexpected database role")
        # Seed the private list even if this batch cannot reach every lead.
        if not args.catch_up:
            sync_pending(db)
            db.commit()
        report = run(db, args.limit, args.time_budget, catch_up=args.catch_up)
        if args.catch_up and not report["processed"]:
            return report
        report["pending_list_synced"] = sync_pending(db)
        report["hf_pending_total"] = pending_count(db)
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--limit", type=int, default=100)
    parser.add_argument("--time-budget", type=int, default=1100)
    parser.add_argument("--catch-up", action="store_true",
                        help="Only recover the shortfall for elapsed IST windows")
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    if not 1 <= args.limit <= MAX_BATCH or not 60 <= args.time_budget <= 1500:
        raise SystemExit("Invalid configured budget")
    if not os.environ.get("ACTIONS_ID_TOKEN_REQUEST_URL"):
        raise SystemExit("GitHub OIDC unavailable; refusing unauthenticated AI usage")
    try:
        report = execute_batch(args)
    except AgentUnavailable as error:
        report = {"engine": ENGINE, "queued": 0, "processed": 0, "published": 0,
                  "stop_reason": "readiness_failed", "readiness_failure": error.diagnostic()}
        args.out.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print(json.dumps(report))
        raise SystemExit("Catalogue agent readiness failed") from None
    args.out.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report))


if __name__ == "__main__":
    main()
