# Moth ethical evaluation plan

Status: proposed protocol only; no participants recruited, contacted, monitored or studied. No ethics approval, clinical claim, or beneficial effect is asserted. Real teen comparison is disabled. This plan must be adapted and approved by qualified independent reviewers before any human study.

## Questions to answer

1. Does truthful visibility of session time/items improve awareness without increasing monitoring anxiety?
2. Does optional session-focused humor improve receptiveness compared with plain language?
3. Does live private city context add useful perspective, or increase scrolling, chasing, shame, or checking?
4. Do user-chosen, approximate time equivalents help reflection without implying all scrolling is wasteful?
5. Does regional language improve comprehension and relevance, and for which groups?
6. Does a lightweight bar reduce disruption compared with other voluntary cues?

These hypotheses come from the mandate and supplied report. Related social-norm and app-opening intervention studies do not prove Moth's efficacy; see [RESEARCH.md](RESEARCH.md).

## Sequential authorization gates

| Stage | Work | Prerequisites and evidence to proceed |
|---|---|---|
| E0 synthetic engineering | Generated events/cohorts; privacy, failure and UI tests | No personal data; clear labeling; no real uptake claims |
| E1 adult formative design | Consenting adult usability/co-design with synthetic examples | Approved protocol, clear disclosure, independent safety owner, accessible withdrawal, appropriate compensation |
| E2 adult technical evaluation | Manual tally/stopwatch against consenting adult or synthetic feeds on devices | Platform/legal access authorization; no third-party content logs; technical stop conditions |
| E3 adult comparison study | Private live aggregate comparison only | Approved real mechanism, privacy/abuse analysis, measurement accuracy, legal/ethics approval; preregistered analysis/power plan |
| E4 age 16–17 formative/local work | Co-design then separately authorized local field study | Regional clearance, appropriate guardian authorization and continuing assent, independent youth-safety oversight |
| E5 age 16–17 comparison | Narrowly scoped private live aggregate context | Adult evidence plus separate teen-specific privacy, legal, ethics and adequately powered safety review |
| E6 age 13–15 | Formative/local first; comparison only after independent evidence | Separate approval, never infer safety from older teens; no roast or exact rank without distinct defensible approval |

No study can require participants to scroll more, seek a higher rank, expose feed content, or earn compensation based on scrolling, session length, rank, distress, or outcomes. No recruitment through scraping/profiling presumed minors, private groups, or direct messages. No research begins automatically because engineering passes.

## Study design

Keep each causal factor separable. A suggested adult comparison design is base truthful overlay/recap versus the same experience plus private live context. Within approved scope, compare visible-in-bar and one-tap placement while holding metric, population, window and cadence constant. Exact ordinal requires a separate adult privacy/safety justification. Do not add public boards to a placement arm: that confounds social exposure with placement.

Cadence is an independent research variable. The archived report's 15-minute proposal is not a fixed decision. Evaluate freshness comprehension, usefulness, battery/network cost, and cumulative disclosure budget. Participants must understand whether their local timer is newer than the cohort snapshot. Do not turn an unavailable live comparison into fabricated numbers or a weekly reveal.

Test neutral and optional playful tone independently of ranking; no joke, reward, animation, notification, unlock, streak or celebration triggered by increased scrolling or overtaking. Exception by owner decision (MTH-046, 7 December 2026): the Moth Tester and release counter pill plays a haptic and an animation when the session count crosses a milestone (50, 100, 250, 500, 1,000, 1,500, 2,000, then every 500). The copy stays neutral, reduced motion removes the motion, and the touch feedback setting removes the haptic. Whether these effects encourage more scrolling is an open question for this evaluation; it is not answered by the build. Regional packs need native-language and age-specific interpretation review. A 16–17 result cannot approve 13–15 copy automatically.

Specify baseline/intervention/follow-up lengths after feasibility and power analysis. The report's 7-day baseline and 14-day intervention are candidates, not sufficient evidence by themselves. Preregister practical benefits, noninferiority/harm margins, subgroups, exclusions, attrition handling and multiple-outcome analysis. Sample size must detect or meaningfully bound harms, including light-user increases; fixed N is not proof of safety.

## Outcomes and data minimization

| Outcome | Method | Guardrail |
|---|---|---|
| Perceived control and awareness | Voluntary short self-report | No diagnosis or inferred mental state |
| Intentional vs unplanned use | Participant interpretation and minimal qualified aggregates | Do not classify all entertainment as failure |
| Scrolling escalation/chasing | Preapproved aggregate comparison and voluntary report | No covert telemetry or content inspection |
| Shame, anxiety, compulsive checking | Accessible concern route and optional survey | Immediate individual support/withdrawal route; no emotional profiling |
| Privacy comprehension | Explain-back questions about participant sample, freshness and scope | Misunderstanding blocks rollout |
| Overlay disruption | Task completion, voluntary annoyance feedback and usability observation | No unnecessary screen recording or private content capture |
| Useful alternatives | Self-reported choice; estimate comprehension | No sensor verification or productivity judgment |
| Cultural relevance | Native reviewers and consented co-design | No nationality stereotypes or claim of universal teen slang |

Use research-specific consent and retention independent of ordinary product preferences. Store only what the approved protocol requires. Avoid exact birth dates, identity documents, feed contents, location coordinates, and unnecessary raw session timelines. Document access, withdrawal, deletion limitations, incident handling and appropriate aggregate reporting before collection. Do not send participant data into public repositories or issue trackers.

## Safety and stop rules

These thresholds are provisional safeguards from the source report and require preregistration/independent approval; they are not clinical standards or guarantees of safety.

| Signal | Immediate action | Study-level action |
|---|---|---|
| Credible intentional scrolling to climb rank | Disable comparison for affected participant; offer withdrawal; human review | Pause affected arm for any serious signal; candidate trigger ≥5% increase in qualified minutes vs control or ≥5% chasing reports |
| Serious distress, shame or stigma | Suppress relevant cue and contact approved study safety process | Immediate review regardless of percentages; candidate ≥5% comparison-related shame triggers pause |
| Unauthorized disclosure or re-identification | Disable affected capability, preserve minimal approved evidence, incident response | Suspend until remediation and independent clearance |
| Disruptive overlay | Honor hide/pause immediately | Candidate ≥15% annoyance-specific disabling or excess disruption triggers redesign |
| False metric or material privacy misunderstanding | Remove affected metric/explanation; stop collection if necessary | No rollout until correction and comprehension verification |
| Insufficient statistical evidence to exclude meaningful harm | Do not label negative findings as safety proof | Keep affected production feature disabled |

The independent safety reviewer may stop an arm below a numeric threshold. Individual withdrawal must be simple, nonjudgmental, and immediate. No penalty, lost streak, withheld compensation, or pressure to re-enable. Remote kill switches may only restrict approved scope; unreachable or expired experiment authorization fails closed.

## Approval package before a real study

The research owner must name an accountable investigator and independent safety lead, obtain legal and ethics determinations, complete the DPIA and comparison privacy review, set incident escalation, prepare age-appropriate explanation/consent/assent, preregister analysis and stopping rules, approve translations, establish secure storage/retention/deletion, and verify withdrawal technically. Human approval must identify protocol/version, population, jurisdiction, dates, conditions and limits. A code review or this written plan cannot supply those approvals.
