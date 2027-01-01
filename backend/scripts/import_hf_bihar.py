"""Stage Bihar candidates from a pinned SmartDuke snapshot. No myScheme requests."""
import argparse
import csv
import hashlib
import io
import json
import os
import re
from datetime import datetime, timezone
from pathlib import Path
from urllib.parse import urlsplit
from urllib.request import HTTPRedirectHandler, build_opener

from scripts.candidate_research import text_key, permitted_url
from scripts.normalize_catalogue import normalize_catalogue, persist_records, stable_content_hash, source_reference
from scripts.enrich_catalogue import _trusted_https

ROOT = Path(__file__).resolve().parents[1]
DATASET = "https://huggingface.co/datasets/smartduketech/indian-government-schemes-2025"
REVISION = "a1bbf7b20778f4e82ed35e09b187bf4fd86a1a29"
CSV_URL = f"{DATASET}/resolve/{REVISION}/Schemes.csv"
SHA256 = "31605736a693fb638cbb722d8a36f95ee46ddd13ce7ecc970a401ee4c3fd739e"
POLICY = ROOT / "data/hf_bihar_source_policy.json"
MAX_BYTES = 32 * 1024 * 1024
FIELDS = ("description", "benefits", "eligibility_text", "documents_required", "application_process")
FIELD_MAP = {"description": "description", "benefits": "benefits",
             "eligibility_text": "eligibility", "documents_required": "documents",
             "application_process": "application_steps"}


def load_policy(path=POLICY):
    policy = json.loads(Path(path).read_text(encoding="utf-8"))
    if policy.get("schema_version") != 1 or not isinstance(policy.get("sources"), dict):
        raise ValueError("Invalid HF Bihar source policy")
    return policy["sources"]


def approved_source(url, sources=None):
    """Only reviewed exact hosts; the existing network worker also checks robots and TLS."""
    from datetime import date
    if not isinstance(url, str) or not _trusted_https(url) or not permitted_url(url):
        return False
    host = (urlsplit(url).hostname or "").casefold()
    sources = load_policy() if sources is None else sources
    entry = sources.get(host)
    if not isinstance(entry, dict) or entry.get("status") != "approved":
        return False
    try:
        parsed = urlsplit(url)
        # Query URLs remain blocked by default. Only explicit, reviewed exact
        # scheme-detail GET URLs may pass, never a general query pattern.
        exact = entry.get("exact_urls")
        if (parsed.fragment or (exact is not None and
                (not isinstance(exact, list) or url not in exact)) or
                (parsed.query and exact is None)):
            return False
        evidence = urlsplit(entry["evidence_url"])
        reviewed = date.fromisoformat(entry["reviewed_on"])
        prefixes = entry["path_prefixes"]
        path = urlsplit(url).path
        return (evidence.scheme == "https" and bool(evidence.hostname)
                and not evidence.username and not evidence.password and reviewed <= date.today()
                and isinstance(prefixes, list) and bool(prefixes)
                and all(isinstance(p, str) and p.startswith("/") for p in prefixes)
                and any(path == p or (p.endswith("/") and path.startswith(p)) for p in prefixes)
                and not re.search(r"[\\%]", path)
                and not any(part in (".", "..") for part in path.split("/")))
    except (KeyError, ValueError, TypeError):
        return False


class DatasetRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        # HF may redirect to its storage CDN. Never permit an insecure redirect.
        target = urlsplit(newurl)
        if target.scheme != "https" or target.username or target.password:
            raise ValueError("Unsafe dataset redirect")
        return super().redirect_request(req, fp, code, msg, headers, newurl)


