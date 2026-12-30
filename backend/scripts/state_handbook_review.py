"""Offline source-batch matching. Results are private leads, never publication records."""
import argparse
import hashlib
import json
import re
import shutil
import subprocess
import tempfile
import sys
import unicodedata
from collections import Counter, defaultdict
from datetime import date
from difflib import SequenceMatcher
from pathlib import Path
from urllib.parse import urlsplit

from scripts.candidate_research import text_key
from scripts.enrich_catalogue import _trusted_https
from scripts.hf_state_catalogue import load_pack, state_rows
from scripts.import_hf_bihar import DATASET, REVISION, SHA256, load_csv
from scripts.source_access import automation_block_reason

MAX_PDF = 96 * 1024 * 1024
MAX_TEXT = 16 * 1024 * 1024
MAX_PAGES = 1200
TITLE = re.compile(r"^\s*(?:યોજનાનું\s*નામ|યોજનાનુ\s*નામ|scheme\s+name|name\s+of\s+(?:the\s+)?scheme)\s*[:：\-–]\s*(.+?)\s*$", re.I)
FIELDS = {
    "description": ("યોજનાનો હેતુ", "purpose", "objective"),
    "scope": ("યોજનાના કેન્દ્ર પુરસ્કૃત છે કે રાજ્ય પુરસ્કૃત", "કેન્દ્ર પુરસ્કૃત", "government level", "scope"),
    "eligibility": ("યોજનાનો લાભ લેવા માટે લાયકાતની પાત્રતા", "લાયકાતની પાત્રતા", "લાભાર્થીની પાત્રતા", "eligibility"),
    "benefits": ("યોજનાના હેઠળ મળવાપાત્ર લાભ", "યોજના હેઠળ મળવાપાત્ર લાભ", "મળવાપાત્ર લાભ", "benefits"),
    "documents": ("યોજનાનો લાભ મેળવવા રજુ કરવાનો પુરાવો", "યોજનાનો લાભ મેળવવા રજૂ કરવાનો પુરાવો", "રજુ કરવાનો પુરાવો", "રજૂ કરવાનો પુરાવો", "જરૂરી દસ્તાવેજ", "required documents"),
    "form": ("અરજીપત્રકની નમૂના", "application form"),
    "department": ("યોજનાના અમલી કરનાર", "અમલી કરનાર", "implementing department"),
    "application": ("અરજી કરવાની રીત", "how to apply", "application process"),
    "link": ("ઓનલાઇન હોય તો લિંક તથા વેબસાઇટની વિગત", "વેબસાઇટની વિગત", "official website", "official link"),
    "office": ("અરજી કઈ", "application office"),
    "deadline": ("અરજી કરવાની છેલ્લી તારીખ", "application deadline"),
}
# Gujarati phonetic approximation for navigation only, not translation or proof.
CONSONANTS = dict(zip("કખગઘચછજઝટઠડઢણતથદધનપફબભમયરલવશષસહળ", (
    "k","kh","g","gh","ch","chh","j","jh","t","th","d","dh","n","t","th","d",
    "dh","n","p","f","b","bh","m","y","r","l","v","sh","sh","s","h","l")))
VOWELS = dict(zip("અઆઇઈઉઊઋએઐઓઔાિીુૂૃેૈોૌ", (
    "a","a","i","i","u","u","ri","e","ai","o","au","a","i","i","u","u","ri",
    "e","ai","o","au")))


def phonetic(value):
    result = []
    for char in unicodedata.normalize("NFKC", value).casefold():
        if char in CONSONANTS:
            result.append(CONSONANTS[char])
        elif char in VOWELS or char in "aeiou":
            continue
        elif char in "ંઁ":
            result.append("n")
        elif char == "્":
            continue
        elif char.isascii() and char.isalnum():
            result.append(char)
        elif not unicodedata.category(char).startswith("M"):
            result.append(" ")
    return "".join(result).replace("w", "v").replace(" ", "")


def source_status(url):
    try:
        if not isinstance(url, str) or not _trusted_https(url):
            return "no_trusted_https_link"
    except ValueError:
        return "no_trusted_https_link"
    if automation_block_reason(url):
        return "policy_hold"
    return "manual_or_authorized_export"


