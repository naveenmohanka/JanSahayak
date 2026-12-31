"""Independent regression cases against the actual registered FastAPI application."""

import pytest
from fastapi.testclient import TestClient

from main import app
from app.services.bihar_eligibility_prescreen import PrescreenInputError, evaluate_prescreen


CLIENT = TestClient(app)
PREFIX = "/v2/eligibility-prescreen/rules"
BLUY = "BRULE-BLUY-001"
PROFILE = {
    "bihar_permanent_resident": True,
    "age_on_application_date_years": 29,
    "aadhaar_address_state": "Bihar",
    "monthly_family_income_inr": 5500,
    "another_family_member_already_received_bluy": False,
    "applicant_or_family_received_mmuy_component": False,
    "business_activity_on_62_item_list": True,
}


@pytest.fixture(autouse=True)
def opt_in_to_reviewed_test_preview(monkeypatch):
    monkeypatch.setenv("BIHAR_PRESCREEN_ENABLED", "true")


def evaluate_api(rule_id, profile, consent=False):
    return CLIENT.post(
        f"{PREFIX}/{rule_id}/evaluate",
        json={"profile": profile, "sensitive_data_consent": consent},
    )


@pytest.mark.parametrize("field,value", [
    ("monthly_family_income_inr", -1),
    ("age_on_application_date_years", -2),
    ("monthly_family_income_inr", 10**350),
    ("monthly_family_income_inr", 10**15 + 1),
    ("monthly_family_income_inr", True),
    ("monthly_family_income_inr", "5500"),
])
def test_invalid_numbers_return_422_not_match_or_server_failure(field, value):
    response = evaluate_api(BLUY, {**PROFILE, field: value})
    assert response.status_code == 422
    assert response.headers["Cache-Control"] == "no-store"
    assert "screening_status" not in response.json()


@pytest.mark.parametrize("rule_id,profile", [
    ("BRULE-KRISHI-INPUT-2026-001", {"crop_loss_percent": 101}),
    ("BRULE-KRISHI-INPUT-2026-001", {"eligible_crop_area_hectares": -1}),
    ("BRULE-MIN-HOSTEL-001", {"hostel_days_in_relevant_month": 32}),
    ("BRULE-MIN-HOSTEL-001", {"hostel_days_in_relevant_month": 20.5}),
    ("BRULE-JSSK-001", {"newborn_age_days": 1.5}),
    ("BRULE-GEN-SCHOLARSHIP-001", {"class_grade": 2.5}),
])
def test_semantic_numeric_bounds(rule_id, profile):
    assert evaluate_api(rule_id, profile, consent=True).status_code == 422


@pytest.mark.parametrize("value", [float("inf"), float("-inf"), float("nan")])
def test_nonfinite_numbers_are_rejected(value):
    with pytest.raises(PrescreenInputError, match="numeric range"):
        evaluate_prescreen(BLUY, {**PROFILE, "monthly_family_income_inr": value})


@pytest.mark.parametrize("state,expected", [
    ("बिहार", "POTENTIAL_MATCH"),
    (" Bihar ", "POTENTIAL_MATCH"),
    (" उत्तर प्रदेश ", "DOES_NOT_MATCH"),
    ("Jharkhand", "DOES_NOT_MATCH"),
    ("बिहार नहीं", "DOES_NOT_MATCH"),
    ("", "MORE_INFORMATION_REQUIRED"),
])
def test_state_alias_exact_and_other_states_do_not_match(state, expected):
    response = evaluate_api(BLUY, {**PROFILE, "aadhaar_address_state": state})
    assert response.status_code == 200
    assert response.json()["screening_status"] == expected
    assert response.headers["Cache-Control"] == "no-store"


@pytest.mark.parametrize("body", [
    {"profile": "SYNTHETIC_PRIVATE_VALUE"},
    {"profile": {}, "SYNTHETIC_PRIVATE_KEY": "SYNTHETIC_PRIVATE_VALUE"},
    {"profile": {"SYNTHETIC_PRIVATE_KEY": "SYNTHETIC_PRIVATE_VALUE"}},
    {"profile": {}, "sensitive_data_consent": "SYNTHETIC_PRIVATE_VALUE"},
    {"profile": {str(i): "SYNTHETIC_PRIVATE_VALUE" for i in range(41)}},
    {"profile": {"hiv_positive_self_confirmed": "SYNTHETIC_PRIVATE_VALUE"},
     "sensitive_data_consent": True},
])
def test_framework_and_domain_errors_do_not_echo_user_data(body):
    response = CLIENT.post(f"{PREFIX}/BRULE-SHATABDI-001/evaluate", json=body)
    assert response.status_code == 422
    assert "SYNTHETIC_PRIVATE" not in response.text
    assert response.headers["Cache-Control"] == "no-store"


