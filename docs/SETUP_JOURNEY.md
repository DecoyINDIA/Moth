# Install and setup journey

**Status: field report plus design for MTH-045 (guided setup). Nothing in §4 is implemented yet.** The field report in §1 is observed fact. Everything marked *hypothesis* must be checked on a real phone (§6) before it is built on. §4 was revised on 6 December 2026 after a review of the whole journey; it replaces the first checklist design (what changed is listed at the end of §4).

This page covers everything a person meets between "I have the APK link" and "the counter is counting":

- what actually happened on a real phone
- every step and Android warning along the way
- what Moth can and cannot do about each one
- the planned setup that walks people through them

It sits next to [MOTH_TESTER.md](MOTH_TESTER.md) (§2 install, §10 troubleshooting) and does not change any measurement, privacy or release gate.

## 1. Field report: Samsung Galaxy S21 FE, India, 6 December 2026

The owner's friend installed the tester on his Samsung S21 FE. This was a first install: no earlier Moth Tester, and he regularly sideloads other apps. It took four attempts to get the counter running.

| # | What he saw | Real cause | How it was resolved |
|---|---|---|---|
| 1 | Samsung My Files: "Moth Tester — App not installed." No reason given | Hidden. Samsung's installer collapses every failure into this one message | Not resolved at this step. We first guessed a signing-key clash (wrong: it was a first install), then installer compatibility. The v1+v2+v3 signing and compressed native libraries from MTH-044 are harmless improvements but were not the cause |
| 2 | The same, with the MTH-044 APK | Same as 1 | Installing through a third-party installer ("XAPK Installer") exposed the real message |
| 3 | Google Play Protect: **"App blocked to protect your device. This app can request access to sensitive data. This can increase the risk of identity theft or financial fraud."** | Play Protect's fraud protection, enrolled in India: it blocks apps sideloaded from a browser, messaging app or file manager when they declare sensitive capabilities, accessibility among them. It is a rule about permissions and install source, not a malware verdict: the owner's own phone scanned the app clean | Turned off "Scan apps with Play Protect", installed, turned it back on |
| 4 | Accessibility → Installed apps: "Moth Tester — Controlled by restricted setting", greyed out. Tapping it: **"App was denied access. Access to this permission can put your personal and financial info at risk."** | Android's restricted settings (Android 13+, widened in Android 15): sideloaded apps cannot be granted accessibility until the person allows it in App info | App info → ⋮ → Allow restricted settings, then turned the service on. **Counter working.** |

Lessons:

1. **Samsung's "App not installed" hides the reason.** Before guessing, get the real message by installing with another installer (SAI, XAPK Installer) or `adb install`.
2. **"Mod apps install fine" tells us nothing.** Most of them don't declare an accessibility service, which is what triggers both blocks.
3. **The two blocks are separate.** Play Protect stops the *install*. Restricted settings stops the *permission*, after a successful install. A person who gets past the first still hits the second.
4. **Neither is a bug in Moth, and neither can be removed by changing the build** without removing the accessibility service, which is the counter. They can only be explained well in advance, and avoided by store distribution.

## 2. The whole journey

Every step a sideloading user may meet, in order. "Moth's reach" says whether the app can help: it can only help with steps after it is installed and opened.

