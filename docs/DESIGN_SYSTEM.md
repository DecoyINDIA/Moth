# Moth design system

Status: implemented Compose source and original vector artwork. The MTH-016 host build passes and all 32 previews have been regenerated against 18 UI/resource inputs. Independent review verified the complete image/tree/source binding and returned **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS**: 29 PNGs are unchanged, and all three changed Today/RTL/populated frames were individually opened. The preceding `baf3df91` API 36 appearance test failed its strict text-overflow assertion before producing native captures. The source-reviewed navigation candidate reserves measured label width and height, but still requires the same native rerun. Historical onboarding captures and computed color checks remain limited to their recorded source and scope. Physical-device, TalkBack, keyboard, motion and overlay gates remain open.

## Product decisions

Moth is the product name. PulseBar is the attached report's research codename. The working brand line is “Moths have flames. We have feeds.” Live city context remains part of the active session when eligibility, measurement, privacy, and safety gates are satisfied. One-tap-only placement and a 15-minute refresh are research proposals, not fixed interface requirements. This build visibly keeps real comparisons and unverified feed detectors disabled.

The interface puts session time first, with ordinary text labels for what was measured. Manual time, app time, and measured feed time have separate labels. No count is shown when unavailable. The synthetic overlay and comparison lab are labeled at the point of display and never populate personal history.

## References inspected

Mobbin currently exposes iOS and web references through this connection. Every reference below is **iOS**, adapted as a structural reference for native Android. Static screenshots do not establish animation behavior, usability, accessibility compliance, user preference, or behavioral benefit. No third-party branding, screenshots, typefaces, or interface assets are bundled.

