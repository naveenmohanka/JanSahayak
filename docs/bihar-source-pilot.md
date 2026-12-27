# Bihar source pilot

The existing daily discovery and autonomous verification pipelines remain in
place. The Bihar registry adds source-specific index adapters for Agriculture
and MSME SETU. RTPS is registered for review only because its service list
also contains certificates and other non-scheme services. No new source is
automatically approved by this change.

## Source review

| Source | Status | Evidence / next step |
| --- | --- | --- |
| Agriculture | Review required | https://dbtagriculture.bihar.gov.in/Krishimis/WebPortal/Scheme.aspx lists Hindi titles and links to PDFs. Confirm automation and reuse terms with the department. |
| MSME SETU | Review required | https://msmesetu.bihar.gov.in/terms-of-use says terms are being finalised. Request a decision from the Industries Department. |
| RTPS | Review required | https://serviceonline.bihar.gov.in/ includes services. A scheme-only adapter and source review are still needed. |
| Bihar DBT | Existing policy | Existing collector checks robots and TLS. Obtain an authorized export if access fails. |
| Horticulture | Existing collector | Existing priority index remains in the normal discovery run. |

A public page or an indexed search result does not establish permission for
automated access. Before changing an automation status, record the applicable
permission or terms URL and review date in `data/bihar_source_registry.json`.
Confirm scope and reuse with the source owner where terms are unclear. The
collector checks robots at runtime and uses normal TLS verification. Existing
myScheme and DBT Bharat holds still apply.

## Reviewed export fallback

An authorized public export can be added under `data/bihar_exports/` and pinned
in the source's `export` object. Supply `status: approved`, `evidence_url`,
`reviewed_on` (ISO date), `dataset_url`, `license_url`, `file` (repository-relative)
and `sha256` (the file's SHA-256). Review the dataset's actual license and
attribution requirements before approving it. The importer accepts only public
scheme facts and records provenance. Do not commit personal or beneficiary
records. The JSON format is

```json
{
  "source_key": "agriculture",
  "schemes": [
    {
      "name": "Example programme",
      "url": "https://example.bihar.gov.in/scheme",
      "benefits": ["Example benefit"],
      "eligibility_evidence": ["Example eligibility"],
      "required_documents": ["Example document"],
      "application_steps": ["Example step"]
    }
  ]
}
```

This is a schema example, not scheme data. Optional fields may be omitted.
A reviewed export is used when collection fails or is held. Exports are
discovery evidence only. They do not bypass blocked websites, independently
verify facts, or publish schemes. A permitted official detail page is still
needed for the existing autonomous verification process. PDF links are
retained for the existing bounded research worker; availability and extraction
depend on the source and `pdftotext`.

## Operation

The normal discovery run reports fresh counts and failures. The public feed
and normalizer retain source identifiers and export provenance. Existing
normalization and autonomous duplicate checks remain in force. Similar names
alone do not establish that two schemes are identical. No deletion or
publication is performed by the new adapters.

Run the tests with `python -m pytest -q`. After reviewing and merging the backend
PR, update the pinned refs in the main-branch discovery workflow separately.
A push to that workflow triggers discovery and may write to the existing
catalogue under its existing readiness checks. Review the resulting artifacts
and fresh source counts. A separate bounded autonomous run performs
verification and publication.
