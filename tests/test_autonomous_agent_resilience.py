import io
import json
from datetime import datetime, timezone, timedelta
from urllib.error import HTTPError

import pytest
from google.genai import errors
from httpx import Response, ReadTimeout

from app.api import scheme_agent as backend
from scripts import autonomous_agent as worker
from scripts import autonomous_catalogue as engine
from scripts.agent_retry_policy import ERROR_HEADER, STATUS_HEADER, retry_after_seconds
from tests.test_autonomous_scheme_engine import CANDIDATE, TODAY, DOC
from tests.test_candidate_recovery import FakeDB


class Reply(io.BytesIO):
    pass


def send_sequence(monkeypatch, entries):
    calls, sleeps = [], []
    def open_request(req, timeout):
        calls.append((req.full_url, timeout))
        current = entries.pop(0)
        if isinstance(current, BaseException):
            raise current
        return Reply(json.dumps(current).encode())
    monkeypatch.setattr(worker, "oidc_token", lambda: "never-log-this-token")
    monkeypatch.setattr(worker, "urlopen", open_request)
    monkeypatch.setattr(worker.time, "sleep", sleeps.append)
    return calls, sleeps


def http_error(status, kind=None, upstream=None, retry=None):
    headers = {}
    if kind:
        headers[ERROR_HEADER] = kind
    if upstream:
        headers[STATUS_HEADER] = str(upstream)
    if retry is not None:
        headers["Retry-After"] = str(retry)
    return HTTPError(worker.ENDPOINT, status, "sensitive provider message", headers, None)


@pytest.mark.parametrize("status,kind,upstream", [
    (503, "transient", 503), (502, None, None), (429, "busy", None),
])
def test_retry_one_transient_request_and_observe_recovery(monkeypatch, status, kind, upstream):
    calls, sleeps = send_sequence(monkeypatch, [http_error(status, kind, upstream, 7),
                                               {"approved": True}])
    diagnostics = {}
    assert worker.ask("verify", "Example", DOC, diagnostics=diagnostics) == {"approved": True}
    assert len(calls) == 2 and sleeps == [7]
    assert diagnostics["recovered_provider_calls"] == 1
    event = diagnostics["provider_events"][0]
    assert event["retry_scheduled"] is True
    assert event["provider_status"] == upstream
    assert "sensitive" not in json.dumps(diagnostics)


@pytest.mark.parametrize("status,kind,stop", [
    (403, "authorization", True), (503, "configuration", True),
    (413, "request_rejected", False), (502, "invalid_response", False),
])
def test_permanent_or_ambiguous_errors_not_retried(monkeypatch, status, kind, stop):
    calls, sleeps = send_sequence(monkeypatch, [http_error(status, kind)])
    with pytest.raises(worker.AgentUnavailable) as caught:
        worker.ask("extract", "Example", DOC)
    assert caught.value.kind == kind and caught.value.stop_batch is stop
    assert len(calls) == 1 and not sleeps
    assert "sensitive" not in str(caught.value)


def test_long_retry_after_stops_without_waiting_or_retrying(monkeypatch):
    calls, sleeps = send_sequence(monkeypatch, [http_error(429, "rate_limited", 429, 3600)])
    with pytest.raises(worker.AgentUnavailable) as caught:
        worker.ask("extract", "Example", DOC)
    assert caught.value.stop_batch and caught.value.retry_after == 3600
    assert len(calls) == 1 and not sleeps


def test_429_retries_once_then_stops_batch(monkeypatch):
    calls, sleeps = send_sequence(monkeypatch, [http_error(429), http_error(429)])
    with pytest.raises(worker.AgentUnavailable) as caught:
        worker.ask("verify", "Example", DOC)
    assert caught.value.stop_batch and caught.value.attempts == 2
    assert len(calls) == 2 and sleeps == [3]


def test_timeout_does_not_reissue_ambiguous_billable_request(monkeypatch):
    calls, sleeps = send_sequence(monkeypatch, [TimeoutError("credential-like text")])
    with pytest.raises(worker.AgentUnavailable) as caught:
        worker.ask("verify", "Example", DOC)
    assert caught.value.kind == "transport_unknown"
    assert len(calls) == 1 and not sleeps
    assert "credential-like" not in str(caught.value)


def test_no_retry_when_candidate_allowance_exhausted(monkeypatch):
    calls, sleeps = send_sequence(monkeypatch, [http_error(503, "transient", 503)])
    diagnostics = {"_retry_allowance": 0}
    with pytest.raises(worker.AgentUnavailable):
        worker.ask("extract", "Example", DOC, diagnostics=diagnostics)
    assert len(calls) == 1 and not sleeps
    assert diagnostics["provider_events"][0]["retry_scheduled"] is False


