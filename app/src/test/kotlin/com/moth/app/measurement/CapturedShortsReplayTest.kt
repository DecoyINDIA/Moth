package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MTH-035: replays scroll-event structure CAPTURED from YouTube 20.10.41 on an API 36 emulator (320 x 640 screen):
 * view class name, positions, vertical travel and event time only. In Shorts the pager reports no positions and the
 * exact travel of each swipe (a page is 544 px); two parent views report the same swipe with travel that returns to
 * 0. YouTube Home reports positions with three or more videos visible. The glue mirrors TesterCalibration.record.
 */
class CapturedShortsReplayTest {
    private val youtube = "com.google.android.youtube"
    private val instagram = "com.instagram.android"
    private val display = 640
    private val pager = "android.support.v7.widget.RecyclerView"
    private val parentGroup = "android.view.ViewGroup"
    private val parentFrame = "android.widget.FrameLayout"

    private inner class Glue {
        val gates = mapOf(youtube to ReelSurfaceGate(display), instagram to ReelSurfaceGate(display))
        val tallies = AppTallies(display)
        var current: String? = null
        private var lastMs = 0L

        /** The total once the Short on screen has had its second, as the service's timer would see it. */
        fun settled(): Long {
            tallies.tick(lastMs + PagedReelTally.MIN_LEAD_MS)
            return tallies.total
        }

        fun open(app: String, nowMs: Long) {
            if (app == current) return
            current?.let { gates[it]?.leave(nowMs) }
            gates[app]?.open(nowMs)
            tallies.open(app, nowMs, onItem = gates[app]?.active == true)
            tallies.screenShown(nowMs) // the window-state event an app sends as it comes to the front
            current = app
            lastMs = nowMs
        }

        fun leave(nowMs: Long) {
            gates.values.forEach { it.leave(nowMs) }
            tallies.leave(nowMs)
            current = null
            lastMs = nowMs
        }

        fun active(app: String = youtube) = requireNotNull(gates[app]).active

        fun scroll(cls: String, from: Int, to: Int, dy: Int, t: Long) {
            val gate = requireNotNull(gates[current])
            lastMs = t
            gate.scrolled(ScrollShape(cls, from, to, dy, 0, t))
                .forEach { tallies.scrolled(it.className, it.from, it.to, it.dy, it.timeMs, it.dx) }
        }

        /** One captured Shorts swipe: the pager's travel per event, each mirrored by the two parent views. */
        fun shortsSwipe(t0: Long, vararg travel: Int, parents: IntArray = travel) {
            var t = t0
            travel.forEachIndexed { i, dy ->
                scroll(pager, -1, -1, dy, t)
                scroll(parentGroup, -1, -1, parents[i], t + 2)
                scroll(parentFrame, -1, -1, parents[i], t + 2)
                t += 150
            }
        }
    }

    /** The captured five-swipe run: three full swipes and two that sprang back (t in ms). */
    private fun Glue.capturedRun(t: Long) {
        shortsSwipe(t, 288, 254, 2, parents = intArrayOf(336, -336, 0))
        shortsSwipe(t + 7_000, 68, -65, -3)
        shortsSwipe(t + 15_000, 304, 229, 11, parents = intArrayOf(304, -315, 11))
        shortsSwipe(t + 22_000, 36, -36)
        shortsSwipe(t + 30_000, 274, 257, 13, parents = intArrayOf(274, -287, 13))
    }

    @Test fun `captured Shorts swipes turn the surface on at the second full swipe and count every Short once`() {
        val glue = Glue()
        glue.open(youtube, 0)
        glue.shortsSwipe(1_000, 288, 254, 2, parents = intArrayOf(336, -336, 0))
        assertFalse("one swipe alone is not enough to tell a pager from a scroll view", glue.active())
        assertEquals(0, glue.settled())
        glue.shortsSwipe(8_000, 68, -65, -3) // sprang back: no new Short
        assertFalse(glue.active())
        glue.shortsSwipe(16_000, 304, 229, 11, parents = intArrayOf(304, -315, 11))
        assertTrue("the second full swipe moved exactly one page again", glue.active())
        assertEquals("the Short started on and the two reached by swiping", 3, glue.settled())
        glue.shortsSwipe(23_000, 36, -36)
        assertEquals(3, glue.settled())
        glue.shortsSwipe(31_000, 274, 257, 13, parents = intArrayOf(274, -287, 13))
        assertEquals(4, glue.settled())
        assertTrue(glue.active())
    }

