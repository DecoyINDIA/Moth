# Install and setup journey

**Status: field report plus MTH-045 (guided setup), implemented on 6 December 2026 and checked on an Android 13 emulator only. Not yet tried on a real phone, not independently reviewed, not committed.** The field report in §1 is observed fact. Everything marked *hypothesis* still has to be checked on a real phone (§6); the emulator walk-through is recorded at the top of §6. §4 describes what was built, apart from the items listed under "Not built yet". It was revised after a review of the whole journey and replaces the first checklist design (what changed is listed at the end of §4).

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
| J. Battery: "Let Moth always run in the background?" (Samsung also has "Sleeping apps" / "Deep sleeping apps") | After the counter is on | Android | Full for the dialog: Moth asks, the person taps Allow, Moth reads the result. *Hypothesis*: Samsung's own sleeping lists are separate and may still need a manual change; check on the S21 FE |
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
| Open "Allow restricted settings" directly | None. It is an item in App info's ⋮ menu | Not possible. Say in words exactly where it is (App info → ⋮ → Allow restricted settings) before sending the person there |
| Open the accessibility list | `Settings.ACTION_ACCESSIBILITY_SETTINGS` | Public, reliable. What Moth does today |
| Open Moth's own accessibility page | `Settings.ACTION_ACCESSIBILITY_DETAILS_SETTINGS` + `Intent.EXTRA_COMPONENT_NAME` | Confirmed `@SystemApi` and `@hide` in the API 36.1 SDK source. **Not used.** A phone that cannot show it gives no error and no page, so a fallback could never trigger and the person would be left on a dead screen |
| Scroll to and highlight Moth's row | Extras `":settings:fragment_args_key"` = flattened service `ComponentName`, and `":settings:show_fragment_args"` bundle with the same key. This is the AOSP Settings highlight mechanism the "it highlights the button" apps use | *Hypothesis* on Samsung: One UI puts third-party services one level down, under "Installed apps", so the highlight may not reach. Test on the S21 FE. Harmless if ignored |
| Put Moth's words on Android's service page | Attributes in `moth_observation_service.xml`: `android:summary` (one line under the name in the list; `loadSummary` API 26), `android:intro` (API 33), `android:settingsActivity` (a link from the service page into Moth), `android:animatedImageDrawable` and `android:htmlDescription` (API 30). Today only `android:description` is set | Public. How One UI and OxygenOS show each one for a service that is not an accessibility tool must be checked |
| Bring Moth back when the service turns on | `startActivity` from the service when it is configured, with `FLAG_ACTIVITY_NEW_TASK` | *Hypothesis*: Android's background-start rules exempt a service the system has bound, accessibility services included. Check on Samsung and OnePlus |
| Tell a running service from a stopped one | An in-process flag: the service sets it when it is configured and clears it when it stops; `MainActivity` compares it with `ENABLED_ACCESSIBILITY_SERVICES`. The service runs in Moth's process | Reliable in principle. *Hypothesis*: how long after Moth's process starts Android takes to rebind a healthy service (the grace period) |
| Open a watched app | `PackageManager.getLaunchIntentForPackage`, with `<queries>` for the five watched packages (package visibility, API 30+). No permission | Public, reliable |
| Open Play Protect settings | No public intent known. Open the Play Store app (`com.android.vending`, also in `<queries>`) and give the path in words | Public for the Play Store app. The path inside it may change |
| Notification permission | `ActivityResultContracts.RequestPermission` for `POST_NOTIFICATIONS`; fallback `Settings.ACTION_APP_NOTIFICATION_SETTINGS` | Public, reliable |
| Ask to run unrestricted | `Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` with `package:` URI: a one-tap system dialog. Needs `android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` in the manifest (a normal permission, granted at install, no runtime prompt). **Owner decision, 6 December 2026: take it** (§4, Keep it running) | Public. Play policy restricts this permission to apps whose core function breaks without it, so revisit it before any Play track (§5). *Hypothesis*: on One UI the dialog also takes Moth out of "Sleeping apps" / "Deep sleeping apps"; check on the S21 FE. If it does not, fall back to the list below |
| Battery list | `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (no permission needed) | Public. Fallback when the dialog does not resolve; the person then picks Moth in the list |
| Tell whether Moth is already unrestricted | `PowerManager.isIgnoringBatteryOptimizations(packageName)` | Public, reliable. Reads Android's battery-optimization state; it does not read Samsung's separate sleeping-apps lists, so on Samsung it can say "yes" while the phone still sleeps Moth (check on the S21 FE) |
| Know the person came back | `onStart` → re-read `ENABLED_ACCESSIBILITY_SERVICES` (already done in `MainActivity.refreshPermissions`) | Reliable |
| Floating "press here" hint drawn over Settings | Needs "Display over other apps" (restricted on Android 15 for sideloaded apps) or an accessibility overlay (not available until the service is on) | **Don't.** Say in words, before leaving Moth, what to tap |
| Press the switches for the person | Would need our own accessibility service to act on Settings | **Never.** Against Play policy, against the disclosure we show, and against AGENTS.md. The person always presses the switch |

## 4. Setup (MTH-045)

**Built:** the pure screen chooser and its JVM tests (`SetupFlow.kt`, `SetupFlowTest.kt`), every screen below as text (`MothCounterSetupScreens.kt`), the disclosure as a full page, the Counter-tab cards, battery permission and dialog, status bar prompt in the flow, Try it, bringing the person back, the stopped-counter screen, words on Android's service list entry, and `<queries>` for the five watched apps.

**Not built yet:** the Play Protect reminder card; Settings → "Set up again"; a stored "skipped" state (a skipped optional step comes back as a Counter card after Moth restarts, not never); Android's `android:settingsActivity` link and `animatedImageDrawable`; the MOTH_TESTER.md §10 links; the README "Before you install" page.

### Principles

1. **Moth speaks before Android does.** Before each Android screen the person reaches from inside Moth (G, H, I), Moth says, in words, what the screen will show, its exact wording and which button to press. There are no pictures: the explanation is text only. Afterwards Moth reads the real state and confirms. A warning that was announced reads as progress; the same warning unannounced reads as a scam.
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
          ← counter running (Moth comes to the front by itself: seen on the Android 13 emulator, not yet on a phone)
          → Counter is on → Status bar number (API 33+, optional) → Keep it running (optional) → Try it → Counter tab
```

