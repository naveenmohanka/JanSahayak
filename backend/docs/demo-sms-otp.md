# JanSahayak SMS OTP demo — NOT production authentication

This prototype is **off by default**. It does not change existing Firebase sign-in.
Do not deploy as an open public login service.

Environment variables on a private, HTTPS backend:
- `JANSAHAYAK_DEMO_OTP_ENABLED=true`
- `JANSAHAYAK_DEMO_GATEWAY_SECRET=<long random secret>`
- `JANSAHAYAK_DEMO_ALLOWED_PHONES=+919876543210,+919876543211` (only numbers with explicit permission)

Endpoints:
- POST `/demo-auth/request` with `{"phone":"+91..."}`: queue a 6-digit OTP for an approved number.
- GET `/demo-auth/gateway/next` with `X-Gateway-Secret`: returns next pending SMS for gateway.
- POST `/demo-auth/gateway/ack` with same header and `{"message_id":"..."}`: acknowledge after **confirmed delivery**.
- POST `/demo-auth/verify` with `{"phone":"+91...","code":"123456"}`: verifies and returns a short-lived bearer token.
- GET `/demo-auth/me` with `Authorization: Bearer <token>`: validates demo session.

**Limitations:** Single-process memory only; queues and sessions are lost on restart, and multiple Render workers/instances will not share state. No IP-level limits or distributed rate limiter. Gateway polling must use HTTPS and keep its secret out of the app repo. Acknowledgment alone does not prove delivery. The Android gateway and client login integration have NOT been implemented. The SMS gateway must not silently auto-send from a personal SIM without confirming operator terms and applicable messaging rules. Test only with consented numbers. Do not reuse these tokens to authorize existing personal-data APIs without adding server-side authentication middleware.

For production, use durable shared storage, distributed throttling, abuse monitoring, audit logs, secure gateway provisioning, compliant registered SMS delivery and account-specific data isolation.
