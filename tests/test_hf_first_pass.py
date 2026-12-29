from unittest.mock import patch

from scripts.autonomous_queue import select_queue
from scripts.pending_verification import SOURCE, sync_pending


class DB:
    def __init__(self, rows):
        self.rows = rows
        self.statements = []
        self.rowcount = 3

    def execute(self, sql, params):
        self.statements.append((sql, params))
        return self

    def fetchall(self):
        return [(row,) for row in self.rows]


def lead(identifier, *, hf=True, source=False, previous=None):
    return {"canonical_id": identifier, "canonical_name": "Student Support Scheme " + identifier,
            "classification": "NEEDS_REVIEW", "hf_import": {"slug": identifier} if hf else {},
            "source": source, "analysis": previous or {}}


def test_first_pass_prioritizes_hf_and_keeps_no_source_private():
    rows = [lead("no-source"), lead("ready", source=True), lead("other", hf=False, source=True)]
    with patch("scripts.autonomous_queue.candidate_urls",
               side_effect=lambda row: ["https://example.gov.in/detail"] if row["source"] else []), \
         patch("scripts.candidate_research.candidate_urls", return_value=["https://example.gov.in/detail"]):
        stats = {}
        selected = select_queue(DB(rows), 2, stats)
    assert [row["canonical_id"] for row in selected] == ["ready", "other"]
    assert stats["selected_hf_first"] == 1
    assert stats["hf_first_without_source"] == 1


def test_previously_attempted_hf_is_not_a_first_pass():
    row = lead("prior", source=True, previous={"engine": "autonomous-v1",
               "last_attempt": "2099-01-01T00:00:00+00:00"})
    with patch("scripts.autonomous_queue.candidate_urls", return_value=["https://example.gov.in/detail"]):
        stats = {}
        assert select_queue(DB([row]), 1, stats) == []
    assert stats.get("selected_hf_first", 0) == 0


def test_pending_sync_uses_private_namespace_and_preserves_resolved_status():
    db = DB([])
    assert sync_pending(db) == 3
    sql, params = db.statements[0]
    assert params == (SOURCE,)
    assert "jansahayak.candidates" in sql and "VERIFIED_SCHEME" in sql
    assert "'resolved'" in sql and "'pending'" in sql
    assert "ON CONFLICT (source, source_id)" in sql


def test_reviewed_source_search_matches_only_heading_and_same_scope():
    from datetime import date
    from scripts import reviewed_source_search as search
    rows = [
        {**lead("one"), "canonical_name": "Student Support Assistance Scheme",
         "hf_import": {"state_hint": "Goa"}},
        {**lead("two"), "canonical_name": "Student Support Assistance Scheme",
         "hf_import": {"state_hint": "Bihar"}},
    ]
    url = "https://education.goa.gov.in/schemes/example"
    with patch.object(search, "reviewed_urls", return_value=[("Goa", url)]):
        matches, stats = search.search(rows, today=date(2026, 12, 29), policy={},
            read=lambda url, allowed_url: {"url": url, "heading": rows[0]["canonical_name"]})
    assert set(matches) == {"one"}
    assert matches["one"][url]["match"] == "exact_detail_title"
    assert stats == {"checked": 1, "failed": 0}


def test_reviewed_search_rotates_all_urls_without_exceeding_budget():
    from datetime import date, timedelta
    from scripts.reviewed_source_search import DAILY_URL_LIMIT, daily_slice
    urls = list(range(DAILY_URL_LIMIT * 2 + 1))
    start = date(2026, 12, 29)
    batches = [daily_slice(urls, start + timedelta(days=i)) for i in range(3)]
    assert all(len(batch) <= DAILY_URL_LIMIT for batch in batches)
    assert set().union(*map(set, batches)) == set(urls)
