package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PagedReelTallyTest {
    private val list = "androidx.recyclerview.widget.RecyclerView"

    /** An older view that reports positions but no distance. */
    private fun PagedReelTally.page(index: Int, cls: String = "Pager") = scrolled(cls, index, index)
    /** A current RecyclerView: positions plus the real distance moved since the last event (0 on a layout pass). */
    private fun PagedReelTally.rv(from: Int, to: Int, dy: Int, cls: String = list) = scrolled(cls, from, to, dy, 0, 0)
    private fun PagedReelTally.drag(dy: Int, cls: String = "Pager") = scrolled(cls, -1, -1, dy, 0, 0)
    private fun PagedReelTally.tick(atMs: Long, cls: String = "Pager") = scrolled(cls, -1, -1, 0, atMs, 0)

    /** One swipe in a full-screen RecyclerView pager from page [k] to k + 1. */
    private fun PagedReelTally.swipe(k: Int, cls: String = list): Boolean {
        val during = rv(k, k + 1, 700, cls)
        val settled = rv(k + 1, k + 1, 1300, cls)
        return during || settled
    }

    @Test fun `the first page counts once and each further page counts once`() {
        val tally = PagedReelTally(1000)
        assertTrue(tally.page(4))
        assertFalse(tally.page(4))
        assertTrue(tally.page(5))
        assertTrue(tally.page(6))
        assertEquals(3, tally.count)
    }

    @Test fun `a recycler pager counts the page it opens on and one per swipe`() {
        val tally = PagedReelTally(2400)
        assertTrue(tally.rv(0, 0, 0)) // opened: the item on screen
        (0 until 5).forEach { assertTrue(tally.swipe(it)) }
        assertEquals(6, tally.count)
    }

    @Test fun `a pager whose next page peeks in at rest still counts every swipe`() {
        val tally = PagedReelTally(2400)
        tally.rv(0, 1, 0) // at rest the next page shows a sliver: no single page is ever reported
        assertTrue(tally.rv(1, 2, 2300))
        assertTrue(tally.rv(2, 3, 2300))
        assertTrue(tally.rv(3, 4, 2300))
        assertEquals(3, tally.count)
    }

    @Test fun `a swipe that springs back does not count`() {
        val tally = PagedReelTally(2400)
        tally.rv(3, 3, 0)
        assertFalse(tally.rv(3, 4, 400))
        assertFalse(tally.rv(3, 4, -300))
        assertFalse(tally.rv(3, 3, -100))
        assertEquals(1, tally.count)
    }

    @Test fun `swiping back moves the position and swiping forward again counts again`() {
        val tally = PagedReelTally(2400)
        tally.rv(0, 0, 0); tally.swipe(0); tally.swipe(1) // pages 0, 1, 2
        assertFalse(tally.rv(1, 2, -1200))
        assertFalse(tally.rv(1, 1, -1200))
        assertTrue(tally.swipe(1)) // page 2 again
        assertEquals(4, tally.count)
    }

    @Test fun `a fresh list that starts again at zero keeps counting (Shorts reopened)`() {
        val tally = PagedReelTally(2400)
        tally.rv(0, 0, 0)
        (0 until 30).forEach { tally.swipe(it) } // deep into the first Shorts session
        assertEquals(31, tally.count)
        // The viewer goes back and opens Shorts again: a new list from position 0 with the same class.
        assertTrue(tally.rv(0, 1, 900)) // first swipe of the new list: it opened on a new item
        assertTrue(tally.rv(1, 1, 1500))
        assertTrue(tally.swipe(1))
        assertTrue(tally.swipe(2))
        assertEquals(35, tally.count)
    }

    @Test fun `a video viewer opened from a timeline of the same class counts each video (X)`() {
        val tally = PagedReelTally(2400)
        tally.rv(40, 42, 0) // the timeline, already far down
        tally.rv(41, 43, 500) // posts scrolled past
        assertEquals(1, tally.count)
        tally.rv(0, 0, 0) // the full-screen viewer opens: a layout pass, no movement
        tally.rv(0, 1, 1000) // first swipe in the viewer
        tally.rv(1, 1, 1400)
        tally.swipe(1); tally.swipe(2); tally.swipe(3)
        assertEquals(1 + 1 + 4, tally.count) // the opened video plus four swipes
        tally.rv(41, 43, 0) // back on the timeline: a layout pass
        assertFalse(tally.rv(41, 43, 300)) // scrolling the timeline again is not a leap of 38 posts
        assertTrue(tally.rv(42, 44, 600))
        assertEquals(7, tally.count)
    }

    @Test fun `a sliding window that renumbers its pages does not stop counting`() {
        val tally = PagedReelTally(2400)
        tally.rv(1, 1, 0)
        assertTrue(tally.swipe(1)) // now on 2
        tally.rv(1, 1, 0) // the adapter drops a page above: the same item is now 1, no movement
        assertTrue(tally.swipe(1))
        tally.rv(1, 1, 0)
        assertTrue(tally.swipe(1))
        assertEquals(4, tally.count)
    }

    @Test fun `a feed counts the posts scrolled past and not on first sight`() {
        val tally = PagedReelTally(2400)
        assertFalse(tally.rv(0, 2, 0)) // a feed with three posts on screen
        assertFalse(tally.rv(0, 3, 400))
        assertTrue(tally.rv(1, 3, 500))
        assertTrue(tally.rv(4, 6, 1500)) // a quick fling past three posts
        assertFalse(tally.rv(2, 4, -1200))
        assertEquals(4, tally.count)
    }

    @Test fun `a nested strip of the same class neither freezes nor inflates the feed`() {
        val tally = PagedReelTally(2400)
        tally.rv(10, 12, 0)
        assertTrue(tally.rv(11, 13, 400))
        assertFalse(tally.scrolled(list, 0, 4, 0, 0, 350)) // the strip is swiped sideways
        assertFalse(tally.rv(0, 4, 0)) // the strip rebinds on a layout pass
        assertTrue(tally.rv(12, 14, 500)) // the feed goes on
        assertFalse(tally.rv(0, 4, 0))
        assertTrue(tally.rv(13, 15, 500))
        assertEquals(3, tally.count)
    }

    @Test fun `a leap too far forward for one scroll step is another list`() {
        val tally = PagedReelTally(2400)
        tally.rv(2, 2, 0)
        assertFalse(tally.rv(40, 40, 600))
        assertTrue(tally.rv(41, 41, 600))
        assertEquals(2, tally.count)
    }

    @Test fun `each view keeps its own position`() {
        val tally = PagedReelTally(2400)
        tally.page(0, cls = "A"); tally.page(1, cls = "A")
        assertTrue(tally.page(7, cls = "B")) // first sight of B
        assertTrue(tally.page(2, cls = "A")) // A goes on from its own position
        assertFalse(tally.page(7, cls = "B")) // switching back to B adds nothing
        assertEquals(4, tally.count)
    }

    @Test fun `unnamed views and sideways scrolling are ignored`() {
        val tally = PagedReelTally(1000)
        assertFalse(tally.scrolled(null, 2, 2))
        assertFalse(tally.scrolled(null, -1, -1, 0, 5_000))
        assertFalse(tally.scrolled("Carousel", -1, -1, 0, 1_000, deltaX = 300))
        assertFalse(tally.scrolled("Carousel", 0, 0, 0, 1_000, deltaX = 300))
        assertEquals(0, tally.count)
    }

    @Test fun `a view without positions counts each further screen of scrolling`() {
        val tally = PagedReelTally(1000)
        assertTrue(tally.drag(300)) // first item on screen
        assertFalse(tally.drag(100)) // 400: still mostly the first item
        assertTrue(tally.drag(200)) // 600: the second item is mostly on screen
        assertFalse(tally.drag(400)) // 1000: settled on the second item
        assertFalse(tally.drag(-1000)) // back to the first
        assertTrue(tally.drag(1000)) // forward again to the second
        assertTrue(tally.drag(2000)) // two more items in one event
        assertEquals(5, tally.count)
    }

    @Test fun `batched unmeasured distances are not read as scrolling back`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        assertTrue(tally.scrolled("Pager", -1, -1, -2, 1_000, -2)) // two unmeasured events batched
        assertTrue(tally.scrolled("Pager", -1, -1, -3, 2_000, -3))
        assertEquals(2, tally.count)
    }

    @Test fun `a pager with neither position nor distance counts each burst of scrolling once`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        assertTrue(tally.tick(1_000)) // first layout: the item on screen
        assertTrue(tally.tick(5_000)) // swipe
        assertFalse(tally.tick(5_100)) // same swipe still settling
        assertFalse(tally.tick(5_250))
        assertTrue(tally.tick(9_000)) // next swipe
        assertEquals(3, tally.count)
    }

    @Test fun `another view's events do not disturb a pager's burst timing`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        tally.tick(1_000)
        tally.tick(5_000)
        assertFalse(tally.scrolled("Comments", 0, 4)) // a list scroll in between
        assertFalse(tally.tick(5_200)) // still the same swipe
        assertTrue(tally.tick(5_100, cls = "Other")) // another view's first event counts for that view only
        assertFalse(tally.tick(5_300)) // and does not end this pager's burst
        assertTrue(tally.tick(6_000))
        assertEquals(4, tally.count)
    }

    @Test fun `zero-distance events from a view that reports distance are layout passes`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        tally.drag(300)
        assertFalse(tally.tick(5_000))
        assertFalse(tally.tick(9_000))
        assertEquals(1, tally.count)
    }

    @Test fun `an undefined distance uses burst timing and the quiet gap boundary counts`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 1_000))
        assertFalse(tally.scrolled("Pager", -1, -1, -1, 1_599))
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 2_199)) // exactly 600 ms after the previous event
        assertEquals(2, tally.count)
    }

    @Test fun `reset clears every view`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        tally.drag(1500)
        tally.tick(1_000, cls = "Bursts")
        tally.page(4, cls = "Indexed")
        tally.reset()
        assertEquals(0, tally.count)
        assertTrue(tally.tick(1_100, cls = "Bursts")) // no leftover timing from before the reset
        assertTrue(tally.drag(300))
        assertFalse(tally.drag(100)) // offset restarted at 0
        assertTrue(tally.page(4, cls = "Indexed"))
        assertEquals(3, tally.count)
    }

    @Test fun `a sideways nudge does not switch off burst counting`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        assertTrue(tally.tick(1_000))
        assertFalse(tally.scrolled("Pager", -1, -1, 0, 1_100, 40)) // a small sideways drag of the same view
        assertTrue(tally.tick(5_000)) // the next swipe still counts
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 9_000, -1)) // so does an unmeasured event
        assertEquals(3, tally.count)
    }

    @Test fun `unmeasured events still count by timing in a view that reports distance`() {
        val tally = PagedReelTally(1000, quietMs = 600)
        tally.drag(300)
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 5_000, -1))
        assertEquals(2, tally.count)
    }

    @Test fun `two lists of one class interleaving count a fresh list once per quiet gap`() {
        val tally = PagedReelTally(2400, quietMs = 600)
        tally.scrolled(list, 30, 30, 0, 1_000, 0) // list A
        assertTrue(tally.scrolled(list, 0, 0, 500, 1_100, 0)) // list B scrolling forward: a fresh list
        tally.scrolled(list, 30, 30, 500, 1_200, 0) // A again: a leap, no count
        assertFalse(tally.scrolled(list, 0, 0, 500, 1_300, 0)) // B again within the gap: no second fresh list
        assertEquals(2, tally.count)
    }

    @Test fun `the leap limit and the fresh list size are boundaries`() {
        val pager = PagedReelTally(2400)
        pager.rv(0, 0, 0)
        assertTrue(pager.rv(3, 3, 2400)) // three items in one step: still one list
        assertFalse(pager.rv(7, 7, 2400)) // four: another list
        assertEquals(4, pager.count)
        val feed = PagedReelTally(2400)
        feed.rv(50, 52, 0)
        assertFalse(feed.rv(0, 2, 600)) // a fresh list showing three items: no count for its first item
        val viewer = PagedReelTally(2400)
        viewer.rv(50, 52, 0)
        assertTrue(viewer.rv(0, 1, 600)) // showing two: a pager between pages, its first item counts
    }

    @Test fun `a ViewPager2 page change reports one page with real distance`() {
        val tally = PagedReelTally(2400)
        assertTrue(tally.rv(5, 5, 0))
        assertFalse(tally.rv(5, 5, 900)) // dragging, the old page is still current
        assertTrue(tally.rv(6, 6, 1500))
        assertFalse(tally.rv(6, 6, 0)) // a layout pass on the new page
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
