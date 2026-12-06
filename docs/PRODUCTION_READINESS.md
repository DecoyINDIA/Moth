# Production readiness

Updated 6 December 2026. This is the single checklist for getting Moth from today's tester build to a release people can install from Google Play. [RELEASE.md](RELEASE.md) keeps the evidence history, and [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md) keeps the detail.

## Verdict

**Not shippable yet, but the release build is now the real product.** Since MTH-043 `localRelease` carries the reel counter: the accessibility service, the floating pill and the status bar number, behind a Play-style prominent disclosure. The engineering base is solid: CI, an encrypted local store, R8-shrunk release packaging, an emulator matrix on API 30, 35 (16 KiB pages) and 36, and no Internet permission in the shipping flavor. What still blocks Play is evidence and paperwork, not code: real-phone accuracy (item 3), the upload key, publisher identity, the Play declarations and a legal check for teens (items 5–8).

## What this pass changed

| Change | Where |
|---|---|
| Emulator matrix fixed ([run 47549223601](https://github.com/DecoyINDIA/Moth/actions/runs/47549223601), all three images green). It had failed on every push since MTH-029 while every instrumented test passed, because the recorder still expected 17 local tests (there are 19) and the API 36 appearance check still asserted 4 tabs (there are 3). A suite-count failure now says what ran against what was expected. | `.github/workflows/device-verification.yml`, `scripts/run_device_checks.sh` |
| Release signing wired. `localRelease` is signed when `MOTH_RELEASE_STORE_FILE`, `MOTH_RELEASE_STORE_PASSWORD`, `MOTH_RELEASE_KEY_ALIAS` and `MOTH_RELEASE_KEY_PASSWORD` are set (optional `MOTH_RELEASE_STORE_TYPE`, default `pkcs12`), or when the gitignored `signing/release-signing.properties` exists with keys `storeFile`, `storeType`, `storePassword`, `keyAlias` and `keyPassword`. Without either, the build stays unsigned, as before. No key exists in this repository. | `app/build.gradle.kts` |
| Version override. `-Pmoth.versionCode=N -Pmoth.versionName=X.Y.Z` sets the Play version without editing the build file. The checked-in default stays `1` / `0.1.0`. | `app/build.gradle.kts` |
| The `labRelease` variant no longer exists. The lab flavor carries INTERNET plus a cleartext loopback config, so it can never become a release by accident. | `app/build.gradle.kts` |
| CI builds the unsigned release bundle (`:app:bundleLocalRelease`, the AAB that Play takes), so R8 and release lint run on every push. | `.github/workflows/verify.yml` |
| **The release build counts (MTH-043).** The counter code moved from `app/src/capture` to a shared `app/src/counter` source set used by exactly the `release` and `capture` build types; `debug` and `lab` keep the service manifest-disabled for instrumentation. The repository guard fails if any other source set enables the service or if the counter set feeds any other build type. Release copy says "estimated count" instead of "unverified tester count", and onboarding/About say "Early access" instead of "Test build". R8 strips `Log.i/d/v` in release, so the `MothCalibration` diagnostics exist only in the tester build. | `app/src/counter/`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `scripts/check_repository.py` |
| **Prominent disclosure (MTH-043).** Tapping "Open accessibility settings" while the counter is off now shows "How Moth counts": what Moth reads, what it never reads, that nothing leaves the phone and that it is not an accessibility tool, with "Agree and open settings" and "Not now". Only Agree opens settings. Turning the counter off goes straight to settings. The instrumented UI test checks both paths. | `MothSessionScreens.kt`, `strings.xml`, `MothSafetyUiTest.kt` |

## Blocking items, in order

Owner means who has to act. "Engineering" is work an agent can do once you decide.

| # | Item | Owner | What clears it |
|---|---|---|---|
| 1 | ~~Ship the counter in release.~~ **Done (MTH-043).** Owner approved on 6 December 2026. | — | Release emulator check: a throwaway-signed `localRelease` on API 36 bound the service, configured counting, recognised YouTube and posted "Moth: 0 / YouTube: 0" with no crash. No Short was counted there because the overloaded emulator turned swipes into long-presses; counting itself is item 3. |
| 2 | ~~Prominent disclosure and consent screen.~~ **Done (MTH-043), copy needs your read.** | You | Read the "How Moth counts" text in `strings.xml` (`counter_disclosure_body`) and the accessibility service description (`observation_service_description` in `app/src/counter`). Play reviewers compare them with the declaration form and the demo video. |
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
