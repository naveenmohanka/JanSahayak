
from enum import Enum


class EligibilityStatus(str, Enum):
    MET = "MET"
    UNMET = "UNMET"
    UNKNOWN = "UNKNOWN"


def compare_values(user_value, operator, required_value):
    """Compare user information with a scheme condition."""

    if user_value is None or required_value is None:
        return EligibilityStatus.UNKNOWN

    # Handle booleans separately because bool is a subclass of int in Python.
    if isinstance(user_value, bool) or isinstance(required_value, bool):
        if not (
            isinstance(user_value, bool)
            and isinstance(required_value, bool)
        ):
            return EligibilityStatus.UNKNOWN

        if operator == "eq":
            result = user_value == required_value
        elif operator == "neq":
            result = user_value != required_value
        else:
            return EligibilityStatus.UNKNOWN

        return (
            EligibilityStatus.MET
            if result
            else EligibilityStatus.UNMET
        )

    try:
        actual = float(user_value)
        required = float(required_value)
    except (ValueError, TypeError):
        actual = str(user_value).strip().lower()
        required = str(required_value).strip().lower()

    try:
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
    except TypeError:
        return EligibilityStatus.UNKNOWN

    return (
        EligibilityStatus.MET
        if result
        else EligibilityStatus.UNMET
    )


def evaluate_condition(condition, user_details):
    """Evaluate one eligibility condition."""

    evaluation_mode = getattr(
        condition, "evaluation_mode", "automatic"
    )

    rule_type = getattr(
        condition, "rule_type", "inclusion"
    )

    if evaluation_mode != "automatic" or rule_type == "informational":
        status = EligibilityStatus.UNKNOWN
    else:
        user_value = user_details.get(condition.field)

        status = compare_values(
            user_value,
            getattr(condition, "operator", None),
            getattr(condition, "value", None)
        )

    return {
        "condition_id": getattr(condition, "condition_id", None),
        "field": condition.field,
        "description": condition.description,
        "status": status.value,
        "source_reference_id": getattr(
            condition, "source_reference_id", None
        )
    }


def combine_statuses(statuses, operator):
    """Combine condition results using ALL or ANY logic."""

    if not statuses:
        return EligibilityStatus.UNKNOWN

    if operator == "all":
        if EligibilityStatus.UNMET in statuses:
            return EligibilityStatus.UNMET

        if all(status == EligibilityStatus.MET for status in statuses):
            return EligibilityStatus.MET

        return EligibilityStatus.UNKNOWN

    if operator == "any":
        if EligibilityStatus.MET in statuses:
            return EligibilityStatus.MET

        if all(status == EligibilityStatus.UNMET for status in statuses):
            return EligibilityStatus.UNMET

        return EligibilityStatus.UNKNOWN

    return EligibilityStatus.UNKNOWN


def check_eligibility(scheme, user_details):
    """Evaluate inclusion and exclusion rules without guessing."""

    condition_results = []
    group_results = []

    inclusion_statuses = []
    exclusion_statuses = []

    # Backward compatibility: old flat conditions form
    # one ALL-based inclusion group.
    legacy_conditions = getattr(
        scheme, "eligibility_criteria", []
    )

    if legacy_conditions:
        legacy_results = [
            evaluate_condition(condition, user_details)
            for condition in legacy_conditions
        ]

        condition_results.extend(legacy_results)

        legacy_status = combine_statuses(
            [
                EligibilityStatus(result["status"])
                for result in legacy_results
            ],
            "all"
        )

        inclusion_statuses.append(legacy_status)

        group_results.append({
            "group_id": "legacy-eligibility",
            "rule_type": "inclusion",
            "operator": "all",
            "status": legacy_status.value
        })

    # Evaluate newly structured rule groups.
    rule_groups = getattr(
        scheme, "eligibility_rule_groups", []
    )

    for group in rule_groups:
        results = [
            evaluate_condition(condition, user_details)
            for condition in group.conditions
        ]

        condition_results.extend(results)

        group_status = combine_statuses(
            [
                EligibilityStatus(result["status"])
                for result in results
            ],
            group.operator
        )

        group_type = group.rule_type

        group_results.append({
            "group_id": group.group_id,
            "rule_type": group_type,
            "operator": group.operator,
            "status": group_status.value
        })

        if group_type == "inclusion":
            inclusion_statuses.append(group_status)

        elif group_type == "exclusion":
            exclusion_statuses.append(group_status)

    # Positive inclusion criteria must exist.
    if not inclusion_statuses:
        overall_status = EligibilityStatus.UNKNOWN

    # A confirmed exclusion overrides positive eligibility.
    elif EligibilityStatus.MET in exclusion_statuses:
        overall_status = EligibilityStatus.UNMET

    # A failed inclusion rule means eligibility is not met.
    elif EligibilityStatus.UNMET in inclusion_statuses:
        overall_status = EligibilityStatus.UNMET

    # Unresolved inclusion or exclusion information means UNKNOWN.
    elif (
        EligibilityStatus.UNKNOWN in inclusion_statuses
        or EligibilityStatus.UNKNOWN in exclusion_statuses
    ):
        overall_status = EligibilityStatus.UNKNOWN

    else:
        overall_status = EligibilityStatus.MET

    return {
        "scheme_name": scheme.name,
        "eligibility_status": overall_status.value,
        "condition_results": condition_results,
        "group_results": group_results
    }
