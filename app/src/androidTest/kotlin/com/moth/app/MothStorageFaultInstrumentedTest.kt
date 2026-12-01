package com.moth.app

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moth.app.data.EncryptedHistory
import com.moth.app.data.HistorySnapshot
import com.moth.app.data.PreferencesRepository
import com.moth.app.data.SavedPreferences
import com.moth.app.ui.AgeBand
import com.moth.app.ui.DefaultMothActivities
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothPreferencesUi
import com.moth.app.ui.MothUiState
import com.moth.app.ui.TimerPhase
import com.moth.core.MeasurementKind
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real Application/controller/storage failures in an owned, fresh local-debug test installation.
 * A nonempty, nonce-marked AtomicFile .new directory rejects startWrite and prevents complete
 * deletion on the inspected Android11/16 AtomicFile implementations. No storage implementation,
 * model owner, wall clock, directory permissions or production dependency is replaced.
 *
 * All durable reads happen after a serialized actor barrier with the timer paused or idle.
 * These cases cover write/delete failure and restriction retries. They do not claim coverage of
 * surviving-process natural expiry: that requires a separate pre-load fixture and clock boundary.
 * AtomicFile source checked in aosp-mirror/platform_frameworks_base, tags android-11.0.0_r1 and
 * android-16.0.0_r1, core/java/android/util/AtomicFile.java (new path, startWrite and delete).
 */