| Step | When it appears | Who shows it | Moth's reach |
|---|---|---|---|
| A. Download warning ("file might be harmful"; wording varies by Chrome version) | Downloading any APK in Chrome | Chrome | None: before install. Explain in the message with the link (§5) |
| B. Allow installs from this source | First APK from Chrome / My Files / a chat app | Android | None: before install. Explain in the message with the link |
| C. **Play Protect fraud block** | Sideloaded from browser, chat app or file manager, in enrolled regions (India confirmed), because of the accessibility service | Google Play Protect | None: before install. Explain in the message with the link. Removed entirely by a Play testing track |
| D. Auto Blocker (Samsung One UI 6+) | If the person has it on | Samsung | None: before install. Mention in the README |
| E. Open Moth: welcome, 13 or older | First launch | Moth | Full |
| F. Disclosure "How Moth counts" | Before Moth sends the person to any setting (MTH-043, Play requirement) | Moth | Full |
| G. **Restricted settings** | Android 13+ when installed from a downloaded file; Android 15+ for any non-store installer | Android | Partial: Moth can predict it, explain it and open App info, but cannot open the ⋮ menu or press "Allow restricted settings" |
| H. **Turn on the accessibility service**, then Android's "full control" confirmation | Every install | Android | Partial: Moth can open the list and, *hypothesis*, highlight its own row, and can put its own words on the service's page (§3). The person must press the switch and confirm Android's dialog |
| I. Notifications (status bar number) | Android 13+, once 13+ is confirmed and the counter is on | Android runtime prompt | Full: the prompt is in-app |
| J. Battery: Samsung "Sleeping apps" / "Deep sleeping apps" | If the phone puts Moth to sleep and the service is stopped | Samsung | Partial: Moth can open the battery list. *Hypothesis*: an accessibility service is not put to sleep; needs field evidence before adding a step |
| K. Restricted settings after an update | *Hypothesis*: an APK update installed the same way may keep or reset the allowance | Android | To be checked on a device |
| L. Counter stopped after an update | Replacing the APK while the service is on leaves it under "Crashed services": still switched on, but no events arrive (MOTH_TESTER.md §2, reproduced on the API 36 emulator) | Android | Partial: Moth can tell (§3) and send the person to switch it off and on |
| M. First count | The pill appears only after the first swipe in Instagram Reels and the second in YouTube Shorts, and never on their home feeds (MOTH_TESTER.md §4). A person who checks the home feed first sees nothing | Moth | Full: say so before the person leaves Moth |

The overlay pill uses `TYPE_ACCESSIBILITY_OVERLAY`, so Moth needs **no** "Display over other apps" permission. Keep it that way: that permission is itself restricted for sideloaded apps on Android 15.

### Five warnings

Steps A, B, C, G and H each show a system warning. Most of them tell the person, in one form or another, that their personal or financial data is at risk:

| Step | Words | Source |
|---|---|---|
| A | "File might be harmful" or "This type of file can harm your device" | Varies by Chrome version. Record on the S21 FE |
| B | "Your phone and personal data are more vulnerable to attack by unknown apps…" | AOSP wording. Record Samsung's |
| C | "App blocked to protect your device. This app can request access to sensitive data. This can increase the risk of identity theft or financial fraud." | Seen (§1) |
| G | "App was denied access. Access to this permission can put your personal and financial info at risk." | Seen (§1). Record the button label |
| H | "Allow Moth Tester to have full control of your device?", with a list of what a service could do | AOSP wording. Record Samsung's |

While Moth is sideloaded it cannot remove any of them. So a seamless setup cannot mean fewer screens. It has to mean **no surprises**: each warning is announced, in its own words, before it appears (§4, principle 1). Only store distribution removes them (§5).

## 3. What Android lets an app do here

