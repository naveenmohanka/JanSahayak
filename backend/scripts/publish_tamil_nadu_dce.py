"""Import two reviewed DCE scholarship rows through the restricted catalogue writer.

Dry run by default. Check the live directory or explicitly use the pinned reviewed evidence.
No application window or documents are inferred from the directory.
"""
import argparse
import hashlib
from html import escape
import json
import os
from datetime import date, datetime
from zoneinfo import ZoneInfo
from pathlib import Path

from scripts.tamil_nadu_scholarships import SOURCE, owned_rows, title_key
from scripts.import_hf_bihar import approved_candidate_source
from scripts.normalize_catalogue import normalize_catalogue, source_reference, stable_content_hash

PACK = Path(__file__).resolve().parents[1] / "data/tamil_nadu_dce_reviews.json"
EVIDENCE = PACK.with_name("tamil_nadu_dce_evidence.json")
EVIDENCE_SHA256 = "94d5ba60f987a856116197f6ae35a8dc32d56d7d58e62cc1996e7e97c0d0e1c9"


def reviewed_records(html, pack):
    if pack["schema_version"] != 1 or pack["source"] != SOURCE:
        raise ValueError("Unexpected review pack")
    if date.fromisoformat(pack["reviewed_on"]) > datetime.now(ZoneInfo("Asia/Kolkata")).date():
        raise ValueError("Future review date")
    rows = owned_rows(html)
    records = []
    for review in pack["reviews"]:
        matches = [r for r in rows if title_key(r[1]) == title_key(review["name"])]
        if len(matches) != 1 or matches[0][1:] != review["source_row"]:
            raise ValueError("Official row changed or is ambiguous; review required")
        if (review["name"] != matches[0][1] or review["eligibility"] != [matches[0][3]]
                or review["benefits"] != [matches[0][4]] or review["steps"] != [matches[0][5]]):
            raise ValueError("Reviewed facts differ from source")
        if not all(review.get(k) for k in ("id", "name", "description", "benefits", "eligibility", "steps")):
            raise ValueError("Incomplete review")
        base, _, _ = normalize_catalogue([], [{
            "scheme_id": review["id"], "name": review["name"],
            "status": "under_review", "government_level": "state",
            "applicable_states": ["Tamil Nadu"], "category": "education",
            "department_name": "Directorate of Collegiate Education, Tamil Nadu",
            "description": review["description"], "benefits": review["benefits"],
            "official_source": SOURCE, "last_verified": pack["reviewed_on"],
        }], {"aliases": []})
        record = base[0]
        record.update(classification="VERIFIED_SCHEME", eligibility_evidence=review["eligibility"],
                      application_steps=review["steps"], application_channel="offline",
                      required_documents=[], official_application_url=None,
                      analysis={"engine": "state-reviewed-v1", "result": "source_reviewed"})
        record["source_references"] = [source_reference(
            SOURCE, "Directorate of Collegiate Education, Tamil Nadu", "scheme_detail",
            {"validation": "state-reviewed-v1", "title": review["name"],
             "reviewed_on": pack["reviewed_on"], "documents": "unknown",
             "application_window": "unknown"}, last_seen=pack["reviewed_on"])]
        record["content_hash"] = stable_content_hash(record)
        records.append(record)
    return records


def select_new(records, existing):
    selected, skipped = [], {}
    for record in records:
        same = [r for r in existing + selected
                if r["canonical_id"] == record["canonical_id"]
                or (any(title_key(n) == title_key(record["canonical_name"])
                        for n in [r["canonical_name"], *r.get("alternate_names", [])])
                    and (not r.get("geographic_scope_known")
                         or not r.get("applicable_states")
                         or "tamil nadu" in [s.casefold() for s in r["applicable_states"]]
                         or "all" in [s.casefold() for s in r["applicable_states"]]))]
        if same:
            skipped[record["canonical_id"]] = "existing_or_possible_duplicate"
        else:
            selected.append(record)
    return selected, skipped


def snapshot_html(pack):
    """Use only the pinned, previously fetched official rows for this one-time import."""
    raw = EVIDENCE.read_bytes()
    if hashlib.sha256(raw).hexdigest() != EVIDENCE_SHA256:
        raise ValueError("Evidence snapshot digest mismatch")
    evidence = json.loads(raw)
    if (evidence["source"] != SOURCE or evidence["reviewed_on"] != pack["reviewed_on"]
            or evidence["access"] != "guarded_https_robots_allowed"):
        raise ValueError("Evidence provenance mismatch")
    return "<table>" + "".join(
        "<tr>" + "".join("<td>" + escape(cell) + "</td>" for cell in row) + "</tr>"
        for row in evidence["rows"]) + "</table>"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apply", action="store_true")
    parser.add_argument("--reviewed-snapshot", action="store_true",
                        help="Use pinned previously reviewed official rows without network access")
    args = parser.parse_args()
    pack = json.loads(PACK.read_text(encoding="utf-8"))
    if args.reviewed_snapshot:
        html = snapshot_html(pack)
    else:
        from scripts.autonomous_research import read_official
        allowed = lambda url: approved_candidate_source({"state_hint": "Tamil Nadu"}, url)
        final, mime, charset, body = read_official(SOURCE, allowed)
        if final != SOURCE or mime not in ("text/html", "application/xhtml+xml"):
            raise ValueError("Unexpected source response")
        html = body.decode(charset, errors="strict")
    records = reviewed_records(html, pack)
    if not args.apply:
        print(json.dumps({"validated": len(records), "dry_run": True}))
        return
    from catalogue_tls import connect, safe_reason
    from scripts.normalize_catalogue import persist_records
    try:
        with connect(os.environ["CATALOGUE_INGEST_URL"], timeout=10) as db:
            if db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
                raise RuntimeError("Unexpected database role")
            db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
            existing = [r[0] for r in db.execute(
                "SELECT record FROM jansahayak.normalized_schemes").fetchall()]
            selected, skipped = select_new(records, existing)
            if selected:
                result = persist_records(selected, [], {"input_sightings": len(selected),
                    "possible_duplicate_groups": 0}, db)
                if result["created"] != len(selected) or result["updated"]:
                    raise RuntimeError("Unexpected write count")
            print(json.dumps({"created": len(selected), "skipped": skipped}))
    except Exception as exc:
        raise SystemExit("Tamil Nadu import failed: " + safe_reason(exc)) from None


if __name__ == "__main__":
    main()
