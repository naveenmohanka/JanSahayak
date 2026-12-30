"""Bounded PDF text extraction and candidate-specific evidence windows."""
from collections import OrderedDict
from pathlib import Path
import re
import shutil
import subprocess
import tempfile

from scripts.candidate_research import title_in

MAX_PDF_BYTES = 8_000_000
MAX_PAGES = 120
MAX_PAGE_TEXT = 16000
MAX_OCR_PAGES = 3
_CACHE = OrderedDict()
EVIDENCE_WORDS = re.compile(
    r"eligibility|benefits?|application|documents?|procedure|apply|पात्रता|लाभ|आवेदन|યોજન|પાત્રતા|અરજી", re.I)


def corrupted(text):
    # PDF fonts can map glyphs to arbitrary control characters. Do not treat
    # such text as exact quotations even if pdftotext returned many bytes.
    bad = sum(ord(c) < 32 and c not in "\t\r\n" for c in text)
    return len(text.strip()) < 25 or bad > max(3, len(text) // 100)


def extract_pages(body, *, discovery=False):
    if len(body) > MAX_PDF_BYTES or not body.startswith(b"%PDF"):
        raise ValueError("Invalid or oversized PDF")
    with tempfile.TemporaryDirectory() as path:
        file = Path(path) / "source.pdf"
        file.write_bytes(body)
        result = subprocess.run(["pdftotext", "-f", "1", "-l", str(MAX_PAGES), str(file), "-"],
                                check=True, capture_output=True, timeout=20)
        original = result.stdout.decode("utf-8", errors="replace").split("\f")[:MAX_PAGES]
        if original and not original[-1].strip():
            original.pop()
        broken = [i for i, page in enumerate(original) if corrupted(page)]
        pages = ["" if i in broken else " ".join(page.split())[:MAX_PAGE_TEXT]
                 for i, page in enumerate(original)]
        # OCR is for discovery only until visual evidence can be independently
        # checked. Never publish a number or eligibility claim solely from OCR.
        if discovery and shutil.which("tesseract") and shutil.which("pdftoppm"):
            for i in broken[:MAX_OCR_PAGES]:
                n = i + 1
                target = Path(path) / "page"
                try:
                    subprocess.run(["pdftoppm", "-f", str(n), "-l", str(n), "-scale-to", "1800",
                                    "-png", "-singlefile", str(file), str(target)],
                                   check=True, capture_output=True, timeout=8)
                    if not target.with_suffix(".png").is_file():
                        continue
                    ocr = subprocess.run(["tesseract", str(target.with_suffix(".png")), "stdout"],
                                         check=True, capture_output=True, timeout=12)
                    pages[i] = " ".join(ocr.stdout.decode("utf-8", errors="replace").split())[:MAX_PAGE_TEXT]
                    target.with_suffix(".png").unlink()
                except (OSError, subprocess.SubprocessError):
                    if target.with_suffix(".png").is_file():
                        target.with_suffix(".png").unlink()
                    continue
    return tuple(pages)


def remember_pdf(url, pages, discovery=False):
    key = (url, discovery)
    _CACHE[key] = pages
    _CACHE.move_to_end(key)
    while len(_CACHE) > 8:
        _CACHE.popitem(last=False)


def cached_pdf(url, discovery=False):
    return _CACHE.get((url, discovery))


def focused_text(pages, candidate_name, limit=24000):
    """Find a real title-bearing page, not just the first twelve pages."""
    matches = [i for i, page in enumerate(pages) if title_in(page, candidate_name)]
    if matches:
        # A contents listing often contains the title but few evidence words.
        index = max(matches, key=lambda i: (len(EVIDENCE_WORDS.findall(pages[i])), -i))
        return " ".join(pages[index:index + 2])[:limit], index + 1
    return " ".join(pages[:12])[:limit], None
