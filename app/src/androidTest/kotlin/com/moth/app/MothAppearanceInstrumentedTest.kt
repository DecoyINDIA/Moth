package com.moth.app

import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Process
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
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
import com.moth.app.ui.MothTheme
import com.moth.app.ui.MothUiState
import com.moth.app.ui.TimerPhase
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Explicit opt-in, separately invoked API36 case on an owned cold disposable AVD.
 * The host must set and later restore actual width320dp/fontScale2.0; this test does not
 * replace CompositionLocals, bypass UI callbacks or alter device configuration itself.
 * Required arguments: mothAppearanceFixture=owned-cold-avd, mothAppearanceNonce=<32..64 hex>,
 * mothSourceSha=<40 hex>. Exclude this class from ordinary instrumentation selection.
 */
@RunWith(AndroidJUnit4::class)
class MothAppearanceInstrumentedTest {
    @get:Rule val ui = createEmptyComposeRule()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private lateinit var application: MothApplication
    private lateinit var activity: MainActivity
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var model: MothViewModel
    private lateinit var nonce: String
    private lateinit var sourceSha: String
    private lateinit var evidence: File
    private var ownsFixture = false
    private val captures = JSONArray()
    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    private val tabs = listOf(R.string.today_tab, R.string.history_tab, R.string.activities_tab, R.string.settings_tab)

    @Before fun requireOwnedColdEmulatorBeforeLaunchingTheActualActivity() {
        val args = InstrumentationRegistry.getArguments()
        assertEquals("Explicit disposable-emulator opt-in is required", "owned-cold-avd", args.getString("mothAppearanceFixture"))
        nonce = requireNotNull(args.getString("mothAppearanceNonce"))
        sourceSha = requireNotNull(args.getString("mothSourceSha"))
        require(nonce.matches(Regex("[0-9a-f]{32,64}")))
        require(sourceSha.matches(Regex("[0-9a-f]{40}")))
        assertTrue(BuildConfig.DEBUG && !BuildConfig.SYNTHETIC_LAB)
        assertEquals("This bounded appearance case targets the recorded API36 image", 36, Build.VERSION.SDK_INT)
        assertTrue("Refusing a non-emulator installation", Build.FINGERPRINT.contains("sdk_gphone"))
        application = instrumentation.targetContext.applicationContext as MothApplication
        // The empty Compose rule launches no Activity. Check ownership before accessing the lazy owner.
        assertTrue("Refusing existing settings", readPreferences() == SavedPreferences())
        assertTrue("Refusing existing history", readHistory() == HistorySnapshot())
        evidence = File(application.cacheDir, "moth-appearance-evidence")
        assertFalse("Refusing to replace previous appearance evidence", evidence.exists())

        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { activity = it; model = (it.application as MothApplication).model }
        val initial = awaitState { !it.isLoading }
        assertTrue("Refusing a configured or unavailable owner",
            initial.preferences == MothPreferencesUi() && initial.activities == DefaultMothActivities &&
                initial.sessions.isEmpty() && initial.timer.phase == TimerPhase.IDLE &&
                !initial.settingsRecoveryRequired && !initial.historyUnavailable)
        assertActualConfiguration()
        ownsFixture = true
        assertTrue(evidence.mkdir())
        act(MothAction.SetAgeBand(AgeBand.ADULT_18_24)) { it.preferences.ageBand == AgeBand.ADULT_18_24 }
        act(MothAction.SetReducedMotion(true)) { it.preferences.reducedMotion }
        act(MothAction.SetHaptics(false)) { !it.preferences.haptics }
        // A notice from fixture setup must not be carried into the navigation host and cover a tap.
        dispatch(MothAction.DismissNotice)
        awaitActorBarrier()
        assertEquals(null, model.state.value.notice)
        act(MothAction.CompleteOnboarding) { it.preferences.onboardingCompleted }
        awaitDestination(R.string.manual_timer_title)
    }

    @After fun removeOnlyOwnedApplicationData() {
        try {
            if (ownsFixture) {
                act(MothAction.SetHaptics(false)) { !it.preferences.haptics }
                act(MothAction.DeleteAllData) {
                    it.preferences == MothPreferencesUi() && it.sessions.isEmpty() &&
                        it.timer.phase == TimerPhase.IDLE && !it.settingsRecoveryRequired && !it.historyUnavailable
                }
                assertTrue(readHistory() == HistorySnapshot())
                assertTrue(readPreferences() == SavedPreferences())
            }
        } finally {
            if (this::scenario.isInitialized) scenario.close()
        }
        // Three explicitly named evidence files stay in this disposable AVD for host collection.
        // The host restores its original window size/density/font settings even when this test fails.
    }

