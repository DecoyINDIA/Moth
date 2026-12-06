# Moth compliance and platform release matrix

Reviewed 2026-12-01. This is an engineering applicability register, not legal advice, certification, or authorization to distribute. Real comparisons remain disabled for all ages; unverified monitoring remains disabled. Each release must refresh primary sources and obtain the applicable external reviews. Unknown jurisdiction or age cannot grant a gated capability.

## Current verified constraints and decisions

| Area | Verified primary-source point | Product/release control | Status and remaining review |
|---|---|---|---|
| Google Play target API | Phone new apps/updates target API 36+ from 2026-08-31 [C1] | Pin compatible toolchain, inspect merged manifest | Build evidence required; recheck at submission |
| Accessibility API | General monitoring apps do not qualify as accessibility tools; separate prominent disclosure/affirmative consent and declaration/review apply [C2] | `isAccessibilityTool=false`; narrow event access; no gesture/screenshot/auto-scroll capability | Play declaration, demonstration video and review unavailable |
| Android protection | Android 17 Advanced Protection removes non-tool accessibility access [C3] | Treat loss as unavailable; stop affected observation/overlay | No bypass; device validation open |
| 16 KB compatibility | Native dependencies need compatible layout; pure Java/Kotlin still should be tested [C4] | Inspect all transitive native artifacts | Artifact/device evidence required |
| Age Signals | Beta; compliance/age-appropriate purposes only; no analytics or user profiling [C5] | No assumption of worldwide verification; no automatic optional SDK initialization | No production integration approved |
| United States COPPA | Rule concerns services directed to under-13s or actual-knowledge collection; 2025 amendments generally required compliance by 2026-04-22 [C6] | Under-13 informational exit; no behavioral collection/monitoring or age-change encouragement | Mixed-audience applicability, state teen laws and assurance require counsel |
| EU/EEA GDPR | Article 8 consent age is 16 by default, reducible by Member State to ≥13, where its consent-based service conditions apply [C7] | Country-specific lawful basis and parental-authority analysis; data minimization and rights | Do not treat every 13-year-old as consent-capable or every processing activity as consent-based |
| UK Children's Code | Best interests, child DPIA, high privacy defaults, minimized data, profiling off absent compelling child-interest reason [C8] | Conservative defaults and separate optional choices | Scope, DPIA and proportional assurance need qualified review |
| India DPDP Act | §9 child processing includes verifiable parental consent and restrictions on harmful processing/tracking, with prescribed exceptions [C9] | Under-18 monitoring/comparison disabled absent documented clearance | Consent or local-only architecture alone is not clearance |
| India commencement | G.S.R.843(E) schedules §§7–10 18 months after publication dated 2025-11-13 [C10] | Treat 2027-05-13 as calculated scheduled date, subject to current legal confirmation | Do not claim §9 already commenced on 2026-12-01 |
| India DPDP Rules | Rules phase in; Rules 6/8 retention and Rules 10/12 child consent/exceptions need scope review [C11] | No universal short-retention or exemption claim | Reconcile proposed minimal telemetry with applicable retention before collection |
| Brazil | Supplied report identifies LGPD/ECA Digital obligations | Default deny real minor participation | Current local applicability, assurance, notice and transfer review not completed |
| Australia | Supplied report identifies age restrictions for covered social platforms and developing child privacy rules | Do not help bypass platform age restrictions | Utility applicability and current final rules not verified in this pass |
| Mexico, Philippines and other regions | Language availability does not establish legal eligibility | Global neutral language fallback; deny unapproved real teen features | Country-specific review required |

The EU official search extract was available, but direct page access encountered an access challenge. India Act search text was available, but the direct PDF fetch timed out. These limits are recorded rather than described as full-text independent legal verification. The original MeitY commencement and Rules PDFs were directly opened. A reported October 2026 removal-of-difficulties order and Rules corrigenda need the latest official consolidated-text check by counsel; no date or exemption change is assumed.

## Scope and age decision model

Since MTH-033 Moth asks only whether the person is 13 or older; it collects no age band and no residence, and the comparison city is read from the time zone setting. A time zone does not prove residence, and the self-declared 13+ answer is configuration, not verified age assurance. A 13+ answer maps to an unknown band, so the band rows below stay denied. Both answers are offered with equal weight, and changing an answer goes through the same neutral question. Local configuration must not be repurposed for analytics. Age correction is accessible and neutral, never framed as an invitation to choose an older age.

