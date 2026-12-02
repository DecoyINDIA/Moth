package com.moth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import com.moth.app.R

@Composable
internal fun SettingsScreen(state: MothUiState, navigate: (MothRoute) -> Unit) {
    val restricted = state.preferences.ageBand == AgeBand.UNDER_13
    MothPage {
        PageHeading(stringResource(R.string.settings_title))
        Column {
            SectionHeading(stringResource(R.string.settings_appearance))
            MothRow(stringResource(R.string.age_region_settings), "${ageLabel(state.preferences.ageBand)} · ${regionLabel(state.preferences.residence)}", Glyph.PRIVACY) { navigate(MothRoute.PROFILE) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (!restricted) {
                MothRow(stringResource(R.string.voice_settings), voiceLabel(state.preferences.voicePack), Glyph.VOICE) { navigate(MothRoute.VOICE) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MothRow(stringResource(R.string.accessibility_settings), glyph = Glyph.ACCESSIBILITY) { navigate(MothRoute.ACCESSIBILITY) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Column {
            SectionHeading(stringResource(R.string.settings_controls))
            if (!restricted) {
                MothRow(stringResource(R.string.supported_feeds), glyph = Glyph.FEEDS) { navigate(MothRoute.FEEDS) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MothRow(stringResource(R.string.floating_bar), glyph = Glyph.OVERLAY) { navigate(MothRoute.OVERLAY) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MothRow(stringResource(R.string.city_comparison), cityLabel(state.comparison.city), Glyph.CITY) { navigate(MothRoute.CITY) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            MothRow(stringResource(R.string.privacy_settings), glyph = Glyph.PRIVACY) { navigate(MothRoute.PRIVACY) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (!restricted) {
                MothRow(stringResource(R.string.troubleshooting_settings), glyph = Glyph.HELP) { navigate(MothRoute.HELP) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        MothRow(stringResource(R.string.settings_product), stringResource(R.string.about_version, state.versionName), Glyph.ABOUT) { navigate(MothRoute.ABOUT) }
    }
}

@Composable
internal fun PrivacyScreen(state: MothUiState, onAction: (MothAction) -> Unit) {
    var retentionPicker by rememberSaveable { mutableStateOf(false) }
    var deleteConfirm by rememberSaveable { mutableStateOf(false) }
    val restricted = state.preferences.ageBand == AgeBand.UNDER_13
    MothPage {
        PageHeading(stringResource(R.string.privacy_title))
        MothNotice(
            stringResource(R.string.privacy_data_title),
            stringResource(R.string.privacy_local_data),
            Glyph.PRIVACY,
            emphasized = true,
            titleIsHeading = true,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.historyUnavailable) {
                MothNotice(stringResource(R.string.privacy_history_unavailable_title), stringResource(R.string.privacy_history_unavailable_body), Glyph.PRIVACY)
            } else {
                Text(pluralStringResource(R.plurals.session_count, state.sessions.size, state.sessions.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(stringResource(R.string.privacy_network_title))
            Text(stringResource(R.string.privacy_network_body), style = MaterialTheme.typography.bodyLarge)
        }
        if (!restricted) {
            Column {
                MothRow(stringResource(R.string.privacy_retention), if (state.preferences.retentionDays == 0) stringResource(R.string.retention_none) else pluralStringResource(R.plurals.retention_days, state.preferences.retentionDays, state.preferences.retentionDays), Glyph.HISTORY) { retentionPicker = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MothSecondaryButton(stringResource(if (state.exportBusy) R.string.privacy_exporting else R.string.privacy_export), { onAction(MothAction.ExportData) }, enabled = !state.exportBusy && !state.historyUnavailable)
                Text(stringResource(R.string.privacy_export_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SectionHeading(stringResource(R.string.access_title))
            PermissionEducation(state, onAction)
            MothSecondaryButton(stringResource(R.string.refresh_permissions), { onAction(MothAction.RefreshPermissions) })
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        TextButton(onClick = { deleteConfirm = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text(stringResource(R.string.privacy_delete), color = MaterialTheme.colorScheme.error) }
        Text(stringResource(R.string.privacy_permission_notice), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (retentionPicker) ChoiceDialog(
        stringResource(R.string.privacy_retention),
        listOf(0, 7, 14, 30).map { it to if (it == 0) stringResource(R.string.retention_none) else pluralStringResource(R.plurals.retention_days, it, it) },
        state.preferences.retentionDays, { onAction(MothAction.SetRetentionDays(it)) }, { retentionPicker = false },
        description = stringResource(R.string.retention_consequence),
    )
    if (deleteConfirm) ConfirmDeleteDialog(stringResource(R.string.privacy_delete_title), stringResource(R.string.privacy_delete_body), { onAction(MothAction.DeleteAllData) }, { deleteConfirm = false })
}

@Composable
internal fun AccessibilityScreen(state: MothUiState, onAction: (MothAction) -> Unit) {
    MothPage {
        PageHeading(stringResource(R.string.accessibility_title))
        SectionHeading(stringResource(R.string.theme_label))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MothTheme.entries.forEach { theme ->
                ChoiceRow(stringResource(when (theme) { MothTheme.SYSTEM -> R.string.theme_system; MothTheme.LIGHT -> R.string.theme_light; MothTheme.DARK -> R.string.theme_dark }), selected = theme == state.preferences.theme) { onAction(MothAction.SetTheme(theme)) }
            }
        }
        Column {
            MothSwitch(stringResource(R.string.reduce_motion), stringResource(R.string.reduce_motion_body), state.preferences.reducedMotion) { onAction(MothAction.SetReducedMotion(it)) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MothSwitch(stringResource(R.string.haptics_label), stringResource(R.string.haptics_body), state.preferences.haptics) { onAction(MothAction.SetHaptics(it)) }
        }
        Text(stringResource(R.string.accessibility_detail), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun HelpScreen(state: MothUiState, onAction: (MothAction) -> Unit) {
    MothPage {
        PageHeading(stringResource(R.string.troubleshooting_title))
        val questions = listOf(
            R.string.troubleshoot_measurement_title to R.string.troubleshoot_measurement_body,
            R.string.troubleshoot_permissions_title to R.string.troubleshoot_permissions_body,
            R.string.troubleshoot_timer_title to R.string.troubleshoot_timer_body,
            R.string.troubleshoot_city_title to R.string.troubleshoot_city_body,
            R.string.troubleshoot_offline_title to R.string.troubleshoot_offline_body,
        )
        questions.forEach { (title, body) ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeading(stringResource(title))
                Text(stringResource(body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        PermissionEducation(state, onAction)
        MothSecondaryButton(stringResource(R.string.refresh_permissions), { onAction(MothAction.RefreshPermissions) })
    }
}

@Composable
internal fun AboutScreen(state: MothUiState, openNotices: () -> Unit) {
    MothPage {
        MothLogo(contentDescription = stringResource(R.string.app_name))
        PageHeading(stringResource(R.string.about_title), stringResource(R.string.about_body))
        Text(stringResource(R.string.brand_line), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.about_version, state.versionName), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MothNotice(stringResource(R.string.test_build_label), stringResource(R.string.about_status))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(stringResource(R.string.about_research))
            Text(stringResource(R.string.about_research_body), style = MaterialTheme.typography.bodyLarge)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(stringResource(R.string.about_policy_title))
            Text(stringResource(R.string.about_policy_body), style = MaterialTheme.typography.bodyLarge)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(stringResource(R.string.about_licenses))
            Text(stringResource(R.string.about_license_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            MothSecondaryButton(stringResource(R.string.notices_open), openNotices)
        }
    }
}
