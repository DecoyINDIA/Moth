package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTalliesTest {
    private fun AppTallies.page(index: Int, t: Long = 0) = scrolled("Pager", index, index, -1, t)
    /** No lead time: an item counts the moment it leads (the 1 second rule is tested below and in PagedReelTallyTest). */
    private fun tallies() = AppTallies(1000, dwellMs = 0)

    @Test fun `counts are kept per app and the total is their sum`() {
        val tallies = tallies()
        tallies.open("insta", 0); tallies.page(0); tallies.page(1); tallies.page(2)
        tallies.open("yt", 0); tallies.page(0); tallies.page(1)
        assertEquals(listOf("insta" to 3L, "yt" to 2L), tallies.counts())
        assertEquals(5, tallies.total)
    }

    @Test fun `switching to another app and back keeps every count`() {
        val tallies = tallies()
        tallies.open("insta", 0); tallies.page(0); tallies.page(1)
        tallies.open("yt", 0); tallies.page(0)
        tallies.open("insta", 0, onItem = true)
        assertEquals(3, tallies.total)
        assertEquals(listOf("insta" to 2L, "yt" to 1L), tallies.counts())
    }

    @Test fun `leaving all watched apps keeps the counts`() {
        val tallies = tallies()
        tallies.open("insta", 0); tallies.page(0); tallies.page(1)
        tallies.leave(0)
        assertEquals(2, tallies.total)
        assertFalse(tallies.page(2)) // nothing is open: ignored
        assertEquals(2, tallies.total)
    }

    @Test fun `coming back starts a new visit and counts the item on screen once`() {
        val tallies = tallies()
        tallies.open("insta", 0); tallies.page(4); tallies.page(5)
        tallies.leave(0)
        tallies.open("insta", 0, onItem = true)
        assertTrue(tallies.page(5)) // new visit: baseline counts once
        assertFalse(tallies.page(5))
        assertTrue(tallies.page(6))
        assertEquals(4, tallies.total)
    }

    @Test fun `reopening the app already on screen changes nothing`() {
        val tallies = tallies()
        tallies.open("insta", 0); tallies.page(0); tallies.page(1)
        assertFalse(tallies.open("insta", 0))
        assertFalse(tallies.page(1)) // still the same visit, same page
        assertEquals(2, tallies.total)
    }

    @Test fun `reset clears every app but keeps the apps listed`() {
        val tallies = tallies()
        tallies.open("insta", 0); tallies.page(0)
        tallies.open("yt", 0); tallies.page(0)
        tallies.reset()
        assertEquals(0, tallies.total)
        assertEquals(listOf("insta" to 0L, "yt" to 0L), tallies.counts())
        assertTrue(tallies.page(3))
        assertEquals(1, tallies.total)
    }

    @Test fun `the open app's items count after a second on screen, by timer or on leaving`() {
        val tallies = AppTallies(1000)
        tallies.open("insta", 0, onItem = true)
        tallies.page(0, t = 300) // on screen since the app opened at 0
        assertEquals(1_000, tallies.nextDueMs())
        assertFalse(tallies.tick(999))
        assertTrue(tallies.tick(1_000))
        tallies.page(1, t = 2_000)
        assertFalse("switching after 0.5 s does not count reel 1", tallies.open("yt", 2_500))
        tallies.page(0, t = 2_600) // YouTube's first reel, timed from this event (YouTube opened elsewhere)
        assertEquals(PagedReelTally.NONE, AppTallies(1000).nextDueMs())
        assertTrue("leaving after 2 s counts it", tallies.leave(4_500))
        assertFalse(tallies.tick(10_000)) // nothing is open
        assertEquals(listOf("insta" to 1L, "yt" to 1L), tallies.counts())
    }
}
