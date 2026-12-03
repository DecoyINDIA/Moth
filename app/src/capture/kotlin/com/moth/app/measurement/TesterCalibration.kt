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
 * Local capture build only. For Instagram it reads Android structure (event kind, window class name,
 * window id, list indexes) and keeps an UNVERIFIED reel tally shown in a small floating pill. It never
 * touches event text, descriptions, nodes or screen content, stores nothing and sends nothing. For every
 * other app it looks only at the package name of a window change, to know when Instagram was left.
 * The tally is a tester aid, not verified measurement, and no history or comparison uses it.
 */
internal object TesterCalibration {
    private const val TAG = "MothCalibration"
    private val instagram = FeedId.INSTAGRAM_REELS.packageName
    private val identifier = Regex("[A-Za-z_][A-Za-z0-9_.$]{0,255}")
    private var service: AccessibilityService? = null
    private var bar: TesterBar? = null
    private var receiver: BroadcastReceiver? = null
    private val tally = PagedReelTally()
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
            // Other apps' window changes are needed only to notice that Instagram was left.
            packageNames = null
        }
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { leaveInstagram() }
        }.also {
            val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
            if (Build.VERSION.SDK_INT >= 33) service.registerReceiver(it, filter, Context.RECEIVER_NOT_EXPORTED)
            else @Suppress("DEPRECATION") service.registerReceiver(it, filter)
        }
        Log.i(TAG, "capture started for $instagram: structure only, tally is unverified")
        return true
    }

    fun stop() {
        leaveInstagram()
        receiver?.let { try { service?.unregisterReceiver(it) } catch (_: RuntimeException) { } }
        receiver = null; service = null
    }

    fun record(event: AccessibilityEvent) {
        val host = service ?: return
        val packageName = event.packageName?.toString() ?: return
        if (packageName != instagram) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && !isTransient(host, packageName)) {
                leaveInstagram()
            }
            return
        }
        val kind = when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "WINDOW_STATE"
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> "SCROLLED"
            else -> return
        }
        val className = event.className?.toString()?.takeIf(identifier::matches)
        log("$kind cls=${className ?: "?"} win=${event.windowId} from=${event.fromIndex} to=${event.toIndex} items=${event.itemCount}")
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            tally.scrolled(className, event.windowId, event.fromIndex, event.toIndex)) {
            Log.i(TAG, "TALLY ${tally.count} at page ${event.toIndex} cls=$className")
            if (!hiddenByUser) {
                val pill = bar ?: TesterBar(host, tally::reset, { hiddenByUser = true; bar?.hide(); bar = null }).also { bar = it }
                pill.show(tally.count)
            }
        }
    }

    private fun leaveInstagram() {
        bar?.hide(); bar = null
        tally.reset(); hiddenByUser = false
        previous = ""; repeats = 0
    }

    /** System UI, the keyboard and Moth's own pill open over Instagram without leaving it. */
    private fun isTransient(host: AccessibilityService, packageName: String): Boolean {
        // Adding the floating pill raises a window event from Moth itself, which is not leaving Instagram.
        if (packageName == "com.android.systemui" || packageName == host.packageName) return true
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
