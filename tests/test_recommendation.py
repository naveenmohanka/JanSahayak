
from datetime import date
from types import SimpleNamespace

from app.schemas.scheme import SchemeLevel, SchemeStatus
from app.services import scheme_recommendation


def create_mock_scheme():
    condition = SimpleNamespace(
        field="income",
        operator="lt",
        value="100000",
        description="Annual income must be below 100000."
    )

    return SimpleNamespace(
        scheme_id="TEST-001",
        name="Test Government Scheme",
        government_level=SchemeLevel.CENTRAL,
        description="A sample scheme for testing.",
        benefits=["Financial assistance"],
        issue_categories=["agriculture"],
        required_documents=["Income certificate"],
        official_source="https://example.gov.in/",
        last_verified=date(2026, 12, 13),
        status=SchemeStatus.ACTIVE,
        eligibility_criteria=[condition]
    )


def test_recommendation_contains_complete_scheme_details(monkeypatch):
    scheme = create_mock_scheme()

    monkeypatch.setattr(
        scheme_recommendation,
        "discover_schemes",
        lambda **kwargs: [scheme]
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
    assert recommendation["required_documents"] == ["Income certificate"]
    assert recommendation["official_source"] == "https://example.gov.in/"
    assert recommendation["last_verified"] == "2026-12-13"
    assert recommendation["status"] == "active"

    assert recommendation["eligibility_status"] == "NOT_MET"
    assert recommendation["condition_results"][0]["status"] == "NOT_MET"

    assert "government authority" in recommendation["final_government_decision"]


def test_empty_recommendations_return_valid_response(monkeypatch):
    monkeypatch.setattr(
        scheme_recommendation,
        "discover_schemes",
        lambda **kwargs: []
    )

    result = scheme_recommendation.recommend_schemes({
        "state": "Jharkhand",
        "district": "East Singhbhum",
        "issue": "agriculture"
    })

    assert result["total_schemes_found"] == 0
    assert result["recommendations"] == []

