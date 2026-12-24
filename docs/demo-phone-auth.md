# Phone login (hackathon debug build)

The standard Android debug build using the hosted Render API starts with the phone
number form. Send OTP requests an OTP; it does **not** confirm that SMS was sent.
Enter the code received by SMS and verify to continue to Home. A successful
session is reused while valid; use Profile > Logout to sign out locally.

For an approved test recipient only:

1. Install the debug APK built with the project's actual local Firebase configuration.
2. In JanSahayak, enter the approved mobile number and tap Send OTP.
3. On the operator's Android handset, open the separate **JanSahayak Operator**
   launcher icon. If it is the same handset, switch via the launcher or Recents.
4. Enter the private gateway secret, fetch the next approved request, open the
   SMS app, check the recipient and body, then manually press Send.
5. Return to the operator and explicitly acknowledge the send. Acknowledgment
   does not prove delivery. Return to JanSahayak, enter the received OTP and verify.

The SMS test tool is only in the debug operator screen and does not authenticate.
There is no SEND_SMS permission or background sending. The operator entry is
not a security boundary: the backend's private secret and recipient allowlist
are required. Keep the secret out of source control and rotate if disclosed.
The demo sender's real phone number may appear on the recipient's SMS; plan
charges/limits and carrier terms still apply. Do not use this as a public SMS service.

The debug Render login provides a Firebase fallback; release builds and
local API debug targets use Firebase only. Real Firebase SMS may require
billing. Demo sessions are ephemeral and unsuitable for production.
CI generates a fake Firebase configuration strictly for build and test; its APK
does not have a real Firebase project. Never commit google-services.json.

Run locally: `./gradlew :app:assembleDebug :app:testDebugUnitTest`.
The instrumentation test DemoOtpLoginTest simulates the network callbacks;
it does not send SMS or validate the hosted authentication service.
