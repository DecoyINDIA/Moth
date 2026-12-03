package com.moth.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moth.app.R
import com.moth.core.RecapEquivalents
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** Local tester build only: explains the counter and opens Android's accessibility settings. */
@Composable
private fun TesterCounterSetup(on: Boolean, onAction: (MothAction) -> Unit) {
    MothNotice(
        stringResource(if (on) R.string.tester_counter_on_title else R.string.tester_counter_off_title),
        stringResource(if (on) R.string.tester_counter_on_body else R.string.tester_counter_off_body),
        Glyph.ACCESSIBILITY,
    )
    val open = { onAction(MothAction.OpenAccessibilitySettings) }
    if (on) MothSecondaryButton(stringResource(R.string.tester_open_accessibility), open)
    else MothPrimaryButton(stringResource(R.string.tester_open_accessibility), open)
}

@Composable
internal fun TodayScreen(state: MothUiState, onAction: (MothAction) -> Unit, navigate: (MothRoute) -> Unit, openSession: (String) -> Unit, openDay: (String) -> Unit = {}) {
    val restricted = state.preferences.ageBand == AgeBand.UNDER_13
    MothPage {
        PageHeading(stringResource(R.string.home_title))
        if (restricted) {
            MothNotice(stringResource(R.string.restricted_title), stringResource(R.string.restricted_body), Glyph.PRIVACY)
            MothPrimaryButton(stringResource(R.string.privacy_read), { navigate(MothRoute.PRIVACY) })
        } else {
            if (state.permissions.testerAvailable) TesterCounterSetup(state.permissions.testerOn, onAction)
            SessionPanel {
                SectionHeading(stringResource(R.string.manual_timer_title))
                SessionPanelClock(state.timer.elapsedSeconds, state.timer.metric, state.timer.phase)
                if (state.timer.phase != TimerPhase.IDLE) {
                    val label = if (state.timer.phase == TimerPhase.RUNNING) R.string.manual_timer_running else R.string.manual_timer_paused
                    Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.manual_timer_description), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when (state.timer.phase) {
                    TimerPhase.IDLE -> MothPrimaryButton(stringResource(R.string.timer_start), { onAction(MothAction.StartTimer) }, glyph = Glyph.PLAY)
                    TimerPhase.RUNNING -> MothPrimaryButton(stringResource(R.string.timer_pause), { onAction(MothAction.PauseTimer) }, glyph = Glyph.PAUSE)
                    TimerPhase.PAUSED -> MothPrimaryButton(stringResource(R.string.timer_resume), { onAction(MothAction.ResumeTimer) }, glyph = Glyph.PLAY)
                }
                if (state.timer.phase != TimerPhase.IDLE) {
                    MothSecondaryButton(stringResource(R.string.timer_finish), { onAction(MothAction.FinishTimer) })
                }
            }
            val today = DailyRecaps.todayKey()
            state.sessions.maxByOrNull { it.startedAtEpochMillis }?.let { latest ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            SectionHeading(stringResource(R.string.latest_session))
                            MothRow(
                                durationLabel(latest.durationSeconds),
                                "${measurementLabel(latest.metric, latest.feed)} · ${dateLabel(latest.startedAtEpochMillis)}",
                                Glyph.HISTORY,
                            ) { openSession(latest.id) }
                        }
                    }
                    if (state.sessions.any { DailyRecaps.dateKey(it.startedAtEpochMillis) == today }) {
                        MothRow(stringResource(R.string.daily_recap_today), DailyRecaps.dateLabel(today), Glyph.HISTORY) { openDay(today) }
                    }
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
internal fun SessionPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(28.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun SessionPanelClock(seconds: Long, metric: MetricKind, phase: TimerPhase? = null) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val showMark = maxWidth >= 232.dp && fontScale < 1.5f
        Row(verticalAlignment = Alignment.CenterVertically) {
            MothClock(seconds, metric, Modifier.weight(1f))
            if (showMark) SessionMoth(phase)
        }
    }
}

@Composable
private fun SessionMoth(phase: TimerPhase?) {
    val running = phase == TimerPhase.RUNNING
    val ringScale by animateFloatAsState(
        targetValue = when (phase) {
            TimerPhase.RUNNING -> 1f
            TimerPhase.PAUSED -> 0.92f
            else -> 0.96f
        },
        animationSpec = if (LocalMothReducedMotion.current) snap() else spring(dampingRatio = 0.58f, stiffness = 250f),
        label = "Moth timer ring",
    )
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize().scale(ringScale)) {
            val inset = 3.dp.toPx()
            val arc = Size(size.width - 2 * inset, size.height - 2 * inset)
            val stroke = Stroke(1.dp.toPx(), cap = StrokeCap.Round)
            drawArc(colors.outline, 15f, 125f, false, Offset(inset, inset), arc, style = stroke)
            drawArc(colors.outline, 195f, 125f, false, Offset(inset, inset), arc, style = stroke)
            if (running) {
                val position = Offset(size.width * 0.88f, size.height * 0.2f)
                drawCircle(colors.onSurface, 4.dp.toPx(), position)
                drawCircle(colors.tertiary, 3.dp.toPx(), position)
            }
        }
        MothMark(size = 66.dp, shape = CircleShape)
    }
}

