"""Publish only pinned Bihar leads with an independent, checked-in government source review.

No network research or HF factual claims are used by this command. The default is
an offline validation. Applying updates existing candidates only, in one transaction.
"""
import argparse
import json
import os
from datetime import date, datetime
from zoneinfo import ZoneInfo

from scripts.autonomous_catalogue import is_duplicate
from scripts.bihar_remaining import batch_reviews, checked_pack
from scripts.bihar_document_followup import DOC_ID, document_update
from scripts.enrich_catalogue import _trusted_https
from scripts.import_hf_bihar import DATASET, REVISION, ROOT, SHA256, build_records, scheme_portal_url
from scripts.normalize_catalogue import normalize_text, persist_records, source_reference, stable_content_hash

DATA = ROOT / "data"
ENGINE = "bihar-reviewed-v1"
BOARD = "https://bocwboard.bihar.gov.in/"
BOARD_IDS = {
    "fpbbocwwb": "VTJGc2RHVmtYMTl2citHS0t5Sitvc1orZUprOTd3Vm5DRkRjRXVKUmxPVT0",
    "fafcbbocwwb": "VTJGc2RHVmtYMS8wSW9QYjZOOU9IUHZGakZCSExMYnJHdUJMYnVPUGtPdz0",
    "mbsbbocwwb": "VTJGc2RHVmtYMThQYjhJZHhCS0lvbUhYcjBqWjBFMzdLeEc3NHVJcDhsOD0",
    "cpsbocwwb": "VTJGc2RHVmtYMSszR1F6UXE1N2xJMTNlMzZpeFhmMTRaTnhVT2tGeEhzYz0"
}
HORT = "https://horticulture.bihar.gov.in/HortMIS/"
WELFARE = "https://state.bihar.gov.in/cache/39/Chhatra%20Yojna/Mukhyamantri%20Samajik%20Sahayata%20Evam%20Protsahan%20Chhatra%20Yojna/"
FORMS = {"cvyb": "ChaiVikasYojana/OnlineApp.aspx",
         "cmbky": "AreaExpansionStateScheme/OnlineAppClusterScheme.aspx",
         "fvy": "AreaExpansionStateScheme/OnlineAppFlowerDevScheme.aspx"}


def check_source(review):
    slug, source = review["slug"], review["source"]
    if not _trusted_https(source):
        raise ValueError("Insecure evidence")
    for batch in ("remaining", "followup"):
        if slug in checked_pack(batch):
            if review != checked_pack(batch)[slug]:
                raise ValueError("Review differs from approved source pack")
            return
    channel, application = "online", BOARD
    if slug in FORMS:
        valid = source == HORT + FORMS[slug]
        application = source
    elif slug == "cmfbs":
        valid = source == WELFARE + "CMFBS.pdf"
        channel, application = "offline", None
    elif slug in {"dpbbocwwb", "fasbbocwwb"}:
        valid = source == f"https://web.umang.gov.in/landing/scheme/detail/{slug}.html"
    else:
        valid = slug in BOARD_IDS and source == BOARD + "scheme-view-details?id=" + BOARD_IDS[slug]
    if not valid or review["application"] != application or review["channel"] != channel:
        raise ValueError("Unexpected source or application channel")


def load_reviews(batch="initial"):
    if batch not in ("initial", "remaining", "followup"):
        raise ValueError("Unknown review batch")
    reviews = (batch_reviews(batch) if batch != "initial" else
               json.loads((DATA / "bihar_reviews.json").read_text(encoding="utf-8")))
    directory = json.loads((DATA / "hf_bihar_directory.json").read_text(encoding="utf-8"))
    if (directory["dataset"], directory["revision"], directory["sha256"]) != (DATASET, REVISION, SHA256):
        raise ValueError("Directory revision mismatch")
    matches = json.loads((DATA / "bihar_identity_matches.json").read_text(encoding="utf-8"))
    items = {item["slug"]: item for item in directory["items"]}
    if not reviews or any(len({r[k] for r in reviews}) != len(reviews) for k in ("slug", "id")):
        raise ValueError("Empty or duplicate reviews")
    if batch != "initial":
        initial = {r["slug"] for r in json.loads((DATA / "bihar_reviews.json").read_text(encoding="utf-8"))}
        if batch == "followup":
            initial.update(checked_pack("remaining"))
        if initial.intersection(r["slug"] for r in reviews):
            raise ValueError("Previously processed lead")
    leads = []
    for review in reviews:
        slug = review["slug"]
        item = items[slug]
        if slug in matches or not scheme_portal_url(item["url"], slug):
            raise ValueError("Existing match or invalid portal link")
        leads.append({**item, "official_url": item["url"]})
    records, _ = build_records(leads, sources={})
    return reviews, records


