package com.moth.app.measurement

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.moth.app.MainActivity
import com.moth.app.R
import com.moth.core.DetectorRegistry
import com.moth.core.FeedId
import com.moth.core.FeedObservation
import com.moth.core.FeedSessionEngine
import com.moth.core.FeedSurface
import com.moth.core.InstagramReelsDetector
import com.moth.core.SessionEndReason
import com.moth.core.SessionRecord
import com.moth.core.SessionState
import com.moth.core.StructuralSignal
import com.moth.core.XFeedDetector
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

/** Inactive by default. No node retrieval, content reads, gesture injection, logs or storage. */
class MothObservationService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var owner: ObservationOwner? = null
    private var eligibleProfiles: List<StructuralProfile> = emptyList()
    private var profile: StructuralProfile? = null
    private var mapper: StructuralEventMapper? = null
    private var engine: FeedSessionEngine? = null
    private var permitRevision: Long? = null
    private var contextExpiresUptime = 0L
    private var lastCheckpointUptime = 0L
    private var lastCheckpoint: SessionRecord? = null
    private var heartbeatScheduled = false
    private var observing = false
    private var receiverRegistered = false
    private var packageReceiverRegistered = false
    private var permitRegistration: AutoCloseable? = null
    @Volatile private var permitInvalidated = false
    private var bar: ExternalMeasuredBar? = null
    /** Set once a payment app has been seen, so the switch-off runs once while Android unbinds the service. */
    private var steppingAside = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) finish(SessionEndReason.SCREEN_OFF)
            else if (intent?.action == Intent.ACTION_USER_PRESENT) invalidate(FeedSurface.UNKNOWN)
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (eligibleProfiles.any { it.approval.identity.packageName == intent?.data?.schemeSpecificPart }) {
                finish(SessionEndReason.COMPATIBILITY_CHANGED)
                shutDown()
            }
        }
    }

    private val heartbeat = object : Runnable {
        override fun run() {
            heartbeatScheduled = false
            if (!observing || engine?.snapshot()?.state != SessionState.OBSERVING_FEED) return
            if (!checkCurrentAuthorization()) return
            if (!displaySafe()) { finish(if (isLocked()) SessionEndReason.LOCKED else SessionEndReason.SCREEN_OFF); return }
            if (expireContext()) return
            val snapshot = engine?.heartbeat(SystemClock.uptimeMillis()) ?: return
            if (snapshot.state == SessionState.ENDED) { finish(SessionEndReason.COMPATIBILITY_CHANGED); return }
            checkpoint(force = false)
            render()
            scheduleHeartbeat()
        }
    }

    override fun onServiceConnected() {
        // XML omits event types/flags. Do not subscribe until every independent boundary passes.
        observing = false
        permitInvalidated = false
        steppingAside = false
        serviceInfo?.let { info -> info.eventTypes = 0; info.flags = 0; serviceInfo = info }
        if (!resources.getBoolean(R.bool.moth_observation_service_enabled)) { disableSelf(); return }
        // Switched back on after a payment (or by hand): the Counter tab no longer needs to offer it.
        try { PaymentPause.clear(this) } catch (_: RuntimeException) { /* Storage unavailable: the card stays until next time. */ }
        owner = (application as? ObservationOwnerProvider)?.observationOwner
        val now = Instant.now()
        val permit = currentPermit()
        eligibleProfiles = BundledObservationProfiles.all.filter { it.permits(permit, now) && matchesInstalledDevice(it) }
        if (owner == null || eligibleProfiles.isEmpty()) {
            // Only the local capture build captures; every other build variant disables itself here.
            if (!TesterCalibration.configure(this)) disableSelf()
            return
        }
        if (eligibleProfiles.groupBy { it.approval.identity.packageName }.any { it.value.size != 1 }) {
            eligibleProfiles = emptyList(); disableSelf(); return
        }
        permitRegistration = try {
            requireNotNull(owner).addPermitInvalidationListener {
                permitInvalidated = true
                if (Looper.myLooper() == Looper.getMainLooper()) shutDown() else handler.post { shutDown() }
            }
        } catch (_: RuntimeException) { disableSelf(); return }
        if (permitInvalidated || currentPermit()?.revision != permit?.revision) { shutDown(); return }
        bar = ExternalMeasuredBar(this, ::pause, ::resume, ::hideAndStop, ::openMoth) {
            invalidate(FeedSurface.UNKNOWN)
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_USER_PRESENT) }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(screenReceiver, filter)
        receiverRegistered = true
        val packageFilter = IntentFilter(Intent.ACTION_PACKAGE_REPLACED).apply {
            addAction(Intent.ACTION_PACKAGE_CHANGED); addAction(Intent.ACTION_PACKAGE_REMOVED); addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(packageReceiver, packageFilter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(packageReceiver, packageFilter)
        packageReceiverRegistered = true
        if (permitInvalidated || currentPermit()?.revision != permit?.revision) { shutDown(); return }
        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_VIEW_SCROLLED or
                AccessibilityEvent.TYPE_WINDOWS_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 0
            flags = 0
            // Other packages' window transitions are needed to stop, not to inspect their content.
            packageNames = null
        }
        observing = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        // MTH-047: payment and bank apps refuse to pay while an accessibility service like this one is switched on.
        // Before anything else, the service switches itself off; the person switches it back on after paying.
        if (steppingAside) return
        if (PaymentApps.isPaymentApp(event.packageName, packageName)) { stepAsideForPayment(); return }
        if (!observing) { TesterCalibration.record(event); return }
        if (permitInvalidated) { shutDown(); return }
        if (eligibleProfiles.none { it.permits(currentPermit(), Instant.now()) }) { shutDown(); return }
        if (Build.VERSION.SDK_INT >= 34 && event.isAccessibilityDataSensitive) { invalidate(FeedSurface.UNKNOWN); return }
        if (!displaySafe()) { finish(if (isLocked()) SessionEndReason.LOCKED else SessionEndReason.SCREEN_OFF); return }
        val kind = when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> MetadataEventKind.WINDOW_STATE
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> MetadataEventKind.SCROLLED
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> MetadataEventKind.WINDOWS_CHANGED
            else -> return
        }
        // No AccessibilityEvent/CharSequence is retained beyond this callback.
        val packageName = bounded(event.packageName)
        val candidate = eligibleProfiles.singleOrNull { it.approval.identity.packageName == packageName }
        if (candidate == null) { finish(SessionEndReason.APP_SWITCH); return }
        if (profile != candidate) {
            finish(SessionEndReason.APP_SWITCH)
            profile = candidate
            mapper = StructuralEventMapper(candidate)
        }
        if (!checkCurrentAuthorization()) return
        expireContext()
        val nowUptime = SystemClock.uptimeMillis()
        val metadata = try {
            StructuralEventMetadata(kind, packageName, bounded(event.className), event.windowId,
                if (kind == MetadataEventKind.SCROLLED) event.fromIndex.takeIf { it >= 0 } else null,
                if (kind == MetadataEventKind.SCROLLED) event.toIndex.takeIf { it >= 0 } else null,
                event.eventTime, nowUptime)
        } catch (_: IllegalArgumentException) { invalidate(FeedSurface.UNKNOWN); return }
        val signal = requireNotNull(mapper).map(metadata)
        val now = Instant.now()
        val observation = normalize(signal, candidate, now)
        if (engine == null && observation.surface == FeedSurface.FEED && observation.capability.canMeasureFeed) {
            val permit = currentPermit()
            if (!candidate.permits(permit, now)) { shutDown(); return }
            permitRevision = requireNotNull(permit).revision
            engine = FeedSessionEngine(UUID.randomUUID().toString(), candidate.approval.identity, now,
                nowUptime, observation.capability)
            lastCheckpointUptime = nowUptime
            lastCheckpoint = null
        }
        val previousState = engine?.snapshot()?.state
        val snapshot = engine?.accept(observation)
        if (observation.surface == FeedSurface.FEED) {
            contextExpiresUptime = nowUptime + candidate.maximumContextAgeMs
        }
        if (snapshot != null && snapshot.state != previousState && snapshot.state != SessionState.ENDED) checkpoint(force = true)
        else if (snapshot?.state == SessionState.OBSERVING_FEED) checkpoint(force = false)
        if (snapshot != null && (snapshot.state == SessionState.OBSERVING_FEED || snapshot.state == SessionState.PAUSED &&
            observation.surface == FeedSurface.FEED)) {
            render()
            if (snapshot.state == SessionState.OBSERVING_FEED) scheduleHeartbeat()
        } else {
            cancelHeartbeat()
            bar?.hide()
            if (snapshot?.state == SessionState.ENDED) finish(SessionEndReason.COMPATIBILITY_CHANGED)
        }
    }

    private fun normalize(signal: StructuralSignal, p: StructuralProfile, now: Instant): FeedObservation {
        val registry = DetectorRegistry(listOf(p.approval))
        return when (p.approval.identity.feed) {
            FeedId.INSTAGRAM_REELS -> InstagramReelsDetector(registry).observe(signal, now)
            FeedId.X -> XFeedDetector(registry).observe(signal, now)
        }
    }

    private fun checkCurrentAuthorization(): Boolean {
        if (permitInvalidated) { shutDown(); return false }
        val p = profile ?: return true
        val permit = currentPermit()
        if (!p.permits(permit, Instant.now()) || (permitRevision != null && permit?.revision != permitRevision)) {
            shutDown(); return false
        }
        return true
    }

    private fun expireContext(): Boolean {
        val current = engine ?: return false
        if (current.snapshot().state == SessionState.OBSERVING_FEED && SystemClock.uptimeMillis() >= contextExpiresUptime) {
            invalidate(FeedSurface.UNKNOWN, contextExpiresUptime)
            return true
        }
        return false
    }

    private fun invalidate(surface: FeedSurface, atUptime: Long = SystemClock.uptimeMillis()) {
        val p = profile
        val previousState = engine?.snapshot()?.state
        val cappedUptime = if (engine?.snapshot()?.state == SessionState.OBSERVING_FEED && contextExpiresUptime > 0)
            atUptime.coerceAtMost(contextExpiresUptime) else atUptime
        val signal = mapper?.interrupt(surface, cappedUptime)
        if (p != null && signal != null) engine?.accept(normalize(signal, p, Instant.now()))
        if (engine?.snapshot()?.state != previousState) checkpoint(force = true)
        cancelHeartbeat()
        bar?.hide()
    }

    private fun pause() {
        if (!checkCurrentAuthorization() || expireContext() || !displaySafe()) { bar?.hide(); return }
        engine?.pause(SystemClock.uptimeMillis())
        checkpoint(force = true)
        cancelHeartbeat()
        render()
    }

    private fun resume() {
        if (!checkCurrentAuthorization() || !displaySafe()) { bar?.hide(); return }
        engine?.resume(SystemClock.uptimeMillis())
        mapper?.invalidate()
        bar?.hide() // Resume needs a fresh supported window event; it never restarts from a cached index.
    }

    private fun hideAndStop() { finish(SessionEndReason.USER_FINISHED); shutDown() }

    /**
     * A payment or bank app is in front (MTH-047). Payment apps check whether an accessibility service is switched on,
     * not what it does, so pausing is not enough: the service turns itself off in Android's settings. It notes the
     * pause (never which app), lets the counter hide its pill and say how to switch it back on, then disables itself.
     * Android lets no app switch its own accessibility service back on, so the person does that after paying.
     */
    private fun stepAsideForPayment() {
        steppingAside = true
        try { PaymentPause.mark(this) } catch (_: RuntimeException) { /* The notification still says how to switch back on. */ }
        try { TesterCalibration.pausedForPayment() } catch (_: RuntimeException) { /* Switching off matters more. */ }
        finish(SessionEndReason.APP_SWITCH)
        shutDown()
    }

    private fun openMoth() {
        finish(SessionEndReason.APP_SWITCH)
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    }

    private fun render() {
        val p = profile ?: return
        val current = engine?.snapshot() ?: return
        val remaining = contextExpiresUptime - SystemClock.uptimeMillis()
        val now = Instant.now()
        val frame = MeasuredOverlayState.from(current, p, currentPermit(), now, now.plusMillis(remaining.coerceAtLeast(0)))
        val options = try { owner?.overlayOptions() } catch (_: RuntimeException) { null }
        if (frame == null || options == null) bar?.hide() else bar?.show(frame, options)
    }

    private fun scheduleHeartbeat() {
        if (!heartbeatScheduled && engine?.snapshot()?.state == SessionState.OBSERVING_FEED) {
            heartbeatScheduled = true
            handler.postDelayed(heartbeat, 1_000)
        }
    }

    private fun cancelHeartbeat() { handler.removeCallbacks(heartbeat); heartbeatScheduled = false }

    private fun checkpoint(force: Boolean) {
        val current = engine ?: return
        if (current.snapshot().state == SessionState.ENDED) return
        val p = profile ?: return
        val revision = permitRevision ?: return
        val permit = currentPermit()
        if (permit?.revision != revision || !p.permits(permit, Instant.now())) return
        val uptime = SystemClock.uptimeMillis()
        if (!force && uptime - lastCheckpointUptime < 30_000) return
        val record = current.checkpoint()
        if (record == lastCheckpoint) return
        lastCheckpointUptime = uptime
        lastCheckpoint = record
        // This is an enqueue acknowledgment, never a claim that a disk write succeeded.
        try { owner?.offerCheckpoint(record, revision) } catch (_: RuntimeException) { /* No fallback writer. */ }
    }

    private fun finish(reason: SessionEndReason) {
        expireContext()
        cancelHeartbeat()
        bar?.hide()
        val previous = engine
        engine = null
        val revision = permitRevision
        permitRevision = null
        lastCheckpoint = null
        lastCheckpointUptime = 0
        val p = profile
        profile = null
        mapper = null
        if (previous != null && p != null && revision != null) {
            val permit = currentPermit()
            val record = previous.finish(SystemClock.uptimeMillis(), reason)
            if (permit?.revision == revision && p.permits(permit, Instant.now())) {
                try { owner?.offerFinishedSession(record, revision) } catch (_: RuntimeException) { /* No fallback writer. */ }
            }
        }
    }

    private fun shutDown() {
        observing = false
        finish(SessionEndReason.PERMISSION_REVOKED)
        try { serviceInfo?.let { info -> info.eventTypes = 0; serviceInfo = info } } catch (_: RuntimeException) { /* Already disconnected. */ }
        try { disableSelf() } catch (_: RuntimeException) { /* Local callbacks remain disabled. */ }
    }

    override fun onInterrupt() { shutDown() }
    override fun onUnbind(intent: Intent?): Boolean { TesterCalibration.stop(); shutDown(); return super.onUnbind(intent) }
    override fun onDestroy() {
        TesterCalibration.stop()
        observing = false
        finish(SessionEndReason.PROCESS_INTERRUPTED)
        if (receiverRegistered) { unregisterReceiver(screenReceiver); receiverRegistered = false }
        if (packageReceiverRegistered) { unregisterReceiver(packageReceiver); packageReceiverRegistered = false }
        try { permitRegistration?.close() } catch (_: Exception) { /* No event subscriptions remain. */ }
        permitRegistration = null
        bar = null; owner = null; eligibleProfiles = emptyList()
        super.onDestroy()
    }

    private fun displaySafe(): Boolean = getSystemService(PowerManager::class.java).isInteractive && !isLocked()
    private fun isLocked(): Boolean = getSystemService(KeyguardManager::class.java).isKeyguardLocked
    private fun bounded(value: CharSequence?): String? = value?.takeIf { it.length in 1..256 }?.toString()
    private fun currentPermit(): ObservationPermit? = try { owner?.currentPermit() } catch (_: RuntimeException) { null }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        invalidate(FeedSurface.UNKNOWN)
    }

    @Suppress("DEPRECATION")
    private fun matchesInstalledDevice(p: StructuralProfile): Boolean = try {
        val identity = p.approval.identity
        val buildProfile = "${Build.MANUFACTURER}|${Build.MODEL}|${Build.DEVICE}|${Build.FINGERPRINT}"
        if (identity.androidApi != Build.VERSION.SDK_INT || identity.deviceProfile != buildProfile) false else {
            val installed = packageManager.getPackageInfo(identity.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signers = installed.signingInfo?.apkContentsSigners.orEmpty().map {
                MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).joinToString("") { b -> "%02x".format(b.toInt() and 255) }
            }.toSet()
            installed.longVersionCode == identity.appVersion && signers == p.appSigningSha256
        }
    } catch (_: PackageManager.NameNotFoundException) { false }
      catch (_: SecurityException) { false }
}
