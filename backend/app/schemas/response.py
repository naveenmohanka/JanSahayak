
from datetime import date
from typing import Optional, Literal

from pydantic import BaseModel, Field, HttpUrl

from app.schemas.application_lifecycle import ApplicationLifecycle
from app.schemas.scheme import (
    SchemeLevel,
    SchemeStatus,
    EligibilityCondition,
    EligibilityRuleGroup,
    RequiredDocument,
    ApplicationStep,
    SourceReference,
    SchemeAvailability,
    OfficeDetails,
    ContactDetails,
)


class ConditionResult(BaseModel):
    field: str
    description: str
    status: Literal["MET", "NOT_MET", "UNKNOWN"]
    condition_id: Optional[str] = None
    source_reference_id: Optional[str] = None


class EligibilityGroupResult(BaseModel):
    group_id: str
    rule_type: Literal["inclusion", "exclusion", "informational"]
    operator: Literal["all", "any"]
    status: Literal["MET", "NOT_MET", "UNKNOWN"]


class SchemeRecommendationResponse(BaseModel):
    scheme_id: str
    name: str
    government_level: SchemeLevel
    description: str
    benefits: list[str]
    issue_categories: list[str]

    category: Optional[str] = None

    required_documents: list[str] = Field(default_factory=list)

    official_source: HttpUrl
    last_verified: Optional[date] = None
    status: SchemeStatus

    eligibility_status: Literal["MET", "NOT_MET", "UNKNOWN"]
    condition_results: list[ConditionResult]
    eligibility_group_results: list[EligibilityGroupResult] = Field(
        default_factory=list
    )
    missing_information: list[str] = Field(default_factory=list)
    final_government_decision: str

    required_document_details: list[RequiredDocument] = Field(
        default_factory=list
    )

    applicable_states: list[str] = Field(default_factory=list)
    applicable_districts: Optional[list[str]] = None

    eligibility_criteria: list[EligibilityCondition] = Field(
        default_factory=list
    )
    eligibility_rule_groups: list[EligibilityRuleGroup] = Field(
        default_factory=list
    )

    availability_records: list[SchemeAvailability] = Field(
        default_factory=list
    )

    application_lifecycle: ApplicationLifecycle = Field(default_factory=ApplicationLifecycle)

    availability_note: Optional[str] = None

    availability_status: Literal[
        "AVAILABLE", "UNAVAILABLE", "UNKNOWN"
    ] = "UNKNOWN"

    availability_match_note: Optional[str] = None

    application_url: Optional[HttpUrl] = None

    online_application_steps: list[ApplicationStep] = Field(
        default_factory=list
    )
    offline_application_steps: list[ApplicationStep] = Field(
        default_factory=list
    )

    department_name: Optional[str] = None
    office_details: Optional[OfficeDetails] = None
    contact_details: Optional[ContactDetails] = None

    source_references: list[SourceReference] = Field(default_factory=list)


class ExcludedSchemeResponse(BaseModel):
    scheme_id: str
    name: str
    status: SchemeStatus
    exclusion_reason: str
    official_source: HttpUrl
    last_verified: Optional[date] = None


class SchemeDiscoveryResponse(BaseModel):
    total_schemes_found: int
    recommendations: list[SchemeRecommendationResponse]
    excluded_schemes: list[ExcludedSchemeResponse] = Field(
        default_factory=list
    )


class SchemeCatalogueResponse(BaseModel):
    """Public catalogue only, not a personalized eligibility result."""
    total_schemes: int
    schemes: list[SchemeRecommendationResponse]
