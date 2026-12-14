
import json
from pathlib import Path

from pydantic import ValidationError
from app.schemas.scheme import Scheme


PROJECT_ROOT = Path(__file__).resolve().parents[2]
SCHEMES_FILE = PROJECT_ROOT / "data" / "schemes.json"


class SchemeCatalogueError(ValueError):
    """Raised when the scheme catalogue contains invalid data."""


def load_schemes():
    try:
        with open(SCHEMES_FILE, "r", encoding="utf-8") as file:
            scheme_data = json.load(file)

    except FileNotFoundError as exc:
        raise SchemeCatalogueError("Scheme catalogue not found.") from exc
    except json.JSONDecodeError as exc:
        raise SchemeCatalogueError(f"Invalid catalogue JSON: {exc}") from exc
    except OSError as exc:
        raise SchemeCatalogueError(f"Unable to read catalogue: {exc}") from exc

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
