import json
from datetime import date
from collections import Counter

import pytest

from app.services.autonomous_scheme_projection import project
from app.services.bihar_discovery import verified_slugs
from app.services.normalized_catalogue import _with_lifecycle
from app.schemas.normalized_catalogue import NormalizedSchemeResponse
from scripts.bihar_remaining import validate_sources
from scripts.publish_bihar_reviews import DATA, load_reviews, plan, reviewed_record

TODAY = date(2026, 12, 27)


def test_every_bihar_identity_has_exactly_one_disposition():
    directory = json.loads((DATA / 'hf_bihar_directory.json').read_text(encoding='utf-8'))
    matches = json.loads((DATA / 'bihar_identity_matches.json').read_text())
    holds = json.loads((DATA / 'bihar_review_holds.json').read_text(encoding='utf-8'))
    held = [s for group in holds for s in group['slugs']]
    assert len(held) == 43
    assert all(h['source'].startswith('https://') and h['note'] for h in holds)
    initial, _ = load_reviews()
    additional, _ = load_reviews("remaining")
    followup, _ = load_reviews("followup")
    ids = list(matches) + held + [r['slug'] for r in initial + additional + followup]
    assert Counter(ids) == Counter(i['slug'] for i in directory['items'])
    assert len(ids) == len(set(ids)) == 112


def test_new_batch_public_views_and_idempotency():
    reviews, leads = load_reviews('remaining')
    for lead in leads:
        lead["hf_import"]["claims"] = {"benefits": "Untrusted claim"}
        lead["application_deadline"] = "2030-01-01"
    rows, skipped = plan(reviews, leads)
    assert not skipped and len(rows) == 45
    assert not plan(reviews, rows)[0]
    assert verified_slugs(rows, {}, TODAY) == {r['slug'] for r in reviews}
    for row in rows:
        public = _with_lifecycle(NormalizedSchemeResponse.model_validate(row), TODAY)
        legacy = project(row)
        assert legacy and public.official_information_url == legacy.official_source
        assert public.application_lifecycle.status == "UNVERIFIED" and not public.application_deadline
        assert legacy.eligibility_criteria and all(r.evaluation_mode == 'manual' for r in legacy.eligibility_criteria)
        assert 'Untrusted claim' not in public.model_dump_json() + legacy.model_dump_json()
        assert public.applicable_states == ["Bihar"]
        assert legacy.online_application_steps or legacy.offline_application_steps
        assert public.benefits and public.application_steps and public.eligibility_evidence
        assert any(s["url"] == row["hf_import"]["original_url"] for s in public.source_references)
        assert row['source_references'][0]['evidence']['reviewed_on'] == TODAY.isoformat()
        if row["government_level"] == "central":
            assert row["alternate_names"] and row["canonical_name"].startswith("Pradhan Mantri")


def test_cannot_change_approved_fields_or_swap_sources_within_same_gazette():
    reviews, leads = load_reviews('remaining')
    r = next(x for x in reviews if x['slug'] == 'bsakppd')
    lead = next(x for x in leads if x['canonical_id'] == r['id'])
    for delta in ({"benefits": ["Unverified amount"]}, {"locator": "another clause"},
                  {"channel": "online"}, {"source": reviews[0]["source"]},
                  {"additional_sources": ["https://bihar.gov.in/another"]}):
        with pytest.raises(ValueError):
            reviewed_record(lead, {**r, **delta})
    for bad in ("https://user@state.bihar.gov.in/", "https://bihar.gov.in.fake.test/",
                "https://state.bihar.gov.in/%28S%28session%29%29/", "http://state.bihar.gov.in/"):
        with pytest.raises(ValueError):
            validate_sources({**r, "source": bad})


def test_national_rename_skips_both_previous_and_new_name_in_matching_scope():
    reviews, leads = load_reviews('remaining')
    r = next(r for r in reviews if r['slug'] == 'nfbsb')
    for name in (r["name"], r["display_name"]):
        other = dict(canonical_id='another', canonical_name=name, applicable_states=['bihar'],
                     classification='VERIFIED_SCHEME')
        assert plan([r], leads+[other]) == ([], {"nfbsb": "duplicate"})
        other['applicable_states'] = ['Maharashtra']
        assert len(plan([r], leads+[other])[0]) == 1
