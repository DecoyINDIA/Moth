package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTalliesTest {
    private fun AppTallies.page(index: Int) = scrolled("Pager", index, index)

    @Test fun `counts are kept per app and the total is their sum`() {
        val tallies = AppTallies(1000)
        tallies.open("insta"); tallies.page(0); tallies.page(1); tallies.page(2)
        tallies.open("yt"); tallies.page(0); tallies.page(1)
        assertEquals(listOf("insta" to 3L, "yt" to 2L), tallies.counts())
        assertEquals(5, tallies.total)
    }

    @Test fun `switching to another app and back keeps every count`() {
        val tallies = AppTallies(1000)
        tallies.open("insta"); tallies.page(0); tallies.page(1)
        tallies.open("yt"); tallies.page(0)
        tallies.open("insta")
        assertEquals(3, tallies.total)
        assertEquals(listOf("insta" to 2L, "yt" to 1L), tallies.counts())
    }

    @Test fun `leaving all watched apps keeps the counts`() {
        val tallies = AppTallies(1000)
        tallies.open("insta"); tallies.page(0); tallies.page(1)
        tallies.leave()
        assertEquals(2, tallies.total)
        assertFalse(tallies.page(2)) // nothing is open: ignored
        assertEquals(2, tallies.total)
    }

    @Test fun `coming back starts a new visit and counts the item on screen once`() {
        val tallies = AppTallies(1000)
        tallies.open("insta"); tallies.page(4); tallies.page(5)
        tallies.leave()
        tallies.open("insta")
        assertTrue(tallies.page(5)) // new visit: baseline counts once
        assertFalse(tallies.page(5))
        assertTrue(tallies.page(6))
        assertEquals(4, tallies.total)
    }

    @Test fun `reopening the app already on screen changes nothing`() {
        val tallies = AppTallies(1000)
        tallies.open("insta"); tallies.page(0); tallies.page(1)
        tallies.open("insta")
        assertFalse(tallies.page(1)) // still the same visit, same page
        assertEquals(2, tallies.total)
    }

    @Test fun `reset clears every app but keeps the apps listed`() {
        val tallies = AppTallies(1000)
        tallies.open("insta"); tallies.page(0)
        tallies.open("yt"); tallies.page(0)
        tallies.reset()
        assertEquals(0, tallies.total)
        assertEquals(listOf("insta" to 0L, "yt" to 0L), tallies.counts())
        assertTrue(tallies.page(3))
        assertEquals(1, tallies.total)
    }
}
