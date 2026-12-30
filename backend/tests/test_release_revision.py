from fastapi.testclient import TestClient
from main import app

client = TestClient(app)

def test_health_includes_exact_public_revision(monkeypatch):
    monkeypatch.setenv("RENDER_GIT_COMMIT", "A" * 40)
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["revision"] == "a" * 40

def test_health_without_valid_revision_stays_healthy(monkeypatch):
    monkeypatch.delenv("RENDER_GIT_COMMIT", raising=False)
    response = client.get("/health").json()
    assert response["status"] == "healthy"
    assert response["revision"] is None
    monkeypatch.setenv("RENDER_GIT_COMMIT", "not-a-valid-sha")
    assert client.get("/health").json()["revision"] is None
