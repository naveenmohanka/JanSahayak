
from app.services.scheme_catalogue import load_schemes
from app.schemas.scheme import SchemeStatus


def discover_schemes(state: str, district: str, issue: str):
    """
    Find schemes matching the user's state, district and issue.
    Only searches the verified scheme catalogue.
    """

    schemes = load_schemes()
    matching_schemes = []

    state = state.strip().lower()
    district = district.strip().lower()
    issue = issue.strip().lower()

    for scheme in schemes:
        if scheme.status != SchemeStatus.ACTIVE:
            continue

        # Check whether the scheme applies to this state
        applicable_states = [
            s.strip().lower()
            for s in scheme.applicable_states
        ]

        state_matches = (
            "all" in applicable_states
            or state in applicable_states
        )

        if not state_matches:
            continue

        # Check district restrictions, if specified
        if scheme.applicable_districts:
            applicable_districts = [
                d.strip().lower()
                for d in scheme.applicable_districts
            ]

            if district not in applicable_districts:
                continue

        # Check the issue category
        issue_categories = [
            category.strip().lower()
            for category in scheme.issue_categories
        ]

        if issue not in issue_categories:
            continue

        matching_schemes.append(scheme)

    return matching_schemes
