import pytest

from scripts.collect_bihar_dbt import SOURCE
from scripts.import_bihar_dbt import build_records
from scripts.candidate_research import candidate_urls

ROW = {"source_id": "bihar-dbt/ABC12", "name": "Synthetic Student Scheme",
       "department": "Education", "scheme_type": "State/UTs Scheme",
       "registry_update": "01-01-2026"}


def test_registry_is_not_eligibility_evidence():
    records, _ = build_records({"source": SOURCE, "candidates": [ROW]})
    record = records[0]
    assert record["classification"] == "NEEDS_REVIEW"
    assert record["last_verified_at"] is None
    assert not record["geographic_scope_known"]
    assert not record["eligibility_conditions"]
    assert candidate_urls(record) == []
    again, _ = build_records({"source": SOURCE, "candidates": [ROW]})
    assert again[0]["canonical_id"] == record["canonical_id"]


def test_reject_wrong_source_duplicates_and_unreviewed_details():
    with pytest.raises(ValueError):
        build_records({"source": "https://example.gov.in/", "candidates": [ROW]})
    with pytest.raises(ValueError):
        build_records({"source": SOURCE, "candidates": [ROW, ROW]})
    with pytest.raises(ValueError):
        build_records({"source": SOURCE, "candidates": [ROW]},
                      {ROW["source_id"]: "https://unreviewed.bihar.gov.in/detail"})
