package com.moth.app

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moth.app.data.EncryptedHistory
import com.moth.app.data.HistoryCodec
import com.moth.app.data.HistoryEntry
import com.moth.app.data.HistorySnapshot
import com.moth.app.data.PreferencesRepository
import com.moth.app.data.SavedPreferences
import com.moth.app.network.ComparisonLabClient
import com.moth.app.network.acceptLabSnapshot
import com.moth.app.network.withoutLabSnapshot
import com.moth.app.measurement.BundledObservationProfiles
import com.moth.app.measurement.ObservationOwner
import com.moth.app.measurement.ObservationPermit
import com.moth.app.measurement.ObservationOverlayOptions
import com.moth.app.ui.*
import com.moth.core.ManualSessionTimer
import com.moth.core.MeasurementKind
import com.moth.core.SessionEndReason
import com.moth.core.SessionRecord
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CopyOnWriteArraySet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** One action queue serializes user changes, ticks, recovery, exports and deletion. */
class MothViewModel(application: Application) : AndroidViewModel(application), ObservationOwner {
    private val preferences = PreferencesRepository(application)
    private val history = EncryptedHistory(application)
    private val mutableState = MutableStateFlow(MothUiState(isLoading = true, versionName = BuildConfig.VERSION_NAME))
    val state: StateFlow<MothUiState> = mutableState.asStateFlow()
    private val commands = Channel<Command>(Channel.UNLIMITED)
    private var saved = HistorySnapshot()
    private var settingsReadable = false
    // A failed restrictive write must not be replaced by an older, looser policy on retry.
    // This intent is process-local when storage cannot persist it; successful writes remain
    // the cross-process authority. No durable success is reported while either erase fails.
    private var pendingRestrictedSettings: SavedPreferences? = null
    private var historyReadable = true
        set(value) {
            field = value
            mutableState.update { it.copy(historyUnavailable = !value) }
        }
    private var timer: ManualSessionTimer? = null
    private var tickJob: Job? = null
    private var foreground = false
    private var foregroundRequested = false
    private var lastCheckpointMs = 0L
    private var labJob: Job? = null
    private var expiryJob: Job? = null
    private var labGeneration = 0L
    private var labIntentRevision = 0L
    private val labClient = if (BuildConfig.SYNTHETIC_LAB) ComparisonLabClient() else null
    // No permit issuer exists in this revision. UI preferences cannot approve monitoring.
    @Volatile private var monitoringPermit: ObservationPermit? = null
    private val permitInvalidationListeners = CopyOnWriteArraySet<() -> Unit>()

    private sealed interface Command {
        data class Action(val action: MothAction, val elapsedMs: Long, val occurredAt: Instant, val labIntent: Long,
            val labWasRunning: Boolean) : Command
        data class Foreground(val visible: Boolean, val elapsedMs: Long, val screenOff: Boolean = false) : Command
        data class Permissions(val value: MothPermissionsUi) : Command
        data class Export(val uri: Uri) : Command
        data class Lab(val generation: Long, val value: MothComparisonUi) : Command
        data class Observation(val record: SessionRecord, val permitRevision: Long, val finished: Boolean) : Command
        data class Tick(val elapsedMs: Long) : Command
    }

