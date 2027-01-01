from copy import deepcopy
from datetime import date

import pytest

from scripts.autonomous_agent import analyze
from scripts.evidence_repair import eligible_for_revision_retry
from scripts.reviewed_source_identity import component_quote

NAME = '"In-Plant Training" Component of the "Development of Industries" Scheme'
URL = "https://dic.py.gov.in/plant-training"
TITLE = "In-Plant Training | Official Website of District Industries Centre, Government of Puducherry, India"
ROW = {"canonical_id": "DISC-example", "classification": "NEEDS_REVIEW", "canonical_name": NAME,
       "source_references": [{"url": URL, "source_type": "scheme_detail"}],
       "hf_import": {"state_hint": "Puducherry"}}
# Synthetic facts to exercise the existing quote and scope validators.
FIELDS = {"description": ["The scheme provides vocational training."],
          "benefits": ["The scheme pays a training stipend."],
          "eligibility": ["Applicants must be residents of Puducherry."],
          "application_steps": ["Submit the application form at the training office."]}
DOC = {"url": URL, "heading": TITLE + " Style Switcher",
       "text": TITLE + " You are here Home » In-Plant Training In-Plant Training "
       + " ".join(v[0] for v in FIELDS.values()), "links": []}
RAW = {"kind": "scheme", "identity": NAME, "facts": FIELDS,
       "geography": {"level": "state", "states": ["Puducherry"], "evidence": FIELDS["eligibility"][0]}}


def run(raw, approve=True):
    calls, diagnostics = [], {}

    def model(stage, name, doc, claims=None):
        calls.append(stage)
        if stage == "extract":
            assert doc["evidence_hints"]["identity"] == ["In-Plant Training"]
            return raw
        assert doc is DOC
        assert claims["identity_evidence"] == "In-Plant Training"
        return {"approved": approve}

    facts, reason, _ = analyze(ROW, date(2027, 1, 1), model=model,
                               fetch=lambda url: DOC, diagnostics=diagnostics)
    return facts, reason, diagnostics, calls


@pytest.mark.parametrize("identity", [None, "", NAME, "In Plant Training"])
def test_component_quote_revalidated_and_independently_reviewed(identity):
    facts, reason, diagnostics, calls = run(dict(RAW, identity=identity))
    assert facts["identity_evidence"] == "In-Plant Training"
    assert reason == "approved"
    assert calls == ["extract", "verify"]
    assert diagnostics["restored_fields"] == ["identity"]
    assert run(RAW, approve=False)[1] == "independent_review_rejected"


def test_do_not_replace_conflicts_or_fill_facts_from_a_title():
    assert run(dict(RAW, identity="Training in Coir"))[1] == "identity_not_grounded"
    assert run(dict(RAW, kind="other"))[1] == "not_confirmed_scheme"
    incomplete = deepcopy(RAW)
    incomplete["facts"]["application_steps"] = ["Unquoted instructions here."]
    facts, reason, _, calls = run(incomplete)
    assert facts is None and reason == "insufficient_core_evidence"
    assert calls == ["extract"]
    # A quoted residence condition can separately restore geography.
    no_scope = dict(RAW, geography={}, facts=dict(FIELDS, eligibility=FIELDS["description"]))
    assert run(no_scope)[1] == "scope_unknown"


def test_exact_publisher_breadcrumb_and_attachment_required():
    assert component_quote(ROW, DOC) == "In-Plant Training"
    for doc in (dict(DOC, heading="Other page"), dict(DOC, url=URL + "/other"),
                dict(DOC, text=DOC["text"].replace("Home »", "Navigation")),
                dict(DOC, text=DOC["text"][len(TITLE):])):
        assert component_quote(ROW, doc) is None
    for row in (dict(ROW, canonical_name="In-Plant Training"), dict(ROW, source_references=[]),
                dict(ROW, hf_import={"state_hint": "Goa"})):
        assert component_quote(row, DOC) is None


def test_revision_slot_only_for_unchecked_otherwise_complete_identity_gap():
    gap = {"reason": "identity_not_grounded", "missing_core": [],
           "identity_quote_grounded": False, "scope_quote_grounded": True}
    previous = {"engine": "autonomous-v1", "result": gap["reason"],
                "diagnostics": {"validation_gaps": [gap]}}
    assert eligible_for_revision_retry(ROW, previous)
    assert not eligible_for_revision_retry(dict(ROW, classification="VERIFIED_SCHEME"), previous)
    assert not eligible_for_revision_retry(dict(ROW, source_references=[]), previous)
    assert not eligible_for_revision_retry(ROW, dict(previous, result="independent_review_rejected"))
    for change in ({"missing_core": ["application_steps"]}, {"scope_quote_grounded": False},
                   {"identity_quote_grounded": True}):
        assert not eligible_for_revision_retry(ROW, dict(previous, diagnostics={
            "validation_gaps": [{**gap, **change}]}))
    previous["diagnostics"]["component_title_checked"] = True
    assert not eligible_for_revision_retry(ROW, previous)
