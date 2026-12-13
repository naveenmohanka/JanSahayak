
import json
from pathlib import Path

from app.schemas.scheme import Scheme


# Locate the schemes.json file
PROJECT_ROOT = Path(__file__).resolve().parents[2]
SCHEMES_FILE = PROJECT_ROOT / "data" / "schemes.json"


def load_schemes():
    """Load and validate all schemes from the JSON catalogue."""

    with open(SCHEMES_FILE, "r", encoding="utf-8") as file:
        scheme_data = json.load(file)

    if not isinstance(scheme_data, list):
        raise ValueError("Scheme catalogue must contain a JSON list.")

    schemes = []

    for item in scheme_data:
        schemes.append(Scheme(**item))

    return schemes
