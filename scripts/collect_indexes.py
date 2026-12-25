"""Bulk discovery from public government indexes. Outputs review candidates only."""
import hashlib
import json
import re
from datetime import datetime, timezone
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urljoin, urlsplit
from urllib.request import urlopen

from collect_bihar_dbt import SOURCE, LIMIT, collect

CENTRAL = "https://www.dbtbharat.gov.in/central-scheme/list"
HORT = "https://horticulture.bihar.gov.in/SchemeDashboard.aspx"


class Index(HTMLParser):
    def __init__(self, url):
        super().__init__()
        self.url = url
        self.department = ""
        self.last = ""
        self.anchor = None
        self.items = {}
        self.li = None
        self.ignore = False

    def add(self, name, link):
        name = " ".join(name.split())
        if not name or len(name) > 450:
            return
        target = urljoin(self.url, link)
        if urlsplit(target).scheme != "https" or link.startswith("#"):
            target = self.url
        key = "|".join([self.url, self.department, name.casefold()])
        uid = hashlib.sha256(key.encode()).hexdigest()[:24]
        self.items[uid] = dict(source_id=uid, name=name, department=self.department,
                               listed_url=target, review_status="needs_review")

    def handle_starttag(self, tag, attrs):
        if tag in ("script", "style"):
            self.ignore = True
        if tag == "li":
            self.li = []
            self.link = ""
        if tag == "a":
            self.anchor = dict(attrs).get("href") or ""
            if self.li is not None:
                self.link = self.anchor

    def handle_data(self, data):
        s = " ".join(data.split())
        if self.ignore or not s:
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
        if tag == "a":
            self.anchor = None
        if tag == "li" and self.li is not None:
            if self.url == CENTRAL and self.department:
                self.add(" ".join(self.li), self.link)
            self.li = None


def fetch(url):
    with urlopen(url, timeout=15) as response:
        if response.url != url:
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


def main():
    reports = []
    for url in (CENTRAL, HORT, SOURCE):
        report = dict(source=url, collected_at=datetime.now(timezone.utc).isoformat())
        try:
            rows, skipped = fetch(url)
            report.update(candidates=rows, count=len(rows), skipped_rows=skipped)
            print(url, len(rows), "candidates")
        except (OSError, ValueError) as exc:
            report.update(error=str(exc), count=0)
            print(f"::warning::Unavailable {url} - {type(exc).__name__} {str(exc)[:150]}")
        reports.append(report)
    Path("scheme-review.json").write_text(
        json.dumps(reports, ensure_ascii=False, indent=2), encoding="utf-8")
    if not any(r["count"] for r in reports):
        raise SystemExit("All sources unavailable")


if __name__ == "__main__":
    main()
