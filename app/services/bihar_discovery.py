"""Public, minimal directory of Bihar discovery leads. No eligibility claims."""
import os
from urllib.parse import urlsplit

from pydantic import BaseModel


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


def page(limit, offset):
    import psycopg
    from catalogue_tls import connect

    dsn = os.getenv("CATALOGUE_DATABASE_URL")
    if not dsn:
        raise RuntimeError("Catalogue database unavailable")
    # Count and paginate only records with a retained portal link.
    where = """record ? 'hf_import' AND EXISTS (
        SELECT 1 FROM jsonb_array_elements(coalesce(record->'source_references', '[]'::jsonb)) ref
        WHERE ref->>'source_type' = 'scheme_portal')"""
    try:
        with connect(dsn, timeout=5) as db:
            total = db.execute("SELECT count(*) FROM jansahayak.normalized_schemes WHERE " + where).fetchone()[0]
            rows = db.execute("SELECT record FROM jansahayak.normalized_schemes WHERE " + where +
                              " ORDER BY canonical_name, canonical_id LIMIT %s OFFSET %s",
                              (limit, offset)).fetchall()
    except (psycopg.Error, OSError, ValueError):
        raise RuntimeError("Catalogue database unavailable") from None
    items = [item for (record,) in rows if (item := public_item(record)) is not None]
    return BiharDiscoveryPage(total=total, limit=limit, offset=offset, items=items)
