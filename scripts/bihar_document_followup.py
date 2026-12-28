"""Add limited, independently sourced enrolment guidance without replacing verified facts."""
from copy import deepcopy

from scripts.normalize_catalogue import source_reference, stable_content_hash

DOC_ID = "DISC-FD041F13EAF5E919F396688E"
SOURCE = "https://www.pib.gov.in/PressReleasePage.aspx?PRID=1843011&lang=2&reg=48"
CURRENT_SOURCE = "https://www.pib.gov.in/PressReleasePage.aspx?PRID=2247561&lang=1&reg=3"
STATE_SOURCE = "https://state.bihar.gov.in/cache/39/Chhatra%20Yojna/Samekit%20Baal%20Vikas%20Chhtra%20Yojna/SNP.pdf"
DOCUMENTS = [
    "Anganwadi registration and beneficiary identity details",
    "For children, the mother's Aadhaar can be used; a child must not be denied nutrition merely for lacking their own Aadhaar. Ask the Anganwadi worker about the current verification or exception process.",
]


def document_update(row):
    if (not row or row.get("canonical_id") != DOC_ID
            or row.get("classification") != "VERIFIED_SCHEME"
            or (row.get("analysis") or {}).get("engine") != "bihar-reviewed-v1"
            or (row.get("hf_import") or {}).get("slug") != "snpb"
            or row.get("official_information_url") != STATE_SOURCE
            or row.get("applicable_states") != ["Bihar"]):
        return None, "missing_or_changed_identity"
    if row.get("required_documents"):
        return None, "already_has_documents"
    updated = deepcopy(row)
    updated["required_documents"] = list(DOCUMENTS)
    # Do not refresh the date of the previously verified scheme facts.
    refs = {r["url"] for r in updated["source_references"]}
    for url in (SOURCE, CURRENT_SOURCE):
        if url not in refs:
            updated["source_references"].append(source_reference(
                url, "Ministry of Women and Child Development", "scheme_detail",
                {"field": "required_documents", "reviewed_on": "2026-12-28",
                 "note": "Partial identity and enrolment guidance; local checklist not confirmed."},
                last_seen="2026-12-28"))
    updated["content_hash"] = stable_content_hash(updated)
    return updated, "updated"
