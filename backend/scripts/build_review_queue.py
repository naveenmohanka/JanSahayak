"""Build a deterministic, review-only queue from public feed and eligibility evidence.

No network access, database writes, rule generation or candidate promotion.
The optional prior state is a data-only artifact from a successful main run.
"""
import argparse
import hashlib
import json
from collections import Counter, defaultdict
from datetime import date, datetime, timezone
from pathlib import Path

from scripts.eligibility_language import unicode_key
from scripts.normalize_catalogue import DEFAULT_CURATED, DEFAULT_ALIASES, normalize_text

STATE_VERSION = 1
MAX_HISTORY_EVENTS = 500
HISTORY_DAYS = 30
MAX_STATE_ITEMS = 50000
CONFIRMED = {"PROPOSALS", "EVIDENCE_ONLY", "CONTEXT_EVIDENCE_ONLY", "NO_ELIGIBILITY_SECTION"}


def digest(value):
    data = json.dumps(value, ensure_ascii=False, sort_keys=True, separators=(",", ":"))
    return hashlib.sha256(data.encode("utf-8")).hexdigest()


def identity(row):
    # Include publisher URL: an identical external identifier can occur elsewhere.
    return digest([row["source"], row["id"]])[:24]


def feed_snapshot(feed):
    if not isinstance(feed.get("items"), list) or len(feed["items"]) > MAX_STATE_ITEMS:
        raise ValueError("Invalid or oversized public feed")
    snapshot = {}
    for row in feed["items"]:
        if not isinstance(row, dict) or not all(
            isinstance(row.get(k), str) and row[k].strip() for k in ("id", "source", "name")
        ):
            raise ValueError("Invalid listing in public feed")
        item = {k: normalize_text(row.get(k)) for k in ("id", "name", "source", "url", "publisher")}
        key = identity(row)
        if key in snapshot and snapshot[key] != item:
            raise ValueError("Conflicting public listing identity")
        snapshot[key] = item
    return snapshot


def event(kind, priority, key, day, **details):
    return {
        "task_id": digest([kind, key])[:24], "kind": kind, "priority": priority,
        "status": "NEEDS_REVIEW", "first_observed": day, **details,
    }


def duplicate_tasks(snapshot, curated, aliases, day):
    """Exact Unicode title/alias collisions; never assume equivalent eligibility."""
    names = defaultdict(dict)
    for key, row in snapshot.items():
        name = unicode_key(row["name"])
        if name:
            names[name][key] = {"kind": "listing", **row}
    for scheme in curated:
        key = unicode_key(scheme["name"])
        if key:
            names[key][scheme["scheme_id"]] = {
                "kind": "curated", "id": scheme["scheme_id"], "name": scheme["name"],
                "url": scheme.get("official_source"), "status": scheme.get("status"),
            }
    curated_by_id = {s["scheme_id"]: s for s in curated}
    for alias in aliases.get("aliases", []):
        scheme = curated_by_id.get(alias.get("canonical_id"))
        if not scheme:
            continue
        for name in [alias.get("canonical_name"), *alias.get("aliases", [])]:
            key = unicode_key(name)
            if key and key in names:
                names[key][scheme["scheme_id"]] = {
                    "kind": "curated", "id": scheme["scheme_id"], "name": scheme["name"],
                    "url": scheme.get("official_source"), "status": scheme.get("status"),
                }
    tasks = []
    for title, members in sorted(names.items()):
        if len(members) < 2 or not any(r["kind"] == "listing" for r in members.values()):
            continue
        rows = [members[k] for k in sorted(members)]
        curated_match = any(r["kind"] == "curated" for r in rows)
        tasks.append(event(
            "POSSIBLE_DUPLICATE", 1 if curated_match else 2, title, day,
            normalized_title=title, members=rows, member_count=len(rows),
            note="Title collision only; verify issuing authority, geography and scheme version before merging.",
        ))
    return tasks


def _timestamp(value):
    try:
        return datetime.fromisoformat(str(value).replace("Z", "+00:00")).astimezone(timezone.utc)
    except (TypeError, ValueError, OverflowError):
        return None


def previous_state(data):
    if data is None:
        return None
    if (data.get("schema_version") != STATE_VERSION
            or not isinstance(data.get("listings"), dict)
            or not isinstance(data.get("pages"), dict)
            or not isinstance(data.get("events"), list)
            or len(data["listings"]) > MAX_STATE_ITEMS
            or len(data["pages"]) > MAX_STATE_ITEMS
            or len(data["events"]) > MAX_HISTORY_EVENTS
            or not _timestamp(data.get("feed_updated"))):
        raise ValueError("Invalid prior review state")
    return data


def _page_key(page):
    identities = sorted({str(t.get("identity")) for t in page.get("targets", []) if t.get("identity")})
    return digest([page.get("url"), identities])[:24]


def _evidence_fingerprint(page):
    # Ignore retrieval time, HTML markup and page hash. Evidence snippets are
    # still bounded extraction, so a difference is not a confirmed policy change.
    evidence = [[normalize_text(x.get("section")), x.get("page_number"),
                 normalize_text(x.get("quote")), bool(x.get("truncated")),
                 bool(x.get("context_only"))] for x in page.get("evidence", [])]
    return digest(sorted(evidence, key=lambda x: json.dumps(x, ensure_ascii=False)))


def _is_recent(item, day):
    try:
        age = (date.fromisoformat(day) - date.fromisoformat(item["first_observed"])).days
    except (KeyError, TypeError, ValueError):
        return False
    return 0 <= age <= HISTORY_DAYS


