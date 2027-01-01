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


def daily_slice(urls, today):
    if not urls:
        return []
    pages = (len(urls) + DAILY_URL_LIMIT - 1) // DAILY_URL_LIMIT
    start = (today.toordinal() % pages) * DAILY_URL_LIMIT
    return urls[start:start + DAILY_URL_LIMIT]


def priority_urls(policy):
    """Only prioritize URLs already covered by an approved exact-URL policy."""
    return {(scope, url)
            for scope, hosts in policy.get("scopes", {}).items()
            for entry in hosts.values() if entry.get("status") == "approved"
            for url in entry.get("priority_exact_urls", [])
            if url in entry.get("exact_urls", [])}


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
    active = [(scope, url) for scope, url in urls if scope in indexes]
    # Newly reviewed identity aliases should get a prompt first pass while
    # retaining the same total request ceiling for the rotating scan.
    from scripts.reviewed_source_identity import entries
    priority = {(e["scope"], e["url"]) for e in entries()}
    priority.update(priority_urls(policy))
    first = [item for item in active if item in priority][:DAILY_URL_LIMIT]
    remaining = [item for item in active if item not in priority]
    rotation = daily_slice(remaining, today)
    selected = (first + rotation[:DAILY_URL_LIMIT - len(first)])
    for scope, url in selected:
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
            identifiers = indexes[scope].match(doc.get("heading", ""))
            identifiers.update(matching_candidates(scope, url, doc, scoped_rows))
            for identifier in identifiers:
                matches[identifier][url] = {"directory": url, "match": "exact_detail_title"}
        except (OSError, ValueError, EOFError, subprocess.SubprocessError):
            stats["failed"] += 1
    return dict(matches), stats

