from typing import Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator

from app.schemas.mitra import ChatMessage


class DiscoveryDraft(BaseModel):
    """Proposed inputs only. The client must review before discovery."""
    model_config = ConfigDict(extra="forbid")

    state: str | None = Field(default=None, max_length=100)
    district: str | None = Field(default=None, max_length=100)
    issue: str | None = Field(default=None, max_length=100)
    panchayat: str | None = Field(default=None, max_length=100)
    income: float | None = Field(default=None, ge=0, le=1e15, allow_inf_nan=False)
    occupation: str | None = Field(default=None, max_length=100)

    @field_validator("state", "district", "issue", "panchayat", "occupation")
    @classmethod
    def trim_text(cls, value: str | None):
        return value.strip() or None if value is not None else None


class AssistantTurnRequest(BaseModel):
    message: str = Field(min_length=1, max_length=2000)
    draft: DiscoveryDraft = Field(default_factory=DiscoveryDraft)
    language: Literal["en", "hi"] = "en"
    history: list[ChatMessage] = Field(default_factory=list, max_length=10)


class DraftExtraction(BaseModel):
    """Constrained output; no model-generated scheme results or response text."""
    model_config = ConfigDict(extra="forbid")
    patch: DiscoveryDraft = Field(default_factory=DiscoveryDraft)
    clear: list[Literal["state", "district", "issue", "panchayat", "income", "occupation"]] = Field(
        default_factory=list, max_length=6
    )


class AssistantTurnResponse(BaseModel):
    draft: DiscoveryDraft
    next_field: Literal["issue", "state", "district", "review"]
    reply: str
