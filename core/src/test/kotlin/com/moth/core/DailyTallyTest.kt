package com.moth.core

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DailyTallyTest {
    private val ig = "com.instagram.android"
    private val yt = "com.google.android.youtube"
    private val dec1 = LocalDate.of(2026, 12, 1)
    private val dec2 = LocalDate.of(2026, 12, 2)

    @Test
    fun upsertReplacesTheSameDayKeepsNewestFirstAndDropsEmptyDays() {
        var log = DailyTallyLog.upsert(emptyList(), DayTally.of(dec1, listOf(ig to 4L, yt to 0L)))
        log = DailyTallyLog.upsert(log, DayTally.of(dec2, listOf(yt to 2L)))
        log = DailyTallyLog.upsert(log, DayTally.of(dec1, listOf(ig to 9L)))
        assertEquals(listOf(dec2, dec1), log.map { it.date })
        assertEquals(mapOf(ig to 9L), log[1].counts)
        assertEquals(listOf(dec2), DailyTallyLog.upsert(log, DayTally.of(dec1, listOf(ig to 0L))).map { it.date })
    }

    @Test
    fun upsertKeepsOnlyTheNewestDays() {
        var log = emptyList<DayTally>()
        repeat(DailyTallyLog.MAX_DAYS + 5) { log = DailyTallyLog.upsert(log, DayTally.of(dec1.plusDays(it.toLong()), listOf(ig to 1L))) }
        assertEquals(DailyTallyLog.MAX_DAYS, log.size)
        assertEquals(dec1.plusDays(DailyTallyLog.MAX_DAYS + 4L), log.first().date)
        assertEquals(dec1.plusDays(5), log.last().date)
    }

    @Test
    fun codecRoundTripsAFullLog() {
        var log = emptyList<DayTally>()
        repeat(DailyTallyLog.MAX_DAYS) {
            log = DailyTallyLog.upsert(log, DayTally.of(dec1.minusDays(it.toLong()), listOf(ig to it + 1L, yt to 3L)))
        }
        assertEquals(log, DailyTallyLog.decode(DailyTallyLog.encode(log)))
        assertEquals(emptyList(), DailyTallyLog.decode(DailyTallyLog.encode(emptyList())))
    }

    @Test
    fun decodeRejectsMalformedInput() {
        val good = DailyTallyLog.encode(listOf(DayTally.of(dec1, listOf(ig to 1L))))
        assertFailsWith<Exception> { DailyTallyLog.decode(good + 0) }
        assertFailsWith<Exception> { DailyTallyLog.decode(good.copyOf(good.size - 1)) }
        assertFailsWith<Exception> { DailyTallyLog.decode(byteArrayOf(2) + good.copyOfRange(1, good.size)) }
        assertFailsWith<IllegalArgumentException> { DayTally(dec1, mapOf("not a package" to 1L)) }
        assertFailsWith<IllegalArgumentException> { DayTally(dec1, mapOf(ig to -1L)) }
    }

    @Test
    fun countingMovesOnlyForwardInDays() {
        assertEquals(dec2, DailyTallyLog.dayAfter(dec1, dec2))
        assertEquals(dec2, DailyTallyLog.dayAfter(dec2, dec2))
        assertEquals(dec2, DailyTallyLog.dayAfter(dec2, dec1)) // clock moved back by a time-zone change
    }

    @Test
    fun nextMidnightIsLocalAndHandlesDaylightSaving() {
        val kolkata = ZoneId.of("Asia/Kolkata")
        assertEquals(60_000, DailyTallyLog.millisUntilNextMidnight(ZonedDateTime.of(2026, 12, 3, 23, 59, 0, 0, kolkata)))
        assertEquals(24 * 3_600_000L, DailyTallyLog.millisUntilNextMidnight(ZonedDateTime.of(2026, 12, 3, 0, 0, 0, 0, kolkata)))
        // New York's spring-forward day has 23 hours.
        val newYork = ZoneId.of("America/New_York")
        assertEquals(23 * 3_600_000L, DailyTallyLog.millisUntilNextMidnight(ZonedDateTime.of(2026, 3, 8, 0, 0, 0, 0, newYork)))
        // Where a zone skips midnight, the day starts at the first valid instant.
        val santiago = ZoneId.of("America/Santiago")
        val beforeGap = ZonedDateTime.of(2026, 9, 5, 23, 0, 0, 0, santiago)
        assertEquals(3_600_000L, DailyTallyLog.millisUntilNextMidnight(beforeGap))
    }
}