| Capability | API | Confidence |
|---|---|---|
| Tell whether Moth was sideloaded | `PackageManager.getInstallSourceInfo(packageName).packageSource` (API 33+): `PACKAGE_SOURCE_STORE` vs `DOWNLOADED_FILE`, `LOCAL_FILE`, `OTHER`, `UNSPECIFIED`. On API 30–32 restricted settings don't exist | Public API. Mapping each value to "restricted or not" on Samsung must be checked |
| Tell whether restricted settings currently block Moth | The app-op behind it (`ACCESS_RESTRICTED_SETTINGS`) is not public | **No reliable way.** Infer instead: sideloaded + API 33+ + service still off after the person came back from settings |
| Open Moth's App info | `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` with `package:` URI | Public, reliable. *Hypothesis*: Back returns to Moth |
| Open "Allow restricted settings" directly | None. It is an item in App info's ⋮ menu | Not possible. Show a picture of exactly where it is before sending the person there |
| Open the accessibility list | `Settings.ACTION_ACCESSIBILITY_SETTINGS` | Public, reliable. What Moth does today |
| Open Moth's own accessibility page | `Settings.ACTION_ACCESSIBILITY_DETAILS_SETTINGS` + `Intent.EXTRA_COMPONENT_NAME` | Confirmed `@SystemApi` and `@hide` in the API 36.1 SDK source. *Hypothesis*: the action string may still resolve on some builds. Only try with a fallback, never rely on it |
| Scroll to and highlight Moth's row | Extras `":settings:fragment_args_key"` = flattened service `ComponentName`, and `":settings:show_fragment_args"` bundle with the same key. This is the AOSP Settings highlight mechanism the "it highlights the button" apps use | *Hypothesis* on Samsung: One UI puts third-party services one level down, under "Installed apps", so the highlight may not reach. Test on the S21 FE. Harmless if ignored |
| Put Moth's words on Android's service page | Attributes in `moth_observation_service.xml`: `android:summary` (one line under the name in the list; `loadSummary` API 26), `android:intro` (API 33), `android:settingsActivity` (a link from the service page into Moth), `android:animatedImageDrawable` and `android:htmlDescription` (API 30). Today only `android:description` is set | Public. How One UI and OxygenOS show each one for a service that is not an accessibility tool must be checked |
| Bring Moth back when the service turns on | `startActivity` from the service when it is configured, with `FLAG_ACTIVITY_NEW_TASK` | *Hypothesis*: Android's background-start rules exempt a service the system has bound, accessibility services included. Check on Samsung and OnePlus |
| Tell a running service from a stopped one | An in-process flag: the service sets it when it is configured and clears it when it stops; `MainActivity` compares it with `ENABLED_ACCESSIBILITY_SERVICES`. The service runs in Moth's process | Reliable in principle. *Hypothesis*: how long after Moth's process starts Android takes to rebind a healthy service (the grace period) |
| Open a watched app | `PackageManager.getLaunchIntentForPackage`, with `<queries>` for the five watched packages (package visibility, API 30+). No permission | Public, reliable |
| Open Play Protect settings | No public intent known. Open the Play Store app (`com.android.vending`, also in `<queries>`) and show the path in a picture | Public for the Play Store app. The path inside it may change |
| Notification permission | `ActivityResultContracts.RequestPermission` for `POST_NOTIFICATIONS`; fallback `Settings.ACTION_APP_NOTIFICATION_SETTINGS` | Public, reliable |
| Battery list | `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (no permission needed) | Public. Do **not** use `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (needs a permission with Play policy limits) |
| Know the person came back | `onStart` → re-read `ENABLED_ACCESSIBILITY_SERVICES` (already done in `MainActivity.refreshPermissions`) | Reliable |
| Floating "press here" hint drawn over Settings | Needs "Display over other apps" (restricted on Android 15 for sideloaded apps) or an accessibility overlay (not available until the service is on) | **Don't.** Use in-app pictures before leaving instead |
| Press the switches for the person | Would need our own accessibility service to act on Settings | **Never.** Against Play policy, against the disclosure we show, and against AGENTS.md. The person always presses the switch |

## 4. Planned setup (MTH-045)

### Principles

1. **Moth speaks before Android does.** Before each Android screen the person reaches from inside Moth (G, H, I), Moth shows a picture of it, its exact words and which button to press. Afterwards Moth reads the real state and confirms. A warning that was announced reads as progress; the same warning unannounced reads as a scam.
2. **Explanation before any unlock.** "How Moth counts" comes before restricted settings and before accessibility. Nobody is asked to lower a protection before they know what it is for.
3. **One thing on screen at a time, chosen from real state.** Each time Moth comes to the front it reads the phone's state and shows the next step. There is no list to work through, so any return order works, including Samsung sending the person back to the wrong screen.
4. **Moth never presses anything in Settings.** It opens the right page, shows what to tap, and waits.
5. **Nothing is ticked on trust.** A step is done only when Android's real state says so. Restricted settings cannot be read, so it is never a step that can be ticked on its own.
6. **A wrong guess costs one screen, never a dead end.** Every screen that rests on a guess (such as "Android probably refused") has a way past it ("I didn't see that").
7. **Skippable, never nagging.** "Not now" is always as visible as the main button. A skipped step comes back as one card on the Counter tab, not as a pop-up.
8. **Keep the existing gates.** 13 or older stays first and unchanged. The MTH-043 "How Moth counts" text stays unchanged in substance, with "Agree" and "Not now", before any settings page opens. Under-13 never reaches the counter steps.
9. **Only steps that apply.** Store installs and Android 12 or older skip the restricted-settings screens; Android 12 or older skips the notification screen; builds without the counter skip all of it.

### Flow

