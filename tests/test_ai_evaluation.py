from datetime import date, timedelta
from unittest.mock import patch

import pytest

from scripts.evaluate_ai import evaluate, metrics
from app.engine.application_lifecycle import lifecycle
from app.schemas.application_lifecycle import ApplicationWindow
from app.services.mitra_evidence import retrieve_evidence, valid_url
from app.services.scheme_catalogue import load_bundled_schemes
from app.services.eligibility_service import evaluate_scheme_eligibility


@pytest.fixture(scope="module")
def report():
    return evaluate()


def test_retrieval_safety_and_minimum_coverage(report):
    assert report["unsafe_count"] == 0
    assert set(report["by_language"]) == {"hi", "hinglish", "en"}
    assert report["overall"]["count"] >= 18
    assert report["overall"]["hit_at_k"] >= 0.65, report["cases"]


def test_metrics_are_rank_sensitive():
    rows = [{"returned": ["a", "b"], "relevant": ["b", "c"]}]
    assert metrics(rows, 2)["recall_at_k"] == 0.5
    assert metrics(rows, 2)["mrr"] == 0.5
    assert metrics([], 3)["count"] == 0


def test_unknown_eligibility_and_exclusion_evidence():
    schemes = {s.scheme_id: s for s in load_bundled_schemes()}
    result = evaluate_scheme_eligibility(schemes["APY-001"],
        {"age": 25, "has_bank_or_post_office_savings_account": True})
    assert result["outcome"] == "UNKNOWN"
    assert "is_or_was_income_tax_payer" in result["missing_information"]
    assert result["source_references"]
    empty = evaluate_scheme_eligibility(schemes["PMJJBY-001"], {})
    assert empty["outcome"] != "ELIGIBLE"


@pytest.mark.parametrize("delta,expected", [(0, "CLOSING_SOON"), (1, "RECENTLY_CLOSED"),
                                            (30, "RECENTLY_CLOSED"), (31, "ARCHIVED")])
def test_deadline_boundaries(delta, expected):
    closing = date(2026, 1, 15)
    window = ApplicationWindow(mode="dated", opens_on=closing - timedelta(days=10),
        closes_on=closing, verified_on=closing - timedelta(days=5),
        source_url="https://example.gov.in/notice")
    assert lifecycle(window, closing + timedelta(days=delta)).status == expected


def test_unverified_and_future_evidence_never_open():
    today = date(2026, 1, 15)
    assert lifecycle(None, today).status == "UNVERIFIED"
    window = ApplicationWindow(mode="rolling", verified_on=today + timedelta(days=1),
                               source_url="https://example.gov.in/notice")
    assert lifecycle(window, today).status == "UNVERIFIED"


@pytest.mark.parametrize("url", ["javascript:alert(1)", "http://example.gov.in",
                                 "https://user:pass@example.gov.in", "https://"])
def test_unsafe_sources_rejected(url):
    assert not valid_url(url)
    _, sources = retrieve_evidence({"official_source": url, "benefits": ["Support"]}, "benefits")
    assert sources == []


def test_evidence_keeps_original_source_and_relevant_section():
    scheme = {"official_source": "https://example.gov.in/scheme", "last_verified": "2026-01-01",
              "required_documents": ["Income certificate"], "benefits": ["Support"]}
    evidence, sources = retrieve_evidence(scheme, "दस्तावेज कौन से चाहिए")
    assert evidence[0]["section"] == "documents"
    assert sources[0]["url"] == scheme["official_source"]
    assert sources[0]["verified_on"] == "2026-01-01"


def test_planner_cannot_invent_tools_or_references():
    from pydantic import ValidationError
    from app.schemas.mitra_guide import Plan
    with pytest.raises(ValidationError):
        Plan.model_validate({"tools": ["submit_application"], "numbers": [1]})
    with pytest.raises(ValidationError):
        Plan.model_validate({"tools": ["steps"], "numbers": [1], "invented": True})


def test_source_links_are_bound_to_retrieved_evidence():
    scheme = {
        "official_source": "https://example.gov.in/scheme",
        "last_verified": "2026-01-01",
        "required_documents": [{"name": "Certificate", "source_reference_id": "R1"}],
        "source_references": [
            {"source_id": "R1", "url": "https://example.gov.in/doc", "source_name": "Document list"},
            {"source_id": "R2", "url": "https://example.gov.in/unrelated"}],
    }
    _, sources = retrieve_evidence(scheme, "document certificate")
    assert [s["url"] for s in sources] == ["https://example.gov.in/scheme", "https://example.gov.in/doc"]
