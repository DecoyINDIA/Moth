package com.moth.core

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * One local calendar day of the tester's UNVERIFIED counts, per app package name. It holds only a date,
 * package names and numbers: no feed text, handles, content or identifiers. It is a tester record, not
 * verified measurement, and no history, comparison or network path uses it.
 */
data class DayTally(val date: LocalDate, val counts: Map<String, Long>) {
    init {
        require(counts.size <= DailyTallyLog.MAX_APPS)
        require(counts.all { (app, count) -> DailyTallyLog.isPackageName(app) && count in 1..DailyTallyLog.MAX_COUNT })
    }

    val total: Long get() = counts.values.sum()

    companion object {
        /** Builds a day from live counts, dropping apps with nothing counted. */
        fun of(date: LocalDate, counts: List<Pair<String, Long>>): DayTally =
            DayTally(date, counts.filter { it.second > 0 }.associate { it.first to it.second.coerceAtMost(DailyTallyLog.MAX_COUNT) })
    }
}

object DailyTallyLog {
    const val MAX_DAYS = 400
    const val MAX_APPS = 16
    const val MAX_COUNT = 10_000_000L
    const val MAX_BYTES = 64 * 1024
    private const val VERSION = 1
    private val packagePattern = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")

    fun isPackageName(value: String) = value.length <= 255 && packagePattern.matches(value)

    /**
     * Replaces the record for [day]'s date. Days come back newest first; a day with nothing counted is
     * removed, and only the newest [MAX_DAYS] days are kept.
     */
    fun upsert(log: List<DayTally>, day: DayTally): List<DayTally> =
        (log.filter { it.date != day.date } + listOfNotNull(day.takeIf { it.counts.isNotEmpty() }))
            .sortedByDescending { it.date }
            .take(MAX_DAYS)

    fun encode(log: List<DayTally>): ByteArray {
        require(log.size <= MAX_DAYS && log.map { it.date }.toSet().size == log.size)
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeByte(VERSION)
            out.writeShort(log.size)
            log.forEach { day ->
                out.writeLong(day.date.toEpochDay())
                out.writeByte(day.counts.size)
                day.counts.forEach { (app, count) -> out.writeUTF(app); out.writeLong(count) }
            }
        }
        return bytes.toByteArray().also { check(it.size <= MAX_BYTES) }
    }

    /** Rejects anything malformed rather than guessing; the caller decides what an unreadable log means. */
    fun decode(bytes: ByteArray): List<DayTally> {
        require(bytes.size in 3..MAX_BYTES)
        val input = DataInputStream(ByteArrayInputStream(bytes))
        require(input.readUnsignedByte() == VERSION)
        val days = input.readUnsignedShort()
        require(days <= MAX_DAYS)
        val log = List(days) {
            val date = LocalDate.ofEpochDay(input.readLong())
            val apps = input.readUnsignedByte()
            require(apps in 1..MAX_APPS)
            val counts = LinkedHashMap<String, Long>()
            repeat(apps) { require(counts.put(input.readUTF(), input.readLong()) == null) }
            DayTally(date, counts)
        }
        require(input.available() == 0)
        require(log.map { it.date }.toSet().size == log.size)
        return log.sortedByDescending { it.date }
    }

    /**
     * The day live counts belong to after the clock reads [today]. Counting moves to a new day only
     * forwards: a time-zone change that puts the clock back on an earlier date keeps the current day,
     * so an earlier day's record is never overwritten.
     */
    fun dayAfter(current: LocalDate, today: LocalDate): LocalDate = if (today.isAfter(current)) today else current

    /** Milliseconds from [now] to the next local midnight in [now]'s zone (DST-gap safe), at least 1. */
    fun millisUntilNextMidnight(now: ZonedDateTime): Long {
        val next = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        return Duration.between(now, next).toMillis().coerceAtLeast(1)
    }
}
