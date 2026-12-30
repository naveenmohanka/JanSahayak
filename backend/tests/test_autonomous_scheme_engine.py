from copy import deepcopy
from datetime import date
import pytest
from scripts.autonomous_agent import analyze
from scripts.autonomous_validation import validate
from scripts.autonomous_catalogue import apply_result
from scripts.normalize_catalogue import retain_autonomous_result
from app.services.autonomous_scheme_projection import project
from app.services.scheme_agent_auth import authorized_claims, WORKFLOW, REPO_ID
from app.services.eligibility_service import evaluate_scheme_eligibility
from app.engine.application_lifecycle import lifecycle

TODAY = date(2026, 12, 26)
NAME = "Example Student Assistance Scheme"
URL = "https://example.gov.in/scheme/example"
TEXT = (NAME + ". Financial assistance for college students. "
        "Eligible applicants are residents of Bihar. "
        "Applicants must be enrolled in college. "
        "Submit application through the official office. "
        "Identity proof and admission receipt required. "
        "Applications open from 01/12/2026. Last date 31/01/2027.")
DOC = {"url": URL, "heading": NAME, "text": TEXT, "links": []}
RAW = {"kind": "scheme", "identity": NAME,
       "facts": {"description": ["Financial assistance for college students."],
                 "benefits": ["Financial assistance for college students."],
                 "eligibility": ["Applicants must be enrolled in college."],
                 "documents": ["Identity proof and admission receipt required."],
                 "application_steps": ["Submit application through the official office."]},
       "geography": {"level": "state", "states": ["Bihar"], "districts": [],
                     "evidence": "Eligible applicants are residents of Bihar."},
       "category": "education", "application_url": URL,
       "window": {"opens_on": "2026-12-01", "closes_on": "2027-01-31",
                  "opening_evidence": "Applications open from 01/12/2026.",
                  "closing_evidence": "Last date 31/01/2027."}}
CANDIDATE = {"canonical_id": "DISC-TEST", "canonical_name": NAME,
             "classification": "DISCOVERY_CANDIDATE", "origin": "discovery",
             "official_information_url": URL, "source_references": []}


def test_supported_facts_and_dates():
    facts, reason = validate(CANDIDATE, DOC, RAW, TODAY)
    assert reason == "validated"
    assert facts["application_deadline"] == "2027-01-31"
    assert facts["applicable_states"] == ["bihar"]
    assert facts["required_documents"] == RAW["facts"]["documents"]


def test_fabricated_facts_or_scope_cannot_publish():
    bad = {**RAW, "facts": {**RAW["facts"], "benefits": ["Free cash of 100000 rupees"]}}
    assert validate(CANDIDATE, DOC, bad, TODAY)[0] is None
    bad = {**RAW, "geography": {**RAW["geography"], "states": ["Punjab"]}}
    assert validate(CANDIDATE, DOC, bad, TODAY)[0] is None
    bad = {**RAW, "window": {**RAW["window"], "closes_on": "2028-01-31"}}
    assert validate(CANDIDATE, DOC, bad, TODAY)[0]["application_window"] is None


def validate_scope(states, evidence, level="state", districts=None, supplied=True):
    doc = {**DOC, "text": TEXT + " " + evidence if supplied else TEXT}
    raw = {**RAW, "geography": {"level": level, "states": states,
                               "districts": districts or [], "evidence": evidence}}
    return validate(CANDIDATE, doc, raw, TODAY)


@pytest.mark.parametrize("state,hindi", [
    ("andhra pradesh", "आंध्र प्रदेश"), ("arunachal pradesh", "अरुणाचल प्रदेश"),
    ("assam", "असम"), ("bihar", "बिहार"), ("chhattisgarh", "छत्तीसगढ़"),
    ("goa", "गोवा"), ("gujarat", "गुजरात"), ("haryana", "हरियाणा"),
    ("himachal pradesh", "हिमाचल प्रदेश"), ("jharkhand", "झारखण्ड"),
    ("karnataka", "कर्नाटक"), ("kerala", "केरल"), ("madhya pradesh", "मध्य प्रदेश"),
    ("maharashtra", "महाराष्ट्र"), ("manipur", "मणिपुर"), ("meghalaya", "मेघालय"),
    ("mizoram", "मिज़ोरम"), ("nagaland", "नागालैंड"), ("odisha", "ओडिशा"),
    ("punjab", "पंजाब"), ("rajasthan", "राजस्थान"), ("sikkim", "सिक्किम"),
    ("tamil nadu", "तमिलनाडु"), ("telangana", "तेलंगाना"), ("tripura", "त्रिपुरा"),
    ("uttar pradesh", "उत्तर प्रदेश"), ("uttarakhand", "उत्तराखंड"),
    ("west bengal", "पश्चिम बंगाल"), ("delhi", "दिल्ली"),
    ("jammu and kashmir", "जम्मू एवं कश्मीर"), ("ladakh", "लद्दाख"),
    ("chandigarh", "चंडीगढ़"), ("puducherry", "पुदुचेरी"),
    ("lakshadweep", "लक्षद्वीप"), ("andaman and nicobar islands", "अंडमान और निकोबार द्वीपसमूह"),
    ("dadra and nagar haveli and daman and diu", "दादरा और नगर हवेली और दमन और दीव"),
])
def test_hindi_scope_maps_all_states_and_union_territories(state, hindi):
    for key in (state, hindi):
        facts, reason = validate_scope([key], f"{hindi} के निवासी आवेदन कर सकते हैं।")
        assert reason == "validated"
        assert facts["applicable_states"] == [state]


