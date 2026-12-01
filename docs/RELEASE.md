# Build and release record

**Status: delivered local/synthetic engineering test implementation, version 0.1.0. Not ready for public release. M6 remains open.** Local and lab debug APKs are installable test artifacts. The R8/resource-shrunk local artifact is unsigned and cannot serve as a production release.

The independent integrated source review accepted the corrected local/synthetic scope, including retention fixes INT-07 and INT-08. The refreshed clean build for those corrections passed in 4 min 7 sec, with 179 tasks (177 executed, two up-to-date) and no build cache. All 75 recorded source/configuration inputs stayed unchanged during the build. Earlier artifacts under `artifacts/verification/pre-int07/` are superseded for this revision and must not supply final hashes. Use [verification.json](evidence/verification.json) for the final source baseline, artifact digests, byte lengths, tests and limitations; the underlying current build record is `artifacts/verification/final/summary.json`.

Runtime/configuration source baseline verified in remote `main`: [`faff6b772d4fc3aa980df0470440fb7a3ae66320`](https://github.com/DecoyINDIA/Moth/commit/faff6b772d4fc3aa980df0470440fb7a3ae66320). Task-level integration records and the final integrated evidence verdict are maintained in the [implementation ledger](IMPLEMENTATION_LEDGER.md) and [integrated audit](reviews/INTEGRATED_AUDIT.md). The full Android CI run has been triggered; a passing remote result is not yet claimed.

## Implemented scope

The implemented local app requires no account or comparison server and provides a user-started foreground manual timer; encrypted aggregate history; individual and daily recaps; configurable activity estimates; age/residence/voice configuration; supported-feed status; overlay and city configuration; privacy/export/deletion; accessibility settings; troubleshooting; About and bundled dependency notices. Preferences use app-private DataStore. Session history uses Android Keystore AES-GCM and bounded atomic ciphertext storage. JVM/source checks cover these contracts; actual Keystore, document-provider, process-death and device interactions remain unexecuted gates.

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
python3 scripts/import_research_copy.py --check
python3 -m unittest discover -s scripts -p 'test_copy_catalog.py' -v
python3 -m unittest discover -s server/tests -v
./gradlew clean :core:test :app:testLocalDebugUnitTest :app:lintLocalDebug :app:processLocalReleaseManifest :app:assembleLocalDebug :app:assembleLabDebug :app:assembleLocalDebugAndroidTest :app:assembleLocalRelease --no-build-cache --stacktrace
python3 scripts/check_repository.py --merged
```

The source guard, copy/backend tests, JVM tests, lint and APK assembly completed successfully in the host verification lane. The final build includes the corrected retention controller; its source fingerprints and artifact records are preserved together. A clean build demonstrates that the checked-in setup builds in the recorded environment. It does not establish byte-identical APKs across different machines or debug signing keys.

`assembleLocalDebugAndroidTest` compiles/packages instrumentation tests. It does not run them. With an authorized Android test device connected:

```sh
./gradlew :app:connectedLocalDebugAndroidTest
```

That command has **not** been executed here: no physical device or supported emulator was available. See [TESTING.md](TESTING.md) for required lifecycle, storage-failure, accessibility and interaction scenarios.

The pinned GitHub workflow builds/tests Android debug variants, compiles instrumentation, checks boundaries, and runs backend tests. Its first full Android run failed before compilation because the Ubuntu runner lacked `sdkmanager` on PATH. Commit `420ded5f49f6acba2d84136645a9c461614517a8` adds explicit, pinned SDK initialization. [Corrected run 46691529061](https://github.com/DecoyINDIA/Moth/actions/runs/46691529061) completed successfully for both Android and comparison jobs; [ci-run.json](evidence/ci-run.json) records all step results. The local unsigned release/R8 check is an additional exercised host gate. CI compiles instrumentation but does not execute it.

## Artifacts and installation

These are exact output locations under the repository root. The evidence manifest records the final bytes and hashes; do not substitute values from an earlier attempt.

| Variant | Application ID / version | Artifact | Meaning |
|---|---|---|---|
| Local debug | `com.moth.app.debug` / `0.1.0` | `app/build/outputs/apk/local/debug/app-local-debug.apk` | Debug-signed, installable engineering test build; no Internet permission; 37,018,188 bytes |
| Synthetic lab debug | `com.moth.app.lab.debug` / `0.1.0-synthetic-lab` | `app/build/outputs/apk/lab/debug/app-lab-debug.apk` | Separate debug-signed test build with explicit synthetic loopback networking; 37,018,790 bytes |
| Android test runner | Test APK targeting local debug | `app/build/outputs/apk/androidTest/local/debug/app-local-debug-androidTest.apk` | Instrumentation package; not the consumer app; 2,571,864 bytes |
| Local release build | `com.moth.app` / `0.1.0` | `app/build/outputs/apk/local/release/app-local-release-unsigned.apk` | R8/resource-shrunk **unsigned** packaging artifact; not a signed or approved release; 3,014,855 bytes |

On a test device you control, after confirming the intended test artifact:

```sh
adb install -r app/build/outputs/apk/local/debug/app-local-debug.apk
```

The local and lab variants have distinct package IDs and isolated app data. `-r` updates an existing matching debug installation; a mismatched signing key requires deliberate migration or removal of the old installation. Uninstalling deletes its local data. Do not sign the unsigned artifact with a production key or upload any artifact to a public channel without separate authorization.

Raw reports are under `app/build/test-results/testLocalDebugUnitTest/`, `core/build/test-results/test/` and `app/build/reports/`. Final preserved evidence is under `artifacts/verification/final/`; render evidence is `artifacts/previews/render-manifest.json`. Generated build outputs and large evidence files may be excluded from Git; rebuild them or use the exact artifact locations in the delivery record. The compact committed [verification manifest](evidence/verification.json) identifies the reviewed outputs.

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

A host loopback HTTP/schema smoke was executed against the Python service. The Android-to-service run above remains blocked by the absent device/emulator. No public endpoint, production admission route or deployment has been created. Binding this service to an external interface is outside the authorized lab setup.

## Verification and release gates

The evidence below deliberately distinguishes executed host checks, source review and unexecuted Android behavior.

| Gate | Recorded status | Remaining requirement |
|---|---|---|
| Build | Final corrected-source clean build passed in 4 min 7 sec; four artifacts produced; full Android/backend CI passed at `420ded5` | A successful host/CI build does not execute Android |
| JVM behavior | Final build: 81 passed, comprising 37 core and 44 app; zero failures/errors/skips | JVM fixtures do not establish Android lifecycle behavior |
| Backend/copy | 34 backend and six copy-preservation tests passed; host HTTP smoke executed | Android transport execution and future production-scale/operations work remain separate |
| Lint | Final build: zero errors, 26 warnings | Retain warning inventory and evaluate applicable runtime/accessibility items; not a zero-warning result |
| Android instrumentation | 12 cases compiled and packaged; **zero executed** | Run on representative Android devices, including storage/Keystore/failure/lifecycle paths |
| UI/UX | 28 actual Compose host renders individually reviewed; large-text and RTL blockers corrected | Device interaction, focus, scrolling, keyboards, native window/system bars, motion and user evaluation |
| Measurement | Kotlin engine and synthetic tests implemented; no approved device/app profile | Real Reels/X tally/stopwatch trials and compatibility matrix; detectors stay disabled |
| Offline/local operation | Source architecture and local packaged-manifest boundary checked; no local Internet permission | Execute core flows offline on Android, including recovery, deletion and export failures |
| Privacy/security | Threat/data/retention models, fail-closed source boundaries, task reviews and runtime advisory inventory completed | Android cryptographic/deletion/backup tests; formal disclosure safeguards and real-feature threat review |
| Accessibility | Scalable/semantic UI source and reviewed large-text/RTL frames | TalkBack, Switch Access, keyboard/focus/touch and native-overlay tests |
| Performance | Budgets and resource bounds defined; final artifact sizes and native/ZIP alignment checked | Startup, frame time, memory, battery, thermal, network and OEM measurements remain unmeasured |
| Localization | English fallback and locale-aware formatting; 225 source rows preserved as six draft voice packs | Complete supported-locale translations, native/age review, long-string and real RTL-language validation |
| Comparison | Synthetic client/service implemented and host service tested; no real intake | Android end-to-end run; measurement, privacy, consent/regional and behavioral gates before any real activation |
| Compliance | Current-source research and uncertainty matrix documented | Qualified regional/platform review; no legal certification or Play approval claimed |
| Independent review | Task reviews and fresh integrated audit bind reviewed local/synthetic source, exact artifacts and remote configuration | Preserve the audit's device, expert and public-release limitations |
| GitHub | Runtime baseline `faff6b772d4fc3aa980df0470440fb7a3ae66320` and corrected CI configuration `420ded5f49f6acba2d84136645a9c461614517a8` verified in remote `main`; full CI passed | Documentation-only closeout preserves these tested inputs; task history is in the ledger |
| Public release | **Not approved; M6 incomplete** | Required gates, explicit production signing/public-deployment/store-submission authorization |

Final APK checks confirmed debug signatures on the local/lab/test APKs, no Internet permission in local app variants, and disabled observation resources. Native ELF/ZIP alignment and static R8 constructor-retention checks passed. None of these packaging checks establishes application startup or 16 KiB device execution.

The completed runtime advisory query covers 131 resolved Android runtime/optional runner packages and returned no known affected packages at its recorded query time. It excludes build/test tooling and OS components and does not prove absence of vulnerabilities. Details and limitations remain in [SECURITY.md](SECURITY.md), the inventory and the final evidence record.

## Actions requiring external access or authorization

1. Provide representative Android devices or an approved emulator/testing environment to execute instrumentation, transport, accessibility, lifecycle, storage and performance validation. No device/feed combination is currently certified as compatible.
2. Arrange real-device detector validation and current platform-policy review before approving any observation profile or external bar. Keep disabled capabilities closed while evidence is missing.
3. Obtain qualified privacy, regional legal and youth-safety review, and an approved ethical evaluation plan before real comparison or research with minors. The synthetic percentile band is not an approved privacy mechanism.
4. Approve spending and production infrastructure separately if needed. The current lab requires neither paid infrastructure nor a public service.
5. Authorize production signing, public deployment and Google Play submission separately after applicable gates pass. Provide production credentials only through an appropriate secret/signing system; none belongs in this repository.
6. Confirm the publishing entity, public policy/support contact details and source-license decision before public distribution. The project does not infer those legal/ownership choices from a GitHub username.

## Evidence and references

- [Final verification manifest](evidence/verification.json): source baseline, counts, artifact sizes/hashes and evidence locations.
- [Independent integrated audit](reviews/INTEGRATED_AUDIT.md): findings, corrections, scope and final verdict.
- [Independent visual review](reviews/MTH-005.md): actual 28-image inspection and runtime limits.
- [Implementation ledger](IMPLEMENTATION_LEDGER.md): task commits, remote verification and next work.
- [Measurement](MEASUREMENT.md), [privacy](PRIVACY.md), [security](SECURITY.md), [compliance](COMPLIANCE.md), [performance](PERFORMANCE.md), [testing](TESTING.md), [known limitations](KNOWN_LIMITATIONS.md).

Toolchain source references checked during foundation work: [AGP compatibility](https://developer.android.com/build/releases/agp-9-3-0-release-notes), [Kotlin compatibility](https://kotlinlang.org/docs/gradle-configure-project.html), [Compose BOM](https://developer.android.com/develop/ui/compose/bom), [DataStore](https://developer.android.com/jetpack/androidx/releases/datastore) and [AndroidX versions](https://developer.android.com/jetpack/androidx/versions). The pinned files and actual build record determine what was used; these links are not claims that a later dependency release was tested.
