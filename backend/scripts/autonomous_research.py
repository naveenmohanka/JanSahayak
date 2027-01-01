"""Bounded official-source research; public pages and PDFs are untrusted data."""
import re
from html.parser import HTMLParser
from urllib.parse import urljoin, urlsplit
from urllib.request import Request

from scripts.candidate_research import title_in
from scripts import dic_sections
from scripts.source_access import automation_block_reason
from scripts.pdf_evidence import MAX_PDF_BYTES, extract_pages, cached_pdf, remember_pdf, focused_text
from scripts.enrich_catalogue import (
    _trusted_https, _open_official, _throttle, robots_allowed, USER_AGENT,
)

MAX_BYTES = 2_000_000
MAX_TEXT = 24000
MAX_LINK_CHARS = 8000


GUIDANCE = re.compile(r"guideline|scheme|application|apply|register|notification|details|"
                      r"know more|read more|portal|forms?|योजना|आवेदन|दिशानिर्देश|अधिसूचना", re.I)
SPECIFIC_GUIDANCE = re.compile(r"guideline|notification|application form|how to apply|"
                               r"दिशानिर्देश|अधिसूचना|आवेदन प्रपत्र|more details|read more", re.I)
VOID = {"area", "base", "br", "col", "embed", "hr", "img", "input", "link",
        "meta", "param", "source", "track", "wbr"}


class DocumentParser(HTMLParser):
    """Keep original visible quotes; prefer real main content over navigation."""

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.parts, self.headings, self.links = [], [], []
        self.main_parts, self.main_headings = [], []
        self.stack = []
        self.href = None
        self.label = []
        self.link_main = False

    def inside(self, flag):
        return any(frame[flag] for frame in self.stack)

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        hidden = tag in ("script", "style", "template", "noscript") or "hidden" in attrs
        main = (tag in ("main", "article") or attrs.get("role") == "main"
                or (attrs.get("id") or "").casefold() in ("maincontent", "main-content"))
        heading = tag in ("title", "h1", "h2")
        if tag not in VOID:
            if len(self.stack) >= 512:
                raise ValueError("Document nesting exceeds limit")
            self.stack.append((tag, hidden, main, heading))
        if not self.inside(1) and tag == "a":
            self.href = attrs.get("href")
            self.label = []
            self.link_main = self.inside(2)

    def handle_endtag(self, tag):
        if tag == "a" and self.href:
            if not self.inside(1):
                self.links.append((" ".join(self.label), self.href, self.link_main))
            self.href = None
        for index in range(len(self.stack) - 1, -1, -1):
            if self.stack[index][0] == tag:
                del self.stack[index:]
                break

    def handle_data(self, text):
        if self.inside(1):
            return
        text = " ".join(text.split())
        if not text:
            return
        self.parts.append(text)
        main = self.inside(2)
        if main:
            self.main_parts.append(text)
        if self.inside(3):
            self.headings.append(text)
            if main:
                self.main_headings.append(text)
        if self.href:
            self.label.append(text)


def html_document(html, final, candidate_name=""):
    parser = DocumentParser()
    parser.feed(html)
    parser.close()
    main_text = " ".join(parser.main_parts)
    all_text = " ".join(parser.parts)
    # Only prefer a main region when it is genuinely substantial and candidate-related.
    focused = (len(main_text) >= 100 and title_in(main_text, candidate_name))
    text = main_text if focused else all_text
    heading = " ".join(parser.main_headings if focused and parser.main_headings
                       else parser.headings)[:1200]
    ranked = {}
    for label, href, in_main in parser.links:
        try:
            target = urljoin(final, href)
        except ValueError:
            continue
        if not _trusted_https(target) or target == final:
            continue
        exact = title_in(label, candidate_name)
        guidance = bool(SPECIFIC_GUIDANCE.search(label))
        if not (exact or GUIDANCE.search(label)):
            continue
        # Hints are only for bounded discovery, never validation evidence.
        hint = exact or (focused and in_main and guidance)
        rank = (int(exact), int(focused and in_main), int(guidance))
        item = {"label": label[:160], "url": target, "research_hint": hint}
        if target not in ranked or rank > ranked[target][0]:
            ranked[target] = rank, item
    links, remaining = [], MAX_LINK_CHARS
    for _, item in sorted(ranked.values(), key=lambda value: value[0], reverse=True):
        cost = len(item["url"]) + len(item["label"]) + 80
        if cost <= remaining:
            links.append(item)
            remaining -= cost
        if len(links) == 25:
            break
    return text, heading, links


