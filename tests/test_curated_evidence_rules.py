import json
from pathlib import Path

from fastapi.testclient import TestClient

from main import app
from app.services.scheme_catalogue import load_bundled_schemes


def test_at_least_fifteen_curated_schemes_have_cited_rules():
    schemes = load_bundled_schemes()
    covered = [scheme for scheme in schemes if scheme.eligibility_rule_groups]
    assert len(covered) >= 15
    for scheme in covered:
        source_ids = {reference.source_id for reference in scheme.source_references}
        for group in scheme.eligibility_rule_groups:
            for condition in group.conditions:
                assert condition.source_reference_id in source_ids


def test_new_evaluation_outcome_preserves_legacy_status_and_missing_data():
    client = TestClient(app)
    response = client.post(
        "/v2/schemes/APY-001/eligibility",
        json={"age": 25, "has_bank_or_post_office_savings_account": True},
    )
    assert response.status_code == 200
    body = response.json()
    assert body["eligibility_status"] == "UNKNOWN"
    assert body["outcome"] == "UNKNOWN"
    assert body["missing_information"] == ["is_or_was_income_tax_payer"]
    assert body["matched_conditions"]
    assert body["source_references"][0]["url"].startswith("https://")


def test_evaluation_does_not_return_false_positive_for_incomplete_profile():
    client = TestClient(app)
    response = client.post("/v2/schemes/PMJJBY-001/eligibility", json={})
    assert response.status_code == 200
    assert response.json()["outcome"] == "UNKNOWN"


def test_normalized_migration_is_additive_and_has_no_destructive_statements():
    migration = Path(__file__).resolve().parents[1] / "db/migrations/001_normalized_catalogue.sql"
    sql = migration.read_text(encoding="utf-8").upper()
    assert "CREATE TABLE IF NOT EXISTS JANSahayak.NORMALIZED_SCHEMES".upper() in sql
    assert "SCHEME_VERSIONS" in sql
    assert "ENABLE ROW LEVEL SECURITY" in sql
    assert "DROP TABLE" not in sql
    assert "DELETE FROM" not in sql

