# MTH-008 independent interface/controller correspondence review

Reviewer: `design` agent. Implementer of reviewed client/controller/Activity/overlay: `root`. Date: 2026-12-01.

**Verdict: PASS WITH NON-BLOCKING FINDINGS for the reviewed source scope.** All five recorded source findings are resolved. This is a separate review from `MTH-008.md`. It is not an Android-to-service execution result, device lifecycle test, privacy certification or approval for real comparisons. The reviewer implemented the Compose presentation; checks of its correspondence to root-owned code are cross-checks, not independent approval of the reviewer's own UI. Independent UI review remains with `measurement_core`.

## Findings, corrections and re-review

| ID | Finding | Correction inspected | Result |
|---|---|---|---|
| UX-01 | Stop cancelled the expiry job but left a READY band visible while waiting for HTTP cancellation and scoped deletion. Cleanup could outlast the snapshot. | `stopLab` increments the generation, cancels expiry, and removes status, band, timestamp, cutoff amount and deadline before any suspension. Only then does it cancel/disconnect/join the network task and attempt deletion. | Resolved in source |
| UX-02 | A delayed response replaced the full comparison model and could reset the user's newer synthetic input. | `acceptLabSnapshot` preserves the current `labOwnMinutes`; `labCutoffMinutes` remains the response's independently displayed matching contribution. | Resolved in source |
| UX-03 | An expired response waiting in the command queue could briefly become READY, and an expiry queued behind storage could run late. | The model checks the elapsed deadline when accepting the response. Missing or expired evidence becomes STALE before presentation. A dedicated main-scope expiry coroutine suppresses the snapshot independently of the storage actor, with generation and deadline guards. | Resolved in source |
| UX-04 | The response's Long cutoff minutes were converted to Int without checking the laboratory's 1–720 minute contract. | Strict JSON integer parsing rejects coercion from strings/fractional values. Non-null cutoff and current own minutes must be 1–720; sequences must be positive and below Long.MAX_VALUE before incrementing. The conversion is consequently bounded. | Resolved in source |
| UX-05 | The new bundled-notices loader calls `InputStream.readNBytes(int)`, which requires API 33; the app supports API 30 and no core-library desugaring is configured. | Re-reviewed an ordinary `read(buffer)` loop that checks the 512 KiB cap before writing each chunk. [Android InputStream reference](https://developer.android.com/reference/java/io/InputStream#readNBytes(int)) confirms why the original API was unsuitable. | Resolved in source |

Four pure `LabPresentationTest` cases directly cover preserving newer input, suppression of a response expired at dequeue, missing freshness evidence, and removing the complete snapshot on stop. The reviewer read those tests. Their execution is a separate integrated build result; this document does not infer execution from authored tests.

The re-review also checked every post-suspension state write in the affected controller paths. Preference/history completion copies the then-current state, so a suspension cannot simply restore a pre-expiry comparison model. Direct copies from the captured action state occur before suspension. Generation checks reject queued results from an earlier synthetic session.

## Interface and root callback correspondence

- Every active synthetic control has a root outcome: scenario start, monotonic fixture increase, close-and-restart for a decrease, explicit stop and city change. Leaving the comparison composition dispatches stop. Background visibility, local deletion and entering the under-13 configuration also stop the laboratory. Configuration recreation and queued lifecycle interactions still require runtime checks.
- The lab is a separate build capability. The regular model keeps real comparisons release-gated. A fixed simulated adult cohort is used by the test client; configured age, residence, measured sessions, content and GPS are not passed into its constructor or requests. Synthetic values are visibly identified and never serialized into personal history.
- READY display distinguishes the user's current synthetic input from the contribution included at the snapshot cutoff. The floating example uses the cutoff amount when a live fixture is available, keeping its time and band aligned. Stale, sparse, malformed, offline and error states do not show the previous band.
- The transport uses loopback endpoints, no redirects, bounded request/response bytes and finite connection/read timeouts. Service rejection is an error, while an IO connection failure is offline. Generic error recovery requires a new explicit Run action; no engagement loop or automatic enrolment is introduced.
- Failed scoped cleanup produces a notice that cleanup was not confirmed and the temporary fixture will expire. It does not claim remote deletion succeeded. No personal history is sent by this client.
- Manual time remains explicitly foreground manual time. Start/pause/resume/finish are real controller operations and do not create a feed count or feed-comparison contribution. The under-13 controller rejects those actions even if they are invoked outside the current interface.
- Export opens an Android create-document destination and writes session history. The interface now says “Export my session history,” matching its contents. Local deletion and save-failure notices distinguish failure, partial completion and success; the onboarding snackbar can show a failed preference write.
- No unapproved permission grant is offered for an unavailable detector. The floating example is an in-Activity application panel without special overlay access. It is explicitly not an enabled external-feed bar.
- The About notice reader requests the root-owned bounded local asset loader. Loading, actual text and error/retry are represented separately; under-13 can read this informational content. The loader does not fetch a remote notice.

## Limits and follow-up

Actual Android networking, cancellation during slow IO, background transitions, process death, secure windows, keyboard/rotation effects and repeated rapid user input remain device/instrumentation gates. Source review and static PNGs cannot close them. The generic laboratory error state does not separately identify rate limits, expired credentials and every server rejection; it fails closed and requires an explicit rerun. That is non-blocking for the labeled synthetic lab.

The current broad percentile band is a synthetic engineering fixture, not an established privacy-safe statistic. No real teen comparison, exact rank, behavioral experiment or public service is approved by this review. Measurement, disclosure-risk, regional compliance and behavioral-safety gates remain unchanged.

## Source snapshot reviewed

These hashes identify the reviewed files before task integration. Subsequent edits require proportional follow-up review.

| File | SHA-256 |
|---|---|
| `app/src/main/kotlin/com/moth/app/network/ComparisonLabClient.kt` | `29a9c25500aee6dffd76a9339883ec87b8ccc94dd3c8cc150409f8c8973d1c48` |
| `app/src/main/kotlin/com/moth/app/network/LabPresentation.kt` | `ad488fcde0569c17494d1733df40b4c1d63cc59c4fdf9c2753a9349319391edc` |
| `app/src/main/kotlin/com/moth/app/MothViewModel.kt` | `d0f2579cedbc64e2c696fcfd194562e8b92dccd7e0f20efa9f8dcfd8ab964df5` |
| `app/src/main/kotlin/com/moth/app/MainActivity.kt` | `a5ae2d2797ab07a763cb9c2c52ff580d5807a3bb77c985cc845fa3ff6bc0c40a` |
| `app/src/main/kotlin/com/moth/app/overlay/FloatingBarWindow.kt` | `0a5f516d8535f4e5f00e5cb1ac025ab750aec28a37b4854ea7c07b88e6c220e1` |
