"""Bounded, robots-aware enrichment from official public HTML pages."""
import argparse
import json
import re
import ssl
import threading
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime, timezone
from zoneinfo import ZoneInfo
from functools import lru_cache
from html.parser import HTMLParser
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.parse import urljoin, urlsplit
from urllib.robotparser import RobotFileParser
from urllib.request import Request, HTTPRedirectHandler, build_opener

from scripts.normalize_catalogue import is_government_url, safe_url
from scripts.source_access import automation_block_reason, require_access


USER_AGENT = "JanSahayakCatalogue/1.0 (+public-scheme-discovery)"
MAX_BYTES = 1024 * 1024
TIMEOUT_SECONDS = 12
MAX_WORKERS = 4
HOST_DELAY_SECONDS = 1.0
_host_locks = {}
_host_last_request = {}
_host_guard = threading.Lock()


class OfficialPageParser(HTMLParser):
    """Collect visible page blocks and links without executing page content."""

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.blocks = []
        self.links = []
        self.capture = None
        self.capture_text = []
        self.capture_href = None
        self.heading = ""
        self.page_headings = []
        self.hidden_depth = 0

    def handle_starttag(self, tag, attrs):
        attributes = dict(attrs)
        if tag in ("script", "style", "noscript"):
            self.hidden_depth += 1
            return
        if self.hidden_depth:
            return
        if tag in ("title", "h1", "h2", "h3", "h4", "p", "li"):
            self.capture = tag
            self.capture_text = []
            self.capture_href = None
        elif tag == "a" and attributes.get("href"):
            self.capture = "a"
            self.capture_text = []
            self.capture_href = attributes["href"]

    def handle_endtag(self, tag):
        if tag in ("script", "style", "noscript") and self.hidden_depth:
            self.hidden_depth -= 1
            return
        if self.hidden_depth or not self.capture or tag != self.capture:
            return
        text = " ".join("".join(self.capture_text).split())
        if text:
            if self.capture == "a":
                self.links.append((text, self.capture_href))
            else:
                if self.capture == "title":
                    self.page_headings.append(text)
                elif self.capture.startswith("h"):
                    self.heading = text
                    if self.capture == "h1":
                        self.page_headings.append(text)
                else:
                    self.blocks.append((self.heading, text))
        self.capture = None
        self.capture_text = []
        self.capture_href = None

    def handle_data(self, data):
        if self.capture and not self.hidden_depth:
            self.capture_text.append(data)


def _section(heading):
    text = heading.casefold()
    if any(word in text for word in ("eligibility", "who can", "criteria", "qualification")):
        return "eligibility"
    if any(word in text for word in ("benefit", "assistance", "incentive", "amount")):
        return "benefits"
    if any(word in text for word in ("document", "certificate", "proof required")):
        return "documents"
    if any(word in text for word in ("how to apply", "application process", "apply online", "procedure")):
        return "application_steps"
    if any(word in text for word in ("deadline", "last date", "closing date", "important dates")):
        return "deadline"
    return None


def _parse_deadline(text):
    iso = re.search(r"\b(20\d{2}-\d{2}-\d{2})\b", text)
    if iso:
        try:
            return datetime.fromisoformat(iso.group(1)).date().isoformat()
        except ValueError:
            pass
    numeric = re.search(r"\b(\d{1,2})[./-](\d{1,2})[./-](20\d{2})\b", text)
    if numeric:
        day, month, year = map(int, numeric.groups())
        try:
            return datetime(year, month, day).date().isoformat()
        except ValueError:
            pass
    return None


def extract_facts(html, page_url):
    parser = OfficialPageParser()
    parser.feed(html)
    parser.close()
    facts = {"description": None, "benefits": [], "eligibility_evidence": [],
             "required_documents": [], "application_steps": [],
             "official_application_url": None, "application_deadline": None}
    evidence = {}
    paragraphs = []
    for heading, text in parser.blocks:
        section = _section(heading)
        if section == "benefits":
            facts["benefits"].append(text)
            evidence.setdefault("benefits", []).append(text[:1000])
        elif section == "eligibility":
            facts["eligibility_evidence"].append(text)
            evidence.setdefault("eligibility_evidence", []).append(text[:1000])
        elif section == "documents":
            facts["required_documents"].append(text)
            evidence.setdefault("required_documents", []).append(text[:500])
        elif section == "application_steps":
            facts["application_steps"].append(text)
            evidence.setdefault("application_steps", []).append(text[:1000])
        elif section == "deadline":
            facts["application_deadline"] = facts["application_deadline"] or _parse_deadline(text)
            evidence.setdefault("deadline_text", []).append(text[:500])
        elif section is None and len(text) >= 40:
            paragraphs.append(text)
    if paragraphs:
        facts["description"] = " ".join(paragraphs[:3])[:3000]
        evidence["description"] = facts["description"]

    host = (urlsplit(page_url).hostname or "").casefold()
    for label, href in parser.links:
        if not re.search(r"apply|application|register|enrol", label, re.I):
            continue
        target = safe_url(urljoin(page_url, href or ""))
        if target and is_government_url(target) and (urlsplit(target).hostname or "").casefold() == host:
            facts["official_application_url"] = target
            evidence["official_application_url"] = {"label": label, "url": target}
            break
    for key in ("benefits", "eligibility_evidence", "required_documents", "application_steps"):
        facts[key] = list(dict.fromkeys(facts[key]))
    evidence["page_url"] = page_url
    evidence["page_headings"] = parser.page_headings[:10]
    evidence["extracted_at"] = datetime.now(timezone.utc).isoformat()
    evidence["fields"] = sorted(key for key, value in facts.items() if value)
    facts["enrichment_evidence"] = evidence
    return facts


