package com.moth.app

import android.os.SystemClock
import com.moth.app.ui.SetupProgress
import com.moth.core.FeedId

/**
 * In-memory state for guided setup and the counter service. Process-local, never stored or sent. The accessibility
 * service runs in Moth's own process, so the counter build can set [counterRunning] directly.
 */
internal object SetupRun {
    /** Set by the counter build when its service is configured, cleared when it stops. The debug stub never sets it. */
    @Volatile var counterRunning = false

    @Volatile var progress = SetupProgress()
        private set
    /** The person left for accessibility settings or App info and has not come back yet. */
    @Volatile private var awaitingAccess = false
    @Volatile private var awaitingAppInfo = false
    /** When setup last sent the person to accessibility settings (elapsed realtime), 0 if not. */
    @Volatile private var sentToSettingsAt = 0L
    /** When Moth first saw the service switched on but not running; 0 when it is running or off. */
    @Volatile var notRunningSince = 0L

    const val BRING_BACK_WINDOW_MS = 5 * 60_000L
    const val START_GRACE_MS = 10_000L

    /** The five apps the counter watches, for the Try it screen. */
    val watchedPackages = listOf(
        "com.instagram.android", "com.google.android.youtube", "com.facebook.katana", "com.instagram.barcelona",
        FeedId.X.packageName,
    )

    fun update(change: (SetupProgress) -> SetupProgress) { progress = change(progress) }

    fun leftForAccessSettings(now: Long = SystemClock.elapsedRealtime()) { awaitingAccess = true; sentToSettingsAt = now }
    fun leftForAppInfo() { awaitingAppInfo = true }

    /** Called when Moth comes to the front. Counts a return only when the person had actually left for settings. */
    fun returned() {
        if (awaitingAccess) { awaitingAccess = false; update { it.copy(accessReturns = it.accessReturns + 1) } }
        if (awaitingAppInfo) { awaitingAppInfo = false; update { it.copy(appInfoHandled = true) } }
    }

    /**
     * The service has just been configured. True once if setup sent the person to settings within the last five
     * minutes, so Moth can come to the front by itself. Never true for a reboot, an update or a manual toggle.
     */
    fun consumeBringBack(now: Long = SystemClock.elapsedRealtime()): Boolean {
        val sent = sentToSettingsAt
        sentToSettingsAt = 0L
        return sent != 0L && now - sent in 0..BRING_BACK_WINDOW_MS
    }
}
