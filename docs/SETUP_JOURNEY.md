# Install and setup journey

**Status: field report plus design for MTH-045 (guided permission onboarding). Nothing in §4 is implemented yet.** The field report in §1 is observed fact. Everything marked *hypothesis* must be checked on a real phone before it is built on.

This page covers everything a person meets between "I have the APK link" and "the counter is counting":

- what actually happened on a real phone
- every step and Android block along the way
- what Moth can and cannot do about each one
- the planned onboarding that walks people through them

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
| A. Allow installs from this source | First APK from Chrome / My Files / a chat app | Android | None: before install. Explain on the download page |
| B. **Play Protect fraud block** | Sideloaded from browser, chat app or file manager, in enrolled regions (India confirmed), because of the accessibility service | Google Play Protect | None: before install. Explain on the download page. Removed entirely by a Play testing track |
| C. Auto Blocker (Samsung One UI 6+) | If the person has it on | Samsung | None: before install. Mention on the download page |
| D. Open Moth: welcome, 13 or older | First launch | Moth | Full |
| E. **Restricted settings** | Android 13+ when installed from a downloaded file; Android 15+ for any non-store installer | Android | Partial: Moth can predict it, explain it and open App info, but cannot open the ⋮ menu or press "Allow restricted settings" |
| F. Prominent disclosure "How Moth counts" | Before Moth opens accessibility settings (MTH-043, Play requirement) | Moth | Full |
| G. **Turn on the accessibility service** | Every install | Android | Partial: Moth can open the list and, *hypothesis*, highlight its own row; the person must press the switch and confirm Android's dialog |
| H. Notifications (status bar number) | Android 13+, once 13+ is confirmed and the counter is on | Android runtime prompt | Full: the prompt is in-app |
| I. Battery: Samsung "Sleeping apps" / "Deep sleeping apps" | If the phone puts Moth to sleep and the service is stopped | Samsung | Partial: Moth can open the battery list. *Hypothesis*: an accessibility service is not put to sleep; needs field evidence before adding a step |
| J. Restricted settings after an update | *Hypothesis*: an APK update installed the same way may keep or reset the allowance | Android | To be checked on a device |

The overlay pill uses `TYPE_ACCESSIBILITY_OVERLAY`, so Moth needs **no** "Display over other apps" permission. Keep it that way: that permission is itself restricted for sideloaded apps on Android 15.

## 3. What Android lets an app do here

| Capability | API | Confidence |
|---|---|---|
| Tell whether Moth was sideloaded | `PackageManager.getInstallSourceInfo(packageName).packageSource` (API 33+): `PACKAGE_SOURCE_STORE` vs `DOWNLOADED_FILE`, `LOCAL_FILE`, `OTHER`, `UNSPECIFIED`. On API 30–32 restricted settings don't exist | Public API. Mapping each value to "restricted or not" on Samsung must be checked |
| Tell whether restricted settings currently block Moth | The app-op behind it (`ACCESS_RESTRICTED_SETTINGS`) is not public | **No reliable way.** Infer instead: sideloaded + API 33+ + service still off after the person came back from settings |
| Open Moth's App info | `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` with `package:` URI | Public, reliable |
| Open "Allow restricted settings" directly | None. It is an item in App info's ⋮ menu | Not possible. Show a picture of exactly where it is before sending the person there |
| Open the accessibility list | `Settings.ACTION_ACCESSIBILITY_SETTINGS` | Public, reliable. What Moth does today |
| Open Moth's own accessibility page | `Settings.ACTION_ACCESSIBILITY_DETAILS_SETTINGS` + `Intent.EXTRA_COMPONENT_NAME` | `@SystemApi`/hidden in AOSP. *Hypothesis*: may resolve on some builds. Only try with a fallback, never rely on it |
| Scroll to and highlight Moth's row | Extras `":settings:fragment_args_key"` = flattened service `ComponentName`, and `":settings:show_fragment_args"` bundle with the same key. This is the AOSP Settings highlight mechanism the "it highlights the button" apps use | *Hypothesis* on Samsung: One UI puts third-party services one level down, under "Installed apps", so the highlight may not reach. Test on the S21 FE. Harmless if ignored |
| Notification permission | `ActivityResultContracts.RequestPermission` for `POST_NOTIFICATIONS`; fallback `Settings.ACTION_APP_NOTIFICATION_SETTINGS` | Public, reliable |
| Battery list | `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (no permission needed) | Public. Do **not** use `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (needs a permission with Play policy limits) |
| Know the person came back | `onResume` → re-read `ENABLED_ACCESSIBILITY_SERVICES` (already done in `MainActivity.refreshPermissions`) | Reliable |
| Floating "press here" hint drawn over Settings | Needs "Display over other apps" (restricted on Android 15 for sideloaded apps) or an accessibility overlay (not available until the service is on) | **Don't.** Use in-app pictures before leaving instead |
| Press the switches for the person | Would need our own accessibility service to act on Settings | **Never.** Against Play policy, against the disclosure we show, and against AGENTS.md. The person always presses the switch |

## 4. Planned onboarding (MTH-045)

### Principles

- **One permission per screen, with why, then the button.** Nothing is asked before the person knows what it is for.
- **Moth never presses anything in Settings.** It opens the right page, shows exactly what to tap, and waits.
- **Each step checks itself.** On return Moth re-reads the real state and ticks the step or explains what's still missing. No step is marked done on trust.
- **Skippable, never nagging.** "Not now" is always as visible as the main button. Skipped steps come back as a card on the Counter tab, not as a pop-up.
- **Keep the existing gates.** 13 or older stays first and unchanged. The MTH-043 "How Moth counts" disclosure stays before accessibility settings, with "Agree" and "Not now". Under-13 still never reaches the counter steps.
- **Only steps that apply.** Store installs skip the restricted-settings step; API < 33 skips notifications and restricted settings; builds without the counter skip all of it.

