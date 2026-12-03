# Measurement contracts and validation

## Current status

Moth has a pure Kotlin measurement/session engine, separate Instagram Reels and X feasibility adapters, a manual stopwatch, and privacy-safe synthetic regression tests. **No real feed detector is approved.** The default `DetectorRegistry` is empty. No app version, Android device, OEM, classifier, item count, overlay latency, battery result or timer accuracy has been field-validated by this implementation. A passing synthetic test is not device validation.

The adapters consume explicitly classified structural signals. They do not contain real third-party selector IDs or pretend a package name alone identifies a feed. An Android integration must prove how it obtains the minimal signals on each supported version before registering a real-device approval. Synthetic approvals produce `MeasurementKind.SYNTHETIC` permanently; they cannot contribute qualified feed minutes to real comparisons.

Test source: `core/src/test/kotlin/com/moth/core/`. Run `./gradlew :core:test`. See the implementation ledger and CI for actual execution status; this document does not imply that tests or devices were run merely because their procedures exist.

## Disabled Android integration

The Android source now includes `ObservationContracts`, `StructuralEventMapper`, `MothObservationService` and `ExternalMeasuredBar` in `app/src/main/kotlin/com/moth/app/measurement/`. This is an implemented integration boundary, **not an enabled or device-verified detector**:

- The service's manifest enablement resource is false. Its XML does not request content retrieval, gestures or screenshots; the service clears event subscriptions and flags before checking activation conditions. No permission flow in this build enables observation.
- `BundledObservationProfiles.all` is empty, and the application owner's `currentPermit()` returns null. Both remain closed in every build flavor. Supplying a future profile requires exact package/app/detector/device compatibility, signing-certificate checks, explicit structural class/index contracts and current policy/privacy/security/integration evidence. There are no guessed Instagram or X class/selector entries.
- The mapper accepts a bounded metadata contract and rejects stale events, unknown classes, wrong packages and unsupported layouts. Invalid indexes suppress counting; a separately trusted time-only feed interval may remain available. It does not read content text, descriptions, event source trees, media or screenshots. Synthetic mapper tests exercise those contracts; they do not establish how a real third-party app exposes a reliable feed boundary.
- The service connects monotonic session handling to screen/keyguard, context expiry, interruptions, pause/resume and revocation. Finished sessions and periodic/transition checkpoints cross the application's serialized aggregate-persistence boundary with a permit revision; that boundary must re-check the current permit before accepting a record. No observed interval is reconstructed after restart.
- `ExternalMeasuredBar` accepts only a gated, qualified-feed presentation state. The in-Activity synthetic preview (`FloatingBarWindow`) was removed in MTH-029. The Moth Tester's floating counter is a separate, capture-only, unverified aid ([MOTH_TESTER.md](MOTH_TESTER.md)); it does not enable the external measured bar or authorize real city comparison.

The current bridge's initial positive window event has no verified item index. That unknown initial exposure makes the whole session's count incomplete; later indexes cannot silently restore count completeness. Consequently this bridge cannot currently provide an approved complete Reel/post count, even if a hypothetical profile supplies later indexes. A real counted route requires independently validated initial-item signals and a reviewed integration change. The short positive-context lease may also undercount quiet/autoplay interfaces; actual device evidence must resolve that limitation before activation.

Platform callbacks, OEM behavior, event ordering, background restrictions, external-window accessibility, encrypted checkpoint recovery and third-party compatibility still require Android/device verification. The application has no active monitoring permit or real detector profile with which to perform those trials. Do not treat successful compilation, structural fixtures or preview rendering as a passed measurement or platform-policy gate.

## Distinct metrics

| Kind | Meaning | Count | Comparison eligibility |
|---|---|---|---|
| `MANUAL` | User-started monotonic stopwatch, excluding explicit pauses | Never | Never |
| `APP_TIME` | Separately validated whole-app interactive foreground time | Never | Never |
| `QUALIFIED_FEED` | Interactive dwell in a positively identified, approved feed/version | Observed exposures only if separately validated | Candidate only; consent, region, age, privacy and behavioral gates still apply |
| `SYNTHETIC` | Deliberately generated test input | May exercise count semantics | Synthetic environment only |

