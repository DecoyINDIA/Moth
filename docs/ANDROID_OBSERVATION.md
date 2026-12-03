# Inactive Android observation bridge

Status: source implementation and synthetic JVM fixtures; **no real detector, accessibility subscription or external overlay is enabled**. This appendix supplements [MEASUREMENT.md](MEASUREMENT.md). It does not supply device accuracy, policy approval or a release decision.

## Implemented boundary

`MothObservationService` connects minimal Android metadata to the existing pure Kotlin Reels/X adapters and session engine. `StructuralEventMapper` accepts bounded package/class names, window ID, scroll indexes and event/receipt uptime. The service also checks the OS sensitive-event flag, interactive display and keyguard state. No source node, view tree, event text, description, message, media, screenshot, gesture, content fingerprint or raw event is retrieved, retained or logged. The event object is not queued or serialized.

The component is guarded by `moth_observation_service_enabled=false`. Its XML omits event types and flags and explicitly denies window-content retrieval, gestures and screenshots; it declares `isAccessibilityTool=false`. On connection the service explicitly clears event subscriptions before checking the gates. Missing approval, owner or permit causes `disableSelf()` before subscription or receiver/heartbeat registration. No manifest switch or preference is sufficient to authorize it.

The bundled profile list is empty. No Instagram/X class names, structural indexes, signer certificates or real approval references have been guessed. Unit-test names and references exist only in test fixtures and are never bundled profiles.

## Activation requirements

A future profile must bind all of the following in a reviewed source change:

- Exact core `DetectorApproval`: feed/package, app version, detector version, Android API, tested build/device profile and validity interval, with real-device evidence.
- Exact tested application signing-certificate SHA-256 set. These are APK provenance checks, not feed-content fingerprints. Version or signer mismatch fails closed.
- A current regional monitoring policy, age band and affirmative monitoring permit. Locale/city does not stand in for residence or legal authorization.
- Specific platform, privacy, security and application-owner integration evidence references. Strings identify reviewed records; their presence alone is not independent approval.
- Tested feed-window and scroll-source classes, explicit excluded comments/nested/unknown classes, layout/index semantics, maximum event delay and maximum context lifetime.
- A single application-owned sink that serializes with history deletion, age changes, consent revocation and retention.

The device profile format used by the bridge is `manufacturer|model|device|build fingerprint`. It uses OS build metadata, not a serial number, advertising identifier or unique device identifier. Targeted package-version/signature queries may require corresponding exact package-visibility declarations in a future enabled manifest; lookup failure remains unavailable. No broad installed-app query is used.

## Event and interruption behavior

A positively classified window event establishes context. A scroll event alone cannot establish or switch a feed window. Unknown classes, a changed window, missing metadata, broad window changes, stale/future/reversed event timing and unrecognized packages stop reliable counting and hide the bar. Comments/nested surfaces pause feed accumulation. App switches, screen off/lock, package replacement/removal/change, service interruption and permission loss finish the session. Configuration changes invalidate context.

The engine uses receipt uptime consistently; event uptime is only a bounded delay/ordering check. Active feed heartbeats run at most once per second. No heartbeat runs while idle, paused or unknown. A profile's short context lifetime bounds stationary observation; expiry transitions to unknown at the lease boundary, rather than extending a stale interval. A fresh supported window is required after invalidation. This conservative bridge can therefore stop during stationary viewing or incomplete window-event delivery; real-device validation must establish usefulness and accuracy before any profile is approved.

Only scroll events supply indexes in this bridge. The initial window event has no verified item index, so a count-capable session may retain partial-count status and hide its count. The bridge never invents the initial item, skipped exposures, unique content or a count from pixel movement. An initial-index contract would require its own justified implementation and validation before a complete live count can be claimed.

## Storage and revocation contract

The Application exposes `ObservationOwnerProvider`. The owner provides `currentPermit()`, a required permit-invalidation listener registration, `offerFinishedSession(record, permitRevision)` and `offerCheckpoint(record, permitRevision)`. The service has no database, preferences or history-file writer. Only aggregate records reach the owner; raw Android events and metadata never do.

The owner must re-check the permit revision inside its serialized persistence action and reject any revoked, deleted, expired, incompatible or nonqualified record. A revocation callback stops subscriptions and hides the external bar; every event/heartbeat separately checks current authorization. A missing owner, null permit, listener-registration failure or rejected sink never falls back to another writer. The current owner has no approved permit issuer, so this source wiring does not activate observation.

The bridge offers bounded aggregate checkpoints at most once per 30 seconds during active heartbeats, plus actual pause/context transitions. Repeated identical checkpoints are deduplicated. An enqueue acknowledgment is not a durability guarantee. The single application owner stores observed and manual checkpoints separately in the encrypted snapshot; startup recovery closes saved prefixes as interrupted without reconstructing time or items. Up to the unsaved tail can be lost on process death. Schema migration, revocation/write races and device recovery must pass their separate review and execution gates before external observation is enabled.

## External floating controller

`ExternalMeasuredBar` uses `TYPE_ACCESSIBILITY_OVERLAY` only from a connected, authorized service. `MeasuredOverlayState` rejects manual, app-time and synthetic values, invalid eligibility, unknown/ended state and expired context. It displays only available measured duration/exposures; there is no real city-comparison injection path.

The bar uses a wrap-content, nonfocusable, nontouch-modal window. The owner supplies typed time/count visibility and initial left/right docking preferences; the bar hides if no selected metric is available. Expanded controls act on pause, resume, hide-and-stop and open Moth. Dragging and explicit accessibility move actions reposition within system-bar/cutout bounds. The controller hides on keyboard insets, insufficient safe space, unknown context and failed window operations. A one-shot expiry removes stale display even when session heartbeats have stopped. Resume waits for fresh supported context instead of continuing a cached index.

These are implemented source controls, not a claim that every keyboard, system dialog, protected surface, OEM or layout is handled correctly. There is no current cross-app user experience because the service remains disabled. Touch pass-through, obstruction, large text, RTL, TalkBack, orientation, multiwindow, background restrictions, battery and memory need real Android validation.

## Verification

`StructuralEventMapperTest` covers empty/synthetic activation denial, age/region/consent/expiry, positive-window requirements, unknown/comments/other-app handling, stale/future/reversed event metadata, window changes, index bounds, separate X semantics, domain resets, explicit interruptions, partial-count integrity and external-frame suppression. Execution totals and compiler/lint results belong in the final task evidence. Android callback, permission, signer/version, receiver, revocation timing and WindowManager behavior are not proven by those JVM tests.

Independent review of this new implementation must be performed by another agent. The earlier `reviews/MTH-006.md` was a review of the separate in-app synthetic preview and does not review this code.

## Platform references

Checked 2026-12-01 against official Android documentation:

- [AccessibilityService lifecycle, configuration and disableSelf](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService).
- [AccessibilityServiceInfo metadata and content/gesture capabilities](https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo).
- [AccessibilityEvent metadata and API 34 sensitive-event flag](https://developer.android.com/reference/android/view/accessibility/AccessibilityEvent).
- [WindowManager accessibility overlay type](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#TYPE_ACCESSIBILITY_OVERLAY).

These API references establish available mechanisms, not Google Play approval for Moth's intended use. The separate platform/privacy/legal and real-device gates remain mandatory.

## Moth Tester (capture build)

The owner-directed `capture` build enables an accessibility service for a local, unverified reel and Shorts tally. It is not an approved detector profile. `BundledObservationProfiles` stays empty and the gates above are unchanged. Its reads, logs, guards and evidence are in [MOTH_TESTER.md](MOTH_TESTER.md).