def test_malformed_json_does_not_echo_user_data():
    response = CLIENT.post(
        f"{PREFIX}/{BLUY}/evaluate",
        content='{"profile":"SYNTHETIC_PRIVATE_VALUE"',
        headers={"Content-Type": "application/json"},
    )
    assert response.status_code == 422
    assert "SYNTHETIC_PRIVATE" not in response.text
    assert response.headers["Cache-Control"] == "no-store"


def test_sensitive_consent_required_even_for_non_http_callers():
    with pytest.raises(PrescreenInputError, match="consent"):
        evaluate_prescreen("BRULE-SHATABDI-001", {}, sensitive_data_consent="yes")


def test_form_contract_options_and_input_bounds():
    result = CLIENT.get(f"{PREFIX}/BRULE-JSY-001").json()
    fields = {field["field"]: field for field in result["input_fields"]}
    assert set(fields["delivery_facility_type"]["enum_options"]) == {
        "GOVERNMENT_HEALTH_FACILITY", "ACCREDITED_PRIVATE", "OTHER",
    }
    assert fields["delivery_area_type"]["evaluated_automatically"] is False
    assert fields["delivery_area_type"]["required_for_rule"] is False
    assert fields["delivery_area_type"]["enum_options"] == []

    bluy = CLIENT.get(f"{PREFIX}/{BLUY}").json()
    income = next(f for f in bluy["input_fields"] if f["field"] == "monthly_family_income_inr")
    assert income["numeric_constraints"]["minimum"] == 0


def test_historical_cycle_form_has_no_personal_questions():
    detail = CLIENT.get(f"{PREFIX}/BRULE-MMUY-001").json()
    assert not detail["evaluation_enabled"]
    assert not detail["input_fields"]
    summary = CLIENT.get(PREFIX).json()
    historical = next(r for r in summary["rules"] if r["rule_id"] == detail["rule_id"])
    assert historical["input_fields"] == []


@pytest.mark.parametrize("category,expected", [
    ("SC", "MANUAL_REVIEW"),
    ("sc", "MANUAL_REVIEW"),
    ("OTHER", "DOES_NOT_MATCH"),
    ("mistyped-category", "MORE_INFORMATION_REQUIRED"),
    (None, "MORE_INFORMATION_REQUIRED"),
])
def test_unknown_enum_is_not_confused_with_explicit_other(category, expected):
    response = evaluate_api("BRULE-SCST-HOSTEL-001", {
        "social_category": category,
        "currently_studying": True,
        "resides_in_department_dr_ambedkar_hostel": True,
        "hostel_residence_verified_by_hostel": True,
    }, consent=True)
    assert response.status_code == 200
    assert response.json()["screening_status"] == expected


def test_consent_gate_no_evaluated_fields_or_cache():
    response = evaluate_api("BRULE-SHATABDI-001", {
        "hiv_positive_self_confirmed": True, "regular_art_treatment": True,
    })
    assert response.status_code == 200
    assert response.json()["screening_status"] == "MORE_INFORMATION_REQUIRED"
    assert response.json()["condition_results"] == []
    assert response.json()["matched_group_ids"] == []
    assert response.headers["Cache-Control"] == "no-store"


def test_existing_main_routes_are_unchanged():
    assert CLIENT.get("/health").status_code == 200
    assert CLIENT.get("/catalogue").status_code == 200
    # Verify prescreen-specific sanitisation did not replace the global handler.
    assert CLIENT.post("/discover-schemes", json={}).status_code == 422


def test_preview_disabled_by_default(monkeypatch):
    monkeypatch.delenv("BIHAR_PRESCREEN_ENABLED", raising=False)
    assert CLIENT.get(PREFIX).status_code == 503
    response = evaluate_api(BLUY, PROFILE)
    assert response.status_code == 503
    assert response.headers["Cache-Control"] == "no-store"


@pytest.mark.parametrize("age,expected", [(31, "MANUAL_REVIEW"), (180, "MANUAL_REVIEW"), (366, "MANUAL_REVIEW"), (367, "DOES_NOT_MATCH")])
def test_infant_prescreen_matches_nhm_one_year_not_30_days(age, expected):
    response = evaluate_api("BRULE-JSSK-001", {
        "pregnant_or_postpartum_patient": False,
        "sick_newborn_or_infant": True,
        "newborn_age_days": age,
        "delivery_or_care_at_public_facility": True,
    }, consent=True)
    assert response.status_code == 200
    assert response.json()["screening_status"] == expected
    assert any("nhm.gov.in/index4.php" in s["source_url"] for s in response.json()["sources"])
