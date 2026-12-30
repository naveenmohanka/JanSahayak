"""Paginated access to normalized records with a curated fallback."""
import logging
import os
from datetime import timedelta
from app.engine.application_lifecycle import lifecycle, india_today, GRACE_DAYS
from typing import Optional

from app.services.reviewed_documents import hydrate_documents
from app.schemas.normalized_catalogue import NormalizedSchemeResponse
from app.services.scheme_catalogue import load_bundled_schemes
from app.services.reviewed_eligibility import hydrate_normalized_records
from app.services.reviewed_application_windows import prefer_reviewed_window, database_reviewed_windows


def _curated_record(scheme):
    record = NormalizedSchemeResponse(
        canonical_id=scheme.scheme_id,
        canonical_name=scheme.name,
        alternate_names=[],
        classification="VERIFIED_SCHEME" if scheme.status.value == "active" else "NEEDS_REVIEW",
        government_level=scheme.government_level.value,
        applicable_states=scheme.applicable_states,
        applicable_districts=scheme.applicable_districts or [],
        geographic_scope_known=bool(scheme.applicable_states),
        ministry=scheme.department_name,
        category=scheme.category or (scheme.issue_categories[0] if scheme.issue_categories else None),
        description=scheme.description,
        benefits=scheme.benefits,
        eligibility_evidence=[],
        eligibility_conditions=[item.model_dump(mode="json") for item in scheme.eligibility_criteria],
        eligibility_rule_groups=[item.model_dump(mode="json") for item in scheme.eligibility_rule_groups],
        required_documents=scheme.required_documents,
        required_document_details=[d.model_dump(mode="json") for d in scheme.required_document_details],
        application_steps=[
            *[item.model_dump(mode="json") for item in scheme.online_application_steps],
            *[item.model_dump(mode="json") for item in scheme.offline_application_steps],
        ],
        official_information_url=scheme.official_source,
        official_application_url=scheme.application_url,
        application_deadline=getattr(scheme, "application_deadline", None),
        application_window=getattr(scheme, "application_window", None),
        source_references=[item.model_dump(mode="json") for item in scheme.source_references],
        last_verified_at=scheme.last_verified,
        version=1,
    )
    return _with_lifecycle(record)


def _with_lifecycle(record, today=None, curated_window=None):
    # Only reviewed records may assert a current application window. A date extracted
    # from candidate text is not enough to establish applicability or an open window.
    window = prefer_reviewed_window(curated_window, record.application_window, today) if record.classification == "VERIFIED_SCHEME" else None
    return record.model_copy(update={"application_window": window, "application_lifecycle": lifecycle(window, today)})


def _matches(record, search, category, state, district, government_level, classification):
    if category and (record.category or "").casefold() != category.casefold():
        return False
    if government_level and record.government_level.casefold() != government_level.casefold():
        return False
    if classification and record.classification != classification:
        return False
    if state:
        states = {value.casefold() for value in record.applicable_states}
        if not record.geographic_scope_known or ("all" not in states and state.casefold() not in states):
            return False
    if district:
        districts = {value.casefold() for value in record.applicable_districts}
        if record.geographic_scope_known and districts and district.casefold() not in districts:
            return False
        if not record.geographic_scope_known:
            return False
    if search:
        haystack = " ".join([
            record.canonical_name, *record.alternate_names, record.category or "",
            record.ministry or "", record.description or "",
        ]).casefold()
        if not all(term.casefold() in haystack for term in search.split()):
            return False
    return True


