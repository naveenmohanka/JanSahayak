
import logging

from fastapi import APIRouter, HTTPException

from app.schemas.mitra import MitraChatRequest, MitraChatResponse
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
