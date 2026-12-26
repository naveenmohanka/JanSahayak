from datetime import date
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