### Deciding the next screen

One pure function decides what to show, so every path can be unit-tested without a device. Its facts are read on every `onStart`:

| Fact | Read from |
|---|---|
| 13 or older | preferences (unchanged) |
| Counter in this build | `R.bool.moth_observation_service_enabled` (unchanged) |
| Switched on | `ENABLED_ACCESSIBILITY_SERVICES` (unchanged) |
| Running | `SetupRun.counterRunning`, set by the service when it configures itself and cleared when it stops (same process). The `debug` stub never sets it |
| Grace over | Moth first saw "switched on but not running" at least 10 seconds ago (`START_GRACE_MS`, a guess to check on a phone) |
| Restricted likely | API ≥ 33 and `packageSource` is `DOWNLOADED_FILE`, `LOCAL_FILE` or `OTHER`. `UNSPECIFIED` is treated as not restricted: an `adb install` on the Android 13 emulator was not. A wrong "no" is caught by the "Android said no" button |
| Disclosure agreed, returns from settings, App info handled, "Android said no", skips, Counter is on seen | `SetupRun.progress`: this process only, never stored. Lost if Android ends Moth's process |
| Notifications allowed | `POST_NOTIFICATIONS` granted and `areNotificationsEnabled()`. The counter channel itself is not checked (it lives in the counter source set) |
| Unrestricted battery | `PowerManager.isIgnoringBatteryOptimizations` (§3) |
| Setup finished | the existing onboarding-complete preference |

Until setup is finished it picks the screen; afterwards it picks only the Counter card (After setup). It checks, in order:

1. Not 13 or older → the age screen and under-13 notice (unchanged).
2. No counter in this build → done; the older permission page and the Counter tab's "not available" notice (unchanged).
3. Switched on and running → Counter is on → Status bar number (if it applies, is not allowed and was not skipped) → Keep it running (if Moth is not already unrestricted and it was not skipped) → Try it → setup finished. On the Counter tab only the optional steps still open show; Counter is on and Try it are first-run only.
4. Switched on but not running: "Starting the counter" until the grace is over, then Android stopped the counter (step L).
5. Disclosure not agreed → How Moth counts.
6. Restricted likely (or "Android said no" was tapped) and App info not yet handled: no return yet → Heads-up; at least one return → Allow Moth once.
7. Otherwise → Turn it on.