| State | Informational/manual experience | Observation | Real comparison |
|---|---|---|---|
| Unknown age or residence | Allowed scope only, no passive monitoring | Denied | Denied |
| Under 13 | Informational route; no monitoring/cloud enrollment | Denied | Denied |
| 13–15 | Local design only where cleared | Denied until regional legal/policy and detector gates pass | Denied until all privacy/behavior/legal/measurement gates pass |
| 16–17 | Same controls; separate age-specific study | Denied until regional legal/policy and detector gates pass | Denied until separate age-specific approval |
| Adults | Local tools and explicitly labeled synthetic lab | Unverified detectors remain denied | Denied until formal privacy, measurement and legal gates pass |

Lab synthetic scenarios are not research with people and do not establish adult or teen clearance. Never send a real session as a synthetic fixture.

## Required release evidence

Before public distribution, the release owner must obtain and archive:

1. Named legal entity/controller, contact route, privacy notice and applicable terms matching the actual build.
2. Country and age scope, lawful bases, consent/assent/parental authorization where required, proportionate assurance, rights and appeals process.
3. DPIA/child best-interest and threat assessments; formal comparison disclosure analysis before any real activation.
4. Approved retention, deletion, incident response, subprocessors and cross-border transfer arrangements.
5. Play target audience, content rating, Data Safety, AccessibilityService declaration/video, foreground-service/overlay justifications if used, and account deletion provisions if account creation is introduced.
6. Current app/developer verification and testing requirements for the actual Play account; no blanket assumption that a particular tester count applies.
7. Device/OS/feed compatibility evidence and verified permission-denial/revocation behavior.
8. Explicit authorization for public deployment, production signing, and store submission.

An independent agent's engineering PASS is not legal, platform, or ethics approval. A closed-track acceptance does not guarantee production approval. No field in a remote configuration may relax these constraints without a reviewed, versioned eligibility decision and applicable new consent.

Since MTH-043 the release build enables the AccessibilityService for the estimated counter (structural window and scroll events in five named apps, `canRetrieveWindowContent=false`, no gestures or screenshots, `isAccessibilityTool=false`), behind an in-app prominent disclosure with an affirmative "Agree and open settings" step. The verified-detector path inside the same service still has no approved profile or permit issuer. A disabled component is not assumed to exempt the final APK from Google Play accessibility declarations or review. Confirm the actual submitted manifest, declarations and disclosure scope with the current Play requirements before distribution; do not enable the component to make a review demo appear complete.

## Primary sources

- C1: [Android target API requirement](https://developer.android.com/google/play/requirements/target-sdk).
- C2: [Google Play AccessibilityService policy](https://support.google.com/googleplay/android-developer/answer/10964491).
- C3: [Google Android security/privacy 2026](https://blog.google/security/whats-new-in-android-security-privacy-2026/).
- C4: [Android 16 KB page support](https://developer.android.com/guide/practices/page-sizes).
- C5: [Play Age Signals terms/overview](https://developer.android.com/google/play/age-signals/overview).
- C6: [FTC final COPPA amendments](https://www.govinfo.gov/content/pkg/FR-2025-04-22/html/2025-05904.htm); [FTC COPPA guidance](https://www.ftc.gov/business-guidance/resources/complying-coppa-frequently-asked-questions).
- C7: [GDPR official text](https://eur-lex.europa.eu/eli/reg/2016/679/).
- C8: [ICO Children's Code standards](https://ico.org.uk/for-organisations/uk-gdpr-guidance-and-resources/childrens-information/childrens-code-guidance-and-resources/age-appropriate-design-a-code-of-practice-for-online-services/code-standards/).
- C9: [India DPDP Act official PDF](https://www.indiacode.nic.in/bitstream/123456789/22037/1/a2023-22.pdf).
- C10: [MeitY G.S.R.843(E), commencement](https://www.meity.gov.in/static/uploads/2025/11/c56ceae6c383460ca69577428d36828b.pdf).
- C11: [MeitY G.S.R.846(E), Rules](https://www.meity.gov.in/static/uploads/2025/11/53450e6e5dc0bfa85ebd78686cadad39.pdf).

The source links document the reviewed constraints. Product-specific applicability, exceptions and adequacy remain open until qualified review.
