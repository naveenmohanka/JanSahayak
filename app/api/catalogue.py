"""Backward-compatible normalized catalogue search API."""
from typing import Any, Optional, Literal

from fastapi import APIRouter, Body, HTTPException, Query
from pydantic import BaseModel, Field
from app.services.bihar_discovery import BiharDiscoveryPage, page as bihar_discovery_page
from app.services.profile_recommendations import recommendation_fields, recommend_schemes

from app.schemas.normalized_catalogue import (
    Classification,
    NormalizedSchemePage,
    NormalizedSchemeResponse,
)
from app.services.normalized_catalogue import (
    get_normalized_scheme,
    search_normalized_schemes,
)
from app.services.smart_search import smart_search
from app.services.eligibility_service import evaluate_scheme_eligibility
from app.services.scheme_catalogue import load_bundled_schemes


router = APIRouter(prefix="/v2/schemes", tags=["normalized catalogue"])


@router.get("", response_model=NormalizedSchemePage)
def list_normalized_schemes(
    limit: int = Query(default=50, ge=1, le=100),
    offset: int = Query(default=0, ge=0, le=1_000_000),
    q: Optional[str] = Query(default=None, max_length=200),
    category: Optional[str] = Query(default=None, max_length=80),
    state: Optional[str] = Query(default=None, max_length=100),
    district: Optional[str] = Query(default=None, max_length=100),
    government_level: Optional[str] = Query(default=None, pattern="^(central|state|union_territory|district|unknown)$"),
    classification: Optional[Classification] = None,
    visibility: Literal["current", "open", "research"] = "research",
    mode: Literal["keyword", "smart"] = "keyword",
):
    if mode == "smart" and q and q.strip() and visibility in {"current", "open"} and classification in {None, "VERIFIED_SCHEME"}:
        return smart_search(q.strip(), limit, offset, state, district, category, government_level, visibility)
    return search_normalized_schemes(
        limit=limit,
        offset=offset,
        search=q,
        category=category,
        state=state,
        district=district,
        government_level=government_level,
        classification=classification,
        visibility=visibility,
    )


class RecommendationRequest(BaseModel):
    q: Optional[str] = Field(default=None, max_length=200)
    occupation: Optional[Literal["farmer", "student", "vendor", "artisan", "worker", "entrepreneur"]] = None
    state: Optional[str] = Field(default=None, max_length=100)
    district: Optional[str] = Field(default=None, max_length=100)
    category: Optional[str] = Field(default=None, max_length=80)
    profile: dict[str, Any] = Field(default_factory=dict, max_length=100)


@router.get("/recommendation-fields")
def normalized_recommendation_fields():
    return recommendation_fields()


@router.post("/recommendations")
def normalized_recommendations(request: RecommendationRequest):
    return recommend_schemes(
        request.profile, request.state, request.district, request.category, request.q, request.occupation
    )


@router.get("/bihar-discovery", response_model=BiharDiscoveryPage)
def bihar_discovery(
    limit: int = Query(default=30, ge=1, le=100),
    offset: int = Query(default=0, ge=0, le=1_000_000),
):
    """Discovery leads with official links; inclusion does not confirm eligibility."""
    try:
        return bihar_discovery_page(limit, offset)
    except RuntimeError:
        raise HTTPException(status_code=503, detail="Catalogue unavailable") from None


@router.get("/{canonical_id}", response_model=NormalizedSchemeResponse)
def normalized_scheme_detail(canonical_id: str):
    result = get_normalized_scheme(canonical_id)
    if result is None:
        raise HTTPException(status_code=404, detail="Scheme not found")
    return result


@router.post("/{canonical_id}/eligibility")
def evaluate_catalogue_scheme(canonical_id: str, profile: dict[str, Any] = Body(...)):
    """Evaluate only evidence-backed curated conditions; unknown stays unknown."""
    scheme = next(
        (item for item in load_bundled_schemes() if item.scheme_id == canonical_id),
        None,
    )
    if scheme is None:
        raise HTTPException(status_code=404, detail="Scheme not found")
    return evaluate_scheme_eligibility(scheme, profile)


