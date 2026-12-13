
from pydantic import BaseModel, HttpUrl
from typing import Optional, List
from datetime import date
from enum import Enum


class SchemeLevel(str, Enum):
    CENTRAL = "central"
    STATE = "state"


class SchemeStatus(str, Enum):
    ACTIVE = "active"
    INACTIVE = "inactive"
    UNDER_REVIEW = "under_review"


class EligibilityCondition(BaseModel):
    field: str
    operator: str
    value: Optional[str] = None
    description: str


class Scheme(BaseModel):
    scheme_id: str
    name: str
    government_level: SchemeLevel

    applicable_states: List[str]
    applicable_districts: Optional[List[str]] = None

    issue_categories: List[str]
    description: str
    benefits: List[str]

    eligibility_criteria: List[EligibilityCondition]
    required_documents: List[str]

    official_source: HttpUrl
    last_verified: date
    status: SchemeStatus
