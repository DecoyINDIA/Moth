# Product contract

Authority: MOTH-MASTER-001 v2.0, supplied 1 December 2026. Product name **Moth**; **PulseBar** is a historical research codename only.

Moth is a worldwide, teen-first native Android awareness application for ages 13–15 and 16–17, with adults 18–24 as the initial research comparison group. It does not claim that all scrolling is wasted or that its proposed interventions improve well-being.

## Required behavior

- A compact floating bar shows verified item exposures and feed-session time when available, with live city comparison during the session only when eligible.
- A recap translates honestly labeled time into activities the user selected. Activity durations are adjustable estimates; completion is not inferred.
- The core experience operates without an account, server, paid service or internet connection.
- Unknown measurement is unavailable, never a fabricated zero. App time is labeled separately and never ranked. Manual awareness time is not feed measurement.
- The user can pause, dismiss, change tone, disable metrics, inspect local data, export intentionally and delete data.
- Real teen comparisons remain disabled until measurement, privacy, behavioral safety, regional compliance and consent gates pass. Real adult comparison also requires a defensible privacy mechanism and verified inputs.

## Decisions and hypotheses

| Topic | Status | Implementation direction |
|---|---|---|
| Moth branding | User decision | All runtime surfaces and assets use Moth |
| Live comparison during a session | User decision | Fresh timestamped comparisons; no weekly reveal |
| One-tap placement | Hypothesis | Configurable synthetic/adult validation, no claim of an optimal placement |
| 15-minute refresh | Hypothesis | Cadence contract is configurable and bounded; production cadence needs evidence |
| Helpful live visibility / humor / activity equivalents | Hypotheses | Ethical evaluation protocol, no efficacy marketing |
| Privacy and release gates | Requirements | Fail closed; no settings switch may impersonate approval |
| Instagram Reels and X | Initial measurement scope | Independently prototyped and validated; no wider feed expansion yet |

## Experience scope

Onboarding; a one-tap 13-or-older confirmation (MTH-033 replaced age bands and residence; city comes from the time zone setting); voice and language preferences; permission education; current-session overview; feed capability management; floating-bar controls; history; daily and historical recaps; configurable activities; live comparison configuration; privacy/export/delete; accessibility and motion preferences; troubleshooting; about and dependency notices.

No public leaderboard, prizes, streak pressure, overtaking alerts, rank-improvement prompts, shame notifications, third-party analytics, advertisements or content inspection.

## Capability boundary

The initial verification build can exercise a manual timer and a synthetic comparison lab without pretending real feed measurement has passed. This is a responsible engineering state, not satisfaction of the complete release mandate. All blocked and unverified capabilities must remain visible in the release report.

## Current app scope (MTH-029)

At the owner's request, the app was trimmed to three tabs:

- **Counter**: the unverified tester count in the capture build
- **Compare**: city comparison, still gated
- **Settings**: the 13+ confirmation, accessibility and appearance, the floating counter's settings, privacy and deletion, and About

The manual timer, History, recaps, Activities, voice and tone, the supported-feeds screen, troubleshooting and the synthetic floating preview were removed. Sections above that describe them are design history. A friends leaderboard is not built; it needs accounts and a server, which require separate authorization. See [MOTH_TESTER.md](MOTH_TESTER.md).
