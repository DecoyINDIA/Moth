# Moth independent integrated audit

Reviewer: `integrated_audit`, a fresh agent that implemented none of the product, tests, build configuration, or earlier task reviews. Date: 2026-12-01.

**Final verdict: PASS WITH NON-BLOCKING FINDINGS for the reviewed development integration at `420ded5f49f6acba2d84136645a9c461614517a8`.** The scope is the offline manual-history application, its isolated synthetic lab, the disabled observation boundaries, and host/CI verification. All blocking source findings raised here were corrected and independently re-reviewed, the corrected source passed a fresh clean build, and the repaired workflow completed successfully. The remaining device and expert gates below continue to block the corresponding real-feed, real-comparison and public-release claims. This record is not a release approval.

## Scope and method

Read `AGENTS.md`, the implementation ledger, product/research/architecture/privacy/compliance/security/measurement/comparison/design/limitations documents, the inactive observation appendix, and the relevant task reviews. Inspected the integrated Android controller, application/activity lifecycle, storage, network client, observation bridge, both floating-window implementations, Compose routes/controls, daily recaps, copy resolver, manifests/resources, Gradle/CI configuration, dependency scripts, pure Kotlin domain, synthetic ASGI service, API contract, and test sources.

This audit distinguishes the reviewer's own executions from build-owner evidence, authored tests from executed tests, and source/render evidence from real-device behavior. It does not independently renew legal-source verification, supply a formal privacy proof, approve copy for an age/locale, or validate an actual feed detector.

Also independently reviewed the coordinator-authored architecture, performance, testing and dependency documentation, plus the dependency inventory, notices, advisory and repository-check scripts. Their claims match the inspected scope. The measurement document explicitly records zero real-device/feed configurations or scenarios executed, no measured agreement/error results, and the initial-index limitation that prevents complete whole-session counts in the current inactive bridge. Performance budgets remain proposals; no device measurements were substituted with host timings.

## Findings and correction review

| ID | Finding | Required disposition / evidence |
|---|---|---|
| INT-01 | Turning history off cleared the saved model but could leave old sessions visible and history writes enabled if ciphertext/key deletion failed. Startup also tried to decrypt history before honoring an already saved off/under-13 setting. | Resolved in source. The new path publishes empty history, locks writes before erase, and honors off/under-13 before decryption. Failure notices distinguish an unconfirmed erase from a settings write failure. |
| INT-02 | An in-memory manual timer could cross the history-off boundary and later persist an erased or previously unsaved prefix when retention was enabled again. | Resolved in source. Both on-to-off and off-to-on reset the timer before persistence, including a timer newly started while saving was off. Picker disclosure and the enabled notice explain that earlier unsaved time stays unsaved. |
| INT-03 | Stop/background intent waited in the persistence actor, allowing synthetic polling to continue behind slow storage/export work. Merely cancelling immediately would still allow an older queued Run to restart it. | Resolved in source. Dispatch/lifecycle boundaries immediately clear the snapshot, cancel the job and disconnect the connection. Captured intent revisions and requested-foreground checks reject old starts, including after awaited cleanup. Cleanup remains serialized. |
| INT-04 | A delayed under-13 state update could leave onboarding on a later voice/activity page after a rapid Continue; the controller rejected mutations, but the visible route was inconsistent. | Corrected in source: content, progress, and Back use a synchronously clamped visible step. State persistence is secondary. Actual interaction execution remains open. |
| INT-05 | The earlier in-app overlay review described a return-to-Moth control absent from the current two-control preview. | Resolved in the task review. The actual Pause/Resume and Hide controls have handlers. The separate external controller has Open Moth. |
| INT-06 | The visual reviewer identified that native system-bar icon appearance did not follow Moth's explicit light/dark preference. | Independently re-reviewed the correction: a Compose SideEffect applies the same resolved theme to the WindowInsetsController. Actual system-bar rendering remains a device gate; headless previews exclude it. |
| INT-07 | Natural expiry in `pruneHistory()` still wrote the pruned model before publishing it and did not lock history on failure. A surviving process resuming after the retention boundary could therefore keep expired records visible after a failed disk write. A successful retained checkpoint also replaced `saved` without refreshing the displayed session list. | Corrected in source and included in the refreshed clean build. Pruning publishes the retained model before persistence and locks/rethrows failure; checkpoint, finalization and future observed writes prune separately before adding new records. Checkpoint presentation refreshes after success. Unsaved new records do not become completed history on failure. Device failure injection remains open. |
| INT-08 | While history was locked after a failed erase/prune, a positive/longer retention setting could still be persisted before the write guard rejected it. Changing away from an under-13 setting likewise removed its startup erase-first rule. On restart, intact old ciphertext could then be read under the newly loosened restriction. | Corrected in source and included in the refreshed clean build. Positive retention changes return before timer or preference mutation while locked. Moving away from the current under-13 setting likewise preserves its durable restriction until cleanup succeeds. Off, under-13 and Delete All remain available as cleanup retries. Device failure injection remains open. |
| INT-09 | Remote workflow run 46689956395 failed the Android job at Install Android platform, after checkout/JDK/Gradle setup. Independently retrieved job logs show Ubuntu 26.04.1 image 20261122.9.1 lacked `sdkmanager` on the path, causing exit 127 before any Android build step. | Resolved in source and execution. Independently verified community action `android-actions/setup-android` tag v4.0.4 resolves to pinned `be39fa834029ff78f1a44aa3bb0819b8fc2bd8fd`, and inspected its action metadata/source. Explicit tools version 15859902 supplies SDK roots/PATH before the existing platform install. Replacement run 46691529061 at the corrected commit completed both jobs successfully, including all Android setup/build/check/upload steps. All 75 Android build inputs remain unchanged. |

