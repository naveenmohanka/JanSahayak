from pydantic import BaseModel, Field, field_validator
from typing import Optional
from app.services.scheme_recommendation import recommend_schemes
from fastapi import FastAPI
from app.api.mitra import router as mitra_router

app = FastAPI(
    title="JanSahayak API",
    description="AI-powered Government Scheme Assistance System",
    version="1.0.0"
)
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
        "status": "healthy"
    }


class UserDetails(BaseModel):
    state: str
    district: str
    panchayat: Optional[str] = None
    issue: str
    income: Optional[float] = Field(default=None, ge=0)
    occupation: Optional[str] = None

    @field_validator("state", "district", "issue")
    @classmethod
    def validate_required_text(cls, value: str) -> str:
        value = value.strip()

        if not value:
            raise ValueError("This field cannot be blank.")

        return value



@app.post("/discover-schemes")
def discover_user_schemes(user: UserDetails):
    user_data = user.model_dump()

    return recommend_schemes(user_data)