def test_oidc_error_is_not_a_source_error_and_does_not_replay(monkeypatch):
    def fail():
        raise KeyError("secret header")
    monkeypatch.setattr(worker, "oidc_token", fail)
    with pytest.raises(worker.AgentUnavailable) as caught:
        worker.ask("extract", "Example", DOC)
    assert caught.value.kind == "oidc_unavailable" and caught.value.stop_batch
    assert caught.value.attempts == 0 and "secret" not in str(caught.value)


def test_retry_after_parses_http_date_and_rejects_garbage():
    now = datetime(2026, 12, 27, tzinfo=timezone.utc)
    assert retry_after_seconds("Sun, 27 Dec 2026 00:00:12 GMT", now) == 12
    assert retry_after_seconds("not a date", now) is None
    assert retry_after_seconds("-1", now) is None


@pytest.mark.parametrize("code,status,kind", [
    (503, 503, "transient"), (429, 429, "rate_limited"),
    (403, 503, "configuration"), (404, 503, "configuration"),
    (400, 422, "request_rejected"),
])
def test_backend_classifies_provider_errors_without_exposing_payload(code, status, kind):
    cls = errors.ServerError if code >= 500 else errors.ClientError
    error = cls(code, {"error": {"message": "private provider payload"}},
                Response(code, headers={"Retry-After": "8"}))
    converted = backend.provider_error(error)
    assert converted.status_code == status
    assert converted.headers[ERROR_HEADER] == kind
    assert converted.headers[STATUS_HEADER] == str(code)
    assert "private provider payload" not in str(converted.detail)
    if code in (429, 503):
        assert converted.headers["Retry-After"] == "8"


def test_backend_sdk_does_not_retry_under_worker_retry_loop(monkeypatch):
    monkeypatch.setattr(backend, "authorize", lambda _: True)
    monkeypatch.setenv("GEMINI_API_KEY", "test-only")
    monkeypatch.setenv("SCHEME_AGENT_MODEL", "test-model")
    calls = []
    class Client:
        def __init__(self, **kwargs):
            options = kwargs["http_options"]
            assert options.retry_options.attempts == 1 and options.timeout == 70000
            self.models = self
        def generate_content(self, **kwargs):
            calls.append(1)
            raise errors.ServerError(503, {"error": {"message": "secret-like content"}})
    monkeypatch.setattr(backend.genai, "Client", Client)
    request = backend.AgentRequest(stage="extract", candidate_name="Example scheme", document=DOC)
    with pytest.raises(backend.HTTPException) as caught:
        backend.analyze(request, "test-authorization")
    assert caught.value.headers[ERROR_HEADER] == "transient"
    assert len(calls) == 1


def test_backend_ambiguous_timeout_not_marked_retryable():
    error = backend.provider_error(ReadTimeout("model may have accepted request"))
    assert error.status_code == 502 and error.headers[ERROR_HEADER] == "invalid_response"


def test_process_records_safe_failure_and_keeps_verified_record(monkeypatch):
    def fail(*args, **kwargs):
        raise worker.AgentUnavailable("transient", "verify", 2, 503, 503)
    monkeypatch.setattr(engine, "analyze", fail)
    row = {**CANDIDATE, "classification": "VERIFIED_SCHEME", "last_verified_at": "2026-12-01",
           "benefits": ["Existing verified facts"]}
    candidate, facts, reason, doc, diagnostics = engine.process(row, TODAY, 2)
    assert reason == "provider_unavailable" and diagnostics["provider_failure"]["provider_status"] == 503
    assert "_retry_allowance" not in diagnostics
    after = engine.apply_result(candidate, facts, reason, doc, [], TODAY, "2026-12-27", diagnostics)
    assert after["classification"] == "VERIFIED_SCHEME"
    assert after["last_verified_at"] == row["last_verified_at"]
    assert after["benefits"] == row["benefits"]


def test_retryable_candidate_cooldown_is_one_day_or_longer_hint():
    stamp = (datetime.now(timezone.utc) - timedelta(days=2)).isoformat()
    row = {**CANDIDATE, "analysis": {"last_attempt": stamp, "result": "provider_unavailable",
           "diagnostics": {"provider_failure": {"kind": "transient", "retry_after_seconds": None}}}}
    assert engine.select_queue(FakeDB([row]), 10) == [row]
    row["analysis"]["diagnostics"]["provider_failure"]["retry_after_seconds"] = 3 * 86400
    assert engine.select_queue(FakeDB([row]), 10) == []


