from copy import deepcopy

import pytest

from scripts.build_review_queue import build_queue


def feed(rows, updated="2026-12-25T08:00:00+00:00"):
    return {"updated": updated, "items": rows, "source_failures": []}


def listing(id, name="कृषि योजना", source="https://example.gov.in/index"):
    return {"id": id, "name": name, "source": source, "url": source + "/" + id,
            "publisher": "Official publisher", "seen": "2026-12-25"}


def review(pages=None, day="2026-12-25"):
    return {"status": "REVIEW_ONLY", "day": day, "stats": {"auto_activated": 0},
            "pages": pages or []}


def page(quote="Applicant must be 18 years old", status="EVIDENCE_ONLY"):
    return {"url": "https://example.gov.in/scheme", "status": status,
            "targets": [{"identity": "A-001", "kind": "curated", "name": "Scheme A"}],
            "evidence": [{"section": "Eligibility", "quote": quote}], "proposals": []}


CURATED = [{"scheme_id": "A-001", "name": "कृषि योजना", "status": "active",
            "official_source": "https://example.gov.in/scheme"}]


def run(rows, pages=None, old=None, day="2026-12-25"):
    return build_queue(feed(rows, f"{day}T08:00:00+00:00"), review(pages, day), CURATED, {}, old)


def test_initial_baseline_is_not_a_mass_new_scheme_announcement():
    report, state = run([listing("1"), listing("2", source="https://other.gov.in/index")])
    assert not report["stats"]["baseline_available"]
    assert report["stats"]["new_events"] == {}
    assert report["stats"]["auto_activated"] == 0
    task = report["tasks"][0]
    assert task["kind"] == "POSSIBLE_DUPLICATE"
    assert task["member_count"] == 3
    assert {r["kind"] for r in task["members"]} == {"curated", "listing"}
    assert len(state["listings"]) == 2


def test_timestamp_only_changes_do_not_generate_listing_events():
    row = listing("1")
    _, state = run([row])
    row["seen"] = "2026-12-26"
    report, _ = run([row], old=state, day="2026-12-26")
    assert report["stats"]["new_events"] == {}


def test_changed_new_and_missing_listing_are_review_events_only():
    rows = [listing("1"), listing("2", "Other title")]
    _, state = run(rows)
    rows = [listing("1", "Revised title"), listing("3", "New title")]
    report, new_state = run(rows, old=state, day="2026-12-26")
    assert report["stats"]["new_events"] == {
        "LISTING_METADATA_CHANGED": 1, "NEW_LISTING": 1, "LISTING_NOT_IN_SNAPSHOT": 1,
    }
    assert all(t["status"] == "NEEDS_REVIEW" for t in report["tasks"])
    next_report, _ = run(rows, old=new_state, day="2026-12-27")
    assert next_report["stats"]["new_events"] == {}
    assert next_report["stats"]["retained_events"] == 3


def test_failed_fetch_preserves_baseline_across_rotation():
    _, state = run([listing("1")], [page()])
    failed = page(status="FETCH_FAILED")
    report, state = run([listing("1")], [failed], state, "2026-12-26")
    assert report["stats"]["new_events"] == {}
    assert report["stats"]["tasks_by_kind"]["PAGE_RECHECK"] == 1
    assert len(state["pages"]) == 1
    _, state = run([listing("1")], [], state, "2026-12-27")
    report, _ = run([listing("1")], [page("Applicant must be 21 years old")], state, "2026-12-28")
    assert report["stats"]["new_events"] == {"EXTRACTED_EVIDENCE_CHANGED": 1}
    assert report["tasks"][0]["priority"] == 0


def test_page_timestamps_and_order_do_not_create_change():
    first = page()
    first["evidence"].append({"section": "Eligibility", "quote": "Resident of Bihar"})
    _, state = run([listing("1")], [first])
    second = deepcopy(first)
    second["evidence"].reverse()
    second["fetched_at"] = "2026-12-26T08:00:00Z"
    second["page_sha256"] = "different-markup"
    report, _ = run([listing("1")], [second], state, "2026-12-26")
    assert report["stats"]["new_events"] == {}


def test_unicode_names_are_not_merged_or_stripped():
    rows = [listing("1", "कृषि योजना"), listing("2", "कृष योजना")]
    report, _ = run(rows)
    duplicates = [t for t in report["tasks"] if t["kind"] == "POSSIBLE_DUPLICATE"]
    assert len(duplicates) == 1 and duplicates[0]["member_count"] == 2


def test_refuse_invalid_or_older_snapshots():
    _, state = run([listing("1")])
    with pytest.raises(ValueError):
        run([], old=state, day="2026-12-26")
    with pytest.raises(ValueError):
        run([listing("1")], old=state, day="2026-12-24")
    with pytest.raises(ValueError):
        run([{"name": "missing source"}], old=state)
    with pytest.raises(ValueError):
        build_queue(feed([listing("1")]), {"status": "ACTIVE"}, CURATED, {})
