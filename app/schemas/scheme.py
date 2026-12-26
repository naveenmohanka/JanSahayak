
from datetime import date
from enum import Enum
from typing import Any, Literal, Optional

from pydantic import BaseModel, Field, HttpUrl
from app.schemas.application_lifecycle import ApplicationWindow


class SchemeLevel(str, Enum):
    CENTRAL = "central"
    STATE = "state"
    DISTRICT = "district"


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

    rule_type: Literal[
        "inclusion", "exclusion", "informational"
    ] = "inclusion"

    source_reference_id: Optional[str] = None


class EligibilityRuleGroup(BaseModel):
    group_id: str

    rule_type: Literal[
        "inclusion", "exclusion", "informational"
    ] = "inclusion"

    operator: Literal["all", "any"] = "all"

    description: Optional[str] = None

    conditions: list[EligibilityCondition] = Field(
        default_factory=list
    )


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

    applicable_states: Optional[list[str]] = None
    applicable_districts: Optional[list[str]] = None
    applicable_period: Optional[str] = None


class SchemeAvailability(BaseModel):
    state: Optional[str] = None
    district: Optional[str] = None
    insurance_unit: Optional[str] = None

    crop: Optional[str] = None
    season: Optional[str] = None
    crop_year: Optional[str] = None

    status: Literal[
        "available", "unavailable", "unknown"
    ] = "unknown"

    notification_reference_id: Optional[str] = None
    verified_on: Optional[date] = None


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

    # Standardized primary category; issue_categories remains
    # unchanged for backward compatibility.
    category: Optional[str] = None
    issue_categories: list[str]

    description: str
    benefits: list[str]

    # Legacy flat eligibility conditions.
    eligibility_criteria: list[EligibilityCondition] = Field(
        default_factory=list
    )

    # New grouped rules support ALL/ANY and exclusions.
    eligibility_rule_groups: list[EligibilityRuleGroup] = Field(
        default_factory=list
    )

    # Preserve Android's existing List<String> contract.
    required_documents: list[str] = Field(default_factory=list)

    # Structured document information.
    required_document_details: list[RequiredDocument] = Field(
        default_factory=list
    )

    application_url: Optional[HttpUrl] = None
    # Only source-reviewed, explicit application-window evidence belongs here.
    application_window: Optional[ApplicationWindow] = None

    online_application_steps: list[ApplicationStep] = Field(
        default_factory=list
    )

    offline_application_steps: list[ApplicationStep] = Field(
        default_factory=list
    )

    department_name: Optional[str] = None
    office_details: Optional[OfficeDetails] = None
    contact_details: Optional[ContactDetails] = None

    # Human-readable availability explanation.
    availability_note: Optional[str] = None

    # Structured availability, independent of eligibility.
    availability_records: list[SchemeAvailability] = Field(
        default_factory=list
    )

    official_source: HttpUrl

    source_references: list[SourceReference] = Field(
        default_factory=list
    )

    last_verified: Optional[date] = None

    status: SchemeStatus
