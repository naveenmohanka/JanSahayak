"""Response models for the normalized discovery catalogue."""
from datetime import date, datetime
from typing import Any, Literal, Optional

from pydantic import BaseModel, Field, HttpUrl
from app.schemas.application_lifecycle import ApplicationWindow, ApplicationLifecycle


Classification = Literal[
    "VERIFIED_SCHEME",
    "DISCOVERY_CANDIDATE",
    "BUDGET_PROGRAMME",
    "ADMINISTRATIVE_SERVICE",
    "EXPIRED",
    "NEEDS_REVIEW",
]


class NormalizedSchemeResponse(BaseModel):
    canonical_id: str
    canonical_name: str
    alternate_names: list[str] = Field(default_factory=list)
    classification: Classification
    verification_method: Optional[Literal["AI_SOURCE_CHECKED"]] = None
    government_level: str
    applicable_states: list[str] = Field(default_factory=list)
    applicable_districts: list[str] = Field(default_factory=list)
    geographic_scope_known: bool = False
    ministry: Optional[str] = None
    category: Optional[str] = None
    description: Optional[str] = None
    benefits: list[str] = Field(default_factory=list)
    eligibility_evidence: list[str] = Field(default_factory=list)
    eligibility_conditions: list[dict[str, Any]] = Field(default_factory=list)
    eligibility_rule_groups: list[dict[str, Any]] = Field(default_factory=list)
    required_documents: list[str] = Field(default_factory=list)
    required_document_details: list[dict[str, Any]] = Field(default_factory=list)
    application_steps: list[Any] = Field(default_factory=list)
    official_information_url: Optional[HttpUrl] = None
    official_application_url: Optional[HttpUrl] = None
    application_deadline: Optional[date] = None
    application_window: Optional[ApplicationWindow] = None
    application_lifecycle: ApplicationLifecycle = Field(default_factory=ApplicationLifecycle)
    source_references: list[dict[str, Any]] = Field(default_factory=list)
    last_verified_at: Optional[date] = None
    freshness_at: Optional[str] = None
    version: int = 1


class NormalizedSchemePage(BaseModel):
    total: int
    limit: int
    offset: int
    items: list[NormalizedSchemeResponse]
    search_mode: Optional[Literal["ai_intent", "local_relevance", "hybrid", "hybrid_reranked"]] = None
    search_truncated: bool = False


