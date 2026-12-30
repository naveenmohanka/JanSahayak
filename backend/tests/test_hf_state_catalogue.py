from datetime import date
import pytest

from app.schemas.normalized_catalogue import NormalizedSchemeResponse
from app.services.autonomous_scheme_projection import project
from app.services.normalized_catalogue import _with_lifecycle
from scripts.autonomous_agent import analyze
from scripts.candidate_research import candidate_urls
from scripts.hf_state_catalogue import (state_rows, leads_for, stage_plan, load_pack,
    reviewed_record, review_plan, coverage)
from scripts.normalize_catalogue import retain_autonomous_result, stable_content_hash
from scripts.import_hf_bihar import DATASET


def row(slug="first", name="First Scheme", state="Gujarat"):
    return {"slug": slug, "name": name, "state": state,
            "official_url": "https://www.myscheme.gov.in/schemes/" + slug,
            "apply_url": "https://wcd.gujarat.gov.in/initiativedetails?id=292",
            "benefits": "Unverified promise", "documents_required": "Unverified document"}


def reviewed_leads():
    reviews = load_pack("Gujarat")
    leads = leads_for([row(r["slug"], r["name"]) for r in reviews], "Gujarat")
    return reviews, leads


def test_scope_is_private_and_policy_blocks_network():
    leads = leads_for([row(), row("second", state="Bihar"), row("third", state="Central")], "Gujarat")
    assert len(leads) == 1
    lead = leads[0]
    assert lead["hf_import"]["state_hint"] == "Gujarat"
    assert lead["classification"] == "NEEDS_REVIEW"
    assert not lead["applicable_states"] and not lead["geographic_scope_known"]
    assert not lead["benefits"] and not lead["required_documents"]
    assert not candidate_urls(lead)
    calls = []
    assert analyze(lead, date.today(), fetch=lambda url: calls.append(url))[0] is None
    assert not calls


def test_source_approval_can_be_added_without_restaging(monkeypatch):
    from scripts import import_hf_bihar
    lead = leads_for([dict(row(), apply_url="https://example.gujarat.gov.in/schemes/test")], "Gujarat")[0]
    policy = {"example.gujarat.gov.in": {"status": "approved",
        "evidence_url": "https://example.gujarat.gov.in/policy",
        "reviewed_on": "2020-01-01", "path_prefixes": ["/schemes/"]}}
    monkeypatch.setattr(import_hf_bihar, "load_policy", lambda *args: policy)
    assert candidate_urls(lead) == ["https://example.gujarat.gov.in/schemes/test"]
    assert not import_hf_bihar.approved_candidate_source({"state_hint": "unknown"}, candidate_urls(lead)[0])


def test_stage_deduplicates_and_preserves_existing_record():
    leads = leads_for([row(), row("second")], "Gujarat")
    kept, skips = stage_plan(leads, [], "Gujarat")
    assert len(kept) == 1 and len(skips) == 1
    existing = dict(kept[0], analysis={"result": "previous attempt"})
    kept, skips = stage_plan(leads, [existing], "Gujarat")
    assert not kept and "already_staged" in skips.values()
    other = dict(existing, canonical_id="OTHER", classification="VERIFIED_SCHEME",
                 geographic_scope_known=True, applicable_states=["Bihar"])
    assert len(stage_plan(leads, [other], "Gujarat")[0]) == 1
    other["applicable_states"] = ["Gujarat"]
    assert not stage_plan(leads, [other], "Gujarat")[0]


def test_pack_projects_only_source_reviewed_facts():
    reviews, leads = reviewed_leads()
    writes, skips = review_plan(reviews, leads, "Gujarat")
    assert len(writes) == len(reviews) and not skips
    assert all(row["last_verified_at"] == "2026-12-28" for row in writes)
    for row in writes:
        api = _with_lifecycle(NormalizedSchemeResponse.model_validate(row), date(2026, 12, 28))
        legacy = project(row)
        assert api.applicable_states == ["Gujarat"]
        assert api.application_lifecycle.status == "UNVERIFIED"
        assert row["official_information_url"] == str(legacy.official_source)
        assert all(rule.evaluation_mode == "manual" for rule in legacy.eligibility_criteria)
        assert "Unverified promise" not in api.model_dump_json() + legacy.model_dump_json()
        assert "Unverified document" not in api.model_dump_json() + legacy.model_dump_json()
        assert api.last_verified_at
        assert row["content_hash"] == stable_content_hash(row)
        stale = dict(next(r for r in leads if r["canonical_id"] == row["canonical_id"]))
        retain_autonomous_result(stale, row)
        assert stale == row
    assert not review_plan(reviews, writes, "Gujarat")[0]


def test_cross_state_or_insecure_evidence_fails():
    reviews, leads = reviewed_leads()
    lead = next(l for l in leads if l["canonical_id"] == reviews[0]["id"])
    with pytest.raises(ValueError):
        reviewed_record(lead, reviews[0], "Bihar")
    for source in ("http://example.gov.in", DATASET, "https://myscheme.gov.in/schemes/first"):
        with pytest.raises(ValueError):
            reviewed_record(lead, dict(reviews[0], source=source), "Gujarat")
    with pytest.raises(ValueError):
        state_rows([row(), row()], "Gujarat")


def test_verified_alias_prevents_autonomous_duplicate():
    from scripts.autonomous_catalogue import is_duplicate
    reviews, leads = reviewed_leads()
    writes, _ = review_plan(reviews, leads, "Gujarat")
    lead = {"canonical_id": "DISC-OTHER", "canonical_name": "Doodh Sanjeevani Yojana",
            "applicable_states": ["Gujarat"]}
    assert is_duplicate(lead, writes)
    lead["applicable_states"] = ["Bihar"]
    assert not is_duplicate(lead, writes)


