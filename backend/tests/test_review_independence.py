from app.services.scheme_model_config import GEMINI, GROQ, CLOUDFLARE
from app.services.scheme_model_router import ModelRouter
from scripts.ai_route_state import EXTRACT_ROUTES_HEADER, request_headers, route_summary
import json


def test_same_family_prefers_unused_model():
    chosen = []
    result, _ = ModelRouter().run(
        GEMINI, lambda route, timeout: chosen.append(route.id) or {"approved": False},
        stage="verify", extracted_families=["gemini"], extracted_routes=[GEMINI[0].id])
    assert not result["approved"]
    assert chosen == [GEMINI[1].id]


def event(route, stage):
    return {"route": route.id, "family": route.family, "stage": stage, "kind": "ok", "elapsed_ms": 9}


def test_persisted_review_distinguishes_same_model_from_different_family():
    cases = [
        [event(GROQ, "extract"), event(CLOUDFLARE, "verify")],
        [event(GEMINI[0], "extract"), event(GEMINI[0], "verify")],
        [event(GEMINI[0], "extract"), event(GEMINI[1], "verify")],
        [event(GROQ, "extract"), event(GEMINI[1], "verify")],
        [event(GEMINI[1], "verify")],
    ]
    result = route_summary([{"analysis": {"result": "approved", "diagnostics": {"route_events": x}}} for x in cases])
    assert result[CLOUDFLARE.id]["review:same_model_route_or_known_alias"] == 1
    assert result[GEMINI[0].id]["review:same_model_route_or_known_alias"] == 1
    assert result[GEMINI[1].id]["review:same_family_different_route"] == 1
    assert result[GEMINI[1].id]["review:different_known_family"] == 1
    assert result[GEMINI[1].id]["review:no_recorded_model_extraction"] == 1
    assert json.loads(request_headers("verify", {"route_events": cases[0]})[EXTRACT_ROUTES_HEADER]) == [GROQ.id]
