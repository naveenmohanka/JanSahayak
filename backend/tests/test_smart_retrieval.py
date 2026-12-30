from types import SimpleNamespace
from unittest.mock import Mock
from fastapi.testclient import TestClient
from app.schemas.normalized_catalogue import NormalizedSchemeResponse
from app.schemas.application_lifecycle import ApplicationLifecycle
from app.services import smart_search
from app.services.mitra_evidence import retrieve_evidence
from main import app

def record(key, name, category, status="UNVERIFIED", classification="VERIFIED_SCHEME"):
    return NormalizedSchemeResponse(
        canonical_id=key, canonical_name=name, government_level="central",
        classification=classification, category=category, applicable_states=["all"],
        geographic_scope_known=True, official_information_url="https://example.gov.in/scheme",
        application_lifecycle=ApplicationLifecycle(status=status),
    )

def test_hinglish_and_hindi_bridge():
    assert "housing" in smart_search.bridge("mujhe ghar chahiye")
    assert "scholarship" in smart_search.bridge("मुझे छात्रवृत्ति चाहिए")

def test_smart_search_ranks_only_verified_current_and_preserves_filters(monkeypatch):
    rows = [record("1", "Housing scheme", "housing"), record("2", "Farm assistance", "agriculture"),
            record("3", "Archived housing scheme", "housing", "ARCHIVED"),
            record("4", "Housing candidate", "housing", classification="DISCOVERY_CANDIDATE")]
    load = Mock(return_value={"total": len(rows), "items": rows})
    monkeypatch.setattr(smart_search, "search_normalized_schemes", load)
    monkeypatch.setattr(smart_search, "expand_intent", lambda q: ({"housing"}, True))
    result = smart_search.smart_search("ghar chahiye", 1, 0, state="Bihar")
    assert result["search_mode"] == "ai_intent"
    assert result["total"] == 1
    assert result["items"][0].canonical_id == "1"
    assert load.call_args.kwargs["state"] == "Bihar"
    assert load.call_args.kwargs["classification"] == "VERIFIED_SCHEME"

def test_open_search_excludes_unknown(monkeypatch):
    rows = [record("1", "Housing", "housing"), record("2", "Housing grant", "housing", "ONGOING")]
    monkeypatch.setattr(smart_search, "search_normalized_schemes", lambda **kw: {"total": 2, "items": rows})
    monkeypatch.setattr(smart_search, "expand_intent", lambda q: (set(), False))
    result = smart_search.smart_search("घर", 30, 0, visibility="open")
    assert [r.canonical_id for r in result["items"]] == ["2"]
    assert result["search_mode"] == "local_relevance"

def test_ai_expansion_sanitization_and_failure(monkeypatch):
    monkeypatch.setenv("GEMINI_API_KEY", "test")
    monkeypatch.setenv("MITRA_MODEL", "test")
    client = Mock()
    client.models.generate_content.return_value = SimpleNamespace(text='{"terms":["scholarship","education"]}')
    monkeypatch.setattr(smart_search.genai, "Client", lambda **kw: client)
    assert smart_search.expand_intent("unique fees exam query")[0] == {"scholarship", "education"}
    assert smart_search.expand_intent("unique fees exam query")[1]
    assert client.models.generate_content.call_count == 1
    assert smart_search.expand_intent("user@example.com") == (set(), False)
    client.models.generate_content.side_effect = RuntimeError("unavailable")
    assert smart_search.expand_intent("unique pension test query") == (set(), False)

def test_rag_retrieves_documents_and_real_source():
    scheme = {"name": "Test", "description": "Housing support", "required_documents": ["Example certificate"],
              "official_source": "https://example.gov.in/scheme", "last_verified": "2026-12-01",
              "application_lifecycle": {"status": "UNVERIFIED"}, "eligibility_status": "UNKNOWN"}
    evidence, sources = retrieve_evidence(scheme, "Which documents do I need?")
    assert evidence[0]["section"] == "documents"
    assert sources[0]["url"] == scheme["official_source"]
    assert retrieve_evidence({"official_source": "javascript:alert(1)"}, "help")[1] == []

def test_smart_api_works_without_ai(monkeypatch):
    monkeypatch.delenv("CATALOGUE_DATABASE_URL", raising=False)
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    result = TestClient(app).get("/v2/schemes?mode=smart&visibility=current&q=ghar&limit=10")
    assert result.status_code == 200
    assert result.json()["search_mode"] == "local_relevance"
    assert result.json()["total"] > 0
    assert all(row["classification"] == "VERIFIED_SCHEME" for row in result.json()["items"])

def test_specific_topic_blocks_unrelated_generic_financial_matches(monkeypatch):
    rows = [record("college", "College Scholarship", "education"),
            record("bank", "Financial Assistance Bank Loan", "financial_inclusion"),
            record("farm", "Farmer Financial Assistance", "agriculture")]
    monkeypatch.setattr(smart_search, "search_normalized_schemes", lambda **kw: {"total": 3, "items": rows})
    monkeypatch.setattr(smart_search, "expand_intent", lambda q: ({"education", "loan", "financial", "assistance"}, True))
    result = smart_search.smart_search("financial support for my college fees", 30, 0)
    assert [r.canonical_id for r in result["items"]] == ["college"]
