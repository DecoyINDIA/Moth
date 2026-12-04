package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReelSurfaceGateTest {
    private val list = "androidx.recyclerview.widget.RecyclerView"
    private val page = 2400

    private fun ReelSurfaceGate.rv(from: Int, to: Int, dy: Int, cls: String = list, dx: Int = 0) =
        scrolled(ScrollShape(cls, from, to, dy, dx, 0))

    /** One swipe in a full-screen pager from page [k] to k + 1: mid-swipe shows both pages, then it settles. */
    private fun ReelSurfaceGate.swipe(k: Int, cls: String = list): List<ScrollShape> =
        rv(k, k + 1, 700, cls) + rv(k + 1, k + 1, 1700, cls)

    private fun tallyOf(events: List<ScrollShape>, tally: PagedReelTally = PagedReelTally(page)): PagedReelTally {
        events.forEach { tally.scrolled(it.className, it.from, it.to, it.dy, it.timeMs, it.dx) }
        return tally
    }

    @Test fun `a home feed or a long video page never turns the surface on`() {
        val gate = ReelSurfaceGate(page)
        repeat(6) { assertTrue(gate.rv(it, it + 2, 500).isEmpty()) } // three videos visible at a time
        assertFalse(gate.active)
    }

    @Test fun `a feed that settles on tall posts moves less than a screen per post and stays off`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0)
        assertTrue(gate.rv(0, 1, 500).isEmpty())
        assertTrue(gate.rv(1, 1, 700).isEmpty()) // a post is about a third of a screen, not a page
        assertFalse(gate.active)
    }

    @Test fun `the first swipe in a reel pager turns the surface on and counts the reel it left too`() {
        val gate = ReelSurfaceGate(page)
        assertTrue(gate.rv(0, 0, 0).isEmpty()) // the first reel on screen: nothing yet
        assertFalse(gate.active)
        assertTrue(gate.rv(0, 1, 700).isEmpty())
        val reads = gate.rv(1, 1, 1700)
        assertTrue(gate.active)
        assertEquals(2, reads.size)
        assertEquals(2, tallyOf(reads).count) // the reel it was on, then the one it swiped to
    }

    @Test fun `once on every swipe reaches the counter and counts once`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0)
        val tally = tallyOf(gate.swipe(0))
        (1 until 5).forEach { tallyOf(gate.swipe(it), tally) }
        assertEquals(6, tally.count)
    }

    @Test fun `distances Android did not measure still count as a pager step`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(2, 2, -1, dx = -1)
        val reads = gate.rv(3, 3, -1, dx = -1)
        assertTrue(gate.active)
        assertEquals(2, reads.size)
    }

    @Test fun `three items visible in a vertical list turns the surface off and nothing counts`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0); gate.swipe(0)
        assertTrue(gate.active)
        assertTrue(gate.rv(4, 6, 600, cls = "CommentList").isEmpty())
        assertFalse(gate.active)
        assertTrue(gate.rv(2, 2, 100).isEmpty())
    }

    @Test fun `the pager turns back on with its next swipe after a comment list`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0); gate.swipe(0)
        gate.rv(4, 6, 600, cls = "CommentList")
        assertFalse(gate.active)
        val reads = gate.swipe(1) // the pager's own baseline from before the list is still known
        assertTrue(gate.active)
        assertTrue(reads.isNotEmpty())
    }

    @Test fun `a list of the same class as the pager makes it forget its baseline`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0); gate.swipe(0)
        gate.rv(5, 7, 600) // the same class, three visible: now the home feed
        assertFalse(gate.active)
        assertTrue(gate.rv(2, 2, 900).isEmpty()) // a lone settled page is only a new baseline
        assertFalse(gate.active)
    }

    @Test fun `sideways movement and events without positions never change the surface`() {
        val gate = ReelSurfaceGate(page)
        assertTrue(gate.scrolled(ScrollShape(list, 0, 0, 0, 400, 0)).isEmpty())
        assertTrue(gate.scrolled(ScrollShape(list, -1, -1, 300, 0, 0)).isEmpty())
        assertTrue(gate.scrolled(ScrollShape(null, 0, 0, 700, 0, 0)).isEmpty())
        gate.rv(0, 0, 0); gate.swipe(0)
        assertTrue(gate.active)
        assertEquals(1, gate.scrolled(ScrollShape(list, 0, 0, 0, 400, 0)).size) // a story strip: passes, no change
        assertEquals(1, gate.scrolled(ScrollShape(list, -1, -1, 300, 0, 0)).size)
        assertTrue(gate.active)
    }

    @Test fun `resetting turns the surface off and forgets every view`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0); gate.swipe(0)
        gate.reset()
        assertFalse(gate.active)
        assertTrue(gate.rv(1, 1, 1700).isEmpty()) // no baseline: a first sight, not a step
        assertFalse(gate.active)
    }

    @Test fun `travel on one page is kept until the page changes, so a current-item pager turns on`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0)
        repeat(8) { gate.rv(0, 0, 100) } // dragging: the pager still reports page 0
        assertTrue(gate.rv(1, 1, 100).isEmpty()) // flips on release after 900 px: not yet a page of travel
        repeat(13) { gate.rv(1, 1, 100) }
        repeat(8) { gate.rv(1, 1, 100) } // the next swipe's drag
        val reads = gate.rv(2, 2, 100) // 2200 px since the last change
        assertTrue(gate.active)
        assertEquals(2, reads.size)
    }

    @Test fun `scrolling back and forth on one post does not add up to a page`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0)
        repeat(6) { gate.rv(0, 0, 600); gate.rv(0, 0, -600) } // 7200 px moved, none of it net
        gate.rv(0, 1, 300)
        assertTrue(gate.rv(1, 1, 300).isEmpty())
        assertFalse(gate.active)
    }

    @Test fun `movement that cancels out is not read as an unmeasured step`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0)
        gate.rv(0, 0, 500)
        assertTrue(gate.rv(1, 1, -500).isEmpty()) // moved, net zero: not a page of travel
        assertFalse(gate.active)
    }

    @Test fun `a feed row taller than most of the screen can look like a pager step`() {
        // Pins a known weak spot (MTH-034 review): rows of 2000 px in a 2400 px display read as pager pages.
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0)
        repeat(10) { gate.rv(0, 1, 190) } // 1900 px with two rows visible
        gate.rv(1, 1, 100)
        assertTrue(gate.active)
    }

    @Test fun `swiping back to the previous reel counts as a step`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(3, 3, 0)
        assertTrue(gate.rv(2, 3, -700).isEmpty())
        gate.rv(2, 2, -1700)
        assertTrue(gate.active)
    }

    /** The shape the Shorts pager sent on the API 36 emulator (MTH-027): no positions, no distance. */
    private fun ReelSurfaceGate.blank(atMs: Long, cls: String = "ShortsPager", unmeasured: Boolean = false) =
        scrolled(ScrollShape(cls, -1, -1, if (unmeasured) -1 else 0, if (unmeasured) -1 else 0, atMs))

    @Test fun `a pager that reports nothing turns on with its third swipe and counts all three`() {
        val gate = ReelSurfaceGate(page)
        assertTrue(gate.blank(1_000).isEmpty())
        assertTrue(gate.blank(1_100).isEmpty()) // the same burst
        assertTrue(gate.blank(2_000, unmeasured = true).isEmpty()) // a second swipe: not yet
        assertFalse(gate.active)
        val reads = gate.blank(3_000)
        assertTrue(gate.active)
        assertEquals(3, tallyOf(reads).count)
    }

    @Test fun `once on a pager that reports nothing keeps counting each swipe`() {
        val gate = ReelSurfaceGate(page)
        gate.blank(1_000); gate.blank(2_000)
        val tally = tallyOf(gate.blank(3_000))
        tallyOf(gate.blank(3_100), tally) // same burst
        tallyOf(gate.blank(4_000), tally)
        tallyOf(gate.blank(5_000), tally)
        assertEquals(5, tally.count)
    }

    @Test fun `a class that has shown a list never turns on from blank events`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 3, 400, cls = "Feed")
        gate.blank(1_000, cls = "Feed"); gate.blank(2_000, cls = "Feed")
        assertTrue(gate.blank(3_000, cls = "Feed").isEmpty())
        assertFalse(gate.active)
    }

    @Test fun `a view that reports distance without positions never turns the surface on`() {
        val gate = ReelSurfaceGate(page)
        repeat(5) { assertTrue(gate.scrolled(ScrollShape("ScrollView", -1, -1, 900, 0, it * 1_000L)).isEmpty()) }
        assertFalse(gate.active)
    }

    @Test fun `a window change turns the surface off until the next pager step`() {
        val gate = ReelSurfaceGate(page)
        gate.rv(0, 0, 0); gate.swipe(0)
        gate.windowChanged()
        assertFalse(gate.active)
        assertTrue(gate.rv(1, 2, 500).isEmpty()) // two posts on another screen: not decisive
        assertFalse(gate.active)
        assertTrue(gate.swipe(1).isNotEmpty()) // back in the pager
        assertTrue(gate.active)
    }

    @Test fun `layout passes from a scroll view that reports distance never turn the surface on`() {
        val gate = ReelSurfaceGate(page)
        gate.scrolled(ScrollShape("NestedScrollView", -1, -1, 400, 0, 0))
        listOf(1_000L, 2_000L, 3_000L, 4_000L).forEach { assertTrue(gate.blank(it, cls = "NestedScrollView").isEmpty()) }
        assertFalse(gate.active)
    }

    @Test fun `a loading list that sends two blank bursts then its items never turns on`() {
        val gate = ReelSurfaceGate(page)
        gate.blank(500, cls = list); gate.blank(1_500, cls = list) // still empty while loading
        assertTrue(gate.rv(0, 3, 0).isEmpty()) // loaded: four items visible
        assertTrue(gate.blank(3_000, cls = list).isEmpty())
        assertFalse(gate.active)
    }

    @Test fun `a blank pager that later reports a position turns the surface off`() {
        val gate = ReelSurfaceGate(page)
        gate.blank(1_000, cls = list); gate.blank(2_000, cls = list); gate.blank(3_000, cls = list)
        assertTrue(gate.active)
        gate.rv(0, 1, 300) // it was a list after all
        assertFalse(gate.active)
        assertTrue(gate.blank(5_000, cls = list).isEmpty())
    }

    @Test fun `a window change needs fresh bursts from a blank pager`() {
        val gate = ReelSurfaceGate(page)
        gate.blank(1_000); gate.blank(2_000); gate.blank(3_000)
        gate.windowChanged()
        assertTrue(gate.blank(4_000).isEmpty())
        assertTrue(gate.blank(5_000).isEmpty())
        assertFalse(gate.active)
        assertEquals(3, gate.blank(6_000).size)
    }
}