    @Test fun narrowLargeTextNavigationAndNativeAppearanceRemainUsable() {
        for ((tab, destination) in listOf(
            R.string.history_tab to R.string.history_title,
            R.string.activities_tab to R.string.activities_title,
            R.string.settings_tab to R.string.settings_title,
            R.string.today_tab to R.string.manual_timer_title,
        )) {
            clickTab(tab)
            awaitDestination(destination)
            assertTabGeometryAndLabels()
        }
        chooseAppearance(MothTheme.DARK, R.string.theme_dark)
        captureNativeWindow(MothTheme.DARK, "moth-appearance-dark.png")
        chooseAppearance(MothTheme.LIGHT, R.string.theme_light)
        captureNativeWindow(MothTheme.LIGHT, "moth-appearance-light.png")
        assertTrue(model.state.value.sessions.isEmpty())
        assertEquals(TimerPhase.IDLE, model.state.value.timer.phase)
        assertTrue(readHistory() == HistorySnapshot())

        val metadata = JSONObject().put("purpose", "owned API36 actual-window appearance check")
            .put("nonce", nonce).put("source_sha", sourceSha).put("package", application.packageName)
            .put("api", Build.VERSION.SDK_INT).put("fingerprint", Build.FINGERPRINT)
            .put("pid", Process.myPid()).put("process_started_elapsed_ms", Process.getStartElapsedRealtime())
            .put("captures", captures)
            .put("scope", "320dp/200% Light and Dark tab/navigation/window behavior; no TalkBack, physical-device or full-accessibility approval")
        val text = metadata.toString(2)
        require(text.toByteArray(Charsets.UTF_8).size <= 32_768)
        val output = File(evidence, "appearance-metadata.json")
        assertTrue(output.createNewFile())
        output.writeText(text, Charsets.UTF_8)
        instrumentation.sendStatus(0, Bundle().apply {
            putString("moth_appearance_result", "PASS")
            putString("moth_appearance_nonce", nonce)
            putString("moth_source_sha", sourceSha)
            putInt("moth_appearance_api", Build.VERSION.SDK_INT)
            putInt("moth_appearance_width_dp", activity.resources.configuration.screenWidthDp)
            putInt("moth_appearance_height_dp", activity.resources.configuration.screenHeightDp)
            putFloat("moth_appearance_font_scale", activity.resources.configuration.fontScale)
            putInt("moth_appearance_density_dpi", activity.resources.displayMetrics.densityDpi)
        })
    }

