"""Stage an authorized Bihar DBT review export; never publish or infer eligibility."""
import argparse
import json
import os
import re
from pathlib import Path

from scripts.collect_bihar_dbt import SOURCE, LIMIT, collect
from scripts.source_access import guarded_open, check_robots
from scripts.import_hf_bihar import approved_source, exclude_existing
from scripts.normalize_catalogue import normalize_catalogue, persist_records, stable_content_hash


def build_records(report, detail_links=None):
    if report.get("source") != SOURCE or not isinstance(report.get("candidates"), list):
        raise ValueError("Unexpected Bihar DBT report")
    links = detail_links or {}
    if not isinstance(links, dict):
        raise ValueError("Expected a DBT code to official detail URL mapping")
    rows, seen = [], set()
    for item in report["candidates"]:
        code = item.get("source_id", "")
        name = item.get("name", "").strip()
        if not re.fullmatch(r"bihar-dbt/[A-Z0-9_-]{3,32}", code) or not name or code in seen:
            raise ValueError("Invalid or duplicate DBT code")
        seen.add(code)
        # A centrally sponsored entry is not necessarily a Bihar state scheme.
        rows.append({"source_id": code, "name": name, "department": item.get("department"),
                     "review_status": "needs_review", "listed_url": SOURCE})
    records, _, stats = normalize_catalogue([(SOURCE, row) for row in rows], [], {"aliases": []})
    by_code = {item["source_id"]: item for item in report["candidates"]}
    for record in records:
        ref = next(r for r in record["source_references"] if r["url"] == SOURCE)
        code = ref["evidence"]["source_id"]
        item = by_code[code]
        detail = links.get(code)
        if detail and not approved_source(detail):
            raise ValueError("Detail URL has no reviewed access policy")
        record["bihar_dbt_import"] = {"source_id": code, "scheme_type": item.get("scheme_type"),
            "registry_update": item.get("registry_update"), "detail_url": detail}
        record["classification"] = "NEEDS_REVIEW"
        record["official_information_url"] = detail
        record["applicable_states"] = []
        record["geographic_scope_known"] = False
        record["content_hash"] = stable_content_hash(record)
    return records, stats


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("report", type=Path, nargs="?")
    parser.add_argument("--collect", action="store_true", help="Read the registry after policy and robots checks")
    parser.add_argument("--detail-links", type=Path)
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    if args.collect == bool(args.report):
        parser.error("Provide either a report path or --collect")
    if args.collect:
        if not approved_source(SOURCE):
            print(json.dumps({"status": "policy_hold", "dry_run": not args.apply}))
            return
        check_robots(SOURCE)
        with guarded_open(SOURCE, timeout=30) as response:
            if response.url != SOURCE:
                raise ValueError("Unexpected registry redirect")
            raw = response.read(LIMIT + 1)
        if len(raw) > LIMIT:
            raise ValueError("Registry exceeds size limit")
        candidates, skipped = collect(raw.decode("utf-8-sig"))
        report = {"source": SOURCE, "candidates": candidates, "skipped_rows": skipped}
    else:
        report = json.loads(args.report.read_text(encoding="utf-8"))
    links = json.loads(args.detail_links.read_text(encoding="utf-8")) if args.detail_links else {}
    records, stats = build_records(report, links)
    result = {"candidates": len(records), "dry_run": not args.apply}
    if args.apply:
        # The same policy must explicitly cover reuse of this registry.
        if not approved_source(SOURCE):
            raise SystemExit("Bihar DBT registry reuse has not been approved in source policy")
        dsn = os.environ.get("CATALOGUE_INGEST_URL")
        if not dsn:
            raise SystemExit("CATALOGUE_INGEST_URL is required")
        from catalogue_tls import connect
        with connect(dsn, timeout=10) as db:
            if db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
                raise ValueError("Unexpected database role")
            db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
            existing = [r[0] for r in db.execute("SELECT record FROM jansahayak.normalized_schemes").fetchall()]
            # Preserve prior evidence and review decisions on repeat imports.
            known = {r["canonical_id"] for r in existing}
            records = [r for r in records if r["canonical_id"] not in known]
            records, skipped = exclude_existing(records, existing)
            result["duplicates_skipped"] = len(skipped)
            if records:
                result["database"] = persist_records(records, [], {
                    "input_sightings": len(records), "possible_duplicate_groups": len(skipped),
                    "source_failures_by_type": {}}, db)
    print(json.dumps(result))


if __name__ == "__main__":
    main()
