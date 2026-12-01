# Moth research and decision traceability

Status: research ingested; product efficacy, detector accuracy, cultural authenticity, legal applicability, and real comparison safety remain unverified. Reviewed 2026-12-01. The implementation ledger records code and test completion separately.

## Authority and provenance

MOTH-MASTER-001 v2.0 is the controlling mandate. Moth is the product name; PulseBar is an archival research codename. The complete supplied combined brief, including 225 draft copy entries, was inspected. Its publication-safe source is [research/SOURCE_BRIEF.md](research/SOURCE_BRIEF.md). The underlying Gemini PDF and earlier ChatGPT report were not separately attached; references to their contents remain the combined brief's reported findings.

The source archive preserves its original recommendations and marks the mandate's precedence. The import removed individual public social-post links and account identifiers from source row B8; these were unnecessary language leads with unknown ages. No credentials or participant records were found. The original attachment was not modified. The archive header records its SHA-256. A source's presence is not proof that its claims apply to Moth.

## Decisions and conflicts resolved

| Topic | Current controlling treatment | Reason |
|---|---|---|
| Name | Moth throughout product; PulseBar only as archived provenance | Explicit user decision |
| City comparison | Live during an active session when eligible and trustworthy; no weekly reveal | Explicit mandate |
| Placement | Configurable research variable; one-tap and visible placement are candidates | Report's one-tap choice was not accepted as final |
| Refresh | Parameterized experimental cadence; 15 minutes is a candidate, not production policy | Freshness, disclosure risk, battery, and cost require evidence |
| Exact ordinal | Synthetic-only demonstration until measurement, disclosure safety, regional and behavioral gates pass | An illustrative `#37` is not permission to expose real teen activity |
| Initial feeds | Prototype Instagram Reels and X independently | Mandate takes precedence over report's X-last proposal; no pixel-to-post estimates |
| Measurements | Measured items, qualified feed time, app time, and unknown intervals remain distinct | Count and timing accuracy must be separately verified |
| Completion | A functional local subset is useful but does not satisfy the whole mandate | All remaining unblocked tasks still required |
| Minor monitoring | Default denied without applicable documented regional clearance | Privacy/release gates remain controlling |
| Real comparisons | Disabled for all ages until the corresponding external proofs and approvals exist | No reviewed production privacy mechanism or behavioral evidence exists |
| Copy | Imported drafts retained as drafts; neutral fallback and explicit tone choice | Schema validity is not cultural or age-safety approval |
| SDK | Phone build must target at least API 36 under currently verified Play rule | [S1] |
| India dates | Child provisions scheduled after phased commencement, not declared already in force | Primary Gazette [S8–S10] controls over summaries |

Engineering defaults such as minSdk 30, exposure dwell thresholds, a 04:00 comparison-day boundary, history retention, cohort floors, and battery budgets are documented choices or proposals. They are not research findings. Any change needs rationale and relevant tests; it must not relax privacy or release gates silently.

## Evidence categories

- **Requirement:** established by the user; confidence refers to the requirement's authority, not effectiveness.
- **Verified constraint:** current primary documentation supports the stated platform/legal rule; product applicability or approval may still be unresolved.
- **Related evidence:** research addresses a different intervention or population; extrapolation is explicitly limited.
- **Hypothesis / proposal:** requires Moth-specific validation.
- **Unverified lead:** retained for investigation; not used to support an efficacy, legal-clearance, or authenticity claim.

## Traceability matrix

