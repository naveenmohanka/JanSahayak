"""Offline layout extraction for older Gujarati PDFs. Exact raw cells, never verified facts.

Optional PyMuPDF dependency is isolated to the bounded child process.
"""
import hashlib
import json
import re
import sys
import unicodedata
from difflib import SequenceMatcher
from pathlib import Path

# Historic Shruti font ToUnicode mappings. Used ONLY for candidate/label navigation.
# Preserve the original extracted title and cells separately.
LEGACY_GLYPHS = str.maketrans({
    "ȵ":"ન", "ȱ":"ત", "ȶ":"પ", "Ȥ":"ગ", "ȸ":"બ", "Ⱥ":"મ", "Ʌ":"સ",
    "ȳ":"દ", "ɂ":"વ", "Ƀ":"શ", "ȴ":"ધ", "Ȱ":"ણ", "Ȣ":"ક", "Ȯ":"ડ",
    "Ȼ":"ય", "Ȭ":"ટ", "ɀ":"લ", "Ɏ":"ય", "ȩ":"જ", "ĥ":"જ", "Ĥ":"જ",
    "ƨ":"સ", "ƣ":"લ", "ƛ":"ન", "Ɨ":"ત", "Ɯ":"પ", "ƥ":"વ",
    "Ƨ":"ષ", "ƈ":"ક", "Ɗ":"ગ", "ƚ":"ધ", "ƍ":"ચ", "Ɖ":"ખ", "Ɵ":"થ",
    "ƞ":"બ", "Ƙ":"થ", "Ɲ":"ન", "ë":"ક્ષ", "Č":"દ્ય",
    "Ă":"ત્ત", "đ":"ન્ન", "ć":"દ્ધ", "ì":"જ્ઞ", "Ď":"દ્વ", "ĭ":"ફ",
    "Į":"ર", "Ԍ":"જ", "ӕ":"આં", "Ӕ":"અં", "˴":"ગ્ર", "˲":"ક્ર", "˼":"ટ્ર",
    "˾":"ડ્ર", "̆":"પ્ર", "́":"ત્ર", "̒":"શ્ર", "̃":"દ્ર", "½":"ર",
    "²":"ર", "Ǜ":"ક્ષ", "ҭ":"ોં", "Ҫ":"ેં", "Ұ":"ેં", "Ҵ":"ો",
    "\x84":"ં", "\x88":"િ", "\x87":"િ", "\x89":"િ", "\x8e":"ી",
    "\x90":"ર્", "\x98":"ર્થી", "\x8a":"િ", "\x8c":"િ", "\x97":"િ",
    "°":"ે", "ӄ":"ીં", "Ӗ":"ઇં", "Ę":"સ્ત્ર", "ȧ":"ચ", "Ǝ":"દ",
})
CONSONANTS = dict(zip("કખગઘચછજઝટઠડઢણતથદધનપફબભમયરલવશષસહળ", (
    "k","kh","g","gh","ch","chh","j","jh","t","th","d","dh","n","t","th","d",
    "dh","n","p","f","b","bh","m","y","r","l","v","sh","sh","s","h","l")))
HEADER = re.compile(r"^\s*યોજના[^\n]{0,16}?નામ\s*[:：]\s*(.+?)\s*$", re.M)
MAX_PAGES = 1200
MAX_PDF = 96 * 1024 * 1024


def skeleton(value):
    value = unicodedata.normalize("NFKC", value.translate(LEGACY_GLYPHS)).casefold()
    out = []
    for c in value:
        if c in CONSONANTS:
            out.append(CONSONANTS[c])
        elif c in "ંઁ":
            out.append("n")
        elif c.isascii() and c.isalnum() and c not in "aeiou":
            out.append(c)
        elif c.isdecimal():
            out.append(str(unicodedata.decimal(c)))
    return "".join(out).replace("w", "v")


LABELS = {
    "description": ("યોજનાનો હેતુ", "યોજનાનો હȱ° ુ"),
    "scope": ("યોજના કેન્દ્ર પુરસ્કૃત છે કે રાજ્ય પુરસ્કૃત", "યોજના ક°ƛ̃ ȶરુ ƨȢૃત છે ક° રાԌય ȶરુ ƨȢૃત"),
    "eligibility": ("યોજનાનો લાભ લેવા માટે લાભાર્થીની પાત્રતા", "યોજનાનો લાભ લેવા માટે લાભાથીનર્ ી પાતતર્ ા", "યોજનાનો લાભ લેિા માટે લાભાથીની પાતિ્રા"),
    "benefits": ("યોજના હેઠળ મળવાપાત્ર લાભ", "યોજના હઠ° ળ મળવાપા́ લાભ", "યોજના હઠે ળ મળિાપાત ્રલાભ"),
    "documents": ("યોજનાનો લાભ મેળવવા રજુ કરવાના પુરાવા", "યોજનાનો લાભ મેળિિા રજુ કરિાના પરુ ાિા"),
    "form": ("અરજીપત્રકનો નમુનો", "અરજપી તકર્ નો નમનુ ો", "અરજપી ત્રકનો નમનુ ો"),
    "department": ("યોજના અમલી કરનાર કચેરીનું નામ અને મંજૂર કરનારનો હોદ્દો",
                   "રાજ્ય કક્ષાએ લાગુ પડતા સરકારશ્રીનાં વિભાગનું નામ"),
    "application": ("અરજી કરવાની રીત ઓનલાઇન ઓફલાઈન", "અરજ ીકરિાની રીિ ઓનલાઈન ઓફલાઈન"),
    "link": ("ઓનલાઈન હોય તો લિંક તથા વેબસાઇટની વિગત", "ઓનલાઈન હોય િો ણલિંક િથા િેબસાઇટની તિગિ"),
    "office": ("અરજી કઈ કચેરી ખાતે કરવાની રહેશે", "અરજ ીકઈ કચેરી ખાિે કરિાની રહશે ે"),
    "deadline": ("અરજી કરવાની છેલ્લી તારીખ",),
    # Office-contact rows are intentionally not confused with eligibility or steps.
    "other": ("યોજના અમલીકરણ થતી હોય તેને લાગુ પડતી જિલ્લા કચેરીનું નામ તથા જિલ્લા અધિકારીનો હોદ્દો",
              "યોજના અમલીકરણ થતી હોય તેને લાગુ પડતી તાલુકા કચેરીનું નામ તથા તાલુકા અધિકારીનો હોદ્દો",
              "યોજના અમલીકરણ થતી હોય તેને લાગુ પડતી ગ્રામ્ય કચેરીનું નામ તથા ગ્રામ્ય અધિકારીનો હોદ્દો",
              "રાજ્ય કક્ષાએ લાગુ પડતા સંબંધિત ખાતાનાં વડાની કચેરીનું નામ અને હોદ્દો"),
}
LABEL_KEYS = {field: tuple(skeleton(label) for label in labels) for field, labels in LABELS.items()}
LABEL_CACHE = {}