    @Test fun `the full captured run counts every Short reached and never the parent views`() {
        val glue = Glue()
        glue.open(youtube, 0)
        glue.capturedRun(1_000)
        assertTrue(glue.active())
        assertEquals(4, glue.settled())
    }

    @Test fun `fast Shorts swipes count only the Short the person stops on (MTH-039)`() {
        val glue = Glue()
        glue.open(youtube, 0)
        glue.capturedRun(1_000)
        assertEquals(4, glue.settled())
        // Five full swipes of one 544 px page each, 0.7 s apart: no Short stays a second.
        var t = 40_000L
        repeat(5) { glue.shortsSwipe(t, 300, 244); t += 700 }
        assertEquals("skimmed Shorts do not count", 4, glue.tallies.total)
        assertEquals("the Short it stops on counts after its second", 5, glue.settled())
    }

    @Test fun `parent views sending zero-distance events while Shorts is on add nothing (review B1)`() {
        val glue = Glue()
        glue.open(youtube, 0)
        glue.capturedRun(1_000)
        assertEquals(4, glue.settled())
        glue.scroll(parentGroup, -1, -1, 0, 40_000)
        glue.scroll(parentFrame, -1, -1, 0, 40_000)
        glue.scroll(pager, -1, -1, 0, 41_000)
        assertEquals(4, glue.settled())
    }

    @Test fun `captured YouTube Home turns the surface off and a Short afterwards needs one swipe, counted once`() {
        val glue = Glue()
        glue.open(youtube, 0)
        glue.capturedRun(1_000)
        assertEquals(4, glue.settled())
        // Home tab, as captured: positions with four to six videos visible.
        glue.scroll(pager, 0, 5, 0, 50_000)
        glue.scroll(pager, 1, 4, 62, 52_000)
        glue.scroll(pager, 1, 5, 24, 52_300)
        glue.scroll(pager, 4, 8, 68, 56_000)
        assertFalse("Home must not show the pill", glue.active())
        assertEquals("Home scrolling is not counted", 4, glue.settled())
        // Back to Shorts: the pager's page height is known, so one swipe of exactly a page turns it back on.
        glue.shortsSwipe(62_000, 387, 142, 15)
        assertTrue(glue.active())
        assertEquals(5, glue.settled())
    }

    @Test fun `switching Instagram to YouTube and back keeps the pill on in both apps without reopening them`() {
        val glue = Glue()
        glue.open(instagram, 0)
        // An Instagram pager step (positions, one reel at a time, a screen of travel), as the gate rules expect.
        glue.scroll("ReelsPager", 0, 0, 0, 100)
        glue.scroll("ReelsPager", 0, 1, 300, 1_000)
        glue.scroll("ReelsPager", 1, 1, 340, 1_100)
        assertTrue(glue.active(instagram))
        val afterInstagram = glue.settled()
        // Launcher, then YouTube Shorts.
        glue.leave(5_000)
        glue.open(youtube, 6_000)
        glue.capturedRun(7_000)
        assertTrue(glue.active(youtube))
        // Quick switch straight back to Instagram: on at once, before any swipe.
        glue.open(instagram, 60_000)
        assertTrue("returning to Reels shows the pill straight away", glue.active(instagram))
        assertFalse("YouTube was left", glue.active(youtube))
        // And back to YouTube through the launcher: on at once, and the next swipe counts one Short.
        glue.leave(70_000)
        glue.open(youtube, 72_000)
        assertTrue(glue.active(youtube))
        val before = glue.settled()
        glue.shortsSwipe(73_000, 321, 223)
        assertEquals(before + 1, glue.settled())
        assertTrue(afterInstagram > 0)
    }

    @Test fun `returning long after leaving waits for pager evidence again`() {
        val glue = Glue()
        glue.open(youtube, 0)
        glue.capturedRun(1_000)
        glue.leave(40_000)
        glue.open(youtube, 40_000 + 11 * 60_000L)
        assertFalse(glue.active())
    }

    @Test fun `leaving from YouTube Home does not turn the pill on when coming back`() {
        val glue = Glue()
        glue.open(youtube, 0)
        glue.capturedRun(1_000)
        glue.scroll(pager, 1, 4, 62, 50_000)
        assertFalse(glue.active())
        glue.leave(51_000)
        glue.open(youtube, 52_000)
        assertFalse(glue.active())
    }
}
