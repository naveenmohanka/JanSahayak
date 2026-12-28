"""Prioritize genuine research opportunities, never infer facts or eligibility."""
import re
import unicodedata
from urllib.parse import urlsplit

from scripts.enrich_catalogue import _trusted_https
from scripts.source_access import automation_block_reason

PLACEHOLDER = re.compile(r"^scheme\s+title\s*[-–—:]?\s*\d+\s*(?:will\s+appear\s+here)?\s*[.!]?$", re.I)


def is_placeholder(row):
    return bool(PLACEHOLDER.fullmatch(str(row.get("canonical_name", "")).strip()))


def text_key(value):
    """Preserve Unicode letters and combining marks for navigation matching only."""
    value = unicodedata.normalize("NFKC", str(value)).casefold()
    return " ".join("".join(c if unicodedata.category(c)[0] in "LMN" else " "
                            for c in value).split())


def title_in(value, title):
    key = text_key(title)
    return len(key) >= 8 and f" {key} " in f" {text_key(value)} "


def permitted_url(url):
    return isinstance(url, str) and _trusted_https(url) and not automation_block_reason(url)


def candidate_urls(row):
    """Use only known official detail URLs; do not guess endpoints or merge evidence."""
    preferred = row.get("official_information_url")
    refs = row.get("source_references") or []
    details = [ref.get("url") for ref in refs
               if isinstance(ref, dict) and ref.get("source_type") == "scheme_detail"]
    indexes = {ref.get("url") for ref in refs
               if isinstance(ref, dict) and ref.get("source_type") == "discovery_index"
               and isinstance(ref.get("url"), str)}
    values = [*details, preferred] if isinstance(preferred, str) and preferred in indexes else [preferred, *details]
    metadata = row.get("hf_import")
    if metadata:
        from scripts.import_hf_bihar import approved_candidate_source
        values.append(metadata.get("application_url_hint"))
        values = [url for url in values if approved_candidate_source(metadata, url)]
    return list(dict.fromkeys(url for url in values if permitted_url(url)))


def evidence_priority(row):
    """Use metadata as scheduling signals only, never as proof of eligibility."""
    refs = row.get("source_references") or []
    detail = any(isinstance(ref, dict) and ref.get("source_type") == "scheme_detail"
                 and permitted_url(ref.get("url")) for ref in refs)
    fields = ("description", "benefits", "eligibility_evidence", "application_steps",
              "required_documents", "official_application_url")
    return sum(bool(row.get(field)) for field in fields), int(detail)


def diversify(rows, count):
    """Prefer distinct publishers and titles; reserve a fallback so nothing starves."""
    selected, deferred = [], []
    hosts, titles = set(), set()
    for row in rows:
        if len(selected) >= count:
            break
        url = candidate_urls(row)[0]
        host = (urlsplit(url).hostname or "").removeprefix("www.")
        title = text_key(row["canonical_name"])
        if host in hosts or title in titles:
            deferred.append(row)
            continue
        selected.append(row)
        hosts.add(host)
        titles.add(title)
    if len(selected) < count:
        selected.extend(deferred[:count - len(selected)])
    return selected
