from datetime import date

from scripts.autonomous_agent import analyze
from scripts.candidate_research import candidate_urls, new_evidence_urls, url_fingerprint
from scripts.mp_scheme_evidence import directory_detail_url, directory_links, approved_detail_id
from scripts.import_hf_bihar import approved_candidate_source
from scripts.structured_mp_evidence import structured_record, restore_geography
from scripts.evidence_repair import extract_with_repair
from tests.test_structured_mp_evidence import fixture


def candidate():
    item = directory_links()["aipmh"]
    return {"canonical_name": "Admission in Post Matric Hostel", "classification": "NEEDS_REVIEW",
            "hf_import": {"slug": "aipmh", "state_hint": "Madhya Pradesh",
                          "application_url_hint": item["hf_url"]},
            "official_information_url": item["hf_url"]}, item["url"]


def test_manifest_unique_approved_exact_records():
    entries = directory_links()
    assert len(entries) == 83
    assert len({item["url"] for item in entries.values()}) == len(entries)
    for slug, item in entries.items():
        meta = {"slug": slug, "state_hint": "Madhya Pradesh", "application_url_hint": item["hf_url"]}
        assert directory_detail_url(meta) == item["url"]
        assert approved_detail_id(item["url"])
    assert not approved_candidate_source({"state_hint": "Madhya Pradesh"},
        "https://cmhelpline.mp.gov.in/KnowYourEntitleDetail.aspx?status=ByText&pointvalue=1&Schemeid=999999")


def test_current_public_link_preferred_and_retry_only_for_unseen_source():
    row, url = candidate()
    assert candidate_urls(row)[0] == url
    row["analysis"] = {"engine": "autonomous-v1", "result": "scope_unknown",
                       "source_url_fingerprints": [url_fingerprint(row["official_information_url"])]}
    assert new_evidence_urls(row, candidate_urls(row)) == {url}
    row["analysis"]["source_url_fingerprints"].append(url_fingerprint(url))
    assert not new_evidence_urls(row, candidate_urls(row))
    row["analysis"].update(result="independent_review_rejected", source_url_fingerprints=[])
    assert not new_evidence_urls(row, candidate_urls(row))


def test_manifest_does_not_cross_scope_or_candidate():
    row, url = candidate()
    for key, value in (("slug", "wrong-slug"), ("state_hint", "Bihar"),
                       ("application_url_hint", "https://cmhelpline.mp.gov.in/KnowYourEntitleDetail.aspx?Schemeid=2")):
        assert directory_detail_url({**row["hf_import"], key: value}) is None
    assert url not in candidate_urls({**row, "hf_import": {**row["hf_import"], "slug": "wrong"}})


def test_alternate_link_still_requires_review():
    row, url = candidate()
    _, doc = fixture()
    doc["url"] = url
    assert structured_record(row, doc)
    calls = []
    def model(stage, name, source, claims=None):
        calls.append(stage)
        return {"approved": False}
    facts, reason, _ = analyze(row, date(2026, 12, 31), lambda _: doc, model, {})
    assert calls == ["verify"]
    assert facts is None and reason == "independent_review_rejected"


def test_explicit_jurisdiction_restores_omitted_scope_but_not_conflicts():
    row, url = candidate()
    _, doc = fixture()
    doc["url"] = url
    raw = structured_record(row, doc)
    raw["geography"] = {"level": "unknown", "states": [], "evidence": ""}
    diagnostics = {}
    returned, facts, reason = extract_with_repair(
        row, doc, date(2026, 12, 31), lambda *args: raw, diagnostics)
    assert reason == "validated"
    assert facts["applicable_states"] == ["madhya pradesh"]
    assert diagnostics["restored_fields"] == ["geography"]
    assert raw["geography"]["level"] == "unknown"
    for conflict in ({"level": "district", "districts": ["Bhopal"]},
                     {"level": "state", "states": ["Bihar"]},
                     {"level": "state", "evidence": "Some existing quote"}):
        assert not restore_geography(row, doc, {**raw, "geography": conflict})
    assert not restore_geography(row, {**doc, "text": doc["text"].replace(
        "अधिकार क्षेत्र राज्य प्रवर्तित योजना", "अधिकार क्षेत्र केंद्र प्रवर्तित योजना")}, raw)