@Composable
internal fun MothClock(seconds: Long, metric: MetricKind, modifier: Modifier = Modifier, onTextLayout: (TextLayoutResult) -> Unit = {}) {
    val label = stringResource(R.string.timer_accessible, durationLabel(seconds), metricLabel(metric))
    val clock = clockText(seconds)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.displayLarge
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Measure the actual face and clock value so it remains complete at large font scales.
        val availableWidth = with(density) { maxWidth.toPx() }
        var low = 1f
        var high = 64f
        repeat(8) {
            val candidate = (low + high) / 2f
            if (measurer.measure(clock, style = style.copy(fontSize = candidate.sp), maxLines = 1).size.width <= availableWidth) low = candidate else high = candidate
        }
        val font = low.sp
        Text(clock, style = style.copy(fontSize = font, lineHeight = (font.value * 1.16f).sp), modifier = Modifier.clearAndSetSemantics { contentDescription = label }, maxLines = 1, onTextLayout = onTextLayout)
    }
}

@Composable
internal fun HistoryScreen(state: MothUiState, openSession: (String) -> Unit, goToday: () -> Unit, openDay: (String) -> Unit = {}) {
    var selectedMonth by rememberSaveable { mutableStateOf<String?>(null) }
    val (groups, monthsByDay, months) = remember(state.sessions) {
        val grouped = state.sessions.sortedByDescending { it.startedAtEpochMillis }.groupBy { DailyRecaps.dateKey(it.startedAtEpochMillis) }
        val byDay = grouped.keys.associateWith { YearMonth.from(LocalDate.parse(it)).toString() }
        Triple(grouped, byDay, byDay.values.distinct())
    }
    val visibleMonth = selectedMonth?.takeIf { it in months }
    var showMonths by remember(months.size > 1) { mutableStateOf(false) }
    LaunchedEffect(selectedMonth, visibleMonth) {
        if (selectedMonth != visibleMonth) selectedMonth = visibleMonth
    }
    if (state.sessions.isEmpty()) {
        MothPage {
            PageHeading(stringResource(R.string.history_title), stringResource(R.string.history_body))
            Spacer(Modifier.height(24.dp))
            MothMark(size = 72.dp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeading(stringResource(R.string.history_empty_title))
                Text(stringResource(R.string.history_empty_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            MothPrimaryButton(stringResource(R.string.go_today), goToday)
        }
        return
    }
    val visibleGroups = groups.filterKeys { visibleMonth == null || monthsByDay[it] == visibleMonth }
    val visibleCount = visibleGroups.values.sumOf { it.size }
    val allMonths = stringResource(R.string.history_all_months)
    val monthLabels = if (months.size > 1) {
        val locale = LocalLocale.current.platformLocale
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "yMMMM")
        val formatter = DateTimeFormatter.ofPattern(pattern, locale)
        months.associateWith { YearMonth.parse(it).format(formatter) }
    } else emptyMap()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = 640.dp).fillMaxWidth(), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                PageHeading(stringResource(R.string.history_title), stringResource(R.string.history_body))
                Spacer(Modifier.height(18.dp))
                if (months.size > 1) {
                    MothRow(stringResource(R.string.history_period), monthLabels[visibleMonth] ?: allMonths) {
                        showMonths = true
                    }
                }
                Text(pluralStringResource(R.plurals.session_count, visibleCount, visibleCount), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            visibleGroups.forEach { (date, sessions) ->
                item(key = "day:$date") {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(16.dp)) {
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            MothRow(DailyRecaps.dateLabel(date), stringResource(R.string.daily_recap_title), Glyph.HISTORY) { openDay(date) }
                        }
                    }
                }
                items(sessions, key = { it.id }) { session ->
                    Column {
                        MothRow(durationLabel(session.durationSeconds), "${measurementLabel(session.metric, session.feed)} · ${timeLabel(session.startedAtEpochMillis)}") { openSession(session.id) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
    if (showMonths && months.size > 1) {
        ChoiceDialog<String?>(
            title = stringResource(R.string.history_period),
            choices = listOf(null to allMonths) + monthLabels.toList(),
            selected = visibleMonth,
            onSelect = { selectedMonth = it },
            onDismiss = { showMonths = false },
        )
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
            SessionPanel {
                SectionHeading(measurementLabel(session.metric, session.feed))
                SessionPanelClock(session.durationSeconds, session.metric)
                Text("${dateLabel(session.startedAtEpochMillis)} · ${timeLabel(session.startedAtEpochMillis)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (session.metric == MetricKind.FEED_TIME && session.itemCount != null && session.itemCount >= 0) {
                    Text(pluralStringResource(R.plurals.items_measured, session.itemCount, session.itemCount), style = MaterialTheme.typography.bodyLarge)
                }
            }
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
                        val units = RecapEquivalents.units(session.durationSeconds * 1000L, activity.minutes.coerceAtLeast(1) * 60L)
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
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
