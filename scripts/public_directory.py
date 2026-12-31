"""Build a public discovery feed from today's report and prior sightings."""
import json
import re
import unicodedata
from datetime import datetime, timedelta, timezone
from pathlib import Path
from urllib.parse import urlsplit

from regional_indexes import CHD, DHE
from district_portals import same_publisher
from collect_indexes import REGIONS, BUDGET, CENTRAL, HORT, KERALA, DISTRICTS, MSME, SOURCE
from bihar_source_policy import sources as bihar_sources
from bihar_sources import official_url

SOURCES = {**{s["index_url"]: s["name"] for s in bihar_sources()}, CENTRAL: "DBT Bharat", HORT: "Bihar Horticulture", KERALA: "Kerala Social Justice",
           MSME: "Ministry of MSME", SOURCE: "Bihar DBT", **DISTRICTS, **REGIONS,
           **{url: f"Union Budget 2026-27 · {label} · Application status unverified"
              for url, label in BUDGET.items()}}


def key(name):
    return " ".join(unicodedata.normalize("NFKC", name).casefold().split())


def public_url(source, raw):
    # Only link directly to paths on the source portal. Avoid external URLs.
    try:
        parts = urlsplit(raw)
        if (same_publisher(source, raw)
                and not re.search(r"[\s\\]", raw) and len(raw) <= 1024
                and (not parts.query or re.fullmatch(r"scheme_id=[\w%=-]+", parts.query))):
            return raw
    except ValueError:
        pass
    return source


def build(reports, previous):
    now = datetime.now(timezone.utc)
    cutoff = (now - timedelta(days=7)).date().isoformat()
    entries = {}
    refreshed = {r["source"] for r in reports if r["count"] and r["source"] in (CHD, DHE)}
    current_ids = {row["source_id"] for r in reports if r["source"] in refreshed
                   for row in r.get("candidates", [])}
    for item in previous:
        if item["source"] in refreshed:
            # Keep first-seen dates only for titles still present after filtering.
            if item["id"] not in current_ids:
                continue
        if item["source"] in SOURCES and item["seen"] >= cutoff:
            entries[item["source"], item["id"]] = item
    original = set(entries)
    seen = set()
    successful = 0
    for report in reports:
        source = report["source"]
        if source not in SOURCES or not report["count"]:
            continue
        successful += 1
        for row in report["candidates"]:
            name = " ".join(row["name"].split())
            if not 3 <= len(name) <= 450:
                continue
            identity = source, row["source_id"]
            seen.add(identity)
            date = report["collected_at"][:10]
            first = entries.get(identity, {}).get("first", date)
            entries[identity] = dict(id=identity[1], name=name, source=source,
                                     publisher=SOURCES[source], first=first, seen=date,
                                     url=public_url(source, row.get("listed_url") or source))
            if row.get("export_provenance") and official_url(row.get("listed_url")):
                entries[source, identity[1]]["url"] = row["listed_url"]
            if row.get("export_provenance"):
                entries[source, identity[1]]["export_provenance"] = row["export_provenance"]
                entries[source, identity[1]]["export_facts"] = row["export_facts"]
    if not seen:
        raise SystemExit("No publishable source data. Preserve previous feed.")
    unique = {}
    for item in sorted(entries.values(), key=lambda v: (v["seen"], v["first"]), reverse=True):
        unique.setdefault((key(item["name"]), item["source"]), item)
    items = sorted(unique.values(), key=lambda v: v["first"], reverse=True)
    print(f"Discovery feed: {len(items)} listings, {len(seen - original)} new source IDs, "
          f"{successful}/{len(reports)} indexes with listings")
    source_failures = [
        {"source": report.get("source"),
         "failure_types": report.get("failure_types", []) or ["unclassified"]}
        for report in reports if report.get("error")
    ]
    explicit_empty_sources = sorted({
        report["source"] for report in reports
        if report.get("source_status") == "explicit_empty_index" and not report.get("error")
    })
    print(f"Readable indexes including confirmed empty: {successful + len(explicit_empty_sources)}/{len(reports)}; "
          f"confirmed empty: {len(explicit_empty_sources)}")
    return dict(updated=now.isoformat(), successful=successful, sources=len(reports),
                readable_indexes=successful + len(explicit_empty_sources),
                explicit_empty_sources=explicit_empty_sources,
                source_failures=source_failures, items=items)


if __name__ == "__main__":
    prior = Path("previous.json")
    old = json.loads(prior.read_text(encoding="utf-8"))["items"] if prior.exists() else []
    result = build(json.loads(Path("scheme-review.json").read_text(encoding="utf-8")), old)
    Path("directory.json").write_text(json.dumps(result, ensure_ascii=False), encoding="utf-8")


