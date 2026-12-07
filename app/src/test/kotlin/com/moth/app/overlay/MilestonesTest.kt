package com.moth.app.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MilestonesTest {
    @Test fun `the ladder is 50, 100, 250, 500, 1000, 1500, 2000, then every 500`() {
        assertEquals(listOf(50L, 100, 250, 500, 1_000, 1_500, 2_000, 2_500, 3_000, 3_500), (0..9).map(::milestoneAt))
    }

    @Test fun `the highest milestone reached is found for any count`() {
        assertEquals(-1, milestoneIndexAt(0))
        assertEquals(-1, milestoneIndexAt(49))
        assertEquals(0, milestoneIndexAt(50))
        assertEquals(1, milestoneIndexAt(249))
        assertEquals(2, milestoneIndexAt(250))
        assertEquals(6, milestoneIndexAt(2_000))
        assertEquals(6, milestoneIndexAt(2_499))
        assertEquals(7, milestoneIndexAt(2_500))
        assertEquals(8, milestoneIndexAt(3_000))
        // Every index found maps back to a milestone at or below the count, and the next one is above it.
        for (count in listOf(50L, 77, 100, 999, 1_000, 1_501, 2_000, 2_750, 10_000)) {
            val i = milestoneIndexAt(count)
            assertTrue(milestoneAt(i) <= count && milestoneAt(i + 1) > count)
        }
        // A huge count cannot overflow the index.
        assertTrue(milestoneIndexAt(Long.MAX_VALUE) > 0)
    }

    @Test fun `a crossing plays once, never on first display, a repeat or a reset`() {
        assertEquals(0, crossedMilestone(49, 50))
        assertEquals(1, crossedMilestone(97, 101))
        assertEquals(2, crossedMilestone(249, 250))
        assertEquals(7, crossedMilestone(2_499, 2_500))
        assertNull(crossedMilestone(null, 50))
        assertNull(crossedMilestone(50, 50))
        assertNull(crossedMilestone(100, 99))
        assertNull(crossedMilestone(149, 150))
        assertNull(crossedMilestone(2_600, 0))
        // One jump over several milestones plays only the highest.
        assertEquals(3, crossedMilestone(40, 600))
    }

    @Test fun `tiers grow with the ladder, cap at the top, and play only what is built`() {
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 6, 6), (0..8).map(::milestoneTier))
        assertEquals(listOf(0, 1, 2, 2, 2, 2, 2, 2), (0..7).map(::playedMilestoneTier))
    }

    @Test fun `the pop rests at both ends and swings outward first`() {
        assertEquals(0f, springPop(0f, 0.1f), 1e-6f)
        assertEquals(0f, springPop(1f, 0.1f), 1e-4f)
        assertTrue(springPop(0.08f, 0.1f) > 0f)
        // It never grows past its amplitude.
        assertTrue((0..100).all { kotlin.math.abs(springPop(it / 100f, 0.1f)) <= 0.1f })
    }

    @Test fun `the wings beat during the first part of the pop and end open`() {
        assertEquals(0f, wingFold(0f, 3), 0f)
        assertEquals(0f, wingFold(0.6f, 3), 0f)
        assertEquals(0f, wingFold(0.9f, 3), 0f)
        assertEquals(0.5f, wingFold(0.1f, 3), 1e-5f)
    }

    @Test fun `the island opens, holds and closes back to the bare pill`() {
        assertEquals(0f, islandOpen(0f), 0f)
        assertEquals(1f, islandOpen(0.22f), 1e-6f)
        assertEquals(1f, islandOpen(0.5f), 1e-6f)
        assertEquals(0f, islandOpen(0.86f), 1e-6f)
        assertEquals(0f, islandOpen(1f), 1e-6f)
    }
}
