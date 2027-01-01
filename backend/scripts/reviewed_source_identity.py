"""Narrow, source-bound aliases reviewed for specific scheme identities."""
import json
from pathlib import Path

from scripts.candidate_research import text_key, title_in
from scripts import dic_sections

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
    if document.get("url") in dic_sections.PAGES:
        return identity == dic_sections.section_quote(candidate, document)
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


def component_entry(candidate):
    """Require the reviewed parent, scope and attached official detail link."""
    meta = candidate.get("hf_import") or {}
    if meta.get("state_hint") != "Puducherry":
        return None
    details = {ref.get("url") for ref in candidate.get("source_references") or []
               if ref.get("source_type") == "scheme_detail"}
    name = text_key(candidate.get("canonical_name", ""))
    return next((e for e in entries() if e["scope"] == meta["state_hint"]
                 and e.get("page_title") and e["url"] in details
                 and text_key(e["canonical_name"]) == name), None)


def component_quote(candidate, document):
    """Copy a DIC title only when the breadcrumb and page heading repeat it."""
    if document.get("url") in dic_sections.PAGES:
        return dic_sections.section_quote(candidate, document)
    entry = component_entry(candidate)
    if not entry or entry["url"] != document.get("url"):
        return None
    label = entry["official_names"][0]
    text = document.get("text", "")[:1200]
    if (text.startswith(entry["page_title"] + " ")
            and f"Home » {label} {label} " in text
            and reviewed_identity(candidate, document, label)):
        return label
    return None


def component_retry(candidate, previous):
    """Only retry otherwise complete component extractions once, via the normal queue."""
    diagnostics = previous.get("diagnostics") or {}
    if (previous.get("result") != "identity_not_grounded"
            or diagnostics.get("component_title_checked")
            or candidate.get("classification") != "NEEDS_REVIEW"
            or previous.get("engine") != "autonomous-v1"):
        return False
    gaps = diagnostics.get("validation_gaps") or []
    return (len(gaps) == 1 and gaps[0].get("reason") == "identity_not_grounded"
            and gaps[0].get("identity_quote_grounded") is False
            and gaps[0].get("missing_core") == [] and gaps[0].get("scope_quote_grounded") is True
            and component_entry(candidate) is not None)
