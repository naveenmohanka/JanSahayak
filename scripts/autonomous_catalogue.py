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
from scripts.normalize_catalogue import persist_records, stable_content_hash, source_reference, name_key

ENGINE = "autonomous-v1"
MAX_BATCH = 100
WORKERS = 1


def as_record(value):
    return json.loads(value) if isinstance(value, str) else value


def select_queue(db, limit):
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
    refresh, backlog = [], []
    for (value,) in rows:
        row = as_record(value)
        previous = row.get("analysis") or {}
        try:
            attempted = datetime.fromisoformat(previous.get("last_attempt", ""))
            if attempted.tzinfo is None:
                attempted = attempted.replace(tzinfo=timezone.utc)
            days = (now - attempted).days
        except (TypeError, ValueError):
            days = 999
        if row["classification"] == "VERIFIED_SCHEME":
            if days >= 14:
                refresh.append(row)
        elif days >= 7:
            backlog.append(row)
    def quality(row):
        previous = row.get("analysis") or {}
        url = row.get("official_information_url") or ""
        detail = any(token in url.casefold() for token in ("/scheme/", "/yojana/", "/schemes/"))
        enriched = bool(row.get("benefits") and row.get("eligibility_evidence"))
        return (previous.get("last_attempt", ""), not enriched, not detail, row["canonical_id"])
    backlog.sort(key=quality)
    reserved = min(len(refresh), max(1, limit // 4))
    chosen = refresh[:reserved] + backlog[:limit - reserved]
    return chosen + refresh[reserved:reserved + limit - len(chosen)]


def compatible_scope(left, right):
    a = set(left.get("applicable_states") or [])
    b = set(right.get("applicable_states") or [])
    a, b = {v.casefold() for v in a}, {v.casefold() for v in b}
    return not a or not b or "all" in a or "all" in b or bool(a & b)


def is_duplicate(row, existing):
    return next((other["canonical_id"] for other in existing
                 if other["canonical_id"] != row["canonical_id"]
                 and name_key(other["canonical_name"]) == name_key(row["canonical_name"])
                 and compatible_scope(row, other)), None)


def process(candidate, today):
    try:
        facts, reason, document = analyze(candidate, today)
        return candidate, facts, reason, document
    except AgentUnavailable:
        return candidate, None, "provider_unavailable", None
    except Exception:
        # Temporary source/format errors never establish closure or invalidity.
        return candidate, None, "source_or_provider_unavailable", None


def apply_result(candidate, facts, reason, document, reviewed, today, now):
    record = dict(candidate)
    record["analysis"] = {"engine": ENGINE, "last_attempt": now, "result": reason}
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
            reviewed.append(record)
    elif (candidate["classification"] != "VERIFIED_SCHEME"
          and reason not in ("source_or_provider_unavailable", "provider_unavailable")):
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
    queue = select_queue(db, limit)
    reviewed = [as_record(row[0]) for row in db.execute(
        "SELECT record FROM jansahayak.normalized_schemes WHERE classification='VERIFIED_SCHEME'"
    ).fetchall()]
    db.commit()
    start = time.monotonic()
    today = datetime.now(ZoneInfo("Asia/Kolkata")).date()
    counts = Counter()
    records = []
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        for index in range(0, len(queue), WORKERS):
            if time.monotonic() - start >= time_budget or counts["provider_unavailable"] >= 3:
                break
            for candidate, facts, reason, doc in pool.map(lambda row: process(row, today),
                                                            queue[index:index + WORKERS]):
                now = datetime.now(timezone.utc).isoformat()
                record = apply_result(candidate, facts, reason, doc, reviewed, today, now)
                records.append(record)
                counts[record["analysis"]["result"]] += 1
            # Checkpoint each batch: interruption cannot lose earlier analyses.
            batch = records[-min(WORKERS, len(queue) - index):]
            persist_records(batch, [], {"input_sightings": len(batch),
                            "possible_duplicate_groups": 0, "source_failures_by_type": {}}, db)
            db.commit()
    return {"engine": ENGINE, "queued": len(queue), "processed": len(records),
            "outcomes": dict(counts), "published": counts["approved"],
            "deferred": len(queue) - len(records),
            "decisions": [{"id": row["canonical_id"], "result": row["analysis"]["result"]}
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
    verify_access()
    from catalogue_tls import connect
    with connect(os.environ["CATALOGUE_INGEST_URL"], timeout=10) as db:
        if db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
            raise SystemExit("Unexpected database role")
        report = run(db, args.limit, args.time_budget)
    args.out.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report))


if __name__ == "__main__":
    main()
