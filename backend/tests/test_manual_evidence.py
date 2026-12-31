import json

import pytest

from scripts.catalogue_audit import audit_row, load_public, report, sample
from scripts.retrieval_challenge import CASES, summarize


def row(identifier, state="Bihar", category="education"):
    return {"canonical_id": identifier, "canonical_name": "student scheme",
            "classification": "VERIFIED_SCHEME", "geographic_scope_known": True,
            "applicable_states": [state], "category": category}


def test_challenge_covers_40_unique_queries_with_blank_labels():
    cases = json.loads(CASES.read_text(encoding="utf-8"))
    assert len(cases) == len({c["id"] for c in cases}) == len({c["query"] for c in cases}) == 40
    assert {c["language"] for c in cases} == {"en", "hi", "hinglish", "typo"}
    assert all("relevant" in c for c in cases)


def test_unlabelled_and_no_result_metrics():
    rows = [{"id": "1", "language": "hi", "relevant": None, "returned": ["x"], "unsafe": []},
            {"id": "2", "language": "en", "relevant": [], "returned": [], "unsafe": []},
            {"id": "3", "language": "en", "relevant": [], "returned": ["x"], "unsafe": []},
            {"id": "4", "language": "en", "relevant": ["x"], "returned": ["x"], "unsafe": []}]
    result = summarize(rows)
    assert result["unlabelled"] == 1
    assert result["positive_metrics"]["count"] == 1
    assert result["no_result_accuracy"] == .5
    assert summarize(rows[:1])["positive_metrics"] is None
    assert summarize(rows[:1])["no_result_accuracy"] is None


def test_sample_and_unknown_fields():
    rows = [row(f"x{i:02}", "Bihar" if i < 20 else "Goa") for i in range(40)]
    rows.append(row("BR-BSCC-001"))
    chosen = sample(rows)
    assert len(chosen) == len({r["canonical_id"] for r in chosen}) == 20
    assert chosen[0]["canonical_id"] == "BR-BSCC-001"
    assert chosen == sample(list(reversed(rows)))
    assert any("Goa" in r["applicable_states"] for r in chosen)
    audit = audit_row(row("a"))
    assert audit["eligibility"] == audit["documents"] == audit["link"] == "Unknown"
    assert audit_row({**row("a"), "canonical_name": "=1+1"})["scheme"] == "'=1+1"
    assert report([audit])["fields"]["documents"] == {"unreviewed": 1}
    audit["documents_judgment"] = "wrong"
    audit["eligibility_judgment"] = "unknown"
    assert report([audit])["wrong_fields"] == report([audit])["wrong_schemes"] == 1
    audit["documents_judgment"] = "maybe"
    with pytest.raises(ValueError):
        report([audit])


def test_public_page_validation():
    rows = [row(str(i)) for i in range(101)]
    assert load_public(lambda offset: {"total": 101, "items": rows[offset:offset+100]}) == rows
    with pytest.raises(ValueError, match="duplicate"):
        load_public(lambda offset: {"total": 101, "items": rows[:100] if not offset else rows[:1]})
    with pytest.raises(ValueError, match="changed"):
        load_public(lambda offset: {"total": 101 if not offset else 100, "items": rows[:100]})
    with pytest.raises(ValueError, match="private"):
        load_public(lambda _: {"total": 1, "items": [{**row("a"), "classification": "NEEDS_REVIEW"}]})
