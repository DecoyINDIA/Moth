package com.moth.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moth.app.R
import kotlin.math.min

@Composable
internal fun TodayScreen(state: MothUiState, onAction: (MothAction) -> Unit, navigate: (MothRoute) -> Unit, openSession: (String) -> Unit, openDay: (String) -> Unit = {}) {
    val restricted = state.preferences.ageBand == AgeBand.UNDER_13
    MothPage {
        PageHeading(stringResource(R.string.home_title), stringResource(R.string.home_subtitle))
        if (restricted) {
            MothNotice(stringResource(R.string.restricted_title), stringResource(R.string.restricted_body), Glyph.PRIVACY)
            MothPrimaryButton(stringResource(R.string.privacy_read), { navigate(MothRoute.PRIVACY) })
        } else {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MothGlyph(Glyph.TODAY, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(stringResource(R.string.manual_timer_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    MothClock(state.timer.elapsedSeconds, state.timer.metric)
                    Text(stringResource(when (state.timer.phase) { TimerPhase.IDLE -> R.string.manual_timer_idle; TimerPhase.RUNNING -> R.string.manual_timer_running; TimerPhase.PAUSED -> R.string.manual_timer_paused }), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    when (state.timer.phase) {
                        TimerPhase.IDLE -> MothPrimaryButton(stringResource(R.string.timer_start), { onAction(MothAction.StartTimer) }, glyph = Glyph.PLAY)
                        TimerPhase.RUNNING -> {
                            MothPrimaryButton(stringResource(R.string.timer_pause), { onAction(MothAction.PauseTimer) }, glyph = Glyph.PAUSE)
                            MothSecondaryButton(stringResource(R.string.timer_finish), { onAction(MothAction.FinishTimer) })
                        }
                        TimerPhase.PAUSED -> {
                            MothPrimaryButton(stringResource(R.string.timer_resume), { onAction(MothAction.ResumeTimer) }, glyph = Glyph.PLAY)
                            MothSecondaryButton(stringResource(R.string.timer_finish), { onAction(MothAction.FinishTimer) })
                        }
                    }
                }
            }
            Text(stringResource(R.string.manual_timer_description), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val today = DailyRecaps.todayKey()
            if (state.sessions.any { DailyRecaps.dateKey(it.startedAtEpochMillis) == today }) {
                MothRow(stringResource(R.string.daily_recap_today), DailyRecaps.dateLabel(today), Glyph.HISTORY) { openDay(today) }
            }
            state.sessions.maxByOrNull { it.startedAtEpochMillis }?.let { latest ->
                Column {
                    SectionHeading(stringResource(R.string.latest_session))
                    MothRow(durationLabel(latest.durationSeconds), "${measurementLabel(latest.metric, latest.feed)} · ${dateLabel(latest.startedAtEpochMillis)}", Glyph.HISTORY) { openSession(latest.id) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            Column {
                MothRow(stringResource(R.string.supported_feeds), stringResource(R.string.feed_unverified), Glyph.FEEDS) { navigate(MothRoute.FEEDS) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MothRow(stringResource(R.string.city_comparison), stringResource(R.string.city_disabled_title), Glyph.CITY) { navigate(MothRoute.CITY) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            val choices = state.activities.filter { it.selected }
            if (choices.isEmpty()) {
                MothRow(stringResource(R.string.no_activities_title), stringResource(R.string.no_activities_body), Glyph.ACTIVITIES) { navigate(MothRoute.ACTIVITIES) }
            } else {
                MothRow(stringResource(R.string.selected_activities), choices.take(3).map { activityLabel(it.kind) }.joinToString(" · "), Glyph.ACTIVITIES) { navigate(MothRoute.ACTIVITIES) }
            }
        }
    }
}

@Composable
internal fun MothClock(seconds: Long, metric: MetricKind) {
    val label = stringResource(R.string.timer_accessible, durationLabel(seconds), metricLabel(metric))
    val clock = clockText(seconds)
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Keep numeric time complete at large font scale; explanatory labels still scale normally.
        val font = min(64f, maxWidth.value / (clock.length.coerceAtLeast(4) * .65f * fontScale)).sp
        Text(clock, style = MaterialTheme.typography.displayLarge.copy(fontSize = font, lineHeight = (font.value * 1.16f).sp), modifier = Modifier.clearAndSetSemantics { contentDescription = label }, maxLines = 1)
    }
}

@Composable
internal fun HistoryScreen(state: MothUiState, openSession: (String) -> Unit, goToday: () -> Unit, openDay: (String) -> Unit = {}) {
    if (state.sessions.isEmpty()) {
        MothPage {
            PageHeading(stringResource(R.string.history_title), stringResource(R.string.history_body))
            Spacer(Modifier.height(24.dp))
            MothMark(size = 72.dp)
            PageHeading(stringResource(R.string.history_empty_title), stringResource(R.string.history_empty_body))
            MothPrimaryButton(stringResource(R.string.go_today), goToday)
        }
        return
    }
    val groups = state.sessions.sortedByDescending { it.startedAtEpochMillis }.groupBy { DailyRecaps.dateKey(it.startedAtEpochMillis) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = 640.dp).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                PageHeading(stringResource(R.string.history_title), stringResource(R.string.history_body))
                Spacer(Modifier.height(18.dp))
                Text(pluralStringResource(R.plurals.session_count, state.sessions.size, state.sessions.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
            }
            groups.forEach { (date, sessions) ->
                item(key = "day:$date") { MothRow(DailyRecaps.dateLabel(date), stringResource(R.string.daily_recap_title)) { openDay(date) } }
                items(sessions, key = { it.id }) { session ->
                    Column {
                        MothRow(durationLabel(session.durationSeconds), "${measurementLabel(session.metric, session.feed)} · ${timeLabel(session.startedAtEpochMillis)}", Glyph.HISTORY) { openSession(session.id) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun RecapScreen(session: MothSessionUi?, activities: List<MothActivityUi>, onAction: (MothAction) -> Unit, chooseActivities: () -> Unit, preferences: MothPreferencesUi = MothPreferencesUi(), onDeleted: () -> Unit) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    MothPage {
        if (session == null) {
            PageHeading(stringResource(R.string.session_missing))
            MothPrimaryButton(stringResource(R.string.done_label), onDeleted)
        } else {
            Text("${dateLabel(session.startedAtEpochMillis)} · ${timeLabel(session.startedAtEpochMillis)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            MothClock(session.durationSeconds, session.metric)
            Text(measurementLabel(session.metric, session.feed), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (session.metric == MetricKind.FEED_TIME && session.itemCount != null && session.itemCount >= 0) Text(pluralStringResource(R.plurals.items_measured, session.itemCount, session.itemCount), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.recap_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            DraftVoicePreview(preferences)
            if (session.interrupted) MothNotice(stringResource(R.string.recap_title), stringResource(R.string.session_interrupted))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SectionHeading(stringResource(R.string.equivalent_title))
            val choices = activities.filter { it.selected }
            if (choices.isEmpty()) {
                Text(stringResource(R.string.no_activities_body), style = MaterialTheme.typography.bodyLarge)
                MothSecondaryButton(stringResource(R.string.choose_activities), chooseActivities)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    choices.forEach { activity ->
                        val units = session.durationSeconds / (activity.minutes.coerceAtLeast(1) * 60L)
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val name = activityLabel(activity.kind)
                                Text(when {
                                    units == 0L -> stringResource(R.string.equivalent_short, name)
                                    units == 1L -> stringResource(R.string.equivalent_single, name)
                                    else -> stringResource(R.string.equivalent_multiple, units, name)
                                }, style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.activity_duration, activity.minutes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Text(stringResource(R.string.equivalent_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            MothSwitch(stringResource(R.string.session_useful), stringResource(R.string.session_useful_body), session.markedUseful) { onAction(MothAction.SetSessionUseful(session.id, it)) }
            MothPrimaryButton(stringResource(R.string.done_label), onDeleted)
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.delete_session), color = MaterialTheme.colorScheme.error) }
        }
    }
    if (confirmDelete && session != null) ConfirmDeleteDialog(stringResource(R.string.delete_session), stringResource(R.string.delete_session_body), { onAction(MothAction.DeleteSession(session.id)); onDeleted() }, { confirmDelete = false })
}
