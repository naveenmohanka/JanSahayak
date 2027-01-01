"""Keep applicant instructions separate from grant disbursement evidence."""
import json
import re

from scripts.candidate_research import text_key
from scripts.dic_sections import COIR, row_label, section_quote

# Require an affirmative, explicit instruction from the same section. Do not
# infer submission steps from a list of documents or the name of a benefit.
DIRECTIVE = re.compile(
    r"(?:[IVX]+\.\s+)?The promoter should (?:produce the sanction letter|"
    r"submit an under taking letter)\b[^.!?]*\.\Z", re.I)


def is_payout(line):
    return "will be released to the bank" in text_key(line)


def letter_steps(eligibility):
    return [line for line in eligibility if isinstance(line, str) and DIRECTIVE.fullmatch(line)]


def separate_steps(candidate, document, facts):
    """Only use source-quoted fields. Full validation and review still follow."""
    if document.get("url") != COIR or not section_quote(candidate, document):
        return facts
    steps = [s for s in facts["application_steps"] if not is_payout(s)]
    if not steps:
        steps = letter_steps(facts["eligibility"])
    return {**facts, "application_steps": steps}


def reindex_steps(row):
    """Reclassify existing approved quotes only; do not refresh or promote a row."""
    if (row.get("classification") != "VERIFIED_SCHEME" or row.get("verification_method") != "AI_SOURCE_CHECKED"
            or row.get("official_information_url") != COIR or row.get("field_source_urls")
            or (row.get("analysis") or {}).get("engine") != "autonomous-v1"):
        return None
    steps = row.get("application_steps")
    if (not steps or steps != row.get("benefits") or not all(is_payout(s) for s in steps)):
        return None
    refs = row.get("source_references") or []
    sources = [ref for ref in refs if ref.get("url") == COIR and ref.get("source_type") == "scheme_detail"]
    if len(sources) != 1:
        return None
    source = sources[0]
    evidence = source.get("evidence") or {}
    label = row_label(row, COIR)
    if (not label or evidence.get("identity") != label or evidence.get("validation") != "autonomous-v1"
            or evidence.get("application_steps") != steps or evidence.get("benefits") != steps
            or evidence.get("eligibility") != row.get("eligibility_evidence")
            or evidence.get("field_source_urls")):
        return None
    directions = letter_steps(evidence.get("eligibility") or [])
    if (len(directions) != 2 or not any("produce the sanction letter" in s for s in directions)
            or not any("submit an under taking letter" in s for s in directions)):
        return None
    from scripts.normalize_catalogue import stable_content_hash
    updated = {**source, "evidence": {**evidence, "application_steps": directions,
                                      "application_steps_from": "approved_eligibility_quotes"}}
    result = {**row, "application_steps": directions,
              "source_references": [updated if ref is source else ref for ref in refs]}
    result["content_hash"] = stable_content_hash(result)
    return result


def reconcile_steps(db, reviewed):
    """Version the correction under the catalogue lock after checking current evidence."""
    ids = [row["canonical_id"] for row in reviewed if reindex_steps(row)]
    if not ids:
        return {}
    from scripts.normalize_catalogue import persist_records
    db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
    current = db.execute(
        """SELECT record FROM jansahayak.normalized_schemes
           WHERE canonical_id = ANY(%s) AND classification='VERIFIED_SCHEME' FOR UPDATE""",
        (ids,)).fetchall()
    records = (json.loads(row) if isinstance(row, str) else row for (row,) in current)
    corrected = [item for row in records if (item := reindex_steps(row))]
    if corrected:
        persist_records(corrected, [], {"input_sightings": len(corrected),
                        "possible_duplicate_groups": 0, "source_failures_by_type": {}}, db)
    return {row["canonical_id"]: row for row in corrected}
