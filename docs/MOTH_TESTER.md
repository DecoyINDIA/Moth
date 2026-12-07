# Moth Tester (local capture build)

**Status: owner-directed engineering test aid. Counting is unverified. This is not verified measurement, not a release and not a production-ready build.** Review state per ledger row: MTH-026 was implemented but not independently reviewed. MTH-027 and MTH-028 were independently reviewed with non-blocking findings. MTH-029 (the trim) was independently reviewed; the first review failed, and its findings were fixed before commit (see the [ledger](IMPLEMENTATION_LEDGER.md)).

This page is the single reference for the Moth Tester. It covers:

- what the tester is
- how to install and use it
- exactly what it reads
- how it counts
- how it is built and guarded
- what has and has not been verified
- how it got to its current form

It does not replace [MEASUREMENT.md](MEASUREMENT.md), [PRIVACY.md](PRIVACY.md) or [SECURITY.md](SECURITY.md). The gates they describe still apply to every other variant.

## 1. What it is

The Moth Tester is the Moth app plus one extra: an Android accessibility service. For **Instagram** (`com.instagram.android`), **YouTube** (`com.google.android.youtube`), **Facebook** (`com.facebook.katana`), **Threads** (`com.instagram.barcelona`) and **X** (`com.twitter.android`) it keeps a tally of reels, Shorts, posts and full-screen videos. The tally appears in two places:

- a small floating pill with the Moth mark
- Moth's own **Counter** tab

The tester exists so that:

- the owner can see on a real phone whether counting works at all
- the structural events a real device sends can be inspected and the counting rule tightened

| | |
|---|---|
| Application id | `com.moth.app.capture`, labeled "Moth Tester". It installs beside any other Moth build |
| Build | The `capture` build type, `versionName` 0.1.0, min API 30, target API 36. The distributed copy is `localCapture`. The build type also combines with the `lab` flavor (`labCapture`); that variant is not distributed |
| Signing | Signed with the local Moth Tester key (see §9). This is not a release signature |
| Where it exists | Only in the `capture` build type. The `debug` and `release` build types keep the service disabled |
| Distributed copy | `dist/Moth-Tester.apk` on `main` in the public repository (see §9) |

The tester is none of the following:

- verified scrolling
- a city comparison input
- a history input
- a detector profile
- an approved research instrument

`BundledObservationProfiles` stays empty. Counts never reach the session engine, storage or the network.

### The app around it (MTH-029)

At the owner's request, the app was trimmed to counting, comparing and the floating bar. It has three tabs:

- **Counter** shows the tester's total and per-app counts with **Reset**. It also links to the floating bar and to Compare. In builds without the tester, it shows that counting is not available there.
- **Compare** is the city comparison screen. Real comparisons stay disabled. The lab flavor keeps its synthetic fixture.
- **Settings**:
  - the 13+ confirmation
  - accessibility and appearance
  - the floating bar
  - privacy and data deletion
  - About and licenses

The floating bar screen keeps only the starting-position setting that the real pill uses. Its session time, item count and comparison switches were removed because they had no effect on the pill. The synthetic in-app floating preview was removed at the owner's later request ("Delete preview keep real one"); the real pill described in §3 is the floating counter.

The trim removed these features:

- the manual timer
- History and recaps
- Activities
- voice and tone
- the supported-feeds screen
- troubleshooting
- retention choice
- export

The encrypted history store, deletion and the under-13 erase remain, for a future verified-measurement path. Onboarding has two steps: a one-tap "I am 13 or older" (with a separately confirmed "I am under 13"), then turning on the counter. Since MTH-033 no age band, residence or city is asked for or stored; Compare reads its city from the time zone setting each time.

A friends leaderboard is **not** built. It needs accounts and a server, and AGENTS.md requires separate authorization for paid infrastructure and public deployment.

## 2. Install and set up

> **Read [SETUP_JOURNEY.md](SETUP_JOURNEY.md) first if you are sharing the tester.** It has the full field report (Samsung S21 FE, India), every warning a sideloading user can meet, and a ready-to-paste message to send with the link (§5). In short, two Android blocks are expected because the tester uses an accessibility service, and neither is a bug:
> - **Before install:** Google Play Protect may block it ("App blocked to protect your device"). Samsung's own installer shows this only as "App not installed". Turn off Play Store → Play Protect → settings → "Scan apps with Play Protect", install, then turn it back on.
> - **After install:** the service is greyed out as "Controlled by restricted setting". Allow it in App info → ⋮ → **Allow restricted settings** (step 4 below).

1. Download the APK from `https://github.com/DecoyINDIA/Moth/raw/main/dist/Moth-Tester.apk` and open it on the phone. Android will ask you to allow installs from the browser or file manager.
   - If you downloaded an earlier copy, delete it first. Browsers may save a new download as `Moth-Tester (1).apk` and leave the old file under the original name.
2. Open Moth Tester and finish the two setup steps. Both the second step and the **Counter** tab show the card "Turn on the reel counter". Its **Open accessibility settings** button opens Android's accessibility settings directly.
3. Choose **Moth Tester** in the list and switch it on. Android requires you to do this yourself; the app cannot.
4. If Android says the setting is restricted (common for sideloaded apps):
   1. Open the Moth app info page.
   2. Use the three-dot menu and choose **Allow restricted settings**.
   3. Repeat step 3.
5. Open Instagram, YouTube Shorts, Facebook, Threads or X. In Facebook, Threads and X the pill appears at 0 as soon as the app is open. In Instagram and YouTube it appears after your first swipe in Reels or Shorts. It then counts as you swipe reels or scroll past posts. Come back to Moth's **Counter** tab to see each app's count.

**After installing an update, turn Moth Tester off and on again.** Replacing the APK while the service is on leaves Android listing it under "Crashed services". It still reads as on, but no events arrive, so no pill appears and nothing counts. This was reproduced on the API 36 emulator; `adb shell dumpsys accessibility | grep Crashed` shows it. The Counter card reads the enabled-services setting and cannot tell this state from a running service.

When any accessibility service is switched on, Android may add its own floating accessibility shortcut button. That button only turns the service on or off. It has no counter and is not Moth's pill.

## 3. Using the pill and the Counter tab

How the pill behaves:

