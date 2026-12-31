"""Scoped DCE scholarship directory. Only DCE-owned rows are research evidence."""
from html.parser import HTMLParser

from scripts.candidate_research import text_key

SOURCE = "https://tndce.tn.gov.in/Home/scholarship"
OWNERS = {"directorate of collegiate education government of tamil nadu",
          "directorarte of collegiate education"}


class ScholarshipTable(HTMLParser):
    def __init__(self):
        super().__init__()
        self.rows = []
        self.row = None
        self.cell = None
        self.hidden = 0

    def handle_starttag(self, tag, attrs):
        if tag in ("script", "style"):
            self.hidden += 1
        if tag == "tr":
            self.row = []
        elif tag == "td" and self.row is not None:
            self.cell = []
        elif tag == "br" and self.cell is not None:
            self.cell.append(" ")

    def handle_data(self, data):
        if self.cell is not None and not self.hidden:
            self.cell.append(data)

    def handle_endtag(self, tag):
        if tag in ("script", "style") and self.hidden:
            self.hidden -= 1
        if tag == "td" and self.cell is not None:
            self.row.append(" ".join("".join(self.cell).split()))
            self.cell = None
        if tag == "tr" and self.row is not None:
            row = self.row
            if len(row) == 6 and row[0].isdigit():
                self.rows.append(row)
            self.row = None


def title_key(title):
    key = text_key(title)
    suffix = " tamil nadu"
    return key[:-len(suffix)] if key.endswith(suffix) else key


def owned_rows(html):
    parser = ScholarshipTable()
    parser.feed(html)
    parser.close()
    return [r for r in parser.rows if text_key(r[2]) in OWNERS and r[1]]


def match_rows(html, candidates):
    by_title = {}
    for candidate in candidates:
        for name in [candidate["canonical_name"], *candidate.get("alternate_names", [])]:
            by_title.setdefault(title_key(name), set()).add(candidate["canonical_id"])
    result = {}
    for row in owned_rows(html):
        for identifier in by_title.get(title_key(row[1]), ()):
            result[identifier] = {SOURCE: {"directory": SOURCE, "match": "exact_dce_row"}}
    return result


def focused_row(html, name):
    matches = [r for r in owned_rows(html) if title_key(r[1]) == title_key(name)]
    if len(matches) != 1:
        raise ValueError("No unique DCE-owned scholarship row")
    row = matches[0]
    labels = ("Scholarship Name", "Provider Name", "Eligibility", "Benefits", "Application")
    return "\n".join(f"{label}: {value}" for label, value in zip(labels, row[1:])), row[1], []
