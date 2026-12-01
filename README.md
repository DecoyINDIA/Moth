# Moth

**Moths have flames. We have feeds.**

A native Android digital well-being app being developed to make scrolling visible while keeping the next choice yours.

## Current status

**Version 0.1.0 is an engineering test build. It is not ready for public release, and M6 is not complete.** Installable local and synthetic-lab debug APKs and an unsigned, minified local APK have been produced. The corrected controller passed the final clean host build; the authoritative source/artifact record is [verification evidence](docs/evidence/verification.json).

The delivered local experience includes a user-started **foreground manual timer**, saved history, individual and daily recaps, configurable activity equivalents, privacy controls and the complete applicable configuration screens. Real Instagram Reels/X observation, the external measured bar, exact city rank and all real comparisons remain disabled. No physical device or supported emulator was available, so an installable APK is not evidence of Android runtime validation. [Release status](docs/RELEASE.md) and [known limitations](docs/KNOWN_LIMITATIONS.md) distinguish implementation from verification.

## What is implemented

| Area | Delivered behavior |
|---|---|
| Local Android app | Accountless, offline manual awareness tools; history and recaps; activity selection and duration assumptions; export and deletion |
| Local storage | Aggregate session history encrypted with Android Keystore AES-GCM; app-private DataStore preferences; bounded storage, migration and interrupted-prefix handling |
| Product surfaces | Onboarding; age/residence and voice choices; Today; History; daily/session recaps; Activities; supported-feed status; overlay configuration; city configuration; privacy; accessibility; troubleshooting; About and bundled notices |
| Design and accessibility source | Original Moth artwork and Compose tokens; light/dark themes, reduced-motion option, scalable text and adaptive navigation; 28 actual host-rendered frames independently reviewed |
| Measurement foundation | Independently testable Kotlin session/measurement contracts, separate Reels/X feasibility adapters and synthetic regression events; no approved real detector profile |
| Floating experience | Explicitly synthetic preview inside Moth; external measured-window integration exists but remains inactive |
| Live comparison laboratory | Separate lab flavor and loopback Python/SQLite service; live fixture updates, matching contribution cutoffs, stop, sparse, stale and offline handling; no personal history upload |
| Research copy | All 225 source entries preserved across six draft voice packs; neutral ordinary copy and an explicit labeled preview; these are not six complete interface translations |

Manual time, whole-app time, measured feed activity and synthetic fixtures have different provenance. The app does not turn one into another. Whole-app time is currently a contract, not an implemented UsageStats collector. Daily recaps keep metric/feed totals separate and assign a session to its start date in the current device time zone. See [measurement](docs/MEASUREMENT.md) and [comparison](docs/COMPARISON.md).

## Verification snapshot

The completed host checks record **81 JVM tests** (37 core, 44 app), **34 backend tests** and **six copy-preservation tests** passing. Lint reports **zero errors and 26 warnings**. **Twelve Android instrumentation tests compiled; zero ran.** Twenty-eight actual Compose preview images were individually reviewed; their large-text navigation and RTL punctuation defects were corrected. A loopback HTTP smoke exercised the Python service. Android-to-service execution, TalkBack, physical-device measurement and device performance remain unverified. The final corrected-source build completed in 4 min 7 sec; its source binding and remaining gates are tracked in [release evidence](docs/RELEASE.md#verification-and-release-gates).

Independent task reviews and the fresh integrated audit are in [docs/reviews](docs/reviews). Their verdicts have defined source/host-evidence scope; they do not approve a public release or real teen comparison.

## Build a local test APK

Use JDK 17, Python 3.11+ for verification scripts, Android SDK platform `android-37.1`, Build Tools `36.0.0` and the checked-in Gradle wrapper. Point `ANDROID_HOME` or an uncommitted `local.properties` at the SDK, then run:

```sh
./gradlew :app:assembleLocalDebug
```

Output: `app/build/outputs/apk/local/debug/app-local-debug.apk`. This debug variant has no Internet permission. The minimum Android API is 30 (Android 11); the target is 36 and compile SDK is 37.1. These platform settings are not a verified device matrix.

[Build, verification, lab setup and artifact instructions](docs/RELEASE.md) include the separate lab APK and unsigned release-build artifact. Production signing material is not present.

## Repository guide

| Location | Purpose |
|---|---|
| `app/` | Kotlin/Jetpack Compose app, Android storage/lifecycle integration and disabled observation boundary |
| `core/` | Android-independent measurement, sessions, eligibility, recaps and comparison contracts |
| `server/` and `spec/` | Synthetic comparison service, tests and API contract |
| `docs/` | Research traceability, architecture, design, privacy, security, compliance, testing and evidence |
| `scripts/` | Copy preservation, repository boundaries, dependency inventory, notices and advisory checks |

Resume work from the [implementation ledger](docs/IMPLEMENTATION_LEDGER.md). Canonical repository: [DecoyINDIA/Moth](https://github.com/DecoyINDIA/Moth), branch `main`. The verified integration baseline and task-level history belong in the ledger and final evidence record, not a copied hash from an earlier APK build.

## Product boundaries

Moth uses no advertising SDKs, public teen profiles, high-scroll rewards, GPS, feed-content capture, automatic scrolling or background input injection. Unverified measurements remain unavailable. Synthetic examples are labeled and cannot enter personal history. This implementation makes no established well-being-effectiveness claim.

**Moth is the product name; PulseBar is only the research codename.** Live city comparison during an eligible session remains the product requirement. One-tap placement and a 15-minute refresh are proposals to validate. The synthetic laboratory's faster cadence is a test setting. No weekly reveal replaces the live concept. See [product requirements](docs/PRODUCT.md).

## Release responsibility

Real-device accuracy, Android runtime/accessibility/performance tests, disclosure-risk analysis, ethical behavioral evaluation, regional legal and platform review remain open. Real teen comparisons stay disabled. Paid infrastructure, public deployment, production signing and Google Play submission require separate authorization; none has occurred.