- **Appears** in Facebook, Threads and X as soon as the app is on screen, starting at 0. In **Instagram and YouTube** it appears only on a reel or Short: after the first swipe in a full-screen vertical pager (see §4, "Surface rule"). It stays off on the home feed, search, profiles and long-video pages. The accessibility service draws it as an accessibility overlay, so it needs no "display over other apps" permission.
- **Status bar number.** An ongoing, silent notification shows the same total as a number in the status bar icon, with each app's count when expanded. It appears once a watched app has been opened, stays while the service runs, is hidden on the lock screen and opens Moth when tapped. On Android 13 and later, guided setup asks for notification permission on its own screen ("Show the total in the status bar?"), not when Moth opens; without it the notification is skipped and counting is unaffected. It is separate from the pill, so Hide only hides the pill.
- **Shows the total** across all watched apps.
- **Tap** opens a black card below the pill (MTH-038), in the manner of a system pill's expanded card:
  - the total, large, labelled as an unverified tester count across all apps since the last reset
  - a **By app** panel: a segmented bar of each app's share and one row per app with its count and percentage (for example `Instagram 12 · 71%`). Each app keeps its colour from when it first appeared in the tally
  - **Reset count** and **Hide until next visit**

  Tap the pill again, or anywhere else, to close it. While the card is open the pill's window is told that a touch landed elsewhere (Android gives no position for another app's touch), only to close the card.
- **Drag** to move it.
  - It keeps the position you leave it in while the service runs.
  - At the top, it can go up to just below the camera cutout, or to 4 dp from the top edge on a display without a cutout.
  - Left, right and bottom are clamped to 8 dp inside the system bars.
  - By default it starts **docked in the status bar** (reworked in MTH-038): a black capsule with a faint ring, centred on a camera hole, waterdrop or notch in the middle of the top edge, or on the screen with a corner camera or none. Where it sits depends on whether the pill's own window reports the status bar as shown:
    - **reported hidden:** in the status bar band, spanning the camera. The Moth mark is left of the camera, the count right of it, both sides equally wide so the camera is in the exact middle
    - **reported shown:** just below the status bar (4 dp under the band), so it cannot touch the clock or status icons

    On the owner's OnePlus (Android 17) that report says hidden even while the status bar shows (the system itself reported it shown throughout Instagram, X and Facebook), so there the pill always spans the camera. That is the owner's choice after trying the below-the-bar position. The network icons there start 22 dp right of the camera, so a long count can reach them. Dragging it out turns it back into the full-size floating pill; dropping it near the top snaps it back into the dock.
  - If you chose Left, Center or Right in Moth's floating bar settings instead, it starts at the vertical middle of the screen at that edge.
  - The pill shows a single-colour (light) Moth mark on the dark capsule. The mark is half the capsule height and inset equally from the top, bottom and leading edge.
- **Reset count** clears every app's count and shows 0.
- **Hide until next visit** hides the pill until you leave the watched app and come back. Switching directly from one watched app to the other does not end a hide.
- **Hides itself** when you go to another app, Moth itself or the home screen, or turn the screen off. Counts and position are kept.
- **Milestones** (MTH-046): the ladder is 50, 100, 250, 500, 1,000, 1,500, 2,000, then every 500. Each crossing in a session plays once, in this order: a haptic, the pill's effect, then (from 100) an effect around the pill. When one update jumps past several milestones, only the highest plays. Nothing plays when the pill first appears, after Reset, or while the by-app card is open (the pill still pops then).
  - **50, Flicker**: a light tick; the pill pops on a damped spring, the wings beat twice and a peach ring fades from the capsule.
  - **100, Halo**: a double click; a bigger pop with three wing beats, and two gold rings spread from the pill.
  - **250, Dust**: a rising buzz and a click; the pill opens into a dark card around itself showing "250" and "reels, Shorts and posts", gold dust falls from it, then the card closes. Milestones from 500 up play Dust too until their own effects are built.
  - The number takes a warmer colour at each milestone and keeps it until Reset, so it stays right if the pill is redrawn.
  - **Reduced motion**, or Android's animations turned off, keeps the colour and the haptic and drops all motion. **Touch feedback** off in Moth's settings drops the haptic. Haptics follow the phone's vibration and Do Not Disturb settings.
  - The effects around the pill live in a separate window that takes no touches and is removed when the effect ends. Particles are timed per second, not per frame, and nothing is allocated per frame. On-device smoothness has not been measured yet.

The **Counter** tab shows the same counts: the total, a row per watched app and **Reset**. Reset there clears the same in-memory counts as the pill's Reset, and redraws the pill if it is showing. The counts reach the screen through `LiveTally`, an in-memory `StateFlow` shared by the service and the app in the same process. Nothing in it is stored or sent.

## 4. How counting works

Counting is **per app**, and the pill shows the **sum**.

- Each watched app has its own tally and its own pager baseline. Leaving an app and returning starts a new visit: the item first seen leads again and counts once it has had its second (below). In a resumed Shorts visit the first event is the page swiped to, so the Short on screen on return and that page count as one.
- Counts survive leaving an app, switching apps and the screen turning off. Only **Reset** clears them.
- Counts are held in memory in the running process and are lost when the app process stops. Switching the service off and on inside the same process keeps them, so the Counter tab can show earlier counts while the service is off.
- **Delete all data** and choosing "I am under 13" clear the counts. The service shows no pill and counts nothing until 13 or older is confirmed (so also after an update from an install that never chose an age band; the Counter tab then shows a confirm button), while Moth's settings are still loading (a moment after the phone starts), and while settings need recovery. Delete all clears the counts first, even if an erase step fails.
- Nothing is written to storage.

The rule lives in `PagedReelTally` (rewritten in MTH-031, timed in MTH-039). **One rule for every watched app: an item counts once it has led its view for at least 1 second.** The leading item is the reel on screen in a pager, or the post at the top of a feed.

- An item starts leading when the view moves forward to it. It stops when the view moves on, by event time. So the second is measured from when it settled until the next item settled, and it includes the next swipe's motion (a few tenths of a second).
- Items skimmed past faster than that do not count, in Instagram, YouTube, Facebook, Threads and X alike, apart from the bounded exceptions under known gaps in §12. A fast fling or a quick run of swipes counts only the item it stops on, once that item has had its second. A one-second pause on a feed counts the post at the top; a slow scroll counts each post that stays at the top for a second.
- A timer counts the item while the person is still on it, without waiting for the next scroll. Leaving the app counts the item on screen if it already had its second, by the time of the event that showed the app was left.
- Moving back makes no item lead, so going back to an earlier item never counts it. Moving forward to an item again counts it again.
- The 1 second (`PagedReelTally.MIN_LEAD_MS`) is an owner decision (MTH-039). It has not been checked against real event timing on a phone.

