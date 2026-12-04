package com.moth.app.measurement

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.moth.app.MainActivity
import com.moth.app.MothApplication
import com.moth.app.R
import com.moth.app.ui.AgeBand
import com.moth.core.FeedId
import java.text.NumberFormat

/**
 * Local capture build only. For Instagram, YouTube, Facebook, Threads and X it reads Android structure (event kind,
 * window class name, list indexes, scroll distance) and keeps an UNVERIFIED tally of items scrolled per app, shown as
 * a total in a small floating pill. It never touches event text, descriptions, nodes or screen content,
 * stores nothing and sends nothing. For every other app it looks only at the package name of a window
 * change, to know when the watched app was left. Counts and the pill position are kept in memory while
 * the service runs, across leaving an app, switching apps and the screen turning off; Reset clears them.
 * The tally is a tester aid, not verified measurement, and no history or comparison uses it.
 */
internal object TesterCalibration {
    private const val TAG = "MothCalibration"
    private const val YOUTUBE = "com.google.android.youtube"
    private const val FACEBOOK = "com.facebook.katana"
    private const val THREADS = "com.instagram.barcelona"
    private val watched = setOf(FeedId.INSTAGRAM_REELS.packageName, YOUTUBE, FACEBOOK, THREADS, FeedId.X.packageName)
    // "android" raises system dialogs (for example "app isn't responding") over the current app.
    private val systemOverlays = setOf("com.android.systemui", "android")
    private val identifier = Regex("[A-Za-z_][A-Za-z0-9_.$]{0,255}")
    private var service: AccessibilityService? = null
    private var bar: TesterBar? = null
    private var receiver: BroadcastReceiver? = null
    private var tallies: AppTallies? = null
    private var current: String? = null
    private var hiddenByUser = false
    private var previous = ""
    private var repeats = 0

    fun configure(service: AccessibilityService): Boolean {
        stop()
        this.service = service
        // Counts from an earlier run of the service in this process are kept; only Reset clears them.
        if (tallies == null) tallies = AppTallies(service.resources.displayMetrics.heightPixels)
        // Moth's own Counter screen shows these counts and can reset them; it runs in this same process.
        LiveTally.onReset(::reset)
        service.serviceInfo = service.serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_VIEW_SCROLLED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 0
            flags = 0
            // Other apps' window changes are needed only to notice that the watched app was left.
            packageNames = null
        }
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { leave() }
        }.also {
            val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
            if (Build.VERSION.SDK_INT >= 33) service.registerReceiver(it, filter, Context.RECEIVER_NOT_EXPORTED)
            else @Suppress("DEPRECATION") service.registerReceiver(it, filter)
        }
        Log.i(TAG, "capture started for $watched: structure only, tally is unverified")
        return true
    }

    fun stop() {
        leave()
        bar?.hide(); bar = null
        receiver?.let { try { service?.unregisterReceiver(it) } catch (_: RuntimeException) { } }
        receiver = null; service = null
    }

    fun record(event: AccessibilityEvent) {
        val host = service ?: return
        val counts = tallies ?: return
        val packageName = event.packageName?.toString() ?: return
        // Opening Moth itself is leaving the watched app; Moth's own pill window is not.
        if (packageName == host.packageName && event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.className?.toString() == MainActivity::class.java.name) { leave(); return }
        if (packageName !in watched) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && !isTransient(host, packageName)) leave()
            return
        }
        // Moth offers no counter under 13: show no pill and count nothing while that age band is set.
        if (underThirteen(host)) { leave(); return }
        val kind = when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "WINDOW_STATE"
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> "SCROLLED"
            else -> return
        }
        val switched = packageName != current
        if (switched) {
            counts.open(packageName)
            current = packageName
            LiveTally.publish(counts.counts())
        }
        val className = event.className?.toString()?.takeIf(identifier::matches)
        val dx = event.scrollDeltaX
        val dy = event.scrollDeltaY
        log("$packageName $kind cls=${className ?: "?"} from=${event.fromIndex} to=${event.toIndex} items=${event.itemCount} dx=$dx dy=$dy")
        val counted = event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            counts.scrolled(className, event.fromIndex, event.toIndex, dy, event.eventTime, dx)
        if (counted) {
            Log.i(TAG, "TALLY total=${counts.total} ${counts.counts()} cls=$className")
            LiveTally.publish(counts.counts())
        }
        // The pill appears as soon as a watched app is open, so the tester can see the service is running.
        if (hiddenByUser) return
        val pill = bar ?: TesterBar(host, ::reset, { hiddenByUser = true; bar?.hide() }).also { bar = it }
        if (counted || switched || !pill.isShowing) pill.show(counts.total, breakdown(host, counts))
    }

    /** Fails closed: no counting or pill until saved settings are loaded, readable and not under 13. */
    private fun underThirteen(host: AccessibilityService): Boolean {
        val state = (host.application as? MothApplication)?.model?.state?.value ?: return true
        return state.isLoading || state.settingsRecoveryRequired || state.preferences.ageBand == AgeBand.UNDER_13
    }

    /** Clears every app's count; called by the pill's Reset button or Moth's Counter screen (main thread). */
    private fun reset() {
        val counts = tallies ?: return
        counts.reset()
        LiveTally.publish(counts.counts())
        val host = service ?: return
        bar?.takeIf { it.isShowing }?.show(0, breakdown(host, counts))
    }

    /** No watched app is on screen: hide the pill but keep every count and the pill's position. */
    private fun leave() {
        bar?.hide()
        tallies?.leave()
        current = null; hiddenByUser = false
        previous = ""; repeats = 0
    }

    private fun breakdown(host: AccessibilityService, counts: AppTallies): String {
        val format = NumberFormat.getIntegerInstance()
        return counts.counts().joinToString("\n") { (app, count) ->
            host.getString(R.string.tester_app_count, label(host, app), format.format(count))
        }
    }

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