def _database_page(limit, offset, search, category, state, district, government_level, classification, visibility="research"):
    dsn = os.getenv("CATALOGUE_DATABASE_URL")
    if not dsn:
        return None
    try:
        import psycopg
        from catalogue_tls import connect

        predicates = ["true"]
        params = []
        today = india_today()
        bundled = load_bundled_schemes()
        windows = {s.scheme_id: getattr(s, "application_window", None) for s in bundled}
        if visibility in ("current", "open"):
            predicates.append("classification = 'VERIFIED_SCHEME'")
            # Bundled reviewed windows are authoritative even before the next normalization.
            # SQL filtering before pagination preserves correct total and page offsets.
            archived = [key for key, window in windows.items() if lifecycle(window, today).status == "ARCHIVED"]
            if archived:
                predicates.append("NOT (canonical_id = ANY(%s))")
                params.append(archived)
            overrides = [key for key, value in windows.items() if value is not None]
            predicates.append("(canonical_id = ANY(%s) OR NOT ("
                "coalesce(record->'application_window'->>'mode', '') = 'dated' AND "
                "coalesce(record->'application_window'->>'verified_on', '') <> '' AND "
                "record->'application_window'->>'verified_on' <= %s AND "
                "coalesce(record->'application_window'->>'closes_on', '') ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' AND "
                "record->'application_window'->>'closes_on' < %s))")
            params.extend([overrides, today.isoformat(), (today - timedelta(days=GRACE_DAYS)).isoformat()])
        if search:
            predicates.append("search_vector @@ plainto_tsquery('simple', %s)")
            params.append(search)
        if category:
            predicates.append("lower(category) = lower(%s)")
            params.append(category)
        if state:
            predicates.append(
                "(applicable_states @> '[\"all\"]'::jsonb OR "
                "applicable_states @> jsonb_build_array(lower(%s)))"
            )
            params.append(state)
        if district:
            predicates.append(
                "(record->>'geographic_scope_known' = 'true' AND "
                "(jsonb_array_length(applicable_districts) = 0 OR "
                "applicable_districts @> jsonb_build_array(lower(%s))))"
            )
            params.append(district)
        if government_level:
            predicates.append("government_level = %s")
            params.append(government_level)
        if classification:
            predicates.append("classification = %s")
            params.append(classification)
        with connect(dsn, timeout=5) as db:
            if visibility == "open":
                checked = database_reviewed_windows(db, windows)
                confirmed = [key for key, window in checked.items()
                             if lifecycle(window, today).status in {"OPEN", "ONGOING", "CLOSING_SOON"}]
                predicates.append("(canonical_id = ANY(%s) OR ("
                    "record->'analysis'->>'engine' IN ('autonomous-v1', 'bihar-reviewed-v1', 'state-reviewed-v1') AND "
                    "record->'application_window'->>'verified_on' BETWEEN %s AND %s AND "
                    "coalesce(record->'application_window'->>'blocked_on','') < record->'application_window'->>'verified_on' AND "
                    "(record->'application_window'->>'mode' = 'rolling' OR "
                    "(record->'application_window'->>'mode' = 'dated' AND "
                    "record->'application_window'->>'opens_on' <= %s AND "
                    "record->'application_window'->>'closes_on' >= %s))))")
                from app.engine.application_lifecycle import FRESHNESS_DAYS
                params.extend([confirmed, (today - timedelta(days=FRESHNESS_DAYS)).isoformat(),
                               today.isoformat(), today.isoformat(), today.isoformat()])
            where = " AND ".join(predicates)
            total = db.execute(
                f"SELECT count(*) FROM jansahayak.normalized_schemes WHERE {where}",
                params,
            ).fetchone()[0]
            rows = db.execute(
                f"""SELECT record FROM jansahayak.normalized_schemes
                    WHERE {where} ORDER BY canonical_name, canonical_id
                    LIMIT %s OFFSET %s""",
                [*params, limit, offset],
            ).fetchall()
        hydrated = hydrate_normalized_records(
            [NormalizedSchemeResponse.model_validate(row[0]) for row in rows], bundled
        )
        return total, [_with_lifecycle(hydrate_documents(row, bundled), today, windows.get(row.canonical_id)) for row in hydrated]
    except (ImportError, OSError, ValueError) as exc:
        logging.getLogger("uvicorn.error").warning(
            "Normalized catalogue database unavailable (%s); using curated fallback.",
            type(exc).__name__,
        )
    except psycopg.Error as exc:
        logging.getLogger("uvicorn.error").warning(
            "Normalized catalogue database read failed (SQLSTATE %s); using curated fallback.",
            exc.sqlstate or "unavailable",
        )
    return None


def search_normalized_schemes(
    limit=50,
    offset=0,
    search=None,
    category=None,
    state=None,
    district=None,
    government_level=None,
    classification=None,
    visibility="research",
):
    """Return a bounded page; public catalogue endpoint compatibility is unchanged."""
    result = _database_page(
        limit, offset, search, category, state, district, government_level, classification, visibility
    )
    if result is not None:
        total, items = result
        return {"total": total, "limit": limit, "offset": offset, "items": items}

    records = [_curated_record(scheme) for scheme in load_bundled_schemes()]
    matched = [
        item for item in records
        if _matches(item, search, category, state, district, government_level, classification)
        and (visibility == "research" or (item.classification == "VERIFIED_SCHEME"
            and item.application_lifecycle.status != "ARCHIVED"))
        and (visibility != "open" or item.application_lifecycle.status in {"OPEN", "ONGOING", "CLOSING_SOON"})
    ]
    matched.sort(key=lambda item: (item.canonical_name.casefold(), item.canonical_id))
    return {
        "total": len(matched),
        "limit": limit,
        "offset": offset,
        "items": matched[offset:offset + limit],
    }


def get_normalized_scheme(canonical_id):
    """Read one normalized scheme without materializing the full table."""
    dsn = os.getenv("CATALOGUE_DATABASE_URL")
    if dsn:
        try:
            import psycopg
            from catalogue_tls import connect

            with connect(dsn, timeout=5) as db:
                row = db.execute(
                    "SELECT record FROM jansahayak.normalized_schemes WHERE canonical_id=%s",
                    (canonical_id,),
                ).fetchone()
            if row:
                bundled = load_bundled_schemes()
                record = hydrate_normalized_records([NormalizedSchemeResponse.model_validate(row[0])], bundled)[0]
                window = next((getattr(s, "application_window", None) for s in bundled if s.scheme_id == canonical_id), None)
                return _with_lifecycle(hydrate_documents(record, bundled), curated_window=window)
            return None
        except (ImportError, OSError, ValueError) as exc:
            logging.getLogger("uvicorn.error").warning(
                "Normalized scheme detail unavailable (%s); using curated fallback.",
                type(exc).__name__,
            )
        except psycopg.Error as exc:
            logging.getLogger("uvicorn.error").warning(
                "Normalized scheme detail read failed (SQLSTATE %s); using curated fallback.",
                exc.sqlstate or "unavailable",
            )
    for scheme in load_bundled_schemes():
        if scheme.scheme_id == canonical_id:
            return _curated_record(scheme)
    return None