| ID | Finding and source | Confidence / type | Product implication | Proposed implementation | Acceptance criteria | Validation method | Remaining uncertainty |
|---|---|---|---|---|---|---|---|
| R01 | Make scrolling visible without moral judgment (mandate §§3–6; brief §2) | High / requirement | Core experience emphasizes awareness and choice | Live metric presentation and intentional recap | No coercive lockout or shame language; pause and dismiss work | UI, behavior, and copy review | Whether awareness improves |
| R02 | Overlay visibility may improve self-awareness (brief §§2,9) | Low / hypothesis | Retain optional overlay | Event-driven display with truthful measurement labels | No unsupported metric shown as verified | Technical accuracy plus adult study | Efficacy and habituation |
| R03 | Humor may improve receptiveness (brief §§6,9) | Low / hypothesis | Plain default; optional playful | Deterministic reviewed copy resources | Neutral fallback; no rank/count reward triggers | Copy lint and independent age/locale study | Dated slang; cultural fit |
| R04 | Private live city context might help or harm (brief §§5,9) | Low / hypothesis | Real comparison gated | Synthetic contract and session-live UI first | Synthetic label visible; no real activity ingestion | Contract tests; later privacy and adult studies | Competitive escalation, anxiety, disclosure |
| R05 | One-tap placement proposal (brief §§3,5) | Unvalidated / proposal | Do not bake into product mandate | Compare visible and expanded variants in approved research | Same metric/cadence across placement arms | Ethical usability and randomized study | Better placement unknown |
| R06 | 15-minute snapshot proposal (brief §5) | Unvalidated / proposal | Cadence remains configurable | Bounded session updates with freshness and expiry | Stale state cannot look current; no per-swipe networking | Fake-clock tests, battery/network profiling, privacy accounting | Acceptable live privacy–utility tradeoff |
| R07 | Personalized alternatives may help reflection (brief §7) | Low / hypothesis | User selects meaningful activities | Editable estimated duration and `could fit` language | No claims of time saved or completed outcomes | Arithmetic tests and comprehension study | Individual estimate accuracy |
| R08 | Regional copy may improve relevance (brief §6) | Low / hypothesis | Locale, tone, residence, city are separate | Six draft packs, global neutral fallback | Missing/unreviewed copy never escalates tone | Resource tests and native review | No native review completed |
| R09 | Respect/autonomy related evidence (brief B3) | Moderate / related evidence | Offer choice, avoid patronizing correction | Neutral permission decline and recap | No guilt or implied intelligence judgments | Interaction review | Does not validate rank design |
| R10 | Norm comparisons can backfire (brief B2) | Moderate / related evidence | Monitor light-user escalation | Predefined harm outcomes and stop rules | Credible chasing stops affected arm | Independent behavioral protocol | Energy-domain study is not teen-feed evidence |
| R11 | App-opening nudges can affect openings (brief B1) | Moderate / related evidence | Investigate timing without effect claims | Optional user-selected check-in | No claim of proven reduction in feed minutes | Separate Moth experiment | Different intervention/population |
| R12 | Target API 36 phone submissions after 2026-08-31 [S1] | High / verified constraint | Reproducible current build | Target SDK ≥36, pinned compatible toolchain | Manifest matches current requirement | Build/manifest inspection; release recheck | Future policy updates |
| R13 | Non-tool accessibility requires disclosure/consent/review [S2] | High / verified constraint | Use truthful permission education | `isAccessibilityTool=false`; no content or automatic input | Separate affirmative consent; declaration and review evidence | Source/manifest review plus Play review | Approval not established |
| R14 | Android 17 Advanced Protection removes non-tool access [S3] | High / verified platform statement | Capability loss must fail closed | Stop measurement/hide overlay on disconnect | No prompt to weaken protection; no auto-regrant | Device revocation scenarios | OEM and device behavior untested |
| R15 | Accessibility indices are not guaranteed feed items (brief §4; Android API references) | High / technical limitation | Detector capabilities per version | Structural synthetic fixtures; allowlist only validated layouts | Unknown layout stops unreliable counting | Manual tallies and privacy-safe fixtures | Real app versions unavailable |
| R16 | No content collection (mandate §19; brief §4) | High / requirement | Prevent prohibited API access | Event metadata allowlist; no text/tree/screenshot logging | No handles, captions, media, fingerprints or raw events stored/sent | Static audit, device logs and traffic inspection | OS event objects can still contain unread fields |
| R17 | App time is not feed time (brief §4) | High / metric definition | Never rank foreground-app fallback | Typed metric eligibility and unknown intervals | App-time-only cannot enter feed comparison | Unit/property and integration tests | Usage-event delay on real devices |
| R18 | 95% count agreement and duration within 2% or 2s (mandate §20) | Proposed engineering gate | No release accuracy claim without data | Per-device/feed/version validation report | All declared scenarios assessed; no systematic overcount | Manual tally/stopwatch repeated device runs | Threshold is not universal accuracy proof |
| R19 | k≥100 does not establish privacy (brief §1,5; [S7]) | High / privacy limitation | Floor plus independent mechanism review | Synthetic bands; real path hard disabled | Repeated queries/joins/departures cannot bypass gating | Threat model, attack tests, formal expert assessment | No approved DP mechanism/accountant |
| R20 | Rotating tokens can still link (brief §§1,5) | High / privacy limitation | Treat pseudonyms as personal data | Minimal records, short approved retention, separate consent | No anonymity claim; no payload/IP/token logs | Linkability analysis and infrastructure audit | Edge and eligibility-service metadata |
| R21 | Play Age Signals is beta and purpose-limited [S4] | High / verified constraint | No global age assurance assumption | Optional integration only after reviewed scope | Missing/conflicting/revoked signal denies gated action | Policy tests, documented terms review | API and legal jurisdiction availability |
| R22 | GDPR consent threshold varies 13–16 where Article 8 applies [S5] | High / verified rule; applicability open | No universal teen age gate | Per-country legal policy record | Unknown jurisdiction cannot grant real comparison | Counsel review; policy tests | Lawful basis and national provisions |
| R23 | UK code calls for high privacy defaults and child DPIA [S6] | High / verified guidance | Minimize child data and manipulation | Off defaults, accessible notices, deletion | No privacy weakening nudge; documented DPIA | Privacy expert and UX review | Scope and adequate assurance |
| R24 | India §9 prohibits child tracking subject to exceptions; phased commencement [S8–S10] | High / verified text; applicability open | India under-18 observation/comparison denied absent clearance | Separate residence and age gate | Consent toggle alone cannot authorize child tracking | Counsel review of Act, Rules, exceptions and dates | Local-only scope, exceptions, later amendments |
| R25 | COPPA amendments effective 2025 with 2026 compliance date [S11] | High / verified rule; applicability open | Under-13 unsupported; avoid collecting first | Informational route without monitoring/upload | Under-13/unknown cannot activate observation or cohort | Gate tests and legal review | US state teen laws remain separate |
| R26 | 225 copy candidates are all drafts (brief Appendix A) | High / source inventory | Preserve provenance; do not call approved | Versioned review metadata and placeholder contracts | All IDs unique; city roasts disabled | Mechanical import checks; editor/native review | Tone quality and legal translation |
| R27 | Detailed history local by default (mandate §16) | High / requirement | Useful accountless offline core | Keystore-backed encrypted session file; local preferences | Offline core works; no INTERNET in local variant | Storage, backup, merged-manifest and offline tests | Device crypto/recovery validation |
| R28 | APK/battery/RSS numbers in brief are not measured (brief §4) | High / limitation | Report actual results only | Device profiling plan and explicit budgets | No theoretical value marked measured | Android benchmarks and paired runs | Device access unavailable |
| R29 | 16 KB compatibility applies to native dependencies [S12] | High / verified constraint | Inspect final artifact, not source language alone | Pure Kotlin/Java preferred; audit transitive native libraries | Correct package alignment and 16 KB smoke test | APK analysis and emulator/device test | Native transitive dependencies may change |
| R30 | Short comparison retention must respect regional duties [S10] | High / verified text; application open | Do not promise universal deletion SLA | Retention/exception register before production | Approved retention and truthful deletion states | Counsel plus deletion/backup tests | India Rules 6/8 retention scope and commencement |

