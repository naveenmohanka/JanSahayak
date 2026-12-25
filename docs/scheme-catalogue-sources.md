# Scheme catalogue sources

## Current catalogue

The backend catalogue is a small, manually curated index. Each record must link to an official government source and carry a verification date. A public catalogue record is discovery information: it must not be treated as a personal eligibility or current availability decision unless the required scheme rules and location notifications are separately verified.

The Android app also links to the official [myScheme search portal](https://www.myscheme.gov.in/search). That is a separate discovery route; its live results are not imported into the backend catalogue.

## Official myScheme API route

API Setu's [myScheme API collection](https://directory.apisetu.gov.in/api-collection/myscheme) lists search, aggregated scheme data, published scheme detail, FAQ and document APIs, including v7 entries.

API Setu's [consumer flow](https://docs.apisetu.gov.in/document-central/explore-apisetu/Overview.html) requires consumer registration and an API subscription; the publisher must approve access. Until access is approved, do not call private or undocumented endpoints and do not use credentials copied from third-party code or web pages.

When official access is approved:

1. Confirm the permitted API versions, endpoints, usage limits, attribution terms and refresh rules with API Setu and myScheme.
2. Keep API Setu credentials in backend environment secrets; never put them in the Android app, repository, logs or sample fixtures.
3. Import only fields permitted by the API subscription and preserve the official scheme URL, source identity and the date fetched.
4. Keep per-user eligibility assessment separate. Imported scheme descriptions alone are not enough to claim a person qualifies.
5. Add contract fixtures and tests for pagination, duplicate IDs, changed or withdrawn records, stale-source handling, and unknown eligibility.

## Record maintenance

For each manually curated record, verify the current benefit, eligibility summary, application route and scheme status against the responsible government source. Prefer a ministry or scheme-owner page. Keep state and district availability unknown until current official notifications are available. Do not infer that a Central scheme is open in every district or that an application is currently accepting entries.
