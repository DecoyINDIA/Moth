package com.moth.app.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MTH-034: replays plausible Shorts scroll-event shapes, frame by frame, through the gate and the per-app tally the
 * way the capture service glue does. These are SYNTHETIC structural sequences built from the Android View,
 * RecyclerView and ViewPager2 event rules, not captured device events: they show where the rule drops a shape, not
 * what real YouTube sends. No real Shorts swipe has been captured yet. Structure only: class names here are neutral.
 */
class ShortsReplayTest {
    private val youtube = "com.google.android.youtube"
    private val display = 2400 // service display height in px, the page height the rules use
    private val travelPerSwipe = 2200 // a Shorts page is the screen minus the bottom bar
    private val frameMs = 16L
    private val pager = "ShortsPager"
    private val list = "androidx.recyclerview.widget.RecyclerView"

    /** Mirrors TesterCalibration.record for scroll and window events in one gated app. */
    private inner class Glue {
        val gate = ReelSurfaceGate(display)
        // Opened at 0 with the window-state event an app sends as it comes to the front.
        val tallies = AppTallies(display).apply { open(youtube, 0); screenShown(0) }
        private var lastWindowClass: String? = null
        private var lastMs = 0L
        /** The total once the Short on screen has had its second, as the service's timer would see it. */
        val total: Long get() {
            tallies.tick(lastMs + PagedReelTally.MIN_LEAD_MS)
            return tallies.total
        }

        fun scroll(cls: String, from: Int, to: Int, dy: Int, timeMs: Long, dx: Int = 0) {
            lastMs = timeMs
            gate.scrolled(ScrollShape(cls, from, to, dy, dx, timeMs))
                .forEach { tallies.scrolled(it.className, it.from, it.to, it.dy, it.timeMs, it.dx) }
        }

        fun window(cls: String) {
            if (lastWindowClass != null && cls != lastWindowClass) gate.windowChanged()
            tallies.screenShown(lastMs)
            lastWindowClass = cls
        }
    }

    /**
     * A ViewPager2-style pager: every event reports the current item as both indexes, and the current item flips to
     * the target page on release, part-way through the travel (here after 800 of 2200 px).
     */
    private fun Glue.currentItemSwipe(k: Int, t0: Long, dy: Int = 100, cls: String = pager): Long {
        var t = t0
        repeat(8) { scroll(cls, k, k, dy, t); t += frameMs }
        repeat(14) { scroll(cls, k + 1, k + 1, dy, t); t += frameMs }
        return t
    }

    /** A RecyclerView with a snap helper: two pages visible while moving, one when it settles. */
    private fun Glue.snapSwipe(k: Int, t0: Long, cls: String = pager): Long {
        var t = t0
        repeat(21) { scroll(cls, k, k + 1, 100, t); t += frameMs }
        scroll(cls, k + 1, k + 1, 100, t)
        return t + frameMs
    }

    /** The MTH-027 emulator shape: no positions and zero distance, a burst of frames per swipe. */
    private fun Glue.blankSwipe(t0: Long, cls: String = pager): Long {
        var t = t0
        repeat(15) { scroll(cls, -1, -1, 0, t, dx = 0); t += frameMs }
        return t
    }

    private val gapMs = 1_500L // time spent watching each Short before the next swipe

    // Suspect 1: the gate never turning on for real Shorts event shapes.

    @Test fun `a pager that reports its current item on every event turns on and counts`() {
        val glue = Glue()
        glue.scroll(pager, 0, 0, 0, 0) // first Short laid out at rest
        var t = 1_000L
        repeat(5) { t = glue.currentItemSwipe(it, t) + gapMs }
        assertTrue("gate must turn on for the current-item pager shape", glue.gate.active)
        // Turns on at the second swipe; the Short open before the first swipe is not counted.
        assertEquals(5, glue.total)
    }

