# Moth privacy architecture and assessment

Status: implemented local boundaries plus gated observation/comparison design; no privacy certification. Updated 2026-12-01. Implementation evidence belongs in the implementation ledger and tests; untested controls remain open. Real comparisons are disabled for all ages. The comparison city is read from the time zone setting and is not proof of residence (MTH-033).

## Boundaries

The local Android variant must function without an account, server, or app network permission. The separate lab variant may reach a local synthetic comparison service after an explicit test action. Synthetic data must be labeled at the point of display and must never merge with measured history or imply real participants. Lab configuration is not production eligibility.

Production observation is disabled until both a detector's technical evidence and the applicable age/region permission are established. Under-13 and unknown age/region must not enter monitoring or cloud participation. A manually started awareness timer is not a measured feed session; its label and storage type must preserve this distinction.

The current Android controller records explicitly started **Manual time** only, pauses it when Moth leaves the foreground, and recovers only saved checkpoints after interruption. The floating example uses an activity-owned application panel inside Moth, with an explicit synthetic label. It does not monitor another app or need draw-over-other-apps permission. Feed observation in the diagram below is an architectural contract; no real detector is approved or active.

An inactive Android bridge and external measured-bar controller now exist in source, described in [ANDROID_OBSERVATION.md](ANDROID_OBSERVATION.md). The service component is disabled, its bundled profile list is empty, and the shared application owner has no permit issuer. It cannot subscribe to events or show the external bar in this revision. The application owner is the sole history writer and rejects unavailable or revoked observation permits; an independent review and device validation are still required before any activation.

```mermaid
flowchart TD
  A["Permitted OS metadata"] --> B["Capability and eligibility checks"]
  B -->|"Verified intervals only"| C["Local session engine"]
  B -->|"Unknown or denied"| D["Unavailable state"]
  C --> E["Encrypted local history"]
  C --> F["Overlay and recap"]
  G["Explicit lab action"] --> H["Synthetic fixture client"]
  H --> I["Local synthetic service"]
  I --> J["Labeled lab comparison"]
```

No edge from local personal history to the synthetic service is permitted. Real upload functionality remains a separately gated future activation, even if transport/contracts are implemented and tested.

## Data inventory

| Category | Purpose and location | Collection boundary | Retention / deletion |
|---|---|---|---|
| Structural signals | Pure Kotlin feed-classification fixtures; no active real observation | Exact compatibility identity, surface/layout/index and monotonic time only; no raw event serialization | Transient; never persist raw signals |
| Session aggregates | Local history and recap; currently manual records | Local random record ID, metric kind, start/end, duration, unknown duration, termination reason and optional feed/count fields; no content | Implemented 30-day default, 7/14/30 days or off; explicit wipe; default remains a product hypothesis |
| Unknown interval state | Explain interruptions without fabricating activity | Duration/termination reason only | Local session retention |
| 13-or-older confirmation (MTH-033) | Under-13 restriction and erase | One self-declared yes/no; no age band, DOB, identity document or residence. Bands saved by earlier builds migrate to the 13+ confirmation; residence and city keys are dropped on the next settings write | Local until reset. A 13+ confirmation maps to core `UNKNOWN`, so no band- or region-specific approval can apply and real observation and comparison stay closed. Do not use city/locale/IP/time zone as a substitute for residence |
| Preferences | Theme, tone, locale, selected metrics, activities | Local DataStore; no network token, encryption key, or credential stored there | Until changed/deleted |
| Activity choices and duration assumptions | Personalized equivalents | User-selected local labels and estimates | Until changed/deleted |
| Keystore key and encrypted history | Protect local behavioral records | AES-GCM key in Android Keystore; app-private atomic ciphertext file | Wipe history and remove relevant key; test failure recovery |
| Tester status bar notification (MTH-032, capture build only) | Show the unverified total in the status bar | The total and each watched app's name and count; no content | Ongoing while the counter runs; hidden on the lock screen (`VISIBILITY_SECRET`), not bridged to wearables (`setLocalOnly`). Apps the person has granted notification access can read it |
| Synthetic cohort records | Lab contract verification | Test city derived from the real time zone setting at run time (not stored; sent as the fixture `city_id` to the loopback lab server, which keeps the session up to an hour), fixed simulated adult cohort, generated own minutes/scenario, random scoped credentials; no personal history or configured user age | Client credentials in memory; server session at most one hour or city-day end, hashed deletion tombstone 24 hours |
| Future real comparison record | Disabled design only | Bounded qualified time and reviewed minimal cohort/credential metadata | No collection until approved retention/legal/privacy design |

Do not capture, retain, or transmit feed text, usernames/handles, private messages, URLs, screenshots, images/video, content fingerprints, credentials, raw gestures, advertising IDs, location coordinates, contacts, clipboard, broad app inventories, or notification contents. The absence of calls reading event text does not mean Android can never place content in an OS-delivered object. The implementation must avoid accessing, copying, serializing, or logging those fields.

