
from datetime import date
from types import SimpleNamespace

from app.schemas.scheme import SchemeLevel, SchemeStatus
from app.services import scheme_recommendation


def create_mock_scheme():
    condition = SimpleNamespace(
        condition_id="income-check",
        field="income",
        operator="lt",
        value="100000",
        description="Annual income must be below 100000.",
        evaluation_mode="automatic",
        source_reference_id=None,
    )

    document_detail = SimpleNamespace(
        document_id="income-proof",
        name="Income certificate",
        description="Proof of annual income.",
        mandatory=True,
        applicability=None,
        source_reference_id=None,
    )

    return SimpleNamespace(
        scheme_id="TEST-001",
        name="Test Government Scheme",
        government_level=SchemeLevel.CENTRAL,
        description="A sample scheme for testing.",
        benefits=["Financial assistance"],
        issue_categories=["agriculture"],
        required_documents=["Income certificate"],
        required_document_details=[document_detail],
        official_source="https://example.gov.in/",
        last_verified=date(2026, 12, 13),
        status=SchemeStatus.ACTIVE,
        eligibility_criteria=[condition],
        applicable_states=["Jharkhand"],
        applicable_districts=None,
        application_url=None,
        online_application_steps=[],
        offline_application_steps=[],
        department_name=None,
        office_details=None,
        contact_details=None,
        source_references=[],
        availability_note=None,
    )


def test_recommendation_contains_complete_scheme_details(monkeypatch):
    scheme = create_mock_scheme()

    monkeypatch.setattr(
        scheme_recommendation,
        "discover_schemes",
        lambda **kwargs: [scheme]
    )

    monkeypatch.setattr(
        scheme_recommendation,
        "discover_excluded_schemes",
        lambda **kwargs: []
    )

    result = scheme_recommendation.recommend_schemes({
        "state": "Jharkhand",
        "district": "East Singhbhum",
        "issue": "agriculture",
        "income": 200000
    })

    recommendation = result["recommendations"][0]

    assert result["total_schemes_found"] == 1
    assert recommendation["scheme_id"] == "TEST-001"
    assert recommendation["name"] == "Test Government Scheme"
    assert recommendation["government_level"] == "central"
    assert recommendation["benefits"] == ["Financial assistance"]

    # Android-compatible List<String> field
    assert recommendation["required_documents"] == [
        "Income certificate"
    ]
    assert all(
        isinstance(document, str)
        for document in recommendation["required_documents"]
    )

    # New structured document details field
    assert recommendation["required_document_details"][0]["name"] == (
        "Income certificate"
    )
    assert recommendation["required_document_details"][0]["document_id"] == (
        "income-proof"
    )
    assert recommendation["required_document_details"][0]["mandatory"] is True

    assert recommendation["official_source"] == "https://example.gov.in/"
    assert recommendation["last_verified"] == "2026-12-13"
    assert recommendation["status"] == "active"

    assert recommendation["eligibility_status"] == "NOT_MET"
    assert recommendation["condition_results"][0]["status"] == "NOT_MET"

    assert recommendation["eligibility_criteria"][0]["field"] == "income"
    assert recommendation["applicable_states"] == ["Jharkhand"]
    assert recommendation["application_url"] is None
    assert recommendation["online_application_steps"] == []
    assert recommendation["offline_application_steps"] == []
    assert recommendation["source_references"] == []
    assert recommendation["availability_note"] is None

    assert "government authority" in recommendation["final_government_decision"]


def test_empty_recommendations_return_valid_response(monkeypatch):
    monkeypatch.setattr(
        scheme_recommendation,
        "discover_schemes",
        lambda **kwargs: []
    )

    monkeypatch.setattr(
        scheme_recommendation,
        "discover_excluded_schemes",
        lambda **kwargs: []
    )

    result = scheme_recommendation.recommend_schemes({
        "state": "Jharkhand",
        "district": "East Singhbhum",
        "issue": "agriculture"
    })

    assert result["total_schemes_found"] == 0
    assert result["recommendations"] == []
    assert result["excluded_schemes"] == []
