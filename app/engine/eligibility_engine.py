
from enum import Enum


class EligibilityStatus(str, Enum):
    MET = "MET"
    UNMET = "UNMET"
    UNKNOWN = "UNKNOWN"


def compare_values(user_value, operator, required_value):
    """Compare a user's information with a scheme condition."""

    if user_value is None or required_value is None:
        return EligibilityStatus.UNKNOWN

    try:
        # Convert numeric values for comparison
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
    """Evaluate all eligibility conditions for a scheme."""

    results = []

    for condition in scheme.eligibility_criteria:

        field = condition.field
        user_value = user_details.get(field)

        status = compare_values(
            user_value,
            condition.operator,
            condition.value
        )

        results.append({
            "field": field,
            "description": condition.description,
            "status": status.value
        })

    # One failed mandatory condition means UNMET.
   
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
        "condition_results": results,
        "final_government_decision": "Not determined"
    }
