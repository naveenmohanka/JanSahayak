from fastapi.testclient import TestClient

from main import app
from app.services.profile_recommendations import _clean_profile, _geography, recommend_schemes
from app.services.scheme_catalogue import load_bundled_schemes


client = TestClient(app)


def by_id(body, scheme_id):
    return next(row for row in body["items"] if row["scheme"]["canonical_id"] == scheme_id)


def test_field_contract_uses_evidence_backed_types():
    result = client.get("/v2/schemes/recommendation-fields")
    assert result.status_code == 200
    data = result.json()
    fields = {field["name"]: field for field in data["fields"]}
    assert fields["age"]["kind"] == "number"
    assert fields["has_existing_basic_bank_account"]["kind"] == "boolean"
    assert "financial_inclusion" in data["categories"]
    assert "phone" not in fields


def test_explicit_false_and_true_match_curated_rule():
    response = client.post("/v2/schemes/recommendations", json={
        "state": "Bihar", "category": "financial_inclusion",
        "profile": {"has_existing_basic_bank_account": False, "can_complete_bank_kyc": True},
    })
    assert response.status_code == 200
    data = response.json()
    row = by_id(data, "PMJDY-001")
    assert row["outcome"] == "ELIGIBLE"
    assert row["eligibility"]["source_references"]
    assert row["missing_information"] == []


def test_empty_and_wrong_type_answers_do_not_create_matches():
    for answers in ({}, {"has_existing_basic_bank_account": "false", "can_complete_bank_kyc": True}):
        data = client.post("/v2/schemes/recommendations", json={"profile": answers}).json()
        assert data["counts"]["ELIGIBLE"] == 0
        row = by_id(data, "PMJDY-001")
        assert row["outcome"] == "UNKNOWN"
        assert "has_existing_basic_bank_account" in row["missing_information"]
        assert all(r["scheme"]["classification"] == "VERIFIED_SCHEME" for r in data["items"])
        assert all(r["scheme"]["canonical_id"] != "PM-KUSUM-001" for r in data["items"])


def test_exclusion_and_missing_geography_are_distinct():
    data = client.post("/v2/schemes/recommendations", json={
        "state": "Odisha", "profile": {"has_existing_basic_bank_account": True, "can_complete_bank_kyc": True},
    }).json()
    assert by_id(data, "PMJDY-001")["outcome"] == "NOT_ELIGIBLE"
    assert data["outside_location"] > 0
    assert all(not row["scheme"]["canonical_id"].startswith("BR-") for row in data["items"])
    empty = client.post("/v2/schemes/recommendations", json={}).json()
    assert by_id(empty, "BR-BSCC-001")["geography"] == "UNKNOWN"
    assert by_id(empty, "BR-BSCC-001")["outcome"] == "NO_RULES"


def test_district_scope_needs_state_and_district():
    scheme = load_bundled_schemes()[0].model_copy(update={
        "applicable_states": ["Bihar"], "applicable_districts": ["Patna"],
    })
    assert _geography(scheme, "", "") == ("UNKNOWN", ["state"])
    assert _geography(scheme, "Bihar", "") == ("UNKNOWN", ["district"])
    assert _geography(scheme, "Bihar", "Gaya") == ("OUTSIDE", [])
    assert _geography(scheme, "bihar", "patna") == ("MATCHED", [])


def test_profile_bounds_and_unknown_fields():
    fields = [{"name": "age", "kind": "number"}, {"name": "flag", "kind": "boolean"}]
    assert _clean_profile({"age": 0, "flag": False, "phone": "do not use"}, fields) == {"age": 0, "flag": False}
    assert _clean_profile({"age": -1, "flag": "false"}, fields) == {}
    assert _clean_profile({"age": 10 ** 500}, fields) == {}
    assert client.post("/v2/schemes/recommendations", json={"state": "x" * 101}).status_code == 422


def test_order_and_counts():
    result = recommend_schemes({
        "has_existing_basic_bank_account": False, "can_complete_bank_kyc": True,
        "age": 10,
    }, state="Bihar")
    order = {"ELIGIBLE": 0, "UNKNOWN": 1, "NO_RULES": 2, "NOT_ELIGIBLE": 3}
    ranks = [order[row["outcome"]] for row in result["items"]]
    assert ranks == sorted(ranks)
    assert sum(result["counts"].values()) + result["outside_location"] == result["considered"]
    assert ranks[0] == 0
