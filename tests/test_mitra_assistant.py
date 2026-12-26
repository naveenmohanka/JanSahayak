from unittest.mock import Mock
from types import SimpleNamespace

from fastapi.testclient import TestClient
from main import app
from app.schemas.mitra_assistant import DiscoveryDraft, DraftExtraction
from app.services import mitra_assistant_service as service


def test_merge_preserves_only_structured_draft_and_explicit_corrections():
    draft = DiscoveryDraft(state="Bihar", district="Patna", issue="education", income=200000)
    patch = DraftExtraction(patch=DiscoveryDraft(district="Gaya"), clear=["income"])
    result = service.merge_draft(draft, patch)
    assert result.state == "Bihar"
    assert result.district == "Gaya"
    assert result.issue == "education"
    assert result.income is None


def test_next_step_uses_real_required_fields_and_localized_fixed_reply():
    assert service.next_step(DiscoveryDraft(), "en").next_field == "issue"
    assert service.next_step(DiscoveryDraft(issue="education"), "hi").next_field == "state"
    assert service.next_step(DiscoveryDraft(issue="education", state="Bihar"), "en").next_field == "district"
    ready = service.next_step(DiscoveryDraft(issue="education", state="Bihar", district="Patna"), "en")
    assert ready.next_field == "review"
    assert ready.draft.income is None
    assert "review" in ready.reply.lower()


def test_intake_returns_proposed_inputs_not_model_recommendations(monkeypatch):
    monkeypatch.setenv("GEMINI_API_KEY", "test-key")
    monkeypatch.setattr(service.genai, "Client", Mock())
    monkeypatch.setattr(service, "load_schemes", lambda: [SimpleNamespace(issue_categories=["agriculture"])])
    generate = Mock(return_value=SimpleNamespace(text='{"patch":{"state":"Bihar","issue":"agriculture"},"clear":[]}'))
    monkeypatch.setattr(service, "generate_with_retry", generate)

    response = TestClient(app).post("/mitra/interpret", json={
        "message": "Bihar mein kheti ke liye madad chahiye", "language": "hi"
    })
    assert response.status_code == 200
    body = response.json()
    assert body["draft"]["state"] == "Bihar"
    assert body["next_field"] == "district"
    assert "recommendations" not in body
    config = generate.call_args.kwargs["config"]
    assert config.response_mime_type == "application/json"
    assert config.response_schema is None
    assert "patch" in config.system_instruction


def test_unexpected_model_fields_rejected(monkeypatch):
    monkeypatch.setenv("GEMINI_API_KEY", "test-key")
    monkeypatch.setattr(service.genai, "Client", Mock())
    monkeypatch.setattr(service, "load_schemes", lambda: [])
    monkeypatch.setattr(service, "generate_with_retry", Mock(
        return_value=SimpleNamespace(text='{"patch":{"state":"Bihar"},"recommendations":["Fake"]}')
    ))
    response = TestClient(app).post("/mitra/interpret", json={"message": "Find schemes"})
    assert response.status_code == 502


def test_intake_rejects_excessive_or_invalid_request():
    client = TestClient(app)
    assert client.post("/mitra/interpret", json={"message": "x" * 2001}).status_code == 422
    assert client.post("/mitra/interpret", json={"message": "hello", "draft": {"income": -1}}).status_code == 422
