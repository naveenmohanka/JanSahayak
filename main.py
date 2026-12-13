from pydantic import BaseModel
from typing import Optional
from app.services.scheme_recommendation import recommend_schemes
from fastapi import FastAPI

app = FastAPI(
    title="JanSahayak API",
    description="AI-powered Government Scheme Assistance System",
    version="1.0.0"
)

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
    income: Optional[float] = None
    occupation: Optional[str] = None


@app.post("/discover-schemes")
def discover_user_schemes(user: UserDetails):
    user_data = user.model_dump()

    return recommend_schemes(user_data)
