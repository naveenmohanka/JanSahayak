
from app.engine.eligibility_engine import (
    compare_values,
    check_eligibility,
    EligibilityStatus
)


def test_numeric_comparison():
    assert compare_values(50000, "lt", 100000) == EligibilityStatus.MET


def test_failed_comparison():
    assert compare_values(150000, "lt", 100000) == EligibilityStatus.UNMET


def test_missing_value_returns_unknown():
    assert compare_values(None, "lt", 100000) == EligibilityStatus.UNKNOWN


def test_unknown_operator_returns_unknown():
    assert compare_values(50000, "invalid", 100000) == EligibilityStatus.UNKNOWN


def test_empty_eligibility_criteria_returns_unknown():
    class MockScheme:
        name = "Test Scheme"
        eligibility_criteria = []

    result = check_eligibility(MockScheme(), {})

    assert result["eligibility_status"] == "UNKNOWN"
