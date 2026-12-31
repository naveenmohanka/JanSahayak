from app.services import smart_search as search
from app.schemas.normalized_catalogue import NormalizedSchemeResponse


def record(key, name, category, description=""):
    return NormalizedSchemeResponse(
        canonical_id=key, canonical_name=name, government_level="state",
        classification="VERIFIED_SCHEME", category=category, applicable_states=["Bihar"],
        geographic_scope_known=True, official_information_url="https://example.gov.in/scheme",
        description=description)


def test_typo_fallback_constrains_bihar_student_search(monkeypatch):
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    rows = [record("s", "Bihar Student Credit Card", "education"),
            record("f", "Bihar Crop Assistance", "agriculture")]
    result, _ = search.rank_records("bihar studnt credt crd scholrship", rows)
    assert [v.canonical_id for v in result] == ["s"]


def test_generic_words_do_not_turn_unrelated_need_into_scheme(monkeypatch):
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    rows = [record("s", "Student Grant", "education", "Free scholarship")]
    assert search.rank_records("free gaming console", rows)[0] == []
    assert search.rank_records("student grant", rows)[0][0].canonical_id == "s"
