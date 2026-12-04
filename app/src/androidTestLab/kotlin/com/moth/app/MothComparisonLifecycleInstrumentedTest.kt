package com.moth.app

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.printToString
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moth.app.data.EncryptedHistory
import com.moth.app.data.HistorySnapshot
import com.moth.app.data.PreferencesRepository
import com.moth.app.data.SavedPreferences
import com.moth.app.ui.AgeBand
import com.moth.app.ui.ComparisonStatus
import com.moth.app.ui.LabScenario
import com.moth.app.ui.LabStatus
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothPreferencesUi
import com.moth.app.ui.MothUiState
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.util.TimeZone

/** Real UI/controller/transport integration, using only generated adult lab fixtures. */
@RunWith(AndroidJUnit4::class)
class MothComparisonLifecycleInstrumentedTest {
    // The comparison city comes from the time zone setting; emulators default to UTC, which has none.
    // Set a comparison zone before the activity starts, and restore it afterwards.
    private val zone = object : ExternalResource() {
        private var original: TimeZone? = null
        override fun before() { original = TimeZone.getDefault(); TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata")) }
        override fun after() { original?.let(TimeZone::setDefault) }
    }
    private val composeRule = createAndroidComposeRule<MainActivity>()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(zone).around(composeRule)
    private val ui get() = composeRule
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private lateinit var application: MothApplication
    private lateinit var model: MothViewModel
    private var ownsFixture = false

    @Before fun configureOnlyAFreshLabSandbox() {
        assertTrue("Use a fresh synthetic lab debug installation", BuildConfig.DEBUG && BuildConfig.SYNTHETIC_LAB)
        application = ui.activity.application as MothApplication
        model = application.model
        val initial = awaitState { !it.isLoading }
        assertTrue("Refusing configured settings", initial.preferences == MothPreferencesUi())
        assertTrue("The lab flavor must expose its explicitly synthetic controls", initial.comparison.labAvailable)
        assertTrue("Refusing existing persisted history", runBlocking { EncryptedHistory(application).read() } == HistorySnapshot())
        assertTrue("Refusing existing persisted settings", runBlocking { PreferencesRepository(application).read() } == SavedPreferences())
        ownsFixture = true
        act(MothAction.SetAgeBand(AgeBand.AGE_13_PLUS)) { it.preferences.ageBand == AgeBand.AGE_13_PLUS }
        act(MothAction.SetReducedMotion(true)) { it.preferences.reducedMotion }
        act(MothAction.SetHaptics(false)) { !it.preferences.haptics }
        // DeleteAll from a preceding owned case leaves a cleanup notice in the process owner.
        // Clear it before mounting navigation, so its transient Snackbar cannot cover our tap.
        dispatch(MothAction.DismissNotice)
        awaitActorBarrier()
        act(MothAction.CompleteOnboarding) { it.preferences.onboardingCompleted }
        openCityScreen()
    }

    @After fun deleteOnlyOwnedFixtureData() {
        if (ownsFixture) {
            dispatch(MothAction.StopComparisonLab)
            act(MothAction.SetHaptics(false)) { !it.preferences.haptics }
            act(MothAction.DeleteAllData) {
                it.preferences == MothPreferencesUi()
            }
        }
        // Two explicitly named own-app PNGs remain in cache for CI evidence collection only.
        // No preferences, history, network credentials or arbitrary app files are exported.
    }

    @Test fun liveUiUpdatesStopAndLeavingTheScreenCannotRestoreTheBand() {
        val ready = runFromUi()
        assertEquals(18, ready.comparison.labCutoffMinutes)
        ui.onNodeWithText(text(R.string.lab_increase)).performScrollTo().performClick()
        val increased = awaitState("A live snapshot must include the increased fixture contribution") {
            it.comparison.labStatus == LabStatus.READY && it.comparison.labCutoffMinutes == 23
        }
        assertEquals(23, increased.comparison.labOwnMinutes)
        assertTrue(requireNotNull(increased.comparison.labUpdatedEpochMillis) > requireNotNull(ready.comparison.labUpdatedEpochMillis))
        ui.onNodeWithText(application.resources.getQuantityString(R.plurals.lab_cutoff_minutes, 23, 23)).performScrollTo()
        captureOwnSurface("moth-lab-live.png")

        ui.onNodeWithText(text(R.string.lab_stop)).performScrollTo().performClick()
        awaitState("The Stop control must clear the live fixture") { it.comparison.labStatus == LabStatus.IDLE }
        awaitActorBarrier()
        assertNoRestartAcrossOneCadence()

        runFromUi()
        clickTab(R.string.today_tab)
        // A tab change is Compose-owned navigation. Drive its pending frame/disposal before
        // waiting on the controller Flow; the Compose test clock is not driven by runBlocking.
        ui.waitForIdle()
        ui.onNodeWithText(text(R.string.counter_title)).assertExists()
        ui.onNodeWithText(text(R.string.lab_run)).assertDoesNotExist()
        awaitState("Leaving City must stop its live fixture") { it.comparison.labStatus == LabStatus.IDLE }
        awaitActorBarrier()
        assertNoBand(model.state.value)
        openCityScreen()
        assertEquals(LabStatus.IDLE, model.state.value.comparison.labStatus)
        ui.onNodeWithText(text(R.string.lab_idle)).performScrollTo()
        captureOwnSurface("moth-lab-stopped.png")
        assertNoPersonalHistory()
    }

    @Test fun backgroundAndAgeRestrictionStopTheOwnerUntilAnExplicitNewRun() {
        runFromUi()
        ui.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        awaitState { it.comparison.labStatus == LabStatus.IDLE }
        awaitActorBarrier()
        assertNoBand(model.state.value)
        ui.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        awaitActorBarrier()
        assertNoRestartAcrossOneCadence()
        runFromUi()

        instrumentation.runOnMainSync {
            model.dispatch(MothAction.SetAgeBand(AgeBand.UNDER_13))
            assertNoBand(model.state.value) // Invalidation is synchronous, before queued disk cleanup.
            assertEquals(LabStatus.IDLE, model.state.value.comparison.labStatus)
        }
        awaitState { it.preferences.ageBand == AgeBand.UNDER_13 }
        awaitActorBarrier()
        dispatch(MothAction.RunComparisonLab(LabScenario.LIVE))
        awaitActorBarrier()
        assertNoRestartAcrossOneCadence()
        assertNoPersonalHistory()
    }

    @Test fun sameTurnRunAndStopCannotRestoreTheBand() {
        runFromUi()
        instrumentation.runOnMainSync {
            // Consecutive intents in one main-thread turn; the actor may resume inline until
            // it suspends. This checks intent ordering, not an injected slow-I/O queue race.
            model.dispatch(MothAction.RunComparisonLab(LabScenario.LIVE))
            assertNoBand(model.state.value)
            model.dispatch(MothAction.StopComparisonLab)
            assertEquals(LabStatus.IDLE, model.state.value.comparison.labStatus)
            assertNoBand(model.state.value)
        }
        awaitActorBarrier()
        assertNoRestartAcrossOneCadence()
        assertNoPersonalHistory()
    }

    private fun runFromUi(): MothUiState {
        ui.onNodeWithText(text(R.string.lab_run)).performScrollTo().performClick()
        return awaitState("The Run control must start the explicitly requested live fixture") { state ->
            assertFalse("Loopback fixture transport failed", state.comparison.labStatus in setOf(LabStatus.ERROR, LabStatus.OFFLINE))
            state.comparison.labStatus == LabStatus.READY
        }.also {
            assertEquals(ComparisonStatus.RELEASE_GATED, it.comparison.status)
            assertTrue(it.comparison.labAvailable)
            assertTrue(requireNotNull(it.comparison.labBandLower) in 0..100)
            assertTrue(requireNotNull(it.comparison.labBandUpper) in 0..100)
        }
    }

    private fun openCityScreen() {
        clickTab(R.string.compare_tab)
        try {
            ui.waitUntil(5_000) {
                ui.onAllNodesWithText(text(R.string.lab_run)).fetchSemanticsNodes().size == 1
            }
            ui.onNodeWithText(text(R.string.city_title)).assertExists()
        } catch (failure: ComposeTimeoutException) { cityNavigationFailed(failure) }
        catch (failure: AssertionError) { cityNavigationFailed(failure) }
    }

    private fun clickTab(label: Int) {
        ui.onNode(hasText(text(label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
    }

    private fun cityNavigationFailed(failure: Throwable): Nothing {
        // Ownership was established before this helper can run. The bounded tree contains
        // only generated UI fixtures, never feed content, network tokens or user history.
        val tree = runCatching { ui.onRoot().printToString().take(16_384) }
            .getOrElse { "Own-root semantics could not be captured: ${it.javaClass.simpleName}" }
        throw AssertionError("City destination was not reached after the real pointer click.\n$tree", failure)
    }

    private fun captureOwnSurface(name: String) {
        require(name in setOf("moth-lab-live.png", "moth-lab-stopped.png"))
        val directory = File(application.cacheDir, "moth-test-evidence")
        assertTrue(directory.isDirectory || directory.mkdir())
        val output = File(directory, name)
        assertTrue("Refusing to replace prior fixture evidence", output.createNewFile())
        val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
        output.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        assertTrue(output.length() > 0)
    }

    private fun assertNoRestartAcrossOneCadence() {
        val restarted = runBlocking {
            withTimeoutOrNull(6_000) {
                model.state.first { it.comparison.labStatus != LabStatus.IDLE || it.comparison.labBandLower != null || it.comparison.labBandUpper != null }
            }
        }
        assertNull("A stopped fixture must not return after the five-second lab cadence", restarted)
        assertNoBand(model.state.value)
    }

    private fun assertNoBand(state: MothUiState) {
        assertEquals(ComparisonStatus.RELEASE_GATED, state.comparison.status)
        assertNull(state.comparison.labBandLower)
        assertNull(state.comparison.labBandUpper)
        assertNull(state.comparison.labCutoffMinutes)
        assertNull(state.comparison.labExpiresAtElapsedMs)
    }

    private fun assertNoPersonalHistory() {
        assertEquals(HistorySnapshot(), runBlocking { EncryptedHistory(application).read() })
    }

    private fun dispatch(action: MothAction) = instrumentation.runOnMainSync { model.dispatch(action) }

    private fun act(action: MothAction, predicate: (MothUiState) -> Boolean): MothUiState {
        dispatch(action)
        return awaitState(predicate)
    }

    private fun awaitActorBarrier(): MothUiState {
        val target = !model.state.value.preferences.haptics
        return act(MothAction.SetHaptics(target)) { it.preferences.haptics == target }
    }

    private fun awaitState(predicate: (MothUiState) -> Boolean): MothUiState =
        awaitState("The owned fixture must reach the requested state", predicate)

    private fun awaitState(stage: String, predicate: (MothUiState) -> Boolean): MothUiState = runBlocking {
        try {
            withTimeout(35_000) { model.state.first { predicate(it) } }
        } catch (failure: TimeoutCancellationException) {
            // This test owns a generated adult fixture. Report only its bounded public
            // presentation state; never serialize the controller, history or credentials.
            val comparison = model.state.value.comparison
            throw AssertionError("$stage. Last synthetic state: status=${comparison.labStatus}, " +
                "inputMinutes=${comparison.labOwnMinutes}, cutoffMinutes=${comparison.labCutoffMinutes}, " +
                "band=${comparison.labBandLower}..${comparison.labBandUpper}.", failure)
        }
    }

    private fun text(id: Int): String = application.getString(id)
}
