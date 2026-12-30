# Bihar Scheme Source Inventory

**Research date:** 25 December 2026  
**Scope:** Source discovery for Bihar state schemes, central schemes implemented in Bihar, and district/local opportunities. This is a source inventory, not a complete scheme catalogue and not an eligibility determination.

## How to use this inventory

- Treat official Government of Bihar, department, NIC-hosted application, and Government of India pages as primary sources.
- Use the Bihar DBT registered-scheme list as a discovery index. A row there does not by itself establish that a scheme is open, currently funded, available in every district, or that the listed details are the current eligibility rules.
- For each future catalogue record, cross-check the responsible department's latest guideline, government order, or current application portal. Save the source URL, issuing department, checked date, and any effective dates.
- Keep central schemes distinct from state schemes. Add a Bihar-specific variant only when Bihar implementation changes eligibility, benefit, application route, or local availability.
- Do not infer district availability from a statewide portal. Add district scope only when an official notice or service rule explicitly supports it.
- Do not scrape undocumented endpoints or treat search snippets as authoritative scheme rules.

## Statewide discovery and service sources

| Source | What it exposes | Best use | Limits / follow-up |
| --- | --- | --- | --- |
| [Bihar DBT — Registered Schemes](https://dbt.bihar.gov.in/wp/SchemeList.aspx) | Registered scheme rows with department, scheme type (including State/UT and centrally sponsored), scheme name, DBT code, and last update. The live index includes entries from Agriculture, Education, Social Welfare and other departments. | First-pass discovery and deduplication; record DBT codes as source identifiers, not JanSahayak IDs. | Not a complete programme directory and not sufficient evidence for eligibility, benefit value, application status, or district coverage. Verify every candidate with its owner department and live application route. |
| [Bihar DBT — Department/Scheme reports](https://dbt.bihar.gov.in/wp/DepartmentSchemeWiseReport.aspx) and [Last Update list](https://dbt.bihar.gov.in/wp/LastUpdate_Scheme.aspx) | Department-wise scheme/report listings and dates recorded by the DBT system. | Coverage cross-check and freshness triage. | A DBT last-update date is not necessarily the date of the latest legal guideline or application window. |
| [Bihar RTPS / ServicePlus](https://serviceonline.bihar.gov.in/) | Online citizen services and application workflows routed through Bihar departments and local authorities. | Verify application/service route, required process, and where a citizen is directed to apply. | It is a service-delivery portal, not a comprehensive scheme catalogue. A certificate service is not itself a benefit scheme. |
| [Government of Bihar department directory](https://state.bihar.gov.in/main/CitizenHome.html) | Entry point to official department sites. | Find the owning department and its notices/rules when a DBT row or district notice is found. | Department pages vary in structure and freshness; capture the exact dated circular or scheme page used. |

## Department and programme sources identified

| Area | Official source | What it can establish | Current verification needed |
| --- | --- | --- | --- |
| Agriculture and farmer support | [Bihar Agriculture DBT portal](https://dbtagriculture.bihar.gov.in/) and its [scheme page](https://dbtagriculture.bihar.gov.in/Krishimis/WebPortal/Scheme.aspx) | Farmer registration/application flows and agriculture programme discovery. The portal covers state agriculture assistance as well as central programmes implemented through Bihar, such as PM-KISAN and other agriculture initiatives. | For each programme, confirm the current season/year order, eligible event/area, benefit amount, dates, and district/block conditions. Portal dashboard geography is coverage metadata, not proof that each scheme is open in every location. |
| School and student incentives | [Bihar Education Department](https://state.bihar.gov.in/educationbihar/CitizenHome.html) and [Medhasoft](https://medhasoft.bihar.gov.in/) | Department notices and application/status routes for listed student incentive programmes, including Mukhyamantri Kanya Utthan, Matric Protsahan, and Medhavriti-related flows. | Match each benefit to its current session, class/result criteria, category rules, application window, and the latest department order. A portal link may be session-specific. |
| Post-matric scholarships | [Bihar Post Matric Scholarship portal](https://pmsonline.bihar.gov.in/pms/pms_online/) | Application and status route for state-administered post-matric scholarship processes. | Check the current academic year notice, eligible categories/courses, institute verification requirements, dates, and current guideline. |
| Youth, skills, and education finance | [MNSSBY / 7 Nishchay Yuva portal](https://www.7nishchay-yuvaupmission.bihar.gov.in/) and its [FAQ](https://www.7nishchay-yuvaupmission.bihar.gov.in/faq) | Official portal and FAQ for Mukhyamantri Nishchay Swayam Sahayata Bhatta Yojana (MNSSBY), Kushal Yuva Program (KYP), and Bihar Student Credit Card (BSCC); the portal also publishes manuals, notices, status tools, and DRCC information. | These are distinct programmes with distinct conditions. Use the latest resolution/guideline and current portal notice; do not reuse old amounts or age/education criteria without checking current rules. |
| Social security pensions | [Bihar Social Welfare Department](https://state.bihar.gov.in/socialwelfare/CitizenHome.html), [SSPMIS](https://www.sspmis.bihar.gov.in/), [eLabharthi](https://elabharthi.bihar.gov.in/), and Bihar DBT registry | Department notices and pension-related scheme discovery; SSPMIS/eLabharthi provide beneficiary, payment, or status functions. DBT records include state and centrally sponsored pension entries. | Payment/status portals do not replace scheme rules. Verify each pension separately (state vs NSAP, age/disability/widow conditions, income/residency requirements, current rate, and application authority). Avoid combining distinct pension schemes into one record. |
| SC/ST welfare | [Bihar SC & ST Welfare Department](https://state.bihar.gov.in/scstwelfare/CitizenHome.html) | Department notices and programme discovery, including welfare and education-related schemes. | Verify the latest resolution, beneficiary category, institution/residence conditions, benefit and application route per scheme. |
| Labour and worker welfare | [Bihar Labour Resources and Migrant Workers Welfare Department](https://state.bihar.gov.in/labour/CitizenHome.html) | Department scope and official announcements for migrant, unorganised, construction, and other worker-related social-security programmes. | Confirm the implementing board/authority, worker registration requirements, active programme rules, and whether coverage is state-wide or tied to a registered-worker class. |

## District-level discovery

Bihar RTPS and several programme portals route users through district-level offices (for example DRCCs) and display district-specific contacts or processing steps. These routes are useful for service delivery, but they do not prove that a benefit is district-exclusive.

For district-specific schemes or notices:

1. Start from the official [Government of Bihar department directory](https://state.bihar.gov.in/main/CitizenHome.html) and the relevant district administration's official NIC site.
2. Capture the exact notice/order URL, issuing office, district, publication/effective date, and application period.
3. Distinguish a district-only benefit from a state-wide scheme whose application is handled by a district office.
4. If the official notice is expired, superseded, or has no current application route, mark it historical or needs-review rather than presenting it as open.
5. Treat district discovery as incomplete until every district has been checked against a documented source list. This inventory does not claim all 38 districts have been individually audited.

## Initial candidates for catalogue research

These are source-led candidates, not yet validated catalogue records:

- Bihar Rajya Fasal Sahayata Yojna and other agriculture entries in the Bihar DBT register.
- Agriculture input assistance and seasonal farmer programmes shown by the Agriculture DBT portal.
- Mukhyamantri Kanya Utthan, Matric Protsahan, and Medhavriti-related student incentives.
- Bihar Post Matric Scholarship entries.
- MNSSBY, KYP, and Bihar Student Credit Card.
- Bihar State Disability Pension and Bihar social-security pension entries.
- SC/ST Welfare department programmes.
- Worker and construction-worker welfare programmes.

Before adding any candidate to production catalogue data, create a verification row containing: canonical scheme name, level (central/state/district), department, target group, eligibility evidence, benefits and frequency, application window/status, application URL, geographic coverage, source URL(s), checked date, source effective date, and review status.

## Recommended ingestion workflow

1. **Discover:** collect candidate names from Bihar DBT and department indexes; preserve the source's own identifiers.
2. **Resolve ownership:** map each candidate to the responsible department and implementation authority.
3. **Verify rules:** find a current official guideline/order plus the live application or service route.
4. **Normalize:** create a record only after required fields are supported; represent unknown conditions as unknown, not as inferred eligibility.
5. **Scope geography:** use statewide by default only when the source establishes statewide scope; otherwise record the supported district/block scope and evidence.
6. **Review and refresh:** store checked/effective dates, flag stale or conflicting sources, and recheck records when a new department notice appears.
7. **Publish carefully:** keep records needing verification out of user-facing eligibility claims until reviewed.

## Sources and research notes

Official source pages were reviewed on 25 December 2026. Search results were used only to locate official pages; scheme rules should be confirmed from the linked page or its current official order before catalogue ingestion. Some Bihar portals are interactive and may not expose all page content to automated readers; manual page inspection may be needed for the exact current notice and application conditions.