### Flow

```
Welcome → Are you 13 or older?
  └ 13+ → Setup checklist  (shows only the steps that apply, each with a state: to do / done / skipped)
            1. Allow restricted settings   [sideloaded and API 33+ only]
            2. How Moth counts → Turn on the counter   [disclosure, then accessibility]
            3. Show the count in the status bar   [API 33+ notifications]
            → "You're set" → Counter tab
```

A checklist rather than a fixed wizard, because people return from Settings in any order, and Samsung sometimes sends them back to the wrong screen.

### Step 1: Allow restricted settings

- **Shown when:** `packageSource` is not `STORE`, API ≥ 33, and the counter service is off.
- **Screen:** "Android protects apps installed outside the Play Store. Before you can turn on the counter, allow Moth once." Then a three-panel picture, drawn for this phone's layout (Samsung / Pixel variants):
  1. App info opens — tap **⋮** (top right)
  2. Tap **Allow restricted settings**
  3. Confirm with your PIN or fingerprint, then come back to Moth
- **Button:** "Open App info" → `ACTION_APPLICATION_DETAILS_SETTINGS`.
- **Note:** on some Android versions the ⋮ item appears only *after* the person has once tried to turn the service on and seen "App was denied access". If the field test confirms this, the order becomes: try to turn on → denied → this step, and the copy says so.
- **Done when:** cannot be read directly. Treated as done once the accessibility service turns on; until then the step stays "to do" and step 2 carries a line: "Greyed out? Do step 1 first."

### Step 2: Turn on the counter

- **Screen:** the existing "How Moth counts" disclosure (MTH-043), unchanged in substance.
- **Agree and open settings:** try in order, falling back on `ActivityNotFoundException`/`SecurityException`:
  1. `ACCESSIBILITY_DETAILS_SETTINGS` for Moth's component (*hypothesis*, may not resolve)
  2. `ACCESSIBILITY_SETTINGS` with the highlight extras (*hypothesis* for the highlight)
  3. plain `ACCESSIBILITY_SETTINGS` (today's behaviour)
- **Picture before leaving**, by manufacturer: Samsung "Installed apps → Moth Tester → switch on → Allow"; Pixel "Downloaded apps → Moth Tester → Use Moth Tester → Allow".
- **Done when:** `ENABLED_ACCESSIBILITY_SERVICES` contains Moth's component (already implemented).

### Step 3: Status bar number

- **Screen:** "See your count without opening Moth." Button triggers the runtime prompt in place (today it fires automatically on resume; move it here, keep the once-per-launch guard for later launches).
- **If denied twice** (Android stops showing the prompt): button becomes "Open notification settings" → `ACTION_APP_NOTIFICATION_SETTINGS`.
- **Done when:** permission granted and the counter channel is enabled.

### Battery (not in MTH-045)

Add a step only if field reports show the service being stopped on Samsung. If added: optional, last, opens `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` with Samsung's "Never sleeping apps" picture.

### After onboarding

- Counter tab card lists any step still to do, with the same screens.
- Settings → Accessibility and appearance → "Set up again" reopens the checklist.
- Troubleshooting entries in MOTH_TESTER.md §10 link to the matching step.

### State and code shape (for the implementing session)

- Extend `MothPermissionsUi` with `sideloaded: Boolean`, `notificationsGranted: Boolean`, and keep `testerOn`.
- Compute in `MainActivity.refreshPermissions()` (already called on resume).
- New `SetupChecklist` composable in `MothSetupScreens.kt`, replacing onboarding step 2 and reused by the Counter card.
- New `MothAction`s: `OpenAppInfo`, `OpenAccessibility` (with the fallback chain), `RequestNotifications`, `OpenNotificationSettings`.
- All intents built in `MainActivity`; no settings code in composables.
- Strings in `strings.xml`; pictures as vector drawables (no screenshots of real phones with personal data, per AGENTS.md).
- Instrumented tests: step visibility per (API, source, state) combination; disclosure still precedes accessibility; under-13 never sees the checklist; return-from-settings ticks the step.

## 5. Outside the app

These happen before Moth is installed, so only the download page can help.

- **README / download page "Before you install" section:** Play Protect may block the install in some regions (India confirmed) because Moth uses an accessibility service; how to turn scanning off for the install and back on; why this is expected and what Moth reads. Samsung Auto Blocker. Use Chrome, not a chat app.
- **Lasting fix:** a Play Console internal or closed testing track removes step B and step E entirely (store installs are neither blocked nor restricted). Needs a developer account and publishing authorization (AGENTS.md); a decision for the owner, not an implementation task.

## 6. Field test plan for MTH-045

Run before and after implementing, and record results here.

| Device | Android / One UI | Install source | Record |
|---|---|---|---|
| Samsung S21 FE (friend) | to record | Chrome, My Files, XAPK Installer | Which blocks appear; does the highlight reach Moth's row; is "Allow restricted settings" in ⋮ before or only after a denied attempt; does an update keep the allowance |
| Owner's Samsung | to record | Chrome | Same |
| Pixel or emulator API 36 | 16 | `adb install` vs `pm install -i` with a downloaded-file source | `packageSource` values; highlight behaviour |

## 7. Open decisions for the owner

1. Pursue a Play testing track for testers (removes the two hardest steps)?
2. Battery step: wait for evidence (recommended) or include now?
3. Pictures: draw per manufacturer (Samsung, Pixel, generic), or one generic set?
