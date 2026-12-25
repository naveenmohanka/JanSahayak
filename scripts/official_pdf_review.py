"""Bounded text-only extraction from official PDF guidelines."""
import hashlib
import shutil
import subprocess
import tempfile
from pathlib import Path
from urllib.parse import urlsplit
from urllib.request import Request

from scripts.enrich_catalogue import (
    USER_AGENT, _open_official, _throttle, _trusted_https, robots_allowed,
)

MAX_PDF_BYTES = 8 * 1024 * 1024
MAX_TEXT_BYTES = 2 * 1024 * 1024
MAX_PAGES = 60
PDF_TIMEOUT = 20


def is_pdf_url(url):
    return isinstance(url, str) and urlsplit(url).path.casefold().endswith(".pdf")


def fetch_official_pdf(url):
    if not _trusted_https(url) or not is_pdf_url(url):
        raise ValueError("Invalid official PDF URL")
    if not robots_allowed(url):
        raise PermissionError("PDF blocked by robots policy")
    _throttle(urlsplit(url).hostname)
    request = Request(url, headers={"User-Agent": USER_AGENT, "Accept": "application/pdf"})
    with _open_official(request, timeout=PDF_TIMEOUT, enforce_robots=True) as response:
        final = response.geturl()
        if not _trusted_https(final) or urlsplit(final).hostname != urlsplit(url).hostname:
            raise ValueError("Unsafe PDF redirect")
        if response.headers.get_content_type() not in ("application/pdf", "application/octet-stream"):
            raise ValueError("Source is not a PDF")
        data = response.read(MAX_PDF_BYTES + 1)
    if len(data) > MAX_PDF_BYTES or not data.startswith(b"%PDF-"):
        raise ValueError("Invalid or oversized PDF")
    return data, final


def pdf_to_pages(data):
    """Extract at most 60 text pages with CPU, memory, output and time limits.

    No OCR, embedded scripts, attachments or network access are used.
    Requires Poppler and Linux prlimit; unavailable tools fail closed.
    """
    if len(data) > MAX_PDF_BYTES or not data.startswith(b"%PDF-"):
        raise ValueError("Invalid or oversized PDF")
    converter = shutil.which("pdftotext")
    limiter = shutil.which("prlimit")
    if not converter or not limiter:
        raise RuntimeError("Bounded PDF converter unavailable")
    with tempfile.TemporaryDirectory(prefix="jansahayak-pdf-") as temp:
        source = Path(temp) / "source.pdf"
        destination = Path(temp) / "text.txt"
        source.write_bytes(data)
        subprocess.run([
            limiter, "--as=805306368", "--cpu=15", f"--fsize={MAX_TEXT_BYTES}",
            "--", converter, "-f", "1", "-l", str(MAX_PAGES), "-layout",
            "-enc", "UTF-8", str(source), str(destination),
        ], check=True, timeout=PDF_TIMEOUT, stdin=subprocess.DEVNULL,
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        payload = destination.read_bytes()
        if len(payload) >= MAX_TEXT_BYTES:
            raise ValueError("PDF text exceeded extraction limit")
    text = payload.decode("utf-8", errors="strict")
    pages = text.split("\f")
    if pages and not pages[-1].strip():
        pages.pop()
    return pages[:MAX_PAGES]


def pdf_document(url, fetcher=fetch_official_pdf, converter=pdf_to_pages):
    data, final = fetcher(url)
    if not _trusted_https(final) or urlsplit(final).hostname != urlsplit(url).hostname:
        raise ValueError("Invalid official PDF identity")
    if len(data) > MAX_PDF_BYTES or not data.startswith(b"%PDF-"):
        raise ValueError("Invalid or oversized PDF")
    pages = converter(data)
    if len(pages) > MAX_PAGES or sum(len(page.encode("utf-8")) for page in pages) > MAX_TEXT_BYTES:
        raise ValueError("PDF converter exceeded limits")
    return {"url": final, "document_sha256": hashlib.sha256(data).hexdigest(),
            "pages": pages, "page_limit": MAX_PAGES}