def label_field(label):
    if label in LABEL_CACHE:
        return LABEL_CACHE[label]
    key = skeleton(label)
    if len(key) < 5:
        return None
    ranked = sorted(((max(SequenceMatcher(None, key, k, autojunk=False).ratio() for k in keys), f)
                     for f, keys in LABEL_KEYS.items()), reverse=True)
    score, field = ranked[0]
    result = field if score >= 0.79 and score - ranked[1][0] >= 0.08 and field != "other" else None
    LABEL_CACHE[label] = result
    return result


def scope_hint(cells):
    key = skeleton(" ".join(cell["text"] for cell in cells))
    state = "rjy" in key or "ryj" in key
    central = "kndr" in key or "knrd" in key or "knr" in key
    return ("shared_funding_hint" if state and central else "state_funding_hint" if state
            else "central_funding_hint" if central else "unknown")


def extract_entries(page_records):
    entries, current = [], None
    last_page = None
    for record in page_records:
        n, heading = record["page"], record.get("header")
        if heading:
            current = {"title": heading, "pages": [n], "fields": {},
                       "font_encoding": "legacy_glyphs_unverified"}
            entries.append(current)
        elif current is None or last_page != n - 1:
            current = None
        cells = []
        for table in record.get("tables", []):
            for index, row in enumerate(table["rows"], 1):
                if len(row) != 2 or not all(isinstance(x, str) for x in row):
                    continue
                label, value = row
                key = label_field(" ".join(label.split()))
                if key and value.strip() and value.strip() not in ("-", "–", "—"):
                    cells.append((key, {"page": n, "row": index, "table_label": label, "text": value}))
        # Continuation pages need a recognized field, not just a neighbouring index table.
        if not heading and (not cells or record.get("is_index")):
            current = None
        if current is not None and cells:
            if n not in current["pages"]:
                current["pages"].append(n)
            for key, cell in cells:
                current["fields"].setdefault(key, []).append(cell)
        last_page = n
    for entry in entries:
        entry["historical_scope_hint"] = scope_hint(entry["fields"].get("scope", []))
    return entries


def extract_pdf(path):
    import fitz
    with Path(path).open("rb") as stream:
        raw = stream.read(MAX_PDF + 1)
    if len(raw) > MAX_PDF or not raw.startswith(b"%PDF-"):
        raise ValueError("Invalid or oversized PDF")
    doc = fitz.open(stream=raw, filetype="pdf")
    if doc.needs_pass or not 0 < len(doc) <= MAX_PAGES:
        raise ValueError("Unsupported PDF")
    page_records, errors, readable = [], [], 0
    for n, page in enumerate(doc, 1):
        text = page.get_text("text")
        readable += bool(text.strip())
        # Detect heading before tables. TOC rows have no colon; ignore them.
        top = page.get_text("text", clip=fitz.Rect(0, 0, page.rect.width, min(150, page.rect.height)))
        match = HEADER.search(top)
        heading = match[1].strip() if match else None
        # Avoid attempting expensive table detection on front matter or empty pages.
        tables = []
        if heading or (page_records and page_records[-1].get("header")) or "યોજના" in text or "અરજ" in text:
            try:
                for table in page.find_tables().tables:
                    if table.col_count == 2:
                        tables.append({"bbox": table.bbox, "rows": table.extract()})
            except Exception as error:
                errors.append({"page": n, "error": type(error).__name__})
        if heading and tables:
            # Include a wrapped heading above the first table, but not the table's cells.
            top = page.get_text("text", clip=fitz.Rect(0, 0, page.rect.width, min(t["bbox"][1] for t in tables)))
            match = HEADER.search(top)
            if match:
                remaining = top[match.end():].strip()
                if remaining and len(remaining) <= 240 and not remaining.isdecimal():
                    heading = match[1].strip() + " " + " ".join(remaining.split())
        page_records.append({"page": n, "header": heading, "tables": tables,
                             "is_index": bool(re.search(r"અ[^\n]{0,12}કા\s*$", top, re.M) and not heading)})
    return {"pdf_sha256": hashlib.sha256(raw).hexdigest(), "pages": len(doc),
            "nonempty_text_pages": readable, "entries": extract_entries(page_records),
            "table_errors": errors}


if __name__ == "__main__":
    source, destination = sys.argv[1:3]
    with Path(destination).open("x", encoding="utf-8") as stream:
        json.dump(extract_pdf(source), stream, ensure_ascii=False)
