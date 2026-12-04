package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Test

class StatusBadgeTextTest {
    @Test fun `small totals show the number`() {
        assertEquals("0", StatusBadgeText.of(0))
        assertEquals("198", StatusBadgeText.of(198))
        assertEquals("999", StatusBadgeText.of(999))
    }

    @Test fun `thousands are shortened and very large totals are capped`() {
        assertEquals("1k", StatusBadgeText.of(1_000))
        assertEquals("12k", StatusBadgeText.of(12_480))
        assertEquals("99k", StatusBadgeText.of(99_999))
        assertEquals("99k+", StatusBadgeText.of(100_000))
    }

    @Test fun `a negative total reads as zero`() {
        assertEquals("0", StatusBadgeText.of(-5))
    }
}
