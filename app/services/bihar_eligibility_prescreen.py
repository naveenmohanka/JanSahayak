"""Batch 11 Bihar rule-pack adapter for JanSahayak's existing tri-state engine."""
from __future__ import annotations

from typing import Any, Mapping

from app.engine.eligibility_engine import EligibilityStatus, combine_statuses, compare_values
from app.services.bihar_eligibility_rule_pack import (
    PrescreenInputError,
    get_prescreen_rule,
    list_prescreen_rules,
    load_rule_pack,
    get_canonical_mapping,
    validate_profile,
    validate_profile_keys,
)

SAFE_AUTOMATIC_READINESS = {"ready_for_pre_screen_not_final_decision"}
SENSITIVE_LEVELS = {"sensitive", "highly_sensitive_health", "sensitive_health"}
FINAL_DECISION_MESSAGE = (
    "This is a preliminary scheme pre-screen only. Final eligibility, admission, "
    "service access and benefit sanction are decided by the concerned government "
    "department or authorised facility."
)


def _compare_rule_value(actual: Any, op: str, expected: Any) -> EligibilityStatus:
    """Reuse the core comparator and add the rule pack's membership operators."""
    if actual is None:
        return EligibilityStatus.UNKNOWN
    if op in {"in", "not_in"}:
        if not isinstance(expected, list) or not expected:
            return EligibilityStatus.UNKNOWN
        matches = [compare_values(actual, "eq", candidate) for candidate in expected]
        if EligibilityStatus.MET in matches:
            membership = EligibilityStatus.MET
        elif EligibilityStatus.UNKNOWN in matches:
            membership = EligibilityStatus.UNKNOWN
        else:
            membership = EligibilityStatus.UNMET
        if op == "not_in":
            return {
                EligibilityStatus.MET: EligibilityStatus.UNMET,
                EligibilityStatus.UNMET: EligibilityStatus.MET,
                EligibilityStatus.UNKNOWN: EligibilityStatus.UNKNOWN,
            }[membership]
        return membership
    return compare_values(actual, op, expected)


def _evaluate_group(group: Mapping[str, Any], profile: Mapping[str, Any]) -> dict[str, Any]:
    condition_results = []
    statuses = []
    for condition in group["all_of"]:
        field = condition["field"]
        status = _compare_rule_value(profile.get(field), condition["op"], condition.get("value"))
        statuses.append(status)
        condition_results.append({
            "field": field,
            "status": status.value,
            "source_id": condition.get("source_id"),
            "note": condition.get("note", ""),
        })
    return {
        "group_id": group["group_id"],
        "description": group.get("description", ""),
        "status": combine_statuses(statuses, "all").value,
        "condition_results": condition_results,
    }


def _public_status(rule: Mapping[str, Any], underlying: EligibilityStatus) -> str:
    if underlying == EligibilityStatus.UNMET:
        return "DOES_NOT_MATCH"
    if underlying == EligibilityStatus.UNKNOWN:
        return "MORE_INFORMATION_REQUIRED"
    if rule.get("logic_readiness") in SAFE_AUTOMATIC_READINESS:
        return "POTENTIAL_MATCH"
    return "MANUAL_REVIEW"


