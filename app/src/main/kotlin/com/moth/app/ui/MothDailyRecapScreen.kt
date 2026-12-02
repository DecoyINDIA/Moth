package com.moth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moth.app.R

@Composable
internal fun DailyRecapScreen(
    dayIso: String,
    sessions: List<MothSessionUi>,
    activities: List<MothActivityUi>,
    openSession: (String) -> Unit,
    chooseActivities: () -> Unit,
) {
    val groups = DailyRecaps.groups(sessions, dayIso)
    val selected = activities.filter { it.selected }
    MothPage {
        PageHeading(DailyRecaps.dateLabel(dayIso), stringResource(R.string.daily_recap_body))
        Text(stringResource(R.string.daily_day_rule), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (groups.isEmpty()) {
            MothNotice(stringResource(R.string.daily_empty_title), stringResource(R.string.daily_empty_body), Glyph.HISTORY)
        } else {
            groups.forEach { group ->
                val scopeLabel = measurementLabel(group.metric, group.feed)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SessionPanel {
                        SectionHeading(scopeLabel)
                        Text(durationLabel(group.totalSeconds), style = MaterialTheme.typography.headlineLarge)
                        Text(pluralStringResource(R.plurals.daily_group_sessions, group.sessions.size, group.sessions.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!group.hasKnownScope) Text(stringResource(R.string.daily_unknown_scope), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        SectionHeading(stringResource(R.string.equivalent_title))
                        selected.forEach { activity ->
                            val count = group.totalSeconds / (activity.minutes.coerceAtLeast(1) * 60L)
                            val name = activityLabel(activity.kind)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(when {
                                    count == 0L -> stringResource(R.string.equivalent_short, name)
                                    count == 1L -> stringResource(R.string.equivalent_single, name)
                                    else -> stringResource(R.string.equivalent_multiple, count, name)
                                }, style = MaterialTheme.typography.bodyLarge)
                                Text(stringResource(R.string.activity_duration, activity.minutes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(stringResource(R.string.equivalent_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    group.sessions.forEach { session ->
                        MothRow(timeLabel(session.startedAtEpochMillis), durationLabel(session.durationSeconds), Glyph.HISTORY) { openSession(session.id) }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            if (selected.isEmpty()) MothSecondaryButton(stringResource(R.string.choose_activities), chooseActivities)
        }
    }
}
