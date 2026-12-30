
from app.schemas.scheme import Scheme


REQUIRED_MATCH_FIELDS = (
    "state",
    "district",
    "crop",
    "season",
    "crop_year",
    "insurance_unit",
)


def normalize(value):
    if value is None:
        return None

    return str(value).strip().casefold()


def check_availability(scheme: Scheme, user_details: dict):
    """
    Match farmer details against verified scheme availability records.

    Missing information, incomplete records, unverified notifications,
    or ambiguous matches return UNKNOWN.

    Absence of a matching record never means UNAVAILABLE.
    """

    # Backward compatibility with older scheme objects and test mocks.
    records = getattr(scheme, "availability_records", None) or []

    if not records:
        return {
            "availability_status": "UNKNOWN",
            "availability_match_note": (
                "No verified availability notification is currently "
                "recorded for this scheme."
            ),
        }

    profile = {
        "state": user_details.get("state"),
        "district": user_details.get("district"),
        "crop": user_details.get("crop"),
        "season": user_details.get("season"),
        "crop_year": user_details.get("crop_year"),
        "insurance_unit": user_details.get("insurance_unit"),
    }

    missing_fields = [
        field
        for field in REQUIRED_MATCH_FIELDS
        if not normalize(profile[field])
    ]

    if missing_fields:
        return {
            "availability_status": "UNKNOWN",
            "availability_match_note": (
                "Availability cannot be confirmed. Missing profile "
                "information: " + ", ".join(missing_fields)
            ),
        }

    matching_records = []

    for record in records:
        record_data = (
            record.model_dump()
            if hasattr(record, "model_dump")
            else record
        )

        # A record must have all matching fields.
        if any(
            not normalize(record_data.get(field))
            for field in REQUIRED_MATCH_FIELDS
        ):
            continue

        # A record must have a notification reference and
        # verification date before it can confirm availability.
        if not normalize(record_data.get("notification_reference_id")):
            continue

        if not normalize(record_data.get("verified_on")):
            continue

        if not all(
            normalize(profile[field]) == normalize(record_data[field])
            for field in REQUIRED_MATCH_FIELDS
        ):
            continue

        matching_records.append(record_data)

    if not matching_records:
        return {
            "availability_status": "UNKNOWN",
            "availability_match_note": (
                "No complete, verified notification exactly matches "
                "the farmer's state, district, crop, season, crop year "
                "and insurance unit. This does not establish that "
                "the scheme is unavailable."
            ),
        }

    statuses = {
        normalize(record.get("status"))
        for record in matching_records
    }

    if len(statuses) != 1 or "unknown" in statuses:
        return {
            "availability_status": "UNKNOWN",
            "availability_match_note": (
                "Matching availability records are inconclusive "
                "or conflicting."
            ),
        }

    status = statuses.pop()

    if status not in ("available", "unavailable"):
        return {
            "availability_status": "UNKNOWN",
            "availability_match_note": (
                "The matching notification contains an unsupported "
                "availability status."
            ),
        }

    return {
        "availability_status": status.upper(),
        "availability_match_note": (
            "Availability matched against a recorded, verified notification."
            if status == "available"
            else "The verified matching notification records this "
                 "combination as unavailable."
        ),
    }