## Integrated boundaries inspected

- The local source manifest grants no Internet permission. The lab flavor has a distinct application ID and loopback transport configuration. Independently dumped the final local debug/release and lab debug APKs with AAPT2: local variants have no Internet permission; lab alone declares it; all three resolve the observation-service enable flag to false. Packaged manifests disable backup and default cleartext traffic.
- Real observation has three independent closed boundaries: a false service-enable resource, an empty bundled profile list, and no permit issuer. The disabled service also starts with no event subscription and no window-content, gesture, screenshot, or accessibility-tool capability.
- Allowed observation metadata is bounded and transient. No code path inspected reads feed text, content descriptions, source nodes, screenshots, media, handles, messages, or content fingerprints. The service never becomes a second persistence writer.
- The single Application controller serializes history operations. Observed/manual checkpoints are separate, v1/v2 migrations retain provenance, interrupted recovery preserves only durable prefixes, and synthetic records are rejected by the personal-history codec. Encryption uses Android Keystore AES-GCM with fresh IVs and app-private atomic ciphertext; Android execution is still required.
- Manual time is user-started and visibly distinct from feed time. Captured action/lifecycle timestamps prevent an actor's later processing time from becoming the measured boundary. Manual/app/synthetic measurements cannot become real comparison contributions.
- The synthetic client receives only selected fixture city/scenario/minutes and a fixed simulated adult cohort. Its constructor/transport are lab-gated; there is no reference to personal history, configured real age/residence, location, or feed content. Snapshot context, receipt, cutoff and freshness are checked; stale/suppressed results remove the band.
- The service admits bounded synthetic schemas only, stores hashes of scoped credentials, serializes updates/deletion, enforces monotonic sequences and fixed snapshot cutoffs, expires records, and rejects all real-intake routes unconditionally. Its cohort floor/band is explicitly not a privacy guarantee.
- Current UI actions have controller or navigation outcomes. Unverified feed controls do not offer a grant/enable path. Daily recaps separate incompatible metric/feed scopes and disclose the start-date grouping rule. Copy drafts require an explicit labeled preview; ordinary runtime does not approve them.
- No public deployment, production signing, store submission, real cohort, or human study was performed or authorized by this audit.

## Independent execution evidence

Executed by this reviewer on 2026-12-01:

| Check | Result |
|---|---|
| `python3 -m unittest discover -s server/tests -v` | 34 tests passed; no failures/errors |
| `python3 -m unittest discover -s scripts -p 'test_copy_catalog.py' -v` | 6 tests passed; no failures/errors |
| `python3 scripts/check_repository.py` | Passed source boundary checks at review time |
| `python3 scripts/check_repository.py --merged` | Passed again against final generated local manifests |
| `python3 scripts/import_research_copy.py --check` | 225 source rows and six draft locale packs matched |
| `python3 scripts/generate_notices.py --check` | Bundled 42,866-byte asset matched 128 resolved coordinates and three preserved license/notice texts from matching archives |

