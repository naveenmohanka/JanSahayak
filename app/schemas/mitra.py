
from typing import Literal

from pydantic import BaseModel, Field

from app.schemas.farmer_profile import FarmerProfile


class ChatMessage(BaseModel):
    role: Literal["user", "assistant"]
    content: str = Field(min_length=1, max_length=3000)


class MitraChatRequest(BaseModel):
    state: str
    district: str
    issue: str
    scheme_id: str

    panchayat: str | None = None
    income: float | None = Field(default=None, ge=0)
    occupation: str | None = None

    # Optional farmer profile; old requests remain compatible.
    farmer_profile: FarmerProfile | None = None

    message: str = Field(min_length=1, max_length=2000)
    history: list[ChatMessage] = Field(
        default_factory=list,
        max_length=10,
    )


class MitraSource(BaseModel):
    url: str
    label: str
    verified_on: str | None = None


class MitraChatResponse(BaseModel):
    reply: str
    scheme_id: str
    scheme_name: str
    language: str
    sources: list[MitraSource] = Field(default_factory=list)
