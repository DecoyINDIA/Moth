# Known limitations

**Moth 0.1.0 is an engineering test build, not a production release.** The complete applicable local interface, local manual-awareness tools and synthetic comparison laboratory are implemented. Public-release readiness and M6 remain open. The final corrected controller passed a fresh clean build; [verification.json](evidence/verification.json), [RELEASE.md](RELEASE.md) and the [integrated audit](reviews/INTEGRATED_AUDIT.md) identify the applicable revision and results. Superseded APK hashes are not evidence for that revision.

## Capability inventory

| Capability | Actual status | Practical limit |
|---|---|---|
| Foreground manual timer | Implemented; pure timing contracts tested and source reviewed | User-started time while Moth is visible; pauses on leaving the foreground. It is not feed time, app-usage time, a scroll count, gaze or attention measurement |
| Local history, recaps and activity equivalents | Implemented; codec/grouping/equivalent tests pass | Android lifecycle/storage behavior is not yet executed. Equivalents use editable duration assumptions, not promised outcomes or a judgment that scrolling was wasted |
| Privacy, export and deletion | Implemented with failure notices and fail-closed source paths | Real Keystore, ciphertext/key deletion, document providers, backup/restore, interrupted writes and recovery still need Android tests |
| Reels/X feasibility engines | Implemented against privacy-safe structural fixtures | No actual package/version/device signal contract or accuracy result is approved |
| Android feed observation | Implemented integration boundary; **disabled** | Manifest flag false, bundled approval profiles empty, no active permit issuer; no live feed observation available |
| Whole-app time | Defined metric/storage contract only | A UsageStats collector has not been implemented or validated; no silent fallback to app time |
| External measured bar | Controller implemented; **inactive** | It cannot be presented as a verified bar over Instagram/X; no external-window device evidence |
| In-app floating example | Implemented and explicitly synthetic | Appears only within Moth; sample counts/time are not user activity. Native-window interaction needs device execution |
| Live synthetic comparison | Client/service implemented; backend tests and host HTTP smoke executed | Android-to-service execution unavailable here; generated cohort values are not users, measurement evidence or a privacy-approved rank |
| Exact rank and real comparisons | **Disabled for everyone** | No real admission/aggregation/disclosure implementation is approved; real service routes reject requests |
| Regional wording | 225 draft research rows preserved; explicit preview gated | Six voice packs are not six complete interface translations or native/teen approval |

## Measurement and supported devices

No physical device or supported emulator was available. The APK minimum is API 30/Android 11, target API 36 and compile SDK 37.1. These build settings do not establish compatibility across phones, OS releases, OEM policies or Instagram/X versions. **There is no verified device/feed matrix.**

The pure engine tests forward, reverse, repeated, rapid, autoplay, nested-interface and interruption scenarios using synthetic metadata. They do not show that a third-party application exposes those signals reliably. The inactive Android bridge lacks a verified initial exposure index; a partial session cannot later be shown as a complete count. X also cannot derive post counts from pixel distance or a Reels-style pager assumption. Unverified counts stay unavailable rather than becoming zero or an estimate.

The mandate's proposed count-agreement and duration-error thresholds have not been measured on a device. Manual stopwatch accuracy on Android is also unmeasured. Device/app-specific approval and a documented failure-containment matrix are required before enabling any detector. [MEASUREMENT.md](MEASUREMENT.md) records the metric definitions and test protocol.

## Android execution and visual limits

The completed host verification has 81 passing JVM cases, 34 backend cases and six copy-preservation cases. Twelve Android instrumentation cases compile, but **zero have executed**. The instrumentation package is not a passing device test report.

Twenty-eight real Compose host renders were individually opened by an independent reviewer, with the large-text navigation and RTL punctuation defects corrected. These are rendered viewports, not physical-device screenshots. They do not establish button execution, scrolling, screen-reader focus, touch pass-through, keyboard behavior, animation, native system bars or external windows. Debug-only populated fixtures are labeled synthetic and do not create production history. See [MTH-005](reviews/MTH-005.md).

Remaining Android scenarios include delayed preference/storage writes, document-provider stalls, natural retention expiry, cleanup failure, foreground/background ordering, process death, rotation, key loss, corrupted local records, system/secure dialogs, IME appearance, permission changes, TalkBack and Switch Access. Integrated source review corrected concrete races in these areas; source acceptance does not replace execution. The final build includes INT-07/08; its passing host checks do not close these Android interaction gates.

