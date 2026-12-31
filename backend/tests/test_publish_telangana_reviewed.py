import pytest

from app.services.autonomous_scheme_projection import project
from scripts.publish_telangana_reviewed import IDS, plan, reviewed_records


def test_reviewed_records_project_to_app_without_automatic_eligibility():
    records = reviewed_records()
    assert {r["canonical_id"] for r in records} == IDS
    for record in records:
        scheme = project(record)
        assert scheme.applicable_states == ["Telangana"]
        assert scheme.status.value == "active"
        assert scheme.application_window is None
        assert scheme.eligibility_criteria
        assert all(c.evaluation_mode == "manual" for c in scheme.eligibility_criteria)
        assert scheme.offline_application_steps
        assert scheme.source_references


def test_publication_is_idempotent_and_does_not_overwrite():
    records = reviewed_records()
    writes, skipped = plan(records, records)
    assert not writes
    assert set(skipped.values()) == {"already_present"}


def test_existing_verified_name_is_not_duplicated():
    row = reviewed_records()[0]
    existing = dict(row, canonical_id="OTHER-ID")
    writes, skipped = plan([row], [existing])
    assert not writes
    assert skipped[row["canonical_id"]].startswith("possible_duplicate:")


def test_id_collision_fails_closed():
    row = reviewed_records()[0]
    with pytest.raises(ValueError, match="collision"):
        plan([row], [dict(row, canonical_name="Unrelated scheme")])


def test_telangana_is_available_in_public_fallback(monkeypatch):
    from fastapi.testclient import TestClient
    from main import app

    monkeypatch.delenv("CATALOGUE_DATABASE_URL", raising=False)
    client = TestClient(app)
    response = client.get("/v2/schemes", params={"state": "Telangana", "limit": 100})
    assert response.status_code == 200
    items = {r["canonical_id"]: r for r in response.json()["items"]}
    assert IDS <= items.keys()
    assert all(items[key]["application_window"] is None for key in IDS)
