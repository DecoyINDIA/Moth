# Implementation ledger

Updated: 1 December 2026. Authority: MOTH-MASTER-001 v2.0. Canonical repository: `DecoyINDIA/Moth`, branch `main`.

## Starting evidence

Authenticated repository read reports an empty public repository, default branch main, and push permission. Branch inventory is empty; commit listing returns GitHub 409 “Git Repository is empty.” A clean local clone confirms no commits. Git author identity is established from the authenticated DecoyINDIA profile; local configuration uses its account-linked address. No cryptographic verification is claimed.

The entire attached 756-line consolidated report was read, including 225 draft copy entries. Only that consolidated attachment is available; its referenced original PDFs are not claimed separately inspected. Current mandate overrides report naming, feed priority, placement and cadence decisions. No real devices were attached at initial inspection; the toolchain was subsequently installed and exercised as recorded below.

## Task register

Each task closes only after implementation, proportional checks and an agent other than its implementer reviews it. A push is fast-forward only; the coordinator serializes all integration. Status is not a release verdict.

| ID | Objective / scope / expected implementation | Dependencies | Acceptance / required checks | Implementer → reviewer | Status / evidence / limitations |
|---|---|---|---|---|---|
| MTH-001 | Repository/research audit; authority, traceability, privacy/legal matrix and ethical plan | None | Full brief read, conflict decisions, primary sources, accurate open gates, publication scrub | root + research_privacy → measurement_core | Verified documentation task; independent PASS WITH NON-BLOCKING FINDINGS in docs/reviews/MTH-001.md; full source/hash and 225 draft rows checked; external legal/safety approval unavailable |
| MTH-002 | Kotlin/Compose foundation, version catalog, wrapper, variants and CI | 001 direction | Reproducible compile/test/lint commands; local manifest offline; no secrets; independent config review | root → research_privacy + integrated_audit | Verified host foundation: checked wrapper, local/lab APK builds, 81 core/app JVM tests and lint with zero errors. All reviewed Android inputs and full Android/backend CI now integrate after source tasks. Final remote CI and refreshed artifact hashes are recorded separately |
| MTH-003 | Pure measurement/session/eligibility/recap engine and fixtures | 002 | Forward/reverse/repeat/dwell, monotonic gaps, revocation, unknown layout, app/manual exclusion, day/cutoff tests | measurement_core → root | Verified: 37 JVM behavioral tests pass, 0 failures/errors/skips; root independent source review in docs/reviews/MTH-003.md. Real device/feed verification remains open |
| MTH-004 | Encrypted bounded storage, preferences, deletion/export, process recovery | 002,003 contracts | Migration, corruption, no plaintext history/backup, explicit export, no post-delete resurrection | root → research_privacy + integrated_audit | Implemented and independently source-reviewed; eight codec tests pass. Schema v3, serialized owner, event timestamps, deletion locks and both retention timer boundaries corrected. Device/slow-I/O execution remains open |
| MTH-005 | Original design system and complete Compose product surfaces | 002,004 contract | Meaningful actions, all relevant states, large text/RTL/dark theme; actual rendering if available | design → measurement_core | Verified source/host-render scope: 28 actual Compose previews inspected, initial large-text/RTL defects corrected; six daily recap tests pass. Independent PASS WITH NON-BLOCKING FINDINGS in MTH-005; device interaction and native-language review remain open |
| MTH-006 | Permission education, Android detector adapter and floating window | 003,004,005 | Content-free APIs, deny/revoke paths, touch bounds, pause/hide/reposition, secure-window/keyboard handling | root preview + research_privacy bridge → reciprocal reviewers + integrated_audit | Inactive source implemented; 12 mapper/gate tests pass; separate preview and Android-bridge reviews. Default false component, empty exact profile registry and no permit issuer remain. Device accuracy/external bar/policy approval absent |
| MTH-007 | Gated comparison API, synthetic cohort, contracts and abuse/deletion tests | 003,001 | End-to-end synthetic transport, expiry, replay, cohort isolation, sparse/stale/DST; real release disabled | research_privacy (after docs) → root | Verified synthetic backend: 34 Python tests, real loopback HTTP/schema smoke, root independent PASS WITH NON-BLOCKING FINDINGS in docs/reviews/MTH-007.md; no deployment or real-user approval |
| MTH-008 | Android synthetic client, live session freshness and comparison controls | 005,007 | Explicit synthetic label, stop network when closed, matching cutoff, offline/stale; no personal upload | root → measurement_core + design + integrated_audit | Implemented and source-reviewed; four presentation tests pass. Live polling, cutoff receipts, monotonic expiry and synchronous stop/queued intent guards in place. Actual Android-to-service execution remains device-blocked |
| MTH-009 | Typed research copy packs and fallback/age/tone validation | 001,005 | All 225 entries preserved as drafts, missing placeholders safe, neutral fallback, no unreviewed teen roast | design → root | Verified: 225 entries, six Python preservation tests and 14 JVM resolver tests; root independent PASS WITH NON-BLOCKING FINDINGS in docs/reviews/MTH-009.md. Interface translations/native-language approval remain external |
| MTH-010 | Integrated security/accessibility/offline hardening and tests | 003–009 | Correct blocking findings, unit/API/UI checks; measure only available device budgets | all → independent integrated reviewer | Pending; hardware and expert review remain external |
| MTH-011 | Reproducible test APK, dependency inventory, release evidence and final audit | 010 | Build, lint, tests, artifact hashes, remote SHAs, explicit disabled features and blockers | root → non-integrating reviewer | Pending; signing/store/deployment not authorized |

