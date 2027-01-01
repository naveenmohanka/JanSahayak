"""Match approved official directories and their PDFs to private HF research leads.

Fetch a directory once; search its actual labels and bounded PDF text locally.
Never query arbitrary search websites, invent URLs or approve a scheme.
"""
import argparse
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from zoneinfo import ZoneInfo
import json
import os
from pathlib import Path
import subprocess
from urllib.parse import urljoin, urlsplit

from scripts.autonomous_research import DocumentParser, SourceAccessError, pdf_document, read_official
from scripts.source_access import automation_block_reason
from scripts.source_title_index import TitleIndex, contains_title
from scripts.discovery_scope import scope_of
from scripts.import_hf_bihar import approved_candidate_source
from scripts.normalize_catalogue import persist_records, source_reference, stable_content_hash

CONFIG = Path(__file__).resolve().parents[1] / "data/official_source_directories.json"
MAX_DIRECTORIES = 12
MAX_PDFS = 16
MAX_MATCHES_PER_CANDIDATE = 3


def candidates_for_scope(records, scope):
    return [r for r in records if r.get("classification") in ("DISCOVERY_CANDIDATE", "NEEDS_REVIEW")
            and scope_of(r) == scope]


def pdf_batch(links, limit, today):
    """Rotate only reviewed links. A repeated scan on the same IST day is stable."""
    links = sorted(links)
    limit = max(0, min(MAX_PDFS, limit))
    if not limit or not links:
        return []
    pages = (len(links) + limit - 1) // limit
    start = (today.toordinal() % pages) * limit
    return links[start:start + limit]


def match_directory(seed, rows, read=read_official, read_pdf=None):
    read_pdf = read_pdf or (lambda url, allowed: pdf_document(url, allowed, discovery=True))
    scope, index = seed["scope"], seed["url"]
    allowed = lambda url: approved_candidate_source({"state_hint": scope}, url)
    if not allowed(index):
        raise SourceAccessError("unreviewed_source_scope")
    titles = TitleIndex(rows)
    matches = defaultdict(dict)
    stats = Counter()
    if seed.get("kind", "directory") == "pdf":
        if not urlsplit(index).path.lower().endswith(".pdf"):
            raise ValueError("Expected reviewed PDF seed")
        final, pages = read_pdf(index, allowed)
        if final != index:
            raise ValueError("Unexpected PDF seed redirect")
        stats["pdfs_read"] = 1
        match_pdf_pages(index, index, pages, titles, matches)
        return dict(matches), dict(stats)
    if seed.get("kind", "directory") != "directory":
        raise ValueError("Unknown source seed kind")
    final, mime, charset, body = read(index, allowed)
    if final != index or mime not in ("text/html", "application/xhtml+xml"):
        raise ValueError("Unexpected directory response")
    from scripts.tamil_nadu_scholarships import SOURCE as TN_DCE_SOURCE, match_rows
    if index == TN_DCE_SOURCE:
        found = match_rows(body.decode(charset, errors="replace"), rows)
        return found, {"owned_row_matches": len(found)}
    doc = DocumentParser()
    doc.feed(body.decode(charset, errors="replace"))
    doc.close()
    pdfs = set()
    for label, href, _ in doc.links:
        try:
            url = urljoin(index, href)
        except ValueError:
            continue
        if url == index or urlsplit(url).hostname != urlsplit(index).hostname or not allowed(url):
            continue
        is_pdf = urlsplit(url).path.lower().endswith(".pdf")
        if is_pdf:
            prefix = seed.get("pdf_path_prefix")
            if prefix and urlsplit(url).path.startswith(prefix):
                pdfs.add(url)
        elif urlsplit(url).path != "/schemes/":
            for identifier in titles.match(label):
                matches[identifier][url] = {"directory": index, "match": "exact_link_title"}
    stats["pdf_links"] = len(pdfs)
    def read_one(url):
        try:
            actual, pages = read_pdf(url, allowed)
            if actual != url:
                return url, None
            return url, pages
        except (OSError, ValueError, EOFError, subprocess.SubprocessError):
            return url, None

    # CPU-bound OCR can overlap bounded fetches. The shared per-host throttle
    # remains active; only two documents are processed at a time.
    batch = pdf_batch(pdfs, int(seed.get("max_pdfs", 0)), datetime.now(ZoneInfo("Asia/Kolkata")).date())
    stats["pdfs_selected"] = len(batch)
    with ThreadPoolExecutor(max_workers=2) as pool:
        for url, pages in pool.map(read_one, batch):
            if pages is None:
                stats["pdfs_failed"] += 1
                continue
            stats["pdfs_read"] += 1
            match_pdf_pages(index, url, pages, titles, matches)
    return {k: v for k, v in matches.items() if v}, dict(stats)


