import json

import httpx
import pytest

from app.services import scheme_model_adapters as adapters
from app.services.scheme_model_config import GROQ, GEMINI, CLOUDFLARE
from app.services.scheme_model_router import ModelRouter, RouterFailure, RouteFailure
from app.services.scheme_source_context import bounded_context
from scripts.ai_route_state import ROUTE_HEADER, compact, observe_route


def error_response(code, kind="invalid_request_error"):
    return httpx.Response(400, json={"error": {"code": code, "type": kind,
                          "failed_generation": "private content", "message": "private error"}})


@pytest.mark.parametrize("code", ["json_validate_failed", "context_length_exceeded"])
def test_only_extraction_can_switch_after_known_groq_error(monkeypatch, code):
    calls = []
    class Client:
        def __init__(self, **kwargs):
            pass
        def __enter__(self):
            return self
        def __exit__(self, *args):
            pass
        def post(self, *args, **kwargs):
            return error_response(code)
    monkeypatch.setattr(adapters.httpx, "Client", Client)
    monkeypatch.setenv("GROQ_API_KEY", "fixture")
    def invoke(route, timeout):
        calls.append(route)
        if route == GROQ:
            return adapters.compatible_call(route, "system", "{}", "extract", timeout)
        return {"kind": "unknown"}
    result, metadata = ModelRouter().run([GROQ, CLOUDFLARE, GEMINI[1]], invoke, stage="extract")
    assert calls == [GROQ, GEMINI[1]] and result == {"kind": "unknown"}
    diag = {}
    observe_route({ROUTE_HEADER: compact(metadata)}, "extract", diag)
    assert [e["kind"] for e in diag["route_events"]] == [code, "ok"]
    assert "private" not in compact(metadata)
    assert metadata["cooldowns"] == {}
    calls.clear()
    with pytest.raises(RouterFailure):
        ModelRouter().run([GROQ, GEMINI[1]], invoke, stage="verify")
    assert calls == [GROQ]


@pytest.mark.parametrize("response", [
    error_response("blocked"), error_response("json_validate_failed", "policy_error"),
    httpx.Response(400, text="json_validate_failed"), httpx.Response(400, json=[]),
    httpx.Response(400, json={"error": None}), httpx.Response(400, text="a" * 200001),
    httpx.Response(403, json={"error": {"code": "context_length_exceeded"}}),
])
def test_unknown_or_policy_errors_stay_closed(response):
    assert adapters.groq_extraction_error(response) is None


def test_no_replay_for_generic_400_or_review_rejection():
    calls = []
    def reject(route, _):
        calls.append(route)
        raise RouteFailure("request_rejected", 400)
    with pytest.raises(RouterFailure):
        ModelRouter().run([GROQ, GEMINI[1]], reject, stage="extract")
    assert calls == [GROQ]
    verdict, meta = ModelRouter().run([GROQ, GEMINI[1]], lambda *_: {"approved": False}, stage="verify")
    assert verdict == {"approved": False} and len(meta["attempts"]) == 1


def test_recovery_obeys_cooldowns_and_never_calls_an_unconfigured_route():
    def reject(route, _):
        assert route == GROQ
        raise RouteFailure("request_rejected", 400, technical_code="json_validate_failed")
    for routes in ([GROQ], [GROQ, CLOUDFLARE], [GROQ, GEMINI[1]]):
        with pytest.raises(RouterFailure) as error:
            ModelRouter().run(routes, reject, stage="extract", clock=lambda: 1000,
                              incoming={GEMINI[1].id: 1080})
        assert error.value.failure.kind == "request_rejected"


def test_recovery_bounded_to_one_alternate_extraction():
    calls = []
    def invoke(route, _):
        calls.append(route)
        if route == GROQ:
            raise RouteFailure("request_rejected", 400, technical_code="json_validate_failed")
        raise RouteFailure("transient", 503, 90)
    with pytest.raises(RouterFailure) as error:
        ModelRouter().run([GROQ, *GEMINI], invoke, stage="extract")
    assert calls == [GROQ, GEMINI[0]]
    assert error.value.failure.kind == "transient"


def test_targeted_repair_prioritizes_the_original_missing_clause():
    step = "Submit the application to the head teacher before registration."
    doc = {"text": "Student Grant. " + "Scholarship benefit for eligible students. " * 150 + step,
           "validation_feedback": {"missing_core": ["application_steps"]}}
    payload = json.dumps({"candidate_name": "Student Grant", "document": doc})
    system, encoded = bounded_context("system", payload, "extract", 720)
    assert step in json.loads(encoded)["document"]["text"]
    assert len((system + encoded).encode()) <= 720
