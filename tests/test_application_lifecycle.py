from datetime import date, timedelta
from types import SimpleNamespace
from app.engine.application_lifecycle import lifecycle, recommendable
from app.schemas.application_lifecycle import ApplicationWindow
from app.services import normalized_catalogue, scheme_discovery
from scripts.lifecycle_review import build_review

DAY = date(2026, 1, 15)
URL = "https://example.gov.in/official-notice"


def window(**overrides):
    return ApplicationWindow(**{
        "mode": "dated", "opens_on": DAY - timedelta(days=20),
        "closes_on": DAY, "verified_on": DAY - timedelta(days=5),
        "source_url": URL, **overrides,
    })


def test_closing_day_and_30_day_archive_boundary():
    assert lifecycle(window(), DAY).status == "CLOSING_SOON"
    assert lifecycle(window(), DAY + timedelta(days=1)).status == "RECENTLY_CLOSED"
    assert lifecycle(window(), DAY + timedelta(days=30)).status == "RECENTLY_CLOSED"
    assert lifecycle(window(), DAY + timedelta(days=31)).status == "ARCHIVED"


def test_unknown_never_means_open_and_rolling_evidence_expires():
    assert lifecycle(None, DAY).status == "UNVERIFIED"
    assert lifecycle(window(opens_on=None), DAY).status == "UNVERIFIED"
    assert lifecycle(window(verified_on=DAY - timedelta(days=31)), DAY).status == "UNVERIFIED"
    rolling = window(mode="rolling", opens_on=None, closes_on=None)
    assert lifecycle(rolling, DAY).status == "ONGOING"
    assert lifecycle(rolling, DAY + timedelta(days=31)).status == "UNVERIFIED"


def test_future_window_and_reopening():
    assert lifecycle(window(opens_on=DAY + timedelta(days=2), closes_on=DAY + timedelta(days=14)), DAY).status == "UPCOMING"
    assert lifecycle(window(closes_on=DAY + timedelta(days=14)), DAY).status == "OPEN"


def test_discovery_excludes_closed_and_upcoming(monkeypatch):
    from app.schemas.scheme import SchemeStatus
    def scheme(w):
        return SimpleNamespace(status=SchemeStatus.ACTIVE, application_window=w,
                               applicable_states=["all"], applicable_districts=[], issue_categories=["agriculture"])
    closed = scheme(window(closes_on=DAY - timedelta(days=1)))
    upcoming = scheme(window(opens_on=DAY + timedelta(days=1), closes_on=DAY + timedelta(days=20)))
    unknown = scheme(None)
    monkeypatch.setattr(scheme_discovery, "india_today", lambda: DAY)
    monkeypatch.setattr(scheme_discovery, "load_schemes", lambda: [closed, upcoming, unknown])
    assert scheme_discovery.discover_schemes("Bihar", "Patna", "agriculture") == [unknown]
    assert scheme_discovery.discover_excluded_schemes("Bihar", "Patna", "agriculture") == [closed, upcoming]


def test_current_catalogue_and_research_have_different_visibility(monkeypatch):
    from app.schemas.normalized_catalogue import NormalizedSchemeResponse
    recent = SimpleNamespace(classification="VERIFIED_SCHEME", canonical_id="recent", canonical_name="Recent",
                             application_lifecycle=lifecycle(window(), DAY + timedelta(days=1)))
    old = SimpleNamespace(classification="VERIFIED_SCHEME", canonical_id="old", canonical_name="Old",
                          application_lifecycle=lifecycle(window(), DAY + timedelta(days=31)))
    candidate = SimpleNamespace(classification="DISCOVERY_CANDIDATE", canonical_id="candidate", canonical_name="Candidate",
                                application_lifecycle=lifecycle(None, DAY))
    monkeypatch.setattr(normalized_catalogue, "_database_page", lambda *args: None)
    monkeypatch.setattr(normalized_catalogue, "load_bundled_schemes", lambda: [recent, old, candidate])
    monkeypatch.setattr(normalized_catalogue, "_curated_record", lambda record: record)
    result = normalized_catalogue.search_normalized_schemes(visibility="current")
    assert result["total"] == 1 and result["items"] == [recent]
    assert normalized_catalogue.search_normalized_schemes(visibility="research")["total"] == 3


def test_candidate_date_is_review_only():
    data = [{"canonical_id": "DISC-123", "canonical_name": "Unverified old listing",
             "classification": "DISCOVERY_CANDIDATE", "application_deadline": "2018-12-31"}]
    report = build_review(data, DAY)
    assert report["auto_activated"] == 0
    assert report["tasks"][0]["reason"] == "REVIEW_HISTORICAL_DEADLINE"

def test_daily_rotation_and_missing_fetch_retains_candidate_evidence():
    from scripts.enrich_catalogue import enrich_report
    from scripts.normalize_catalogue import retain_candidate_evidence
    urls = ["https://example.gov.in/scheme/" + str(i) for i in range(4)]
    reports = [{"source": "https://example.gov.in", "candidates": [{"listed_url": u} for u in urls]}]
    fetched = []
    def fetcher(url):
        fetched.append(url)
        return "<html><body>Scheme information</body></html>", url
    enrich_report(reports, limit=2, fetcher=fetcher, rotation_day=DAY)
    first = set(fetched)
    fetched.clear()
    enrich_report(reports, limit=2, fetcher=fetcher, rotation_day=DAY + timedelta(days=1))
    assert len(first) == len(fetched) == 2 and first.isdisjoint(fetched)
    newer = {"origin": "discovery", "description": None, "source_references": [
        {"url": urls[0], "evidence": {"enrichment": []}}]}
    old = {"origin": "discovery", "description": "Historical detail", "application_deadline": "2018-01-01",
           "source_references": [{"url": urls[0], "evidence": {"enrichment": [{"date": "2018-01-01"}]}}]}
    retain_candidate_evidence(newer, old)
    assert newer["application_deadline"] == "2018-01-01"
    assert newer["source_references"][0]["evidence"]["enrichment"]
    assert "application_window" not in newer

def test_reviewed_manifest_applies_to_bundled_scheme():
    from app.services.scheme_catalogue import load_bundled_schemes
    from app.services.reviewed_application_windows import load_reviewed_windows
    windows = load_reviewed_windows()
    assert "PMJDY-001" in windows
    record = next(s for s in load_bundled_schemes() if s.scheme_id == "PMJDY-001")
    assert record.application_window == windows["PMJDY-001"]

def test_database_page_propagates_reviewed_window_to_list(monkeypatch):
    import catalogue_tls
    from app.services.scheme_catalogue import load_bundled_schemes
    from app.engine.application_lifecycle import india_today
    scheme = next(s for s in load_bundled_schemes() if s.scheme_id == "PMJDY-001")
    record = normalized_catalogue._curated_record(scheme).model_dump(mode="json")
    record["application_window"] = None
    record["application_lifecycle"] = {"status": "UNVERIFIED"}
    class Result:
        def fetchone(self): return (1,)
        def fetchall(self): return [(record,)]
    class DB:
        def __enter__(self): return self
        def __exit__(self, *args): pass
        def execute(self, sql, params): return Result()
    monkeypatch.setenv("CATALOGUE_DATABASE_URL", "postgresql://example.invalid/test")
    monkeypatch.setattr(catalogue_tls, "connect", lambda *args, **kwargs: DB())
    total, items = normalized_catalogue._database_page(10, 0, None, None, None, None, None, None, "current")
    assert total == 1
    assert items[0].application_window == scheme.application_window
    assert items[0].application_lifecycle.as_of == india_today()
    assert items[0].application_lifecycle.source_url == scheme.application_window.source_url
