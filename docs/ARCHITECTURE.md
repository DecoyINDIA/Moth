# Architecture and decision record

## ADR-001: Small native monorepo

Two Gradle modules: `:core` is a pure Kotlin/JVM domain library, `:app` owns Android and Compose. The optional comparison service is a separate process under `server/`. This isolates measurement tests from Android without making one module per screen.

Data moves from minimal structural signals to a capability-checked detector, then a monotonic session engine, local aggregate persistence, and presentation. Comparison accepts a versioned eligible feed-duration total only. UI actions never manufacture detector approvals.

## ADR-002: Local first, fail closed

Local builds have no internet permission. A separate lab variant may connect to a developer-controlled synthetic service; its application ID, labeling and history remain distinct. No production endpoint, secret, remote approval override, analytics or advertising SDK is bundled.

Unverified Reels and X compatibility entries are disabled. App foreground time and manual time cannot stand in for feed measurement. No real teen monitoring is enabled without jurisdiction-specific clearance. Core gate tests model approvals; test records are not shipped approvals.

## ADR-003: Bounded encrypted local history

Android Keystore-backed AES-GCM protects an atomic aggregate history file. Schema v3 has completed records and separate manual/observed checkpoints, with v1/v2 migration. It is bounded to 10,000 completed records and 4 MiB encoded bytes. No raw accessibility event is stored. Preferences use DataStore in OS-private storage, without an additional application encryption claim. Both stores are excluded from cloud backup and device transfer. Corruption locks writes; it is not silently replaced with empty history. This avoids a database dependency until measured relational requirements justify one.

Settings must be verified before history is decrypted. A fresh installation durably establishes default settings before creating history. Missing or empty settings alongside any history file, backup or staging artifact require explicit recovery. Presence checks use strict metadata access: only ENOENT establishes absence; an access/I/O failure locks recovery before any default preference write. The same check protects empty-read fallback and erase confirmation. Established stores require valid age, residence and retention fields; a stored `UNKNOWN` choice is distinct from an absent or invalid field. Preferences corruption writes a durable recovery-required marker, which ordinary updates cannot clear. No default age or retention policy is substituted after a read error.

The recovery route hides normal navigation, history, export, timers and comparison controls. A retry may reopen a verified policy after a transient read failure. If a restrictive user change failed to persist, the controller retains that exact pending restriction and retries its write and history erasure before loading anything. Explicit reset erases history and its key first, then replaces preferences in one DataStore transaction. The UI leaves recovery only after both operations succeed. Under-13 preference replacement is likewise one transaction, without an intermediate empty store. These operations use [DataStore's atomic update contract](https://developer.android.com/reference/kotlin/androidx/datastore/core/DataStore) and a [restrictive corruption replacement](https://developer.android.com/reference/kotlin/androidx/datastore/core/handlers/ReplaceFileCorruptionHandler).

There is no durable guarantee for an unpersisted new intent if the process dies while storage rejects both the restrictive write and erasure. The current process remains locked, reports failure and never claims successful deletion; the pending intent itself is in memory until a write succeeds. This physical failure limit must remain visible in release assessments.

## ADR-004: Explicit time and provenance

Monotonic elapsed time determines duration. UTC instants and an IANA city zone determine calendar labels and a proposed 04:00 comparison-day boundary. Interruption gaps are never backfilled. Provenance distinguishes manual, app, qualified-feed and synthetic measurements.

## ADR-005: Comparison backend is gated

The implemented loopback-only ASGI/SQLite service accepts synthetic fixtures, scopes tokens to one record, validates bounded monotonic updates, returns fixed-cutoff snapshots with matching own receipts, and implements suppression, expiry and deletion. Real routes reject unconditionally. The lab Android variant is a separate application ID and never receives personal history as input. Real intake remains off until an approved eligibility issuer, measurement route, privacy mechanism and deployment controls exist. A percentile band and a cohort floor are not a privacy guarantee. Exact ranks stay disabled.

## ADR-006: Toolchain selection

Pinned stable versions were checked against official release notes/package metadata and compiled together. The selected Compose artifacts require compile SDK 37.1; min SDK is 30 and target SDK is 36. The Gradle wrapper has a checked distribution checksum. One worker, no parallel project tasks and a 1536 MiB Gradle heap reproduce the successful constrained build configuration. `gradle/libs.versions.toml`, `docs/DEPENDENCIES.md` and `docs/RELEASE.md` record versions and actual verification. Installation eligibility on API 30+ is not a claim of tested device compatibility.

## State ownership

Compose consumes immutable state and emits typed actions. One application-scoped controller owns the storage actor for Activity and observation service. There is no independent service file writer. Input and lifecycle timestamps are captured before enqueueing; delayed I/O cannot move manual timing boundaries. History-off and history-on transitions reset the timer so erased or unsaved prefixes cannot return. Deletion invalidates in-memory data before storage failure can resurrect it.

MTH-029 removed the manual timer, export, recaps and their screens. Statements here about timers or export describe earlier builds. The store, settings recovery, deletion and under-13 erase are unchanged. The capture build's live counts go through the in-memory `LiveTally` and are never stored.

Automatic retention pruning removes expired records from memory and presentation before attempting persistence. A failure locks further history mutations. While cleanup remains locked, positive retention changes and departure from the restricted under-13 state cannot overwrite the persisted restriction; explicit cleanup can be retried. These boundaries have source review and selected emulator storage-failure evidence. Natural expiry and all five settings fault modes, including denied history metadata and a further cold restart, passed on API 30/35/36 at `1f158124` in [run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353). Destructive interruption during an actual write remains unverified.

Synthetic stop/background intent invalidates response generations, clears comparison presentation and cancels/disconnects transport synchronously. A separate intent revision rejects queued starts, including starts interrupted during awaited credential cleanup. Snapshot expiry changes presentation independently of the persistence queue. Cleanup is serialized; failed remote cleanup is reported as pending and relies on the documented synthetic expiry.

The native observation service and external measured bar are implemented but inactive. An empty exact-version/signer/device registry, a disabled component resource and an absent permit issuer independently prevent observation. The mapper retains no event objects/content; qualified aggregates pass to the shared owner, which rechecks permit revision and profile evidence when persisting. The external bar accepts only qualified measurement frames. The separately labeled in-Activity preview accepts synthetic fixtures and cannot appear over another app.

Permission education reflects these gates and does not solicit unnecessary grants. The Activity reads relevant OS permission state but cannot turn it into detector approval. There is no automatic scroll, gesture injection, content capture, analytics or foreground-time substitution.

## Data flow

```mermaid
flowchart TD
    UI["Compose actions"] --> Owner["Application controller"]
    Owner --> Local["Encrypted aggregates and private preferences"]
    UI --> Lab["Explicit synthetic lab"]
    Lab --> Loopback["Loopback ASGI service"]
    Gate["Disabled observation gates"] --> Mapper["Structural mapper"]
    Mapper --> Core["Qualified session engine"]
    Core --> Owner
    Core --> Bar["Measured external bar"]
```

The lab receives selected fixture parameters, not the local aggregate store. The diagram shows implemented boundaries; it does not imply that the gated observation branch can activate in this revision.
