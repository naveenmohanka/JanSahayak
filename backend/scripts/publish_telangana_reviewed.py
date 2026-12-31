"""Validate or publish the manually reviewed Telangana starter catalogue."""
import argparse
import json
import os
from datetime import datetime
from zoneinfo import ZoneInfo

from app.services.scheme_catalogue import SCHEMES_FILE
from app.schemas.scheme import Scheme
from scripts.catalogue_duplicates import is_duplicate
from scripts.normalize_catalogue import normalize_catalogue, persist_records, stable_content_hash

IDS = frozenset({"RYTHU-BHAROSA-TS", "RYTHU-BIMA-TS", "GRUHA-JYOTHI-TS", "RAJIV-AAROGYASRI-TS"})
SOURCE = "https://www.telangana.gov.in/wp-content/uploads/2026/08/Socio-Economic-Outlook-2026.pdf"
ENGINE = "state-reviewed-v1"


def reviewed_records():
    catalogue = json.loads(SCHEMES_FILE.read_text(encoding="utf-8"))
    selected = [s for s in catalogue if s["scheme_id"] in IDS]
    if len(selected) != len(IDS) or {s["scheme_id"] for s in selected} != IDS:
        raise ValueError("Missing or duplicate reviewed scheme")
    today = datetime.now(ZoneInfo("Asia/Kolkata")).date().isoformat()
    for scheme in selected:
        Scheme.model_validate(scheme)
        if (scheme["government_level"] != "state" or scheme["applicable_states"] != ["Telangana"]
                or scheme["status"] != "active" or scheme["official_source"] != SOURCE
                or not scheme["source_references"] or not scheme["eligibility_criteria"]
                or scheme["last_verified"] > today or scheme.get("application_window")
                or scheme.get("application_url") or scheme.get("online_application_steps")):
            raise ValueError("Unexpected reviewed scheme evidence")
        if any(r["url"] != SOURCE for r in scheme["source_references"]):
            raise ValueError("Unexpected source")
    records, _, _ = normalize_catalogue([], selected, {})
    by_id = {s["scheme_id"]: s for s in selected}
    for row in records:
        scheme = by_id[row["canonical_id"]]
        row["eligibility_evidence"] = [c["description"] for c in scheme["eligibility_criteria"]]
        row["application_steps"] = [s["description"] for s in scheme["offline_application_steps"]]
        row["application_channel"] = "offline"
        row["analysis"] = {"engine": ENGINE, "result": "source_reviewed"}
        row["content_hash"] = stable_content_hash(row)
    return records


def plan(records, existing):
    by_id = {row["canonical_id"]: row for row in existing}
    verified = [r for r in existing if r["classification"] == "VERIFIED_SCHEME"]
    writes, skipped = [], {}
    for row in records:
        key = row["canonical_id"]
        if key in by_id:
            old = by_id[key]
            if old["canonical_name"] != row["canonical_name"] or old.get("applicable_states") != ["Telangana"]:
                raise ValueError("Canonical ID collision")
            skipped[key] = "already_present"
            continue
        duplicate = is_duplicate(row, verified + writes)
        if duplicate:
            skipped[key] = "possible_duplicate:" + duplicate
            continue
        writes.append(row)
    return writes, skipped


def apply(db, records):
    if db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
        raise RuntimeError("Unexpected database role")
    db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
    existing = [r[0] for r in db.execute(
        "SELECT record FROM jansahayak.normalized_schemes "
        "WHERE classification = 'VERIFIED_SCHEME' OR canonical_id = ANY(%s)",
        ([r["canonical_id"] for r in records],)).fetchall()]
    writes, skipped = plan(records, existing)
    if writes:
        result = persist_records(writes, [], {"input_sightings": len(writes),
                                 "possible_duplicate_groups": 0}, db)
        if result["created"] != len(writes) or result["updated"] or result["unchanged"]:
            raise RuntimeError("Unexpected write count")
    return {"published": [r["canonical_id"] for r in writes], "skipped": skipped}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apply", action="store_true", help="Write to the configured catalogue database")
    args = parser.parse_args()
    records = reviewed_records()
    report = {"validated": len(records), "dry_run": not args.apply}
    if args.apply:
        from catalogue_tls import connect, safe_reason
        try:
            with connect(os.environ["CATALOGUE_INGEST_URL"], timeout=10) as db:
                report.update(apply(db, records))
        except Exception as exc:
            raise SystemExit("Telangana publication failed: " + safe_reason(exc)) from None
    print(json.dumps(report))


if __name__ == "__main__":
    main()
