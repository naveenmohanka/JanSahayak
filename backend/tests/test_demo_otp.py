import os
from fastapi.testclient import TestClient
from main import app

client = TestClient(app)
PHONE = "+919876543210"


def test_disabled_by_default(monkeypatch):
    monkeypatch.delenv("JANSAHAYAK_DEMO_OTP_ENABLED", raising=False)
    assert client.post("/demo-auth/request", json={"phone": PHONE}).status_code == 503


def test_allowlist_and_gateway_auth(monkeypatch):
    monkeypatch.setenv("JANSAHAYAK_DEMO_OTP_ENABLED", "true")
    monkeypatch.setenv("JANSAHAYAK_DEMO_GATEWAY_SECRET", "unit-test-secret")
    monkeypatch.setenv("JANSAHAYAK_DEMO_ALLOWED_PHONES", PHONE)
    assert client.post("/demo-auth/request", json={"phone": "+919876543211"}).status_code == 403
    assert client.post("/demo-auth/request", json={"phone": PHONE}).status_code == 200
    assert client.get("/demo-auth/gateway/next").status_code == 401
    response = client.get("/demo-auth/gateway/next", headers={"X-Gateway-Secret": "unit-test-secret"})
    assert response.status_code == 200
    message = response.json()["message"]
    assert message["phone"] == PHONE
    code = message["text"].split("code: ")[1].split(".")[0]
    assert client.post("/demo-auth/verify", json={"phone": PHONE, "code": "nototp"}).status_code == 422
    verified = client.post("/demo-auth/verify", json={"phone": PHONE, "code": code})
    assert verified.status_code == 200
    token = verified.json()["access_token"]
    assert client.get("/demo-auth/me", headers={"Authorization": f"Bearer {token}"}).json()["phone"] == PHONE
