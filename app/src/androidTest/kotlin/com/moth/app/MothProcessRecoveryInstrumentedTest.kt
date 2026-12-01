package com.moth.app

import android.os.Bundle
import android.os.Process
import android.os.SystemClock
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
import com.moth.app.ui.MetricKind
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothPreferencesUi
import com.moth.app.ui.MothUiState
import com.moth.app.ui.TimerPhase
import com.moth.core.MeasurementKind
import com.moth.core.SessionEndReason
import com.moth.core.SessionRecord
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Three separately selected instrumentation invocations, never part of the ordinary suite.
 * Required arguments: mothRecoveryPhase=prepare|recover|verify, mothRecoveryNonce=<32..64 hex>,
 * mothSourceSha=<40 hex>. A host must stop the target process and confirm its absence between
 * phases, retain the same AVD, and allow at least one second between each marker and next phase.
 *
 * Only a generated, durably paused manual checkpoint is recovered. This is real process
 * replacement, not Activity recreation, abrupt death during I/O, or an OEM-kill simulation.
 * Assertions cover durable records and session presentation; cold-launch Snackbar timing
 * is not tested because the UI may dismiss a notice before ActivityScenario.launch returns.
 * Failure leaves its test state for inspection in the disposable AVD; only the verified final
 * phase deletes the strictly matched owned fixture. No production lifecycle hooks are used.
 */
