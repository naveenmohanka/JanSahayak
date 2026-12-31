"""Input validation and form metadata for Bihar pre-screen questionnaires.

Numeric limits below validate the meaning of an answer, not scheme eligibility.
Enum options are derived from the provided rule pack, not an official exhaustive
list. Unrecognised enum text is unknown rather than an automatic rejection.
"""
from __future__ import annotations

import math
import unicodedata
from typing import Any, Mapping


class PrescreenInputError(ValueError):
    """Raised when a pre-screen request contains unsupported input."""


# Bounds intrinsic to the units, not government eligibility thresholds.
_MAX_NUMBER = 10**15
_FIELD_LIMITS = {
    "disability_percent": (100, False),
    "crop_loss_percent": (100, False),
    "hostel_days_in_relevant_month": (31, True),
    "newborn_age_days": (_MAX_NUMBER, True),
    "class_grade": (_MAX_NUMBER, True),
}
_OTHER = "OTHER"


def _conditions(rule: Mapping[str, Any], field: str) -> list[dict[str, Any]]:
    return [
        condition
        for group in rule["rule_groups"]
        for condition in group["all_of"]
        if condition["field"] == field
    ]


def _enum_options(conditions: list[dict[str, Any]]) -> list[str]:
    options: list[str] = []
    for condition in conditions:
        value = condition.get("value")
        if condition["op"] in {"eq", "neq"} and isinstance(value, str):
            options.append(value)
        elif condition["op"] in {"in", "not_in"} and isinstance(value, list):
            options.extend(item for item in value if isinstance(item, str))
    # Explicit "Other" is different from missing/unknown. Only offer it when
    # all comparisons can safely interpret a value outside a positive list.
    if options and all(c["op"] in {"eq", "in"} for c in conditions):
        options.append(_OTHER)
    return list(dict.fromkeys(options))


def public_fields(rule: Mapping[str, Any]) -> list[dict[str, Any]]:
    if rule.get("rule_status") == "historical_cycle_rules_only":
        # Do not prompt for personal details for a closed historical cycle.
        return []
    metadata = []
    for field in rule["input_fields"]:
        name = field["field"]
        field_type = field["type"]
        conditions = _conditions(rule, name)
        item = {
            "field": name,
            "label": field["label"],
            "type": field_type,
            "required_for_rule": bool(conditions) and field.get("required_for_rule", True),
            "evaluated_automatically": bool(conditions),
            "sensitivity": field.get("sensitivity", "ordinary"),
            "storage_policy": field.get("storage_policy", "normal"),
        }
        if field_type == "enum":
            item["enum_options"] = _enum_options(conditions)
        if field_type == "number":
            maximum, integer_only = _FIELD_LIMITS.get(name, (_MAX_NUMBER, False))
            item["numeric_constraints"] = {
                "minimum": 0, "maximum": maximum, "integer_only": integer_only,
            }
        metadata.append(item)
    return metadata


def validate_profile_keys(rule: Mapping[str, Any], profile: Mapping[str, Any]) -> dict[str, Any]:
    if not isinstance(profile, Mapping):
        raise PrescreenInputError("profile must be a JSON object")
    fields = {item["field"]: item for item in rule["input_fields"]}
    if set(profile) - set(fields):
        # Unknown keys themselves can contain personal data. Do not echo them.
        raise PrescreenInputError("Unsupported profile field(s)")
    return fields


def _validate_number(name: str, value: Any) -> None:
    if isinstance(value, bool) or not isinstance(value, (int, float)):
        raise PrescreenInputError(f"{name} must be a JSON number")
    maximum, integer_only = _FIELD_LIMITS.get(name, (_MAX_NUMBER, False))
    # Bound integers without converting arbitrarily large ints to floats.
    if (isinstance(value, float) and not math.isfinite(value)) or not 0 <= value <= maximum:
        raise PrescreenInputError(f"{name} is outside the supported numeric range")
    if integer_only and value != int(value):
        raise PrescreenInputError(f"{name} must be a whole number")


def _normalise_text(rule: Mapping[str, Any], name: str, field_type: str, value: Any) -> str | None:
    if not isinstance(value, str):
        raise PrescreenInputError(f"{name} must be text")
    value = unicodedata.normalize("NFKC", value.strip())
    if len(value) > 200:
        raise PrescreenInputError(f"{name} is too long")
    if not value:
        return None
    # This is the only state-valued field in the supplied pack. Exact aliases,
    # not substring/fuzzy matching, preserve negative matches for other states.
    if name == "aadhaar_address_state" and value.casefold() in {"bihar", "बिहार"}:
        return "Bihar"
    if field_type == "enum":
        conditions = _conditions(rule, name)
        if conditions:
            options = _enum_options(conditions)
            # A typo or unrecognised code is not a confirmed negative answer.
            return next((option for option in options if option.casefold() == value.casefold()), None)
    return value


def validate_profile(rule: Mapping[str, Any], profile: Mapping[str, Any]) -> dict[str, Any]:
    fields = validate_profile_keys(rule, profile)
    clean: dict[str, Any] = {}
    for name, value in profile.items():
        if value is not None:
            field_type = fields[name].get("type")
            if field_type == "boolean":
                if type(value) is not bool:
                    raise PrescreenInputError(f"{name} must be true or false")
            elif field_type == "number":
                _validate_number(name, value)
            elif field_type in {"string", "enum"}:
                value = _normalise_text(rule, name, field_type, value)
            else:
                raise PrescreenInputError(f"Unsupported field type for {name}: {field_type}")
        clean[name] = value
    return clean
