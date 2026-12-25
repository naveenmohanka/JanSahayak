import json
from fastapi.testclient import TestClient
import pytest
from pydantic import ValidationError

from app.services.normalized_catalogue import _curated_record
from app.services.reviewed_eligibility import (
    PREFIX, Manifest, RULE_PACKS, apply_reviewed_packs,
    hydrate_normalized_records, load_reviewed_packs,
)
from app.services.scheme_catalogue import SCHEMES_FILE, load_bundled_schemes, validate_schemes
from main import app

client = TestClient(app)


def raw_schemes():
    return validate_schemes(json.loads(SCHEMES_FILE.read_text(encoding="utf-8")))


def test_manifest_matches_exact_active_curated_records():
    packs = load_reviewed_packs()
    assert len(packs) >= 3
    schemes = {s.scheme_id: s for s in load_bundled_schemes()}
    for pack in packs:
        scheme = schemes[pack.scheme_id]
        assert scheme.status.value == "active"
        group = scheme.eligibility_rule_groups[0]
        assert group.group_id.startswith(PREFIX)
        assert group.operator == "all"
        assert any(c.evaluation_mode == "manual" for c in group.conditions)
        assert all(c.source_reference_id == pack.source.source_id for c in group.conditions)
        assert pack.source.source_id in {s.source_id for s in scheme.source_references}


@pytest.mark.parametrize("scheme_id", ["PMAY-U2-001", "PMKVY4-001", "BR-KYP-001"])
def test_partial_screen_can_never_return_eligible(scheme_id):
    pack = next(p for p in load_reviewed_packs() if p.scheme_id == scheme_id)
    answers = {c.field: c.value for c in pack.conditions}
    path = f"/v2/schemes/{scheme_id}/eligibility"
    response = client.post(path, json=answers)
    assert response.status_code == 200
    body = response.json()
    assert body["outcome"] == "UNKNOWN"
    assert "official verification" in body["explanation"]
    assert body["source_references"]
    broken = dict(answers)
    key = next(iter(answers))
    broken[key] = not answers[key]
    assert client.post(path, json=broken).json()["outcome"] == "NOT_ELIGIBLE"
    broken[key] = str(answers[key]).lower()
    wrong_type = client.post(path, json=broken).json()
    assert wrong_type["outcome"] == "UNKNOWN"
    assert key in wrong_type["missing_information"]
    assert client.post(path, json={}).json()["outcome"] == "UNKNOWN"


def test_normalized_hydration_is_safe_and_idempotent():
    base = next(s for s in raw_schemes() if s.scheme_id == "PMKVY4-001")
    records = [_curated_record(base)]
    curated = load_bundled_schemes()
    updated = hydrate_normalized_records(records, curated)
    assert updated[0].eligibility_rule_groups
    assert hydrate_normalized_records(updated, curated) == updated
    mismatch = records[0].model_copy(update={"canonical_name": "Other scheme"})
    assert hydrate_normalized_records([mismatch], curated) == [mismatch]
    candidate = records[0].model_copy(update={"classification": "DISCOVERY_CANDIDATE"})
    assert hydrate_normalized_records([candidate], curated) == [candidate]
    assert apply_reviewed_packs(apply_reviewed_packs([base])) == apply_reviewed_packs([base])
    changed = base.model_copy(update={"applicable_states": ["Bihar"]})
    assert apply_reviewed_packs([changed]) == [changed]


def test_manifest_rejects_nonofficial_source_and_coerced_answers():
    data = json.loads(RULE_PACKS.read_text(encoding="utf-8"))
    data["packs"][0]["source"]["url"] = "https://example.org/eligibility"
    with pytest.raises(ValidationError):
        Manifest.model_validate(data)
    data = json.loads(RULE_PACKS.read_text(encoding="utf-8"))
    data["packs"][0]["conditions"][0]["value"] = "false"
    with pytest.raises(ValidationError):
        Manifest.model_validate(data)


def test_recommendation_questionnaire_exposes_boolean_not_identifiers():
    fields = client.get("/v2/schemes/recommendation-fields").json()["fields"]
    names = {f["name"]: f["kind"] for f in fields}
    assert names["has_valid_aadhaar"] == "boolean"
    assert names["has_passed_class_10"] == "boolean"
    assert "aadhaar_number" not in names
    row = next(r for r in client.post("/v2/schemes/recommendations", json={
        "state": "Bihar", "profile": {"is_indian_national": True, "has_valid_aadhaar": True}
    }).json()["items"] if r["scheme"]["canonical_id"] == "PMKVY4-001")
    assert row["outcome"] == "UNKNOWN"