def test_hindi_scope_normalizes_mixed_names_without_duplicates():
    facts, reason = validate_scope(["Bihar", "बिहार", "झारखंड"],
                                   "बिहार और झारखंड के निवासी आवेदन कर सकते हैं।")
    assert reason == "validated"
    assert facts["applicable_states"] == ["bihar", "jharkhand"]


@pytest.mark.parametrize("phrase", ["देश भर", "देशभर", "सभी राज्यों", "पूरे भारत",
                                    "संपूर्ण भारत", "सम्पूर्ण भारत", "भारत भर", "पूरे देश"])
def test_hindi_nationwide_evidence_requires_central_scope(phrase):
    evidence = f"यह योजना {phrase} में लागू है।"
    for key in ("all", phrase):
        facts, reason = validate_scope([key], evidence, level="central")
        assert reason == "validated"
        assert facts["applicable_states"] == ["all"]
        assert validate_scope([key], evidence, level="state") == (None, "scope_unknown")


@pytest.mark.parametrize("states,evidence", [
    (["bihar"], "पंजाब के निवासी आवेदन कर सकते हैं।"),
    (["बिहार"], "पंजाब के निवासी आवेदन कर सकते हैं।"),
    (["bihar", "punjab"], "बिहार के निवासी आवेदन कर सकते हैं।"),
    (["bihar"], "बिहारी भाषा का प्रशिक्षण उपलब्ध है।"),
    (["assam"], "असमर्थ विद्यार्थियों को सहायता मिलेगी।"),
    (["unknown"], "बिहार के निवासी आवेदन कर सकते हैं।"),
    (["all"], "बिहार के निवासी आवेदन कर सकते हैं।"),
])
def test_hindi_scope_rejects_wrong_state_or_partial_word(states, evidence):
    assert validate_scope(states, evidence, level="central") == (None, "scope_unknown")


def test_hindi_scope_still_requires_an_actual_quote_and_district():
    evidence = "बिहार के निवासी आवेदन कर सकते हैं।"
    assert validate_scope(["bihar"], evidence, supplied=False) == (None, "scope_unknown")
    assert validate_scope(["bihar"], evidence, level="district") == (None, "scope_unknown")
    assert validate_scope(["बिहार"], evidence, level="district",
                          districts=["Patna"]) == (None, "scope_unknown")


def test_independent_reviewer_must_approve():
    def model(stage, *args):
        return RAW if stage == "extract" else {"approved": False}
    assert analyze(CANDIDATE, TODAY, fetch=lambda _: DOC, model=model)[1] == "independent_review_rejected"
    def approve(stage, *args):
        return RAW if stage == "extract" else {"approved": True}
    facts, reason, _ = analyze(CANDIDATE, TODAY, fetch=lambda _: DOC, model=approve)
    assert facts and reason == "approved"


def test_publish_project_and_preserve_through_normalization():
    facts, _ = validate(CANDIDATE, DOC, RAW, TODAY)
    record = apply_result(CANDIDATE, facts, "approved", DOC, [], TODAY, "2026-12-26T00:00:00+00:00")
    assert record["classification"] == "VERIFIED_SCHEME"
    assert record["eligibility_conditions"] == []
    scheme = project(record)
    assert scheme and lifecycle(scheme.application_window, TODAY).status == "OPEN"
    assert evaluate_scheme_eligibility(scheme, {})["eligibility_status"] == "UNKNOWN"
    replay = dict(CANDIDATE)
    retain_autonomous_result(replay, record)
    assert replay["classification"] == "VERIFIED_SCHEME"
    assert replay["application_window"] == record["application_window"]
    failure = apply_result(record, None, "source_or_provider_unavailable", None, [], TODAY,
                           "2026-12-27T00:00:00+00:00")
    assert failure["classification"] == "VERIFIED_SCHEME"
    assert failure["last_verified_at"] == record["last_verified_at"]


@pytest.mark.parametrize("reason", [
    "identity_not_grounded", "insufficient_core_evidence", "scope_unknown",
    "not_confirmed_scheme", "independent_review_rejected", "no_official_source",
    "provider_unavailable", "source_or_provider_unavailable",
])
def test_failed_verified_refresh_preserves_facts_and_verification(reason):
    facts, _ = validate(CANDIDATE, DOC, RAW, TODAY)
    record = apply_result(CANDIDATE, facts, "approved", DOC, [], TODAY, "2026-12-26T00:00:00+00:00")
    original = deepcopy(record)
    attempted = "2027-01-10T00:00:00+00:00"
    failure = apply_result(record, None, reason, None, [], date(2027, 1, 10), attempted)
    assert record == original
    assert {key: value for key, value in failure.items() if key != "analysis"} == {
        key: value for key, value in original.items() if key != "analysis"
    }
    assert failure["analysis"] == {**original["analysis"], "result": reason, "last_attempt": attempted}
    assert project(failure) is not None


