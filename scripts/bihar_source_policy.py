"""Reviewed Bihar source scopes. New hosts remain blocked until explicitly approved."""
import json
import re
from datetime import date
from pathlib import Path
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[1]
REGISTRY = ROOT / "data/bihar_source_registry.json"


def sources():
    data = json.loads(REGISTRY.read_text(encoding="utf-8"))
    if data.get("schema_version") != 1:
        raise ValueError("Unsupported Bihar source registry version")
    return data["sources"]


def reviewed(approval):
    if not isinstance(approval, dict) or approval.get("status") != "approved":
        return False
    try:
        evidence = urlsplit(approval.get("evidence_url") or "")
        day = date.fromisoformat(approval.get("reviewed_on") or "")
        return (evidence.scheme == "https" and bool(evidence.hostname)
                and not evidence.username and not evidence.password and day <= date.today())
    except (TypeError, ValueError):
        return False


def source_for_index(url):
    return next((s for s in sources() if s["index_url"] == url), None)


def block_reason(url):
    try:
        parts = urlsplit(url)
        host = (parts.hostname or "").casefold().rstrip(".")
        for source in sources():
            domain = source["host"]
            if host != domain and not host.endswith("." + domain):
                continue
            if (parts.scheme != "https" or parts.netloc != domain
                    or parts.query or parts.fragment or re.search(r"[%\\\\]", parts.path)
                    or any(segment in (".", "..") for segment in parts.path.split("/"))):
                return "Bihar source URL outside reviewed scope"
            if not reviewed(source.get("automation")):
                return "Bihar source automation requires review: " + source["key"]
            index_path = urlsplit(source["index_url"]).path
            allowed = (parts.path == "/robots.txt" or parts.path == index_path
                       or any(parts.path.startswith(p) for p in source["detail_prefixes"]))
            if not allowed:
                return "Bihar source URL outside reviewed scope"
        return None
    except (TypeError, ValueError):
        return "Invalid source URL"
