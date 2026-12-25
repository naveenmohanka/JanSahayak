"""Bulk discovery from public government indexes. Outputs review candidates only."""
import hashlib
import json
import re
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urljoin, urlsplit
from urllib.request import urlopen

from collect_bihar_dbt import SOURCE, LIMIT, collect

CENTRAL = "https://www.dbtbharat.gov.in/central-scheme/list"
HORT = "https://horticulture.bihar.gov.in/SchemeDashboard.aspx"


KERALA = "https://sjd.kerala.gov.in/schemes.php"
MUZAFFARPUR = "https://muzaffarpur.nic.in/schemes/"
CENTRAL_ALT = "https://dbtbharat.gov.in/central-scheme/list"


class Index(HTMLParser):
    def __init__(self, url):
        super().__init__()
        self.url = url
        self.department = ""
        self.last = ""
        self.anchor = None
        self.items = {}
        self.heading = None
        self.anchor_text = []
        self.li = None
        self.ignore = False

    def add(self, name, link):
        name = " ".join(name.split())
        if not name or len(name) > 450:
            return
        target = urljoin(self.url, link)
        if urlsplit(target).scheme != "https" or link.startswith("#"):
            target = self.url
        if self.url in (KERALA, MUZAFFARPUR):
            parsed = urlsplit(target)
            if parsed.netloc != urlsplit(self.url).netloc:
                return
            if self.url == KERALA:
                if parsed.path != "/scheme-info.php" or "scheme_id=" not in parsed.query:
                    return
            elif not parsed.path.startswith("/scheme/"):
                return
        key = "|".join([self.url, self.department, name.casefold()])
        if self.url in (KERALA, MUZAFFARPUR):
            key = target.split("#")[0]
        uid = hashlib.sha256(key.encode()).hexdigest()[:24]
        self.items[uid] = dict(source_id=uid, name=name, department=self.department,
                               listed_url=target, review_status="needs_review")

    def handle_starttag(self, tag, attrs):
        if tag in ("script", "style"):
            self.ignore = True
        if tag == "li":
            self.li = []
            self.link = ""
        if tag == "h2":
            self.heading = []
        if tag == "a":
            self.anchor_text = []
            self.anchor = (dict(attrs).get("href") or "").strip()
            if self.li is not None:
                self.link = self.anchor

    def handle_data(self, data):
        s = " ".join(data.split())
        if self.ignore or not s:
            return
        if self.url in (KERALA, MUZAFFARPUR):
            if self.heading is not None:
                self.heading.append(s)
            if self.anchor is not None:
                self.anchor_text.append(s)
            return
        if self.url == HORT:
            self.department = "Directorate of Horticulture, Bihar"
            if "आवेदन करें" in s:
                if self.last:
                    self.add(self.last, self.anchor or "")
                self.last = ""
            elif self.anchor is None and "विवरण" not in s and re.search("[अ-ह]", s):
                self.last = s
        elif self.li is not None:
            self.li.append(s)
        else:
            match = re.search(r"(.+?)\s*:\s*\d+\s+Schemes?", s, re.I)
            if match:
                self.department = match[1].strip()

    def handle_endtag(self, tag):
        if tag in ("script", "style"):
            self.ignore = False
        if tag == "h2" and self.heading is not None:
            self.last = " ".join(self.heading)
            self.heading = None
        if tag == "a":
            label = " ".join(self.anchor_text)
            if self.url == KERALA and self.anchor:
                self.department = "Social Justice Department, Kerala"
                self.add(label, self.anchor)
            elif self.url == MUZAFFARPUR and label.casefold() == "view details" and self.anchor:
                self.department = "Muzaffarpur District Administration (listing source)"
                self.add(self.last, self.anchor)
                self.last = ""
            self.anchor = None
        if tag == "li" and self.li is not None:
            if self.url == CENTRAL and self.department:
                self.add(" ".join(self.li), self.link)
            self.li = None


def fetch(url, endpoint):
    with urlopen(endpoint, timeout=22) as response:
        allowed = (CENTRAL, CENTRAL_ALT) if url == CENTRAL else (url,)
        if response.url not in allowed:
            raise ValueError("Unexpected redirect")
        data = response.read(LIMIT + 1)
    if len(data) > LIMIT:
        raise ValueError("Source exceeds size limit")
    html = data.decode("utf-8-sig")
    if url == SOURCE:
        return collect(html)
    parser = Index(url)
    parser.feed(html)
    parser.close()
    if not parser.items:
        raise ValueError("No recognized scheme rows")
    return list(parser.items.values()), None


def collect_source(url):
    report = dict(source=url, collected_at=datetime.now(timezone.utc).isoformat())
    endpoints = (CENTRAL_ALT, CENTRAL) if url == CENTRAL else (url,)
    errors = []
    for endpoint in endpoints:
        try:
            rows, skipped = fetch(url, endpoint)
            report.update(candidates=rows, count=len(rows), skipped_rows=skipped,
                          requested_url=endpoint)
            print(endpoint, len(rows), "candidates")
            return report
        except (OSError, ValueError, EOFError) as exc:
            errors.append(f"{type(exc).__name__} {str(exc)[:150]}")
    report.update(error=" | ".join(errors), count=0)
    print(f"::warning::Unavailable {url} - {report['error']}")
    return report


def main():
    with ThreadPoolExecutor(max_workers=5) as pool:
        reports = list(pool.map(collect_source, (CENTRAL, HORT, SOURCE, KERALA, MUZAFFARPUR)))
    Path("scheme-review.json").write_text(
        json.dumps(reports, ensure_ascii=False, indent=2), encoding="utf-8")
    if not any(r["count"] for r in reports):
        raise SystemExit("All sources unavailable")


if __name__ == "__main__":
    main()