| Reference inspected | Visible evidence | Moth decision |
|---|---|---|
| [Snapchat onboarding](https://mobbin.com/flows/2b9e4803-bbdc-47c9-b67f-23e48db02229?tab=screens&utm_source=chatgpt&utm_medium=ai-assistant&utm_source_platform=mcp), preview positions 1, 8, 14, 21, 27 of 27 | Username and password steps show a step label and one primary Continue action. The inspected previews do not represent review of all 27 screens. | Short configuration steps with visible progress. Moth remains accountless and does not collect those credential fields. |
| [Spotify notification settings](https://mobbin.com/screens/f4eb047f-0ac3-4647-bc82-fada8524b37f?utm_source=chatgpt&utm_medium=ai-assistant&utm_source_platform=mcp) | Flat rows pair a setting name with its current channels or Off state. | Settings rows show current age band, residence, voice pack, or city before opening the choice. |
| [Spotify download limits](https://mobbin.com/screens/fd87952f-3aa5-470e-b125-3d63d7c72824?utm_source=chatgpt&utm_medium=ai-assistant&utm_source_platform=mcp) | A short explanation precedes radio choices. | Retention, theme, and region choices explain their purpose and show the selected value. |
| [Headspace optional nudges](https://mobbin.com/screens/f4d4386a-2307-47d1-8fb7-a0999c8d7a9b?utm_source=chatgpt&utm_medium=ai-assistant&utm_source_platform=mcp) | The shown toggle is off, with Save and Maybe later actions. | Optional access has a clear decline path. Moth does not request health data. This is a permission-choice structure reference only. |
| [stoic. permission education](https://mobbin.com/screens/120b8a3e-51b0-4c7a-a1ec-f94ecf919e8b?utm_source=chatgpt&utm_medium=ai-assistant&utm_source_platform=mcp) | The screen explains its mindful-reminder function before the Screen Time permission step. | Separate explanations for accessibility, app-time access, and overlay access before Android settings. |
| [Duolingo onboarding](https://mobbin.com/screens/fd400ad7-c96a-4895-938c-0963a5b3168a?utm_source=chatgpt&utm_medium=ai-assistant&utm_source_platform=mcp) | A progress bar and a clear next action frame one configuration step. | Keep onboarding progress visible. No streaks, mascot pressure, rewards for session length, or copied illustration. |
| [Discord typing-indicator customization](https://mobbin.com/screens/d1604eac-114e-4955-8950-ef3663b2de05?utm_source=chatgpt&utm_medium=ai-assistant&utm_source_platform=mcp) | A preview sits above separate animation and text choices. | Show a clearly labeled voice preview alongside tone and pack choices. Runtime session copy remains plain while cultural drafts await approval. |
| [Discord notification choices](https://mobbin.com/screens/b49ee8f7-13c5-4364-b208-fa33a26a6f28?utm_source=chatgpt&utm_medium=ai-assistant&utm_source_platform=mcp) | Selectable choices include a name and short explanation. | Pair choices with a consequence, especially permissions and tone. This screen does not establish privacy protection. |
| [Atoms home](https://mobbin.com/screens/40bfa1f9-bfd4-43fc-9dae-4ec671814404?utm_source=chatgpt&utm_medium=ai-assistant&utm_source_platform=mcp) | A single prominent activity dominates the page above a short bottom navigation. | One session surface on Today. Exclude the reference's streak badge, decorative shadow, and habit-performance framing. This is a layout structure reference. |

Two targeted Roblox searches returned other apps, so no Roblox screen is claimed as inspected. Opal home returned no results. The broader wellbeing query returned Atoms and Headspace. These gaps do not justify invented reference observations.

## Visual tokens

The palette is warm paper, charcoal, and a muted leaf accent. Violet identifies preview surfaces, not danger or performance. The original geometric moth has two broad upper wings, two smaller lower wings, and a central stem. It appears at entry, in the wordmark, and on a few empty/informational surfaces; it does not react to scrolling or deteriorate.

| Semantic token | Light | Dark |
|---|---|---|
| Background / surface | `#F7F5EE` | `#191C17` |
| Primary text | `#20231D` | `#EDEEE4` |
| Secondary text | `#555A4D` | `#BFC5B5` |
| Primary action | `#42561F` | `#CADF98` |
| On primary action | `#FFFFFF` | `#26350F` |
| Primary container | `#DCEAB4` | `#35451D` |
| On primary container | `#1C2B0A` | `#DFEDBF` |
| Secondary container | `#E8E2F4` | `#454055` |
| On secondary container | `#29243B` | `#EAE3F7` |
| Surface container | `#F0EEE6` | `#22261F` |
| Outline | `#757A6B` | `#929B85` |
| Quiet separator | `#CED1C2` | `#444C3C` |
| Destructive action | `#A23432` | `#FFB4AA` |

`MothTheme.kt` is the implementation source. Material semantic tokens are used throughout instead of per-screen hardcoded colors. Error color is reserved for destructive actions and actual errors; session duration and ranking never escalate to red.

### Computed contrast

WCAG relative-luminance calculation from the literal sRGB token values, run on 2026-12-01. These calculations do not replace rendered-screen inspection or accessibility review.

| Pair | Light ratio | Dark ratio |
|---|---:|---:|
| Primary text / background | 14.59:1 | 14.72:1 |
| Secondary text / background | 6.51:1 | 9.73:1 |
| Primary action color / background | 7.45:1 | 11.90:1 |
| On-primary text / primary button | 8.13:1 | 9.08:1 |
| Secondary text / primary-container notice | 5.57:1 | 5.87:1 |

### Type and layout

- System sans-serif fonts, with explicit tabular-number features for session time. No remote font download.
- Numeric display: up to 64sp, 72sp nominal line height, medium weight; numbers fit the available width without clipping. Full spoken duration is preserved in semantics. Body text follows device font scaling.
- Headings: 32/40sp, 28/36sp, and 24/32sp. Body: 16/25sp and 14/22sp. Supporting text: 12/18sp.
- Content width: at most 640dp. Standard page horizontal inset: 24dp. Major vertical gaps: 22dp. Inline gaps: 8–16dp.
- Shapes: 16dp choice rows, 18dp buttons, 20dp notices, 28dp primary session surface. No glass, gradients, arbitrary drop shadows, or full-screen touch layers.
- Controls: at least 48dp touch targets, primary buttons at least 56dp, normal settings rows at least 64dp. Fixed height is avoided for text-bearing controls.
- Layout uses start/end-aware Compose primitives. Text styles resolve direction from their contents, defaulting to LTR for the current English fallback; RTL layout and navigation glyph mirroring remain independent. Full translations, native RTL language review and translated long-string inspection remain release gates.

## Navigation and surfaces

Four primary destinations: Today, History, Activities, Settings. At text scales of 150% or more, the bottom navigation uses full-label columns: two when measured labels fit, otherwise one. The current candidate measures the resolved rendered style, subtracts the exact row gap/cell padding, and reserves rounded-up label width and height as real layout space. It preserves the requested text scale and tab selection semantics; its native overflow verification remains open. Detail surfaces have a saved back stack, including History → Daily recap → Session recap → Back. State-changing operations go through `MothAction`; UI does not read content, request network data, persist data, or grant permissions itself.

| Surface | Implemented interface behavior | Truthful empty/restricted behavior |
|---|---|---|
| Settings recovery | Persistent result text, retry and explicit destructive reset confirmation | Takes precedence over onboarding/navigation when settings cannot be verified; history remains closed. Reset failure keeps the recovery route and its explanation visible. |
| Onboarding | Welcome, age/residence, voice, activities, permission education | Manual tools do not require an account or optional permissions. Under-13 continues to information only. Unknown age is never assumed adult. |
| Today | Manual timer start, pause, resume, finish; latest recap; today's recap when sessions exist; links to feeds/comparison | Explicitly says manual time is not a feed measurement and is ineligible for comparison. Under-13 has information only. |
| History | Local sessions grouped by date, clickable day headings, correct metric/source labels, open recap | A fresh-page state; no fake history, streaks, or empty numeric chart. |
| Daily recap | Separate totals for each metric and feed; chosen approximate equivalents; individual session links | Uses the session's start date in the current device time zone, with explicit overnight disclosure. Unknown non-manual sources stay separate per session. No combined incompatible total. Empty/deleted days do not reconstruct records. |
| Recap | Time, actual metric type, available count, interruption note, personal alternatives, useful-session mark, delete | Missing session explained. No selected activities leads to Activities. Estimated equivalents say “about” and use editable assumptions. |
| Activities | Independently select alternatives and edit durations, validated 1–180 minutes | No choices required. Games, music, rest, and friends remain legitimate alternatives. |
| Supported feeds | Per-detector status, version, explanation, eligible enable callback | Unverified/unsupported adapters have no misleading enable switch. No app-time count substitution. |
| Floating bar | Metric visibility choices, starting edge, synthetic in-app floating preview, close preview | Sample values are explicitly synthetic. The preview requires no special overlay access. External-feed placement remains disabled. All-hidden state is explicit. Placement/cadence remain proposals. |
| City comparison | City chosen manually, typed real status, live eligible band contract | Off, gated, loading, sparse, stale, offline, malformed/unverified result. No stale band or fallback to invented rank. |
| Synthetic lab | Explicit fixture controls for live, sparse, stale, offline; synthetic-minute changes; matching snapshot cutoff amount; Stop action | Lab availability supplied by the build/integration layer. Leaving the screen dispatches Stop. No real participants or personal history. |
| Privacy | Data inventory, available local-session count, retention choice, export, destructive confirmation, permission status | Unavailable history gets an explanation instead of a zero count; export is disabled. Does not claim deletion of exported copies or automatic revocation of OS permissions. |
| Accessibility | System/light/dark theme, reduced motion, haptic preference | Text and meaning do not depend on color. Actual device validation still required. |
| Voice | Plain choice, six tagged regional draft previews | English interface and safety-copy fallback stated. No roast runtime or implied native approval. |
| Help / About | Measurement/permission/offline explanations, limitations, research status, bundled third-party notice reader | The reader loads the root-supplied bundled text, with explicit loading/error/retry and selectable lazy paragraphs. It is available in the under-13 informational route. Development status remains visible; no production-ready, medical, legal-certification, or proven-efficacy claim. |

The persisted data, timer lifecycle, retention enforcement, permission launcher, export, overlay service, and synthetic transport are implemented outside `ui/` by the integration owner. The corresponding callbacks are explicit rather than decorative controls.

## Copy and localization

All user-facing interface copy is in Android string resources. Dates, times, and digits use the device locale. `ActivityKind` is mapped to localized resources rather than persisted display labels. Arbitrary runtime content generation is absent.

The complete 225-row source bank is preserved in `app/src/main/assets/copy/`, with six locale files, an authoring schema, and provenance. Every source line, identifier, age floor, trigger, and draft/research-only status remains intact. `scripts/import_research_copy.py` deterministically generates those files and the dependency-free typed `ResearchCopyCatalog.kt` from the archived source. `--check` detects changed or missing generated content. Source SHA-256 binds both representations to the archive. JSON serves authoring/review; the identical compiled catalog permits pure JVM tests without Android JSON dependencies.

`CopyResolver.runtime` rejects missing age, under-13 requests, unapproved metadata, mismatched trigger/surface, unsupported placeholders, missing factual fields, invalid metrics, unavailable/stale comparison, and every roast. Current bundled entries are all drafts, so this path resolves to neutral UI fallback. Approved-fixture tests exercise future gates without approving any actual wording. An approval field in code would still not establish real language, ethical, privacy, or legal review.

`CopyResolver.preview` is a separate method with an explicit user-request flag. It only permits eligible, placeholder-free, playful `recap / session_end` wording. It never accepts a rank/count trigger or a research-only city roast. Selecting Playful preview reveals a **Preview this voice** action in settings and recaps; tapping it displays the selected regional draft under **DRAFT PREVIEW**. Changing age, pack, or tone resets the request. Unknown/under-13 age or invalid/missing content uses the neutral fallback. Regular session text remains plain. No timer, count, rank, or notification invokes preview.

Mechanical source checks pass for all 225 rows, six locale counts, placeholders, roast age floors, research-only city rows, and exact generated outputs. Fourteen JVM resolver tests pass for the runtime/preview boundary, metric integrity, fallback, age, missing data, malformed templates, and stale comparison. The root reviewer independently checked the six Python tests and Android JVM XML report in [MTH-009 review](reviews/MTH-009.md). Native review, age-specific review, sustained usefulness, and humor safety remain unvalidated.

## Motion and accessibility

Route transitions use 150ms fade-in and 90ms fade-out. The reduced-motion preference replaces these with direct state changes. Compose's platform animation-duration scaling remains respected. No counter roll, confetti, rank animation, countdown warning, or auto-dismiss while reading is introduced. Haptic preference affects intentional primary buttons and settings-row presses; metric updates never vibrate.

Timer semantics give the complete spoken duration and metric without a per-second live region. Choice rows expose radio/checkbox/switch roles with labels; decorative glyphs are hidden from accessibility. Back and next glyphs mirror under RTL. Delete actions require a confirmation with consequences. Retention and age pickers state their immediate deletion/reset consequences before a choice is made. Long disclosures and duration dialogs scroll. Permission education remains available with access declined. Accessibility and Usage Access grant actions are withheld while all corresponding detectors remain unverified; the synthetic in-app overlay requests no special access.

## Verification and remaining checks

The inventory has 297 UI string resources, four plural resources and 13 UI Kotlin files. XML parsing and resource-name uniqueness checks pass; these are source checks, not visual/runtime approval. Six pure daily-recap cases passed in the recorded JVM suite. At `baf3df91`, the recovery UI passed compilation and bounded headless review; its 320dp/200% fixture subsequently passed on API 30/35/36, verifying the initial heading, scrolling and retry/reset confirmation callbacks. That fixture is separate from controller persistence and native-window appearance.

The first independent preview pass found that 200% bottom-tab labels split within words and had uneven icon baselines. `LargeTextNavigation` replaced that layout, and content-aware text direction corrected English punctuation under RTL. The historical 28-image pass accepted those corrections at 320dp/200%. The subsequent 32-image pass at `baf3df91` independently opened four recovery/privacy frames: recovery shows its explanation, persistent status, controls and reset consequences; unavailable history explains the state and visibly disables export. Those bounded reviews remain preserved.

After the native overflow failure, all 32 previews were regenerated for the MTH-016 allocation change. Twenty-nine PNGs are byte-identical to the preserved pre-MTH-016 set. The three changed frames are `PreviewTodayLargeText`, `PreviewRtlLargeText` and `PreviewTodayPopulated`. The implementer and independent auditor each opened them separately: full single-line tab labels, aligned icons and visible padding are present in both large-text views; RTL tab order is reversed and English punctuation stays correctly placed. Normal-width populated Today retains readable manual/synthetic provenance and an unobstructed four-tab bar. Its conditional Today-recap row changed across the host date boundary while the fixed fixture and production date predicate stayed unchanged; that difference is separate from the navigation correction.

The independent record, `artifacts/previews/independent-review-mth016.json`, checks all 32 PNG/tree hashes and dimensions and all 18 UI/resource hashes against build aggregate `f927a9dc77c431ce062c78916acd74f3a8e03d8da76677efbd8e8d65c6141b21`. Its **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS** covers the actual captured views and source binding, not native window behavior or assistive technology.

The 320dp/200% recovery PNG shows the lower scroll region. Its tree places the primary button at y=2630px and the rendered fill begins at y=875px, a 1755px shift consistent with maximum scroll. The trigger is unclassified. Its initial heading, scroll reachability and callbacks subsequently passed the separate API 30/35/36 fixture. The API 36 native appearance case then failed `hasVisualOverflow` after target-size/inset/single-line checks, before producing either theme capture; its old log does not identify the tab or overflow axis. The candidate preserves the strict assertions and adds static-label/dimension diagnostics. Host previews and the recovery fixture do not substitute for that native rerun.

### Actual Android onboarding captures

The UI implementer and, subsequently, the independent integrated auditor individually opened four 1080×1920 PNGs from [run 46701077258](https://github.com/DecoyINDIA/Moth/actions/runs/46701077258), source `9415c800172c6290464b4feeb2dfb08488509b64`. This is bounded captured-frame review, separate from the host-render review and current-source recovery work. Each capture followed a successful real `MainActivity` launch and resumed-process check.

| Emulator | Debug capture | TEST-signed minified capture | Observed system navigation |
|---|---|---|---|
| API 30, 4 KiB pages | `minimum-api30` artifact: `moth-onboarding.png` | Same artifact: `minified-smoke/moth-onboarding.png` | Dark status icons and three-button navigation remain visible |
| API 36, 4 KiB pages | `target-api36` artifact: `moth-onboarding.png` | Same artifact: `minified-smoke/moth-onboarding.png` | Dark status icons and the gesture handle remain visible |

Artifacts are named `moth-device-<case>-9415c800172c6290464b4feeb2dfb08488509b64`; the downloaded copies are under `artifacts/device-runs/46701077258/`. The original moth mark, heading, body, tagline and primary action have consistent alignment and no horizontal clipping in these light-theme portrait captures. Dark system icons are visibly distinct from the paper background. The Meet Moth button is fully visible and separated from system navigation. Debug and minified layouts agree in the observed states.

The lower TEST BUILD disclosure continues below the captured viewport. Its container is scrollable in source, but these single-frame captures do not establish full disclosure reachability, hit-target behavior or focus. No touch-target dimension or numeric device contrast ratio is inferred from pixels alone. This review does not cover Android dark mode, increased font size, landscape, gesture behavior, TalkBack, animation or external windows. The API 35/16 KiB run failed before the launch captures; no visual pass is recorded for that case.

The historical MTH-013 controller tests exercised normal foreground/background handling, Activity recreation, deletion and history-off/on boundaries on three emulator images; the separate cold protocol verified a durable prefix across real process replacement. Those cases do not constitute a full UI walkthrough. Remaining design checks include landscape, large displays, TalkBack navigation, the duration editor's keyboard, translated long text, remaining integration routes, Android settings return, and recap presentation after deletion/retention changes. Inspect the external overlay on approved devices for keyboard, orientation, secure screens, permission revocation, drag bounds and unrelated-touch handling before enabling it. Headless screenshots do not establish these interaction or device gates.
