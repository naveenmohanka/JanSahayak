from scripts.import_hf_bihar import approved_candidate_source
from scripts.reviewed_source_identity import entries, matching_candidates, reviewed_identity

ENTRY = entries()[0]
URL = ENTRY["url"]
NAME = ENTRY["canonical_name"]
TITLE = ENTRY["official_names"][0]
ROW = {"canonical_id": "test", "canonical_name": NAME, "hf_import": {"state_hint": "Maharashtra"}}
DOC = {"url": URL, "heading": TITLE + " – Directorate of Technical Education"}


def test_only_reviewed_page_is_allowed():
    assert approved_candidate_source(ROW["hf_import"], URL)
    assert not approved_candidate_source(ROW["hf_import"], URL + "?other=1")
    assert not approved_candidate_source({"state_hint": "Telangana"}, URL)


def test_alias_requires_matching_scheme_source_and_heading():
    assert reviewed_identity(ROW, DOC, TITLE)
    assert not reviewed_identity(ROW, {**DOC, "url": URL + "other"}, TITLE)
    assert not reviewed_identity(ROW, {**DOC, "heading": "Other scholarship"}, TITLE)
    assert not reviewed_identity({**ROW, "canonical_name": "Other scholarship"}, DOC, TITLE)
    assert not reviewed_identity(ROW, DOC, "Other scholarship")


def test_discovery_matches_only_reviewed_canonical_identity():
    assert list(matching_candidates("Maharashtra", URL, DOC, [ROW])) == ["test"]
    assert not list(matching_candidates("Telangana", URL, DOC, [ROW]))
