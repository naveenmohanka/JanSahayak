from datetime import date, timedelta

import pytest

from scripts.import_hf_bihar import approved_candidate_source
from scripts.official_source_finder import attach_matches, match_outcomes
from scripts.reviewed_source_identity import entries, reviewed_identity
from scripts.reviewed_source_search import (
    DAILY_URL_LIMIT, pending_components, search, select_urls,
)

TODAY = date(2027, 1, 1)
SCOPE = "Puducherry"


@pytest.mark.parametrize("size,fast,days", [
    (185, 4, 6), (155, 55, 5), (52, 51, 2), (81, 81, 3), (7, 0, 1), (0, 0, 1),
])
def test_rotation_covers_every_slot_including_overflow(size, fast, days):
    active = list(range(size))
    priority = set(active[:fast])
    seen = set()
    for offset in range(days):
        today = TODAY + timedelta(days=offset)
        batch = select_urls(active, priority, today)
        assert batch == select_urls(active, priority, today)
        assert len(set(batch)) == len(batch) == min(size, DAILY_URL_LIMIT)
        if fast <= DAILY_URL_LIMIT // 2:
            assert priority.issubset(batch)
        if size > fast:
            assert set(batch) - priority
        seen.update(batch)
    assert seen == set(active)


def components():
    return {e["url"]: e for e in entries() if e["scope"] == SCOPE}


def lead(name, identifier="one"):
    return {"canonical_id": identifier, "canonical_name": name, "classification": "NEEDS_REVIEW",
            "hf_import": {"state_hint": SCOPE}, "source_references": []}


def test_exact_components_attach_once_with_attribution_then_release_priority():
    aliases = components()
    rows = [lead(e["canonical_name"], str(i)) for i, e in enumerate(aliases.values())]
    assert len(aliases) == 11
    assert pending_components(entries(), rows) == {(SCOPE, url) for url in aliases}

    def read(url, allowed_url):
        assert allowed_url(url)
        assert not allowed_url(url + "?download=1")
        assert not approved_candidate_source({"state_hint": "Bihar"}, url)
        return {"url": url, "heading": aliases[url]["page_title"] + " Style Switcher"}

    matches, stats = search(rows, today=TODAY, read=read)
    assert stats == {"checked": 11, "failed": 0}
    changed = attach_matches(rows, matches)
    result = match_outcomes(rows, matches, changed)
    assert result["newly_source_ready_by_scope"] == {SCOPE: 11}
    assert result["records_updated_by_scope"] == {SCOPE: 11}
    assert result["matched_with_only_known_links"] == 0
    for row in changed:
        ref, = row["source_references"]
        assert ref["source_name"] == "District Industries Centre, Government of Puducherry"
        assert row["canonical_name"] == aliases[ref["url"]]["canonical_name"]
        assert row["classification"] == "NEEDS_REVIEW"
        assert ref["evidence"]["verification"] == "research_lead_only"
    assert not pending_components(entries(), changed)
    assert not attach_matches(changed, matches)
    repeat = match_outcomes(changed, matches, [])
    assert repeat["matched_with_only_known_links"] == 11
    assert repeat["newly_source_ready"] == 0


def test_navigation_parent_scope_and_redirect_cannot_substitute_for_component():
    url = "https://dic.py.gov.in/exhibition"
    title = components()[url]["page_title"]
    row = lead('"Exhibition" Component of the "Development Of Handicrafts" Scheme')
    other = lead('"Exhibition" Component of the "Development Of Coir" Scheme', "other")
    doc = {"url": url, "heading": title}
    assert reviewed_identity(row, doc, "Exhibition")
    assert not reviewed_identity(row, doc, "Training")
    assert not reviewed_identity(other, doc, "Exhibition")
    assert not reviewed_identity({**row, "hf_import": {"state_hint": "Bihar"}}, doc, "Exhibition")
    assert not approved_candidate_source(row["hf_import"], "https://dic.py.gov.in/application-forms-download-area")
    for bad in (dict(doc, heading="News | " + title), dict(doc, url=url + "/other")):
        assert not reviewed_identity(row, bad, "Exhibition")
        matches, _ = search([row, other], today=TODAY,
                            read=lambda target, allowed_url: bad if target == url else {"url": target})
        assert not matches
