"""Idempotent nationwide staging of the pinned, attributed HF discovery snapshot.

This is NOT a verified-scheme import. Every new row is a private research lead
with no asserted geographic scope, benefits, eligibility or application dates.
"""
import argparse
import json
import os
import re
from collections import Counter

from scripts.candidate_research import candidate_urls
from scripts.import_hf_bihar import DATASET, REVISION, SHA256, build_records, load_csv, dataset_scope
from scripts.normalize_catalogue import persist_records, stable_content_hash


def national_leads(rows):
    identities = {}
    for row in rows:
        slug, name = (row.get("slug") or "").strip(), (row.get("name") or "").strip()
        state = dataset_scope(row.get("state"))
        if not re.fullmatch(r"[a-z0-9][a-z0-9_-]{0,150}", slug) or not name or not state or slug in identities:
            raise ValueError("Invalid, unsupported or duplicate dataset identity")
        identities[slug] = state
    # Use the existing canonical ID and attribution contract for all states.
    records, _ = build_records(rows, sources={})
    if len(records) != len(identities):
        raise ValueError("Dataset identity normalization did not preserve all leads")
    for row in records:
        row["hf_import"]["state_hint"] = identities[row["hf_import"]["slug"]]
        row["content_hash"] = stable_content_hash(row)
    return records


def stage_missing(leads, existing):
    """Do not overwrite an existing HF/verified/attempted record, regardless of classification."""
    ids = {r["canonical_id"] for r in existing}
    return [r for r in leads if r["canonical_id"] not in ids]


def report_coverage(leads, existing):
    by_id = {r["canonical_id"]: r for r in existing}
    by_scope = Counter(r["hf_import"]["state_hint"] for r in leads)
    counts = Counter()
    policy_by_scope = Counter()
    for lead in leads:
        row = by_id.get(lead["canonical_id"])
        if row is None:
            counts["missing"] += 1
        elif row["classification"] == "VERIFIED_SCHEME":
            counts["verified"] += 1
        elif row["classification"] != "NEEDS_REVIEW":
            counts["other_classification"] += 1
        elif candidate_urls(row):
            counts["official_source_gate_passed"] += 1
            policy_by_scope[lead["hf_import"]["state_hint"]] += 1
        else:
            counts["needs_permitted_source"] += 1
    return {"snapshot_leads": len(leads), "by_scope": dict(sorted(by_scope.items())),
            "classifications": dict(counts), "source_ready_by_scope": dict(policy_by_scope)}


def apply(db, leads):
    if db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
        raise RuntimeError("Unexpected database role")
    db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
    existing = [r[0] for r in db.execute(
        "SELECT record FROM jansahayak.normalized_schemes").fetchall()]
    missing = stage_missing(leads, existing)
    if missing:
        result = persist_records(missing, [], {
            "input_sightings": len(missing), "possible_duplicate_groups": 0,
            "source_failures_by_type": {}}, db)
        if result["created"] != len(missing) or result["updated"]:
            raise RuntimeError("Unexpected national import writes")
    report = report_coverage(leads, existing + missing)
    return {**report, "new_candidates": len(missing), "already_present": len(leads)-len(missing),
            "new_verified": 0, "dataset": DATASET, "revision": REVISION, "sha256": SHA256}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--csv")
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    leads = national_leads(load_csv(args.csv))
    if args.apply:
        from catalogue_tls import connect, safe_reason
        try:
            with connect(os.environ["CATALOGUE_INGEST_URL"], timeout=10) as db:
                report = apply(db, leads)
        except Exception as exc:
            raise SystemExit("National HF import failed: " + safe_reason(exc)) from None
    else:
        report = {**report_coverage(leads, leads), "dry_run": True, "new_verified": 0}
    print(json.dumps(report, ensure_ascii=False))


if __name__ == "__main__":
    main()
