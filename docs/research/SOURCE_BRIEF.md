# Archived research source: PulseBar codename

This is the supplied combined research brief, preserved for provenance. **MOTH-MASTER-001 v2.0 and the user's explicit corrections take precedence.** The product is Moth. One-tap placement and the 15-minute refresh are hypotheses; city comparisons remain live during active sessions when eligible. This archive contains proposals and outdated instructions; it does not authorize activation or establish achieved results. See [../RESEARCH.md](../RESEARCH.md) for reconciled decisions.

Publication review: no private participant records, credentials, signing material, or confidential business contacts were found. Direct public social-post URLs/account identifiers in evidence row B8 were removed because they are unnecessary for implementation and the authors' ages are unknown. No empirical findings were removed. No claim is made that every underlying publication was independently audited.

Source attachment SHA-256: `24f2e206c5ce0c4c77cb8fb27f57026cc3b18edd5ed5d86a7c920698902d0bcc`. Import date: 2026-12-01. The original attachment remains unchanged.

---

# PulseBar — Consolidated product, research and engineering mandate

**Document:** PULSEBAR-MASTER-002 | **Revision:** 2.0 | **Research cut-off:** 1 December 2026 | **Status:** Developer-ready proposed specification; implementation, field validation, independent expert review and distribution approvals pending.