def load_csv(path=None):
    if path:
        with Path(path).open("rb") as stream:
            raw = stream.read(MAX_BYTES + 1)
    else:
        with build_opener(DatasetRedirect()).open(CSV_URL, timeout=45) as stream:
            raw = stream.read(MAX_BYTES + 1)
    if len(raw) > MAX_BYTES or hashlib.sha256(raw).hexdigest() != SHA256:
        raise ValueError("Dataset size or pinned SHA-256 mismatch")
    reader = csv.DictReader(io.StringIO(raw.decode("utf-8-sig"), newline=""))
    required = {"slug", "name", "state", "official_url", "apply_url", *FIELDS}
    if not required.issubset(reader.fieldnames or []):
        raise ValueError("Dataset columns missing")
    return list(reader)


def bihar_rows(rows):
    selected, slugs = [], set()
    for row in rows:
        # Central schemes are not assumed to have Bihar-specific scope.
        state = (row.get("state") or "").strip()
        if state.casefold() != "bihar":
            continue
        slug, name = (row.get("slug") or "").strip(), (row.get("name") or "").strip()
        if not re.fullmatch(r"[a-z0-9][a-z0-9_-]{0,150}", slug) or not name or slug in slugs:
            raise ValueError("Invalid or duplicate Bihar slug")
        slugs.add(slug)
        selected.append(row)
    return sorted(selected, key=lambda r: r["slug"])


def scheme_portal_url(raw, slug):
    """A user-facing link only. Never fetch myScheme automatically."""
    try:
        parsed = urlsplit(raw)
        if (parsed.scheme == "https" and parsed.netloc in ("www.myscheme.gov.in", "myscheme.gov.in")
                and parsed.path.rstrip("/") == "/schemes/" + slug
                and not parsed.query and not parsed.fragment
                and re.fullmatch(r"[a-z0-9][a-z0-9_-]{0,150}", slug)):
            return raw
    except (TypeError, ValueError):
        pass
    return None


def build_records(rows, sources=None):
    sources = load_policy() if sources is None else sources
    candidates = []
    metadata = {}
    for row in rows:
        slug = row["slug"].strip()
        url = (row.get("apply_url") or "").strip()
        usable = url if approved_source(url, sources) else None
        candidates.append((DATASET, {"source_id": slug, "name": row["name"],
            "listed_url": usable or DATASET, "department": row.get("department"),
            "category": row.get("category"), "review_status": "needs_review"}))
        metadata[slug] = {"dataset": DATASET, "revision": REVISION, "sha256": SHA256,
            "license": "CC BY 4.0 (as declared by SmartDuke Technologies)",
            "attribution": "SmartDuke Technologies, Indian Government Schemes 2025",
            "original_url": row.get("official_url"), "application_url_hint": url or None,
            "scraped_at": row.get("scraped_at"),
            "claims": {field: (row.get(field) or "")[:12000] for field in FIELDS}}
    records, _, stats = normalize_catalogue(candidates, [], {"aliases": []})
    for record in records:
        ref = next(ref for ref in record["source_references"] if ref["url"] == DATASET)
        slug = ref["evidence"]["source_id"]
        record["hf_import"] = {"slug": slug, **metadata[slug]}
        # HF is discovery evidence only. Official scope and facts require worker validation.
        portal = scheme_portal_url(metadata[slug].get("original_url"), slug)
        if portal:
            ref = source_reference(portal, "myScheme", "scheme_portal",
                {"dataset": DATASET, "revision": REVISION, "verification": "link_from_dataset"})
            record["source_references"].append(ref)
        if not record["official_information_url"] or record["official_information_url"] == DATASET:
            record["official_information_url"] = portal
        record["classification"] = "NEEDS_REVIEW"
        record["content_hash"] = stable_content_hash(record)
    return records, stats


def dataset_scope(value):
    """The dataset scope is a research hint, not verified geographic evidence."""
    from scripts.autonomous_validation import STATES
    key = (value or "").strip().casefold()
    key = key.replace(" & ", " and ")
    if key == "central":
        return "Central"
    if key in STATES:
        return key.title()
    return None


