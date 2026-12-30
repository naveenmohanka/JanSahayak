
from types import SimpleNamespace

import pytest

from app.engine.eligibility_engine import (
    EligibilityStatus,
    compare_values,
    check_eligibility,
)


def make_condition(
    field="income",
    operator="lte",
    value=200000,
    evaluation_mode="automatic",
    condition_id="condition-1",
    source_reference_id="source-1",
):
    return SimpleNamespace(
        field=field,
        operator=operator,
        value=value,
        description="Income must be within the specified limit.",
        evaluation_mode=evaluation_mode,
        condition_id=condition_id,
        source_reference_id=source_reference_id,
    )


def make_scheme(conditions):
    return SimpleNamespace(
        name="Test Scheme",
        eligibility_criteria=conditions,
    )


@pytest.mark.parametrize(
    "actual, operator, required, expected",
    [
        (100000, "lte", 200000, EligibilityStatus.MET),
        (300000, "lte", 200000, EligibilityStatus.UNMET),
        (200000, "eq", 200000, EligibilityStatus.MET),
        (100000, "neq", 200000, EligibilityStatus.MET),
        (100000, "lt", 200000, EligibilityStatus.MET),
        (200000, "gt", 100000, EligibilityStatus.MET),
        (200000, "gte", 200000, EligibilityStatus.MET),
    ],
)
def test_comparison_operators(
    actual, operator, required, expected
):
    assert compare_values(actual, operator, required) == expected


def test_missing_user_information_returns_unknown():
    result = compare_values(None, "lte", 200000)

    assert result == EligibilityStatus.UNKNOWN


def test_invalid_operator_returns_unknown():
    result = compare_values(100000, "invalid", 200000)

    assert result == EligibilityStatus.UNKNOWN


def test_empty_criteria_returns_unknown():
    scheme = make_scheme([])

    result = check_eligibility(scheme, {"income": 100000})

    assert result["eligibility_status"] == "UNKNOWN"
    assert result["condition_results"] == []


def test_missing_field_returns_unknown():
    scheme = make_scheme([make_condition()])

    result = check_eligibility(scheme, {})

    assert result["eligibility_status"] == "UNKNOWN"
    assert result["condition_results"][0]["status"] == "UNKNOWN"


@pytest.mark.parametrize(
    "mode",
    ["manual", "informational"],
)
def test_non_automatic_condition_returns_unknown(mode):
    scheme = make_scheme([
        make_condition(evaluation_mode=mode)
    ])

    result = check_eligibility(
        scheme,
        {"income": 100000}
    )

    assert result["eligibility_status"] == "UNKNOWN"
    assert result["condition_results"][0]["status"] == "UNKNOWN"


def test_failed_condition_returns_unmet():
    scheme = make_scheme([make_condition()])

    result = check_eligibility(
        scheme,
        {"income": 300000}
    )

    assert result["eligibility_status"] == "UNMET"


def test_all_conditions_met():
    scheme = make_scheme([
        make_condition(),
        make_condition(
            field="state",
            operator="eq",
            value="Jharkhand",
            condition_id="condition-2",
        )
    ])

    result = check_eligibility(
        scheme,
        {
            "income": 100000,
            "state": "Jharkhand"
        }
    )

    assert result["eligibility_status"] == "MET"


def test_condition_source_references_are_preserved():
    scheme = make_scheme([make_condition()])

    result = check_eligibility(
        scheme,
        {"income": 100000}
    )

    condition = result["condition_results"][0]

    assert condition["condition_id"] == "condition-1"
    assert condition["source_reference_id"] == "source-1"
