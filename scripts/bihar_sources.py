"""Bihar index adapters and explicitly reviewed, local official-export fallback."""
import hashlib
import json
import re
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urljoin, urlsplit

if __package__:
    from .bihar_source_policy import ROOT, reviewed, source_for_index
    from .source_access import check_robots, guarded_open, require_access
else:
    from bihar_source_policy import ROOT, reviewed, source_for_index
    from source_access import check_robots, guarded_open, require_access

MAX_BYTES = 8 * 1024 * 1024


def safe_detail(source, href):
    if not isinstance(href, str) or not href:
        return None
    try:
        url = urljoin(source["index_url"], href)
        p = urlsplit(url)
        if (p.scheme != "https" or p.netloc != source["host"] or p.query or p.fragment
                or not any(p.path.startswith(prefix) for prefix in source["detail_prefixes"])
                or re.search(r"[\\\s]", url)):
            return None
        return url
    except ValueError:
        return None


def candidate(source, name, detail=None):
    name = " ".join(name.split()).strip()
    if not 4 <= len(name) <= 240 or not name.isprintable():
        return None
    url = safe_detail(source, detail) if detail else None
    uid = hashlib.sha256((source["key"] + "|" + (url or name.casefold())).encode()).hexdigest()[:24]
    return dict(source_id=uid, name=name, department=source["name"],
                listed_url=url or source["index_url"], review_status="needs_review")


class BiharIndex(HTMLParser):
    def __init__(self, source):
        super().__init__(convert_charrefs=True)
        self.source = source
        self.rows = []
        self.cells = []
        self.cell = None
        self.cell_link = None
        self.link = None
        self.link_text = []
        self.skip = False

    def handle_starttag(self, tag, attrs):
        if tag in ("script", "style"):
            self.skip = True
        if self.skip:
            return
        if tag == "tr":
            self.cells = []
        if tag in ("td", "th"):
            self.cell, self.cell_link = [], None
        if tag == "a":
            self.link = dict(attrs).get("href") or ""
            self.link_text = []
            if self.cell is not None:
                self.cell_link = self.link

    def handle_data(self, data):
        if self.skip:
            return
        if self.cell is not None:
            self.cell.append(data)
        if self.link is not None:
            self.link_text.append(data)

    def handle_endtag(self, tag):
        if tag in ("script", "style"):
            self.skip = False
            return
        if self.skip:
            return
        if tag == "a" and self.link is not None:
            if self.source["key"] == "msme":
                link = safe_detail(self.source, self.link)
                # Only individual scheme pages, never navigation or login.
                if (link and re.fullmatch(r"/schemes/[a-zA-Z0-9_-]+", urlsplit(link).path)
                        and urlsplit(link).path.casefold() not in ("/schemes/state", "/schemes/central")):
                    name = " ".join(self.link_text).strip()
                    name = re.sub(r"\s*Govt\. of (?:Bihar|India)\s*$", "", name, flags=re.I).strip()
                    name = re.sub(r"^[A-Z0-9-]{2,12}\s+(?=[A-Z])", "", name)
                    item = candidate(self.source, name, link)
                    if item:
                        self.rows.append(item)
            self.link = None
        if tag in ("td", "th") and self.cell is not None:
            self.cells.append((" ".join(self.cell).strip(), self.cell_link))
            self.cell, self.cell_link = None, None
        if tag == "tr" and self.source["key"] == "agriculture":
            # The source has a serial-number and scheme-name table.
            if len(self.cells) == 2:
                serial, (name, href) = self.cells[0][0], self.cells[1]
                if re.fullmatch(r"\d+[.)]?", serial):
                    item = candidate(self.source, name, href)
                    if item:
                        self.rows.append(item)


def parse_index(source, html):
    if source["key"] not in ("agriculture", "msme"):
        raise PermissionError("No reviewed scheme parser for this source")
    parser = BiharIndex(source)
    parser.feed(html)
    parser.close()
    unique = {row["source_id"]: row for row in parser.rows}
    if not unique:
        raise ValueError("No recognized Bihar scheme rows")
    return list(unique.values())


def fetch_index(url):
    source = source_for_index(url)
    if not source:
        raise ValueError("Unknown Bihar index")
    if source["key"] not in ("agriculture", "msme"):
        raise PermissionError("No reviewed scheme parser for this source")
    require_access(url)
    check_robots(url)
    with guarded_open(url, timeout=22, same_origin=True) as response:
        if response.geturl() != url:
            raise ValueError("Unexpected Bihar index redirect")
        raw = response.read(MAX_BYTES + 1)
    if len(raw) > MAX_BYTES:
        raise ValueError("Bihar index exceeds size limit")
    return parse_index(source, raw.decode("utf-8-sig"))


def official_url(value):
    if not isinstance(value, str):
        return None
    try:
        p = urlsplit(value)
        host = (p.hostname or "").casefold()
        if (p.scheme == "https" and not p.username and not p.password
                and p.port is None and not p.fragment and not p.query
                and (host.endswith(".gov.in") or host.endswith(".nic.in"))):
            return value
    except ValueError:
        pass
    return None


def export_facts(item):
    """Only public scheme facts; never accept arbitrary export columns."""
    result = {}
    description = item.get("description")
    if isinstance(description, str) and 0 < len(description.strip()) <= 4000:
        result["description"] = description.strip()
    for key in ("benefits", "eligibility_evidence", "required_documents", "application_steps"):
        value = item.get(key)
        if isinstance(value, list) and len(value) <= 30 and all(
                isinstance(v, str) and 0 < len(v.strip()) <= 500 for v in value):
            result[key] = [v.strip() for v in value]
    return result


def read_reviewed_export(source):
    """Read only a pinned, reviewed official export committed under data/bihar_exports."""
    spec = source.get("export")
    if not reviewed(spec):
        raise PermissionError("No reviewed official export")
    dataset = official_url(spec.get("dataset_url"))
    license_url = official_url(spec.get("license_url"))
    if not dataset or not license_url:
        raise ValueError("Official dataset and license URLs required")
    relative = spec.get("file")
    if not isinstance(relative, str):
        raise ValueError("Export file missing")
    base = (ROOT / "data/bihar_exports").resolve()
    path = (ROOT / relative).resolve()
    if not path.is_relative_to(base) or path.suffix != ".json":
        raise ValueError("Export must be a JSON file under data/bihar_exports")
    with path.open("rb") as stream:
        raw = stream.read(MAX_BYTES + 1)
    if len(raw) > MAX_BYTES or hashlib.sha256(raw).hexdigest() != spec.get("sha256"):
        raise ValueError("Export size or SHA-256 mismatch")
    data = json.loads(raw)
    if data.get("source_key") != source["key"] or not isinstance(data.get("schemes"), list):
        raise ValueError("Invalid export source or schema")
    rows = {}
    for item in data["schemes"]:
        if not isinstance(item, dict) or not isinstance(item.get("name"), str):
            raise ValueError("Invalid export row")
        row = candidate(source, item["name"], item.get("url"))
        # A reviewed export may point to another official department's detail page.
        detail = official_url(item.get("url"))
        if detail:
            row["listed_url"] = detail
        if row is None:
            raise ValueError("Invalid export scheme name")
        row["export_facts"] = export_facts(item)
        row["export_provenance"] = {"dataset_url": dataset, "license_url": license_url,
                                    "reviewed_on": spec["reviewed_on"], "sha256": spec["sha256"]}
        rows[row["source_id"]] = row
    if not rows:
        raise ValueError("Empty official export")
    return list(rows.values())
