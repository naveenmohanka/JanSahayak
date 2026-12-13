from datetime import date
from enum import Enum
from typing import Literal

from pydantic import BaseModel, HttpUrl

from app.schemas.scheme import SchemeLevel, SchemeStatus


class EligibilityResultStatus(str, Enum):
    MET = "MET"
    NOT_MET = "NOT_MET"
    UNKNOWN = "UNKNOWN"


class ConditionResult(BaseModel):
    field: str
    description: str
    status: EligibilityResultStatus


class SchemeRecommendationResponse(BaseModel):
    scheme_id: str
    name: str
    government_level: SchemeLevel
    description: str
    benefits: list[str]
    issue_categories: list[str]
    required_documents: list[str]
    official_source: HttpUrl
    last_verified: date
    status: SchemeStatus

    eligibility_status: EligibilityResultStatus
    condition_results: list[ConditionResult]

    final_government_decision: Literal[
        "Final approval is determined by the concerned government authority, not by JanSahayak."
    ]


class SchemeDiscoveryResponse(BaseModel):
    total_schemes_found: int
    recommendations: list[SchemeRecommendationResponse]
