import hashlib
import json
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import bihar_source_policy as policy
import bihar_sources as pilot
import collect_indexes as collector
import source_access as access
import public_directory


@pytest.fixture
def sources():
    return {s["key"]: s for s in policy.sources()}


def test_new_sources_held_before_network(sources, monkeypatch):
    def forbidden(*args, **kwargs):
        pytest.fail("held source must not be fetched")
    monkeypatch.setattr(collector, "fetch", forbidden)
    for source in sources.values():
        url = source["index_url"]
        assert access.automation_block_reason(url)
        report = collector.collect_source(url)
        assert report["count"] == 0
        assert report["source_status"] == "policy_blocked"
        assert not report["attempts"][0]["index_fetch_attempted"]
        assert url in public_directory.SOURCES


def test_agriculture_table_and_untrusted_link(sources):
    html = """<table><tr><th>Sl. No.</th><th>Name of the Schemes</th></tr>
    <tr><td>1</td><td><a href="/Krishimis/Download/1.pdf">कृषि यांत्रिकीकरण</a></td></tr>
    <tr><td>2</td><td><a href="https://evil.example/a">बीज ग्राम योजना</a></td></tr>
    <tr><td>3</td><td>बीज ग्राम योजना</td></tr></table>"""
    rows = pilot.parse_index(sources["agriculture"], html)
    assert len(rows) == 2
    assert rows[0]["listed_url"].endswith("/Krishimis/Download/1.pdf")
    assert rows[1]["listed_url"] == sources["agriculture"]["index_url"]
    assert all(r["review_status"] == "needs_review" for r in rows)
    assert not any("applicable_states" in r for r in rows)


def test_msme_only_individual_scheme_links(sources):
    html = """<a href="/login">Login</a><a href="/schemes/mmuy">MMUY Mukhyamantri Udyami Yojana Govt. of Bihar</a>
    <a href="/schemes/state">State Schemes</a><a href="https://evil.example/schemes/fake">Fake</a>
    <a href="/schemes/mmuy">MMUY Mukhyamantri Udyami Yojana Govt. of Bihar</a>"""
    rows = pilot.parse_index(sources["msme"], html)
    assert len(rows) == 1
    assert rows[0]["name"] == "Mukhyamantri Udyami Yojana"
    with pytest.raises(PermissionError):
        pilot.parse_index(sources["rtps"], html)
    with pytest.raises(ValueError, match="No recognized"):
        pilot.parse_index(sources["msme"], "<html>Loading</html>")


def test_approval_requires_evidence_and_scope(sources, monkeypatch, tmp_path):
    source = sources["msme"]
    source["automation"] = {"status": "approved", "evidence_url": "https://example.gov.in/policy",
                            "reviewed_on": "2026-01-01"}
    monkeypatch.setattr(policy, "sources", lambda: [source])
    assert not policy.block_reason(source["index_url"])
    assert not policy.block_reason("https://msmesetu.bihar.gov.in/schemes/mmuy")
    assert policy.block_reason("https://msmesetu.bihar.gov.in/admin")
    assert policy.block_reason("https://msmesetu.bihar.gov.in/schemes/mmuy?private=1")
    source["automation"]["reviewed_on"] = None
    assert policy.block_reason(source["index_url"])


def test_fetch_checks_robots_before_index(sources, monkeypatch):
    source = sources["agriculture"]
    source["automation"] = {"status": "approved", "evidence_url": "https://example.gov.in/policy",
                            "reviewed_on": "2026-01-01"}
    monkeypatch.setattr(policy, "sources", lambda: [source])
    def denied(url):
        raise PermissionError("robots disallows")
    def forbidden(*args, **kwargs):
        pytest.fail("must not fetch index")
    monkeypatch.setattr(pilot, "check_robots", denied)
    monkeypatch.setattr(pilot, "guarded_open", forbidden)
    with pytest.raises(PermissionError, match="robots"):
        pilot.fetch_index(source["index_url"])


