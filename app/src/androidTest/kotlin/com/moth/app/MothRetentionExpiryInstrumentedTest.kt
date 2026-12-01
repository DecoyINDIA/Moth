package com.moth.app

import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moth.app.data.EncryptedHistory
import com.moth.app.data.HistoryEntry
import com.moth.app.data.HistorySnapshot
import com.moth.app.data.PreferencesRepository
import com.moth.app.data.SavedPreferences
import com.moth.app.ui.AgeBand
import com.moth.app.ui.MetricKind
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothPreferencesUi
import com.moth.app.ui.MothUiState
import com.moth.app.ui.TimerPhase
import com.moth.core.MeasurementKind
import com.moth.core.SessionRecord
import java.io.File
import java.time.Instant
import kotlin.math.abs
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Explicit invocation only; exclude this class from the regular instrumentation selection.
 * Required arguments: mothRetentionExpiryRun=natural-prune-failure,
 * mothRetentionExpiryNonce=<fresh 32..64 lowercase hex>, mothSourceSha=<40 lowercase hex>.
 * The host must force-stop the target, confirm no PID, then launch only this method. APK hashes
 * belong in host evidence; the source-SHA argument alone cannot attest their origin.
 *
 * Before the lazy Application owner exists, an otherwise empty debug sandbox receives two
 * GENERATED MANUAL aggregate fixtures. Their historical timestamps and durations are test data,
 * not actual user measurements. Production correctly rejects the SYNTHETIC kind in personal
 * history; this test does not weaken that rule or ship its seeding code in the consumer APK.
 *
 * One record expires 20 seconds after seeding under the real seven-day retention rule. Both must
 * be visible before that boundary. The same stopped Activity, Application, controller and process
 * then survive the actual clock boundary, and a real resume triggers pruning with a nonce-owned
 * nonempty AtomicFile .new obstruction. No clock, lifecycle owner or production I/O is replaced.
 *
 * A missed initial fixture window is a failed test precondition, not evidence of a pruning defect.
 * Success explicitly deletes all generated history and settings. On failure, remaining generated
 * data stays in the disposable sandbox for inspection; only owned temporary files are removed.
 * This does not simulate abrupt process death during I/O.
 */