The independent UI review in `MTH-005.md` records 28 actual headless Compose previews, individually opened by `measurement_core`, with its original large-text navigation and RTL punctuation findings corrected. This integrated reviewer additionally opened 10 current frames: Today large text and dark, RTL large text, daily recap normal and large text, under-13 Today, stale comparison, privacy, and notices reader/error. No further blocking defect was observed in these viewports. Independently recomputed every PNG/component-tree hash in `artifacts/previews/render-manifest.json`, verified its 14 UI-source fingerprints, and matched the 75 source/configuration files in the final build's initial snapshot; all matched. Headless rendering does not execute callbacks, Android system bars, asset loading, scrolling, or assistive technology.

The build owner reran the clean build after INT-07/08 with the checked-in defaults. This reviewer inspected its reports, parsed all nine JUnit XML reports and the lint XML, matched its before/after/current source fingerprints, independently recomputed all four APK hashes and byte lengths, and directly inspected final packaged permissions and the disabled observation resource. The corrected final record is `artifacts/verification/final/summary.json`, with its underlying reports alongside it. The earlier build and APKs remain under `artifacts/verification/pre-int07/` as superseded evidence.

| Final Android evidence | Result and limit |
|---|---|
| Clean local debug, lab debug, Android test APK and local release assembly | Successful in 4 min 7 sec; 179 tasks, 177 executed and 2 up-to-date; no build cache |
| JVM tests | 81 passed: 37 core and 44 app; zero failures, errors or skips |
| Lint | Zero errors, 26 warnings; not a zero-warning result |
| Instrumentation | 12 authored tests compiled and packaged; zero executed because no supported Android device/emulator was available |
| Source binding | All 75 recorded runtime/test/configuration inputs identical before and after the final build and at independent inspection |
| Corrected remote CI | Run 46691529061 at `420ded5f49f6acba2d84136645a9c461614517a8`: Android and comparison jobs succeeded. Independently checked terminal job/step results and Android logs; SDK setup, platform install, source/copy checks, JVM/build/lint step, packaged-permission checks and artifact upload all completed |
| APK verification | All four actual byte lengths and SHA-256 digests matched the build record; local/lab debug and test artifacts have debug signatures; release artifact is unsigned |
| Native packaging | Inspected `native-alignment.json`: each of the three app APKs has eight native libraries with passing recorded ELF LOAD/RELRO alignment and stored-library ZIP offsets; `zipalign -c -P 16 4` exited zero for each. These are packaging checks, not 16 KiB device execution |
| Shrinker boundary | Inspected `r8-viewmodel-retention.json`: the resolved lifecycle consumer rule retains the AndroidViewModel Application constructor; Moth's constructor appears in seeds/mappings and is not removed. Reflective application startup still requires Android execution |
| Dependency report | Inspected the completed OSV report: 131 queried resolved runtime/runner packages, no known affected package returned at that query time; build/test tooling and the OS are outside that inventory, and absence of a reported vulnerability is not proof of security |

The 26 lint warnings concern target/API and dependency freshness, unused resources/attributes, plural candidates, KTX style, and explicit floating-view accessibility/absolute docking coordinates. Source handlers call `performClick`; their actual assistive-technology behavior remains a device gate. No warning was silently reclassified as a passing device check.

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| `app-local-debug.apk` | 37,018,188 | `3e18584e89ace9e1697ebb76eec3e3e587299b47fadf8b6de6902135a5682220` |
| `app-lab-debug.apk` | 37,018,790 | `5b527f20d5e07b6d954d9cd2548f8e1b8169a547eeca2fcaea11ce80f91d2ebe` |
| `app-local-debug-androidTest.apk` | 2,571,864 | `d8acb3cc307971db7fa72338cd038ff73daabb26f27485b1bda038efbf3e6af3` |
| `app-local-release-unsigned.apk` | 3,014,855 | `4bfff1d1349080bb749b3310b2694eddf1f4d6127812fc020548533491509009` |

This reviewer deliberately did not run a competing Gradle/render lane. The checked-in bounded build settings match the exercised serial configuration: one worker, parallel tasks disabled, and a 1,536 MiB Gradle heap. The earlier daemon disappearance has no established cause; this audit makes no OOM claim.

## Remaining product and release gates

These are not defects that can be closed by renaming synthetic evidence:

