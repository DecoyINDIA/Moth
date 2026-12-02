package com.moth.app.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CounterPillTest {
    @Test fun `the pulse fires on crossings and not on repeated frames or first display`() {
        assertTrue(crossedReelMilestone(49, 50))
        assertTrue(crossedReelMilestone(97, 101))
        assertFalse(crossedReelMilestone(null, 50))
        assertFalse(crossedReelMilestone(50, 50))
        assertFalse(crossedReelMilestone(100, 99))
        assertFalse(crossedReelMilestone(149, 150))
    }
}
