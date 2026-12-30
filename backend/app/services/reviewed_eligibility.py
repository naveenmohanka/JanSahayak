"""Versioned, source-verified partial screens; never activate extracted candidates."""
import logging
import re
from pathlib import Path
from typing import Literal

from pydantic import BaseModel, ConfigDict, StrictBool, Field, model_validator

from app.schemas.scheme import EligibilityCondition, EligibilityRuleGroup, SourceReference

RULE_PACKS = Path(__file__).resolve().parents[2] / "data" / "reviewed_eligibility.json"
PREFIX = "reviewed-partial-"


class ReviewedCondition(BaseModel):
    model_config = ConfigDict(extra="forbid")
    field: str = Field(pattern=r"^[a-z][a-z0-9_]{1,99}$")
    value: StrictBool
    description: str = Field(min_length=10, max_length=500)
    evidence: str = Field(min_length=10, max_length=1000)


class ReviewedPack(BaseModel):
    model_config = ConfigDict(extra="forbid")
    scheme_id: str
    expected_name: str
    expected_level: Literal["central", "state"]
    expected_states: list[str] = Field(min_length=1)
    source: SourceReference
    conditions: list[ReviewedCondition] = Field(min_length=1, max_length=20)
    manual_review: str = Field(min_length=20, max_length=1000)

    @model_validator(mode="after")
    def check_evidence(self):
        url = self.source.url
        host = url.host or ""
        if (url.scheme != "https" or url.username or url.password
                or not (host.endswith(".gov.in") or host.endswith(".nic.in"))):
            raise ValueError("Partial rules require an official HTTPS government source")
        if not self.source.source_id.startswith("reviewed-"):
            raise ValueError("Expected a unique reviewed source ID")
        fields = [condition.field for condition in self.conditions]
        if len(fields) != len(set(fields)) or any(
            re.search(r"(^|_)(aadhaar_number|phone|email|password|otp|pan_number)($|_)", f)
            for f in fields
        ):
            raise ValueError("Duplicate or sensitive identity field")
        return self

    def group(self):
        group_id = PREFIX + self.scheme_id.lower()
        conditions = [
            EligibilityCondition(
                condition_id=f"{group_id}-{condition.field}", field=condition.field,
                operator="eq", value=condition.value, description=condition.description,
                source_reference_id=self.source.source_id,
            ) for condition in self.conditions
        ]
        # A mandatory unresolved condition ensures supported answers alone
        # can never establish a positive eligibility result.
        conditions.append(EligibilityCondition(
            condition_id=f"{group_id}-manual", field=f"{group_id}-manual",
            description=self.manual_review, evaluation_mode="manual",
            source_reference_id=self.source.source_id,
        ))
        return EligibilityRuleGroup(
            group_id=group_id, operator="all", rule_type="inclusion",
            description="Partial screening only; official verification required.",
            conditions=conditions,
        )


class Manifest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    schema_version: Literal[1]
    review_status: Literal["source_verified_partial"]
    packs: list[ReviewedPack]

    @model_validator(mode="after")
    def unique_packs(self):
        for values in ([p.scheme_id for p in self.packs],
                       [p.source.source_id for p in self.packs]):
            if len(values) != len(set(values)):
                raise ValueError("Duplicate scheme or reviewed source ID")
        return self


def load_reviewed_packs():
    # This is version-controlled input, not scraped evidence or an API payload.
    return Manifest.model_validate_json(RULE_PACKS.read_text(encoding="utf-8")).packs


def _same_states(a, b):
    return {s.casefold() for s in a} == {s.casefold() for s in b}


def apply_reviewed_packs(schemes):
    """Add only to the exact active curated record, never overwrite rules."""
    try:
        packs = {pack.scheme_id: pack for pack in load_reviewed_packs()}
    except (OSError, ValueError):
        logging.warning("Reviewed eligibility manifest unavailable or invalid; no packs activated.")
        return schemes
    result = []
    for scheme in schemes:
        pack = packs.get(scheme.scheme_id)
        if (pack and scheme.status.value == "active"
                and scheme.name == pack.expected_name
                and scheme.government_level.value == pack.expected_level
                and _same_states(scheme.applicable_states, pack.expected_states)
                and not scheme.applicable_districts
                and not scheme.eligibility_criteria and not scheme.eligibility_rule_groups
                and pack.source.source_id not in {s.source_id for s in scheme.source_references}):
            scheme = scheme.model_copy(update={
                "eligibility_rule_groups": [pack.group()],
                "source_references": [*scheme.source_references, pack.source],
            })
        result.append(scheme)
    return result


def hydrate_normalized_records(records, curated):
    """Expose the same reviewed rules on stored normalized records at read time."""
    screens = {s.scheme_id: s for s in curated if any(
        g.group_id.startswith(PREFIX) for g in s.eligibility_rule_groups
    )}
    result = []
    for record in records:
        scheme = screens.get(record.canonical_id)
        if (scheme and record.classification == "VERIFIED_SCHEME"
                and record.canonical_name == scheme.name
                and record.government_level == scheme.government_level.value
                and _same_states(record.applicable_states, scheme.applicable_states)
                and record.geographic_scope_known and not record.applicable_districts
                and not record.eligibility_conditions and not record.eligibility_rule_groups):
            source_ids = {s.get("source_id") for s in record.source_references}
            new_sources = [s.model_dump(mode="json") for s in scheme.source_references
                           if s.source_id.startswith("reviewed-") and s.source_id not in source_ids]
            if new_sources:
                record = record.model_copy(update={
                    "eligibility_rule_groups": [g.model_dump(mode="json")
                                                for g in scheme.eligibility_rule_groups],
                    "source_references": [*record.source_references, *new_sources],
                })
        result.append(record)
    return result