## Primary-source refresh register

Opened/checked 2026-12-01 unless explicitly stated otherwise. These facts do not constitute legal clearance, platform approval, or a complete legal survey.

| ID | Source | Verified use / limitation |
|---|---|---|
| S1 | [Android target SDK requirement](https://developer.android.com/google/play/requirements/target-sdk) | API 36 phone new/update submission requirement since 2026-08-31 |
| S2 | [Play AccessibilityService API policy](https://support.google.com/googleplay/android-developer/answer/10964491) | Non-tool classification, separate disclosure, affirmative consent, declaration and review |
| S3 | [Google Android security/privacy 2026](https://blog.google/security/whats-new-in-android-security-privacy-2026/) | Android 17 Advanced Protection restriction; actual device behavior still needs testing |
| S4 | [Play Age Signals overview](https://developer.android.com/google/play/age-signals/overview) | Beta; permitted age-appropriate compliance use, not analytics/profiling |
| S5 | [GDPR official text](https://eur-lex.europa.eu/eli/reg/2016/679/) | Official search extract verified Article 8; direct open encountered access challenge; full national legal review open |
| S6 | [ICO Children's Code standards](https://ico.org.uk/for-organisations/uk-gdpr-guidance-and-resources/childrens-information/childrens-code-guidance-and-resources/age-appropriate-design-a-code-of-practice-for-online-services/code-standards/) | Best interests, DPIA, age-appropriate design, high privacy, minimization and profiling defaults |
| S7 | [NIST SP 800-226](https://www.nist.gov/publications/guidelines-evaluating-differential-privacy-guarantees) | Retained official review reference; no claimed Moth privacy guarantee |
| S8 | [DPDP Act official text](https://www.indiacode.nic.in/bitstream/123456789/22037/1/a2023-22.pdf) | Official search extract verified §9; direct open timed out; latest corrected consolidation requires counsel check |
| S9 | [MeitY commencement Gazette G.S.R.843(E)](https://www.meity.gov.in/static/uploads/2025/11/c56ceae6c383460ca69577428d36828b.pdf) | §§7–10 scheduled 18 months after publication dated 2025-11-13; calculated date 2027-05-13 |
| S10 | [MeitY DPDP Rules G.S.R.846(E)](https://www.meity.gov.in/static/uploads/2025/11/53450e6e5dc0bfa85ebd78686cadad39.pdf) | Phasing, child-consent rule and exceptions; one-year retention provisions require scope review |
| S11 | [FTC final COPPA amendments, Federal Register](https://www.govinfo.gov/content/pkg/FR-2025-04-22/html/2025-05904.htm) | Effective 2025-06-23; general compliance 2026-04-22; under-13 scope, retention and security obligations |
| S12 | [Android 16 KB support](https://developer.android.com/guide/practices/page-sizes) | Java/Kotlin-only apps support 16 KB; indirect native libraries must be checked and devices tested |

## Open validation work

No minors have been recruited, contacted, studied, or monitored by this work. No primary behavioral experiment, privacy certification, qualified legal sign-off, native-language approval, Play review, or device detector validation has occurred. The [ethical evaluation plan](ETHICAL_EVALUATION.md), [privacy assessment](PRIVACY.md), and [compliance matrix](COMPLIANCE.md) define the remaining evidence. An independent agent can review engineering work; it cannot substitute for qualified legal, youth-safety, or formal privacy approval.
