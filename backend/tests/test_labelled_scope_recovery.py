from copy import deepcopy
from datetime import date

import pytest

from scripts.autonomous_validation import validate
from scripts.evidence_repair import extract_with_repair, eligible_for_revision_retry
from scripts.labelled_scope_recovery import labelled_scope

NAME = "Student Learning Grant"
FACTS = {
    "description": ["Student Learning Grant supports education."],
    "benefits": ["Students receive a monthly grant."],
    "eligibility": ["Students enrolled in college may apply."],
    "application_steps": ["Submit the form to the college office."],
}
ROW = {"canonical_name": NAME}
RAW = {"kind": "scheme", "identity": NAME, "facts": FACTS,
       "geography": {"level": "unknown", "states": [], "districts": [], "evidence": ""}}
DOC = {"url": "https://example.gov.in/scheme/grant", "heading": NAME, "links": [],
       "text": " ".join([NAME, *[v[0] for v in FACTS.values()], "Applicable States: Bihar."])}


def test_explicit_label_passes_normal_validation():
    original = deepcopy(RAW)
    diag = {}
    proposal, facts, reason = extract_with_repair(
        ROW, DOC, date(2027, 1, 1), lambda *args: RAW, diag)
    assert reason == "validated"
    assert facts["applicable_states"] == ["bihar"]
    assert facts["geographic_evidence"] == "Applicable States: Bihar."
    assert diag["restored_fields"] == ["geography"]
    assert RAW == original
    assert validate(ROW, DOC, proposal, date(2027, 1, 1))[1] == "validated"


@pytest.mark.parametrize("label", [
    "Office State: Bihar.", "Not applicable states: Bihar.",
    "Applicable States: Bihar, Jharkhand.", "Applicable States: Bihar or Punjab.",
    "Applicable States: Bihar. Only in Patna district.",
    "Applicable States: Bihar. Applicable States: Punjab.",
    "Applicable States: Bihar district.", "Applicable States: Bihar; Punjab.",
])
def test_ambiguous_labels_are_not_recovered(label):
    doc = {**DOC, "text": DOC["text"].replace("Applicable States: Bihar.", label)}
    assert labelled_scope(ROW, doc, RAW) is None


@pytest.mark.parametrize("scope", [
    {"level": "district", "districts": ["Patna"]},
    {"level": "central", "states": ["all"]},
    {"level": "state", "states": ["Punjab"]},
    {"level": "unknown", "evidence": "Invented scope quote"},
])
def test_existing_conflicting_scope_is_preserved(scope):
    assert labelled_scope(ROW, DOC, {**RAW, "geography": scope}) is None


def test_local_eligibility_and_dataset_mismatch_stay_private():
    sentence = "Students in Patna district may apply."
    doc = {**DOC, "text": DOC["text"] + " " + sentence}
    raw = {**RAW, "facts": {**FACTS, "eligibility": [sentence]}}
    assert labelled_scope(ROW, doc, raw) is None
    row = {**ROW, "hf_import": {"state_hint": "Punjab"}}
    proposal = labelled_scope(row, DOC, RAW)
    assert validate(row, DOC, proposal, date(2027, 1, 1))[1] == "hf_scope_mismatch"
    _, facts, _ = extract_with_repair(row, DOC, date(2027, 1, 1),
                                     lambda *args: RAW, {})
    assert not facts


def test_revision_retry_is_bounded_to_scope_for_v11():
    previous = {"engine": "autonomous-v1", "extraction_revision": "evidence-guided-v11"}
    assert eligible_for_revision_retry(ROW, {**previous, "result": "scope_unknown"})
    assert not eligible_for_revision_retry(ROW, {**previous, "result": "insufficient_core_evidence"})
    assert not eligible_for_revision_retry(ROW, {**previous, "result": "independent_review_rejected"})
