"""Search already approved official detail URLs for exact HF titles.

No URLs are guessed. Each fetch rechecks the existing source and robots policy.
The daily rotation bounds requests and covers every configured detail URL.
"""
import json
import subprocess
from collections import defaultdict
from datetime import date
from pathlib import Path
from datetime import datetime
from zoneinfo import ZoneInfo

from scripts.autonomous_research import research
from scripts import dic_sections
from scripts.candidate_research import text_key
from scripts.import_hf_bihar import approved_candidate_source
from scripts.source_title_index import TitleIndex
from scripts.discovery_scope import scope_of

POLICY = Path(__file__).resolve().parents[1] / "data/hf_national_source_policy.json"
DAILY_URL_LIMIT = 40


def reviewed_urls(policy):
    return sorted({(scope, url)
                   for scope, hosts in policy.get("scopes", {}).items()
                   for entry in hosts.values() if entry.get("status") == "approved"
                   for url in entry.get("exact_urls", [])
                   if approved_candidate_source({"state_hint": scope}, url)})


def daily_slice(urls, today, limit=DAILY_URL_LIMIT):
    """Advance by the number actually fetched. Wrap without repeats in a day."""
    if not urls or limit <= 0:
        return []
    if len(urls) <= limit:
        return urls[:]
    start = (today.toordinal() * limit) % len(urls)
    batch = urls[start:start + limit]
    return batch + urls[:limit - len(batch)]


def select_urls(active, priority, today):
    """Keep room for ordinary pages even when the priority list overflows."""
    fast = [item for item in active if item in priority]
    regular = [item for item in active if item not in priority]
    fast_slots = min(len(fast), max(DAILY_URL_LIMIT // 2, DAILY_URL_LIMIT - len(regular)))
    return (daily_slice(fast, today, fast_slots)
            + daily_slice(regular, today, DAILY_URL_LIMIT - fast_slots))


def priority_urls(policy):
    """Only prioritize URLs already covered by an approved exact-URL policy."""
    return {(scope, url)
            for scope, hosts in policy.get("scopes", {}).items()
            for entry in hosts.values() if entry.get("status") == "approved"
            for url in entry.get("priority_exact_urls", [])
            if url in entry.get("exact_urls", [])}


def pending_components(aliases, rows):
    """Once attached, return a component to normal rotation on the next run."""
    by_name = defaultdict(list)
    for entry in aliases:
        if "page_title" in entry:
            by_name[entry["scope"], text_key(entry["canonical_name"])].append(entry["url"])
    scopes = {scope for scope, _ in by_name}
    pending = set()
    for row in rows:
        scope = scope_of(row)
        if scope not in scopes or row.get("classification") == "VERIFIED_SCHEME":
            continue
        for url in by_name.get((scope, text_key(row["canonical_name"])), ()):
            if not any(ref.get("url") == url for ref in row.get("source_references", [])):
                pending.add((scope, url))
    return pending


def search(rows, *, today=None, policy=None, read=research):
    today = today or datetime.now(ZoneInfo("Asia/Kolkata")).date()
    use_bihar_policy = policy is None
    policy = policy if policy is not None else json.loads(POLICY.read_text(encoding="utf-8"))
    indexes = {}
    urls = reviewed_urls(policy)
    if use_bihar_policy:
        # Bihar's separate policy may contain explicitly reviewed exact detail URLs.
        from scripts.import_hf_bihar import load_policy
        urls = sorted(set(urls) | {("Bihar", url)
            for entry in load_policy().values() if entry.get("status") == "approved"
            for url in entry.get("exact_urls", [])
            if url != "https://dbt.bihar.gov.in/wp/SchemeList.aspx"
            and approved_candidate_source({"state_hint": "Bihar"}, url)})
    for scope in {scope for scope, _ in urls}:
        leads = [row for row in rows if scope_of(row) == scope
                 and row.get("classification") != "VERIFIED_SCHEME"]
        if leads:
            indexes[scope] = TitleIndex(leads)
    matches = defaultdict(dict)
    stats = {"checked": 0, "failed": 0}
    pending = dic_sections.pending(rows)
    active = [(scope, url) for scope, url in urls if scope in indexes
              and (url not in dic_sections.PAGES or (scope, url) in pending)]
    # Newly reviewed identity aliases should get a prompt first pass while
    # retaining the same total request ceiling for the rotating scan.
    from scripts.reviewed_source_identity import entries
    aliases = entries()
    bound = {(e["scope"], e["url"]) for e in aliases if "page_title" in e}
    priority = {(e["scope"], e["url"]) for e in aliases} - bound
    priority.update(pending_components(aliases, rows))
    priority.update(pending)
    priority.update(priority_urls(policy))
    for scope, url in select_urls(active, priority, today):
        allowed = lambda target: approved_candidate_source({"state_hint": scope}, target)
        try:
            doc = read(url, allowed_url=allowed)
            if doc["url"] != url:
                raise ValueError("Unexpected redirect")
            stats["checked"] += 1
            from scripts.reviewed_source_identity import matching_candidates
            scoped_rows = [row for row in rows
                           if scope_of(row) == scope
                           and row.get("classification") != "VERIFIED_SCHEME"]
            if url in dic_sections.PAGES:
                for row in scoped_rows:
                    label = dic_sections.row_label(row, url)
                    if label and label in doc.get("section_titles", []):
                        matches[row["canonical_id"]][url] = {
                            "directory": url, "match": "exact_detail_title", "section": label}
                continue
            # For individually reviewed components, generic navigation labels
            # cannot establish a match to a different programme.
            identifiers = (set() if (scope, url) in bound else
                           indexes[scope].match(doc.get("heading", "")))
            identifiers.update(matching_candidates(scope, url, doc, scoped_rows))
            for identifier in identifiers:
                matches[identifier][url] = {"directory": url, "match": "exact_detail_title"}
        except (OSError, ValueError, EOFError, subprocess.SubprocessError):
            stats["failed"] += 1
    return dict(matches), stats
