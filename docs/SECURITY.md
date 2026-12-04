# Moth security model and release assessment

Updated 2026-12-01. This document describes implemented boundaries and remaining verification. It is not a security certification. A passing build, source scan, or synthetic suite cannot establish safe behavior on real feeds, devices, or production infrastructure.

## Scope and trust boundaries

Assets include local session history, configuration, encryption keys, optional export files, lab access/deletion capabilities, eligibility decisions, dependency integrity and release signing material. Treat behavioral records as sensitive even when no names are attached. There are no accounts, public profiles, advertising identifiers, cloud behavioral profiles, or real comparison admission paths in this revision.

The Android local build, Android lab build, and local synthetic server are separate trust boundaries. The local build must have no packaged INTERNET permission. The lab may contact approved loopback/emulator-host addresses for synthetic fixtures only. No bridge from personal history to the lab is authorized. Third-party app contents and OS-delivered content fields are outside Moth's allowed data boundary.

The [inactive observation bridge](ANDROID_OBSERVATION.md) adds a disabled, binding-permission-protected service. It has an empty structural profile registry, no approved permit issuer and no direct storage writer. Exact package version/signers/build, policy and permit revisions must pass before its subscription code can run. Its external bar accepts only eligible qualified-feed frames and expires them independently. This is implemented source containment; its Android callback/window behavior has not been device-verified and requires independent review of the new implementation.

## Threats, controls and evidence

| Threat | Control / implemented boundary | Evidence and residual risk |
|---|---|---|
| App or dependency extracts feed content | Typed structural-only core events; no text, handles, screenshots, images, fingerprints or node dumps in allowed contracts | Source guard plus independent code audit; real service/device packet/log review remains open |
| Unverified detector produces authoritative count | Exact feed/version/API approval records; empty real registry; explicit unknown states | Core fixtures/review; no real accuracy claim or detector enablement |
| Manual/app/synthetic totals enter real rankings | Distinct measurement kinds, client eligibility and backend real-route denial | Core/API tests; real intake absent |
| Minor or unknown region bypasses safeguards | Conservative policy (one self-declared 13+ answer, no residence; both map to unknown for real features); no production comparison activation | Configuration is not verified age; real assurance and regional review are blockers |
| Real response sneaks through lab toggle | Separate variant and synthetic environment checks; server always rejects real paths | Tests change environment variables and still receive REAL_RELEASE_GATED |
| Credential theft from database | 256-bit random lab tokens, SHA-256 hashes only, distinct read/update and delete scope | Raw-token absence and scope tests; stolen live bearer token can exercise its narrow scope until expiry |
| Credential leakage through logs/URLs | Authorization header, no query credentials, no input echo/access logging; no tokens in normal preferences | API tests; local runner configured with access logging off; future infrastructure logs need separate review |
| Query another participant or arbitrary cohort | Own-only capability endpoints; no user-supplied record ID/filter or peer list | Strict schema/query/auth tests; lab participants are generated fixtures |
| Replay, duplicate requests, invalid activity | Monotonic sequence/duration, exact-latest idempotency, rate/day bounds | API tests including racing writes; this cannot prove real human behavior |
| Concurrent delete recreates data | Serialized SQLite transactions, scoped tombstone, cascading deletion | Concurrent update/delete and post-deletion rejection tests |
| Expired records persist after rejected operation | Expiry commits separately; per-request purge and lifespan sweeper | Expired-token test plus retention tests; stopped service cannot execute cleanup until restart |
| Oversized/malformed malicious payload | 2,048-byte body limit; exact fields/types, finite JSON and duplicate-key rejection | Boundary tests; only one local worker supported; no public DoS claim |
| Browser-origin use of local server | No CORS, browser Origin denied, no query filters, loopback binding | HTTP tests; local process/device compromise remains outside this protection |
| Network failure represented as successful upload/deletion | Typed error/status and matching receipt/cutoff fields | Server contract tests; Android network-state UI needs separate integration verification |
| Old snapshot shown as live | Explicit cutoff, expiry, metric/cohort/day versions; client suppresses invalid/stale data | Core/backend tests; device rendering and clock behavior remain separately assessed |
| Disclosure from small or changing real cohorts | Real routes disabled; private-mechanism review required | No DP guarantee, k-anonymity certification or real anti-differencing result exists |
| Device theft/backup reveals history | Android Keystore AES-GCM atomic store; backup and transfer exclusions in packaged manifests | Selected encryption/corruption/deletion cases executed on emulators; OEM backup/restore and destructive interruption remain open |
| Lost or unreadable settings widen privacy policy | Verify policy before decrypting history; sticky recovery marker; critical-field checks; pending restrictive intent; erase-first explicit reset | Five settings fault sequences and natural expiry passed on API 30/35/36 at 1f158124 in [run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353); total inability to persist or erase across process death cannot preserve memory-only intent |
| Inaccessible history is mistaken for absent history | Strict metadata checks on base/backup/new files; only ENOENT permits absence or empty-read fallback; erase postcondition propagates metadata errors | MTH-016 source and selected Android regression passed on all three images, including actual EACCES, no default-policy write, restored permissions and cold lock |
| Export unexpectedly discloses behavior | Explicit local export; unavailable-history UI and both initial/delayed destination guards; no automatic support upload | Actual ContentResolver file-output success/failure checked; user copies are outside in-app deletion; full SAF-provider interaction remains separate |
| Supply-chain change adds behavior/network access | Pinned Gradle catalog/wrapper, SHA-pinned CI actions, separate manifests; final artifact inspection | Resolved runtime inventory and dated advisory query are recorded in DEPENDENCIES.md; build/test tooling and OS are outside that advisory scope |
| Leaked signing/hosting secrets | No production signing keys or deployment credentials in repository; no unapproved infrastructure | Source/diff inspection; production key custody not configured |

