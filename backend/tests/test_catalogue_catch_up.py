from datetime import datetime, timezone
from unittest.mock import patch

import pytest

from scripts import autonomous_catalogue as engine, autonomous_queue as queue
from tests.test_autonomous_daily_budget import attempted, quota
from tests.test_candidate_recovery import FakeDB, row


class DB(FakeDB):
    def commit(self):
        pass


def clock(ist_hour):
    return datetime(2026, 12, 30, ist_hour, 24, tzinfo=queue.INDIA_TZ).astimezone(timezone.utc)


def select(hour, prior, *, paused=False, catch_up=True):
    now = clock(hour)
    rows = [attempted(f"past-{i}", now, result="scope_unknown") for i in range(prior)]
    if paused:
        rows.append(quota("quota", now, 3600))
    rows += [row(f"fresh-{i}", "example.gov.in") for i in range(110)]
    stats = {}
    with patch.object(queue, "datetime") as timer:
        timer.now.return_value = now
        timer.fromisoformat.side_effect = datetime.fromisoformat
        chosen = queue.select_queue(DB(rows), 100, stats, catch_up=catch_up)
    return chosen, stats


@pytest.mark.parametrize("hour,prior,expected", [
    (0, 0, 0), (3, 0, 0), (5, 63, 37), (9, 200, 0), (14, 198, 100),
    (19, 341, 59), (23, 341, 100), (23, 497, 3), (23, 500, 0),
])
def test_only_fill_elapsed_windows_and_honor_day_cap(hour, prior, expected):
    chosen, stats = select(hour, prior)
    assert len(chosen) == stats["effective_limit"] == expected
    assert stats["attempted_today"] == prior
    assert all(r["canonical_id"].startswith("fresh") for r in chosen)
    assert stats["budget_date"] == "2026-12-30"


def test_primary_and_manual_unchanged_and_no_cooldown_bypass():
    assert len(select(3, 0, catch_up=False)[0]) == 100
    assert select(19, 100, paused=True)[1]["budget_stop_reason"] == "provider_cooldown"


def test_no_op_does_not_touch_ai_or_write(monkeypatch):
    def forbid(*args, **kwargs):
        raise AssertionError("Unexpected AI or database write")
    monkeypatch.setattr(engine, "verify_access", forbid)
    monkeypatch.setattr(engine, "persist_records", forbid)
    monkeypatch.setattr(engine, "process", forbid)
    monkeypatch.setattr(queue, "PRIMARY_HOURS_IST", ())
    report = engine.run(DB([row("fresh", "example.gov.in")]), 100, 60, catch_up=True)
    assert report["processed"] == 0 and report["stop_reason"] == "caught_up"


def test_scheduler_never_drains_a_stale_queue_after_midnight(monkeypatch):
    calls = []
    def stale(db, limit, stats, *, catch_up):
        assert catch_up
        stats["budget_date"] = "2000-01-01"
        return [row("fresh", "example.gov.in")]
    monkeypatch.setattr(engine, "select_queue", stale)
    monkeypatch.setattr(engine, "verify_access", lambda: calls.append("ready"))
    monkeypatch.setattr(engine, "process", lambda *args: pytest.fail("stale queue"))
    report = engine.run(DB([]), 100, 60, catch_up=True)
    assert calls == ["ready"]
    assert report["stop_reason"] == "india_day_changed" and report["processed"] == 0
