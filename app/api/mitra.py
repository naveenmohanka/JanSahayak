
import logging

from fastapi import APIRouter, HTTPException

from app.schemas.mitra_guide import GuideRequest, GuideAnswer
from app.services.mitra_guide import guide, ResultsChanged
from app.schemas.mitra import MitraChatRequest, MitraChatResponse
from app.schemas.mitra_assistant import AssistantTurnRequest, AssistantTurnResponse
from app.services.mitra_assistant_service import interpret_turn
from app.services.mitra_service import (
    MitraUnavailableError,
    chat_with_mitra,
)

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/mitra", tags=["Mitra AI"])


@router.post("/chat", response_model=MitraChatResponse)
def mitra_chat(request: MitraChatRequest):
    try:
        return chat_with_mitra(request)

    except ValueError as error:
        raise HTTPException(
            status_code=404,
            detail=str(error),
        )

    except MitraUnavailableError:
        raise HTTPException(
            status_code=503,
            detail="Mitra is temporarily busy. Please try again shortly.",
        )

    except Exception:
        logger.exception("Mitra chat failed")
        raise HTTPException(
            status_code=502,
            detail="Mitra is temporarily unavailable. Please try again.",
        )


@router.post("/interpret", response_model=AssistantTurnResponse)
def mitra_interpret(request: AssistantTurnRequest):
    """Collect proposed search inputs; never run discovery or submit applications."""
    try:
        return interpret_turn(request)
    except MitraUnavailableError:
        raise HTTPException(status_code=503, detail="Mitra is temporarily busy.")
    except Exception as error:
        # Log only exception class and numeric provider status; never content, keys or user messages.
        code = getattr(error, "code", None)
        logger.warning("Mitra intake unavailable: kind=%s provider_status=%s",
                       type(error).__name__, code if isinstance(code, int) else "none")
        raise HTTPException(status_code=502, detail="Mitra intake is temporarily unavailable.")


@router.post("/guide", response_model=GuideAnswer)
def mitra_guide(request: GuideRequest):
    """Recheck confirmed results and run read-only comparison and guidance tools."""
    try:
        return guide(request)
    except ResultsChanged:
        raise HTTPException(409, "Search results changed. Confirm your search again.") from None

from app.schemas.mitra_workspace import WorkspaceRequest, WorkspacePlan
from app.services.mitra_workspace import build_workspace


@router.post("/workspace", response_model=WorkspacePlan)
def mitra_workspace(request: WorkspaceRequest):
    return build_workspace(request)
