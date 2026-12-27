import json
import logging
import os
from pathlib import Path

from pydantic import ValidationError
from app.schemas.scheme import Scheme
from app.services.reviewed_documents import apply_documents
from app.services.autonomous_scheme_projection import load_autonomous_schemes
from app.services.reviewed_eligibility import apply_reviewed_packs
from app.services.reviewed_application_windows import apply_reviewed_windows, load_reviewed_windows, database_reviewed_windows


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
                reviewed = database_reviewed_windows(db, load_reviewed_windows())
                autonomous = load_autonomous_schemes(db)
            if not rows:
                raise SchemeCatalogueError("Empty database catalogue")
            schemes = apply_reviewed_packs(validate_schemes([row[0] for row in rows]))
            schemes = apply_reviewed_windows(schemes, reviewed)
            existing_ids = {scheme.scheme_id for scheme in schemes}
            schemes.extend(scheme for scheme in autonomous if scheme.scheme_id not in existing_ids)
            logging.getLogger("uvicorn.error").info(
                "Catalogue source=postgresql records=%d active=%d",
                len(schemes), sum(s.status.value == "active" for s in schemes),
            )
            return apply_documents(schemes)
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

    return apply_documents(apply_reviewed_windows(apply_reviewed_packs(validate_schemes(scheme_data))))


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
