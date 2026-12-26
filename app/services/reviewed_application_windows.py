"""Explicitly reviewed source-backed application windows, separate from discovered dates."""
import json
from pathlib import Path
from app.engine.application_lifecycle import india_today

from app.schemas.application_lifecycle import ApplicationWindow

WINDOWS_FILE = Path(__file__).resolve().parents[2] / "data" / "application_windows.json"


def load_reviewed_windows():
    manifest = json.loads(WINDOWS_FILE.read_text(encoding="utf-8"))
    if manifest.get("schema_version") != 1 or not isinstance(manifest.get("windows"), dict):
        raise ValueError("Invalid application window manifest")
    windows = {}
    for scheme_id, evidence in manifest["windows"].items():
        window = ApplicationWindow.model_validate(evidence)
        if not str(window.source_url).startswith("https://") or not evidence.get("evidence_note"):
            raise ValueError("A reviewed window requires official HTTPS evidence and review note")
        windows[scheme_id] = window
    return windows


def prefer_reviewed_window(seed, checked, today=None):
    """Only the same reviewed rolling pathway may renew the seed's evidence date."""
    if seed is None:
        return checked
    if checked is None or seed.mode != "rolling":
        return seed
    if (checked.mode == seed.mode and checked.source_url == seed.source_url
            and checked.opens_on == seed.opens_on and checked.closes_on == seed.closes_on
            and seed.verified_on <= checked.verified_on <= (today or india_today())
            and (checked.checked_on or checked.verified_on) <= (today or india_today())
            and ((checked.checked_on or checked.verified_on) > seed.verified_on
                 or checked.checked_on == seed.verified_on)):
        return checked
    return seed


def database_reviewed_windows(db, seeds):
    """Read only known reviewed records; discovery rows cannot refresh a window."""
    seeds = {key: value for key, value in seeds.items() if value is not None}
    if not seeds:
        return {}
    rows = db.execute(
        "SELECT record FROM jansahayak.normalized_schemes "
        "WHERE classification='VERIFIED_SCHEME' AND canonical_id = ANY(%s)",
        (list(seeds),),
    ).fetchall()
    result = dict(seeds)
    for (record,) in rows:
        if isinstance(record, str):
            record = json.loads(record)
        if not isinstance(record, dict):
            continue
        key = record.get("canonical_id")
        if key not in seeds or not record.get("application_window"):
            continue
        try:
            checked = ApplicationWindow.model_validate(record["application_window"])
        except ValueError:
            continue
        result[key] = prefer_reviewed_window(seeds[key], checked)
    return result


def apply_reviewed_windows(schemes, reviewed=None):
    if reviewed is None:
        reviewed = load_reviewed_windows()
    return [
        scheme.model_copy(update={"application_window": reviewed[scheme.scheme_id]})
        if scheme.scheme_id in reviewed else scheme for scheme in schemes
    ]
