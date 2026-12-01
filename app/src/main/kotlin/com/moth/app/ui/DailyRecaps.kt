package com.moth.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

data class DailyRecapGroup(
    val metric: MetricKind,
    val feed: FeedKind?,
    val sessions: List<MothSessionUi>,
) {
    val totalSeconds: Long get() = sessions.sumOf { it.durationSeconds }
    val hasKnownScope: Boolean get() = metric == MetricKind.MANUAL_TIME || feed != null
}

/** Calendar recaps group sessions by their start date in the current device zone. */
object DailyRecaps {
    fun dateKey(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().toString()

    fun todayKey(zone: ZoneId = ZoneId.systemDefault(), now: Instant = Instant.now()): String =
        now.atZone(zone).toLocalDate().toString()

    fun dateLabel(isoDate: String, locale: Locale = Locale.getDefault()): String =
        LocalDate.parse(isoDate).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))

    fun groups(sessions: List<MothSessionUi>, isoDate: String, zone: ZoneId = ZoneId.systemDefault()): List<DailyRecapGroup> {
        val date = LocalDate.parse(isoDate)
        data class Scope(val metric: MetricKind, val feed: FeedKind?, val unknownSourceSession: String?)
        return sessions.filter { dateKey(it.startedAtEpochMillis, zone) == date.toString() }
            .onEach { require(it.durationSeconds >= 0) }
            .sortedByDescending { it.startedAtEpochMillis }
            .groupBy {
                // Unknown app/feed scope cannot silently be pooled with another unknown session.
                Scope(it.metric, it.feed, if (it.metric != MetricKind.MANUAL_TIME && it.feed == null) it.id else null)
            }
            .map { (scope, values) -> DailyRecapGroup(scope.metric, scope.feed, values) }
            .sortedWith(compareBy<DailyRecapGroup> { it.metric.ordinal }.thenBy { it.feed?.ordinal ?: -1 })
    }
}