    private fun chooseAppearance(theme: MothTheme, label: Int) {
        clickTab(R.string.settings_tab)
        awaitDestination(R.string.settings_title)
        ui.onNodeWithText(text(R.string.accessibility_settings)).performScrollTo().performClick()
        awaitDestination(R.string.accessibility_title)
        ui.onNodeWithText(text(label)).performScrollTo().performClick()
        awaitState { it.preferences.theme == theme }
        ui.onNode(hasText(text(label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).assertIsSelected()
        ui.onNodeWithContentDescription(text(R.string.back_label)).performClick()
        awaitDestination(R.string.settings_title)
        clickTab(R.string.today_tab)
        awaitDestination(R.string.manual_timer_title)
        ui.onNodeWithText(text(R.string.timer_start)).performScrollTo().assertIsDisplayed().assertHasClickAction()
        ui.waitForIdle()
        assertActualConfiguration()
        assertTabGeometryAndLabels()
    }

    private fun clickTab(label: Int) {
        val node = ui.onNode(hasText(text(label)) and tabRole)
        node.assertIsDisplayed().assertHasClickAction().performClick()
        node.assertIsSelected()
    }

    private fun assertTabGeometryAndLabels(): JSONArray {
        ui.waitForIdle()
        val root = ui.onRoot().getUnclippedBoundsInRoot()
        val bottomInsetDp = ui.runOnIdle {
            val insets = requireNotNull(ViewCompat.getRootWindowInsets(activity.window.decorView))
            insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom / activity.resources.displayMetrics.density
        }
        val details = JSONArray()
        for (label in tabs) {
            val tab = ui.onNode(hasText(text(label)) and tabRole).assertIsDisplayed().assertHasClickAction()
            val bounds = tab.getUnclippedBoundsInRoot()
            val widthDp = bounds.right.value - bounds.left.value
            val heightDp = bounds.bottom.value - bounds.top.value
            assertTrue("A tab must retain a 48dp interactive width", widthDp >= 48f)
            assertTrue("A tab must retain a 48dp interactive height", heightDp >= 48f)
            assertTrue("Tab clipped horizontally", bounds.left.value >= root.left.value - .5f && bounds.right.value <= root.right.value + .5f)
            assertTrue("Tab must remain above native navigation", bounds.top.value >= root.top.value - .5f &&
                bounds.bottom.value <= root.bottom.value - bottomInsetDp + .5f)
            val results = mutableListOf<TextLayoutResult>()
            ui.onNode(hasText(text(label)) and hasAnyAncestor(tabRole), useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { get -> assertTrue(get(results)) }
            assertEquals(1, results.size)
            val layout = results.single()
            assertEquals("Adaptive navigation must preserve complete single-line labels", 1, layout.lineCount)
            assertFalse(
                "Static tab '${text(label)}': text=${layout.multiParagraph.width}x${layout.multiParagraph.height}px, " +
                    "layout=${layout.size.width}x${layout.size.height}px, " +
                    "widthOverflow=${layout.didOverflowWidth}, heightOverflow=${layout.didOverflowHeight}",
                layout.hasVisualOverflow,
            )
            assertFalse(layout.isLineEllipsized(0))
            details.put(JSONObject().put("label", text(label)).put("left_dp", bounds.left.value)
                .put("top_dp", bounds.top.value).put("width_dp", widthDp).put("height_dp", heightDp))
        }
        return details
    }

    private fun captureNativeWindow(theme: MothTheme, name: String) {
        require(name in setOf("moth-appearance-dark.png", "moth-appearance-light.png"))
        val tabs = assertTabGeometryAndLabels()
        val details = ui.runOnIdle {
            assertEquals(Lifecycle.State.RESUMED, activity.lifecycle.currentState)
            assertTrue("Only a focused own-app window may be captured", activity.hasWindowFocus())
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            val expectedLightAppearance = theme == MothTheme.LIGHT
            assertEquals(expectedLightAppearance, controller.isAppearanceLightStatusBars)
            assertEquals(expectedLightAppearance, controller.isAppearanceLightNavigationBars)
            val config = activity.resources.configuration
            JSONObject().put("appearance", theme.name).put("file", name)
                .put("width_dp", config.screenWidthDp).put("height_dp", config.screenHeightDp)
                .put("font_scale", config.fontScale).put("density_dpi", activity.resources.displayMetrics.densityDpi)
                .put("appearance_light_status_bars", controller.isAppearanceLightStatusBars)
                .put("appearance_light_navigation_bars", controller.isAppearanceLightNavigationBars).put("tabs", tabs)
        }
        val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot()) { "Native window capture unavailable" }
        try {
            details.put("screenshot_width_px", image.width).put("screenshot_height_px", image.height)
            val output = File(evidence, name)
            assertTrue("Refusing to replace prior evidence", output.createNewFile())
            output.outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            assertTrue(output.length() > 0)
        } finally { image.recycle() }
        captures.put(details)
    }

    private fun assertActualConfiguration() = ui.runOnIdle {
        assertEquals("Host must configure the actual Activity width", 320, activity.resources.configuration.screenWidthDp)
        assertEquals("Host must configure actual system font scaling", 2f, activity.resources.configuration.fontScale, .001f)
    }

    private fun awaitDestination(label: Int) {
        ui.waitUntil(timeoutMillis = 10_000) { ui.onAllNodesWithText(text(label)).fetchSemanticsNodes().isNotEmpty() }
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
    private fun awaitState(predicate: (MothUiState) -> Boolean): MothUiState = runBlocking {
        withTimeout(30_000) { model.state.first { predicate(it) } }
    }
    private fun readHistory(): HistorySnapshot = runBlocking { EncryptedHistory(application).read() }
    private fun readPreferences(): SavedPreferences = runBlocking { PreferencesRepository(application).read() }
    private fun text(id: Int) = application.getString(id)
}
