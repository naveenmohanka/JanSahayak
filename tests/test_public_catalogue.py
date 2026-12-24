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
