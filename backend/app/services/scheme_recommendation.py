
from app.services.scheme_discovery import (
    discover_schemes,
    discover_excluded_schemes,
)
from app.services.eligibility_service import evaluate_scheme_eligibility
from app.engine.availability_engine import check_availability
from app.schemas.response import SchemeDiscoveryResponse, SchemeCatalogueResponse
from app.services.scheme_catalogue import load_schemes
from app.schemas.scheme import SchemeStatus
from app.engine.application_lifecycle import for_scheme, india_today


FINAL_DECISION_MESSAGE = (
    "Final approval is determined by the concerned government "
    "authority, not by JanSahayak."
)


def map_eligibility_status(status):
    if status == "UNMET":
        return "NOT_MET"
    return status


def format_model_items(items):
    """Serialize Pydantic models or dictionaries for the API."""

    formatted = []

    for item in items or []:
        if isinstance(item, dict):
            formatted.append(item)
        elif hasattr(item, "model_dump"):
            formatted.append(item.model_dump(mode="json"))
        else:
            formatted.append(item)

    return formatted


def format_document_details(documents):
    """Convert structured document details into API-compatible dictionaries."""

    formatted = []

    for document in documents:
        if isinstance(document, dict):
            formatted.append(document)
        else:
            formatted.append({
                "document_id": document.document_id,
                "name": document.name,
                "description": getattr(document, "description", None),
                "mandatory": getattr(document, "mandatory", None),
                "applicability": getattr(document, "applicability", None),
                "source_reference_id": getattr(
                    document, "source_reference_id", None
                ),
            })

    return formatted


def format_eligibility_criteria(criteria):
    """Convert eligibility conditions into API-compatible dictionaries."""

    formatted = []

    for condition in criteria:
        if isinstance(condition, dict):
            formatted.append(condition)
        else:
            formatted.append({
                "condition_id": getattr(condition, "condition_id", None),
                "field": condition.field,
                "operator": getattr(condition, "operator", None),
                "value": getattr(condition, "value", None),
                "description": condition.description,
                "evaluation_mode": getattr(
                    condition, "evaluation_mode", "automatic"
                ),
                "source_reference_id": getattr(
                    condition, "source_reference_id", None
                ),
            })

    return formatted


def build_recommendation(scheme, user_details):
    """Build one complete scheme recommendation."""

    eligibility = evaluate_scheme_eligibility(scheme, user_details)
    availability = check_availability(scheme, user_details)

    return {
        # Existing Android-compatible API fields
        "scheme_id": scheme.scheme_id,
        "name": scheme.name,
        "government_level": scheme.government_level,
        "description": scheme.description,
        "benefits": scheme.benefits,
        "issue_categories": scheme.issue_categories,
        "category": getattr(scheme, "category", None),

        # Preserve List<String> compatibility
        "required_documents": scheme.required_documents,

        "official_source": scheme.official_source,
        "last_verified": scheme.last_verified,
        "status": scheme.status,
        "application_lifecycle": for_scheme(scheme),

        "eligibility_status": map_eligibility_status(
            eligibility["eligibility_status"]
        ),

        "condition_results": [
            {
                "field": condition["field"],
                "description": condition["description"],
                "status": map_eligibility_status(condition["status"]),
                "condition_id": condition.get("condition_id"),
                "source_reference_id": condition.get(
                    "source_reference_id"
                ),
            }
            for condition in eligibility["condition_results"]
        ],

        "eligibility_group_results": [
            {
                "group_id": group["group_id"],
                "rule_type": group["rule_type"],
                "operator": group["operator"],
                "status": map_eligibility_status(group["status"]),
            }
            for group in eligibility["eligibility_group_results"]
        ],

        "missing_information": eligibility["missing_information"],

        "final_government_decision": FINAL_DECISION_MESSAGE,

        # Structured document information
        "required_document_details": format_document_details(
            getattr(scheme, "required_document_details", [])
        ),

        # Scheme information
        "applicable_states": getattr(scheme, "applicable_states", []),
        "applicable_districts": getattr(
            scheme, "applicable_districts", None
        ),
        "eligibility_criteria": format_eligibility_criteria(
            getattr(scheme, "eligibility_criteria", [])
        ),
        "eligibility_rule_groups": format_model_items(
            getattr(scheme, "eligibility_rule_groups", [])
        ),
        "availability_records": format_model_items(
            getattr(scheme, "availability_records", [])
        ),

        "application_url": getattr(scheme, "application_url", None),
        "online_application_steps": getattr(
            scheme, "online_application_steps", []
        ),
        "offline_application_steps": getattr(
            scheme, "offline_application_steps", []
        ),
        "department_name": getattr(scheme, "department_name", None),
        "office_details": getattr(scheme, "office_details", None),
        "contact_details": getattr(scheme, "contact_details", None),
        "source_references": getattr(
            scheme, "source_references", []
        ),

        # Explicit availability caveat
        "availability_note": getattr(scheme, "availability_note", None),
        "availability_status": availability["availability_status"],
        "availability_match_note": availability["availability_match_note"],
    }


def recommend_schemes(user_details):
    """Return active recommendations and matching excluded schemes."""

    state = user_details.get("state", "")
    district = user_details.get("district", "")
    issue = user_details.get("issue", "")

    schemes = discover_schemes(
        state=state,
        district=district,
        issue=issue,
    )

    excluded_schemes = discover_excluded_schemes(
        state=state,
        district=district,
        issue=issue,
    )

    recommendations = [
        build_recommendation(scheme, user_details)
        for scheme in schemes
    ]

    excluded = []

    for scheme in excluded_schemes:
        status = getattr(scheme.status, "value", scheme.status)

        lifecycle_status = for_scheme(scheme).status
        if lifecycle_status in {"ARCHIVED", "RECENTLY_CLOSED", "UPCOMING"} and status == "active":
            reason = "The recorded application window is not currently open."
        elif status == "under_review":
            reason = (
                "This scheme is under review and is not currently "
                "included in active recommendations."
            )
        else:
            reason = (
                "This scheme is inactive and is not currently "
                "included in active recommendations."
            )

        excluded.append({
            "scheme_id": scheme.scheme_id,
            "name": scheme.name,
            "status": scheme.status,
            "exclusion_reason": reason,
            "official_source": scheme.official_source,
            "last_verified": scheme.last_verified,
        })

    response = SchemeDiscoveryResponse(
        total_schemes_found=len(recommendations),
        recommendations=recommendations,
        excluded_schemes=excluded,
    )

    return response.model_dump(mode="json")


def get_public_catalogue():
    """Return active public scheme metadata without assessing any individual."""
    entries = []
    today = india_today()
    for scheme in sorted(load_schemes(), key=lambda item: item.name.casefold()):
        if scheme.status != SchemeStatus.ACTIVE or for_scheme(scheme, today).status == "ARCHIVED":
            continue
        item = build_recommendation(scheme, {})
        # A catalogue entry is not a result for an individual or a region.
        item.update(
            eligibility_status="UNKNOWN",
            condition_results=[],
            eligibility_group_results=[],
            missing_information=[],
            availability_status="UNKNOWN",
            availability_match_note=None,
        )
        entries.append(item)
    return SchemeCatalogueResponse(total_schemes=len(entries), schemes=entries)
