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

    @Test fun `the floating pill keeps its 32dp capsule, 48dp target and concentric mark`() {
        val g = pillGeometry(statusBarHeight = null, density = 1f)
        assertEquals(PillGeometry(capsule = 32, top = 8, bottom = 8, mark = 16, lead = 8, trail = 14, minWidth = 56), g)
        // The mark's inset from the leading edge equals its inset from the capsule's top and bottom.
        assertEquals((g.capsule - g.mark) / 2, g.lead)
    }

    @Test fun `the docked pill is centred in the status bar band and never taller than 28dp`() {
        val g = pillGeometry(statusBarHeight = 32, density = 1f)
        assertEquals(26, g.capsule)
        assertEquals(3, g.top)
        assertEquals(48, g.top + g.capsule + g.bottom)
        assertEquals((g.capsule - g.mark) / 2, g.lead)
        assertEquals(28, pillGeometry(statusBarHeight = 52, density = 1f).capsule)
        assertEquals(20, pillGeometry(statusBarHeight = 18, density = 1f).capsule)
        assertEquals(0, pillGeometry(statusBarHeight = 18, density = 1f).top)
    }

    @Test fun `the docked pill sits right of a centred camera, left of it without room, centred otherwise`() {
        // Centre punch hole: just right of it.
        assertEquals(556, dockedPillLeft(cutoutLeft = 500, cutoutRight = 540, left = 8, right = 1072, width = 120, gap = 16))
        // Centred camera with no room on the right (a very wide pill): just left of it.
        assertEquals(8, dockedPillLeft(cutoutLeft = 500, cutoutRight = 580, left = 8, right = 1072, width = 500, gap = 16))
        // Corner hole: the clock is beside it, so the pill is centred.
        assertEquals(480, dockedPillLeft(cutoutLeft = 0, cutoutRight = 136, left = 0, right = 1080, width = 120, gap = 16))
        // No top cutout: centred.
        assertEquals(480, dockedPillLeft(cutoutLeft = 0, cutoutRight = 0, left = 0, right = 1080, width = 120, gap = 16))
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