## Integration log

MTH-001 bootstrap `d366d9228e9d9d8844ece6afb1af69a773156293`; audited research/ledger `920f64033141c480ebf0f4951a8499f9be3bd167`. Both confirmed in remote main. Shell Git push lacked credentials; the authenticated GitHub connection created commits directly on main using DecoyINDIA’s verified account-linked identity. Remote author and committer resolve to DecoyINDIA; commits are unsigned. Ref updates use expected-head checking and force=false. Local checkout was safely aligned after preserving its unpushed initial audit object. No shared history was rewritten.

MTH-003: `24055038a76eb510740488f21a5355224b039a9d`, confirmed in remote main. 37 JVM tests executed successfully (3m21s first toolchain build), no failures/errors/skips. Root independently reviewed core source and semantics.

MTH-007: `15b816bc783b727ba9ca7aa10d83873de48246a7`, confirmed in remote main. The coordinator independently reran all 34 backend tests and reviewed source/contracts. Actual loopback HTTP and response-schema evidence was supplied by the implementer and distinguished from the coordinator's checks.

MTH-002 foundation `660de7f667186f2b4357eeb9ae852aeb6e6def8f` is confirmed in remote main. Integration order: root Gradle files, checked wrapper and a core/backend CI job land first. The app module is enabled on main once its reviewed source tasks are present, preventing intermediate commits from advertising an incomplete Android build. The integration workspace already contains the complete app module for compilation and review; final app CI and artifact evidence are recorded separately.

MTH-009 `189fb0c4203da1cb4b36bdb5aa362aa866192ceb` is confirmed in remote main. All 225 draft entries, source-preservation scripts, typed resolver, 14 JVM tests and independent review are included.

Native source task integration follows source review, successful actual Compose compilation and JVM suites in the integration workspace. The final app-module activation and clean build evidence bind the combined runtime revision. MTH-004/005/006/008 source commits are recorded in the following updates; none closes an external/device release gate.

MTH-005 `b8c499c4db11e3739d5c0f1a07a6f58dd2822e10` is confirmed in remote main. The 28-image review and six daily-recap tests pass in their stated scope. The foundation workflow also completed successfully for this SHA; it runs core/backend checks until the final Android integration step.

Pre-final working-tree clean build: 81 JVM tests pass, lint has zero errors and 26 documented warnings, four APK artifacts build. The 75-file source fingerprint was `a1db36a6dbe19aebbca2a8562bbad735f2fbcf776986fb7b72fa79aa3f7b1f8b`; source stayed unchanged during the 4m14s build. The integrated audit subsequently found an automatic-retention failure path; its correction requires refreshed build/artifact evidence before delivery. UI, bridge and client source bytes are unchanged by that controller-only correction.