def _trusted_https(url):
    if not safe_url(url) or not is_government_url(url):
        return False
    try:
        parsed = urlsplit(url)
        return parsed.username is None and parsed.password is None and parsed.port in (None, 443)
    except ValueError:
        return False


class OfficialRedirectHandler(HTTPRedirectHandler):
    """Reject insecure or cross-host redirects before a request is sent."""

    def __init__(self, enforce_robots=False, allowed_url=None):
        self.enforce_robots = enforce_robots
        self.allowed_url = allowed_url

    def redirect_request(self, req, fp, code, msg, headers, newurl):
        require_access(newurl)
        if (not _trusted_https(newurl)
                or urlsplit(newurl).hostname != urlsplit(req.full_url).hostname):
            raise ValueError("Unsafe official source redirect")
        if self.allowed_url and not self.allowed_url(newurl):
            raise PermissionError("Redirect outside reviewed source scope")
        if self.enforce_robots and not robots_allowed(newurl):
            raise PermissionError("Redirect blocked by robots policy")
        return super().redirect_request(req, fp, code, msg, headers, newurl)


def _open_official(request, timeout, enforce_robots=False, allowed_url=None):
    require_access(request.full_url)
    return build_opener(OfficialRedirectHandler(enforce_robots, allowed_url)).open(request, timeout=timeout)


@lru_cache(maxsize=200)
def robots_policy(origin):
    robots_url = origin.rstrip("/") + "/robots.txt"
    parser = RobotFileParser()
    parser.set_url(robots_url)
    request = Request(robots_url, headers={"User-Agent": USER_AGENT})
    try:
        with _open_official(request, timeout=15) as response:
            data = response.read(64 * 1024 + 1)
        if len(data) > 64 * 1024:
            return False
        rules = data.decode("utf-8-sig", errors="strict")
        if rules.lstrip().startswith("<"):
            return False
        parser.parse(rules.splitlines())
        return parser
    except HTTPError as exc:
        if exc.code == 404:
            parser.parse([])
            return parser
        return False
    except (OSError, URLError, ValueError):
        return False


def robots_allowed(url):
    if automation_block_reason(url):
        return False
    parts = urlsplit(url)
    origin = f"{parts.scheme}://{parts.netloc}"
    policy = robots_policy(origin)
    return bool(policy and policy.can_fetch(USER_AGENT, url))


def _throttle(host):
    with _host_guard:
        lock = _host_locks.setdefault(host, threading.Lock())
    with lock:
        now = time.monotonic()
        wait = HOST_DELAY_SECONDS - (now - _host_last_request.get(host, 0))
        if wait > 0:
            time.sleep(wait)
        with _host_guard:
            _host_last_request[host] = time.monotonic()


def fetch_official_page(url):
    url = safe_url(url)
    if not url or not _trusted_https(url):
        raise ValueError("Not an official HTTPS source")
    if not robots_allowed(url):
        raise PermissionError("Blocked by robots.txt or policy unavailable")
    host = (urlsplit(url).hostname or "").casefold()
    _throttle(host)
    request = Request(url, headers={"User-Agent": USER_AGENT, "Accept": "text/html"})
    with _open_official(request, timeout=TIMEOUT_SECONDS, enforce_robots=True) as response:
        final_url = response.geturl()
        if not _trusted_https(final_url) or (urlsplit(final_url).hostname or "").casefold() != host:
            raise ValueError("Cross-host redirect blocked")
        content_type = response.headers.get_content_type()
        if content_type not in ("text/html", "application/xhtml+xml"):
            raise ValueError("Non-HTML detail page")
        payload = response.read(MAX_BYTES + 1)
        charset = response.headers.get_content_charset() or "utf-8"
    if len(payload) > MAX_BYTES:
        raise ValueError("Detail page exceeded size limit")
    return payload.decode(charset, errors="strict"), final_url


