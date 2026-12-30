from scripts import autonomous_catalogue as engine
from tests.test_candidate_recovery import FakeDB
from tests.test_autonomous_agent_resilience import CANDIDATE


def quota(seconds):
    return {"kind": "rate_limited", "retry_after_seconds": seconds, "stop_batch": True}


def test_quota_pause_requires_explicit_bounded_reset_and_time():
    assert engine.quota_pause("provider_rate_limited", [quota(57)], 0, 400) == 57
    assert engine.quota_pause("provider_rate_limited", [quota(57)], 2, 400) == 0
    assert engine.quota_pause("provider_rate_limited", [quota(121)], 0, 500) == 0
    assert engine.quota_pause("provider_rate_limited", [quota(None)], 0, 500) == 0
    assert engine.quota_pause("provider_rate_limited", [quota(57)], 0, 200) == 0
    assert engine.quota_pause("provider_authorization", [quota(57)], 0, 500) == 0
    assert engine.quota_pause("provider_rate_limited", [quota(True)], 0, 500) == 0
    assert engine.quota_pause("provider_rate_limited", [quota(57), {"kind": "authorization"}], 0, 500) == 0


def test_batch_checkpoints_then_waits_and_resumes(monkeypatch):
    rows = [{**CANDIDATE, "canonical_id": f"DISC-{i}"} for i in range(3)]
    events = []

    class DB(FakeDB):
        def commit(self):
            events.append("commit")

    def process(row, *args):
        events.append(row["canonical_id"])
        if row["canonical_id"] == "DISC-0":
            return row, None, "provider_unavailable", None, {"provider_failure": quota(57)}
        return row, None, "insufficient_core_evidence", None, {}

    monkeypatch.setattr(engine, "select_queue", lambda *args: rows)
    monkeypatch.setattr(engine, "process", process)
    monkeypatch.setattr(engine, "persist_records", lambda *args: events.append("persist"))
    monkeypatch.setattr(engine.time, "sleep", lambda seconds: events.append(("sleep", seconds)))
    report = engine.run(DB([]), 100, 400)
    assert report["processed"] == 3
    assert report["provider_quota_pauses"] == 1
    assert report["stop_reason"] == "queue_complete"
    assert events.index("persist") < events.index(("sleep", 57)) < events.index("DISC-1")


def test_long_quota_wait_stops_and_defers_remaining_candidates(monkeypatch):
    rows = [{**CANDIDATE, "canonical_id": f"DISC-{i}"} for i in range(2)]

    class DB(FakeDB):
        def commit(self):
            pass

    monkeypatch.setattr(engine, "select_queue", lambda *args: rows)
    monkeypatch.setattr(engine, "process", lambda row, *args: (
        row, None, "provider_unavailable", None, {"provider_failure": quota(3600)}))
    monkeypatch.setattr(engine, "persist_records", lambda *args: None)
    report = engine.run(DB([]), 100, 400)
    assert report["processed"] == 1 and report["deferred"] == 1
    assert report["stop_reason"] == "provider_rate_limited"