@RunWith(AndroidJUnit4::class)
class MothRetentionExpiryInstrumentedTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val application get() = instrumentation.targetContext.applicationContext as MothApplication
    private val history by lazy { EncryptedHistory(application) }
    private val preferences by lazy { PreferencesRepository(application) }
    private val historyFile get() = File(application.noBackupFilesDir, "moth-history.bin")
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var model: MothViewModel
    private var ownedObstruction: File? = null
    private var ownedMarker: File? = null
    private var markerToken: String? = null
    private var ownedOutputDirectory: File? = null
    private var ownedOutput: File? = null

    @Test fun failedNaturalPruneHidesOnlyExpiredHistoryAndLocksUntilExplicitCleanup() {
        val request = request()
        val originalProcess = ProcessIdentity.current()
        // No Activity or lazy controller has been requested in this invocation.
        assertFalse("Refusing an existing AtomicFile staging path", File(historyFile.path + ".new").exists())
        assertFalse("Refusing an existing AtomicFile backup", File(historyFile.path + ".bak").exists())
        assertTrue("Refusing existing saved settings", readPreferences() == SavedPreferences())
        assertTrue("Refusing existing saved history", readHistory() == HistorySnapshot())
        val seedPreferences = SavedPreferences(ui = MothPreferencesUi(
            onboardingCompleted = true, ageBand = AgeBand.ADULT_18_24,
            retentionDays = 7, reducedMotion = true, haptics = false,
        ))
        runBlocking { preferences.write(seedPreferences) }
        val anchorWallMs = System.currentTimeMillis()
        val anchorElapsedMs = SystemClock.elapsedRealtime()
        val expiryWallMs = anchorWallMs + 20_000L
        val expiredFixture = generatedManualFixture("moth-test-expiry-${request.nonce.take(32)}",
            expiryWallMs - 7L * 86_400_000L)
        val retainedFixture = generatedManualFixture("moth-test-retained-${request.nonce.take(32)}", anchorWallMs - 1_000L)
        val seeded = HistorySnapshot(entries = listOf(HistoryEntry(expiredFixture), HistoryEntry(retainedFixture)))
        runBlocking { history.write(seeded) }
        var initiallyVisibleWallMs = 0L
        var resumedAfterExpiryWallMs = 0L

        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            scenario.onActivity {
                assertSame(application, it.application)
                model = (it.application as MothApplication).model
                assertSame(model, application.observationOwner)
            }
            val loaded = awaitState { !it.isLoading }
            initiallyVisibleWallMs = System.currentTimeMillis()
            assertTrue("Fixture precondition failed: initial launch missed the 20-second retention window",
                initiallyVisibleWallMs < expiryWallMs)
            assertEquals(seedPreferences.ui, loaded.preferences)
            assertEquals(setOf(expiredFixture.id, retainedFixture.id), loaded.sessions.map { it.id }.toSet())
            assertEquals(2, loaded.sessions.size)
            assertTrue(loaded.sessions.all { it.metric == MetricKind.MANUAL_TIME && it.feed == null && it.itemCount == null })
            assertEquals(TimerPhase.IDLE, loaded.timer.phase)
            awaitActorBarrier()
            scenario.moveToState(Lifecycle.State.CREATED)
            awaitActorBarrier()
            assertEquals("The initially retained fixture must survive startup", seeded, readHistory())
            val priorCiphertext = historyFile.readBytes()
            installOwnedObstruction(request)
            val exportTarget = createOwnedExportSentinel(request)
            val exportSentinel = exportTarget.readBytes()
            assertTrue("Fixture precondition failed: setup missed the retention window",
                System.currentTimeMillis() < expiryWallMs)

            waitPastRealBoundary(expiryWallMs, anchorWallMs, anchorElapsedMs)
            assertEquals(originalProcess, ProcessIdentity.current())
            assertEquals("No foreground prune has yet run", setOf(expiredFixture.id, retainedFixture.id),
                model.state.value.sessions.map { it.id }.toSet())
            resumedAfterExpiryWallMs = System.currentTimeMillis()
            assertTrue(resumedAfterExpiryWallMs > expiryWallMs)
            val failed = observeWhile({ scenario.moveToState(Lifecycle.State.RESUMED) }) {
                it.notice == application.getString(R.string.notice_save_failed)
            }
            scenario.onActivity {
                assertSame(application, it.application)
                assertSame("Natural expiry must run in the original controller", model, (it.application as MothApplication).model)
            }
            assertEquals(originalProcess, ProcessIdentity.current())
            assertOnlyRetainedFixture(failed, retainedFixture)
            assertOnlyRetainedFixture(awaitActorBarrier(), retainedFixture)
            assertArrayEquals("Failed pruning must preserve the previous authenticated ciphertext", priorCiphertext, historyFile.readBytes())
            assertEquals(seeded, readHistory())
            assertOwnedObstruction()

            assertOnlyRetainedFixture(expectNotice(MothAction.SetRetentionDays(30), R.string.notice_history_unreadable), retainedFixture)
            assertEquals(7, readPreferences().ui.retentionDays)
            assertOnlyRetainedFixture(expectNotice(MothAction.StartTimer, R.string.notice_history_unreadable), retainedFixture)
            dispatch(MothAction.ResumeTimer)
            dispatch(MothAction.FinishTimer)
            assertOnlyRetainedFixture(awaitActorBarrier(), retainedFixture)
            clearNoticeAndDrain()
            instrumentation.runOnMainSync { model.exportTo(Uri.fromFile(exportTarget)) }
            val deniedExport = awaitActorBarrier()
            assertFalse(deniedExport.exportBusy)
            assertEquals("A refused export must explain why history is closed",
                application.getString(R.string.notice_history_unreadable), deniedExport.notice)
            assertArrayEquals("Locked history must not overwrite the selected output", exportSentinel, exportTarget.readBytes())
            assertArrayEquals(priorCiphertext, historyFile.readBytes())
            assertEquals("Neither blocked actions nor export may resurrect expired records or add a new completed record", seeded, readHistory())

            removeOwnedObstruction()
            // Restoring storage alone cannot silently loosen a failed privacy restriction.
            assertOnlyRetainedFixture(expectNotice(MothAction.SetRetentionDays(30), R.string.notice_history_unreadable), retainedFixture)
            assertEquals(7, readPreferences().ui.retentionDays)
            assertTrue("Refusing cleanup of records outside the exact owned fixture", readHistory() == seeded)
            assertTrue("Refusing cleanup of settings outside the owned fixture",
                readPreferences() == seedPreferences.copy(ui = seedPreferences.ui.copy(haptics = model.state.value.preferences.haptics)))
            deleteAllAndVerify()

            // Prove explicit cleanup reopens durable timing without restoring the expired prefix.
            actAndAwait(MothAction.SetAgeBand(AgeBand.ADULT_18_24)) { it.preferences.ageBand == AgeBand.ADULT_18_24 }
            actAndAwait(MothAction.SetReducedMotion(true)) { it.preferences.reducedMotion }
            actAndAwait(MothAction.SetHaptics(false)) { !it.preferences.haptics }
            actAndAwait(MothAction.CompleteOnboarding) { it.preferences.onboardingCompleted }
            val newTimer = actAndAwait(MothAction.StartTimer) { it.timer.phase == TimerPhase.RUNNING && it.timer.elapsedSeconds >= 1 }
            actAndAwait(MothAction.PauseTimer) { it.timer.phase == TimerPhase.PAUSED }
            awaitActorBarrier()
            val checkpoint = requireNotNull(readHistory().active)
            assertEquals(MeasurementKind.MANUAL, checkpoint.kind)
            assertEquals(requireNotNull(newTimer.timer.startedAtEpochMillis), checkpoint.startedAt.toEpochMilli())
            assertTrue(checkpoint.measuredDurationMs >= 1_000L)
            assertFalse(checkpoint.id in setOf(expiredFixture.id, retainedFixture.id))
            actAndAwait(MothAction.FinishTimer) { it.timer.phase == TimerPhase.IDLE && it.sessions.size == 1 }
            awaitActorBarrier()
            val finished = readHistory()
            assertNull(finished.active)
            assertNull(finished.observedActive)
            assertEquals(checkpoint.id, finished.entries.single().record.id)
            assertEquals(checkpoint.measuredDurationMs, finished.entries.single().record.measuredDurationMs)
            assertTrue("Refusing cleanup of records outside the new owned timer", readHistory() == finished)
            deleteAllAndVerify()
            assertEquals(originalProcess, ProcessIdentity.current())
        } finally {
            try { removeOwnedObstruction() }
            finally {
                try { removeOwnedExportOutput() }
                finally { if (this::scenario.isInitialized) scenario.close() }
            }
        }
        instrumentation.sendStatus(0, Bundle().apply {
            putString("moth_retention_expiry_result", "PASS")
            putString("moth_retention_expiry_nonce", request.nonce)
            putString("moth_source_sha", request.sourceSha)
            putInt("moth_process_pid", originalProcess.pid)
            putLong("moth_process_started_elapsed_ms", originalProcess.startedElapsedMs)
            putLong("moth_fixture_initially_visible_wall_ms", initiallyVisibleWallMs)
            putLong("moth_fixture_expiry_wall_ms", expiryWallMs)
            putLong("moth_foreground_prune_trigger_wall_ms", resumedAfterExpiryWallMs)
            putString("moth_generated_expired_id", expiredFixture.id)
            putString("moth_generated_retained_id", retainedFixture.id)
            putBoolean("moth_generated_fixture_only", true)
            putBoolean("moth_final_storage_empty", true)
        })
    }

    private fun request(): Request {
        assertTrue("Retention expiry requires a debug test installation", BuildConfig.DEBUG)
        assertFalse("Retention expiry requires the offline local flavor", BuildConfig.SYNTHETIC_LAB)
        assertEquals("com.moth.app.debug", application.packageName)
        val args = InstrumentationRegistry.getArguments()
        assertEquals("Select only this explicit retention test", "natural-prune-failure", args.getString("mothRetentionExpiryRun"))
        val nonce = requireNotNull(args.getString("mothRetentionExpiryNonce")) { "Missing fresh owned-fixture nonce" }
        val sourceSha = requireNotNull(args.getString("mothSourceSha")) { "Missing host source revision" }
        require(nonce.matches(Regex("[0-9a-f]{32,64}"))) { "Expected a fresh hexadecimal fixture nonce" }
        require(sourceSha.matches(Regex("[0-9a-f]{40}"))) { "Expected the full Git source SHA" }
        return Request(nonce, sourceSha)
    }

    private fun generatedManualFixture(id: String, endedAtEpochMs: Long) = SessionRecord(
        id = id, kind = MeasurementKind.MANUAL,
        startedAt = Instant.ofEpochMilli(endedAtEpochMs - 2_000L), endedAt = Instant.ofEpochMilli(endedAtEpochMs),
        measuredDurationMs = 2_000L,
    )

    private fun waitPastRealBoundary(expiryWallMs: Long, anchorWallMs: Long, anchorElapsedMs: Long) = runBlocking {
        withTimeout(30_000L) {
            while (System.currentTimeMillis() <= expiryWallMs + 100L) {
                delay((expiryWallMs + 101L - System.currentTimeMillis()).coerceIn(1L, 100L))
            }
        }
        val wallDelta = System.currentTimeMillis() - anchorWallMs
        val elapsedDelta = SystemClock.elapsedRealtime() - anchorElapsedMs
        assertTrue("Fixture precondition failed: wall and monotonic time diverged during the expiry boundary",
            abs(wallDelta - elapsedDelta) <= 2_000L)
        assertTrue("The test must actually wait for the seeded boundary", elapsedDelta >= 18_000L)
    }

    private fun assertOnlyRetainedFixture(state: MothUiState, record: SessionRecord) {
        assertEquals(listOf(record.id), state.sessions.map { it.id })
        assertEquals(MetricKind.MANUAL_TIME, state.sessions.single().metric)
        assertEquals(record.measuredDurationMs / 1_000L, state.sessions.single().durationSeconds)
        assertEquals(TimerPhase.IDLE, state.timer.phase)
        assertNull(state.timer.startedAtEpochMillis)
        assertEquals(0L, state.timer.elapsedSeconds)
        assertEquals(7, state.preferences.retentionDays)
    }

    private fun installOwnedObstruction(request: Request) {
        assertEquals(TimerPhase.IDLE, awaitActorBarrier().timer.phase)
        val directory = File(historyFile.path + ".new")
        assertFalse("Refusing an existing staging path", directory.exists())
        assertTrue(directory.mkdir())
        ownedObstruction = directory
        val marker = File(directory, "moth-retention-expiry.marker")
        assertTrue(marker.createNewFile())
        ownedMarker = marker
        markerToken = request.nonce + ":" + request.sourceSha
        marker.writeText(requireNotNull(markerToken))
        assertOwnedObstruction()
    }

    private fun assertOwnedObstruction() {
        val directory = requireNotNull(ownedObstruction)
        val marker = requireNotNull(ownedMarker)
        assertTrue(directory.isDirectory)
        assertEquals(setOf(marker.name), requireNotNull(directory.list()).toSet())
        assertEquals(markerToken, marker.readText())
    }

    private fun removeOwnedObstruction() {
        val directory = ownedObstruction ?: return
        assertEquals(File(historyFile.path + ".new").canonicalPath, directory.canonicalPath)
        if (directory.exists()) {
            assertTrue("Refusing to remove a replacement staging file", directory.isDirectory)
            val marker = ownedMarker
            val permitted = marker?.let { setOf(it.name) } ?: emptySet()
            assertTrue("Refusing unowned staging contents", requireNotNull(directory.list()).all { it in permitted })
            if (marker != null && marker.exists()) {
                assertEquals("Refusing a marker from another invocation", markerToken, marker.readText())
                assertTrue(marker.delete())
            }
            assertTrue(directory.delete())
        }
        ownedMarker = null
        ownedObstruction = null
        markerToken = null
    }

    private fun createOwnedExportSentinel(request: Request): File {
        val directory = File(application.cacheDir, "moth-retention-expiry-${request.nonce}")
        assertTrue("Refusing an existing output directory", directory.mkdir())
        ownedOutputDirectory = directory
        val output = File(directory, "blocked-export.json")
        assertTrue(output.createNewFile())
        ownedOutput = output
        output.writeText("MOTH TEST OUTPUT SENTINEL ${request.nonce}")
        return output
    }

    private fun removeOwnedExportOutput() {
        val directory = ownedOutputDirectory ?: return
        assertEquals(application.cacheDir.canonicalFile, directory.canonicalFile.parentFile)
        val output = ownedOutput
        val permitted = output?.let { setOf(it.name) } ?: emptySet()
        assertTrue("Refusing unowned export output", requireNotNull(directory.list()).all { it in permitted })
        if (output != null && output.exists()) assertTrue(output.delete())
        assertTrue(directory.delete())
        ownedOutput = null
        ownedOutputDirectory = null
    }

    private fun deleteAllAndVerify() {
        actAndAwait(MothAction.DeleteAllData) {
            it.preferences == MothPreferencesUi() && it.sessions.isEmpty() && it.timer.phase == TimerPhase.IDLE &&
                it.notice == application.getString(R.string.notice_deleted)
        }
        assertEquals(HistorySnapshot(), readHistory())
        assertEquals(SavedPreferences(), readPreferences())
    }

    private fun expectNotice(action: MothAction, resource: Int): MothUiState {
        clearNoticeAndDrain()
        val observed = actAndAwait(action) { it.notice == application.getString(resource) }
        awaitActorBarrier()
        return observed
    }

    private fun clearNoticeAndDrain() {
        dispatch(MothAction.DismissNotice)
        assertNull(awaitActorBarrier().notice)
    }

    private fun dispatch(action: MothAction) = instrumentation.runOnMainSync { model.dispatch(action) }
    private fun actAndAwait(action: MothAction, predicate: (MothUiState) -> Boolean): MothUiState =
        observeWhile({ dispatch(action) }, predicate)

    // Subscribe before a lifecycle/action call, on a separate dispatcher, so a resumed Snackbar
    // cannot dismiss a brief notice before ActivityScenario hands control back to this test.
    private fun observeWhile(action: () -> Unit, predicate: (MothUiState) -> Boolean): MothUiState = runBlocking {
        val observed = async(Dispatchers.Default, start = CoroutineStart.UNDISPATCHED) {
            withTimeout(30_000L) { model.state.first { predicate(it) } }
        }
        action()
        observed.await()
    }

    private fun awaitActorBarrier(): MothUiState {
        val target = !model.state.value.preferences.haptics
        return actAndAwait(MothAction.SetHaptics(target)) { it.preferences.haptics == target }
    }
    private fun awaitState(predicate: (MothUiState) -> Boolean): MothUiState = runBlocking {
        withTimeout(30_000L) { model.state.first { predicate(it) } }
    }
    private fun readHistory(): HistorySnapshot = runBlocking { history.read() }
    private fun readPreferences(): SavedPreferences = runBlocking { preferences.read() }
    private data class Request(val nonce: String, val sourceSha: String)
    private data class ProcessIdentity(val pid: Int, val startedElapsedMs: Long) {
        companion object { fun current() = ProcessIdentity(Process.myPid(), Process.getStartElapsedRealtime()) }
    }
}
