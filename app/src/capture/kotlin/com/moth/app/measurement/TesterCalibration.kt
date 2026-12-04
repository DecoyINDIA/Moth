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
import com.moth.app.data.DailyTallyStore
import com.moth.app.ui.AgeBand
import com.moth.core.DailyTallyLog
import com.moth.core.DayTally
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Local capture build only. For the apps in [TesterApps] it reads Android structure (event kind, window
 * class name, list indexes, scroll distance) and keeps an UNVERIFIED reel/short tally per app, shown as
 * a total in a small floating pill. It never touches event text, descriptions, nodes or screen content,
 * and sends nothing. For every other app it looks only at the package name of a window change, to know
 * when the watched app was left. Counts belong to the current local calendar day: at local midnight (or
 * at the first event after it, if the phone slept through) the finished day is saved and the counts start
 * again from 0. Each day's per-app counts are kept only on this phone in [DailyTallyStore], encrypted and
 * outside backup; today's counts are saved there too, so they come back if the process is restarted.
 * Reset clears today's counts and today's record; earlier days stay. The tally is a tester aid, not
 * verified measurement, and no history or comparison uses it.
 */
internal object TesterCalibration {
    private const val TAG = "MothCalibration"
    private val watched = TesterApps.watched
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
    // Lives as long as the process, so a save started while the service stops still finishes.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var store: DailyTallyStore? = null
    private var day: LocalDate = LocalDate.now()
    private var midnightJob: Job? = null
    private var saveJob: Job? = null
    // True until today's saved record has been read back; a save before then would overwrite it.
    private var restoring = false
    private const val SAVE_DELAY_MS = 30_000L

    fun configure(service: AccessibilityService): Boolean {
        stop()
        this.service = service
        store = DailyTallyStore.get(service)
        // Counts from an earlier run of the service in this process are kept; only Reset and midnight clear them.
        // A new process starts from today's saved record, if there is one.
        if (tallies == null) {
            tallies = AppTallies(service.resources.displayMetrics.heightPixels)
            day = LocalDate.now()
            restoring = true
            scope.launch { try { restoreToday() } finally { restoring = false } }
        } else rollover()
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
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) leave()
                else { rollover(); armMidnight() } // the clock, date or time zone changed
            }
        }.also {
            val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
            }
            if (Build.VERSION.SDK_INT >= 33) service.registerReceiver(it, filter, Context.RECEIVER_NOT_EXPORTED)
            else @Suppress("DEPRECATION") service.registerReceiver(it, filter)
        }
        armMidnight()
        Log.i(TAG, "capture started for $watched: structure only, tally is unverified")
        return true
    }

    fun stop() {
        midnightJob?.cancel(); midnightJob = null
        leave()
        bar?.hide(); bar = null
        receiver?.let { try { service?.unregisterReceiver(it) } catch (_: RuntimeException) { } }
        receiver = null; service = null
    }

    fun record(event: AccessibilityEvent) {
        val host = service ?: return
        val counts = tallies ?: return
        // Any event can be the first after midnight when the phone slept through the timer.
        rollover()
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
            persistSoon()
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
        persist()
        refreshPill()
    }

    /** At or after local midnight: save the finished day, then start counting the new day from 0. */
    private fun rollover() {
        val counts = tallies ?: return
        val next = DailyTallyLog.dayAfter(day, LocalDate.now())
        if (next == day) return
        persist()
        Log.i(TAG, "new day: saved the previous day and reset the tally")
        day = next
        counts.reset()
        LiveTally.publish(counts.counts())
        refreshPill()
    }

    /** Wakes at each next local midnight. Deep sleep can delay it; [record] then catches up on the next event. */
    private fun armMidnight() {
        midnightJob?.cancel()
        midnightJob = scope.launch {
            while (true) {
                delay(DailyTallyLog.millisUntilNextMidnight(ZonedDateTime.now()))
                rollover()
            }
        }
    }

    /** A new process: put today's saved counts back, unless the record was erased meanwhile. */
    private suspend fun restoreToday() {
        val saved = store ?: return
        try { saved.load() } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { return }
        val counts = tallies ?: return
        val today = saved.days.value.firstOrNull { it.date == day } ?: return
        today.counts.forEach { (app, count) -> counts.restore(app, count) }
        LiveTally.publish(counts.counts())
        refreshPill()
        restoring = false
        persist()
    }

    /** Saves the current day's counts now; replaces any pending delayed save. */
    private fun persist() {
        saveJob?.cancel(); saveJob = null
        if (restoring) return
        val counts = tallies ?: return
        val target = store ?: return
        val snapshot = try { DayTally.of(day, counts.counts()) } catch (_: IllegalArgumentException) { return }
        scope.launch {
            try { target.save(snapshot) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { Log.w(TAG, "daily tally not saved") }
        }
    }

    /** Batches saves while swiping: at most one write per [SAVE_DELAY_MS]; leaving the app saves at once. */
    private fun persistSoon() {
        if (saveJob?.isActive == true) return
        saveJob = scope.launch { delay(SAVE_DELAY_MS); saveJob = null; persist() }
    }

    private fun refreshPill() {
        val host = service ?: return
        val counts = tallies ?: return
        bar?.takeIf { it.isShowing }?.show(counts.total, breakdown(host, counts))
    }

    /** No watched app is on screen: hide the pill but keep every count and the pill's position. */
    private fun leave() {
        persist()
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

    private fun label(host: AccessibilityService, packageName: String) =
        TesterApps.label(packageName)?.let { host.getString(it) } ?: packageName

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
