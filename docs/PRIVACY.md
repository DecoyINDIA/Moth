# Moth privacy architecture and assessment

Status: engineering design and review checklist; no privacy certification. Updated 2026-12-01. Implementation evidence belongs in the implementation ledger and tests; untested controls remain open. Real comparisons are disabled for all ages. User-selected city is not proof of residence.

## Boundaries

The local Android variant must function without an account, server, or app network permission. The separate lab variant may reach a local synthetic comparison service after an explicit test action. Synthetic data must be labeled at the point of display and must never merge with measured history or imply real participants. Lab configuration is not production eligibility.

Production observation is disabled until both a detector's technical evidence and the applicable age/region permission are established. Under-13 and unknown age/region must not enter monitoring or cloud participation. A manually started awareness timer is not a measured feed session; its label and storage type must preserve this distinction.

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
| OS event metadata | In-memory feed classification prototype | Package, permitted event type/index, monotonic time only; no event serialization | Discard after state transition; never persist raw events |
| Session aggregates | Local history and recap | Measurement kind, verified duration/count where available, detector/version/confidence, local start/end | Default 30 days proposed; configurable shorter/off; explicit wipe |
| Unknown interval state | Explain interruptions without fabricating activity | Duration/termination reason only | Local session retention |
| Age band and residence policy tier | Apply capability restrictions | Coarse choices; no exact DOB or identity document | Local until reset; do not use city/locale/IP as a substitute |
| Preferences | Theme, tone, locale, selected metrics, activities | Local DataStore; no network token, encryption key, or credential stored there | Until changed/deleted |
| Activity choices and duration assumptions | Personalized equivalents | User-selected local labels and estimates | Until changed/deleted |
| Keystore key and encrypted history | Protect local behavioral records | AES-GCM key in Android Keystore; app-private atomic ciphertext file | Wipe history and remove relevant key; test failure recovery |
| Synthetic cohort records | Lab contract verification | Generated fixture identifiers/totals only, visibly synthetic | In-memory/isolated lab store; TTL and reset tests |
| Future real comparison record | Disabled design only | Bounded qualified time and reviewed minimal cohort/credential metadata | No collection until approved retention/legal/privacy design |

Do not capture, retain, or transmit feed text, usernames/handles, private messages, URLs, screenshots, images/video, content fingerprints, credentials, raw gestures, advertising IDs, location coordinates, contacts, clipboard, broad app inventories, or notification contents. The absence of calls reading event text does not mean Android can never place content in an OS-delivered object. The implementation must avoid accessing, copying, serializing, or logging those fields.

## Permissions and consent

| Capability | Permitted route | Required user experience | Activation state |
|---|---|---|---|
| Informational/manual tools | No sensitive permission | Clearly labeled manual or informational operation | Available subject to implemented state |
| Feed observation | Approved narrow AccessibilityService | Separate in-app disclosure of accessed data, purpose, storage/sharing, affirmative choice, decline and revocation | Unverified detectors disabled |
| App-time fallback | Usage Access only if implemented/verified | Explain app foreground time is not feed time | Cannot feed comparison |
| Floating bar | Minimum justified overlay mechanism | Explain pause/dismiss/move; settings link only after informed action | Must respect system/security surfaces |
| Real comparison | Separate consent plus technical/legal/privacy/behavioral evidence | Optional; off by default; no preselected consent or privacy weakening pressure | Disabled for everyone |

Consent to an OS permission is not legal authorization, measurement verification, or agreement to cloud processing. Opting out stops applicable work immediately; it must not require a network response. No prompts ask users to disable Advanced Protection or bypass restricted settings. No automatic input, scrolling, screen capture, or accessibility tool misclassification.

## Local storage controls

Use a versioned encrypted history envelope with authenticated ciphertext, a fresh GCM nonce per write, and a nonexportable Keystore key. Write to an atomic app-private file so interruption cannot silently truncate history. Keep plaintext buffers short-lived. Never recover corruption by presenting made-up data; report recovery state and permit reset. Ensure migration only applies to supported schema versions. Do not promise forensic erasure of flash storage.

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

Local history's proposed 30-day default is a product choice, not a statutory requirement. Shorter retention/off must be respected by writes and reads. Real-service TTLs in the archived report are proposals only. India Rules 6 and 8 include retention provisions whose scope, phasing, and relationship to Moth's data require legal review; do not promise a universal 26-hour deletion rule. No production data is currently authorized for collection. Approved regional exceptions must be specific, minimal, disclosed, access-restricted, and backed by a legal decision.

## Open privacy gates

1. Independent code and binary inspection confirms prohibited data cannot be persisted/transmitted through implemented paths.
2. Devices establish overlay behavior, event access, encryption/backup, permission withdrawal and no phantom intervals.
3. Qualified privacy review approves any real comparison mechanism and cumulative disclosure budget.
4. Counsel signs jurisdiction/age lawful basis, assurance/consent, retention, rights, transfer and vendor decisions.
5. Youth-safety review and approved staged research support any teen activation.
6. Public privacy notice matches actual release build and platform declarations.

No gate is closed merely by this document or by a synthetic test.
