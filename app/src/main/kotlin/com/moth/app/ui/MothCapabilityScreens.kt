package com.moth.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moth.app.R

@Composable
internal fun FeedsScreen(state: MothUiState, onAction: (MothAction) -> Unit) {
    MothPage {
        PageHeading(stringResource(R.string.feed_title), stringResource(R.string.feed_body))
        if (state.feeds.any { it.status == CapabilityStatus.UNVERIFIED }) MothNotice(stringResource(R.string.feed_gate_title), stringResource(R.string.feed_gate_body), Glyph.FEEDS)
        state.feeds.forEach { feed ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading(feedLabel(feed.kind))
                Text(capabilityLabel(feed.status), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(if (feed.kind == FeedKind.INSTAGRAM_REELS) R.string.feed_instagram_detail else R.string.feed_x_detail), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.detector_version, feed.detectorVersion), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (feed.status == CapabilityStatus.AVAILABLE) {
                    MothSwitch(stringResource(R.string.feed_enable), checked = feed.enabled) { onAction(MothAction.SetFeedEnabled(feed.kind, it)) }
                }
                if (feed.status == CapabilityStatus.PERMISSION_REQUIRED) {
                    MothSecondaryButton(stringResource(R.string.open_android_settings), { onAction(MothAction.OpenPermissionSettings(PermissionKind.ACCESSIBILITY)) })
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Text(stringResource(R.string.measurement_explainer), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PermissionEducation(state, onAction)
        MothSecondaryButton(stringResource(R.string.refresh_permissions), { onAction(MothAction.RefreshPermissions) })
    }
}

@Composable
internal fun OverlayScreen(state: MothUiState, onAction: (MothAction) -> Unit) {
    val prefs = state.preferences
    val anyVisible = prefs.showOverlayTime || prefs.showOverlayCount || prefs.showOverlayComparison
    MothPage {
        PageHeading(stringResource(R.string.overlay_title), stringResource(R.string.overlay_body))
        Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text(stringResource(R.string.overlay_preview_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (prefs.showOverlayCount || prefs.showOverlayTime) Text(
                            listOfNotNull(
                                if (prefs.showOverlayCount) stringResource(R.string.overlay_sample_count) else null,
                                if (prefs.showOverlayTime) stringResource(R.string.overlay_sample_time) else null,
                            ).joinToString(" · "), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (prefs.showOverlayComparison) Text(stringResource(R.string.overlay_sample_city, cityLabel(state.comparison.city)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        if (!anyVisible) Text(stringResource(R.string.overlay_empty), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        Column {
            MothSwitch(stringResource(R.string.overlay_time), stringResource(R.string.overlay_time_detail), prefs.showOverlayTime) { onAction(MothAction.SetOverlayTime(it)) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MothSwitch(stringResource(R.string.overlay_count), stringResource(R.string.overlay_count_detail), prefs.showOverlayCount) { onAction(MothAction.SetOverlayCount(it)) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MothSwitch(stringResource(R.string.overlay_comparison), stringResource(R.string.overlay_comparison_detail), prefs.showOverlayComparison) { onAction(MothAction.SetOverlayComparison(it)) }
        }
        SectionHeading(stringResource(R.string.overlay_edge))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { ChoiceRow(stringResource(R.string.edge_left), selected = prefs.overlayEdge == OverlayEdge.LEFT) { onAction(MothAction.SetOverlayEdge(OverlayEdge.LEFT)) } }
            Column(Modifier.weight(1f)) { ChoiceRow(stringResource(R.string.edge_right), selected = prefs.overlayEdge == OverlayEdge.RIGHT) { onAction(MothAction.SetOverlayEdge(OverlayEdge.RIGHT)) } }
        }
        if (state.overlayPreviewShowing) MothSecondaryButton(stringResource(R.string.hide_overlay_preview), { onAction(MothAction.HideOverlayPreview) })
        else MothPrimaryButton(stringResource(R.string.show_overlay_preview), { onAction(MothAction.ShowOverlayPreview) }, enabled = anyVisible)
        Text(stringResource(R.string.overlay_testing_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PermissionEducation(state, onAction)
    }
}

@Composable
internal fun ComparisonScreen(state: MothUiState, onAction: (MothAction) -> Unit) {
    val latestAction by rememberUpdatedState(onAction)
    DisposableEffect(Unit) { onDispose { latestAction(MothAction.StopComparisonLab) } }
    var showCities by rememberSaveable { mutableStateOf(false) }
    var scenario by rememberSaveable { mutableStateOf(state.comparison.labScenario) }
    val comparison = state.comparison
    MothPage {
        PageHeading(stringResource(R.string.city_title), stringResource(R.string.city_body))
        when (comparison.status) {
            ComparisonStatus.RELEASE_GATED -> MothNotice(stringResource(R.string.city_disabled_title), stringResource(R.string.city_disabled_body), Glyph.PRIVACY)
            ComparisonStatus.AVAILABLE -> {
                val lower = comparison.bandLower
                val upper = comparison.bandUpper
                if (validBand(lower, upper)) {
                    MothNotice(stringResource(R.string.city_live_label), stringResource(R.string.city_available_body), Glyph.CITY, emphasized = true)
                    Text(stringResource(R.string.city_band, requireNotNull(lower), requireNotNull(upper)), style = MaterialTheme.typography.headlineMedium)
                    comparison.cutoffEpochMillis?.let { Text(stringResource(R.string.city_updated, timeLabel(it)), style = MaterialTheme.typography.bodyMedium) }
                } else Text(stringResource(R.string.city_error), style = MaterialTheme.typography.bodyLarge)
            }
            ComparisonStatus.LOADING -> LoadingComparison()
            else -> Text(stringResource(when (comparison.status) {
                ComparisonStatus.OFF -> R.string.city_off; ComparisonStatus.SPARSE -> R.string.city_sparse
                ComparisonStatus.STALE -> R.string.city_stale; ComparisonStatus.OFFLINE -> R.string.city_offline
                else -> R.string.city_error
            }), style = MaterialTheme.typography.bodyLarge)
        }
        Column {
            MothRow(stringResource(R.string.city_select), cityLabel(comparison.city), Glyph.CITY) { showCities = true }
            Text(stringResource(R.string.city_select_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (comparison.labAvailable && state.preferences.ageBand != AgeBand.UNDER_13) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PageHeading(stringResource(R.string.lab_title), stringResource(R.string.lab_body))
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.secondaryContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(R.string.overlay_preview_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(stringResource(R.string.lab_minutes, comparison.labOwnMinutes), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    when (comparison.labStatus) {
                        LabStatus.IDLE -> Text(stringResource(R.string.lab_idle), color = MaterialTheme.colorScheme.onSecondaryContainer)
                        LabStatus.LOADING -> LoadingComparison()
                        LabStatus.READY -> {
                            if (validBand(comparison.labBandLower, comparison.labBandUpper)) Text(stringResource(R.string.city_band, requireNotNull(comparison.labBandLower), requireNotNull(comparison.labBandUpper)), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            else Text(stringResource(R.string.city_error), color = MaterialTheme.colorScheme.onSecondaryContainer)
                            comparison.labCutoffMinutes?.let { Text(stringResource(R.string.lab_cutoff_minutes, it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer) }
                            comparison.labUpdatedEpochMillis?.let { Text(stringResource(R.string.city_updated, timeLabel(it)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer) }
                        }
                        else -> Text(stringResource(when (comparison.labStatus) {
                            LabStatus.SPARSE -> R.string.city_sparse; LabStatus.STALE -> R.string.city_stale
                            LabStatus.OFFLINE -> R.string.city_offline; else -> R.string.city_error
                        }), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LabScenario.entries.forEach { option ->
                    ChoiceRow(stringResource(when (option) { LabScenario.LIVE -> R.string.lab_live; LabScenario.SPARSE -> R.string.lab_sparse; LabScenario.STALE -> R.string.lab_stale; LabScenario.OFFLINE -> R.string.lab_offline }), selected = option == scenario) { scenario = option }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MothSecondaryButton(stringResource(R.string.lab_increase), { onAction(MothAction.SetLabMinutes((comparison.labOwnMinutes + 5).coerceAtMost(720))) }, enabled = comparison.labOwnMinutes < 720 && comparison.labStatus != LabStatus.LOADING)
                MothSecondaryButton(stringResource(R.string.lab_decrease), { onAction(MothAction.SetLabMinutes((comparison.labOwnMinutes - 5).coerceAtLeast(1))) }, enabled = comparison.labOwnMinutes > 1 && comparison.labStatus != LabStatus.LOADING)
                MothPrimaryButton(stringResource(R.string.lab_run), { onAction(MothAction.RunComparisonLab(scenario)) }, enabled = comparison.labStatus != LabStatus.LOADING)
                if (comparison.labStatus != LabStatus.IDLE) MothSecondaryButton(stringResource(R.string.lab_stop), { onAction(MothAction.StopComparisonLab) })
            }
        }
        Spacer(Modifier.height(6.dp))
    }
    if (showCities) ChoiceDialog(stringResource(R.string.city_select), CityChoice.entries.map { it to cityLabel(it) }, comparison.city, { onAction(MothAction.SetCity(it)) }, { showCities = false })
}

private fun validBand(lower: Int?, upper: Int?): Boolean = lower != null && upper != null && lower >= 0 && upper <= 100 && lower < upper

@Composable
private fun LoadingComparison() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        Text(stringResource(R.string.city_loading), style = MaterialTheme.typography.bodyLarge)
    }
}
