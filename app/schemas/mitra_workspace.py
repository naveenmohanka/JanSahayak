from typing import Any, Literal
from pydantic import BaseModel, ConfigDict, Field

class Member(BaseModel):
    model_config = ConfigDict(extra="forbid")
    label: str = Field(min_length=1, max_length=40)
    need: str = Field(min_length=2, max_length=200)
    profile: dict[str, Any] = Field(default_factory=dict, max_length=100)

class WorkspaceRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    state: str = Field(min_length=1, max_length=100)
    district: str | None = Field(default=None, max_length=100)
    members: list[Member] = Field(min_length=1, max_length=6)

class ActionCard(BaseModel):
    id: str
    name: str
    outcome: str
    missing: list[str]
    benefits: list[str]
    documents: list[str]
    steps: list[str]
    source: str
    checked: str | None
    window: str
    application: str | None

class MemberPlan(BaseModel):
    label: str
    cards: list[ActionCard]

class WorkspacePlan(BaseModel):
    members: list[MemberPlan]
