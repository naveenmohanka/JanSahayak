"""Repeatable, pinned HF lead staging and reviewed state-scheme publication."""
import argparse
import json
import os
import re
from collections import Counter, defaultdict
from datetime import date
from zoneinfo import ZoneInfo
from datetime import datetime

from scripts.candidate_research import candidate_urls, text_key, is_placeholder
from scripts.enrich_catalogue import _trusted_https
from scripts.import_hf_bihar import (ROOT, DATASET, REVISION, SHA256, build_records,
    load_csv, scheme_portal_url)
from scripts.normalize_catalogue import persist_records, source_reference, stable_content_hash

ENGINE = "state-reviewed-v1"
# A state must have a reviewed configuration before production import.
STATES = {"Gujarat": "gujarat"}
DATA = ROOT / "data"


def state_rows(rows, state):
    if state not in STATES:
        raise ValueError("Unconfigured state")
    selected, seen = [], set()
    for row in rows:
        if (row.get("state") or "").strip().casefold() != state.casefold():
            continue
        slug, name = (row.get("slug") or "").strip(), (row.get("name") or "").strip()
        if not re.fullmatch(r"[a-z0-9][a-z0-9_-]{0,150}", slug) or not name or slug in seen:
            raise ValueError("Invalid or duplicate dataset identity")
        seen.add(slug)
        selected.append(row)
    return sorted(selected, key=lambda r: r["slug"])


def leads_for(rows, state):
    records, _ = build_records(state_rows(rows, state), sources={})
    for record in records:
        record["hf_import"]["state_hint"] = state
        record["content_hash"] = stable_content_hash(record)
    return records


def names(row):
    return {text_key(name) for name in [row["canonical_name"], *row.get("alternate_names", [])] if name}


def could_overlap(row, state):
    scope = {s.casefold() for s in row.get("applicable_states", [])}
    # Only independently verified disjoint scope is sufficient to exclude a match.
    return (row.get("classification") != "VERIFIED_SCHEME" or
            not row.get("geographic_scope_known") or not scope or
            "all" in scope or state.casefold() in scope)


def stage_plan(leads, existing, state):
    by_id = {r["canonical_id"] for r in existing}
    index = defaultdict(set)
    for row in existing:
        if could_overlap(row, state):
            for name in names(row):
                index[name].add(row["canonical_id"])
    kept, skipped = [], {}
    for row in leads:
        slug, key = row["hf_import"]["slug"], row["canonical_id"]
        matches = set().union(*(index[name] for name in names(row))) - {key}
        if key in by_id:
            skipped[slug] = "already_staged"
        elif matches:
            skipped[slug] = "possible_duplicate"
        else:
            kept.append(row)
            for name in names(row):
                index[name].add(key)
    return kept, skipped


def load_pack(state):
    pack = json.loads((DATA / f"hf_{STATES[state]}_reviews.json").read_text(encoding="utf-8"))
    if (pack["dataset"], pack["revision"], pack["sha256"], pack["state"]) != (
            DATASET, REVISION, SHA256, state):
        raise ValueError("Review pack identity mismatch")
    reviews = pack["reviews"]
    if not reviews or len({r["slug"] for r in reviews}) != len(reviews):
        raise ValueError("Empty or duplicate reviews")
    return reviews


def reviewed_record(candidate, review, state):
    metadata = candidate["hf_import"]
    slug, source = review["slug"], review["source"]
    if ((metadata["slug"], metadata["dataset"], metadata["revision"], metadata["sha256"],
         metadata.get("state_hint")) != (slug, DATASET, REVISION, SHA256, state)
            or candidate["canonical_name"] != review["name"]
            or candidate["canonical_id"] != review["id"]
            or candidate["classification"] != "NEEDS_REVIEW"):
        raise ValueError("Review identity mismatch")
    if not _trusted_https(source) or not _trusted_https(review.get("application") or source):
        raise ValueError("Untrusted official link")
    from scripts.source_access import automation_block_reason
    if automation_block_reason(source) or (review.get("application") and automation_block_reason(review["application"])):
        raise ValueError("Restricted evidence URL")
    checked = review["reviewed_on"]
    if date.fromisoformat(checked) > datetime.now(ZoneInfo("Asia/Kolkata")).date():
        raise ValueError("Future review")
    for field in ("title", "description", "department", "category"):
        if not isinstance(review[field], str) or not review[field].strip():
            raise ValueError("Incomplete review")
    for field in ("benefits", "eligibility", "steps", "documents"):
        values = review[field]
        if not isinstance(values, list) or any(not isinstance(v, str) or not v.strip() for v in values):
            raise ValueError("Invalid review field")
        if not values and (field != "documents" or not review.get("documents_note")):
            raise ValueError("Missing review field")
    if review["channel"] not in ("online", "offline"):
        raise ValueError("Invalid application guidance")
    portal = scheme_portal_url(metadata["original_url"], slug)
    if not portal:
        raise ValueError("Missing dataset portal identity")
    links = [r for r in candidate["source_references"] if r["url"] in (portal, DATASET)]
    if {r["url"] for r in links} != {portal, DATASET}:
        raise ValueError("Missing attribution")
    evidence = dict(validation=ENGINE, title=review["title"], state=state, reviewed_on=checked,
                    documents_note=review.get("documents_note"), locator=review["locator"])
    refs = [source_reference(source, review["department"], "scheme_detail", evidence, last_seen=checked)]
    for url in review.get("additional_sources", []):
        if not _trusted_https(url) or automation_block_reason(url):
            raise ValueError("Untrusted supplementary source")
        refs.append(source_reference(url, review["department"], "scheme_detail", evidence, last_seen=checked))
    row = dict(candidate, classification="VERIFIED_SCHEME", government_level="state",
               applicable_states=[state], applicable_districts=review.get("districts", []),
               geographic_scope_known=True, ministry=review["department"], category=review["category"],
               description=review["description"], benefits=review["benefits"],
               eligibility_evidence=review["eligibility"], eligibility_conditions=[],
               eligibility_rule_groups=[], required_documents=review["documents"],
               required_document_details=[], application_steps=review["steps"],
               application_channel=review["channel"], application_window=None, application_deadline=None,
               official_information_url=source, official_application_url=review.get("application"),
               source_references=refs + links, verification_method=None,
               last_verified_at=checked, freshness_at=checked,
               analysis={"engine": ENGINE, "result": "source_reviewed"})
    row["alternate_names"] = list(dict.fromkeys([*candidate.get("alternate_names", []), *review.get("aliases", [])]))
    row["content_hash"] = stable_content_hash(row)
    return row


