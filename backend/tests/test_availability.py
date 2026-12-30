
from types import SimpleNamespace

from app.engine.availability_engine import check_availability


def create_profile():
    return {
        "state": "Odisha",
        "district": "Khordha",
        "crop": "Paddy",
        "season": "kharif",
        "crop_year": "2026",
        "insurance_unit": "Khordha Block",
    }


def create_record(status="available"):
    return {
        "state": "Odisha",
        "district": "Khordha",
        "crop": "Paddy",
        "season": "kharif",
        "crop_year": "2026",
        "insurance_unit": "Khordha Block",
        "status": status,
        "notification_reference_id": "PMFBY-OD-2026-001",
        "verified_on": "2026-12-01",
    }


def test_no_availability_records_returns_unknown():
    scheme = SimpleNamespace(availability_records=[])

    result = check_availability(scheme, create_profile())

    assert result["availability_status"] == "UNKNOWN"


def test_old_scheme_without_availability_records_returns_unknown():
    scheme = SimpleNamespace()

    result = check_availability(scheme, create_profile())

    assert result["availability_status"] == "UNKNOWN"


def test_missing_profile_information_returns_unknown():
    scheme = SimpleNamespace(
        availability_records=[create_record()]
    )
    profile = create_profile()
    profile["crop"] = None

    result = check_availability(scheme, profile)

    assert result["availability_status"] == "UNKNOWN"
    assert "crop" in result["availability_match_note"]


def test_verified_matching_record_returns_available():
    scheme = SimpleNamespace(
        availability_records=[create_record("available")]
    )

    result = check_availability(scheme, create_profile())

    assert result["availability_status"] == "AVAILABLE"


def test_verified_matching_record_returns_unavailable():
    scheme = SimpleNamespace(
        availability_records=[create_record("unavailable")]
    )

    result = check_availability(scheme, create_profile())

    assert result["availability_status"] == "UNAVAILABLE"


def test_non_matching_record_returns_unknown():
    record = create_record()
    record["district"] = "Cuttack"

    scheme = SimpleNamespace(availability_records=[record])

    result = check_availability(scheme, create_profile())

    assert result["availability_status"] == "UNKNOWN"


def test_unverified_record_returns_unknown():
    record = create_record()
    record["notification_reference_id"] = None

    scheme = SimpleNamespace(availability_records=[record])

    result = check_availability(scheme, create_profile())

    assert result["availability_status"] == "UNKNOWN"


def test_conflicting_records_return_unknown():
    scheme = SimpleNamespace(
        availability_records=[
            create_record("available"),
            create_record("unavailable"),
        ]
    )

    result = check_availability(scheme, create_profile())

    assert result["availability_status"] == "UNKNOWN"

def test_exact_crop_season_year_and_insurance_unit_match_required():
    fields_to_change = {
        "crop": "Wheat",
        "season": "rabi",
        "crop_year": "2025",
        "insurance_unit": "Different Block",
    }

    for field, wrong_value in fields_to_change.items():
        record = create_record()
        record[field] = wrong_value

        scheme = SimpleNamespace(availability_records=[record])

        result = check_availability(scheme, create_profile())

        assert result["availability_status"] == "UNKNOWN", field


def test_missing_insurance_unit_returns_unknown():
    profile = create_profile()
    profile["insurance_unit"] = None

    scheme = SimpleNamespace(
        availability_records=[create_record()]
    )

    result = check_availability(scheme, profile)

    assert result["availability_status"] == "UNKNOWN"
    assert "insurance_unit" in result["availability_match_note"]


def test_record_without_verification_date_returns_unknown():
    record = create_record()
    record["verified_on"] = None

    scheme = SimpleNamespace(availability_records=[record])

    result = check_availability(scheme, create_profile())

    assert result["availability_status"] == "UNKNOWN"
