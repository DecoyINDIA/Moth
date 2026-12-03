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
import com.moth.core.FeedId

/**
 * Local capture build only. For Instagram and YouTube it reads Android structure (event kind, window
 * class name, list indexes, scroll distance) and keeps an UNVERIFIED reel/short tally shown in a small
 * floating pill. It never touches event text, descriptions, nodes or screen content, stores nothing and
 * sends nothing. For every other app it looks only at the package name of a window change, to know when
 * the watched app was left. The tally is a tester aid, not verified measurement, and no history or
 * comparison uses it.
 */
internal object TesterCalibration {
    private const val TAG = "MothCalibration"
    private val watched = setOf(FeedId.INSTAGRAM_REELS.packageName, "com.google.android.youtube")
    // "android" raises system dialogs (for example "app isn't responding") over the current app.
    private val systemOverlays = setOf("com.android.systemui", "android")
    private val identifier = Regex("[A-Za-z_][A-Za-z0-9_.$]{0,255}")
    private var service: AccessibilityService? = null
    private var bar: TesterBar? = null
    private var receiver: BroadcastReceiver? = null
    private var tally = PagedReelTally(1)
    private var current: String? = null
    private var hiddenByUser = false
    private var previous = ""
    private var repeats = 0

    fun configure(service: AccessibilityService): Boolean {
        stop()
        this.service = service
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
        receiver?.let { try { service?.unregisterReceiver(it) } catch (_: RuntimeException) { } }
        receiver = null; service = null
    }

    fun record(event: AccessibilityEvent) {
        val host = service ?: return
        val packageName = event.packageName?.toString() ?: return
        if (packageName !in watched) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && !isTransient(host, packageName)) leave()
            return
        }
        val kind = when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "WINDOW_STATE"
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> "SCROLLED"
            else -> return
        }
        if (packageName != current) {
            leave()
            current = packageName
            tally = PagedReelTally(host.resources.displayMetrics.heightPixels)
        }
        val className = event.className?.toString()?.takeIf(identifier::matches)
        val dx = event.scrollDeltaX
        val dy = event.scrollDeltaY
        log("$packageName $kind cls=${className ?: "?"} from=${event.fromIndex} to=${event.toIndex} items=${event.itemCount} dx=$dx dy=$dy")
        val counted = event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            tally.scrolled(className, event.fromIndex, event.toIndex, dy, event.eventTime, dx)
        if (counted) Log.i(TAG, "TALLY ${tally.count} cls=$className")
        // The pill appears as soon as a watched app is open, so the tester can see the service is running.
        if (!hiddenByUser && (bar == null || counted)) {
            val pill = bar ?: TesterBar(host, { tally.reset() }, { hiddenByUser = true; bar?.hide(); bar = null }).also { bar = it }
            pill.show(tally.count)
        }
    }

    private fun leave() {
        bar?.hide(); bar = null
        tally.reset(); current = null; hiddenByUser = false
        previous = ""; repeats = 0
    }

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
