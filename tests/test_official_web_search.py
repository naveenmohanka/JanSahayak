from datetime import date

from scripts.official_web_search import discover, eligible_results


def lead():
    return {"canonical_id": "DISC-1", "canonical_name": "Student Assistance Scheme",
            "classification": "NEEDS_REVIEW", "hf_import": {"state_hint": "Rajasthan"}}


def test_disabled_without_key():
    matches, report = discover([lead()], key="", search=lambda *_: 1 / 0)
    assert not matches and not report["enabled"] and report["queries"] == 0


def test_search_results_are_only_leads():
    results = [{"title": "Student Assistance Scheme", "url": "https://www.myscheme.gov.in/example"},
               {"title": "Unrelated title", "url": "https://sje.rajasthan.gov.in/Default.aspx?PageID=114"},
               {"title": "Student Assistance Scheme", "url": "https://evil.example.com/a"}]
    assert list(eligible_results(lead(), results)) == []


def test_unreviewed_government_result_is_not_attached():
    result = [{"title": "Student Assistance Scheme", "url": "https://example.gov.in/scheme"}]
    matches, report = discover([lead()], key="test", today=date(2026, 12, 29),
                               search=lambda *_: result)
    assert not matches
    assert report["unreviewed_matches"] == 1
    assert report["review_suggestions"][0]["url"] == result[0]["url"]


def test_search_failure_stops_requests():
    def fail(*_):
        raise OSError("unavailable")
    _, report = discover([lead()], key="test", search=fail)
    assert report["queries"] == 1 and report["failures"] == 1


def test_title_variations_are_discovery_hints_only():
    from scripts.official_web_search import title_match
    assert title_match("National Rural Student Assistance Guidelines",
                       "National Rural Student Assistance Scheme") == "search_title_overlap"
    assert title_match("National Rural Student Support Guidelines",
                       "National Rural Student Assistance Scheme") is None
    assert title_match("Unrelated education programme", "Student Assistance Scheme") is None


def test_overlap_does_not_approve_unreviewed_source():
    result = [{"title": "National Rural Student Assistance Guidelines",
               "url": "https://example.gov.in/guidelines"}]
    row = {**lead(), "canonical_name": "National Rural Student Assistance Scheme"}
    matches, report = discover([row], key="test", search=lambda *_: result)
    assert not matches and report["unreviewed_matches"] == 1
