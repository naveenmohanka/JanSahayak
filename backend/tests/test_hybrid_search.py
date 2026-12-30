from types import SimpleNamespace
from unittest.mock import Mock
import math

from fastapi.testclient import TestClient
import pytest

from app.services import smart_search as search, search_vectors as vectors
from main import app


def row(key, name, category, description="", status="ONGOING"):
    return SimpleNamespace(canonical_id=key, canonical_name=name, category=category,
        description=description, alternate_names=[], classification="VERIFIED_SCHEME",
        official_information_url="https://example.gov.in", benefits=[], required_documents=[],
        ministry="", eligibility_evidence=[], application_lifecycle=SimpleNamespace(status=status))


@pytest.fixture(autouse=True)
def offline(monkeypatch):
    monkeypatch.delenv("CATALOGUE_DATABASE_URL", raising=False)
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    for mapping in (vectors._docs, vectors._queries, vectors._orders, vectors._cooldown):
        mapping.clear()
    for calls in vectors._calls.values():
        calls.clear()


@pytest.mark.parametrize("question,expected", [
    ("ghar banana hai", "home"), ("छत पर सोलर पैनल", "solar"),
    ("मुझे घर चाहिए", "home"), ("I sell vegetables on a cart", "vendor"),
    ("fasal kharab ho gayi", "crop"), ("gas cylinder", "gas"),
    ("अस्पताल का खर्च", "health"), ("mummy ki age 65 hai", "pension"),
    ("college ki fees", "study"), ("apna business shuru karna hai", "credit"),
])
def test_local_language_regression(question, expected):
    rows = [row("home", "Awaas Gramin", "housing"), row("solar", "Surya Ghar", "energy", "solar"),
            row("vendor", "Street vendor credit", "credit"), row("study", "College scholarship", "education"),
            row("gas", "Gas support", "cooking", "LPG"), row("health", "Hospital care", "health"),
            row("crop", "Fasal Bima", "agriculture", "crop insurance"), row("pension", "Senior pension", "pension"),
            row("credit", "MUDRA", "credit", "micro enterprises")]
    result, mode = search.rank_records(question, rows)
    assert result[0].canonical_id == expected
    assert mode == "local_relevance"
    if expected == "home":
        assert "solar" not in [r.canonical_id for r in result]


def test_vector_only_recall_guard_and_archival(monkeypatch):
    rows = [row("1", "Local transport grant", "transport"),
            row("2", "Housing", "housing"), row("3", "Past transport", "travel", status="ARCHIVED")]
    def compare(q, candidates):
        assert {r.canonical_id for r in candidates} == {"1", "2"}
        return {"1": .84, "2": .28}
    monkeypatch.setattr(vectors, "similarities", compare)
    monkeypatch.setattr(vectors, "rerank", lambda q, items: [0])
    matches, mode = search.rank_records("bus fare", rows)
    assert mode == "hybrid_reranked"
    assert [r.canonical_id for r in matches] == ["1"]
    monkeypatch.setattr(vectors, "rerank", lambda q, items: None)
    assert search.rank_records("bus fare", rows)[0] == []


def test_exact_alias_pinned_and_rerank_before_paging(monkeypatch):
    rows = [row("a", "Home A", "housing"), row("b", "Home B", "housing"), row("c", "Home C", "housing")]
    rows[2].alternate_names = ["Home"]
    monkeypatch.setattr(search, "search_normalized_schemes", lambda **kw: {"total": 3, "items": rows})
    monkeypatch.setattr(vectors, "similarities", lambda *a: {r.canonical_id: .7 for r in rows})
    monkeypatch.setattr(vectors, "rerank", lambda *a: [1, 0])
    assert [search.smart_search("home", 1, i)["items"][0].canonical_id for i in range(3)] == ["c", "b", "a"]


