# JanSahayak

Android-first government scheme discovery and eligibility guidance, with a FastAPI backend and Mitra assistant. JanSahayak is not a government approval service.

## Source and release branches

- [Android integration source](https://github.com/naveenmohanka/JanSahayak/tree/integration/stage2-android) — current development and tested debug APKs.
- [Android integration base](https://github.com/naveenmohanka/JanSahayak/tree/integration/api-persistence) — target for Android pull requests; the latest application work remains in PR #6 pending device acceptance.
- [Backend production source](https://github.com/naveenmohanka/JanSahayak/tree/jan-sahayak-backend) — deployed to the existing Render service.
- [GitHub Actions](https://github.com/naveenmohanka/JanSahayak/actions) — builds, unit tests, Android runtime tests, and production verification.
- [Release and CI/CD runbook](docs/ci-cd.md)
- [Backend health](https://jansahayak-backend-bxv9.onrender.com/health)

The default `main` branch holds project-level automation and documentation. Android and backend source are intentionally still maintained in their respective branches; this update does not consolidate or overwrite those histories.
