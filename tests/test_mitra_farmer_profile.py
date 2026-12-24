
from types import SimpleNamespace
from unittest.mock import Mock

from app.schemas.mitra import MitraChatRequest
from app.services import mitra_service


def make_request(farmer_profile=None):
    data = {
        "state": "Bihar",
        "district": "Supaul",
        "issue": "agriculture",
        "scheme_id": "PM-KISAN-001",
        "message": "Am I eligible?",
    }

    if farmer_profile is not None:
        data["farmer_profile"] = farmer_profile

    return MitraChatRequest(**data)


def setup_mitra_mocks(monkeypatch):
    scheme = {
        "scheme_id": "PM-KISAN-001",
        "name": "PM-KISAN",
    }

    recommendation_result = {
        "recommendations": [scheme]
    }

    recommendation_mock = Mock(
        return_value=recommendation_result
    )

    monkeypatch.setattr(
        mitra_service,
        "recommend_schemes",
        recommendation_mock,
    )

    monkeypatch.setattr(
        mitra_service.genai,
        "Client",
        Mock(),
    )

    monkeypatch.setattr(
        mitra_service,
        "generate_with_retry",
        Mock(
            return_value=SimpleNamespace(text="Test reply")
        ),
    )

    monkeypatch.setenv("GEMINI_API_KEY", "test-key")

    return recommendation_mock


def test_old_mitra_request_without_farmer_profile(monkeypatch):
    recommendation_mock = setup_mitra_mocks(monkeypatch)

    request = make_request()

    result = mitra_service.chat_with_mitra(request)

    assert result["reply"] == "Test reply"

    sent_data = recommendation_mock.call_args.args[0]

    assert sent_data["state"] == "Bihar"
    assert sent_data["district"] == "Supaul"

    assert "family_has_cultivable_land" not in sent_data


def test_mitra_request_with_farmer_profile(monkeypatch):
    recommendation_mock = setup_mitra_mocks(monkeypatch)

    request = make_request({
        "family_has_cultivable_land": True,
        "family_has_income_tax_payer": False,
        "farmer_grows_notified_crop": True,
        "crop": "Wheat",
        "season": "rabi",
    })

    mitra_service.chat_with_mitra(request)

    sent_data = recommendation_mock.call_args.args[0]

    assert sent_data["state"] == "Bihar"
    assert sent_data["district"] == "Supaul"

    assert sent_data["family_has_cultivable_land"] is True
    assert sent_data["family_has_income_tax_payer"] is False
    assert sent_data["farmer_grows_notified_crop"] is True
    assert sent_data["crop"] == "Wheat"
    assert sent_data["season"] == "rabi"


def test_missing_farmer_profile_values_remain_none(monkeypatch):
    recommendation_mock = setup_mitra_mocks(monkeypatch)

    request = make_request({
        "family_has_cultivable_land": True,
    })

    mitra_service.chat_with_mitra(request)

    sent_data = recommendation_mock.call_args.args[0]

    assert sent_data["family_has_cultivable_land"] is True
    assert sent_data["family_has_income_tax_payer"] is None
