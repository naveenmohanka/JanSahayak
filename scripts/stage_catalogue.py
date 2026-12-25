"""Stage reviewed discovery records locally, without modifying the live catalogue.

From the backend root run python -m scripts.stage_catalogue batch.json proposed.json
with a JSON array of new Scheme objects. Review the diff against data/schemes.json
before replacing it in a PR. The output path must be new. No network access.
"""

import argparse
import json
from datetime import date
from pathlib import Path

from app.schemas.scheme import Scheme, SchemeLevel, SchemeStatus
from app.services.scheme_catalogue import SCHEMES_FILE, load_bundled_schemes


def normalized(value):
    return " ".join(value.casefold().split())


def validate_record(item, today):
    if not isinstance(item, dict) or item.keys() - Scheme.model_fields.keys():
        raise ValueError("Expected a scheme object with known fields")
    scheme = Scheme.model_validate(item)
    if not scheme.scheme_id.strip() or scheme.scheme_id != scheme.scheme_id.strip():
        raise ValueError("Use a nonempty ID without surrounding whitespace")
    if not normalized(scheme.name) or not any(map(normalized, scheme.issue_categories)):
        raise ValueError("Name and discovery terms are required")
    states = {normalized(state) for state in scheme.applicable_states}
    if not states or "" in states or ("all" in states and len(states) > 1):
        raise ValueError("Invalid state scope")
    if scheme.government_level == SchemeLevel.STATE and "all" in states:
        raise ValueError("State programmes require explicit state names")
    districts = scheme.applicable_districts
    if districts is not None and (not districts or not all(map(normalized, districts))):
        raise ValueError("Use null or explicit district names")
    if scheme.status != SchemeStatus.ACTIVE or not scheme.application_url:
        raise ValueError("Supply a reviewed active record and an application route")
    if scheme.eligibility_criteria or scheme.eligibility_rule_groups or scheme.availability_records:
        raise ValueError("Submit eligibility and availability logic for separate review")
    refs = {ref.source_id: ref for ref in scheme.source_references}
    if not refs or len(refs) != len(scheme.source_references):
        raise ValueError("Supply unique source references")
    if not scheme.last_verified or scheme.last_verified > today:
        raise ValueError("Missing or future review date")
    urls = {ref.url for ref in refs.values()}
    if scheme.official_source not in urls or scheme.application_url not in urls:
        raise ValueError("Cite both official and application URLs")
    if any(ref.url.scheme != "https" or ref.verified_on > today for ref in refs.values()):
        raise ValueError("Check source protocols and verification dates")
    for step in scheme.online_application_steps + scheme.offline_application_steps:
        if step.source_reference_id not in refs:
            raise ValueError("Application step has no matching source")
    return scheme


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("batch", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    existing = load_bundled_schemes()
    ids = {scheme.scheme_id.casefold() for scheme in existing}
    names = {normalized(scheme.name) for scheme in existing}
    batch = json.loads(args.batch.read_text(encoding="utf-8"))
    if not isinstance(batch, list) or not batch:
        parser.error("Expected a nonempty JSON array")
    for index, item in enumerate(batch, 1):
        try:
            scheme = validate_record(item, date.today())
        except ValueError as error:
            parser.error(f"Record {index}: {error}")
        key, name = scheme.scheme_id.casefold(), normalized(scheme.name)
        if key in ids or name in names:
            parser.error(f"Record {index} duplicates an ID or name")
        ids.add(key)
        names.add(name)
    original = json.loads(SCHEMES_FILE.read_text(encoding="utf-8"))
    proposed = json.dumps(original + batch, ensure_ascii=False, indent=4, allow_nan=False)
    with args.output.open("x", encoding="utf-8") as output:
        output.write(proposed + "\n")


if __name__ == "__main__":
    main()
