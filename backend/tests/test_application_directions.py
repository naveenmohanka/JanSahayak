from copy import deepcopy
from unittest.mock import Mock, patch

from scripts.application_directions import reconcile_steps, reindex_steps, separate_steps
from scripts.dic_sections import COIR, CRAFTS
from tests.test_dic_sections import CANDIDATE, TITLE

PAYMENT = "The margin money will be released to the bank on behalf of the entrepreneurs."
LETTERS = ["II. The promoter should produce the sanction letter for the loan.",
           "IV. The promoter should submit an under taking letter assuring continued operation."]
EVIDENCE = {"identity": TITLE, "validation": "autonomous-v1", "eligibility": LETTERS,
            "application_steps": [PAYMENT], "benefits": [PAYMENT]}
VERIFIED = {**CANDIDATE, "classification": "VERIFIED_SCHEME", "verification_method": "AI_SOURCE_CHECKED",
            "analysis": {"engine": "autonomous-v1", "last_success": "original"},
            "official_information_url": COIR, "application_steps": [PAYMENT], "benefits": [PAYMENT],
            "eligibility_evidence": LETTERS, "content_hash": "previous",
            "source_references": [{"url": COIR, "source_type": "scheme_detail", "evidence": EVIDENCE}]}
DOC = {"url": COIR, "section_parent": "Development Of Coir", "heading": TITLE,
       "text": " ".join([TITLE, *LETTERS, PAYMENT])}


def test_quoted_disbursement_is_not_an_application_step():
    assert separate_steps(CANDIDATE, DOC, EVIDENCE)["application_steps"] == LETTERS
    negative = dict(EVIDENCE, eligibility=["The promoter should not submit the letter."])
    assert separate_steps(CANDIDATE, DOC, negative)["application_steps"] == []
    valid = dict(EVIDENCE, application_steps=[PAYMENT, "Submit the form at the office."])
    assert separate_steps(CANDIDATE, DOC, valid)["application_steps"] == ["Submit the form at the office."]
    assert separate_steps(CANDIDATE, dict(DOC, url=CRAFTS), EVIDENCE) == EVIDENCE


def test_idempotent_reindex_preserves_verification_and_original_quotes():
    original = deepcopy(VERIFIED)
    result = reindex_steps(VERIFIED)
    assert result["application_steps"] == LETTERS
    evidence = result["source_references"][0]["evidence"]
    assert evidence["application_steps"] == evidence["eligibility"] == LETTERS
    assert evidence["benefits"] == [PAYMENT]
    assert result["content_hash"] != original["content_hash"]
    assert result["analysis"] == original["analysis"]
    assert result["classification"] == "VERIFIED_SCHEME"
    assert reindex_steps(result) is None
    assert VERIFIED == original


def test_no_reindex_for_unreviewed_mixed_or_changed_facts():
    for edits in ({"classification": "NEEDS_REVIEW"}, {"analysis": {}}, {"source_references": []},
                  {"eligibility_evidence": LETTERS[:1]}, {"canonical_name": "Other grant"},
                  {"benefits": ["Unrelated"]}, {"field_source_urls": {"eligibility": CRAFTS}},
                  {"application_steps": ["Submit the form."]}, {"official_information_url": CRAFTS}):
        assert reindex_steps({**VERIFIED, **edits}) is None
    row = deepcopy(VERIFIED)
    row["source_references"][0]["evidence"]["validation"] = "unreviewed"
    assert reindex_steps(row) is None


def test_writer_rereads_and_never_overwrites_a_concurrent_correction():
    db = Mock()
    db.execute.return_value.fetchall.return_value = [(reindex_steps(VERIFIED),)]
    with patch("scripts.normalize_catalogue.persist_records") as persist:
        assert reconcile_steps(db, [VERIFIED]) == {}
        persist.assert_not_called()
        db.execute.return_value.fetchall.return_value = [(VERIFIED,)]
        updated = reconcile_steps(db, [VERIFIED])
        assert updated[VERIFIED["canonical_id"]]["application_steps"] == LETTERS
        persist.assert_called_once()
        assert "pg_advisory_xact_lock" in db.execute.call_args_list[0].args[0]
        assert "FOR UPDATE" in db.execute.call_args_list[1].args[0]
