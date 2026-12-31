"""Versioned API for the Bihar Batch 11 rule-pack pre-screen."""
import os
from typing import Any

from fastapi import APIRouter, Depends, HTTPException, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from fastapi.routing import APIRoute
from pydantic import BaseModel, ConfigDict, Field, StrictBool

from app.services.bihar_eligibility_prescreen import (
    PrescreenInputError,
    evaluate_prescreen,
    get_prescreen_rule,
    list_prescreen_rules,
)


class PrivatePrescreenRoute(APIRoute):
    """Avoid echoing request data in framework validation errors or caching results."""

    def get_route_handler(self):
        handle = super().get_route_handler()

        async def private_handler(request: Request):
            try:
                response = await handle(request)
            except RequestValidationError:
                # FastAPI's default errors include raw input, and sometimes
                # arbitrary user-provided keys/locations. Never expose either.
                response = JSONResponse(
                    status_code=422,
                    content={"detail": "Invalid pre-screen request. Check the questionnaire fields and consent."},
                )
            except HTTPException as exc:
                exc.headers = {**(exc.headers or {}), "Cache-Control": "no-store"}
                raise
            response.headers["Cache-Control"] = "no-store"
            return response

        return private_handler


def require_prescreen_preview():
    """Keep unreviewed government-rule data disabled in production by default."""
    if os.getenv("BIHAR_PRESCREEN_ENABLED", "").strip().lower() != "true":
        raise HTTPException(status_code=503, detail="Eligibility pre-screen is not enabled")


router = APIRouter(
    prefix="/v2/eligibility-prescreen",
    tags=["eligibility pre-screen"],
    route_class=PrivatePrescreenRoute,
    dependencies=[Depends(require_prescreen_preview)],
)


class PrescreenEvaluationRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    profile: dict[str, Any] = Field(default_factory=dict, max_length=40)
    sensitive_data_consent: StrictBool = False


@router.get("/rules")
def get_rules():
    rules = list_prescreen_rules()
    return {"count": len(rules), "rules": rules}


@router.get("/rules/{rule_id}")
def get_rule(rule_id: str):
    result = get_prescreen_rule(rule_id)
    if result is None:
        raise HTTPException(status_code=404, detail="Eligibility rule not found")
    return result


@router.post("/rules/{rule_id}/evaluate")
def post_rule_evaluation(rule_id: str, request: PrescreenEvaluationRequest):
    try:
        result = evaluate_prescreen(
            rule_id, request.profile,
            sensitive_data_consent=request.sensitive_data_consent,
        )
    except PrescreenInputError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    if result is None:
        raise HTTPException(status_code=404, detail="Eligibility rule not found")
    return result
