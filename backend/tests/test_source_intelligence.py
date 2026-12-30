from copy import deepcopy
from datetime import date

import pytest

from scripts import official_source_finder as finder
from scripts.autonomous_agent import analyze
from scripts.autonomous_validation import validate
from scripts.autonomous_catalogue import apply_result
from scripts.candidate_research import candidate_urls
from scripts.pdf_evidence import focused_text
from tests.test_autonomous_scheme_engine import CANDIDATE, DOC, RAW, TODAY, NAME, URL

INDEX = "https://education.goa.gov.in/schemes-scholarships/"
PDF = "https://education.goa.gov.in/wp-content/uploads/2024/11/schemes-planning.pdf"
SEED = {"scope": "Goa", "url": INDEX,
        "pdf_path_prefix": "/wp-content/uploads/2024/11/", "max_pdfs": 2}


def goa_row():
    return {**CANDIDATE, "classification": "NEEDS_REVIEW", "hf_import": {"state_hint": "Goa"},
            "official_information_url": "https://www.myscheme.gov.in/schemes/example"}


def test_finder_matches_exact_pdf_titles_once_without_fetching_policy_holds():
    candidate = goa_row()
    html = f'<a href="{PDF}">Download</a><a href="{PDF}">Duplicate</a><a href="https://www.myscheme.gov.in/schemes/a">{NAME}</a>'
    def read(url, allowed):
        assert url == INDEX and allowed(url)
        return url, "text/html", "utf-8", html.encode()
    calls = []
    def pdf(url, allowed):
        assert allowed(url)
        calls.append(url)
        return url, ("Index", "The " + NAME + " is described here.")
    found, stats = finder.match_directory(SEED, [candidate], read, pdf)
    assert calls == [PDF] and stats["pdfs_read"] == 1
    assert found[candidate["canonical_id"]][PDF]["page"] == 2
    result = finder.attach_matches([candidate], found)
    assert len(result) == 1 and result[0]["classification"] == "NEEDS_REVIEW"
    assert candidate_urls(result[0]) == [PDF]
    assert finder.attach_matches(result, found) == []
    assert candidate["source_references"] == []


def test_no_wrong_state_no_partial_name_and_no_disallowed_url():
    candidate = goa_row()
    assert finder.candidates_for_scope([candidate], "Bihar") == []
    assert not finder.contains_title("example student assistance schemes", NAME)
    assert finder.attach_matches([candidate], {candidate["canonical_id"]: {
        "https://www.myscheme.gov.in/schemes/a": {"match": "title"}}}) == []


def test_pdf_page_selection_beyond_first_twelve():
    pages = (NAME + " contents",) + ("unrelated text",) * 40 + (
        NAME + " eligibility benefits application documents procedure", "application steps follow")
    text, page = focused_text(pages, NAME)
    assert page == 42 and "application steps follow" in text
    assert "unrelated text" not in text


def partial_docs():
    link = "https://example.gov.in/files/guidelines.pdf"
    a = {**DOC, "text": DOC["text"].replace(RAW["facts"]["application_steps"][0], ""),
         "links": [{"url": link, "label": "Scheme guidelines", "research_hint": True}]}
    b = {**DOC, "url": link,
         "text": DOC["text"].replace(RAW["facts"]["benefits"][0], "")}
    return a, b


def run_pair(a, b, approve=True, wrong_scope=False):
    calls = []
    def model(stage, name, document, claims=None):
        calls.append(stage)
        if stage == "verify":
            assert "OFFICIAL SOURCE 1:" in document["text"] and "OFFICIAL SOURCE 2:" in document["text"]
            assert claims["field_source_urls"]["application_steps"] == b["url"]
            return {"approved": approve}
        raw = deepcopy(RAW)
        if wrong_scope and document["url"] == b["url"]:
            raw["geography"]["states"] = ["Punjab"]
        return raw
    result = analyze(CANDIDATE, TODAY, fetch=lambda url: a if url == URL else b, model=model)
    return result, calls


def test_multi_source_missing_facts_recovered_with_separate_provenance():
    a, b = partial_docs()
    (facts, reason, evidence), calls = run_pair(a, b)
    assert reason == "approved" and calls == ["extract", "extract", "verify"]
    assert facts["benefits"] == RAW["facts"]["benefits"]
    record = apply_result(CANDIDATE, facts, reason, evidence, [], TODAY, "2026-12-28T00:00:00+00:00")
    assert record["classification"] == "VERIFIED_SCHEME"
    assert {r["url"] for r in record["source_references"]} == {a["url"], b["url"]}
    assert record["field_source_urls"]["application_steps"] == b["url"]


