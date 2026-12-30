from types import SimpleNamespace

import pytest

from app.services.eligibility_service import (
    evaluate_scheme_eligibility,
    normalize_farmer_context,
)


def condition(
    field,
    value,
    *,
    evaluation_mode="automatic",
    rule_type="inclusion",
):
    return SimpleNamespace(
        condition_id=f"{field}-id",
        field=field,
        operator="eq",
        value=value,
        description=f"Check {field}",
        evaluation_mode=evaluation_mode,
        rule_type=rule_type,
        source_reference_id=None,
    )


def scheme(conditions=None, groups=None):
    return SimpleNamespace(
        name="Test Scheme",
        eligibility_criteria=conditions or [],
        eligibility_rule_groups=groups or [],
    )


def group(group_id, conditions, rule_type="inclusion", operator="all"):
    return SimpleNamespace(
        group_id=group_id,
        conditions=conditions,
        rule_type=rule_type,
        operator=operator,
    )


def test_normalize_farmer_context_strips_strings_and_keeps_false_and_zero():
    context = {
        "state": "  Jharkhand  ",
        "district": " ",
        "land_owned": False,
        "income": 0,
        "crop": None,
    }

    normalized = normalize_farmer_context(context)

    assert normalized == {
        "state": "Jharkhand",
        "district": None,
        "land_owned": False,
        "income": 0,
        "crop": None,
    }
    # Normalization must not mutate the caller's object.
    assert context["state"] == "  Jharkhand  "
    assert context["district"] == " "


def test_missing_values_remain_unknown_and_are_reported():
    test_scheme = scheme(
        conditions=[
            condition("family_has_cultivable_land", True),
        ]
    )

    result = evaluate_scheme_eligibility(test_scheme, {})

    assert result["eligibility_status"] == "UNKNOWN"
    assert result["condition_results"][0]["status"] == "UNKNOWN"
    assert result["missing_information"] == [
        "family_has_cultivable_land"
    ]


def test_false_is_not_treated_as_missing():
    test_scheme = scheme(
        conditions=[condition("land_owned", False)]
    )

    result = evaluate_scheme_eligibility(
        test_scheme,
        {"land_owned": False},
    )

    assert result["eligibility_status"] == "MET"
    assert result["missing_information"] == []


def test_normalized_string_values_are_used_for_evaluation():
    test_scheme = scheme(
        conditions=[condition("state", "jharkhand")]
    )

    result = evaluate_scheme_eligibility(
        test_scheme,
        {"state": "  JHARKHAND  "},
    )

    assert result["eligibility_status"] == "MET"


def test_group_results_are_returned_with_shared_contract():
    test_scheme = scheme(
        groups=[
            group(
                "land-group",
                [condition("has_land", True)],
            )
        ]
    )

    result = evaluate_scheme_eligibility(
        test_scheme,
        {"has_land": True},
    )

    assert result["eligibility_status"] == "MET"
    assert result["eligibility_group_results"][0] == {
        "group_id": "land-group",
        "rule_type": "inclusion",
        "operator": "all",
        "status": "MET",
    }


def test_manual_and_informational_conditions_are_not_missing_user_fields():
    test_scheme = scheme(
        conditions=[
            condition(
                "manual_document_check",
                True,
                evaluation_mode="manual",
            ),
            condition(
                "scheme_note",
                "read",
                rule_type="informational",
            ),
        ]
    )

    result = evaluate_scheme_eligibility(test_scheme, {})

    assert result["eligibility_status"] == "UNKNOWN"
    assert result["missing_information"] == []


def test_blank_context_value_is_missing_and_returns_unknown():
    test_scheme = scheme(
        conditions=[condition("district", "Khordha")]
    )

    result = evaluate_scheme_eligibility(
        test_scheme,
        {"district": "   "},
    )

    assert result["eligibility_status"] == "UNKNOWN"
    assert result["missing_information"] == ["district"]


def test_invalid_context_type_is_rejected():
    with pytest.raises(TypeError):
        normalize_farmer_context(None)
