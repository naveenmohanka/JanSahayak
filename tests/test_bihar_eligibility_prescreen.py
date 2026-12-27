import gzip
import json
from pathlib import Path

import pytest
from fastapi import FastAPI
from fastapi.testclient import TestClient

from app.api.bihar_eligibility_prescreen import router
from app.services.bihar_eligibility_prescreen import (
    PrescreenInputError,
    evaluate_prescreen,
    get_prescreen_rule,
    list_prescreen_rules,
)


APP = FastAPI()
APP.include_router(router)
CLIENT = TestClient(APP)
FIXTURE = Path(__file__).with_name("bihar_rule_test_cases_batch_11.json.gz")


@pytest.fixture(autouse=True)
def opt_in_to_reviewed_test_preview(monkeypatch):
    monkeypatch.setenv("BIHAR_PRESCREEN_ENABLED", "true")


def _legacy_to_batch12(expected):
    if expected.startswith("DOES_NOT_MATCH"):
        return "DOES_NOT_MATCH"
    if expected == "MORE_INFORMATION_REQUIRED":
        return expected
    if expected == "POTENTIAL_MATCH":
        return "POTENTIAL_MATCH"
    return "MANUAL_REVIEW"


def test_all_batch11_synthetic_cases_against_integrated_adapter():
    fixture = json.loads(gzip.decompress(FIXTURE.read_bytes()).decode("utf-8"))
    for case in fixture["test_cases"]:
        if case["rule_id"] == "BRULE-MMUY-001":
            # Historical FY 2025–26 rules are deliberately not evaluated.
            result = evaluate_prescreen(case["rule_id"], {})
            assert result["screening_status"] == "MANUAL_REVIEW", case["test_id"]
            continue
        result = evaluate_prescreen(
            case["rule_id"], case["profile"], sensitive_data_consent=True
        )
        assert result is not None, case["test_id"]
        assert result["screening_status"] == _legacy_to_batch12(case["expected"]), case["test_id"]


def test_only_explicitly_whitelisted_rule_readiness_can_return_potential_match():
    fixture = json.loads(gzip.decompress(FIXTURE.read_bytes()).decode("utf-8"))
    for case in fixture["test_cases"]:
        if case["rule_id"] == "BRULE-MMUY-001":
            continue
        result = evaluate_prescreen(
            case["rule_id"], case["profile"], sensitive_data_consent=True
        )
        if result["screening_status"] == "POTENTIAL_MATCH":
            assert result["logic_readiness"] == "ready_for_pre_screen_not_final_decision"


def test_sensitive_rule_requires_consent_before_evaluation():
    result = evaluate_prescreen(
        "BRULE-SHATABDI-001",
        {"age_on_application_date_years": 30},
        sensitive_data_consent=False,
    )
    assert result["screening_status"] == "MORE_INFORMATION_REQUIRED"
    assert result["consent"]["granted"] is False
    assert "hiv_positive_self_confirmed" in {
        field["field"] for field in result["consent"]["sensitive_fields"]
    }
    assert result["condition_results"] == []


def test_sensitive_values_are_not_echoed_in_response():
    result = evaluate_prescreen(
        "BRULE-SHATABDI-001",
        {
            "age_on_application_date_years": 30,
            "hiv_positive_self_confirmed": True,
            "regular_art_treatment": True,
            "registered_art_centre_in_bihar": True,
        },
        sensitive_data_consent=True,
    )
    serialized = json.dumps(result)
    assert '"hiv_positive_self_confirmed": true' not in serialized.lower()
    assert '"regular_art_treatment": true' not in serialized.lower()
    assert result["screening_status"] == "MANUAL_REVIEW"


def test_missing_answers_remain_unknown_and_are_not_false():
    result = evaluate_prescreen(
        "BRULE-BLUY-001", {"bihar_permanent_resident": True}
    )
    assert result["underlying_rule_status"] == "UNKNOWN"
    assert result["screening_status"] == "MORE_INFORMATION_REQUIRED"
    assert "age_on_application_date_years" in result["missing_information"]


def test_extra_profile_fields_are_rejected_to_minimize_data_collection():
    with pytest.raises(PrescreenInputError, match="Unsupported profile field"):
        evaluate_prescreen("BRULE-BLUY-001", {"aadhaar_number": "1234"})


def test_unknown_field_is_rejected_even_before_sensitive_consent():
    with pytest.raises(PrescreenInputError, match="Unsupported profile field"):
        evaluate_prescreen(
            "BRULE-SHATABDI-001",
            {"aadhaar_number": "not-collected", "hiv_positive_self_confirmed": True},
            sensitive_data_consent=False,
        )


def test_wrong_profile_type_is_rejected_without_coercion():
    with pytest.raises(PrescreenInputError, match="must be a JSON number"):
        evaluate_prescreen(
            "BRULE-BLUY-001",
            {"age_on_application_date_years": "29"},
        )


