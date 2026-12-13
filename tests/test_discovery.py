
from types import SimpleNamespace

from app.schemas.scheme import SchemeStatus
from app.services import scheme_discovery


def create_scheme(
    status=SchemeStatus.ACTIVE,
    states=None,
    districts=None,
    issues=None
):
    return SimpleNamespace(
        name="Test Scheme",
        status=status,
        applicable_states=states or ["Jharkhand"],
        applicable_districts=districts,
        issue_categories=issues or ["agriculture"]
    )


def test_active_matching_scheme_is_included(monkeypatch):
    scheme = create_scheme()
    monkeypatch.setattr(
        scheme_discovery, "load_schemes", lambda: [scheme]
    )

    result = scheme_discovery.discover_schemes(
        "Jharkhand", "East Singhbhum", "agriculture"
    )

    assert len(result) == 1


def test_inactive_scheme_is_excluded(monkeypatch):
    scheme = create_scheme(status=SchemeStatus.INACTIVE)
    monkeypatch.setattr(
        scheme_discovery, "load_schemes", lambda: [scheme]
    )

    result = scheme_discovery.discover_schemes(
        "Jharkhand", "East Singhbhum", "agriculture"
    )

    assert len(result) == 0


def test_wrong_state_is_excluded(monkeypatch):
    scheme = create_scheme(states=["Odisha"])
    monkeypatch.setattr(
        scheme_discovery, "load_schemes", lambda: [scheme]
    )

    result = scheme_discovery.discover_schemes(
        "Jharkhand", "East Singhbhum", "agriculture"
    )

    assert len(result) == 0


def test_wrong_district_is_excluded(monkeypatch):
    scheme = create_scheme(districts=["Ranchi"])
    monkeypatch.setattr(
        scheme_discovery, "load_schemes", lambda: [scheme]
    )

    result = scheme_discovery.discover_schemes(
        "Jharkhand", "East Singhbhum", "agriculture"
    )

    assert len(result) == 0


def test_wrong_issue_is_excluded(monkeypatch):
    scheme = create_scheme(issues=["education"])
    monkeypatch.setattr(
        scheme_discovery, "load_schemes", lambda: [scheme]
    )

    result = scheme_discovery.discover_schemes(
        "Jharkhand", "East Singhbhum", "agriculture"
    )

    assert len(result) == 0


def test_all_states_scheme_is_included(monkeypatch):
    scheme = create_scheme(states=["all"])
    monkeypatch.setattr(
        scheme_discovery, "load_schemes", lambda: [scheme]
    )

    result = scheme_discovery.discover_schemes(
        "Odisha", "Khordha", "agriculture"
    )

    assert len(result) == 1