def review_plan(reviews, existing, state):
    by_id = {r["canonical_id"]: r for r in existing}
    verified = [r for r in existing if r["classification"] == "VERIFIED_SCHEME"]
    writes, skipped = [], {}
    for review in reviews:
        candidate = by_id.get(review["id"])
        if not candidate or candidate["classification"] != "NEEDS_REVIEW":
            skipped[review["slug"]] = "missing_or_already_classified"
            continue
        row = reviewed_record(candidate, review, state)
        # Exact normalized names and reviewed aliases only. No fuzzy auto-merges.
        if any(names(row) & names(other) and could_overlap(other, state)
               for other in verified + writes if other["canonical_id"] != row["canonical_id"]):
            skipped[review["slug"]] = "possible_duplicate"
            continue
        writes.append(row)
    return writes, skipped


def coverage(leads, existing, state):
    """Account for every pinned lead using the actual autonomous source gate.

    This is a gate audit, not an AI or live application-status verification.
    Application-window evidence is deliberately counted separately.
    """
    by_id = {r["canonical_id"]: r for r in existing}
    index = defaultdict(set)
    for row in existing:
        if row["classification"] == "VERIFIED_SCHEME" and could_overlap(row, state):
            for name in names(row):
                index[name].add(row["canonical_id"])
    counts = Counter()
    pending = {}
    windows = Counter()
    engines = Counter()
    for lead in leads:
        slug, key = lead["hf_import"]["slug"], lead["canonical_id"]
        row = by_id.get(key)
        if row and row["classification"] == "VERIFIED_SCHEME":
            counts["verified"] += 1
            windows["evidence_present" if row.get("application_window") else "evidence_missing"] += 1
            engines[(row.get("analysis") or {}).get("engine") or "other"] += 1
            continue
        matches = set().union(*(index[name] for name in names(row or lead))) - {key}
        if matches:
            reason = "possible_duplicate_of_verified"
        elif row is None:
            reason = "not_staged"
        elif row["classification"] != "NEEDS_REVIEW":
            reason = "other_classification"
        elif is_placeholder(row):
            reason = "placeholder_title"
        elif not candidate_urls(row):
            reason = "no_permitted_source"
        else:
            reason = "source_gate_passed"
        counts[reason] += 1
        pending[slug] = {"reason": reason, **({"matches": sorted(matches)} if matches else {})}
    return {"total": len(leads), "counts": dict(counts), "window_evidence": dict(windows),
            "verified_engines": dict(engines), "pending": pending}


def apply(db, leads, reviews, state):
    if db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
        raise RuntimeError("Unexpected database role")
    db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
    existing = [r[0] for r in db.execute("SELECT record FROM jansahayak.normalized_schemes").fetchall()]
    staged, skips = stage_plan(leads, existing, state)
    report = {"state": state, "dataset_leads": len(leads), "staging_skips": dict(Counter(skips.values())),
              "staged": 0}
    if staged:
        stats = {"input_sightings": len(staged), "possible_duplicate_groups": list(skips.values()).count("possible_duplicate")}
        result = persist_records(staged, [], stats, db)
        if result["created"] != len(staged) or result["updated"]:
            raise RuntimeError("Unexpected staging writes")
        report["staged"] = result["created"]
    writes, skipped = review_plan(reviews, existing + staged, state)
    if writes:
        result = persist_records(writes, [], {"input_sightings": len(writes), "possible_duplicate_groups": 0}, db)
        if result["updated"] != len(writes) or result["created"]:
            raise RuntimeError("Unexpected review writes")
    report.update(published=len(writes), published_slugs=[r["hf_import"]["slug"] for r in writes],
                  review_skips=skipped, coverage=coverage(leads, existing + staged + writes, state), possible_duplicate_slugs=[s for s, reason in skips.items() if reason == "possible_duplicate"])
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--state", choices=STATES, required=True)
    parser.add_argument("--csv")
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    leads = leads_for(load_csv(args.csv), args.state)
    reviews = load_pack(args.state)
    writes, skipped = review_plan(reviews, leads, args.state)
    if skipped or len(writes) != len(reviews):
        raise ValueError("Review pack does not match pinned leads")
    if args.apply:
        from catalogue_tls import connect, safe_reason
        try:
            with connect(os.environ["CATALOGUE_INGEST_URL"], timeout=10) as db:
                report = apply(db, leads, reviews, args.state)
        except Exception as exc:
            raise SystemExit("State catalogue publication failed: " + safe_reason(exc)) from None
    else:
        report = {"state": args.state, "dataset_leads": len(leads), "validated_reviews": len(writes), "dry_run": True, "coverage": coverage(leads, leads + writes, args.state)}
    print(json.dumps(report, ensure_ascii=False))


if __name__ == "__main__":
    main()
