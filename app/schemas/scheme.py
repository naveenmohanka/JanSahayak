
from datetime import date
from enum import Enum
from typing import Any, Literal, Optional

from pydantic import BaseModel, Field, HttpUrl


class SchemeLevel(str, Enum):
    CENTRAL = "central"
    STATE = "state"


class SchemeStatus(str, Enum):
    ACTIVE = "active"
    INACTIVE = "inactive"
    UNDER_REVIEW = "under_review"


class EligibilityCondition(BaseModel):
    condition_id: Optional[str] = None
    field: str
    operator: Optional[str] = None
    value: Optional[Any] = None
    description: str
    evaluation_mode: Literal[
        "automatic", "manual", "informational"
    ] = "automatic"
    source_reference_id: Optional[str] = None


class RequiredDocument(BaseModel):
    document_id: str
    name: str
    description: Optional[str] = None
    mandatory: Optional[bool] = None
    applicability: Optional[str] = None
    source_reference_id: Optional[str] = None


class ApplicationStep(BaseModel):
    step_id: str
    step_number: int
    title: str
    description: str
    url: Optional[HttpUrl] = None
    source_reference_id: Optional[str] = None


class SourceReference(BaseModel):
    source_id: str
    field: str
    source_name: str
    url: HttpUrl
    verified_on: date


class OfficeDetails(BaseModel):
    office_name: Optional[str] = None
    address: Optional[str] = None
    state: Optional[str] = None
    district: Optional[str] = None


class ContactDetails(BaseModel):
    phone: Optional[str] = None
    email: Optional[str] = None
    website: Optional[HttpUrl] = None


class Scheme(BaseModel):
    scheme_id: str
    name: str
    government_level: SchemeLevel
    applicable_states: list[str]
    applicable_districts: Optional[list[str]] = None
    issue_categories: list[str]
    description: str
    benefits: list[str]

    eligibility_criteria: list[EligibilityCondition] = Field(
        default_factory=list
    )

    # Preserve Android's existing List<String> contract.
    required_documents: list[str] = Field(default_factory=list)

    # Store structured document information separately.
    required_document_details: list[RequiredDocument] = Field(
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

    availability_note: Optional[str] = None

    official_source: HttpUrl
    source_references: list[SourceReference] = Field(default_factory=list)
    last_verified: Optional[date] = None
    status: SchemeStatus
