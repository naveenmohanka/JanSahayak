"""Isolate reviewed components on two multi-scheme Puducherry DIC pages."""
from html.parser import HTMLParser

from scripts.candidate_research import text_key

PUBLISHER = "District Industries Centre, Government of Puducherry"
COIR = "https://dic.py.gov.in/development-of-coir"
CRAFTS = "https://dic.py.gov.in/development-of-handicrafts"
PAGES = {COIR: "Development Of Coir", CRAFTS: "Development Of Handicrafts"}
# Exact pinned slug, dataset component, and official accordion title.
COMPONENTS = {
    COIR: (
        ("gccsa-dc", "Grant to Coir Cluster/Societies/Agency", "Grant To Coir Cluster / Societies / Agency"),
        ("gmmacl-dc", "Grant of Margin Money for Availing Capital Loan",
         "Grant Of Margin Money For Availing Capital Loan"),
        ("gsrmp-dc", "Grant to Subsidy for Raw Materials Procurement",
         "Grant To Subsidy For Raw Materials Procurement"),
        ("edp-dc", "Entrepreneurship Development Programme", "Entrepreneurship Development Programme In Coir"),
    ),
    CRAFTS: (("ghs-pudu", "Grant To Handicrafts Societies", "Grant To Handicrafts Societies"),),
}


def component(url, name, slug):
    for key, title, label in COMPONENTS.get(url, ()):
        if key == slug and text_key(name) == text_key(f"{title} Component of the {PAGES[url]} Scheme"):
            return label
    return None


def row_label(row, url):
    meta = row.get("hf_import") or {}
    if meta.get("state_hint") == "Puducherry":
        return component(url, row.get("canonical_name"), meta.get("slug"))
    return None


def pending(rows):
    targets = set()
    for row in rows:
        if row.get("classification") not in ("DISCOVERY_CANDIDATE", "NEEDS_REVIEW"):
            continue
        for url in PAGES:
            if row_label(row, url) and not any(r.get("url") == url for r in row.get("source_references") or []):
                targets.add(("Puducherry", url))
    return targets


class Sections(HTMLParser):
    """Accept paired header/body divs in the same visible Drupal accordion row."""

    def __init__(self, url):
        super().__init__()
        from scripts.autonomous_research import VOID
        self.void = VOID
        self.view_class = "view-id-" + url.rsplit("/", 1)[1].replace("-", "_")
        self.stack = []
        self.titles, self.headings, self.rows = [], [], {}
        self.view_count = 0
        self.fields = None

    def handle_starttag(self, tag, attrs):
        if tag in self.void:
            return
        if len(self.stack) >= 512:
            raise ValueError("Excessive nesting")
        attrs = dict(attrs)
        classes = set((attrs.get("class") or "").split())
        parent = self.stack[-1][1] if self.stack else None
        role = parent
        style = "".join((attrs.get("style") or "").lower().split())
        if (parent == "hidden" or tag in ("script", "style", "template", "noscript")
                or "hidden" in attrs or attrs.get("aria-hidden") == "true"
                or "display:none" in style or "visibility:hidden" in style):
            role = "hidden"
        elif tag in ("title", "h1"):
            role = tag
        elif tag == "div":
            if {self.view_class, "view-display-id-page"} <= classes:
                self.view_count += 1
                role = "view"
            elif "views-row" in classes and parent in ("view", "row", "header", "body"):
                if self.fields is not None:
                    raise ValueError("Nested component")
                self.fields = {}
                role = "row"
            elif self.fields is not None and classes & {"views-accordion-header", "views-field-body"}:
                role = "header" if "views-accordion-header" in classes else "body"
                if parent != "row" or role in self.fields or (role == "body" and "header" not in self.fields):
                    raise ValueError("Ambiguous component fields")
                self.fields[role] = []
        self.stack.append((tag, role, role == "row" and parent == "view"))

    def handle_data(self, value):
        if not self.stack or not value.strip():
            return
        value = " ".join(value.split())
        role = self.stack[-1][1]
        if role == "title":
            self.titles.append(value)
        elif role == "h1":
            self.headings.append(value)
        elif role in ("header", "body"):
            self.fields[role].append(value)

    def handle_endtag(self, tag):
        for i in range(len(self.stack) - 1, -1, -1):
            if self.stack[i][0] != tag:
                continue
            if any(t == "div" and role in ("view", "row", "header", "body")
                   for t, role, _ in self.stack[i+1:]):
                raise ValueError("Unclosed component")
            if self.stack[i][2]:
                label = " ".join(self.fields.get("header", []))
                body = " ".join(self.fields.get("body", []))
                if not label or not body or label in self.rows:
                    raise ValueError("Incomplete or duplicate component")
                self.rows[label] = body
                self.fields = None
            del self.stack[i:]
            break


def section_document(url, html, name):
    parser = Sections(url)
    parser.feed(html)
    parser.close()
    parent = PAGES[url]
    if (parser.titles != [f"{parent} | Official Website of {PUBLISHER}, India"]
            or parser.headings != [parent] or parser.view_count != 1 or parser.fields is not None
            or any(role == "view" for _, role, _ in parser.stack)):
        raise ValueError("Unexpected DIC programme page")
    labels = [label for _, _, label in COMPONENTS[url] if len(parser.rows.get(label, "")) >= 100]
    if not labels:
        raise ValueError("No reviewed DIC components found")
    if not name:
        # Discovery receives only titles, never a concatenation of unrelated claims.
        return {"url": url, "heading": parent, "section_titles": labels, "text": "", "links": []}
    for slug, _, label in COMPONENTS[url]:
        if label in labels and component(url, name, slug):
            return {"url": url, "heading": label, "text": (label + " " + parser.rows[label])[:24000],
                    "section_parent": parent, "links": []}
    raise ValueError("Missing reviewed component")


def section_quote(row, document):
    url = document.get("url")
    label = row_label(row, url)
    if (label and document.get("section_parent") == PAGES[url] and document.get("heading") == label
            and document.get("text", "").startswith(label + " ")):
        return label
    return None
