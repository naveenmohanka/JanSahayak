import pytest

from scripts.tamil_nadu_scholarships import SOURCE, focused_row, match_rows, owned_rows
from scripts.import_hf_bihar import approved_candidate_source

HTML = """
<table>
<tr><td>1</td><td>EVR Nagammai Scholarship, Tamil Nadu</td>
<td>Directorate of Collegiate Education, Government of Tamil Nadu</td>
<td>Girls pursuing postgraduate arts and science courses.</td>
<td>Variable assistance</td><td>Apply through DCE</td></tr>
<tr><td>2</td><td>Other Scholarship</td><td>Private Foundation</td>
<td>Other eligibility</td><td>Other benefit</td><td>Other application</td></tr>
</table>
"""
ROW = {"canonical_id": "test-1", "canonical_name": "EVR Nagammai Scholarship"}


def test_only_owned_exact_titles_are_matched():
    assert len(owned_rows(HTML)) == 1
    assert match_rows(HTML, [ROW, {"canonical_id": "other", "canonical_name": "Other Scholarship"}]) == {
        "test-1": {SOURCE: {"directory": SOURCE, "match": "exact_dce_row"}}}
    assert match_rows(HTML, [{**ROW, "canonical_name": "Nagammai"}]) == {}


def test_focus_excludes_other_schemes_and_fails_closed():
    text, heading, links = focused_row(HTML, ROW["canonical_name"])
    assert heading == "EVR Nagammai Scholarship, Tamil Nadu"
    assert "Eligibility: Girls" in text and "Other benefit" not in text and links == []
    with pytest.raises(ValueError):
        focused_row(HTML, "Other Scholarship")
    with pytest.raises(ValueError):
        focused_row(HTML + HTML, ROW["canonical_name"])


def test_policy_is_exact_url_and_state_scoped():
    assert approved_candidate_source({"state_hint": "Tamil Nadu"}, SOURCE)
    assert not approved_candidate_source({"state_hint": "Bihar"}, SOURCE)
    assert not approved_candidate_source({"state_hint": "Tamil Nadu"}, SOURCE + "?page=2")
    assert not approved_candidate_source({"state_hint": "Tamil Nadu"}, SOURCE.replace("scholarship", "schemes"))


def test_finder_and_research_use_the_same_scoped_row(monkeypatch):
    from scripts import autonomous_research as research
    from scripts import official_source_finder as finder

    def read(url, allowed):
        assert url == SOURCE and allowed(url)
        return SOURCE, "text/html", "utf-8", HTML.encode()

    found, stats = finder.match_directory(
        {"scope": "Tamil Nadu", "url": SOURCE},
        [{**ROW, "hf_import": {"state_hint": "Tamil Nadu"}}], read=read)
    assert stats["owned_row_matches"] == 1
    assert found["test-1"][SOURCE]["match"] == "exact_dce_row"
    monkeypatch.setattr(research, "read_official", read)
    doc = research.research(SOURCE, ROW["canonical_name"], lambda url: url == SOURCE)
    assert "Girls pursuing" in doc["text"]
    assert "Other benefit" not in doc["text"]
