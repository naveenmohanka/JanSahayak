"""Public, minimal directory of Bihar discovery leads. No eligibility claims."""
import json
import os
from pathlib import Path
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


DIRECTORY = Path(__file__).resolve().parents[2] / "data/hf_bihar_directory.json"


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
            verified = {row[0] for row in db.execute(
                """SELECT record->'hf_import'->>'slug' FROM jansahayak.normalized_schemes
                   WHERE classification = 'VERIFIED_SCHEME' AND record ? 'hf_import'"""
            ).fetchall()}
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
