from fastapi.testclient import TestClient

from app.schemas.scheme import SchemeStatus
from app.services.scheme_catalogue import load_schemes
from main import app

client = TestClient(app)


def test_public_catalogue_returns_all_active_and_only_active_schemes():
    response = client.get("/catalogue")
    assert response.status_code == 200
    data = response.json()
    returned = data["schemes"]
    expected = {scheme.scheme_id for scheme in load_schemes() if scheme.status == SchemeStatus.ACTIVE}
    assert data["total_schemes"] == len(returned)
    assert {scheme["scheme_id"] for scheme in returned} == expected
    assert len(returned) == len(expected)
    assert all(scheme["official_source"].startswith("https://") for scheme in returned)
    assert all(scheme["status"] == "active" for scheme in returned)
    assert "PM-KUSUM-001" not in expected


def test_public_catalogue_does_not_present_personal_eligibility_or_availability():
    response = client.get("/catalogue")
    assert response.status_code == 200
    for scheme in response.json()["schemes"]:
        assert scheme["eligibility_status"] == "UNKNOWN"
        assert scheme["condition_results"] == []
        assert scheme["eligibility_group_results"] == []
        assert scheme["missing_information"] == []
        assert scheme["availability_status"] == "UNKNOWN"
        assert scheme["availability_match_note"] is None
    pmkisan = next(scheme for scheme in response.json()["schemes"] if scheme["scheme_id"] == "PM-KISAN-001")
    assert pmkisan["required_documents"]
    assert pmkisan["eligibility_rule_groups"]



def test_central_catalogue_expansion_is_source_linked_and_unassessed():
    response = client.get("/catalogue")
    assert response.status_code == 200
    schemes = {item["scheme_id"]: item for item in response.json()["schemes"]}
    expected = {"PMJDY-001", "PMUY-001", "AB-PMJAY-001", "PM-SYM-001", "PMAY-G-001", "PMVISHWAKARMA-001", "APY-001", "PMJJBY-001", "PMSBY-001", "PM-SURYA-GHAR-001", "PM-SVANIDHI-001", "PM-USP-CSSS-001", "NMMSS-001", "PMMY-001", "PM-KMY-001", "PMAY-U2-001", "NSAP-001", "PMMVY-001", "PMKVY4-001", "JSY-001"}
    assert expected <= schemes.keys()
    for scheme_id in expected:
        scheme = schemes[scheme_id]
        assert scheme["government_level"] == "central"
        assert scheme["status"] == "active"
        assert scheme["official_source"].startswith("https://")
        assert scheme["source_references"]
        assert scheme["eligibility_status"] == "UNKNOWN"
        assert scheme["condition_results"] == []
        assert scheme["eligibility_group_results"] == []
