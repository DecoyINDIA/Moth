# Independent review of fix-brief work packages WP-01, WP-02, WP-06, WP-13, WP-14, WP-16

Reviewer: Claude Code review session, 2026-12-03. The reviewer authored none of the six implementation commits; they were implemented by the Antigravity agent. **Disclosure:** the same reviewer wrote the work brief ([FIX-BRIEF-2026-12-02.md](FIX-BRIEF-2026-12-02.md)) the implementer followed, so this review checks conformance to the brief *and* correctness against the code and CI evidence.

**Verdict: all six packages are correctly implemented (PASS, three with non-blocking findings). They may be recorded as "independently reviewed". This is not a release approval and does not clear the emulator gate, which is currently failing on `main` for reasons outside these six commits (see §3).** No file in the repository other than this note was changed by the reviewer.

## 1. Scope and method

Commits reviewed (all authored and committed as `DecoyINDIA`; all carry a `Co-Authored-By: Claude Sonnet 5.5` trailer that the project owner has decided to leave in pushed history):

| WP | Commit | Subject |
|---|---|---|
| WP-01 | `db5e4bb` | docs: record failed emulator matrix 46807182605 for MTH-020 |
| WP-02 | `303d177` | ci(device): keep full crash buffer and DropBox tombstones on emulator failures |
| WP-06 | `b21676d` | scripts: make repository, copy and server checks portable to Windows |
| WP-13 | `7bbb324` | chore(lint): remove unused strings and document intentional suppressions |
| WP-14 | `b4e2b27` | refactor(app,core): share recap equivalents math, map AgeBand, memoize history, narrow lab cleartext |
| WP-16 | `6e6d5b4` | ci: drop persisted checkout credentials in verify workflow |