def test_membership_operator_works_for_enum_component_values():
    from app.services.bihar_eligibility_prescreen import _compare_rule_value
    from app.engine.eligibility_engine import EligibilityStatus

    assert _compare_rule_value("EBC", "in", ["SC", "EBC"]) == EligibilityStatus.MET
    assert _compare_rule_value("GENERAL", "not_in", ["SC", "ST"]) == EligibilityStatus.MET
    assert _compare_rule_value(None, "in", ["SC", "EBC"]) == EligibilityStatus.UNKNOWN


def test_sensitive_consent_must_be_explicit_boolean():
    response = CLIENT.post(
        "/v2/eligibility-prescreen/rules/BRULE-SHATABDI-001/evaluate",
        json={"profile": {}, "sensitive_data_consent": "yes"},
    )
    assert response.status_code == 422


def test_rule_list_and_detail_endpoints_expose_question_metadata():
    response = CLIENT.get("/v2/eligibility-prescreen/rules")
    assert response.status_code == 200
    body = response.json()
    assert body["count"] == 12
    assert any(item["rule_id"] == "BRULE-BLUY-001" for item in body["rules"])

    detail = CLIENT.get("/v2/eligibility-prescreen/rules/BRULE-BLUY-001")
    assert detail.status_code == 200
    assert detail.json()["input_fields"]
    assert detail.json()["sources"]
    assert detail.json()["canonical_scheme_id"] is None

    jsy_detail = CLIENT.get("/v2/eligibility-prescreen/rules/BRULE-JSY-001")
    assert jsy_detail.status_code == 200
    assert jsy_detail.json()["canonical_scheme_id"] == "JSY-001"


def test_api_evaluation_returns_android_status_contract():
    response = CLIENT.post(
        "/v2/eligibility-prescreen/rules/BRULE-BLUY-001/evaluate",
        json={
            "sensitive_data_consent": False,
            "profile": {
                "bihar_permanent_resident": True,
                "age_on_application_date_years": 29,
                "aadhaar_address_state": "Bihar",
                "monthly_family_income_inr": 5500,
                "another_family_member_already_received_bluy": False,
                "applicant_or_family_received_mmuy_component": False,
                "business_activity_on_62_item_list": True,
            },
        },
    )
    assert response.status_code == 200
    assert response.json()["screening_status"] == "POTENTIAL_MATCH"
    assert response.json()["underlying_rule_status"] == "MET"
    assert "final_government_decision" in response.json()


def test_unknown_rule_returns_404():
    response = CLIENT.post(
        "/v2/eligibility-prescreen/rules/DOES-NOT-EXIST/evaluate",
        json={"profile": {}},
    )
    assert response.status_code == 404


def test_rule_metadata_includes_only_verified_canonical_mappings():
    rules = {item["rule_id"]: item for item in list_prescreen_rules()}
    assert rules["BRULE-JSY-001"]["canonical_scheme_id"] == "JSY-001"
    assert rules["BRULE-JSY-001"]["mapping_status"] == "mapped_exact_parent_scheme"
    assert rules["BRULE-BLUY-001"]["canonical_scheme_id"] is None
    assert rules["BRULE-SCST-MEDHAVRITI-001"]["canonical_scheme_id"] is None
    assert rules["BRULE-MMUY-001"]["evaluation_enabled"] is False


def test_historical_mmuy_cycle_is_not_evaluated_or_marked_as_not_match():
    result = evaluate_prescreen(
        "BRULE-MMUY-001",
        {},
        sensitive_data_consent=False,
    )
    assert result["screening_status"] == "MANUAL_REVIEW"
    assert result["application_window_status"] == "CLOSED_FOR_REFERENCED_CYCLE"
    assert result["underlying_rule_status"] == "UNKNOWN"
    assert result["condition_results"] == []
    assert result["consent"]["required"] is False
    with pytest.raises(PrescreenInputError, match="closed historical cycle"):
        evaluate_prescreen("BRULE-MMUY-001", {"social_category": "SC"})


def test_evaluation_response_includes_canonical_id_when_exact_mapping_exists():
    result = evaluate_prescreen(
        "BRULE-JSY-001",
        {"pregnant_or_recently_delivered": True,
         "delivery_facility_type": "GOVERNMENT_HEALTH_FACILITY",
         "home_delivery": False},
        sensitive_data_consent=True,
    )
    assert result["canonical_scheme_id"] == "JSY-001"
    assert result["screening_status"] == "MANUAL_REVIEW"


def test_canonical_mapping_points_to_an_existing_catalogue_id():
    from pathlib import Path
    import json
    catalogue_path = Path(__file__).parents[1] / "data" / "schemes.json"
    catalogue = json.loads(catalogue_path.read_text(encoding="utf-8"))
    canonical_ids = {item["scheme_id"] for item in catalogue}
    mapped = [item for item in list_prescreen_rules() if item["canonical_scheme_id"]]
    assert mapped
    assert all(item["canonical_scheme_id"] in canonical_ids for item in mapped)