## Permissions and consent

| Capability | Permitted route | Required user experience | Activation state |
|---|---|---|---|
| Informational/manual tools | No sensitive permission | Clearly labeled manual or informational operation | Available subject to implemented state |
| Feed observation | Approved narrow AccessibilityService | Separate in-app disclosure of accessed data, purpose, storage/sharing, affirmative choice, decline and revocation | Unverified detectors disabled |
| App-time fallback | Usage Access only if implemented/verified | Explain app foreground time is not feed time | Cannot feed comparison |
| Floating bar | Current activity-owned synthetic panel; future external mechanism separately gated | Pause/dismiss/move within Moth; no sensitive permission prompt in this build | External overlay not active; device behavior still unverified |
| Real comparison | Separate consent plus technical/legal/privacy/behavioral evidence | Optional; off by default; no preselected consent or privacy weakening pressure | Disabled for everyone |

Consent to an OS permission is not legal authorization, measurement verification, or agreement to cloud processing. Opting out stops applicable work immediately; it must not require a network response. No prompts ask users to disable Advanced Protection or bypass restricted settings. No automatic input, scrolling, screen capture, or accessibility tool misclassification.

## Local storage controls

Use a versioned encrypted history envelope with authenticated ciphertext, a fresh GCM nonce per write, and a nonexportable Keystore key. Write to an atomic app-private file so interruption cannot silently truncate history. Keep plaintext buffers short-lived. Never recover corruption by presenting made-up data; report recovery state and permit reset. Ensure migration only applies to supported schema versions. Do not promise forensic erasure of flash storage.

`EncryptedHistory`, `HistoryCodec`, `PreferencesRepository` and the serial `MothViewModel` actor implement these local boundaries. The history store uses Android Keystore AES-GCM and AtomicFile in `noBackupFilesDir`; the aggregate codec is bounded, rejects synthetic records and migrates its supported prior version. Retention prunes completed and interrupted records on load, foreground return, export and mutation. A storage-read or erase failure locks further history changes. Selected encryption, deletion, process-replacement and failure cases have executed on Android emulators; the exact revisions and results are recorded in [TESTING.md](TESTING.md). This does not establish backup/OEM behavior or destructive interruption during an actual write.

An independent audit found that the former empty-preferences corruption fallback could reopen surviving history under a looser default retention policy. The correction requires verified settings before history is decrypted: corruption persists a recovery marker, I/O failures remain closed, and missing/empty settings with any existing history artifact are not treated as a first installation. Valid critical age and retention fields are mandatory (residence is no longer read since MTH-033). Default setup is created before history only on an otherwise fresh installation. Normal updates cannot clear the marker. An explicit confirmed reset must erase history/key and then reset preferences before recovery ends. Export is disabled with an explanatory state; a delayed document-picker result is checked again by the controller.

