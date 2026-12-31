"""Collect Bihar DBT index rows for review. Never write to the public catalogue."""
import argparse
import json
import re
from datetime import datetime, timezone
from html.parser import HTMLParser
from pathlib import Path
if __package__:
    from .source_access import guarded_open as urlopen, check_robots
else:
    from source_access import guarded_open as urlopen, check_robots

SOURCE = "https://dbt.bihar.gov.in/wp/SchemeList.aspx"
LIMIT = 8 * 1024 * 1024
FIELDS = ("department", "scheme type", "scheme name", "dbt code", "last update")


class Rows(HTMLParser):
    def __init__(self):
        super().__init__()
        self.rows = []
        self.row = []
        self.cell = None

    def handle_starttag(self, tag, attrs):
        if tag == "tr":
            self.row = []
        elif tag in ("td", "th"):
            self.cell = []
        elif tag == "br" and self.cell is not None:
            self.cell.append(" ")

    def handle_data(self, data):
        if self.cell is not None:
            self.cell.append(data)

    def handle_endtag(self, tag):
        if tag in ("td", "th") and self.cell is not None:
            self.row.append(" ".join("".join(self.cell).split()))
            self.cell = None
        elif tag == "tr" and self.row:
            self.rows.append(self.row)
            self.row = []


def collect(html):
    table = Rows()
    table.feed(html)
    table.close()
    columns = None
    records = {}
    skipped = 0
    for row in table.rows:
        labels = [v.casefold().strip(" :") for v in row]
        if all(key in labels for key in FIELDS):
            columns = [labels.index(key) for key in FIELDS]
            continue
        if columns is None:
            continue
        if len(row) <= max(columns):
            skipped += 1
            continue
        department, kind, name, code, updated = (row[i] for i in columns)
        code = code.upper()
        if not name or not kind or not re.fullmatch(r"[A-Z0-9_-]{3,32}", code):
            skipped += 1
            continue
        item = dict(source_id="bihar-dbt/" + code, department=department or None,
                    scheme_type=kind, name=name, registry_update=updated,
                    review_status="needs_review")
        if code in records and records[code] != item:
            raise ValueError(f"Conflicting registry rows for {code}")
        records[code] = item
    if not records:
        raise ValueError("No DBT records found. Check response, table headings and pagination.")
    return [records[k] for k in sorted(records)], skipped


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--html", type=Path, help="Saved public registry HTML")
    parser.add_argument("--previous", type=Path, help="Earlier report for comparison")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    if args.html:
        raw = args.html.read_bytes()
    else:
        from scripts.import_hf_bihar import approved_source
        if not approved_source(SOURCE):
            raise SystemExit("Bihar DBT registry access and reuse require a reviewed source policy")
        check_robots(SOURCE)
        with urlopen(SOURCE, timeout=30) as response:
            if response.url != SOURCE:
                raise ValueError("Registry redirected. Review the new source before import.")
            raw = response.read(LIMIT + 1)
    if len(raw) > LIMIT:
        raise ValueError("Registry exceeds size limit")
    rows, skipped = collect(raw.decode("utf-8-sig"))
    report = dict(source=SOURCE, input_mode="file" if args.html else "online",
                  collected_at=datetime.now(timezone.utc).isoformat(),
                  count=len(rows), skipped_rows=skipped, candidates=rows)
    if args.previous:
        previous = json.loads(args.previous.read_text(encoding="utf-8"))
        if previous["source"] != SOURCE:
            raise ValueError("Different registry in previous report")
        old = {r["source_id"]: r for r in previous["candidates"]}
        new = {r["source_id"]: r for r in rows}
        report["added"] = sorted(new.keys() - old.keys())
        report["changed"] = sorted(k for k in old.keys() & new.keys() if old[k] != new[k])
        report["missing_from_snapshot"] = sorted(old.keys() - new.keys())
    with args.output.open("x", encoding="utf-8") as out:
        json.dump(report, out, indent=2, ensure_ascii=False)
        out.write("\n")
    print(f"{len(rows)} distinct DBT codes for review, {skipped} skipped rows")


if __name__ == "__main__":
    main()