def test_multi_source_rejects_wrong_scope_or_independent_rejection():
    a, b = partial_docs()
    (facts, reason, _), calls = run_pair(a, b, approve=False)
    assert facts is None and reason == "independent_review_rejected"
    (facts, _, _), calls = run_pair(a, b, wrong_scope=True)
    assert facts is None and "verify" not in calls


def test_multi_source_without_related_anchor_cannot_merge():
    a, b = partial_docs()
    a["links"][0]["label"] = "Unrelated"
    (facts, _, _), calls = run_pair(a, b)
    assert facts is None and "verify" not in calls


@pytest.mark.parametrize("name,local", [("tamil nadu","தமிழ்நாடு"), ("kerala","കേരളം"),
    ("karnataka","ಕರ್ನಾಟಕ"), ("telangana","తెలంగాణ"), ("west bengal","পশ্চিমবঙ্গ"),
    ("odisha","ଓଡ଼ିଶା"), ("punjab","ਪੰਜਾਬ"), ("assam","অসম")])
def test_regional_scope_needs_exact_local_state_quote(name, local):
    quote = f"{local} – eligible residents may apply."
    doc = {**DOC, "text": DOC["text"] + " " + quote}
    raw = deepcopy(RAW)
    raw["geography"] = {"level":"state","states":[local],"evidence":quote}
    facts, reason = validate(CANDIDATE, doc, raw, TODAY)
    assert reason == "validated" and facts["applicable_states"] == [name]
    raw["geography"]["states"] = ["Bihar"]
    assert not validate(CANDIDATE, doc, raw, TODAY)[0]


def test_corrupted_pdf_text_is_not_authoritative():
    from scripts.pdf_evidence import corrupted, remember_pdf, cached_pdf
    assert corrupted(("garbled\x04word\x04" * 30))
    assert not corrupted("Applicants must submit the form at the local office. " * 3)
    url = "https://example.gov.in/scan.pdf"
    remember_pdf(url, ("OCR text",), discovery=True)
    assert cached_pdf(url) is None and cached_pdf(url, True) == ("OCR text",)


def test_source_finder_permission_diagnostics_do_not_fetch_a_blocked_directory(monkeypatch):
    from scripts import autonomous_research as research
    calls = []
    monkeypatch.setattr(research, "robots_allowed", lambda url: False)
    monkeypatch.setattr(research, "_open_official", lambda *args, **kwargs: calls.append(args))
    with pytest.raises(research.SourceAccessError, match="robots_denied_or_unavailable"):
        research.read_official(INDEX, lambda url: True)
    with pytest.raises(research.SourceAccessError, match="unreviewed_source_scope"):
        research.read_official(INDEX, lambda url: False)
    with pytest.raises(research.SourceAccessError, match="explicit_policy_hold"):
        research.read_official("https://www.myscheme.gov.in/schemes/example")
    assert not calls


def test_discovery_report_distinguishes_policy_holds_from_reviewable_hosts(monkeypatch):
    from scripts.autonomous_research import SourceAccessError
    held = goa_row()
    held["hf_import"]["application_url_hint"] = "https://www.myscheme.gov.in/schemes/example"
    reviewable = deepcopy(held)
    reviewable["canonical_id"] = "DISC-SECOND"
    reviewable["hf_import"]["application_url_hint"] = "https://www.goa.gov.in/other-schemes"

    def denied(*args, **kwargs):
        raise SourceAccessError("robots_denied_or_unavailable")

    monkeypatch.setattr(finder, "match_directory", denied)
    report = finder.run(seeds=[SEED], dry_records=[held, reviewable])
    assert report["directories"][0]["failure_reason"] == "robots_denied_or_unavailable"
    assert report["explicit_policy_holds"] == [
        {"scope": "Goa", "host": "www.myscheme.gov.in", "leads": 1}]
    assert report["priority_unreviewed_hosts"] == [
        {"scope": "Goa", "host": "www.goa.gov.in", "leads": 1}]
    assert report["records_updated"] == report["new_verified"] == 0


def test_worker_preserves_safe_source_policy_failure_reason():
    from scripts.autonomous_agent import source_failure
    from scripts.autonomous_research import SourceAccessError
    result = source_failure(SourceAccessError("robots_denied_or_unavailable"), INDEX)
    assert result["kind"] == "policy_blocked"
    assert result["policy_reason"] == "robots_denied_or_unavailable"
    assert result["host"] == "education.goa.gov.in"
