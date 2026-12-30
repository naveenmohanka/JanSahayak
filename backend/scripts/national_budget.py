"""Discover named programmes, never infer application status from spending."""
import hashlib
import re
import subprocess
if __package__:
    from .source_access import guarded_open as urlopen
else:
    from source_access import guarded_open as urlopen

BUDGET = {
    "https://www.indiabudget.gov.in/doc/eb/stat4a.pdf": "Centrally Sponsored Schemes",
    "https://www.indiabudget.gov.in/doc/eb/stat4b.pdf": "Central Sector Schemes",
}
AMOUNT = re.compile(r"(?<!\S)(?:-?[\d,]+\.\d{2}|\.{3})(?=\s|$)")
PROGRAMME = re.compile(
    r"\b(schemes?|yojna|yojana|mission|abhiyan|scholarships?|fellowships?|"
    r"pensions?|subsidy|insurance|pradhan mantri|PM[- ]\w+|programme|"
    r"student loans?|interest subvention|stipends?|kaushal|nidhi)\b", re.I)
EXCLUDE = re.compile(r"^(?:other |total|less\b|recoveries|investment in|transfer to|"
                     r"grants? to|capital outlay|establishment|contribution to)", re.I)


def parse(source, document):
    label = BUDGET[source]
    normalized = " ".join(document.upper().split())
    if label.upper() not in normalized or "2026-2027" not in normalized:
        raise ValueError("Budget edition or heading changed")
    found = {}
    for page, body in enumerate(document.split("\f"), 1):
        blocks = re.split(r"(?m)^\s*(?:\d+\.\s+|Demand\s*No\.|Grand Total)", body)
        for block in blocks[1:]:
            if not re.match(r"[A-Za-z(]", block):
                continue
            lines = []
            amounts = []
            for line in block.splitlines():
                if "Expenditure Profile" in line or "Statement " in line:
                    break
                amounts.extend(AMOUNT.findall(line))
                lines.append(AMOUNT.sub(" ", line))
            if len(amounts) != 12 or amounts[-1] == "...":
                continue
            if float(amounts[-1].replace(",", "")) <= 0:
                continue
            name = " ".join(" ".join(lines).replace("\x02", "-").split())
            if not (6 <= len(name) <= 300 and PROGRAMME.search(name)):
                continue
            if EXCLUDE.search(name) or not name.isprintable() or "..." in name:
                continue
            uid = hashlib.sha256((source + "|" + name.casefold()).encode()).hexdigest()[:24]
            found[uid] = dict(source_id=uid, name=name, department=label,
                              listed_url=f"{source}#page={page}", review_status="needs_review",
                              source_type="budget_line", fiscal_year="2026-27")
    if len(found) < 10:
        raise ValueError("Too few recognized programmes")
    return list(found.values()), None


def read_budget(source):
    limit = 8 * 1024 * 1024
    with urlopen(source, timeout=25) as response:
        if response.url not in (source, source.replace("www.", "")):
            raise ValueError("Unexpected budget redirect")
        data = response.read(limit + 1)
    if len(data) > limit or not data.startswith(b"%PDF-"):
        raise ValueError("Expected bounded PDF")
    try:
        result = subprocess.run(["pdftotext", "-layout", "-", "-"], input=data,
                                capture_output=True, timeout=25, check=True)
    except subprocess.SubprocessError as exc:
        raise ValueError("PDF extraction failed") from exc
    return parse(source, result.stdout.decode("utf-8"))
