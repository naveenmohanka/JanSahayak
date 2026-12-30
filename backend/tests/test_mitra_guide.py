from types import SimpleNamespace

import pytest
from fastapi.testclient import TestClient

from main import app
from app.services import mitra_guide, mitra_planner
from app.schemas.mitra_guide import Plan

client = TestClient(app)
BASE = {"draft": {"state": "Bihar", "district": "Patna", "issue": "education"},
        "ids": ["A", "B"], "action": "compare"}


@pytest.fixture
def rows(monkeypatch):
    one = dict(scheme_id="A", name="First", description="Description", benefits=["Grant"],
               eligibility_status="UNKNOWN", status="active", application_lifecycle={"status": "UNVERIFIED"},
               application_url="https://example.gov.in/apply", official_source="https://example.gov.in/a")
    two = dict(one, scheme_id="B", name="Second", benefits=["Books"], eligibility_status="MET",
               required_documents=["Letter"], application_lifecycle={"status": "ONGOING"},
               online_application_steps=[{"step_number": 1, "description": "Visit the office"}])
    records = [one, two]
    monkeypatch.setattr(mitra_guide, "recommend_schemes", lambda draft: {"recommendations": records})
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    return records


def ask(**kwargs):
    response = client.post("/mitra/guide", json={**BASE, **kwargs})
    assert response.status_code == 200, response.text
    return response.json()


def test_explicit_comparison_does_not_require_ai(rows):
    answer = ask()
    assert answer["mode"] == "button"
    assert [r["id"] for r in answer["items"]] == ["A", "B"]
    assert "Grant" in answer["reply"] and "Books" in answer["reply"]
    assert "Document list unconfirmed" in " ".join(answer["items"][0]["lines"])
    assert "Approval is not guaranteed" in answer["reply"]


def test_open_only_and_unknown_not_closed(rows):
    assert [r["id"] for r in ask(action="open")["items"]] == ["B"]
    assert not ask(action="open", ids=["A"])["items"]
    assert ask(action="steps", selected=["A"])["items"][0]["application"] is None
    assert ask(action="steps", selected=["B"])["items"][0]["application"].endswith("apply")
    rows[1]["eligibility_status"] = "NOT_MET"
    assert ask(action="steps", selected=["B"])["items"][0]["application"] is None


def test_fallback_and_context_with_hindi(rows):
    data = ask(action="auto", message="दूसरी के दस्तावेज़", language="hi")
    assert data["mode"] == "rules" and data["items"][0]["id"] == "B"
    assert "Letter" in data["reply"]
    data = ask(action="auto", message="how to apply", focus=["B"])
    assert "Visit the office" in data["reply"]
    assert ask(action="auto", message="documents for 99")["action"] == "clarify"


def test_model_can_select_tools_but_not_answer_or_invent_records(rows, monkeypatch):
    monkeypatch.setattr(mitra_planner, "model_plan", lambda *args: Plan(
        tools=["documents", "steps"], numbers=[2]))
    result = ask(action="auto", message="What do I take and where?")
    assert result["mode"] == "model"
    assert "Visit the office" in " ".join(result["items"][0]["lines"])
    assert "Letter" in result["reply"]
    monkeypatch.setattr(mitra_planner, "model_plan", lambda *args: Plan(tools=["steps"], numbers=[-1]))
    assert not ask(action="auto", message="help")["items"]


def test_stale_and_foreign_references_fail_closed(rows):
    for payload, status in [({"ids": ["A", "missing"]}, 409), ({"selected": ["missing"]}, 422),
                            ({"action": "submit"}, 422), ({"ids": ["A", "A"]}, 422),
                            ({"draft": {"issue": "education"}}, 422)]:
        assert client.post("/mitra/guide", json={**BASE, **payload}).status_code == status
    rows[0]["application_lifecycle"]["status"] = "ARCHIVED"
    assert client.post("/mitra/guide", json=BASE).status_code == 409


def test_untrusted_plan_falls_back_without_sharing_draft(rows, monkeypatch):
    monkeypatch.setenv("GEMINI_API_KEY", "fake")
    monkeypatch.setenv("MITRA_MODEL", "test")
    sent = []
    def generate(**kwargs):
        sent.append(kwargs["contents"])
        return SimpleNamespace(text='{"tools":["submit"],"numbers":[2],"url":"bad"}')
    monkeypatch.setattr(mitra_planner.genai, "Client", lambda **k: SimpleNamespace(
        models=SimpleNamespace(generate_content=generate), close=lambda: None))
    assert ask(action="auto", message="compare")["mode"] == "rules"
    assert len(sent) == 1 and "Patna" not in sent[0]
    assert not ask(action="auto", message="otp 123456")["items"]
    assert len(sent) == 1


def test_actual_bundled_discovery_context(monkeypatch):
    monkeypatch.delenv("CATALOGUE_DATABASE_URL", raising=False)
    result = ask(ids=["BR-BSCC-001", "PM-USP-CSSS-001"])
    assert len(result["items"]) == 2
    assert all(r["source"].startswith("https://") for r in result["items"])
    assert client.post("/mitra/guide", json={**BASE, "ids": ["PM-KISAN-001"]}).status_code == 409