class SourceAccessError(PermissionError):
    """Stable, non-sensitive diagnostic for a denied official-source request."""

    def __init__(self, code):
        self.code = code
        super().__init__(code)


def require_source_access(url, allowed_url=None):
    # Keep every original gate and report exactly which one stopped the fetch.
    if automation_block_reason(url):
        raise SourceAccessError("explicit_policy_hold")
    if allowed_url and not allowed_url(url):
        raise SourceAccessError("unreviewed_source_scope")
    if not _trusted_https(url):
        raise SourceAccessError("untrusted_source_url")
    if not robots_allowed(url):
        raise SourceAccessError("robots_denied_or_unavailable")


def read_official(url, allowed_url=None):
    """Policy-checked fetch shared by source discovery and verification."""
    require_source_access(url, allowed_url)
    host = urlsplit(url).hostname
    _throttle(host)
    req = Request(url, headers={"User-Agent": USER_AGENT,
                                "Accept": "text/html,application/pdf"})
    with _open_official(req, timeout=15, enforce_robots=True, **({"allowed_url": allowed_url} if allowed_url else {})) as response:
        final = response.geturl()
        if not _trusted_https(final) or urlsplit(final).hostname != host:
            raise ValueError("Unexpected source redirect")
        mime = response.headers.get_content_type()
        charset = response.headers.get_content_charset() or "utf-8"
        limit = MAX_PDF_BYTES if mime == "application/pdf" else MAX_BYTES
        body = response.read(limit + 1)
    if len(body) > limit:
        raise ValueError("Source too large")
    return final, mime, charset, body


def pdf_document(url, allowed_url=None, *, discovery=False):
    require_source_access(url, allowed_url)
    pages = cached_pdf(url, discovery)
    if pages is not None:
        return url, pages
    final, mime, charset, body = read_official(url, allowed_url)
    if mime != "application/pdf":
        raise ValueError("Expected PDF")
    pages = extract_pages(body, discovery=discovery)
    if final == url:
        remember_pdf(url, pages, discovery)
    return final, pages


def research(url, candidate_name="", allowed_url=None):
    if urlsplit(url).path.lower().endswith(".pdf"):
        final, pages = pdf_document(url, allowed_url)
        text, page = focused_text(pages, candidate_name, MAX_TEXT)
        heading, links = text[:1200], []
    else:
        final, mime, charset, body = read_official(url, allowed_url)
        if url in dic_sections.PAGES or final in dic_sections.PAGES:
            if final != url or mime not in ("text/html", "application/xhtml+xml"):
                raise ValueError("Unexpected component source")
            return dic_sections.section_document(final, body.decode(charset, errors="strict"), candidate_name)
        if mime == "application/pdf":
            pages = extract_pages(body)
            if final == url:
                remember_pdf(url, pages)
            text, page = focused_text(pages, candidate_name, MAX_TEXT)
            heading, links = text[:1200], []
        elif mime in ("text/html", "application/xhtml+xml"):
            from scripts.tamil_nadu_scholarships import SOURCE as TN_DCE_SOURCE, focused_row
            html = body.decode(charset, errors="replace")
            if final == TN_DCE_SOURCE:
                text, heading, links = focused_row(html, candidate_name)
            else:
                text, heading, links = html_document(html, final, candidate_name)
            page = None
        else:
            raise ValueError("Unsupported source type")
    if len(text) < 100:
        raise ValueError("No usable source text")
    result = {"url": final, "heading": heading, "text": text[:MAX_TEXT],
              "links": list({item["url"]: item for item in links}.values())[:25]}
    if page is not None:
        result["pdf_page"] = page
    return result
