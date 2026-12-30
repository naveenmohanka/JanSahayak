
from types import SimpleNamespace

import pytest

from app.engine.eligibility_engine import check_eligibility


def make_condition(field, value, operator="eq", evaluation_mode="automatic"):
    return SimpleNamespace(
        condition_id=f"{field}-condition",
        field=field,
        operator=operator,
        value=value,
        description=f"Check {field}",
        evaluation_mode=evaluation_mode,
        rule_type="inclusion",
        source_reference_id=None,
    )


def make_group(group_id, conditions, operator="all", rule_type="inclusion"):
    return SimpleNamespace(
        group_id=group_id,
        conditions=conditions,
        operator=operator,
        rule_type=rule_type,
    )


def make_scheme(groups):
    return SimpleNamespace(
        name="Test Scheme",
        eligibility_criteria=[],
        eligibility_rule_groups=groups,
    )


def test_all_group_conditions_met():
    scheme = make_scheme([
        make_group("group-1", [
            make_condition("income", 200000),
            make_condition("state", "Jharkhand"),
        ])
    ])

    result = check_eligibility(
        scheme,
        {"income": 200000, "state": "Jharkhand"},
    )

    assert result["eligibility_status"] == "MET"
    assert result["group_results"][0]["status"] == "MET"


def test_all_group_fails_when_one_condition_is_unmet():
    scheme = make_scheme([
        make_group("group-1", [
            make_condition("income", 200000),
            make_condition("state", "Odisha"),
        ])
    ])

    result = check_eligibility(
        scheme,
        {"income": 200000, "state": "Jharkhand"},
    )

    assert result["eligibility_status"] == "UNMET"


def test_all_group_returns_unknown_when_information_is_missing():
    scheme = make_scheme([
        make_group("group-1", [
            make_condition("income", 200000),
            make_condition("land_owned", True),
        ])
    ])

    result = check_eligibility(
        scheme,
        {"income": 200000},
    )

    assert result["eligibility_status"] == "UNKNOWN"


def test_any_group_passes_when_one_condition_is_met():
    scheme = make_scheme([
        make_group(
            "group-1",
            [
                make_condition("farmer_type", "owner"),
                make_condition("farmer_type", "tenant"),
            ],
            operator="any",
        )
    ])

    result = check_eligibility(
        scheme,
        {"farmer_type": "tenant"},
    )

    assert result["eligibility_status"] == "MET"


def test_any_group_fails_when_all_conditions_are_unmet():
    scheme = make_scheme([
        make_group(
            "group-1",
            [
                make_condition("farmer_type", "owner"),
                make_condition("farmer_type", "tenant"),
            ],
            operator="any",
        )
    ])

    result = check_eligibility(
        scheme,
        {"farmer_type": "sharecropper"},
    )

    assert result["eligibility_status"] == "UNMET"


def test_any_group_returns_unknown_when_no_condition_is_met_and_one_is_unknown():
    scheme = make_scheme([
        make_group(
            "group-1",
            [
                make_condition("farmer_type", "owner"),
                make_condition("land_record", "verified"),
            ],
            operator="any",
        )
    ])

    result = check_eligibility(
        scheme,
        {"farmer_type": "tenant"},
    )

    assert result["eligibility_status"] == "UNKNOWN"


def test_confirmed_exclusion_overrides_inclusion():
    scheme = make_scheme([
        make_group("inclusion", [
            make_condition("income", 200000),
        ]),
        make_group(
            "exclusion",
            [make_condition("tax_payer", True)],
            rule_type="exclusion",
        ),
    ])

    result = check_eligibility(
        scheme,
        {"income": 200000, "tax_payer": True},
    )

    assert result["eligibility_status"] == "UNMET"


def test_unknown_exclusion_keeps_overall_status_unknown():
    scheme = make_scheme([
        make_group("inclusion", [
            make_condition("income", 200000),
        ]),
        make_group(
            "exclusion",
            [make_condition("tax_payer", True)],
            rule_type="exclusion",
        ),
    ])

    result = check_eligibility(
        scheme,
        {"income": 200000},
    )

    assert result["eligibility_status"] == "UNKNOWN"


def test_exclusion_only_scheme_returns_unknown():
    scheme = make_scheme([
        make_group(
            "exclusion",
            [make_condition("tax_payer", True)],
            rule_type="exclusion",
        )
    ])

    result = check_eligibility(
        scheme,
        {"tax_payer": False},
    )

    assert result["eligibility_status"] == "UNKNOWN"


def test_informational_group_does_not_override_inclusion():
    scheme = make_scheme([
        make_group("inclusion", [
            make_condition("income", 200000),
        ]),
        make_group(
            "information",
            [make_condition("district", "East Singhbhum")],
            rule_type="informational",
        ),
    ])

    result = check_eligibility(
        scheme,
        {"income": 200000, "district": "East Singhbhum"},
    )

    assert result["eligibility_status"] == "MET"
