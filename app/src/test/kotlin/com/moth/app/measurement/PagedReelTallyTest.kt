package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PagedReelTallyTest {
    private fun PagedReelTally.page(index: Int, cls: String = "Pager", window: Int = 1) =
        scrolled(cls, window, index, index)

    @Test fun `the first page counts once and each further page counts once`() {
        val tally = PagedReelTally()
        assertTrue(tally.page(4))
        assertFalse(tally.page(4))
        assertTrue(tally.page(5))
        assertTrue(tally.page(6))
        assertEquals(3, tally.count)
    }

    @Test fun `swiping back and forward again does not count a page twice`() {
        val tally = PagedReelTally()
        (0..3).forEach { tally.page(it) }
        assertFalse(tally.page(2))
        assertFalse(tally.page(3))
        assertTrue(tally.page(4))
        assertEquals(5, tally.count)
    }

    @Test fun `lists showing several items or unknown indexes are ignored`() {
        val tally = PagedReelTally()
        assertFalse(tally.scrolled("Pager", 1, 3, 6))
        assertFalse(tally.scrolled("Pager", 1, -1, -1))
        assertFalse(tally.scrolled(null, 1, 2, 2))
        assertEquals(0, tally.count)
    }

    @Test fun `a new pager or window starts a new baseline and reset clears everything`() {
        val tally = PagedReelTally()
        tally.page(0); tally.page(1)
        assertTrue(tally.page(0, window = 2))
        assertEquals(3, tally.count)
        tally.reset()
        assertEquals(0, tally.count)
        assertTrue(tally.page(9))
        assertEquals(1, tally.count)
    }
}
