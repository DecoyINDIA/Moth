# Moth design system

Moth uses the approved folded-moth symbol and custom wordmark. See MTH-021 in the [implementation ledger](IMPLEMENTATION_LEDGER.md) for the Android logo integration and MTH-020 for the interface palette and motion revision.

The `1f158124` reference baseline, build aggregate `1731ce5a22ca64414528658745fae7ec41ba7bc97bda6e8c06be0b33f40bd6a1`, included 32 regenerated host previews and 14 independently opened native/Compose-root captures. Review returned **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS**. The API 36 run passed actual 320dp/200% navigation and appearance checks and restored the AVD. The preceding `306fe908` run recorded a 372px semantic paragraph with a 211px stored layout. Physical-device, TalkBack, keyboard, motion and external-overlay gates remain open.

## Product decisions

Moth is the product name. PulseBar is the attached report's research codename. The working brand line is “Moths have flames. We have feeds.” Live city context remains part of the active session when eligibility, measurement, privacy, and safety gates are satisfied. One-tap-only placement and a 15-minute refresh are research proposals, not fixed interface requirements. This build visibly keeps real comparisons and unverified feed detectors disabled.

The interface puts session time first, with ordinary text labels for what was measured. Manual time, app time, and measured feed time have separate labels. No count is shown when unavailable. The synthetic overlay and comparison lab are labeled at the point of display and never populate personal history.

## References inspected

Mobbin exposes iOS and web references through this connection. The Mobbin references in the table are **iOS**. Static images document visible structure. Moth ships original assets and keeps its own Material color roles and copy.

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

### How We Feel for Android

