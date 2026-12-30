"""Public, minimal directory of Bihar discovery leads. No eligibility claims."""
import json
import os
from datetime import date
from pathlib import Path
from urllib.parse import urlsplit

from pydantic import BaseModel

from app.engine.application_lifecycle import india_today, lifecycle
from app.schemas.application_lifecycle import ApplicationWindow


class BiharDiscoveryItem(BaseModel):
    id: str
    name: str
    official_url: str
    verified: bool


class BiharDiscoveryPage(BaseModel):
    total: int
    limit: int
    offset: int
    items: list[BiharDiscoveryItem]


def public_item(record):
    meta = record.get("hf_import") or {}
    slug = meta.get("slug")
    url = meta.get("original_url")
    if not isinstance(slug, str) or not isinstance(url, str):
        return None
    try:
        parsed = urlsplit(url)
        if (parsed.scheme != "https" or parsed.netloc not in ("www.myscheme.gov.in", "myscheme.gov.in")
                or parsed.path.rstrip("/") != "/schemes/" + slug or parsed.query or parsed.fragment
                or not slug or any(c not in "abcdefghijklmnopqrstuvwxyz0123456789_-" for c in slug)):
            return None
    except ValueError:
        return None
    return BiharDiscoveryItem(id=record["canonical_id"], name=record["canonical_name"],
                              official_url=url, verified=record.get("classification") == "VERIFIED_SCHEME")


DIRECTORY = Path(__file__).resolve().parents[2] / "data/hf_bihar_directory.json"


MATCHES = DIRECTORY.with_name("bihar_identity_matches.json")


def verified_slugs(records, matches, today):
    """An identity match credits the reviewed scheme, never the dataset's claims."""
    by_id = {key: slug for slug, key in matches.items()}
    verified = set()
    for row in records:
        if (row.get("classification") != "VERIFIED_SCHEME" or not row.get("geographic_scope_known")
                or [s.casefold() for s in row.get("applicable_states", [])] != ["bihar"]):
            continue
        try:
            source = urlsplit(row.get("official_information_url") or "")
            if (source.scheme != "https" or source.username is not None
                    or not (source.hostname or "").endswith((".gov.in", ".nic.in"))
                    or date.fromisoformat(row.get("last_verified_at") or "") > today):
                continue
            window = row.get("application_window")
            if window and lifecycle(ApplicationWindow.model_validate(window), today).status == "ARCHIVED":
                continue
        except (TypeError, ValueError):
            continue
        slug = by_id.get(row["canonical_id"])
        if not slug:
            meta = row.get("hf_import") or {}
            slug = meta.get("slug")
            if slug in matches or not public_item(row):
                continue
        verified.add(slug)
    return verified


def page(limit, offset):
    import psycopg
    from catalogue_tls import connect

    manifest = json.loads(DIRECTORY.read_text(encoding="utf-8"))
    if manifest.get("schema_version") != 1:
        raise RuntimeError("Invalid directory")
    items = manifest["items"]
    dsn = os.getenv("CATALOGUE_DATABASE_URL")
    if not dsn:
        raise RuntimeError("Catalogue database unavailable")
    try:
        with connect(dsn, timeout=5) as db:
            matches = json.loads(MATCHES.read_text(encoding="utf-8"))
            rows = db.execute(
                """SELECT record FROM jansahayak.normalized_schemes
                   WHERE classification = 'VERIFIED_SCHEME'
                     AND (record ? 'hf_import' OR canonical_id = ANY(%s))""",
                (list(matches.values()),),
            ).fetchall()
            verified = verified_slugs((row[0] for row in rows), matches, india_today())
    except (psycopg.Error, OSError, ValueError):
        raise RuntimeError("Catalogue database unavailable") from None
    results = []
    for item in items[offset:offset + limit]:
        slug = item["slug"]
        public = public_item({"canonical_id": "BHI-" + slug, "canonical_name": item["name"],
                              "classification": "VERIFIED_SCHEME" if slug in verified else "NEEDS_REVIEW",
                              "hf_import": {"slug": slug, "original_url": item["url"]}})
        if public:
            results.append(public)
    return BiharDiscoveryPage(total=len(items), limit=limit, offset=offset, items=results)
