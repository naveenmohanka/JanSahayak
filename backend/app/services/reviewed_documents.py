"""Partial document guidance transcribed from official enrolment forms.
The form and bank records may satisfy requirements without a new copy.
"""
from app.schemas.scheme import RequiredDocument, SourceReference

PACKS = {
    "PMJDY-001": (
        "Pradhan Mantri Jan-Dhan Yojana (PMJDY)",
        "https://www.pmjdy.gov.in/files/forms/account-opening/English.pdf",
        "PMJDY financial inclusion account opening form",
        [("Account opening form", "Complete the bank's current account opening form."),
         ("Identity and address proof", "Ask the bank which officially valid documents or permitted alternatives it accepts."),
         ("Photograph", "The form permits a system-captured photograph or a recent photograph.")]),
    "PMJJBY-001": (
        "Pradhan Mantri Jeevan Jyoti Bima Yojana (PMJJBY)",
        "https://jansuraksha.gov.in/Files/PMJJBY/English/applicationform.pdf",
        "PMJJBY enrolment form",
        [("Enrolment and consent form", "Complete the participating bank or post office enrolment form."),
         ("Identity / KYC proof", "Provide proof if the bank or post office does not already hold verified KYC."),
         ("Nominee details", "Enter nomination details on the form; guardian details apply for a minor nominee.")]),
    "PMSBY-001": (
        "Pradhan Mantri Suraksha Bima Yojana (PMSBY)",
        "https://jansuraksha.gov.in/files/pmsby/English/applicationform.pdf",
        "PMSBY enrolment form",
        [("Enrolment and consent form", "Complete the participating bank or post office enrolment form."),
         ("Identity / KYC proof", "The form requests identity proof; the institution may use existing verified KYC."),
         ("Nominee details", "Enter nomination details on the form; guardian details apply for a minor nominee.")]),
}


def apply_documents(schemes):
    result = []
    for scheme in schemes:
        pack = PACKS.get(scheme.scheme_id)
        if (not pack or scheme.name != pack[0] or scheme.status.value != "active"
                or scheme.government_level.value != "central" or scheme.applicable_states != ["all"]
                or scheme.applicable_districts or scheme.required_document_details):
            result.append(scheme)
            continue
        _, url, title, entries = pack
        ref_id = "reviewed-doc-" + scheme.scheme_id.lower()
        if ref_id in {r.source_id for r in scheme.source_references}:
            result.append(scheme)
            continue
        ref = SourceReference(source_id=ref_id, field="required_documents", source_name=title,
                              url=url, verified_on="2026-12-27")
        docs = [RequiredDocument(document_id=f"{ref_id}-{i}", name=name, description=note,
                                 applicability=note, mandatory=None, source_reference_id=ref_id)
                for i, (name, note) in enumerate(entries)]
        existing_names = set(scheme.required_documents)
        for i, name in enumerate(scheme.required_documents):
            docs.append(RequiredDocument(document_id=f"{ref_id}-existing-{i}", name=name,
                description="Confirm current requirements with the participating institution.",
                applicability="Requirements depend on the institution and existing records.",
                mandatory=None, source_reference_id=ref_id))
        result.append(scheme.model_copy(update={"required_documents": [*scheme.required_documents,
            *(d.name for d in docs if d.name not in existing_names)],
            "required_document_details": docs, "source_references": [*scheme.source_references, ref]}))
    return result


def hydrate_documents(record, curated):
    scheme = next((s for s in curated if s.scheme_id == record.canonical_id), None)
    if (not scheme or record.classification != "VERIFIED_SCHEME" or record.required_document_details
            or (record.required_documents and record.required_documents != scheme.required_documents[:len(record.required_documents)])
            or record.canonical_name != scheme.name or record.government_level != "central"
            or record.applicable_states != ["all"] or not record.geographic_scope_known
            or record.applicable_districts or scheme.scheme_id not in PACKS):
        return record
    refs = [r.model_dump(mode="json") for r in scheme.source_references if r.source_id.startswith("reviewed-doc-")]
    if not refs:
        return record
    existing = {r.get("source_id") for r in record.source_references}
    return record.model_copy(update={"required_documents": scheme.required_documents,
        "required_document_details": [d.model_dump(mode="json") for d in scheme.required_document_details],
        "source_references": [*record.source_references, *(r for r in refs if r["source_id"] not in existing)]})