@RunWith(AndroidJUnit4::class)
class MothStorageFaultInstrumentedTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private lateinit var application: MothApplication
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var model: MothViewModel
    private lateinit var historyReader: EncryptedHistory
    private lateinit var preferencesReader: PreferencesRepository
    private lateinit var historyFile: File
    private var ownsFixtureData = false
    private var ownedDirectory: File? = null
    private var ownedMarker: File? = null
    private var ownedPreferencesDirectory: File? = null
    private var ownedPreferencesMarker: File? = null
    private val fixtureNonce = UUID.randomUUID().toString()

    @Before fun requireFreshLocalSandboxBeforeTakingOwnership() {
        assumeFalse("Storage-fault fixtures require the offline local flavor", BuildConfig.SYNTHETIC_LAB)
        assertTrue("Storage-fault fixtures require a debug test installation", BuildConfig.DEBUG)
        val context = instrumentation.targetContext.applicationContext
        assertEquals("com.moth.app.debug", context.packageName)
        application = context as MothApplication
        historyFile = File(context.noBackupFilesDir, "moth-history.bin")
        assertFalse("Refusing an existing AtomicFile staging path", File(historyFile.path + ".new").exists())
        assertFalse("Refusing an existing AtomicFile backup", File(historyFile.path + ".bak").exists())
        historyReader = EncryptedHistory(context)
        preferencesReader = PreferencesRepository(context)
        // Check persisted data before requesting the lazy controller through the Activity.
        assertTrue("Refusing existing saved settings", readPreferences() == SavedPreferences())
        assertTrue("Refusing existing saved history", readHistory() == HistorySnapshot())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { model = (it.application as MothApplication).model }
        val initial = awaitState { !it.isLoading }
        assertTrue("Refusing an already configured or active controller",
            initial.preferences == MothPreferencesUi() && initial.activities == DefaultMothActivities &&
                initial.sessions.isEmpty() && initial.timer.phase == TimerPhase.IDLE)
        ownsFixtureData = true
        configureAdultFixture()
    }

    @After fun restoreOnlyOwnedObstructionAndResetFixtureData() {
        try {
            if (ownsFixtureData) {
                removeOwnedPreferencesObstruction()
                removeOwnedObstruction()
                // Make reset observably different even if the case already performed DeleteAll.
                if (!model.state.value.settingsRecoveryRequired) {
                    actAndAwait(MothAction.SetHaptics(false)) { !it.preferences.haptics }
                }
                actAndAwait(MothAction.DeleteAllData) {
                    !it.settingsRecoveryRequired && it.preferences == MothPreferencesUi() &&
                        it.sessions.isEmpty() && it.timer.phase == TimerPhase.IDLE
                }
                assertEquals(HistorySnapshot(), readHistory())
                assertEquals(SavedPreferences(), readPreferences())
            }
        } finally {
            if (this::scenario.isInitialized) scenario.close()
        }
    }

    @Test fun failedFinishPreservesAuthenticatedCiphertextAndRetriesWithoutDuplication() {
        val before = seedFinishedAndPausedSession()
        val priorCiphertext = historyFile.readBytes()
        installOwnedObstruction()

        val failed = expectNotice(MothAction.FinishTimer, R.string.notice_save_failed)
        assertEquals(TimerPhase.PAUSED, failed.timer.phase)
        assertEquals(listOf(before.entries.single().record.id), failed.sessions.map { it.id })
        assertArrayEquals("A failed replacement must preserve the prior atomic ciphertext", priorCiphertext, historyFile.readBytes())
        assertEquals("The prior authenticated snapshot remains readable", before, readHistory())
        assertOwnedObstructionPresent()

        removeOwnedObstruction()
        clearNotice()
        val finished = finishAndAwait(2)
        val after = readHistory()
        val oldEntry = before.entries.single().record
        val active = requireNotNull(before.active)
        assertEquals(setOf(oldEntry.id, active.id), after.entries.map { it.record.id }.toSet())
        assertEquals(2, after.entries.size)
        assertEquals(active.measuredDurationMs, after.entries.single { it.record.id == active.id }.record.measuredDurationMs)
        assertNull(after.active)
        assertNull(after.observedActive)
        assertEquals(2, finished.sessions.size)
        assertNull("A successful retry must not retain a stale failure notice", finished.notice)
    }

    @Test fun failedHistoryOffKeepsRestrictionAndCannotResurrectSavedOrUnsavedPrefixes() {
        val before = seedFinishedAndPausedSession()
        val oldIds = before.entries.map { it.record.id }.toSet() + requireNotNull(before.active).id
        installOwnedObstruction()

        val failed = expectNotice(MothAction.SetRetentionDays(0), R.string.notice_delete_failed)
        assertHiddenAndIdle(failed)
        assertEquals(0, failed.preferences.retentionDays)
        assertEquals(0, readPreferences().ui.retentionDays)
        assertOwnedObstructionPresent()
        val refused = expectNotice(MothAction.SetRetentionDays(7), R.string.notice_history_unreadable)
        assertEquals(0, refused.preferences.retentionDays)
        assertEquals(0, readPreferences().ui.retentionDays)
        dispatch(MothAction.ResumeTimer)
        dispatch(MothAction.FinishTimer)
        assertHiddenAndIdle(awaitActorBarrier())

        // History-off manual use is allowed. Its new in-memory prefix must also be discarded.
        val unsaved = startAndObserveOneSecond()
        val unsavedStart = requireNotNull(unsaved.timer.startedAtEpochMillis)
        actAndAwait(MothAction.PauseTimer) { it.timer.phase == TimerPhase.PAUSED }
        awaitActorBarrier()
        assertTrue(model.state.value.sessions.isEmpty())
        assertOwnedObstructionPresent()

        removeOwnedObstruction()
        clearNotice()
        dispatch(MothAction.SetRetentionDays(0)) // Retry the failed erase before loosening retention.
        assertHiddenAndIdle(awaitActorBarrier())
        assertEquals(HistorySnapshot(), readHistory())
        actAndAwait(MothAction.SetRetentionDays(7)) { it.preferences.retentionDays == 7 }
        awaitActorBarrier()
        assertEquals(7, readPreferences().ui.retentionDays)
        dispatch(MothAction.ResumeTimer)
        dispatch(MothAction.FinishTimer)
        assertHiddenAndIdle(awaitActorBarrier())
        assertEquals(HistorySnapshot(), readHistory())

        val newStart = requireNotNull(startAndObserveOneSecond().timer.startedAtEpochMillis)
        assertNotEquals(unsavedStart, newStart)
        actAndAwait(MothAction.PauseTimer) { it.timer.phase == TimerPhase.PAUSED }
        awaitActorBarrier()
        val newCheckpoint = requireNotNull(readHistory().active)
        finishAndAwait(1)
        val stored = readHistory().entries.single().record
        assertFalse(oldIds.contains(stored.id))
        assertEquals(newCheckpoint.id, stored.id)
        assertEquals(newStart, stored.startedAt.toEpochMilli())
        assertEquals(newCheckpoint.measuredDurationMs, stored.measuredDurationMs)
    }

    @Test fun failedDeleteAllHidesRecordsAndBlocksDurableTimersUntilSuccessfulRetry() {
        val before = seedFinishedAndPausedSession()
        val oldIds = before.entries.map { it.record.id }.toSet() + requireNotNull(before.active).id
        installOwnedObstruction()

        assertHiddenAndIdle(expectNotice(MothAction.DeleteAllData, R.string.notice_delete_failed))
        assertOwnedObstructionPresent()
        assertHiddenAndIdle(expectNotice(MothAction.StartTimer, R.string.notice_history_unreadable))
        dispatch(MothAction.ResumeTimer)
        dispatch(MothAction.FinishTimer)
        assertHiddenAndIdle(awaitActorBarrier())

        removeOwnedObstruction()
        clearNotice()
        val deleted = actAndAwait(MothAction.DeleteAllData) {
            it.preferences == MothPreferencesUi() && it.sessions.isEmpty() && it.timer.phase == TimerPhase.IDLE
        }
        assertEquals(application.getString(R.string.notice_deleted), deleted.notice)
        assertEquals(HistorySnapshot(), readHistory())
        assertEquals(SavedPreferences(), readPreferences())
        configureAdultFixture()
        dispatch(MothAction.ResumeTimer)
        dispatch(MothAction.FinishTimer)
        assertHiddenAndIdle(awaitActorBarrier())
        startAndObserveOneSecond()
        finishAndAwait(1)
        assertFalse(oldIds.contains(readHistory().entries.single().record.id))
    }

    @Test fun failedUnderThirteenErasePersistsRestrictionAndRejectsAgeLooseningUntilRetry() {
        val before = seedFinishedAndPausedSession()
        val oldIds = before.entries.map { it.record.id }.toSet() + requireNotNull(before.active).id
        installOwnedObstruction()

        val failed = expectNotice(MothAction.SetAgeBand(AgeBand.UNDER_13), R.string.notice_delete_failed)
        assertHiddenAndIdle(failed)
        assertEquals(AgeBand.UNDER_13, failed.preferences.ageBand)
        assertEquals(AgeBand.UNDER_13, readPreferences().ui.ageBand)
        assertEquals(DefaultMothActivities, failed.activities)
        assertOwnedObstructionPresent()
        val refused = expectNotice(MothAction.SetAgeBand(AgeBand.ADULT_18_24), R.string.notice_history_unreadable)
        assertEquals(AgeBand.UNDER_13, refused.preferences.ageBand)
        assertEquals(AgeBand.UNDER_13, readPreferences().ui.ageBand)
        assertHiddenAndIdle(expectNotice(MothAction.ResumeTimer, R.string.notice_unsupported_age))
        assertHiddenAndIdle(expectNotice(MothAction.StartTimer, R.string.notice_unsupported_age))

        removeOwnedObstruction()
        clearNotice()
        dispatch(MothAction.SetAgeBand(AgeBand.UNDER_13))
        val retried = awaitActorBarrier()
        assertHiddenAndIdle(retried)
        assertNull(retried.notice)
        assertEquals(AgeBand.UNDER_13, readPreferences().ui.ageBand)
        assertEquals(HistorySnapshot(), readHistory())
        configureAdultFixture()
        dispatch(MothAction.ResumeTimer)
        dispatch(MothAction.FinishTimer)
        assertHiddenAndIdle(awaitActorBarrier())
        startAndObserveOneSecond()
        finishAndAwait(1)
        assertFalse(oldIds.contains(readHistory().entries.single().record.id))
    }

    @Test fun failedRestrictionWriteAndEraseRetainThePendingHistoryOffIntentOnRetry() {
        seedFinishedAndPausedSession()
        installOwnedObstruction()
        val oldPreferences = readPreferences()
        assertEquals(30, oldPreferences.ui.retentionDays)
        val preferencesFile = File(application.filesDir, "datastore/moth_preferences.preferences_pb")
        val oldPreferenceBytes = preferencesFile.readBytes()
        installOwnedPreferencesObstruction(preferencesFile)

        val failed = recoveryAction(MothAction.SetRetentionDays(0))
        assertRecoveryLocked(failed)
        assertEquals("A failed transaction must preserve the prior durable settings", oldPreferences, readPreferences())
        assertArrayEquals(oldPreferenceBytes, preferencesFile.readBytes())
        assertOwnedObstructionPresent()
        assertOwnedPreferencesObstructionPresent()
        // History.delete may have removed the old encryption key before reporting its .new
        // obstruction. This case never claims old ciphertext/key survived that explicit erase.
        assertRecoveryLocked(recoveryAction(MothAction.SetRetentionDays(30)))
        assertRecoveryLocked(recoveryAction(MothAction.StartTimer))
        assertRecoveryLocked(recoveryAction(MothAction.RetrySettings))
        assertEquals("Retry cannot silently accept the older 30-day policy", oldPreferences, readPreferences())
        assertArrayEquals(oldPreferenceBytes, preferencesFile.readBytes())

        // Recover settings I/O first. The exact pending restriction must be persisted even
        // while history cleanup still fails; the recovery screen must remain in place.
        removeOwnedPreferencesObstruction()
        assertRecoveryLocked(recoveryAction(MothAction.RetrySettings))
        assertEquals(oldPreferences.copy(ui = oldPreferences.ui.copy(retentionDays = 0)), readPreferences())
        assertOwnedObstructionPresent()
        removeOwnedObstruction()
        assertRecoveryLocked(model.state.value)
        clearNotice()
        val recovered = actAndAwait(MothAction.RetrySettings) {
            !it.isLoading && !it.settingsRecoveryRequired && !it.historyUnavailable && it.preferences.retentionDays == 0
        }
        assertHiddenAndIdle(recovered)
        assertEquals(oldPreferences.copy(ui = oldPreferences.ui.copy(retentionDays = 0)), readPreferences())
        assertEquals(HistorySnapshot(), readHistory())

        // A fresh manual timer remains useful with history off; no failed prefix is restored.
        startAndObserveOneSecond()
        actAndAwait(MothAction.PauseTimer) { it.timer.phase == TimerPhase.PAUSED }
        awaitActorBarrier()
        actAndAwait(MothAction.FinishTimer) { it.timer.phase == TimerPhase.IDLE }
        assertHiddenAndIdle(awaitActorBarrier())
        assertEquals(0, readPreferences().ui.retentionDays)
        assertEquals(HistorySnapshot(), readHistory())
    }

    private fun configureAdultFixture() {
        actAndAwait(MothAction.SetAgeBand(AgeBand.ADULT_18_24)) { it.preferences.ageBand == AgeBand.ADULT_18_24 }
        actAndAwait(MothAction.SetReducedMotion(true)) { it.preferences.reducedMotion }
        actAndAwait(MothAction.SetHaptics(false)) { !it.preferences.haptics }
        actAndAwait(MothAction.CompleteOnboarding) { it.preferences.onboardingCompleted }
        awaitActorBarrier()
    }

    private fun seedFinishedAndPausedSession(): HistorySnapshot {
        startAndObserveOneSecond()
        finishAndAwait(1)
        startAndObserveOneSecond()
        actAndAwait(MothAction.PauseTimer) { it.timer.phase == TimerPhase.PAUSED }
        awaitActorBarrier()
        return readHistory().also {
            assertEquals(1, it.entries.size)
            assertEquals(MeasurementKind.MANUAL, requireNotNull(it.active).kind)
            assertTrue(requireNotNull(it.active).measuredDurationMs >= 1_000)
        }
    }

    private fun startAndObserveOneSecond(): MothUiState {
        dispatch(MothAction.StartTimer)
        return awaitState { it.timer.phase == TimerPhase.RUNNING && it.timer.elapsedSeconds >= 1 }
    }

    private fun finishAndAwait(entries: Int): MothUiState {
        actAndAwait(MothAction.FinishTimer) { it.timer.phase == TimerPhase.IDLE && it.sessions.size == entries }
        return awaitActorBarrier()
    }

    private fun installOwnedObstruction() {
        awaitActorBarrier()
        assertTrue("Never obstruct a running checkpoint writer", model.state.value.timer.phase != TimerPhase.RUNNING)
        val directory = File(historyFile.path + ".new")
        assertFalse("Refusing to replace an existing staging path", directory.exists())
        assertTrue("Create only the owned AtomicFile obstruction", directory.mkdir())
        ownedDirectory = directory
        val marker = File(directory, "moth-owned-storage-fault.marker")
        assertTrue("Refusing to replace an existing marker", marker.createNewFile())
        ownedMarker = marker
        marker.writeText(fixtureNonce)
        assertOwnedObstructionPresent()
    }

    private fun assertOwnedObstructionPresent() {
        val directory = requireNotNull(ownedDirectory)
        val marker = requireNotNull(ownedMarker)
        assertTrue(directory.isDirectory)
        assertEquals(setOf(marker.name), requireNotNull(directory.list()).toSet())
        assertEquals(fixtureNonce, marker.readText())
    }

    private fun removeOwnedObstruction() {
        val directory = ownedDirectory ?: return
        assertEquals(File(historyFile.path + ".new").canonicalPath, directory.canonicalPath)
        if (directory.exists()) {
            assertTrue("Refusing to remove a replacement non-directory", directory.isDirectory)
            val marker = ownedMarker
            val permitted = marker?.let { setOf(it.name) } ?: emptySet()
            assertTrue("Refusing to remove unowned obstruction contents", requireNotNull(directory.list()).all { it in permitted })
            if (marker != null && marker.exists()) {
                assertEquals("Refusing to delete a marker owned by another invocation", fixtureNonce, marker.readText())
                assertTrue(marker.delete())
            }
            assertTrue("Remove only the now-empty owned directory", directory.delete())
        }
        ownedMarker = null
        ownedDirectory = null
    }

    private fun installOwnedPreferencesObstruction(preferencesFile: File) {
        // Resolved androidx.datastore:datastore-core-android:1.3.0 FileStorageConnection
        // writeScope uses absolutePath + ".tmp". PreferenceDataStoreFactory selects this
        // FileStorage implementation. A nonempty owned directory rejects FileOutputStream
        // and cannot be removed by its failure cleanup; no chmod or fake store is involved.
        val directory = File(preferencesFile.path + ".tmp")
        assertFalse("Refusing an existing DataStore staging path", directory.exists())
        assertTrue(directory.mkdir())
        ownedPreferencesDirectory = directory
        val marker = File(directory, "moth-owned-preferences-fault.marker")
        assertTrue(marker.createNewFile())
        ownedPreferencesMarker = marker
        marker.writeText(fixtureNonce)
        assertOwnedPreferencesObstructionPresent()
    }

    private fun assertOwnedPreferencesObstructionPresent() {
        val directory = requireNotNull(ownedPreferencesDirectory)
        val marker = requireNotNull(ownedPreferencesMarker)
        assertTrue(directory.isDirectory)
        assertEquals(setOf(marker.name), requireNotNull(directory.list()).toSet())
        assertEquals(fixtureNonce, marker.readText())
    }

    private fun removeOwnedPreferencesObstruction() {
        val directory = ownedPreferencesDirectory ?: return
        assertEquals(File(application.filesDir, "datastore/moth_preferences.preferences_pb.tmp").canonicalPath,
            directory.canonicalPath)
        assertOwnedPreferencesObstructionPresent()
        assertTrue(requireNotNull(ownedPreferencesMarker).delete())
        assertTrue(directory.delete())
        ownedPreferencesMarker = null
        ownedPreferencesDirectory = null
    }

    private fun assertRecoveryLocked(state: MothUiState) {
        assertFalse(state.isLoading)
        assertTrue(state.settingsRecoveryRequired)
        assertTrue(state.historyUnavailable)
        assertHiddenAndIdle(state)
    }

    private fun recoveryAction(action: MothAction): MothUiState {
        // Settings writes are intentionally blocked: use the distinct notice as the actor
        // completion signal instead of the normal haptics-setting barrier.
        clearNotice()
        return actAndAwait(action) { !it.isLoading && it.settingsRecoveryRequired && it.notice != null }
    }

    private fun assertHiddenAndIdle(state: MothUiState) {
        assertTrue("Old session records must not remain visible", state.sessions.isEmpty())
        assertEquals(TimerPhase.IDLE, state.timer.phase)
        assertNull(state.timer.startedAtEpochMillis)
        assertEquals(0L, state.timer.elapsedSeconds)
    }

    private fun expectNotice(action: MothAction, resource: Int): MothUiState {
        clearNotice()
        actAndAwait(action) { it.notice == application.getString(resource) }
        return awaitActorBarrier()
    }

    private fun clearNotice() { actAndAwait(MothAction.DismissNotice) { it.notice == null } }
    private fun dispatch(action: MothAction) = instrumentation.runOnMainSync { model.dispatch(action) }
    private fun actAndAwait(action: MothAction, predicate: (MothUiState) -> Boolean): MothUiState {
        dispatch(action)
        return awaitState(predicate)
    }
    private fun awaitActorBarrier(): MothUiState {
        val target = !model.state.value.preferences.haptics
        return actAndAwait(MothAction.SetHaptics(target)) { it.preferences.haptics == target }
    }
    private fun awaitState(predicate: (MothUiState) -> Boolean): MothUiState = runBlocking {
        withTimeout(30_000) { model.state.first { predicate(it) } }
    }
    private fun readHistory(): HistorySnapshot = runBlocking { historyReader.read() }
    private fun readPreferences(): SavedPreferences = runBlocking { preferencesReader.read() }
}
