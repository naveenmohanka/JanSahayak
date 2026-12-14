
import json
import pytest

from app.services.scheme_catalogue import (
    load_schemes,
    SchemeCatalogueError,
)
from app.services import scheme_catalogue


def valid_scheme():
    return {
        "scheme_id": "TEST-001",
        "name": "Test Government Scheme",
        "government_level": "central",
        "applicable_states": ["all"],
        "applicable_districts": None,
        "issue_categories": ["agriculture"],
        "description": "Test scheme description.",
        "benefits": ["Financial assistance"],
        "eligibility_criteria": [],
        "required_documents": [],
        "official_source": "https://example.gov.in/",
        "last_verified": "2026-12-14",
        "status": "active"
    }


def write_catalogue(tmp_path, monkeypatch, data):
    catalogue_file = tmp_path / "schemes.json"
    catalogue_file.write_text(
        json.dumps(data),
        encoding="utf-8"
    )

    monkeypatch.setattr(
        scheme_catalogue,
        "SCHEMES_FILE",
        catalogue_file
    )


def test_valid_catalogue_loads(tmp_path, monkeypatch):
    write_catalogue(tmp_path, monkeypatch, [valid_scheme()])

    schemes = load_schemes()

    assert len(schemes) == 1
    assert schemes[0].scheme_id == "TEST-001"


def test_duplicate_scheme_ids_are_rejected(tmp_path, monkeypatch):
    scheme1 = valid_scheme()
    scheme2 = valid_scheme()
    scheme2["name"] = "Another Scheme"

    write_catalogue(tmp_path, monkeypatch, [scheme1, scheme2])

    with pytest.raises(SchemeCatalogueError, match="Duplicate scheme_id"):
        load_schemes()


def test_invalid_official_url_is_rejected(tmp_path, monkeypatch):
    scheme = valid_scheme()
    scheme["official_source"] = "not-a-valid-url"

    write_catalogue(tmp_path, monkeypatch, [scheme])

    with pytest.raises(SchemeCatalogueError):
        load_schemes()


def test_invalid_date_is_rejected(tmp_path, monkeypatch):
    scheme = valid_scheme()
    scheme["last_verified"] = "not-a-date"

    write_catalogue(tmp_path, monkeypatch, [scheme])

    with pytest.raises(SchemeCatalogueError):
        load_schemes()


def test_invalid_status_is_rejected(tmp_path, monkeypatch):
    scheme = valid_scheme()
    scheme["status"] = "pending"

    write_catalogue(tmp_path, monkeypatch, [scheme])

    with pytest.raises(SchemeCatalogueError):
        load_schemes()


def test_missing_required_field_is_rejected(tmp_path, monkeypatch):
    scheme = valid_scheme()
    del scheme["name"]

    write_catalogue(tmp_path, monkeypatch, [scheme])

    with pytest.raises(SchemeCatalogueError):
        load_schemes()


def test_non_list_catalogue_is_rejected(tmp_path, monkeypatch):
    write_catalogue(
        tmp_path,
        monkeypatch,
        {"scheme": valid_scheme()}
    )

    with pytest.raises(SchemeCatalogueError, match="JSON list"):
        load_schemes()