def build_queue(feed, review, curated, aliases, previous=None):
    if review.get("status") != "REVIEW_ONLY" or review.get("stats", {}).get("auto_activated") != 0:
        raise ValueError("Expected review-only eligibility report")
    day = date.fromisoformat(review["day"]).isoformat()
    updated = feed.get("updated")
    if not _timestamp(updated):
        raise ValueError("Missing public feed timestamp")
    previous = previous_state(previous)
    if previous and _timestamp(updated) < _timestamp(previous["feed_updated"]):
        raise ValueError("Public feed is older than the previous review snapshot")
    snapshot = feed_snapshot(feed)
    if previous and not snapshot and previous["listings"]:
        raise ValueError("Empty public feed cannot replace a populated baseline")
    pages = dict(previous["pages"]) if previous else {}
    history = {item["task_id"]: item for item in (previous["events"] if previous else [])
               if _is_recent(item, day)}
    tasks = duplicate_tasks(snapshot, curated, aliases, day)
    events = []
    old = previous["listings"] if previous else {}
    if previous:
        for key in sorted(snapshot.keys() | old.keys()):
            current, prior = snapshot.get(key), old.get(key)
            if current == prior:
                continue
            if prior is None:
                kind = "NEW_LISTING"
            elif current is None:
                kind = "LISTING_NOT_IN_SNAPSHOT"
            else:
                kind = "LISTING_METADATA_CHANGED"
            events.append(event(kind, 3, [key, digest([prior, current])], day,
                                listing=current or prior, previous=prior,
                                note="Listing observation only; not proof of a new, changed or expired benefit."))
    for page in review.get("pages", []):
        key = _page_key(page)
        status = page.get("status")
        targets = page.get("targets", [])
        is_curated = any(t.get("kind") == "curated" for t in targets)
        details = {"url": page.get("url"), "targets": targets, "page_status": status}
        if status in CONFIRMED:
            fingerprint = _evidence_fingerprint(page)
            old_page = pages.get(key)
            if old_page and old_page["evidence_sha256"] != fingerprint:
                events.append(event(
                    "EXTRACTED_EVIDENCE_CHANGED", 0 if is_curated else 1,
                    [key, old_page["evidence_sha256"], fingerprint], day, **details,
                    previous_check=old_page["checked_on"],
                    note="Extracted evidence changed; verify the official source before revising any rule.",
                ))
            pages[key] = {"evidence_sha256": fingerprint, "checked_on": day}
            if page.get("evidence") or page.get("proposals"):
                tasks.append(event(
                    "ELIGIBILITY_EVIDENCE", 1 if is_curated else 2, key, day,
                    **details, proposal_count=len(page.get("proposals", [])),
                    evidence_count=len(page.get("evidence", [])),
                    note="See the matching page in the eligibility-evidence-review artifact; no rule activated.",
                ))
        else:
            # A failed fetch or unmatched title must not erase a proven baseline.
            tasks.append(event("PAGE_RECHECK", 2 if is_curated else 3, key, day, **details))
    for failure in feed.get("source_failures", []):
        if isinstance(failure, dict) and failure.get("source"):
            tasks.append(event("INDEX_RECHECK", 3, failure["source"], day,
                               url=failure["source"], failure_types=failure.get("failure_types", [])))
    for url in feed.get("explicit_empty_sources", []):
        if isinstance(url, str) and url:
            tasks.append(event("INDEX_EMPTY", 3, url, day, url=url,
                               note="Official district index reports no listings; seek alternate department sources."))
    for item in events:
        history.setdefault(item["task_id"], item)
    # Priority and recent-first history; report overflow instead of silently claiming completeness.
    ordered = sorted(history.values(), key=lambda t: (t["priority"], -date.fromisoformat(t["first_observed"]).toordinal(),
                                                     t["task_id"]))
    kept = ordered[:MAX_HISTORY_EVENTS]
    # A bounded page history survives rotating evidence batches and temporary failures.
    kept_pages = dict(sorted(pages.items(), key=lambda pair: (pair[1]["checked_on"], pair[0]), reverse=True)[:MAX_STATE_ITEMS])
    tasks = sorted([*tasks, *kept], key=lambda t: (t["priority"], t["kind"], t["task_id"]))
    manifest_ids = {s["scheme_id"] for s in curated if s.get("status") == "active"
                    and not s.get("eligibility_criteria") and not s.get("eligibility_rule_groups")}
    report = {
        "status": "REVIEW_ONLY", "day": day, "feed_updated": updated,
        "stats": {
            "baseline_available": previous is not None,
            "public_listings": len(snapshot), "curated_without_bundled_rules": len(manifest_ids),
            "tasks": len(tasks), "tasks_by_kind": dict(Counter(t["kind"] for t in tasks)),
            "tasks_by_priority": dict(Counter(str(t["priority"]) for t in tasks)),
            "new_events": dict(Counter(t["kind"] for t in events)),
            "retained_events": len(kept), "history_overflow": len(ordered) - len(kept),
            "pages_with_evidence_baseline": len(kept_pages), "auto_activated": 0,
        },
        "tasks": tasks,
    }
    state = {"schema_version": STATE_VERSION, "feed_updated": updated,
             "listings": snapshot, "pages": kept_pages, "events": kept}
    return report, state


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("feed", "review", "out", "state-out"):
        parser.add_argument("--" + name, type=Path, required=True)
    parser.add_argument("--previous", type=Path)
    parser.add_argument("--curated", type=Path, default=DEFAULT_CURATED)
    parser.add_argument("--aliases", type=Path, default=DEFAULT_ALIASES)
    args = parser.parse_args()
    def read(path):
        return json.loads(path.read_text(encoding="utf-8"))
    report, state = build_queue(read(args.feed), read(args.review), read(args.curated), read(args.aliases),
                                read(args.previous) if args.previous else None)
    for path, data in ((args.out, report), (args.state_out, state)):
        path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report["stats"], ensure_ascii=False))


if __name__ == "__main__":
    main()
