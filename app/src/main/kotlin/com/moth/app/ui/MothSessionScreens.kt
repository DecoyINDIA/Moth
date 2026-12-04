package com.moth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.moth.app.measurement.TesterApps
import com.moth.core.DayTally
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Local tester build only: explains the counter and opens Android's accessibility settings. */
@Composable
internal fun TesterCounterSetup(on: Boolean, onAction: (MothAction) -> Unit) {
    MothNotice(
        stringResource(if (on) R.string.tester_counter_on_title else R.string.tester_counter_off_title),
        stringResource(if (on) R.string.tester_counter_on_body else R.string.tester_counter_off_body),
        Glyph.ACCESSIBILITY,
        emphasized = !on,
    )
    val open = { onAction(MothAction.OpenAccessibilitySettings) }
    if (on) MothSecondaryButton(stringResource(R.string.tester_open_accessibility), open)
    else MothPrimaryButton(stringResource(R.string.tester_open_accessibility), open)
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
        if (tester && !state.permissions.testerOn) TesterCounterSetup(false, onAction)
        if (tester) CounterPanel(state.tally, onAction)
        if (tester) PastDaysPanel(state.tallyDays)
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

/** Up to seven earlier days from the on-phone daily record, newest first. Today is shown above. */
@Composable
private fun PastDaysPanel(days: List<DayTally>) {
    val today = LocalDate.now()
    val past = days.filter { it.date.isBefore(today) }.take(7)
    if (past.isEmpty()) return
    val format = NumberFormat.getIntegerInstance()
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    SessionPanel {
        SectionHeading(stringResource(R.string.counter_past_days))
        Column {
            past.forEach { day ->
                val date = dateFormat.format(day.date)
                val total = format.format(day.total)
                val spoken = stringResource(R.string.counter_past_day_accessible, date, total)
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clearAndSetSemantics { contentDescription = spoken },
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(date, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(total, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun appLabel(packageName: String): String =
    TesterApps.label(packageName)?.let { stringResource(it) } ?: packageName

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
