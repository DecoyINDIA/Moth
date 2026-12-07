# Payment and bank apps (MTH-047)

Status as of 7 December 2026: **implemented and pushed; checked on an API 34 emulator with a stand-in app; not checked with a real payment app or on a phone; not independently reviewed (owner waived a separate reviewer).** Ledger row: MTH-047 in [IMPLEMENTATION_LEDGER.md](IMPLEMENTATION_LEDGER.md).

## 1. Field report

On 7 December 2026 the owner reported that a tester who installed the tester APK the day before (Samsung Galaxy S21 FE, India) could not pay in any UPI app, at least for large amounts. Small amounts were not tried. The payment apps stopped every payment, said Moth was checking or taking over the screen, and told the tester to uninstall Moth. The owner asked whether a Play Store listing would fix it, or whether Moth's way of working is the cause.

## 2. Cause (from sources, not from a device log)

No log, screenshot or error text from the S21 FE was captured. The cause below rests on published sources and is the best explanation, not a confirmed diagnosis of that phone.

- Google Pay India says it pauses payments ("Payments blocked due to suspicious activity, take immediate action") when it finds "unknown or unauthorised app(s) with active accessibility permissions", to stop remote phone takeover scams. Its remedy is to turn off accessibility for unknown apps, uninstall them and change the UPI PIN. The page gives no allowlist, no duration, no difference between small and large amounts, and no date. [Google Pay Help](https://support.google.com/pay/india/answer/17165523?hl=en).
- Developers of other accessibility apps report PhonePe, Paytm, Google Pay and bank apps behaving the same way, and say they check that a non-Play-Store accessibility service is switched on, not what it does ([Jarvis-mobile PR #18](https://github.com/Rakesh-1143/Jarvis-mobile/pull/18), [StayClean issue #3](https://github.com/abhilashongit/StayClean/issues/3), [gpay-india-accessibility-fix](https://github.com/gdr1999/gpay-india-accessibility-fix)). One of them reports that on newer Google Pay builds the block can stay until the phone restarts, and that "Display over other apps" may be flagged separately. Both are the reporter's own claims, unconfirmed by us.
- Moth cannot read other apps' screens: `canRetrieveWindowContent`, `canPerformGestures` and `canTakeScreenshot` are all false, and the repository guard enforces it. That does not help, because the payment apps look at which services are on. Moth also draws a floating pill with `TYPE_ACCESSIBILITY_OVERLAY`; whether any payment app treats that as an overlay risk is not known.
- Reports on scam-prevention policy say NPCI is discussing device-level safeguards with Google, including limits for devices with risky permissions. These are proposals, not confirmed rules ([Outlook Money](https://www.outlookmoney.com/banking/npci-in-talks-with-google-to-strengthen-android-security-against-upi-frauds)). No NPCI circular naming accessibility services was found.

## 3. Would a Play Store listing fix it?

Not by itself. Google's Play Integrity "app access risk" verdict reports Play-installed apps that could control the device as `KNOWN_CONTROLLING` and other apps as `UNKNOWN_CONTROLLING`, and automatically excludes only accessibility services that passed Google Play's enhanced accessibility review ([Play Integrity docs](https://developer.android.com/google/play/integrity/app-access-risk)). Moth declares `isAccessibilityTool="false"` and says it is not an accessibility tool, so it would not be excluded. A listing would change the label and remove the install-time warnings (see [SETUP_JOURNEY.md](SETUP_JOURNEY.md) §5), but each payment app decides what it blocks, and we found no statement that a Play-installed service is allowed. Not tested with a real Play build. Separately, Google's March 2026 changes limit non-accessibility apps' use of the accessibility API on Android 17.2 when Advanced Protection Mode is on ([Malwarebytes](https://www.malwarebytes.com/blog/mobile/2026/03/google-cracks-down-on-android-apps-abusing-accessibility), [Help Net Security](https://www.helpnetsecurity.com/2026/03/19/google-android-accessibility-api-restrictions/)): a separate risk for the counter on those phones.

## 4. What was built

| Part | Where |
|---|---|
| Matching: 29 named UPI, wallet and bank packages, plus package segments containing `bank`, `pay`, `paisa`, `wallet` or `bhim`, or starting or ending with `upi`. Never Moth, `com.moth.app*` or the five watched apps | `PaymentApps.kt` |
| The one private flag: a `SharedPreferences` boolean `paused_for_payment`, written synchronously, never which app or when | `PaymentApps.kt` (`PaymentPause`) |
| Switch-off: the first line of `onAccessibilityEvent` checks the package; on a match the service marks the pause, hides the pill, settles the item on screen (`leave()`), posts the notification, ends the session and calls `disableSelf()` | `MothObservationService.kt` (`stepAsideForPayment`), `TesterCalibration.pausedForPayment` |
| Notification "Moth paused while you pay" (id 4202, same channel, private on the lock screen, tap opens Moth); cleared when the service starts | `TesterNotification.kt` |
| Counter tab card "Paused for your payment" with Switch back on, skipping the disclosure and restricted-settings screens; "Android said no" still reaches Allow once | `SetupFlow.kt` (`PAUSED_FOR_PAYMENT`), `MothCounterSetupScreens.kt`, `MainActivity.kt` |
| Copy on the on-screen Counter, Android's service page and the Counter tab says Moth switches off for payment and bank apps | `strings.xml`, `counter_resources.xml` |
| Tests: `PaymentAppsTest` (5), `SetupFlowTest` (3 new) | `app/src/test` |

Privacy boundary unchanged: only the package name of the event is compared; the log line says "payment or bank app" without a name; nothing is stored beyond the one boolean; no new permission; no internet.

## 5. Evidence

- Host: 178 of 178 unit tests, `assembleLocalCapture`, `assembleLocalRelease`, `assembleLocalDebug`, `lintLocalRelease` (0 errors, 22 warnings, none on the new files), `check_repository.py` and `--merged`, 11 of 11 guard tests.
- Emulator: new AVD `moth_pay_test` (API 34 Google APIs x86_64), capture build installed with adb, service switched on with `settings put secure`. A stand-in app `com.example.testbank` (built locally, a blank screen, not committed) started from the shell: `enabled_accessibility_services` became empty 28 ms after `START`, before the stand-in's own code ran; the flag was written; the notification posted and its text rendered; tapping it opened the Counter tab with the paused card; switching the service on brought Moth to the front and cleared the flag and the notification. YouTube, Settings and Chrome left the service on. No crash. Repeated on the final build.
- Distribution: `dist/Moth-Tester.apk` from source `76120ef`, commit `164934b`; SHA-256 `09361a3289935a96bcec826ac95a86fba19f8dc580ccd0778735adefa658f73d`; Moth Tester key (`bf5b38a0…bf86d27`); v1, v2 and v3 verify; the public raw URL serves the same hash. It installs over the MTH-045 copy without an uninstall. It also carries MTH-046 milestone effects, never run on a device.

## 6. Not established

- That Google Pay, PhonePe, Paytm or any bank app then accepts a payment. No real payment app or bank account was used.
- Whether the S21 FE had Moth's service as the only trigger, or also USB debugging, the floating pill as an overlay, or Play Protect.
- How a block raised earlier clears (restart or not).
- Behaviour on Samsung One UI; the paused card was checked on stock-style Android only.
- Payments inside apps the matcher does not name, or whose package contains none of its words (Amazon Pay inside Amazon, WhatsApp Pay, a bank with an unusual package name). A name containing `pay`, `bank` or `upi` that is not a payment app switches the counter off until it is switched back on (a false match costs one tap; a miss costs a blocked payment, so the match leans wide).
- That the service's `disableSelf()` always lands before a payment app inspects accessibility. On the emulator it did, by about 28 ms after launch; a payment app that checks at install or in the background is not covered.

## 7. Field test plan (for the S21 FE tester)

1. Settings → Accessibility → Installed apps → Moth Tester → Off. Restart the phone. Pay once without Moth. Record what the payment app says (a screenshot of any error text is the most useful evidence).
2. Install the refreshed APK from the link. Switch Moth on.
3. Open Instagram or YouTube, confirm the counter works.
4. Open the payment app. Record: did the payment app show any block message; did Moth's notification appear; did Moth's pill disappear.
5. Make a small, then a large payment. Record whether each went through.
6. Open Moth, tap Switch back on, confirm it returns and counts.
7. If a block message appears, note its exact words and whether a restart clears it.

Report the results in [IMPLEMENTATION_LEDGER.md](IMPLEMENTATION_LEDGER.md) (MTH-047) and here.

## 8. Message for testers (draft to paste)

```
Update for Moth Tester: payments.
Some UPI and bank apps (Google Pay, PhonePe, Paytm) refuse to pay while an app with an accessibility service is switched on. This is their scam protection, not a fault in Moth or your phone.

Please install the new version from the same link: https://github.com/DecoyINDIA/Moth/raw/main/dist/Moth-Tester.apk
It switches Moth off by itself when you open a payment or bank app. Afterwards, open Moth (or tap its notification) and tap "Switch back on".

If a payment app already blocked you: turn Moth off (Settings → Accessibility → Installed apps → Moth Tester), restart your phone, then try again. If Google Pay still blocks, follow its own steps or contact Google Pay support.
Paying inside Amazon or WhatsApp? Switch Moth off by hand first.
```

## 9. Decisions and open items

- **Not building now (owner, 7 December 2026):** a manual "Pause to pay" button for payments inside apps the matcher does not name. Revisit if the field test finds missed apps.
- Owner decision, not engineering: whether to keep an accessibility-based counter at all if payment apps tighten their checks; a counting mode with no accessibility service is not designed.
- Owner decision: a Play testing track removes the install warnings (not the payment block); it needs separate publishing authorization (AGENTS.md).
- Open: review of the 29 named packages against the real packages on a phone (they come from memory of public listings, not a device check), including `com.mobikwik_new`, `com.msf.kbank.mobile`, `com.snapwork.hdfc` and `money.super.payments`.