def run_fake(monkeypatch, sequence):
    rows = [{**CANDIDATE, "canonical_id": f"DISC-{i}"} for i in range(len(sequence))]
    monkeypatch.setattr(engine, "select_queue", lambda db, limit, diagnostics: rows)
    outcomes = iter(sequence)
    def process(row, today, retry_allowance=None, repair_allowance=0):
        reason, diagnostics = next(outcomes)
        return row, None, reason, None, diagnostics
    class DB(FakeDB):
        def commit(self):
            pass
    monkeypatch.setattr(engine, "process", process)
    monkeypatch.setattr(engine, "persist_records", lambda *args: None)
    return engine.run(DB([]), 100, 60)


def temporary_failure(kind="transient", stop=False):
    return ("provider_unavailable", {"provider_failure": {"kind": kind, "stop_batch": stop}})


def test_isolated_transient_failures_do_not_stop_whole_batch(monkeypatch):
    success = ("insufficient_core_evidence", {})
    report = run_fake(monkeypatch, [temporary_failure(), success] * 3 + [success])
    assert report["processed"] == 7
    assert report["outcomes"]["provider_unavailable"] == 3
    assert report["stop_reason"] == "queue_complete"


def test_three_consecutive_failures_stop_and_preserve_deferred(monkeypatch):
    report = run_fake(monkeypatch, [temporary_failure()] * 5)
    assert report["processed"] == 3 and report["deferred"] == 2
    assert report["stop_reason"] == "consecutive_provider_failures"


def test_quota_stop_and_request_rejected_treated_differently(monkeypatch):
    report = run_fake(monkeypatch, [("agent_request_rejected", {"provider_failure": {
        "kind": "request_rejected", "stop_batch": False}}), temporary_failure("rate_limited", True),
        ("scope_unknown", {})])
    assert report["processed"] == 2 and report["deferred"] == 1
    assert report["stop_reason"] == "provider_rate_limited"
    assert report["outcomes"]["agent_request_rejected"] == 1


def test_source_failure_is_safe_and_distinct():
    failure = worker.source_failure(TimeoutError("sensitive URL"), "https://example.gov.in/page")
    assert failure == {"kind": "timeout", "host": "example.gov.in",
                       "http_status": None, "exception": "TimeoutError"}


def test_total_failure_cap_limits_repeated_intermittent_outage(monkeypatch):
    success = ("scope_unknown", {})
    report = run_fake(monkeypatch, [temporary_failure(), success] * 8)
    assert report["outcomes"]["provider_unavailable"] == 6
    assert report["processed"] == 11
    assert report["stop_reason"] == "total_provider_failures"


def test_recovered_calls_and_retry_budget_reported(monkeypatch):
    diagnostics = {"provider_events": [{"retry_scheduled": True}],
                   "recovered_provider_calls": 1}
    report = run_fake(monkeypatch, [("scope_unknown", diagnostics)] * 25)
    assert report["provider_retries"] == report["provider_calls_recovered"] == 20
    assert report["deferred"] == 5 and report["stop_reason"] == "retry_budget"


def test_candidate_request_rejection_does_not_change_classification():
    record = engine.apply_result(CANDIDATE, None, "agent_request_rejected",
                                 None, [], TODAY, "2026-12-27")
    assert record["classification"] == "DISCOVERY_CANDIDATE"


def test_readiness_failure_still_writes_artifact(monkeypatch, tmp_path):
    out = tmp_path / "autonomous-report.json"
    monkeypatch.setenv("ACTIONS_ID_TOKEN_REQUEST_URL", "test-only")
    monkeypatch.setattr("sys.argv", ["worker", "--out", str(out)])
    def fail():
        raise worker.AgentUnavailable("configuration", "ready", 1, 503)
    monkeypatch.setattr(engine, "verify_access", fail)
    with pytest.raises(SystemExit, match="readiness failed"):
        engine.main()
    report = json.loads(out.read_text())
    assert report["stop_reason"] == "readiness_failed"
    assert report["readiness_failure"]["kind"] == "configuration"
    assert report["published"] == 0


def test_readiness_get_retries_ambiguous_cold_start_only(monkeypatch):
    calls = []
    def ready(*args, **kwargs):
        calls.append((args, kwargs))
        if len(calls) == 1:
            raise worker.AgentUnavailable("transport_unknown", "ready", 1)
        return {"ready": True}
    monkeypatch.setattr(worker, "agent_request", ready)
    monkeypatch.setattr(worker.time, "sleep", lambda _: None)
    worker.verify_access()
    assert len(calls) == 2
    assert all(call[1]["timeout"] == 50 for call in calls)

