
from enum import Enum


class EligibilityStatus(str, Enum):
    MET = "MET"
    UNMET = "UNMET"
    UNKNOWN = "UNKNOWN"


def compare_values(user_value, operator, required_value):
    """Compare user information with a scheme condition."""

    if user_value is None or required_value is None:
        return EligibilityStatus.UNKNOWN

    try:
        actual = float(user_value)
        required = float(required_value)
    except (ValueError, TypeError):
        actual = str(user_value).strip().lower()
        required = str(required_value).strip().lower()

    if operator == "eq":
        result = actual == required
    elif operator == "neq":
        result = actual != required
    elif operator == "lt":
        result = actual < required
    elif operator == "lte":
        result = actual <= required
    elif operator == "gt":
        result = actual > required
    elif operator == "gte":
        result = actual >= required
    else:
        return EligibilityStatus.UNKNOWN

    return (
        EligibilityStatus.MET
        if result
        else EligibilityStatus.UNMET
    )


def check_eligibility(scheme, user_details):
    """Evaluate eligibility without guessing missing information."""

    results = []

    for condition in scheme.eligibility_criteria:

        field = condition.field
        evaluation_mode = getattr(
            condition, "evaluation_mode", "automatic"
        )

        if evaluation_mode != "automatic":
            status = EligibilityStatus.UNKNOWN
        else:
            user_value = user_details.get(field)

            status = compare_values(
                user_value,
                getattr(condition, "operator", None),
                getattr(condition, "value", None)
            )

        results.append({
            "condition_id": getattr(condition, "condition_id", None),
            "field": field,
            "description": condition.description,
            "status": status.value,
            "source_reference_id": getattr(
                condition, "source_reference_id", None
            )
        })

    if not results:
        overall_status = EligibilityStatus.UNKNOWN

    elif any(r["status"] == "UNMET" for r in results):
        overall_status = EligibilityStatus.UNMET

    elif all(r["status"] == "MET" for r in results):
        overall_status = EligibilityStatus.MET

    else:
        overall_status = EligibilityStatus.UNKNOWN

    return {
        "scheme_name": scheme.name,
        "eligibility_status": overall_status.value,
        "condition_results": results
    }
