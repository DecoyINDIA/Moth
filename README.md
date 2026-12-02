# Moth

<img src="assets/brand/moth/App%20Icons/dark/moth-icon-dark-96.png" width="72" height="72" alt="">

**Moths have flames. We have feeds.**

A native Android digital well-being app being developed to make scrolling visible while keeping the next choice yours.

## Current status

**Version 0.1.0 is an engineering test build. Public-release gates and M6 remain open.** The approved logo is integrated across Android. The header and timer artwork refinements were independently reviewed and checked on an Android 36 emulator, and standard CI passed for the header revision `256dc17` ([Standard CI](https://github.com/DecoyINDIA/Moth/actions/runs/46814056708) · [Emulator matrix](https://github.com/DecoyINDIA/Moth/actions/runs/46814056896)). The last fully passing emulator matrix for app code is [run 46801922418](https://github.com/DecoyINDIA/Moth/actions/runs/46801922418) for the earlier `e0d321e` revision (145 invocations). The MTH-020 palette revision `fdf1671` passed [standard CI](https://github.com/DecoyINDIA/Moth/actions/runs/46807182598) but failed the [emulator matrix 46807182605](https://github.com/DecoyINDIA/Moth/actions/runs/46807182605) (API 36 passed; API 35 16 KiB crashed during the local suite, cause unknown; API 30 did not start tests because of a Maven Central 429), so current source has no passing emulator matrix. [Testing details](docs/TESTING.md)

The local experience works offline and requires no account. Real Instagram Reels/X observation, the external measured bar, exact city rank and all real comparisons remain disabled. Physical-device verification and real-feed validation remain open. [Release status](docs/RELEASE.md) · [Known limitations](docs/KNOWN_LIMITATIONS.md)

## Walk through the Android UI

Complete setup to reach **Today**. The following walkthrough assumes local history is enabled.

1. On **Today**, start a manual session. Moth pauses the timer when you leave the app. Choose **Finish & reflect** to end the timer and open the recap when the session is saved.
2. In the **session recap**, review the duration and how it was measured. You can mark the session as worthwhile or delete it with confirmation.
3. In **History**, tap a date for its daily recap or tap a session to open its individual recap. **History period** appears when stored sessions span more than one month. Your selection stays in place when you return from a recap.
4. In **Activities**, choose activities you want to see in your recaps. The control on the right of each row edits its estimated duration. Recaps show what could fit into the same time.
5. Under **Settings → Privacy & data**, review what Moth stores on this device, choose a retention period, export history through Android’s document picker, or delete local data.
6. Under **Settings → Floating bar**, select **Try the synthetic floating preview**. The pill shows the Moth symbol and a sample count. Tap it for session details, pause and hide controls, or to try the 50- and 100-reel pulses. Choose a starting position in Settings or drag the pill to move it. The preview stays within Moth.

[Build the debug APK](#build-a-local-test-apk) · [Design notes and screen states](docs/DESIGN_SYSTEM.md#navigation-and-surfaces)

## What is implemented

| Area | Delivered behavior |
|---|---|
| Local Android app | Accountless, offline manual awareness tools; history and recaps; activity selection and duration assumptions; export and deletion |
| Local storage | Aggregate session history encrypted with Android Keystore AES-GCM; app-private DataStore preferences; bounded storage, migration and interrupted-prefix handling |
| Product surfaces | Onboarding; age/residence and voice choices; Today; History; daily/session recaps; Activities; supported-feed status; overlay configuration; city configuration; privacy; settings-recovery route; accessibility; troubleshooting; About and bundled notices |
| Design and accessibility source | Original Moth artwork and Compose tokens, light/dark themes, reduced motion, scalable text and adaptive navigation. The pre-update baseline had 32 independently reviewed host renders and passed actual API 36 320dp/200% navigation and theme checks |
| Measurement foundation | Independently testable Kotlin session/measurement contracts, separate Reels/X feasibility adapters and synthetic regression events; no approved real detector profile |
| Floating experience | Explicitly synthetic preview inside Moth; external measured-window integration exists but remains inactive |
| Live comparison laboratory | Separate lab flavor and loopback Python/SQLite service; live fixture updates, matching contribution cutoffs, stop, sparse, stale and offline handling; no personal history upload |
| Research copy | All 225 source entries preserved across six draft voice packs; neutral ordinary copy and an explicit labeled preview; these are not six complete interface translations |

Manual time, whole-app time, measured feed activity and synthetic fixtures have different provenance. The app does not turn one into another. Whole-app time is currently a contract, not an implemented UsageStats collector. Daily recaps keep metric/feed totals separate and assign a session to its start date in the current device time zone. See [measurement](docs/MEASUREMENT.md) and [comparison](docs/COMPARISON.md).

## Audited pre-update baseline

| Evidence | Actual result and scope |
|---|---|
| Completed host verification | Label-width revision: 4 min 21 sec, 81 JVM cases (37 core, 44 app), zero lint errors and 25 warnings; 85 recorded inputs unchanged, aggregate `1731ce5a22ca64414528658745fae7ec41ba7bc97bda6e8c06be0b33f40bd6a1`. Separate records show 34 backend, six copy-preservation and nine repository-guard cases passing |
| Baseline CI | [Verify run 46728110687](https://github.com/DecoyINDIA/Moth/actions/runs/46728110687) passed both Android and comparison jobs at `1f158124`, with explicit six copy, nine guard and 34 backend passes. [Device run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353) passed all three jobs at the same source revision |
| Initial emulator matrix | [MTH-012 run](https://github.com/DecoyINDIA/Moth/actions/runs/46701077258): 15 local and three lab cases, plus debug/TEST-signed minified startup, passed on API 30 and API 36. The actual 16 KiB API 35 image crashed during its local suite |
| Expanded emulator matrix | [MTH-013 run](https://github.com/DecoyINDIA/Moth/actions/runs/46704463819): all 20 regular local cases and three separate recovery phases passed on all three images. Four of six lab cases passed; two failed to find a control after navigation. The earlier native crash did not recur, but its cause remains unknown |
| Preserved preceding failure | [Run 46723321337](https://github.com/DecoyINDIA/Moth/actions/runs/46723321337), source `306fe908`: 135 of 136 invocations passed; API 36 appearance failed. That failure and the earlier lab timeouts remain historical evidence, not passing results |
| Baseline emulator matrix | [Run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353), source `1f158124`: API 30 and actual 16 KiB API 35 each passed 47 invocations; API 36 passed 48, including strict native appearance. Total **142/142**, zero failures/skips, with debug/minified startup complete on every image |
| Visual review | 32 regenerated host renders bound to 18 UI/resource inputs. Actual API 36 light/dark captures show intact tab labels and theme-matched system icons. Strict geometry/overflow assertions and configuration restoration passed. Independent review of the 14 device captures passed with viewport limitations |
| Verified correction | Labels fill their bounded cell while retaining measured column selection, height reservation, full text scale and strict assertions. The corrected native appearance case and all five cold-settings fault protocols passed at `1f158124` |
| Emulator observations | 30 returning process-cold launch/PSS observations on each image, **90 total**, separate from instrumentation counts. Physical-device performance budgets remain unverified |

The recovery phases use distinct real processes and check one durable generated prefix without adding the unobserved gap. They do not simulate real feed activity or establish abrupt-write/OEM recovery. Full TalkBack, physical-device measurement and representative performance budgets remain open. [Testing](docs/TESTING.md) records exact selections, revision boundaries and limitations; [release gates](docs/RELEASE.md#verification-and-release-gates) remain explicit.

Independent task reviews and integrated audits are in [docs/reviews](docs/reviews). Their verdicts have defined source, artifact or executed-case scope; they do not approve a public release or real teen comparison. Use [verification evidence](docs/evidence/verification.json) only for the revision it identifies, not as approval of a later source change.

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
| [`assets/brand/moth/`](assets/brand/moth/Usage%20Guide.md) | Approved Moth logo kit, app icons and web exports |
| `docs/` | Research traceability, architecture, design, privacy, security, compliance, testing and evidence |
| `scripts/` | Copy preservation, repository boundaries, dependency inventory, notices and advisory checks |

Resume work from the [implementation ledger](docs/IMPLEMENTATION_LEDGER.md). Canonical repository: [DecoyINDIA/Moth](https://github.com/DecoyINDIA/Moth), branch `main`. The verified integration baseline and task-level history belong in the ledger and final evidence record, not a copied hash from an earlier APK build.

## Product boundaries

Moth uses no advertising SDKs, public teen profiles, high-scroll rewards, GPS, feed-content capture, automatic scrolling or background input injection. Unverified measurements remain unavailable. Synthetic examples are labeled and cannot enter personal history. This implementation makes no established well-being-effectiveness claim.

**Moth is the product name; PulseBar is only the research codename.** Live city comparison during an eligible session remains the product requirement. One-tap placement and a 15-minute refresh are proposals to validate. The synthetic laboratory's faster cadence is a test setting. No weekly reveal replaces the live concept. See [product requirements](docs/PRODUCT.md).

## Release responsibility

Representative physical-device accuracy, remaining interaction/accessibility/performance checks, disclosure-risk analysis, ethical behavioral evaluation, regional legal and platform review remain open. Real teen comparisons stay disabled. Paid infrastructure, public deployment, production signing and Google Play submission require separate authorization.
