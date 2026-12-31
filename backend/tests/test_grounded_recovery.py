from copy import deepcopy

import pytest

from scripts.autonomous_agent import analyze
from scripts.autonomous_validation import quote, identity_matches
from scripts.grounded_recovery import grounded_scope, labelled_steps, scope_passage
from tests.test_evidence_guided_recovery import DOC, RAW, ROW, NOW, QUOTES


def run_case(eligibility, *, approve=True, scope=None, steps=None, candidate=ROW):
    raw = deepcopy(RAW)
    raw["geography"] = scope or {"level": "state", "states": [" Bihar "], "evidence": ""}
    raw["facts"]["eligibility"] = [eligibility]
    doc = {**DOC, "text": DOC["text"].replace(QUOTES["eligibility"], eligibility)}
    if steps:
        doc["text"] = doc["text"].replace(QUOTES["application_steps"], steps)
        raw["facts"]["application_steps"] = []
    calls, diag = [], {}
    original = deepcopy(raw)

    def model(stage, name, source, claims=None):
        calls.append(stage)
        if stage == "extract":
            return raw
        assert source is doc and claims["geographic_evidence"] == eligibility
        assert all(step in doc["text"] for step in claims["application_steps"])
        return {"approved": approve}

    facts, reason, _ = analyze(candidate, NOW.date(), lambda _: doc, model, diag)
    assert raw == original
    return facts, reason, calls, diag


@pytest.mark.parametrize("clause", [
    QUOTES["eligibility"], "Applicants must reside in Bihar.",
    "आवेदक को बिहार राज्य का स्थायी निवासी होना चाहिए।",
])
def test_literal_recovery_still_requires_reviewer(clause):
    facts, reason, calls, diag = run_case(clause, steps="How to apply: Submit the form to the school office.")
    assert calls == ["extract", "verify"]
    assert reason == "approved" and facts["geographic_evidence"] == clause
    assert facts["application_steps"] == ["Submit the form to the school office."]
    assert diag["restored_fields"] == ["application_steps", "geography"]
    assert run_case(clause, approve=False)[:2] == (None, "independent_review_rejected")


@pytest.mark.parametrize("clause", [
    "The office is located in Bihar.", "Applicants must not be residents of Bihar.",
    "Applicants must reside in Bihar or Punjab.", "Students must reside in Bihar district.",
    "Applicants must be residents of Bihar but not of Patna.", "Applicants must reside in Punjab.",
    "आवेदक को बिहार का निवासी होना आवश्यक नहीं है।",
])
def test_ambiguous_recovery_stays_private(clause):
    assert run_case(clause)[:3] == (None, "scope_unknown", ["extract"])


def test_no_overwrite_of_district_or_unverified_quote():
    for change in ({"level": "district"}, {"districts": ["Patna"]}, {"evidence": "Invented quote"},
                   {"states": ["Goa"]}, {"states": ["Bihar", "Goa"]}):
        assert not scope_passage({**RAW["geography"], "evidence": "", **change}, [QUOTES["eligibility"]])
    assert not quote("          ", DOC)
    assert not identity_matches("student grant", "student grants")


def test_unique_explicit_step_only():
    step = "How to apply: Submit your application at the office."
    assert not labelled_steps(step + " " + step)
    assert not labelled_steps("How to apply: Applications are currently closed.")
    assert not labelled_steps("How to apply: Find more information here.")
    assert not labelled_steps("How to apply: Submit the application")
    assert labelled_steps("आवेदन प्रक्रिया: आवेदन पत्र विद्यालय में जमा करें।") == "आवेदन पत्र विद्यालय में जमा करें।"


def test_heading_restores_only_an_omitted_matching_identity():
    for identity, heading, expected in [
        ("", DOC["heading"], "approved"),
        ("Other Scheme", DOC["heading"], "identity_not_grounded"),
        (None, "Other Scheme Name", "identity_not_grounded"),
    ]:
        doc = {**DOC, "heading": heading}
        def model(stage, *args):
            return {**RAW, "identity": identity} if stage == "extract" else {"approved": True}
        assert analyze(ROW, NOW.date(), lambda _: doc, model, {})[1] == expected


def test_hindi_vowel_signs_distinguish_different_titles():
    name = "कन्या विकास योजना"
    other = "कन्या विकेस योजना"
    doc = {**DOC, "heading": other, "text": DOC["text"].replace(DOC["heading"], other)}
    def model(stage, *args):
        return {**RAW, "identity": other} if stage == "extract" else {"approved": True}
    assert analyze({**ROW, "canonical_name": name}, NOW.date(), lambda _: doc, model, {})[1] == "identity_not_grounded"


def test_missing_state_needs_complete_standalone_residence_sentence():
    scope = {"level": "unknown", "states": [], "evidence": ""}
    for clause in ["Applicants must reside in Bihar.", "आवेदक बिहार का मूल निवासी होना चाहिए।"]:
        facts, reason, _, _ = run_case(clause, scope=scope)
        assert reason == "approved" and facts["applicable_states"] == ["bihar"]
    for clause in ["Applicants must reside in Bihar", "Applicants must reside in Bihar or Goa.",
                   "Applicants must reside in Bihar and other states."]:
        assert run_case(clause, scope=scope)[1] == "scope_unknown"


def test_missing_scope_requires_literal_agreeing_residence():
    clause = "Applicants must reside in Bihar."
    doc = {"text": "Example scheme. " + clause}
    scope = {"level": "state", "states": ["Bihar"], "districts": [],
             "evidence": "Invented evidence about Bihar"}
    assert not grounded_scope(scope, [clause], doc)
    scope = {**scope, "evidence": ""}
    assert grounded_scope(scope, [clause], doc)["evidence"] == clause
    assert grounded_scope(None, [clause], doc)["states"] == ["bihar"]
    assert not grounded_scope({**scope, "states": ["Goa"]}, [clause], doc)
    assert not grounded_scope({**scope, "level": "district"}, [clause], doc)
    assert not grounded_scope(scope, ["The office is located in Bihar."], doc)
    assert not grounded_scope(scope, ["Applicants must reside in Bihar or Goa."], doc)
    office = "The office is located in Bihar."
    assert not grounded_scope({**scope, "evidence": office}, [clause],
                              {"text": doc["text"] + " " + office})
