"""Validated, read-only access to the Batch 11 Bihar eligibility rule pack."""
from __future__ import annotations

import gzip
import json
from functools import lru_cache
from pathlib import Path
from typing import Any

from app.services.bihar_prescreen_inputs import (
    PrescreenInputError, public_fields, validate_profile, validate_profile_keys,
)


PROJECT_ROOT = Path(__file__).resolve().parents[2]
RULE_PACK_FILE = PROJECT_ROOT / "data" / "bihar_scheme_eligibility_rules_batch_11.json.gz"
CANONICAL_MAPPING_FILE = PROJECT_ROOT / "data" / "bihar_eligibility_canonical_mapping.json"
CANONICAL_CATALOGUE_FILE = PROJECT_ROOT / "data" / "schemes.json"


@lru_cache(maxsize=1)
def load_rule_pack() -> dict[str, Any]:
    try:
        data = json.loads(gzip.decompress(RULE_PACK_FILE.read_bytes()).decode("utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise RuntimeError("Bihar eligibility rule pack is unavailable or invalid") from exc

    rules = data.get("rule_sets")
    if not isinstance(rules, list) or not rules:
        raise RuntimeError("Bihar eligibility rule pack has no rule sets")
    ids = [rule.get("rule_id") for rule in rules]
    if len(ids) != len(set(ids)) or any(not value for value in ids):
        raise RuntimeError("Bihar eligibility rule pack has duplicate or missing rule IDs")

    source_ids = {item.get("source_id") for item in data.get("sources", [])}
    for rule in rules:
        if not rule.get("input_fields") or not rule.get("rule_groups"):
            raise RuntimeError(f"Rule {rule.get('rule_id')} has no fields or groups")
        declared_fields = {item.get("field") for item in rule["input_fields"]}
        for group in rule["rule_groups"]:
            if not group.get("all_of"):
                raise RuntimeError(f"Rule {rule['rule_id']} contains an empty group")
            for condition in group["all_of"]:
                if condition.get("source_id") not in source_ids:
                    raise RuntimeError(f"Rule {rule['rule_id']} references an unknown source")
                if condition.get("field") not in declared_fields:
                    raise RuntimeError(f"Rule {rule['rule_id']} uses an undeclared input field")
                if condition.get("op") not in {"eq", "neq", "lt", "lte", "gt", "gte", "in", "not_in"}:
                    raise RuntimeError(f"Rule {rule['rule_id']} uses an unsupported operator")
    # Validate mappings on the initial rule-pack load; corrupt mappings fail closed.
    load_canonical_mappings()
    return data


@lru_cache(maxsize=1)
def load_canonical_mappings() -> dict[str, dict[str, Any]]:
    try:
        payload = json.loads(CANONICAL_MAPPING_FILE.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise RuntimeError("Canonical scheme mapping is unavailable or invalid") from exc
    if payload.get("schema_version") != 1 or not isinstance(payload.get("mappings"), list):
        raise RuntimeError("Canonical scheme mapping has an unsupported schema")
    mapping_rows = payload["mappings"]
    ids = [row.get("rule_id") for row in mapping_rows]
    if len(ids) != len(set(ids)) or any(not value for value in ids):
        raise RuntimeError("Canonical scheme mapping contains duplicate or missing rule IDs")
    pack_rows = load_rule_pack_uncached_ids()
    pack_by_id = {row.get("rule_id"): row for row in pack_rows}
    pack_ids = set(pack_by_id)
    if set(ids) != pack_ids:
        raise RuntimeError("Canonical scheme mapping does not cover the complete rule pack")

    try:
        catalogue = json.loads(CANONICAL_CATALOGUE_FILE.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise RuntimeError("Canonical scheme catalogue is unavailable or invalid") from exc
    canonical_ids = {
        item.get("scheme_id") for item in catalogue
        if isinstance(item, dict) and isinstance(item.get("scheme_id"), str)
    }

    for row in mapping_rows:
        pack_row = pack_by_id[row["rule_id"]]
        if row.get("external_catalogue_record_id") != pack_row.get("catalogue_record_id"):
            raise RuntimeError("Canonical mapping external catalogue ID does not match its rule pack")
        canonical_id = row.get("canonical_scheme_id")
        if canonical_id is not None:
            if not isinstance(canonical_id, str) or not canonical_id.strip():
                raise RuntimeError("Canonical scheme IDs must be non-empty strings or null")
            if canonical_id not in canonical_ids:
                raise RuntimeError(f"Canonical scheme ID {canonical_id} is absent from data/schemes.json")
    return {row["rule_id"]: row for row in mapping_rows}


def load_rule_pack_uncached_ids() -> list[dict[str, Any]]:
    # Read only the ID list to avoid recursive use of load_rule_pack().
    try:
        payload = json.loads(gzip.decompress(RULE_PACK_FILE.read_bytes()).decode("utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise RuntimeError("Bihar eligibility rule pack is unavailable or invalid") from exc
    return payload.get("rule_sets", [])


def get_canonical_mapping(rule_id: str) -> dict[str, Any]:
    mapping = load_canonical_mappings().get(rule_id)
    if mapping is None:
        return {
            "canonical_scheme_id": None,
            "mapping_status": "not_mapped",
            "mapping_note": "No canonical mapping is available.",
        }
    return {
        "canonical_scheme_id": mapping.get("canonical_scheme_id"),
        "mapping_status": mapping.get("mapping_status"),
        "mapping_note": mapping.get("mapping_note", ""),
    }


def list_prescreen_rules() -> list[dict[str, Any]]:
    """Return safe metadata needed to build scheme-specific questionnaires."""
    return [
        {
            "rule_id": rule["rule_id"],
            "catalogue_record_id": rule["catalogue_record_id"],
            **get_canonical_mapping(rule["rule_id"]),
            "scheme_name": rule["scheme_name"],
            "rule_status": rule["rule_status"],
            "evaluation_enabled": rule.get("rule_status") != "historical_cycle_rules_only",
            "logic_readiness": rule["logic_readiness"],
            "evaluation_mode": rule["evaluation_mode"],
            "input_fields": public_fields(rule),
            "scheme_cycle_note": rule.get("scheme_cycle_note", ""),
        }
        for rule in load_rule_pack()["rule_sets"]
    ]


def get_prescreen_rule(rule_id: str) -> dict[str, Any] | None:
    """Return one rule's public description, required fields and official sources."""
    data = load_rule_pack()
    rule = next((item for item in data["rule_sets"] if item["rule_id"] == rule_id), None)
    if rule is None:
        return None
    used_sources = {
        condition.get("source_id")
        for group in rule["rule_groups"]
        for condition in group["all_of"]
    }
    sources = [
        {
            "source_id": source["source_id"],
            "source_name": source["source_name"],
            "source_url": source["source_url"],
            "checked_on": source.get("checked_on"),
            "limitations": source.get("limitations", ""),
        }
        for source in data.get("sources", [])
        if source.get("source_id") in used_sources
    ]
    return {
        "rule_id": rule["rule_id"],
        "catalogue_record_id": rule["catalogue_record_id"],
        **get_canonical_mapping(rule["rule_id"]),
        "scheme_name": rule["scheme_name"],
        "rule_status": rule["rule_status"],
        "evaluation_enabled": rule.get("rule_status") != "historical_cycle_rules_only",
        "logic_readiness": rule["logic_readiness"],
        "evaluation_mode": rule["evaluation_mode"],
        "input_fields": public_fields(rule),
        "benefit_summary": rule.get("benefit_summary", ""),
        "documents_to_confirm": rule.get("documents_to_confirm", []),
        "scheme_cycle_note": rule.get("scheme_cycle_note", ""),
        "unknowns": rule.get("unknowns", []),
        "sources": sources,
        "sensitive_data_notice": (
            "Some questions may involve sensitive personal information. "
            "Ask only when the user chooses this scheme check and gives explicit consent."
        ),
    }
