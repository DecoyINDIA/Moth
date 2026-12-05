package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PagedReelTallyTest {
    private val list = "androidx.recyclerview.widget.RecyclerView"

    /**
     * The structure tests below use no lead time, so an item counts the moment it leads: they check which item leads
     * after each event. The tests under "Lead time" check the 1 second rule itself, with real event times.
     */
    private fun structure(pageHeight: Int = 2400, quietMs: Long = 600) = PagedReelTally(pageHeight, quietMs, dwellMs = 0)

    /** An older view that reports positions but no distance. */
    private fun PagedReelTally.page(index: Int, cls: String = "Pager", t: Long = 0) = scrolled(cls, index, index, -1, t)
    /** A current RecyclerView: positions plus the real distance moved since the last event (0 on a layout pass). */
    private fun PagedReelTally.rv(from: Int, to: Int, dy: Int, cls: String = list, t: Long = 0) = scrolled(cls, from, to, dy, t, 0)
    private fun PagedReelTally.drag(dy: Int, cls: String = "Pager", t: Long = 0) = scrolled(cls, -1, -1, dy, t, 0)
    /** An event with neither position nor distance. */
    private fun PagedReelTally.blank(atMs: Long, cls: String = "Pager") = scrolled(cls, -1, -1, 0, atMs, 0)

    /** One swipe in a full-screen RecyclerView pager from page [k] to k + 1, settling [ms] after it starts. */
    private fun PagedReelTally.swipe(k: Int, cls: String = list, t: Long = 0, ms: Long = 0): Boolean {
        val during = rv(k, k + 1, 700, cls, t)
        val settled = rv(k + 1, k + 1, 1300, cls, t + ms)
        return during || settled
    }

    @Test fun `the first page counts once and each further page counts once`() {
        val tally = structure(1000)
        assertTrue(tally.page(4))
        assertFalse(tally.page(4))
        assertTrue(tally.page(5))
        assertTrue(tally.page(6))
        assertEquals(3, tally.count)
    }

    @Test fun `a recycler pager counts the page it opens on and one per swipe`() {
        val tally = structure()
        assertTrue(tally.rv(0, 0, 0)) // opened: the item on screen
        (0 until 5).forEach { assertTrue(tally.swipe(it)) }
        assertEquals(6, tally.count)
    }

    @Test fun `a pager whose next page peeks in at rest still counts every swipe`() {
        val tally = structure()
        tally.rv(0, 1, 0) // at rest the next page shows a sliver: no single page is ever reported
        assertTrue(tally.rv(1, 2, 2300))
        assertTrue(tally.rv(2, 3, 2300))
        assertTrue(tally.rv(3, 4, 2300))
        assertEquals(3, tally.count)
    }

    @Test fun `a swipe that springs back does not count`() {
        val tally = structure()
        tally.rv(3, 3, 0)
        assertFalse(tally.rv(3, 4, 400))
        assertFalse(tally.rv(3, 4, -300))
        assertFalse(tally.rv(3, 3, -100))
        assertEquals(1, tally.count)
    }

    @Test fun `swiping back moves the position and swiping forward again counts again`() {
        val tally = structure()
        tally.rv(0, 0, 0); tally.swipe(0); tally.swipe(1) // pages 0, 1, 2
        assertFalse(tally.rv(1, 2, -1200))
        assertFalse(tally.rv(1, 1, -1200))
        assertTrue(tally.swipe(1)) // page 2 again
        assertEquals(4, tally.count)
    }

    @Test fun `a fresh list that starts again at zero keeps counting (Shorts reopened)`() {
        val tally = structure()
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

    @Test fun `a video viewer opened from a timeline of the same class leads each video (X)`() {
        val tally = structure()
        tally.rv(40, 42, 0) // the timeline, already far down: several posts, none leads yet
        tally.rv(41, 43, 500) // moved forward: the post now at the top leads
        assertEquals(1, tally.count)
        tally.rv(0, 0, 0) // the full-screen viewer opens: a layout pass, no movement
        tally.rv(0, 1, 1000) // first swipe in the viewer: a fresh list
        tally.rv(1, 1, 1400)
        tally.swipe(1); tally.swipe(2); tally.swipe(3)
        assertEquals(1 + 1 + 4, tally.count) // the opened video plus four swipes
        tally.rv(41, 43, 0) // back on the timeline: a layout pass
        assertTrue(tally.rv(41, 43, 300)) // scrolling on: the post at the top leads again
        assertTrue(tally.rv(42, 44, 600))
        assertEquals(8, tally.count)
    }

    @Test fun `a sliding window that renumbers its pages does not stop counting`() {
        val tally = structure()
        tally.rv(1, 1, 0)
        assertTrue(tally.swipe(1)) // now on 2
        tally.rv(1, 1, 0) // the adapter drops a page above: the same item is now 1, no movement
        assertTrue(tally.swipe(1))
        tally.rv(1, 1, 0)
        assertTrue(tally.swipe(1))
        assertEquals(4, tally.count)
    }

    @Test fun `a feed leads the post at the top, not on first sight, and a fling leads only where it lands`() {
        val tally = structure()
        assertFalse(tally.rv(0, 2, 0)) // a feed with three posts on screen
        assertFalse(tally.rv(0, 3, 400)) // the top post is still the same one
        assertTrue(tally.rv(1, 3, 500))
        assertTrue(tally.rv(4, 6, 1500)) // a quick fling past three posts: one leads
        assertFalse(tally.rv(2, 4, -1200))
        assertEquals(2, tally.count)
    }

    @Test fun `a nested strip of the same class neither freezes nor inflates the feed`() {
        val tally = structure()
        tally.rv(10, 12, 0)
        assertTrue(tally.rv(11, 13, 400))
        assertFalse(tally.scrolled(list, 0, 4, 0, 0, 350)) // the strip is swiped sideways
        assertFalse(tally.rv(0, 4, 0)) // the strip rebinds on a layout pass
        assertTrue(tally.rv(12, 14, 500)) // the feed goes on
        assertFalse(tally.rv(0, 4, 0))
        assertTrue(tally.rv(13, 15, 500))
        assertEquals(3, tally.count)
    }

    @Test fun `a forward leap of any size moves the leading item to where it lands`() {
        val tally = structure()
        tally.rv(2, 2, 0)
        assertTrue(tally.rv(40, 40, 600))
        assertTrue(tally.rv(41, 41, 600))
        assertEquals(3, tally.count)
    }

    @Test fun `each view keeps its own position`() {
        val tally = structure(1000)
        tally.page(0, cls = "A"); tally.page(1, cls = "A")
        assertTrue(tally.page(7, cls = "B")) // first sight of B
        assertTrue(tally.page(2, cls = "A")) // A goes on from its own position
        assertFalse(tally.page(7, cls = "B")) // switching back to B adds nothing
        assertEquals(4, tally.count)
    }

    @Test fun `unnamed views and sideways scrolling are ignored`() {
        val tally = structure(1000)
        assertFalse(tally.scrolled(null, 2, 2))
        assertFalse(tally.scrolled(null, -1, -1, 0, 5_000))
        assertFalse(tally.scrolled("Carousel", -1, -1, 0, 1_000, deltaX = 300))
        assertFalse(tally.scrolled("Carousel", 0, 0, 0, 1_000, deltaX = 300))
        assertEquals(0, tally.count)
    }

    @Test fun `a view without positions leads the item more than half on screen`() {
        val tally = structure(1000)
        assertTrue(tally.drag(300)) // first item on screen
        assertFalse(tally.drag(100)) // 400: still mostly the first item
        assertTrue(tally.drag(200)) // 600: the second item is mostly on screen
        assertFalse(tally.drag(400)) // 1000: settled on the second item
        assertFalse(tally.drag(-1000)) // back to the first
        assertTrue(tally.drag(1000)) // forward again to the second
        assertTrue(tally.drag(2000)) // two more items in one event: only the one it lands on leads
        assertEquals(4, tally.count)
    }

    @Test fun `batched unmeasured distances are not read as scrolling back`() {
        val tally = structure(1000)
        assertTrue(tally.scrolled("Pager", -1, -1, -2, 1_000, -2)) // two unmeasured events batched
        assertTrue(tally.scrolled("Pager", -1, -1, -3, 2_000, -3))
        assertEquals(2, tally.count)
    }

    @Test fun `a pager with neither position nor distance leads a new item with each burst of scrolling`() {
        val tally = structure(1000)
        assertTrue(tally.blank(1_000)) // first layout: the item on screen
        assertTrue(tally.blank(5_000)) // swipe
        assertFalse(tally.blank(5_100)) // same swipe still settling
        assertFalse(tally.blank(5_250))
        assertTrue(tally.blank(9_000)) // next swipe
        assertEquals(3, tally.count)
    }

    @Test fun `another view's events do not disturb a pager's burst timing`() {
        val tally = structure(1000)
        tally.blank(1_000)
        tally.blank(5_000)
        assertFalse(tally.scrolled("Comments", 0, 4)) // a list scroll in between
        assertFalse(tally.blank(5_200)) // still the same swipe
        assertTrue(tally.blank(5_100, cls = "Other")) // another view's first event leads for that view only
        assertFalse(tally.blank(5_300)) // and does not end this pager's burst
        assertTrue(tally.blank(6_000))
        assertEquals(4, tally.count)
    }

    @Test fun `zero-distance events from a view that reports distance are layout passes`() {
        val tally = structure(1000)
        tally.drag(300)
        assertFalse(tally.blank(5_000))
        assertFalse(tally.blank(9_000))
        assertEquals(1, tally.count)
    }

    @Test fun `an undefined distance uses burst timing and the quiet gap boundary is a new burst`() {
        val tally = structure(1000)
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 1_000))
        assertFalse(tally.scrolled("Pager", -1, -1, -1, 1_599))
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 2_199)) // exactly 600 ms after the previous event
        assertEquals(2, tally.count)
    }

    @Test fun `reset clears every view`() {
        val tally = structure(1000)
        tally.drag(1500)
        tally.blank(1_000, cls = "Bursts")
        tally.page(4, cls = "Indexed")
        tally.reset()
        assertEquals(0, tally.count)
        assertTrue(tally.blank(1_100, cls = "Bursts")) // no leftover timing from before the reset
        assertTrue(tally.drag(300))
        assertFalse(tally.drag(100)) // offset restarted at 0
        assertTrue(tally.page(4, cls = "Indexed"))
        assertEquals(3, tally.count)
    }

    @Test fun `a sideways nudge does not switch off burst counting`() {
        val tally = structure(1000)
        assertTrue(tally.blank(1_000))
        assertFalse(tally.scrolled("Pager", -1, -1, 0, 1_100, 40)) // a small sideways drag of the same view
        assertTrue(tally.blank(5_000)) // the next swipe still counts
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 9_000, -1)) // so does an unmeasured event
        assertEquals(3, tally.count)
    }

    @Test fun `unmeasured events still count by timing in a view that reports distance`() {
        val tally = structure(1000)
        tally.drag(300)
        assertTrue(tally.scrolled("Pager", -1, -1, -1, 5_000, -1))
        assertEquals(2, tally.count)
    }

    @Test fun `a fresh list is a drop of more than the leap limit while scrolling forward`() {
        val pager = structure()
        pager.rv(10, 10, 0)
        assertFalse(pager.rv(7, 7, 600)) // three back while moving forward: a renumbering, nothing new
        assertTrue(pager.rv(3, 3, 600)) // four back: a new list
        assertEquals(2, pager.count)
        val feed = structure()
        feed.rv(50, 52, 0)
        assertTrue(feed.rv(0, 2, 600)) // a fresh feed: its top post leads
    }

    @Test fun `a ViewPager2 page change reports one page with real distance`() {
        val tally = structure()
        assertTrue(tally.rv(5, 5, 0))
        assertFalse(tally.rv(5, 5, 900)) // dragging, the old page is still current
        assertTrue(tally.rv(6, 6, 1500))
        assertFalse(tally.rv(6, 6, 0)) // a layout pass on the new page
        assertEquals(2, tally.count)
    }

    @Test fun `ending a visit keeps the count but the next visit counts its first item again`() {
        val tally = structure(1000)
        tally.page(3); tally.page(4)
        tally.endVisit(0)
        assertEquals(2, tally.count)
        assertTrue(tally.page(4))
        assertFalse(tally.page(4))
        assertEquals(3, tally.count)
    }

    // Lead time (MTH-039): an item counts once it has led its view for 1 second, the same for every app.

    @Test fun `a reel counts once it has been on screen a second, and not before`() {
        val tally = PagedReelTally(2400)
        tally.startVisit(0, onItem = true)
        assertFalse(tally.rv(0, 0, 0, t = 500)) // the first reel, on screen since the visit began at 0
        assertTrue(tally.tick(1_000)) // exactly one second: it counts
        tally.swipe(0, t = 5_000, ms = 300) // settles on reel 1 at 5300
        assertFalse(tally.tick(6_299))
        assertEquals(5_300 + 1_000, tally.nextDueMs())
        assertTrue(tally.tick(6_300))
        assertFalse(tally.tick(9_000)) // counted once only
        assertEquals(PagedReelTally.NONE, tally.nextDueMs())
        assertEquals(2, tally.count)
    }

    @Test fun `fast swipes count only the reel the person stops on`() {
        val tally = PagedReelTally(2400)
        tally.startVisit(0, onItem = true)
        tally.rv(0, 0, 0, t = 2_000) // watched since 0: counts
        var t = 2_000L
        repeat(6) { tally.swipe(it, t = t, ms = 200); t += 500 } // reels 1 to 6, each settled 500 ms apart
        assertEquals(1, tally.count)
        tally.tick(t + 5_000) // stays on reel 6
        assertEquals(2, tally.count)
    }

    @Test fun `skimming one second or less per item counts only the stop, for every way an app reports scrolling`() {
        // The same benchmark for the shapes of every watched app: a reel pager with positions (Instagram), a feed
        // with positions (X, Facebook, Threads), a view that reports only distance, a pager that reports nothing,
        // and the page positions the surface rule passes on for the YouTube Shorts pager.
        val shapes: List<Pair<String, PagedReelTally.(Int, Long) -> Unit>> = listOf(
            "reel pager" to { k, t -> rv(k, k + 1, 700, t = t - 200); rv(k + 1, k + 1, 1300, t = t) },
            "feed" to { k, t -> rv(k + 1, k + 3, 900, t = t) },
            "distance" to { _, t -> drag(2400, t = t) },
            "nothing reported" to { _, t -> blank(t); blank(t + 100) },
            "Shorts pages" to { k, t -> scrolled("Shorts#pages", 1_000_000 + k + 1, 1_000_000 + k + 1, 2200, t, 0) },
        )
        for ((name, step) in shapes) {
            val skim = PagedReelTally(2400)
            var t = 10_000L
            repeat(8) { k -> skim.step(k, t); t += 900 } // a new item every 0.9 s
            val due = skim.nextDueMs() // the item it stops on
            assertFalse(skim.tick(due - 1))
            assertEquals("$name: no item 0.9 s on screen counts", 0, skim.count)
            assertTrue("$name: the item it stops on counts after a second", skim.tick(due))

            val watch = PagedReelTally(2400)
            t = 10_000L
            repeat(8) { k -> watch.step(k, t); t += 1_500 } // a new item every 1.5 s
            watch.tick(t + 10_000)
            // A feed's first event only shows it; every other step leads a new item.
            assertTrue("$name: every item watched 1.5 s counts (${watch.count})", watch.count >= 7)
        }
    }

    @Test fun `an item left before its second does not count, and one that led long enough counts on leaving`() {
        val early = PagedReelTally(2400)
        early.startVisit(1_000, onItem = true)
        early.rv(0, 0, 0, t = 1_200)
        early.rv(1, 1, 2400, t = 1_300) // the first reel led 300 ms since the visit began
        assertFalse(early.endVisit(1_900)) // the second led 600 ms
        assertEquals(0, early.count)

        val late = PagedReelTally(2400)
        late.startVisit(0)
        late.rv(4, 4, 0, t = 200)
        assertTrue(late.endVisit(3_000)) // no timer ran: counted as the visit ends
        assertEquals(1, late.count)
        assertFalse(late.endVisit(PagedReelTally.NONE))
    }

    @Test fun `swiping back to an earlier reel never counts it, and forward again counts again`() {
        val tally = PagedReelTally(2400)
        tally.startVisit(0, onItem = true)
        tally.rv(3, 3, 0, t = 100)
        tally.swipe(3, t = 2_000, ms = 300) // reel 4 from 2300
        tally.tick(4_000)
        assertEquals(2, tally.count)
        tally.rv(3, 4, -700, t = 5_000); tally.rv(3, 3, -1300, t = 5_300) // back to reel 3
        tally.tick(20_000)
        assertEquals("watching an earlier reel again adds nothing", 2, tally.count)
        tally.swipe(3, t = 21_000, ms = 300)
        tally.tick(23_000)
        assertEquals(3, tally.count)
    }

    @Test fun `only a visit reopened on a reel credits the first view since the visit began`() {
        val tally = PagedReelTally(2400)
        tally.startVisit(0, onItem = true)
        tally.page(0, cls = "Reels", t = 5_000)
        assertEquals("the reel on screen since the visit began", 1, tally.count)
        tally.page(0, cls = "Sheet", t = 6_000) // another view first seen later leads from its own first event
        assertFalse(tally.tick(6_999))
        assertTrue(tally.tick(7_000))
        tally.reset()
        tally.page(0, cls = "Reels2", t = 8_000) // after a reset, from the event too
        assertEquals(0, tally.count)
    }

    @Test fun `a visit that opened elsewhere times the first reel from its own event (review finding)`() {
        val tally = PagedReelTally(2400)
        tally.startVisit(0) // the app opened on its home feed, which the surface rule never passes on
        tally.rv(0, 0, 0, t = 60_000) // the reel shown when the surface rule turned on
        tally.rv(1, 1, 2400, t = 60_300) // swiped away 0.3 s later
        assertEquals("a reel skimmed for 0.3 s does not count", 0, tally.count)
    }

    @Test fun `a window times the next view's first item from when it opened`() {
        val tally = PagedReelTally(2400)
        tally.startVisit(0)
        tally.rv(0, 1, 500, cls = "Feed", t = 1_000)
        tally.screenShown(10_000) // a video viewer opens
        tally.page(0, cls = "Viewer", t = 13_000) // the viewer's first event, three seconds after it opened
        assertEquals("the video on screen since the viewer opened", 1, tally.count)
    }

    @Test fun `when scrolling shows the reel surface is gone, the reel that led stops leading`() {
        val tally = PagedReelTally(2400)
        tally.startVisit(0)
        tally.rv(0, 0, 0, t = 1_000)
        tally.rv(1, 1, 2400, t = 3_000) // reel 1 leads from 3000; reel 0 counted
        assertFalse(tally.interrupt(3_300)) // a list of three items showed 0.3 s later
        assertFalse("reel 1 left after 0.3 s", tally.tick(10_000))
        assertEquals(1, tally.count)
    }

    @Test fun `two lists of one class flipping faster than a second count nothing`() {
        val tally = PagedReelTally(2400)
        tally.rv(30, 30, 0, t = 1_000) // list A
        var t = 1_100L
        repeat(10) {
            tally.rv(0, 0, 500, t = t) // list B scrolling forward: a fresh list
            tally.rv(30, 30, 500, t = t + 100) // A again
            t += 200
        }
        assertEquals(0, tally.count)
    }
}
