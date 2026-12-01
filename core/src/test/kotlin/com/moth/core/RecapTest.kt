package com.moth.core

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RecapTest {
    private val activities = listOf(
        ActivityChoice("music", "a song", 240),
        ActivityChoice("read", "reading", 600),
        ActivityChoice("game", "a game", 1200),
        ActivityChoice("walk", "a walk", 600, selected = false, offScreen = true),
    )

    @Test fun `only selected whole approximate activities appear`() {
        val equivalents = RecapEquivalents.forDuration(18 * 60_000, activities)
        assertEquals(listOf("music", "read"), equivalents.map { it.activity.id })
        assertEquals(listOf(4L, 1L), equivalents.map { it.approximateUnits })
    }

    @Test fun `tiny duration and zero do not produce fabricated units`() {
        assertEquals(emptyList(), RecapEquivalents.forDuration(0, activities))
        assertEquals(emptyList(), RecapEquivalents.forDuration(239_999, activities))
        assertFailsWith<IllegalArgumentException> { ActivityChoice("zero", "invalid", 0) }
    }

    @Test fun `equivalents exclude unknown intervals and preserve original metric kind`() {
        val time = Instant.parse("2026-12-01T12:00:00Z")
        val manual = SessionRecord("session", MeasurementKind.MANUAL, time, time.plusSeconds(800), 240_000, 560_000)
        assertEquals(listOf(1L), RecapEquivalents.forSession(manual, activities).map { it.approximateUnits })
        assertEquals(MeasurementKind.MANUAL, manual.kind)
    }
}