@RunWith(AndroidJUnit4::class)
class MothProcessRecoveryInstrumentedTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val application get() = instrumentation.targetContext.applicationContext as MothApplication
    private val markerFile get() = File(application.noBackupFilesDir, "moth-test-process-recovery.json")

    @Test fun prepareDurableManualCheckpoint() {
        val request = request("prepare")
        assertFalse("Refusing an existing recovery marker", markerFile.exists())
        // The Application's model is lazy. Check for unowned data before launching its Activity
        // or accessing that owner, so startup recovery cannot mutate an unrelated installation.
        assertTrue("Refusing existing persisted history", readHistory() == HistorySnapshot())
        assertTrue("Refusing existing persisted settings", readPreferences() == SavedPreferences())
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        val model = modelFor(scenario)
        lateinit var checkpoint: SessionRecord
        try {
            val initial = awaitState(model) { !it.isLoading }
            assertTrue("Refusing a nonempty in-memory owner",
                initial.preferences == MothPreferencesUi() && initial.activities == DefaultMothActivities &&
                    initial.sessions.isEmpty() && initial.timer.phase == TimerPhase.IDLE)
            actAndAwait(model, MothAction.SetAgeBand(AgeBand.ADULT_18_24)) {
                it.preferences.ageBand == AgeBand.ADULT_18_24
            }
            actAndAwait(model, MothAction.SetReducedMotion(true)) { it.preferences.reducedMotion }
            actAndAwait(model, MothAction.SetHaptics(false)) { !it.preferences.haptics }
            actAndAwait(model, MothAction.CompleteOnboarding) { it.preferences.onboardingCompleted }
            dispatch(model, MothAction.StartTimer)
            awaitState(model) { it.timer.phase == TimerPhase.RUNNING && it.timer.elapsedSeconds >= 1 }
            actAndAwait(model, MothAction.PauseTimer) { it.timer.phase == TimerPhase.PAUSED }
            awaitActorBarrier(model)
            val saved = readHistory()
            assertTrue(saved.entries.isEmpty())
            assertNull(saved.observedActive)
            checkpoint = requireNotNull(saved.active)
            assertManualPrefix(checkpoint)
        } finally {
            scenario.close()
        }
        val drained = awaitActorBarrier(model)
        assertEquals(TimerPhase.PAUSED, drained.timer.phase)
        assertEquals(HistorySnapshot(active = checkpoint), readHistory())
        val marker = Marker(request.nonce, request.sourceSha, "PREPARED", checkpoint,
            ProcessIdentity.current(), null, SystemClock.elapsedRealtime(), drained.preferences.haptics)
        assertEquals(expectedPreferences(marker), readPreferences())
        writeMarker(marker, create = true)
        reportPhase("PREPARED", marker)
    }

    @Test fun recoverCheckpointInNewProcess() {
        val request = request("recover")
        val marker = readOwnedMarker(request, "PREPARED")
        assertReplacementAfterGap(marker.preparedProcess, marker.updatedElapsedMs)
        // No model has been accessed in this invocation. These reads cannot race its writer.
        assertOwnedStorage(marker, recovered = false)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        val model = modelFor(scenario)
        try {
            val loaded = awaitState(model) { !it.isLoading }
            assertRecoveredPresentation(loaded, marker.checkpoint)
            awaitActorBarrier(model)
            assertEquals(recoveredHistory(marker), readHistory())
        } finally {
            scenario.close()
        }
        val drained = awaitActorBarrier(model)
        assertRecoveredPresentation(drained, marker.checkpoint)
        assertEquals("The restart gap must not be added to the durable prefix",
            recoveredHistory(marker), readHistory())
        val recovered = marker.copy(stage = "RECOVERED", recoveredProcess = ProcessIdentity.current(),
            updatedElapsedMs = SystemClock.elapsedRealtime(), haptics = drained.preferences.haptics)
        assertEquals(expectedPreferences(recovered), readPreferences())
        writeMarker(recovered, create = false)
        reportPhase("RECOVERED", recovered)
    }

    @Test fun verifyIdempotenceAndCleanOwnedFixture() {
        val request = request("verify")
        val marker = readOwnedMarker(request, "RECOVERED")
        assertReplacementAfterGap(requireNotNull(marker.recoveredProcess), marker.updatedElapsedMs)
        assertNotEquals(marker.preparedProcess, ProcessIdentity.current())
        assertOwnedStorage(marker, recovered = true)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        val model = modelFor(scenario)
        try {
            val loaded = awaitState(model) { !it.isLoading }
            assertRecoveredPresentation(loaded, marker.checkpoint)
            awaitActorBarrier(model)
            assertEquals("A second process must not duplicate or extend the recovered session",
                recoveredHistory(marker), readHistory())

            // Only this nonce/revision's exact generated record and preferences passed the
            // ownership guard above. Delete's success state follows both durable erasures.
            actAndAwait(model, MothAction.SetHaptics(false)) { !it.preferences.haptics }
            actAndAwait(model, MothAction.DeleteAllData) {
                it.preferences == MothPreferencesUi() && it.sessions.isEmpty() &&
                    it.timer.phase == TimerPhase.IDLE && it.notice == application.getString(R.string.notice_deleted)
            }
            assertEquals(HistorySnapshot(), readHistory())
            assertEquals(SavedPreferences(), readPreferences())
            // Recheck ownership before deleting a marker, even in this isolated test process.
            assertEquals(marker, readOwnedMarker(request, "RECOVERED"))
            assertTrue("Remove only the matched test marker", markerFile.delete())
            reportPhase("CLEANED", marker)
        } finally {
            scenario.close()
        }
    }

    private fun request(expectedPhase: String): Request {
        assertTrue("Recovery phases require a debug test installation", BuildConfig.DEBUG)
        assertFalse("Recovery phases require the offline local flavor", BuildConfig.SYNTHETIC_LAB)
        assertEquals(BuildConfig.APPLICATION_ID, application.packageName)
        val arguments = InstrumentationRegistry.getArguments()
        assertEquals("Select exactly one recovery method with its matching phase argument",
            expectedPhase, arguments.getString("mothRecoveryPhase"))
        val nonce = requireNotNull(arguments.getString("mothRecoveryNonce")) { "Missing owned-fixture nonce" }
        val sourceSha = requireNotNull(arguments.getString("mothSourceSha")) { "Missing host source revision" }
        require(nonce.matches(Regex("[0-9a-f]{32,64}"))) { "Expected a fresh hexadecimal fixture nonce" }
        require(sourceSha.matches(Regex("[0-9a-f]{40}"))) { "Expected the full Git source SHA" }
        // The host also records tested APK hashes; an argument alone cannot attest artifact origin.
        return Request(nonce, sourceSha)
    }

    private fun assertOwnedStorage(marker: Marker, recovered: Boolean) {
        val expected = if (recovered) recoveredHistory(marker) else HistorySnapshot(active = marker.checkpoint)
        // Do not print any unexpected records or settings when refusing an unowned sandbox.
        assertTrue("Refusing records that do not exactly match the owned phase fixture", readHistory() == expected)
        assertTrue("Refusing settings that do not exactly match the owned phase fixture",
            readPreferences() == expectedPreferences(marker))
    }

    private fun assertReplacementAfterGap(previous: ProcessIdentity, markerElapsedMs: Long) {
        val current = ProcessIdentity.current()
        assertNotEquals("A new instrumentation invocation must run in a replacement process", previous, current)
        assertTrue("The replacement process must start after the previous process on this AVD",
            current.startedElapsedMs > previous.startedElapsedMs)
        assertTrue("The host must leave at least one second of unobserved gap between phases",
            SystemClock.elapsedRealtime() - markerElapsedMs >= 1_000L)
    }

    private fun assertManualPrefix(record: SessionRecord) {
        assertEquals(MeasurementKind.MANUAL, record.kind)
        assertEquals(SessionEndReason.PROCESS_INTERRUPTED, record.endReason)
        assertTrue(record.measuredDurationMs > 0)
        assertEquals(0L, record.unknownDurationMs)
        assertNull(record.feed)
        assertNull(record.exposureCount)
        assertNull(record.detectorVersion)
        assertFalse(record.countComplete)
    }

    private fun assertRecoveredPresentation(state: MothUiState, record: SessionRecord) {
        assertEquals(TimerPhase.IDLE, state.timer.phase)
        val session = state.sessions.single()
        assertEquals(record.id, session.id)
        assertEquals(MetricKind.MANUAL_TIME, session.metric)
        assertTrue(session.interrupted)
        assertEquals(record.startedAt.toEpochMilli(), session.startedAtEpochMillis)
        assertEquals(record.measuredDurationMs / 1_000, session.durationSeconds)
        assertNull(session.feed)
        assertNull(session.itemCount)
    }

    private fun recoveredHistory(marker: Marker) = HistorySnapshot(entries = listOf(HistoryEntry(marker.checkpoint)))

    private fun expectedPreferences(marker: Marker) = SavedPreferences(ui = MothPreferencesUi(
        onboardingCompleted = true, ageBand = AgeBand.ADULT_18_24, reducedMotion = true, haptics = marker.haptics,
    ))

    private fun modelFor(scenario: ActivityScenario<MainActivity>): MothViewModel {
        var model: MothViewModel? = null
        scenario.onActivity {
            val owner = it.application as MothApplication
            assertSame(application, owner)
            model = owner.model
            assertSame(model, owner.observationOwner)
        }
        return requireNotNull(model)
    }

    private fun dispatch(model: MothViewModel, action: MothAction) =
        instrumentation.runOnMainSync { model.dispatch(action) }

    private fun actAndAwait(model: MothViewModel, action: MothAction,
        predicate: (MothUiState) -> Boolean): MothUiState {
        dispatch(model, action)
        return awaitState(model, predicate)
    }

    private fun awaitActorBarrier(model: MothViewModel): MothUiState {
        val target = !model.state.value.preferences.haptics
        return actAndAwait(model, MothAction.SetHaptics(target)) { it.preferences.haptics == target }
    }

    private fun awaitState(model: MothViewModel, predicate: (MothUiState) -> Boolean): MothUiState = runBlocking {
        withTimeout(30_000) { model.state.first { predicate(it) } }
    }

    private fun readHistory(): HistorySnapshot = runBlocking { EncryptedHistory(application).read() }
    private fun readPreferences(): SavedPreferences = runBlocking { PreferencesRepository(application).read() }

    private fun readOwnedMarker(request: Request, expectedStage: String): Marker {
        assertTrue("The prior successful phase must leave its owned marker", markerFile.isFile)
        assertTrue("Unexpected recovery marker size", markerFile.length() in 1L..16_384L)
        val json = JSONObject(markerFile.readText(Charsets.UTF_8))
        assertEquals(1, json.getInt("schema"))
        assertEquals(application.packageName, json.getString("package"))
        assertTrue("Refusing a marker from another fixture nonce", request.nonce == json.getString("nonce"))
        assertTrue("Refusing a marker from another source revision", request.sourceSha == json.getString("source_sha"))
        assertEquals(expectedStage, json.getString("stage"))
        val record = json.getJSONObject("checkpoint")
        assertEquals(MeasurementKind.MANUAL.name, record.getString("metric"))
        val id = record.getString("id")
        assertEquals(id, UUID.fromString(id).toString())
        val checkpoint = SessionRecord(id, MeasurementKind.MANUAL,
            Instant.ofEpochMilli(record.getLong("started_ms")), Instant.ofEpochMilli(record.getLong("ended_ms")),
            record.getLong("measured_ms"), endReason = SessionEndReason.PROCESS_INTERRUPTED)
        assertManualPrefix(checkpoint)
        val prepared = ProcessIdentity.fromJson(json.getJSONObject("prepared_process"))
        val recovered = if (json.isNull("recovered_process")) null else
            ProcessIdentity.fromJson(json.getJSONObject("recovered_process"))
        assertEquals(expectedStage == "RECOVERED", recovered != null)
        val updatedElapsedMs = json.getLong("updated_elapsed_ms")
        assertTrue(updatedElapsedMs >= (recovered ?: prepared).startedElapsedMs)
        return Marker(request.nonce, request.sourceSha, expectedStage, checkpoint, prepared, recovered,
            updatedElapsedMs, json.getBoolean("haptics"))
    }

    private fun writeMarker(marker: Marker, create: Boolean) {
        if (create) assertTrue("The phase marker must be newly owned", markerFile.createNewFile())
        else {
            assertTrue("Only the prior owned phase may be replaced", markerFile.isFile)
            readOwnedMarker(Request(marker.nonce, marker.sourceSha), "PREPARED")
        }
        val checkpoint = marker.checkpoint
        val json = JSONObject().put("schema", 1).put("package", application.packageName)
            .put("nonce", marker.nonce).put("source_sha", marker.sourceSha).put("stage", marker.stage)
            .put("prepared_process", marker.preparedProcess.toJson())
            .put("recovered_process", marker.recoveredProcess?.toJson() ?: JSONObject.NULL)
            .put("updated_elapsed_ms", marker.updatedElapsedMs).put("haptics", marker.haptics)
            .put("checkpoint", JSONObject().put("id", checkpoint.id).put("metric", MeasurementKind.MANUAL.name)
                .put("started_ms", checkpoint.startedAt.toEpochMilli()).put("ended_ms", checkpoint.endedAt.toEpochMilli())
                .put("measured_ms", checkpoint.measuredDurationMs))
        val bytes = json.toString().toByteArray(Charsets.UTF_8)
        require(bytes.size <= 16_384)
        FileOutputStream(markerFile).use { output ->
            output.write(bytes)
            output.flush()
            output.fd.sync()
        }
        assertEquals(marker, readOwnedMarker(Request(marker.nonce, marker.sourceSha), marker.stage))
    }

    private fun reportPhase(stage: String, marker: Marker) {
        val current = ProcessIdentity.current()
        instrumentation.sendStatus(0, Bundle().apply {
            putString("moth_recovery_stage", stage)
            putString("moth_recovery_nonce", marker.nonce)
            putString("moth_source_sha", marker.sourceSha)
            putInt("moth_process_pid", current.pid)
            putLong("moth_process_started_elapsed_ms", current.startedElapsedMs)
            putString("moth_generated_session_id", marker.checkpoint.id)
            putLong("moth_durable_measured_ms", marker.checkpoint.measuredDurationMs)
            putLong("moth_checkpoint_started_ms", marker.checkpoint.startedAt.toEpochMilli())
            putLong("moth_checkpoint_ended_ms", marker.checkpoint.endedAt.toEpochMilli())
        })
    }

    private data class Request(val nonce: String, val sourceSha: String)
    private data class Marker(
        val nonce: String,
        val sourceSha: String,
        val stage: String,
        val checkpoint: SessionRecord,
        val preparedProcess: ProcessIdentity,
        val recoveredProcess: ProcessIdentity?,
        val updatedElapsedMs: Long,
        val haptics: Boolean,
    )

    private data class ProcessIdentity(val pid: Int, val startedElapsedMs: Long) {
        init { require(pid > 0 && startedElapsedMs >= 0) }
        fun toJson(): JSONObject = JSONObject().put("pid", pid).put("started_elapsed_ms", startedElapsedMs)
        companion object {
            fun current() = ProcessIdentity(Process.myPid(), Process.getStartElapsedRealtime())
            fun fromJson(value: JSONObject) = ProcessIdentity(value.getInt("pid"), value.getLong("started_elapsed_ms"))
        }
    }
}