Lint reports zero errors and 26 warnings in the completed run. Warnings include plural candidates, unused resources/attributes, target/dependency hints, KTX style and native floating-view accessibility/docking concerns. They were not converted into a claim that accessibility or policy review passed.

## Local data and recovery

History stores aggregate session records with Android Keystore AES-GCM; preferences use app-private DataStore. History encoding is bounded to 4 MiB and 10,000 completed records. The simple whole-file rewrite needs device profiling near that limit. Cryptographic source review and a compiled tamper test do not prove device key behavior, secure erasure or recovery on every OEM.

Interrupted sessions retain only the last durable measured prefix. Unobserved process-death gaps are not added, and an uncheckpointed tail may be lost. Daily recaps group by each session's start date in the current device time zone; overnight sessions are not split into exact calendar-day consumption, and changing time zone can change the displayed date grouping.

Turning history off clears saved history and resets the active manual timer. Re-enabling history also begins a new saving boundary, so earlier unsaved time is not recovered into a later saved session. Cleanup/pruning failures lock history against further changes; looser retention or age settings cannot remove a durable restriction before cleanup succeeds. These corrected controller paths remain subject to Android failure-injection testing.

Export writes a user-selected JSON copy of session history. That copy is outside Moth's local deletion and retention controls. Deleting Moth data does not revoke Android permissions or delete exported copies. No account sync, remote backup of personal history, cloud recovery or paid infrastructure is implemented.

## Comparison, privacy and behavioral gates

The product retains live city context during an eligible session. One-tap placement and a 15-minute refresh remain proposals. The laboratory's five-second refresh and short snapshot lifetime are accelerated test values, and no weekly reveal replaces the live concept.

The synthetic statistic uses generated values and a coarse band. Minimum cohort size, rounding, caching and scoped tokens do not establish a defensible real-user disclosure guarantee. Repeated queries, joins/departures, sparse cohorts, day changes, deletions and correlated observations require formal review before real activation. Exact rank stays disabled unless it can be justified safely.

There is no approved age/consent issuer, real-cohort admission system, formal privacy mechanism, completed youth-safety evaluation, regional legal clearance or Play approval. Self-selected city is not GPS or proof of residence. Under-13 configuration provides information only; that route does not certify a worldwide compliance model. No minors were recruited and no human behavioral study was conducted. Moth does not claim that visibility, humor, city context or activity equivalents improve well-being.

Production operations, TLS/public ingress, abuse/Sybil controls, provider retention, incident response and a reviewed real-participation deletion model are outside the loopback lab's verified scope. The host HTTP smoke proves a local service path, not Android cancellation behavior, public-service security, scale or privacy. [COMPARISON.md](COMPARISON.md), [PRIVACY.md](PRIVACY.md) and [COMPLIANCE.md](COMPLIANCE.md) retain these gates.

## Language, performance and dependency limits

The interface is English with locale-aware numeric/date formatting and neutral fallback. All 225 research copy entries remain drafts. Normal runtime rejects them; an explicitly requested eligible playful recap preview is labeled draft. Native language/cultural review, age-specific review, full translations, translated text expansion and real RTL-language testing remain open.

Startup, frame times, memory, battery, thermal behavior, network usage, database-write latency and OEM restrictions are unmeasured on Android. Host build duration and small APK size are not device performance results. Native ZIP/ELF alignment checks are packaging evidence, not actual execution on a 16 KiB page-size device. Provisional budgets and procedures are in [PERFORMANCE.md](PERFORMANCE.md).

The recorded advisory query covers 131 resolved runtime/optional runner packages and returned no known affected packages at that time. It excludes build/test tooling and the OS and cannot prove security or future advisory status. The artifact inventory and bundled notices identify included dependencies; independent vulnerability assessment and continuing maintenance remain necessary.

## Release and ownership boundaries

There is no production signing key, approved public endpoint, paid deployment, store submission or public app/service distribution authorization. Debug signatures do not represent production identity. The unsigned local release artifact exercises R8/resource shrinking only. GitHub source integration and a green local build do not close any disabled capability's gate.

Moth's source-license selection, publishing entity and public policy/support contact details have not been chosen on the owner's behalf. The bundled third-party notices identify dependencies; they do not settle those product ownership and distribution decisions.

Representative device access, qualified privacy/legal/youth-safety/native-language review, ethical authorization for any future teen study, approval for spending/public infrastructure if required, and separate production signing/store submission authorization remain external actions. The [release gate table](RELEASE.md#verification-and-release-gates) and [implementation ledger](IMPLEMENTATION_LEDGER.md) are the resumption points; no unattended continuation is implied.
