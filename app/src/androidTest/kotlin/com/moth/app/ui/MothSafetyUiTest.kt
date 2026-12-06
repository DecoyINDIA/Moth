package com.moth.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moth.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Synthetic presentation states only. No permission is granted and no feed is observed. */
@RunWith(AndroidJUnit4::class)
class MothSafetyUiTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)
    private val configured = MothUiState(preferences = MothPreferencesUi(
        onboardingCompleted = true, ageBand = AgeBand.AGE_13_PLUS,
        reducedMotion = true, haptics = false,
    ))

    @Test fun audiowideCounterFitsNarrowLargeTextForRepresentativeCounts() {
        val count = mutableStateOf("0")
        val scale = mutableStateOf(1f)
        val width = mutableStateOf(228)
        var layout: TextLayoutResult? = null
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = scale.value)) {
                MothTheme(MothTheme.LIGHT) {
                    Box(Modifier.width(width.value.dp)) {
                        FittedDisplayText(count.value, "synthetic count", onTextLayout = { layout = it })
                    }
                }
            }
        }
        for (displayWidth in listOf(148, 228)) for (fontScale in listOf(1f, 2f)) {
            for (value in listOf("0", "5,999", "1,234,567")) {
                compose.runOnIdle { width.value = displayWidth; scale.value = fontScale; count.value = value }
                compose.waitForIdle()
                compose.runOnIdle {
                    val result = requireNotNull(layout) { "Count did not lay out: $value at $fontScale" }
                    assertEquals(value, result.layoutInput.text.text)
                    assertEquals(1, result.lineCount)
                    assertTrue("Count overflowed: $value at $fontScale", !result.hasVisualOverflow)
                }
            }
        }
    }

    @Test fun captureSyntheticTypographyForReview() {
        val scale = mutableStateOf(1f)
        val theme = mutableStateOf(MothTheme.LIGHT)
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = scale.value)) {
                Box(Modifier.width(320.dp).fillMaxHeight()) {
                    MothApp(configured.copy(preferences = configured.preferences.copy(theme = theme.value),
                        permissions = MothPermissionsUi(testerAvailable = true, testerOn = true),
                        tally = listOf("com.instagram.android" to 128L, "com.google.android.youtube" to 41L)), {})
                }
            }
        }
        for (mode in listOf(MothTheme.LIGHT, MothTheme.DARK)) for (size in listOf(1f, 2f)) {
            compose.runOnIdle { theme.value = mode; scale.value = size }
            compose.waitForIdle()
            val file = java.io.File(context.cacheDir, "moth-typography-${mode.name}-$size.png")
            file.outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun onboardingRequiresAnIntentionalStepBeforeAgeConfiguration() {
        val actions = mutableListOf<MothAction>()
        compose.setContent { MothApp(MothUiState(), actions::add) }
        compose.onNodeWithText(text(R.string.start_setup)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.age_title)).assertExists()
        compose.runOnIdle { assertTrue(actions.isEmpty()) }
    }

    @Test fun freshDefaultThemeStaysLightWhenSystemIsInDarkMode() {
        val state = mutableStateOf(MothUiState())
        compose.setContent {
            val nightConfig = Configuration(LocalConfiguration.current).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            }
            CompositionLocalProvider(LocalConfiguration provides nightConfig) {
                MothApp(state.value, {})
            }
        }
        compose.waitForIdle()
        val lightPixel = compose.onRoot().captureToImage().asAndroidBitmap().getPixel(2, 2)
        assertEquals(context.getColor(R.color.pomelo_pink), lightPixel)

        compose.runOnIdle {
            state.value = state.value.copy(preferences = state.value.preferences.copy(theme = MothTheme.SYSTEM))
        }
        compose.waitForIdle()
        val systemDarkPixel = compose.onRoot().captureToImage().asAndroidBitmap().getPixel(2, 2)
        assertEquals(context.getColor(R.color.midnight_spruce), systemDarkPixel)
    }

    @Test fun ageIsOneTapAndAsksNothingElse() {
        val actions = mutableListOf<MothAction>()
        compose.setContent { MothApp(MothUiState(), actions::add) }
        compose.onNodeWithText(text(R.string.start_setup)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.age_confirm_13_plus)).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf<MothAction>(MothAction.SetAgeBand(AgeBand.AGE_13_PLUS)), actions) }
        // Choosing under 13 needs a second, explicit confirmation because it erases local data.
        compose.onNodeWithText(text(R.string.age_under13_button)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.age_under13_confirm)).performClick()
        compose.runOnIdle { assertEquals(MothAction.SetAgeBand(AgeBand.UNDER_13), actions.last()) }
    }

    @Test fun underThirteenHasNoCounterOrComparisonAffordance() {
        compose.setContent {
            MothApp(configured.copy(preferences = configured.preferences.copy(ageBand = AgeBand.UNDER_13),
                permissions = MothPermissionsUi(testerAvailable = true, testerOn = true),
                tally = listOf("com.instagram.android" to 3L),
                comparison = MothComparisonUi(labAvailable = true)), {})
        }
        compose.onNodeWithText(text(R.string.restricted_title)).assertExists()
        compose.onNodeWithText(text(R.string.counter_total)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.tester_open_accessibility)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.compare_tab)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.floating_bar)).assertDoesNotExist()
    }

    @Test fun testerCounterShowsTotalPerAppCountsAndResetsOnlyOnRequest() {
        val actions = mutableListOf<MothAction>()
        compose.setContent {
            MothApp(configured.copy(permissions = MothPermissionsUi(testerAvailable = true, testerOn = true),
                tally = listOf("com.instagram.android" to 12L, "com.google.android.youtube" to 5L,
                    "com.facebook.katana" to 3L, "com.instagram.barcelona" to 4L, "com.twitter.android" to 2L)), actions::add)
        }
        compose.onNodeWithContentDescription(context.getString(R.string.counter_total_accessible, 26L)).assertExists()
        compose.onNodeWithText(text(R.string.app_instagram)).assertExists()
        compose.onNodeWithText(text(R.string.app_youtube)).assertExists()
        compose.onNodeWithText(text(R.string.app_facebook)).assertExists()
        compose.onNodeWithText(text(R.string.app_threads)).assertExists()
        compose.onNodeWithText(text(R.string.app_x)).assertExists()
        compose.runOnIdle { assertTrue(actions.isEmpty()) }
        compose.onNodeWithText(text(R.string.counter_reset)).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(MothAction.ResetTally), actions) }
    }

    @Test fun testerCounterOffShowsTheDisclosureBeforeAnySettingsAction() {
        val actions = mutableListOf<MothAction>()
        compose.setContent { MothApp(configured.copy(permissions = MothPermissionsUi(testerAvailable = true)), actions::add) }
        // The prominent disclosure is the first thing; nothing has opened a settings page yet.
        compose.onNodeWithText(text(R.string.counter_disclosure_title)).assertIsDisplayed()
        compose.runOnIdle { assertTrue(actions.isEmpty()) }
        compose.onNodeWithText(text(R.string.counter_disclosure_agree)).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(MothAction.AgreeCounterDisclosure), actions) }
    }

    @Test fun testerCounterOffAfterTheDisclosureOffersTurnItOn() {
        val actions = mutableListOf<MothAction>()
        val agreed = MothPermissionsUi(testerAvailable = true, setup = SetupProgress(disclosureAgreed = true))
        compose.setContent { MothApp(configured.copy(permissions = agreed), actions::add) }
        compose.onNodeWithText(text(R.string.setup_turn_on_title)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.setup_open_settings)).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(MothAction.TurnOnCounter), actions) }
    }

    @Test fun testerSwitchedOnButNotRunningShowsTheStoppedCard() {
        val actions = mutableListOf<MothAction>()
        val stopped = MothPermissionsUi(testerAvailable = true, testerOn = true, running = false, graceOver = true)
        compose.setContent { MothApp(configured.copy(permissions = stopped), actions::add) }
        compose.onNodeWithText(text(R.string.setup_stopped_title)).assertIsDisplayed()
    }

    @Test fun deletingLocalDataRequiresConfirmationAndEmitsOnlyAfterConfirming() {
        val actions = mutableListOf<MothAction>()
        compose.setContent { MothTheme(MothTheme.LIGHT) { PrivacyScreen(configured, actions::add) } }
        compose.onNodeWithText(text(R.string.privacy_delete)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.privacy_delete_title)).assertExists()
        compose.runOnIdle { assertTrue(actions.isEmpty()) }
        compose.onNodeWithText(text(R.string.cancel_label)).performClick()
        compose.runOnIdle { assertTrue(actions.isEmpty()) }
        compose.onNodeWithText(text(R.string.privacy_delete)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.delete_label)).performClick()
        compose.runOnIdle { assertEquals(listOf(MothAction.DeleteAllData), actions) }
    }

    @Test fun recoveryAtLargeTextStartsAtTheHeadingAndKeepsItsControlsReachable() {
        val actions = mutableListOf<MothAction>()
        val state = mutableStateOf(configured.copy(
            preferences = configured.preferences.copy(onboardingCompleted = false),
            settingsRecoveryRequired = true,
            historyUnavailable = true,
            notice = text(R.string.notice_settings_unreadable),
        ))
        // Production composables in a constrained fixture; native-window configuration
        // and controller persistence have separate instrumentation coverage.
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                Box(Modifier.width(320.dp).fillMaxHeight().testTag("settings-recovery-viewport")) {
                    MothApp(state.value, actions::add)
                }
            }
        }
        val heading = compose.onNodeWithText(text(R.string.settings_recovery_title))
        heading.assertIsDisplayed()
        val viewport = compose.onNodeWithTag("settings-recovery-viewport").getUnclippedBoundsInRoot()
        val headingBounds = heading.getUnclippedBoundsInRoot()
        assertEquals("The recovery fixture must be 320dp wide", 320f,
            viewport.right.value - viewport.left.value, 0.5f)
        assertTrue("The initial heading must fit inside the visible viewport",
            headingBounds.left >= viewport.left && headingBounds.right <= viewport.right &&
                headingBounds.top >= viewport.top && headingBounds.bottom <= viewport.bottom)
        compose.onNodeWithText(text(R.string.start_setup)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.compare_tab)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.settings_tab)).assertDoesNotExist()

        // A recovery lock must also precede navigation on a previously configured install.
        compose.runOnIdle {
            state.value = state.value.copy(preferences = state.value.preferences.copy(onboardingCompleted = true))
            assertTrue(actions.isEmpty())
        }
        heading.assertIsDisplayed()
        compose.onNodeWithText(text(R.string.compare_tab)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.settings_tab)).assertDoesNotExist()

        compose.onNodeWithText(text(R.string.settings_recovery_retry))
            .performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(listOf(MothAction.RetrySettings), actions) }
        compose.onNodeWithText(text(R.string.settings_recovery_reset))
            .performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText(text(R.string.settings_recovery_reset_title)).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(MothAction.RetrySettings), actions) }
        compose.onNodeWithText(text(R.string.cancel_label)).performClick()
        compose.onNodeWithText(text(R.string.settings_recovery_reset_title)).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(MothAction.RetrySettings), actions) }
        compose.onNodeWithText(text(R.string.settings_recovery_reset))
            .performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.delete_label)).performClick()
        compose.runOnIdle { assertEquals(listOf(MothAction.RetrySettings, MothAction.DeleteAllData), actions) }
    }

    @Test fun staleSyntheticSnapshotDoesNotExposeItsOldBand() = assertSuppressed(
        LabStatus.STALE, LabScenario.STALE, R.string.city_stale,
    )

    @Test fun sparseSyntheticCohortDoesNotExposeAnAttachedBand() = assertSuppressed(
        LabStatus.SPARSE, LabScenario.SPARSE, R.string.city_sparse,
    )

    private fun assertSuppressed(status: LabStatus, scenario: LabScenario, message: Int) {
        val state = configured.copy(comparison = MothComparisonUi(
            labAvailable = true, labStatus = status, labScenario = scenario,
            labBandLower = 60, labBandUpper = 70,
        ))
        compose.setContent { MothTheme(MothTheme.LIGHT) { ComparisonScreen(state, {}) } }
        compose.onNodeWithText(text(message)).assertExists()
        compose.onNodeWithText(context.getString(R.string.city_band, 60, 70)).assertDoesNotExist()
    }
}
