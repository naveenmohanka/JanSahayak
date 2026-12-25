from datetime import date
from urllib.request import Request

import pytest

from scripts.enrich_catalogue import OfficialRedirectHandler
from scripts.extract_eligibility_review import (
    build_review, inspect_page, parse_candidate_rules, select_batch, targets,
)


PAGE = """
<html><head><title>Example Scheme | Department</title></head>
<body><h1>Example Scheme</h1>
<h2>Eligibility Criteria</h2>
<p>Applicant must be aged 18 to 60 years.</p>
<p>Annual family income must not exceed Rs. 2,50,000.</p>
<p>Applicants in special categories may have different limits.</p>
<h2>Benefits</h2><p>Applicant must be at least 100 years old.</p>
<h2>Ineligibility</h2><p>Applicant must be at most 20 years old.</p>
<script>Applicant must be at least 99 years old.</script>
</body></html>
"""
URL = "https://dept.gov.in/scheme/1"
TARGET = {"identity": "S1", "name": "Example Scheme", "kind": "curated",
          "url": URL, "source": URL}


def test_strict_rule_fragments_preserve_units():
    assert parse_candidate_rules("Applicant must be aged 18 to 60 years.") == [
        {"field": "age", "operator": "gte", "value": 18},
        {"field": "age", "operator": "lte", "value": 60},
    ]
    assert parse_candidate_rules("Annual family income must not exceed Rs. 2,50,000.") == [
        {"field": "annual_family_income", "operator": "lte", "value": 250000},
    ]


@pytest.mark.parametrize("text", [
    "Applicant must be aged 18 to 60 years or be a widow.",
    "Applicant must be aged 65 to 20 years.",
    "Applicant must be at least 18 years old except special applicants.",
    "Annual family income must not exceed Rs. 1,2,3.",
    "Annual family income must not exceed Rs. 2 lakh.",
    "The family receives Rs. 250000 annually.",
    "Applicant must not be under 18 years old.",
    "Applicant must be at least 150 years old.",
])
def test_no_rule_guesses_for_ambiguous_text(text):
    assert parse_candidate_rules(text) == []


def test_page_identity_evidence_and_review_only_boundary():
    result = inspect_page(URL, [TARGET], lambda _: (PAGE, URL))
    assert result["status"] == "PROPOSALS"
    rules = result["proposals"]
    assert len(rules) == 3
    assert len(result["evidence"]) == 3
    for proposal in rules:
        assert proposal["status"] == "NEEDS_REVIEW"
        assert proposal["source_url"] == URL
        assert len(proposal["page_sha256"]) == 64
        assert proposal["evidence_quote"] in PAGE
        assert "evaluation_mode" not in proposal["proposed_condition"]
    assert inspect_page(URL, [TARGET], lambda _: (PAGE, URL))["proposals"][0]["proposal_id"] == rules[0]["proposal_id"]


def test_unmatched_or_ambiguous_title_cannot_create_rules():
    other = dict(TARGET, identity="S2", name="Other Scheme")
    result = inspect_page(URL, [other], lambda _: (PAGE, URL))
    assert result["status"] == "TITLE_UNCONFIRMED"
    assert result["proposals"] == []
    ambiguous = dict(TARGET, identity="S2")
    result = inspect_page(URL, [TARGET, ambiguous], lambda _: (PAGE, URL))
    assert result["status"] == "TITLE_UNCONFIRMED"


def test_redirect_blocked_before_request():
    handler = OfficialRedirectHandler()
    for target in ("http://dept.gov.in/path", "https://example.org/path",
                   "https://user@dept.gov.in/path", "https://dept.gov.in:8080/path"):
        with pytest.raises(ValueError):
            handler.redirect_request(Request(URL), None, 302, "", {}, target)


def test_target_selection_excludes_non_detail_and_rotates_with_pdf_support():
    feed = {"items": [
        {"id": "1", "name": "A", "source": "https://dept.gov.in/schemes", "url": URL},
        {"id": "2", "name": "B", "source": "https://dept.gov.in/schemes", "url": URL},
        {"id": "3", "name": "C", "source": "https://dept.gov.in/schemes", "url": "https://dept.gov.in/schemes"},
        {"id": "4", "name": "D", "source": "https://dept.gov.in/schemes", "url": "https://dept.gov.in/file.pdf"},
        {"id": "5", "name": "E", "source": "https://dept.gov.in/schemes", "url": "https://dept.gov.in/2"},
        {"id": "6", "name": "F", "source": "https://dept.gov.in/schemes", "url": "https://other.gov.in/3"},
    ]}
    primary, discovery = targets(feed, [])
    assert not primary and len(discovery) == 3 and len(discovery[URL]) == 2
    assert select_batch(discovery, 1, date(2026, 12, 25)) != select_batch(discovery, 1, date(2026, 12, 26))
    result = build_review(feed, [], date(2026, 12, 25), 0, 1, lambda url: (PAGE, url),
                          lambda url: {"url": url, "pages": [""], "document_sha256": "a" * 64, "page_limit": 60})
    assert result["stats"]["selected_urls"] == 1
    assert result["stats"]["auto_activated"] == 0
    assert result["status"] == "REVIEW_ONLY"
    assert "eligibility_rule_groups" not in result


def test_curated_targets_only_missing_rules():
    data = [{"scheme_id": "S1", "name": "Example Scheme", "status": "active", "official_source": URL},
            {"scheme_id": "S2", "name": "Inactive", "status": "under_review", "official_source": URL},
            {"scheme_id": "S3", "name": "Reviewed", "status": "active", "official_source": URL,
             "eligibility_criteria": [{"field": "age"}]}]
    primary, _ = targets({"items": []}, data)
    assert [target["identity"] for target in primary[URL]] == ["S1"]


def test_beneficiary_section_preserves_long_or_contextual_evidence_without_guessing():
    html = "<h1>Example Scheme</h1><h2>Beneficiary:</h2><p>" + (
        "This assistance is given in mass marriages with the condition that the girl must have attained the age of 18 years."
        ) + "</p><p>" + ("Applicant must meet other conditions. " * 30) + "</p>"
    result = inspect_page(URL, [TARGET], lambda _: (html, URL))
    assert result["status"] == "EVIDENCE_ONLY"
    assert result["proposals"] == []
    assert result["evidence"][1]["truncated"] is True
    assert len(result["evidence"][1]["quote"]) == 500

def test_watch_existing_rules_respects_budget_and_does_not_activate():
    watch_url = "https://dept.gov.in/reviewed"
    curated = [
        {"scheme_id": "S1", "name": "Example Scheme", "status": "active", "official_source": URL},
        {"scheme_id": "S2", "name": "Example Scheme", "status": "active",
         "official_source": watch_url, "eligibility_criteria": [
             {"field": "age", "source_reference_id": "verified-source"}
         ], "source_references": [{"source_id": "verified-source", "url": watch_url}]},
    ]
    result = build_review({"items": []}, curated, date(2026, 12, 25), 2, 0,
                          lambda url: (PAGE, url), watch_limit=1)
    assert result["stats"]["selected_urls"] == 2
    assert result["stats"]["reviewed_watch_selected"] == 1
    watched = next(p for p in result["pages"] if p["url"] == watch_url)
    assert watched["targets"][0]["watch_existing_rules"] is True
    assert watched["proposals"] and result["stats"]["auto_activated"] == 0
    with pytest.raises(ValueError):
        build_review({"items": []}, curated, date(2026, 12, 25), 1, 0, watch_limit=2)
