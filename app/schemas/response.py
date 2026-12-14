
from datetime import date
from typing import Optional, Literal

from pydantic import BaseModel, Field, HttpUrl

from app.schemas.scheme import (
    SchemeLevel,
    SchemeStatus,
    EligibilityCondition,
    RequiredDocument,
    ApplicationStep,
    SourceReference,
    OfficeDetails,
    ContactDetails,
)


class ConditionResult(BaseModel):
    field: str
    description: str
    status: Literal["MET", "NOT_MET", "UNKNOWN"]
    condition_id: Optional[str] = None
    source_reference_id: Optional[str] = None


class SchemeRecommendationResponse(BaseModel):
    # Existing Android-compatible response fields
    scheme_id: str
    name: str
    government_level: SchemeLevel
    description: str
    benefits: list[str]
    issue_categories: list[str]

    # Preserve the original List<String> contract
    required_documents: list[str] = Field(default_factory=list)

    official_source: HttpUrl
    last_verified: Optional[date] = None
    status: SchemeStatus
    eligibility_status: Literal["MET", "NOT_MET", "UNKNOWN"]
    condition_results: list[ConditionResult]
    final_government_decision: str

    # New structured document details
    required_document_details: list[RequiredDocument] = Field(
        default_factory=list
    )

    # Additional scheme information
    applicable_states: list[str] = Field(default_factory=list)
    applicable_districts: Optional[list[str]] = None
    eligibility_criteria: list[EligibilityCondition] = Field(
        default_factory=list
    )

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

    # Explicit availability limitation, if applicable
    availability_note: Optional[str] = None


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
