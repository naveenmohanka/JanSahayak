from copy import deepcopy

import pytest

from scripts.autonomous_agent import AgentUnavailable, analyze
from scripts.autonomous_validation import district_in_scope
from scripts.grounded_recovery import labelled_steps
from tests.test_evidence_guided_recovery import DOC, RAW, ROW, NOW
from tests.test_grounded_recovery import run_case
from tests.test_source_intelligence import partial_docs, CANDIDATE, TODAY, URL, RAW as PAIR_RAW


@pytest.mark.parametrize("state", [[], None, "Bihar", ["बिहार"]])
def test_recover_only_from_complete_official_residence_requirement(state):
    clause = "Applicants must reside in Bihar."
    scope = {"level": "state", "states": state, "evidence": "Applicants must reside"}
    facts, reason, calls, diag = run_case(clause, scope=scope)
    assert (reason, calls) == ("approved", ["extract", "verify"])
    assert facts["applicable_states"] == ["bihar"]
    assert diag["restored_fields"] == ["geography"]
    assert run_case(clause, scope=scope, approve=False)[1] == "independent_review_rejected"


@pytest.mark.parametrize("change", [
    {"level": "district"}, {"districts": ["Patna"]}, {"states": ["Goa"]},
    {"evidence": "App invented this"}, {"states": "Bihar and Goa"},
])
def test_never_overwrite_conflicting_or_unverified_scope(change):
    scope = {"level": "state", "states": [], "evidence": "Applicants must reside", **change}
    assert run_case("Applicants must reside in Bihar.", scope=scope)[1] == "scope_unknown"


def test_do_not_expand_truncated_or_ambiguous_residence():
    for clause in ["Applicants must reside in Bihar or Goa.", "Applicants must reside in Bihar district.",
                   "Applicants must reside in Bihar except Patna.", "Applicants must reside in Bihar"]:
        scope = {"level": "state", "states": [], "evidence": "Applicants must reside"}
        assert run_case(clause, scope=scope)[1] == "scope_unknown"


def test_district_needs_whole_literal_name():
    assert district_in_scope("Gaya", "gaya district")
    assert not district_in_scope("Gaya", "magaya district")
    assert not district_in_scope("गय", "गया जिला")
    assert not district_in_scope("", "anywhere")


@pytest.mark.parametrize("suffix, expected", [("ESAS", "approved"), ("OTHER", "identity_not_grounded")])
def test_full_name_and_exact_official_initials(suffix, expected):
    name = ROW["canonical_name"] + " (" + suffix + ")"
    doc = {**DOC, "heading": name, "text": DOC["text"].replace(DOC["heading"], name)}
    calls = []
    def model(stage, _, source, claims=None):
        calls.append(stage)
        if stage == "extract":
            return deepcopy(RAW)
        assert claims["identity_evidence"] == name and source == doc
        return {"approved": True}
    result = analyze({**ROW, "canonical_name": name}, NOW.date(), lambda _: doc, model, {})
    assert result[1] == expected
    assert ("verify" in calls) == (expected == "approved")


def test_labelled_application_steps_are_literal():
    assert labelled_steps("Application steps\nSubmit the form at the school office.") == "Submit the form at the school office."
    assert not labelled_steps("Application steps\nDo not submit the form at the school office.")
    assert not labelled_steps("Application steps\nSchool office contact details.")
    assert labelled_steps("आवेदन करने की प्रक्रिया: विद्यालय में आवेदन पत्र जमा करें।") == "विद्यालय में आवेदन पत्र जमा करें।"


@pytest.mark.parametrize("error_kind", ["request_rejected", "rate_limited", "authorization"])
def test_rejected_optional_repair_retains_linked_source_but_outages_propagate(error_kind):
    a, b = partial_docs()
    a["text"] += " How to apply"
    diag = {"_repair_allowance": 1}
    calls = []
    def model(stage, _, source, claims=None):
        calls.append(stage)
        if stage == "verify":
            assert claims["field_source_urls"]["application_steps"] == b["url"]
            return {"approved": True}
        if "validation_feedback" in source:
            raise AgentUnavailable(error_kind, "extract", 1, 422, 400)
        return deepcopy(PAIR_RAW)
    def run():
        return analyze(CANDIDATE, TODAY, lambda url: a if url == URL else b, model, diag)
    if error_kind == "request_rejected":
        assert run()[1] == "approved"
        assert calls == ["extract", "extract", "extract", "verify"]
        assert diag["repair_failure"]["provider_status"] == 400
    else:
        with pytest.raises(AgentUnavailable):
            run()


def test_retry_cannot_silently_widen_district_scope():
    first = deepcopy(RAW)
    first["geography"].update(level="district", districts=["Patna"])
    outputs = iter([first, RAW])
    def model(stage, *_):
        assert stage == "extract"
        return next(outputs)
    result = analyze(ROW, NOW.date(), lambda _: DOC, model, {"_repair_allowance": 1})
    assert result[:2] == (None, "scope_unknown")


def test_recovered_identity_survives_partial_validation_and_linked_review():
    a, b = partial_docs()
    def model(stage, name, source, claims=None):
        if stage == "verify":
            assert claims["field_source_urls"]["application_steps"] == b["url"]
            return {"approved": True}
        return {**PAIR_RAW, "identity": ""} if source["url"] == a["url"] else PAIR_RAW
    result = analyze(CANDIDATE, TODAY, lambda url: a if url == URL else b, model, {})
    assert result[1] == "approved"
