import json
from datetime import date
from pathlib import Path

from scripts.import_hf_bihar import approved_candidate_source
from scripts.reviewed_source_search import priority_urls, search, DAILY_URL_LIMIT

POLICY = Path(__file__).resolve().parents[1] / "data/hf_national_source_policy.json"


def test_new_dte_pages_are_exact_scoped_and_prioritized():
    policy = json.loads(POLICY.read_text())
    priority = priority_urls(policy)
    assert len(priority) == 3
    for scope, url in priority:
        assert scope == "Maharashtra"
        assert approved_candidate_source({"state_hint": scope}, url)
        assert not approved_candidate_source({"state_hint": "Bihar"}, url)
        assert not approved_candidate_source({"state_hint": scope}, url + "?extra=1")


def test_priority_cannot_expand_approved_urls():
    policy = {"scopes": {"Maharashtra": {
        "example": {"status": "approved", "exact_urls": ["https://example.gov.in/a"],
                    "priority_exact_urls": ["https://example.gov.in/b"]},
        "held": {"status": "held", "exact_urls": ["https://example.gov.in/c"],
                 "priority_exact_urls": ["https://example.gov.in/c"]}}}}
    assert priority_urls(policy) == set()


def test_reviewed_alias_matches_only_exact_source_and_scope():
    policy = json.loads(POLICY.read_text())
    url = "https://dte.maharashtra.gov.in/foreign-scholarship-2022/"
    name = "Scholarship for Meritorious Boys and Girls for Higher Education Abroad"
    rows = [
        {"canonical_id": "MH-1", "canonical_name": name, "hf_import": {"state_hint": "Maharashtra"}},
        {"canonical_id": "OTHER", "canonical_name": name, "hf_import": {"state_hint": "Bihar"}},
    ]
    visited = []
    def read(target, allowed_url):
        assert allowed_url(target)
        visited.append(target)
        return {"url": target, "heading": "Foreign Scholarship 2019" if target == url else ""}
    matches, stats = search(rows, today=date(2027, 1, 1), policy=policy, read=read)
    assert matches["MH-1"][url]["match"] == "exact_detail_title"
    assert "OTHER" not in matches
    assert len(visited) <= DAILY_URL_LIMIT
    assert stats["failed"] == 0