`APP_TIME` is a data contract, not a claim that UsageStats measurement has been implemented or verified. A future UsageStats integration requires independent validation and must display **App time**. Unknown intervals are a separate aggregate. They never become measured duration. None of these metrics measures gaze, comprehension, attention, unique content, or whether the session was worthwhile.

## Detector compatibility

`DetectorIdentity` binds feed, package name, app version code, detector version, Android API level and an explicit tested device/OEM profile. A `DetectorApproval` requires a nonempty evidence reference, validity period and exact identity. Real-device approval cannot use the default unspecified device profile. Missing, expired, disabled, mismatched package or changed versions fail closed. Default builds contain no approval entries. The Android integration must derive a sufficiently specific profile for tested OEM/build configurations; a broad marketing device name alone is not evidence of compatibility.

The two adapters are independent:

- Instagram Reels accepts a positively identified paged feed layout. Item exposure counting additionally requires a tested single-page index and dwell threshold.
- X accepts a positively identified variable-height feed for time only. Counting requires a separately approved stable exposure index contract. Pixel movement, average card height and a Reels pager assumption never produce X post counts.

Unknown layouts become `UNKNOWN` and stop feed-duration accumulation. A known feed with a missing or unapproved count index can retain verified feed time, while its complete session count becomes unavailable. An arbitrary hardcoded selector, a hypothetical accessibility index or passing synthetic fixture cannot be entered as real-device evidence.

`StructuralSignal` contains only identity, monotonic milliseconds, local sequence number, explicit surface, layout class, optional structural index and index-domain epoch. It has no text, handles, URLs, media, content fingerprint, screenshot or raw Android event field. Signals and candidate indexes are transient; persisted records contain aggregate session data only.

## Exposure semantics

An exposure means an entry into a supported item position that remains visible for at least the configured validated dwell. The initial engineering proposal is 500 milliseconds; the approval owns this value, and real validation may justify a different documented threshold.

1. The first qualified visible item counts after dwell.
2. Duplicate event sequences and repeated updates for the same visible index do not increment the count.
3. A forward or reverse transition to another position counts after dwell. Revisiting a previously seen item counts again; Moth does not identify unique content.
4. A rapid flick past positions does not infer unseen items. An index jump counts at most the final observed exposure after dwell.
5. Stationary autoplay viewing accumulates feed dwell without incrementing the exposure count.
6. Comments and nested sheets pause feed dwell. Returning to the same already-counted exposure does not count it twice.
7. A missing index, unknown interval, or reset/recycling of the index domain invalidates completeness for that session. Verified prefix counts remain available to diagnostics/storage, but normal presentation must use `visibleExposureCount`, which is null for a partial count.
8. Ads may be included only if their structural behavior is part of a separately validated exposure definition. There is no content-based ad classifier.

The result is not an exact unique-post counter. Presentation must identify the actual validated exposure metric and its uncertainty. Do not render null as zero.

## Session and time semantics

`FeedSessionEngine` uses monotonic milliseconds supplied by the integration. Wall time labels the session; wall-clock changes cannot alter accumulated duration. A structural event closes the preceding interval at its timestamp, then changes state. Callers must deliver ordered signals using a consistent monotonic clock; UI heartbeats must use that same clock and must not get ahead of delayed event timestamps.

States are `READY`, `OBSERVING_FEED`, `PAUSED`, `UNKNOWN`, and `ENDED`. Only `OBSERVING_FEED` accumulates measured feed duration. Only `UNKNOWN` accumulates unknown duration. Comments/nested interfaces and explicit pause accumulate neither. Returning from a pause restarts exposure dwell where appropriate without adding the gap.

An explicit user pause is sticky across incoming feed events. `resume()` is a separate intentional action and returns to `READY`; a fresh supported observation is required before time can accumulate again.

App switch, screen off, lock, permission revocation and incompatible detector changes close the session immediately. An approval's remaining validity is bound to a monotonic lease at session start; even stationary viewing stops when it expires. This conservative implementation deliberately starts a new session after an app switch; the brief's 60-second joining proposal is not implemented. Monotonic clock reversal closes at the last accepted observation. A finished engine ignores later heartbeats/events.