def approved_candidate_source(metadata, url):
    state = metadata.get("state_hint", "Bihar")
    if state == "Puducherry" and isinstance(url, str):
        from scripts.dic_sections import COMPONENTS
        # Scope-only policy checks may enumerate the exact pages. A dataset
        # application hint alone cannot attach a page to another component.
        if url in COMPONENTS and "slug" in metadata and not any(
                slug == metadata["slug"] for slug, _, _ in COMPONENTS[url]):
            return False
    if state == "Bihar":
        return approved_source(url)
    # Only explicitly configured states may have a source approval policy.
    if state == "Gujarat":
        return approved_source(url, load_policy(ROOT / "data/hf_gujarat_source_policy.json"))
    if dataset_scope(state) != state:
        return False
    policy = json.loads((ROOT / "data/hf_national_source_policy.json").read_text(encoding="utf-8"))
    if policy.get("schema_version") != 1 or not isinstance(policy.get("scopes"), dict):
        raise ValueError("Invalid national HF source policy")
    return approved_source(url, policy["scopes"].get(state, {}))


def compare_claims(metadata, document):
    """Exact text support is a hint, never a verification decision."""
    text = " ".join(str(document.get("text") or "").casefold().split())
    result = {}
    for field, value in (metadata.get("claims") or {}).items():
        claim = " ".join(str(value).casefold().split())
        result[FIELD_MAP[field]] = ("missing" if not claim else
                                    "text_present" if claim in text else "not_exactly_matched")
    return result


def exclude_existing(records, existing):
    from collections import defaultdict
    names = defaultdict(set)
    verified = {item["canonical_id"] for item in existing if item.get("classification") == "VERIFIED_SCHEME"}
    for item in existing:
        for name in [item.get("canonical_name", ""), *item.get("alternate_names", [])]:
            if name:
                names[text_key(name)].add(item["canonical_id"])
    kept, skipped = [], []
    for record in records:
        other = names[text_key(record["canonical_name"])] - {record["canonical_id"]}
        if record["canonical_id"] in verified:
            skipped.append({"canonical_id": record["canonical_id"], "reason": "already_verified"})
        elif other:
            skipped.append({"canonical_id": record["canonical_id"], "possible_matches": sorted(other)})
        else:
            kept.append(record)
    return kept, skipped


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--csv", type=Path, help="Use a local copy of the exact pinned CSV")
    parser.add_argument("--limit", type=int, default=100, choices=range(1, 101), metavar="1..100")
    parser.add_argument("--offset", type=int, default=0)
    parser.add_argument("--apply", action="store_true", help="Write candidates to the configured catalogue")
    args = parser.parse_args()
    if args.offset < 0:
        parser.error("offset must be nonnegative")
    selected = bihar_rows(load_csv(args.csv))
    records, _ = build_records(selected[args.offset:args.offset + args.limit])
    report = {"bihar_records": len(selected), "batch": len(records),
              "with_reviewed_source": sum(approved_source(r.get("official_information_url")) for r in records),
              "with_portal_link": sum(bool(scheme_portal_url(r["hf_import"].get("original_url"), r["hf_import"]["slug"])) for r in records),
              "dry_run": not args.apply}
    if args.apply:
        from catalogue_tls import connect
        dsn = os.environ.get("CATALOGUE_INGEST_URL")
        if not dsn:
            raise SystemExit("CATALOGUE_INGEST_URL is required with --apply")
        with connect(dsn, timeout=10) as db:
            # Serialize the duplicate check with other catalogue writers.
            db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
            existing = [r[0] for r in db.execute(
                "SELECT record FROM jansahayak.normalized_schemes").fetchall()]
            records, skipped = exclude_existing(records, existing)
            report["possible_duplicates_skipped"] = len(skipped)
            if records:
                report["database"] = persist_records(records, [], {
                    "input_sightings": len(records), "possible_duplicate_groups": len(skipped),
                    "source_failures_by_type": {}}, db)
    print(json.dumps(report, ensure_ascii=False))


if __name__ == "__main__":
    main()
