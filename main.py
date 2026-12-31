
import os
import re

from pydantic import BaseModel, Field, field_validator
from typing import Optional

from fastapi import FastAPI

from app.services.scheme_recommendation import recommend_schemes, get_public_catalogue
from app.schemas.response import SchemeCatalogueResponse
from app.schemas.farmer_profile import FarmerProfile
from app.api.mitra import router as mitra_router
from app.api.demo_otp import router as demo_otp_router
from app.api.catalogue import router as catalogue_router
from app.api.scheme_agent import router as scheme_agent_router
from app.api.bihar_eligibility_prescreen import router as bihar_eligibility_prescreen_router


app = FastAPI(
    title="JanSahayak API",
    description="AI-powered Government Scheme Assistance System",
    version="1.0.0"
)

# Register Mitra AI chat API.
app.include_router(mitra_router)
app.include_router(demo_otp_router)
app.include_router(catalogue_router)
app.include_router(scheme_agent_router)
app.include_router(bihar_eligibility_prescreen_router)


@app.get("/")
def home():
    return {
        "message": "Welcome to JanSahayak!",
        "status": "Backend is running successfully"
    }


@app.get("/health")
def health_check():
    # The repository is public. Return only a valid, public commit identifier;
    # never expose other environment variables or credentials.
    revision = os.getenv("RENDER_GIT_COMMIT", "").strip().lower()
    return {
        "status": "healthy",
        "capabilities": ["farmer_profile_v1", "mitra_intake_v1", "application_lifecycle_v1", "autonomous_scheme_agent_v1", "smart_scheme_retrieval_v1", "mitra_evidence_rag_v1", "mitra_guide_v1"],
        "revision": revision if re.fullmatch(r"[0-9a-f]{40}", revision) else None
    }


class UserDetails(BaseModel):
    state: str
    district: str
    panchayat: Optional[str] = None
    issue: str
    income: Optional[float] = Field(default=None, ge=0)
    occupation: Optional[str] = None

    # Optional farmer-specific information.
    # Existing Android requests can omit this field.
    farmer_profile: Optional[FarmerProfile] = None

    @field_validator("state", "district", "issue")
    @classmethod
    def validate_required_text(cls, value: str) -> str:
        value = value.strip()

        if not value:
            raise ValueError("This field cannot be blank.")

        return value


@app.post("/discover-schemes")
def discover_user_schemes(user: UserDetails):
    user_data = user.model_dump(exclude={"farmer_profile"})

    if user.farmer_profile is not None:
        farmer_data = user.farmer_profile.model_dump(
            exclude={"state", "district"}
        )

        # Preserve top-level state and district.
        # Keep None values so missing eligibility information
        # remains UNKNOWN rather than being treated as False.
        user_data.update(farmer_data)

    response = recommend_schemes(user_data)
    response["farmer_profile_processed"] = user.farmer_profile is not None
    return response


@app.get("/catalogue", response_model=SchemeCatalogueResponse)
def public_catalogue():
    """Browse active government schemes without submitting a personal profile."""
    return get_public_catalogue()


