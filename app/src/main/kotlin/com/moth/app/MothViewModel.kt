package com.moth.app

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moth.app.data.DailyTallyStore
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
import com.moth.app.measurement.LiveTally
import com.moth.app.measurement.ObservationOwner
import com.moth.app.measurement.ObservationPermit
import com.moth.app.measurement.ObservationOverlayOptions
import com.moth.app.ui.*
import com.moth.core.MeasurementKind
import com.moth.core.SessionEndReason
import com.moth.core.SessionRecord
import java.time.Instant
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

/** One action queue serializes user changes, recovery and deletion. */
class MothViewModel(application: Application) : AndroidViewModel(application), ObservationOwner {
    private val preferences = PreferencesRepository(application)
    private val history = EncryptedHistory(application)
    // The tester's per-day record of unverified counts: on this phone only, never history or comparison.
    private val dailyTally = DailyTallyStore.get(application)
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
    private var foreground = false
    private var foregroundRequested = false
    // Activity choices from earlier builds stay in storage unchanged; nothing shows or edits them now.
    private var activities = DefaultMothActivities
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
        data class Foreground(val visible: Boolean, val elapsedMs: Long) : Command
        data class Permissions(val value: MothPermissionsUi) : Command
        data class Lab(val generation: Long, val value: MothComparisonUi) : Command
        data class Observation(val record: SessionRecord, val permitRevision: Long, val finished: Boolean) : Command
    }

    init {
        // Unverified tester counts are presentation only: shown on the Counter screen, never stored.
        viewModelScope.launch { LiveTally.counts.collect { counts -> mutableState.update { it.copy(tally = counts) } } }
        viewModelScope.launch { dailyTally.days.collect { days -> mutableState.update { it.copy(tallyDays = days) } } }
        viewModelScope.launch {
            load()
            for (command in commands) {
                try {
                    when (command) {
                        is Command.Action -> act(command.action, command.elapsedMs, command.occurredAt, command.labIntent, command.labWasRunning)
                        is Command.Foreground -> visibility(command.visible)
                        is Command.Permissions -> mutableState.value = state.value.copy(permissions = command.value)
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
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { notice(R.string.notice_save_failed) }
            }
        }
    }

    fun dispatch(action: MothAction) {
        val elapsedMs = SystemClock.elapsedRealtime()
        val occurredAt = Instant.now()
        val labWasRunning = labJob?.isActive == true
        if (action == MothAction.DeleteAllData || action is MothAction.SetAgeBand ||
            action is MothAction.SetResidence) invalidateObservationPermit()
        if (action == MothAction.StopComparisonLab || action is MothAction.RunComparisonLab ||
            action is MothAction.SetCity || action == MothAction.DeleteAllData || action is MothAction.SetAgeBand ||
            action is MothAction.SetResidence ||
            (action is MothAction.SetLabMinutes && action.value < state.value.comparison.labOwnMinutes)) {
            ++labIntentRevision
            invalidateLabWork()
        }
        commands.trySend(Command.Action(action, elapsedMs, occurredAt, labIntentRevision, labWasRunning))
    }
    fun visible(value: Boolean) {
        val elapsedMs = SystemClock.elapsedRealtime()
        foregroundRequested = value
        if (!value) {
            ++labIntentRevision
            invalidateLabWork()
        }
        commands.trySend(Command.Foreground(value, elapsedMs))
    }
    fun updatePermissions(value: MothPermissionsUi) { commands.trySend(Command.Permissions(value)) }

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
            // Under 13 offers no counter, so no daily record is kept either.
            // Clear the tester's live counts first, so a later save cannot write restored counts back.
            if (config.ui.ageBand == AgeBand.UNDER_13) LiveTally.reset()
            try { if (config.ui.ageBand == AgeBand.UNDER_13) dailyTally.delete() else dailyTally.load() }
            catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { }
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
        activities = config.activities
        mutableState.value = MothUiState(
            preferences = config.ui,
            permissions = state.value.permissions,
            tally = LiveTally.counts.value,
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
        saved = HistorySnapshot()
        invalidateObservationPermit()
        invalidateLabWork()
        // Defaults here are presentation-only. No normal screen or action can use them as
        // recovered policy, and no history is read under them.
        mutableState.value = MothUiState(settingsRecoveryRequired = true, historyUnavailable = true,
            comparison = MothComparisonUi(labAvailable = BuildConfig.SYNTHETIC_LAB),
            versionName = BuildConfig.VERSION_NAME, notice = text(noticeId), permissions = state.value.permissions,
            tally = LiveTally.counts.value, tallyDays = dailyTally.days.value)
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
            action != MothAction.DismissNotice &&
            action != MothAction.StopComparisonLab && action != MothAction.RefreshPermissions) {
            notice(R.string.notice_settings_unreadable); return
        }
        val current = state.value
        val restricted = current.preferences.ageBand == AgeBand.UNDER_13
        if (restricted && action !is MothAction.SetAgeBand && action !is MothAction.SetResidence &&
            action !is MothAction.SetTheme && action !is MothAction.SetReducedMotion &&
            action !is MothAction.SetHaptics && action != MothAction.CompleteOnboarding &&
            action != MothAction.DeleteAllData && action != MothAction.DismissNotice &&
            action != MothAction.RefreshPermissions &&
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
                    saved = HistorySnapshot(); historyReadable = false
                    // Restrictive eligibility takes effect before disk/network cleanup.
                    mutableState.value = state.value.copy(
                        preferences = state.value.preferences.copy(ageBand = AgeBand.UNDER_13,
                            residence = ResidenceRegion.UNKNOWN, tone = MothTone.PLAIN, voicePack = VoicePack.GLOBAL),
                    )
                    activities = DefaultMothActivities
                    stopLab()
                    // Under 13 offers no counter: drop the tester's in-memory counts too.
                    LiveTally.reset()
                    try { dailyTally.delete() } catch (_: Exception) { notice(R.string.notice_delete_failed) }
                    val restriction = config()
                    val configSaved = try { preferences.write(restriction); true } catch (_: Exception) { false }
                    try { history.delete(); historyReadable = true } catch (_: Exception) { notice(R.string.notice_delete_failed) }
                    if (!configSaved) lockSettings(R.string.notice_save_failed, restriction)
                    return
                }
                changePreferences { it.copy(ageBand = action.value) }
            }
            is MothAction.SetResidence -> changePreferences { it.copy(residence = action.value) }
            is MothAction.SetTheme -> changePreferences { it.copy(theme = action.value) }
            is MothAction.SetReducedMotion -> changePreferences { it.copy(reducedMotion = action.value) }
            is MothAction.SetHaptics -> changePreferences { it.copy(haptics = action.value) }
            is MothAction.OpenPermissionSettings -> notice(R.string.notice_permission_unneeded)
            MothAction.RefreshPermissions -> Unit // Activity supplies actual OS state, never a simulated grant.
            MothAction.OpenAccessibilitySettings -> Unit // The Activity opens Android's own settings screen.
            MothAction.ResetTally -> LiveTally.reset()
            is MothAction.SetOverlayTime -> changePreferences { it.copy(showOverlayTime = action.value) }
            is MothAction.SetOverlayCount -> changePreferences { it.copy(showOverlayCount = action.value) }
            is MothAction.SetOverlayComparison -> changePreferences { it.copy(showOverlayComparison = action.value) }
            is MothAction.SetOverlayEdge -> changePreferences { it.copy(overlayEdge = action.value) }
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

    private fun config() = SavedPreferences(state.value.preferences, activities, state.value.comparison.city)

    private suspend fun visibility(visible: Boolean) {
        foreground = visible
        if (visible) pruneHistory() else stopLab()
    }

    private suspend fun deleteAll() {
        stopLab()
        // Delete all clears the tester's in-memory counts first, even if an erase below fails.
        LiveTally.reset()
        // The tester's daily record is erased too; a failure there is reported but does not stop the rest.
        val tallyErased = try { dailyTally.delete(); true } catch (_: Exception) { false }
        saved = HistorySnapshot(); historyReadable = false
        // Invalidate old records before either erase can fail. A second activity is
        // prevented by singleTask; all writes in this process use this serial actor.
        try { history.delete() }
        catch (_: Exception) { notice(R.string.notice_delete_failed); return }
        try { preferences.resetAfterHistoryErased() }
        catch (_: Exception) { lockSettings(R.string.notice_delete_partial); return }
        pendingRestrictedSettings = null
        settingsReadable = true
        historyReadable = true
        activities = DefaultMothActivities
        mutableState.value = MothUiState(comparison = MothComparisonUi(labAvailable = BuildConfig.SYNTHETIC_LAB),
            versionName = BuildConfig.VERSION_NAME,
            notice = text(if (tallyErased) R.string.notice_deleted else R.string.notice_tally_delete_failed),
            permissions = state.value.permissions, tally = LiveTally.counts.value, tallyDays = dailyTally.days.value)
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

    private suspend fun pruneHistory() {
        if (!historyReadable) return
        val next = HistoryCodec.retained(saved, Instant.now(), state.value.preferences.retentionDays)
        if (next != saved) {
            // Expired records leave presentation before fallible persistence. A failed
            // prune must not permit a later mutation to restore the old disk snapshot.
            saved = next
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