def read_pdf(path):
    source = Path(path)
    with source.open("rb") as stream:
        data = stream.read(MAX_PDF + 1)
    if len(data) > MAX_PDF or not data.startswith(b"%PDF-"):
        raise ValueError("Invalid or oversized PDF")
    if not all(shutil.which(command) for command in ("pdftotext", "pdfinfo", "prlimit")):
        raise RuntimeError("Poppler and prlimit are required")
    with tempfile.TemporaryDirectory(prefix="state-handbook-") as temp:
        local = Path(temp) / "source.pdf"
        local.write_bytes(data)
        limits = ["prlimit", "--as=1073741824", "--cpu=90", f"--fsize={MAX_TEXT}", "--"]
        info = subprocess.run(limits + ["pdfinfo", str(local)], check=True, timeout=15,
                              stdout=subprocess.PIPE, stderr=subprocess.DEVNULL).stdout.decode()
        match = re.search(r"^Pages:\s*(\d+)\s*$", info, re.M)
        if not match or not 0 < int(match[1]) <= MAX_PAGES:
            raise ValueError("PDF page count exceeds review limit")
        destination = Path(temp) / "pages.txt"
        subprocess.run(limits + ["pdftotext", "-layout", "-enc", "UTF-8",
                                 str(local), str(destination)], check=True, timeout=120,
                       stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        payload = destination.read_bytes()
    if len(payload) >= MAX_TEXT:
        raise ValueError("PDF text exceeds review limit")
    pages = payload.decode("utf-8", errors="strict").split("\f")
    if pages and not pages[-1]:
        pages.pop()
    if len(pages) != int(match[1]):
        raise ValueError("PDF page segmentation mismatch")
    return pages, hashlib.sha256(data).hexdigest()


def read_legacy_pdf(path, interpreter=sys.executable):
    """Run the optional PyMuPDF layout parser under resource/time/output limits."""
    source = Path(path)
    with source.open("rb") as stream:
        data = stream.read(MAX_PDF + 1)
    if len(data) > MAX_PDF or not data.startswith(b"%PDF-"):
        raise ValueError("Invalid or oversized PDF")
    limiter = shutil.which("prlimit")
    if not limiter:
        raise RuntimeError("Bounded layout extractor unavailable")
    with tempfile.TemporaryDirectory(prefix="state-layout-") as temp:
        local, destination = Path(temp) / "source.pdf", Path(temp) / "layout.json"
        local.write_bytes(data)
        subprocess.run([limiter, "--as=1610612736", "--cpu=180", f"--fsize={MAX_TEXT}",
                        "--", interpreter, str(Path(__file__).with_name("legacy_handbook_layout.py")),
                        str(local), str(destination)], check=True, timeout=240,
                       stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL)
        payload = destination.read_bytes()
    result = json.loads(payload)
    digest = hashlib.sha256(data).hexdigest()
    if (len(payload) >= MAX_TEXT or result["pdf_sha256"] != digest
            or not 0 < result["pages"] <= MAX_PAGES
            or len(result["entries"]) > result["pages"] * 2):
        raise ValueError("Invalid layout result")
    return result


def read_export(path):
    """Accept an authorized structured export with stable source record identifiers."""
    with Path(path).open("rb") as stream:
        raw = stream.read(MAX_TEXT + 1)
    if len(raw) > MAX_TEXT:
        raise ValueError("Export exceeds review limit")
    data = json.loads(raw)
    if not isinstance(data, list) or len(data) > 10000:
        raise ValueError("Expected bounded list of official export records")
    entries, seen = [], set()
    for record in data:
        if not isinstance(record, dict):
            raise ValueError("Invalid export record")
        locator, title = record.get("id"), record.get("title")
        fields = record.get("fields")
        if (not isinstance(locator, str) or not locator.strip() or len(locator) > 200
                or locator in seen or not isinstance(title, str) or not title.strip()
                or len(title) > 450 or not isinstance(fields, dict)
                or not set(fields).issubset(FIELDS)):
            raise ValueError("Invalid export record identity or fields")
        seen.add(locator)
        if any(not isinstance(value, str) or len(value) > 20000 for value in fields.values()):
            raise ValueError("Invalid export field content")
        url = record.get("official_url")
        entries.append({"title": title, "record_id": locator,
                        "official_url_hint": url if source_status(url) == "manual_or_authorized_export" else None,
                        "fields": {key: [{"record_id": locator, "text": value}]
                                   for key, value in fields.items() if value.strip()}})
    return entries, hashlib.sha256(raw).hexdigest()


def sections(pages):
    """Keep page ranges and source-labelled text; unknown labels never imply facts."""
    current = None
    field = None
    result = []
    for page_num, page in enumerate(pages, 1):
        for line in page.splitlines():
            line = line.strip()
            if not line:
                continue
            title = TITLE.fullmatch(line)
            if title and len(title[1]) <= 450:
                if current:
                    result.append(current)
                current = {"title": title[1], "pages": [page_num], "fields": {}}
                field = None
                continue
            if current is None:
                continue
            # Layout extraction may leave a table column before the label's value.
            matched = False
            for key, labels in FIELDS.items():
                for label in labels:
                    if label.casefold() in line.casefold():
                        # Prefer the longest complete label, not a substring of a value.
                        if not re.match(r"^(?:\d+[.)]\s*)?" + re.escape(label) + r"(?:\s|[:：\-–]|$)", line, re.I):
                            continue
                        field = key
                        value = line[re.search(re.escape(label), line, re.I).end():].strip(" :：–-\t")
                        current["fields"].setdefault(field, [])
                        if value:
                            current["fields"][field].append({"page": page_num, "text": value})
                        matched = True
                        break
                if matched:
                    break
            if not matched and field:
                current["fields"][field].append({"page": page_num, "text": line})
            if (field or matched) and page_num != current["pages"][-1]:
                current["pages"].append(page_num)
    if current:
        result.append(current)
    return result


def match_sections(entries, rows, reviews):
    aliases = defaultdict(set)
    by_slug = {r["slug"]: r for r in rows}
    for row in rows:
        aliases[text_key(row["name"])].add(row["slug"])
    for review in reviews:
        if review["slug"] in by_slug:
            for title in [review["title"], *review.get("aliases", [])]:
                aliases[text_key(title)].add(review["slug"])
    keys = [(phonetic(name), slug) for name, slugs in aliases.items() for slug in slugs]
    matched = []
    legacy_index = None
    if any(e.get("font_encoding") == "legacy_glyphs_unverified" for e in entries):
        from scripts.handbook_title_matching import build_index, shortlist as legacy_shortlist
        legacy_index = build_index(rows, reviews)
    for entry in entries:
        title = entry["title"]
        if entry.get("font_encoding") == "legacy_glyphs_unverified":
            hits = legacy_shortlist(title, *legacy_index)
            # Rank only. Even a unique high score may be a different variant.
            strong = bool(hits and hits[0]["method"] == "phonetic" and hits[0]["score"] >= .86
                          and (len(hits) == 1 or hits[0]["score"] - hits[1]["score"] >= .06))
            matched.append({**entry, "matches": hits, "match_kind":
                            "strong_title_suggestion" if strong else
                            "title_shortlist" if hits else "unmatched",
                            "status": "needs_current_official_evidence"})
            continue
        exact = sorted(aliases.get(text_key(title), ()))
        scores = {}
        p = phonetic(title)
        if not exact and len(p) >= 5:
            for other, slug in keys:
                if len(other) >= 5 and min(len(other), len(p)) / max(len(other), len(p)) >= 0.55:
                    sim = SequenceMatcher(None, p, other, autojunk=False).ratio()
                    if sim >= 0.72:
                        scores[slug] = max(scores.get(slug, 0), sim)
        # All matches, even unique exact names, still require independent identity/scope checks.
        shortlist = [{"slug": slug, "score": 1.0} for slug in exact] or [
            {"slug": slug, "score": round(score, 3)}
            for slug, score in sorted(scores.items(), key=lambda x: (-x[1], x[0]))[:5]]
        matched.append({**entry, "matches": shortlist,
                        "match_kind": "exact_name" if len(exact) == 1 else
                        "ambiguous_name" if exact else "phonetic_suggestion" if shortlist else "unmatched",
                        "status": "needs_current_official_evidence"})
    return matched


def build_queue(rows, reviews, entries=()):
    reviewed = {r["slug"] for r in reviews}
    by_slug = defaultdict(list)
    for i, entry in enumerate(entries):
        for match in entry["matches"]:
            by_slug[match["slug"]].append(i)
    groups = defaultdict(list)
    for row in rows:
        if row["slug"] in reviewed:
            continue
        url = row.get("apply_url") or ""
        status = source_status(url)
        host = (urlsplit(url).hostname or "") if status != "no_trusted_https_link" else "(untrusted)"
        groups[host].append({
            "slug": row["slug"], "name": row["name"], "department": row.get("department"),
            "source_hint": url if status != "no_trusted_https_link" else None,
            "source_status": status, "handbook_sections": by_slug[row["slug"]],
            "status": "needs_current_official_evidence",
        })
    batches = []
    for host, leads in sorted(groups.items(), key=lambda item: (-len(item[1]), item[0])):
        batches.append({"host": host, "count": len(leads), "leads": leads})
    return {"dataset_candidates": len(rows), "in_review_pack": len(reviewed),
            "outside_review_pack": sum(b["count"] for b in batches),
            "source_status_counts": dict(Counter(r["source_status"] for b in batches for r in b["leads"])),
            "source_batches": batches, "handbook_sections": len(entries),
            "handbook_matched_sections": sum(bool(e["matches"]) for e in entries),
            "new_publications": 0, "database_writes": 0}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--state", required=True)
    parser.add_argument("--csv", required=True, help="Local pinned HF snapshot (no downloads)")
    input_group = parser.add_mutually_exclusive_group()
    input_group.add_argument("--pdf", help="Local lawfully obtained official handbook PDF")
    input_group.add_argument("--export", help="Local authorized government JSON export")
    parser.add_argument("--legacy-layout", action="store_true", help="Use optional Gujarati layout parser")
    parser.add_argument("--layout-python", default=sys.executable, help="Python with PyMuPDF installed")
    parser.add_argument("--source-url")
    parser.add_argument("--source-date", type=date.fromisoformat)
    parser.add_argument("--out", required=True, help="Private queue JSON; do not publish as catalogue")
    args = parser.parse_args()
    if args.legacy_layout and not args.pdf:
        parser.error("--legacy-layout requires --pdf")
    input_path = args.pdf or args.export
    if bool(input_path) != bool(args.source_url) or bool(input_path) != bool(args.source_date):
        parser.error("Local PDF/export, source URL and source date must be supplied together")
    rows = state_rows(load_csv(args.csv), args.state)
    reviews = load_pack(args.state)
    entries, document = [], None
    if input_path:
        if not _trusted_https(args.source_url) or automation_block_reason(args.source_url):
            parser.error("Source URL is untrusted or on policy hold")
        if args.source_date > date.today():
            parser.error("Source date is in the future")
        if args.pdf and args.legacy_layout:
            result = read_legacy_pdf(args.pdf, args.layout_python)
            raw_entries, digest = result["entries"], result["pdf_sha256"]
            details = {"format": "legacy_layout_pdf", "pages": result["pages"],
                       "nonempty_text_pages": result["nonempty_text_pages"],
                       "table_errors": result["table_errors"]}
        elif args.pdf:
            pages, digest = read_pdf(args.pdf)
            raw_entries = sections(pages)
            details = {"format": "pdf", "pages": len(pages),
                       "nonempty_text_pages": sum(bool(p.strip()) for p in pages)}
        else:
            raw_entries, digest = read_export(args.export)
            details = {"format": "json_export", "records": len(raw_entries)}
        entries = match_sections(raw_entries, rows, reviews)
        document = {"url": args.source_url, "date": str(args.source_date), "sha256": digest,
                    **details, "status": "historical_or_unverified_context_only"}
    report = build_queue(rows, reviews, entries)
    report.update(
        match_kinds=dict(Counter(e["match_kind"] for e in entries)),
        historical_scope_hints=dict(Counter(e.get("historical_scope_hint", "unknown") for e in entries)),
        field_coverage=dict(Counter(k for e in entries for k in e["fields"])),
        historical_sections_with_core_fields=sum({"eligibility", "benefits", "documents", "application"}.issubset(e["fields"]) for e in entries),
        unique_pending_shortlist_slugs=len({m["slug"] for e in entries for m in e["matches"]} - {r["slug"] for r in reviews}),
        unique_pending_strong_suggestions=len({e["matches"][0]["slug"] for e in entries
                                   if e["match_kind"] == "strong_title_suggestion"} - {r["slug"] for r in reviews}),
        state=args.state, dataset=DATASET, revision=REVISION, dataset_sha256=SHA256,
                  document=document, evidence_sections=entries,
                  document_status=("not_supplied" if not document else
                                   "parsed" if entries else "no_detected_sections"))
    path = Path(args.out)
    # Do not overwrite an earlier review artifact.
    with path.open("x", encoding="utf-8") as stream:
        json.dump(report, stream, ensure_ascii=False, indent=2)
    print(json.dumps({k: v for k, v in report.items()
                      if k not in ("source_batches", "evidence_sections")}, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
