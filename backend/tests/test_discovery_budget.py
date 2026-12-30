from datetime import date, timedelta

from scripts import official_source_finder as finder, official_web_search, reviewed_source_search
from tests.test_source_intelligence import goa_row, PDF


def test_pdf_rotation_does_not_repeat_the_first_page_forever():
    links = [str(n) for n in range(35)]
    start = date(2026, 12, 30)
    batches = [finder.pdf_batch(links, 99, start + timedelta(days=i)) for i in range(3)]
    assert sorted(sum(batches, [])) == sorted(links)
    assert all(len(batch) <= finder.MAX_PDFS for batch in batches)
    assert finder.pdf_batch(links, -1, start) == []
    assert finder.pdf_batch([], 2, start) == []


def test_skip_reviewed_pages_when_no_pending_lead_in_scope(monkeypatch):
    monkeypatch.setattr(reviewed_source_search, "reviewed_urls", lambda _: [("Goa", PDF)])
    rows = [{**goa_row(), "classification": "VERIFIED_SCHEME"}]
    matches, stats = reviewed_source_search.search(rows, policy={}, read=lambda *_: 1 / 0)
    assert matches == {} and stats == {"checked": 0, "failed": 0}


def test_search_credits_only_for_pending_without_permitted_links(monkeypatch):
    pending = {**goa_row(), "canonical_id": "pending"}
    existing = {**pending, "canonical_id": "ready", "official_information_url": PDF}
    found = {**pending, "canonical_id": "new"}
    private = {**pending, "canonical_id": "held", "classification": "VERIFIED_SCHEME"}
    query = []
    monkeypatch.setenv("SCHEME_WEB_SEARCH_ENABLED", "true")
    monkeypatch.setattr(reviewed_source_search, "search", lambda rows: ({"new": {PDF: {}}}, {}))
    monkeypatch.setattr(official_web_search, "discover", lambda rows: (query.extend(rows) or {}, {}))
    report = finder.run(dry_records=[pending, existing, found, private], seeds=[])
    assert query == [pending]
    assert report["web_search"]["leads_without_permitted_link"] == 1
    assert report["new_verified"] == 0 and report["records_updated"] == 1