## Android hardening criteria

Inspect merged local debug and release manifests, not just source XML, for network and unrelated permissions. Keep backup/cloud/device-transfer exclusions complete; verify actual OEM restore behavior. Default transport is non-cleartext; the lab exception is limited to `127.0.0.1`. No production HTTP endpoint is permitted. Launch-only activity exports are intentional; any future services/receivers/providers require the narrow appropriate binding permission and export setting.

Observation must stop on denied/revoked permissions, changed layouts, screen lock/off, and process interruption without estimating missing time. No self-regrant, repeated prompt to weaken Android protections, accessibility-tool mislabeling, gesture injection, automatic navigation, or security-surface overlay is allowed. The Android 17 restriction is documented in [Google's official security update](https://blog.google/security/whats-new-in-android-security-privacy-2026/).

Keystore protection limits key export; it does not make data safe from every compromised/rooted device or from a running authorized app process. AES-GCM requires unique nonces, authenticated version/envelope handling, bounded reads, atomic persistence and honest corruption/key-loss recovery. Do not describe deleting a file as guaranteed forensic erasure. No history, timestamps or encryption material belongs in crash logs.

The source guard permits one exact `UiAutomation.takeScreenshot()` call in the independently reviewed appearance instrumentation file only. The test requires a fresh owned debug AVD and focused Moth window; it captures the application and system bars for visual QA, never a feed. All production/debug source sets, other test files, content reads, gestures/global actions and credential patterns remain checked. Nine isolated guard controls verify the permitted case and eight rejection cases. APK inspection separately checks that instrumentation classes are absent from consumer packages. This exception does not enable the disabled AccessibilityService screenshot capability or authorize arbitrary collection.

## Local server operation

`server/moth_compare.py` is a laboratory service with generated fixtures, strict input and no real-data authorization. Run one worker on loopback with the documented no-access-log/no-proxy-header options. SQLite WAL is not encryption and is used only for optional synthetic local storage. No public TLS termination, cloud secret store, deployment role, retention exception policy, production abuse controls or operations on-call exists. Such infrastructure must not be inferred from a working local HTTP test.

Optional runner dependencies are pinned in `server/requirements-run.txt`; the domain/tests need only Python 3.11+ standard library. Re-run dependency advisories and package provenance review before any deployment, even if these versions built successfully. Maintain current CA verification for any eventual HTTPS client; never disable certificate checks to fix connectivity.

## Incident handling preparation

For a suspected capability failure, stop the affected observation/comparison path first, preserve only minimal approved diagnostic evidence, avoid collecting feed content, and keep local nonaffected tools available. Revoke compromised lab credentials by deleting/resetting their isolated session. Real-service incident obligations, notification timing, accountable contacts and vendor procedures require legal/operational approval before that service exists.

Use a private, verified reporting route for sensitive findings once the maintainer establishes it. Do not put personal session logs, tokens, keys, device identifiers or research participant details in public issues. Do not claim a nonexistent security email or bug-bounty program.

## Release assessment

Engineering tests cover the synthetic API, typed core and selected Android storage/lifecycle/transport boundaries; exact versions and results are in [TESTING.md](TESTING.md). Independent task reviews are recorded separately. Real observation, external overlay security, destructive-I/O/OEM backup recovery, build/OS supply-chain scope, formal real-comparison disclosure, age assurance, regional clearance and behavioral safety remain release gates. No unresolved gate may be converted to a PASS by renaming a debug APK, removing failing tests, or declaring a synthetic result representative of production.
