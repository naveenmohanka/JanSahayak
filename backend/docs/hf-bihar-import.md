# Bihar discovery from SmartDuke

The importer reads the pinned SmartDuke CSV and checks its SHA-256. It selects
records whose state is exactly Bihar. Central schemes applicable in Bihar are
outside this first batch. The pinned snapshot contains 112 Bihar records.

Source: SmartDuke Technologies, [Indian Government Schemes 2025](https://huggingface.co/datasets/smartduketech/indian-government-schemes-2025),
revision `a1bbf7b20778f4e82ed35e09b187bf4fd86a1a29`. The dataset declares
CC BY 4.0. Attribution, revision and original links are retained. The declaration
does not establish rights in all upstream material. Review reuse rights before
publishing any derived text.

## Preview

From the backend root run

```sh
python -m scripts.import_hf_bihar --limit 100
python -m scripts.import_hf_bihar --offset 100 --limit 100
```

Use `--csv PATH` for a local copy of the exact pinned file. The default is a
dry run. The importer never requests myScheme URLs. Exact scheme-page links from the
snapshot are retained as user-openable `scheme_portal` references. These links
do not establish that the page or application is currently available. It uses the HF application
link only as a possible official evidence location, and only after source review.
A link can be a form or a PDF without sufficient evidence.

## Source review

`data/hf_bihar_source_policy.json` starts with no approved sources. Add an
exact hostname with `status: approved`, `evidence_url`, `reviewed_on` in
ISO format and `path_prefixes` only after reviewing terms, automated access and
reuse for that scope. Record the actual permission or applicable terms as
evidence. Unknown or disallowed sources remain on hold. The research worker
also checks robots.txt and TLS and rejects redirects outside reviewed scope.
Approval is never inferred from a .gov.in address or robots.txt alone.

## Catalogue and verification

With the existing restricted `CATALOGUE_INGEST_URL` configured, add `--apply`
to stage a batch in the normalized catalogue. This writes candidates, not
verified public schemes. Repeating a batch uses stable IDs. Potential name
collisions with other records are skipped for review. No records are deleted.

After approving sources, rerun the importer to attach eligible official links.
The existing autonomous worker can then verify those candidates. It compares
HF text with the fetched document as a diagnostic and independently validates
official evidence before publication. Missing evidence, conflicting identity,
unavailable sources and incomplete applications can prevent approval. No
deadline or eligibility rule is invented. The worker's existing batch and
provider limits still apply.

The autonomous workflow is maintained separately on the default branch.
After merging reviewed backend code, update its pinned backend ref separately
if needed. Check the run report and actual newly verified count before claiming
coverage. Database access and a working analysis provider are required.