    init {
        viewModelScope.launch {
            load()
            for (command in commands) {
                try {
                    when (command) {
                        is Command.Action -> act(command.action, command.elapsedMs, command.occurredAt, command.labIntent, command.labWasRunning)
                        is Command.Foreground -> visibility(command.visible, command.elapsedMs, command.screenOff)
                        is Command.Permissions -> mutableState.value = state.value.copy(permissions = command.value)
                        is Command.Export -> export(command.uri)
                        is Command.Observation -> persistObservation(command.record, command.permitRevision, command.finished)
                        is Command.Lab -> if (command.generation == labGeneration && foreground && foregroundRequested) {
                            val accepted = state.value.comparison.acceptLabSnapshot(command.value, SystemClock.elapsedRealtime())
                            mutableState.value = state.value.copy(comparison = accepted)
                            expiryJob?.cancel()
                            accepted.labExpiresAtElapsedMs?.takeIf { accepted.labStatus == LabStatus.READY }?.let { deadline ->
                                expiryJob = viewModelScope.launch {
                                    delay((deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                                    // Display expiry must not wait behind a disk write or HTTP cleanup.
                                    // This changes presentation only; persistence still has one actor.
                                    mutableState.update { current ->
                                        if (command.generation == labGeneration && current.comparison.labExpiresAtElapsedMs == deadline) {
                                            current.copy(comparison = current.comparison.withoutLabSnapshot(LabStatus.STALE))
                                        } else current
                                    }
                                }
                            }
                        }
                        is Command.Tick -> tick(command.elapsedMs)
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { notice(R.string.notice_save_failed) }
                finally { syncTicker() }
            }
        }
    }

    fun dispatch(action: MothAction) {
        val elapsedMs = SystemClock.elapsedRealtime()
        val occurredAt = Instant.now()
        val labWasRunning = labJob?.isActive == true
        if (action == MothAction.DeleteAllData || action is MothAction.SetAgeBand ||
            action is MothAction.SetResidence || action is MothAction.SetFeedEnabled ||
            (action is MothAction.SetRetentionDays && action.value == 0)) invalidateObservationPermit()
        if (action == MothAction.StopComparisonLab || action is MothAction.RunComparisonLab ||
            action is MothAction.SetCity || action == MothAction.DeleteAllData || action is MothAction.SetAgeBand ||
            action is MothAction.SetResidence ||
            (action is MothAction.SetLabMinutes && action.value < state.value.comparison.labOwnMinutes)) {
            ++labIntentRevision
            invalidateLabWork()
        }
        commands.trySend(Command.Action(action, elapsedMs, occurredAt, labIntentRevision, labWasRunning))
    }
    /** [screenOff]: the screen turned off or locked. A running manual timer then keeps running. */
    fun visible(value: Boolean, screenOff: Boolean = false) {
        val elapsedMs = SystemClock.elapsedRealtime()
        foregroundRequested = value
        if (!value) {
            ++labIntentRevision
            invalidateLabWork()
            tickJob?.cancel(); tickJob = null
        }
        commands.trySend(Command.Foreground(value, elapsedMs, screenOff))
    }
    fun updatePermissions(value: MothPermissionsUi) { commands.trySend(Command.Permissions(value)) }
    fun exportTo(uri: Uri) { commands.trySend(Command.Export(uri)) }

    override fun currentPermit(): ObservationPermit? = monitoringPermit?.takeIf {
        val now = Instant.now()
        now >= it.issuedAt && now < it.expiresAt
    }

    override fun overlayOptions(): ObservationOverlayOptions = state.value.preferences.let {
        ObservationOverlayOptions(showCount = it.showOverlayCount, showTime = it.showOverlayTime,
            edge = it.overlayEdge, reducedMotion = it.reducedMotion)
    }

    override fun addPermitInvalidationListener(listener: () -> Unit): AutoCloseable {
        permitInvalidationListeners.add(listener)
        return AutoCloseable { permitInvalidationListeners.remove(listener) }
    }

    override fun offerFinishedSession(record: SessionRecord, permitRevision: Long): Boolean {
        if (currentPermit()?.revision != permitRevision || record.kind != MeasurementKind.QUALIFIED_FEED) return false
        return commands.trySend(Command.Observation(record, permitRevision, finished = true)).isSuccess
    }

    override fun offerCheckpoint(record: SessionRecord, permitRevision: Long): Boolean {
        if (currentPermit()?.revision != permitRevision || record.kind != MeasurementKind.QUALIFIED_FEED) return false
        return commands.trySend(Command.Observation(record, permitRevision, finished = false)).isSuccess
    }

    private fun invalidateObservationPermit() {
        monitoringPermit = null
        permitInvalidationListeners.forEach { listener -> runCatching { listener() } }
    }

    private suspend fun persistObservation(record: SessionRecord, permitRevision: Long, finished: Boolean) {
        val permit = currentPermit() ?: return
        if (permit.revision != permitRevision || record.kind != MeasurementKind.QUALIFIED_FEED ||
            (!finished && record.endReason != SessionEndReason.PROCESS_INTERRUPTED) ||
            record.startedAt < permit.issuedAt || record.endedAt > permit.expiresAt ||
            state.value.preferences.ageBand in setOf(AgeBand.UNKNOWN, AgeBand.UNDER_13) ||
            !settingsReadable || !historyReadable || state.value.preferences.retentionDays == 0) return
        if (BundledObservationProfiles.all.none { profile ->
                profile.approval.identity.feed == record.feed && profile.approval.identity.detectorVersion == record.detectorVersion &&
                    profile.permits(permit, Instant.now())
            }) return
        pruneHistory()
        if (saved.entries.any { it.record.id == record.id }) return
        val previousCheckpoint = saved.observedActive
        var base = saved
        var truncated = false
        if (previousCheckpoint != null && previousCheckpoint.id != record.id) {
            if (record.startedAt < previousCheckpoint.endedAt) return
            val combined = saved.entries + HistoryEntry(previousCheckpoint.copy(
                endReason = SessionEndReason.PROCESS_INTERRUPTED))
            if (combined.size > HistoryCodec.MAX_ENTRIES) truncated = true
            base = saved.copy(entries = combined.takeLast(HistoryCodec.MAX_ENTRIES), observedActive = null)
        } else if (previousCheckpoint != null && (
                previousCheckpoint.startedAt != record.startedAt || previousCheckpoint.feed != record.feed ||
                previousCheckpoint.detectorVersion != record.detectorVersion || previousCheckpoint.endedAt > record.endedAt ||
                previousCheckpoint.measuredDurationMs > record.measuredDurationMs ||
                previousCheckpoint.unknownDurationMs > record.unknownDurationMs ||
                (!previousCheckpoint.countComplete && record.countComplete) ||
                (previousCheckpoint.exposureCount == null) != (record.exposureCount == null) ||
                (previousCheckpoint.exposureCount ?: 0) > (record.exposureCount ?: 0))) return
        val changed = if (finished) {
            val combined = base.entries + HistoryEntry(record)
            if (combined.size > HistoryCodec.MAX_ENTRIES) truncated = true
            base.copy(entries = combined.takeLast(HistoryCodec.MAX_ENTRIES), observedActive = null)
        } else base.copy(observedActive = record)
        val next = HistoryCodec.retained(changed, Instant.now(), state.value.preferences.retentionDays)
        history.write(next)
        // Revocation is synchronous at dispatch; undo a late write before the next action.
        // The queued delete, if any, then erases this same single-owner store.
        if (currentPermit()?.revision != permitRevision) {
            try { history.write(saved) } catch (failure: Exception) { historyReadable = false; throw failure }
            return
        }
        saved = next
        if (truncated) notice(R.string.notice_storage_full)
        refreshHistory()
    }

    private fun syncTicker() {
        val needed = foreground && foregroundRequested && state.value.timer.phase == TimerPhase.RUNNING
        if (!needed) { tickJob?.cancel(); tickJob = null; return }
        if (tickJob?.isActive == true) return
        tickJob = viewModelScope.launch {
            while (foreground && foregroundRequested && state.value.timer.phase == TimerPhase.RUNNING) {
                delay(1_000)
                commands.send(Command.Tick(SystemClock.elapsedRealtime()))
            }
        }
    }

    private suspend fun load() {
        mutableState.value = state.value.copy(isLoading = true)
        val config = try {
            // Establish privacy policy before creating or decrypting any history. An old empty
            // settings file cannot be distinguished safely from lost policy when history exists.
            preferences.read(requireEstablishedSettings = history.hasStoredData()).also { preferences.write(it) }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { lockSettings(); return }
        settingsReadable = true
        historyReadable = false
        saved = HistorySnapshot()
        var recovered = false
        try {
            if (config.ui.ageBand == AgeBand.UNDER_13 || config.ui.retentionDays == 0) {
                saved = HistorySnapshot()
                history.delete()
            } else {
                saved = history.read()
                if (saved.active != null || saved.observedActive != null) {
                    saved = HistoryCodec.recoverInterrupted(saved)
                    recovered = true
                }
                saved = HistoryCodec.retained(saved, Instant.now(), config.ui.retentionDays)
                history.write(saved)
            }
            historyReadable = true
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { historyReadable = false }
        mutableState.value = MothUiState(
            preferences = config.ui,
            activities = config.activities,
            sessions = presentHistory(),
            comparison = MothComparisonUi(city = config.city, labAvailable = BuildConfig.SYNTHETIC_LAB),
            versionName = BuildConfig.VERSION_NAME,
            historyUnavailable = !historyReadable,
            notice = when { !historyReadable -> text(R.string.notice_history_unreadable)
                recovered -> text(R.string.notice_recovered); else -> null },
        )
    }

    private fun lockSettings(noticeId: Int = R.string.notice_settings_unreadable,
        pendingRestriction: SavedPreferences? = null) {
        if (pendingRestriction != null) pendingRestrictedSettings = pendingRestriction
        settingsReadable = false
        historyReadable = false
        timer = null
        saved = HistorySnapshot()
        tickJob?.cancel(); tickJob = null
        invalidateObservationPermit()
        invalidateLabWork()
        // Defaults here are presentation-only. No normal screen or action can use them as
        // recovered policy, and no history is read under them.
        mutableState.value = MothUiState(settingsRecoveryRequired = true, historyUnavailable = true,
            comparison = MothComparisonUi(labAvailable = BuildConfig.SYNTHETIC_LAB),
            versionName = BuildConfig.VERSION_NAME, notice = text(noticeId), permissions = state.value.permissions)
    }

    private suspend fun retrySettings() {
        pendingRestrictedSettings?.let { restriction ->
            try {
                preferences.write(restriction)
                history.delete()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { notice(R.string.notice_settings_retry_failed); return }
            pendingRestrictedSettings = null
        }
        load()
    }

    private suspend fun act(action: MothAction, elapsedMs: Long, occurredAt: Instant, labIntent: Long, labWasRunning: Boolean) {
        if (!settingsReadable && action != MothAction.RetrySettings && action != MothAction.DeleteAllData &&
            action != MothAction.DismissNotice && action != MothAction.HideOverlayPreview &&
            action != MothAction.StopComparisonLab && action != MothAction.RefreshPermissions) {
            notice(R.string.notice_settings_unreadable); return
        }
        if (action is MothAction.SetSessionUseful || action is MothAction.DeleteSession) pruneHistory()
        val current = state.value
        val restricted = current.preferences.ageBand == AgeBand.UNDER_13
        if (restricted && action !is MothAction.SetAgeBand && action !is MothAction.SetResidence &&
            action !is MothAction.SetTheme && action !is MothAction.SetReducedMotion &&
            action !is MothAction.SetHaptics && action != MothAction.CompleteOnboarding &&
            action != MothAction.DeleteAllData && action != MothAction.DismissNotice &&
            action != MothAction.HideOverlayPreview && action != MothAction.RefreshPermissions &&
            action != MothAction.StopComparisonLab && action != MothAction.LoadThirdPartyNotices &&
            action != MothAction.RetrySettings) {
            notice(R.string.notice_unsupported_age); return
        }
        when (action) {
            MothAction.CompleteOnboarding -> changePreferences { it.copy(onboardingCompleted = true) }
            is MothAction.SetAgeBand -> {
                if (action.value != AgeBand.UNDER_13 && current.preferences.ageBand == AgeBand.UNDER_13 && !historyReadable) {
                    notice(R.string.notice_history_unreadable); return
                }
                if (action.value == AgeBand.UNDER_13) {
                    timer = null; saved = HistorySnapshot(); historyReadable = false
                    // Restrictive eligibility takes effect before disk/network cleanup.
                    mutableState.value = state.value.copy(
                        preferences = state.value.preferences.copy(ageBand = AgeBand.UNDER_13,
                            residence = ResidenceRegion.UNKNOWN, tone = MothTone.PLAIN, voicePack = VoicePack.GLOBAL),
                        timer = MothTimerUi(), sessions = emptyList(), activities = DefaultMothActivities,
                        overlayPreviewShowing = false,
                    )
                    stopLab()
                    val restriction = config()
                    val configSaved = try { preferences.write(restriction); true } catch (_: Exception) { false }
                    try { history.delete(); historyReadable = true } catch (_: Exception) { notice(R.string.notice_delete_failed) }
                    if (!configSaved) lockSettings(R.string.notice_save_failed, restriction)
                    return
                }
                changePreferences { it.copy(ageBand = action.value) }
            }
            is MothAction.SetResidence -> changePreferences { it.copy(residence = action.value) }
            is MothAction.SetVoicePack -> changePreferences { it.copy(voicePack = action.value) }
            is MothAction.SetTone -> changePreferences { it.copy(tone = action.value) }
            is MothAction.SetTheme -> changePreferences { it.copy(theme = action.value) }
            is MothAction.SetReducedMotion -> changePreferences { it.copy(reducedMotion = action.value) }
            is MothAction.SetHaptics -> changePreferences { it.copy(haptics = action.value) }
            is MothAction.SetRetentionDays -> {
                require(action.value in setOf(0, 7, 14, 30))
                if (action.value == 0) { disableHistory(); return }
                // Keep the persisted restriction until failed cleanup is resolved.
                if (!historyReadable) { notice(R.string.notice_history_unreadable); return }
                val wasOff = state.value.preferences.retentionDays == 0
                if (wasOff) {
                    timer = null
                    tickJob?.cancel(); tickJob = null
                    mutableState.value = state.value.copy(timer = MothTimerUi())
                }
                changePreferences { it.copy(retentionDays = action.value) }
                saved = HistoryCodec.retained(saved, Instant.now(), action.value)
                refreshHistory()
                try { persistHistory(); if (wasOff) notice(R.string.notice_history_enabled) }
                catch (_: Exception) { historyReadable = false; notice(R.string.notice_delete_failed) }
            }
            is MothAction.SetActivitySelected -> {
                val activities = current.activities.map { if (it.kind == action.kind) it.copy(selected = action.value) else it }
                preferences.write(config().copy(activities = activities))
                mutableState.value = state.value.copy(activities = activities)
            }
            is MothAction.SetActivityMinutes -> {
                require(action.minutes in 1..180)
                val activities = current.activities.map { if (it.kind == action.kind) it.copy(minutes = action.minutes) else it }
                preferences.write(config().copy(activities = activities))
                mutableState.value = state.value.copy(activities = activities)
            }
            is MothAction.SetSessionUseful -> {
                require(historyReadable)
                val next = saved.copy(entries = saved.entries.map { if (it.record.id == action.id) it.copy(markedUseful = action.value) else it })
                history.write(next); saved = next; refreshHistory()
            }
            is MothAction.DeleteSession -> {
                require(historyReadable)
                val next = saved.copy(entries = saved.entries.filterNot { it.record.id == action.id })
                history.write(next); saved = next; refreshHistory()
            }
            MothAction.StartTimer -> startTimer(occurredAt, elapsedMs)
            MothAction.PauseTimer -> pauseTimer(elapsedMs)
            MothAction.ResumeTimer -> {
                if (timer != null && foreground && current.timer.phase == TimerPhase.PAUSED) {
                    val duration = requireNotNull(timer).resume(elapsedMs)
                    mutableState.value = current.copy(timer = current.timer.copy(phase = TimerPhase.RUNNING, elapsedSeconds = duration / 1000))
                    checkpoint()
                }
            }
            MothAction.FinishTimer -> finishTimer(elapsedMs)
            is MothAction.SetFeedEnabled -> notice(R.string.notice_detector_unverified)
            is MothAction.OpenPermissionSettings -> notice(R.string.notice_permission_unneeded)
            MothAction.RefreshPermissions -> Unit // Activity supplies actual OS state, never a simulated grant.
            MothAction.OpenAccessibilitySettings -> Unit // The Activity opens Android's own settings screen.
            is MothAction.SetOverlayTime -> changePreferences { it.copy(showOverlayTime = action.value) }
            is MothAction.SetOverlayCount -> changePreferences { it.copy(showOverlayCount = action.value) }
            is MothAction.SetOverlayComparison -> changePreferences { it.copy(showOverlayComparison = action.value) }
            is MothAction.SetOverlayEdge -> changePreferences { it.copy(overlayEdge = action.value) }
            MothAction.ShowOverlayPreview -> if (foreground) mutableState.value = current.copy(overlayPreviewShowing = true)
            MothAction.HideOverlayPreview -> mutableState.value = current.copy(overlayPreviewShowing = false)
            is MothAction.SetCity -> {
                stopLab()
                preferences.write(config().copy(city = action.value))
                mutableState.value = state.value.copy(comparison = MothComparisonUi(city = action.value, labAvailable = BuildConfig.SYNTHETIC_LAB))
            }
            is MothAction.RunComparisonLab -> if (labIntent == labIntentRevision && foregroundRequested) startLab(action.scenario, labIntent)
            MothAction.StopComparisonLab -> stopLab()
            is MothAction.SetLabMinutes -> {
                require(action.value in 1..720)
                mutableState.value = current.copy(comparison = current.comparison.copy(labOwnMinutes = action.value))
                if (labIntent == labIntentRevision && foregroundRequested) {
                    if (action.value < current.comparison.labOwnMinutes && labWasRunning) {
                        startLab(current.comparison.labScenario, labIntent)
                    } else if (labJob?.isActive == true) labClient?.setDesiredMinutes(action.value)
                }
            }
            MothAction.ExportData -> if (!historyReadable) notice(R.string.notice_history_unreadable)
                // The Activity handles an allowed create-document request; delayed results are
                // checked again by export() against current policy and history availability.
            MothAction.LoadThirdPartyNotices -> loadNotices()
            MothAction.DeleteAllData -> deleteAll()
            MothAction.RetrySettings -> if (!settingsReadable) retrySettings()
            MothAction.DismissNotice -> mutableState.value = current.copy(notice = null)
        }
    }

    private suspend fun changePreferences(change: (MothPreferencesUi) -> MothPreferencesUi) {
        val next = change(state.value.preferences)
        preferences.write(config().copy(ui = next))
        mutableState.value = state.value.copy(preferences = next)
    }

    private fun config() = SavedPreferences(state.value.preferences, state.value.activities, state.value.comparison.city)

    private suspend fun startTimer(now: Instant, mono: Long) {
        if (!foreground || timer != null) return
        if (!historyReadable && state.value.preferences.retentionDays > 0) { notice(R.string.notice_history_unreadable); return }
        timer = ManualSessionTimer(UUID.randomUUID().toString(), now, mono)
        mutableState.value = state.value.copy(timer = MothTimerUi(TimerPhase.RUNNING, 0, MetricKind.MANUAL_TIME, now.toEpochMilli()))
        checkpoint()
        if (state.value.preferences.retentionDays == 0) notice(R.string.notice_history_off)
    }

    private suspend fun tick(now: Long) {
        if (!foreground || state.value.timer.phase != TimerPhase.RUNNING) return
        val seconds = (timer?.tick(now) ?: return) / 1000
        mutableState.value = state.value.copy(timer = state.value.timer.copy(elapsedSeconds = seconds))
        if (now - lastCheckpointMs >= 30_000) checkpoint()
    }

    private suspend fun pauseTimer(elapsedMs: Long) {
        if (state.value.timer.phase != TimerPhase.RUNNING) return
        val duration = timer?.pause(elapsedMs) ?: return
        mutableState.value = state.value.copy(timer = state.value.timer.copy(phase = TimerPhase.PAUSED, elapsedSeconds = duration / 1000))
        checkpoint()
    }

    private suspend fun finishTimer(now: Long) {
        val active = timer ?: return
        pruneHistory()
        active.tick(now)
        val record = active.checkpoint().copy(endReason = SessionEndReason.USER_FINISHED)
        val combined = saved.entries + HistoryEntry(record)
        val truncated = combined.size > HistoryCodec.MAX_ENTRIES
        val next = HistoryCodec.retained(saved.copy(entries = combined.takeLast(HistoryCodec.MAX_ENTRIES), active = null), Instant.now(), state.value.preferences.retentionDays)
        if (state.value.preferences.retentionDays > 0) { require(historyReadable); history.write(next) }
        active.finish(now)
        saved = next; timer = null
        mutableState.value = state.value.copy(timer = MothTimerUi())
        if (truncated && state.value.preferences.retentionDays > 0) notice(R.string.notice_storage_full)
        refreshHistory()
    }

    private suspend fun checkpoint() {
        lastCheckpointMs = SystemClock.elapsedRealtime()
        if (state.value.preferences.retentionDays == 0) return
        require(historyReadable)
        pruneHistory()
        val next = HistoryCodec.retained(saved.copy(active = timer?.checkpoint()), Instant.now(), state.value.preferences.retentionDays)
        history.write(next); saved = next
        refreshHistory()
    }

    private suspend fun persistHistory() { require(historyReadable); history.write(saved) }

    private suspend fun disableHistory() {
        // End the entire in-memory provenance boundary, so re-enabling cannot restore its prefix.
        timer = null
        tickJob?.cancel(); tickJob = null
        saved = HistorySnapshot(); historyReadable = false
        mutableState.value = state.value.copy(preferences = state.value.preferences.copy(retentionDays = 0),
            timer = MothTimerUi(), sessions = emptyList())
        val restriction = config()
        val preferencesSaved = try { preferences.write(restriction); true } catch (_: Exception) { false }
        try { history.delete(); historyReadable = true }
        catch (_: Exception) {
            if (!preferencesSaved) lockSettings(R.string.notice_delete_failed, restriction)
            else notice(R.string.notice_delete_failed)
            return
        }
        if (!preferencesSaved) lockSettings(R.string.notice_retention_partial, restriction)
    }

    private suspend fun visibility(visible: Boolean, elapsedMs: Long, screenOff: Boolean = false) {
        foreground = visible
        if (visible) {
            pruneHistory()
            // Catch up the time that passed while the screen was off. Elapsed-realtime keeps counting in sleep.
            if (state.value.timer.phase == TimerPhase.RUNNING) tick(elapsedMs)
        }
        if (!visible) {
            if (state.value.timer.phase == TimerPhase.RUNNING) {
                if (screenOff) {
                    // Screen lock keeps the same manual session running. Save progress now, because no ticker
                    // runs in the background and the process may be stopped before Moth is opened again.
                    timer?.tick(elapsedMs)
                    checkpoint()
                } else { pauseTimer(elapsedMs); notice(R.string.notice_manual_paused) }
            }
            mutableState.value = state.value.copy(overlayPreviewShowing = false)
            stopLab()
        }
    }

    private suspend fun deleteAll() {
        timer = null
        stopLab()
        saved = HistorySnapshot(); historyReadable = false
        mutableState.value = state.value.copy(timer = MothTimerUi(), sessions = emptyList(), overlayPreviewShowing = false)
        // Invalidate old records before either erase can fail. A second activity is
        // prevented by singleTask; all writes in this process use this serial actor.
        try { history.delete() }
        catch (_: Exception) { notice(R.string.notice_delete_failed); return }
        try { preferences.resetAfterHistoryErased() }
        catch (_: Exception) { lockSettings(R.string.notice_delete_partial); return }
        pendingRestrictedSettings = null
        settingsReadable = true
        historyReadable = true
        mutableState.value = MothUiState(comparison = MothComparisonUi(labAvailable = BuildConfig.SYNTHETIC_LAB),
            versionName = BuildConfig.VERSION_NAME, notice = text(R.string.notice_deleted))
    }

    private suspend fun startLab(scenario: LabScenario, intentRevision: Long) {
        if (!BuildConfig.SYNTHETIC_LAB || labClient == null) { notice(R.string.notice_lab_only); return }
        if (!foreground || !foregroundRequested || intentRevision != labIntentRevision) return
        stopLab()
        if (!foreground || !foregroundRequested || intentRevision != labIntentRevision) return
        val generation = ++labGeneration
        val initial = state.value.comparison.copy(labScenario = scenario, labStatus = LabStatus.LOADING,
            labBandLower = null, labBandUpper = null, labUpdatedEpochMillis = null, labCutoffMinutes = null)
        mutableState.value = state.value.copy(comparison = initial)
        labJob = viewModelScope.launch {
            labClient.run(initial) { value -> commands.send(Command.Lab(generation, value)) }
        }
    }

    private suspend fun stopLab() {
        invalidateLabWork()
        labJob?.join(); labJob = null
        val cleaned = labClient?.close() ?: true
        if (!cleaned) notice(R.string.notice_lab_cleanup_pending)
    }

    /** No suspension: stop transmission and display at the user's intent boundary, even during I/O. */
    private fun invalidateLabWork() {
        ++labGeneration
        expiryJob?.cancel(); expiryJob = null
        mutableState.value = state.value.copy(comparison = state.value.comparison.withoutLabSnapshot(LabStatus.IDLE))
        labJob?.cancel(); labClient?.cancelConnection()
    }

    private suspend fun export(uri: Uri) {
        if (!settingsReadable) { notice(R.string.notice_settings_unreadable); return }
        if (state.value.preferences.ageBand == AgeBand.UNDER_13) { notice(R.string.notice_unsupported_age); return }
        if (!historyReadable) { notice(R.string.notice_history_unreadable); return }
        pruneHistory()
        mutableState.value = state.value.copy(exportBusy = true)
        try {
            val records = JSONArray()
            saved.entries.forEach { e ->
                records.put(JSONObject().put("id", e.record.id).put("metric", e.record.kind.name)
                    .put("started_at", e.record.startedAt.toString()).put("ended_at", e.record.endedAt.toString())
                    .put("measured_milliseconds", e.record.measuredDurationMs)
                    .put("unknown_milliseconds", e.record.unknownDurationMs)
                    .put("exposures", e.record.visibleExposureCount ?: JSONObject.NULL)
                    .put("feed", e.record.feed?.name ?: JSONObject.NULL)
                    .put("end_reason", e.record.endReason.name).put("marked_useful", e.markedUseful))
            }
            val json = JSONObject().put("product", "Moth").put("schema_version", 1)
                .put("exported_at", Instant.now().toString()).put("sessions", records).toString(2)
            withContext(Dispatchers.IO) {
                requireNotNull(getApplication<Application>().contentResolver.openOutputStream(uri, "wt")).use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }
            notice(R.string.notice_exported)
        } catch (_: Exception) { notice(R.string.notice_export_failed) }
        finally { mutableState.value = state.value.copy(exportBusy = false) }
    }

    private suspend fun loadNotices() {
        if (state.value.thirdPartyNotices != null || state.value.noticesLoading) return
        mutableState.value = state.value.copy(noticesLoading = true, noticesError = false)
        try {
            val notices = withContext(Dispatchers.IO) {
                getApplication<Application>().assets.open("THIRD_PARTY_NOTICES.txt").use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val length = input.read(buffer)
                        if (length < 0) break
                        require(output.size() + length <= 512 * 1024)
                        output.write(buffer, 0, length)
                    }
                    val bytes = output.toByteArray()
                    bytes.toString(Charsets.UTF_8).also { require(it.isNotBlank()) }
                }
            }
            mutableState.value = state.value.copy(thirdPartyNotices = notices, noticesLoading = false)
        } catch (_: Exception) {
            mutableState.value = state.value.copy(noticesLoading = false, noticesError = true)
        }
    }

    private fun presentHistory(): List<MothSessionUi> = saved.entries.map { entry ->
        val r = entry.record
        MothSessionUi(r.id, r.startedAt.toEpochMilli(), r.measuredDurationMs / 1000,
            when (r.kind) { MeasurementKind.MANUAL -> MetricKind.MANUAL_TIME
                MeasurementKind.APP_TIME -> MetricKind.APP_TIME
                MeasurementKind.QUALIFIED_FEED -> MetricKind.FEED_TIME
                MeasurementKind.SYNTHETIC -> error("Synthetic data cannot enter history") },
            r.feed?.let { if (it == com.moth.core.FeedId.INSTAGRAM_REELS) FeedKind.INSTAGRAM_REELS else FeedKind.X },
            r.visibleExposureCount?.takeIf { it <= Int.MAX_VALUE }?.toInt(),
            r.endReason == SessionEndReason.PROCESS_INTERRUPTED, entry.markedUseful)
    }.reversed()

    private fun refreshHistory() { mutableState.value = state.value.copy(sessions = presentHistory()) }
    private suspend fun pruneHistory() {
        if (!historyReadable) return
        val next = HistoryCodec.retained(saved, Instant.now(), state.value.preferences.retentionDays)
        if (next != saved) {
            // Expired records leave presentation before fallible persistence. A failed
            // prune must not permit a later mutation to restore the old disk snapshot.
            saved = next
            refreshHistory()
            try {
                if (state.value.preferences.retentionDays == 0) history.delete() else history.write(next)
            } catch (failure: Exception) {
                historyReadable = false
                throw failure
            }
        }
    }
    private fun text(id: Int): String = getApplication<Application>().getString(id)
    private fun notice(id: Int) { mutableState.value = state.value.copy(notice = text(id)) }
}
