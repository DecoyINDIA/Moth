package com.moth.app

import android.net.Uri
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
import com.moth.core.SessionEndReason
import java.io.File
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Actual controller and ContentResolver file output in an owned local-debug installation.
 * This does not exercise the CreateDocument chooser, a third-party provider, or URI grants.
 */
@RunWith(AndroidJUnit4::class)
class MothExportInstrumentedTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var application: MothApplication
    private lateinit var model: MothViewModel
    private lateinit var historyReader: EncryptedHistory
    private var ownsFixtureData = false
    private var exportDirectory: File? = null

    @Before fun launchOwnedLocalApplication() {
        assertTrue("Export fixtures require a debug test installation", BuildConfig.DEBUG)
        assertFalse("Export fixtures require the offline local flavor", BuildConfig.SYNTHETIC_LAB)
        application = instrumentation.targetContext.applicationContext as MothApplication
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { model = (it.application as MothApplication).model }
        val initial = awaitState { !it.isLoading }
        assertTrue("Refusing a configured installation; use a fresh local-debug test sandbox",
            initial.preferences == MothPreferencesUi() && initial.activities == DefaultMothActivities &&
                initial.sessions.isEmpty() && initial.timer.phase == TimerPhase.IDLE)
        historyReader = EncryptedHistory(application)
        // Refusal messages do not dump an unexpected installation's records or settings.
        assertTrue("Refusing existing persisted history", readHistory() == HistorySnapshot())
        assertTrue("Refusing existing persisted settings",
            runBlocking { PreferencesRepository(application).read() } == SavedPreferences())
        ownsFixtureData = true
        val ownedDirectory = File(application.cacheDir, "moth-export-test-${UUID.randomUUID()}")
        assertTrue("The test must create a new output directory", ownedDirectory.mkdir())
        exportDirectory = ownedDirectory
        actAndAwait(MothAction.SetAgeBand(AgeBand.ADULT_18_24)) { it.preferences.ageBand == AgeBand.ADULT_18_24 }
        actAndAwait(MothAction.SetReducedMotion(true)) { it.preferences.reducedMotion }
        actAndAwait(MothAction.SetHaptics(false)) { !it.preferences.haptics }
        actAndAwait(MothAction.CompleteOnboarding) { it.preferences.onboardingCompleted }
    }

    @After fun removeOnlyOwnedFixtureData() {
        try {
            if (ownsFixtureData) {
                // Make the reset predicate differ before Delete is queued.
                actAndAwait(MothAction.SetHaptics(false)) { !it.preferences.haptics }
                actAndAwait(MothAction.DeleteAllData) {
                    it.preferences == MothPreferencesUi() && it.sessions.isEmpty() && it.timer.phase == TimerPhase.IDLE
                }
            }
        } finally {
            try {
                exportDirectory?.let { directory ->
                    assertEquals(application.cacheDir.canonicalFile, directory.canonicalFile.parentFile)
                    assertTrue("Remove only this test's generated output", directory.deleteRecursively())
                }
            } finally {
                if (this::scenario.isInitialized) scenario.close()
            }
        }
    }

    @Test fun exportPreservesProvenanceAndRecoversFromWriteFailureWhileUnderThirteenIsDenied() {
        dispatch(MothAction.StartTimer)
        awaitState { it.timer.phase == TimerPhase.RUNNING && it.timer.elapsedSeconds >= 1 }
        actAndAwait(MothAction.FinishTimer) { it.timer.phase == TimerPhase.IDLE && it.sessions.size == 1 }
        awaitActorBarrier()
        val saved = readHistory()
        val record = saved.entries.single().record
        assertEquals(MeasurementKind.MANUAL, record.kind)
        assertEquals(SessionEndReason.USER_FINISHED, record.endReason)
        assertTrue(record.measuredDurationMs > 0)
        val directory = requireNotNull(exportDirectory)

        val firstOutput = File(directory, "history.json")
        exportAndAwait(firstOutput, R.string.notice_exported)
        assertExport(firstOutput, saved)
        val exportedCopy = firstOutput.readBytes()
        assertEquals("Export must not alter local history", saved, readHistory())

        // Opening an existing directory as an output stream fails on Android without mocks,
        // filesystem permission changes, or a test hook in the production controller.
        val invalidOutput = File(directory, "not-a-document")
        assertTrue(invalidOutput.mkdir())
        exportAndAwait(invalidOutput, R.string.notice_export_failed)
        assertTrue(invalidOutput.isDirectory)
        assertEquals(0, invalidOutput.listFiles().orEmpty().size)
        assertEquals("A failed export must preserve the original records", saved, readHistory())

        val retryOutput = File(directory, "retry.json")
        exportAndAwait(retryOutput, R.string.notice_exported)
        assertExport(retryOutput, saved)
        assertEquals("The actor must recover after the failed stream open", saved, readHistory())

        actAndAwait(MothAction.SetAgeBand(AgeBand.UNDER_13)) { it.preferences.ageBand == AgeBand.UNDER_13 }
        awaitActorBarrier() // The restrictive UI alone is not an erasure-completion signal.
        assertEquals(HistorySnapshot(), readHistory())
        clearNoticeAndDrain()
        val deniedOutput = File(directory, "under-thirteen.json")
        instrumentation.runOnMainSync { model.exportTo(Uri.fromFile(deniedOutput)) }
        val restricted = awaitActorBarrier()
        assertEquals(AgeBand.UNDER_13, restricted.preferences.ageBand)
        assertFalse(restricted.exportBusy)
        assertFalse("The controller must reject export even if the Activity guard is bypassed", deniedOutput.exists())
        assertEquals(HistorySnapshot(), readHistory())
        assertTrue("Existing exported copies are outside Moth's local deletion boundary",
            firstOutput.readBytes().contentEquals(exportedCopy))
    }

    private fun exportAndAwait(destination: File, expectedNotice: Int) {
        clearNoticeAndDrain()
        instrumentation.runOnMainSync { model.exportTo(Uri.fromFile(destination)) }
        val expected = application.getString(expectedNotice)
        awaitState { !it.exportBusy && it.notice == expected }
        // The busy transition can be brief; completion is a fresh operation-specific notice.
        awaitActorBarrier()
    }

    private fun assertExport(file: File, expected: HistorySnapshot) {
        assertTrue(file.isFile)
        assertTrue("A single generated record must remain a bounded export", file.length() in 1L..16_384L)
        val json = JSONObject(file.readText(Charsets.UTF_8))
        assertEquals(setOf("product", "schema_version", "exported_at", "sessions"), json.keys().asSequence().toSet())
        assertEquals("Moth", json.getString("product"))
        assertEquals(1, json.getInt("schema_version"))
        Instant.parse(json.getString("exported_at"))
        val entries = json.getJSONArray("sessions")
        assertEquals(expected.entries.size, entries.length())
        val actual = entries.getJSONObject(0)
        val entry = expected.entries.single()
        val record = entry.record
        assertEquals(setOf("id", "metric", "started_at", "ended_at", "measured_milliseconds",
            "unknown_milliseconds", "exposures", "feed", "end_reason", "marked_useful"),
            actual.keys().asSequence().toSet())
        assertEquals(record.id, actual.getString("id"))
        assertEquals(MeasurementKind.MANUAL.name, actual.getString("metric"))
        // The encrypted codec retains milliseconds; export can preserve the live Instant's
        // sub-millisecond precision. Compare the durable timestamp precision explicitly.
        assertEquals(record.startedAt.toEpochMilli(), Instant.parse(actual.getString("started_at")).toEpochMilli())
        assertEquals(record.endedAt.toEpochMilli(), Instant.parse(actual.getString("ended_at")).toEpochMilli())
        assertEquals(record.measuredDurationMs, actual.getLong("measured_milliseconds"))
        assertEquals(0L, actual.getLong("unknown_milliseconds"))
        assertTrue(actual.isNull("exposures"))
        assertTrue(actual.isNull("feed"))
        assertEquals(record.endReason.name, actual.getString("end_reason"))
        assertEquals(entry.markedUseful, actual.getBoolean("marked_useful"))
    }

    private fun clearNoticeAndDrain() {
        dispatch(MothAction.DismissNotice)
        awaitActorBarrier()
        assertEquals(null, model.state.value.notice)
    }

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
}
