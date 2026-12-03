package com.moth.app.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.moth.app.R

// Debug-only review fixtures. These never seed application preferences, history or networking.
private val previewPreferences = MothPreferencesUi(
    onboardingCompleted = true,
    ageBand = AgeBand.ADULT_18_24,
    residence = ResidenceRegion.INDIA,
    reducedMotion = true,
    haptics = false,
)
private val previewState = MothUiState(preferences = previewPreferences)
// Synthetic counts for layout review only; real counts come from the tester service at run time.
private val previewTesterState = previewState.copy(
    permissions = MothPermissionsUi(testerAvailable = true, testerOn = true),
    tally = listOf("com.instagram.android" to 128L, "com.google.android.youtube" to 41L),
)

@Composable
private fun SyntheticReviewFrame(content: @Composable () -> Unit) {
    MothTheme(MothTheme.SYSTEM) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column {
                Text("SYNTHETIC REVIEW FIXTURE", Modifier.fillMaxWidth().padding(8.dp),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                content()
            }
        }
    }
}

@Preview(name = "Onboarding light", widthDp = 360, heightDp = 800)
@Composable
fun PreviewOnboarding() = MothApp(MothUiState(), {})

@Preview(name = "Today empty light", widthDp = 360, heightDp = 800)
@Composable
fun PreviewTodayEmpty() = MothApp(previewState, {})

@Preview(name = "Today empty dark", widthDp = 360, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewTodayDark() = MothApp(previewState, {})

@Preview(name = "Today narrow 200 percent text", widthDp = 320, heightDp = 720, fontScale = 2f)
@Composable
fun PreviewTodayLargeText() = MothApp(previewState, {})

@Preview(name = "SYNTHETIC tester counter", widthDp = 360, heightDp = 900)
@Composable
fun PreviewCounter() = SyntheticReviewFrame { TodayScreen(previewTesterState, {}, {}) }

@Preview(name = "SYNTHETIC tester counter off, 200 percent text", widthDp = 320, heightDp = 1200, fontScale = 2f)
@Composable
fun PreviewCounterOffLargeText() = SyntheticReviewFrame {
    TodayScreen(previewState.copy(permissions = MothPermissionsUi(testerAvailable = true)), {}, {})
}

@Preview(name = "Settings narrow 200 percent text", widthDp = 320, heightDp = 720, fontScale = 2f)
@Composable
fun PreviewSettingsLargeText() = SyntheticReviewFrame { SettingsScreen(previewState, {}) }

@Preview(name = "Privacy", widthDp = 360, heightDp = 800)
@Composable
fun PreviewPrivacy() = SyntheticReviewFrame { PrivacyScreen(previewState, {}) }

@Preview(name = "City gated", widthDp = 360, heightDp = 800)
@Composable
fun PreviewCityGated() = SyntheticReviewFrame { ComparisonScreen(previewState, {}) }

@Preview(name = "SYNTHETIC city stale", widthDp = 360, heightDp = 1000)
@Composable
fun PreviewCityStale() = SyntheticReviewFrame {
    ComparisonScreen(previewState.copy(comparison = MothComparisonUi(
        labAvailable = true, labStatus = LabStatus.STALE, labScenario = LabScenario.STALE,
    )), {})
}

@Preview(name = "Overlay controls narrow", widthDp = 320, heightDp = 800)
@Composable
fun PreviewOverlay() = SyntheticReviewFrame { OverlayScreen(previewState, {}) }

@Preview(name = "RTL narrow 200 percent text", widthDp = 320, heightDp = 720, fontScale = 2f, locale = "ar")
@Composable
fun PreviewRtlLargeText() = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    MothApp(previewState, {})
}

@Preview(name = "Under thirteen informational route", widthDp = 360, heightDp = 800)
@Composable
fun PreviewUnderThirteen() = MothApp(previewState.copy(preferences = previewPreferences.copy(ageBand = AgeBand.UNDER_13)), {})

@Preview(name = "Onboarding narrow 200 percent text", widthDp = 320, heightDp = 720, fontScale = 2f)
@Composable
fun PreviewOnboardingLargeText() = MothApp(MothUiState(), {})

@Preview(name = "Age and region configuration", widthDp = 360, heightDp = 900)
@Composable
fun PreviewAgeRegion() = SyntheticReviewFrame { MothPage { AgeRegionContent(previewPreferences, {}) } }

@Preview(name = "Accessibility settings", widthDp = 360, heightDp = 800)
@Composable
fun PreviewAccessibility() = SyntheticReviewFrame { AccessibilityScreen(previewState, {}) }

@Preview(name = "About and licensing", widthDp = 360, heightDp = 900)
@Composable
fun PreviewAbout() = SyntheticReviewFrame { AboutScreen(previewState, openNotices = {}) }

@Preview(name = "SYNTHETIC populated Today", widthDp = 360, heightDp = 1000)
@Composable
fun PreviewTodayPopulated() = SyntheticReviewFrame {
    MothApp(previewTesterState, {})
}

@Preview(name = "SYNTHETIC notices reader", widthDp = 360, heightDp = 800)
@Composable
fun PreviewNotices() = SyntheticReviewFrame {
    NoticesScreen(previewState.copy(thirdPartyNotices =
        "SYNTHETIC TEXT FOR LAYOUT REVIEW\n\nThis preview checks paragraph wrapping and selection. It is not the application's legal notice inventory.\n\nThe installed application reads its actual notices from a bundled local asset."), {})
}

@Preview(name = "Notices error narrow 200 percent text", widthDp = 320, heightDp = 900, fontScale = 2f)
@Composable
fun PreviewNoticesError() = SyntheticReviewFrame {
    NoticesScreen(previewState.copy(noticesError = true), {})
}

@Preview(name = "Settings recovery light", widthDp = 360, heightDp = 800)
@Composable
fun PreviewSettingsRecovery() = MothApp(previewState.copy(
    settingsRecoveryRequired = true, historyUnavailable = true,
    notice = stringResource(R.string.notice_settings_unreadable),
), {})

@Preview(name = "Settings recovery narrow 200 percent text", widthDp = 320, heightDp = 720, fontScale = 2f)
@Composable
fun PreviewSettingsRecoveryLargeText() = MothApp(previewState.copy(
    settingsRecoveryRequired = true, historyUnavailable = true,
    notice = stringResource(R.string.notice_settings_unreadable),
), {})

@Preview(name = "Settings recovery dark", widthDp = 360, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewSettingsRecoveryDark() = MothApp(previewState.copy(
    settingsRecoveryRequired = true, historyUnavailable = true,
    notice = stringResource(R.string.notice_settings_unreadable),
), {})

@Preview(name = "Privacy unavailable history", widthDp = 360, heightDp = 1200)
@Composable
fun PreviewPrivacyHistoryUnavailable() = SyntheticReviewFrame {
    PrivacyScreen(previewState.copy(historyUnavailable = true), {})
}