The later [MTH-016 review](reviews/MTH-016.md) found that an ambiguous existence check could classify inaccessible history as absent. Presence, empty-read fallback and deletion confirmation now use strict metadata checks for the base, backup and new files: only `ENOENT` means absent; access and other I/O errors propagate. This prevents missing settings from being replaced by defaults while surviving history is temporarily inaccessible. All five cold-process fault sequences passed on API 30/35/36 at `1f158124` in [run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353): actual denied-parent access, error propagation, no default-policy write, exact permission restoration and a further cold restart were verified. These selected cases do not establish every physical storage/backup failure mode. The Android behavior is documented in [libcore's access implementation](https://android.googlesource.com/platform/libcore/+/8ba441d3cff048d81e24f642dce4d0702b00313b/ojluni/src/main/java/java/io/UnixFileSystem.java) and the [Os.lstat API](https://developer.android.com/reference/android/system/Os#lstat(java.lang.String)).

If a history-off or under-13 request cannot be saved, the controller retains the exact pending restriction and completes that write and erasure before retry can reopen history. A complete inability to persist the restriction and erase data/key cannot provide a cross-process guarantee for a memory-only intent. Such failure remains reported and locked in the surviving process; no successful deletion or durable restriction is claimed. The complete corrected matrix now passes all 142 invocations, including the separate native appearance gate. Final evidence review and artifact replacement are recorded independently; an emulator pass does not close physical-device or expert privacy gates.

Disable Android cloud backup and device-transfer extraction of private records and preferences; inspect merged manifests plus `dataExtractionRules`/backup rules. Device/OEM behavior needs a restore test. User-initiated export, if offered, is an explicit disclosure to a destination the user selects; preview scope, identify plaintext, and never automatically attach it to support requests. Deletion must address ciphertext, temporary files, local preferences that the chosen scope includes, keys, and any separately retained credentials. Do not claim server deletion when only local state was cleared.

## Real-comparison disclosure review — activation blocked

The eventual metric is a versioned, compatible qualified-feed-duration total; item counts and app breakdown remain local. No public profiles, raw sorted distribution, individual histories, arbitrary city filters, exact cohort counts, or public teen ordinal leaderboard. Matching peer and self snapshot cutoffs are mandatory. A server response must describe scope, observation window, freshness, expiry, and suppression reason.

A cohort floor alone cannot make repeated live observations private. Before production, an independent specialist must assess user-level adjacency, contribution bounds, mechanism sensitivity, release schedule, total privacy accounting across snapshots/days/cohorts, private suppression, hierarchy leakage, joins/departures, deletion, collusion, Sybil activity, and side information. Rounded percentiles are not differential privacy. Rotating identifiers and TLS do not establish anonymity. No fixed epsilon or minimum cohort size is represented as proven safe. See [NIST SP 800-226](https://www.nist.gov/publications/guidelines-evaluating-differential-privacy-guarantees) for the review framework.

Cadence must remain live during a session while satisfying a defensible disclosure budget. Fifteen-minute batching is one proposal; reducing releases or changing bands requires product validation and cannot be silently redefined as a weekly reveal. If safe useful live disclosure cannot be established, the real capability stays disabled.

## Threat model and review criteria

| Threat | Required control | Verification / unresolved work |
|---|---|---|
| Malicious app/shoulder surfing | Small legible bar, hide/dismiss, no peer identity; sensitive-context suppression | Real-device overlay/security review open |
| Accidental content capture | Metadata allowlist, no prohibited API calls/tree dumps/crash payloads | Static audit plus synthetic canary and device traffic/log test |
| Lost device/backup disclosure | Keystore encryption, app-private files, backup/transfer exclusion | Corruption/migration/key-loss/restore tests; rooted-device risk remains |
| Eligibility bypass | Separate policy gate; unknown/underage denied; server enforcement before real flow | Synthetic policy tests do not prove real age assurance |
| Rank differencing/probing | No production endpoint active; approved cached limited releases before activation | Formal disclosure assessment open |
| Fake activity/replay | Bound durations, monotonic/idempotent sequence, scoped credentials and server validation | Contract tests; attestation does not prove real scrolling |
| Token/IP linkage | Minimize network data/logs; separate consent evidence | Future provider logs, access controls and retention audit open |
| Deletion race/resurrection | Revoke first, idempotent deletion, bounded tombstones, visible pending status | Future real service test across rollover/backups required |
| Insider access | Least privilege, audited access, no raw behavior exports | No deployed infrastructure; review before deployment |
| Supply-chain leakage | Minimal dependencies, no ad/behavioral analytics SDKs, artifact scanning | Dependency and binary review before release |

## Retention and deletion decisions

Local history's implemented 30-day default is a product hypothesis, not a statutory requirement or validated retention preference. Shorter retention/off applies to writes and reads. Deleting local data invalidates records and the active manual timer; it also attempts synthetic-session cleanup and reports an unconfirmed lab cleanup separately. User-created export files remain wherever the user saved them. An under-13 correction takes effect in memory before fallible cleanup and disables behavioral actions; a failed preference write must not be represented as a successfully persisted correction.

Real-service TTLs in the archived report are proposals only. India Rules 6 and 8 include retention provisions whose scope, phasing, and relationship to Moth's data require legal review; do not promise a universal 26-hour deletion rule. No real comparison data is currently authorized for collection. Approved regional exceptions must be specific, minimal, disclosed, access-restricted, and backed by a legal decision.

## Open privacy gates

1. Independent code and binary inspection confirms prohibited data cannot be persisted/transmitted through implemented paths.
2. Devices establish overlay behavior, event access, encryption/backup, permission withdrawal and no phantom intervals.
3. Qualified privacy review approves any real comparison mechanism and cumulative disclosure budget.
4. Counsel signs jurisdiction/age lawful basis, assurance/consent, retention, rights, transfer and vendor decisions.
5. Youth-safety review and approved staged research support any teen activation.
6. Public privacy notice matches actual release build and platform declarations.

No gate is closed merely by this document or by a synthetic test.

## Current app scope and the Moth Tester (MTH-029)

MTH-029 removed the manual timer, the History, recap and Activities screens, export and the retention choice. Retention stays at the 30-day default, or at the value a user chose in an earlier build; history saved by earlier builds stays until it expires or is deleted. Statements above about export or choosing retention describe earlier revisions. Files exported by earlier builds remain outside Moth's control. The encrypted history store, deletion and the under-13 erase remain.

The owner-directed `capture` build (Moth Tester) keeps unverified reel and Shorts counts in memory only, via `LiveTally` for the Counter tab. It stores nothing and sends nothing. Its service has no content capability and reads only the structural event fields listed in [MOTH_TESTER.md](MOTH_TESTER.md#5-what-it-reads-logs-and-stores).
