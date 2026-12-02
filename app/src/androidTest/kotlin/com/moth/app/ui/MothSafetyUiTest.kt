package com.moth.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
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
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
        onboardingCompleted = true, ageBand = AgeBand.ADULT_18_24,
        reducedMotion = true, haptics = false,
    ))

    @Test fun audiowideClockFitsNarrowLargeTextForRepresentativeDurations() {
        val seconds = mutableStateOf(0L)
        val scale = mutableStateOf(1f)
        val width = mutableStateOf(228)
        var layout: TextLayoutResult? = null
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = scale.value)) {
                MothTheme(MothTheme.LIGHT) {
                    Box(Modifier.width(width.value.dp)) {
                        MothClock(seconds.value, MetricKind.MANUAL_TIME, onTextLayout = { layout = it })
                    }
                }
            }
        }
        for (clockWidth in listOf(148, 228)) for (fontScale in listOf(1f, 2f)) {
            for (value in listOf(0L, 5999L, 360000L)) {
                compose.runOnIdle { width.value = clockWidth; scale.value = fontScale; seconds.value = value }
                compose.waitForIdle()
                compose.runOnIdle {
                    val result = requireNotNull(layout) { "Clock did not lay out: $value at $fontScale" }
                    assertEquals(clockText(value), result.layoutInput.text.text)
                    assertEquals(1, result.lineCount)
                    assertTrue("Clock overflowed: $value at $fontScale", !result.hasVisualOverflow)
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
                        timer = MothTimerUi(TimerPhase.RUNNING, 6000, MetricKind.MANUAL_TIME)), {})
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
        compose.onNodeWithText(text(R.string.age_region_title)).assertExists()
        compose.runOnIdle { assertTrue(actions.isEmpty()) }
    }

    @Test fun underThirteenHasNoTimerOrComparisonAffordance() {
        compose.setContent {
            MothApp(configured.copy(preferences = configured.preferences.copy(ageBand = AgeBand.UNDER_13),
                comparison = MothComparisonUi(labAvailable = true)), {})
        }
        compose.onNodeWithText(text(R.string.restricted_title)).assertExists()
        compose.onNodeWithText(text(R.string.timer_start)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.city_comparison)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.manual_timer_title)).assertDoesNotExist()
    }

    @Test fun manualTimerHasExplicitAccessibleProvenance() {
        compose.setContent {
            MothApp(configured.copy(timer = MothTimerUi(TimerPhase.RUNNING, 65, MetricKind.MANUAL_TIME)), {})
        }
        val duration = context.resources.getQuantityString(R.plurals.duration_minutes_seconds, 5, 1, 5)
        val description = context.getString(R.string.timer_accessible, duration, text(R.string.metric_manual))
        compose.onNodeWithContentDescription(description).assertExists()
        compose.onNodeWithText(text(R.string.manual_timer_description)).assertExists()
        compose.onNodeWithText(text(R.string.metric_feed)).assertDoesNotExist()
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
        compose.onNodeWithText(text(R.string.history_tab)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.settings_tab)).assertDoesNotExist()

        // A recovery lock must also precede navigation on a previously configured install.
        compose.runOnIdle {
            state.value = state.value.copy(preferences = state.value.preferences.copy(onboardingCompleted = true))
            assertTrue(actions.isEmpty())
        }
        heading.assertIsDisplayed()
        compose.onNodeWithText(text(R.string.history_tab)).assertDoesNotExist()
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

    @Test fun retentionChoiceUsesTheSameSupportedBoundaryAsPersistence() {
        val actions = mutableListOf<MothAction>()
        compose.setContent { MothTheme(MothTheme.LIGHT) { PrivacyScreen(configured, actions::add) } }
        compose.onNodeWithText(text(R.string.privacy_retention)).performScrollTo().performClick()
        val fourteen = context.resources.getQuantityString(R.plurals.retention_days, 14, 14)
        compose.onNodeWithText(fourteen).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(MothAction.SetRetentionDays(14)), actions) }
    }

    @Test fun dailyRecapOpensItsSessionAndDoneReturnsToThatDay() {
        val actions = mutableListOf<MothAction>()
        val session = MothSessionUi("synthetic-navigation-fixture", 1_796_118_000_000,
            65, MetricKind.MANUAL_TIME)
        compose.setContent { MothApp(configured.copy(sessions = listOf(session)), actions::add) }
        compose.onNodeWithText(text(R.string.history_tab)).performClick()
        compose.onNodeWithText(text(R.string.daily_recap_title)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.daily_day_rule)).assertExists()
        compose.onNodeWithText(timeLabel(session.startedAtEpochMillis)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.done_label)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.daily_day_rule)).assertExists()
        compose.runOnIdle { assertTrue("Reading recaps must not mutate history", actions.isEmpty()) }
    }

    @Test fun historyMonthFiltersLocalSessionsAndSurvivesRecapNavigation() {
        val actions = mutableListOf<MothAction>()
        val newerDay = LocalDate.of(2026, 11, 4)
        val olderDay = LocalDate.of(2026, 10, 28)
        val zone = ZoneId.systemDefault()
        val newer = MothSessionUi("synthetic-history-newer", newerDay.atStartOfDay(zone).toInstant().toEpochMilli(), 65, MetricKind.MANUAL_TIME)
        val older = MothSessionUi("synthetic-history-older", olderDay.atStartOfDay(zone).toInstant().toEpochMilli(), 120, MetricKind.MANUAL_TIME)
        val locale = context.resources.configuration.locales[0]
        val monthPattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "yMMMM")
        val olderMonthLabel = YearMonth.from(olderDay).format(DateTimeFormatter.ofPattern(monthPattern, locale))
        compose.setContent { MothApp(configured.copy(sessions = listOf(newer, older)), actions::add) }

        compose.onNodeWithText(text(R.string.history_tab)).performClick()
        compose.onNodeWithText(text(R.string.history_period)).performClick()
        compose.onNodeWithText(olderMonthLabel).performScrollTo().performClick()
        compose.onNodeWithText(DailyRecaps.dateLabel(newerDay.toString())).assertDoesNotExist()
        compose.onNodeWithText(DailyRecaps.dateLabel(olderDay.toString())).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.daily_day_rule)).assertExists()
        compose.onNodeWithContentDescription(text(R.string.back_label)).performClick()
        compose.onNodeWithText(olderMonthLabel).assertExists()
        compose.onNodeWithText(text(R.string.history_period)).performClick()
        compose.onNodeWithText(text(R.string.history_all_months)).performScrollTo().performClick()
        compose.onNodeWithText(DailyRecaps.dateLabel(newerDay.toString())).assertExists()
        compose.runOnIdle { assertTrue(actions.isEmpty()) }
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
