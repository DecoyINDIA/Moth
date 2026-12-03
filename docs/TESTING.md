# Testing and verification

The 2 December shared-control polish passed the local debug and instrumentation APK build, 46 app JVM tests, local lint and the repository guard. All 10 `MothSafetyUiTest` synthetic UI cases passed on an API 36 emulator, including recovery at 320dp and 200% text. Independent source review passed. Visual review of all affected screens, broader accessibility checks and physical-device testing remain open for this revision.

MTH-025, commit `11488ee`, redesigned the floating counter. The local debug APK built, 45 app JVM tests passed, and local lint and the source and merged-manifest guards passed. On an Android API 36 emulator, the synthetic preview was exercised at left, center and right positions. Both sample milestone pulses, pause, hide and dismissal on leaving Moth were observed. With the system animator scale set to zero, the sample milestone used a static highlight; the prior setting was restored. Independent source review covered the overlay's gates, lease, touch handling and milestone behavior. This scope does not verify a real feed, the external window, a physical device or a full emulator matrix.

MTH-022 at `213f7d0` corrected the timer mark's ring overlap. The local debug APK, app JVM tests, lint and merged-manifest guard passed. The normal-size Android 36 idle screen was visually inspected. Independent review checked the rendered idle state and source geometry across timer phases. [Standard CI](https://github.com/DecoyINDIA/Moth/actions/runs/46813552936) passed. Its emulator workflow was cancelled after a newer revision was pushed.

