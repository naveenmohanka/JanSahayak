"""Prioritize genuine research opportunities, never infer facts or eligibility."""
import hashlib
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
        from scripts.mp_scheme_evidence import directory_detail_url
        directory_url = directory_detail_url(metadata)
        if directory_url:
            values.insert(0, directory_url)
        values.extend((metadata.get("original_url"), metadata.get("application_url_hint")))
        values = [url for url in values if approved_candidate_source(metadata, url)]
    if row.get("bihar_dbt_import"):
        from scripts.import_hf_bihar import approved_source
        values = [url for url in values if approved_source(url)]
    urls = list(dict.fromkeys(url for url in values if permitted_url(url)))
    fresh = new_evidence_urls(row, urls)
    return [url for url in urls if url in fresh] + [url for url in urls if url not in fresh]


CORE_SIGNALS = ("description", "benefits", "eligibility_evidence", "application_steps")


def core_evidence_count(row):
    """Unverified scheduling hints only; never promote or establish eligibility."""
    return sum(bool(row.get(field)) for field in CORE_SIGNALS)


def evidence_priority(row):
    """Use metadata as scheduling signals only, never as proof of eligibility."""
    refs = row.get("source_references") or []
    detail = any(isinstance(ref, dict) and ref.get("source_type") == "scheme_detail"
                 and permitted_url(ref.get("url")) for ref in refs)
    fields = CORE_SIGNALS + ("required_documents", "official_application_url")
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


# Only source/evidence gaps qualify. Provider limits, duplicate reviews and
# independent reviewer rejections must retain their existing cooldowns.
SOURCE_GAP_RESULTS = frozenset({
    "insufficient_core_evidence", "scope_unknown", "identity_not_grounded",
    "source_or_provider_unavailable", "not_confirmed_scheme",
    "no_official_source", "source_policy_blocked",
})


def url_fingerprint(url):
    return hashlib.sha256(url.encode("utf-8")).hexdigest()


def source_fingerprints(row):
    """Record the permitted URL set at attempt time, not the site's content."""
    return sorted(url_fingerprint(url) for url in candidate_urls(row))


def new_evidence_urls(row, urls):
    """Recognize genuine new, policy-approved exact-title discovery references.

    Legacy attempts without a snapshot keep their usual cooldown. Merely
    changing order, removing URLs or restaging old leads cannot trigger retry.
    """
    prior = row.get("analysis") or {}
    previous = prior.get("source_url_fingerprints")
    if (row.get("classification") == "VERIFIED_SCHEME"
            or prior.get("engine") != "autonomous-v1"
            or prior.get("result") not in SOURCE_GAP_RESULTS
            or not isinstance(previous, list)
            or not all(isinstance(item, str) and len(item) == 64 for item in previous)):
        return set()
    known = set(previous)
    exact = set()
    # A separately reviewed exact official record link is a new research
    # opportunity even if the reference has not yet been persisted.
    from scripts.mp_scheme_evidence import directory_detail_url
    directory_url = directory_detail_url(row.get("hf_import"))
    if directory_url:
        exact.add(directory_url)
    for ref in row.get("source_references") or []:
        if not isinstance(ref, dict) or ref.get("source_type") != "scheme_detail":
            continue
        evidence = ref.get("evidence") or {}
        if not isinstance(evidence, dict):
            continue
        if (evidence.get("verification") == "research_lead_only"
                and evidence.get("match") in ("exact_link_title", "exact_pdf_title", "exact_detail_title", "search_title")
                and isinstance(ref.get("url"), str)):
            exact.add(ref["url"])
    return {url for url in urls if url in exact and url_fingerprint(url) not in known}
