from datetime import date
from unittest.mock import patch

import pytest

from scripts.autonomous_agent import analyze
from scripts.autonomous_research import research
from scripts.candidate_research import candidate_urls
from scripts.dic_sections import COIR, CRAFTS, pending, section_document
from scripts.import_hf_bihar import approved_candidate_source
from scripts.official_source_finder import attach_matches, match_outcomes
from scripts.reviewed_source_identity import component_quote, reviewed_identity
from scripts.reviewed_source_search import search

TITLE = "Grant Of Margin Money For Availing Capital Loan"
OTHER = "Grant To Subsidy For Raw Materials Procurement"
NAME = '"Grant of Margin Money for Availing Capital Loan" Component of the "Development of Coir" Scheme'
CANDIDATE = {"canonical_id": "DISC-test", "canonical_name": NAME, "classification": "NEEDS_REVIEW",
             "hf_import": {"state_hint": "Puducherry", "slug": "gmmacl-dc"}}
FIELDS = {"description": "An example coir grant for training.",
          "benefits": "The programme provides a training grant.",
          "eligibility": "Applicants must be residents of Puducherry.",
          "application_steps": "Submit the form at the local training office."}


def accordion(label, body):
    return (f'<div class="views-row"><div class="views-accordion-header"><a>{label}</a></div>'
            f'<div class="views-field-body"><div>{body}</div></div></div>')


def page(rows):
    return ('<title>Development Of Coir | Official Website of District Industries Centre, '
            'Government of Puducherry, India</title><h1>Development Of Coir</h1>'
            '<div class="view-id-development_of_coir view-display-id-page">' + rows + '</div>')


FIRST = accordion(TITLE, " ".join(FIELDS.values()) +
                  '<script>Secret</script><i hidden>Hidden</i><span style="display: none">Invisible</span>')
SECOND = accordion(OTHER, "An unrelated grant with different criteria. " * 5)
HTML = page(FIRST + SECOND) + '<nav>' + accordion(TITLE, "Unrelated navigation " * 9) + '</nav>'


def test_scope_slug_and_parent_qualified_title_required_for_new_reference():
    rows = [CANDIDATE, dict(CANDIDATE, canonical_id="wrong", canonical_name=NAME.replace("Coir", "Silk")),
            dict(CANDIDATE, canonical_id="verified", classification="VERIFIED_SCHEME")]
    visited = []

    def read(url, allowed_url):
        if url == COIR:
            visited.append(url)
            assert allowed_url(url)
            return section_document(url, HTML, "")
        return {"url": url, "heading": ""}

    matches, _ = search(rows, today=date(2027, 1, 1), read=read)
    assert visited == [COIR]
    assert set(matches) == {"DISC-test"}
    assert matches["DISC-test"][COIR]["section"] == TITLE
    changed = attach_matches(rows, matches)
    assert match_outcomes(rows, matches, changed)["newly_source_ready"] == 1
    assert candidate_urls(changed[0]) == [COIR]
    assert not pending(changed)
    assert not attach_matches(changed, matches)
    assert not approved_candidate_source(CANDIDATE["hf_import"], CRAFTS)
    assert not approved_candidate_source(CANDIDATE["hf_import"], COIR + "?extra=1")
    assert not approved_candidate_source({"state_hint": "Bihar"}, COIR)
    assert not candidate_urls(dict(CANDIDATE, hf_import={"state_hint": "Puducherry", "slug": "isa",
                                                        "application_url_hint": CRAFTS}))


def test_discovery_has_no_claims_and_analysis_only_sees_one_component():
    listing = section_document(COIR, HTML, "")
    assert listing["text"] == "" and set(listing["section_titles"]) == {TITLE, OTHER}
    with patch("scripts.autonomous_research.read_official", return_value=(COIR, "text/html", "utf8", HTML.encode())):
        doc = research(COIR, NAME)
    assert doc["text"] == TITLE + " " + " ".join(FIELDS.values())
    assert doc["links"] == []
    assert component_quote(CANDIDATE, doc) == TITLE
    assert reviewed_identity(CANDIDATE, doc, TITLE)
    assert not reviewed_identity(CANDIDATE, doc, OTHER)
    assert not reviewed_identity(CANDIDATE, dict(doc, section_parent="Development Of Silk"), TITLE)
    with pytest.raises(ValueError):
        section_document(COIR, HTML, NAME.replace("Coir", "Silk"))


@pytest.mark.parametrize("html", [
    page(FIRST + FIRST), page(SECOND), page(FIRST.replace("views-field-body", "footer")),
    HTML.replace("view-id-development_of_coir", "view-id-development_of_silk"),
    HTML.replace("District Industries Centre", "Unrelated publisher"), page(FIRST[:-6]),
    page(accordion(TITLE, "<span hidden>Invisible</span>")), page(accordion(TITLE, SECOND)),
])
def test_malformed_or_unmatched_page_never_falls_back_to_full_page(html):
    with pytest.raises(ValueError):
        section_document(COIR, html, NAME)


@pytest.mark.parametrize("url,mime", [(CRAFTS, "text/html"), (COIR, "application/pdf")])
def test_no_redirect_or_mime_fallback(url, mime):
    with patch("scripts.autonomous_research.read_official", return_value=(url, mime, "utf8", HTML.encode())):
        with pytest.raises(ValueError):
            research(COIR, NAME)


def test_other_rows_cannot_supply_missing_facts_and_reviewer_can_reject():
    row = dict(CANDIDATE, source_references=[{"url": COIR, "source_type": "scheme_detail"}])
    doc = section_document(COIR, HTML, NAME)
    calls = []
    facts = {k: [v] for k, v in FIELDS.items()}

    def model(stage, name, document, claims=None):
        calls.append(stage)
        assert OTHER not in str(document)
        if stage == "verify":
            return {"approved": False}
        return {"kind": "scheme", "identity": NAME, "facts": facts,
                "geography": {"level": "state", "states": ["Puducherry"], "evidence": FIELDS["eligibility"]}}

    def run():
        return analyze(row, date(2027, 1, 1), fetch=lambda _: doc, model=model, diagnostics={})[1]

    assert run() == "independent_review_rejected"
    facts["application_steps"] = ["An unrelated grant with different criteria."]
    assert run() == "insufficient_core_evidence"
    assert calls == ["extract", "verify", "extract"]
