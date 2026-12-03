package com.moth.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.moth.app.R

@Composable
internal fun OnboardingScreen(state: MothUiState, onAction: (MothAction) -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val under13 = state.preferences.ageBand == AgeBand.UNDER_13
    // Eligibility may arrive after a queued Continue tap. Guard this render, not only a later effect.
    val visibleStep = if (under13) step.coerceAtMost(1) else step
    LaunchedEffect(under13, step) {
        if (under13 && step > 1) step = 1
    }
    val notices = remember { SnackbarHostState() }
    LaunchedEffect(state.notice) {
        state.notice?.let { notices.showSnackbar(it, withDismissAction = true); onAction(MothAction.DismissNotice) }
    }
    BackHandler(enabled = visibleStep > 0) { step = visibleStep - 1 }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(notices) },
        topBar = {
            if (visibleStep > 0) Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val back = stringResource(R.string.back_label)
                    IconButton(onClick = { step = visibleStep - 1 }, modifier = Modifier.semantics { contentDescription = back }) { MothGlyph(Glyph.BACK) }
                    Text(stringResource(R.string.step_label, visibleStep, 2), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
                }
                LinearProgressIndicator(progress = { visibleStep / 2f }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            MothPage {
                when (visibleStep) {
                    0 -> {
                        Spacer(Modifier.height(16.dp))
                        MothLogo(contentDescription = stringResource(R.string.app_name))
                        Text(stringResource(R.string.brand_title), style = MaterialTheme.typography.displayMedium)
                        Text(stringResource(R.string.welcome_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.brand_line), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        MothPrimaryButton(stringResource(R.string.start_setup), { step = 1 })
                        MothNotice(stringResource(R.string.test_build_label), stringResource(R.string.about_status))
                    }
                    1 -> {
                        AgeRegionContent(state.preferences, onAction)
                        MothPrimaryButton(stringResource(if (under13) R.string.privacy_read else R.string.continue_label), {
                            if (under13) onAction(MothAction.CompleteOnboarding) else step = 2
                        })
                    }
                    else -> {
                        PageHeading(stringResource(R.string.access_title), stringResource(R.string.access_body))
                        if (state.permissions.testerAvailable) TesterCounterSetup(state.permissions.testerOn, onAction)
                        else PermissionEducation(state, onAction)
                        MothPrimaryButton(stringResource(R.string.begin_local), { onAction(MothAction.CompleteOnboarding) })
                    }
                }
            }
        }
    }
}

@Composable
internal fun AgeRegionContent(preferences: MothPreferencesUi, onAction: (MothAction) -> Unit) {
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    PageHeading(stringResource(R.string.age_region_title), stringResource(R.string.age_region_body))
    Column {
        MothRow(stringResource(R.string.age_label), ageLabel(preferences.ageBand)) { picker = "age" }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        MothRow(stringResource(R.string.region_label), regionLabel(preferences.residence)) { picker = "region" }
    }
    when (preferences.ageBand) {
        AgeBand.UNDER_13 -> MothNotice(stringResource(R.string.restricted_title), stringResource(R.string.restricted_body), Glyph.PRIVACY)
        AgeBand.UNKNOWN -> Text(stringResource(R.string.unknown_age_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        AgeBand.TEEN_13_15, AgeBand.TEEN_16_17 -> MothNotice(stringResource(R.string.local_label), stringResource(R.string.teen_gate_body), Glyph.PRIVACY)
        else -> Unit
    }
    if (picker == "age") ChoiceDialog(stringResource(R.string.age_label), AgeBand.entries.map { it to ageLabel(it) }, preferences.ageBand, { onAction(MothAction.SetAgeBand(it)) }, { picker = null }, description = stringResource(R.string.age_change_consequence))
    if (picker == "region") ChoiceDialog(stringResource(R.string.region_label), ResidenceRegion.entries.map { it to regionLabel(it) }, preferences.residence, { onAction(MothAction.SetResidence(it)) }, { picker = null })
}

@Composable
internal fun PermissionEducation(state: MothUiState, onAction: (MothAction) -> Unit) {
    var disclosure by rememberSaveable { mutableStateOf<PermissionKind?>(null) }
    Column {
        MothRow(stringResource(R.string.permission_accessibility), stringResource(if (state.permissions.testerOn) R.string.permission_on else R.string.permission_off), Glyph.ACCESSIBILITY) { disclosure = PermissionKind.ACCESSIBILITY }
    }
    val permission = disclosure
    if (permission != null) {
        // Only the local tester build has a service to switch on; elsewhere the dialog just explains.
        val canGrant = state.permissions.testerAvailable
        AlertDialog(
            onDismissRequest = { disclosure = null },
            title = { Text(stringResource(R.string.access_disclosure_title)) },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { Text(stringResource(R.string.access_disclosure_body)) } },
            confirmButton = {
                TextButton(onClick = { if (canGrant) onAction(MothAction.OpenPermissionSettings(permission)); disclosure = null }) {
                    Text(stringResource(if (canGrant) R.string.open_android_settings else R.string.close_label))
                }
            },
            dismissButton = { if (canGrant) TextButton(onClick = { disclosure = null }) { Text(stringResource(R.string.cancel_label)) } },
        )
    }
}
