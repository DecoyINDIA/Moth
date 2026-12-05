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

    @Test fun `with the status bar shown the docked pill hangs below it, centred on the camera, never beside it`() {
        // MTH-038, the owner's phone: 1440 px wide, camera hole at 682-758, network icons from 847. The MTH-037 rule
        // put the pill just right of the camera, over those icons; reported shown, it now stays out of the band.
        assertEquals(DockedPlacement(centre = 720, inBand = false, cameraGap = 0),
            dockedPlacement(screenWidth = 1440, statusBarShown = true, cutoutLeft = 682, cutoutRight = 758, clearance = 16))
        // Corner hole or none: centred on the screen.
        assertEquals(DockedPlacement(centre = 540, inBand = false, cameraGap = 0),
            dockedPlacement(screenWidth = 1080, statusBarShown = true, cutoutLeft = 0, cutoutRight = 136, clearance = 16))
        assertEquals(DockedPlacement(centre = 540, inBand = false, cameraGap = 0),
            dockedPlacement(screenWidth = 1080, statusBarShown = true, cutoutLeft = 0, cutoutRight = 0, clearance = 16))
    }

    @Test fun `with the status bar hidden the docked pill spans a centred camera in the empty band`() {
        // The camera is kept clear in the middle of the pill: its width plus the clearance on both sides.
        assertEquals(DockedPlacement(centre = 720, inBand = true, cameraGap = 108),
            dockedPlacement(screenWidth = 1440, statusBarShown = false, cutoutLeft = 682, cutoutRight = 758, clearance = 16))
        // A wide centred notch is spanned the same way.
        assertEquals(DockedPlacement(centre = 540, inBand = true, cameraGap = 432),
            dockedPlacement(screenWidth = 1080, statusBarShown = false, cutoutLeft = 340, cutoutRight = 740, clearance = 16))
        // A camera slightly off the middle (within an eighth of the width) is still the one spanned.
        assertEquals(DockedPlacement(centre = 600, inBand = true, cameraGap = 72),
            dockedPlacement(screenWidth = 1080, statusBarShown = false, cutoutLeft = 580, cutoutRight = 620, clearance = 16))
        // Corner hole or none: nothing to span, the pill is centred on the screen.
        assertEquals(DockedPlacement(centre = 540, inBand = true, cameraGap = 0),
            dockedPlacement(screenWidth = 1080, statusBarShown = false, cutoutLeft = 944, cutoutRight = 1080, clearance = 16))
        assertEquals(DockedPlacement(centre = 540, inBand = true, cameraGap = 0),
            dockedPlacement(screenWidth = 1080, statusBarShown = false, cutoutLeft = 0, cutoutRight = 0, clearance = 16))
    }

    @Test fun `the spanning pill has equal sides so the camera is in its exact middle, and stays on screen`() {
        assertEquals(2 * 48 + 108, splitPillWidth(markSide = 30, textSide = 48, cameraGap = 108))
        assertEquals(2 * 30 + 108, splitPillWidth(markSide = 30, textSide = 20, cameraGap = 108))
        // Centred on the camera: the pill's middle is the camera's middle.
        val width = splitPillWidth(markSide = 30, textSide = 48, cameraGap = 108)
        assertEquals(720, centredLeft(centre = 720, width = width, screenWidth = 1440) + width / 2)
        // Never off either edge, even for a view wider than the room on one side.
        assertEquals(0, centredLeft(centre = 100, width = 400, screenWidth = 1080))
        assertEquals(680, centredLeft(centre = 1000, width = 400, screenWidth = 1080))
        assertEquals(0, centredLeft(centre = 540, width = 1200, screenWidth = 1080))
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
