"""Explicitly reviewed source-backed application windows, separate from discovered dates."""
import json
from pathlib import Path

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


def apply_reviewed_windows(schemes):
    reviewed = load_reviewed_windows()
    return [
        scheme.model_copy(update={"application_window": reviewed[scheme.scheme_id]})
        if scheme.scheme_id in reviewed else scheme for scheme in schemes
    ]
