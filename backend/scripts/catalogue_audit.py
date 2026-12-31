"""Create a 20-scheme manual audit from the public JanSahayak catalogue; report labels."""
import argparse
from collections import Counter
import csv
from datetime import datetime, timezone
import json
from pathlib import Path
import time
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import urlopen

API = "https://jansahayak-backend-bxv9.onrender.com/v2/schemes"
FIELDS = ("eligibility", "benefits", "documents", "dates", "link")
STATUSES = {"correct", "wrong", "unknown"}
COLUMNS = ["canonical_id", "scheme", "category", "states", "last_checked",
           "eligibility", "benefits", "documents", "dates", "link", "application_link",
           "source_references", *[f"{field}_judgment" for field in FIELDS], "notes"]


def public_page(offset):
    params = urlencode({"limit": 100, "offset": offset, "visibility": "current",
                        "classification": "VERIFIED_SCHEME"})
    for attempt in range(3):
        try:
            with urlopen(f"{API}?{params}", timeout=70) as response:
                if response.geturl() != f"{API}?{params}":
                    raise ValueError("Unexpected catalogue redirect")
                return json.load(response)
        except HTTPError as error:
            if error.code not in (429, 502, 503, 504) or attempt == 2:
                raise
        except (URLError, TimeoutError):
            if attempt == 2:
                raise
        time.sleep(5 * (attempt + 1))


def load_public(fetch=public_page):
    rows, seen = [], set()
    total = None
    for offset in range(0, 10000, 100):
        page = fetch(offset)
        if not isinstance(page["total"], int) or page["total"] < 0 or page["total"] > 10000:
            raise ValueError("Invalid catalogue total")
        if total is None:
            total = page["total"]
        if page["total"] != total:
            raise ValueError("Catalogue changed during pagination; rerun")
        items = page["items"]
        if len(items) != min(100, total - offset):
            raise ValueError("Incomplete catalogue page")
        for item in items:
            identifier = item["canonical_id"]
            if identifier in seen or item["classification"] != "VERIFIED_SCHEME":
                raise ValueError("Unexpected duplicate or private record")
            if (item.get("application_lifecycle") or {}).get("status") == "ARCHIVED":
                raise ValueError("Unexpected archived record")
            seen.add(identifier)
            rows.append(item)
        if len(rows) == total:
            return rows
    raise ValueError("Catalogue exceeds audit pagination bound")


def sample(rows, size=20):
    """Prioritize Bihar education, then Bihar, then a diverse state/category sample."""
    def bihar(row):
        states = {str(s).casefold() for s in row.get("applicable_states", [])}
        return "bihar" in states and row.get("geographic_scope_known", False)

    def education(row):
        name = row["canonical_name"].casefold()
        cat = str(row.get("category", "")).casefold()
        return any(token in name or token in cat for token in
                   ("education", "student", "scholarship", "school", "college", "विद्यार्थी", "छात्र"))

    ordered = sorted(rows, key=lambda row: row["canonical_id"])
    selected = sorted((r for r in ordered if bihar(r) and education(r)),
                      key=lambda r: (r["canonical_id"] != "BR-BSCC-001", r["canonical_id"]))[:8]
    used = {r["canonical_id"] for r in selected}
    for r in ordered:
        if len(selected) >= 12:
            break
        if bihar(r) and r["canonical_id"] not in used:
            selected.append(r)
            used.add(r["canonical_id"])
    groups = {}
    for row in ordered:
        if row["canonical_id"] not in used:
            key = (tuple(sorted(row.get("applicable_states", []))), str(row.get("category", "")))
            groups.setdefault(key, []).append(row)
    while len(selected) < size and groups:
        for key in list(groups):
            selected.append(groups[key].pop(0))
            if not groups[key]:
                del groups[key]
            if len(selected) >= size:
                break
    return selected[:size]


def cell(value):
    # Prevent spreadsheet formula execution while preserving readable evidence.
    if value is None or value == "" or value == [] or value == {}:
        return "Unknown"
    text = value if isinstance(value, str) else json.dumps(value, ensure_ascii=False, sort_keys=True)
    return "'" + text if text.lstrip().startswith(("=", "+", "-", "@")) else text


def audit_row(item):
    eligibility = {"evidence": item.get("eligibility_evidence") or [],
                   "conditions": item.get("eligibility_conditions") or [],
                   "rule_groups": item.get("eligibility_rule_groups") or []}
    eligibility = eligibility if any(eligibility.values()) else None
    dates = {"deadline": item.get("application_deadline"), "window": item.get("application_window"),
             "lifecycle": item.get("application_lifecycle")}
    return {"canonical_id": cell(item["canonical_id"]), "scheme": cell(item["canonical_name"]),
            "category": cell(item.get("category")), "states": cell(item.get("applicable_states")),
            "last_checked": cell(item.get("last_verified_at")), "eligibility": cell(eligibility),
            "benefits": cell(item.get("benefits")), "documents": cell(item.get("required_documents")),
            "dates": cell(dates), "link": cell(item.get("official_information_url")),
            "application_link": cell(item.get("official_application_url")),
            "source_references": cell(item.get("source_references")),
            **{f"{field}_judgment": "" for field in FIELDS}, "notes": ""}


def report(rows):
    by_field = {field: Counter() for field in FIELDS}
    errors = []
    seen = set()
    for row in rows:
        key = row["canonical_id"]
        if not key or key in seen:
            raise ValueError("Missing or duplicate audit scheme ID")
        seen.add(key)
        for field in FIELDS:
            status = row[f"{field}_judgment"].strip().casefold()
            if status and status not in STATUSES:
                raise ValueError(f"Invalid judgment for {key}/{field}")
            by_field[field][status or "unreviewed"] += 1
            if status == "wrong":
                errors.append({"id": key, "field": field, "notes": row["notes"]})
    return {"schemes": len(rows), "fields": {k: dict(v) for k, v in by_field.items()},
            "wrong_fields": len(errors), "wrong_schemes": len({e["id"] for e in errors}), "errors": errors}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    export = sub.add_parser("export")
    export.add_argument("output", type=Path)
    check = sub.add_parser("report")
    check.add_argument("input", type=Path)
    args = parser.parse_args()
    if args.command == "export":
        rows = load_public()
        chosen = sample(rows)
        if len(chosen) < 15:
            raise SystemExit("Fewer than 15 published records; refusing to present a complete sample")
        with args.output.open("w", encoding="utf-8-sig", newline="") as stream:
            writer = csv.DictWriter(stream, fieldnames=COLUMNS)
            writer.writeheader()
            writer.writerows(audit_row(item) for item in chosen)
        print(json.dumps({"source": API, "retrieved_at_utc": datetime.now(timezone.utc).isoformat(),
                          "published_returned_by_api": len(rows), "sample": len(chosen),
                          "manual_review": "not_started"}))
    else:
        with args.input.open(encoding="utf-8-sig", newline="") as stream:
            result = report(list(csv.DictReader(stream)))
        print(json.dumps(result, ensure_ascii=False, indent=2))
        raise SystemExit(1 if result["wrong_fields"] else 0)


if __name__ == "__main__":
    main()
