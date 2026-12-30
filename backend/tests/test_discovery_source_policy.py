from datetime import date
from pathlib import Path
import platform
import sys
from urllib.error import HTTPError
from urllib.request import Request

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import collect_indexes as collector
import source_access as access
from regional_indexes import REGIONS
from scripts import autonomous_agent, enrich_catalogue
from scripts.source_access import automation_block_reason


def forbidden(*args, **kwargs):
    pytest.fail("must not fetch a blocked source or call the model")


@pytest.mark.parametrize("url", [
    "https://www.myscheme.gov.in/schemes/adbtvs",
    "https://search.myscheme.gov.in/list",
    "https://MYSCHEME.GOV.IN./",
    "https://www.dbtbharat.gov.in/central-scheme/list",
])
def test_saved_candidate_blocked_before_fetch_and_model(url):
    result = autonomous_agent.analyze(
        {"canonical_name": "Example", "official_information_url": url},
        date(2026, 12, 27), fetch=forbidden, model=forbidden)
    assert result == (None, "source_policy_blocked", None)


def test_no_myscheme_listing_and_exact_domain_matching():
    assert not any(automation_block_reason(url) for url in REGIONS)
    assert not automation_block_reason("https://myscheme.gov.in.example.com/")
    assert not automation_block_reason("https://dbt.bihar.gov.in/")


def test_agent_does_not_follow_blocked_link(monkeypatch):
    url = "https://example.gov.in/scheme/"
    follow = "https://www.myscheme.gov.in/schemes/adbtvs"
    document = {"url": url, "links": [{"url": follow}]}
    def fetch(target):
        assert target == url
        return document
    monkeypatch.setattr(autonomous_agent, "validate", lambda *args: (None, "bad"))
    result = autonomous_agent.analyze(
        {"canonical_name": "Example", "official_information_url": url},
        date(2026, 12, 27), fetch=fetch, model=lambda *args: {"follow_url": follow})
    assert result == (None, "source_policy_blocked", document)


def test_policy_redirect_and_enrichment_blocked(monkeypatch):
    target = "https://www.myscheme.gov.in/schemes/adbtvs"
    request = Request("https://example.gov.in/schemes")
    for handler in (access.PolicyRedirect(), enrich_catalogue.OfficialRedirectHandler()):
        with pytest.raises(PermissionError):
            handler.redirect_request(request, None, 302, "", {}, target)
    monkeypatch.setattr(enrich_catalogue, "robots_policy", forbidden)
    assert not enrich_catalogue.robots_allowed(target)
    with pytest.raises(PermissionError):
        enrich_catalogue.fetch_official_page(target)


def test_priority_policy_hold_and_robots_failure(monkeypatch):
    monkeypatch.setattr(collector, "fetch", forbidden)
    monkeypatch.setattr(collector, "check_robots", forbidden)
    report = collector.collect_source(collector.CENTRAL)
    assert report["count"] == 0
    assert report["source_status"] == "policy_blocked"
    assert not report["attempts"][0]["index_fetch_attempted"]
    def fail_robots(url):
        raise PermissionError("robots.txt unavailable: connection reset")
    monkeypatch.setattr(collector, "check_robots", fail_robots)
    report = collector.collect_source(collector.HORT)
    assert report["count"] == 0
    assert report["source_status"] == "policy_blocked"
    assert not report["attempts"][0]["index_fetch_attempted"]
    assert "connection reset" in report["error"]


def test_http_error_full_diagnostics(monkeypatch):
    url = collector.KERALA
    detail = "error " + "long message " * 40
    class Opener:
        def open(self, request, timeout):
            raise HTTPError(request.full_url, 503, detail, {}, None)
    monkeypatch.setattr(access, "build_opener", lambda *args: Opener())
    report = collector.collect_source(url)
    assert report["python_version"] == platform.python_version()
    assert report["count"] == 0
    assert report["source_status"] == "fetch_failed"
    attempt = report["attempts"][0]
    assert attempt["requested_url"] == url
    assert attempt["http_status"] == 503
    assert attempt["index_fetch_attempted"]
    assert detail in attempt["error"] and detail in report["error"]
    assert attempt["http_requests"][0]["http_status"] == 503
    assert attempt["http_requests"][0]["timeout_seconds"] == 22
    assert attempt["finished_at"] >= attempt["started_at"]


def test_robots_disallow_and_unavailable(monkeypatch):
    class Response:
        def __enter__(self):
            return self
        def __exit__(self, *args):
            pass
        def read(self, limit):
            return b"User-agent: *\nDisallow: /"
    monkeypatch.setattr(access, "guarded_open", lambda *args, **kwargs: Response())
    with pytest.raises(PermissionError, match="disallows"):
        access.check_robots(collector.SOURCE)
    def unavailable(*args, **kwargs):
        raise TimeoutError("timed out")
    monkeypatch.setattr(access, "guarded_open", unavailable)
    with pytest.raises(PermissionError, match="timed out"):
        access.check_robots(collector.SOURCE)


def test_priority_summary_does_not_use_stale_public_feed(capsys):
    reports = [
        {"source": collector.SOURCE, "count": 0, "source_status": "fetch_failed"},
        {"source": collector.CENTRAL, "count": 0, "source_status": "policy_blocked"},
        {"source": collector.HORT, "count": 3},
    ]
    result = collector.priority_summary(reports)
    assert "Bihar DBT | 0 | WARNING: fetch_failed" in result
    assert "DBT Bharat | 0 | WARNING: policy_blocked" in result
    assert "Bihar Horticulture | 3 | fetched" in result
    assert "Bihar DBT: zero fresh listings" in capsys.readouterr().out

def test_application_window_refresh_does_not_fetch_blocked_source():
    from scripts import refresh_application_windows as refresh
    target = "https://www.myscheme.gov.in/schemes/adbtvs"
    manifest = {"schema_version": 1, "windows": {
        "example": {"source_url": target, "mode": "rolling", "refresh_markers": ["a", "b"]}}}
    report = refresh.verify(manifest, date(2026, 12, 27), fetch=forbidden)
    assert report["checks"]["example"] == "source_unavailable"
    assert not report["windows"]
    with pytest.raises(PermissionError):
        refresh.get_html(target)
