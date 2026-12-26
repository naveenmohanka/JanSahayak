# JanSahayak Privacy Policy — REVIEW DRAFT

**Status:** Draft for accuracy/legal review. **Do not publish as a final policy or submit to Google Play until the verification items below are completed.**  
**Last reviewed:** 24 December 2026  
**Privacy and support contact:** cadaver93@gmail.com (approved for public display by project owner)

## About JanSahayak
JanSahayak helps people discover Indian government schemes and understand indicative eligibility. It is not a government authority, does not grant benefits, and does not guarantee eligibility or approval.

**Operator:** JanSahayak is independently operated by an individual, not a registered company or organization (confirmed by the project owner). **Individual operator's legal/public name and any legally required address:** [VERIFY AND INSERT BEFORE PUBLICATION].

## Information handled by the Android app
The current app allows entry of a name, optional unverified mobile number, address, language preference, household/family-member details, farmer-profile answers, and saved schemes. The app stores profile preferences and farmer answers using Android DataStore and household and saved-scheme records using a local Room database.

When a user requests scheme discovery or eligibility, relevant submitted eligibility/profile answers are transmitted over HTTPS to the JanSahayak backend. When a user chats with Mitra, the message and any included farmer context are sent to the backend, which uses Google Gemini to generate responses. **Do not submit Aadhaar numbers, bank account information, passwords, or OTPs in Mitra chat.**

Voice features use Android SpeechRecognizer and TextToSpeech. Speech/audio and spoken response text may be processed by the speech-service provider configured on the device. Availability and processing depend on the device's speech services. The app requests microphone permission for speech recognition.

## How information is used
Information is used to save app preferences and user-entered profiles on the device, display saved schemes, evaluate scheme discovery/eligibility requests, and generate requested Mitra replies. Eligibility guidance is informational and not an official government decision.

## Service providers and disclosures
- **JanSahayak backend:** receives the data supplied in network requests for discovery/eligibility and Mitra.
- **Google Gemini:** receives Mitra content passed to the AI provider through the backend.
- **Device speech-service provider:** may process microphone input and speech output text when voice features are used.

**VERIFY:** exact Gemini service/data-processing terms applicable to the deployed project, any additional hosting/logging/analytics services, and whether backend or provider logs retain request contents. Do not claim zero retention or no sharing until verified.

## Storage, backup, and deletion
Profile and farmer preferences are stored locally in DataStore; household and saved-scheme records are stored in a local database. The Android manifest currently enables backup. The app's backup configuration excludes the local database and a specified DataStore preferences file from cloud backup/device transfer; **this exclusion must be tested on supported Android versions**.

Users can remove locally stored app data through Android system settings (Settings → Apps → JanSahayak → Storage → Clear storage). This resets local app data and onboarding. Clearing local storage **does not erase data already transmitted to the backend or third-party services**.

**VERIFY BEFORE PUBLICATION:** actual server-side storage and log retention periods, provider retention, deletion-request handling and response timelines, and whether any user-level deletion endpoint or manual deletion process exists. Contact cadaver93@gmail.com for privacy questions; **do not promise a specific deletion outcome or deadline until a process is verified**.

## Security
The release API is configured for HTTPS. No app or internet service can guarantee absolute security. **VERIFY:** production logging/redaction, secrets management, backup behavior, access controls, and incident contact process.

## Children, location and permissions
The app requests Internet and microphone permissions. **VERIFY:** whether precise location, analytics identifiers, crash reporting, or any additional information is collected in the release build; whether the app is intended for children and any applicable age requirements.

## Policy updates and contact
This policy will be updated when actual data practices or service providers change. Privacy/support contact: **cadaver93@gmail.com**.

---

## Release blockers — remove this section only after verifying each item
- [ ] Confirm the individual operator's public/legal name and any applicable contact/address requirements.
- [ ] Audit actual backend request logs, storage, retention, deletion requests and provider terms.
- [ ] Verify Gemini and device speech data disclosures and any additional SDKs.
- [ ] Test backup and device-transfer exclusions for DataStore and Room on supported Android versions.
- [ ] Decide guest-only versus verified authentication and document the real behavior.
- [ ] Verify all policy statements against the release APK and backend; obtain required legal review.
- [ ] Publish at a stable publicly accessible HTTPS URL and link it from the app and Play listing.
