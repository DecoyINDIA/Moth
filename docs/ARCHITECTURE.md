# Architecture and decision record

## ADR-001: Small native monorepo

Two Gradle modules: `:core` is a pure Kotlin/JVM domain library, `:app` owns Android and Compose. The optional comparison service is a separate process under `server/`. This isolates measurement tests from Android without making one module per screen.

Data moves from minimal structural signals to a capability-checked detector, then a monotonic session engine, local aggregate persistence, and presentation. Comparison accepts a versioned eligible feed-duration total only. UI actions never manufacture detector approvals.

## ADR-002: Local first, fail closed

Local builds have no internet permission. A separate lab variant may connect to a developer-controlled synthetic service; its application ID, labeling and history remain distinct. No production endpoint, secret, remote approval override, analytics or advertising SDK is bundled.

Unverified Reels and X compatibility entries are disabled. App foreground time and manual time cannot stand in for feed measurement. No real teen monitoring is enabled without jurisdiction-specific clearance. Core gate tests model approvals; test records are not shipped approvals.

## ADR-003: Bounded encrypted local history

Use Android Keystore-backed AES-GCM and an atomic versioned file for a small, bounded session aggregate history. No raw accessibility events are stored. Preferences use DataStore. This avoids a native database dependency and its page-size/key-management burden until relational queries justify it. All history and preferences are excluded from cloud backup and device transfer. Corruption is surfaced; unreadable data is not silently overwritten. Schema migration and delete races need tests.

## ADR-004: Explicit time and provenance

Monotonic elapsed time determines duration. UTC instants and an IANA city zone determine calendar labels and a proposed 04:00 comparison-day boundary. Interruption gaps are never backfilled. Provenance distinguishes manual, app, qualified-feed and synthetic measurements.

## ADR-005: Comparison backend is gated

The planned service must implement authenticated bounded contributions, monotonic updates, fixed snapshots, typed suppression, expiry and deletion. Synthetic cohorts will validate transport and state changes. Real intake and releases remain off until an approved eligibility issuer, measurement route, privacy mechanism and deployment controls exist. A percentile band and a cohort floor are not a privacy guarantee. Exact ranks stay disabled.

## ADR-006: Toolchain selection

Use pinned stable versions checked against official release notes and package metadata on 1 December 2026. Choose a compatible toolchain rather than automatically selecting the newest alpha. `gradle/libs.versions.toml` records selected versions; `docs/RELEASE.md` will record actual resolution and build evidence. Dependency resolution and the first complete build are still in progress.

## State ownership

Compose consumes an immutable presentation state and emits typed actions. Android integration handles permission Settings intents, process/lifecycle events, encrypted persistence, explicit exports and overlay windows. The domain engine is deterministic and UI-independent. All optional network work is canceled when participation ends and never runs merely because the app launched.
