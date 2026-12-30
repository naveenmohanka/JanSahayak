"""Project accepted normalized records into the legacy app/Mitra scheme contract."""
import json
from app.schemas.scheme import Scheme
from pydantic import ValidationError


ENGINES = ("autonomous-v1", "bihar-reviewed-v1", "state-reviewed-v1")


def project(record):
    if isinstance(record, str):
        record = json.loads(record)
    if (record.get("classification") != "VERIFIED_SCHEME"
            or (record.get("analysis") or {}).get("engine") not in ENGINES
            or not record.get("geographic_scope_known")):
        return None
    key = record["canonical_id"]
    source = record["official_information_url"]
    verified = record["last_verified_at"]
    category = record.get("category") or "other"
    level = record["government_level"]
    offline = record.get("application_channel") == "offline"
    steps = [{"step_id": key + "-" + str(i), "step_number": i,
              "title": "Official application guidance", "description": text,
              "source_reference_id": key + "-source"}
             for i, text in enumerate(record["application_steps"], 1)]
    return Scheme(
        scheme_id=key, name=record["canonical_name"], government_level=level,
        applicable_states=record["applicable_states"], applicable_districts=record["applicable_districts"],
        category=category, issue_categories=[category], description=record["description"],
        benefits=record["benefits"], required_documents=record["required_documents"],
        eligibility_criteria=[{"field": "official_review", "description": text,
                               "evaluation_mode": "manual", "source_reference_id": key + "-source"}
                              for text in record["eligibility_evidence"]],
        application_url=record.get("official_application_url"),
        application_window=record.get("application_window"),
        online_application_steps=[] if offline else steps,
        offline_application_steps=steps if offline else [],
        official_source=source, last_verified=verified, status="active",
        source_references=[{"source_id": key + "-source", "field": "scheme_information",
                            "source_name": "Official government source", "url": source,
                            "verified_on": verified}],
        availability_note="Source-backed information; individual eligibility and application availability require official confirmation.",
    )


def load_autonomous_schemes(db):
    rows = db.execute(
        "SELECT record FROM jansahayak.normalized_schemes WHERE classification='VERIFIED_SCHEME' "
        "AND record->'analysis'->>'engine' = ANY(%s)", (list(ENGINES),)
    ).fetchall()
    schemes = []
    for (raw,) in rows:
        try:
            scheme = project(raw)
            if scheme is not None:
                schemes.append(scheme)
        except (ValidationError, ValueError, TypeError, KeyError):
            continue
    return schemes
