package com.moth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moth.app.R
import com.moth.app.copy.CopyResolver
import com.moth.app.copy.CopyTone
import com.moth.app.copy.PreviewCopyRequest
import com.moth.app.copy.ResearchCopyCatalog

/** A deliberate, labeled preview. This is never called by a count, timer, rank, or notification. */
@Composable
internal fun DraftVoicePreview(preferences: MothPreferencesUi) {
    if (preferences.tone != MothTone.PLAYFUL_PREVIEW) return
    var requested by rememberSaveable(preferences.voicePack, preferences.tone, preferences.ageBand) { mutableStateOf(false) }
    val resolver = remember { CopyResolver(ResearchCopyCatalog.entries) }
    MothSecondaryButton(stringResource(R.string.voice_preview_button), { requested = true })
    if (requested) {
        val age = when (preferences.ageBand) {
            AgeBand.UNKNOWN -> null; AgeBand.UNDER_13 -> 12; AgeBand.TEEN_13_15 -> 13
            AgeBand.TEEN_16_17 -> 16; AgeBand.ADULT_18_24 -> 18; AgeBand.ADULT_25_PLUS -> 25
        }
        val result = resolver.preview(
            PreviewCopyRequest(preferences.voicePack.tag, age, CopyTone.PLAYFUL, explicitlyRequested = true),
            stringResource(R.string.voice_preview_plain),
        )
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (result.draftPreview) R.string.draft_label else R.string.voice_plain_fallback), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(result.text, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}
