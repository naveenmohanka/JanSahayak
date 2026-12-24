
from types import SimpleNamespace
from unittest.mock import Mock

from fastapi.testclient import TestClient

from main import app
from app.services import mitra_service


client = TestClient(app)


def setup_mitra_mocks(monkeypatch):
    scheme = {
        "scheme_id": "PM-KISAN-001",
        "name": "PM-KISAN",
        "eligibility_status": "UNKNOWN",
        "condition_results": [],
        "eligibility_group_results": [],
    }

    monkeypatch.setattr(
        mitra_service,
        "recommend_schemes",
        Mock(return_value={"recommendations": [scheme]}),
    )

    monkeypatch.setattr(
        mitra_service.genai,
        "Client",
        Mock(),
    )

    monkeypatch.setattr(
        mitra_service,
        "generate_with_retry",
        Mock(return_value=SimpleNamespace(text="Test reply")),
    )

    monkeypatch.setenv("GEMINI_API_KEY", "test-key")


def test_mitra_api_accepts_old_android_request(monkeypatch):
    setup_mitra_mocks(monkeypatch)

    response = client.post(
        "/mitra/chat",
        json={
            "state": "Bihar",
            "district": "Supaul",
            "issue": "agriculture",
            "scheme_id": "PM-KISAN-001",
            "message": "Am I eligible?",
        },
    )

    assert response.status_code == 200

    data = response.json()

    assert data["reply"] == "Test reply"
    assert data["scheme_id"] == "PM-KISAN-001"
    assert data["scheme_name"] == "PM-KISAN"


def test_mitra_api_accepts_optional_farmer_profile(monkeypatch):
    setup_mitra_mocks(monkeypatch)

    response = client.post(
        "/mitra/chat",
        json={
            "state": "Bihar",
            "district": "Supaul",
            "issue": "agriculture",
            "scheme_id": "PM-KISAN-001",
            "message": "Am I eligible?",
            "farmer_profile": {
                "family_has_cultivable_land": True,
                "family_has_income_tax_payer": False,
                "farmer_grows_notified_crop": True,
                "crop": "Wheat",
                "season": "rabi",
            },
        },
    )

    assert response.status_code == 200
    assert response.json()["reply"] == "Test reply"


def test_mitra_api_rejects_missing_required_fields():
    response = client.post(
        "/mitra/chat",
        json={
            "state": "Bihar",
            "district": "Supaul",
        },
    )

    assert response.status_code == 422
