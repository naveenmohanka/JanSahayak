from datetime import date
from urllib.request import Request

from scripts.import_hf_bihar import (DATASET, approved_source, bihar_rows, build_records,
                                     compare_claims, exclude_existing, scheme_portal_url)
from scripts.enrich_catalogue import OfficialRedirectHandler
from scripts.autonomous_agent import analyze


def row(**overrides):
    return {"slug": "test-scheme", "name": "Test Bihar Scheme", "state": "Bihar",
            "official_url": "https://www.myscheme.gov.in/schemes/test-scheme",
            "apply_url": "https://example.bihar.gov.in/schemes/test",
            "description": "Test description", "benefits": "Test benefit",
            "eligibility_text": "Test eligibility", "documents_required": "Test document",
            "application_process": "Test steps", **overrides}


def policy():
    return {"example.bihar.gov.in": {"status": "approved",
            "evidence_url": "https://example.bihar.gov.in/policy",
            "reviewed_on": "2020-01-01", "path_prefixes": ["/schemes/"]}}


def test_selection_and_identity():
    selected = bihar_rows([row(), row(slug="national", state="Central"),
                           row(slug="other", state="Jharkhand")])
    assert len(selected) == 1
    records, _ = build_records(selected, {})
    again, _ = build_records(selected, policy())
    assert records[0]["canonical_id"] == again[0]["canonical_id"]
    assert records[0]["classification"] == "NEEDS_REVIEW"
    assert records[0]["official_information_url"] == row()["official_url"]
    assert any(r["source_type"] == "scheme_portal" for r in records[0]["source_references"])
    assert records[0]["last_verified_at"] is None
    assert again[0]["official_information_url"] == row()["apply_url"]


def test_invalid_or_duplicate_slug_rejected():
    import pytest
    with pytest.raises(ValueError):
        bihar_rows([row(), row()])
    with pytest.raises(ValueError):
        bihar_rows([row(slug="../bad")])


def test_policy_blocks_unreviewed_myscheme_and_outside_scope():
    assert approved_source(row()["apply_url"], policy())
    assert not approved_source(row()["apply_url"], {})
    assert not approved_source(row()["official_url"], policy())
    assert not approved_source("https://example.bihar.gov.in/admin", policy())
    assert not approved_source("https://example.bihar.gov.in/schemes/../admin", policy())
    assert not approved_source("https://example.bihar.gov.in/schemes/%2e%2e/admin", policy())
    assert not approved_source("http://example.bihar.gov.in/schemes/test", policy())


def test_redirect_rejected_before_request():
    import pytest
    handler = OfficialRedirectHandler(allowed_url=lambda url: approved_source(url, policy()))
    with pytest.raises(PermissionError):
        handler.redirect_request(Request(row()["apply_url"]), None, 302, "", {},
                                 "https://example.bihar.gov.in/admin")


def test_no_fetch_when_policy_has_no_approval():
    records, _ = build_records([row()], {})
    calls = []
    result = analyze(records[0], date.today(), fetch=lambda url: calls.append(url))
    assert result[0] is None
    assert not calls


def test_claim_comparison_is_only_a_hint():
    records, _ = build_records([row()], {})
    comparison = compare_claims(records[0]["hf_import"], {"text": "Test benefit is available"})
    assert comparison["benefits"] == "text_present"
    assert comparison["eligibility"] == "not_exactly_matched"


def test_possible_duplicates_are_skipped():
    records, _ = build_records([row()], {})
    kept, skipped = exclude_existing(records, [{"canonical_id": "EXISTING",
        "canonical_name": "Test Bihar Scheme", "alternate_names": []}])
    assert not kept and skipped[0]["possible_matches"] == ["EXISTING"]

def test_portal_links_are_exact_and_never_approved_for_fetch():
    url = row()["official_url"]
    assert scheme_portal_url(url, "test-scheme") == url
    assert not approved_source(url, policy())
    assert scheme_portal_url(url + "?redirect=evil", "test-scheme") is None
    assert scheme_portal_url("https://www.myscheme.gov.in.evil.test/schemes/test-scheme", "test-scheme") is None
    assert scheme_portal_url(url, "different") is None
