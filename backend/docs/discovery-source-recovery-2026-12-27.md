# Discovery source recovery: evidence and next steps

## Baseline (before this change)
Government scheme discovery run [52084192111](https://github.com/naveenmohanka/JanSahayak/actions/runs/52084192111), checkout `9a31686f7031cc53dd8fc263170f67356e472e8a`, artifact `scheme-review`: 301 sources, 1,749 fresh candidate sightings (not distinct verified schemes), 26 failed sources.

The user supplied the same checkout's baseline on an Indian mobile hotspot (Windows PowerShell 5.1, Python 3.14.7, December 27). Both used the same URLs and 22-second index-request timeout; the Central collector attempted its non-www and www variants. The old artifact did not record the HTTP status or runner Python version. Snapshot times below are UTC, not precise individual request start times.

| Priority source | India hotspot snapshot | GitHub runner snapshot | Count (both) |
|---|---|---|---:|
| Bihar DBT, https://dbt.bihar.gov.in/wp/SchemeList.aspx | 06:59:46.695288; `unavailable: URLError <urlopen error [WinError 10054] An existing connection was forcibly closed by the remote host>` | 08:53:34.291205; `unavailable: URLError <urlopen error [Errno 104] Connection reset by peer>` | 0 |
| DBT Bharat, https://www.dbtbharat.gov.in/central-scheme/list | 06:59:51.200677; both attempts `timeout: URLError <urlopen error [WinError 10060] A connection attempt failed because the connected party did not properly respond after a period of time, or establishe` (old collector truncated) | 08:53:34.290328; both attempts `timeout: URLError <urlopen error timed out>` | 0 |
| Bihar Horticulture, https://horticulture.bihar.gov.in/SchemeDashboard.aspx | 07:00:33.442540; `unavailable: URLError <urlopen error [WinError 10054] An existing connection was forcibly closed by the remote host>` | 08:53:34.290832; `unavailable: URLError <urlopen error [Errno 104] Connection reset by peer>` | 0 |

Runner logged the three failures at approximately 08:58:26.740 UTC. These are not GitHub-only failures, but the evidence does not distinguish host, network, TLS trust or access policies. No HTTP status can be inferred. A separate Windows curl test of the DBT Bharat non-www root showed untrusted certificate root; that is not the same URL or test as the Python baseline. No global outage or server-side cause has been proven.

## Policy and permissions
- [myScheme terms](https://search.myscheme.gov.in/terms-of-use): automated access requires written authorization. Remove all three automated listings and block requests to the domain and subdomains, including saved candidate URLs and redirects. Existing user-facing source links are not removed from database records.
- [DBT Bharat copyright policy](https://dbtbharat.gov.in/index.php/static-page-content/spagecont?id=14) and [terms](https://www.dbtbharat.gov.in/static-page-content/spagecont?id=12): reproduction permission was not established. Place automated ingestion on policy hold until the department confirms permission or provides an authorized export.
- Bihar DBT and Bihar Horticulture: automation terms could not be verified; these are existing sources, not newly enabled ones. Mentor/department review is still required. Fresh index fetches now check robots first; if unavailable or disallowed, skip the index. The checked robots endpoints for the priority hosts could not be retrieved/verified during this investigation. No robots permission claims are made.
- No TLS verification disabling, alternate endpoint workaround around restrictions, or new sources with unclear automation permission. A department-approved data export can enter the normal review queue; Bihar DBT already supports local HTML input. An export is not available for this PR. An official data-sharing arrangement is needed for bulk myScheme or DBT Bharat ingestion.

## Operational changes
The review artifact includes runner Python version, attempt time, endpoint, whether the index fetch started, per-request status or null, and full exception strings. Fresh priority zero counts warn in the collector summary even if the seven-day retained feed has older listings. An explicit empty result, fetch error and policy hold are distinct. Verification gates, database schema and publication logic are unchanged.

## Rollout (separate changes only after review)
1. Merge this PR into `jan-sahayak-backend` after reviewer acceptance and CI.
2. In `main`, update both checkout refs in `.github/workflows/bihar-dbt.yml`: collector `9a31686f...` and normalize job `ef0aa45f...` to the reviewed integrated backend commit (check compatibility). The publish job already checks out main and publishes only the artifact.
3. Update the `main` workflow `.github/workflows/autonomous-catalogue.yml` ref currently `779636b8...` to that reviewed commit as well, so the saved-source worker guard is actually in effect. A push triggers a bounded run; inspect the artifact before increasing limits.
4. Compare fresh counts and failure causes. Do not label these three sources recovered without a successful, permitted fetch or export. Source restrictions are not resolved by retrying.

This PR does not publish new schemes or make third-party servers available.
