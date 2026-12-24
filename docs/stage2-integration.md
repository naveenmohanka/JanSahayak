# Stage 2 integration review

Base: integration/api-persistence (c1302542, includes Mitra voice integration).
Backend contract: phase-c-local-development (b13c549), plus integration/stage2-discovery-contract which exposes the existing missing_information result.

## Implementation
- Farmer questionnaire in eligibility flow; explicit Yes / No / Not sure, saved on discovery using the app's DataStore. Optional inclusion avoids transmitting saved agricultural details on unrelated searches.
- Location and crop changes clear notification-specific answers for reassessment.
- Both API requests share FarmerProfileDto. Mitra uses the last successful discovery snapshot and bounded chat history.
- Discovery DTO, domain mapper and results/detail UI preserve Stage 2 condition IDs, groups, missing answers, documents, application steps, availability, sources and excluded schemes.
- Release config uses the existing hosted HTTPS backend by default; set -PjanSahayakReleaseApiUrl=https://your-stage2-host/ to target the verified Stage 2 deployment. Do not assume the hosted deployment has been upgraded.
- Profile preferences and database files are excluded from Android backups and device transfers.

## Verification on a machine with the Android SDK
1. Run gradlew :app:testDebugUnitTest (Windows: gradlew.bat). Stage2ContractTest checks actual backend fixture, explicit false/null, context forwarding and rule labels.
2. Run gradlew :app:assembleDebug and :app:connectedDebugAndroidTest with an emulator or physical device. FarmerProfilePersistenceTest uses an isolated temporary DataStore to verify saving and reopening without touching real profile data.
3. With the verified Stage 2 backend, choose agriculture, make an incomplete profile, and verify UNKNOWN with unanswered information. Enter an explicit No on an exclusion and rediscover. Reopen the app and enable farmer information to check persistence. Ask Mitra about the same scheme and check availability separately.
4. Verify release configuration with :app:assembleRelease and the intended endpoint before distribution.

The Android build could not be run in the cloud workspace: the Gradle wrapper download failed (network unreachable), and no Android SDK is installed. The new Android tests have not been executed. Full localization, real authentication, deployment and end-to-end testing remain release work.

## Household persistence follow-up

The existing foreign-key relation cascades deletes from household to members. Room's old REPLACE insert on households could delete the parent and silently remove its children. The DAO now uses Upsert to update in place, and member edits/deletes are scoped to the primary household. Add/edit forms persist optional age, gender, occupation and annual income without treating blank answers as zero. No new Room columns were required, so database version 2 and its existing migration remain unchanged.

FamilyMemberDraftTest covers explicit zero, missing values and invalid values. HouseholdPersistenceTest creates an isolated test database, edits the parent and a member, reopens it, and checks deletion, nullable fields and preserved child rows. The Android CI workflow compiles the instrumentation APK and runs unit tests; the instrumentation suite itself still requires a device/emulator.

## Honest guest onboarding and hosted readiness

The original demo OTP accepted any six digits without sending SMS. Onboarding now explicitly enters a local guest profile without collecting a phone number or implying authentication. Previously saved profiles and optional contact numbers are retained, but numbers are labelled unverified. Real identity verification requires a configured authentication provider; no authentication backend or credentials have been fabricated.

The hosted service returned healthy but its OpenAPI UserDetails model lacks farmer_profile (GitHub Actions run 51517512497); the Stage 2 backend needs a separate verified deployment before live farmer discovery can work. API 37 is published in the SDK repository as platforms;android-37.0, which CI now installs without changing targetSdk or compileSdk.

## Safe compatibility with older deployments

Farmer-specific requests now require the health capability farmer_profile_v1 before sending farmer data. Discovery also checks farmer_profile_processed=true before storing a successful context or showing results. Older or inconsistent deployments produce an explicit unavailable message; general discovery does not require this capability. Mitra performs the same capability check before sending farmer-specific context. Tests cover the old-server rejection and the accepted new response.


## Live deployment and public browsing

Stage 2 backend release PR #7 deployed and validated against the live Render service. Android application revision 31e6afa passed unit, build, hosted contract, migration, persistence, and live discovery tests. Backend PR #8 adds public GET /catalogue; its 82-test suite passed and the new Render deployment is live.

Home and browse no longer use a hardcoded sample repository. They retrieve active, unassessed public catalogue metadata from the backend. A validated public-only snapshot is stored atomically under noBackupFilesDir, reused briefly, and explicitly labeled when cached. A refresh action updates it; if no trustworthy public cache or backend response is available, display unavailable rather than sample schemes. Personal scheme discovery is a separate screen; only its explicitly marked navigation opens a current assessment. Bookmarks retain public metadata only and are always labeled saved information, not a current eligibility decision.

The catalogue intentionally presents the two active records in the current verified backend catalogue, PM-KISAN and PMFBY. PM-KUSUM is under review and not shown as active. Additional government schemes require actual source and rule verification. Full multilingual scheme content and real SMS authentication remain later work.