**Working codename only:** PulseBar (from Gemini's brief); not a final brand or a trademark clearance. This single document supersedes conflicting instructions in both earlier research briefs. No app has been built. All unmeasured engineering limits, study thresholds, rollout choices and copy are proposed requirements, not achieved results.

## 0. Executive decision and mandate to Codex

Build one worldwide native Android digital well-being companion, not a collection of country-specific applications. Its distinctive interaction is a tiny, movable, non-blocking live bar over supported social feeds. It truthfully displays elapsed feed time and a validated count of observed item exposures where possible. A private, near-real-time local comparison remains available one tap away when eligibility, measurement, privacy and behavioral safety have been demonstrated. After an intentional exit, the user may see a short recap and personally selected alternative activities. The product is teen-first, with separate design and research for ages 13–15 and 16–17; ages 18–24 are the adult comparison and first experimental population. No parental surveillance dashboard, medical claims, advertising, public minor profiles or competitive scrolling incentives.

**Principle:** make time visible, preserve choice, and let the user leave. Do not maximize time inside PulseBar or the underlying feed. A meaningful social session is not a failure. Never treat the proposed humorous “I'm cooked” realization as a proven intervention.

**Release scope:** Phase 0 dual measurement/permission feasibility; Phase 1 local-only overlay, recaps, choices and privacy; Phase 2 approved content and experience; Phase 3 restricted adult live comparison prototype; Phase 4 staged eligible teen validation; Phase 5 production rollout by capability and jurisdiction. City comparison is the differentiator, not a prerequisite for releasing an independently useful local MVP. If neither measurement route is feasible or permissible, ship a manual/OS-supported awareness utility or do not launch that capability. No simulated ranks in a real product.

**Agent responsibility:** architecture, Android engineering, product design, security, data minimization, accessibility, localization, test harnesses, deployment and reproducible release artifacts. Work through gates; report blockers with evidence instead of inventing approvals or bypassing permissions. Obtain genuinely independent code/security, youth-safety and legal reviews from separately assigned reviewers before release. Do not claim a subagent was run merely because a second pass or test suite was executed. No production rollout solely because automated tests pass.

## 1. Comparative research audit and resolutions

### Sources and method

- **G:** Gemini's supplied *Teen Digital Well-Being App.pdf*, 60 PDF pages, titled *Developer-Ready Product, Behavioral, and Android Architecture Brief: A Worldwide, Teen-First Ambient Scroll Companion*. Reviewed all pages, including 200 proposed copy entries (pp. 6–31), UI and Android (pp. 31–36), ranking/privacy/compliance (pp. 37–42), mechanics (pp. 42–46), release and studies (pp. 47–55), and bibliography (pp. 55–60). Page numbers here refer to the PDF page order, not a printed footer. Some table cells and citations have PDF extraction artifacts; substantive sections were read using the extracted text and supplied page renderings.
- **C:** ChatGPT's earlier *DIGITAL-WELLBEING-001*, delivered 1 December 2026, plus its 160 tagged candidate lines. Compared against the original handoff and its requirements.
- **V:** Targeted external verification of critical claims using official Android/Play sources, published behavioral research and privacy guidance (section 12). This is not an exhaustive source-by-source verification of Gemini's 134 bibliography entries. Native language authenticity, all market sizes and all current regional law details remain unvalidated.
- **Review limitation:** no separate model/subagent invocation capability was available in this session. A second-pass adversarial review and programmatic document/copy validation are not independent model or human approval. The independent verification assignment in section 13 remains open.

### Overall verdict

Gemini is materially stronger in its detailed technical spike, adapter coverage, compact interaction design, localization breadth, policy awareness and operational test plan. ChatGPT's earlier version is stronger in measurement skepticism, limiting cloud fields, cautious copy triggers, distinction between app time and feed dwell, deletion design, and treating safety and legal approval as release gates. Neither should be handed directly to a developer without resolving contradictions.

| Topic | Gemini | Earlier ChatGPT | Final decision |
|---|---|---|---|
| Platform scope | Reels, Shorts, TikTok; X gated | Reels and X first | Reels first; Shorts next; TikTok where available; X last, time-only unless proven |
| Target SDK | API 36 mandatory Aug 31 2026 | Recheck target at release | API 36+ for Play phone submissions, confirmed [V1]; recheck before each release |
| Minimum OS | API 26 | API 30 | API 30 initial supported floor; test older support later; document lost reach |
| Counting | Container IDs, index transition, >500 ms dwell; ≤10% error | Strict 95% precision/recall, low MAE | Keep structural-only approach and stricter tests; label count exposures, not distinct posts |
| Overlay | 112 × 32dp pill, 6s auto-collapse, colored cap, direct Home action | 32–40dp visual bar, 48dp touch, neutral | Compact flexible width, 48dp hit area; user-controlled close; no countdown or warning color escalation; explicit Home action conditional |
| Rank placement | One tap away; adult-only in-bar experiment | One tap away; visible teen arm proposed | Adult placement study first; no visible teen arm unless separate evidence/ethics gate, not roadmap default |
| Daily reset | 04:00 local | Midnight | 04:00 local comparison-day reset; dashboard calendar day separate and clearly labeled |
| Rank cadence | 15 min cached | 5 min, stale at 10 | 15 min batch candidate, no live rank animation, stale at 30 min; change only after privacy/behavior review |
| Rank population | k≥100, 5-point bands, ε=.3 | k≥100, 10-point bands | 100 floor; 10-point bands; formal user-level privacy budget and attack audit, no predeclared safe ε |
| Sparse fallback | City→state→country→global | Compatible broader cohorts | City→compatible state→compatible country; suppress otherwise; no global mixed-time/mixed-age sample |
| Server payload | Minutes, items, confidence, token | Qualified time only, scoped deletion | One bounded daily feed-duration bucket + necessary cohort/eligibility fields; never item counts or app breakdown |
| India minors | Local-only + potential adult median read-only | Both monitoring and ranking gated | No child tracking or comparison without written legal clearance; no adult benchmark for a teen |
| Tone defaults | Playful by default 16+ | Plain for all, optional roast 16+ | Plain for all initially; playful choice; roast initially adults, 16–17 only after separate review |
| Copy | 200, high slang density and count/rank triggers | 160 more restrained | 225 tagged draft lines; global 100; 25 each Hinglish, pt-BR, Taglish, UK English and es-MX research pack; no automatic copy for high rank/count |
| Activities | Off-ramp, resets, QR buddies, adaptive nudges, cosmetics | Time exchange, micro quests, cosmetics, friend sharing, finite puzzle | Adopt useful off-ramps and adjustable check-ins; QR/mini-games not MVP; no sharing of usage metrics for minors |
| Study | Adult N≥300, teen N≥120; some bundled arms | Power calculation, more sensitive stop thresholds | Separate causal factors, power analysis, stop on serious signals; no fixed sample-size proof |
| Security | Play Integrity, token rotation, encrypted SQLite | Privacy boundaries and deletion credential | Adopt conditional attestation and encrypted local store, explicitly test backup, metadata, revocation and cross-day linkage |

### Material corrections before implementation

1. **Privacy is not certified by k=100 and ε=.3.** G pp. 37–39 and 49 rely on a Jan 17 2026 simulation preprint [V6], not a proof for repeated live child telemetry. At 15-minute releases, 96 snapshots/day each with ε=.3 could have a basic sequential composition upper bound of ε=28.8 per day for one repeatedly contributing individual, before hierarchy or cross-day releases. Actual accounting depends on the defined adjacency, mechanism and contributions. A Greenwald–Khanna approximation alone is not DP; adding noise arbitrarily to quantiles is not sufficient. Do not claim anonymity, zero re-identification or a guaranteed privacy–utility frontier. Suppress ranking until a qualified reviewer validates a concrete mechanism, sensitivity, contribution bounds, budget, release schedule, thresholds and attacks. [V7]
2. **Rotating IDs do not guarantee unlinkability.** IP addresses traverse network infrastructure; attestation, time patterns, city, deletion handles, consent records and logs can enable linkage. G p. 39's statement that backend linkage is impossible is overbroad. Separate control/consent from ranking, minimize edge logs, test linkability and provide secure deletion even across rollover. No client-supplied age or city is proof of real residence.
3. **Read-only still needs legal clearance.** G pp. 38–40, 47 and 49 propose an Indian teen read-only benchmark. Local observation may still constitute processing/tracking; requesting city data discloses metadata; adult benchmarks are inappropriate for minors. India's Section 9 has tracking/behavioral-monitoring restrictions with applicable statutory exceptions and phased commencement. Neither parental consent nor on-device design alone resolves applicability. Default deny affected capabilities; review specific exemptions. [V9]
4. **Android permission paradox:** accessing structural `AccessibilityNodeInfo` IDs may require window-content retrieval capability; G's zero-text promise does not make this capability harmless. An event may contain text even if not read. The application must not inspect, cache or transmit content; do not claim no content can ever reach OS-delivered objects or process memory. Begin event-only; approve the smallest structural retrieval separately if essential, disclose what is accessed, and statically and dynamically prohibit reading or serializing content. [V2,V3]
5. **No universal item-count algorithm.** G p. 35's changing pager index can be absent, reused, reset, or unrelated to a visible exposure; 250 ms coalescing can discard valid transitions. A 500 ms dwell gate is an initial definition to validate, not a universal truth. A 10-minute dwell cap silently undercounts legitimate viewing if used as a timer. Separate dwell/time from count and use explicit uncertain intervals; do not pretend to measure attention. X pixels or average card heights cannot reliably yield posts. [V2]
6. **Do not defeat system protections.** G pp. 33–36 correctly flags Advanced Protection; Google's 2026 security announcement confirms Android 17 removes accessibility access for non-accessibility tools when Advanced Protection is active [V4]. Never mislabel PulseBar, solicit disabling protection, force battery exemptions, use full-screen touch interception or auto-relaunch after revocation. A low-RAM device is not a universal proof that overlay permission is unavailable. Test actual capabilities.
7. **Age API and Play approval are conditional.** G's 11 December 2026 age-signal expansion is future relative to this brief; API is beta and responses/availability vary [V5]. No guaranteed global verification. Closed-track acceptance, video and declarations are important but not permission to promise future production approval. Do not initialize optional integrity/rank SDKs at app launch when comparison is off. Google Play's automation rules distinguish autonomous decision-making from deterministic scripts; our product restricts itself more tightly [V3].
8. **Integrity is not a truth oracle.** Valid Play Integrity requestHash binds a request to an app/device verdict; it cannot prove gaze, honest scrolling, age or that one human corresponds to one device. G's universal 12 items/minute rejection risks excluding legitimate fast scrolling and is irrelevant when items are not uploaded. Use bounded elapsed time, authenticated monotonic updates and review anomalies rather than assuming all fast scrolling is fraud. [V8]
9. **Behavioral evidence is extrapolated.** The 2007 energy-norm study does not establish that approval cues prevent teen rank chasing. The 2023 one sec app-opening intervention is not an overlay or city-rank RCT. Its reported combined opening reduction is not a reduction in feed minutes; do not add percentages incorrectly or claim proven off-ramp efficacy. 2018 adolescent respect research supports respectful design, not a ranking endorsement. Short eye or breathing breaks are optional comfort activities, not validated 45-second clinical protocols. [B1–B4]
10. **Copy and experiment inconsistencies.** G001–G100 and regional drafts contain lines implying citywide knowledge, sleep state, feed content, memory, superiority or score competition (examples G035/G037/G047/G055/G058/G060/G065/G078, IN03/IN15, BR12/BR15, PH09/PH15, GB15). Retire those triggers or rewrite; no praise for being lower than others, no invented proportions, no inferred sleep loss or recall. G's adult arm bundles rank display and public board, confounding causal attribution. G's fixed N, 90-second usage goal, 15MB APK and 60MB RSS are proposals, not validated pass marks. Replace with staged gates and documented performance budgets.
11. **Research and citation hygiene.** G includes recent glossaries, public forums, market estimates and 2026 dictionary picks. These are useful leads, but a dictionary title, influencer phrase or country-level Android share does not establish teen preference. Do not hardcode purported market numbers, unverified exact slang dates, legal penalty figures or secondary commentary as validated facts. Preserve useful evidence and direct official links; log source status and refresh dates in research notes.

## 2. Product behavior and audience

### User jobs

- During an unplanned feed session: notice elapsed time and actual activity without stopping entertainment forcibly.
- During an intentional session: choose to continue, hide the bar, snooze, or change a goal without penalty.
- On exit: understand the session and see a personally meaningful alternative, optionally start it.
- When curious about local context: inspect a current, clearly labeled private comparison, never see names or a competition.
- At any time: know what is being observed; pause, revoke, export or delete; use local mode without an account.

| Cohort | Default | Optional after approval | Prohibited |
|---|---|---|---|
| Under 13 | Neutral unsupported exit; no monitoring or cloud account | Only a separately designed lawful product, outside scope | Upselling age change or collecting unnecessary data |
| Unknown age/residency | Unrestricted informational manual tools only; no tracking/cloud until allowed | Neutral re-check of eligibility | Assume adult |
| 13–15 | Plain; private local use only where cleared | Playful, optional activities; private band only after separate study and legal review | Roast at initial release, exact rank, board, public discovery |
| 16–17 | Plain; private local use only where cleared | Playful; private band after staged approvals; gentle opt-in roast only after distinct safety review | Exact rank, board, public profiles |
| 18–24 | Plain with selectable playful | Optional roast; private rank experiments | High-scroll rewards; production nickname board in MVP |
| 25+ | Adult local features | Same eligibility/safety constraints, separate from 18–24 research where needed | Mixing adult samples with minors |

Age and region gates are not inferred from device locale, behavior, selected city or IP. Store minimal approved coarse tier; do not retain exact date of birth or identity documents unless law requires a separately reviewed path. Use Play Age Signals only in scope, for compliance and not analytics; resolve missing, contradictory, revoked, supervised or restricted responses conservatively. Under-13 exit contains no request to self-declare older. No minor tracking until allowed in their legal region. A locale pack never determines legal jurisdiction.

### Behavioral evidence and product hypotheses

Pew (US, 2025–26) documents widespread teen social use, including social connection and entertainment. Do not generalize to all countries or assume all scrolling is negative. Yeager, Dahl and Dweck (2018) support respect/autonomy; Schultz et al. (2007) warn of social-norm boomerang; Grüning et al. (2023) show timely self-nudging can alter opening behavior. CHI 2022/2025 research on dissociation/context motivates unobtrusive cues, not constant interruptions. All are related evidence; none proves this overlay, ranking, roast or teen efficacy. Opportunity-cost prompts, private identity, local slang and 15-minute comparison are hypotheses. Preserve separate control arms so a funny UI cannot mask harmful ranking.

## 3. UX, screens and design system

### Visual concept

Ambient gaming HUD meets a premium Android utility: charcoal/off-white neutrals, restrained lime or muted violet accent chosen by user, clean tabular digits, short non-celebratory transitions, no red high-use danger status, no flashing metrics, no loot-box or parental-control aesthetic. Use Material 3 accessibility primitives where useful; design original assets and interactions, not copies of Roblox/Snapchat. System fonts initially, optional bundled licensed type after accessibility testing. Support RTL, localized units, dynamic text, TalkBack, high contrast, 200% text scaling, reduced motion, dark/light and small screens. Color is never the only confidence signal. Touch targets ≥48dp (visual pill ~32–40dp; increase visible size when necessary so hit area does not obstruct feed controls). Use adaptive layout, not a hardcoded 112dp width, at large font or long locale text.

```text
S0 eligibility -> S1 voice & optional goal/activities -> S2 separate access disclosures
                 -> system settings -> capability test -> S3 home
S3 home -> S4 privacy/settings -> optional eligible City Pulse opt-in and city picker
Supported feed -> O1 collapsed -> tap O2 expanded -> collapse/hide/snooze/pause
                                           -> explicit Leave feed (conditional)
Session end -> save silently -> optional notification / next open -> S5 recap
S5 -> choose swap -> S6 optional off-screen timer -> done, no auto-next
Revocation / unknown context / screen off -> hide, stop eligible measurement, safe fallback
```

| ID | Required screen and states |
|---|---|
| S0 | Neutral age bands, residence region, child/unknown restrictions, equal actions; initial informational experience without granting permissions. Explain if a feature cannot be offered in the region. |
| S1 | Select global/local voice; plain default, preview playful/eligible roast; pick 2–3 optional activities, editable duration, optional session check-in. Skip works. |
| S2 | Explain app time vs feed counter; separate accessibility/Usage Access/overlay disclosures and choices; decline leads to manual or allowed time-only. Test overlay, explain permissions and how to revoke. No guilt or repeated nags. |
| S3 | Local dashboard: distinguish app-use and qualified feed time; last recap, selected activity, pause/off, settings. No endless cards. |
| O1 | `~42 Reels · 18m` (example, label reflects confidence); or `18m in app`. No city or rank by default. Drag/dock on safe edge, dismiss for session; count & time neutral, no celebration. |
| O2 | Expanded card: session time, estimated/validated exposure count, metric explanation, optional current private City Pulse, user-chosen pause/hide/snooze and Leave feed. City and rank hidden until intentional tap. Collapse manually or on underlying context change; don't auto-collapse while reading or using accessibility navigation. |
| S5 | Recap after meaningful session (proposed ≥5 minutes, configurable), never forcibly launch over another app. Show qualified time or app time label, count if reliable, chosen activities and “Was this useful?” optional feedback. User can intentionally mark session useful. No moralizing. |
| S6 | Choose a brief activity or start finite timer. Stop/skip anytime; no clinical or verified completion claims. No background mic/camera/sensors. |
| S4 | Privacy inspector: locally stored categories, last optional upload payload preview, actual freshness/status, scope and retention, consent/age tier, ranking toggle, city, mode, permissions, delete/export. Explain no network ranking upload in local-only mode, distinguish platform service traffic if applicable. |

**Wireframes (illustrative, no live data):**

```text
ONBOARDING                       OVERLAY (collapsed)
+------------------------+       +------------------------+
| Your time. Your call.  |       |  [~42 Reels | 18m v]   |
| Choose your voice      |       |                        |
| Plain / Playful        |       |  underlying video      |
| Pick a break (optional)|       |  (no content accessed  |
| Continue      Skip     |       |   by this illustration)|
+------------------------+       +------------------------+
EXPANDED                         RECAP
+------------------------+       +------------------------+
| 18m verified feed time |       | Session recap          |
| ~42 observed exposures |       | 18 minutes             |
| City Pulse (if allowed)|       | How did it feel?       |
| 70–80th percentile*    |       | Could fit: short walk  |
| [Pause] [Hide] [Leave] |       | [Choose] [Done]        |
+------------------------+       +------------------------+
* Illustrative band among eligible opted-in participants, last updated [time].
```

**Off-ramp:** Primary button “Leave feed” may invoke a user-initiated Home action only if the approved service, policy and device support it; require an explicit tap, no automatic gesture/click/navigation. Otherwise guide the user to system Home or close/hide. Save recap and offer a notification or next foreground access. Do not force-open the app, lock device, close third-party processes, modify other apps, or interfere with system security UI. No repeated nudge when user snoozes; a threshold is selected by the user and triggers at most once per session. Show humor only on that check-in or user-requested recap, never each count, rank change or time escalation.

## 4. Android architecture and Phase 0 engineering

### Stack and modularity

Kotlin + Jetpack Compose for app UI, small native Android View for overlay; coroutines/Flow, Room/SQLite WAL (WAL alone is not encryption), DataStore, Android Keystore, standard Jetpack lifecycle, structured local tests. Target API 36 or newer per current Play rules; initial minSdk 30; current stable build toolchain. Test 16KB page-size devices and native dependency alignment [V1]. No unnecessary Rust/NDK core. Optional service backend Rust/Axum + PostgreSQL, TLS, scheduler for bounded snapshot release, encrypted storage. Use no third-party behavioral analytics, ad SDKs or cross-app content SDKs. Local mode must run with no app network access required. Separate modules and builds for local-only, adult experimental and approved release configurations.

```text
:app  :core:policy  :core:measurement  :core:sessions  :core:storage
:core:localization  :core:privacy  :feature:overlay  :feature:onboarding
:feature:recap  :feature:activities  :feature:settings  :feature:comparison
:adapters:instagram  :adapters:youtube  :adapters:tiktok  :adapters:x
server/rank-api  server/snapshot-worker  server/eligibility
spec/  content/  research/  tests/  evidence/
```

### Metric contracts

| Metric | Meaning | Eligibility |
|---|---|---|
| `app_foreground_seconds` | Observed foreground interactive app dwell; UsageStats events + screen/keyguard state. Not feed-specific. | Local; not rank eligible |
| `qualified_feed_seconds` | Monotonic elapsed interactive dwell during positively identified supported feed, including stationary video watching. No gaze/attention claim. | Rank only if classification & time quality validated and lawful |
| `exposure_count` | Confirmed/estimated transitions into an item that becomes visible for a tested minimum dwell. First eligible item counts once; revisits count again. No unique item identity, no content fingerprinting. | Local only; no rank uploads |
| `unknown_seconds` | Intervals of unreliable classification, service loss, multi-window ambiguity or process death. | Never converted to feed duration |

Counting modes: `VALIDATED_ESTIMATE` (show explicitly named exposures; use `~` until exact semantics demonstrated), `APPROXIMATE` (only if independently validated for stated tolerance; never pretend pixels=posts), `FEED_TIME_ONLY` (feed identified but count unreliable), `APP_TIME_ONLY` (Usage Access only; clearly app-level), `UNAVAILABLE` (no permission, tracking paused or no reliable data; no false zero). City comparison eligibility depends on validated **feed time**, not item-count availability; an app-time-only fallback is never eligible. A verified feed timer can remain rank eligible if its count adapter fails. Show label in expanded and recap; provide compact indicator and accessible description in collapsed state.

### Permissions and technical constraints

| Function | Mechanism | Rules |
|---|---|---|
| App time | `UsageStatsManager`, `PACKAGE_USAGE_STATS` via user-granted Settings | App foreground only, screen/keyguard exclusion; missing events or multi-window ambiguity fail closed. Do not infer Reels from Instagram package. |
| Feed detection/count | `AccessibilityService`, `TYPE_VIEW_SCROLLED`, structural package/view/class/indices | Non-accessibility tool, `isAccessibilityTool=false`. Minimum event types and enabled packages. Start without window retrieval; if necessary separately approve narrowly bounded structural access. No content extraction. |
| Overlay | `TYPE_ACCESSIBILITY_OVERLAY` if approved service connected; otherwise separately justified `SYSTEM_ALERT_WINDOW` / `TYPE_APPLICATION_OVERLAY` | Request minimum access, not both automatically. Respect hidden overlays, Android obscured/untrusted touch and secure screens. No full-screen intercept. Check actual opacity/security rules, never bypass. |
| Foreground lifecycle | Appropriate FGS type, notification, explicit start, background-start restrictions | `specialUse` only if valid and reviewed. No permanent needless polling, auto-restart loops, wake locks or forced battery optimization exemptions. |
| Age eligibility | Current supported Play Age Signals where applicable | Beta, variable response/verification; use only for compliance and according to terms. No age analytics. |
| Networking | Optional ranking and explicit signed content update paths | No app telemetry in local-only mode; separate explicit update operation. Do not warm optional Integrity until eligible consent. |

Explicitly forbid GPS, contacts, microphone, photos/media, SMS, notification reading, screen capture, OCR, MediaProjection, input injection, key logging, broad package inventory, clipboard access, advertising IDs, third-party identity or data harvesting. Do not request touch exploration, screenshot capability, gesture capability or window access unless strictly required and approved; gesture and screenshot capabilities prohibited in this product. No `getText()`, event text, `getContentDescription()`, tree dumps, serialization or logging of third-party nodes in production. Source node retrieval can expose sensitive data even without calling text methods: restrict package and structural access, discard references immediately, audit dependencies and crash logs. No automated accessibility actions except a narrowly approved explicit user tap for Home.

Use bounded structural selector rules per app/package + version range; signed declarative bundles only if permitted by Play, no remotely executable code, arbitrary selectors, broad scans, content fields, privilege expansion, or runtime policy downgrade. Initially bundle tested adapters; support emergency disable, version rollback and re-validation. On mismatch, unknown app version or permissions lost, remove count and/or feed eligibility. Do not ship actual selector IDs from Gemini without verifying them on target builds. AAPM or other restrictions: detect service disconnect/capability loss and downgrade within tested bound; never prompt users to weaken protection.

### Adapter order and state machine

1. Instagram Reels: highest-priority paged feed; include first visible item, dedupe transitions, back navigation counts exposure again, filter swipes that never expose an item per chosen dwell definition. Comments/share sheets/DM/search/home and ads require explicit classification; count ads only if included in documented exposure definition and proven; no content-based ad detector. Pause eligible feed time when a known excluded surface is open.
2. YouTube Shorts: same principles, separate adapter and tests; exclude long-form video, search and other screens.
3. TikTok: only where legal and available; never assist bypassing regional/platform age restrictions. India does not get a TikTok adapter in the launch capability matrix unless availability changes and is confirmed.
4. X: heterogeneous variable-height feeds; default app time or verified feed time only. No per-post estimate derived from delta pixels. Exact/approximate exposure count only if a separately defined ground truth and validated non-content method meet release thresholds.

`OFF -> ELIGIBILITY_CHECK -> OBSERVING_APP -> CONFIRMED_FEED -> PAUSED/UNKNOWN -> ENDED`. Time basis: elapsedRealtime (monotonic) for durations; wall time and IANA time zone only for day labeling. A state transition closes the previous interval; never backfill unknown gaps. Start count only after confirmed feed state and validated first item/transition; debounce duplicate event sequence, coalesce safe duplicates only (benchmark 250ms proposal), check index availability, reset state on structural change, use tested minimum dwell (initial 500ms), not a hidden 10-minute cap. If prolonged stationary dwell may be idle, label it dwell not attention, allow user to correct or exclude ambiguous interval rather than silently truncate. Stop on screen off, keyguard, background, explicit pause, permission revocation, ambiguous screen or process loss. Do not join unobserved gaps. Default session end after 60s away, without adding gap time; lock/screen-off closes session. Checkpoint local aggregates periodically (e.g., 30s) and at transitions; do not count crash time. UI updates <=1Hz, event-driven counter, no idle polling. UsageStats can lag: prove measured accuracy, otherwise show delayed/recap only.

### Phase 0 spike, pass/fail before full UI

Run minimal APK with diagnostic local counters and both permitted access paths. At least 6 real representative devices for full release (Pixel current Android 16/17 incl Advanced Protection, Samsung, budget Xiaomi/Redmi, Oppo/Realme, Vivo/low-RAM, older API 30+; initial 3-device smoke test). Test Android 12+ touch behavior, API 36 build, screen-inset/rotation/foldable, 16KB environment. At least 100 scripted sessions per proposed supported feed/version class, varying 30+ exposure sequences, repeated/back/flicks/ads/autoplay, comments/DM/lock/payment/keyboard, split-screen, service revoke, app updates, offline, low memory, Doze, process kill and reboot. Use synthetic/consenting adult test feeds and manual ground truth; no real minor content in logs. Avoid `uiautomator dump` on private live feeds because it can include text; use synthetic fixtures or scrubbed local test data with review.

| Gate | Proposed pass criterion | Failure action |
|---|---|---|
| G0.1 classification | Precision ≥98%, recall ≥90% per supported feed/version; no false qualified counting in tested sensitive/excluded screens. Report confusion matrix + uncertainty | Disable feed classifier/version, app time only |
| G0.2 exposures | Precision AND recall ≥95%; mean absolute error ≤1 per 20 transitions; inspect large per-session errors, first item and back-scroll. Approximate path independently validated and labeled | Feed time only; X not claimed |
| G0.3 timers | Median absolute error ≤3s/10min, P95 ≤10s/10min for qualified feed dwell; app timer tested separately | Delayed/recap or unavailable |
| G0.4 overlay | P95 eligible event-to-display <500ms; 0 intercepted outside interactions in ≥1000 scripts; hide on known sensitive transition ≤500ms; no untrusted-touch blocks, cutout/nav overlap or illegible scaling | Suppress overlay; notification/manual fallback |
| G0.5 resources | Paired repeated matched runs vs baseline: ≤3 percentage points extra battery over 2h active, ≤1 point over 8h idle; no unnecessary partial wake locks; investigate peak RSS >60MB on budget device (target not universal limit), CPU/thermal jank and ANRs | Optimize or disable on affected configurations; document |
| G0.6 privacy | No third-party text/media/identifiers read or persisted/transmitted; static API restrictions, packet capture, sanitized crash logs; no network ranking requests in local mode | Block build |
| G0.7 lifecycle | Revoked service/Advanced Protection and unavailable overlay fall back within ≤3s or immediately hide as appropriate; no crashes, phantom time, auto-regrant or security bypass | Block affected route |
| G0.8 policy | Current target/permission declarations, approved age/country scope, honest disclosure/video/decline flow; obtain applicable Play test and production review, current platform terms and counsel | No affected distribution; choose allowed fallback |

Commands for adult/synthetic test devices only: `adb shell dumpsys batterystats`, `adb shell dumpsys meminfo <package>`, `adb shell dumpsys activity services <package>`, Android Studio power profiler/Perfetto, scoped logcat with privacy filter, APK Analyzer and 16KB emulator. Control baseline feed, brightness, radio, battery, thermal state and device/OS/app versions; report paired distributions, confidence intervals and raw aggregate results. No public peer-reviewed battery benchmark establishing these thresholds was identified in the compared briefs. No real device benchmark or Play review has happened in this analysis.

## 5. City Pulse: live measured comparison, optional and restricted

### Definition and release contract

The actual metric is cumulative **qualified feed dwell time** within a defined comparison day, across the same versioned set of validated supported feeds. Item counts stay local. It is a comparison among eligible opt-in participants who have contributed valid observation in that day, not all residents, all teenagers or all sessions. No ranking on reducing use, no normalized score for getting higher, no weekly reveal. Live means a current-day comparison with a recent batch of measured observations (not instantaneous per-swipe). Show measurement scope, sample limitation and last successful snapshot time. User's current local timer may be newer than snapshot; comparison MUST use the matching cutoff total, not silently mix fresher self with older peers. If a user has not contributed as of cutoff, show pending/unavailable rather than inventing standing.

| Parameter | Canonical v1 |
|---|---|
| Default | OFF; separate opt-in and revocation, legal/age/safety eligibility server-enforced |
| Geography | Manual city selection from static curated city ID, region/country, IANA zone; never GPS. City not verified residence. No precise coordinates transmitted. |
| Change | 7-day minimum between elective changes, effective next comparison day; immediate opt-out regardless. Allow genuine corrections by pausing rank and re-enrolling under reviewed rule. |
| Day | Selected-city local 04:00 to next local 04:00; explicit “today since 4am” label; dashboard midnight calendar day distinct; DST 23/25-hour cases and travel tested. |
| Cohort key | (approved region scope, city/region ID, compatible comparison interval, age cohort, coverage_version, metric_version); 13–15, 16–17, 18–24, other adult separately. |
| Updates | Candidate 15-minute bounded snapshots and ≤1 eligible contribution update per window, when participating; no per-swipe network. At session end queue next permitted window; do not create extra query paths. |
| Staleness | Display cached age; suppress after 30 minutes or when invalid. No rank-change push, arrows, progress bar or prominent target. |
| Minimum | ≥100 eligible unique day participants per released cohort; floor, not anonymity guarantee. Conservative private thresholding and hysteresis reviewed; never expose small counts or precise threshold crossing. |
| Teens | Private approximate 10-percentage-point band, one deliberate tap, neutral autonomy cue. Never raw ordinal, peer identities, competitive language or public list. |
| Adults | Same default; separate consenting adult-only experiment can test exact ordinal privately. Nickname board research only, not in MVP. |
| Sparse fallback | Explicitly labeled broader state/province, then country only when same age, approved pooling, comparable feed coverage and aligned day interval. Otherwise unavailable. No synthetic data or adult benchmark for teen. |

Reference non-private statistic for synthetic tests only: `100 * (L + 0.5 * E) / N` where L is number with smaller bounded observed duration and E equals duration including self. Equal totals have equal reference midrank. Return bands `[0,10) ... [90,100]` with consistent boundary treatment, e.g., “Around 70–80th percentile for participating users' feed time.” Production must use approved privacy mechanism and label approximate; a rounded true percentile alone is not privacy protection. Do not release exact cohort counts, exact ranks or raw sorted distributions to clients. Show neutral cue: “A reference, not a target. Choose what happens next.” No approval for being lower than neighbors; goal-specific praise is independent of rank.

### Privacy design gate (Phase 3, not assumed ready)

Prefer one bounded, cached, reviewed cohort histogram per approved snapshot, with fixed bins/time contribution caps, centrally computed private approximate band, minimal personalized response and no raw downloadable distribution. Do not publish ad-hoc quantile endpoints or arbitrary geographic filters. Design a formal user-level adjacency (one participant's entire contributions over defined accounting period), contribution clipping (one bounded duration per person-day, updates not extra records), sensitivity proof, chosen DP mechanism, privacy-accounting ledger across 96 potential daily releases plus geography/age/time hierarchies and days; model threshold selection as part of mechanism, limit total budget, suppress when exhausted or uncertainty high. Consider fixed time windows and larger cohorts or fewer releases if needed; retaining a near-live experiment requires explicit privacy expert approval. A DP mechanism must not synthesize participants or fabricate individual usage; noise affects aggregate estimates only and is labeled. If no acceptable privacy–utility tradeoff, disable rankings rather than deploy a non-private substitute. Use NIST SP 800-226 [V7] as review checklist; simulation paper [V6] is inspiration, not proof. Re-identification, collusion, city-hopping, differencing, deletion and cross-day linkage tests are mandatory. Identical cached snapshots within window reduce repeated queries but do not remove cross-window composition. Do not promise zero risk.

### Adult nickname board alternative

Private teen percentile avoids peer discovery and harassment, but may still evoke comparison pressure. Adult nickname board displays generated ephemeral aliases and exact daily rank to consenting verified adults only; it creates a direct social competition even with a “no prize” disclaimer. Exclude from MVP, and preferably from production; evaluate only if adult private comparison passes and separate research establishes additional utility. If tested: separate adult consent, no free-text names, search, follows, messages, sharing, ranks for minors or public website; strict cohort, privacy review and stop rules. Never couple board exposure and rank placement in the same experimental comparison.

### Data boundaries and lifecycle

Local data: detailed session records, app/feed adapter, confidence, count, app/feed/unknown seconds, start/end, daily rollups, selected activity labels, chosen goals, settings, feedback, rule version. No third-party content, account handles, URLs, screenshot, captions, message, raw gestures or accessibility events persisted. Local database encrypted with approved maintained solution and key in Android Keystore; SQLite WAL not encryption; validate WAL/temp files, migration, secure deletion limitations and Android backup/data extraction exclusion. Default 30 days history, configurable shorter/off, export local JSON only by intentional user choice (warn that export can disclose behavior). Use coarse age/residence policy tier, not identity documents. Device crash recovery does not fabricate measurements.

Server only after eligibility/consent: rotating pseudonymous random day token, approved city/cohort & day interval, versioned bounded feed-duration total rounded down to minute, monotonic sequence, server receipt time, opaque scoped eligibility receipt and deletion capability; integrity assertion when justified. No app breakdown, counts, chosen activities, names, birthdays, precise location, feed strings, contact graph, ad identifiers or raw event logs. Treat city + age tier + totals as potentially identifying personal data. No stable device fingerprint. Generate high-entropy day IDs and secure per-day deletion credential; client retains outstanding credentials until deletion confirmed or TTL expires; store separate minimal consent evidence when law requires it. Do not log bearer tokens, raw attestation, request payloads or full IP. IP may be seen by transport/edge services; minimize transient processing, document providers and any unavoidable security retention. Consent/attestation services must not become cross-day tracking. Restrict access, encrypt in transit/at rest, audit access, document subprocessors and cross-border transfers. No claims of full anonymity.

| Data | Retention/operation |
|---|---|
| Raw events | Do not persist; drop unneeded fields immediately |
| Local history | 30 days default; shorter/off/delete |
| Rank records | Expire ≤26 hours after last day-window eligible write and hard cap ≤48 hours after comparison-day end; choose shorter when viable |
| Deletion receipts | Minimal records only for documented necessary TTL, no behavioral profile |
| Aggregate snapshot | Short-lived current-day/next-window caches only initially; no 30-day historical publication without privacy review |
| Backups | Avoid raw ranking backups; if required, bounded ≤30-day expiry, tombstones honored, legal exceptions documented |
| Opt-out | Immediately disable UI and new uploads; remove from future snapshots and invalidate affected private results when required. Logical removal now, target physical delete ≤24h. Explain already released aggregates cannot be individually recalled. Offline deletion queue encrypted; no silent failure. |

**Data inspector:** show actual last rank payload fields, when they were sent, pending deletion status, local-only mode and how to revoke each OS permission. No automatic guardian access to behavioral logs. Account deletion and public web deletion URL if account creation triggers Play policy; accountless model still needs effective deletion mechanism. Do not confuse deletion of local ID with server deletion. [V10]

### API sketch (experimental only)

- `POST /v1/rank/consent`: validate approved age/residence and consent workflow; issue opaque scoped receipt. No age documents in rank database.
- `PUT /v1/rank/day`: authenticated idempotent update of one bounded daily bucket. Bind request to token/day/cohort/version and integrity hash where approved. Reject incompatible/expired/replayed/out-of-order/invalid records, respect server cutoff. No synthetic zero enrollment; zero total only after validated observation.
- `GET /v1/rank/me`: return own cached approximate band, scope, cutoff and expiry, or typed suppression reason. No arbitrary city filtering or raw quantile endpoints.
- `DELETE /v1/rank/participation`: revoke and delete current/still-retained day tokens using scoped deletion credentials. Revoke upload receipt; cannot recreate with old credential. Endpoint returns status, never somebody else's record.

```json
{
  "day_token": "random-opaque-day-token",
  "city_id": "IN-BBSR",
  "cohort": "adult_18_24",
  "comparison_day": "2026-12-01",
  "metric_version": 1,
  "coverage_version": 1,
  "qualified_feed_minutes": 18,
  "sequence": 3
}
```

Illustrative example only; no actual participant data. Auth/eligibility and optional Integrity proof in protected headers. Define OpenAPI types, typed errors, UTC interval endpoints, server clock and time-zone database, rate limits, bounded per-day contribution and storage TTL. Never trust client clock to exceed real elapsed observation. Integrity standard request preparation only during authorized ranking participation, then requestHash verification at server, review verdict availability and quota [V8]. Attestation cannot prove real use; fail gracefully on unavailable integrity, no forced purchase or OS security weakening. Use observe-only research, allow eligible local fallback; no punitive “cheater” labels. Threat-model Sybil tokens, clock tamper, replay, city hopping, revoked consent, deletion races, linkage, compromised clients and insider access. No leaderboard farms or incentives.

## 6. Global culture and localization

Research public language, not individuals. Roblox's avatar/identity model suggests private customization and creative expression; Snapchat's private friend-based interaction suggests intentional sharing with known friends. Reject streak pressure, friend discovery, popularity, virtual economies and public profiles. Public Reddit and X examples can inform concise deadpan timing, understated exaggeration and meme structure; ages are unknown and examples are not teen samples. Do not scrape private groups, DMs or personal profiles; do not contact inferred minors. Use licensed or original illustrations. Do not rely on one country's dictionaries for the world.

| Research order | Voice pack | Rationale (hypothesis) |
|---|---|---|
| Global foundation | `en-001` | International plain English and low-context humor; always selectable |
| Wave 1 | `hi-Latn-IN` | Hinglish code-switching, cinema/cricket/interval metaphors; multiple Indian languages and tastes, no assumption all Indians speak Hindi |
| Wave 1 | `pt-BR` | Native Portuguese, friendly dry humor, local daily-life and social rhythm |
| Wave 1 | `fil-PH` | Taglish code-switching, local social and everyday phrasing; not just transplanted US memes |
| Wave 1 | `en-GB` | Understatement and colloquial English; avoid class/race caricatures and forced Multicultural London English |
| Wave 2 candidate | `es-MX` | Mexican Spanish, natural regional cadence, not country-name substitution; research in parallel if possible |
| Subsequent | Indonesian, Odia and other Indian languages, Japanese, Korean and other high-need locales | Prioritize native co-design, Android reach, evidence of local appeal and legal ability; no restriction on global fallback due to absent slang pack |

Gemini favored four initial regions with estimated market and Android shares; earlier ChatGPT favored India/Brazil/Mexico. Combine as research waves, not sales forecasts. `en-001`, `hi-Latn-IN`, `pt-BR`, `fil-PH`, `en-GB`, `es-MX` are content resource tags; code-switching packs are product variants and need separate UI-language translation. `locale`, `tone`, residence and city are independent. Localized safety/consent text needs legal-quality translation, separate from voice copy. Global English fallback does not guarantee worldwide legal or language access. Native-speaker review and local teen co-design before claiming authenticity.

Recent language leads (not evidence of a particular teen's age): Oxford's 2024 brain rot and 2025 rage bait; common public forms “cooked”, “side quest”, “lore”, “plot twist”, “locked in”; 2026 Teacher Tapp educator survey on slang; Roblox and Snapchat primary platform research. The supplied Gemini glossary references Filipino youth language, Brazilian vocabulary and UK English; use these as prompts for native review rather than hardcode rapidly dated slang. Avoid words targeting appearance or intelligence, mental health mockery, “NPC” as a user label, “aura” score, self-harm references, body comparison, guilt and alleged feed content. No public quote copied into the runtime bank. See evidence register.

### Runtime copy rules and schema

Use deterministic, versioned, reviewable resources, not an LLM at runtime. Separate factual metric text and humor. Plain default; optional playful; roast adult-only initially and explicitly opt-in with sample preview; 16–17 eligible only after approval. All 13–15 roast entries disabled. At most one roast/day, only user-chosen threshold or intentional recap/goal feedback; never on rank update/high percentile, count milestone, “longer = funnier”, escalating intensity, bedtime assumptions, or sensitive context. **City roast entries in Appendix A are research candidates, disabled in runtime by default**; show neutral city fact/cue only until a separately approved tone experiment. Never make the user's body, worth, memory, intelligence, mental state or social standing the joke. No comparison-triggered rewards, no praise for lower rank, no claims about others' sleep or activity. Discomfort report switches to plain immediately, suppresses session nudges and offers opt-out. Global override always available; missing/invalid strings fall back to reviewed global plain or no copy. All lines currently draft, not approved for production.

```json
{
  "schema_version": "2.0.0",
  "pack_version": "2026.12.1-draft",
  "id": "en-001-021",
  "locale": "en-001",
  "surface": "recap",
  "trigger": "session_end",
  "tone": "plain",
  "text": "Session complete: {minutes} min.",
  "placeholders": ["minutes"],
  "minimum_age": 13,
  "review_status": "draft",
  "max_rendered_lines": 2
}
```

Allowed surfaces: `live`, `recap`, `city`, `equivalent`, `win`. Trigger names in Appendix A are canonical; trigger-specific data contracts required. `count_valid` means validated exposure metric; `count_estimated` means separately validated approximate mode; `feed_time_valid` vs `time_only` distinguish feed/app; `rank_available` only when eligibility/snapshot valid, `rank_sparse`/`rank_stale`/`rank_off` neutral state; `threshold` only opted-in check-in; `activity_fits` only selected activity and positive estimate; `activity_short` optional prospective activity; `goal_met` only a user-selected goal; `activity_done` self-reported, not sensor-verified. `session_end_count_valid` requires count; `session_end_time_only` only app time. `goal_changed`, `break_chosen`, `checkin_done`, `return_after_gap`, `paused` require actual actions or states. Variables `count` nonnegative validated integer, `minutes` localized display duration, `city` approved comparison scope label not location inference, `band` formatted percentile interval, `activity` selected local display label, `units` positive floor duration equivalent; never display missing values as zero. Legacy `{percentile}` not supported as precise number; use `{band}`. ICU plural rules, Unicode/RTL bidi isolation, escaping, length fit, missing values, tiny screens, tone/age/eligibility/trigger filtering, no fallback to harsher copy. Separate accessibility descriptions and factual metrics. No template code execution or untrusted remote content. Sign versioned packs and validate signature/schema; ship reviewed in-app packs if update fails. All copy approval requires native review + teen testing + safety editor, with source/owner/date/version. Appendix A is a standalone tagged authoring table to transform into JSON with typed placeholders and provenance.

## 7. Six mechanics and goal-aligned rewards

Ranking is a design priority estimate, not measured appeal. Avoid rewards for shorter use compared with other people, high scroll counts, overtaking, streak penalties, scarcity or endless levels. Never require activity proof. A person can choose entertainment/rest as a meaningful goal. Time equivalents mean “could fit,” not time saved, calories burned or sleep gained.

| Rank | Mechanic | Usefulness / appeal hypothesis | Implementation and risk |
|---:|---|---|---|
| 1 | Time exchange + intentional off-ramp | Very high / high | Choose next activity after recap; optional user-initiated leave/timer. Strong practical value; no moralizing. |
| 2 | Micro side quests | High / high | Under-one-minute comfortable stretch, water, 20–30s look away, 45s quiet break. Optional, no clinical claims. |
| 3 | Personal goals + quiet milestones | High / high | Reward chosen goal/marked activity via private cosmetic art, not total scrolling or perfect adherence. No loss, no currency. |
| 4 | Tune my check-in + snooze | High / moderate–high | User adjusts threshold/quiet mode, optional settings card after repeated snoozes (not automatic escalation); test cadence, no tracking of emotions. |
| 5 | Private expression & social activity | Moderate–high / high | Optional private companion theme, neutral share-sheet invitation to known friend, no city/age/time/rank. Later local QR timer if security/privacy cleared, no friend graph. |
| 6 | Private City Pulse | Uncertain / potentially high | Unproven high-risk differentiator, test only after local core; no visible teen scoreboard, adult board separate research. |

No finite puzzle in MVP (may become substitute screen time); later test only a single optional finite puzzle with a clear end. No mascot deterioration or neglect guilt. Avoid sharing teen usage recap metrics even to “friends only”; share preview of neutral activity invitation, stripped metadata and no identifiers; external recipients can reshare, explain before export. Later local QR pact requires explicit IRL opt-in, no GPS, Bluetooth discovery, contacts, tracking, network friend graph or public profiles; camera permission would need separate justification, so defer and consider manual code instead. No automated social messaging.

Activity catalog schema: `id`, localized label, estimated_seconds (editable), category, offscreen boolean, enabled, optional age/safety note. Examples: water 30s, look out window 30s, comfortable seated stretch 45s, sketch 3m, listen to chosen song 4m (may be digital), read 10m, walk safely 10m, call known friend 5m, practice hobby 10m, rest 5m. For a selected activity calculate `floor(session_seconds/estimated_seconds)` if positive; otherwise show a shorter option. Use “about” and user-estimated durations; never imply user actually did or could exactly accomplish an activity. No body/food scoring, pressure to exercise, or productivity-only options. Mini-resets remain comfortable, optional, unverified; no promise that 45-second breathing equals a studied 5-minute protocol.

## 8. Regional legal and policy release gates

This is an engineering risk matrix, not legal advice or an exhaustive determination of applicability. Default deny affected capabilities until signed legal approval. The fact that PulseBar is not a social network may change scope of social-platform laws; do not claim blanket exemption or automatic compliance. Accountless/local-only does not automatically exempt processing. Update country/state policy rules before each release and upon legal changes. Unknown region/age = conservative informational mode. Ensure user can correct region and appeal age eligibility without sharing excessive identity data.

| Region | Representative sources / dates | Release rule |
|---|---|---|
| India | DPDP Act 2023 s.9, 2025 Rules/commencement notification G.S.R. 843(E), main child provisions scheduled 13 May 2027 (subject to change/exemptions) | Under 18: no monitoring, rank upload, read-only personalized comparison until written counsel determination. Consent alone not sufficient to overcome behavioral-monitoring restrictions. Prepare ahead of commencement; counsel assess other currently applicable duties. Adult local core separately approved. |
| EU/EEA | GDPR 2016 Arts 5, 6, 8, 9 as applicable, 25, 35; age of consent 13–16 depending on member state if consent applies; DSA July 14 2025 minors guidelines for covered platforms | Country-level lawful basis/age/consent, DPIA, transfers and child-friendly notices. No public minor profiles, ad profiling or dark patterns. No assumption that DSA online platform duties automatically apply. |
| UK | ICO Children's Code 2020, UK GDPR; Ofcom children's safety codes July 2025 for covered services | Best interests, high privacy defaults, DPIA/proportionate assurance. Avoid user-to-user services; assess OSA scope. Consent/age rules separate from code coverage. |
| USA | COPPA amended 2025 for under-13, FTC compliance deadlines; state-specific age/child/teen law and litigation | Under-13 excluded. State-by-state review, age signals if required, no ad/analytics profiling, child-friendly notice. Don't treat COPPA threshold as universal clearance for 13–17. |
| Brazil | LGPD and ECA Digital, Law 15.211/2025 effective 17 Mar 2026 per regulator guidance | Age assurance, best interests, guardian/safety obligations as applicable; no minor cloud ranking until local review, avoid unnecessary cross-border data. |
| Australia | Social Media Minimum Age rules effective 10 Dec 2025, OAIC children's privacy code development | Do not facilitate restricted-platform access by under-16s; assess utility scope. Recheck final OAIC code and commencement, not assume future draft in force. |
| Mexico/Philippines/others | Local privacy, consumer and child-protection law, platform scope; not fully verified here | Research locale only does not authorize tracking/ranking launch. Obtain local review first; no default cloud minor data. |
| Google Play | Current target API, AccessibilityService, Families/target audience, Data Safety, account deletion, foreground service, user data and age signals terms | Declare actual ages 13–15, 16–17, adults; comply where applicable. No accessibility misclassification, no deceptive disclosure, review video/permission declarations, app listing and data inventory. Production review required; test-track acceptance not guarantee. |

Sources section includes direct official references. Avoid carrying over G's unverified exact future US state dates, penalties, age-signal expansion promise or “guarantees regulatory fit.” Counsel determines applicable law, statutory exceptions, consent/assent, geographic availability, privacy notice, international transfers, child rights, breach response, retention and independent review. Maintain signed/versioned policy decision table with effective dates, approval references and rollback. No feature flags remotely relax restrictions without new signed review and eligible consent.

## 9. Research and behavioral safety protocol

Treat minors as voluntary research participants; independent ethics/safety oversight, age-appropriate explanation, guardian consent when required plus affirmative ongoing teen assent, easy withdrawal, no inferred assent, no recruitment by scraping or profiling. Use public language examples only as cultural references; compensated research participation not contingent on scroll time, rank, disclosures or outcomes. Adult pilot before minor field testing. Use synthetic/clearly labeled comparison mockups only in research sessions; no fake live city data. Avoid forced or incentivized scrolling. Separate research builds/consent from production, privacy-preserving aggregate study plan and human incident response; no covert analytics. In strict regions no minor behavioral telemetry unless authorized, use nontracking mockup/co-design alternatives.

### Experiments and outcomes

1. Interviews and co-design in each candidate locale and age band. Investigate dignity, humor, useful vs accidental use, privacy understanding, preference for plain vs slang, local language authenticity and overlays. Mockup test visible bar and one-tap city context separately.
2. Adult 18–24 technical/usability pilot, then randomized study: A time-only/validated count overlay + swaps; B same + private live band one tap away; C same + private band visible. Keep metric and cadence identical; board not included. If testing exact ordinal, separate D adult private ordinal comparison, only after safety review. Separately randomize or test tone/optional opt-in roast without confounding placement or leaderboard. Determine power for practical effect and harm, cluster/locale and baseline differences, attrition and multiple outcomes; no fixed N guarantee. Suggested 7-day baseline + 14-day intervention, longer follow-up for habituation. Pre-register outcomes, meaningful non-inferiority margin and safety rules; include low-use subgroup.
3. 16–17 co-design and local-only field pilot where cleared; progress to B private band only after adult evidence, independent ethics/legal/privacy approval and sufficiently powered protocol. No adult ordinal/board. Roast gated independently; start plain/playful.
4. 13–15 later, co-design and local-only pilot first, private comparison only with separate affirmative evidence, no roast or rank-in-bar. Do not infer safety from older teens. Use an independent safety reviewer, not developer discretion.

Primary outcomes: perceived control, goal-aligned/intentional exit, useful alternative choices, qualified feed time, unintentional long sessions; distinguish intentional viewing. Secondary: trust/accuracy, acceptance and minimal PulseBar time. Monitor displacement to other apps, rank checking/chasing, shame, unwanted disclosure, annoyance, attrition and sleep interference using voluntary self-report, not inferred sleep tracking. Returning when useful = healthy engagement; daily active users, notification opens, app time, D30 retention or low screen time are not standalone success metrics. A user who no longer needs the app may have succeeded. Report effect sizes, intervals, subgroup and missing data; don't require every participant to reduce use.

| Stop signal | Provisional trigger (pre-register; safety board may tighten) |
|---|---|
| Rank chasing | Any credible intentional escalation to climb rank triggers immediate affected-arm review/suspension; ≥5% increase in qualified feed minutes vs control over a prespecified window, including light-user subgroup, or ≥5% report chasing triggers arm pause. |
| Shame/distress | Any serious individual distress/body-worth stigma or credible harmful effect -> immediate human review and suppress tone; ≥5% report comparison-related shame triggers arm pause. No higher threshold by gender. |
| Unwanted disclosure | Any unauthorized data access/leak/re-identification or serious unwanted exposure -> disable affected capability and incident response; investigate all shoulder-surfing reports. |
| Overlay annoyance | ≥15% disable specifically due to annoyance or meaningful excess disruption vs control -> redesign; individually hide immediately on request. |
| Misunderstood privacy/metric | Material misunderstanding (e.g., believe citywide rank or private peer list) -> stop rollout until consent/UI corrected. |

Thresholds are engineering/research safeguards, not clinical standards or proof of no harm if not crossed. Use small cohorts carefully: one event can matter; credible harm warrants action regardless of percentages. Remote kill switch scoped to experiment/adapter; conservative local default on unreachable/expired config. No new telemetry solely for kill switch; research safety reporting is separately consented. If study is underpowered to exclude meaningful harm, no production comparison release. Independent reviewer can veto release even if numeric gates pass.

## 10. Implementation phases and release acceptance

| Phase | Deliverables | Exit gate |
|---|---|---|
| 0 — Feasibility | Minimal adult/synthetic spike APK, permission rationale, tested adapters, fallback, device matrix, battery and accuracy evidence, threat model, target SDK, legal/policy assessment | G0 gates in section 4; unsupported features removed or degraded. No presumed Play acceptance. |
| 1 — Local core | Age/region settings, overlay & timer, recaps, local encrypted storage, privacy/delete, activities, reviewed global plain copy, accessibility | Local network/no-content tests, permission recovery, UX audit, all supported-device gates, lawful deployment. |
| 2 — Content & experience | Reviewed global/local packs, optional playful, personal goal settings, optional neutral activity sharing after review; adult-only eligible roast experiment | Native and age-specific review, copy lint and UI tests. No automated slang or escalation. |
| 3 — Adult experimental City Pulse | Minimal API, bounded cohort/DP design, deletion/consent, abuse tests, private band one tap away, adult pilot | Independent privacy/security review and powered behavioral safety evidence. No production ranking simply because backend runs. |
| 4 — Eligible teen research | Sequential 16–17 then 13–15 research, legal/ethics review, separate voice/rank tests | Explicit age/jurisdiction approvals and no unacceptable safety evidence. Optional comparison stays off otherwise. |
| 5 — Release | Reproducible signed AAB, SBOM, dependency/security audit, Play declarations/review, policy flags, store screenshots, regression/kill switch, documentation | Independent engineering, privacy, legal, UX and youth-safety sign-off; no outstanding critical/high defects. Staged rollout by approved capabilities. |

### Required acceptance tests (in addition to Phase 0)

- Consent: deny, unknown/underage/changed age, withdrawn guardian permission where applicable, offline, unsupported region, city correction, conflict with Play age signals. No monitoring/rank until authorization. No data uploaded before opt-in. Permission toggles and actual service state match UI.
- Measurement: first exposure, repeats, flings, rapid changes, app update, disconnection, missing index, screen/lock, rotation, multi-window, clock change, process death, zero vs unknown. No count fabricated, no false feed time, no app time ranked. Feed-only time with count unavailable can be eligible when validated.
- Overlay/accessibility: 48dp touch targets, TalkBack focus, large font/RTL/local text expansion, no touch interference; no obscuring secure UI or background restrictions; hide, pause, snooze and leave always intentional and reversible.
- Ranking: 99 vs 100 minimum floor, private suppression mechanism and cohort changes, ties, bands, consistent cutoff, 04:00 rollover/DST/travel, compatible fallback, stale/offline, no exact minors, cross-age segregation, no user-chosen arbitrary query filters or precise small counts, no fake sample. Budget exhausted -> unavailable. Test actual DP/accounting/threat model and review result.
- Security: malformed requests, replay/sequence/out-of-order, revoked tokens, clock abuse, Sybil/city probing, authorization bypass, linkage across days/regions, log redaction, compromised app assumptions, deletion credential integrity, re-enrollment after revoke. Verify Integrity requestHash where used, no claims of human activity proof. Confirm backup/WAL/crash reports no content.
- Deletion: local wipe including backup/temp policy; rank opt-out immediate, deletion SLA for current/previous outstanding tokens, offline request retry and user-visible status, TTL expiry, tombstones prevent resurrection, no unsupported “delete all cloud” success before server acknowledgment.
- Copy: all IDs unique, known surfaces/tones/triggers, typed placeholders, age and review gates, no exact rank or rank-movement tone, no non-consented content, no coercion, missing locale uses approved plain fallback, activity duration mismatch, render at narrow screen/large text/RTL. Native reviewers approve wording; schema pass is not language validation.
- Behavior: no high-use milestone, progress-to-rank, streak penalties, push overtaking, forced blocking, repeated interruptions, infinite feeds, ads, or social profiles; activity completion self-report only. Stop signals and remote disable tested in simulated fixtures; independent study required.
- Distribution: verify current Play target requirement, 16KB tests, manifest minimization, Data Safety truthfulness, privacy policy, permission declaration/demo, accurate target ages and app claims, closed test/production access requirements for actual developer account, web deletion where applicable. No hardcoded claim that a 12-tester/14-day requirement applies to every account; check current rules.

## 11. Canonical data and repository artifacts

Create these artifacts in the repository from this single MD; keep this file as canonical until split documents have matching versioned decision records. Do not write unvalidated selector IDs, city inventories or legal rules as if complete.

| File/table | Required contents |
|---|---|
| `spec/PRODUCT.md`, `spec/ARCHITECTURE.md` | User jobs, scope, flow/state, stack, non-goals, constraints, decision log |
| `spec/PHASE0_SPIKE_CHECKLIST.md`, `evidence/FEASIBILITY.md` | Device/version matrix, scripts, measured precision/recall/MAE, timer/battery/touch/permission results, blockers |
| `spec/DESIGN_SYSTEM.md` | Components, semantic labels, color/typography/motion, accessibility, responsive layout |
| `spec/MEASUREMENT.md`, `assets/rules/feed_selectors.json` | Versioned metric definitions, signed tested selectors, capability gates; no text access |
| `spec/PRIVACY.md`, `spec/THREAT_MODEL.md` | Data map, DPIA inputs, minimization, deletion, backup, abuse, formal ranking privacy audit |
| `spec/jurisdiction_policy_matrix.json` | Age/residency feature gates, law effective dates, approval/evidence, fail-closed defaults |
| `spec/RANKING.md`, `spec/api_city_pulse_openapi.yaml` | Cohorts, cutoff/rollover, bounded contribution, formal DP ledger and reviewed mechanism, API/errors |
| `assets/geo/city_hierarchy.csv` | Stable city IDs/display labels, parent IDs, IANA timezone, compatible pooling rules; curated sources and license |
| `spec/db_local_schema.sql`, `server/migrations/` | Local sessions/rollups/settings/activity/goal/event status, no content; server minimal bucket/consent/deletion TTL |
| `spec/copy_schema.json`, `assets/copy/{locale}.json` | Appendix A converted to typed schema and review metadata, fallback resolver, test fixtures |
| `assets/activities.json` | User-selected approximate duration and off-screen flags |
| `research/SOURCE_REGISTER.md`, `research/PROTOCOL.md` | Dated sources, evidence vs inference, consent and study design, power analysis, native review logs |
| `spec/EXPERIMENT_STOP_SIGNALS.yaml` | Preregistered conditions, incident owner, scope and kill switch, age/country gates |
| `spec/ACCEPTANCE_TESTS.md`, `spec/RELEASE_GATES.md` | Traceability to tests, real results, signed independent reviews, rollout/rollback |

Local logical tables: `Session(id, adapter_id, adapter_version, start, end, app_seconds, feed_seconds, unknown_seconds, exposure_count_nullable, confidence, end_reason)`, `DailyRollup(interval_key, coverage_version, metric_version, durations)`, `Settings(policy_tier, voice, tone, goal, consent, city_opt, retention)`, `Activity(id,label,duration,offscreen,enabled)`, `GoalEvent(kind, self_reported, ts)`, `RuleHealth(adapter_version,status)`, `PendingDeletion(credential_ref, status, expiry)`. Keep timestamps local; app identifiers only local. Server minimal: `DailyBucket(day_token, cohort_key, bounded_minutes, sequence, receipt_time, expiry, receipt_ref)`, `EligibilityReceipt(scoped_ref, status, expires_at)`, `DeletionTombstone(scoped_token, expiry)`, `Snapshot(cohort_key, cutoff, approved_band_mechanism_version, expires_at)`, `PrivacyBudgetLedger(scope, accounting_period, budget_consumption)`. These are design contracts, not migrations or deployed databases.

## 12. Evidence register and direct links

Read/verification date for the targeted audit: 2026-12-01. Source publication dates given where established; official docs are living documents. Where a source was not re-opened, mark retained reference rather than pretending it was independently confirmed. Do not reproduce unverified precise figures from Gemini in marketing or requirements.

| ID | Source and date | Audit status and use |
|---|---|---|
| V1 | [Android target SDK requirement](https://developer.android.com/google/play/requirements/target-sdk), live docs; [16KB support](https://developer.android.com/guide/practices/page-sizes) | Opened: new/update phone submissions target API36+ from 2026-08-31; docs state updates lacking 16KB support blocked from 2027-02-01. Pure Java/Kotlin dependencies may already support page sizes; test actual bundle. |
| V2 | [AccessibilityEvent](https://developer.android.com/reference/android/view/accessibility/AccessibilityEvent), [AccessibilityServiceInfo](https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo), [AccessibilityService](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService.html), living docs | Checked: scroll metadata and retrieval capability documented, not guaranteed item detection. |
| V3 | [Play AccessibilityService policy](https://support.google.com/googleplay/android-developer/answer/10964491), live | Opened: non-tool disclosure/consent, declaration/review, autonomous actions restricted; deterministic scripts distinguished. Product deliberately stricter. |
| V4 | [Google Android security/privacy 2026](https://blog.google/security/whats-new-in-android-security-privacy-2026/) (2026) | Official result confirms Android 17 Advanced Protection revokes access from non-accessibility tools. Test devices; don't bypass. |
| V5 | [Play Age Signals overview](https://developer.android.com/google/play/age-signals/overview), live | Opened: beta age signals, compliance responsibilities. Future dates and universal availability not assumed. |
| V6 | [Chakraborty, Liu & Hasnain, arXiv:2601.12105](https://arxiv.org/abs/2601.12105), 2026-01-17 | Opened: preprint on cohort analytics and simulated risk, not validation of PulseBar release mechanism or universal ε/k. |
| V7 | [NIST SP 800-226](https://www.nist.gov/publications/guidelines-evaluating-differential-privacy-guarantees), 2025-03-06 | Opened: formal privacy guarantee evaluation and composition; use for independent design review. |
| V8 | [Play Integrity standard request](https://developer.android.com/google/play/integrity/standard), live | Opened: on-demand requestHash and server verdict verification; not human scroll/age proof. |
| V9 | [DPDP Act 2023, India Code](https://www.indiacode.nic.in/), [PIB 2025 rules summary](https://www.pib.gov.in/PressReleasePage.aspx?PRID=2190655), [commencement cross-reference](https://dpdprules.org/act/9), [deadline tracker](https://dpdpr.in/deadlines/) | Statutory risk from both briefs; targeted secondary source cross-check confirms G.S.R.843(E) 18-month schedule for s.9, calculated 13 May 2027. Official gazette and current exceptions still need counsel review; no legal clearance asserted. |
| V10 | [Google Play target audience](https://support.google.com/googleplay/android-developer/answer/9867159), [Families policy](https://support.google.com/googleplay/android-developer/answer/9893335), [account deletion requirements](https://support.google.com/googleplay/android-developer/answer/13327111) | Retained official links; verify applicability at submission. |
| V11 | [UsageStatsManager](https://developer.android.com/reference/android/app/usage/UsageStatsManager), [UsageEvents.Event](https://developer.android.com/reference/android/app/usage/UsageEvents.Event), [overlay types](https://developer.android.com/reference/android/view/WindowManager.LayoutParams), [Android 12 touch behavior](https://developer.android.com/about/versions/12/behavior-changes-all), [FGS types](https://developer.android.com/develop/background-work/services/fgs/service-types) | Official platform references from earlier research; implementation spike must establish behavior and valid permissions. |
| B1 | [Grüning et al., one sec, PNAS 2023](https://www.pnas.org/doi/10.1073/pnas.2213114120) ([PubMed](https://pubmed.ncbi.nlm.nih.gov/36795756/)) | Retained primary source: app-opening self-nudge; six-week field data and controlled component test, not teen overlay efficacy. PubMed endpoint did not return readable abstract on recheck. |
| B2 | [Schultz et al., social norms, 2007](https://pubmed.ncbi.nlm.nih.gov/17576283/) | Retained primary evidence from both briefs; energy consumption boomerang example, not proof for teens. PubMed recheck returned limited page. |
| B3 | [Yeager, Dahl & Dweck, 2018](https://pubmed.ncbi.nlm.nih.gov/29232535/) ([full text](https://pmc.ncbi.nlm.nih.gov/articles/PMC5758430/)) | Checked: developmental review on respect/status, not a direct trial of this product. |
| B4 | [Scrolling in the Deep, CHI 2025](https://www.uni-ulm.de/fileadmin/website_uni_ulm/iui.inst.100/1-hci/hci-paper/2025/CHI2025___Scrolling_in_the_Deep__9_.pdf) | Search excerpt supports contextual variation in response and reactance (N=72); no wholesale generalization to teens. Earlier CHI 2022 dissociation study is a Gemini research lead. |
| B5 | [Pew US Teens, Social Media and AI Chatbots, Dec 9 2025](https://www.pewresearch.org/internet/2025/12/09/teens-social-media-and-ai-chatbots-2025/); [Teen experiences on TikTok, Instagram and Snapchat, Apr 15 2026](https://www.pewresearch.org/internet/2026/04/15/teens-experiences-on-tiktok-instagram-and-snapchat/) | Retained earlier research; US survey, not worldwide. |
| B6 | [Roblox digital expression, Dec 2025](https://about.roblox.com/newsroom/2025/12/roblox-replay-decoded-search-style), [Roblox age checks, Nov 2025](https://about.roblox.com/newsroom/2025/11/roblox-requires-age-checks-limits-minor-and-adult-chat), [Snapchat under-16 sharing, 2026](https://newsroom.snap.com/friends-only-way-to-create-and-share-for-snapchatters-under-16) | Platform research/design references, not efficacy studies; retained links. |
| B7 | [Teacher Tapp youth slang, Aug 11 2026](https://teachertapp.com/articles/from-aura-farming-and-larping-to-dagestan-and-mewing-a-teachers-guide-to-this-years-slang/), [Oxford Word of the Year](https://corp.oup.com/word-of-the-year/), [PULP Filipino slang reference](https://pulpmagazine.com/article/1384) | Retained language leads, not representative teen evidence. Recheck date/source and native review. |
| B8 | Public social-post examples (individual URLs and account identifiers removed) | Retained as an unverified language lead only. Ages unknown; not participant research, prevalence evidence, or a runtime quotation source. |
| B9 | [Adaptive nudge research, PMC13123756](https://pmc.ncbi.nlm.nih.gov/articles/PMC13123756/); [brief respiration research](https://pubmed.ncbi.nlm.nih.gov/36630953/); [digital eye strain breaks](https://pubmed.ncbi.nlm.nih.gov/35963776/) | Gemini leads. Adaptive source recheck blocked by CAPTCHA; do not assert exact effects. 45s reset not established clinical dose. |
| L1 | [FTC COPPA guidance](https://www.ftc.gov/business-guidance/resources/complying-coppa-frequently-asked-questions) (2025 amendments), [GDPR](https://eur-lex.europa.eu/eli/reg/2016/679/) (2016), [EU minors guidelines](https://digital-strategy.ec.europa.eu/en/library/commission-publishes-guidelines-protection-minors) (2025-07-14) | Retained official regional references, counsel refresh applicability. |
| L2 | [UK ICO Children's Code](https://ico.org.uk/for-organisations/uk-gdpr-guidance-and-resources/childrens-information/childrens-code-guidance-and-resources/age-appropriate-design-a-code-of-practice-for-online-services/), [Ofcom protecting children online](https://www.ofcom.org.uk/online-safety/protecting-children/), [Brazil ANPD ECA Digital](https://www.gov.br/anpd/pt-br/assuntos/eca-digital/eca-digital-english), [Australia eSafety age restrictions](https://www.esafety.gov.au/about-us/industry-regulation/social-media-age-restrictions/faqs), [OAIC children's privacy code](https://www.oaic.gov.au/privacy/privacy-registers/privacy-codes/childrens-online-privacy-code) | Retained regulatory links; recheck current dates, scope and obligations. No universal legal clearance. |

### Epistemic status

Supported: Android API and policy constraints checked above; age signal beta; current target SDK; Advanced Protection restriction; related evidence for respectful design, intervention context and social norm backfire. Inference: local-first compact HUD, wider adapter order, one-tap rank, 04:00 reset, 15-minute batch, regional voice choices, noncompetitive activity rewards. Must test: actual adapter accuracy, resource limits, permission feasibility and Play approval, user-level privacy mechanism, whether real live rank helps or harms each cohort, voice authenticity, sustained usefulness, all regional legal eligibility. Unverified secondary claims about exact 2026 usage shares, slang percentages, teen anxiety rates, penalties, exact academic effect sizes and future legal dates are not adopted as established facts.

## 13. Independent verification assignment and adversarial review

**Status: OPEN — no separately executed model or external reviewer.** A same-model challenge pass found the issues in section 1; this file also undergoes mechanical completeness/ID/placeholder checks. That cannot validate source truth, privacy guarantees, clinical safety, native tone or device behavior. Require independent reviewers (different model/session and accountable human experts) to return a written report against this canonical file, with primary links and test evidence. Reviewer should not be the implementing agent.

### Reviewer prompt (send to a different model or human reviewer)

Act as a skeptical independent principal Android engineer, privacy engineer and youth-safety researcher. Audit PULSEBAR-MASTER-002 without assuming its claims are correct. Cross-check official current Android/Play requirements, legal scope (especially India under-18), SDK permissions and capability revocation, non-content measurement semantics, fallback behavior, the privacy accountant/threat model, age assurance, deletion/retention, anti-competition copy and test design. Search for contradictions and harmful incentives. Independently inspect the full candidate copy bank for missing data, unsupported claims, age suitability, authenticity and trigger safety. Distinguish verified evidence, inference, proposed thresholds and untested behavior. Return severity-ranked findings with section/ID, source/evidence, reproduction or argument, concrete change, owner and PASS/BLOCK status. Reject any claim of tested behavior, legal clearance or DP guarantee without evidence. Re-review corrected spec. Only qualified independent reviewers can close legal/privacy/youth-safety gates; agent completion alone is insufficient.

### Second-pass challenge checklist

| Review question | Resolution in this specification | Status |
|---|---|---|
| Can a high rank unlock new jokes or rewards? | No rank/count milestones, neutral city copy, daily roast cap, separate consent | Specification resolved; runtime test open |
| Does an unreliable count exclude valid feed-time comparison? | Only metric quality matters; feed-time-only eligible, app-time-only excluded | Specification resolved |
| Could an unverified teen upload through adult eligibility? | Server-enforced scope, uncertainty/region deny, separate age assurance | Design gate open |
| Is a DP budget actually defined/proved? | No; formally specified as independent Phase 3 blocker, not false ε claim | BLOCK until privacy proof/review |
| Can deletion still work after rollover? | Retain scoped outstanding credentials, revoke and retry offline | Implementation and audit open |
| Can structural selectors read content accidentally? | Minimal capabilities, static/runtime content audit and explicit retrieval approval | G0 block until tested |
| Does a private band still create pressure? | Separate adult placement trial, teen phased safety review, stop signals | Research block |
| Can review/SDK or legal change silently break features? | Versioned capability and policy gates, fail closed, recheck before release | Implementation open |
| Are all cultural lines approved? | No, all draft, native and age review before runtime use | Content block |


## Appendix A. Complete tagged draft copy bank — 225 original candidates

100 global lines plus 25 each for five regional research packs. This is a revised, curated bank: retained and edited earlier ChatGPT lines, added new Taglish/UK and regional coverage, and adopted Gemini’s local-cultural design direction rather than importing its problematic rank/count-triggered lines. All entries are **draft**. Every roast requires explicit opt-in, age 18+ initially, review, and a maximum one per day; city roast rows are research-only and disabled in normal runtime. The `{band}` field means a formatted approximate 10-point percentile interval, never an exact rank. Facts and confidence labels must be displayed separately. No copied public quotations.

### en-001 — 100 lines

| ID | Locale | Surface | Trigger | Tone | Age floor | Status | Copy |
|---|---|---|---|---|---:|---|---|
| en-001-001 | en-001 | live | count_valid | plain | 13 | draft | ~{count} feed exposures · {minutes} min |
| en-001-002 | en-001 | live | time_only | plain | 13 | draft | {minutes} min in this app |
| en-001-003 | en-001 | live | count_estimated | plain | 13 | draft | About {count} observed exposures · {minutes} min |
| en-001-004 | en-001 | live | threshold | plain | 13 | draft | Your chosen check-in time is here. |
| en-001-005 | en-001 | live | paused | plain | 13 | draft | Tracking paused. |
| en-001-006 | en-001 | live | feed_time_valid | plain | 13 | draft | {minutes} min in this feed |
| en-001-007 | en-001 | live | threshold | playful | 13 | draft | Time check, not a time-out. |
| en-001-008 | en-001 | live | threshold | playful | 13 | draft | A tiny intermission, if you want one. |
| en-001-009 | en-001 | live | threshold | playful | 13 | draft | The plot can wait. |
| en-001-010 | en-001 | live | threshold | playful | 13 | draft | Still here on purpose? |
| en-001-011 | en-001 | live | threshold | playful | 13 | draft | Quick reality check: your time is yours. |
| en-001-012 | en-001 | live | threshold | playful | 13 | draft | Time check: the feed can wait. |
| en-001-013 | en-001 | live | threshold | playful | 13 | draft | One moment to choose the next one. |
| en-001-014 | en-001 | live | threshold | playful | 13 | draft | Autopilot check. |
| en-001-015 | en-001 | live | threshold | playful | 13 | draft | A good place for a scene change. |
| en-001-016 | en-001 | live | threshold | playful | 13 | draft | Pause menu: available. |
| en-001-017 | en-001 | live | threshold | roast | 18 | draft | This session forgot where the exit was. |
| en-001-018 | en-001 | live | threshold | roast | 18 | draft | The feed is allergic to end credits. |
| en-001-019 | en-001 | live | threshold | roast | 18 | draft | This scroll has more sequels than it needs. |
| en-001-020 | en-001 | live | threshold | roast | 18 | draft | The session is cooking without a recipe. |
| en-001-021 | en-001 | recap | session_end | plain | 13 | draft | Session complete: {minutes} min. |
| en-001-022 | en-001 | recap | session_end_count_valid | plain | 13 | draft | About {count} observed feed exposures this session. |
| en-001-023 | en-001 | recap | session_end | plain | 13 | draft | How did that session feel? |
| en-001-024 | en-001 | recap | session_end | plain | 13 | draft | Keep what worked. Change what didn't. |
| en-001-025 | en-001 | recap | session_end | plain | 13 | draft | Choose what you want to do next. |
| en-001-026 | en-001 | recap | session_end_time_only | plain | 13 | draft | Only app time was available for this session. |
| en-001-027 | en-001 | recap | session_end | playful | 13 | draft | Roll credits. |
| en-001-028 | en-001 | recap | session_end | playful | 13 | draft | That was a whole little episode. |
| en-001-029 | en-001 | recap | session_end | playful | 13 | draft | Back to the main menu. |
| en-001-030 | en-001 | recap | session_end | playful | 13 | draft | Plot twist: the rest of the day is still yours. |
| en-001-031 | en-001 | recap | session_end | playful | 13 | draft | The timeline can take a seat. |
| en-001-032 | en-001 | recap | session_end | playful | 13 | draft | No post-credit scene required. |
| en-001-033 | en-001 | recap | session_end | playful | 13 | draft | Was that the vibe you came for? |
| en-001-034 | en-001 | recap | session_end | playful | 13 | draft | The next chapter is up to you. |
| en-001-035 | en-001 | recap | session_end | playful | 13 | draft | Another scene to choose. |
| en-001-036 | en-001 | recap | session_end | playful | 13 | draft | A moment of entertainment, logged. |
| en-001-037 | en-001 | recap | session_end | roast | 18 | draft | This session had questionable pacing. |
| en-001-038 | en-001 | recap | session_end | roast | 18 | draft | The scroll arc could use an editor. |
| en-001-039 | en-001 | recap | session_end | roast | 18 | draft | The feed tried to turn a cameo into a trilogy. |
| en-001-040 | en-001 | recap | session_end | roast | 18 | draft | This episode had too many filler scenes. |
| en-001-041 | en-001 | city | rank_available | plain | 13 | draft | Approximate percentile band: {band} among participating users. |
| en-001-042 | en-001 | city | rank_available | plain | 13 | draft | {city} · private comparison |
| en-001-043 | en-001 | city | rank_available | plain | 13 | draft | Based on participating users, not everyone in the city. |
| en-001-044 | en-001 | city | rank_sparse | plain | 13 | draft | Not enough local participants yet. |
| en-001-045 | en-001 | city | rank_stale | plain | 13 | draft | Comparison unavailable until the next update. |
| en-001-046 | en-001 | city | rank_off | plain | 13 | draft | City comparison is off. |
| en-001-047 | en-001 | city | rank_available | playful | 13 | draft | Local context, not a contest. |
| en-001-048 | en-001 | city | rank_available | playful | 13 | draft | The city has a number. You have a choice. |
| en-001-049 | en-001 | city | rank_available | playful | 13 | draft | A little perspective from nearby. |
| en-001-050 | en-001 | city | rank_available | playful | 13 | draft | No trophies for this stat. |
| en-001-051 | en-001 | city | rank_available | playful | 13 | draft | Different days, different scrolling. |
| en-001-052 | en-001 | city | rank_available | playful | 13 | draft | It's a snapshot, not a scoreboard. |
| en-001-053 | en-001 | city | rank_available | playful | 13 | draft | Your next move is not a group project. |
| en-001-054 | en-001 | city | rank_available | playful | 13 | draft | The number has no final boss. |
| en-001-055 | en-001 | city | rank_sparse | playful | 13 | draft | The local sample needs more time, not more scrolling. |
| en-001-056 | en-001 | city | rank_off | playful | 13 | draft | Solo mode is a perfectly good mode. |
| en-001-057 | en-001 | city | rank_available | roast | 18 | draft_research_only | This session does not need a citywide press tour. |
| en-001-058 | en-001 | city | rank_available | roast | 18 | draft_research_only | The scroll arc doesn't need a sequel for the stats. |
| en-001-059 | en-001 | city | rank_available | roast | 18 | draft_research_only | This session can skip the awards ceremony. |
| en-001-060 | en-001 | city | rank_available | roast | 18 | draft_research_only | The feed's campaign for attention can end here. |
| en-001-061 | en-001 | equivalent | activity_fits | plain | 13 | draft | That time could fit {activity}. |
| en-001-062 | en-001 | equivalent | activity_fits | plain | 13 | draft | You chose {activity} as an alternative. |
| en-001-063 | en-001 | equivalent | activity_fits | plain | 13 | draft | About {units} × {activity} could fit in that time. |
| en-001-064 | en-001 | equivalent | activity_short | plain | 13 | draft | Try {activity}, if it suits you right now. |
| en-001-065 | en-001 | equivalent | activity_none | plain | 13 | draft | Choose an activity to compare with your time. |
| en-001-066 | en-001 | equivalent | activity_fits | plain | 13 | draft | This is an estimate, not a requirement. |
| en-001-067 | en-001 | equivalent | activity_fits | playful | 13 | draft | Alternate timeline: {activity}. |
| en-001-068 | en-001 | equivalent | activity_fits | playful | 13 | draft | A different use for the same minutes: {activity}. |
| en-001-069 | en-001 | equivalent | activity_fits | playful | 13 | draft | Side quest idea: {activity}. |
| en-001-070 | en-001 | equivalent | activity_fits | playful | 13 | draft | Plot B: {activity}. |
| en-001-071 | en-001 | equivalent | activity_fits | playful | 13 | draft | Another way to spend the time: {activity}. |
| en-001-072 | en-001 | equivalent | activity_short | playful | 13 | draft | Tiny quest, no boss fight: {activity}. |
| en-001-073 | en-001 | equivalent | activity_fits | playful | 13 | draft | Same time, different story: {activity}. |
| en-001-074 | en-001 | equivalent | activity_fits | playful | 13 | draft | A change of scenery could be {activity}. |
| en-001-075 | en-001 | equivalent | activity_fits | playful | 13 | draft | An option from your own playlist of things to do: {activity}. |
| en-001-076 | en-001 | equivalent | activity_fits | playful | 13 | draft | A little room for {activity}. |
| en-001-077 | en-001 | equivalent | activity_fits | roast | 18 | draft | The feed booked the slot; {activity} was also available. |
| en-001-078 | en-001 | equivalent | activity_fits | roast | 18 | draft | The scroll script forgot to cast {activity}. |
| en-001-079 | en-001 | equivalent | activity_fits | roast | 18 | draft | That episode had a rival: {activity}. |
| en-001-080 | en-001 | equivalent | activity_fits | roast | 18 | draft | The timeline isn't the only thing with a running time: {activity}. |
| en-001-081 | en-001 | win | goal_met | plain | 13 | draft | You met your chosen goal. |
| en-001-082 | en-001 | win | break_chosen | plain | 13 | draft | You chose a break. |
| en-001-083 | en-001 | win | activity_done | plain | 13 | draft | Activity marked complete. |
| en-001-084 | en-001 | win | goal_changed | plain | 13 | draft | Your goal has been updated. |
| en-001-085 | en-001 | win | return_after_gap | plain | 13 | draft | Welcome back. Start wherever you are. |
| en-001-086 | en-001 | win | checkin_done | plain | 13 | draft | You checked in with yourself. |
| en-001-087 | en-001 | win | goal_met | playful | 13 | draft | A win on your own terms. |
| en-001-088 | en-001 | win | break_chosen | playful | 13 | draft | Scene change, chosen by you. |
| en-001-089 | en-001 | win | activity_done | playful | 13 | draft | Side quest complete. |
| en-001-090 | en-001 | win | goal_met | playful | 13 | draft | A little moment of follow-through. |
| en-001-091 | en-001 | win | break_chosen | playful | 13 | draft | Manual mode restored. |
| en-001-092 | en-001 | win | checkin_done | playful | 13 | draft | Autopilot interrupted. |
| en-001-093 | en-001 | win | activity_done | playful | 13 | draft | A page in your own story. |
| en-001-094 | en-001 | win | goal_changed | playful | 13 | draft | New plan, same freedom. |
| en-001-095 | en-001 | win | return_after_gap | playful | 13 | draft | No lost streaks. Just today. |
| en-001-096 | en-001 | win | goal_met | playful | 13 | draft | You set the target. You made the call. |
| en-001-097 | en-001 | win | break_chosen | roast | 18 | draft | The feed's endless renewal got declined. |
| en-001-098 | en-001 | win | goal_met | roast | 18 | draft | The session's sequel request was denied. |
| en-001-099 | en-001 | win | break_chosen | roast | 18 | draft | The scroll arc can survive a commercial break. |
| en-001-100 | en-001 | win | activity_done | roast | 18 | draft | The timeline had to share the schedule. |

### hi-Latn-IN — 25 lines

| ID | Locale | Surface | Trigger | Tone | Age floor | Status | Copy |
|---|---|---|---|---|---:|---|---|
| hi-Latn-IN-001 | hi-Latn-IN | live | time_only | plain | 13 | draft | Is app mein {minutes} min hue. |
| hi-Latn-IN-002 | hi-Latn-IN | live | threshold | playful | 13 | draft | Bas ek check-in, phir tumhari marzi. |
| hi-Latn-IN-003 | hi-Latn-IN | live | threshold | playful | 13 | draft | Interval ka option hai, compulsory nahi. |
| hi-Latn-IN-004 | hi-Latn-IN | live | threshold | roast | 18 | draft | Ye scroll toh daily soap ka maha-episode ban gaya. |
| hi-Latn-IN-005 | hi-Latn-IN | recap | session_end | plain | 13 | draft | Is session ka time: {minutes} min. |
| hi-Latn-IN-006 | hi-Latn-IN | recap | session_end | playful | 13 | draft | Picture abhi baaki hai, par feed zaroori nahi. |
| hi-Latn-IN-007 | hi-Latn-IN | recap | session_end | playful | 13 | draft | Chalo, ab agla scene apni marzi ka. |
| hi-Latn-IN-008 | hi-Latn-IN | recap | session_end | roast | 18 | draft | Is scroll ki editing table pe kaafi kaam tha. |
| hi-Latn-IN-009 | hi-Latn-IN | city | rank_available | plain | 13 | draft | {city} ka comparison sirf tumhare liye hai. |
| hi-Latn-IN-010 | hi-Latn-IN | city | rank_available | playful | 13 | draft | Yeh mohalla match nahi, bas ek idea hai. |
| hi-Latn-IN-011 | hi-Latn-IN | city | rank_sparse | playful | 13 | draft | Local data abhi kam hai. Scroll badhane ki zaroorat nahi. |
| hi-Latn-IN-012 | hi-Latn-IN | city | rank_available | roast | 18 | draft_research_only | Is session ka scorecard gali cricket wala nahi hai. |
| hi-Latn-IN-013 | hi-Latn-IN | equivalent | activity_fits | plain | 13 | draft | Itne time mein {activity} bhi ho sakta tha. |
| hi-Latn-IN-014 | hi-Latn-IN | equivalent | activity_fits | playful | 13 | draft | Time ka alternate scene: {activity}. |
| hi-Latn-IN-015 | hi-Latn-IN | equivalent | activity_short | playful | 13 | draft | Chhota sa break idea: {activity}. |
| hi-Latn-IN-016 | hi-Latn-IN | equivalent | activity_fits | roast | 18 | draft | Feed ne poora slot le liya; {activity} bhi line mein tha. |
| hi-Latn-IN-017 | hi-Latn-IN | win | goal_met | plain | 13 | draft | Apna chuna hua goal poora hua. |
| hi-Latn-IN-018 | hi-Latn-IN | win | break_chosen | playful | 13 | draft | Apni marzi ka interval. |
| hi-Latn-IN-019 | hi-Latn-IN | win | activity_done | playful | 13 | draft | Kaam ho gaya, ab jo mann kare. |
| hi-Latn-IN-020 | hi-Latn-IN | win | break_chosen | roast | 18 | draft | Maha-episode ka extension cancel. |
| hi-Latn-IN-021 | hi-Latn-IN | live | count_estimated | plain | 13 | draft | Lagbhag {count} feed items · {minutes} min. |
| hi-Latn-IN-022 | hi-Latn-IN | recap | session_end_time_only | plain | 13 | draft | Sirf app ka time measure hua, feed ka count nahi. |
| hi-Latn-IN-023 | hi-Latn-IN | city | rank_available | plain | 13 | draft | {city} ke participating users mein approximate band: {band}. |
| hi-Latn-IN-024 | hi-Latn-IN | equivalent | activity_fits | playful | 13 | draft | Same time ka doosra plan: {activity}. Interval apni marzi ka. |
| hi-Latn-IN-025 | hi-Latn-IN | win | goal_changed | playful | 13 | draft | Naya plan set. Koi extra innings compulsory nahi. |

### pt-BR — 25 lines

| ID | Locale | Surface | Trigger | Tone | Age floor | Status | Copy |
|---|---|---|---|---|---:|---|---|
| pt-BR-001 | pt-BR | live | time_only | plain | 13 | draft | {minutes} min neste app. |
| pt-BR-002 | pt-BR | live | threshold | playful | 13 | draft | Opa, só uma conferida no tempo. |
| pt-BR-003 | pt-BR | live | threshold | playful | 13 | draft | Dá pra dar uma pausa, se quiser. |
| pt-BR-004 | pt-BR | live | threshold | roast | 18 | draft | Esse scroll já virou novela das nove. |
| pt-BR-005 | pt-BR | recap | session_end | plain | 13 | draft | Tempo desta sessão: {minutes} min. |
| pt-BR-006 | pt-BR | recap | session_end | playful | 13 | draft | Acabou o rolê no feed. E agora? |
| pt-BR-007 | pt-BR | recap | session_end | playful | 13 | draft | Bora escolher o próximo capítulo? |
| pt-BR-008 | pt-BR | recap | session_end | roast | 18 | draft | Esse episódio veio com enrolação de brinde. |
| pt-BR-009 | pt-BR | city | rank_available | plain | 13 | draft | Comparação privada em {city}. |
| pt-BR-010 | pt-BR | city | rank_available | playful | 13 | draft | É só uma referência, não vale taça. |
| pt-BR-011 | pt-BR | city | rank_sparse | playful | 13 | draft | Ainda não tem gente suficiente na comparação local. |
| pt-BR-012 | pt-BR | city | rank_available | roast | 18 | draft_research_only | Esse scroll não precisa de mesa-redonda. |
| pt-BR-013 | pt-BR | equivalent | activity_fits | plain | 13 | draft | Nesse tempo, caberia {activity}. |
| pt-BR-014 | pt-BR | equivalent | activity_fits | playful | 13 | draft | Outra ideia pro mesmo tempinho: {activity}. |
| pt-BR-015 | pt-BR | equivalent | activity_short | playful | 13 | draft | Um respiro rapidinho: {activity}. |
| pt-BR-016 | pt-BR | equivalent | activity_fits | roast | 18 | draft | O feed ocupou o horário nobre; {activity} também cabia. |
| pt-BR-017 | pt-BR | win | goal_met | plain | 13 | draft | Você cumpriu a meta que escolheu. |
| pt-BR-018 | pt-BR | win | break_chosen | playful | 13 | draft | Pausa por conta própria. Boa. |
| pt-BR-019 | pt-BR | win | activity_done | playful | 13 | draft | Missãozinha feita, do seu jeito. |
| pt-BR-020 | pt-BR | win | break_chosen | roast | 18 | draft | A novela do feed ficou sem o próximo capítulo. |
| pt-BR-021 | pt-BR | live | count_estimated | plain | 13 | draft | Cerca de {count} itens do feed · {minutes} min. |
| pt-BR-022 | pt-BR | recap | session_end_time_only | plain | 13 | draft | Só foi possível medir o tempo no app. |
| pt-BR-023 | pt-BR | city | rank_available | plain | 13 | draft | Faixa aproximada entre participantes de {city}: {band}. |
| pt-BR-024 | pt-BR | equivalent | activity_fits | playful | 13 | draft | Dava pra encaixar {activity} nesse intervalo, se você quisesse. |
| pt-BR-025 | pt-BR | win | goal_changed | playful | 13 | draft | Mudou o plano? Tranquilo, segue do seu jeito. |

### fil-PH — 25 lines

| ID | Locale | Surface | Trigger | Tone | Age floor | Status | Copy |
|---|---|---|---|---|---:|---|---|
| fil-PH-001 | fil-PH | live | time_only | plain | 13 | draft | {minutes} min sa app na ito. |
| fil-PH-002 | fil-PH | live | count_estimated | plain | 13 | draft | Mga {count} feed items · {minutes} min. |
| fil-PH-003 | fil-PH | live | threshold | playful | 13 | draft | Time check lang. Ikaw pa rin ang masusunod. |
| fil-PH-004 | fil-PH | live | threshold | playful | 13 | draft | Pahinga muna, kung trip mo. |
| fil-PH-005 | fil-PH | live | threshold | roast | 18 | draft | Parang may season two na agad ang feed. |
| fil-PH-006 | fil-PH | recap | session_end | plain | 13 | draft | Tapos ang session: {minutes} min. |
| fil-PH-007 | fil-PH | recap | session_end_time_only | plain | 13 | draft | App time lang ang nasukat. |
| fil-PH-008 | fil-PH | recap | session_end | playful | 13 | draft | Tapos na ang scroll. Ano ang next na ganap? |
| fil-PH-009 | fil-PH | recap | session_end | playful | 13 | draft | Commercial break, ikaw ang director. |
| fil-PH-010 | fil-PH | recap | session_end | roast | 18 | draft | May pa-extended edition itong feed, ah. |
| fil-PH-011 | fil-PH | city | rank_available | plain | 13 | draft | Tinatayang band sa mga kasali sa {city}: {band}. |
| fil-PH-012 | fil-PH | city | rank_available | plain | 13 | draft | Private comparison ito, hindi lahat ng taga-{city}. |
| fil-PH-013 | fil-PH | city | rank_available | playful | 13 | draft | Reference lang, hindi paligsahan. |
| fil-PH-014 | fil-PH | city | rank_sparse | plain | 13 | draft | Kulang pa ang kasaling local users. |
| fil-PH-015 | fil-PH | city | rank_available | roast | 18 | draft_research_only | Hindi kailangan ng trophy ceremony itong feed. |
| fil-PH-016 | fil-PH | equivalent | activity_fits | plain | 13 | draft | Kasya sana ang {activity} sa parehong oras. |
| fil-PH-017 | fil-PH | equivalent | activity_fits | playful | 13 | draft | Ibang ganap para sa oras na iyon: {activity}. |
| fil-PH-018 | fil-PH | equivalent | activity_short | playful | 13 | draft | Mini break muna? {activity}, kung gusto mo. |
| fil-PH-019 | fil-PH | equivalent | activity_fits | playful | 13 | draft | May space rin pala para sa {activity}. |
| fil-PH-020 | fil-PH | equivalent | activity_fits | roast | 18 | draft | Nag-reserve ang feed ng oras; puwede rin sanang {activity}. |
| fil-PH-021 | fil-PH | win | goal_met | plain | 13 | draft | Naabot mo ang sarili mong goal. |
| fil-PH-022 | fil-PH | win | activity_done | plain | 13 | draft | Minarkahan mong tapos ang activity. |
| fil-PH-023 | fil-PH | win | break_chosen | playful | 13 | draft | Ikaw ang nagpasya sa break. Ayos. |
| fil-PH-024 | fil-PH | win | goal_changed | playful | 13 | draft | Bagong plano? G lang, walang penalty. |
| fil-PH-025 | fil-PH | win | break_chosen | roast | 18 | draft | Walang extension ang episode ngayong break. |

### en-GB — 25 lines

| ID | Locale | Surface | Trigger | Tone | Age floor | Status | Copy |
|---|---|---|---|---|---:|---|---|
| en-GB-001 | en-GB | live | time_only | plain | 13 | draft | {minutes} min in this app. |
| en-GB-002 | en-GB | live | count_estimated | plain | 13 | draft | About {count} feed exposures · {minutes} min. |
| en-GB-003 | en-GB | live | threshold | playful | 13 | draft | Just a time check, carry on if you fancy. |
| en-GB-004 | en-GB | live | threshold | playful | 13 | draft | A little breather, if you like. |
| en-GB-005 | en-GB | live | threshold | roast | 18 | draft | This feed is rather fond of an encore. |
| en-GB-006 | en-GB | recap | session_end | plain | 13 | draft | Session finished: {minutes} min. |
| en-GB-007 | en-GB | recap | session_end_time_only | plain | 13 | draft | Only app time was available. |
| en-GB-008 | en-GB | recap | session_end | playful | 13 | draft | Right then. What are we doing next? |
| en-GB-009 | en-GB | recap | session_end | playful | 13 | draft | That is the end of this particular rabbit hole. |
| en-GB-010 | en-GB | recap | session_end | roast | 18 | draft | Could have done with a shorter director’s cut. |
| en-GB-011 | en-GB | city | rank_available | plain | 13 | draft | Approximate band among {city} participants: {band}. |
| en-GB-012 | en-GB | city | rank_available | plain | 13 | draft | This comparison is private and opt-in. |
| en-GB-013 | en-GB | city | rank_available | playful | 13 | draft | A bit of perspective, not a league table. |
| en-GB-014 | en-GB | city | rank_sparse | plain | 13 | draft | Not enough local participants for a comparison yet. |
| en-GB-015 | en-GB | city | rank_available | roast | 18 | draft_research_only | The feed does not need an awards night. |
| en-GB-016 | en-GB | equivalent | activity_fits | plain | 13 | draft | That time could also fit {activity}. |
| en-GB-017 | en-GB | equivalent | activity_fits | playful | 13 | draft | Another perfectly good shout: {activity}. |
| en-GB-018 | en-GB | equivalent | activity_short | playful | 13 | draft | Fancy a quick {activity}? |
| en-GB-019 | en-GB | equivalent | activity_fits | playful | 13 | draft | Same window, different plan: {activity}. |
| en-GB-020 | en-GB | equivalent | activity_fits | roast | 18 | draft | The feed booked the whole slot; {activity} had availability too. |
| en-GB-021 | en-GB | win | goal_met | plain | 13 | draft | You met the goal you chose. |
| en-GB-022 | en-GB | win | activity_done | plain | 13 | draft | Activity marked complete. |
| en-GB-023 | en-GB | win | break_chosen | playful | 13 | draft | Break on your terms. Fair play. |
| en-GB-024 | en-GB | win | goal_changed | playful | 13 | draft | New plan. No fuss. |
| en-GB-025 | en-GB | win | break_chosen | roast | 18 | draft | The feed’s request for extra time was declined. |

### es-MX — 25 lines

| ID | Locale | Surface | Trigger | Tone | Age floor | Status | Copy |
|---|---|---|---|---|---:|---|---|
| es-MX-001 | es-MX | live | time_only | plain | 13 | draft | {minutes} min en esta app. |
| es-MX-002 | es-MX | live | threshold | playful | 13 | draft | Nomás un chequeo del tiempo. |
| es-MX-003 | es-MX | live | threshold | playful | 13 | draft | Si se antoja, toca una pausa. |
| es-MX-004 | es-MX | live | threshold | roast | 18 | draft | Este scroll ya parece maratón de capítulos. |
| es-MX-005 | es-MX | recap | session_end | plain | 13 | draft | Esta sesión duró {minutes} min. |
| es-MX-006 | es-MX | recap | session_end | playful | 13 | draft | Se acabó el rato de feed. ¿Qué sigue? |
| es-MX-007 | es-MX | recap | session_end | playful | 13 | draft | Va, el siguiente plan lo eliges tú. |
| es-MX-008 | es-MX | recap | session_end | roast | 18 | draft | La trama del feed tuvo demasiado relleno. |
| es-MX-009 | es-MX | city | rank_available | plain | 13 | draft | Comparación privada de {city}. |
| es-MX-010 | es-MX | city | rank_available | playful | 13 | draft | Es una referencia, no una reta. |
| es-MX-011 | es-MX | city | rank_sparse | playful | 13 | draft | Todavía faltan datos locales. No hace falta scrollear más. |
| es-MX-012 | es-MX | city | rank_available | roast | 18 | draft_research_only | Este scroll no necesita narrador de partido. |
| es-MX-013 | es-MX | equivalent | activity_fits | plain | 13 | draft | En ese rato cabía {activity}. |
| es-MX-014 | es-MX | equivalent | activity_fits | playful | 13 | draft | Otro plan para esos minutos: {activity}. |
| es-MX-015 | es-MX | equivalent | activity_short | playful | 13 | draft | Un ratito para {activity}, si te late. |
| es-MX-016 | es-MX | equivalent | activity_fits | roast | 18 | draft | El feed apartó todo el horario; {activity} también cabía. |
| es-MX-017 | es-MX | win | goal_met | plain | 13 | draft | Cumpliste la meta que elegiste. |
| es-MX-018 | es-MX | win | break_chosen | playful | 13 | draft | Pausa a tu modo. Va. |
| es-MX-019 | es-MX | win | activity_done | playful | 13 | draft | Misión hecha, sin hacer tanto ruido. |
| es-MX-020 | es-MX | win | break_chosen | roast | 18 | draft | El feed se quedó sin tiempo extra. |
| es-MX-021 | es-MX | live | count_estimated | plain | 13 | draft | Unos {count} elementos del feed · {minutes} min. |
| es-MX-022 | es-MX | recap | session_end_time_only | plain | 13 | draft | Solo se pudo medir el tiempo en la app. |
| es-MX-023 | es-MX | city | rank_available | plain | 13 | draft | Rango aproximado entre participantes de {city}: {band}. |
| es-MX-024 | es-MX | equivalent | activity_fits | playful | 13 | draft | Entre plan y plan, también cabía {activity}. |
| es-MX-025 | es-MX | win | goal_changed | playful | 13 | draft | Cambio de plan, sin bronca. |

## Appendix B. Mechanical validation and final priorities

Automated document-content checks: **225 unique copy IDs; 6 locale packs; required 100 global and 25 per regional pack; all five surfaces and three tones represented in every locale; all placeholders within the declared allowlist; all roast rows age floor 18; city roast rows research-only.** These checks do not validate natural language, age suitability, review approval or app behavior. Independent model/human verification remains open.

### Three things to build first

1. Honest live measurement and safe overlay, with a real-device, policy-cleared fallback.
2. User-controlled off-ramp, recap, time exchange and vetted voice packs, using local-first privacy.
3. Optional private live city context only after formal privacy, legal and staged behavioral validation.

### Three things to cut

1. Public minor profiles, exact teen rankings, adult board in MVP, chat and overtaking alerts.
2. Scroll-volume rewards, punitive streaks, escalating roasts, endless in-app games and ad/behavioral-tracker SDKs.
3. Unsupported exact post counts, GPS, false anonymity claims and any bypass of OS/age/legal safeguards.

### Codex handoff

Use this MD, including Appendix A, as the complete initial brief. Derive the named files/tables in section 11; start by writing the Phase 0 feasibility checklist and evidence plan. Treat every open gate as open. Do not build downstream ranking or ship unsupported features while blockers remain.
