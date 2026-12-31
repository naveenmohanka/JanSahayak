import json
from pathlib import Path

import pytest

from scripts.publish_tamil_nadu_dce import PACK, reviewed_records, select_new
from app.services.autonomous_scheme_projection import project


def fixture():
    pack = json.loads(PACK.read_text())
    rows = []
    for i, r in enumerate(pack["reviews"], 1):
        rows.append("<tr><td>" + str(i) + "</td>" +
                    "".join("<td>" + x + "</td>" for x in r["source_row"]) + "</tr>")
    return pack, "<table>" + "".join(rows) + "</table>"


def test_reviewed_records_project_without_inventing_documents_or_dates():
    pack, html = fixture()
    records = reviewed_records(html, pack)
    assert len(records) == 2
    for record in records:
        scheme = project(record)
        assert scheme.applicable_states == ["Tamil Nadu"]
        assert scheme.required_documents == []
        assert scheme.application_window is None
        assert scheme.official_source
        assert scheme.eligibility_criteria[0].evaluation_mode == "manual"


def test_changed_source_and_duplicate_are_not_published():
    pack, html = fixture()
    with pytest.raises(ValueError):
        reviewed_records(html.replace("INR 4,000 per month", "changed"), pack)
    records = reviewed_records(html, pack)
    selected, skipped = select_new(records, records)
    assert not selected and len(skipped) == 2


def test_pinned_evidence_matches_reviewed_rows():
    from scripts.publish_tamil_nadu_dce import snapshot_html
    pack = json.loads(PACK.read_text())
    assert len(reviewed_records(snapshot_html(pack), pack)) == 2
