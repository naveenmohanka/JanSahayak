"""Narrow, source-bound aliases reviewed for specific scheme identities."""
import json
from pathlib import Path

from scripts.candidate_research import text_key, title_in

REGISTRY = Path(__file__).resolve().parents[1] / "data/reviewed_source_identities.json"


def entries():
    return json.loads(REGISTRY.read_text(encoding="utf-8"))


def matching_entries(scope, url, document):
    """A reviewed alias is usable only on its exact official page."""
    for entry in entries():
        if entry["scope"] != scope or entry["url"] != url:
            continue
        names = entry["official_names"]
        heading = document.get("heading", "")
        if "page_title" in entry:
            # Short component labels also occur in site-wide navigation.
            # Require the reviewed title (including publisher) at the start.
            title = entry["page_title"]
            if heading == title or heading.startswith(title + " "):
                yield entry
        elif any(title_in(heading, name) for name in names):
            yield entry


def reviewed_identity(candidate, document, identity):
    if not identity:
        return False
    scope = (candidate.get("hf_import") or {}).get("state_hint")
    for entry in matching_entries(scope, document.get("url"), document):
        if (text_key(candidate["canonical_name"]) == text_key(entry["canonical_name"])
                and any(text_key(identity) == text_key(n) for n in entry["official_names"])):
            return True
    return False


def matching_candidates(scope, url, document, rows):
    for entry in matching_entries(scope, url, document):
        for row in rows:
            if text_key(row["canonical_name"]) == text_key(entry["canonical_name"]):
                yield row["canonical_id"]
