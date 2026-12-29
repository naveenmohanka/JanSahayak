"""Bounded web search for official source leads. Search results are never evidence."""
import json
import os
from datetime import datetime
from urllib.parse import urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener
from zoneinfo import ZoneInfo

from scripts.candidate_research import is_placeholder, permitted_url, title_in, text_key
from scripts.import_hf_bihar import approved_candidate_source
from scripts.source_access import automation_block_reason

MAX_QUERIES = 25
ENDPOINT = "https://api.tavily.com/search"


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        raise ValueError("Search redirect refused")


def search_web(query, key):
    body = json.dumps({"query": query, "search_depth": "basic", "max_results": 5,
                       "include_answer": False, "include_raw_content": False,
                       "include_domains": ["gov.in", "nic.in"]}).encode()
    request = Request(ENDPOINT, data=body, method="POST",
                      headers={"Content-Type": "application/json", "Authorization": "Bearer " + key})
    with build_opener(NoRedirect()).open(request, timeout=15) as response:
        raw = response.read(512001)
    if len(raw) > 512000:
        raise ValueError("Search response too large")
    return json.loads(raw).get("results", [])[:5]


def title_match(title, name):
    """Title similarity is a discovery hint, never scheme evidence."""
    if title_in(title, name):
        return "search_title"
    stop = {"the", "of", "for", "and", "in", "scheme", "yojana", "a", "an"}
    wanted = set(text_key(name).split()) - stop
    actual = set(text_key(title).split()) - stop
    if len(wanted) >= 3 and len(wanted & actual) / len(wanted) >= 0.8:
        return "search_title_overlap"
    return None


def eligible_results(row, results):
    metadata = row["hf_import"]
    names = [row["canonical_name"], *row.get("alternate_names", [])]
    for result in results:
        url = result.get("url", "")
        if not isinstance(url, str) or not permitted_url(url) or automation_block_reason(url):
            continue
        parsed = urlsplit(url)
        if parsed.username or parsed.password or parsed.fragment:
            continue
        match = next((m for name in names if name
                      if (m := title_match(result.get("title", ""), name))), None)
        if not match:
            continue
        yield url, approved_candidate_source(metadata, url), match


def discover(rows, *, key=None, today=None, search=search_web):
    key = key if key is not None else os.getenv("TAVILY_API_KEY", "")
    report = {"enabled": bool(key), "queries": 0, "failures": 0,
              "reviewed_matches": 0, "unreviewed_matches": 0, "review_suggestions": []}
    if not key:
        return {}, report
    today = today or datetime.now(ZoneInfo("Asia/Kolkata")).date()
    leads = sorted((r for r in rows if r.get("hf_import")
                    and r.get("classification") in ("DISCOVERY_CANDIDATE", "NEEDS_REVIEW")
                    and not is_placeholder(r)), key=lambda r: r["canonical_id"])
    if not leads:
        return {}, report
    start = ((today.toordinal() - 1) * MAX_QUERIES) % len(leads)
    selected = (leads[start:] + leads[:start])[:MAX_QUERIES]
    matches = {}
    for row in selected:
        name = row["canonical_name"].replace('"', '')[:180]
        scope = row["hf_import"].get("state_hint", "")
        report["queries"] += 1
        try:
            results = search(f'{name} {scope} government scheme', key)
            for url, approved, match in eligible_results(row, results):
                if approved:
                    matches.setdefault(row["canonical_id"], {})[url] = {
                        "match": match, "verification": "research_lead_only"}
                    report["reviewed_matches"] += 1
                else:
                    report["unreviewed_matches"] += 1
                    if len(report["review_suggestions"]) < 50:
                        report["review_suggestions"].append({"id": row["canonical_id"],
                            "scope": scope, "url": url})
        except (OSError, ValueError, TypeError):
            report["failures"] += 1
            # Stop on provider errors to avoid exhausting quota or repeating failures.
            break
    return matches, report
