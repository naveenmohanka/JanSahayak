import pytest
from datetime import date
from scripts.hf_national_catalogue import national_leads, stage_missing, report_coverage
from scripts.import_hf_bihar import build_records, approved_candidate_source, dataset_scope
from scripts.candidate_research import candidate_urls
from scripts.autonomous_agent import analyze


def row(slug, state, name="Example Scheme"):
    return {"slug": slug, "state": state, "name": name,
            "official_url": f"https://www.myscheme.gov.in/schemes/{slug}",
            "apply_url": "https://example.gov.in/schemes/help",
            "description": "Unverified description", "benefits": "Unverified amount",
            "eligibility_text": "Unverified eligibility", "application_process": "Unverified steps"}


def test_national_stage_preserves_ids_and_state_hints_without_asserting_facts():
    rows = [row("a", "Gujarat"), row("b", "Bihar"), row("c", "Central"),
            row("d", "Dadra & Nagar Haveli and Daman & Diu")]
    leads = national_leads(rows)
    old, _ = build_records(rows, sources={})
    assert {r["canonical_id"] for r in leads} == {r["canonical_id"] for r in old}
    assert len(leads) == 4  # distinct identities can have the same title
    assert {r["hf_import"]["state_hint"] for r in leads} == {
        "Gujarat", "Bihar", "Central", "Dadra And Nagar Haveli And Daman And Diu"}
    for r in leads:
        assert r["classification"] == "NEEDS_REVIEW"
        assert not r["geographic_scope_known"] and not r["applicable_states"]
        assert not r["benefits"] and not r["application_steps"]
        assert not r["last_verified_at"] and not r.get("application_window")
        assert not candidate_urls(r)
        calls = []
        assert analyze(r, date.today(), fetch=lambda url: calls.append(url))[0] is None
        assert not calls


def test_stage_only_missing_does_not_overwrite_review_or_attempts():
    leads = national_leads([row("a", "Gujarat"), row("b", "Central"), row("c", "Bihar")])
    existing = [dict(leads[0], classification="VERIFIED_SCHEME"), dict(leads[1], analysis={"last_attempt": "prior"})]
    assert stage_missing(leads, existing) == [leads[2]]
    assert not stage_missing(leads, existing + [leads[2]])
    coverage = report_coverage(leads, existing)
    assert coverage["classifications"] == {"verified": 1, "needs_permitted_source": 1, "missing": 1}


def test_national_rejects_unknown_states_and_duplicate_identity():
    assert dataset_scope("Dadra & Nagar Haveli and Daman & Diu") == "Dadra And Nagar Haveli And Daman And Diu"
    for rows in ([row("a", "Imaginary")], [row("a", "Gujarat"), row("a", "Bihar")],
                 [row("../bad", "Central")]):
        with pytest.raises(ValueError):
            national_leads(rows)
    assert not approved_candidate_source({"state_hint": "../bad"}, "https://example.gov.in/schemes/help")
    assert not approved_candidate_source({"state_hint": "Central"}, "https://www.myscheme.gov.in/schemes/a")


def test_mp_exact_approved_query_only_and_native_identity_requires_independent_review():
    from scripts.autonomous_validation import validate
    from scripts.mp_scheme_evidence import official_title, approved_detail_id
    from scripts.autonomous_catalogue import is_duplicate
    url = "https://cmhelpline.mp.gov.in/KnowYourEntitleDetail.aspx?status=ByVibhag&pointvalue=2&Schemeid=812"
    candidate = national_leads([row("a", "Madhya Pradesh", "Aawaas Sahayata")])[0]
    candidate["hf_import"]["application_url_hint"] = url
    assert candidate_urls(candidate) == [url]
    for bad in (url + "&admin=true", url.replace("812", "999999"), url.replace("812", "812#evil")):
        assert not approved_candidate_source(candidate["hf_import"], bad)
    assert approved_detail_id(url) == "812"
    title = "आवास सहायता"
    jurisdiction = "अधिकार क्षेत्र राज्य प्रवर्तित योजना"
    facts = {"description": ["छात्रों की शिक्षा के लिए आवास सहायता"], "benefits": ["छात्रावास नहीं मिलने पर आवास सहायता"],
             "eligibility": ["अनुसूचित जनजाति के विद्यार्थी"], "application_steps": ["पोर्टल पर पंजीयन और आवेदन करें"]}
    doc = {"url": url, "heading": "Scheme Detail", "links": [],
           "text": "मध्य प्रदेश सरकार योजना का नाम " + title + " हितग्राही मूलक है या नही हाँ " +
                   jurisdiction + " " + " ".join(v[0] for v in facts.values())}
    raw = {"kind": "scheme", "identity": title, "facts": facts,
           "geography": {"level": "state", "states": ["Madhya Pradesh"], "evidence": jurisdiction}}
    assert official_title(candidate, doc) == title
    assert validate(candidate, doc, raw, date.today())[1] == "validated"
    assert validate(candidate, doc, dict(raw, identity="मध्य प्रदेश सरकार"), date.today())[0] is None
    assert validate(candidate, dict(doc, url=url + "&different=1"), raw, date.today())[0] is None
    bad = dict(raw, geography={"level": "state", "states": ["Gujarat"], "evidence": jurisdiction})
    assert validate(candidate, doc, bad, date.today())[0] is None
    stages = []
    def model(stage, name, document, claims=None):
        stages.append((stage, name))
        return raw if stage == "extract" else {"approved": False}
    assert analyze(candidate, date.today(), fetch=lambda _: doc, model=model)[1] == "independent_review_rejected"
    assert [kind for kind, _ in stages] == ["extract", "verify"]
    # Same dedicated scheme detail cannot publish twice under different English titles.
    verified = dict(candidate, canonical_id="DISC-OTHER", canonical_name="Other name",
                    official_information_url=url, applicable_states=["madhya pradesh"])
    assert is_duplicate(dict(candidate, official_information_url=url), [verified]) == "DISC-OTHER"