`heartbeat()` may be invoked while the observing service confirms the display and classification remain current; it does not prove the app is still visible. The Android integration owns screen/keyguard, foreground, split-screen ambiguity, service disconnect and process lifecycle signals. Unknown/missing lifecycle observations must fail closed. No timer can reconstruct unobserved process-death gaps.

`checkpoint()` returns a bounded aggregate marked `PROCESS_INTERRUPTED`. Persist periodically and on transitions. Recovery preserves that checkpoint unchanged and creates a new session; it must never restore an active engine and bridge from the old monotonic timestamp to startup. An uncheckpointed tail may be lost. Report this honestly instead of inventing it.

## Manual fallback

`ManualSessionTimer` starts only on an intentional user action and supports pause, resume, checkpoint and finish. It is useful offline without sensitive permissions, account or server. It always produces **Manual time**, no item count, and no city contribution. It is a separate capability, not verified automatic feed measurement.

The app's manual timer runs while Moth is visible and pauses when the app leaves the foreground. User/lifecycle timestamps are captured before serialized persistence work so an I/O delay cannot move the observed pause or finish boundary. History identifies manual provenance and interrupted recovery explicitly. Device timing accuracy and lifecycle behavior remain separate verification gates.

MTH-029 removed the manual timer from the app. `ManualSessionTimer` remains in `core` with its unit tests, and the two paragraphs above describe the timer as it worked in earlier builds.

## Real-device validation protocol — not yet executed

Validation report for this revision: **zero device/feed configurations and zero real-feed scenarios were executed**. There are no measured item-count agreement percentages or duration-error results. Instagram Reels and X remain disabled, with no supported-version or OEM compatibility claim. The synthetic regression results below do not fill these empty measurement fields.

Use synthetic feeds or consenting adult testers. Do not recruit minors or capture private third-party content for test logs. Record aggregate manual references only. Test Instagram Reels and X independently for each proposed version/configuration.

| Field | Required record |
|---|---|
| Hardware | Device model, memory class, OEM/version |
| System | Android release/API, security mode, display/font size, orientation |
| Feed | App version code/name, detector version, measurement definition |
| Scenario | Normal/rapid/reverse scrolling, repeat, autoplay, comments, nested screens, switch, lock, interruption, offline delay, update, multiwindow, permission revoke |
| Reference | Manual exposure tally, stopwatch/recorded aggregate timing, observer notes |
| Result | Detector count, feed time, unknown time, absolute/relative error, confidence and excluded intervals |
| Decision | Pass/fail, failure conditions, supported identity, reviewer/evidence reference |

Provisional mandate release thresholds: at least 95% item-count agreement across defined supported scenarios; duration error at most 2% or two seconds, whichever is greater; no material systematic overcounting; no unsupported data in comparisons. These are engineering proposals, not research findings. The supplied brief also proposes precision/recall and classification criteria; report those diagnostics rather than replacing the mandate threshold silently.

Use separate trials for first item, reversed exposure, repeated index, rapid multi-item jumps, autoplay, comments/share/DM overlays, keyboard/system/secure surfaces, screen off, rotation, multiwindow, app version change, missing events, process kill, revocation and Advanced Protection. A small controlled pass cannot authorize all apps/devices. If validation fails or cannot be performed, keep the affected detector disabled.

## Synthetic regression coverage

Tests cover empty approvals, exact compatibility, expiry/kill switch, synthetic provenance, dwell, first item, duplicates, reverse/revisits, rapid skipped positions, stationary viewing, comments, unknown time, partial count, missing/index-reset signals, lock/revocation/switch, crash checkpoint, version changes and monotonic reversal. Separate tests cover manual timing, recap equivalence boundaries, age/region/consent gates, city-day DST rollover, matching comparison cutoff, stale/sparse/private suppression and synthetic-only tie handling.

The comparison reference statistic has no differential-privacy guarantee. The minimum synthetic cohort of 100 is a test suppression floor, not proof of anonymity. Real comparison remains gated by external approvals independently of engine tests.
