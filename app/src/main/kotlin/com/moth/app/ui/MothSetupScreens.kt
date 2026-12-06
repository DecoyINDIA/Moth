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
                        AgeContent(state.preferences, onAction)
                        when (state.preferences.ageBand) {
                            AgeBand.UNDER_13 -> MothPrimaryButton(stringResource(R.string.privacy_read), { onAction(MothAction.CompleteOnboarding) })
                            AgeBand.AGE_13_PLUS -> MothPrimaryButton(stringResource(R.string.continue_label), { step = 2 })
                            AgeBand.UNKNOWN -> Unit // AgeContent's confirm button is the way on.
                        }
                    }
                    else -> {
                        PageHeading(stringResource(R.string.access_title), stringResource(R.string.access_body))
                        if (state.permissions.testerAvailable) {
                            // One screen at a time, chosen from the phone's real state; each has its own way on or out.
                            CounterSetupStep(state, onboarding = true, onAction = onAction, onSkipSetup = { onAction(MothAction.CompleteOnboarding) })
                        } else {
                            PermissionEducation(state, onAction)
                            MothPrimaryButton(stringResource(R.string.begin_local), { onAction(MothAction.CompleteOnboarding) })
                        }
                    }
                }
            }
        }
    }
}

/**
 * The only personal question Moth asks: is the person 13 or older. Both answers are offered side by side with the
 * same weight, and changing an answer goes through the same neutral question, never a button towards the older one.
 */
@Composable
internal fun AgeContent(preferences: MothPreferencesUi, onAction: (MothAction) -> Unit) {
    var asking by rememberSaveable { mutableStateOf(false) }
    PageHeading(stringResource(R.string.age_title), stringResource(R.string.age_body))
    when (preferences.ageBand) {
        AgeBand.UNKNOWN -> AgeAnswers(onAction)
        AgeBand.AGE_13_PLUS -> MothNotice(stringResource(R.string.age_confirmed_title), stringResource(R.string.age_confirmed_body), Glyph.PRIVACY)
        AgeBand.UNDER_13 -> MothNotice(stringResource(R.string.restricted_title), stringResource(R.string.restricted_body), Glyph.PRIVACY)
    }
    if (preferences.ageBand != AgeBand.UNKNOWN) MothSecondaryButton(stringResource(R.string.age_change), { asking = true })
    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(stringResource(R.string.age_title)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.age_change_consequence))
            AgeAnswers { asking = false; onAction(it) }
        } },
        confirmButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.cancel_label)) } },
    )
}

/** The two answers, equally weighted. Under 13 erases local data, so it asks once more. */
@Composable
private fun AgeAnswers(onAction: (MothAction) -> Unit) {
    var confirmUnder13 by rememberSaveable { mutableStateOf(false) }
    MothSecondaryButton(stringResource(R.string.age_confirm_13_plus), { onAction(MothAction.SetAgeBand(AgeBand.AGE_13_PLUS)) })
    MothSecondaryButton(stringResource(R.string.age_under13_button), { confirmUnder13 = true })
    if (confirmUnder13) AlertDialog(
        onDismissRequest = { confirmUnder13 = false },
        title = { Text(stringResource(R.string.age_under13_button)) },
        text = { Text(stringResource(R.string.age_change_consequence)) },
        confirmButton = { TextButton(onClick = { confirmUnder13 = false; onAction(MothAction.SetAgeBand(AgeBand.UNDER_13)) }) { Text(stringResource(R.string.age_under13_confirm)) } },
        dismissButton = { TextButton(onClick = { confirmUnder13 = false }) { Text(stringResource(R.string.cancel_label)) } },
    )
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
