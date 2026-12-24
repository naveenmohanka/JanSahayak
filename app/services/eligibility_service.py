from typing import Any, Mapping

from app.engine.eligibility_engine import check_eligibility
from app.schemas.scheme import Scheme


def normalize_farmer_context(farmer_context: Mapping[str, Any]) -> dict[str, Any]:
    """
    Normalize farmer input without inventing answers.

    String values are stripped; blank strings become None. Non-string
    values, including False and 0, are preserved. Missing fields stay absent.
    """
    if hasattr(farmer_context, "model_dump"):
        farmer_context = farmer_context.model_dump()

    if not isinstance(farmer_context, Mapping):
        raise TypeError("farmer_context must be a mapping or Pydantic model")

    normalized = {}
    for field, value in farmer_context.items():
        if isinstance(value, str):
            value = value.strip()
            if not value:
                value = None
        normalized[field] = value

    return normalized


def _iter_eligibility_conditions(scheme):
    """Yield legacy and grouped eligibility conditions."""
    yield from (getattr(scheme, "eligibility_criteria", None) or [])

    for group in (getattr(scheme, "eligibility_rule_groups", None) or []):
        yield from (getattr(group, "conditions", None) or [])


def evaluate_scheme_eligibility(
    scheme: Scheme,
    farmer_context: Mapping[str, Any],
) -> dict:
    """
    Evaluate one scheme using the existing tri-state eligibility engine.

    Returns engine statuses unchanged (MET / UNMET / UNKNOWN), the
    condition and group results, and fields that are absent from the
    farmer context but used by automatic eligibility conditions.
    """
    normalized_context = normalize_farmer_context(farmer_context)
    evaluation = check_eligibility(scheme, normalized_context)

    missing_information = []
    for condition in _iter_eligibility_conditions(scheme):
        evaluation_mode = getattr(condition, "evaluation_mode", "automatic")
        rule_type = getattr(condition, "rule_type", "inclusion")
        field = getattr(condition, "field", None)

        if (
            evaluation_mode == "automatic"
            and rule_type != "informational"
            and field
            and getattr(condition, "value", None) is not None
            and normalized_context.get(field) is None
            and field not in missing_information
        ):
            missing_information.append(field)

    return {
        "eligibility_status": evaluation["eligibility_status"],
        "condition_results": evaluation["condition_results"],
        "eligibility_group_results": evaluation["group_results"],
        "missing_information": missing_information,
    }