def test_reviewed_export_fallback_and_hash(sources, monkeypatch, tmp_path):
    source = sources["agriculture"]
    folder = tmp_path / "data/bihar_exports"
    folder.mkdir(parents=True)
    raw = json.dumps({"source_key": "agriculture", "schemes": [{"name": "Seed programme"}]}).encode()
    (folder / "agriculture.json").write_bytes(raw)
    source["export"] = {"status": "approved", "evidence_url": "https://example.gov.in/export-policy",
                        "reviewed_on": "2026-01-01", "file": "data/bihar_exports/agriculture.json",
                        "dataset_url": "https://data.gov.in/catalog/example",
                        "license_url": "https://data.gov.in/Godl",
                        "sha256": hashlib.sha256(raw).hexdigest()}
    monkeypatch.setattr(pilot, "ROOT", tmp_path)
    monkeypatch.setattr(policy, "sources", lambda: [source])
    report = collector.collect_source(source["index_url"])
    assert report["count"] == 1 and report["input_mode"] == "reviewed_official_export"
    assert report["fetch_errors"] and not report["attempts"][0]["index_fetch_attempted"]
    source["export"]["sha256"] = "bad"
    with pytest.raises(ValueError, match="SHA-256"):
        pilot.read_reviewed_export(source)
    source["export"]["file"] = "../outside.json"
    with pytest.raises(ValueError, match="under data"):
        pilot.read_reviewed_export(source)
    source["export"] = None
    with pytest.raises(PermissionError):
        pilot.read_reviewed_export(source)


def test_export_to_feed_and_normalization_stays_unverified(sources, monkeypatch, tmp_path):
    from scripts.normalize_catalogue import normalize_catalogue
    source = sources["agriculture"]
    folder = tmp_path / "data/bihar_exports"
    folder.mkdir(parents=True)
    raw = json.dumps({"source_key": "agriculture", "schemes": [{
        "name": "Seed Support Programme",
        "url": "https://agriculture.bihar.gov.in/example",
        "benefits": ["Seed support"], "required_documents": ["Identity proof"],
        "private_token": "must not be included"
    }]}).encode()
    (folder / "source.json").write_bytes(raw)
    source["export"] = {
        "status": "approved", "evidence_url": "https://data.gov.in/policies",
        "reviewed_on": "2026-01-01", "dataset_url": "https://data.gov.in/catalog/example",
        "license_url": "https://data.gov.in/Godl", "file": "data/bihar_exports/source.json",
        "sha256": hashlib.sha256(raw).hexdigest()
    }
    monkeypatch.setattr(pilot, "ROOT", tmp_path)
    monkeypatch.setattr(policy, "sources", lambda: [source])
    report = collector.collect_source(source["index_url"])
    feed = public_directory.build([report], [])
    row = feed["items"][0]
    assert row["url"] == "https://agriculture.bihar.gov.in/example"
    assert "private_token" not in json.dumps(row)
    records, _, _ = normalize_catalogue([(row["source"], row)], [], {"aliases": []})
    record = records[0]
    assert record["classification"] == "DISCOVERY_CANDIDATE"
    assert record["last_verified_at"] is None
    assert record["benefits"] == ["Seed support"]
    assert record["required_documents"] == ["Identity proof"]
    assert any("reviewed_export" in ref["evidence"] for ref in record["source_references"])


def test_scope_rejects_encoded_or_traversal_paths(sources, monkeypatch):
    source = sources["msme"]
    source["automation"] = {"status": "approved", "evidence_url": "https://example.gov.in/policy",
                            "reviewed_on": "2026-01-01"}
    monkeypatch.setattr(policy, "sources", lambda: [source])
    assert policy.block_reason("https://msmesetu.bihar.gov.in/schemes/../admin")
    assert policy.block_reason("https://msmesetu.bihar.gov.in/schemes/%2e%2e/admin")