def reviewed_record(candidate, review):
    check_source(review)
    slug = review["slug"]
    meta = candidate["hf_import"]
    portal = scheme_portal_url(meta["original_url"], slug)
    if (not portal or (meta["slug"], meta["dataset"], meta["revision"], meta["sha256"])
            != (slug, DATASET, REVISION, SHA256) or candidate["canonical_id"] != review["id"]
            or candidate["canonical_name"] != review["name"] or candidate["classification"] != "NEEDS_REVIEW"):
        raise ValueError("Candidate identity mismatch")
    for field in ("title", "description", "department", "category"):
        if not isinstance(review[field], str) or not normalize_text(review[field]):
            raise ValueError("Missing review detail")
    for field in ("benefits", "eligibility", "documents", "steps"):
        values = review[field]
        if field == "documents" and values == [] and review.get("documents_note"):
            continue
        if not isinstance(values, list) or not values or any(not isinstance(x, str) or not x.strip() for x in values):
            raise ValueError("Incomplete review")
    checked = review["reviewed_on"]
    if date.fromisoformat(checked) > datetime.now(ZoneInfo("Asia/Kolkata")).date():
        raise ValueError("Future review")
    evidence = {"validation": ENGINE, "title": review["title"], "state": "Bihar",
                "reviewed_on": checked, "documents_note": review.get("documents_note")}
    if review.get("locator"):
        evidence["locator"] = review["locator"]
    references = [source_reference(review["source"], review["department"], "scheme_detail",
                                   evidence, last_seen=checked)]
    for url in review.get("additional_sources", []):
        references.append(source_reference(url, None, "scheme_detail",
            {"validation": ENGINE, "reviewed_on": checked, "title": review["title"]}, last_seen=checked))
    # Preserve discovery attribution and the user-facing portal. Only reviewed fields become public facts.
    links = [r for r in candidate["source_references"] if r["url"] in (portal, DATASET)]
    if not any(r["url"] == portal and r["source_type"] == "scheme_portal" for r in links):
        raise ValueError("Missing original portal")
    result = dict(candidate, classification="VERIFIED_SCHEME", government_level=review.get("government_level", "state"),
                  geographic_scope_known=True, applicable_states=["Bihar"],
                  applicable_districts=review.get("districts", []), category=review["category"],
                  ministry=review["department"], description=review["description"],
                  benefits=review["benefits"], eligibility_evidence=review["eligibility"],
                  eligibility_conditions=[], eligibility_rule_groups=[], required_documents=review["documents"],
                  required_document_details=[], application_steps=review["steps"],
                  application_channel=review["channel"], application_window=None, application_deadline=None,
                  official_information_url=review["source"], official_application_url=review["application"],
                  last_verified_at=checked, freshness_at=checked, source_references=[*references, *links],
                  verification_method=None, analysis={"engine": ENGINE, "result": "source_reviewed"})
    if review.get("application_window"):
        result["application_window"] = dict(review["application_window"])
        result["application_deadline"] = review["application_window"]["closes_on"]
    if review.get("display_name"):
        # National renames keep the old Bihar listing searchable on the same ID.
        from scripts.normalize_catalogue import name_key
        result.update(canonical_name=review["display_name"], normalized_name=name_key(review["display_name"]),
                      alternate_names=list(dict.fromkeys([candidate["canonical_name"],
                                                         *candidate.get("alternate_names", [])])))
    result["content_hash"] = stable_content_hash(result)
    return result


def plan(reviews, existing):
    by_id = {r["canonical_id"]: r for r in existing}
    verified = [r for r in existing if r["classification"] == "VERIFIED_SCHEME"]
    writes, skipped = [], {}
    for review in reviews:
        candidate = by_id.get(review["id"])
        if not candidate or candidate["classification"] != "NEEDS_REVIEW":
            skipped[review["slug"]] = "missing_or_already_classified"
            continue
        row = reviewed_record(candidate, review)
        if any(is_duplicate(dict(row, canonical_name=name), verified + writes)
               for name in (row["canonical_name"], review["name"])):
            skipped[review["slug"]] = "duplicate"
            continue
        writes.append(row)
    return writes, skipped


def apply_reviews(db, reviews, refresh_documents=False):
    db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
    existing = [r[0] for r in db.execute(
        """SELECT record FROM jansahayak.normalized_schemes
           WHERE classification = 'VERIFIED_SCHEME' OR canonical_id = ANY(%s)""",
        ([r["id"] for r in reviews],)).fetchall()]
    writes, skipped = plan(reviews, existing)
    report = {"selected": [r["hf_import"]["slug"] for r in writes], "skipped": skipped}
    if refresh_documents:
        old = next((r for r in existing if r["canonical_id"] == DOC_ID), None)
        updated, status = document_update(old)
        report["document_followup"] = status
        if updated:
            writes.append(updated)
    if writes:
        stats = {"input_sightings": len(writes), "possible_duplicate_groups": list(skipped.values()).count("duplicate")}
        report["database"] = persist_records(writes, [], stats, db)
        if report["database"]["updated"] != len(writes):
            raise RuntimeError("Unexpected write count, rolling back")
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apply", action="store_true")
    parser.add_argument("--batch", choices=("initial", "remaining", "followup"), default="initial")
    args = parser.parse_args()
    reviews, leads = load_reviews(args.batch)
    writes, skipped = plan(reviews, leads)
    if skipped or len(writes) != len(reviews):
        raise ValueError("Review pack does not match directory")
    report = {"validated": len(writes), "dry_run": not args.apply}
    if args.apply:
        from catalogue_tls import connect, safe_reason
        try:
            with connect(os.environ["CATALOGUE_INGEST_URL"], timeout=10) as db:
                if db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
                    raise RuntimeError("Unexpected database role")
                report.update(apply_reviews(db, reviews, refresh_documents=args.batch == "followup"))
        except Exception as exc:
            raise SystemExit("Bihar review publication failed: " + safe_reason(exc)) from None
    print(json.dumps(report))


if __name__ == "__main__":
    main()
