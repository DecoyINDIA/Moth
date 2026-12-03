package com.moth.app.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CounterPillTest {
    @Test fun `the default vertical position centres the pill between the safe insets`() {
        assertEquals(1154, pillTop(screenHeight = 2400, safeTop = 100, safeBottom = 48, pillHeight = 144))
        assertEquals(1128, pillTop(screenHeight = 2400, safeTop = 0, safeBottom = 0, pillHeight = 144))
    }

    @Test fun `the pulse fires on crossings and not on repeated frames or first display`() {
        assertTrue(crossedReelMilestone(49, 50))
        assertTrue(crossedReelMilestone(97, 101))
        assertFalse(crossedReelMilestone(null, 50))
        assertFalse(crossedReelMilestone(50, 50))
        assertFalse(crossedReelMilestone(100, 99))
        assertFalse(crossedReelMilestone(149, 150))
    }
}