def match_pdf_pages(index, url, pages, titles, matches):
    for number, page in enumerate(pages, 1):
        for identifier in titles.match(page):
            matches[identifier].setdefault(url, {"directory": index,
                "match": "exact_pdf_title", "page": number})


def attach_matches(rows, matches):
    changes = []
    today = datetime.now(timezone.utc).date().isoformat()
    for original in rows:
        found = matches.get(original["canonical_id"], {})
        refs = list(original.get("source_references", []))
        known = {r["url"] for r in refs}
        additions = 0
        for url, evidence in sorted(found.items()):
            if url in known or additions >= MAX_MATCHES_PER_CANDIDATE:
                continue
            if not approved_candidate_source({"state_hint": scope_of(original)}, url):
                continue
            publisher = ("District Industries Centre, Government of Puducherry"
                         if urlsplit(url).hostname == "dic.py.gov.in" else "Official government directory")
            ref = source_reference(url, publisher, "scheme_detail",
                                   {**evidence, "verification": "research_lead_only"}, last_seen=today)
            if ref:
                refs.append(ref)
                additions += 1
        if additions:
            record = {**original, "source_references": refs}
            record["content_hash"] = stable_content_hash(record)
            changes.append(record)
    return changes


def match_outcomes(before, matches, changes):
    """Measure progress against the same snapshot used to attach links."""
    from scripts.candidate_research import candidate_urls
    updated, first = Counter(), Counter()
    changed = {row["canonical_id"]: row for row in changes}
    known_only = 0
    for row in before:
        key = row["canonical_id"]
        found = matches.get(key)
        if not found:
            continue
        known = {ref["url"] for ref in row.get("source_references", [])}
        if set(found) <= known:
            known_only += 1
        if key in changed:
            scope = scope_of(row) or "unknown"
            updated[scope] += 1
            if not candidate_urls(row) and candidate_urls(changed[key]):
                first[scope] += 1
    return {"matched_with_only_known_links": known_only,
            "records_updated_by_scope": dict(updated),
            "newly_source_ready": sum(first.values()),
            "newly_source_ready_by_scope": dict(first)}


