package com.moth.app.measurement

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.moth.app.MainActivity
import com.moth.app.MothApplication
import com.moth.app.R
import com.moth.app.SetupRun
import com.moth.app.ui.AgeBand
import com.moth.core.FeedId
import java.text.NumberFormat

/**
 * Local capture build only. For Instagram, YouTube, Facebook, Threads and X it reads Android structure (event kind,
 * window class name, list indexes, scroll distance) and keeps an UNVERIFIED tally of items scrolled per app, shown as
 * a total in a small floating pill and as a number in an ongoing notification. In YouTube and Instagram the pill and
 * the count wait for a full-screen vertical pager (Shorts, Reels), and come straight back when the person returns to
 * an app they left from one; see [ReelSurfaceGate]. It never touches event text, descriptions, nodes or screen content,
 * stores nothing and sends nothing. For every other app it looks only at the package name of a window
 * change, to know when the watched app was left. Counts and the pill position are kept in memory while
 * the service runs, across leaving an app, switching apps and the screen turning off; Reset clears them.
 * The tally is a tester aid, not verified measurement, and no history or comparison uses it.
 */
internal object TesterCalibration {
    private const val TAG = "MothCalibration"
    private const val REOPEN_MS = 1_500L
    private const val YOUTUBE = "com.google.android.youtube"
    private const val FACEBOOK = "com.facebook.katana"
    private const val THREADS = "com.instagram.barcelona"
    // Only these two apps mix reels with other surfaces; the other watched apps count every list.
    private val gated = setOf(YOUTUBE, FeedId.INSTAGRAM_REELS.packageName)
    private val watched = setOf(FeedId.INSTAGRAM_REELS.packageName, YOUTUBE, FACEBOOK, THREADS, FeedId.X.packageName)
    // "android" raises system dialogs (for example "app isn't responding") over the current app.
    private val systemOverlays = setOf("com.android.systemui", "android")
    private val identifier = Regex("[A-Za-z_][A-Za-z0-9_.$]{0,255}")
    private var service: AccessibilityService? = null
    private var bar: TesterBar? = null
    private var receiver: BroadcastReceiver? = null
    private var tallies: AppTallies? = null
    private var notification: TesterNotification? = null
    private val gates = HashMap<String, ReelSurfaceGate>()
    private var lastWindowClass: String? = null
    private var current: String? = null
    private var hiddenByUser = false
    private var closedLogged = false
    private var includingHiddenViews = false
    /** Event time (uptime) of the event that brought the watched app now in front to the front. */
    private var cameToFrontMs = 0L
    private var previous = ""
    private var repeats = 0
    /** Accessibility events arrive on the main thread; the lead timer runs there too. */
    private val handler = Handler(Looper.getMainLooper())
    private val leadCheck = Runnable { leadElapsed() }