MTH-023 at `256dc17` removed the header backing and applied the theme foreground to the symbol and wordmark. Local debug build, app JVM tests, lint and merged-manifest guard passed. Android 36 Light and Dark screens at normal text size were visually inspected and independently reviewed. [Standard CI](https://github.com/DecoyINDIA/Moth/actions/runs/46814056708) passed. The [emulator matrix](https://github.com/DecoyINDIA/Moth/actions/runs/46814056896) was running when this documentation was updated.

MTH-021 verified the approved brand artwork on Android. The host checks reported 81 JVM cases, successful local and lab debug and local test builds, and zero lint errors with 29 warnings. The source and merged-manifest checks passed. Android 36 passed 10 selected Compose UI cases and a native appearance case in Light and Dark at 320dp and 200% text. The first native attempt stopped at the existing-settings ownership check. A fresh disposable AVD passed, and the original size, density and font scale were restored after each attempt. APK resource inspection and independent review covered the Android 11 starting-window fallback and the adaptive icon's monochrome layer.

MTH-021 `b82a037` passed [standard CI](https://github.com/DecoyINDIA/Moth/actions/runs/46812622588). Its [emulator workflow](https://github.com/DecoyINDIA/Moth/actions/runs/46812622655) was cancelled after a newer revision was pushed.

MTH-020 source `fdf1671` passed [standard CI](https://github.com/DecoyINDIA/Moth/actions/runs/46807182598). Its [Android emulator matrix](https://github.com/DecoyINDIA/Moth/actions/runs/46807182605) failed: `target-api36` (API 36 `google_apis`) passed (local 23/23, lab 6/6, recovery/expiry/settings, native 320dp/200% appearance and restoration, debug/TEST-signed minified smoke, 30 startup/PSS observations); `pages16k-api35` (API 35 `google_apis_ps16k`) failed during the local suite after 3 of 23 cases (2 passed, `backgroundPauseAndActivityRecreationPreserveManualProvenance` failed) with a native crash (`com.moth.app.debug` tombstone during DataStore Preferences read in `transformAndWrite`), cause unknown because the 400-line crash-buffer tail truncated frames #0–#9, signal and abort message, and lab/recovery/launch/performance did not run; `minimum-api30` (API 30 `google_apis`) failed before any test ran (0 XMLs) with Maven Central HTTP 429 downloading `protobuf-java-4.28.3.pom` for `com.android.tools.utp:android-test-plugin-host-additional-test-output`. No passing emulator matrix exists for current app source (`fdf1671` and later); the last fully passing matrix for app code is run `46801922418` at `e0d321e`.

MTH-020 passed 81 JVM cases, 10 selected Compose UI tests and the separate native Android 36 appearance case in Light and Dark at 320dp and 200% text. The disposable AVD's size, density and font scale were restored. Local and lab debug APKs and the local instrumentation APK built. Lint reported zero errors and 29 warnings. The source and merged-manifest guard checks passed. The Windows run of the supplemental guard fixtures encountered path-separator assertion mismatches. The emulator walk used local manual timer data. Physical haptic and full assistive-technology verification remain open.

The MTH-018 session UI revision `e0d321e` passed 81 JVM cases, 10 selected Compose UI tests on a local Android 36 emulator, and standard CI. Its CI emulator run recorded 145 passing invocations with zero failures or skips and 90 separate launch/PSS observations. The detailed raw-artifact review below belongs to the earlier `1f158124` baseline. [Standard CI](https://github.com/DecoyINDIA/Moth/actions/runs/46801922308) · [Emulator run](https://github.com/DecoyINDIA/Moth/actions/runs/46801922418)

## Repeatable checks

Use the committed Gradle wrapper with JDK 17 and the SDK versions in `docs/RELEASE.md`. On Windows, install `server/requirements-test.txt` (`python -m pip install -r server/requirements-test.txt`) before running `server/tests` so `zoneinfo` has time zone data; `PYTHONUTF8` is no longer needed.

```sh
python3 scripts/check_repository.py
python3 -m unittest discover -s scripts -p 'test_repository_guard.py' -v
python3 scripts/import_research_copy.py --check
python3 -m unittest discover -s scripts -p 'test_copy_catalog.py' -v
python3 -m unittest discover -s server/tests -v
./gradlew :core:test :app:testLocalDebugUnitTest :app:lintLocalDebug :app:assembleLocalDebug :app:assembleLabDebug :app:assembleLocalDebugAndroidTest :app:assembleLabDebugAndroidTest :app:assembleLocalRelease
python3 scripts/check_repository.py --merged
```

The local release artifact is unsigned and is built to exercise resource shrinking/R8; it is not a production release. The local and lab debug APKs are installable test artifacts. Instrumentation compilation is distinct from execution.

## Behavioral coverage

| Suite | Verified behavior |
|---|---|
| Core measurement/session | Forward/reverse/repeated/index-gap signals, dwell, comments/nesting, unknown layouts, time-only fallback, monotonic clocks, interruption, expiry and metric provenance |
| Core policy/comparison/recap | Age/region/consent gates, separate review evidence, calendar day/DST/cutoff, matching own receipt, stale/sparse suppression and approximate equivalents |
| History codec | v1/v2 migration into v3, separate manual/observed checkpoints, corruption/truncation, duplicate IDs, bounded records, synthetic rejection and retention |
| Android structural mapper | Positive window trust, exact metadata contract, delayed/unknown/changed windows, separate Reels/X semantics, profile gates and measured-only overlay eligibility |
| Lab presentation | Preserve newer fixture input, reject already-expired queued responses, missing freshness fail-closed, atomic snapshot removal |
| Daily recap | Metric/feed separation, unknown-source isolation, start-date/time-zone assignment, overnight sessions and empty/deleted days |
| Copy resolver/importer | All 225 drafts preserved, no automatic promotion, factual provenance, age/tone/trigger gates, safe placeholders and global fallback |
| Synthetic service | Strict payloads, own-only tokens, replay/idempotence, concurrency, deletion/expiry, fixed snapshots, day/DST, sparse/suppression states and unconditional real-route rejection |

The current label-width host build completed in 4 min 21 sec with all 81 JVM cases passing (37 core, 44 app), zero failures/errors/skips and zero lint errors/25 warnings. Its 85 inputs stayed unchanged, aggregate `1731ce5a22ca64414528658745fae7ec41ba7bc97bda6e8c06be0b33f40bd6a1`. Only the online `NewerVersionAvailable` advisory disappeared; pinned versions and suppressions did not change. The source is integrated at `1f15812491db78e38dd753a49d4a539167808bf9`; [verification.json](evidence/verification.json) binds the recorded build inputs and artifact hashes. Separate backend/copy/guard records show 34, six and nine passing cases. Host counts do not establish Android runtime execution.

The current [Verify run 46728110687](https://github.com/DecoyINDIA/Moth/actions/runs/46728110687) passed both jobs at `1f15812491db78e38dd753a49d4a539167808bf9`; retrieved logs confirm six copy, nine guard and 34 backend cases plus successful Android build/test/lint/package and artifact steps. Independent review matched 103 remote blobs, including all 85 host build inputs. [Device run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353) passed all three jobs: **142/142 instrumentation invocations**, plus **90 separate launch/PSS observations**. The API 36 native appearance assertions and configuration restoration passed. Independent review checked all raw device records and individually opened all 14 current captures. The preceding `306fe908` run's 135/136 result and appearance failure remain preserved below; the current native pass comes from its own actual execution.

## Android instrumentation and emulator matrix

The completed MTH-012 host build compiled 18 unique instrumentation methods: 15 shared/local and three lab-only. Its local test APK contains 15 methods and its lab test APK contains 18; that workflow selects 15 local plus three lab cases per emulator. Compilation was verified from packaged DEX definitions and method code, with zero instrumentation execution on the build host. Actual execution subsequently completed on two remote emulator images; the third image failed as recorded below.

MTH-013 compiled 29 unique methods: 23 in the local test APK and 29 in lab, with actual DEX method definitions and code verified. Its selected execution was **20 regular local + 6 lab + 3 separate recovery invocations** per emulator. That run completed with partial failures, recorded below. Its 81 inputs, including the then-current 14 UI inputs, remained unchanged during its clean build.

The current build compiles all **36 unique methods** with executable DEX bodies: 30 shared/local methods in the local test APK and those 30 plus six lab-only methods in the lab test APK. They include opt-in native appearance, recovery scrolling/callback, and separate settings/retention phases. Build-host instrumentation execution remains zero; the separate current remote matrix passed 142 invocations on three emulator images. This is 36 authored methods, repeated across images and settings-fault modes, not 142 distinct tests. All 32 current host previews were regenerated against 18 UI/resource inputs, with the review scope below. Every suite listed next passed its selected current invocation; its execution limits remain explicit.

| Android suite | Authored scope | Execution limit |
|---|---|---|
| Nine Compose safety cases | Onboarding/under-13 safety, manual labels, deletion confirmation, retention choices, stale/sparse suppression, daily-to-session navigation and large-text recovery route/scroll/confirmation | Uses synthetic UI fixtures, and callbacks alone do not establish controller or persistence behavior |
| Four storage/manifest cases | Actual Android Keystore AES-GCM, scoped key deletion/tamper handling and packaged permission boundaries | Isolated test storage; does not cover backup/restore, every OEM or interrupted filesystem writes |
| Three controller cases | Actual `MainActivity`, application-owned controller and encrypted history: manual foreground/background timing and Activity recreation, history-off/on boundaries, deletion and under-13 restrictions | Reads storage after a changed-preference actor barrier at paused/idle boundaries; Activity recreation is not process death; no injected I/O failure |
| Three lab transport cases | Actual Android HTTP/JSON/monotonic-clock path: changing live synthetic cutoff, sparse suppression and expiry to stale | Generated cohort over a loopback service; no real intake, full UI-navigation cancellation scenario or public transport/security claim |
| One export case | Actual controller/ContentResolver output, provenance, real stream-open failure, retry and under-13 rejection | Owned app-cache file URIs; excludes the CreateDocument chooser, external providers and URI-grant behavior |
| Storage-failure cases | Four MTH-013 cases exercise finish/write failure, history-off cleanup failure, deletion failure and under-13 cleanup/age-loosening; MTH-014 adds simultaneous settings-write and history-erase failure followed by restrictive retry | Owned file/permission obstructions do not establish every I/O combination or hardware-failure behavior |
| Three comparison-lifecycle cases | Actual application/controller and UI: live cutoff, Stop/leaving, background/age restriction and same-turn Run/Stop | Synthetic loopback cohort; does not establish a queued slow-I/O race, all cancellation behavior or public-service behavior |
| Three recovery phases | Separate instrumentation processes recover a durable manual prefix once and preserve it across another restart | Requires a fresh owned installation, explicit nonce/source/phase arguments and a host-confirmed process stop between invocations; no abrupt in-flight write or OEM-kill claim |
| Three settings-recovery phase methods | Valid saved seven-day policy and generated encrypted records; corruption/missing/empty/read-error/denied-history-parent checks; repeated cold lock and explicit reset | All five faults/15 invocations passed on each current image, including actual EACCES, propagated errors, no default-policy write, permission restoration and restored-access cold lock. Still three unique methods; no arbitrary hardware-failure guarantee |
| One natural-expiry case | The surviving Activity/model crosses a real retention deadline; failed pruning must hide only the expired record and keep mutations/export closed until cleanup | Owned ciphertext/write obstruction; no active-timer or arbitrary hardware-failure claim |
| One native-appearance case | Actual MainActivity at 320dp/200% system text, four tabs, dark/light theme actions, native bar flags and two own-window images | Passed at current `1f158124` on API 36, retaining every geometry/overflow assertion and producing dark/light native captures with exact AVD restoration. Other images mark this case inapplicable; full accessibility is not implied |

The workflow [.github/workflows/device-verification.yml](../.github/workflows/device-verification.yml) uses fresh x86_64 AVDs on standard public GitHub Linux runners. Local-host KVM unavailability no longer blocks all Android execution. The configured matrix is:

| Case | Android API | System image target | Required runtime evidence |
|---|---:|---|---|
| Minimum supported API | 30 | `google_apis` | Actual API, image fingerprint, ABI and page size recorded |
| Target API | 36 | `google_apis` | Actual API, image fingerprint, ABI and page size recorded |
| 16 KiB pages | 35 | `google_apis_ps16k` | `adb shell getconf PAGE_SIZE` must return `16384`; an image name or ZIP alignment result is insufficient |

### Completed MTH-012 emulator results

[Run 46701077258](https://github.com/DecoyINDIA/Moth/actions/runs/46701077258) tested source `9415c800172c6290464b4feeb2dfb08488509b64`. Its per-case `environment.txt` and `test-summary.json` records show:

| Actual runtime | Local suite | Selected lab suite | Actual debug/minified startup | Result |
|---|---|---|---|---|
| API 30, x86_64, 4 KiB pages | 15 passed; zero failures/errors/skips | Three passed; zero failures/errors/skips | Both completed | PASS for this selected scope |
| API 36, x86_64, 4 KiB pages | 15 passed; zero failures/errors/skips | Three passed; zero failures/errors/skips | Both completed | PASS for this selected scope |
| API 35, x86_64, verified 16 KiB pages | XML records 11 cases with one failure; the 15-case suite did not complete | Not executed | Neither completed | FAIL; process crash under investigation |

This provides 18 distinct passing methods exercised on each of two images, not 36 different authored tests. The partial 16 KiB run is not a passing device gate. Downloaded evidence is under `artifacts/device-runs/46701077258/moth-device-<case>-9415c800172c6290464b4feeb2dfb08488509b64/`. This is emulator evidence; no physical-device or real-feed accuracy result is implied.

### Completed MTH-013 emulator results

[Run 46704463819](https://github.com/DecoyINDIA/Moth/actions/runs/46704463819) tested `51d5145c93b97a1d01f1e51aac47c56e05f58372`. On each API 30, API 36 and actual 16 KiB API 35 image, all 20 regular local cases and all three separately invoked recovery phases passed. Four of six lab cases passed: the three transport cases and same-turn Run/Stop case. The two other application-lifecycle tests failed to find the Run control after navigation. This is a partial result, not a passing expanded matrix. The fixture's pending deletion notice is a source-supported possible click obstruction; clearing that notice and checking the destination are targeted fixture corrections whose results must be verified separately.

The earlier API 35 process crash did not recur in these local/recovery checks, but its cause remains unknown. The API 36 record also confirms its real debug launch; the failed lab suite prevented completion of that run's minified smoke. Preserve each actual phase transcript alongside its parsed `result.json`; these contain distinct process identities and the unchanged generated checkpoint, not fabricated JUnit XML. MTH-014 has additional runtime/privacy source changes and cannot inherit a passing result from this earlier revision.

### Completed MTH-014/015 emulator results

[Run 46715336168](https://github.com/DecoyINDIA/Moth/actions/runs/46715336168) tested `baf3df91c8ec11529ec9bb0b13e8131ee415ee8f`. All three downloaded artifact digests and their XML/direct transcripts were independently audited. Every image passed 22 ordinary local cases with zero failures/errors/skips, three process-recovery phases, one natural-expiry case, and all 12 settings-fault phases with cross-phase checks: 38 passing invocations per image before the next stage.

| Actual runtime | Later stage | Invocation total | Debug/minified startup |
|---|---|---:|---|
| API 30, x86_64, 4 KiB | Five of six lab cases passed; live UI/leaving method timed out | 43 passed / 44 executed | Debug passed; minified not reached |
| API 35, x86_64, verified 16 KiB | Five of six lab cases passed; same method timed out | 43 passed / 44 executed | Debug passed; minified not reached |
| API 36, x86_64, 4 KiB | Native appearance failed before lab | 38 passed / 39 executed | Neither stage reached |

The full failed matrix executed **127 invocations: 124 passed and three failed**. No image reached minified startup. These are repeated invocations across the 36-method source inventory, not 127 distinct authored tests. The original source-specific reports and artifact digests remain under `artifacts/device-runs/46715336168/`; the compact current [device-run.json](evidence/device-run.json) identifies its own revision.

The API 36 appearance invocation failed `MothAppearanceInstrumentedTest` at `layout.hasVisualOverflow`. The preceding 48dp, horizontal/native-inset and single-line assertions passed for the current label, but the transcript does not identify that label or overflow axis. No appearance PNG was produced before the assertion. Original AVD size, density and font settings were restored. Lab and debug/minified startup were not reached in this job, so this is a failed matrix case despite its privacy/recovery passes.

The API 30/35 lab failure occurred in `liveUiUpdatesStopAndLeavingTheScreenCannotRestoreTheBand`, after the fixture had progressed beyond the prior missing-Run failure. The 35-second timeout does not identify the precise wait. Source inspection supports a possible test-clock/disposal gap after Compose Back navigation: a plain coroutine wait does not advance pending Compose work. The targeted correction calls `ui.waitForIdle()` after Back and asserts Today is present and Run absent before waiting on controller state. Existing Stop, no-restart and no-band expectations remain unchanged. The subsequent `306fe908` API 30/35 runs passed that corrected method; this supports the exercised synchronization path without establishing a product defect or retrospectively proving the old timeout’s exact cause.

The first source-reviewed navigation candidate reserved rounded-up intrinsic width and height and added static-label/layout diagnostics without changing thresholds or font scale. It built and passed bounded host review, but its next native run still failed as detailed below. Both failures remain preserved; they were not relabeled as passes.

### Preceding metadata-correction matrix and width finding

[Run 46723321337](https://github.com/DecoyINDIA/Moth/actions/runs/46723321337) tested `306fe908b8b15890e01f2aa92480d8f425a83470`. Each image passed 22 regular local, three process-recovery, one natural-expiry and 15 settings invocations: **41 passing invocations per image**, with all five settings-fault protocols and cross-phase checks complete.

| Runtime | Lab and appearance | Instrumentation total | Debug/minified startup | Launch/PSS observations |
|---|---|---:|---|---:|
| API 30, 4 KiB | All six lab cases passed; appearance inapplicable | 47 passed / 47 executed | Both passed | 30 complete |
| API 35, verified 16 KiB | All six lab cases passed; appearance inapplicable | 47 passed / 47 executed | Both passed | 30 complete |
| API 36, 4 KiB | Appearance failed; lab not reached | 41 passed / 42 executed | Neither reached | 0; stage not reached |

The aggregate is **135 passed / 136 invocations / one failure**, with **60 separate performance observations**. All three ZIP digests and raw reports were independently reviewed. Performance observations are not test methods, and repeated phase invocations are not additional authored methods. API 30/35 meet this revision’s selected functional/launch scope; the full matrix fails because API 36 appearance did not pass.

The API 36 diagnostic now identifies `Today`: `multiParagraph=372×112px`, `layout=211×112px`, width overflow true and height overflow false. The cell’s padded maximum width is 372px. Inspection of the resolved Compose 1.13 binary and [primary ParagraphLayoutCache source](https://android.googlesource.com/platform/frameworks/support/+/8accfc5c39d7d3fa005b8e06ee2cf7314211bcf4/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/text/modifiers/ParagraphLayoutCache.kt) shows that the fast Text(String) path reconstructs its semantic MultiParagraph from the incoming maximum width while retaining the smaller intrinsic layout size. This explains the reported mismatch; it does not prove 372px glyph clipping.

The correction at `1f158124` gives each centered label `fillMaxWidth()` within its bounded cell. Measured one/two-column selection, rounded height reservation, full font scale and every appearance assertion remain unchanged. Source, clean build and fresh host-render review pass. The actual current rerun below passed those same native assertions and produced both theme captures. It supplies new execution evidence rather than reclassifying the earlier failure.

### Current completed emulator matrix

[Run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353) tested `1f15812491db78e38dd753a49d4a539167808bf9`. All three raw artifact digests, original XML, genuine direct-invocation transcripts, cross-phase identities and results were independently audited. No invocation was skipped or failed.

| Actual runtime | Local / lab methods | Process / expiry / settings invocations | Native appearance | Instrumentation total | Debug / TEST-minified startup | Separate launch/PSS observations |
|---|---|---|---|---:|---|---:|
| API 30, x86_64, 4 KiB | 22 / 6 passed | 3 / 1 / 15 passed | Inapplicable in this protocol | **47/47 passed** | Both passed | 30 valid |
| API 35, x86_64, actual 16 KiB | 22 / 6 passed | 3 / 1 / 15 passed | Inapplicable in this protocol | **47/47 passed** | Both passed | 30 valid |
| API 36, x86_64, 4 KiB | 22 / 6 passed | 3 / 1 / 15 passed | Passed; original AVD settings restored | **48/48 passed** | Both passed | 30 valid |

The total is **142/142 invocations from 36 authored methods**, with **90 valid performance observations counted separately**. Current raw records live under `artifacts/device-runs/46728111353/moth-device-<case>-1f15812491db78e38dd753a49d4a539167808bf9/`; `run-summary.json` and the three `independent-<case>-review.json` files preserve totals and scope. The independent auditor opened all 14 actual captures, returning **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS** in `independent-native-visual-review.json`. The [independent integrated audit](reviews/INTEGRATED_AUDIT.md) returns **PASS WITH NON-BLOCKING FINDINGS** for development integration and the selected host/emulator scope. These selected emulator results do not approve physical/OEM behavior, real feeds, complete accessibility or public release.

The MTH-012 workflow runs its 15 local methods, a fresh actual debug `MainActivity` startup, three selected lab methods, and startup of a minified `localRelease` copy with a disposable **TEST-only** signature. The MTH-013 integration expands the selections as described above and adds the separately orchestrated recovery phases. The smoke verifies that Moth stays alive and resumed, captures its own onboarding screen, and checks bounded fatal-runtime logs. This is a short startup exercise, not a startup benchmark or a full application walkthrough. CI preserves the original unsigned APK, deletes the temporary signing key, and does not upload that key or the test-signed copy. No production identity, production signing or store submission is involved.

Use a disposable AVD or an explicitly owned test installation. The controller suite refuses pre-existing user state; do not clear a user's installation merely to satisfy test setup. With the emulator already booted, run:

```sh
./gradlew :app:connectedLocalDebugAndroidTest --stacktrace --no-build-cache \
  -Pandroid.testInstrumentationRunnerArguments.class=com.moth.app.ui.MothSafetyUiTest,com.moth.app.data.EncryptedHistoryInstrumentedTest,com.moth.app.MothControllerInstrumentedTest,com.moth.app.MothExportInstrumentedTest,com.moth.app.MothStorageFaultInstrumentedTest
```

The explicit class list excludes the process-recovery, settings-recovery, retention-expiry and native-appearance classes. Running the entire package without this filter would incorrectly invoke their opt-in methods without the required host protocol. Start the loopback service using [COMPARISON.md](COMPARISON.md#run-locally), then select only the two lab classes:

```sh
adb reverse tcp:8765 tcp:8765
./gradlew :app:connectedLabDebugAndroidTest --stacktrace --no-build-cache \
  -Pandroid.testInstrumentationRunnerArguments.class=com.moth.app.network.ComparisonLabInstrumentedTest,com.moth.app.MothComparisonLifecycleInstrumentedTest
adb reverse --remove tcp:8765
```

The workflow supplies the complete reproducible AVD, service, minified-copy and cleanup procedure. Gradle writes the original device XML under `app/build/outputs/androidTest-results/connected/` and HTML under `app/build/reports/androidTests/connected/`. CI copies each suite before the next run, producing `artifacts/device/local/xml/`, `artifacts/device/lab/xml/` and matching `reports/` directories. The `moth-device-<case>-<commit>` artifact also contains `test-summary.json`, `environment.txt`, `tested-apks.sha256`, launch evidence and `minified-smoke/` evidence; it is retained for seven days.

Accept a matrix case only when its source SHA matches the intended revision, the runtime API/page size matches the case, its XML contains the revision's exact selected count with zero failures/errors/skips, and both real-Activity launch checks completed. MTH-012 expects 15 local/3 lab. MTH-013 expects 20 local/6 lab and three successful separate phase invocations. The `1f158124` baseline has 22 regular local and six lab methods, three process-recovery, one natural-expiry and 15 settings-phase invocations on each image, and a separate API 36 appearance case. MTH-018 adds one regular local Compose method for month selection and recap navigation. The resulting matrix expectation is 48 invocations on each of API 30 and API 35/16 KiB, and 49 on API 36, for 145 invocations of 37 unique methods. Preserve reports and hashes before CI expiration and review visual evidence separately.

### Separate process-recovery protocol

Install the local app and local test APK once in a fresh disposable AVD. Do not reinstall, clear app data, or use a Gradle test task between phases, because that could reset the state whose recovery is being checked. Select exactly one method per direct `am instrument` invocation:

| Phase argument | Method on `com.moth.app.MothProcessRecoveryInstrumentedTest` | Expected owned state |
|---|---|---|
| `prepare` | `prepareDurableManualCheckpoint` | Default installation accepted; generated manual timer paused and durably checkpointed; `PREPARED` marker written |
| `recover` | `recoverCheckpointInNewProcess` | Changed process identity (PID/start pair); one interrupted record with exactly the same durable start/end/duration, no gap added and no active checkpoint; `RECOVERED` marker written |
| `verify` | `verifyIdempotenceAndCleanOwnedFixture` | Another process; exactly one unchanged recovered record; actual DeleteAll resets owned data and the matched marker is removed |

Every invocation requires `mothRecoveryNonce` (one fresh lowercase hexadecimal value of 32–64 characters for this three-phase sequence), `mothSourceSha` (the full 40-character source SHA matching the tested APK record), and the matching `mothRecoveryPhase`. The source argument is not artifact attestation; retain the tested APK hashes and build revision separately. For example, after setting `moth_recovery_nonce` and `moth_source_sha` from the owned run:

```sh
adb shell am instrument -w -r \
  -e class 'com.moth.app.MothProcessRecoveryInstrumentedTest#prepareDurableManualCheckpoint' \
  -e mothRecoveryPhase prepare \
  -e mothRecoveryNonce "$moth_recovery_nonce" \
  -e mothSourceSha "$moth_source_sha" \
  com.moth.app.debug.test/androidx.test.runner.AndroidJUnitRunner
```

Before the next invocation, record whether the prior target process already exited when instrumentation finished, force-stop it if necessary, and require no target PID to remain. Allow at least one second from the completed marker before the next phase; a bounded two-second host delay supplies an explicit unobserved interval. Repeat the command with the next method and phase while retaining the same nonce, source SHA, installed APKs and AVD.

The private marker is `noBackupFilesDir/moth-test-process-recovery.json` (`no_backup/moth-test-process-recovery.json` under `run-as`). It contains only generated aggregate checkpoint metadata, phase identity and test ownership fields. The tests refuse mismatched records, preferences, nonce or source revision before accessing the lazy application controller. A failure leaves its fixture in the disposable AVD for diagnosis; never force cleanup of an installation that failed the ownership guard.

Preserve each actual runner transcript and emitted `moth_recovery_stage`/process fields. Each selected method must report one passing JUnit test with no failures, crashes or skipped execution; verify host process-absence evidence and the expected `PREPARED`, `RECOVERED`, `CLEANED` sequence. Report these three invocations separately from Gradle's XML; do not synthesize a JUnit report for commands that did not execute. These checks target recovery across real process replacement at a durable paused checkpoint. They do not cover an interrupted write, an uncheckpointed running tail, device reboot, OEM process termination or cold-launch Snackbar timing.

### Dedicated settings, retention and appearance protocols

Use the device-verification workflow and its reviewed `scripts/run_device_checks.sh` orchestration for these opt-in cases. They are excluded from ordinary Gradle suite selection. The host starts each owned sequence cold, records the tested source/APK hashes, supplies a fresh nonce, preserves genuine `am instrument` transcripts, and checks one passing JUnit method and the exact reported identity/result for each invocation. A source argument alone does not attest APK bytes. Do not uninstall, clear data or reinstall between phases of the same recovery sequence.

| Protocol | Explicit selection and arguments | Required evidence |
|---|---|---|
| Settings recovery | `MothSettingsRecoveryInstrumentedTest`: `preparePolicyAndEncryptedHistory`, `verifyUnreadableSettingsKeepHistoryClosed`, `verifyColdLockAndExplicitReset`. `mothSettingsPhase=prepare\|lock\|reset`, `mothSettingsFault=corrupt\|missing\|empty\|io_directory\|history_parent_denied`, `mothSettingsNonce`, `mothSourceSha` | Three real processes per fault with unchanged owned fixture/hash/nonce, increasing process-start identities, closed history/actions/export, explicit reset and a new manual timer without the old prefix. All five sequences/15 invocations passed on every current `1f158124` image |
| Natural expiry | `MothRetentionExpiryInstrumentedTest#failedNaturalPruneHidesOnlyExpiredHistoryAndLocksUntilExplicitCleanup`. `mothRetentionExpiryRun=natural-prune-failure`, `mothRetentionExpiryNonce`, `mothSourceSha` | Actual expiry across a foreground return in the same surviving process; prior authenticated ciphertext survives the owned prune obstruction; only the expired item disappears; cleanup is explicit |
| Native appearance | `MothAppearanceInstrumentedTest#narrowLargeTextNavigationAndNativeAppearanceRemainUsable`. `mothAppearanceFixture=owned-cold-avd`, `mothAppearanceNonce`, `mothSourceSha` | API 36 disposable GitHub AVD identity, actual 320dp/font-scale-2 configuration, real navigation/theme actions, full labels and target bounds, matching native bar flags, two focused own-window PNGs, and exact restoration of prior size/density/font settings |

Nonces are fresh lowercase hexadecimal strings of 32–64 characters; source values are the full lowercase 40-character revision. Keep one nonce per three-phase settings sequence, and use a new nonce for each fault or single-invocation fixture. The settings markers contain only generated aggregate metadata and ownership evidence. Unexpected existing data is refused; fixture cleanup must not erase an unowned installation.

The appearance host records the original AVD configuration before setting 960×1920 pixels, density 480 and font scale 2.0, then stops the target process before launch. It restores the original settings immediately afterward and through its failure cleanup path. Collect only the explicitly named own-cache files after genuine test success: `moth-appearance-dark.png`, `moth-appearance-light.png` and `appearance-metadata.json`. A native flag assertion or image file alone is not visual approval. Other API cases mark this one check inapplicable rather than claiming appearance coverage.

### Remaining Android interaction and failure scenarios

The MTH-013 cases exercised normal lifecycle/recreation, durable-prefix process replacement, file-output export/retry and four owned write/erase failures. They did not exercise deliberately blocked I/O queues or external document providers. Remaining cases include pause/background timestamps captured before a blocked actor resumes; immediate lab disconnect while storage/export is pending; a queued Run invalidated by Stop/background; slow restrictive preference writes; interrupted writes or uncheckpointed tails; device reboot; key loss; and provider grants/stalls. The same-turn Run/Stop test does not establish the queued slow-I/O case.

The natural-expiry, compound-failure and all five cold-settings modes passed at current `1f158124` on API 30/35/36. The `history_parent_denied` mode verifies actual EACCES and strict error propagation before proving no default-policy write, exact permission restoration and a cold lock with restored metadata access. These cases do not cover every retained-checkpoint expiry, abrupt failure or OEM recovery path. If storage rejects both persistence of a new restriction and erasure of old ciphertext/key, process-local pending intent cannot supply a cross-process durability guarantee. The surviving process stays locked and reports failure; no successful deletion or durable restriction is claimed.

### Bounded emulator startup/PSS observations

After successful disposable TEST-signed minified startup, the workflow requests 30 returning process-cold launches per image while preserving owned app data. Each sample proves process absence after force-stop, successful `am start -W`, the expected resumed Activity and stable process identity, then records total PSS after a fixed two-second idle interval. Raw commands, APK/source identity, image/page/display/font configuration and all failures are retained. A page-cache flush, first-install reset or production signature is not part of this procedure.

At current `1f158124`, all three images completed 30 valid samples each: **90 observations**, separate from instrumentation totals. The preceding `306fe908` run's 60 observations remain historical and are not pooled into the current sample. `TotalTime` is not the Macrobenchmark first-useful-frame metric, a two-second idle interval does not prove steady-state memory, and nearest-rank sample p95 is not a population tail estimate. No physical-device latency or memory budget is assessed. [PERFORMANCE.md](PERFORMANCE.md) records the current descriptive results and procedure limits.

## Local tester build (Moth Tester)

`./gradlew :app:assembleLocalCapture` builds `app/build/outputs/apk/local/capture/app-local-capture.apk` (package `com.moth.app.capture`, label "Moth Tester"). It is the full Moth app plus an observation service that is enabled only in this variant. Debug, lab and release stay disabled, `BundledObservationProfiles` stays empty, and `scripts/check_repository.py` allows the enabling resource only under `app/src/capture`.

What the tester service does: for `com.instagram.android` and `com.google.android.youtube` it reads Android structure only (event kind, window class name, list indexes, scroll distance and event time) and keeps an unverified tally per app (`AppTallies` over `PagedReelTally`). The floating pill (Moth mark and number) appears as soon as one of those apps is open and shows the **total across the watched apps**; tap it to see the per-app numbers (for example "Instagram: 12 / YouTube: 5") plus Reset and Hide. Counts are kept when you leave an app, switch between watched apps, or turn the screen off, and each app resumes from its own baseline; only Reset clears them. They live in memory only, so they are lost if Android stops the service or the app process, and nothing is written to storage. Moth's own window counts as leaving a watched app, so the pill is hidden there. The pill is drawn by the accessibility service (no overlay permission), keeps the position you drag it to, and can be dragged up to just below the camera cutout. Each scroll event is read with the best signal it carries: a single-page index names the visible page; otherwise a reported scroll distance counts each further screen height; otherwise (YouTube's Shorts pager reports neither) a burst of vertical scroll events separated by at least 600 ms counts as one swipe. Sideways scrolling never counts. The timing fallback applies to any index-less view in a watched app, not only the Shorts pager, so scrolling YouTube's home feed can add to the tally. The item on screen when a pager first appears counts once. With an index or a distance, swiping back and forward again adds nothing; in the timing fallback the direction is unknown, so swiping back also counts. Other apps (including X) are not counted. For other apps it looks only at the package name of a window change to know the watched app was left (system UI, Android system dialogs and the keyboard are ignored). It never reads text, descriptions or nodes, has no content, gesture or screenshot capability, stores nothing and sends nothing. The tally feeds no history, recap or comparison, and is not verified measurement. Every structural event it sees and every counted step is written to the on-device log under `MothCalibration`.

In the tester build the Today screen shows a "Turn on the reel counter" card with an **Open accessibility settings** button (the onboarding "Accessibility service" row reaches the same screen after its usual disclosure), which opens Android's accessibility settings directly; Android still requires you to choose Moth Tester in the list and switch it on yourself. The card reports whether the service is on by reading the enabled-services list, which exposes no content; it cannot tell a crashed service from a running one, so turn the service off and on after installing an update. Evidence: the button opening Android's accessibility settings was checked on the API 36 emulator. Per-app counting was checked by unit tests of the tally classes only (the service glue has no tests); live Instagram and Shorts swipe counts, the drag limit on a real camera cutout (the emulator cutout equals the status-bar height) and a real phone remain unverified.

Setup on a phone: install the APK (the latest local debug-signed build is committed at `dist/Moth-Tester.apk`; the commit that last updated that file is the build source and it is a tester build, not a release); turn on Moth Tester under Settings > Accessibility (if Android blocks it as a restricted setting, open the app info page, choose the three-dot menu and allow restricted settings); open Instagram Reels or YouTube Shorts and swipe. **After installing an update, turn the service off and on again.** Replacing the APK while the service is on leaves Android listing it under "Crashed services": it stays shown as on, but no events arrive, so no pill appears and nothing counts (reproduced on the API 36 emulator; `adb shell dumpsys accessibility | grep Crashed` shows it). Android may also add its own floating accessibility shortcut button when the service is turned on; that button only switches the service on or off and is not Moth's counter. `adb logcat -d -s MothCalibration` shows the evidence used to tighten the rule or build a reviewed profile.

Evidence so far (API 36 emulator, YouTube 20.10.41, no Instagram installed): the service binds with `capabilities=0`; every event arrives with window id -1, because window ids are withheld without window-content access, so the tally no longer uses them. With an intermediate build that had the index and distance rules but no timing fallback, the pill appeared at 0 over YouTube's home screen and over a playing Short; on opening Shorts, YouTube's pager (`android.support.v7.widget.RecyclerView`) sent one scroll event with no index and zero distance, which is what motivated the timing fallback (under the final rule that event would show 1). With the final build, the pill appeared at 0 over YouTube's home screen and stayed visible under an Android "isn't responding" dialog. Swipe events could not be captured: the emulator was saturated (load average about 20) and YouTube stopped responding, so the Shorts and Instagram counting rules remain unverified. Eleven JVM tests cover the counting rules.

Screen lock: `MothControllerInstrumentedTest.screenLockKeepsManualTimerRunningWhileAppSwitchPauses` passed on the API 36 emulator, together with the unchanged background-pause test.

## Synthetic transport exercise

The optional service binds loopback. Install only the lab test build and forward its loopback port with `adb reverse tcp:8765 tcp:8765` on the authorized test device. Run the service as documented in `docs/COMPARISON.md`. Open City comparison, explicitly run the synthetic scenario, change the fixture minutes, and verify matching cutoff amounts, live updates, Stop, leaving the screen, backgrounding, sparse, stale and offline behavior. No personal session history is submitted. No real comparison endpoint exists.

The backend received a real loopback HTTP/schema smoke on the host. All six selected Android lab cases passed on API 30, actual 16 KiB API 35 and API 36 at current `1f158124`, including live cutoff/UI updates, Stop/leaving, background/age restriction and same-turn Run/Stop. The five-second lab update is a fixture value, not a production cadence. These cases do not establish a queued slow-I/O race or every cancellation path.

## Visual/accessibility verification

All 32 current debug fixtures were regenerated through Android’s actual Compose preview renderer and bound to 18 UI/resource inputs. Independent review verified every PNG/tree hash and dimension against the 85-input `1731ce5a…` build. Thirty PNGs are byte-identical to the preserved `pre-mth015-width` set; the implementer and auditor each opened the changed `PreviewTodayLargeText` and `PreviewRtlLargeText` frames. Both show complete, centered labels and aligned glyphs without visible horizontal clipping or new RTL issues. The independent verdict is **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS**, recorded in `artifacts/previews/independent-review-mth015-width.json`. Prior reviews and images remain preserved under the corresponding historical evidence directories.

The unchanged large-text recovery PNG shows its lower scroll region. Its initial heading, scrolling and retry/reset callbacks passed the separate fixture on all three current images, as well as the recorded preceding revisions. Static images do not establish those interactions themselves, and the host navigation frames do not execute the native width/inset assertions.

The earlier four API 30/36 onboarding captures remain historical evidence. At `306fe908`, the independent auditor opened eight actual API 30/35 captures: debug and disposable TEST-signed minified onboarding plus live/stopped lab views on each image. The implementer separately self-reviewed the four API 30 frames. Visible layout and provenance passed with viewport limitations. Onboarding images are native startup captures; lab images are scrolled Compose-root captures and do not establish native-bar appearance. Lower disclosures/controls extend beyond their viewports. The records are `artifacts/device-runs/46723321337/independent-native-visual-review.json` and `artifacts/previews/device-306fe908-design-review.json`. That historical API 36 failure produced no appearance image. It is separate from the successful current run.

At current `1f158124`, the independent auditor opened all 14 actual frames: debug/minified onboarding and live/stopped lab views on each image, plus API 36 dark/light native appearance. The UI implementer separately self-reviewed four API 35 frames and both API 36 theme frames. The current independent verdict is **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS**, recorded in `artifacts/device-runs/46728111353/independent-native-visual-review.json`. The native appearance case verifies actual 320dp width/font scale 2.0, four real tab destinations, minimum targets, complete single-line labels without visual overflow/ellipsis, native theme flags and exact restoration. Both 960×1920 native frames show intact centered labels and visible theme-matched status/gesture icons; the timer is intentionally scrolled into view, with its upper heading cropped. The images are not initial-viewport or full-accessibility approval. Lab captures remain Compose-root images and do not certify native bars.

Run TalkBack, Switch Access and keyboard/switch navigation; verify focus order, all labels, 48dp targets, large text, contrast and reduced motion on device. Validate keyboard/system/secure-window overlay suppression and touch pass-through. Test real translations only after native review; six draft voice packs are not six complete interface translations.

## Dependency and repository checks

`scripts/dependency-inventory.gradle` resolves runtime coordinates, artifact SHA-256 values and declared POM licenses. `scripts/generate_notices.py` inspects matching archives and creates the bundled offline notices. `scripts/audit_dependencies.py` queries public package coordinates against OSV; the stored report states scope and query time. Test/build tooling and OS components are not covered by that runtime advisory query.

The repository guard checks offline local manifests, backups, cleartext policy, forbidden content/action APIs, credential patterns and disabled observer resources. Independent negative fixtures verified that capabilities, metadata redirection, bool/item overrides, nonempty profiles and merged service enablement are rejected. It is a narrow regression guard, not full taint analysis or a security certification.

The native appearance test has one exact instrumentation-only exception for capturing its focused own window. Production captures, other test paths, duplicate/different calls, content reads, accessibility actions and credential patterns remain rejected. Nine source-guard cases independently passed, including the permitted-call control and eight rejection cases. That source scan does not itself prove window ownership or runtime behavior; the reviewed test and its Android execution carry those separate requirements.
