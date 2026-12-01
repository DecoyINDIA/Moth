package com.moth.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.moth.app.R

/** Settings must be verified before onboarding or any history/navigation surface is exposed. */
@Composable
internal fun MothRecoveryScreen(state: MothUiState, onAction: (MothAction) -> Unit) {
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        Box(Modifier.fillMaxSize().padding(insets)) {
            MothPage {
                MothMark(size = 64.dp)
                PageHeading(stringResource(R.string.settings_recovery_title), stringResource(R.string.settings_recovery_body))
                state.notice?.let { notice ->
                    // Retry/reset outcomes stay in the scrollable page rather than covering its controls.
                    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                        MothNotice(stringResource(R.string.settings_recovery_status), notice, Glyph.PRIVACY)
                    }
                }
                MothPrimaryButton(stringResource(R.string.settings_recovery_retry), { onAction(MothAction.RetrySettings) })
                MothSecondaryButton(stringResource(R.string.settings_recovery_reset), { confirmReset = true })
                Text(stringResource(R.string.settings_recovery_reset_summary), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (confirmReset) ConfirmDeleteDialog(
        stringResource(R.string.settings_recovery_reset_title),
        stringResource(R.string.settings_recovery_reset_body),
        { onAction(MothAction.DeleteAllData) },
        { confirmReset = false },
    )
}
