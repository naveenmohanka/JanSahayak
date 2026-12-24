
from fastapi.testclient import TestClient

from main import app


client = TestClient(app)


def test_health_advertises_farmer_contract():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "healthy"
    assert "farmer_profile_v1" in response.json()["capabilities"]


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

    assert data["farmer_profile_processed"] is False
    assert "total_schemes_found" in data
    assert "recommendations" in data
    assert "excluded_schemes" in data

    recommendations = data["recommendations"]
    excluded_schemes = data["excluded_schemes"]

    assert data["total_schemes_found"] == len(recommendations)

    scheme_ids = [
        scheme["scheme_id"] for scheme in recommendations
    ]

    assert "PM-KISAN-001" in scheme_ids
    assert "PMFBY-001" in scheme_ids

    for scheme in recommendations:
        assert isinstance(scheme["required_documents"], list)
        assert all(
            isinstance(document, str)
            for document in scheme["required_documents"]
        )
        assert isinstance(scheme["required_document_details"], list)

        assert scheme["last_verified"] is None or isinstance(
            scheme["last_verified"], str
        )

        assert "eligibility_status" in scheme
        assert "condition_results" in scheme
        assert "final_government_decision" in scheme
        assert "official_source" in scheme
        assert "status" in scheme

    for scheme in recommendations:
        if scheme["scheme_id"] in ["PM-KISAN-001", "PMFBY-001"]:
            assert scheme["last_verified"] is None

    pmfby = next(
        scheme for scheme in recommendations
        if scheme["scheme_id"] == "PMFBY-001"
    )

    assert pmfby["availability_note"] is not None
    assert "notified crop" in pmfby["availability_note"]
    assert "season" in pmfby["availability_note"]

    excluded_ids = [
        scheme["scheme_id"] for scheme in excluded_schemes
    ]

    assert "PM-KUSUM-001" in excluded_ids
    assert "PM-KUSUM-001" not in scheme_ids

    pmkusum = next(
        scheme for scheme in excluded_schemes
        if scheme["scheme_id"] == "PM-KUSUM-001"
    )

    assert pmkusum["status"] == "under_review"
    assert pmkusum["exclusion_reason"]


def test_farmer_profile_request_is_accepted():
    response = client.post(
        "/discover-schemes",
        json={
            "state": "Odisha",
            "district": "Khordha",
            "issue": "agriculture",
            "farmer_profile": {
                "family_has_cultivable_land": True,
                "farmer_grows_notified_crop": True,
                "farm_is_in_notified_area": True,
                "farmer_has_insurable_interest": True,
                "crop": "Paddy",
                "season": "kharif",
                "crop_year": "2026"
            }
        }
    )

    assert response.status_code == 200

    data = response.json()
    assert data["farmer_profile_processed"] is True
    assert "recommendations" in data


def test_missing_farmer_information_remains_unknown():
    response = client.post(
        "/discover-schemes",
        json={
            "state": "Odisha",
            "district": "Khordha",
            "issue": "agriculture",
            "farmer_profile": {}
        }
    )

    assert response.status_code == 200

    data = response.json()

    for scheme in data["recommendations"]:
        if scheme["scheme_id"] in ["PM-KISAN-001", "PMFBY-001"]:
            assert scheme["eligibility_status"] == "UNKNOWN"


def test_existing_request_without_farmer_profile_is_valid():
    response = client.post(
        "/discover-schemes",
        json={
            "state": "Odisha",
            "district": "Khordha",
            "issue": "agriculture"
        }
    )

    assert response.status_code == 200


def test_missing_information_is_exposed_without_treating_false_as_missing():
    response = client.post(
        "/discover-schemes",
        json={
            "state": "Bihar",
            "district": "Patna",
            "issue": "agriculture",
            "farmer_profile": {
                "family_has_cultivable_land": True,
                "family_has_income_tax_payer": False,
            },
        },
    )
    assert response.status_code == 200
    scheme = next(
        scheme for scheme in response.json()["recommendations"]
        if scheme["scheme_id"] == "PM-KISAN-001"
    )
    assert scheme["eligibility_status"] == "UNKNOWN"
    assert "family_has_cultivable_land" not in scheme["missing_information"]
    assert "family_has_income_tax_payer" not in scheme["missing_information"]
    assert "family_is_institutional_landholder" in scheme["missing_information"]
