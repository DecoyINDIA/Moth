package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PagedReelTallyTest {
    private fun PagedReelTally.page(index: Int, cls: String = "Pager") = scrolled(cls, index, index)
    private fun PagedReelTally.drag(dy: Int, cls: String = "Pager") = scrolled(cls, -1, -1, dy)
    private fun PagedReelTally.tick(atMs: Long, cls: String = "Pager") = scrolled(cls, -1, -1, 0, atMs)

    @Test fun `the first page counts once and each further page counts once`() {
        val tally = PagedReelTally(1000)
        assertTrue(tally.page(4))
        assertFalse(tally.page(4))
        assertTrue(tally.page(5))
        assertTrue(tally.page(6))
        assertEquals(3, tally.count)
    }

    @Test fun `swiping back and forward again does not count a page twice`() {
        val tally = PagedReelTally(1000)
        (0..3).forEach { tally.page(it) }
        assertFalse(tally.page(2))
        assertFalse(tally.page(3))
        assertTrue(tally.page(4))
        assertEquals(5, tally.count)
    }

    @Test fun `lists showing several items and unnamed views are ignored`() {
        val tally = PagedReelTally(1000)
        assertFalse(tally.scrolled("Pager", 3, 6))
        assertFalse(tally.scrolled("Pager", 3, 6, 400))
        assertFalse(tally.scrolled("Pager", 3, -1))
        assertFalse(tally.scrolled(null, 2, 2))
        assertFalse(tally.scrolled(null, -1, -1, 0, 5_000))
        assertEquals(0, tally.count)
    }

    @Test fun `a new pager starts a new baseline and reset clears everything`() {
        val tally = PagedReelTally(1000)
        tally.page(0); tally.page(1)
        assertTrue(tally.page(0, cls = "Other"))
        assertEquals(3, tally.count)
        tally.reset()
        assertEquals(0, tally.count)
        assertTrue(tally.page(9))
        assertEquals(1, tally.count)
    }

    @Test fun `a pager without indexes counts each further screen of scrolling`() {
        val tally = PagedReelTally(1000)
        assertTrue(tally.drag(300)) // first item on screen
        assertFalse(tally.drag(100)) // 400: still mostly the first item
        assertTrue(tally.drag(200)) // 600: the second item is mostly on screen
        assertFalse(tally.drag(400)) // 1000: settled on the second item
        assertFalse(tally.drag(-1000)) // back to the first
        assertFalse(tally.drag(1000)) // forward again to the second: already counted
        assertTrue(tally.drag(2000)) // two more pages in one event
        assertEquals(4, tally.count)
    }

    @Test fun `a pager with neither index nor distance counts each burst of scrolling once`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        assertTrue(tally.tick(1_000)) // first layout: the item on screen
        assertTrue(tally.tick(5_000)) // swipe
        assertFalse(tally.tick(5_100)) // same swipe still settling
        assertFalse(tally.tick(5_250))
        assertTrue(tally.tick(9_000)) // next swipe
        assertEquals(3, tally.count)
    }

    @Test fun `an unrelated list does not disturb the current pager's burst timing`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        tally.tick(1_000)
        tally.tick(5_000)
        assertFalse(tally.scrolled("Comments", 0, 4)) // a list scroll in between
        assertFalse(tally.tick(5_200)) // still the same swipe
        assertEquals(2, tally.count)
    }

    @Test fun `an undefined distance uses burst timing and the quiet gap boundary counts`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 1_000))
        assertFalse(tally.scrolled("Pager", -1, -1, -1, 1_599))
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 2_199)) // exactly 600 ms after the previous event
        assertEquals(2, tally.count)
    }

    @Test fun `sideways scrolling is not the next item`() {
        val tally = PagedReelTally(1000)
        assertFalse(tally.scrolled("Carousel", -1, -1, 0, 1_000, deltaX = 300))
        assertEquals(0, tally.count)
    }

    @Test fun `distance from an earlier pager does not carry into the next one`() {
        val tally = PagedReelTally(1000)
        tally.drag(1500) // first pager settles on its second page
        assertTrue(tally.page(0, cls = "Indexed")) // a new pager by index
        assertTrue(tally.drag(300)) // the first pager again: a fresh baseline at page 0
        assertFalse(tally.drag(100))
        assertEquals(3, tally.count)
    }

    @Test fun `reset clears distance and burst state`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        tally.drag(1500)
        tally.tick(1_000, cls = "Bursts")
        tally.reset()
        assertTrue(tally.tick(1_100, cls = "Bursts")) // no leftover timing from before the reset
        assertTrue(tally.drag(300))
        assertFalse(tally.drag(100)) // offset restarted at 0
        assertEquals(2, tally.count)
    }

    @Test fun `ending a visit keeps the count but the next visit counts its first item again`() {
        val tally = PagedReelTally(1000)
        tally.page(3); tally.page(4)
        tally.endVisit()
        assertEquals(2, tally.count)
        assertTrue(tally.page(4))
        assertFalse(tally.page(4))
        assertEquals(3, tally.count)
    }
}
