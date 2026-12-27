"""Stateless follow-ups. The client supplies references, never the facts to display."""
from typing import Annotated, Literal

from pydantic import BaseModel, ConfigDict, Field, StringConstraints, model_validator

from app.schemas.mitra_assistant import DiscoveryDraft

Key = Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=160)]
Tool = Literal["compare", "open", "documents", "steps", "eligibility", "benefits", "deadline"]


class GuideRequest(BaseModel):
    model_config = ConfigDict(extra="forbid", str_strip_whitespace=True)
    draft: DiscoveryDraft
    language: Literal["hi", "en"] = "en"
    action: Tool | Literal["auto"] = "auto"
    message: str = Field(default="", max_length=2000)
    ids: list[Key] = Field(min_length=1, max_length=100)
    focus: list[Key] = Field(default_factory=list, max_length=3)
    selected: list[Key] = Field(default_factory=list, max_length=3)

    @model_validator(mode="after")
    def require_context(self):
        if not all((self.draft.state, self.draft.district, self.draft.issue)):
            raise ValueError("Review location and issue before asking for guidance")
        if self.action == "auto" and not self.message:
            raise ValueError("Enter a question")
        if any(len(set(group)) != len(group) for group in (self.ids, self.focus, self.selected)):
            raise ValueError("Duplicate references")
        if not set(self.focus + self.selected).issubset(self.ids):
            raise ValueError("Use references from the current search")
        return self


class Plan(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)
    tools: list[Tool] = Field(max_length=4)
    numbers: list[int] = Field(max_length=3)
    use_focus: bool = False


class GuideItem(BaseModel):
    id: str
    name: str
    lines: list[str]
    source: str
    verified: str | None
    application: str | None


class GuideAnswer(BaseModel):
    action: str
    reply: str
    items: list[GuideItem] = Field(max_length=3)
    mode: Literal["button", "model", "rules"]
    tools: list[Tool]
