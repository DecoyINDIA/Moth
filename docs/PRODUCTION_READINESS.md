# Production readiness

Updated 5 December 2026. This is the single checklist for getting Moth from today's tester build to a release people can install from Google Play. [RELEASE.md](RELEASE.md) keeps the evidence history, and [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md) keeps the detail.

## Verdict

**Not shippable yet.** The engineering base is solid: CI, an encrypted local store, R8-shrunk release packaging, an emulator matrix on API 30, 35 (16 KiB pages) and 36, and no Internet permission in the shipping flavor. The main gap is the product itself. **The release build does not count anything.** The floating counter runs only in the debug-class `capture` build (`dist/Moth-Tester.apk`). In `localRelease` the accessibility service is disabled. Shipping today would put a Counter tab with nothing behind it on Play.

## What this pass changed

| Change | Where |
|---|---|
| Emulator matrix fixed ([run 47549223601](https://github.com/DecoyINDIA/Moth/actions/runs/47549223601), all three images green). It had failed on every push since MTH-029 while every instrumented test passed, because the recorder still expected 17 local tests (there are 19) and the API 36 appearance check still asserted 4 tabs (there are 3). A suite-count failure now says what ran against what was expected. | `.github/workflows/device-verification.yml`, `scripts/run_device_checks.sh` |
| Release signing wired. `localRelease` is signed when `MOTH_RELEASE_STORE_FILE`, `MOTH_RELEASE_STORE_PASSWORD`, `MOTH_RELEASE_KEY_ALIAS` and `MOTH_RELEASE_KEY_PASSWORD` are set (optional `MOTH_RELEASE_STORE_TYPE`, default `pkcs12`), or when the gitignored `signing/release-signing.properties` exists with keys `storeFile`, `storeType`, `storePassword`, `keyAlias` and `keyPassword`. Without either, the build stays unsigned, as before. No key exists in this repository. | `app/build.gradle.kts` |
| Version override. `-Pmoth.versionCode=N -Pmoth.versionName=X.Y.Z` sets the Play version without editing the build file. The checked-in default stays `1` / `0.1.0`. | `app/build.gradle.kts` |
| The `labRelease` variant no longer exists. The lab flavor carries INTERNET plus a cleartext loopback config, so it can never become a release by accident. | `app/build.gradle.kts` |
| CI builds the unsigned release bundle (`:app:bundleLocalRelease`, the AAB that Play takes), so R8 and release lint run on every push. | `.github/workflows/verify.yml` |

## Blocking items, in order

Owner means who has to act. "Engineering" is work an agent can do once you decide.

| # | Item | Owner | What clears it |
|---|---|---|---|
| 1 | **Decide to ship the counter in release.** Enable `MothObservationService` and the capture logic in `localRelease`, which today has a no-op `TesterCalibration` in `app/src/release`. | You, then engineering | Your go-ahead. Engineering then moves the capture code into `main`, keeps the per-app allowlist and the no-content rule, and adds a test that the release manifest enables exactly one service. |
| 2 | **Prominent disclosure and consent screen.** Play requires an in-app disclosure, separate from the system accessibility screen, before the user turns on a non-tool AccessibilityService. It must say what is read (structural scroll events in the listed apps), what is not (no text, no screenshots) and that nothing leaves the phone. | Engineering | A screen shown before the accessibility settings shortcut, with an affirmative button. Copy reviewed by you. |
| 3 | **Counting accuracy on real phones.** The counting rules (MTH-031, MTH-039) have only synthetic and emulator evidence. The owner saw counting start late in YouTube and X. | You (phones), engineering (fixes) | Run the tally protocol in [MEASUREMENT.md](MEASUREMENT.md) on two or three phones for Instagram, YouTube Shorts, Facebook, Threads and X. Capture `adb logcat -d -s MothCalibration` and fix the rules against it. Decide an acceptable error, for example within 10% of a hand tally. |
| 4 | **Keep counts across process death.** Counts live in memory and vanish when Android kills the service. | Engineering | Persist per-day per-app totals in the existing encrypted store. Delete-all and the under-13 erase must clear them. |
| 5 | **Upload key and Play App Signing.** | You | Generate an upload key (`keytool -genkeypair -keystore upload.p12 -storetype pkcs12 -keyalg RSA -keysize 4096 -validity 10000 -alias upload`), back it up in two places, enrol in Play App Signing and set the `MOTH_RELEASE_*` variables. Back up `signing/` (the tester key) at the same time. |
| 6 | **Publisher identity and public pages.** | You | Developer account (an organization account needs a D-U-N-S number), privacy policy URL, support email and a source licence decision. |
| 7 | **Play Console declarations.** | You, with engineering drafting | Target audience (13 and up, so teen audiences and their content rules apply), content rating questionnaire, Data safety (no data collected or shared, all processing on-device), the AccessibilityService declaration and its demo video, and a closed testing track. New personal developer accounts must run a closed test with testers before production access. |
| 8 | **Legal check for teens.** Moth targets 13–17. Several regions treat under-18s as children for consent, India's DPDP Act among them. On-device-only processing may keep Moth outside those rules, but that call belongs to a lawyer. | You (counsel) | A written opinion covering your launch countries. Until then, launch adults-only or limit the countries you launch in. |
| 9 | **Compare tab.** Real comparison has no server, no privacy mechanism and no approval. The release tab shows only a gated state. | You | Either hide the tab in release until a backend exists or keep it with honest "not available yet" copy. A real backend means paid infrastructure and the privacy work in [COMPARISON.md](COMPARISON.md). |

## Should do before 1.0

- Physical-device checks: battery over a day of use, OEM background killing (Xiaomi, OnePlus, Samsung), the pill over the notification shade, lock screen and full-screen video, cutouts and notches.
- Accessibility: a TalkBack and Switch Access pass on Counter and Settings. Large text is checked on an emulator only.
- 25 lint warnings, including the floating view's accessibility and docking hints.
- At 320dp and 200% text, the three nav tabs wrap into two rows with Settings full width. The layout was sized for four tabs.
- Crash reporting: none exists, by design (no Internet permission). The Play Console's Android vitals covers crashes and ANRs without an SDK. Rely on that rather than adding one.
- The API 35 16 KiB emulator crash seen twice earlier (runs 46701077258 and 46807182605). It did not appear in runs 47538165379 or 47549223601. Its cause is still unknown.

## Release procedure (once 1–7 are done)

```sh
export MOTH_RELEASE_STORE_FILE=/secure/path/upload.p12
export MOTH_RELEASE_STORE_PASSWORD=...  MOTH_RELEASE_KEY_ALIAS=upload  MOTH_RELEASE_KEY_PASSWORD=...
./gradlew clean :core:test :app:testLocalDebugUnitTest :app:lintLocalRelease :app:bundleLocalRelease \
  -Pmoth.versionCode=2 -Pmoth.versionName=0.2.0
# Upload app/build/outputs/bundle/localRelease/app-local-release.aab to the closed testing track.
```

Bump `moth.versionCode` on every upload. Play rejects a code it has already seen.
