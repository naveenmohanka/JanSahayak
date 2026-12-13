
from app.services.scheme_discovery import discover_schemes
from app.engine.eligibility_engine import check_eligibility
from app.schemas.response import SchemeDiscoveryResponse


FINAL_DECISION_MESSAGE = (
    "Final approval is determined by the concerned government "
    "authority, not by JanSahayak."
)


def map_eligibility_status(status):
    """Convert internal eligibility status to the Android API status."""

    if status == "UNMET":
        return "NOT_MET"

    return status


def recommend_schemes(user_details):
    """Discover schemes and return complete recommendation details."""

    schemes = discover_schemes(
        state=user_details.get("state", ""),
        district=user_details.get("district", ""),
        issue=user_details.get("issue", "")
    )

    recommendations = []

    for scheme in schemes:
        eligibility = check_eligibility(scheme, user_details)

        recommendation = {
            "scheme_id": scheme.scheme_id,
            "name": scheme.name,
            "government_level": scheme.government_level,
            "description": scheme.description,
            "benefits": scheme.benefits,
            "issue_categories": scheme.issue_categories,
            "required_documents": scheme.required_documents,
            "official_source": scheme.official_source,
            "last_verified": scheme.last_verified,
            "status": scheme.status,

            "eligibility_status": map_eligibility_status(
                eligibility["eligibility_status"]
            ),

            "condition_results": [
                {
                    "field": condition["field"],
                    "description": condition["description"],
                    "status": map_eligibility_status(
                        condition["status"]
                    )
                }
                for condition in eligibility["condition_results"]
            ],

            "final_government_decision": FINAL_DECISION_MESSAGE
        }

        recommendations.append(recommendation)

    response = SchemeDiscoveryResponse(
        total_schemes_found=len(recommendations),
        recommendations=recommendations
    )

    return response.model_dump(mode="json")
