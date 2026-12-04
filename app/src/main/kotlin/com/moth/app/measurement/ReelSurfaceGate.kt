package com.moth.app.measurement

import kotlin.math.abs

/** The structural shape of one scroll event: class name, list positions, scroll distances and time. No content. */
class ScrollShape(
    val className: String?,
    val from: Int,
    val to: Int,
    val dy: Int,
    val dx: Int,
    val timeMs: Long,
)

/**
 * Unverified surface rule for the local capture build, used only for YouTube and Instagram. It decides, from
 * structure alone, whether the person is in a full-screen vertical pager (Shorts, Reels) or somewhere else
 * (home, a long video page, an Instagram feed). While [active] is false the pill is hidden and nothing counts.
 *
 * It is a heuristic, not verified measurement. The only captured evidence is one emulator event from the YouTube
 * Shorts pager (MTH-027: no index, zero distance); no Instagram event and no live swipe have been captured.
 *
 * Reel evidence is a pager step: a view class reports one page, then the page right before or after it, having
 * moved about a screen height (net, back and forth cancels) since its page last changed, when the distance is
 * reported. Travel is kept until the page changes, because a pager that reports its current item on every event
 * (the ViewPager2 shape, per AndroidX source; not observed on a device, and not known to be what Shorts uses)
 * switches page part-way through a swipe: the travel between two page changes is then the end of one swipe plus
 * the start of the next, about one page. A feed shows one post alone only when that post fills the list, and
 * the travel between two lone posts is that post's height, so a feed row taller than 0.8 of the screen can
 * still look like a pager step (a known weak spot).
 * - The settled page before the step is kept as a baseline, so the reel the person was already on is counted
 *   with the one they swiped to.
 * - A pager that reports no positions and no distance (the shape the YouTube Shorts pager sent on the API 36
 *   emulator in MTH-027): three bursts of such events on one view class, each at least [quietMs] after the last,
 *   are three swipes. An empty list that is still loading sends the same shape, so this needs one burst more than
 *   a positioned pager, and only applies to a class that has never reported a position or a scroll distance.
 *   If that class later reports either, it was not such a pager: the gate turns off and the class is excluded.
 * - Three or more items visible at once cannot happen in a full-screen pager, even mid-swipe, so a vertical
 *   event like that marks a list: the gate turns off and that class forgets its baseline.
 * - Sideways events and other events without positions never change the surface.
 * - Leaving the app, a window change inside it ([windowChanged]), or [reset] turns the gate off.
 */
class ReelSurfaceGate(private val pageHeight: Int, private val quietMs: Long = 600) {
    var active = false
        private set
    private val views = HashMap<String, ViewTrack>()
    /** Classes that reported a position or a scroll distance: never a no-position pager. Kept for the whole visit. */
    private val listClasses = HashSet<String>()
    /** The no-position class that turned the gate on, if any. */
    private var blankPager: String? = null

    private class ViewTrack {
        var page = -1
        var baseline: ScrollShape? = null
        /** Net vertical travel since [page] last changed. */
        var travel = 0L
        /** Whether any measured vertical distance arrived since [page] last changed (net travel can cancel to 0). */
        var moved = false
        var lastBurstMs = -1L
        val bursts = ArrayList<ScrollShape>()
    }

    init { require(pageHeight > 0 && quietMs > 0) }

    /** Returns the events the counter should read for [event]: none while off, the baseline and the event on switching on. */
    fun scrolled(event: ScrollShape): List<ScrollShape> {
        val name = event.className ?: return passThrough(event)
        val unmeasured = event.dy < 0 && event.dx == event.dy
        val movedY = !unmeasured && event.dy != 0 && event.dy != -1
        val movedX = !unmeasured && event.dx != 0 && event.dx != -1
        if (movedX && !movedY) return passThrough(event)
        if (event.from < 0 && event.to < 0 && !movedY) return noPosition(name, event)
        // A position or a real distance: this class is not a no-position pager.
        if (listClasses.add(name) && name == blankPager) {
            blankPager = null
            active = false
        }
        if (event.from < 0 || event.to < event.from) return passThrough(event)
        val shown = event.to - event.from + 1
        if (shown >= 3) {
            views.remove(name)
            listClasses.add(name)
            active = false
            return emptyList()
        }
        val view = views.getOrPut(name) { ViewTrack() }
        if (movedY) { view.travel += event.dy; view.moved = true }
        if (shown == 2) return passThrough(event) // mid-swipe in a pager, or two posts in a feed: not decisive
        val page = event.from
        if (page == view.page) {
            view.baseline = event // the same page: keep the travel, the swipe may still be under way
            return passThrough(event)
        }
        // The page changed: a pager step if it moved by one after about a screen of travel.
        val step = view.page >= 0 && abs(page - view.page) == 1 &&
            (!view.moved || abs(view.travel) >= pageHeight * MIN_STEP_FRACTION)
        val before = view.baseline
        view.page = page
        view.baseline = event
        view.travel = 0
        view.moved = false
        if (active) return listOf(event)
        if (!step || before == null) return emptyList()
        active = true
        return listOf(before, event)
    }

    /** No positions and no measured distance: a pager that reports nothing. A new burst after a quiet gap is a swipe. */
    private fun noPosition(name: String, event: ScrollShape): List<ScrollShape> {
        if (active || name in listClasses) return passThrough(event)
        val view = views.getOrPut(name) { ViewTrack() }
        val quiet = view.lastBurstMs < 0 || event.timeMs - view.lastBurstMs >= quietMs
        view.lastBurstMs = event.timeMs
        if (!quiet) return emptyList()
        view.bursts.add(event)
        if (view.bursts.size < BLANK_BURSTS) return emptyList()
        active = true
        blankPager = name
        return view.bursts.toList().also { view.bursts.clear() }
    }

    /** A window changed inside the app (another screen or a sheet): wait for the next pager step. */
    fun windowChanged() {
        active = false
        blankPager = null
        views.values.forEach { it.bursts.clear(); it.lastBurstMs = -1 }
    }

    /** Whether [event] passes while the gate is on; events that say nothing about the surface never turn it on. */
    private fun passThrough(event: ScrollShape): List<ScrollShape> = if (active) listOf(event) else emptyList()

    /** The viewer left the app: forget every view and turn off. */
    fun reset() {
        views.clear()
        listClasses.clear()
        blankPager = null
        active = false
    }

    private companion object {
        /** A reel pager moves a full page per step; feed posts are shorter than the screen. */
        const val MIN_STEP_FRACTION = 0.8
        /** Swipes needed from a pager that reports nothing, one more than an empty loading list is likely to send. */
        const val BLANK_BURSTS = 3
    }
}
