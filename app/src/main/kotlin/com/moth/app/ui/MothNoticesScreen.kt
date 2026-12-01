package com.moth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moth.app.R

/** Displays the bundled text supplied by the root IO loader; never fetches a remote license. */
@Composable
internal fun NoticesScreen(state: MothUiState, onAction: (MothAction) -> Unit) {
    LaunchedEffect(Unit) {
        if (state.thirdPartyNotices == null && !state.noticesLoading && !state.noticesError) onAction(MothAction.LoadThirdPartyNotices)
    }
    if (state.noticesError) {
        MothPage {
            MothNotice(stringResource(R.string.notices_error_title), stringResource(R.string.notices_error_body))
            MothPrimaryButton(stringResource(R.string.notices_retry), { onAction(MothAction.LoadThirdPartyNotices) }, enabled = !state.noticesLoading)
        }
    } else if (state.noticesLoading || state.thirdPartyNotices == null) {
        MothPage {
            PageHeading(stringResource(R.string.notices_loading))
            CircularProgressIndicator()
        }
    } else {
        val paragraphs = remember(state.thirdPartyNotices) { state.thirdPartyNotices.split("\n\n") }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            SelectionContainer {
                LazyColumn(
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item { PageHeading(stringResource(R.string.about_licenses), stringResource(R.string.notices_body)) }
                    items(paragraphs) { paragraph ->
                        Text(paragraph, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
