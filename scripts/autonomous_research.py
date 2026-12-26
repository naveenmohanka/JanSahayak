"""Bounded official-source research; public pages and PDFs are untrusted data."""
import re
import subprocess
import tempfile
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urljoin, urlsplit
from urllib.request import Request

from scripts.enrich_catalogue import (
    _trusted_https, _open_official, _throttle, robots_allowed, USER_AGENT,
)

MAX_BYTES = 2_000_000
MAX_TEXT = 24000


class DocumentParser(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.parts, self.headings, self.links = [], [], []
        self.hidden = 0
        self.heading = False
        self.href = None
        self.label = []

    def handle_starttag(self, tag, attrs):
        if tag in ("script", "style", "template", "noscript"):
            self.hidden += 1
        if self.hidden:
            return
        if tag in ("title", "h1", "h2"):
            self.heading = True
        if tag == "a":
            self.href = dict(attrs).get("href")
            self.label = []

    def handle_endtag(self, tag):
        if tag in ("script", "style", "template", "noscript"):
            self.hidden = max(0, self.hidden - 1)
        if self.hidden:
            return
        if tag in ("title", "h1", "h2"):
            self.heading = False
        if tag == "a" and self.href:
            self.links.append((" ".join(self.label), self.href))
            self.href = None

    def handle_data(self, text):
        if self.hidden:
            return
        text = " ".join(text.split())
        if text:
            self.parts.append(text)
            if self.heading:
                self.headings.append(text)
            if self.href:
                self.label.append(text)


def research(url):
    if not _trusted_https(url) or not robots_allowed(url):
        raise PermissionError("Source not allowed")
    host = urlsplit(url).hostname
    _throttle(host)
    req = Request(url, headers={"User-Agent": USER_AGENT,
                                "Accept": "text/html,application/pdf"})
    with _open_official(req, timeout=15, enforce_robots=True) as response:
        final = response.geturl()
        if not _trusted_https(final) or urlsplit(final).hostname != host:
            raise ValueError("Unexpected source redirect")
        body = response.read(MAX_BYTES + 1)
        mime = response.headers.get_content_type()
        charset = response.headers.get_content_charset() or "utf-8"
    if len(body) > MAX_BYTES:
        raise ValueError("Source too large")
    links = []
    if mime == "application/pdf":
        if not body.startswith(b"%PDF"):
            raise ValueError("Invalid PDF")
        with tempfile.TemporaryDirectory() as path:
            file = Path(path) / "source.pdf"
            file.write_bytes(body)
            result = subprocess.run(["pdftotext", "-f", "1", "-l", "12", str(file), "-"],
                                    check=True, capture_output=True, timeout=12)
        text = " ".join(result.stdout.decode("utf-8", errors="replace").split())
        heading = text[:1200]
    elif mime in ("text/html", "application/xhtml+xml"):
        parser = DocumentParser()
        parser.feed(body.decode(charset, errors="replace"))
        text = " ".join(parser.parts)
        heading = " ".join(parser.headings)[:1200]
        for label, href in parser.links:
            target = urljoin(final, href)
            if (_trusted_https(target) and target != final and
                    re.search(r"guideline|scheme|application|apply|register|notification|details|know more|read more|portal|forms?|योजना|आवेदन", label, re.I)):
                links.append({"label": label[:160], "url": target[:2048]})
    else:
        raise ValueError("Unsupported source type")
    if len(text) < 100:
        raise ValueError("No usable source text")
    return {"url": final, "heading": heading, "text": text[:MAX_TEXT],
            "links": list({item["url"]: item for item in links}.values())[:25]}