def run(db=None, seeds=None, dry_records=None):
    if seeds is None:
        config = json.loads(CONFIG.read_text())
        if config.get("schema_version") != 1:
            raise ValueError("Invalid directory registry")
        seeds = config["directories"]
    if len(seeds) > MAX_DIRECTORIES:
        raise ValueError("Directory budget exceeded")
    if db is not None and db.execute("SELECT current_user").fetchone()[0] != "catalogue_ingest":
        raise ValueError("Unexpected database role")
    rows = dry_records if db is None else [r[0] for r in db.execute(
        "SELECT record FROM jansahayak.normalized_schemes WHERE record ? 'hf_import' OR record ? 'bihar_dbt_import'").fetchall()]
    if db is not None:
        db.commit()
    # Count blocked hosts without making network requests to them; prioritize the
    # next source permission reviews by how many leads each could unlock.
    blocked = Counter()
    held = Counter()
    source_ready = Counter()
    needs_link = []
    from scripts.candidate_research import candidate_urls
    for row in rows:
        if row.get("classification") == "VERIFIED_SCHEME" or not row.get("hf_import"):
            continue
        metadata = row["hf_import"]
        scope = metadata.get("state_hint", "Bihar")
        if candidate_urls(row):
            source_ready[scope] += 1
        else:
            needs_link.append(row)
            hint = metadata.get("application_url_hint") or ""
            try:
                host = urlsplit(hint).hostname
            except ValueError:
                host = None
            if host:
                if automation_block_reason(hint):
                    held[(scope, host)] += 1
                else:
                    blocked[(scope, host)] += 1
    combined = defaultdict(dict)
    report = {"directories": [], "matched_candidates": 0, "records_updated": 0, "new_verified": 0,
              "already_source_ready_by_scope": dict(source_ready),
              "priority_unreviewed_hosts": [{"scope": s, "host": h, "leads": n}
                                            for (s,h),n in blocked.most_common(25)],
              "explicit_policy_holds": [{"scope": s, "host": h, "leads": n}
                                        for (s,h),n in held.most_common(25)]}
    # Exact reviewed grid-to-HF record-ID matches are research leads, not
    # claims of identity, eligibility or current availability.
    from scripts.mp_scheme_evidence import directory_detail_url
    mp_matches = 0
    for row in candidates_for_scope(rows, "Madhya Pradesh"):
        url = directory_detail_url(row.get("hf_import"))
        if url:
            combined[row["canonical_id"]][url] = {
                "directory": "https://cmhelpline.mp.gov.in/KnowYourEntitleGrid.aspx?pointvalue=1&status=ByText",
                "match": "official_record_id",
            }
            mp_matches += 1
    report["reviewed_mp_directory_matches"] = mp_matches
    for seed in seeds:
        try:
            found, stats = match_directory(seed, candidates_for_scope(rows, seed["scope"]))
            for identifier, links in found.items():
                combined[identifier].update(links)
            report["directories"].append({"scope": seed["scope"], "url": seed["url"],
                                          "matches": len(found), **stats})
        except (OSError, ValueError, EOFError, subprocess.SubprocessError) as error:
            report["directories"].append({"scope": seed["scope"], "url": seed["url"],
                                          "matches": 0, "failure": type(error).__name__,
                                          "failure_reason": error.code if isinstance(error, SourceAccessError)
                                          else "policy_or_redirect_denied" if isinstance(error, PermissionError)
                                          else "source_unavailable_or_invalid"})
    # Search the reviewed official detail URLs as well as directory pages.
    from scripts.reviewed_source_search import search as search_reviewed
    detail_matches, detail_stats = search_reviewed(rows)
    for identifier, links in detail_matches.items():
        combined[identifier].update(links)
    report["reviewed_detail_search"] = detail_stats
    if os.getenv("SCHEME_WEB_SEARCH_ENABLED") == "true":
        from scripts.official_web_search import discover
        # Spend the existing daily allowance only where permitted links are
        # still missing after both the directory scan and the detail search.
        remaining = [r for r in needs_link if r["canonical_id"] not in combined]
        web_matches, web_report = discover(remaining)
        web_report["leads_without_permitted_link"] = len(remaining)
        for identifier, links in web_matches.items():
            combined[identifier].update(links)
        report["web_search"] = web_report
    report["matched_candidates"] = len(combined)
    if db is not None:
        db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
        # Re-read under writer lock: never overwrite a concurrently verified record.
        fresh = [r[0] for r in db.execute(
            """SELECT record FROM jansahayak.normalized_schemes WHERE canonical_id = ANY(%s)
               AND classification IN ('DISCOVERY_CANDIDATE','NEEDS_REVIEW')""", (list(combined),)).fetchall()]
        changes = attach_matches(fresh, combined)
        if changes:
            persist_records(changes, [], {"input_sightings": len(changes),
                            "possible_duplicate_groups": 0, "source_failures_by_type": {}}, db)
        db.commit()
    else:
        fresh = rows
        changes = attach_matches(fresh, combined)
    report.update(match_outcomes(fresh, combined, changes))
    report["records_updated"] = len(changes)
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--csv")
    parser.add_argument("--apply", action="store_true")
    parser.add_argument("--out", type=Path)
    args = parser.parse_args()
    if args.apply:
        from catalogue_tls import connect, safe_reason
        try:
            with connect(os.environ["CATALOGUE_INGEST_URL"], timeout=10) as db:
                report = run(db)
        except Exception as exc:
            raise SystemExit("Source finder failed: " + safe_reason(exc)) from None
    else:
        from scripts.hf_national_catalogue import national_leads
        from scripts.import_hf_bihar import load_csv
        report = run(dry_records=national_leads(load_csv(args.csv)))
    if args.out:
        args.out.write_text(json.dumps(report, indent=2) + "\n")
    print(json.dumps(report))


if __name__ == "__main__":
    main()
