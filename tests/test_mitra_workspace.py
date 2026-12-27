from types import SimpleNamespace as Obj
from fastapi.testclient import TestClient
from app.schemas.mitra_workspace import WorkspaceRequest
from app.services import mitra_workspace as workspace
from main import app


def test_workspace_keeps_members_separate(monkeypatch):
    scheme = Obj(canonical_id="s", canonical_name="Scheme", official_information_url="https://example.gov.in",
                 official_application_url="https://example.gov.in/apply", benefits=["Support"],
                 required_documents=["Certificate"], application_steps=[{"description": "Visit office"}],
                 application_lifecycle=Obj(status="OPEN"), last_verified_at=None)
    calls = []
    def recommend(profile, state, district):
        calls.append(profile)
        return {"items": [{"scheme": scheme, "outcome": "UNKNOWN", "missing_information": ["age"]}]}
    monkeypatch.setattr(workspace, "recommend_schemes", recommend)
    monkeypatch.setattr(workspace, "rank_records", lambda q, rows: (rows, "local"))
    request = WorkspaceRequest(state="Bihar", members=[
        {"label": "Father", "need": "farming", "profile": {"age": 60}},
        {"label": "Student", "need": "education"}])
    plan = workspace.build_workspace(request)
    assert calls == [{"age": 60}, {}]
    assert [m.label for m in plan.members] == ["Father", "Student"]
    assert plan.members[0].cards[0].application is None
    assert plan.members[0].cards[0].documents == ["Certificate"]


def test_workspace_validation():
    client = TestClient(app)
    assert client.post("/mitra/workspace", json={"state": "Bihar", "members": []}).status_code == 422
    assert workspace.safe_url("javascript:alert(1)") is None
    assert workspace.safe_url("https://user@evil.example") is None
