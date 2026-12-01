package com.moth.app.ui

import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyRecapsTest {
    private val utc = ZoneId.of("UTC")
    private fun session(
        id: String,
        metric: MetricKind = MetricKind.MANUAL_TIME,
        feed: FeedKind? = null,
        seconds: Long = 60,
        start: String = "2026-12-01T12:00:00Z",
    ) = MothSessionUi(id = id, startedAtEpochMillis = Instant.parse(start).toEpochMilli(), durationSeconds = seconds, metric = metric, feed = feed)

    @Test fun sameMetricAndFeedAggregateWithoutMixingOtherScopes() {
        val groups = DailyRecaps.groups(listOf(
            session("manual-1", seconds = 60), session("manual-2", seconds = 90),
            session("app-reels", MetricKind.APP_TIME, FeedKind.INSTAGRAM_REELS, 120),
            session("app-x", MetricKind.APP_TIME, FeedKind.X, 180),
            session("feed-reels-1", MetricKind.FEED_TIME, FeedKind.INSTAGRAM_REELS, 240),
            session("feed-reels-2", MetricKind.FEED_TIME, FeedKind.INSTAGRAM_REELS, 300),
            session("feed-x", MetricKind.FEED_TIME, FeedKind.X, 360),
        ), "2026-12-01", utc)
        assertEquals(5, groups.size)
        assertEquals(150L, groups.single { it.metric == MetricKind.MANUAL_TIME }.totalSeconds)
        assertEquals(540L, groups.single { it.metric == MetricKind.FEED_TIME && it.feed == FeedKind.INSTAGRAM_REELS }.totalSeconds)
        assertEquals(120L, groups.single { it.metric == MetricKind.APP_TIME && it.feed == FeedKind.INSTAGRAM_REELS }.totalSeconds)
        assertTrue(groups.all { it.hasKnownScope })
    }

    @Test fun unknownAppOrFeedSourcesStayInSeparateSessions() {
        val groups = DailyRecaps.groups(listOf(
            session("unknown-app-1", MetricKind.APP_TIME), session("unknown-app-2", MetricKind.APP_TIME),
            session("unknown-feed-1", MetricKind.FEED_TIME), session("unknown-feed-2", MetricKind.FEED_TIME),
        ), "2026-12-01", utc)
        assertEquals(4, groups.size)
        assertTrue(groups.all { it.sessions.size == 1 })
        assertTrue(groups.none { it.hasKnownScope })
    }

    @Test fun selectedDeviceZoneDeterminesTheDateKey() {
        val instant = Instant.parse("2026-11-30T23:45:00Z").toEpochMilli()
        assertEquals("2026-11-30", DailyRecaps.dateKey(instant, utc))
        assertEquals("2026-12-01", DailyRecaps.dateKey(instant, ZoneId.of("Asia/Kolkata")))
        assertEquals("2026-11-30", DailyRecaps.dateKey(instant, ZoneId.of("America/New_York")))
    }

    @Test fun crossMidnightSessionStaysOnItsStartDate() {
        val crossing = session("crossing", seconds = 1800, start = "2026-11-30T23:50:00Z")
        assertEquals(1800L, DailyRecaps.groups(listOf(crossing), "2026-11-30", utc).single().totalSeconds)
        assertTrue(DailyRecaps.groups(listOf(crossing), "2026-12-01", utc).isEmpty())
    }

    @Test fun deletedOrOtherDayRecordsAreNotReconstructed() {
        val other = session("other", start = "2026-11-29T12:00:00Z")
        assertTrue(DailyRecaps.groups(listOf(other), "2026-12-01", utc).isEmpty())
        assertTrue(DailyRecaps.groups(emptyList(), "2026-12-01", utc).isEmpty())
        assertEquals("2026-12-01", DailyRecaps.todayKey(utc, Instant.parse("2026-12-01T23:59:59Z")))
    }

    @Test fun displayDateUsesTheRequestedLocale() {
        assertEquals("Tuesday, December 1, 2026", DailyRecaps.dateLabel("2026-12-01", Locale.US))
        assertFalse(DailyRecaps.dateLabel("2026-12-01", Locale.FRANCE).contains("December"))
    }
}
