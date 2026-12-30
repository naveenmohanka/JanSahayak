from app.services.scheme_catalogue import load_schemes
from app.schemas.scheme import SchemeStatus
from app.engine.application_lifecycle import recommendable, india_today


def _matches_location_and_issue(scheme, state, district, issue):
    state = state.strip().lower()
    district = district.strip().lower()
    issue = issue.strip().lower()

    applicable_states = [
        value.strip().lower()
        for value in scheme.applicable_states
    ]

    state_matches = "all" in applicable_states or state in applicable_states

    if not state_matches:
        return False

    if scheme.applicable_districts:
        applicable_districts = [
            value.strip().lower()
            for value in scheme.applicable_districts
        ]

        if district not in applicable_districts:
            return False

    issue_categories = [
        value.strip().lower()
        for value in scheme.issue_categories
    ]

    return issue in issue_categories


def discover_schemes(state: str, district: str, issue: str):
    """Return matching active schemes only."""

    schemes = load_schemes()
    today = india_today()

    return [
        scheme
        for scheme in schemes
        if scheme.status == SchemeStatus.ACTIVE and recommendable(scheme, today)
        and _matches_location_and_issue(scheme, state, district, issue)
    ]


def discover_excluded_schemes(state: str, district: str, issue: str):
    """Return inactive or application-window-excluded matches."""

    schemes = load_schemes()
    today = india_today()

    return [
        scheme
        for scheme in schemes
        if (scheme.status != SchemeStatus.ACTIVE or not recommendable(scheme, today))
        and _matches_location_and_issue(scheme, state, district, issue)
    ]