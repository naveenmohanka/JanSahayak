
from fastapi.testclient import TestClient

from main import app


client = TestClient(app)


def test_android_api_response_contract():
    response = client.post(
        "/discover-schemes",
        json={
            "state": "Jharkhand",
            "district": "East Singhbhum",
            "issue": "agriculture"
        }
    )

    assert response.status_code == 200

    data = response.json()

    # Top-level response structure
    assert "total_schemes_found" in data
    assert "recommendations" in data
    assert "excluded_schemes" in data

    recommendations = data["recommendations"]
    excluded_schemes = data["excluded_schemes"]

    assert data["total_schemes_found"] == len(recommendations)

    # PM-KISAN and PMFBY should be active recommendations
    scheme_ids = [
        scheme["scheme_id"]
        for scheme in recommendations
    ]

    assert "PM-KISAN-001" in scheme_ids
    assert "PMFBY-001" in scheme_ids

    for scheme in recommendations:
        # Android expects required_documents as List<String>
        assert isinstance(scheme["required_documents"], list)
        assert all(
            isinstance(document, str)
            for document in scheme["required_documents"]
        )

        # Structured documents must be a separate field
        assert isinstance(
            scheme["required_document_details"],
            list
        )

        # Nullable ISO date: do not fabricate verification dates
        assert scheme["last_verified"] is None or isinstance(
            scheme["last_verified"], str
        )

        # Existing Android response fields must remain available
        assert "eligibility_status" in scheme
        assert "condition_results" in scheme
        assert "final_government_decision" in scheme
        assert "official_source" in scheme
        assert "status" in scheme

    # PM-KISAN and PMFBY currently have no scheme-wide verification date
    for scheme in recommendations:
        if scheme["scheme_id"] in ["PM-KISAN-001", "PMFBY-001"]:
            assert scheme["last_verified"] is None

    # PMFBY must clearly communicate its availability limitation
    pmfby = next(
        scheme
        for scheme in recommendations
        if scheme["scheme_id"] == "PMFBY-001"
    )

    assert pmfby["availability_note"] is not None
    assert "notified crop" in pmfby["availability_note"]
    assert "season" in pmfby["availability_note"]

    # PM-KUSUM must remain excluded while under review
    excluded_ids = [
        scheme["scheme_id"]
        for scheme in excluded_schemes
    ]

    assert "PM-KUSUM-001" in excluded_ids
    assert "PM-KUSUM-001" not in scheme_ids

    pmkusum = next(
        scheme
        for scheme in excluded_schemes
        if scheme["scheme_id"] == "PM-KUSUM-001"
    )

    assert pmkusum["status"] == "under_review"
    assert pmkusum["exclusion_reason"]
