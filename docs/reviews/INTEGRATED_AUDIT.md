# Moth independent integrated audit

Reviewer: `integrated_audit`. Date: 2026-12-01. The reviewer implemented none of the production app, backend, tests, build configuration or verification harnesses. Findings were sent to their owners, and corrections were independently re-reviewed. This reviewer authored the audit reports and independent evidence records.

**Final verdict: PASS WITH NON-BLOCKING FINDINGS for the reviewed development integration and selected host/emulator verification scope.** The reviewed runtime/configuration is canonical [`1f15812491db78e38dd753a49d4a539167808bf9`](https://github.com/DecoyINDIA/Moth/commit/1f15812491db78e38dd753a49d4a539167808bf9). Its full selected matrix passed **142 actual instrumentation invocations**, with zero failures/errors/skips, plus **90 separately counted startup/PSS observations**. The corrected API36 appearance invocation, both actual theme images and exact configuration restoration passed independent review. All 14 current native/Compose-root captures were individually opened. Earlier failed runs remain preserved under their original source revisions. Remaining viewport, test-coverage and real-feature/release limitations below are not waived.

The scope is a development integration of the offline manual-awareness app, local encrypted aggregate history, isolated generated comparison lab and deliberately disabled observation boundary. No verdict in this report approves real-feed accuracy, real city comparisons, youth outcomes, production signing, store distribution or public release.

## Source and evidence binding

Independent GitHub ref, commit and complete recursive-tree reads, plus a separate `git ls-remote`, confirm canonical main at the reviewed commit and tree `a01ae6d3c11ee4a13eb6b4dd68e87ee6c4ab8273`. The 241-entry tree was not truncated. All **103 reviewed source/configuration Git blobs** match the inspected local bytes. All **85 Android build inputs** match the completed before/after/current fingerprint:

`1731ce5a22ca64414528658745fae7ec41ba7bc97bda6e8c06be0b33f40bd6a1`

Only `MothApp.kt` changed among these reviewed inputs since `306fe908`: the accepted bounded-label-width correction, SHA-256 `4e32473ab6e324b3f61ea79ec41f09e68cd26b741b1bf5ea34efcc918e72f015`. The test assertions, storage implementation, backend, collector and workflow are unchanged. The Gradle launcher retains executable mode `100755`; the helpers are explicitly invoked through Bash/Python. The binding is retained in `artifacts/verification/independent-mth015-width-remote-binding.json` and `docs/evidence/independent-remote-binding.json`.

Builds ran against recorded working-tree inputs before their focused integration commit. The blob comparison establishes that the canonical commit contains those exact tested bytes; it does not claim that an earlier base HEAD represented all then-uncommitted files, or that another host/signing key will produce byte-identical APKs. Later documentation-only commits do not create a new tested runtime revision. Any source/configuration change requires proportionate review and verification.

## Scope and method

Read `AGENTS.md`, the implementation ledger, product/research/architecture/privacy/compliance/security/measurement/comparison/design/limitations documents, the inactive observation appendix and relevant task reviews. Inspected the Android application owner, lifecycle/controller, encrypted history and settings, recovery/export/deletion boundaries, typed synthetic client, inactive observation bridge and floating-window implementations, Compose routes/controls and copy, manifests/resources, Gradle/CI/dependency scripts, pure Kotlin domain, synthetic ASGI service and API contract.

The reviewer separately inspected actual test source, defined executable DEX test methods, APK manifests/resources, native ELF/ZIP packaging, signatures, R8 reports, raw host test/lint output, source fingerprints, actual device XML/direct-method transcripts, provider artifact digests, process/cold-phase evidence, screenshots and raw performance samples. Build/render execution belonged to one coordinated owner; this reviewer did not run a competing Gradle, renderer or Android lane.

This report distinguishes authored methods from invocations, compilation from execution, source/render evidence from Android behavior, and emulators from physical hardware. It is not a formal privacy proof, legal clearance, locale/copy approval or feed-detector validation. No feed content or personal user dataset was used.

## Findings and corrections

| ID | Finding | Disposition and practical limit |
|---|---|---|
| INT-01 | History-off could leave old sessions visible and writes enabled after erase failure; startup attempted decryption before honoring an already saved off/under-13 policy. | Corrected: publish empty state and lock writes before erase; honor restrictive policy before decryption. Actual Android failure cases exercise the closed state and explicit retries. Failed erasure is never reported as confirmed deletion. |
| INT-02 | A live timer could cross off/on boundaries and later persist an erased or previously unsaved prefix. | Corrected: both boundaries reset the timer before persistence. Actual controller/fault cases check saved and unsaved prefixes cannot return. |
| INT-03 | Stop/background intent waited behind slow actor work; an older queued Run could restart synthetic polling after cancellation. | Corrected source synchronously invalidates intent/runtime generations, clears presentation and cancels/disconnects; starts recheck foreground/intent after cleanup. Actual background, stop, screen-exit and same-turn Run/Stop cases passed on all three images at `1f158124`. The same-turn test does not simulate an injected blocked-I/O queue. |
| INT-04 | Delayed under-13 state could leave onboarding on a later configuration step. | Corrected with a synchronous visible-step clamp used by content, progress and Back. General under-13 UI/controller cases execute; the exact delayed-update race is source-reviewed rather than separately claimed as a runtime experiment. |
| INT-05 | An earlier overlay review described a return control absent from the in-app preview. | Review corrected to the actual Pause/Resume and Hide controls; the separate external controller has Open Moth. No external-overlay interaction claim is inferred. |
| INT-06 | Native system-bar icon mode did not track explicit in-app theme selection. | Corrected source applies the same resolved theme through WindowInsetsController. The dedicated native theme/geometry case now passes at API36/320dp/200%, with matching actual captured icon modes; this is one configuration, not every platform/navigation mode. |
| INT-07 | Failed natural retention pruning could keep expired rows visible; checkpoint success could leave displayed history stale. | Corrected to publish retained state before fallible persistence, lock/rethrow failure and refresh successful checkpoints. The actual natural-clock-boundary fault passed on all three images at `1f158124`, preserving unexpired records/ciphertext and blocking loosen/export/durable actions until cleanup. |
| INT-08 | Retention or under-13 restrictions could be loosened while history remained locked, allowing old ciphertext to reopen on restart. | Corrected guards reject loosening before preference/timer mutation. Actual erase/write-fault cases verify durable restrictions and explicit cleanup. |
| INT-09 | Initial remote SDK installation failed because `sdkmanager` was absent. | Corrected with independently inspected, SHA-pinned Android setup and explicit tools version. Subsequent actual CI setup/build/check jobs passed. Later emulator prerequisites were repaired without disabling required acceleration; historical failures remain recorded. |
| INT-10 | Unreadable/missing/empty settings could substitute defaults and reopen surviving history under a wider policy. Failed restrictive writes also needed to retain intent during same-process retries. | Corrected sticky recovery state, critical-field validation, strict history-presence check before fresh defaults, atomic settings replacement and erase-before-reset. Pending restrictive intent is replayed exactly before retry can load old policy. Actual cold corrupt/missing/empty/I/O-directory phases and a simultaneous write/erase-fault case passed. Simultaneous inability to persist intent and erase key/data cannot guarantee that RAM-only intent survives process death. |
| INT-11 | `File.exists()` conflated inaccessible history metadata with absence, permitting default policy creation; read fallback/delete postconditions had the same ambiguity. | Corrected private `Os.lstat` helper treats only ENOENT as absence and propagates other errors across base/backup/staging checks. Actual EACCES, unchanged missing policy, exact permission restoration and restored-access cold lock passed on all three images at `1f158124`; see [MTH-016](MTH-016.md). |
| INT-12 | Actual API36 large-text appearance failed an unchanged overflow assertion; added diagnostics exposed paragraph/layout width disagreement. | Independently checked the resolved Compose binary path and the narrow full-cell-width correction, preserving user scale and all test thresholds. Fresh build/static renders and the unchanged strict native assertions now pass; actual theme captures and restoration were independently checked. See [MTH-015](MTH-015.md). |

The original settings and metadata failures were source findings, not invented reproductions of the old APK. Regression results apply to the corrected paths and stated fault fixtures. Historical fixture-navigation and Compose-clock synchronization failures were kept as failed tests until the corrected test paths ran; they were not silently reclassified as infrastructure failures.

## Integrated privacy and measurement boundaries

The local debug/release application has no INTERNET permission. The lab has a distinct application ID and loopback synthetic transport; no personal history, configured real age/residence, location or feed content is supplied. All app variants disable backup and default cleartext traffic. Current packaged manifest/resource/service-XML payloads are byte-identical to the independently inspected preceding build.

Real observation remains closed by a false service-enable resource, empty bundled profile list and absent permit issuer. Its disabled service starts without event subscriptions and cannot retrieve window content, perform gestures, take screenshots or claim accessibility-tool capability. No inspected production path reads feed text, source nodes, content descriptions, media, handles, messages or content fingerprints. The one exact own-window screenshot call is confined to an owned emulator instrumentation fixture; nine scanner controls and the absence of test classes from application APKs support that boundary.

The single Application controller serializes persistence and deletion. Manual and future observed checkpoints are separate; version migrations preserve provenance, interrupted recovery preserves only durable prefixes, and the personal codec rejects synthetic records. Android Keystore AES-GCM uses fresh IVs and app-private atomic ciphertext. Actual selected Android cases cover authenticated round-trip, tamper rejection, deletion, process replacement/idempotence, export success/error/retry, retention boundaries and settings/history failures. They do not cover every power-loss point, compromised device, filesystem or backup/restore mechanism.

Settings recovery precedes onboarding/navigation and hides unavailable history/export. Ordinary read failures remain locked; a failed restrictive write retains its exact in-memory intent until the required write and erase succeed. Explicit reset unlocks only after both history/key deletion and verified settings reset. A total persistence-and-erase failure has no invented durable RAM journal: the surviving process stays locked, while across-process durability of an unpersistable request remains a documented physical-I/O limit.

Manual time is user-started and labeled as manual. Captured action/lifecycle timestamps preserve the intended boundary despite actor delay. Manual, app and synthetic measurements cannot become real comparison contributions. The inactive adapter has no verified initial item index; whole-session count completeness therefore remains unavailable. Its short context lease and real package/version profiles have no device validation. Measurement documents record zero real-feed configurations/scenarios and no agreement or duration-error result.

The synthetic client checks source/context/cutoff/freshness and removes stale or suppressed bands. The service accepts bounded generated schemas, hashes scoped credentials, serializes updates/deletion, enforces sequences/fixed cutoffs and expiry, and rejects real intake unconditionally. A cohort floor and coarse band are not presented as a privacy guarantee. Live comparison during a session remains the product concept; one-tap placement and a 15-minute refresh remain hypotheses.

Current UI controls have controller/navigation outcomes; gated feeds offer no enable/grant shortcut. Daily recaps separate incompatible measurement scopes and disclose start-date grouping. Draft copy requires a labeled explicit preview. No inactive capability, synthetic behavior or placeholder approval is presented as real validation.

## Latest host and package evidence

The independent host record is `artifacts/verification/independent-mth015-width-host-review.json`; raw owner output remains under `artifacts/verification/final/`. Current app DEX inspection in `independent-mth015-width-app-dex.json` confirms all 11 instrumentation classes remain absent from the three consumer APKs. Earlier builds/APKs are preserved with their source-specific records.

| Evidence | Verified result and limit |
|---|---|
| Clean build | 4m21s, 212 tasks: 210 executed and two up to date; checked-in serial defaults, no build cache |
| JVM cases | Nine XML reports, 81 cases: 37 core and 44 app; zero failures/errors/skips |
| Lint | Zero errors, 25 warnings. Only NewerVersionAvailable disappeared versus the previous run; no dependency-source change or warning fix is claimed |
| Instrumentation compilation | 36 unique authored methods; 30 defined in local instrumentation, 36 in lab. Both current test APKs exactly equal the independently parsed preceding APKs |
| Source fingerprint | All 85 inputs identical before/after/current and matched to the remote commit; no host Android execution inferred |
| APKs and signatures | Five actual hashes/sizes checked; debug app signatures verified directly, test signatures carry by exact APK equality; release verification fails as expected because it is unsigned |
| Manifest/service gates | Exact equality of the inspected manifest/resource/service-XML payloads: local has no network permission; observation remains disabled with all four capabilities false |
| Native packaging | All 24 native ELF payloads exactly equal independently checked ELF32/64 LOAD/RELRO results. Fresh stored ZIP offsets are 16KiB-aligned and actual `zipalign -c -P 16 4` passes on all three app APKs |
| R8 | Fresh configuration/seeds/mapping/usage hashes match; `MothViewModel(Application)` remains retained. Actual minified startup is separately source-bound device evidence |
| Source guards | Previously independently executed backend34, copy6, repository source/merged checks, copy import and notices checks; reviewed bytes remain bound. Nine scanner controls and 11 observation-parser controls also passed independently |
| Dependency/advisory evidence | Time-stamped dependency/notices inventory and completed OSV query reviewed; no affected package returned for the queried 131 runtime/runner packages at that query time. Toolchain/OS coverage and proof of absence of vulnerabilities are not claimed |

| Current host artifact | Bytes | SHA-256 |
|---|---:|---|
| Local debug app | 37,056,692 | `60ad8314f1e7b45064f6ec32b5754de98839ff9858dba78d6ae895377460c14f` |
| Synthetic lab debug app | 37,057,298 | `6c375a6dfeaba0401042371abe1c0113132912623a331a9e5ed1cb81d777f960` |
| Local instrumentation | 2,853,776 | `a29afb7282ce10fc7d7c09bd8a17118aed95e706c93b0a3aa1b58f3fa5dcb6ff` |
| Lab instrumentation | 2,909,154 | `d575a1c98b0dd0fae01806fb6f730a8d8ad956cc018f9ce3d13e33bb5480252d` |
| Unsigned minified local release | 3,020,591 | `3abde753e71be8b6b40702f7d01d8795046f5cac161dcf0a702e63b74c39a92f` |

The remaining lint categories concern target/API freshness, unused resources/attributes, plural candidates, KTX style and floating-view accessibility/absolute docking. They are not all fixed or ignored. The external views remain inactive, and their full assistive-technology behavior is a separate gate. The earlier Gradle-daemon disappearance has no established cause; no OOM claim is made.

## Visual evidence

All 32 current headless PNGs/component trees and dimensions match the render manifest and all 18 current UI/resource inputs. Thirty PNGs are byte-identical to their verified predecessors. Both changed large-text frames were opened individually: complete, centered labels within visible cells, with no new visible clipping/overlap. The static verdict is **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS**, recorded in `artifacts/previews/independent-review-mth015-width.json`.

The unchanged 200% settings-recovery capture shows its lower scroll region, so it is not proof of the initial heading viewport. A separate actual Compose fixture checks the heading before scrolling, control reachability and exact confirmation callbacks; that does not retroactively change the PNG's scope. Headless images do not establish native text assertions, system-bar pixels, input, TalkBack, lifecycle or physical behavior.

Eight actual API30/API35 screenshots at `306fe908` were opened individually: debug/minified onboarding and generated lab live/stopped frames. No blocking captured-frame clipping/overlap was found. Onboarding disclosure and parts of the scrolled lab content continue outside their viewports; no complete-scroll or all-control claim is inferred. The lab root captures exclude native bars. API36 produced no appearance images in that failed run. See `artifacts/device-runs/46723321337/independent-native-visual-review.json`.

## Actual current runtime and preserved history

The independently inspected prior run [46723321337](https://github.com/DecoyINDIA/Moth/actions/runs/46723321337) binds source `306fe908` and its provider-digest-verified artifacts. All extracted files match the downloaded ZIPs. The reviewer checked raw XML plus genuine selected-method transcripts, exact source/nonce/class/method, process replacement/start gaps, generated-fixture identity, natural-clock ordering, EACCES facts, cleanup and actual API/page sizes.

| Prior image at `306fe908` | Actual invocations | Startup/observation result |
|---|---|---|
| API30, x86_64, 4KiB | 47 passed: 22 local + 3 process recovery + 1 expiry + 15 settings + 6 lab | Debug and TEST-signed minified startup passed; all 30 observations passed |
| API35, x86_64, 16KiB | Same 47 passed | Debug and TEST-signed minified startup passed; all 30 observations passed |
| API36, x86_64, 4KiB | 42 executed: 41 passed, then one appearance failure | Appearance configuration restored exactly; no theme captures, lab, launch or observations reached |

Total: **136 invocations, 135 passed, one failed**. Repeated cold phases and matrix repetitions are not additional authored methods. All five settings modes passed on all three images, including the strict metadata regression. The overall matrix nevertheless failed. Ordinary Verify run 46723321324 passed both Android and backend jobs at that same source; this does not erase the separate runtime failure.

The current source at `1f158124` completed [device run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353) and [ordinary Verify 46728110687](https://github.com/DecoyINDIA/Moth/actions/runs/46728110687) successfully. Both ordinary CI raw logs were independently read: six copy cases, nine guard controls and 34 backend cases passed; the Android build/test/lint/package step passed in 1m55s, with 131 tasks (67 executed, 64 restored from cache). The clean host build supplies the separate uncached evidence.

The independent reviewer fetched terminal device job/step metadata and artifact metadata, matched provider SHA-256/size/source to actual downloaded ZIPs, and checked every extracted entry. All raw selected-method transcripts and XML were parsed independently of the workflow's summary. Current actual results:

| Image at `1f158124` | Actual passing invocations | Other completed evidence |
|---|---:|---|
| API30, x86_64, 4KiB | 47 | 22 local + 3 process recovery + 1 expiry + 15 settings + 6 lab; debug/minified startup; 30 valid observations |
| API35, x86_64, 16KiB | 47 | Same selected cases, actual 16,384-byte pages; debug/minified startup; 30 valid observations |
| API36, x86_64, 4KiB | 48 | Same 47 cases plus one strict native appearance invocation; both theme images and exact size/density/font restoration; debug/minified startup; 30 valid observations |

The 142 invocations have zero failures, errors or skips. They exercise 36 unique authored methods; repetitions across faults/process phases/images are not new methods. All three five-mode settings sequences retain exact source/nonce/generated-fixture hashes, cold process/start gaps and final cleanup. The denied-parent facts prove actual EACCES, no default-policy rewrite, exact permission restoration and a subsequent closed cold process. Natural expiry has verified initial-before-deadline and resume-after-deadline ordering. Lab tests exercise actual loopback transport and UI/controller stop/re-entry/background/restriction paths, with no real-person data.

| Provider artifact | Bytes | SHA-256 | Entries independently matched |
|---|---:|---|---:|
| API30, ID15531867956 | 1,042,513 | `b2f185eb231f66332666fc64c08a156cd18d928c7517cae693b022e31f9d55ab` | 1,215 |
| API35, ID15531697630 | 1,031,598 | `600a5eab75f8f85d652c553631087b7ea8539f678274562554e6343e4fa53b10` | 1,215 |
| API36, ID15533500691 | 1,203,930 | `d377d8192372e1fc4378ebc5a561ca98b45d22361b8597218428a27f84d31ed5` | 1,232 |

Current records are under `artifacts/device-runs/46728111353/`: `independent-provider-metadata.json`, three `independent-<case>-review.json` files and `independent-native-visual-review.json`. The recorded CI app/test APK hashes are consistent across each protocol. Disposable TEST signatures are verified separately; no byte identity with another host's debug signing key is asserted. The original unsigned CI release is preserved, the temporary key/signed copy are not uploaded, and production signing remains off.

All 14 current captures were opened individually: six normal-scale onboarding, six lab live/stopped, and two API36 whole-window theme frames. The latter show complete centered labels in two columns, visible Start control and theme-matched native icons. Metadata records real 320dp/200% configuration and approximately 148×87.33dp tab targets; every original strict assertion remains. The timer is deliberately scrolled into view, so its upper heading is cropped. These views pass with non-blocking viewport limitations and do not certify every page/control or full accessibility.

Historical failures remain available: initial SDK/KVM/libpulse setup attempts; an earlier API35 process crash with an unproven cause; fixture navigation failures; the `baf3df91` lab/appearance failures; and the two native appearance attempts. Later passing tests do not diagnose an earlier crash or retrospectively turn a failed run green.

## Emulator performance interpretation

The separately reviewed collector retains all raw command outputs/status/timing, binds the installed TEST-signed minified APK and source, proves the own PID absent before each returning launch and unchanged around each matching memory report, and validates actual API/image/page/ABI/display/font configuration. The reviewer recomputed all 90 current samples and 1,038 command records completed at `1f158124`. The preceding 60-sample result at `306fe908` remains preserved in MTH-017.

| Current image | TotalTime min / median / max (ms) | Descriptive sample p95 (ms) | Idle PSS min / median / max (KiB) |
|---|---|---:|---|
| API30 | 700 / 888 / 1316 | 1297 | 26220 / 26426.5 / 26567 |
| API35, 16KiB | 677 / 955 / 1167 | 1107 | 22935 / 23360 / 24760 |
| API36 | 1193 / 1308 / 1484 | 1455 | 20192 / 20600.5 / 20677 |

These are 30 observations per successful image, not phone budgets, population-tail estimates or first-useful-frame measurements. App data/page caches remain; two seconds does not establish steady state. All three images emitted explicit TOTAL PSS, distinct from RSS. Raw durations plus aggregate scheduled idle time are consistent with the bounded procedure, but do not independently timestamp each sleep. All three procedures completed within their 360-second bounds; the actual elapsed times were 103.946, 99.910 and 114.188 seconds. [MTH-017](MTH-017.md) records exact signatures, source attribution, parser controls and limits.

## Remaining gates and limits

1. No real Reels/X profile, initial-index count contract or feed/privacy measurement route has device/version validation. Real accuracy, app-time collection, battery/thermal and OEM interaction are not established by manual or synthetic tests. Profiles and admission remain closed.
2. No real comparison intake, formal privacy accounting, age/consent assurance, representative cohort or youth behavioral/safety study is complete. Live-session city comparison and placement/refresh assumptions require those gates before activation.
3. The selected current native matrix is complete. Beyond its stated scope, TalkBack/Switch Access, keyboard/landscape, other text/display scales, every dialog/control, reduced motion, external overlays and physical/OEM behavior remain unverified. Deliberately blocked I/O queues, interrupted writes/uncheckpointed tails, external document-provider stalls/grants, reboot/key loss and broader recovery combinations remain unexecuted. These limits are not all described as externally impossible; they are outside the exercised selected cases. No concrete blocking source finding remains, and no full accessibility or device-compatibility verdict is claimed.
4. Repeated emulator startup/PSS observations do not validate phone performance targets, useful-frame timing, long-session memory, battery or production telemetry. Actual 16KiB emulator execution is distinct from physical 16KiB hardware compatibility.
5. Regional legal/policy clearance, native-language review, platform/Play review, production security/operations, release signing and explicit distribution authorization remain open. No public deployment, signing credential, store submission or real cohort was created by this audit.

## Final documentation and evidence consistency

The frozen README, architecture, privacy, security, comparison, performance, design, testing, release, limitations and implementation-ledger changes were independently reviewed against the current source and raw evidence. Counts, source revisions, current and historical outcomes, performance interpretation, captured-viewport limits and disabled release gates agree. No blocking documentation inconsistency remains.

All nine copied JVM XML reports are byte-identical to their current raw reports, totaling 81 cases with zero failures/errors/skips. Compact native-alignment, R8 and render records match their originals. The compact source manifest retains the before-build capture timestamp; its complete file map and aggregate equal the after-build record. The enriched verification record preserves the original host fields and separately adds the independently checked current CI/device/native results. Every changed or new README/docs file and the stable supporting evidence are hash-bound in `artifacts/verification/final-integrated-audit.json`.

The former 420ded5 host-only verdict is preserved in repository history and `artifacts/verification/historical-integrated-audit-420ded5.md`. It is not the current final verdict. The current runtime/source and frozen-documentation audit is complete with the non-blocking limitations above. The subsequent documentation-only remote delta is checked separately during handoff and must preserve all 103 reviewed source/configuration blobs; it does not create a different executed runtime revision.