```
Welcome → Are you 13 or older?
  └ 13+ → How Moth counts  (Agree / Not now)
            ├ restricted likely (sideloaded, API 33+)
            │    → Heads-up: "Android will say no the first time"   [Open settings]
            │    ← back, counter still off
            │    → Allow Moth once (restricted settings)             [Open App info]   ("I didn't see that" → Turn it on)
            │    ← back
            │    → Turn it on                                        [Open settings]
            └ otherwise
                 → Turn it on                                        [Open settings]
          ← counter running (Moth comes to the front by itself: hypothesis)
          → Counter is on → Status bar number (API 33+, optional) → Try it → Counter tab
```

### Deciding the next screen

One pure function decides what to show, so every path can be unit-tested without a device. Its facts are read on every `onStart`:

| Fact | Read from |
|---|---|
| 13 or older | preferences (unchanged) |
| Counter in this build | `R.bool.moth_observation_service_enabled` (unchanged) |
| Switched on | `ENABLED_ACCESSIBILITY_SERVICES` (unchanged) |
| Running | the in-process flag (§3) |
| Restricted likely | API ≥ 33 and `packageSource` is `DOWNLOADED_FILE`, `LOCAL_FILE` or `OTHER` (*hypothesis*: `adb install` reports `UNSPECIFIED` and is not restricted; check each value on a device) |
| Disclosure agreed | this setup run only (saved instance state), not stored |
| Returns from accessibility settings with the counter still off | this setup run only |
| Notifications allowed | `POST_NOTIFICATIONS` granted and the counter channel enabled |
| Setup finished | the existing onboarding-complete preference |

Until setup is finished it picks the screen; afterwards it picks only the Counter card (After setup). It checks, in order:

1. Not 13 or older → the age screen and under-13 notice (unchanged).
2. No counter in this build → done; the Counter tab says counting is not available (unchanged).
3. Switched on and running → Counter is on → Status bar number (if it applies, is not allowed and was not skipped) → Try it → setup finished.
4. Switched on but not running after the grace period → Android stopped the counter (step L).
5. Disclosure not agreed → How Moth counts.
6. Restricted likely and no return yet → Heads-up.
7. Restricted likely and at least one return → Allow Moth once.
8. Otherwise → Turn it on.

### Screens

**How Moth counts.** The MTH-043 disclosure moves from a dialog to a full page, its text unchanged in substance. Buttons: "Agree and continue" and "Not now". "Not now" ends setup; the Counter card offers it again.

**Heads-up** (restricted likely, first try).

- Heading: "Android will say no the first time."
- Body: Moth was installed from a file, not the Play Store, so Android holds back its counter until you allow it. Android shows this for every app with an accessibility service installed this way; it is not a fault in your phone or in Moth.
- Pictures: where Moth sits in the list (Samsung: Installed apps → Moth Tester), then warning G with its words and button.
- One line for phones that don't refuse: "If Android asks 'Allow full control?' instead, tap Allow. That's it."
- Buttons: "Open settings" (accessibility, with the highlight fallback chain below) and "Not now".

**Allow Moth once** (restricted likely, after a return with the counter still off).

- Heading: "Android said no? That's the one. Allow Moth once."
- Three-panel picture, labelled for this phone's manufacturer: App info opens → tap **⋮** (top right) → tap **Allow restricted settings** → confirm with your PIN or fingerprint, then come back to Moth.
- Button: "Open App info" → `ACTION_APPLICATION_DETAILS_SETTINGS`. Link: "I didn't see that message" → Turn it on.
- Done when: cannot be read. After the person comes back, Moth moves on to Turn it on; the counter running is the only proof.
- If the field test shows the ⋮ item is there before any refused attempt, Heads-up can send people straight to App info and save one trip to accessibility settings. Sending them to accessibility first works either way, which is why it is the default.

**Turn it on.**