@pytest.mark.parametrize("reason,classification", [
    ("scope_unknown", "NEEDS_REVIEW"),
    ("insufficient_core_evidence", "NEEDS_REVIEW"),
    ("provider_unavailable", "DISCOVERY_CANDIDATE"),
    ("source_or_provider_unavailable", "DISCOVERY_CANDIDATE"),
])
def test_failed_unverified_candidate_is_not_promoted(reason, classification):
    result = apply_result(CANDIDATE, None, reason, None, [], TODAY, "2026-12-26")
    assert result["classification"] == classification
    assert result["analysis"]["result"] == reason
    assert "last_verified_at" not in result


def test_duplicate_on_verified_refresh_preserves_previous_evidence():
    facts, _ = validate(CANDIDATE, DOC, RAW, TODAY)
    record = apply_result(CANDIDATE, facts, "approved", DOC, [], TODAY, "2026-12-26")
    duplicate = {**record, "canonical_id": "DISC-DUP"}
    result = apply_result(record, facts, "approved", DOC, [duplicate],
                          date(2027, 1, 10), "2027-01-10")
    assert {key: value for key, value in result.items() if key != "analysis"} == {
        key: value for key, value in record.items() if key != "analysis"
    }
    assert result["analysis"] == {**record["analysis"], "result": "possible_duplicate",
                                  "related_id": "DISC-DUP", "last_attempt": "2027-01-10"}


def test_successful_verified_refresh_updates_verification_date():
    facts, _ = validate(CANDIDATE, DOC, RAW, TODAY)
    record = apply_result(CANDIDATE, facts, "approved", DOC, [], TODAY, "2026-12-26")
    new_doc = {**DOC, "text": TEXT + " Additional official guidance."}
    result = apply_result(record, facts, "approved", new_doc, [], date(2027, 1, 10), "2027-01-10")
    assert result["classification"] == "VERIFIED_SCHEME"
    assert result["last_verified_at"] == "2027-01-10"
    assert result["analysis"]["last_success"] == "2027-01-10"
    assert result["analysis"]["evidence_sha256"] != record["analysis"]["evidence_sha256"]


def test_exact_duplicate_stays_review_only():
    facts, _ = validate(CANDIDATE, DOC, RAW, TODAY)
    existing = {**CANDIDATE, **facts, "canonical_id": "DUP"}
    result = apply_result(CANDIDATE, facts, "approved", DOC, [existing], TODAY, "2026-12-26")
    assert result["classification"] == "NEEDS_REVIEW"
    assert result["analysis"]["related_id"] == "DUP"


def test_oidc_claims_restrict_repository_workflow_and_branch():
    good = {"repository_id": REPO_ID, "repository": "naveenmohanka/JanSahayak",
            "ref": "refs/heads/main", "workflow_ref": WORKFLOW, "event_name": "schedule"}
    assert authorized_claims(good)
    for key, value in [("repository_id", "1"), ("ref", "refs/heads/feature"),
                       ("workflow_ref", "other"), ("event_name", "pull_request")]:
        assert not authorized_claims({**good, key: value})


def test_gujarati_scope_and_gujarati_dates_are_grounded():
    facts, reason = validate_scope(["ગુજરાત"], "ગુજરાત ના રહેવાસી અરજી કરી શકે છે.")
    assert reason == "validated" and facts["applicable_states"] == ["gujarat"]
    assert validate_scope(["gujarat"], "મહારાષ્ટ્ર ના રહેવાસી અરજી કરી શકે છે.")[0] is None
    doc = {**DOC, "text": TEXT + " અરજી શરૂ તારીખ ૦૧/૧૨/૨૦૨૬. અરજી કરવાની છેલ્લી તારીખ ૩૧/૦૧/૨૦૨૭."}
    raw = {**RAW, "window": {"opens_on": "2026-12-01", "closes_on": "2027-01-31",
           "opening_evidence": "અરજી શરૂ તારીખ ૦૧/૧૨/૨૦૨૬.", "closing_evidence": "અરજી કરવાની છેલ્લી તારીખ ૩૧/૦૧/૨૦૨૭."}}
    facts, _ = validate(CANDIDATE, doc, raw, TODAY)
    assert facts["application_deadline"] == "2027-01-31"
    assert facts["application_window"]["opens_on"] == "2026-12-01"


def test_hf_wrong_jurisdiction_rejected_even_if_quote_is_real():
    candidate = dict(CANDIDATE, hf_import={"state_hint": "Gujarat"})
    assert validate(candidate, DOC, RAW, TODAY) == (None, "hf_scope_mismatch")
    candidate["hf_import"]["state_hint"] = "Bihar"
    assert validate(candidate, DOC, RAW, TODAY)[1] == "validated"
    candidate["hf_import"]["state_hint"] = "Central"
    assert validate(candidate, DOC, RAW, TODAY) == (None, "hf_scope_mismatch")
