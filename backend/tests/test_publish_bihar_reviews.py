import json
from datetime import date

import pytest

from app.schemas.normalized_catalogue import NormalizedSchemeResponse
from app.services.autonomous_scheme_projection import project
from app.services.bihar_discovery import MATCHES, verified_slugs
from app.services.normalized_catalogue import _with_lifecycle
from scripts.normalize_catalogue import retain_autonomous_result, stable_content_hash
from scripts.publish_bihar_reviews import DATA, load_reviews, plan

TODAY = date(2026, 12, 27)


def test_review_pack_serves_catalogue_and_mitra_without_promoting_dataset_claims():
    reviews, leads = load_reviews()
    for lead in leads:
        lead["hf_import"]["claims"] = {"benefits": "False promise"}
        lead["application_deadline"] = "2030-01-01"
        lead["eligibility_criteria"] = [{"field": "bad_hint"}]
    rows, skipped = plan(reviews, leads)
    assert len(rows) == 10 and not skipped
    for row in rows:
        public = _with_lifecycle(NormalizedSchemeResponse.model_validate(row), TODAY)
        scheme = project(row)
        assert public.application_lifecycle.status == "UNVERIFIED"
        assert public.application_deadline is None
        assert public.verification_method is None
        assert public.applicable_states == ["Bihar"]
        assert public.official_information_url == scheme.official_source
        assert public.benefits and public.eligibility_evidence and public.application_steps
        assert "False promise" not in public.model_dump_json() + scheme.model_dump_json()
        assert "bad_hint" not in public.model_dump_json() + scheme.model_dump_json()
        assert all(rule.evaluation_mode == "manual" for rule in scheme.eligibility_criteria)
        assert row["source_references"][0]["url"] == str(scheme.official_source)
        assert any(r["url"] == row["hf_import"]["original_url"] for r in public.source_references)
        assert row["content_hash"] == stable_content_hash(row)
        if row["hf_import"]["slug"] == "cmfbs":
            assert not scheme.online_application_steps and not scheme.application_url
            assert scheme.offline_application_steps
        else:
            assert scheme.online_application_steps and not scheme.offline_application_steps
        if row["hf_import"]["slug"] == "cvyb":
            assert not public.required_documents and len(public.applicable_districts) == 5
        else:
            assert public.required_documents


@pytest.mark.parametrize("change", [
    {"source": "https://bocwboard.bihar.gov.in.fake.test/scheme-view-details?id=a"},
    {"application": "https://www.myscheme.gov.in/"},
    {"eligibility": []}, {"benefits": [" "]}, {"steps": []}, {"documents": []},
    {"reviewed_on": "2999-12-31"}, {"name": "Another scheme"},
])
def test_invalid_review_rejected(change):
    reviews, leads = load_reviews()
    with pytest.raises(ValueError):
        plan([{**reviews[0], **change}], leads)


def test_wrong_revision_missing_portal_or_swapped_source_fails_closed():
    reviews, leads = load_reviews()
    lead = next(r for r in leads if r["canonical_id"] == reviews[0]["id"])
    with pytest.raises(ValueError):
        plan([{**reviews[0], "source": reviews[1]["source"]}], leads)
    with pytest.raises(ValueError):
        plan(reviews, [{**lead, "source_references": []}])
    lead["hf_import"]["revision"] = "other"
    with pytest.raises(ValueError):
        plan(reviews, leads)


def test_repeat_and_duplicate_review_never_create_or_downgrade_records():
    reviews, leads = load_reviews()
    rows, _ = plan(reviews, leads)
    assert not plan(reviews, rows)[0]
    assert not plan(reviews, [])[0]
    duplicate = dict(rows[0], canonical_id="OTHER")
    writes, skipped = plan(reviews, leads + [duplicate])
    assert len(writes) == len(reviews) - 1
    assert skipped == {reviews[0]["slug"]: "duplicate"}
    replay = next(r for r in leads if r["canonical_id"] == rows[0]["canonical_id"])
    retain_autonomous_result(replay, rows[0])
    assert replay == rows[0]


def test_identity_matches_require_a_live_verified_bihar_target():
    matches = json.loads(MATCHES.read_text())
    directory = json.loads((DATA / "hf_bihar_directory.json").read_text())
    assert matches.keys() <= {i["slug"] for i in directory["items"]}
    assert len(set(matches.values())) == len(matches) == 8
    bundled = {r["scheme_id"]: r for r in json.loads((DATA / "schemes.json").read_text())}
    rows = [{"canonical_id": key, "classification": "VERIFIED_SCHEME",
             "geographic_scope_known": True, "applicable_states": bundled[key]["applicable_states"],
             "last_verified_at": bundled[key]["last_verified"],
             "official_information_url": bundled[key]["official_source"]} for key in matches.values()]
    assert verified_slugs(rows, matches, TODAY) == set(matches)
    assert not verified_slugs([], matches, TODAY)
    old = dict(mode="dated", closes_on="2026-01-02", verified_on="2026-01-01",
               source_url="https://bihar.gov.in/")
    for change in ({"classification": "NEEDS_REVIEW"}, {"applicable_states": ["Odisha"]},
                   {"application_window": old}, {"official_information_url": "https://example.com/"}):
        assert not verified_slugs([{**rows[0], **change}], matches, TODAY)
    reviews, leads = load_reviews()
    published, _ = plan(reviews, leads)
    assert len(verified_slugs(rows + published, matches, TODAY)) == 18
