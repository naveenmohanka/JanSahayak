"""Refresh only explicitly reviewed, rolling application pathways from public HTML."""
import argparse
import json
import re
from datetime import datetime
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urlsplit
from urllib.request import Request, HTTPRedirectHandler, build_opener
from zoneinfo import ZoneInfo

if __package__:
    from .source_access import require_access
else:
    from source_access import require_access

MANIFEST = Path(__file__).resolve().parents[1] / "data" / "application_windows.json"
MAX_BYTES = 2_000_000
BLOCKERS = (
    "applications are closed", "registration is closed", "registration has closed",
    "applications have closed", "no longer accepting applications",
    "registration suspended", "application window closed", "आवेदन बंद",
    "पंजीकरण बंद", "आवेदन की प्रक्रिया बंद",
)


class VisibleText(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.parts = []
        self.hidden = 0

    def handle_starttag(self, tag, attrs):
        if tag in ("script", "style", "template", "noscript"):
            self.hidden += 1

    def handle_endtag(self, tag):
        if tag in ("script", "style", "template", "noscript") and self.hidden:
            self.hidden -= 1

    def handle_data(self, data):
        if not self.hidden:
            self.parts.append(data)


def normalized(text):
    import unicodedata
    return " ".join(unicodedata.normalize("NFKC", text).casefold().split())


def official_host(url):
    parts = urlsplit(url)
    host = (parts.hostname or "").lower().removeprefix("www.")
    if (parts.scheme != "https" or parts.username or parts.password
            or parts.port not in (None, 443)
            or not (host.endswith((".gov.in", ".nic.in")) or host == "pfrda.org.in")):
        raise ValueError("Non-official HTTPS source")
    return host


class OfficialRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        require_access(newurl)
        if official_host(req.full_url) != official_host(newurl):
            raise ValueError("Unexpected redirect")
        return super().redirect_request(req, fp, code, msg, headers, newurl)


def get_html(url):
    require_access(url)
    host = official_host(url)
    request = Request(url, headers={"User-Agent": "JanSahayak scheme availability monitor/1.0"})
    with build_opener(OfficialRedirect()).open(request, timeout=12) as response:
        if official_host(response.geturl()) != host:
            raise ValueError("Unexpected redirect")
        if response.status != 200 or response.headers.get_content_type() != "text/html":
            raise ValueError("Expected an official HTML page")
        content = response.read(MAX_BYTES + 1)
        if len(content) > MAX_BYTES:
            raise ValueError("Oversized page")
        return content.decode(response.headers.get_content_charset() or "utf-8", errors="replace")


def verify(manifest, today, fetch=get_html):
    if manifest.get("schema_version") != 1:
        raise ValueError("Invalid reviewed manifest")
    cache = {}
    report = {"as_of": today.isoformat(), "windows": {}, "checks": {}}
    for scheme_id, seed in manifest["windows"].items():
        url = seed["source_url"]
        markers = seed.get("refresh_markers", [])
        if seed["mode"] != "rolling" or len(markers) < 2:
            report["checks"][scheme_id] = "manual_review"
            continue
        try:
            require_access(url)
            official_host(url)
            if url not in cache:
                try:
                    parser = VisibleText()
                    parser.feed(fetch(url))
                    cache[url] = normalized(" ".join(parser.parts))
                except (OSError, ValueError, UnicodeError):
                    cache[url] = None
            text = cache[url]
            if text is None:
                report["checks"][scheme_id] = "source_unavailable"
            elif any(normalized(phrase) in text for phrase in BLOCKERS):
                report["checks"][scheme_id] = "possible_closure_review"
            elif not all(normalized(marker) in text for marker in markers):
                report["checks"][scheme_id] = "evidence_changed_review"
            else:
                report["windows"][scheme_id] = {**seed, "verified_on": today.isoformat()}
                report["checks"][scheme_id] = "confirmed"
        except (OSError, ValueError, UnicodeError):
            report["checks"][scheme_id] = "source_unavailable"
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    result = verify(manifest, datetime.now(ZoneInfo("Asia/Kolkata")).date())
    args.out.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(result["checks"], ensure_ascii=False))


if __name__ == "__main__":
    main()