### Screens

**How Moth counts.** The MTH-043 disclosure moves from a dialog to a full page, its text unchanged in substance. Buttons: "Agree and continue" and "Not now". "Not now" ends first-run setup (the Counter tab then shows this page as a card, without "Not now", since a card is not modal).

**Heads-up** (restricted likely, first try).

- Heading: "Android will say no the first time."
- Body: Moth was installed from a file, not the Play Store, so Android holds back its counter until you allow it. Android shows this for every app with an accessibility service installed this way; it is not a fault in your phone or in Moth.
- In words: where Moth sits in the list (Samsung: Installed apps → Moth Tester), then warning G with its exact words and button.
- One line for phones that don't refuse: "If Android asks 'Allow full control?' instead, tap Allow. That's it."
- Buttons: "Open settings" (accessibility, with the highlight fallback chain below) and "Not now" (first-run setup only).

**Allow Moth once** (restricted likely, after a return with the counter still off).

- Heading: "Android said no? That's the one. Allow Moth once."
- Three numbered lines, worded for this phone's manufacturer: 1. App info opens. 2. Tap **⋮** (top right). 3. Tap **Allow restricted settings**, confirm with your PIN or fingerprint, then come back to Moth.
- Button: "Open app info" → `ACTION_APPLICATION_DETAILS_SETTINGS`. Second button: "I did not see that message" → Turn it on.
- Done when: cannot be read. After the person comes back from App info, Moth moves on to Turn it on; the counter running is the only proof. Turn it on keeps an "Android said no" button that returns here, so a wrong guess either way costs one screen.
- If the field test shows the ⋮ item is there before any refused attempt, Heads-up can send people straight to App info and save one trip to accessibility settings. Sending them to accessibility first works either way, which is why it is the default.

**Turn it on.**

