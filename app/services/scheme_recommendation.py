
from app.services.scheme_discovery import discover_schemes
from app.engine.eligibility_engine import check_eligibility


def recommend_schemes(user_details):
    """Discover relevant schemes and evaluate their eligibility."""

    schemes = discover_schemes(
        state=user_details.get("state", ""),
        district=user_details.get("district", ""),
        issue=user_details.get("issue", "")
    )

    recommendations = []

    for scheme in schemes:
        result = check_eligibility(scheme, user_details)

        recommendations.append(result)

    return {
        "total_schemes_found": len(recommendations),
        "recommendations": recommendations
    }
