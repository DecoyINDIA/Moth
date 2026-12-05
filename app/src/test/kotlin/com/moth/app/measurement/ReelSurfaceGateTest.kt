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

    /** The counter with no lead time, so the count shows which Shorts the gate passes on; the second is tested apart. */
    private fun tallyOf(events: List<ScrollShape>, tally: PagedReelTally = PagedReelTally(page, dwellMs = 0)): PagedReelTally {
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

    @Test fun `a view without positions that moves under half a screen per swipe never turns the surface on`() {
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

    // MTH-035: a pager that reports travel but no positions (the YouTube Shorts shape).

    private val shorts = "TravelPager"
    private val pageTravel = 2_200 // a Short is the screen minus the bottom bar

    /** One burst of travel-only events starting at [t0], 100 ms apart. */
    private fun ReelSurfaceGate.travel(t0: Long, vararg dy: Int, cls: String = shorts): List<ScrollShape> =
        dy.withIndex().flatMap { (i, d) -> scrolled(ScrollShape(cls, -1, -1, d, 0, t0 + i * 100L)) }

    private fun ReelSurfaceGate.pageSwipe(t0: Long, sign: Int = 1) = travel(t0, sign * 1_200, sign * 950, sign * 50)

    @Test fun `a travel-only pager turns on when a second swipe moves exactly as far as the first`() {
        val gate = ReelSurfaceGate(page)
        assertTrue(gate.pageSwipe(0).isEmpty())
        assertFalse(gate.active)
        val reads = gate.pageSwipe(2_000)
        assertTrue(gate.active)
        // The Short started on, then one position per swipe: the counter adds 3.
        assertEquals(3, tallyOf(reads).count)
        assertEquals(1, tallyOf(gate.pageSwipe(4_000), tallyOf(reads)).count - 3)
    }

    @Test fun `a scroll view that never moves the same distance twice stays off`() {
        val gate = ReelSurfaceGate(page)
        var t = 0L
        for (d in intArrayOf(1_500, 1_800, 1_400, 2_000, 1_650)) { assertTrue(gate.travel(t, d / 2, d - d / 2).isEmpty()); t += 2_000 }
        assertFalse(gate.active)
    }

    @Test fun `swiping back moves the position without counting and the next forward swipe counts again`() {
        val gate = ReelSurfaceGate(page)
        val tally = tallyOf(gate.pageSwipe(0) + gate.pageSwipe(2_000))
        assertEquals(3, tally.count)
        tallyOf(gate.pageSwipe(4_000, sign = -1), tally)
        assertEquals(3, tally.count)
        tallyOf(gate.pageSwipe(6_000), tally)
        assertEquals(4, tally.count)
    }

    @Test fun `two quick swipes merged into one burst count two Shorts`() {
        val gate = ReelSurfaceGate(page)
        val tally = tallyOf(gate.pageSwipe(0) + gate.pageSwipe(2_000))
        tallyOf(gate.travel(4_000, 1_200, 1_000, 1_100, 1_100), tally) // 4400 px: two pages, no quiet gap
        assertEquals(5, tally.count)
    }

    @Test fun `a drag held still part-way then finished counts once and keeps the gate on`() {
        val gate = ReelSurfaceGate(page)
        val tally = tallyOf(gate.pageSwipe(0) + gate.pageSwipe(2_000))
        tallyOf(gate.travel(4_000, 600), tally) // finger held still for over a second
        tallyOf(gate.travel(6_000, 1_000, 600), tally)
        assertTrue(gate.active)
        assertEquals(4, tally.count)
    }

    @Test fun `two swipes that come to rest between pages turn a travel-only pager off`() {
        val gate = ReelSurfaceGate(page)
        gate.pageSwipe(0); gate.pageSwipe(2_000)
        assertTrue(gate.active)
        gate.travel(4_000, 700); gate.travel(6_000, 900); gate.travel(8_000, 300)
        assertFalse(gate.active)
    }

    @Test fun `parent views that move with the pager are never passed to the counter`() {
        val gate = ReelSurfaceGate(page)
        gate.pageSwipe(0); gate.pageSwipe(2_000)
        assertTrue(gate.travel(4_100, 1_100, -1_100, cls = "android.view.ViewGroup").isEmpty())
    }

    @Test fun `leaving from a reel pager and coming back soon turns the gate straight back on`() {
        val gate = ReelSurfaceGate(page, resumeMs = 60_000)
        gate.open(0)
        gate.pageSwipe(0); gate.pageSwipe(2_000)
        gate.leave(10_000)
        assertFalse(gate.active)
        gate.open(30_000)
        assertTrue(gate.active)
        // The page height is kept, so the first swipe after returning counts.
        assertEquals(1, tallyOf(gate.pageSwipe(31_000)).count)
    }

    @Test fun `coming back after the resume time, after leaving from a feed, or after reset waits for a pager step`() {
        val late = ReelSurfaceGate(page, resumeMs = 60_000)
        late.open(0); late.pageSwipe(0); late.pageSwipe(2_000)
        late.leave(10_000); late.open(70_001)
        assertFalse(late.active)

        val feed = ReelSurfaceGate(page, resumeMs = 60_000)
        feed.open(0)
        feed.rv(0, 3, 400)
        feed.leave(1_000); feed.open(2_000)
        assertFalse(feed.active)

        val reset = ReelSurfaceGate(page, resumeMs = 60_000)
        reset.open(0); reset.pageSwipe(0); reset.pageSwipe(2_000)
        reset.leave(10_000); reset.reset(); reset.open(11_000)
        assertFalse(reset.active)
    }

    @Test fun `a positioned reel pager also resumes when its app returns`() {
        val gate = ReelSurfaceGate(page)
        gate.open(0)
        gate.rv(0, 0, 0); gate.swipe(0)
        assertTrue(gate.active)
        gate.leave(5_000); gate.open(6_000)
        assertTrue(gate.active)
        assertEquals(1, gate.rv(1, 1, 0).size) // passes to the counter at once
    }

    @Test fun `while a travel-only pager is on, layout passes and parent events without distance count nothing`() {
        val gate = ReelSurfaceGate(page)
        val tally = tallyOf(gate.pageSwipe(0) + gate.pageSwipe(2_000))
        assertEquals(3, tally.count)
        assertTrue(gate.scrolled(ScrollShape("android.view.ViewGroup", -1, -1, 0, 0, 4_000)).isEmpty())
        assertTrue(gate.scrolled(ScrollShape(shorts, -1, -1, 0, 0, 5_000)).isEmpty())
        assertTrue(gate.scrolled(ScrollShape("android.widget.FrameLayout", -1, -1, -1, -1, 6_000)).isEmpty())
        assertEquals(3, tally.count)
    }

    @Test fun `after returning, a layout pass then one swipe counts one Short`() {
        val gate = ReelSurfaceGate(page)
        gate.open(0)
        gate.pageSwipe(0); gate.pageSwipe(2_000)
        gate.leave(10_000); gate.open(20_000)
        val reads = gate.scrolled(ScrollShape(shorts, -1, -1, 0, 0, 20_100)) + gate.pageSwipe(21_000)
        assertEquals(1, tallyOf(reads).count)
    }

    @Test fun `real positions from the pager class do not disturb the counted pages`() {
        val gate = ReelSurfaceGate(page)
        val tally = tallyOf(gate.pageSwipe(0) + gate.pageSwipe(2_000))
        tallyOf(gate.rv(0, 1, 300, cls = shorts), tally) // two items: not decisive, passed through while on
        tallyOf(gate.pageSwipe(4_000), tally)
        assertEquals("the two-item event adds nothing and the next page counts once", 4, tally.count)
        assertTrue(gate.active)
    }

    @Test fun `a window change just before leaving, as the screen turns off, still resumes on return`() {
        val gate = ReelSurfaceGate(page, resumeMs = 60_000)
        gate.open(0)
        gate.pageSwipe(0); gate.pageSwipe(2_000)
        gate.windowChanged(10_000)
        assertFalse(gate.active)
        gate.leave(10_500)
        gate.open(20_000)
        assertTrue(gate.active)
    }

    @Test fun `a window change long before leaving does not resume`() {
        val gate = ReelSurfaceGate(page, resumeMs = 60_000)
        gate.open(0)
        gate.pageSwipe(0); gate.pageSwipe(2_000)
        gate.windowChanged(10_000)
        gate.leave(15_000)
        gate.open(20_000)
        assertFalse(gate.active)
    }

    @Test fun `after a screen-off resume one swipe counts exactly one Short, parents and layout passes included`() {
        val gate = ReelSurfaceGate(page, resumeMs = 60_000)
        gate.open(0)
        gate.pageSwipe(0); gate.pageSwipe(2_000)
        gate.windowChanged(10_000) // the app's window event as the screen turns off
        gate.leave(10_500)
        gate.open(20_000)
        assertTrue(gate.active)
        val reads = gate.scrolled(ScrollShape("android.view.ViewGroup", -1, -1, 0, 0, 20_100)) +
            gate.scrolled(ScrollShape(shorts, -1, -1, 0, 0, 20_200)) +
            gate.travel(21_000, 1_200, cls = "android.view.ViewGroup") +
            gate.pageSwipe(21_000) +
            gate.travel(21_100, -1_200, cls = "android.widget.FrameLayout") +
            gate.scrolled(ScrollShape("android.widget.FrameLayout", -1, -1, 0, 0, 21_300))
        assertEquals(1, tallyOf(reads).count)
    }
}
