from fastapi.testclient import TestClient

from main import app


client = TestClient(app)


def test_normalized_catalogue_page_is_bounded_and_backward_compatible(monkeypatch):
    monkeypatch.delenv("CATALOGUE_DATABASE_URL", raising=False)
    response = client.get("/v2/schemes?classification=VERIFIED_SCHEME&limit=2&offset=1")
    assert response.status_code == 200
    data = response.json()
    from app.services.scheme_catalogue import load_bundled_schemes
    assert data["total"] == sum(s.status.value == "active" for s in load_bundled_schemes())
    assert data["limit"] == 2
    assert data["offset"] == 1
    assert len(data["items"]) == 2
    assert data["items"][0]["classification"] == "VERIFIED_SCHEME"


def test_normalized_keyword_and_state_filters(monkeypatch):
    monkeypatch.delenv("CATALOGUE_DATABASE_URL", raising=False)
    response = client.get("/v2/schemes?q=Kisan&state=Bihar&limit=50")
    assert response.status_code == 200
    ids = {item["canonical_id"] for item in response.json()["items"]}
    assert "PM-KISAN-001" in ids


def test_unverified_candidates_are_not_returned_from_curated_fallback(monkeypatch):
    monkeypatch.delenv("CATALOGUE_DATABASE_URL", raising=False)
    response = client.get("/v2/schemes?classification=DISCOVERY_CANDIDATE")
    assert response.status_code == 200
    assert response.json()["total"] == 0


def test_normalized_detail_returns_existing_curated_record(monkeypatch):
    monkeypatch.delenv("CATALOGUE_DATABASE_URL", raising=False)
    response = client.get("/v2/schemes/PM-KISAN-001")
    assert response.status_code == 200
    data = response.json()
    assert data["canonical_name"].startswith("Pradhan Mantri Kisan Samman Nidhi")
    assert data["classification"] == "VERIFIED_SCHEME"


def test_normalized_detail_returns_404_for_unknown_id(monkeypatch):
    monkeypatch.delenv("CATALOGUE_DATABASE_URL", raising=False)
    assert client.get("/v2/schemes/NOT-FOUND").status_code == 404