MTH-004 `5d0798dedbb7876cd953f3e3b1fa7fd555d0e605` is confirmed in remote main. The shared serialized owner, encrypted bounded schema-v3 store, preference/deletion behavior and eight codec tests are included. Independent source review and integrated retention/lifecycle corrections do not substitute for the unexecuted device fault-injection cases.

MTH-006 Android observation integration contains the default-disabled service, empty compatibility registry, privacy-safe mapper, qualified external bar and in-activity preview. All 12 mapper/gate tests pass. Independent bridge and preview reviews are included; no real detector or permit issuer is enabled.

MTH-006 `4423d407ba1832d9c1cf06803333487556d8442e` is confirmed in remote main. MTH-008 client integration follows its separate source and UX reviews and four passing presentation tests. The Android-to-service scenario remains unexecuted; the actual Python loopback HTTP test is not substituted for it.

MTH-008 `1b3457126b1a9abe13aee0c2e3db8e23133a8ee6` is confirmed in remote main; its foundation CI run completed successfully. The full app job activates after all reviewed app inputs are integrated.

MTH-010 retention hardening: independent final review found natural-expiry failure could leave expired records visible (INT-07), and a locked store could still accept a looser persisted retention/under-13 restriction (INT-08). The corrected controller publishes filtered history before fallible pruning, locks on failure, refreshes checkpoint presentation and refuses those loosening actions until cleanup succeeds. `integrated_audit` independently re-reviewed and accepted the source correction. The refreshed build has passed all 81 JVM tests and lint with zero errors; release packaging is still finishing. Android I/O-failure injection remains unexecuted. The reviewed controller SHA-256 is `8b96018ea85dc93f97fd8e45139167ed2896e6044dab6635dc7cd9f024b20c91`.

MTH-010 focused correction `4a0fdb8ca721d70c0e61e45b2e4996cd7daea0bb` is confirmed in remote main. MTH-002 final Android integration enables both app variants and CI after all source tasks are present; it includes 12 compiled instrumentation cases, actual Compose preview fixtures, bounded build defaults, packaged backup/transport guards, runtime inventory and offline dependency notices. Independent source/configuration/script reviews passed with documented device limitations. No production signing or deployment is added.

Full runtime integration `faff6b772d4fc3aa980df0470440fb7a3ae66320` is confirmed in remote main. The independent auditor matched all 89 reviewed Git blobs, including all 75 Android build inputs. Refreshed clean build: 4m7s, 81 JVM tests passed, zero lint errors/26 warnings, all four APKs generated, packaging/static gates passed. The current source aggregate is `2a68e163e6c82fbe805521d501f48fe283fd47b12623b19b8a18a736471f2510`.

CI finding INT-09: the full Android run `46689956395` failed before compilation because Ubuntu 26.04.1 did not provide `sdkmanager` on PATH (exit 127). Its backend job passed; skipped Android steps are not counted as passing. The workflow correction explicitly initializes pinned command-line tools using reviewed `android-actions/setup-android` v4.0.4 commit `be39fa834029ff78f1a44aa3bb0819b8fc2bd8fd`, tools build `15859902`. `integrated_audit` independently reviewed the action source, inputs and workflow delta: PASS for source scope. Platform 37.1, Build Tools 36.0.0 and all 75 tested Android inputs remain unchanged. Corrected remote execution must pass before the CI gate closes.

## External gates

Real-device feed validation; physical-device battery/OEM/overlay testing; qualified privacy mechanism review; behavioral research ethics and evidence; native language and age-specific review; region-specific legal/policy clearance; Play review; production signing and submission authorization. None is fulfilled by local synthetic tests.

## Resume instructions

Read this ledger, `git status`, recent commits and `docs/KNOWN_LIMITATIONS.md`. Preserve uncommitted work by named owners. Continue the first actionable task; do not regenerate completed research. Never publish or enable a blocked capability to make the milestone appear complete.