- Heading: "Turn on the counter."
- Picture, labelled by manufacturer: Samsung "Installed apps → Moth Tester → switch on → Allow"; Pixel "Downloaded apps → Moth Tester → Use Moth Tester → Allow".
- Warning H announced: Android asks "Allow Moth Tester to have full control of your device?" for every accessibility service. Moth's service is set up so it cannot read what is on screen, tap or take screenshots ("How Moth counts").
- "If Android offers a shortcut for Moth Tester, you can leave it off." (Its floating button only switches the service; it is not Moth's pill.)
- Button: "Open settings", trying in order and falling back on `ActivityNotFoundException`/`SecurityException`:
  1. `ACCESSIBILITY_DETAILS_SETTINGS` for Moth's component (*hypothesis*, hidden API, may not resolve)
  2. `ACCESSIBILITY_SETTINGS` with the highlight extras (*hypothesis* for the highlight)
  3. plain `ACCESSIBILITY_SETTINGS` (today's behaviour)
- Done when: switched on and running.

**Counter is on.** A tick and one line. Where Moth comes back by itself, this is the screen it opens.

**Status bar number** (API 33+, not yet allowed).

- A preview of the status bar with a number. "Show the number" triggers the runtime prompt in place; "Not now".
- If denied twice (Android stops showing the prompt): the button becomes "Open notification settings" → `ACTION_APP_NOTIFICATION_SETTINGS`.
- The automatic ask on resume (`MainActivity.askForNotifications`) is removed. Someone who skipped gets the Counter card instead.
- Done when: permission granted and the counter channel enabled.

**Try it.**

- "Open Reels or Shorts and swipe. The counter appears after your first swipe in Instagram Reels, after two in YouTube Shorts, and as soon as Facebook, Threads or X opens. An item counts once it has been on screen for a second."
- One button per installed watched app (`getLaunchIntentForPackage`), and "Done" → Counter tab.

**Android stopped the counter** (switched on, not running).

- "Android stopped the counter. This happens after an update. Turn Moth Tester off and on again." Picture: switch off, switch on. Button: "Open settings" (same chain).
- Done when: running.
- Also the Counter card. It replaces the "after an update, turn it off and on" sentence in `tester_counter_on_body`, which today has to be read before it is needed.

**Play Protect reminder** (sideloaded only, once).

- A Counter card after setup: "Turned off Play Protect to install Moth? Turn it back on." Picture: Play Store → profile → Play Protect → settings → "Scan apps with Play Protect". Buttons: "Open Play Store" and "It's on".
- Moth cannot read whether scanning is off, so it asks once and never again. Moth asked people to lower a protection; it should help them put it back.

### Bringing the person back (hypothesis)

When setup sends the person to accessibility settings, it notes the time in memory. If the service is configured within 5 minutes of that note, it starts `MainActivity`, which opens "Counter is on". The person flips the switch, taps Allow and lands back in Moth with a tick, instead of pressing Back through Settings.

- Never at any other time: a service starting after a reboot, an update or a manual toggle outside setup never opens Moth.
- The note lives only in memory. If Moth's process was stopped meanwhile, there is no jump; the person comes back with Back as today.
- If Android refuses the start, nothing else changes.

### Android's own service page

The service page in Settings is where the person presses the switch, and it is the only Android screen Moth can put words on. Add to `moth_observation_service.xml`:

- `android:summary`: one line under the name in the list, such as "Counts the reels you scroll. Reads no text."
- `android:intro` (API 33+): a short intro on the service page.
- `android:settingsActivity`: a link from the service page back to Moth.
- `android:animatedImageDrawable`: only if the field test shows One UI and OxygenOS display it for a service that is not an accessibility tool.

The wording matches "How Moth counts" (no content read, no internet, not an accessibility tool). The XML is shared by every build, so each new string needs a version in `observation_resources.xml` (builds without the counter) and in `counter_resources.xml`.

### After setup

- The Counter tab shows at most one setup card at a time, chosen by the same function: counter off, counter stopped, status bar number skipped, or the Play Protect reminder.
- Settings → Accessibility and appearance → "Set up again" reopens the flow.
- Troubleshooting entries in MOTH_TESTER.md §10 link to the matching screen.

### Battery (not in MTH-045)

Add a step only if field reports show the service being stopped on Samsung. If added: optional, last, opens `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` with Samsung's "Never sleeping apps" picture.

### State and code shape (for the implementing session)

- `SetupFacts` and `nextSetupStep(facts): SetupStep` as plain Kotlin in `main`, with JVM tests for every combination: age answer, counter build, API 30/33/35, each `packageSource`, switched on and running, returns, disclosure.
- Extend `MothPermissionsUi` with `running`, `restrictedLikely` and `notificationsAllowed`, and keep `testerOn`. Compute them in `MainActivity.refreshPermissions()` (already called on start).
- The running flag and the setup note live in `main` next to `LiveTally`. `TesterCalibration.configure` sets the flag and reads the note; `stop` clears the flag. The `debug` stub never sets it.
- New `MothAction`s: `OpenAppInfo`, `OpenAccessibility` (with the fallback chain), `RequestNotifications`, `OpenNotificationSettings`, `OpenWatchedApp(packageName)`, `OpenPlayStore`.
- All intents built in `MainActivity`; no settings code in composables.
- `<queries>` for the five watched packages and `com.android.vending`. No new permission.
- Screens in `MothSetupScreens.kt`; the disclosure moves from `AlertDialog` to a page; the Counter tab card reuses the same screens in place of `TesterCounterSetup`.
- Strings in `strings.xml`; pictures as vector drawables drawn from the recorded wording, never screenshots of real phones (AGENTS.md).
- Instrumented tests: the disclosure precedes every settings intent; under-13 never sees the counter steps; returning from settings moves to the right screen; the stopped card appears when the service is switched on but not running.

### Changes from the first design (6 December 2026)

- "How Moth counts" now comes before restricted settings. The first design asked people to allow restricted settings before they knew what for.
- Restricted settings is folded into turning the counter on. As its own checklist item it could never be ticked, because Moth cannot read it.
- The first try goes to accessibility settings, not App info, so it works whichever way the ⋮ question turns out.
- The checklist is replaced by one screen at a time, chosen from real state.
- Added: bringing the person back, words on Android's service page, the stopped-counter screen, the Try it screen, the Play Protect reminder, and Chrome's download warning (step A).
- The automatic notification ask on resume is removed in favour of the in-flow screen.

## 5. Outside the app

These happen before Moth is installed, so only the message with the link and the README can help.

### The message with the link

Until Moth is installed, the message that carries the link is the whole setup guide. A draft to paste:

```
Moth counts the reels and Shorts you scroll.
Open this link in Chrome: https://github.com/DecoyINDIA/Moth/raw/main/dist/Moth-Tester.apk

Android warns you a few times because Moth uses an accessibility service. That's expected: Moth reads no text and has no internet access.

1. Chrome says the file might be harmful → download it anyway.
2. Android asks about installing unknown apps → Settings → allow from this source → go back → Install.
3. If it says "App blocked to protect your device": Play Store → your profile picture → Play Protect → settings → turn off "Scan apps with Play Protect", install Moth, then turn it back on.

Then open Moth. It walks you through the rest.
```

- Send the link, not the APK file. A chat app as the install source is one of the sources Play Protect blocks.
- Check the button words in steps 1 and 2 against the S21 FE (§6) before sending widely.

### README "Before you install"

The same three steps with pictures, plus Samsung Auto Blocker (step D), and why the warnings are expected and what Moth reads.

### The lasting fix

A Play Console internal or closed testing track. Store installs skip steps A, B, C and G entirely, leaving one warning (H): roughly 8 screens from link to first count instead of about 15. Everything in §4 still applies; the restricted-settings screens drop out by themselves because `packageSource` is `STORE`. This needs a Play developer account (a one-time registration fee) and publishing authorization (AGENTS.md): a decision for the owner, not an implementation task.

## 6. Field test plan for MTH-045

Run before and after implementing, and record results here.

| Device | Android / One UI | Install source | Record |
|---|---|---|---|
| Samsung S21 FE (friend) | to record | Chrome, My Files, XAPK Installer | Exact words and buttons of warnings A, B, G and H; `packageSource`; whether "Allow restricted settings" is in ⋮ before or only after a refused attempt; whether Back from App info returns to Moth; whether the highlight reaches Moth's row; whether Moth comes back by itself; whether `summary` and `intro` show; after an update, whether the allowance is kept and whether the service is stopped |
| Owner's OnePlus | Android 17 | Chrome | The same, with OxygenOS paths for the pictures |
| Pixel or emulator API 36 | 16 | `adb install` vs `pm install -i` with a downloaded-file source | `packageSource` values; highlight; coming back by itself; the running flag after an update (the emulator has reproduced the stopped state before) |

After implementing, one walk-through with someone who has not seen Moth: hand over the phone and the message, don't help, and note at which step letter they stopped or asked, and what was unclear. Record only that: no names, no screenshots.

## 7. Open decisions for the owner

1. Pursue a Play testing track for testers (removes steps A, B, C and G)? If so, when?
2. Bring the person back to Moth automatically when the counter turns on? Recommended, if the field test shows it works.
3. Pictures: one generic set with labels per manufacturer (recommended), or separate drawings for Samsung, Pixel and OnePlus?
4. Battery step: wait for evidence (recommended) or include now?
