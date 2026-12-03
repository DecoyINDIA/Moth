package com.moth.app

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moth.app.data.EncryptedHistory
import com.moth.app.data.HistoryEntry
import com.moth.app.data.HistorySnapshot
import com.moth.app.data.PreferencesRepository
import com.moth.app.data.SavedPreferences
import com.moth.app.ui.AgeBand
import com.moth.app.ui.DefaultMothActivities
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothPreferencesUi
import com.moth.app.ui.MothUiState
import com.moth.app.ui.OverlayEdge
import com.moth.core.MeasurementKind
import com.moth.core.SessionRecord
import java.time.Instant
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
 * All durable reads happen after a serialized actor barrier. Generated history is written through
 * the real encrypted store behind the model. These cases cover delete failure and restriction retries. They do not claim coverage of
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
            initial.preferences == MothPreferencesUi())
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
                    !it.settingsRecoveryRequired && it.preferences == MothPreferencesUi()
                }
                assertEquals(HistorySnapshot(), readHistory())
                assertEquals(SavedPreferences(), readPreferences())
            }
        } finally {
            if (this::scenario.isInitialized) scenario.close()
        }
    }

    @Test fun failedDeleteAllReportsFailureAndErasesOnSuccessfulRetry() {
        val before = seedGeneratedHistory()
        installOwnedObstruction()

        expectNotice(MothAction.DeleteAllData, R.string.notice_delete_failed)
        assertOwnedObstructionPresent()
        assertTrue("A failed delete leaves history closed", model.state.value.historyUnavailable)

        removeOwnedObstruction()
        clearNotice()
        val deleted = actAndAwait(MothAction.DeleteAllData) { it.preferences == MothPreferencesUi() && it.notice != null }
        assertEquals(application.getString(R.string.notice_deleted), deleted.notice)
        assertFalse(deleted.historyUnavailable)
        assertEquals(HistorySnapshot(), readHistory())
        assertEquals(SavedPreferences(), readPreferences())
        assertFalse(readHistory().entries.any { entry -> before.entries.any { it.record.id == entry.record.id } })
        configureAdultFixture()
    }

    @Test fun failedUnderThirteenErasePersistsRestrictionAndRejectsAgeLooseningUntilRetry() {
        seedGeneratedHistory()
        installOwnedObstruction()

        val failed = expectNotice(MothAction.SetAgeBand(AgeBand.UNDER_13), R.string.notice_delete_failed)
        assertEquals(AgeBand.UNDER_13, failed.preferences.ageBand)
        assertEquals(AgeBand.UNDER_13, readPreferences().ui.ageBand)
        assertEquals(DefaultMothActivities, readPreferences().activities)
        assertOwnedObstructionPresent()
        val refused = expectNotice(MothAction.SetAgeBand(AgeBand.ADULT_18_24), R.string.notice_history_unreadable)
        assertEquals(AgeBand.UNDER_13, refused.preferences.ageBand)
        assertEquals(AgeBand.UNDER_13, readPreferences().ui.ageBand)
        expectNotice(MothAction.SetOverlayEdge(OverlayEdge.LEFT), R.string.notice_unsupported_age)

        removeOwnedObstruction()
        clearNotice()
        dispatch(MothAction.SetAgeBand(AgeBand.UNDER_13))
        val retried = awaitActorBarrier()
        assertNull(retried.notice)
        assertEquals(AgeBand.UNDER_13, readPreferences().ui.ageBand)
        assertEquals(HistorySnapshot(), readHistory())
        configureAdultFixture()
        assertEquals(HistorySnapshot(), readHistory())
    }

    private fun configureAdultFixture() {
        actAndAwait(MothAction.SetAgeBand(AgeBand.ADULT_18_24)) { it.preferences.ageBand == AgeBand.ADULT_18_24 }
        actAndAwait(MothAction.SetReducedMotion(true)) { it.preferences.reducedMotion }
        actAndAwait(MothAction.SetHaptics(false)) { !it.preferences.haptics }
        actAndAwait(MothAction.CompleteOnboarding) { it.preferences.onboardingCompleted }
        awaitActorBarrier()
    }

    /** Generated encrypted history, as an earlier build or a measured session would leave it. */
    private fun seedGeneratedHistory(): HistorySnapshot {
        awaitActorBarrier()
        val end = System.currentTimeMillis() - 60_000L
        val snapshot = HistorySnapshot(entries = listOf(HistoryEntry(SessionRecord(
            id = "moth-storage-fault-$fixtureNonce", kind = MeasurementKind.MANUAL, startedAt = Instant.ofEpochMilli(end - 2_000L),
            endedAt = Instant.ofEpochMilli(end), measuredDurationMs = 2_000L,
        ))))
        runBlocking { historyReader.write(snapshot) }
        return readHistory().also { assertEquals(snapshot, it) }
    }

    private fun installOwnedObstruction() {
        awaitActorBarrier()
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
