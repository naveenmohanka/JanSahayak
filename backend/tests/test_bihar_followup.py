from datetime import date
from copy import deepcopy

import pytest

from app.schemas.normalized_catalogue import NormalizedSchemeResponse
from app.services.autonomous_scheme_projection import project
from app.services.bihar_discovery import verified_slugs
from app.services.normalized_catalogue import _with_lifecycle
from scripts.bihar_document_followup import DOC_ID, DOCUMENTS, SOURCE, document_update
from scripts.bihar_remaining import validate_sources
from scripts.normalize_catalogue import stable_content_hash
from scripts.publish_bihar_reviews import load_reviews, plan, reviewed_record

TODAY = date(2026, 12, 28)


def test_followup_preserves_scope_source_and_dates():
    reviews, candidates = load_reviews("followup")
    writes, skipped = plan(reviews, candidates)
    assert not skipped and len(writes) == 6
    assert plan(reviews, writes)[0] == []
    assert verified_slugs(writes, {}, TODAY) == {r["slug"] for r in reviews}
    for record in writes:
        public = _with_lifecycle(NormalizedSchemeResponse.model_validate(record), TODAY)
        legacy = project(record)
        assert public.classification == "VERIFIED_SCHEME" and legacy
        assert public.official_information_url == legacy.official_source
        assert public.applicable_states == ["Bihar"]
        assert all(rule.evaluation_mode == "manual" for rule in legacy.eligibility_criteria)
        assert public.benefits and public.eligibility_evidence and public.application_steps
        if record["hf_import"]["slug"] == "bcebcgrhs":
            assert public.application_lifecycle.status == "CLOSING_SOON"
            assert public.application_lifecycle.closes_on == date(2026, 12, 31)
            assert str(public.application_lifecycle.source_url) in [r["url"] for r in record["source_references"]]
            assert _with_lifecycle(public, date(2027, 1, 1)).application_lifecycle.status == "RECENTLY_CLOSED"
            assert _with_lifecycle(public, date(2027, 1, 31)).application_lifecycle.status == "ARCHIVED"
            assert project(record).application_window.closes_on == date(2026, 12, 31)
        else:
            assert public.application_lifecycle.status == "UNVERIFIED"
            assert not public.application_deadline


def test_window_needs_pinned_evidence_exact_dates_and_identity():
    reviews, candidates = load_reviews("followup")
    school = next(x for x in reviews if x["slug"] == "bcebcgrhs")
    lead = next(x for x in candidates if x["canonical_id"] == school["id"])
    for update in (
        {"closes_on": "2027-12-31"}, {"opens_on": "2026-12-29"},
        {"source_url": "https://bihar.gov.in/"}, {"mode": "rolling"},
    ):
        changed = deepcopy(school)
        changed["application_window"].update(update)
        with pytest.raises(ValueError):
            reviewed_record(lead, changed)
    for update in ({"source_url": "https://bihar.gov.in/"}, {"opens_on": "2026-12-29"}, {"mode": "rolling"}):
        changed = deepcopy(school)
        changed["application_window"].update(update)
        with pytest.raises(ValueError):
            validate_sources(changed)


def test_partial_document_update_preserves_facts_and_verification_date():
    reviews, leads = load_reviews("remaining")
    rows, _ = plan(reviews, leads)
    before = next(row for row in rows if row["canonical_id"] == DOC_ID)
    snapshot = deepcopy(before)
    updated, status = document_update(before)
    assert status == "updated"
    assert before == snapshot
    assert updated["required_documents"] == DOCUMENTS
    assert any(ref["url"] == SOURCE and ref["evidence"]["field"] == "required_documents"
               for ref in updated["source_references"])
    assert updated["content_hash"] == stable_content_hash(updated) != before["content_hash"]
    assert all(updated[key] == value for key, value in before.items()
               if key not in {"required_documents", "source_references", "content_hash"})
    assert project(updated).required_documents == DOCUMENTS
    assert document_update(updated) == (None, "already_has_documents")
    for mutated in (None, dict(before, classification="NEEDS_REVIEW"),
                    dict(before, canonical_id="wrong"), dict(before, analysis=None),
                    dict(before, official_information_url=SOURCE),
                    dict(before, required_documents=["Already independently verified"])):
        assert document_update(mutated)[0] is None