- Heading: "Turn on the counter."
- Numbered lines, worded by manufacturer: Samsung "Installed apps → Moth Tester → switch on → Allow"; Pixel "Downloaded apps → Moth Tester → Use Moth Tester → Allow".
- Warning H announced: Android asks "Allow Moth Tester to have full control of your device?" for every accessibility service. Moth's service is set up so it cannot read what is on screen, tap or take screenshots ("How Moth counts").
- "If Android offers a shortcut for Moth Tester, you can leave it off." (Its floating button only switches the service; it is not Moth's pill.)
- Buttons: "Open settings", trying in order and falling back on `ActivityNotFoundException`/`SecurityException`: (1) `ACCESSIBILITY_SETTINGS` with the highlight extras (*hypothesis* for the highlight: on the Android 13 emulator Moth was already first under "Downloaded apps", so it proved nothing), then (2) plain `ACCESSIBILITY_SETTINGS`. "Android said no" appears after a first return. "Not now" in first-run setup only.
- Done when: switched on and running.

**Counter is on.** One line and "Continue". Where Moth comes back by itself, this is the screen it opens.

**Status bar number** (API 33+, not yet allowed).

- One line saying what the number is (the running total, in the status bar). "Show the number" triggers the runtime prompt in place; "Not now".
- If denied twice (Android stops showing the prompt): the button becomes "Open notification settings" → `ACTION_APP_NOTIFICATION_SETTINGS`.
- The automatic ask on resume (`MainActivity.askForNotifications`) is removed. Someone who skipped gets the Counter card instead.
- "Denied twice" is counted in memory (`notificationDenials`), so after Moth's process restarts the prompt is tried again and Android may simply not show it. The person then sees nothing happen and can tap "Not now".
- Done when: permission granted and notifications for Moth are on.

**Keep it running** (Moth not yet unrestricted, not skipped).

- Heading: "Keep the counter running."
- Body: Some phones put apps to sleep to save battery, which would stop the counter without telling you. Moth asks Android to leave it running. Moth Tester still reads no text and uses no internet; this only stops the battery saver from switching it off.
- Announced in words: Android will ask "Let app always run in background?" and name Moth Tester (the wording on the Android 13 emulator; record it per phone). Tap **Allow**.
- Buttons: "Allow" → `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` for Moth; "Not now".
- Fallback on `ActivityNotFoundException`/`SecurityException`: the battery list (`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`). The screen already says what to choose if a list appears ("Don't optimise" or "Unrestricted"). Samsung's own "Never sleeping apps" path is not given yet: it needs the S21 FE.
- Done when: `isIgnoringBatteryOptimizations` is true. Seen: allowing it on the Android 13 emulator put Moth on the device-idle whitelist. *Hypothesis*: on Samsung that is not enough to keep Moth out of "Sleeping apps"; the S21 FE test decides whether a second line about Samsung's lists is needed.
- Comes back as one Counter card if skipped (until Moth restarts: the skip is not stored).

**Try it.**

- "Open Reels or Shorts and swipe. The counter appears after your first swipe in Instagram Reels, after two in YouTube Shorts, and as soon as Facebook, Threads or X opens. An item counts once it has been on screen for a second."
- One button per installed watched app (`getLaunchIntentForPackage`), and "Start using Moth" → Counter tab.

**Android stopped the counter** (switched on, not running).

- "Android stopped the counter. This happens after an update. Switch Moth Tester off and on again." Numbered lines worded by manufacturer. Button: "Open settings" (same chain). Before the grace is over the screen reads "Starting the counter…" instead.
- Done when: running.
- Also the Counter card. It replaces the "after an update, turn it off and on" sentence in `tester_counter_on_body`, which has been removed.
- Not seen on a device yet: `adb install -r` on the Android 13 emulator rebound the service at once. The earlier API 36 emulator reproduced the stopped state (MOTH_TESTER.md §2), so check it there.

**Play Protect reminder** (sideloaded only, once). **Not built yet.**

- A Counter card after setup: "Turned off Play Protect to install Moth? Turn it back on." The path in words: Play Store → profile → Play Protect → settings → "Scan apps with Play Protect". Buttons: "Open Play Store" and "It's on".
- Moth cannot read whether scanning is off, so it asks once and never again. Moth asked people to lower a protection; it should help them put it back.

### Bringing the person back (owner decision: yes)

When setup sends the person to accessibility settings, it notes the time in memory. If the service is configured within 5 minutes of that note, it starts `MainActivity`, which opens "Counter is on". The person flips the switch, taps Allow and lands back in Moth with a tick, instead of pressing Back through Settings. Seen on the Android 13 emulator (the service was switched on from `adb` while Settings was in front). Not yet seen on Samsung or OnePlus.

- Never at any other time: a service starting after a reboot, an update or a manual toggle outside setup never opens Moth.
- The note lives only in memory. If Moth's process was stopped meanwhile, there is no jump; the person comes back with Back as today.
- If Android refuses the start, nothing else changes.

### Android's own service page

The service page in Settings is where the person presses the switch, and it is the only Android screen Moth can put words on. Added to `moth_observation_service.xml`:

- `android:summary`: one line under the name in the list, "Counts the reels you scroll. Reads no text." Seen in the Android 13 emulator's accessibility list.
- `android:intro` (API 33+): a short intro on the service page. Set; not seen on a device yet.

Not added: `android:settingsActivity` (a link from the service page back to Moth) and `android:animatedImageDrawable` (only if the field test shows One UI and OxygenOS display it for a service that is not an accessibility tool).

The wording matches "How Moth counts" (no content read, no internet, not an accessibility tool). The XML is shared by every build, so each new string needs a version in `observation_resources.xml` (builds without the counter) and in `counter_resources.xml`.

### After setup

- The Counter tab shows at most one setup card at a time, chosen by the same function: counter off, counter stopped, status bar number or battery still open. (The Play Protect reminder is not built.)
- Settings → Accessibility and appearance → "Set up again" reopens the flow. **Not built yet.**
- Troubleshooting entries in MOTH_TESTER.md §10 link to the matching screen. **Not built yet.**

### Battery (in MTH-045, owner decision 6 December 2026)

The owner wants Moth never to be put to sleep, so "Keep it running" is part of the flow (above) and Moth takes `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.

- This is a new permission. It is a normal permission (granted at install, no runtime prompt) and adds no data access. It is declared in the `capture` and `release` manifests (the counter builds) only. The repository guard (`check_repository.py --merged`) forbids a fixed list of permissions and does not list it, so it passes unchanged. MOTH_TESTER.md needs a line next to POST_NOTIFICATIONS (see below).
- It does not make a guarantee. Android's request covers battery optimization; Samsung's sleeping-apps lists, a force stop by the person, or a vendor task killer can still stop Moth. The "Android stopped the counter" screen stays as the safety net.
- Play policy limits who may declare this permission. Fine for the website APK; revisit before any Play track (§5).

### Where it lives in the code

- `ui/SetupFlow.kt`: `SetupStep`, `SetupFacts`, `SetupProgress`, `nextSetupStep`. `SetupFlowTest` (13 JVM tests) covers under 13 and unconfirmed, builds without the counter, disclosure before every settings step, restricted and not restricted paths, any return order, "Android said no", starting versus stopped, each optional step and its skip, and the Counter-tab cards. It does not cover API 30/33/35 or each `packageSource` value: those are read in `MainActivity` and need a device.
- `SetupRun.kt`: in-memory progress, the running flag, the settings-trip note and the five watched package names. `TesterCalibration.configure` (counter source set) sets the flag and calls `consumeBringBack`; `stop` clears the flag. The `debug` stub never sets it.
- `MainActivity.kt`: builds every Android intent and reads every fact in `refreshPermissions()`. Setup actions are ignored unless the answer is 13 or older. No settings code in composables.
- `ui/MothCounterSetupScreens.kt`: the screens, text only; used by first-run setup (`MothSetupScreens.kt`) and the Counter tab (`MothSessionScreens.kt`). The maker wording uses `Build.MANUFACTURER`.
- `strings.xml` (`setup_*`), `observation_resources.xml` and `counter_resources.xml` (service summary and intro), `AndroidManifest.xml` (`<queries>`), `capture` and `release` manifests (battery permission).
- Instrumented tests (`MothSafetyUiTest`): the disclosure is shown before any settings action and "Agree" only records the agreement; the Turn it on button emits `TurnOnCounter`; the stopped card shows when the service is switched on but not running. They compile; they have not been run on a device.

### Changes from the first design (6 December 2026)

- "How Moth counts" now comes before restricted settings. The first design asked people to allow restricted settings before they knew what for.
- Restricted settings is folded into turning the counter on. As its own checklist item it could never be ticked, because Moth cannot read it.
- The first try goes to accessibility settings, not App info, so it works whichever way the ⋮ question turns out.
- The checklist is replaced by one screen at a time, chosen from real state.
- Added: bringing the person back, words on Android's service page, the stopped-counter screen, the Try it screen, the Play Protect reminder, and Chrome's download warning (step A).
- The automatic notification ask on resume is removed in favour of the in-flow screen.

### Changes after the owner's review (6 December 2026)

- No pictures anywhere in the app; every instruction is text.
- Battery: "Keep it running" is part of MTH-045, using Android's one-tap dialog and the `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission, instead of waiting for field evidence.
- Bringing the person back to Moth automatically: yes.
- Distribution stays the owner's website; the Play testing track is deferred.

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

The same three steps in plain words, plus Samsung Auto Blocker (step D), and why the warnings are expected and what Moth reads.

### The lasting fix

A Play Console internal or closed testing track. Store installs skip steps A, B, C and G entirely, leaving one warning (H): roughly 8 screens from link to first count instead of about 15. Everything in §4 still applies; the restricted-settings screens drop out by themselves because `packageSource` is `STORE`. It would not stop payment apps refusing to pay while the counter is on (§8). This needs publishing authorization (AGENTS.md): a decision for the owner, not an implementation task. The owner has a Play developer account but is distributing from the website for now (§7). Before a track: Google restricts both the accessibility service (for an app that is not an accessibility tool) and `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, so check each against Play policy first. This note records the risk; it is not a policy finding.

## 6. Field test plan for MTH-045

Run before and after implementing, and record results here.

**Done so far: one Android 13 (API 33, x86_64, Google APIs) emulator, local capture build, 6 December 2026.** Installed with `adb install`; the age answer was given in the app; the service was switched on from `adb`, not by a person in Settings.

| Observed | Result |
|---|---|
| First screen after "13 or older" | How Moth counts, as a full page, before any settings page |
| `adb install` and restricted-likely | Not predicted: went to Turn it on, not Heads-up. A person who gets refused still has "Android said no" |
| Open settings | Opened the accessibility list; Moth was already first, so the highlight extras are unproven. The list showed Moth Tester with "Counts the reels you scroll. Reads no text." |
| Service switched on while Settings was in front | Moth came to the front by itself on "The counter is on." |
| Status bar number | "Show the number" raised Android's prompt in place; Allow moved on to the next screen |
| Keep it running | Android's dialog read "Let app always run in background?" with "Allowing Moth Tester to always run in the background may reduce battery life."; Allow put Moth on the device-idle whitelist and moved on to Try it |
| Try it | One "Open YouTube" button (the only watched app on the emulator) |
| `adb install -r` over a running service | The service rebound at once; the stopped screen was not shown. Not a test of it |

Not exercised: restricted settings (Heads-up, Allow once), the stopped screen on a device, Samsung wording, Auto-return from a real switch tap, the Counter-tab cards.

| Device | Android / One UI | Install source | Record |
|---|---|---|---|
| Samsung S21 FE (friend) | to record | Chrome, My Files, XAPK Installer | Exact words and buttons of warnings A, B, G and H; `packageSource`; whether "Allow restricted settings" is in ⋮ before or only after a refused attempt; whether Back from App info returns to Moth; whether the highlight reaches Moth's row; whether Moth comes back by itself; whether `summary` and `intro` show; after an update, whether the allowance is kept and whether the service is stopped |
| Owner's OnePlus | Android 17 | Chrome | The same, with OxygenOS paths for the wording |
| Pixel or emulator API 36 | 16 | `adb install` vs `pm install -i` with a downloaded-file source | `packageSource` values; highlight; coming back by itself; the running flag after an update (the emulator has reproduced the stopped state before) |

After implementing, one walk-through with someone who has not seen Moth: hand over the phone and the message, don't help, and note at which step letter they stopped or asked, and what was unclear. Record only that: no names, no screenshots.

## 7. Decisions

Decided by the owner on 6 December 2026:

1. **Play testing track:** deferred. Testers get the APK from the owner's website. The owner already has a Play developer account; the track needs its own go-ahead (AGENTS.md) and a check of Google's accessibility declaration and of the battery-permission policy first.
2. **Bring the person back to Moth automatically:** yes. Built; to be confirmed on real phones.
3. **Pictures:** none. Every instruction is text.
4. **Battery:** take `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and ask Android to leave Moth running, in the flow ("Keep it running").

Still open:

- Samsung's own "Sleeping apps" lists: does Android's dialog cover them, or does Samsung need its own line? Decided by the S21 FE test.
- Whether the skipped state of the optional steps should be stored so it survives a restart (needs a small preference).

## 8. Payment and bank apps (MTH-047, 7 December 2026)

Field report: on the S21 FE from §1, every UPI app refused payments (at least large ones) after Moth was set up, saying an app was checking or taking over the screen. Google Pay India blocks payments when an "unknown or unauthorised" app has accessibility switched on, against remote phone takeover scams; PhonePe, Paytm and banks are reported to behave the same way. They look at what is switched on, not at what it does, so Moth's limits (no screen content, no taps, no screenshots) do not help.

What Moth does:

1. Any accessibility event from a payment or bank app (`PaymentApps`) switches the service off with `disableSelf()` before anything else happens. On the emulator this was 28 ms after the app was started, before its own code ran.
2. The pill goes, a notification says "Moth paused while you pay", and one private flag records the pause (never which app).
3. Opening Moth shows **Paused for your payment.** with **Switch back on**. It skips the disclosure and the restricted-settings screens, because the counter was on before. If Android refuses anyway, **Android said no** leads to Allow once as in §4.
4. Switching the service on brings Moth back (as in §4) and clears the flag and the notification.

Setup now says this up front: the Counter is on screen, Android's service page and the Counter tab mention that Moth switches itself off for payment and bank apps.

Full write-up, sources, evidence, field test plan and a message to testers: [PAYMENT_APPS.md](PAYMENT_APPS.md).

Not decided or built: a manual "Pause to pay" button for payments inside other apps (Amazon Pay, WhatsApp Pay), and a way to count without an accessibility service at all.
