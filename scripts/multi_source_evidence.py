"""Recover missing core evidence only from clearly linked, independently grounded pages."""
import json
from urllib.parse import urlsplit

from scripts.autonomous_research import SPECIFIC_GUIDANCE
from scripts.candidate_research import text_key, title_in

CORE = ("description", "benefits", "eligibility_evidence", "application_steps")
FIELDS = CORE + ("required_documents", "official_application_url", "application_window")
MAX_PACK = 40000


def related(first, second, name):
    if urlsplit(first["url"]).hostname != urlsplit(second["url"]).hostname:
        return False
    return any(link.get("url") == second["url"] and link.get("research_hint") is True
               and (SPECIFIC_GUIDANCE.search(str(link.get("label", "")))
                    or title_in(str(link.get("label", "")), name))
               for link in first.get("links", []))


def combine(name, first, second):
    """Both are partial facts already validated against their own original document."""
    a, doc_a, raw_a = first
    b, doc_b, raw_b = second
    if doc_a["url"] == doc_b["url"] or not related(doc_a, doc_b, name):
        return None
    if text_key(a["identity_evidence"]) != text_key(b["identity_evidence"]):
        return None
    for field in ("government_level", "applicable_states", "applicable_districts"):
        if a[field] != b[field]:
            return None
    wa, wb = a.get("application_window"), b.get("application_window")
    if wa and wb and any(wa.get(k) != wb.get(k) for k in ("mode", "opens_on", "closes_on")):
        return None
    merged = dict(a)
    sources = {field: doc_a["url"] for field in FIELDS if a.get(field)}
    for field in FIELDS:
        if not a.get(field) and b.get(field):
            merged[field] = b[field]
            sources[field] = doc_b["url"]
    if not all(merged.get(field) for field in CORE):
        return None
    if not any(sources.get(field) == doc_b["url"] for field in CORE):
        return None
    window_from_second = sources.get("application_window") == doc_b["url"]
    merged["application_deadline"] = (merged.get("application_window") or {}).get("closes_on")
    merged["field_source_urls"] = sources
    # Never run extraction over this concatenation. Independent verifier sees both
    # individually labelled originals, not cut-up quotes or HF claims.
    pack = {"url": doc_a["url"], "heading": doc_a["heading"],
            "text": f"OFFICIAL SOURCE 1: {doc_a['url']}\n{doc_a['text']}\n"
                    f"OFFICIAL SOURCE 2: {doc_b['url']}\n{doc_b['text']}",
            "links": doc_a.get("links", []) + doc_b.get("links", [])}
    proposed = {**merged, "window_evidence": (raw_b if window_from_second else raw_a).get("window")}
    if len(json.dumps({"stage": "verify", "candidate_name": name, "document": pack,
                       "claims": proposed}, ensure_ascii=False)) > MAX_PACK:
        return None
    evidence = {**pack, "verified_sources": [
        {"url": doc_a["url"], "pdf_page": doc_a.get("pdf_page")},
        {"url": doc_b["url"], "pdf_page": doc_b.get("pdf_page")} ]}
    return merged, proposed, pack, evidence