def enrich_candidate(source, row, fetcher=fetch_official_page):
    page_url = safe_url(row.get("listed_url") or row.get("url") or source)
    if not page_url:
        return row, "invalid_url"
    try:
        html, final_url = fetcher(page_url)
        facts = extract_facts(html, final_url)
    except PermissionError:
        return row, "policy_blocked"
    except HTTPError as exc:
        return row, "rate_limited" if exc.code == 429 else "unavailable"
    except TimeoutError:
        return row, "timeout"
    except ssl.SSLError:
        return row, "tls_error"
    except (UnicodeError, LookupError, ValueError):
        return row, "parsing_failure"
    except (OSError, URLError):
        return row, "unavailable"
    updated = dict(row)
    for field in ("description", "benefits", "required_documents", "application_steps",
                  "application_deadline", "official_application_url", "eligibility_evidence"):
        value = facts.get(field)
        if value and not updated.get(field):
            updated[field] = value
    existing = updated.get("enrichment_evidence")
    if existing and isinstance(existing, list):
        existing.append(facts["enrichment_evidence"])
    else:
        updated["enrichment_evidence"] = [facts["enrichment_evidence"]]
    return updated, "enriched" if facts["enrichment_evidence"]["fields"] else "no_facts"


def enrich_report(reports, limit=20, fetcher=fetch_official_page, rotation_day=None):
    """Enrich at most limit official detail URLs using bounded concurrency."""
    if limit < 0 or limit > 100:
        raise ValueError("limit must be between 0 and 100")
    output = [dict(report, candidates=list(report.get("candidates", []))) for report in reports]
    tasks = []
    for report_index, report in enumerate(output):
        source = report.get("source", "")
        for row_index, row in enumerate(report["candidates"]):
            url = row.get("listed_url") or row.get("url")
            if (url and is_government_url(url)
                    and not urlsplit(url).path.casefold().endswith((".pdf", ".doc", ".docx", ".xls", ".xlsx"))
                    and "indiabudget.gov.in" not in (urlsplit(url).hostname or "").casefold()):
                tasks.append((report_index, row_index, source, row))
    # Deterministic daily rotation avoids repeatedly enriching the same first 20 rows.
    if tasks and rotation_day is not None:
        start = (rotation_day.toordinal() * max(1, limit)) % len(tasks)
        tasks = tasks[start:] + tasks[:start]
    tasks = tasks[:limit]

    counts = {}
    with ThreadPoolExecutor(max_workers=MAX_WORKERS) as pool:
        futures = {
            pool.submit(enrich_candidate, source, row, fetcher): (report_index, row_index)
            for report_index, row_index, source, row in tasks
        }
        for future in as_completed(futures):
            report_index, row_index = futures[future]
            updated, status = future.result()
            output[report_index]["candidates"][row_index] = updated
            counts[status] = counts.get(status, 0) + 1
    return output, {"selected": len(tasks), "workers": MAX_WORKERS, "outcomes": dict(sorted(counts.items()))}


def enrich_feed(feed, limit=20, fetcher=fetch_official_page, rotation_day=None):
    """Enrich a bounded subset of accumulated public-feed detail URLs."""
    if not isinstance(feed, dict) or not isinstance(feed.get("items"), list):
        raise ValueError("Feed must contain an items list")
    by_source = {}
    for item in feed["items"]:
        by_source.setdefault(item.get("source", ""), []).append(dict(item))
    grouped = [
        {"source": source, "count": len(items), "candidates": items}
        for source, items in sorted(by_source.items())
    ]
    enriched, stats = enrich_report(grouped, limit, fetcher, rotation_day)
    replacements = {
        (report["source"], item.get("id", item.get("source_id"))): item
        for report in enriched for item in report["candidates"]
    }
    result = dict(feed)
    result["items"] = [
        replacements.get((item.get("source", ""), item.get("id", item.get("source_id"))), item)
        for item in feed["items"]
    ]
    result["enrichment_stats"] = stats
    return result, stats


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--report", type=Path, required=True)
    parser.add_argument("--limit", type=int, default=20)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--daily-rotation", action="store_true", help="Rotate the bounded detail-page budget daily.")
    args = parser.parse_args()
    reports = json.loads(args.report.read_text(encoding="utf-8"))
    is_feed = isinstance(reports, dict) and isinstance(reports.get("items"), list)
    rotation = datetime.now(ZoneInfo("Asia/Kolkata")).date() if args.daily_rotation else None
    if is_feed:
        result, stats = enrich_feed(reports, args.limit, rotation_day=rotation)
    else:
        enriched, stats = enrich_report(reports, args.limit, rotation_day=rotation)
        result = enriched
    args.out.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(stats, ensure_ascii=False))


if __name__ == "__main__":
    main()


