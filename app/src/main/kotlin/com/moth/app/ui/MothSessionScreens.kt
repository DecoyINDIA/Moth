package com.moth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moth.app.R
import java.text.NumberFormat

/**
 * Builds with the counter: explains it and opens Android's accessibility settings. Turning it on always passes
 * through the prominent disclosure first, with an affirmative choice, as Google Play requires for a
 * non-accessibility-tool service. Turning it off goes straight to settings.
 */
@Composable
internal fun TesterCounterSetup(on: Boolean, onAction: (MothAction) -> Unit) {
    var disclosing by rememberSaveable { mutableStateOf(false) }
    val appName = stringResource(R.string.app_name)
    MothNotice(
        stringResource(if (on) R.string.tester_counter_on_title else R.string.tester_counter_off_title),
        stringResource(if (on) R.string.tester_counter_on_body else R.string.tester_counter_off_body, appName),
        Glyph.ACCESSIBILITY,
        emphasized = !on,
    )
    if (on) MothSecondaryButton(stringResource(R.string.tester_open_accessibility), { onAction(MothAction.OpenAccessibilitySettings) })
    else MothPrimaryButton(stringResource(R.string.tester_open_accessibility), { disclosing = true })
    if (disclosing) AlertDialog(
        onDismissRequest = { disclosing = false },
        title = { Text(stringResource(R.string.counter_disclosure_title)) },
        text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { Text(stringResource(R.string.counter_disclosure_body)) } },
        confirmButton = {
            TextButton(onClick = { disclosing = false; onAction(MothAction.OpenAccessibilitySettings) }) {
                Text(stringResource(R.string.counter_disclosure_agree))
            }
        },
        dismissButton = { TextButton(onClick = { disclosing = false }) { Text(stringResource(R.string.counter_disclosure_decline)) } },
    )
}

/** The Counter tab: the unverified reel and Shorts count, per app and in total, and the counter's switch. */
@Composable
internal fun TodayScreen(state: MothUiState, onAction: (MothAction) -> Unit, navigate: (MothRoute) -> Unit) {
    val restricted = state.preferences.ageBand == AgeBand.UNDER_13
    MothPage {
        PageHeading(stringResource(R.string.counter_title))
        if (restricted) {
            MothNotice(stringResource(R.string.restricted_title), stringResource(R.string.restricted_body), Glyph.PRIVACY)
            MothPrimaryButton(stringResource(R.string.privacy_read), { navigate(MothRoute.PRIVACY) })
            return@MothPage
        }
        val tester = state.permissions.testerAvailable
        if (tester && state.preferences.ageBand == AgeBand.UNKNOWN) {
            // Counting stays off until the one-tap 13+ confirmation (for example after an update from age bands).
            MothNotice(stringResource(R.string.age_needed_title), stringResource(R.string.age_needed_body), Glyph.PRIVACY)
            MothSecondaryButton(stringResource(R.string.age_answer), { navigate(MothRoute.PROFILE) })
        }
        if (tester && !state.permissions.testerOn) TesterCounterSetup(false, onAction)
        if (tester) CounterPanel(state.tally, onAction)
        else MothNotice(stringResource(R.string.counter_unavailable_title), stringResource(R.string.counter_unavailable_body), Glyph.FEEDS)
        Column {
            MothRow(stringResource(R.string.floating_bar), stringResource(R.string.counter_floating_body), Glyph.OVERLAY) { navigate(MothRoute.OVERLAY) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MothRow(stringResource(R.string.compare_tab), stringResource(R.string.city_disabled_title), Glyph.CITY) { navigate(MothRoute.CITY) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (tester && state.permissions.testerOn) TesterCounterSetup(true, onAction)
    }
}

@Composable
private fun CounterPanel(tally: List<Pair<String, Long>>, onAction: (MothAction) -> Unit) {
    val format = NumberFormat.getIntegerInstance()
    val total = tally.sumOf { it.second }
    SessionPanel {
        SectionHeading(stringResource(R.string.counter_total))
        val fontScale = LocalDensity.current.fontScale
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val showMark = maxWidth >= 232.dp && fontScale < 1.5f
            Row(verticalAlignment = Alignment.CenterVertically) {
                FittedDisplayText(format.format(total), stringResource(R.string.counter_total_accessible, total), Modifier.weight(1f))
                if (showMark) MothMark(size = 66.dp, shape = CircleShape)
            }
        }
        if (tally.isEmpty()) {
            Text(stringResource(R.string.counter_waiting), style = MaterialTheme.typography.bodyLarge)
        } else Column {
            tally.forEach { (app, count) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(appLabel(app), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(format.format(count), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Text(stringResource(R.string.counter_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (total > 0) MothSecondaryButton(stringResource(R.string.counter_reset), { onAction(MothAction.ResetTally) })
    }
}

@Composable
private fun appLabel(packageName: String): String = when (packageName) {
    "com.instagram.android" -> stringResource(R.string.app_instagram)
    "com.google.android.youtube" -> stringResource(R.string.app_youtube)
    "com.facebook.katana" -> stringResource(R.string.app_facebook)
    "com.instagram.barcelona" -> stringResource(R.string.app_threads)
    "com.twitter.android" -> stringResource(R.string.app_x)
    else -> packageName
}

@Composable
internal fun SessionPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(28.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/** Large display text that shrinks to stay complete on one line at any width or font scale. */
@Composable
internal fun FittedDisplayText(text: String, description: String, modifier: Modifier = Modifier, onTextLayout: (TextLayoutResult) -> Unit = {}) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.displayLarge
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val availableWidth = with(density) { maxWidth.toPx() }
        var low = 1f
        var high = 64f
        repeat(8) {
            val candidate = (low + high) / 2f
            if (measurer.measure(text, style = style.copy(fontSize = candidate.sp), maxLines = 1).size.width <= availableWidth) low = candidate else high = candidate
        }
        val font = low.sp
        Text(text, style = style.copy(fontSize = font, lineHeight = (font.value * 1.16f).sp), modifier = Modifier.clearAndSetSemantics { contentDescription = description }, maxLines = 1, onTextLayout = onTextLayout)
    }
}