def evaluate_prescreen(
    rule_id: str,
    profile: Mapping[str, Any],
    *,
    sensitive_data_consent: bool = False,
) -> dict[str, Any] | None:
    """Evaluate a scheme-specific, short-lived profile without storing or echoing values."""
    if type(sensitive_data_consent) is not bool:
        raise PrescreenInputError("sensitive_data_consent must be true or false")
    data = load_rule_pack()
    rule = next((item for item in data["rule_sets"] if item["rule_id"] == rule_id), None)
    if rule is None:
        return None

    mapping = get_canonical_mapping(rule_id)

    # Historical-cycle criteria must not be reused for a new cycle. Do not evaluate
    # or request sensitive answers against stale criteria; return a manual-review result.
    if rule.get("rule_status") == "historical_cycle_rules_only":
        if profile:
            raise PrescreenInputError(
                "This rule pack belongs to a closed historical cycle; do not submit profile answers."
            )
        return {
            "rule_id": rule["rule_id"],
            "catalogue_record_id": rule["catalogue_record_id"],
            **mapping,
            "scheme_name": rule["scheme_name"],
            "screening_status": "MANUAL_REVIEW",
            "underlying_rule_status": "UNKNOWN",
            "rule_status": rule.get("rule_status"),
            "logic_readiness": rule.get("logic_readiness"),
            "consent": {"required": False, "granted": False, "sensitive_fields": []},
            "matched_group_ids": [],
            "group_results": [],
            "condition_results": [],
            "missing_information": [],
            "application_window_status": "CLOSED_FOR_REFERENCED_CYCLE",
            "scheme_cycle_note": rule.get("scheme_cycle_note", ""),
            "benefit_summary": rule.get("benefit_summary", ""),
            "documents_to_confirm": rule.get("documents_to_confirm", []),
            "review_reasons": [rule.get("scheme_cycle_note", "Historical cycle only; verify a new guideline.")],
            "sources": [],
            "explanation": "The referenced application cycle is closed. These historical conditions are not evaluated for a future cycle; check the latest official notification.",
            "final_government_decision": FINAL_DECISION_MESSAGE,
        }

    # Reject unrequested fields even before checking consent; do not inspect their values.
    validate_profile_keys(rule, profile)
    sensitive_fields = [
        field for field in rule["input_fields"]
        if field.get("sensitivity", "ordinary") in SENSITIVE_LEVELS
    ]
    if sensitive_fields and not sensitive_data_consent:
        return {
            "rule_id": rule["rule_id"],
            "catalogue_record_id": rule["catalogue_record_id"],
            **mapping,
            "scheme_name": rule["scheme_name"],
            "screening_status": "MORE_INFORMATION_REQUIRED",
            "underlying_rule_status": "UNKNOWN",
            "rule_status": rule.get("rule_status"),
            "logic_readiness": rule.get("logic_readiness"),
            "consent": {
                "required": True,
                "granted": False,
                "sensitive_fields": [
                    {"field": field["field"], "label": field["label"], "sensitivity": field.get("sensitivity")}
                    for field in sensitive_fields
                ],
            },
            "missing_information": [],
            "matched_group_ids": [],
            "group_results": [],
            "condition_results": [],
            "application_window_status": "NOT_VERIFIED",
            "scheme_cycle_note": rule.get("scheme_cycle_note", ""),
            "explanation": "Explicit consent is required before processing this scheme's sensitive questions.",
            "final_government_decision": FINAL_DECISION_MESSAGE,
        }

    clean_profile = validate_profile(rule, profile)
    group_results = [_evaluate_group(group, clean_profile) for group in rule["rule_groups"]]
    # Batch 11 groups are alternative routes: ALL within each group, ANY across groups.
    underlying = combine_statuses(
        [EligibilityStatus(item["status"]) for item in group_results], "any"
    )
    screening_status = _public_status(rule, underlying)

    missing = []
    if underlying == EligibilityStatus.UNKNOWN:
        missing = list(dict.fromkeys(
            result["field"]
            for group in group_results
            for result in group["condition_results"]
            if result["status"] == EligibilityStatus.UNKNOWN.value
        ))

    used_source_ids = list(dict.fromkeys(
        result.get("source_id")
        for group in group_results
        for result in group["condition_results"]
        if result.get("source_id")
    ))
    source_map = {source["source_id"]: source for source in data.get("sources", [])}
    sources = [
        {
            "source_id": source_id,
            "source_name": source_map[source_id]["source_name"],
            "source_url": source_map[source_id]["source_url"],
            "checked_on": source_map[source_id].get("checked_on"),
        }
        for source_id in used_source_ids if source_id in source_map
    ]

    review_reasons = []
    if screening_status in {"MANUAL_REVIEW", "POTENTIAL_MATCH"}:
        review_reasons.extend(rule.get("unknowns", []))
        if rule.get("scheme_cycle_note"):
            review_reasons.append(rule["scheme_cycle_note"])

    application_window_status = (
        "CLOSED_FOR_REFERENCED_CYCLE"
        if rule.get("rule_status") == "historical_cycle_rules_only"
        else "NOT_VERIFIED"
    )
    explanation = {
        "POTENTIAL_MATCH": "The submitted answers match the complete published pre-screen conditions. Official verification is still required.",
        "MANUAL_REVIEW": "The submitted answers match a published rule path, but a facility, hostel, current-cycle or department check is required.",
        "MORE_INFORMATION_REQUIRED": "Some required answers are missing or unknown. Missing answers are not treated as false.",
        "DOES_NOT_MATCH": "The submitted answers do not match the published pre-screen conditions represented in this rule pack.",
    }[screening_status]

    return {
        "rule_id": rule["rule_id"],
        "catalogue_record_id": rule["catalogue_record_id"],
        **mapping,
        "scheme_name": rule["scheme_name"],
        "screening_status": screening_status,
        "underlying_rule_status": underlying.value,
        "rule_status": rule.get("rule_status"),
        "logic_readiness": rule.get("logic_readiness"),
        "consent": {
            "required": bool(sensitive_fields),
            "granted": bool(sensitive_fields) and bool(sensitive_data_consent),
            "sensitive_fields": [],
        },
        "matched_group_ids": [
            group["group_id"] for group in group_results
            if group["status"] == EligibilityStatus.MET.value
        ],
        "group_results": [
            {key: value for key, value in group.items() if key != "condition_results"}
            for group in group_results
        ],
        "condition_results": [
            result for group in group_results for result in group["condition_results"]
        ],
        "missing_information": missing,
        "application_window_status": application_window_status,
        "scheme_cycle_note": rule.get("scheme_cycle_note", ""),
        "benefit_summary": rule.get("benefit_summary", ""),
        "documents_to_confirm": rule.get("documents_to_confirm", []),
        "review_reasons": list(dict.fromkeys(review_reasons)),
        "sources": sources,
        "explanation": explanation,
        "final_government_decision": FINAL_DECISION_MESSAGE,
    }


__all__ = [
    "PrescreenInputError",
    "evaluate_prescreen",
    "get_prescreen_rule",
    "list_prescreen_rules",
]
