# Moth

**Moths have flames. We have feeds.**

A native Android digital well-being app for making scrolling visible while keeping the next choice yours.

## Current status

Under active implementation. **Not ready for public release.** The repository began empty on 1 December 2026. No real feed detector, teen comparison, privacy mechanism, or device-performance claim is approved by default.

The application is local-first and accountless. Measured feed activity, whole-app time, manual timers and synthetic test data are different metrics. Moth must never silently substitute one for another. Live city comparison is an optional, separately gated capability; synthetic testing is clearly labeled and isolated from personal history.

## Project

- `app/`: native Kotlin / Jetpack Compose application and Android integration.
- `core/`: Android-independent measurement, sessions, eligibility, recaps and comparison contracts.
- `server/`: optional comparison service and synthetic integration harness.
- `docs/`: research, architecture, privacy, testing, release gates and implementation evidence.
- `scripts/`: repository and release verification.

Build instructions and artifact status are maintained in [docs/RELEASE.md](docs/RELEASE.md). Start or resume engineering work from [docs/IMPLEMENTATION_LEDGER.md](docs/IMPLEMENTATION_LEDGER.md).

## Product boundaries

Moth uses no advertising SDKs, public teen profiles, high-scroll rewards, location tracking, content capture, automatic scrolling or background input injection. Count and time appear only when their measurement route is trustworthy. Unverified feeds remain unavailable. Manual awareness tools remain clearly labeled and cannot contribute to comparisons.

One-tap comparison placement and a 15-minute refresh are research proposals to validate. Neither is a locked product decision. See [docs/PRODUCT.md](docs/PRODUCT.md).

## Release responsibility

Passing source checks or producing a debug APK does not authorize release. Real-device measurement, accessibility and performance validation, external privacy/behavioral/legal reviews, policy review, production signing and store submission remain explicit gates.
