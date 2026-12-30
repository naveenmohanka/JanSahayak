from datetime import datetime, timedelta, timezone

from scripts import autonomous_catalogue as engine
from tests.test_candidate_recovery import FakeDB, row


def attempted(identifier, stamp, **extra):
    return row(identifier, "example.gov.in", analysis={
        "engine": engine.ENGINE, "last_attempt": stamp.isoformat(), **extra})


def quota(identifier, stamp, retry_after=None):
    return attempted(identifier, stamp, result="provider_unavailable", diagnostics={
        "provider_failure": {"kind": "rate_limited", "stop_batch": True,
                             "retry_after_seconds": retry_after}})


def test_daily_budget_uses_indian_calendar_date_and_includes_failed_attempts():
    now = datetime(2026, 12, 28, 19, 0, tzinfo=timezone.utc)  # Dec 29, 00:30 IST
    records = [attempted("prior", now - timedelta(hours=1)),
               attempted("recent", now - timedelta(minutes=5), result="insufficient_core_evidence"),
               row("malformed", "example.gov.in", analysis={"engine": engine.ENGINE, "last_attempt": "bad"}),
               row("other", "example.gov.in", analysis={"engine": "manual", "last_attempt": now.isoformat()})]
    assert engine.daily_budget(records, now) == (1, False)


def test_cross_batch_cap_clamps_and_then_stops():
    now = datetime.now(timezone.utc)
    records = [attempted(f"attempt-{i}", now) for i in range(497)]
    records += [row(f"fresh-{i}", "example.gov.in") for i in range(20)]
    stats = {}
    selected = engine.select_queue(FakeDB(records), 100, stats)
    assert len(selected) == 3 and stats["daily_remaining"] == 3
    assert stats["effective_limit"] == 3
    records += [attempted(f"fresh-{i}", now) for i in range(20, 23)]
    stats = {}
    assert engine.select_queue(FakeDB(records), 100, stats) == []
    assert stats["budget_stop_reason"] == "daily_cap"
    assert stats["attempted_today"] == 500


def test_quota_pause_without_hint_resets_next_ist_day():
    stamp = datetime(2026, 12, 28, 17, 0, tzinfo=timezone.utc)
    records = [quota("quota", stamp)]
    assert engine.daily_budget(records, stamp + timedelta(hours=1)) == (1, True)
    assert engine.daily_budget(records, stamp + timedelta(hours=2)) == (0, False)


def test_explicit_retry_after_survives_midnight_but_expires():
    stamp = datetime(2026, 12, 28, 18, 0, tzinfo=timezone.utc)
    records = [quota("quota", stamp, 7200)]
    assert engine.daily_budget(records, stamp + timedelta(hours=1)) == (0, True)
    assert engine.daily_budget(records, stamp + timedelta(hours=2)) == (0, False)


def test_quota_stop_is_exposed_even_when_fresh_candidates_exist():
    now = datetime.now(timezone.utc)
    stats = {}
    assert engine.select_queue(FakeDB([quota("quota", now), row("fresh", "example.gov.in")]),
                               100, stats) == []
    assert stats["budget_stop_reason"] == "provider_cooldown"
    assert stats["effective_limit"] == 0


def test_run_reports_pause_without_processing(monkeypatch):
    now = datetime.now(timezone.utc)

    class DB(FakeDB):
        def commit(self):
            pass

    def forbidden(*args, **kwargs):
        raise AssertionError("Paused batch must not analyze or persist")

    monkeypatch.setattr(engine, "process", forbidden)
    monkeypatch.setattr(engine, "persist_records", forbidden)
    report = engine.run(DB([quota("quota", now), row("fresh", "example.gov.in")]), 100, 60)
    assert report["processed"] == report["published"] == 0
    assert report["stop_reason"] == "provider_cooldown"