Method: read every diff; compared each with the brief; re-ran checks myself on the Windows host at `main` = `e2c5408` (which includes other contributors' later logo/typography commits); inspected GitHub Actions results and downloaded artifacts for the matrix runs that followed.

Independent results at `e2c5408` (JDK 17, `--rerun-tasks` for tests):

| Check | Result |
|---|---|
| `./gradlew :core:test :app:testLocalDebugUnitTest --rerun-tasks :app:lintLocalDebug :app:processLocalReleaseManifest :app:assembleLocalDebug :app:assembleLabDebug :app:assembleLocalDebugAndroidTest :app:compileLabDebugAndroidTestKotlin` | BUILD SUCCESSFUL in 3m 25s |
| JVM tests | core **37/37**, app **46/46**, 0 failures/errors/skips |
| Lint `localDebug` | **0 errors, 6 warnings**: 5 version advisories (WP-12) + `R.color.lilac_mist_pressed` unused (another contributor's change, not these packages) |
| `python scripts/check_repository.py` and `--merged` | PASS |
| `test_copy_catalog.py`, `test_repository_guard.py` (Windows, no `PYTHONUTF8`) | 6/6 OK, 9/9 OK (before: 1 failure, 8 failures) |
| `server/tests` on Windows | **Not re-run by the reviewer** (needs `tzdata`). The Windows CI job `windows-python` passed on run 46920519865 (`e2c5408b`), which runs it |
| Instrumented tests on a local emulator | **Not run** (no fresh disposable emulator was available; see brief §0.2). CI evidence used instead |

## 2. Per-package findings

### WP-01 — PASS WITH FINDING (documentation now partly stale)
Content matches the run's facts (API 36 passed; API 35 16 KiB crashed after 3 of 23 cases; API 30 failed on a Maven Central HTTP 429 before any test) and nothing historical was deleted.

**Finding R1 (medium, documentation accuracy).** The README, ledger *Resume instructions* and KNOWN_LIMITATIONS now say "current app source (`fdf1671` and later) has no passing emulator matrix" and name run 46801922418 (`e0d321e`) as the last fully passing one. GitHub shows later fully passing matrices: **46814056896 at `256dc177`** and **46818744281 at `11488ee0`** (both `success`). The sentence was probably true when written (256dc17's matrix was still running) but is **wrong now**. Fix: record those two passes with their run links, keep the `fdf1671` failure, and add the three later failures in §3. Do not state a "last passing" revision without re-checking `gh run list`.

### WP-02 — PASS
Diff matches the brief: `-t 400` removed from both crash-buffer dumps, DropBox `SYSTEM_TOMBSTONE` and `data_app_native_crash` captured in `cleanup()` and `run_suite()`, a `bound_diagnostic_file` helper keeps the first and last 2 MiB of files over 5 MiB, every new command ends in `|| true`.

**It works in CI.** In run 46824994638 (`c24c7ba2`, API 35 16 KiB) the artifact contains a complete crash buffer (10,433 bytes) and `dropbox-tombstones.txt` (99,252 bytes) including signal, fault address and frames #00–#04. The size-bounding branch was not exercised (all files were far below 5 MiB), so it is untested in practice; it is simple but note that.

Non-blocking observations: (a) `fatal-diagnostics.txt` is still 0 bytes in the failing runs because its logcat filter reads the default buffers, not the crash buffer; it is now redundant and could be removed or switched to `-b crash`. (b) Record the guest clock (`adb shell date`) next to the runner clock at the start of each run; in run 46824994638 the guest timestamps are ~20 minutes earlier than the runner log (inferred from `system_server` booting 81 s before the crash), which makes correlation with the job log error-prone.

### WP-06 — PASS
All encoding-less reads/writes listed in the brief now use `encoding='utf-8'` (`generate_notices.py` also writes `newline='\n'`); every guard message uses `.as_posix()`; `server/requirements-test.txt` adds `tzdata==2026.6; sys_platform == "win32"` with a dated verification comment; `requirements-run.txt` comment corrected; a `windows-python` job (with `persist-credentials: false`) runs the guard, copy and server suites. Confirmed green on CI and, for the two script suites, on the reviewer's Windows host. No guard rule or assertion was weakened (the diff changes only path formatting and encodings). Deviation acknowledged and acceptable: host Python is `uv`-managed (PEP 668), so the implementer used `uv run --with-requirements`; CI uses plain `pip install`.

### WP-13 — PASS WITH FINDINGS
Checked line by line:
- Unused strings removed; `notice_storage_full` is now **used** (truncation to `HistoryCodec.MAX_ENTRIES` in `finishTimer` and `persistObservation`), as the brief required instead of deleting it.
- `Gravity.LEFT` correctly **suppressed with an RTL explanation** rather than switched to `START` (which would mirror the absolute window position). `ClickableViewAccessibility` suppressed with a reason (the handler calls `performClick()` on `ACTION_UP`). `View.isVisible` KTX used. `tools:targetApi="31"` added with the `tools` namespace declared.
- Plurals: every new `<plurals>` has identical `one` and `other` text, so rendered strings are unchanged and the edited test assertions (`MothSafetyUiTest`, `MothComparisonLifecycleInstrumentedTest`) remain valid. Evidence: the matrix at `c24c7ba2` passed API 30 (23 local + 6 lab) and API 36 fully with these commits included; later API 36 runs report 25/25 local and 6/6 lab tests with 0 failures.

**Finding R2 (low).** The storage-trimmed notice is raised before the write it describes (`MothViewModel.kt` ~226 and ~485). If the write then fails the user first sees "Oldest history was removed…" and the save-failure notice replaces it; no data is misreported but ordering is imprecise. Move the call after a successful write.
**Finding R3 (low, test gap).** No test pins the new notice (a history already at `MAX_ENTRIES`). Add a JVM test once the controller is extractable (WP-15) or an instrumented case with a pre-filled history.
**Finding R4 (low).** Compiling the lab instrumentation tests surfaces a pre-existing Kotlin deprecation: `createAndroidComposeRule` is deprecated in favour of `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` (`MothComparisonLifecycleInstrumentedTest.kt:50`, Compose BOM 2026.11.01). Not caused by WP-13; switching changes the test dispatcher, so do it in a separate commit with a matrix run.
Reported file path for `MothSafetyUiTest.kt` in the implementer's summary was wrong (it lives under `ui/`); the commit itself is correct.

### WP-14 — PASS WITH FINDING
- F17: `RecapEquivalents.units(durationMs, estimatedSeconds)` added with `require`s and used by both `forDuration` and the UI (`ui/MothSessionScreens.kt`). Behaviour unchanged (integer division in seconds).
- F18: exhaustive `AgeBand.toCore()` mapping with a six-value unit test; persisted enum names untouched.
- F20: History grouping wrapped in `remember(state.sessions)`. Correct: the list reference is unchanged across timer ticks, so `equals` short-circuits on identity.
- F21: the lab cleartext allow-list now contains only `127.0.0.1`; `docs/SECURITY.md` updated in the same commit; the lab client and `adb reverse` use `127.0.0.1` only. Lab suites passed on API 30 and 36 at `c24c7ba2`.
- `SyntheticComparison` KDoc points at `server/moth_compare.py:112` (the line number will drift; acceptable).

**Finding R5 (low).** `AgeBand.toCore()` is not called by production code; it exists only for a future policy/permit path. That is what the brief asked for, but it is dead code until used. Keep, and reference it in the ledger so it is not deleted as unused.

### WP-16 — PASS
All three `actions/checkout` steps in `verify.yml` (`android`, `comparison`, `windows-python`) now set `persist-credentials: false`. The Dependabot suggestion was correctly **not** implemented pending owner approval.

## 3. CI state that the packages did not cause (important)

Emulator matrix results on `main` since `fdf1671`, verified from `gh run view` and downloaded artifacts:

| Source | Run | Result | Cause |
|---|---|---|---|
| `fdf16716` | 46807182605 | FAIL | API 35: native crash after 3/23; API 30: Maven Central 429 |
| `256dc177` | 46814056896 | **pass** | |
| `11488ee0` | 46818744281 | **pass** | |
| `c24c7ba2` | 46824994638 | FAIL | API 35 only: `INSTRUMENTATION_ABORTED: System has crashed` after 15 of 23. The captured tombstone is a **`system_server` SIGSEGV, null pointer in `com.android.server.wm.ActivityRecord.getActivity` ← `Task.fillTaskInfo`** (Android 15 `sdk_gphone16k_x86_64` userdebug image `AE3A.240806.043`). API 30 and API 36 passed fully |
| `a579fbc4` | 46849540907 | FAIL | API 35: Maven download failure (0 tests ran). API 36 and API 30: **all tests passed but the count gate failed, 25 executed vs 23 expected** |
| `e2c5408b` | 46920519828 | FAIL | API 30: Maven download failure. API 35 and API 36: all tests passed, **count gate failed (25 vs 23)** |

1. **Stale expected-count gate (confirmed, trivial fix).** Commit `a579fbc4` ("Use Audiowide for prominent typography", another contributor) added two instrumented tests to `MothSafetyUiTest` (`audiowideClockFitsNarrowLargeTextForRepresentativeDurations`, `captureSyntheticTypographyForReview`) but `.github/workflows/device-verification.yml:117` still says `('local', 23)`. Every emulator leg that completes now fails the totals check. Fix: set 25, and update docs that state 23. Also decide deliberately whether a test named `capture…ForReview` belongs in the counted suite.
2. **Maven Central download failures hit three runs in a row (WP-03 not yet done).** `46807182605` (API 30), `46849540907` (API 35) and `46920519828` (API 30) each failed resolving `:app:unified-test-platform-*` (protobuf-java 4.28.3 and, once, `org.jetbrains.kotlin.jvm.gradle.plugin-2.4.21.jar`). Different legs each time, so it is network/rate-limit flakiness, not an image problem. WP-03 is now the highest-value CI fix.
3. **API 35 16 KiB instability is real but not (only) an app bug.** Evidence now includes a `system_server` crash inside the platform window manager. The first crash (`46807182605`) had DataStore frames in the app process but its header was cut off, so the two failures may have different causes. Both reproduced intermittently: the same image passed on `256dc177`, `11488ee0` and `e2c5408b`. WP-05 should classify the cause per occurrence, and the harness should keep recording the guest clock.
4. None of the six commits changed instrumented-test counts or anything the failures touch; the passing API 30/API 36 legs at `c24c7ba2` (which already includes all six) are direct evidence they did not break the suites.

## 4. Process findings

- **P1 (high, process).** All six commits are on `origin/main` (`main` and `origin/main` are identical). AGENTS.md requires an independent review *before* integration; they were pushed before this review existed. The implementer's report said "not pushed", so the push came from elsewhere. Record the order of events honestly in the ledger.
- **P2 (info).** The implementer was told in the hand-off prompt to add a co-author trailer; the owner has chosen to leave existing history untouched and to omit trailers going forward.
- **P3.** Dependabot (`.github/dependabot.yml`) remains unapproved and unimplemented.

## 5. Recommended next steps (in order)

1. Update `device-verification.yml:117` to 25 (and the 23 mentions in docs); this alone turns the API 36 and API 35 legs green when their tests pass.
2. Do WP-03 (prefetch/cache the test-platform dependencies) so the API 30/35 download flake stops masking results.
3. Correct the WP-01 text per R1 (list the two later passes and the three later failures with their causes).
4. Then WP-04 (do not cancel `main` runs) and WP-05 (classify the 16 KiB crashes using the new tombstones); add the guest-clock line to the diagnostics.
5. Apply R2/R3 when WP-07/WP-15 touch `MothViewModel`.

## 6. Limits of this review

Not run by the reviewer: any emulator or instrumented test locally; `server/tests` on Windows; a clean-room re-run of the CI Python jobs on Linux. The bounding branch of `bound_diagnostic_file` was not exercised. Lint 0 errors and JVM counts are from the reviewer's own run at `e2c5408`, not at each individual commit. Evidence is bound to the runs listed; it says nothing about physical devices, real feeds or any release gate.