    @Test fun `a current-item pager with unmeasured distance turns on at its first swipe`() {
        val glue = Glue()
        glue.scroll(pager, 0, 0, -1, 0, dx = -1)
        var t = 1_000L
        repeat(5) {
            repeat(8) { _ -> glue.scroll(pager, it, it, -1, t, dx = -1); t += frameMs }
            repeat(14) { _ -> glue.scroll(pager, it + 1, it + 1, -1, t, dx = -1); t += frameMs }
            t += gapMs
        }
        assertTrue(glue.gate.active)
        assertEquals(6, glue.total)
    }

    @Test fun `a snap pager sent frame by frame turns on at its first swipe and counts every Short`() {
        val glue = Glue()
        glue.scroll(pager, 0, 0, 0, 0)
        var t = 1_000L
        repeat(5) { t = glue.snapSwipe(it, t) + gapMs }
        assertTrue(glue.gate.active)
        assertEquals(6, glue.total)
    }

    @Test fun `a pager that reports nothing turns on at its third swipe and counts every swipe`() {
        val glue = Glue()
        var t = 1_000L
        repeat(5) { t = glue.blankSwipe(t) + gapMs }
        assertTrue(glue.gate.active)
        assertEquals(5, glue.total)
    }

    @Test fun `a pager that reports nothing never turns on if its class first showed a list`() {
        // Documents a known drop, kept by design: a class that reported positions is never a blank pager.
        val glue = Glue()
        glue.scroll(list, 0, 3, 600, 0) // the home feed, same reported class
        var t = 1_000L
        repeat(5) { t = glue.blankSwipe(t, cls = list) + gapMs }
        assertFalse(glue.gate.active)
        assertEquals(0, glue.total)
    }

    @Test fun `a same-class feed laying out between swipes keeps the pager off`() {
        // Documents a suspected drop pending device evidence: a three-item layout pass of the pager's class wipes
        // the pager's page before every swipe, so no swipe is ever a step.
        val glue = Glue()
        var t = 0L
        repeat(5) {
            glue.scroll(list, 0, 4, 0, t) // a hidden feed of the same class re-lays out (no movement)
            t = glue.snapSwipe(it, t + 100, cls = list) + gapMs
        }
        assertFalse(glue.gate.active)
        assertEquals(0, glue.total)
    }

    // Suspect 2: window changes inside YouTube switching the gate off.

    @Test fun `window changes between swipes do not stop a positioned pager from counting`() {
        val glue = Glue()
        glue.window("WatchActivity")
        glue.scroll(pager, 0, 0, 0, 0)
        var t = 1_000L
        repeat(5) {
            t = glue.snapSwipe(it, t) + gapMs
            glue.window(if (it % 2 == 0) "android.widget.FrameLayout" else "WatchActivity")
        }
        assertEquals(6, glue.total)
    }

    @Test fun `a window change between every swipe keeps a pager that reports nothing off`() {
        // Documents a suspected drop pending device evidence: bursts are forgotten on each window change.
        val glue = Glue()
        glue.window("WatchActivity")
        var t = 1_000L
        repeat(6) {
            t = glue.blankSwipe(t) + gapMs
            glue.window(if (it % 2 == 0) "android.widget.FrameLayout" else "WatchActivity")
        }
        assertFalse(glue.gate.active)
        assertEquals(0, glue.total)
    }

    // Suspect 3: the tally dropping what the gate passes.

    @Test fun `the tally alone counts every current-item and snap swipe once`() {
        val current = PagedReelTally(display)
        val snap = PagedReelTally(display)
        current.scrolled(pager, 0, 0, 0, 0)
        snap.scrolled(pager, 0, 0, 0, 0)
        var t = 1_000L
        repeat(5) { k ->
            repeat(8) { current.scrolled(pager, k, k, 100, t); t += frameMs }
            repeat(14) { current.scrolled(pager, k + 1, k + 1, 100, t); t += frameMs }
            repeat(21) { snap.scrolled(pager, k, k + 1, 100, t); t += frameMs }
            snap.scrolled(pager, k + 1, k + 1, 100, t)
            t += gapMs
        }
        current.tick(t); snap.tick(t) // the last Short has had its second
        assertEquals(6, current.count)
        assertEquals(6, snap.count)
    }
}