def test_second_review_batch_preserves_first_batch():
    reviews, leads = reviewed_leads()
    first, pending = review_plan(reviews[:8], leads, "Gujarat")
    assert len(first) == 8 and not pending
    prior = {row["canonical_id"]: row for row in first}
    existing = [prior.get(row["canonical_id"], row) for row in leads]
    second, skipped = review_plan(reviews[:23], existing, "Gujarat")
    assert len(second) == 15
    assert set(skipped) == {r["slug"] for r in reviews[:8]}
    assert set(skipped.values()) == {"missing_or_already_classified"}
    assert not prior.keys() & {row["canonical_id"] for row in second}
    assert all(row["application_window"] is None for row in second)

def test_handbook_followup_preserves_verified_records_and_uses_current_sources():
    reviews, leads = reviewed_leads()
    initial, skipped = review_plan(reviews[:23], leads, "Gujarat")
    assert len(initial) == 23 and not skipped
    prior = {row["canonical_id"]: row for row in initial}
    existing = [prior.get(row["canonical_id"], row) for row in leads]
    writes, skips = review_plan(reviews[:25], existing, "Gujarat")
    assert {r["hf_import"]["slug"] for r in writes} == {"svby", "pmpy"}
    assert len(skips) == 23 and all(v == "missing_or_already_classified" for v in skips.values())
    for r in writes:
        assert r["classification"] == "VERIFIED_SCHEME"
        assert r["official_information_url"].startswith("https://")
        assert not r["application_deadline"] and not r["application_window"]
        assert not r["required_documents"]  # no unsupported checklist
    vajpayee = next(r for r in writes if r["hf_import"]["slug"] == "svby")
    assert "₹25 lakh" in " ".join(vajpayee["benefits"])
    assert "₹8 lakh" not in " ".join(vajpayee["benefits"])


def test_policy_batch_preserves_prior_records_and_keeps_component_identity():
    reviews, leads = reviewed_leads()
    previous, skips = review_plan(reviews[:25], leads, "Gujarat")
    assert len(previous) == 25 and not skips
    previous_by_id = {r["canonical_id"]: r for r in previous}
    existing = [previous_by_id.get(r["canonical_id"], r) for r in leads]
    writes, skips = review_plan(reviews[:52], existing, "Gujarat")
    assert len(writes) == 27 and len(skips) == 25
    assert set(skips.values()) == {"missing_or_already_classified"}
    assert not previous_by_id.keys() & {r["canonical_id"] for r in writes}
    by_slug = {r["hf_import"]["slug"]: r for r in writes}
    assert "gtpasjliu" not in by_slug  # repeat SHG benefit, not another scheme
    assert all(r["classification"] == "VERIFIED_SCHEME" and
               r["official_information_url"].startswith("https://") and
               r["application_deadline"] is None and r["application_window"] is None
               for r in writes)
    assert all(r["required_documents"] for r in writes if r["hf_import"]["slug"].startswith("ag"))
    assert all(not r["required_documents"] for r in writes if r["hf_import"]["slug"].startswith("gt"))
    assert by_slug["gtccs"]["benefits"] != by_slug["gtccsliu"]["benefits"]
    assert "₹150 crore" in by_slug["gtccsliu"]["benefits"][0]
    assert "₹2,500 crore" in by_slug["agsmepf"]["eligibility_evidence"][0]


def test_education_batch_and_window_evidence_remain_separate():
    reviews, leads = reviewed_leads()
    before, skipped = review_plan(reviews[:52], leads, "Gujarat")
    assert len(before) == 52 and not skipped
    prior = {r["canonical_id"]: r for r in before}
    existing = [prior.get(r["canonical_id"], r) for r in leads]
    writes, skipped = review_plan(reviews, existing, "Gujarat")
    assert len(writes) == 7 and len(skipped) == 52
    assert all(r["application_window"] is None for r in writes)
    assert all("esamajkalyan.gujarat.gov.in/" in r["official_information_url"] for r in writes)
    foreign = next(r for r in writes if r["hf_import"]["slug"] == "fsls")
    assert "Foreign Study Loan" in foreign["alternate_names"]
    assert "Foreign Education Scheme" in foreign["alternate_names"]


def test_coverage_discloses_all_source_gate_and_window_results(monkeypatch):
    from scripts import hf_state_catalogue
    leads = leads_for([row("a", "A Scheme"), row("b", "B Scheme"),
                       row("c", "C Scheme"), row("d", "D Scheme"),
                       row("e", "E Scheme")], "Gujarat")
    verified = dict(leads[0], classification="VERIFIED_SCHEME",
                    applicable_states=["Gujarat"], geographic_scope_known=True,
                    alternate_names=["B Scheme"], analysis={"engine": "state-reviewed-v1"})
    monkeypatch.setattr(hf_state_catalogue, "candidate_urls",
                        lambda row: ["https://example.gov.in/scheme"] if row["hf_import"]["slug"] == "d" else [])
    report = coverage(leads, [verified, *leads[1:4]], "Gujarat")
    assert report["total"] == sum(report["counts"].values()) == 5
    assert report["counts"] == {"verified": 1, "possible_duplicate_of_verified": 1,
                                "no_permitted_source": 1, "source_gate_passed": 1, "not_staged": 1}
    assert report["window_evidence"] == {"evidence_missing": 1}
    assert report["verified_engines"] == {"state-reviewed-v1": 1}
    assert report["pending"]["b"]["matches"] == [verified["canonical_id"]]