    fun configure(service: AccessibilityService): Boolean {
        stop()
        this.service = service
        // Counts from an earlier run of the service in this process are kept; only Reset clears them.
        val pageHeight = service.resources.displayMetrics.heightPixels
        if (tallies == null) tallies = AppTallies(pageHeight)
        gates.clear()
        gated.forEach { gates[it] = ReelSurfaceGate(pageHeight) }
        notification = TesterNotification(service).also { it.hidePaused() }
        // Moth's own Counter screen shows these counts and can reset them; it runs in this same process.
        LiveTally.onReset(::reset)
        LiveTally.onPolicyChanged(::policyChanged)
        service.serviceInfo = service.serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_VIEW_SCROLLED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 0
            // Raised while YouTube is the watched app in front; see includeHiddenViews.
            flags = 0
            // Other apps' window changes are needed only to notice that the watched app was left.
            packageNames = null
        }
        includingHiddenViews = false
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { leave() }
        }.also {
            val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
            if (Build.VERSION.SDK_INT >= 33) service.registerReceiver(it, filter, Context.RECEIVER_NOT_EXPORTED)
            else @Suppress("DEPRECATION") service.registerReceiver(it, filter)
        }
        Log.i(TAG, "capture started for $watched: structure only, tally is unverified")
        SetupRun.counterRunning = true
        bringMothBack(service)
        return true
    }

    /**
     * Guided setup sent the person to accessibility settings a moment ago, so show Moth again now that the counter is on.
     * Only then: a service starting after a reboot, an update or a manual switch never opens Moth. If Android refuses
     * the start, nothing else changes and the person comes back with Back, as before.
     */
    private fun bringMothBack(service: AccessibilityService) {
        if (!SetupRun.consumeBringBack()) return
        try {
            service.startActivity(Intent(service, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
        } catch (_: RuntimeException) { Log.i(TAG, "could not bring Moth to the front") }
    }

    /**
     * MTH-047: a payment or bank app came to the front and the service is about to switch itself off, because payment
     * apps refuse to pay while it is on. The pill goes, the item on screen is settled as on any leave, and a
     * notification says how to switch the counter back on. The log line never names the app.
     */
    fun pausedForPayment() {
        if (service == null) return
        Log.i(TAG, "payment or bank app in front: counter switching itself off until the person switches it back on")
        leave()
        notification?.showPaused()
    }

    fun stop() {
        SetupRun.counterRunning = false
        handler.removeCallbacks(leadCheck)
        leave(forget = true)
        bar?.hide(); bar = null
        notification?.hide(); notification = null
        receiver?.let { try { service?.unregisterReceiver(it) } catch (_: RuntimeException) { } }
        receiver = null; service = null
    }

    fun record(event: AccessibilityEvent) {
        val host = service ?: return
        val counts = tallies ?: return
        val packageName = event.packageName?.toString() ?: return
        // Opening Moth itself is leaving the watched app; Moth's own pill window is not.
        if (packageName == host.packageName && event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.className?.toString() == MainActivity::class.java.name) { leave(atMs = event.eventTime); return }
        if (packageName !in watched) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && !isTransient(host, packageName)) {
                leave(atMs = event.eventTime)
            }
            return
        }
        // Moth offers no counter under 13: show no pill and count nothing until 13 or older is confirmed.
        if (underThirteen(host)) {
            // Logged once per closed spell, without saying which answer or state closed it.
            if (!closedLogged) Log.i(TAG, "counting off: settings not loaded or 13 or older not confirmed")
            closedLogged = true
            leave(forget = true); notification?.hide(); return
        }
        closedLogged = false
        val kind = when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "WINDOW_STATE"
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> "SCROLLED"
            else -> return
        }
        val switched = packageName != current
        if (switched) {
            val now = SystemClock.elapsedRealtime()
            // Straight from one watched app to another (a quick-switch gesture): the first one was left.
            current?.let { gates[it]?.leave(now) }
            gates[packageName]?.open(now)
            lastWindowClass = null
            cameToFrontMs = event.eventTime
            includeHiddenViews(host, packageName == YOUTUBE)
            // Reopening on a reel surface it was left on: the reel on screen leads from now. Otherwise first sights
            // lead from their own events, since the app may have opened on another screen.
            counts.open(packageName, event.eventTime, onItem = gates[packageName]?.active == true)
            current = packageName
            LiveTally.publish(counts.counts())
            showNotification(host, counts)
        }
        val className = event.className?.toString()?.takeIf(identifier::matches)
        val dx = event.scrollDeltaX
        val dy = event.scrollDeltaY
        val gate = gates[packageName]
        // A different window class inside the app (another screen) waits for the next pager step. An app coming to
        // the front sends several window classes in a row as it reopens (YouTube on unlock: a frame, then its
        // activity, 31 ms apart; MTH-035); those are not another screen and must not undo a resumed surface.
        var counted = false
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && className != null) {
            val reopening = event.eventTime - cameToFrontMs in 0..REOPEN_MS
            if (!switched && !reopening && lastWindowClass != null && className != lastWindowClass) {
                gate?.windowChanged(SystemClock.elapsedRealtime())
            }
            // Coming to the front, a tab, a sheet or another screen: an item first seen next has been on screen at most
            // since here. The item that leads keeps leading; a window alone does not show the person left it.
            counts.screenShown(event.eventTime)
            lastWindowClass = className
        }
        // Read after any window change: only scrolling evidence that the reel surface is gone ends a lead below.
        val surfaceWasOn = gate?.active == true
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            val shape = ScrollShape(className, event.fromIndex, event.toIndex, dy, dx, event.eventTime)
            // In YouTube and Instagram only a reel pager is read; a gate that is off passes nothing to the tally.
            val reads = if (gate != null) gate.scrolled(shape) else listOf(shape)
            for (read in reads) {
                if (counts.scrolled(read.className, read.from, read.to, read.dy, read.timeMs, read.dx)) counted = true
            }
        }
        // Scrolling just showed the reel surface is gone (a list of three or more, the pager resting between pages):
        // the reel that led stops leading now, so it cannot count up to a second after the person left it.
        if (surfaceWasOn && gate?.active == false && counts.interrupt(event.eventTime)) counted = true
        // Structure only: event kind, view class, positions, distances, event time and the gate state after it.
        log("$packageName $kind cls=${className ?: "?"} from=${event.fromIndex} to=${event.toIndex} items=${event.itemCount} " +
            "dx=$dx dy=$dy t=${event.eventTime} gate=${gate?.let { if (it.active) "on" else "off" } ?: "none"}")
        if (counted) {
            Log.i(TAG, "TALLY total=${counts.total} ${counts.counts()} cls=$className")
            LiveTally.publish(counts.counts())
            showNotification(host, counts)
        }
        scheduleLeadCheck()
        // Where there is no gate the pill appears as soon as the app is open, so the tester can see the service is running.
        if (gate != null && !gate.active) {
            if (bar?.isShowing == true) log("$packageName surface=off pill hidden")
            bar?.hide()
            return
        }
        if (hiddenByUser) return
        val pill = bar ?: TesterBar(host, ::reset, { hiddenByUser = true; bar?.hide() }).also { bar = it }
        if (counted || switched || !pill.isShowing) pill.show(counts.total, shares(host, counts))
    }

    /**
     * An item counts once it has led its view for a second (MTH-039), usually while no scroll event arrives, so a
     * timer checks when the next one is due. Event times and this timer share the uptime clock.
     */
    private fun scheduleLeadCheck() {
        handler.removeCallbacks(leadCheck)
        val due = tallies?.nextDueMs() ?: return
        if (due != PagedReelTally.NONE) handler.postAtTime(leadCheck, due)
    }

    private fun leadElapsed() {
        val host = service ?: return
        val counts = tallies ?: return
        if (counts.tick(SystemClock.uptimeMillis())) {
            Log.i(TAG, "TALLY total=${counts.total} ${counts.counts()} after 1 s on screen")
            LiveTally.publish(counts.counts())
            showNotification(host, counts)
            bar?.takeIf { it.isShowing }?.show(counts.total, shares(host, counts))
        }
        scheduleLeadCheck()
    }

    /** Fails closed: no counting or pill until saved settings are loaded, readable and 13 or older is confirmed. */
    private fun underThirteen(host: AccessibilityService): Boolean {
        val state = (host.application as? MothApplication)?.model?.state?.value ?: return true
        return state.isLoading || state.settingsRecoveryRequired || state.preferences.ageBand != AgeBand.AGE_13_PLUS
    }

    /** Clears every app's count; called by the pill's Reset button or Moth's Counter screen (main thread). */
    private fun reset() {
        val counts = tallies ?: return
        counts.reset()
        handler.removeCallbacks(leadCheck)
        LiveTally.publish(counts.counts())
        val host = service ?: return
        bar?.takeIf { it.isShowing }?.show(0, shares(host, counts))
        if (underThirteen(host)) notification?.hide() else showNotification(host, counts)
    }

    /** Moth's age answer or settings changed (under 13, delete all, settings recovery): drop the pill and status bar number. */
    private fun policyChanged() {
        val host = service ?: return
        if (!underThirteen(host)) return
        leave(forget = true)
        notification?.hide()
    }

    /** Keeps the status bar number current. Posts nothing until a watched app has been opened, or while counting is off. */
    private fun showNotification(host: AccessibilityService, counts: AppTallies) {
        if (counts.counts().isEmpty() || underThirteen(host)) return
        notification?.show(counts.total, breakdown(host, counts))
    }

    /**
     * No watched app is on screen: hide the pill but keep every count and the pill's position. A gate that was on
     * turns back on if its app returns soon; [forget] clears that too (counting closed, the service stopping).
     */
    private fun leave(forget: Boolean = false, atMs: Long = SystemClock.uptimeMillis()) {
        bar?.hide()
        // The hidden-view flag stays as it is: after the screen turns off in Shorts, YouTube may send no new
        // window event on unlock, and its scrolls must still arrive. Other apps' events are ignored anyway.
        // Keeps running in deep sleep, so a phone left asleep for hours does not resume a reel surface.
        val now = SystemClock.elapsedRealtime()
        gates.values.forEach { if (forget) it.reset() else it.leave(now) }
        lastWindowClass = null
        handler.removeCallbacks(leadCheck)
        // The item on screen as the app is left counts if it led long enough; counting closed counts nothing more.
        val counts = tallies
        val at = if (forget) PagedReelTally.NONE else atMs
        if (counts != null && counts.leave(at)) {
            LiveTally.publish(counts.counts())
            service?.let { showNotification(it, counts) }
        }
        current = null; hiddenByUser = false
        previous = ""; repeats = 0
    }

    /**
     * Android drops scroll events from views an app marks not important for accessibility unless the service asks
     * for them. The YouTube Shorts pager is one (MTH-035): none of its scrolls reached the service. This asks for
     * them from the moment YouTube is the watched app in front until another watched app is, so the other watched
     * apps receive what they did before from their first event on. It widens
     * which events arrive, not what is read: window content stays unavailable (canRetrieveWindowContent is false).
     */
    private fun includeHiddenViews(host: AccessibilityService, include: Boolean) {
        if (include == includingHiddenViews) return
        try {
            host.serviceInfo = host.serviceInfo.apply {
                flags = if (include) AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS else 0
            }
            includingHiddenViews = include
        } catch (_: RuntimeException) { /* Service disconnected: nothing more arrives. */ }
    }

    private fun breakdown(host: AccessibilityService, counts: AppTallies): String {
        val format = NumberFormat.getIntegerInstance()
        return counts.counts().joinToString("\n") { (app, count) ->
            host.getString(R.string.tester_app_count, label(host, app), format.format(count))
        }
    }

    private fun shares(host: AccessibilityService, counts: AppTallies) =
        counts.counts().map { (app, count) -> AppShare(label(host, app), count) }

    private fun label(host: AccessibilityService, packageName: String) = host.getString(
        when (packageName) {
            YOUTUBE -> R.string.app_youtube
            FACEBOOK -> R.string.app_facebook
            THREADS -> R.string.app_threads
            FeedId.X.packageName -> R.string.app_x
            else -> R.string.app_instagram
        },
    )

    /** System UI and dialogs, the keyboard and Moth's own pill open over the watched app without leaving it. */
    private fun isTransient(host: AccessibilityService, packageName: String): Boolean {
        // Adding the floating pill raises a window event from Moth itself, which is not leaving the app.
        if (packageName in systemOverlays || packageName == host.packageName) return true
        val keyboard = Settings.Secure.getString(host.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.let(ComponentName::unflattenFromString)?.packageName
        return packageName == keyboard
    }

    private fun log(line: String) {
        if (line == previous) { repeats++; return }
        if (repeats > 0) Log.i(TAG, "  (previous line repeated $repeats more times)")
        previous = line; repeats = 0
        Log.i(TAG, line)
    }
}