MTH-018 used eight publicly visible Android images from the publisher. [Google Play listing](https://play.google.com/store/apps/details?id=org.howwefeel.moodmeter&hl=en_GB)

| Published image | Moth adaptation |
|---|---|
| Emotion choices with distinct shapes and colors | Activity choices use Moth's selection tint and checkboxes. Editing an activity estimate has its own control. |
| Dated check-in cards | Today gives the latest session a dedicated surface with its date and measurement type. The session recap places provenance beside its duration. |
| Monthly calendar | History can narrow to a recorded month and retains that choice on return from a recap. Day entries open the existing daily recap. |
| Guided exercise detail | Activity equivalents remain the practical follow-up in the session recap. |
| Friend-sharing feed | Moth's corresponding product boundary is private reflection. City context remains governed by session eligibility and comparison gates. |
| Privacy illustration | Privacy leads with the existing on-device data inventory and its section heading. |
| Donation and award images | Both describe the reference publisher. Moth's About page describes Moth's own engineering and release status. |

### July 2024 Android archive

For MTH-020, the supplied ZIP contained 285 numbered Android PNGs. The review covered the archive as contact sheets. The archive and Mobbin flow previews supply visible state sequences. They provide no playback timing or tactile evidence.

| Frames | Visible pattern | Moth application |
|---|---|---|
| 047–053 | One focused entry action leads into dated entries. | Today has one manual timer panel with the start, pause and resume actions. The last session and daily recap follow it. |
| 090–095, 113–121 | Recap frames give each result space and show context separately. | Individual recaps give elapsed time, measurement type and date a shared panel. Daily recaps group totals by measurement type and scope. |
| 012–014, 134–142 | A choice has visible selection and a separate route for more detail. | Activities use distinct checkbox states and a pencil control for the editable time estimate. |
| 244–249, 257–261 | The selected time span sits above dated results. Settings use rows for data controls. | History keeps the month filter above dated day and session entries. Privacy leads with the on-device inventory and keeps the export and retention controls together below. |

The How We Feel iOS breathing preview shows one focal shape across stages and a haptics setting. The Insight Timer iOS preview shows the completed duration as the focal point of a follow-up screen. Moth uses its own moth mark and elapsed-time treatment to confirm state changes. [How We Feel iOS](https://mobbin.com/flows/5f845067-4202-474f-a75b-6fc1618681b1) · [Insight Timer iOS](https://mobbin.com/flows/6bccd698-2328-43e0-9857-b6562b1971aa)

## Visual tokens

Pomelo Pink fills the light canvas and Midnight Spruce the dark canvas. A soft pomelo (`#FFD6C9`) replaces lilac for primary actions, with ink text. Most panels share one supporting color per theme; Material roles remain distinct in code but reuse these colors. Selected navigation uses a high-contrast ink or soft-pomelo indicator. Error colors remain reserved for destructive actions and errors.

| Role | Light | Dark |
|---|---|---|
| Canvas | `#EB5C57` | `#555B53` |
| Text and outline | `#251C1A` | `#FFF3EC` |
| Supporting panel | `#FDA79B` | `#41493F` |
| Primary action | `#FFD6C9` with `#251C1A` text | `#FFD6C9` with `#251C1A` text |
| Selected navigation | `#251C1A` with `#FFF3EC` icon | `#FFD6C9` with `#251C1A` icon |
| Destructive action | `#450B07` | `#FFC8BE` |

The tester breakdown retains distinct segment colors for the individual apps. The archived source logo kit remains unchanged; Android logo drawables replace its lilac details with soft pomelo. The counter pulse uses the same accent.

The iOS [Atoms home](https://mobbin.com/screens/40bfa1f9-bfd4-43fc-9dae-4ec671814404) uses a restrained neutral interface with warm accent details, and [5 Minute Journal home](https://mobbin.com/screens/d69022ce-0e2c-48b3-8f76-7324f9c4f8a6) uses warm accents across neutral panels. These visible examples inform the reduction in competing interface colors, not a copy of either app.

### Logo assets

The [Moth logo kit](../assets/brand/moth/Usage%20Guide.md) is the source for Android vectors and repository artwork; the Android vectors use the newer soft-pomelo detail described above. Loading, welcome and About use the horizontal lockup. The main header uses the small symbol and custom wordmark. Recovery, the timer and empty history use the full symbol. The wordmark has the app name in accessibility semantics wherever it identifies Moth. The remaining symbols are decorative.

The main header uses a one-color symbol and wordmark directly on the app canvas, using the theme foreground for contrast. Other logo backings use the kit's exact Pomelo Pink `#CE8672` and Spruce Night `#252921`. In-app artwork follows the effective Moth appearance, including Light and Dark overrides. The Android 11 launch window shows the horizontal lockup in the system appearance. From Android 12, the system splash uses the adaptive launcher icon on the system-appearance background. Its one-color layer supports Android themed icons. The kit also contains favicons and web manifest exports.

The timer places the full symbol on a circular backing inside the animated ring. The reduced-motion preference selects immediate phase changes. The running state also has an accent dot and a text label.

### Floating counter preview (removed in MTH-029)

MTH-029 removed this in-app preview at the owner's request ("Delete preview keep real one"). The Moth Tester build's real pill (`TesterBar`) is the floating counter now. The Floating bar screen keeps only the starting position, because the session time, item count and comparison switches had no effect on that pill. This section describes earlier builds: Settings → Floating bar opened an application panel within Moth with a small **Sample** label below the pill. When count is visible, the pill shows the approved Moth symbol and the sample count. Tap the pill for session time, synthetic city comparison when selected, and pause and hide controls. Time is the compact value when count is hidden. The **Try 50 reels** and **Try 100 reels** controls demonstrate a brief color and border pulse contained by the pill. Reduced motion uses a static highlight. The sample can be reset to 42.

The pill is a small capsule (32dp, with a 48dp touch target) holding the Moth mark and the count. Vertical middle, horizontally centered, is the default when no position was saved. Users can choose left or right, which keep the vertical middle, or drag the pill. The preview closes when Moth loses window focus or the keyboard opens. Placement, milestone feedback and refresh cadence need evaluation. MTH-046 replaced the 50/100 pulse with a milestone ladder (50, 100, 250, 500, 1,000, 1,500, 2,000, then every 500) whose effects grow with each step; the first three (Flicker, Halo, Dust) are built and described in [MOTH_TESTER.md](MOTH_TESTER.md) §3. The owner chose this on 7 December 2026 ("It doesn't matter if it's awareness or celebration. We should focus on the animation, the effects, and the smoothness"). The external measured window uses the same pill presentation and accepts only qualified feed frames. Real feed observation, the external measured bar and real comparisons remain disabled until their documented gates pass.

The compact icon-and-value arrangement was informed by iOS examples from [Yazio](https://mobbin.com/screens/cc5f51c4-c7cd-4280-8498-e538bf35e7c0) and [Apple Fitness](https://mobbin.com/screens/b6cbddbe-a2f1-4050-8ee5-10fe30ccf937). The pill uses Moth's existing symbol and palette. The two sample thresholds and their in-pill pulse follow the requested behavior. See [Testing](TESTING.md) for the verified scope.

### Computed contrast

Relative-luminance ratios use literal sRGB colors; rendered accessibility remains a separate check.

| Pair | Light | Dark |
|---|---:|---:|
| Text / canvas | 4.92:1 | 6.41:1 |
| Text / supporting panel | 8.87:1 | 8.57:1 |
| Action text / soft pomelo | 12.47:1 | 12.47:1 |

### Type and layout

- Prominent display, headline and large-title roles use bundled Audiowide Regular, with Android fallback for unsupported characters. These roles use its available regular weight. Smaller titles, body text, labels and the native floating counter use Android system sans (Roboto on standard Android). No runtime font download.
- Numeric display: up to 64sp, 72sp nominal line height, regular; the timer measures text to fit the available width. The API 36 fixture checks three values at 148dp and 228dp and two font scales. Full spoken duration is preserved in semantics. Body text follows device font scaling.
- Headings: 36/41sp, 28/36sp, and 24/32sp. Body: 16/25sp and 14/22sp. Supporting text: 12/18sp.
- Content width: at most 640dp. Standard page horizontal inset: 24dp. Major vertical gaps: 22dp. Inline gaps: 8–16dp.
- Shapes: 16dp choice rows, 18dp buttons, 20dp notices, 28dp primary session surface. No glass, gradients, arbitrary drop shadows, or full-screen touch layers.
- Controls: at least 48dp touch targets, primary buttons at least 56dp, normal settings rows at least 64dp. Fixed height is avoided for text-bearing controls.
- Layout uses start/end-aware Compose primitives. Text styles resolve direction from their contents, defaulting to LTR for the current English fallback; RTL layout and navigation glyph mirroring remain independent. Full translations, native RTL language review and translated long-string inspection remain release gates.

## Navigation and surfaces

Four primary destinations: Today, History, Activities, Settings. At text scales of 150% or more, bottom navigation uses full-label columns: two when measured labels fit, otherwise one. Measurements use the resolved rendered style and subtract the exact row gap/cell padding. Each centered label fills the bounded cell width, with rounded-up line-height reservation. The requested font scale and selection semantics remain intact. Detail surfaces have a saved back stack, including History → Daily recap → Session recap → Back. State changes cross `MothAction`; UI does not read content, request network data, persist data or grant permissions itself.

| Surface | Implemented interface behavior | Truthful empty/restricted behavior |
|---|---|---|
| Settings recovery | Persistent result text, retry and explicit destructive reset confirmation | Takes precedence over onboarding/navigation when settings cannot be verified; history remains closed. Reset failure keeps the recovery route and its explanation visible. |
| Onboarding | Welcome, age/residence, voice, activities, permission education | Manual tools do not require an account or optional permissions. Under-13 continues to information only. Unknown age is never assumed adult. |
| Today | Manual timer start, pause, resume, finish; latest recap; today's recap when sessions exist; links to feeds/comparison | Explicitly says manual time is not a feed measurement and is ineligible for comparison. Under-13 has information only. |
| History | Local sessions grouped by date, month selection when records span multiple months, tappable day headings, correct metric/source labels, open recap | A fresh-page state; no fake history, streaks, or empty numeric chart. |
| Daily recap | Separate totals for each metric and feed; chosen approximate equivalents; individual session links | Uses the session's start date in the current device time zone, with explicit overnight disclosure. Unknown non-manual sources stay separate per session. No combined incompatible total. Empty/deleted days do not reconstruct records. |
| Recap | Time, actual metric type, available count, interruption note, personal alternatives, useful-session mark, delete | Missing session explained. No selected activities leads to Activities. Estimated equivalents say “about” and use editable assumptions. |
| Activities | Independently select alternatives and edit durations, validated 1–180 minutes | No choices required. Games, music, rest, and friends remain legitimate alternatives. |
| Supported feeds | Per-detector status, version, explanation, eligible enable callback | Unverified/unsupported adapters have no misleading enable switch. No app-time count substitution. |
| Floating bar | Metric visibility choices, starting position, synthetic in-app count pill, milestone examples, detail and close controls | Sample values are explicitly synthetic. The preview requires no special overlay access. External-feed placement remains disabled. All-hidden state is explicit. Placement and feedback need evaluation. |
| City comparison | City chosen manually, typed real status, live eligible band contract | Off, gated, loading, sparse, stale, offline, malformed/unverified result. No stale band or fallback to invented rank. |
| Synthetic lab | Explicit fixture controls for live, sparse, stale, offline; synthetic-minute changes; matching snapshot cutoff amount; Stop action | Lab availability supplied by the build/integration layer. Leaving the screen dispatches Stop. No real participants or personal history. |
| Privacy | Data inventory, available local-session count, retention choice, export, destructive confirmation, permission status | Unavailable history gets an explanation instead of a zero count; export is disabled. Does not claim deletion of exported copies or automatic revocation of OS permissions. |
| Accessibility | Light default on install (System/light/dark theme), reduced motion, haptic preference | Text and meaning do not depend on color. Bounded native 320dp/200% navigation/theme verification passed; full assistive-technology and physical-device validation remain open. |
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

A 190ms fade and 10dp rise bring in a new route. The outgoing route fades over 90ms. The ring around the timer mark changes size with the timer phase. The folded-moth artwork keeps its proportions. A Lilac dot supports the running cue and the phase text remains visible at larger font sizes. Activity surfaces ease to their selected tint in 180ms and retain the checkbox mark.

Reduced motion switches custom transitions to immediate changes. Compose follows Android's animation-duration scaling. Moth's haptics preference covers deliberate navigation and control presses, including activity selection and editing. Elapsed time updates leave the mark and haptics alone. Count milestones (MTH-046) are the exception, by owner decision: each crossing plays a haptic under the same preference, then a pill effect that reduced motion and Android's animation setting both turn off. On-screen copy stays neutral ("reels, Shorts and posts").

Timer semantics give the complete spoken duration and metric without a per-second live region. Choice rows expose radio/checkbox/switch roles with labels; decorative glyphs are hidden from accessibility. Back and next glyphs mirror under RTL. Delete actions require a confirmation with consequences. Retention and age pickers state their immediate deletion/reset consequences before a choice is made. Long disclosures and duration dialogs scroll. Permission education remains available with access declined. Accessibility and Usage Access grant actions are withheld while all corresponding detectors remain unverified; the synthetic in-app overlay requests no special access.

## Verification and remaining checks

The inventory has 297 UI string resources, four plural resources and 13 UI Kotlin files. XML parsing and resource-name uniqueness checks pass; these are source checks, not visual/runtime approval. Six pure daily-recap cases passed in the recorded JVM suite. At `baf3df91`, the recovery UI passed compilation and bounded headless review; its 320dp/200% fixture subsequently passed on API 30/35/36, verifying the initial heading, scrolling and retry/reset confirmation callbacks. That fixture is separate from controller persistence and native-window appearance.

The first independent preview pass found that 200% bottom-tab labels split within words and had uneven icon baselines. `LargeTextNavigation` replaced that layout, and content-aware text direction corrected English punctuation under RTL. The historical 28-image pass accepted those corrections at 320dp/200%. The subsequent 32-image pass at `baf3df91` independently opened four recovery/privacy frames: recovery shows its explanation, persistent status, controls and reset consequences; unavailable history explains the state and visibly disables export. Those bounded reviews remain preserved.

The earlier MTH-016 render pass preserved 29 PNGs and independently opened three changed frames, including a populated Today fixture whose conditional day-recap row changed across the host date boundary. The fixed fixture and date predicate were unchanged; that difference was separate from navigation. Those original images and their review remain in `artifacts/verification/pre-mth015-width/previews/`.

For the latest full-cell allocation, all 32 previews were regenerated. Thirty PNGs are byte-identical to the preserved prior set. The implementer and independent auditor each opened `PreviewTodayLargeText` and `PreviewRtlLargeText`: complete centered labels and aligned glyphs remain visible without horizontal clipping or a new RTL issue. `artifacts/previews/independent-review-mth015-width.json` verifies every PNG/tree hash and dimension and all 18 UI/resource hashes against the `1731ce5a…` build. Its **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS** covers captured views and source binding, not native behavior or assistive technology.

The 320dp/200% recovery PNG shows the lower scroll region. Its tree places the primary button at y=2630px and the rendered fill begins at y=875px, a 1755px shift consistent with maximum scroll; the trigger is unclassified. Its initial heading, scroll reachability and callbacks passed separate actual fixtures on API 30/35/36. This does not convert the PNG into initial-viewport evidence or substitute for native appearance execution.

### Native label-width finding and correction

The first API 36 appearance run at `baf3df91` failed `hasVisualOverflow` without identifying the label or axis. The next run at `306fe908` preserved that strict assertion and reported Today: paragraph 372×112px, layout 211×112px, width overflow true, height overflow false. No theme screenshot was produced before either failure.

Resolved Compose 1.13 binary inspection, consistent with the [primary text-cache implementation](https://android.googlesource.com/platform/frameworks/support/+/8accfc5c39d7d3fa005b8e06ee2cf7314211bcf4/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/text/modifiers/ParagraphLayoutCache.kt), explains the mismatch: the fast string-text semantic result uses the parent maximum for a reconstructed paragraph while retaining the smaller measured size. It is not proof that glyphs occupy or clip at 372px. Giving the centered label the full bounded cell aligns those widths. The current correction changes no font scale, fit threshold or assertion. It subsequently passed those same actual native assertions at `1f158124`, producing the two theme captures described below. That new result is separate from the preserved earlier failures.

### Actual Android onboarding captures

The UI implementer and, subsequently, the independent integrated auditor individually opened four 1080×1920 PNGs from [run 46701077258](https://github.com/DecoyINDIA/Moth/actions/runs/46701077258), source `9415c800172c6290464b4feeb2dfb08488509b64`. This is bounded captured-frame review, separate from the host-render review and current-source recovery work. Each capture followed a successful real `MainActivity` launch and resumed-process check.

| Emulator | Debug capture | TEST-signed minified capture | Observed system navigation |
|---|---|---|---|
| API 30, 4 KiB pages | `minimum-api30` artifact: `moth-onboarding.png` | Same artifact: `minified-smoke/moth-onboarding.png` | Dark status icons and three-button navigation remain visible |
| API 36, 4 KiB pages | `target-api36` artifact: `moth-onboarding.png` | Same artifact: `minified-smoke/moth-onboarding.png` | Dark status icons and the gesture handle remain visible |

Artifacts are named `moth-device-<case>-9415c800172c6290464b4feeb2dfb08488509b64`; the downloaded copies are under `artifacts/device-runs/46701077258/`. The original moth mark, heading, body, tagline and primary action have consistent alignment and no horizontal clipping in these light-theme portrait captures. Dark system icons are visibly distinct from the paper background. The Meet Moth button is fully visible and separated from system navigation. Debug and minified layouts agree in the observed states.

The lower TEST BUILD disclosure continues below the captured viewport. Its container is scrollable in source, but these single-frame captures do not establish full disclosure reachability, hit-target behavior or focus. No touch-target dimension or numeric device contrast ratio is inferred from pixels alone. This review does not cover Android dark mode, increased font size, landscape, gesture behavior, TalkBack, animation or external windows. The API 35/16 KiB run failed before the launch captures; no visual pass is recorded for that case.

The historical MTH-013 controller tests exercised normal foreground/background handling, Activity recreation, deletion and history-off/on boundaries on three emulator images; the separate cold protocol verified a durable prefix across real process replacement. Those cases do not constitute a full UI walkthrough. Remaining design checks include landscape, large displays, TalkBack navigation, the duration editor's keyboard, translated long text, remaining integration routes, Android settings return, and recap presentation after deletion/retention changes. Inspect the external overlay on approved devices for keyboard, orientation, secure screens, permission revocation, drag bounds and unrelated-touch handling before enabling it. Headless screenshots do not establish these interaction or device gates.

### Preceding onboarding and synthetic-lab captures

[Run 46723321337](https://github.com/DecoyINDIA/Moth/actions/runs/46723321337), source `306fe908b8b15890e01f2aa92480d8f425a83470`, produced debug/minified onboarding and live/stopped lab images on API 30 and actual 16 KiB API 35. The independent integrated auditor opened all eight images individually; the UI implementer separately self-reviewed the four API 30 frames. The independent verdict is **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS**, in `artifacts/device-runs/46723321337/independent-native-visual-review.json`. The implementer’s record is `artifacts/previews/device-306fe908-design-review.json`.

Onboarding native captures retain legible heading/body/primary-action hierarchy, with visible light-theme status/navigation glyphs and consistent debug/minified layout. The full development disclosure continues below the initial viewport. Live lab images clearly identify the 23 synthetic-minute cutoff, coarse band, snapshot time and selected fixture. Stopped images show the real-comparison gate, manual city choice, generated-fixture disclosure and idle prompt without the prior band. The lab images are scrolled **Compose-root captures**, so their blank system regions do not establish native system-bar appearance. Card edges and some controls remain outside their captured views.

These historical results cover the displayed frames and the separately recorded passing API 30/35 lab methods at `306fe908`. They do not approve later source or establish full TalkBack, physical/OEM behavior or real comparisons.

### Current actual Android visual verification

[Run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353) tested source `1f15812491db78e38dd753a49d4a539167808bf9`. The selected matrix passed **142/142 invocations**: 47 on API 30, 47 on actual 16 KiB API 35 and 48 on API 36. All six lab methods and both debug/TEST-signed minified startup checks passed on every image. API 36 additionally passed the unchanged native appearance method. These are executed test results, separate from visual interpretation.

The independent integrated auditor opened all **14 actual captures individually**: debug/minified onboarding and live/stopped lab views on each image, plus API 36 light/dark native appearance. The record `artifacts/device-runs/46728111353/independent-native-visual-review.json` binds each image hash and returns **PASS WITH NON-BLOCKING VIEWPORT LIMITATIONS for the actual captured states**. The UI implementer separately self-reviewed the four API 35 onboarding/lab frames and both API 36 theme frames; that self-review is not the independent verdict.

The native appearance metadata confirms a real 320×640dp window, 200% system font scale and density 480, captured at 960×1920 pixels. The test navigated all four tabs, exercised both themes, checked minimum target size, native-inset bounds, complete single-line labels without visual overflow or ellipsis, and theme-matched status/navigation-bar flags. It restored the original AVD size, density and font settings afterward. The two-column cells are about 148×87.3dp in this configuration.

Both theme frames visibly retain complete centered Today, History, Activities and Settings labels, aligned glyphs and a distinct selected state. The Start action and timer text remain legible; native status icons and the gesture handle match the selected theme. The timer card is intentionally scrolled into view, so its upper heading is cropped. These captures do not approve the initial timer viewport, all scroll positions or a different navigation mode.

Across the normal-scale captures, onboarding retains a legible heading/body/action hierarchy and fully visible Meet Moth control; the lower development disclosure continues outside the viewport. Live lab views visibly identify generated activity and the matching synthetic-minute cutoff. Stopped views remove the band and retain the idle/generated-fixture explanation. Those lab images are scrolled Compose-root captures and cannot establish native system-bar appearance. No new blocking visible overlap or horizontal label clipping was found in the inspected states.

Full TalkBack/Switch Access, keyboard/focus behavior, landscape, large displays, motion, translated long text, physical/OEM behavior and external-window interaction remain open. The current selected tests and captured-frame review do not imply complete accessibility, real measurement/comparison approval or public-release readiness.

## Current navigation (MTH-029)

Navigation now has three tabs: **Counter**, **Compare** and **Settings**. Onboarding has two steps. Screens described above for the manual timer, History, recaps, Activities, voice, supported feeds and troubleshooting were removed, and so was the synthetic in-app floating preview. The pill design above lives on in the Moth Tester's real floating counter. The preview fixtures for them were removed from `MothPreviews.kt`, and the earlier preview evidence is historical. See [MOTH_TESTER.md](MOTH_TESTER.md#the-app-around-it-mth-029).
