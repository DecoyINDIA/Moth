# Build and release record

> **Start here for shipping:** [PRODUCTION_READINESS.md](PRODUCTION_READINESS.md) lists what blocks a Play release, who has to act on each item, and how to sign a release build.

**Status: delivered local/synthetic engineering test implementation, version 0.1.0. Not ready for public release. M6 remains open.** Local and lab debug APKs are installable test artifacts. The R8/resource-shrunk local artifact is unsigned and cannot serve as a production release.

**Verification for the session UI update**

Source `e0d321e` passed 81 JVM cases and 10 selected Compose UI tests on a local Android 36 emulator. Local and lab debug APKs built, and lint reported zero errors and 29 warnings. Standard CI and all three emulator jobs passed. The workflow summaries record 145 instrumented invocations and 90 separately counted launch/PSS observations. [Standard CI](https://github.com/DecoyINDIA/Moth/actions/runs/46801922308) · [Emulator matrix](https://github.com/DecoyINDIA/Moth/actions/runs/46801922418) · [Android UI walkthrough](../README.md#walk-through-the-android-ui)

**Audited pre-update baseline:** source `1f15812491db78e38dd753a49d4a539167808bf9` passed the clean host build, ordinary Verify CI and selected Android matrix. The device run executed **142 of 142 passing invocations** from 36 authored methods: 47 on API 30, 47 on actual 16 KiB API 35 and 48 on API 36. Every image passed local/privacy/recovery/settings, all six synthetic lab cases and debug/disposable TEST-signed minified startup. API 36 passed the unchanged native appearance assertions and restored its AVD configuration. All raw device records and 14 captured frames have bounded independent review. The [independent integrated audit](reviews/INTEGRATED_AUDIT.md) returns **PASS WITH NON-BLOCKING FINDINGS** for the reviewed development integration and selected host/emulator scope. The baseline clean host build ran in **4 min 21 sec**, produced five APKs, passed 81 JVM cases and compiled all 36 instrumentation methods. All 32 baseline host previews also have bounded independent review.

The baseline clean build executed 210 of 212 tasks without a build cache. All **85 source/configuration inputs** stayed unchanged, aggregate SHA-256 `1731ce5a22ca64414528658745fae7ec41ba7bc97bda6e8c06be0b33f40bd6a1`. The label correction is confirmed in remote `main` at [`1f15812491db78e38dd753a49d4a539167808bf9`](https://github.com/DecoyINDIA/Moth/commit/1f15812491db78e38dd753a49d4a539167808bf9), tree `a01ae6d3c11ee4a13eb6b4dd68e87ee6c4ab8273`. Independent review matched all 103 recorded integration blobs, including the 85 build inputs. The build used these recorded inputs before serialized integration; byte-identical APKs across build hosts are not claimed. [integration.json](evidence/integration.json) retains that binding.

The audited baseline matrix [device run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353) at `1f15812491db78e38dd753a49d4a539167808bf9` recorded **142 passed / 142 invocations / zero failures or skips**, plus **90 separately counted emulator launch/PSS observations**. All three artifact digests and raw execution records were independently audited. [Verify run 46728110687](https://github.com/DecoyINDIA/Moth/actions/runs/46728110687) also passed both jobs at this source revision. The preceding `306fe908` matrix's 135/136 result and native appearance failure remain preserved below. [TESTING.md](TESTING.md#android-instrumentation-and-emulator-matrix) preserves earlier failed runs. Use [verification.json](evidence/verification.json) only for its identified source. The [implementation ledger](IMPLEMENTATION_LEDGER.md) and [review records](reviews) retain task-level integration and scope.

## Implemented scope

The implemented local app requires no account or comparison server and provides a user-started foreground manual timer; encrypted aggregate history; individual and daily recaps; configurable activity estimates; 13+/voice configuration; supported-feed status; overlay configuration and a time-zone-derived comparison city (MTH-033); privacy/export/deletion; settings recovery; accessibility settings; troubleshooting; About and bundled dependency notices. Preferences use app-private DataStore. Session history uses Android Keystore AES-GCM and bounded atomic ciphertext storage. Scoped Keystore, controller, export/failure, durable-prefix recovery, natural-expiry and five-mode settings cases passed on all three current emulator images. API 36 additionally passed the bounded native appearance case. External document-provider grants/stalls, abrupt interrupted writes and physical-device/OEM behavior remain separate gates.

The normal build has no Internet permission. The separate lab client and Python service implement live synthetic comparison, including snapshot cutoff validation, fixture updates, suppression and explicit stop. Generated fixtures never represent real participants or personal session history. A synthetic floating example works only inside Moth. Real Reels/X observation, the external measured bar, exact live rank and every real comparison remain disabled.

## Toolchain and setup

| Setting | Checked-in value |
|---|---|
| Java runtime/source target | JDK 17 / JVM 17 |
| Gradle wrapper | 9.6.0, distribution SHA-256 pinned |
| Android Gradle Plugin | 9.3.3 |
| Kotlin | 2.4.21 |
| Compose BOM | 2026.11.01 |
| Minimum Android | API 30 / Android 11 |
| Target Android | API 36 |
| Compile Android | API 37, minor API 1 (`android-37.1`) |
| Build Tools | 36.0.0 |
| CI SDK bootstrap | Command-line tools build 15859902 (22.0), explicitly installed through the pinned setup action |
| Product version | `0.1.0`, version code 1 |
| Host service/tests | Python 3.11+; optional runner pinned in `server/requirements-run.txt` |

The source of dependency versions is `gradle/libs.versions.toml`; app settings are in `app/build.gradle.kts`. The checked-in build defaults serialize work with one worker and a 1536 MiB Gradle heap. These are exercised host-build settings, not device memory results.

Install JDK 17 and Android command-line tools or Android Studio. Install the required SDK packages and complete any SDK license prompts in that environment:

```sh
sdkmanager 'platforms;android-37.1' 'build-tools;36.0.0' 'platform-tools'
```

Point `ANDROID_HOME` at the SDK, or put its absolute path in an uncommitted `local.properties` as `sdk.dir=/absolute/path/to/android-sdk`. Use the repository's wrapper; a separate system Gradle installation is unnecessary. Dependency downloads require access to the configured Google/Maven/Gradle repositories. Local operation after installation does not require those build services.

## Repeatable verification

From the repository root:

```sh
python3 scripts/check_repository.py
python3 -m unittest discover -s scripts -p 'test_repository_guard.py' -v
python3 scripts/import_research_copy.py --check
python3 -m unittest discover -s scripts -p 'test_copy_catalog.py' -v
python3 -m unittest discover -s server/tests -v
./gradlew clean :core:test :app:testLocalDebugUnitTest :app:lintLocalDebug :app:processLocalReleaseManifest :app:assembleLocalDebug :app:assembleLabDebug :app:assembleLocalDebugAndroidTest :app:assembleLabDebugAndroidTest :app:assembleLocalRelease --no-build-cache --stacktrace
python3 scripts/check_repository.py --merged
```

The refreshed host build passed all 81 JVM cases with zero failures/errors/skips and reported zero lint errors and 25 warnings. The online `NewerVersionAvailable` advisory disappeared since the preceding build; dependency versions and lint suppressions did not change. Thirty shared/local and six lab-only instrumentation methods are compiled and packaged with executable DEX code; no instrumented test ran on this build host. Separate backend/copy/guard records show 34, six and nine passing cases. A clean build demonstrates that the recorded setup builds; it does not establish byte-identical APKs across machines or debug signing keys.

The two `assemble...AndroidTest` tasks compile/package tests; they do not execute them. With a disposable AVD or explicitly owned Android test installation connected, select the ordinary local classes explicitly:

```sh
./gradlew :app:connectedLocalDebugAndroidTest --stacktrace --no-build-cache \
  -Pandroid.testInstrumentationRunnerArguments.class=com.moth.app.ui.MothSafetyUiTest,com.moth.app.data.EncryptedHistoryInstrumentedTest,com.moth.app.MothControllerInstrumentedTest,com.moth.app.MothExportInstrumentedTest,com.moth.app.MothStorageFaultInstrumentedTest
```

The selection at `e0d321e` contains 23 ordinary local methods. Separate process/settings phases, natural expiry and the native appearance case require their explicit host protocols. Run instrumentation with the documented filter. Tests refuse unexpected existing data. [Test selection, process protocol and acceptance criteria](TESTING.md)

The regular Verify workflow builds/tests Android variants and backend code, checks boundaries and compiles instrumentation. [Verify run 46728110687](https://github.com/DecoyINDIA/Moth/actions/runs/46728110687) passed both jobs at `1f158124`. Retrieved logs show six copy, nine guard and 34 backend cases passing, plus successful Android build/test/lint/package and artifact steps. [ci-run.json](evidence/ci-run.json) records those jobs; raw logs are in `artifacts/verification/ci-runs/46728110687/`. The separately executed current device matrix also passes its selected scope; the two workflows retain distinct reports and artifact identities.

The [device workflow](../.github/workflows/device-verification.yml) actually executes Android on standard public GitHub Linux runners: API 30, API 36 and API 35 with runtime-confirmed 16 KiB pages. Local-host virtualization limits no longer block all Android testing. The workflow records exact API/page size, APK hashes, XML, genuine direct-method transcripts, process identity, own-app captures and startup checks. Its minified smoke uses a disposable TEST-only signature, preserves the original unsigned artifact and deletes the temporary key/copy without uploading either. No production signing is involved.

| Completed emulator run | Actual outcome |
|---|---|
| [MTH-012, 46701077258](https://github.com/DecoyINDIA/Moth/actions/runs/46701077258), source `9415c800172c6290464b4feeb2dfb08488509b64` | API 30 and API 36 each passed 15 local + 3 lab cases and debug/minified startup. API 35 confirmed 16 KiB pages, then crashed during its local suite; no complete pass |
| [MTH-013, 46704463819](https://github.com/DecoyINDIA/Moth/actions/runs/46704463819), source `51d5145c93b97a1d01f1e51aac47c56e05f58372` | All three images passed 20 local cases, three separate recovery phases and debug startup. Four of six lab cases passed; two failed during navigation, so minified startup was not reached. The earlier API 35 crash did not recur; its cause remains unknown |
| [MTH-014/015, 46715336168](https://github.com/DecoyINDIA/Moth/actions/runs/46715336168), source `baf3df91c8ec11529ec9bb0b13e8131ee415ee8f` | All three images passed 22 local + 3 process-recovery + 1 expiry + 12 settings invocations. API 30/35 each passed five of six lab cases and debug startup, then failed one lab lifecycle timeout. API 36 failed appearance before lab/startup. Total 124 passed of 127 invocations; no minified startup was reached |
| [MTH-016/017, 46723321337](https://github.com/DecoyINDIA/Moth/actions/runs/46723321337), source `306fe908b8b15890e01f2aa92480d8f425a83470` | All three images passed 41 local/recovery/expiry/settings invocations. API 30/35 also passed six lab cases, debug/minified startup and 30 launch/PSS observations each. API 36 failed appearance before later stages. Total 135 passed of 136 invocations, one failure and 60 separate observations |
| [Audited baseline, 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353), source `1f15812491db78e38dd753a49d4a539167808bf9` | API 30/35 each passed 47 invocations. API 36 passed 48, including strict 320dp/200% native appearance and AVD restoration. Total 142/142 with zero failures/skips. All three debug/minified startup checks and 90 separate launch/PSS observations completed |
| [Session UI update, 46801922418](https://github.com/DecoyINDIA/Moth/actions/runs/46801922418), source `e0d321ee09f0416dac3240ed0ed3d8d5374f8df9` | API 30 and API 35/16 KiB each passed 48 invocations. API 36 passed 49, including native appearance and AVD restoration. Total 145/145 with zero failures/skips. All three debug/minified startup checks and 90 separate launch/PSS observations completed |

The earlier lab fixtures failed before Run, then timed out in live UI/leaving at `baf3df91`. The corrected fixture drains owned notices, verifies destination navigation and advances pending Compose disposal after Back while retaining all Stop/no-restart/no-band expectations. All six lab cases subsequently passed on API 30/35 at `306fe908`; that supports the corrected exercised path without establishing the exact cause of the old timeout or every delayed-I/O race.

At `306fe908`, API 36 passed all 41 local/recovery/expiry/settings invocations before failing native appearance. The diagnostic identifies Today’s reconstructed paragraph width as 372px and its stored layout as 211px; height agrees at 112px. Resolved Compose fast-path inspection explains the semantic reconstruction discrepancy, which does not prove glyph clipping. The current full-cell allocation retains font scale, measured fit/height and every test threshold. Original AVD settings were restored; no theme capture or later lab/startup/observation stage was reached on that API 36 run. The current `1f158124` rerun passes the same native assertions, produces both theme captures and completes every later stage. The earlier failed result remains unchanged.

## Artifacts and installation

These output locations and byte lengths describe the audited `1f158124` host build, aggregate `1731ce5a22ca64414528658745fae7ec41ba7bc97bda6e8c06be0b33f40bd6a1`. The remote matrix built its own APKs. Later builds replace these paths. Identify an artifact using the recorded source and SHA-256. [Baseline APK hashes](evidence/verification.json)

| Variant | Application ID / version | Artifact | Meaning |
|---|---|---|---|
| Local debug | `com.moth.app.debug` / `0.1.0` | `app/build/outputs/apk/local/debug/app-local-debug.apk` | Debug-signed, installable engineering test build; no Internet permission; 37,056,692 bytes |
| Synthetic lab debug | `com.moth.app.lab.debug` / `0.1.0-synthetic-lab` | `app/build/outputs/apk/lab/debug/app-lab-debug.apk` | Separate debug-signed test build with explicit synthetic loopback networking; 37,057,298 bytes |
| Local Android test runner | `com.moth.app.debug.test`, targeting local debug | `app/build/outputs/apk/androidTest/local/debug/app-local-debug-androidTest.apk` | 30 compiled methods; not the consumer app; 2,853,776 bytes |
| Lab Android test runner | `com.moth.app.lab.debug.test`, targeting lab debug | `app/build/outputs/apk/androidTest/lab/debug/app-lab-debug-androidTest.apk` | 36 compiled shared/lab methods; explicit selection required; 2,909,154 bytes |
| Local release build | `com.moth.app` / `0.1.0` | `app/build/outputs/apk/local/release/app-local-release-unsigned.apk` | R8/resource-shrunk **unsigned** packaging artifact; not a signed or approved release; 3,020,591 bytes |

On a test device you control, after confirming the intended test artifact:

```sh
adb install -r app/build/outputs/apk/local/debug/app-local-debug.apk
```

The local and lab variants have distinct package IDs and isolated app data. `-r` updates an existing matching debug installation; a mismatched signing key requires deliberate migration or removal of the old installation. Uninstalling deletes its local data. Do not sign the unsigned artifact with a production key or upload any artifact to a public channel without separate authorization.

Raw host reports are under `app/build/test-results/testLocalDebugUnitTest/`, `core/build/test-results/test/` and `app/build/reports/`. Current preserved evidence is in `artifacts/verification/final/`. Current render records are `artifacts/previews/render-manifest.json` and `artifacts/previews/independent-review-mth015-width.json`; preceding build/render/APK records are retained under `artifacts/verification/pre-mth015-width/`, with earlier sets under `pre-mth016/` and `pre-mth014/`. Downloaded device records are under `artifacts/device-runs/<run>/moth-device-<case>-<commit>/`. CI retains device artifacts for seven days. Generated files may be excluded from Git; preserve source-specific reports/hashes before expiration. [verification.json](evidence/verification.json) binds the compact evidence.

## Run the synthetic comparison laboratory

The core app does not need this service. For the explicitly labeled integration test, use a separate terminal from the repository root:

```sh
python3 -m venv .venv
. .venv/bin/activate
python3 -m pip install -r server/requirements-run.txt
python3 -m uvicorn server.moth_compare:app --host 127.0.0.1 --port 8765 --workers 1 --no-access-log --no-proxy-headers --http h11 --ws none
```

With an authorized Android test device connected, install the separate lab build and forward its loopback port:

```sh
adb install -r app/build/outputs/apk/lab/debug/app-lab-debug.apk
adb reverse tcp:8765 tcp:8765
```

In the lab app, complete local setup, open City comparison, choose a fixture city/scenario, and explicitly run the synthetic scenario. Exercise live updates, matching cutoff amounts, fixture increases/decreases, Stop, leaving the screen, backgrounding, sparse data, genuine snapshot expiry and offline/error recovery. The client uses a fixed simulated adult cohort; it does not submit the configured real age or personal history. The lab's five-second update cadence is a fixture setting, not a production refresh decision. Stop the service when the local exercise ends. See [COMPARISON.md](COMPARISON.md) and [the API contract](../spec/openapi.json).

A host loopback HTTP/schema smoke was executed against the Python service. At current source `1f158124`, all six selected lab cases passed on API 30, actual 16 KiB API 35 and API 36, including real UI updates, Stop/leaving, background/age restriction and same-turn Run/Stop. These results cover the exercised loopback paths, not every delayed-I/O cancellation race, public-service security or production privacy. No public endpoint, real-participation route or deployment exists. Binding this service to an external interface is outside the authorized lab setup.

## Verification and release gates

The table summarizes the audited `1f158124` baseline and the remaining release requirements. The session UI checks at `e0d321e` are recorded separately above. Legal, behavioral and physical-device approvals require separate evidence.

| Gate | Recorded status | Remaining requirement |
|---|---|---|
| Build | Clean build passed in 4 min 21 sec with five APKs and 85 unchanged inputs. Standard CI and the selected device matrix passed | Preserve source and artifact identity; cross-host byte reproducibility is not established |
| JVM behavior | 81 passed, comprising 37 core and 44 app, with zero failures/errors/skips | JVM fixtures do not establish Android lifecycle behavior |
| Backend/copy/guard | 34 backend and six copy-preservation cases passed; host HTTP smoke executed; nine new source-guard cases independently passed | Preserve each check's source/scope; future production operations remain separate |
| Lint | Zero errors and 25 warnings | Retain applicable runtime/accessibility warnings |
| Android instrumentation | **142/142 invocations** from 36 authored methods. API 30/35 passed 47 each and API 36 passed 48 with zero failures/skips. Raw records independently audited | Selected fixtures do not cover every lifecycle, provider or fault scenario |
| UI/UX | 32 host frames and all 14 device captures independently reviewed with viewport limits. API 36 passed strict 320dp/200% navigation and theme checks | Remaining focus, keyboards, landscape, motion and user evaluation |
| Measurement | Kotlin engine and synthetic tests implemented; no approved device/app profile | Real Reels/X tally/stopwatch trials and compatibility matrix; detectors stay disabled |
| Offline/local operation | No local Internet permission; scoped manual/history/export/settings/recovery paths passed on all three current images | External document-provider behavior and broader offline failure scenarios remain separate |
| Privacy/security | Keystore/controller/deletion/storage-fault, all five cold-settings modes and natural expiry passed on all three current images | Backup/restore, abrupt-write/key-loss, expert disclosure and real-feature threat review remain open |
| Accessibility | Scalable/semantic UI source, bounded large-text/RTL host review, recovery scrolling/callback cases on all three images, and native 320dp/200% appearance on API 36 | Full TalkBack, Switch Access, keyboard/focus/touch, translated text and external-overlay checks |
| Performance | Artifact-size/alignment checks pass; 30 returning process-cold launch/PSS observations collected on each current image, **90 total** | Representative startup/frame/memory/battery/thermal/network/OEM budgets remain unassessed; CI sample statistics do not pass them |
| Localization | English fallback and locale-aware formatting; 225 source rows preserved as six draft voice packs | Complete supported-locale translations, native/age review, long-string and real RTL-language validation |
| Comparison | All six selected lab transport/controller/UI cases passed on all three current images | Measurement, privacy, consent/regional and behavioral gates before real activation; unexercised cancellation races remain separate |
| Compliance | Current-source research and uncertainty matrix documented | Qualified regional/platform review; no legal certification or Play approval claimed |
| Independent review | Baseline source, 103-blob remote/85-input build binding, 32-frame/18-input render record, all three raw device artifacts and 14 actual frames reviewed | Expert, legal and behavioral approvals remain separate. [Integrated audit](reviews/INTEGRATED_AUDIT.md) |
| GitHub | Audited source `1f15812491db78e38dd753a49d4a539167808bf9` is in remote main history. Independent binding, standard CI and the selected device matrix passed. The ledger records later changes | Bind each verification record to the runtime source it tested |
| Public release | **Not approved; M6 incomplete** | Required gates, explicit production signing/public-deployment/store-submission authorization |

Refreshed APK checks confirmed debug signatures, no Internet permission in local app variants and disabled observation resources. Native ELF/ZIP alignment and static R8 constructor-retention checks passed; the local release artifact remains unsigned. Instrumentation classes are absent from all three app APKs. Packaging checks do not themselves establish startup or 16 KiB execution; the actual emulator evidence above is a separate record.

The completed runtime advisory query covers 131 resolved Android runtime/optional runner packages and returned no known affected packages at its recorded query time. It excludes build/test tooling and OS components and does not prove absence of vulnerabilities. Details and limitations remain in [SECURITY.md](SECURITY.md), the inventory and the final evidence record.

## Actions requiring external access or authorization

1. Provide representative physical Android devices/OEM coverage for real-feed validation, hardware-specific behavior, manual accessibility and performance measurement. Standard CI emulators are already available; their remaining automated checks do not require a new access approval. No real device/feed combination is currently approved.
2. Arrange real-device detector validation and current platform-policy review before approving any observation profile or external bar. Keep disabled capabilities closed while evidence is missing.
3. Obtain qualified privacy, regional legal and youth-safety review, and an approved ethical evaluation plan before real comparison or research with minors. The synthetic percentile band is not an approved privacy mechanism.
4. Approve spending and production infrastructure separately if needed. The current lab requires neither paid infrastructure nor a public service.
5. Authorize production signing, public deployment and Google Play submission separately after applicable gates pass. Provide production credentials only through an appropriate secret/signing system; none belongs in this repository.
6. Confirm the publishing entity, public policy/support contact details and source-license decision before public distribution. The project does not infer those legal/ownership choices from a GitHub username.

## Evidence and references

- [Verification manifest](evidence/verification.json): revision-specific source, counts, artifact sizes/hashes and evidence locations; do not apply an earlier record to changed source.
- [Independent integrated audit](reviews/INTEGRATED_AUDIT.md): findings, corrections, scope and final verdict.
- [Initial independent visual review](reviews/MTH-005.md), [settings/privacy review](reviews/MTH-014.md) and [native appearance review](reviews/MTH-015.md): source/visual findings and revision-specific runtime scope; current raw/visual records are under `artifacts/device-runs/46728111353/`.
- [Implementation ledger](IMPLEMENTATION_LEDGER.md): task commits, remote verification and next work.
- [Measurement](MEASUREMENT.md), [privacy](PRIVACY.md), [security](SECURITY.md), [compliance](COMPLIANCE.md), [performance](PERFORMANCE.md), [testing](TESTING.md), [known limitations](KNOWN_LIMITATIONS.md).

Toolchain source references checked during foundation work: [AGP compatibility](https://developer.android.com/build/releases/agp-9-3-0-release-notes), [Kotlin compatibility](https://kotlinlang.org/docs/gradle-configure-project.html), [Compose BOM](https://developer.android.com/develop/ui/compose/bom), [DataStore](https://developer.android.com/jetpack/androidx/releases/datastore) and [AndroidX versions](https://developer.android.com/jetpack/androidx/versions). The pinned files and actual build record determine what was used; these links are not claims that a later dependency release was tested.

## Moth Tester APK

`dist/Moth-Tester.apk` is a debug-class `localCapture` build signed with the local, self-signed Moth Tester key kept in the gitignored `signing/` folder (see [MOTH_TESTER.md](MOTH_TESTER.md#9-distribution-and-its-limits)). It was committed at the owner's request so it can be installed on a phone. It is not a release artifact. It is not production-signed or store-submitted, and it does not satisfy any release gate. See [MOTH_TESTER.md](MOTH_TESTER.md#9-distribution-and-its-limits).