@pytest.mark.parametrize("bad", [[0, 0], [1], [-1], ["0"], [False], {}, None])
def test_judge_cannot_inject_candidates(monkeypatch, bad):
    monkeypatch.setenv("GEMINI_API_KEY", "fake")
    monkeypatch.setenv("MITRA_MODEL", "fake")
    monkeypatch.setattr(vectors, "_judge", lambda *a: bad)
    assert vectors.rerank("term", [row("1", "ABC", "xyz")]) is None


def test_content_keyed_embeddings_and_query_privacy(monkeypatch):
    monkeypatch.setenv("GEMINI_API_KEY", "fake")
    batch = Mock(side_effect=lambda texts: [vectors._normalize([3, 4] + [0]*(vectors.DIM-2)) for t in texts])
    monkeypatch.setattr(vectors, "_batch", batch)
    rows = [row("key", "Title", "category")]
    for _ in range(2):
        assert vectors.similarities("bus fare", rows)["key"] == pytest.approx(1)
    assert batch.call_count == 1
    rows[0].description = "Updated"
    vectors.similarities("bus fare", rows)
    assert len(batch.call_args.args[0]) == 1
    for query in ("phone 9999999999", "test@example.com", "OTP 123456"):
        assert not vectors.similarities(query, rows)
    assert batch.call_count == 2
    assert all(isinstance(key, bytes) for key in vectors._queries)


@pytest.mark.parametrize("values", [[1], [0]*768, [math.nan]*768, [math.inf]*768])
def test_bad_vectors(values):
    with pytest.raises(ValueError):
        vectors._normalize(values)


def test_profile_kept_out_of_model_and_eligibility_unchanged(monkeypatch):
    client = TestClient(app)
    data = {"state": "Bihar", "profile": {"age": 23, "monthly_income": 7981}}
    path = "/v2/schemes/recommendations"
    baseline = {item["scheme"]["canonical_id"]: item["outcome"] for item in client.post(path, json=data).json()["items"]}
    seen = []
    def compare(query, records):
        seen.append(query)
        assert "7981" not in str([vectors.document(r) for r in records])
        return {}
    monkeypatch.setattr(vectors, "similarities", compare)
    result = client.post(path, json={**data, "q": "college fees", "occupation": "student"}).json()
    assert seen == ["college fees"]
    assert 0 < len(result["items"]) < len(baseline)
    assert all(item["outcome"] == baseline[item["scheme"]["canonical_id"]] for item in result["items"])
    assert client.post(path, json={"occupation": "arbitrary"}).status_code == 422
    assert client.post(path, json={"q": "z"*201}).status_code == 422



def test_provider_budget_and_order_cache(monkeypatch):
    monkeypatch.setenv("GEMINI_API_KEY", "fake")
    monkeypatch.setenv("MITRA_MODEL", "test")
    fake = Mock()
    fake.models.generate_content.return_value.text = '{"order":[1]}'
    constructor = Mock(return_value=fake)
    monkeypatch.setattr(vectors.genai, "Client", constructor)
    rows = [row("a", "Farm seeds", "agriculture"), row("b", "Fasal Bima", "agriculture")]
    for _ in range(2):
        assert vectors.rerank("crop damage", rows) == [1]
    assert constructor.call_args.kwargs["http_options"].timeout == 30000
    assert fake.models.generate_content.call_count == 1
    assert fake.models.generate_content.call_args.kwargs["config"].max_output_tokens == 6500
    assert fake.close.called


def test_provider_outage_preserves_lexical_hits(monkeypatch):
    monkeypatch.setenv("GEMINI_API_KEY", "fake")
    monkeypatch.delenv("MITRA_MODEL", raising=False)
    batch = Mock(side_effect=TimeoutError)
    monkeypatch.setattr(vectors, "_batch", batch)
    for _ in range(2):
        items, mode = search.rank_records("ghar", [row("a", "Rural housing", "housing")])
        assert mode == "local_relevance"
        assert items[0].canonical_id == "a"
    assert batch.call_count == 1
