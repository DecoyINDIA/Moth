package com.moth.app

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
import com.moth.app.ui.ComparisonStatus
import com.moth.app.ui.LabScenario
import com.moth.app.ui.LabStatus
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothPreferencesUi
import com.moth.app.ui.MothTheme
import com.moth.app.ui.MothUiState
import com.moth.app.ui.OverlayEdge
import com.moth.core.MeasurementKind
import com.moth.core.SessionEndReason
import com.moth.core.SessionRecord
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real local-debug Activity, Application owner, actor and encrypted storage. Requires a fresh
 * test sandbox and refuses existing settings/history before taking ownership of fixture cleanup.
 * History is a generated encrypted fixture written through the real store; no feed or personal data is used.
 * This class does not replace or clear the model owner.
 */
@RunWith(AndroidJUnit4::class)
class MothControllerInstrumentedTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var application: MothApplication
    private lateinit var model: MothViewModel
    private lateinit var historyReader: EncryptedHistory
    private lateinit var preferencesReader: PreferencesRepository
    private var ownsFixtureData = false

    @Before fun launchFreshLocalApplication() {
        assumeFalse("Controller fixtures require the offline local flavor", BuildConfig.SYNTHETIC_LAB)
        assertTrue("Controller fixtures require a debug test installation", BuildConfig.DEBUG)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { activity ->
            application = activity.application as MothApplication
            model = application.model
            assertSame(model, application.observationOwner)
        }
        val initial = awaitState { !it.isLoading }
        assertTrue("Refusing a configured installation; use a fresh local-debug test sandbox",
            initial.preferences == MothPreferencesUi())
        assertEquals(MothTheme.LIGHT, initial.preferences.theme)
        historyReader = EncryptedHistory(application)
        preferencesReader = PreferencesRepository(application)
        // Loading publishes only after its initial storage operation. An empty loaded model has
        // no natural-expiry write on foreground entry. These are readers, never replacement writers.
        assertTrue("Refusing existing persisted history", readHistory() == HistorySnapshot())
        assertTrue("Refusing existing persisted settings", readPreferences() == SavedPreferences())
        ownsFixtureData = true
        configureAdultFixture()
    }

    @After fun removeOnlyOwnedFixtureData() {
        try {
            if (ownsFixtureData) {
                // A nondefault value prevents the reset predicate matching before Delete is handled.
                actAndAwait(MothAction.SetHaptics(false)) { !it.preferences.haptics }
                actAndAwait(MothAction.DeleteAllData) { it.preferences == MothPreferencesUi() }
            }
        } finally {
            if (this::scenario.isInitialized) scenario.close()
        }
    }

    @Test fun deleteAllAndUnderThirteenEraseStorageAndRejectRestrictedActions() {
        writeGeneratedHistory("moth-controller-delete")
        actAndAwait(MothAction.SetOverlayEdge(OverlayEdge.LEFT)) { it.preferences.overlayEdge == OverlayEdge.LEFT }
        actAndAwait(MothAction.SetTheme(MothTheme.DARK)) { it.preferences.theme == MothTheme.DARK }
        actAndAwait(MothAction.DeleteAllData) { it.preferences == MothPreferencesUi() }
        // Delete publishes only after both erases finish; a haptics barrier here would write a nondefault value.
        assertEquals(HistorySnapshot(), readHistory())
        assertEquals(SavedPreferences(), readPreferences())
        assertEquals(MothTheme.LIGHT, readPreferences().ui.theme)

        configureAdultFixture()
        writeGeneratedHistory("moth-controller-under13")
        actAndAwait(MothAction.SetAgeBand(AgeBand.UNDER_13)) { it.preferences.ageBand == AgeBand.UNDER_13 }
        awaitActorBarrier()
        assertEquals(HistorySnapshot(), readHistory())
        assertEquals(AgeBand.UNDER_13, readPreferences().ui.ageBand)

        listOf<MothAction>(
            MothAction.SetOverlayEdge(OverlayEdge.LEFT),
            MothAction.RunComparisonLab(LabScenario.LIVE), MothAction.ResetTally,
        ).forEach(::dispatch)
        val restricted = awaitActorBarrier()
        assertEquals(OverlayEdge.STATUS_BAR, restricted.preferences.overlayEdge)
        assertEquals(LabStatus.IDLE, restricted.comparison.labStatus)
        assertEquals(ComparisonStatus.RELEASE_GATED, restricted.comparison.status)
        assertEquals(HistorySnapshot(), readHistory())
        val persisted = readPreferences()
        assertEquals(AgeBand.UNDER_13, persisted.ui.ageBand)
    }

    /** Writes generated ciphertext behind the model, as an earlier build or a measured session would leave it. */
    private fun writeGeneratedHistory(prefix: String) {
        val end = System.currentTimeMillis() - 60_000L
        val snapshot = HistorySnapshot(entries = listOf(HistoryEntry(SessionRecord(
            id = "$prefix-${System.nanoTime()}", kind = MeasurementKind.MANUAL, startedAt = Instant.ofEpochMilli(end - 2_000L),
            endedAt = Instant.ofEpochMilli(end), measuredDurationMs = 2_000L,
        ))))
        runBlocking { historyReader.write(snapshot) }
        assertEquals(snapshot, readHistory())
    }

    private fun configureAdultFixture() {
        actAndAwait(MothAction.SetAgeBand(AgeBand.AGE_13_PLUS)) { it.preferences.ageBand == AgeBand.AGE_13_PLUS }
        actAndAwait(MothAction.SetReducedMotion(true)) { it.preferences.reducedMotion }
        actAndAwait(MothAction.SetHaptics(false)) { !it.preferences.haptics }
        actAndAwait(MothAction.CompleteOnboarding) { it.preferences.onboardingCompleted }
    }

    private fun dispatch(action: MothAction) = instrumentation.runOnMainSync { model.dispatch(action) }

    private fun actAndAwait(action: MothAction, predicate: (MothUiState) -> Boolean): MothUiState {
        dispatch(action)
        return awaitState(predicate)
    }

    /** The changed preference is emitted after its write, behind every prior actor operation. */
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