1. No actual Instagram Reels or X package/device profile is validated. The bridge has no initial verified item index; its conservative whole-session count remains unavailable after that unknown initial exposure. A real count contract requires justified device/version evidence. App-time collection is also not implemented merely because its type exists.
2. The external measured bar is inactive, and no real city-comparison injection or admission route is implemented. Live comparison during a session remains the product concept; one-tap placement and a 15-minute refresh remain hypotheses.
3. Android instrumentation execution, real-device lifecycle/Keystore/backup/export failure behavior, TalkBack/switch access, external overlay interaction, system bars, OEM restrictions, network cancellation, and process death are not established by static previews or JVM fixtures.
4. Battery, thermal behavior, frame time, memory, install/startup performance, and actual 16 KB device compatibility are unmeasured. Bounded storage, an inactive observer and an idle-free manual ticker are source properties, not measured budgets.
5. Formal comparison privacy accounting, age/consent assurance, youth-safety/behavioral evidence, regional legal/policy clearance, native-language review, Play review, production operations and explicit distribution authorization remain open.

## Final evidence binding

Independently read canonical `DecoyINDIA/Moth` remote `main`, the commit and its full recursive tree through the GitHub connection:

- Built Android input baseline: [`faff6b772d4fc3aa980df0470440fb7a3ae66320`](https://github.com/DecoyINDIA/Moth/commit/faff6b772d4fc3aa980df0470440fb7a3ae66320).
- Reviewed CI/configuration baseline on canonical main: [`420ded5f49f6acba2d84136645a9c461614517a8`](https://github.com/DecoyINDIA/Moth/commit/420ded5f49f6acba2d84136645a9c461614517a8), a direct child of the Android input baseline. It changes the workflow and ledger only; all 75 Android build inputs remain identical.
- Corrected tree: `c8c639e4101490cfd3e50118d89e36bc71b77744`; response was not truncated. The earlier runtime tree was `f1952ee8dfa59444380e797180a4f76a9c50baa8`.
- Independently matched **89 Git blob hashes** to the reviewed bytes: all 75 final Android source/test/configuration inputs, plus server/spec/scripts/workflow and line-ending configuration. No mismatch. The committed Gradle launcher retains executable mode `100755`.
- Final 75-input source aggregate: `2a68e163e6c82fbe805521d501f48fe283fd47b12623b19b8a18a736471f2510`; before/after/current file fingerprints matched. The corrected controller hash is `8b96018ea85dc93f97fd8e45139167ed2896e6044dab6635dc7cd9f024b20c91`.
- The observed remote history is a linear 13-commit task chain, including privacy correction `4a0fdb8ca721d70c0e61e45b2e4996cd7daea0bb` and the subsequent focused CI correction. All inspected commits' author/committer accounts resolve to DecoyINDIA; commits are unsigned and no cryptographic identity verification is claimed.

The build used the recorded working tree while integration advanced from `1b3457126b1a9abe13aee0c2e3db8e23133a8ee6` to `4a0fdb8ca721d70c0e61e45b2e4996cd7daea0bb`; neither base SHA alone represented every then-uncommitted input. The independent blob comparison establishes that the final runtime commit contains the tested input bytes. It does not claim byte-identical APK reproduction on another host or signing key.

The documentation evidence copies in `docs/evidence/verification.json`, `source-manifest.json`, `render-manifest.json`, the nine JUnit reports, and the native/R8 reports align with the inspected final artifacts. [GitHub Actions run 46689956395](https://github.com/DecoyINDIA/Moth/actions/runs/46689956395) failed its Android SDK installation step; its separate comparison job passed. The reviewed repair's [replacement run 46691529061](https://github.com/DecoyINDIA/Moth/actions/runs/46691529061) at `420ded5f49f6acba2d84136645a9c461614517a8` succeeded: Android job 142799959563 completed at 16:34:34 UTC and comparison job 142799960326 at 16:28:20 UTC on 2026-12-01. Both terminal job results and the Android log were independently inspected.

That remote Gradle phase reported success in 5 min 12 sec, with 131 tasks: 119 executed and 12 restored from cache. The earlier host clean build supplies the uncached full-build evidence, including unsigned release/R8 assembly. A post-job Gradle cache reservation warning did not fail either remote job; artifact upload completed. Remote CI compiled the instrumentation artifact but did not run a device test. Later workflow results must be reported with their own head SHA.

Documentation/evidence-only integration after the runtime baseline does not constitute a newly tested runtime revision. Any subsequent runtime/configuration change requires a proportionate new source review and verification before reusing this verdict.
