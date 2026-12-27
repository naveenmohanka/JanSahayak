# Bihar eligibility pre-screen (Batch 14)

This additive API adapts the supplied Batch 11 rule pack to the existing
tri-state eligibility comparator. It does not publish schemes, change
catalogue/discovery responses, modify the database, or call an AI provider.
The 12 rule sets have one exact canonical mapping (JSY-001); the other 11
remain unmapped. MMUY's historical cycle is not evaluated.

## HTTP contract

* GET /v2/eligibility-prescreen/rules — summaries and questionnaire metadata.
* GET /v2/eligibility-prescreen/rules/{rule_id} — detail, documents to confirm,
  source links, dates supplied by the pack, and application-cycle limitations.
* POST /v2/eligibility-prescreen/rules/{rule_id}/evaluate — a short-lived,
  scheme-specific JSON object with profile and sensitive_data_consent.

The response distinguishes POTENTIAL_MATCH, MANUAL_REVIEW,
MORE_INFORMATION_REQUIRED and DOES_NOT_MATCH. A match is preliminary,
not a final government eligibility decision or proof that applications are
currently open. The supplied facts and dates require source review before
production use. No live source verification or database publication is
performed by these routes.

## Client integration

* Do not collect answers when evaluation_enabled is false.
* Render only fields marked evaluated_automatically in the automatic form.
  A non-evaluated field may be a department/facility verification item, not
  an automatic eligibility condition.
* For enum fields use enum_options (machine values), localised display labels,
  and an option to skip (send null or omit). The listed codes are derived
  from the represented rule conditions, not a comprehensive government
  category list. OTHER means an explicit value outside a positive list;
  an unrecognised string or missing answer is unknown, not a negative answer.
* numeric_constraints describe valid input units, not scheme thresholds.
  Negative amounts/ages, impossible percentages, fractional count fields,
  and extreme numeric inputs are rejected. Existing government eligibility
  conditions are left intact.
* Do not ask sensitive questions without explicit, scheme-specific consent.
  Do not write questionnaire answers or results to persistent client storage,
  analytics, crash logs, HTTP body logs or Mitra history. Responses are marked
  Cache-Control: no-store, and validation errors do not echo raw input.
  Derived condition results can still reveal sensitive information; treat the
  entire response as sensitive. Do not include it in user-facing notifications.
* The backend accepts both Bihar and बिहार for the supplied address-state field.
  Other geographic answers are not treated as Bihar.

## Release checklist

- Review the supplied 14 official-source links, current-cycle applicability,
  actual rule evidence, document requirements and any conflicting guidance.
- Keep unconfirmed application windows as NOT_VERIFIED and historical rules
  disabled. Do not promote a partial rule set to final eligibility.
- Review sensitive-data handling across deployment infrastructure and clients.
- Integrate Android DTOs, questionnaire UI and explicit consent; test Retrofit,
  error handling, bilingual labels, and app build before enabling the feature.
- Integrate Mitra separately, preserving the evidence and consent boundaries.
- Review CI before merge/deployment.

Dynamic rule extraction/validation for newly discovered schemes is a separate
follow-up. A rule pack with 12 entries is not evidence of 12 new published
schemes.

### Preview switch

The HTTP routes are disabled by default (503). For controlled testing only,
set `BIHAR_PRESCREEN_ENABLED=true` in the test backend environment. Do not
enable production until the outstanding government source and privacy checks
are completed. The Android client treats HTTP 503/404 as unavailable and must
not request answers in that state. See the dated source audit below.
