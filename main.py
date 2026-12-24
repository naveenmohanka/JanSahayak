
from pydantic import BaseModel, Field, field_validator
from typing import Optional

from fastapi import FastAPI

from app.services.scheme_recommendation import recommend_schemes, get_public_catalogue
from app.schemas.response import SchemeCatalogueResponse
from app.schemas.farmer_profile import FarmerProfile
from app.api.mitra import router as mitra_router


app = FastAPI(
    title="JanSahayak API",
    description="AI-powered Government Scheme Assistance System",
    version="1.0.0"
)

# Register Mitra AI chat API.
app.include_router(mitra_router)


@app.get("/")
def home():
    return {
        "message": "Welcome to JanSahayak!",
        "status": "Backend is running successfully"
    }


@app.get("/health")
def health_check():
    return {
        "status": "healthy",
        "capabilities": ["farmer_profile_v1"]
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
