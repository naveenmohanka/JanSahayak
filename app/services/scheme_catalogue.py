import json
import logging
import os
from pathlib import Path

from pydantic import ValidationError
from app.schemas.scheme import Scheme
from app.services.reviewed_eligibility import apply_reviewed_packs


PROJECT_ROOT = Path(__file__).resolve().parents[2]
SCHEMES_FILE = PROJECT_ROOT / "data" / "schemes.json"


class SchemeCatalogueError(ValueError):
    """Raised when the scheme catalogue contains invalid data."""


def load_schemes():
    dsn = os.getenv("CATALOGUE_DATABASE_URL")
    if dsn:
        try:
            import psycopg
            from catalogue_tls import connect, safe_reason

            with connect(dsn, timeout=5) as db:
                rows = db.execute(
                    "SELECT record FROM jansahayak.schemes ORDER BY position, scheme_id"
                ).fetchall()
            if not rows:
                raise SchemeCatalogueError("Empty database catalogue")
            schemes = apply_reviewed_packs(validate_schemes([row[0] for row in rows]))
            # A reviewed bundled window takes precedence over a stale DB copy.
            with SCHEMES_FILE.open(encoding="utf-8") as source:
                from app.schemas.application_lifecycle import ApplicationWindow
                windows = {item["scheme_id"]: ApplicationWindow.model_validate(item["application_window"])
                           for item in json.load(source) if item.get("application_window") is not None}
            schemes = [s.model_copy(update={"application_window": windows[s.scheme_id]})
                       if s.scheme_id in windows else s for s in schemes]
            logging.getLogger("uvicorn.error").info(
                "Catalogue source=postgresql records=%d active=%d",
                len(schemes), sum(s.status.value == "active" for s in schemes),
            )
            return schemes
        except (ImportError, SchemeCatalogueError, ValueError, OSError):
            logging.warning("Database catalogue unavailable or invalid. Using bundled data.")
        except psycopg.Error as exc:
            logging.warning(
                "Catalogue read failed (%s, SQLSTATE %s). Using bundled data.",
                safe_reason(exc), exc.sqlstate or "unavailable",
            )
    return load_bundled_schemes()


def load_bundled_schemes():
    try:
        with open(SCHEMES_FILE, "r", encoding="utf-8") as file:
            scheme_data = json.load(file)

    except FileNotFoundError as exc:
        raise SchemeCatalogueError("Scheme catalogue not found.") from exc
    except json.JSONDecodeError as exc:
        raise SchemeCatalogueError(f"Invalid catalogue JSON: {exc}") from exc
    except OSError as exc:
        raise SchemeCatalogueError(f"Unable to read catalogue: {exc}") from exc

    return apply_reviewed_packs(validate_schemes(scheme_data))


def validate_schemes(scheme_data):
    if not isinstance(scheme_data, list):
        raise SchemeCatalogueError("Scheme catalogue must contain a JSON list.")

    schemes = []
    seen_ids = set()

    for index, item in enumerate(scheme_data, start=1):
        if not isinstance(item, dict):
            raise SchemeCatalogueError(
                f"Scheme entry at position {index} must be a JSON object."
            )

        scheme_id = item.get("scheme_id")

        if not isinstance(scheme_id, str) or not scheme_id.strip():
            raise SchemeCatalogueError(
                f"Invalid scheme_id at position {index}."
            )

        scheme_id = scheme_id.strip()

        if scheme_id in seen_ids:
            raise SchemeCatalogueError(
                f"Duplicate scheme_id found: {scheme_id}"
            )

        try:
            scheme = Scheme(**item)
        except ValidationError as exc:
            raise SchemeCatalogueError(
                f"Invalid scheme at position {index} (ID: {scheme_id}): {exc}"
            ) from exc

        seen_ids.add(scheme_id)
        schemes.append(scheme)

    return schemes