Each scrolling view class keeps its own leading item, so a list of one class never freezes or inflates a list of another. Lists of the same class (most apps' lists share one class name) share one; how well that works on the live apps is unverified. The rule reads each scroll event with the best signal the event carries:

1. **List positions** (`fromIndex`, `toIndex`): the leading item changes when the first position moves forward, by any number of items.
   - A reel pager leads one item per swipe, whether or not the next page peeks in at rest.
   - A feed leads the post at its top. A feed or strip showing several items leads nothing on first sight.
   - A drop of more than 3 items (or twice the items on screen) while scrolling forward is a fresh list, such as Shorts reopened or a video viewer opened from a timeline. Its first item leads. A smaller drop while scrolling forward (a pager renumbering its pages) changes nothing.
   - Before MTH-039 a forward leap of more than 3 items counted nothing, and a Shorts burst of more than 3 pages likewise. That is the likely reason fast flings in X and fast Shorts swipes counted nothing while Instagram counted every reel swiped past, but it is a reading of the code: no X event has been captured, so whether X reports positions at all is unknown.
2. **No position, but a vertical scroll distance**: each screen height of travel is one item, and the item more than half on screen leads.
3. **Only sideways movement**, such as a carousel or a story strip: never counts.
4. **No signal at all** (no position and no movement): a burst of scroll events separated from that view's previous event by at least **600 ms** is one swipe. The item it lands on leads from the burst's last event. Direction is unknown, so swiping back also counts.

Surface rule (MTH-032, Instagram and YouTube only). `ReelSurfaceGate` decides from structure whether a full-screen vertical pager is on screen. Until it is, the pill is hidden and **nothing counts**, so scrolling the home feed or a long-video page adds nothing.

- A pager step turns it on: a view class reports one page, then the page just before or after, having moved about a screen height (net; scrolling back and forth on one page cancels) since its page last changed, when Android reports distance. The page it left is counted with the one it swiped to.
  - Travel is kept until the page changes (MTH-034). A pager that reports its current item as both indexes on every event (the `ViewPager2` shape, per AndroidX source; never observed on a device, and nothing shows that Shorts uses it) switches page part-way through a swipe, so the travel between two page changes is the end of one swipe plus the start of the next. Before MTH-034 the travel was reset on every single-page event, so that shape could never turn the surface on and nothing counted. Such a pager turns it on at its second swipe; the Short open before the first swipe is not counted.
- Three or more items visible at once in a vertical list turns it off. A full-screen pager shows at most two, even mid-swipe. Comment lists inside a reel therefore hide the pill until the next swipe.
- Sideways events, and events with no positions and no distance outside the rule below, never change the surface.
- A pager that reports **no positions but measured travel** (the YouTube Shorts shape captured in MTH-035) turns it on at its second full swipe. A swipe is a burst of events on one view class, and a pager comes to rest exactly a whole page from where the burst started (544 px on the 640 px emulator screen, every time). The second swipe in a row that moves the same distance as the first, to within 0.5% (at least 3 px), and between half and 1.1 screen heights, turns it on and passes the Short started on plus one per swipe to the counter (3 once the last has had its second). Since MTH-039 each earlier swipe is passed on with the time it came to rest, so the 1 second rule judges those Shorts by how long they actually stayed. While it is on, each further page of travel on that class leads one Short; travel back moves the position without counting; a swipe that springs back counts nothing; two quick swipes merged into one burst lead two Shorts, and the one passed through mid-burst stays well under a second, so only the one it stops on counts. The parent views that report the same swipe are never read, and while it is on no event without positions and distance is read from any view. Two swipes in a row that come to rest between pages turn it off. After Home or another screen turned it off, the page height is remembered, so one swipe of exactly a page turns it back on, if the page height is unchanged. On the emulator it was 544 px and, after one visit to Home, 568 px for the rest of the run; a new height is learned again from two equal swipes.
- **Returning to an app** (MTH-035). Leaving the app (another app, the home screen, the screen turning off) turns the surface off, but if it was on, returning to the same app within 10 minutes turns it straight back on, before any swipe, because apps reopen on the screen they were left on. A travel-only pager keeps its page height, so the first swipe after returning counts one, and on a later visit one swipe of exactly a page turns the surface on again. Returning later, or after leaving from a feed, waits for a pager step as on a first visit. The 10 minutes are measured on a clock that keeps running while the phone sleeps. A policy change (under 13, Delete all) and the service stopping forget this; Reset clears only the counts.
- A pager that reports **no positions and no distance** (the shape the YouTube Shorts pager sent on the API 36 emulator in MTH-027) turns it on with its third swipe: three bursts on one view class, each at least 600 ms after the last, all counted. An empty list that is still loading sends the same shape, so this needs one swipe more than a positioned pager and applies only to a class that has never reported a position or a scroll distance. If that class later reports either, the surface turns off. A slowly loading empty list that sends three separate blank bursts can still turn it on and add up to 3.
- A change of window class inside the app (another screen) turns it off until the next pager step. Window classes in the first 1.5 s after the app comes to the front do not: an app sends several as it reopens (YouTube on unlock sent a frame and then its activity, 31 ms apart, which turned a resumed surface off before MTH-035 handled it). A window change in the 2 s before the app is left does not stop the surface resuming: YouTube also sends one as the screen turns off, just before the screen-off broadcast.
- Known weak spots, all expectations rather than observations:
  - Once on, it stays on over any surface that never shows three or more items at once and changes no window class. Leaving Shorts for Home by the bottom bar can therefore keep the pill up, and **count** Home scrolling, until an event shows three or more Home items.
  - A feed post that fills most of the screen can look like a pager step. Since MTH-034 the travel between two lone rows is the row's full height, so feed rows taller than 0.8 of the display height turn the surface on (pinned by a test).
  - The page the pager left is counted with the one it swiped to, except when the tally already saw that view class move and the baseline was a layout pass; then one reel is missed.
  - A no-position view that is not a pager and never reports a position or distance can turn it on after three bursts.
  - A travel-only view that is not a pager (a scroll view) turns it on if two swipes in a row move the same distance to within 0.5% and between half and 1.1 screen heights. The second swipe is checked on every event, so a fling that passes that distance mid-way can match.
  - Returning within 10 minutes shows the pill even if the app was closed in the background and reopens on its home screen. It stays until list evidence turns it off, and a positioned feed that shows fewer than three items can count while it is on.
  - Leaving YouTube can leave a picture-in-picture window. A window event from it marks YouTube as on screen until the next event from the app in front.
  - Android delivers scroll events from a window only after a window-state event from that window arrived while it had focus, when no service tracks windows (AOSP `AccessibilityWindowManager`; Moth cannot track windows without content access). After an app switch that event can, in principle, arrive before focus moves, and then no scroll reaches Moth until the app sends another. Not observed on the emulator.
- Evidence (MTH-035, API 36 emulator, YouTube 20.10.41): the Shorts pager is `android.support.v7.widget.RecyclerView` with no positions and the exact travel of each swipe; two parent views report the same swipe with travel that returns to 0; Home reports positions with three to six videos visible; tapping the Shorts tab raises a window-state event. With MTH-035 live runs turned the surface on at the second full swipe (count 3), kept it on through two screen-off and unlock rounds inside Shorts (next swipe counted once each time), relearned a 568 px page height after Home, counted each later swipe once, left a sprung-back swipe uncounted, hid the pill on Home and in Settings, showed it again at once on returning from Settings with the next swipe counted, and turned back on with one swipe after Home. No Instagram event has been captured; the Instagram steps in the tests are synthetic.

Other rules:

- The item on screen when a view is first seen in a visit leads. With positions this needs a single item on screen; the distance and timing rules lead from the first event of any view. No event arrives while the person watches that item, so the first view seen after the app last reported a window (coming to the front, a tab such as Shorts, a sheet, another screen) is taken to have led since that window event, and since the app came to the front when it reopened on a reel surface it was left on. Any other first sight leads from its own first event.
- A window event does not end the item that leads: an app may send window events between swipes. The item that leads stops leading only when the view moves on, the app is left, or scrolling shows the reel surface is gone (a list of three or more items, or a Shorts pager resting between pages).
- A view that has reported real movement also sends zero-movement events on layout passes (an item loading, a nested strip rebinding). Those never count. Sideways movement alone never turns off the timing rule for a view. Android batches unmeasured distances by adding their -1s; those are not read as scrolling back and still count by timing.
- In Facebook, Threads and X any vertical list counts, including comment lists and menus. In Instagram and YouTube only what passes the surface rule counts; a comment list showing three or more items turns it off. The timing fallback applies to any view that reports no signal.
- Only `TYPE_VIEW_SCROLLED` events count. Window-state events only mark which app is on screen.

Why the rule changed (MTH-031, owner report: Facebook and Threads never counted, X counted once or twice, YouTube Shorts sometimes froze):

- The old rule counted a position only beyond the furthest one ever seen, shared by every view of the same class. A fresh list starting again at 0 (Shorts reopened, a new X video viewer), or a background timeline of the same class at a high position, froze the count.
- It counted positions only when exactly one page was on screen. Pagers whose next page peeks in at rest, and every feed, never report that.
- Switching between view classes counted the new view and reset the old one's baseline every time.
- Threads (`com.instagram.barcelona`) was not watched.

These causes come from the Android 36 framework source (`View` scroll-event batching) and the reported symptoms. No live Facebook, Threads, X or Shorts events have been captured, so the fit to each app is still unverified.

Every other app is not watched, so it is never counted. Apps other than the five watched ones are noticed only to know that the watched app was left.

## 5. What it reads, logs and stores

The service is declared with **no** capabilities: `canRetrieveWindowContent`, gestures and screenshots are all off.

Since MTH-035 it sets `FLAG_INCLUDE_NOT_IMPORTANT_VIEWS` **when YouTube becomes the watched app in front**, and clears it when another watched app does. Leaving YouTube for the home screen, a non-watched app or a screen-off keeps it set, so Shorts scrolls still arrive after unlocking inside Shorts, when YouTube may send no new window event; events from non-watched apps are ignored either way. Without it Android drops events from views an app marks not important for accessibility, and the YouTube Shorts pager is one: on the emulator, none of its scroll events reached the service, while `uiautomator`, which includes such views, saw every one. Instagram, Facebook, Threads and X receive the events they did before once their first event has arrived (that first event, if it is a scroll from a hidden view, can still count once). A window event from a YouTube picture-in-picture window while one of them is in front sets the flag again until that app's next event. If the service starts while YouTube is already in front, Shorts scrolls arrive only after YouTube's next window event (opening a tab or another screen). The flag switching lives in the untested `TesterCalibration` glue; only the emulator run shows it working. The flag widens which events arrive, not what is read: no window content, nodes or text become available, and the same structural fields below are the only ones used.

From each event it uses only:

- event kind
- package name
- view class name, kept only if it looks like a Java identifier
- `fromIndex`, `toIndex`, `itemCount`
- `scrollDeltaX`, `scrollDeltaY`
- event time

Two more inputs:

- It compares a window's class name with Moth's own `MainActivity`, so that Moth's window counts as leaving a watched app.
- It reads the `DEFAULT_INPUT_METHOD` secure setting, so the keyboard is not mistaken for another app.

It does not read text, content descriptions, nodes, handles, media or screenshots. For packages other than the five watched ones, it looks only at the package name of window changes.

| Surface | What goes there |
|---|---|
| On-device log (`MothCalibration`) | One line per structural event (package, kind, class name, indexes, item count, deltas, event time `t=` in ms since boot, and the surface rule state after the event `gate=on/off`, or `none` in apps without it). One `TALLY` line per counted step with the total and per-app counts. One line when counting is closed (`counting off: settings not loaded or 13 or older not confirmed`, which does not say which) and one when the status bar number cannot be posted (`status bar number off: notifications not allowed for Moth`). No content |
| Notification (`TesterNotification`) | The total as a number in the status bar icon, and each app's name and count. No content. Hidden on the lock screen |
| `LiveTally` (in memory) | Per-app counts keyed by package name, for Moth's Counter tab. Not stored, not sent |
| Storage | Nothing. Counts and position are in memory only |
| Network | Nothing |
| Moth history and comparison | Nothing. The tally feeds neither |

Read the log with `adb logcat -d -s MothCalibration` (§8, Shorts capture script). Do not paste screenshots or feed content into issues or fixtures: AGENTS.md forbids feed text, handles, screenshots and content fingerprints anywhere in the repository.

## 6. How it is built and guarded

| Piece | Location |
|---|---|
| Counter source set and enabling resource (MTH-043) | `app/src/counter/`, wired into exactly the `capture` and `release` build types by `sourceSets` in `app/build.gradle.kts`; `app/src/counter/res/values/counter_resources.xml` (`moth_observation_service_enabled = true`). `app/src/capture` keeps only the "Moth Tester" label and its POST_NOTIFICATIONS and REQUEST_IGNORE_BATTERY_OPTIMIZATIONS manifest (MTH-045: setup asks Android once to leave the counter running); `app/src/release/AndroidManifest.xml` adds the same two permissions |
| Service glue and state | `app/src/counter/kotlin/com/moth/app/measurement/TesterCalibration.kt` |
| Floating pill | `app/src/counter/kotlin/com/moth/app/measurement/TesterBar.kt`. It reuses `overlay/CounterPill.kt`; `pillTopLimit` gives the cutout-based top limit, `dockedPlacement` and `splitPillWidth` the docked position (MTH-038) |
| Bridge to the Counter tab | `app/src/main/kotlin/com/moth/app/measurement/LiveTally.kt` |
| Per-app tallies | `app/src/main/kotlin/com/moth/app/measurement/AppTallies.kt` |
| Counting rule | `app/src/main/kotlin/com/moth/app/measurement/PagedReelTally.kt` |
| Counter tab and setup card | `ui/MothSessionScreens.kt` (`TodayScreen`, `CounterPanel`, `TesterCounterSetup`) |
| Accessibility button and guided setup (MTH-045) | `MainActivity.kt` (`openAccessibilitySettings`, `openAccessibilityFromSetup`, `observationServiceOn`, `refreshPermissions`); `SetupRun.kt`; `ui/SetupFlow.kt` (`nextSetupStep`); `ui/MothCounterSetupScreens.kt`; `ui/MothSetupScreens.kt`; `ui/MothUiState.kt` (`MothPermissionsUi`, setup `MothAction`s); the full design and device record are in [SETUP_JOURNEY.md](SETUP_JOURNEY.md) |
| Strings | `app/src/main/res/values/strings.xml` (`tester_*`, `counter_*`, `app_instagram`, `app_youtube`, `app_facebook`, `app_x`) and the capture resources above |
| Tests | JVM: `PagedReelTallyTest` (26) and `AppTalliesTest` (6) under `app/src/test/kotlin/com/moth/app/measurement/`. Compose: `MothSafetyUiTest` checks the Counter tab's total, per-app rows, Reset and the setup card with a synthetic tally |

Guards that keep the tester from leaking into other variants:

- `scripts/check_repository.py` permits the enabling resource only under `app/src/counter`. It fails if any other source set turns the service on, or if the counter source set feeds any build type other than `capture` and `release`.
- Since MTH-043 the `release` build counts too, behind the "How Moth counts" prominent disclosure; R8 strips the `MothCalibration` info logs there. The `debug` build type ships the stub in `src/debug`, and the service stays manifest-disabled. There `testerAvailable` is `false`, so the setup card, the counts and the accessibility-settings interception never appear. The Counter tab shows that counting is not available.
- The bundled detector registry (`BundledObservationProfiles`) is empty and is not touched by this build.

The service lifecycle:

- `configure` starts capture and keeps earlier counts from the same process. It registers the Counter tab's Reset handler and a screen-off receiver that ends the visit. It sets the event mask to window-state and view-scrolled changes.
- `stop` ends the visit, removes the pill (so the dragged position is forgotten) and unregisters the receiver.
- Moth's own `MainActivity` window counts as leaving a watched app. Moth's own pill window, system UI, Android system dialogs and the keyboard do not.

## 7. Build and check

```powershell
./gradlew :app:assembleLocalCapture        # app/build/outputs/apk/local/capture/app-local-capture.apk
./gradlew :core:test :app:testLocalDebugUnitTest
./gradlew :app:lintLocalCapture :app:lintLocalDebug :app:lintLabDebug
python scripts/check_repository.py         # repository guard
```

To refresh the distributed copy:

1. Copy the built APK to `dist/Moth-Tester.apk`.
2. `git add -f` it, since the folder is ignored by default.
3. Commit it on its own, so that the build source is the preceding commit.
4. Name both commits in the ledger row.

## 8. Evidence

Labels follow AGENTS.md: *implemented*, *verified*, *independently reviewed*, *disabled pending verification*, *externally blocked*.

| Claim | State |
|---|---|
| Per-app tallies, total, reset, leave and switch behavior | Implemented. JVM unit-tested for the tally classes only; the `TesterCalibration` glue has no tests. Independently reviewed in MTH-028 |
| Counting rule (MTH-031): per-view positions, forward movement, fresh lists, layout passes, distance and burst timing | Implemented and unit-tested on synthetic structural values shaped like Android 36 `RecyclerView` events, including each reported symptom (Shorts reopened, X viewer over a timeline, peeking pager, feed, nested strip). **Live counts on Instagram, Shorts, Facebook, Threads and X not verified.** None of the apps loads or is installed on the emulator |
| One-second rule for every app (MTH-039) | Implemented and unit-tested: the same skim-and-stop benchmark passes for a reel pager, a feed, a distance-only view, a pager that reports nothing and the Shorts pages, and the captured Shorts run counts only the Short stopped on after five 0.7 s swipes. The timer and the counting on leaving run only in the service glue, which has no unit test. **Not checked on a phone, and the 1 second is not compared with real event timing** |
| Pill visible on entry over YouTube | Verified on an API 36 emulator with YouTube 20.10.41 (MTH-027). **Superseded by MTH-032:** YouTube and Instagram now wait for a reel pager step |
| Surface rule and status bar notification (MTH-032) | Implemented. `ReelSurfaceGate` and `StatusBadgeText` unit-tested on synthetic structural values (20 and 3 cases), including the MTH-027 no-position shape; `TesterCalibration` and `TesterNotification` glue untested. Independently reviewed (FAIL, then fixed; see the ledger). **Not run on a device or emulator: whether Shorts, Reels, the home feed and long videos separate as intended, and how the status bar number renders, are unverified** |
| Pill stays through system dialogs and hides on Home | Verified on the emulator (MTH-027) |
| Pill hides over Moth's own window, and keeps counts through leave, switch and screen-off | Implemented after an emulator observation that the pill showed over Moth. Not re-checked on a device afterwards. The glue is not unit-tested |
| Setup card on a fresh install, and its button opens Android's accessibility settings | Verified on the API 36 emulator after a fresh install of the trimmed capture APK, on both the second setup step and the Counter tab (MTH-029) |
| Counter tab receives live counts from the service | Verified on the emulator: after the service was enabled and YouTube opened, the Counter tab showed a YouTube row and the "Reel counter is on" card. The count stayed 0 because YouTube did not load videos. A non-zero count and in-app Reset with a live service are **unverified**; the Compose test covers Reset with a synthetic tally |
| Drag limit just below the camera cutout | Logic implemented and reviewed. On the emulator the cutout equals the status-bar height, so a taller real cutout is **unverified** |
| Facebook, Threads and X watched | Implemented (Facebook and X in MTH-030, Threads in MTH-031). Unit tests and the capture build pass. **No Facebook, Threads or X event captured; pill and counting over them unverified.** None of them is installed on the emulator |
| Surface rule for a current-item (`ViewPager2`-shape) pager (MTH-034) | Implemented: travel kept until the page changes. `ShortsReplayTest` (9) replays synthetic frame-by-frame Shorts shapes through the gate and tally; the current-item shape failed before the fix and passes after. **Synthetic only: which shape real YouTube Shorts sends is unknown, and live Shorts counting stays unverified until real events are captured** |
| YouTube Shorts and app switching (MTH-035) | **Verified on an API 36 emulator with YouTube 20.10.41**, Moth capture build: Shorts scroll events reach the service with `FLAG_INCLUDE_NOT_IMPORTANT_VIEWS` (none did before); the surface turns on at the second full swipe and counts each Short once; Home and Settings hide the pill; returning to YouTube shows it at once and counts the next swipe; one swipe after Home turns it back on. `CapturedShortsReplayTest` (7) replays the captured structure, `ReelSurfaceGateTest` adds 16 cases. **Instagram is not installed on the emulator: the Instagram ↔ YouTube switch is tested only with a synthetic Instagram pager. Physical phone unverified** |
| Behavior on a physical phone, other OEM skins, other Instagram, YouTube, Facebook, Threads or X versions | **Unverified.** Physical-device approval cannot come from a unit test or an agent review |
| Real counting, city comparison, `BundledObservationProfiles` | **Disabled pending verification** |
| Research with minors, store submission, production signing, a friends leaderboard backend | **Externally blocked.** Each needs separate authorization |

### Shorts capture script (MTH-034)

Use a capture build that includes MTH-034, so each line carries `t=` and `gate=`. Structure only: no screenshots, no titles, no channel names.

1. Confirm 13 or older in Moth (Settings → Age), turn the Moth Tester service on, and allow notifications.
2. On the computer: `adb logcat -c`, then `adb logcat -v time -s MothCalibration > shorts.txt` and leave it running.
3. Open YouTube and wait on Home for 5 seconds without scrolling.
4. Tap Shorts. Wait 3 seconds on the first Short.
5. Swipe up once, at a normal speed. Wait 3 seconds. Do this five times in all.
6. Swipe down once (back). Wait 3 seconds.
7. Open the comments on the current Short, scroll them a little, close them. Wait 3 seconds.
8. Swipe up twice more, 3 seconds apart.
9. Press Home. Stop the log with Ctrl+C. Note what the pill and status bar showed after each step.

Every scroll frame is one line (about 60 a second while swiping), so stream to a file as above rather than relying on `adb logcat -d` afterwards, which may have wrapped. Before sending `shorts.txt`, check it contains only `MothCalibration` lines. What to look for: whether YouTube sends `SCROLLED` lines at all while swiping (if not, the pager sends no scroll events and nothing can count), the class name and `from`/`to`/`dy` of the Shorts lines, whether `gate=on` ever appears, and any `counting off` or `status bar number off` line.

## 9. Distribution and its limits

The owner asked for the debug APK to be committed to the public repository, so it can be downloaded on a phone. Committing it is public distribution of a debug-signed tester build, done at the owner's request. It does not satisfy the separate authorization AGENTS.md requires for a public deployment or release. It is not a release, not store-submitted and not production-signed.

### Signing key (MTH-036)

The capture build is signed with a dedicated, self-signed **Moth Tester key**, so each rebuilt APK installs over the last one instead of needing an uninstall.

| Item | Value |
|---|---|
| Key | RSA 4096, SHA256withRSA, subject `CN=Moth Tester, O=Moth` (no personal data), valid until 22 April 2054 |
| Certificate SHA-256 | `bf5b38a01de944b8b98a895fae601d93291b767294c47fc9c33b26832bf86d27` (a public fingerprint; check an APK with `apksigner verify --print-certs`) |
| Where it lives | `signing/moth-tester.p12` and `signing/tester-signing.properties` (storeFile, storeType, keyAlias and two passwords, in plain text). The folder is gitignored; `scripts/check_repository.py` fails if any signing material is tracked |
| Used by | The `capture` build type only (`app/build.gradle.kts`), so `localCapture` and `labCapture`. Every other variant (`localDebug`, `labDebug`, release) keeps the ordinary debug key or is unsigned |
| Without the folder | A fresh clone or CI builds the capture APK with the ordinary debug key. That APK installs, but cannot update one signed with the Moth Tester key |

This is a tester key. It is not a release or production key, and having it does not satisfy the separate authorization for production signing, public deployment or store submission (AGENTS.md).

- **Back it up.** Copy the whole `signing/` folder somewhere private, such as a password manager. If it is lost, a new key means uninstalling Moth Tester from every phone once more. Never commit it, paste it into chat, or put it in CI.
- **One-time migration.** Earlier APKs used other debug keys: the prior committed `dist/Moth-Tester.apk` (`82131dc`) used one whose key is not on this machine (SHA-256 `c2acbf09…4bab5`), and this machine's own debug key is `f7092f2a…c1683`. Since `daafa23`, `dist/Moth-Tester.apk` is signed with the Moth Tester key (`bf5b38a0…bf86d27`). Uninstall Moth Tester on the phone once before installing a Moth-Tester-key build over an earlier key. That clears Moth's saved settings (including the 13 or older answer) and the in-memory counts. After that, updates install over it.
- Anyone else who builds the tester needs the same folder, or must uninstall first.

Each committed APK adds about 37 MB to the repository history, so commit one only when a phone needs it. Anyone installing it should know that it asks for an accessibility service, and that the service reads only the structure listed in §5.

## 10. Troubleshooting

| Symptom | Likely cause and action |
|---|---|
| "App not installed" on a first install, or "App blocked to protect your device" ("This app can request access to sensitive data…") | Google Play Protect's fraud protection, which blocks apps with an accessibility service when they are sideloaded from a browser, messaging app or file manager in enrolled regions, including India. It is a permission-and-source rule, not a malware finding: a clean Play Protect scan on another phone does not mean it won't block on this one, and Samsung's own installer reports it only as "App not installed" (confirmed on a Samsung S21 FE in India, 6 December 2026, MTH-044). Workaround: Play Store → profile → Play Protect → settings → turn off "Scan apps with Play Protect", install, turn it back on; or install from a PC with `adb install`. The lasting fix is distribution through a Play testing track, which needs separate authorization (AGENTS.md) |
| "App not installed" (Samsung My Files and other installers show no reason) | Usually a key clash: a Moth Tester signed with an older debug key is still on the phone, and Android refuses an update signed with a different key (§9, one-time migration). Uninstall Moth Tester (Settings → Apps → Moth Tester → Uninstall; check every user profile and Secure Folder), then install again. Before MTH-044 the APK also had only a v2 signature and uncompressed native libraries, which some third-party installers reject; since MTH-044 the tester is signed v1+v2+v3 and its native libraries are compressed |
| No "Turn on the reel counter" card | An older APK was installed. Delete old downloads, uninstall Moth Tester, then install the file just downloaded. The card shows only while the service is off; when it is on, the Counter tab shows "Reel counter is on" at the bottom |
| No pill and no count after an update | The service is under "Crashed services". Turn Moth Tester off and on in accessibility settings. If the log has no `capture started` line since the install, the service is not running |
| No pill, no status bar number and no count in any watched app | Counting is closed: the log shows `counting off: settings not loaded or 13 or older not confirmed`. Confirm 13 or older in Settings → Age. Since MTH-033 an earlier "Prefer not to say" answer no longer counts |
| Service switch is greyed out or refuses | Android's restricted-settings protection: App info > three-dot menu > Allow restricted settings |
| Pill never appears over a watched app | 13 or older is not confirmed (Settings → Age); or in Instagram and YouTube, no Reels or Shorts swipe has been seen yet (§4, surface rule; YouTube Shorts needs two full swipes on a first visit); or, on a build before MTH-035, YouTube Shorts sent no scroll events to the service at all (update the APK); or the service is not on; or **Hide until next visit** was used (leave the app and return); or the app is not one of the five watched packages (Facebook Lite and other variants are not watched) |
| Count rises while scrolling a home feed or comments | In Facebook, Threads and X, feeds count posts scrolled past and any vertical list counts. In Instagram and YouTube, the surface rule can stay on after leaving Reels or Shorts (§4, known weak spots) |
| No number in the status bar | The log shows `status bar number off` when notifications, the permission or the counter channel are off. Notification permission was declined, or notifications for Moth Tester are off in Android settings. On Android 14 and later an ongoing notification can be swiped away; it returns on the next count change |
| Count goes up when swiping back and forward again | Reaching an item again by moving forward counts again. In the timing fallback, swiping back also counts |
| Count does not rise while skimming fast | By design since MTH-039: an item counts only after a second as the reel on screen or the post at the top. The item you stop on counts a second later |
| Counts disappeared | The process or service was stopped. Counts are in memory only by design |
| Only Android's own shortcut button is visible | That is the system's accessibility shortcut, not Moth's pill. The service is off or crashed, or no watched app is open |
| Pill sits under the camera cutout or status bar | Drag it down. Its limit is just below the cutout; a tall cutout is the case still to confirm on a real phone |
| A UPI or bank app will not pay ("Payments blocked due to suspicious activity", "an app is controlling your screen"), or asks to remove Moth | Payment apps refuse to pay while a sideloaded app has accessibility switched on, whatever that app does (Google Pay says so for "unknown or unauthorised" apps; PhonePe, Paytm and banks are reported to do the same). Full explanation: [PAYMENT_APPS.md](PAYMENT_APPS.md). Since MTH-047 Moth switches itself off when a payment or bank app opens and shows "Paused for your payment" to switch it back on afterwards. On an older build, or if a payment app already blocked the phone: (1) Settings → Accessibility → Installed apps → Moth Tester → off; (2) restart the phone (one developer reports Google Pay keeps its block until a restart; not checked by us); (3) pay; (4) if Google Pay still blocks, follow its own steps (it asks you to change the UPI PIN) or call Google Pay support. Then install the MTH-047 build. Payments inside other apps (Amazon Pay, WhatsApp Pay) are not detected: switch Moth off by hand before paying there |

## 11. Change history

| Ledger row | Commits | Change |
|---|---|---|
| MTH-026 | `2fc527a` | Focus timer keeps running through screen lock. Capture build and an unverified Instagram reel tally in a floating pill. Compact pill at the vertical middle |
| MTH-027 | `cf09ef6`, `3af4665` | Pill shown at 0 as soon as a watched app opens. YouTube Shorts watched. Window-id baseline dropped (it is always -1 without content access). Distance and burst-timing fallbacks. First distributed APK |
| MTH-028 | `f9a33de`, `4279f55` | Per-app tallies with a total pill and per-app panel. Counts kept across leave, switch and screen-off. Pill position kept and draggable to the cutout. Moth's own window hides the pill. Today card and onboarding row open Android's accessibility settings. Refreshed APK |
| MTH-029 | `03129a6`, APK `a5109c4` | App trimmed to Counter, Compare and Settings. Live counts and Reset on the Counter tab. Two-step setup with the counter card. Timer, History, recaps, Activities, voice, feeds screen, troubleshooting, retention, export and the synthetic floating preview removed; the real pill stays |
| MTH-030 | `829bdb5`, APK `48df2c5` | Facebook (`com.facebook.katana`) and X (`com.twitter.android`) watched with the same counting rule; per-app labels; service and Counter text name all four apps |
| MTH-031 | `f9f8ca1`, APK `1f0c7bf` | Counting rule rewritten: per-view positions, forward movement, fresh lists, feeds count posts, layout passes ignored. Threads (`com.instagram.barcelona`) watched |
| MTH-032, MTH-033 | `82131dc` | Surface rule for Instagram and YouTube, status bar number, 13+ confirmation replacing age bands |
| MTH-034 | `e675af6` | Surface rule keeps travel until the page changes, so a pager that reports its current item on every event can turn it on. Log lines carry event time and surface state; closed counting and a blocked status bar number are logged once |
| MTH-035 | `cfb393e` | Service receives events from views marked not important for accessibility while YouTube is in front (YouTube Shorts sent none before). Surface rule for a pager with travel but no positions, from captured Shorts events. The surface resumes when the person returns to an app they left from a reel pager |
| MTH-036 | `466bd1f` | Capture build signed with a stable local Moth Tester key kept in the gitignored `signing/` folder; the repository guard rejects tracked signing material |
| MTH-037 | `c2d092c` | Pill reworked: single-colour light mark, fully rounded capsule with an equal inset around the mark, and a new default start position docked in the status bar beside the camera. Independent review and a phone check are open |
| MTH-038 | `69180e6` | Docked pill no longer sits beside the camera over the status icons: centred on the camera, it spans it in the band when its window reports the status bar hidden and hangs just below the bar otherwise. Black capsule with a faint ring. Tap opens a by-app card with a share bar and per-app counts and percentages |
| MTH-039 | `06f775d` | One-second rule for every watched app: an item counts once it has led its view (the reel on screen, the post at the top) for at least 1 s, by a timer or on leaving. Fast swipes and flings count only the item stopped on, in Instagram, YouTube, Facebook, Threads and X alike. The Shorts surface rule passes on when each earlier swipe came to rest |
| MTH-040 | `22c6f82` | Simplified Moth palette replacing lilac with soft pomelo across UI, pill pulse and brand vectors |
| MTH-041 | `0b47758`, APK `daafa23` | Light theme is now the default on fresh install (`MothTheme.LIGHT`). Refreshed `dist/Moth-Tester.apk` with the Moth Tester key (`bf5b38a0…bf86d27`), including MTH-035–MTH-041 |
| MTH-043 | `88faf72`, APK `f84321b` | The counter code moves to `app/src/counter`, shared with the release build. Turning the counter on now shows the "How Moth counts" disclosure first; counts read "estimated" instead of "unverified tester count"; onboarding and About say "Early access". Refreshed `dist/Moth-Tester.apk` from `5f1086e` with the same Moth Tester key (`bf5b38a0…bf86d27`), so it installs over the MTH-041 copy without an uninstall. SHA-256 `6b9ebfa1…bfcda5` |

| MTH-047 | `76120ef`, APK `164934b` | Moth switches its accessibility service off when a payment or bank app opens (`PaymentApps`), so UPI apps will pay, and offers to switch it back on from a notification and a "Paused for your payment" card on the Counter tab |

Owner reports that drove these changes:

- MTH-027: the counter did not count reels or Shorts, and the floating bar did not appear.
- MTH-028:
  - counts reset on quitting or switching apps
  - the pill could not be dragged to just under the camera
  - there was no in-app route to accessibility settings
- MTH-030: the counter did not work on Facebook and X.
- MTH-031: Facebook and Threads never counted; X counted the opened video, then only once or twice; YouTube Shorts sometimes stopped counting.
- MTH-034: on a real phone, YouTube Shorts showed no pill, no status bar number and no count.
- MTH-035: still no pill in YouTube Shorts; after switching Instagram → YouTube → Instagram the pill showed in neither app until both were closed and reopened.
- MTH-039: continuous scrolling in Instagram counted even without watching, but not in X or Facebook; fast scrolls in X and YouTube did not count; counting started late in YouTube and X. The owner decided that skimming should count nowhere: an item counts after at least 1 second, the same in every app.
- MTH-038: after MTH-037 on a real phone, the docked pill is not in the middle of the status bar and overlaps other status icons, including the network indicator. Seen in a watched app; the pill's centre was about 61% of the screen width. The owner asked for the look of a system pill (a live sports pill centred on the camera, logos left, time right, opening a stats card), on every phone from Android 14.
- MTH-047: a tester on a Samsung S21 FE could not pay in any UPI app, at least for large amounts; the apps blamed Moth for checking or taking over the screen, and people asked to uninstall it.
- MTH-029:
  - no counter card or accessibility option was visible after a fresh install
  - the app had too many unnecessary options for "counting the reel, comparing, making a leaderboard, and comparing it with friends"

## 12. Open items

Owner decisions and actions pending after MTH-035 and MTH-036 (5 December 2026). Nothing here is done unless a ledger row says so.

- **Distributed APK refreshed for the payment fix (`164934b` from `76120ef`, 7 December 2026):** includes MTH-046 and MTH-047, same Moth Tester key, installs over the MTH-045 copy. Ask the S21 FE tester to install it, switch Moth back on, then make one real UPI payment and report what the payment app says. That payment is the check MTH-047 still lacks.

- **Distributed APK refreshed (`f84321b` from `5f1086e`, owner-requested on 6 December 2026):** `dist/Moth-Tester.apk` carries the Moth Tester key (`bf5b38a0…bf86d27`) and includes MTH-035–MTH-043. It installs over the `daafa23` copy without an uninstall.
- **Back up the `signing/` folder** (§9): the key exists only on the machine that generated it, with no copy elsewhere. Losing it means a new key and another uninstall on every phone. The owner makes the backup; the agent does not copy it anywhere.
- **One uninstall on each phone** before the first build signed with the Moth Tester key (§9). That clears Moth's saved settings, including the 13 or older answer, and the in-memory counts. Updates install over it afterwards.
- Capture Instagram Reels events, and the Instagram ↔ YouTube switch, on a phone: the MTH-035 resume rule is tested for Instagram only with a synthetic pager.
- Capture real Instagram, YouTube Shorts, Facebook, Threads and X structural events on a physical phone (`adb logcat -d -s MothCalibration`). Check the MTH-031 rule against them, especially the 3-item leap limit, feed counting and the burst-timing fallback.
- Confirm the drag limit and pill placement on a phone with a real camera cutout.
- **MTH-038 follow-ups:** the owner saw the camera-spanning pill positioned correctly on their OnePlus; not yet checked: whether it floats over the notification shade or lock screen (an accessibility overlay draws above both), a count wide enough to reach the network icons, a corner hole, a notch, full-screen video, other brands' status bars, and Android 14 or 15. Dragging the pill down, or choosing Center in Settings, avoids any overlap. Network speed beside the count is an idea only, not built.
- Known gaps in the MTH-031 rule, accepted as non-blocking in review:
  - Two lists of the same class whose events interleave take the leading item from each other, so neither counts while they alternate faster than once a second (MTH-039; before, they could add up to 3 per switch).
  - A reopened list's first item counts only on its first forward scroll, so leaving without scrolling misses it.
  - Items inserted above the current position can cost one count.
- Known gaps in the MTH-039 one-second rule, from the code, not observed:
  - In a feed only the post at the top leads, so a pause with three posts on screen counts one.
  - A window change inside the app (opening a post or a profile) does not stop the item that leads. If it had not had its second yet, it can still count up to a second after the person left it. Ending it there would undercount if an app sends window events between swipes (a synthetic test pins that case).
  - If entering Reels or Shorts sends no window event, the first reel is credited from the app's last window event, so a first reel skimmed in under a second can still count, once per visit.
  - Two lists of the same class that alternate with pauses of a second or more can make an item that already counted lead and count again; before MTH-039 the leap limit stopped that.
  - The second is measured settle to settle, so a reel watched about 0.7 s plus a 0.3 s swipe counts. For a pager that reports nothing, the Shorts passed on as the surface rule turns on are timed from burst start to burst start.
  - The owner saw counting start late in YouTube and X (after 3 or 4 scrolls). In YouTube the surface rule needs two rested swipes of equal length before it turns on, and Shorts skimmed in that time do not count (rested ones are counted afterwards). Nothing in the code makes X wait; a `MothCalibration` log from X and Facebook is needed to explain it, and to see whether their feeds report positions, distance or neither.
- Add unit coverage for the `TesterCalibration` glue and `pillTopLimit`.
- Accepted as non-blocking in review:
  - The screen height used by the distance rule is read once per process.
  - A Reset while an app is open lets the next scroll count the item on screen once.
- A friends leaderboard needs accounts, a server and separate authorization. None exists.
- Any promotion of this behavior toward verified measurement needs all of these:
  - the gates in [MEASUREMENT.md](MEASUREMENT.md) and [ANDROID_OBSERVATION.md](ANDROID_OBSERVATION.md)
  - approved real-feed validation access
  - physical-device verification

  This build supplies none of them.
