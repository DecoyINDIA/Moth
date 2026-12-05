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
 * It is a heuristic, not verified measurement. Captured evidence: the YouTube Shorts pager on an API 36 emulator
 * (YouTube 20.10.41, MTH-035) reports no positions but the exact travel of each swipe, one page per swipe (544 px on
 * a 640 px screen), while YouTube Home reports positions with three or more videos visible. One earlier emulator event
 * (MTH-027) had no positions and zero distance. No Instagram event has been captured.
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
 * - A pager that reports no positions but measured travel (the YouTube Shorts shape, MTH-035): a swipe is a burst
 *   of events, and a pager comes to rest exactly a whole page from where the burst started. Two swipes in a row
 *   that each move the same distance, between half and 1.1 screen heights, turn the gate on; a feed or a scroll view
 *   rarely moves the same distance twice to the pixel. While on, each further page of travel is passed to the
 *   counter as the next position of that view (see [glide]); the parent views that move along with the pager are
 *   not read, nor are events without positions or distance from any view. Two swipes that come to rest between
 *   pages turn the gate off.
 * - Three or more items visible at once cannot happen in a full-screen pager, even mid-swipe, so a vertical
 *   event like that marks a list: the gate turns off and that class forgets its baseline.
 * - Sideways events and other events without positions never change the surface.
 * - A window change inside the app ([windowChanged]) or [reset] turns the gate off. Leaving the app ([leave])
 *   turns it off too, but if a reel pager was on screen, coming back within [resumeMs] ([open]) turns it straight
 *   back on: apps reopen on the screen they were left on, and the person expects the count to be there.
 */
class ReelSurfaceGate(
    private val pageHeight: Int,
    private val quietMs: Long = 600,
    private val resumeMs: Long = 10 * 60_000L,
) {
    var active = false
        private set
    private val views = HashMap<String, ViewTrack>()
    /** Classes that reported a position or a scroll distance: never a no-position pager. Kept for the whole visit. */
    private val listClasses = HashSet<String>()
    /** The no-position class that turned the gate on, if any. */
    private var blankPager: String? = null
    private val glides = HashMap<String, GlideTrack>()
    /** The class whose measured travel turned the gate on (the Shorts shape), if any. Kept across a resumed visit. */
    private var glidePager: String? = null
    private var visiting = false
    private var resumeUntilMs = -1L
    /** When a window change last turned an active gate off, on the [leave] clock; -1 if it did not. */
    private var windowOffMs = -1L
    /** The travel-only pager that window change took the gate from, restored if the app is left within the grace. */
    private var windowOffPager: String? = null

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

    /** A view that reports travel but no positions. Offsets are in pixels of net vertical travel in this visit. */
    private class GlideTrack {
        var offset = 0L
        /** The offset at which the view last came to rest on a page, as far as is known. */
        var rest = 0L
        var lastMs = -1L
        /** The page height this view moves by, from a swipe at rest or a counted page; 0 while unknown. */
        var step = 0L
        /**
         * Swipes that came to rest before the gate turned on, not yet passed to the counter: the pages each moved and
         * when it came to rest, so the counter can tell how long each Short stayed on screen.
         */
        val pending = ArrayList<Rested>()
        /** The position passed to the counter, kept well above 0 because the counter reads -1 as "no position". */
        var page = FIRST_PAGE
        var misaligned = 0
    }

    private class Rested(val pages: Long, val atMs: Long)

    init { require(pageHeight > 0 && quietMs > 0 && resumeMs >= 0) }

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
        if (event.from < 0 && event.to < 0) return glide(name, event)
        if (event.from < 0 || event.to < event.from) return passThrough(event)
        val shown = event.to - event.from + 1
        if (shown >= 3) {
            views.remove(name)
            listClasses.add(name)
            active = false
            glidePager = null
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
        // A travel-only pager is on: its own layout passes and its parents' events say nothing about a new Short.
        if (glidePager != null) return emptyList()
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

    /**
     * No positions but measured vertical travel. The view's offset is the sum of the reported travel, which Android
     * reports in full even when it batches events. A burst ends at the first event after [quietMs] without one.
     */
    private fun glide(name: String, event: ScrollShape): List<ScrollShape> {
        val view = glides.getOrPut(name) { GlideTrack() }
        if (view.lastMs >= 0 && event.timeMs - view.lastMs >= quietMs) settle(name, view)
        view.lastMs = event.timeMs
        view.offset += event.dy
        val owner = glidePager
        // A positioned or blank pager turned the gate on: other views are read as before.
        if (active && owner == null) return listOf(event)
        // Views that move along with the pager (its parents) would count the same swipe again.
        if (active && owner != name) return emptyList()
        val pages = aligned(view.offset - view.rest, view.step)
        if (pages == 0L) return emptyList()
        view.rest += pages * view.step
        view.misaligned = 0
        if (active) return listOf(advance(name, view, pages, event.timeMs))
        // Off: this swipe moved exactly as far as the last one that came to rest. A pager. The Short started on, then
        // each earlier swipe at the time it came to rest, then this one.
        active = true
        glidePager = name
        val reads = arrayListOf(pageShape(name, view, 0, view.pending.firstOrNull()?.atMs ?: event.timeMs))
        view.pending.forEach { reads += advance(name, view, it.pages, it.atMs) }
        view.pending.clear()
        reads += advance(name, view, pages, event.timeMs)
        return reads
    }

    /** The burst before this event ended: decide what its travel says about the view. */
    private fun settle(name: String, view: GlideTrack) {
        val moved = view.offset - view.rest
        if (abs(moved) <= tolerance(if (view.step > 0) view.step else pageHeight.toLong())) {
            view.rest = view.offset // it came back, or this is the last pixel or two of a counted page
            return
        }
        if (active && glidePager != name) {
            // Another pager holds the gate (or this is a parent view): its travel was already read, or never will be.
            view.pending.clear()
            view.rest = view.offset
            return
        }
        if (active) {
            // Between pages: a drag held still part-way (the rest of the page may follow) or not a pager after all.
            if (++view.misaligned >= 2) {
                active = false
                glidePager = null
                view.step = 0; view.pending.clear(); view.misaligned = 0
                view.rest = view.offset
            }
            return
        }
        // The burst ended with its last event, which is still view.lastMs here: the Short it landed on came to rest then.
        val pages = aligned(moved, view.step)
        when {
            pages != 0L -> view.pending += Rested(pages, view.lastMs)
            abs(moved) >= pageHeight * MIN_GLIDE_FRACTION && abs(moved) <= pageHeight * MAX_GLIDE_FRACTION -> {
                view.step = abs(moved)
                view.pending.clear()
                view.pending += Rested(if (moved > 0) 1 else -1, view.lastMs)
            }
            else -> { view.step = 0; view.pending.clear() }
        }
        view.rest = view.offset
    }

    /** Whole pages in [moved] when it lands on a page boundary of height [step], else 0. */
    private fun aligned(moved: Long, step: Long): Long {
        if (step <= 0) return 0
        val pages = Math.round(moved.toDouble() / step)
        return if (pages != 0L && abs(moved - pages * step) <= tolerance(step)) pages else 0
    }

    private fun tolerance(step: Long): Long = maxOf(3L, step / 200)

    /**
     * Moves the view's position by [pages] and returns it in the shape the counter reads: one page, then the next.
     * The counter keeps these positions under their own key, apart from any real positions the same class reports.
     */
    private fun advance(name: String, view: GlideTrack, pages: Long, timeMs: Long): ScrollShape {
        view.page += pages
        return pageShape(name, view, (pages * view.step).toInt(), timeMs)
    }

    private fun pageShape(name: String, view: GlideTrack, dy: Int, timeMs: Long): ScrollShape {
        val position = view.page.toInt()
        return ScrollShape(name + PAGES_SUFFIX, position, position, dy, 0, timeMs)
    }

    /**
     * A window changed inside the app (another screen or a sheet): wait for the next pager step. [nowMs], on the
     * [leave] clock, lets a [leave] right after it still resume: apps send a window change as the screen turns off
     * (YouTube did, MTH-035), just before the person leaves.
     */
    fun windowChanged(nowMs: Long = -1) {
        if (active) { windowOffMs = nowMs; windowOffPager = glidePager }
        active = false
        blankPager = null
        glidePager = null
        views.values.forEach { it.bursts.clear(); it.lastBurstMs = -1 }
    }

    /**
     * The person left the app (another app, the home screen, the screen turned off). If a reel pager was on screen,
     * remember that for [resumeMs]; every view is forgotten either way.
     */
    fun leave(nowMs: Long) {
        val justTurnedOff = windowOffMs >= 0 && nowMs - windowOffMs in 0..LEAVE_GRACE_MS
        if (visiting) resumeUntilMs = if (active || justTurnedOff) nowMs + resumeMs else -1
        visiting = false
        val pager = if (justTurnedOff && !active) windowOffPager else glidePager
        windowOffMs = -1
        windowOffPager = null
        clearSurface()
        // The page height of a travel-only pager is the app's own; keep it so a resumed visit counts at once.
        glidePager = pager
        glides.values.forEach {
            it.offset = 0; it.rest = 0; it.lastMs = -1; it.pending.clear(); it.misaligned = 0
        }
    }

    /** The app is on screen again. Soon after it was left from a reel pager, the gate turns straight back on. */
    fun open(nowMs: Long) {
        if (visiting) return
        visiting = true
        active = resumeUntilMs >= 0 && nowMs <= resumeUntilMs
        if (!active) glidePager = null
        resumeUntilMs = -1
    }

    /** Whether [event] passes while the gate is on; events that say nothing about the surface never turn it on. */
    private fun passThrough(event: ScrollShape): List<ScrollShape> = if (active) listOf(event) else emptyList()

    /** Forget everything, including a pager to resume (Reset, a policy change, the service stopping). */
    fun reset() {
        clearSurface()
        glides.clear()
        glidePager = null
        visiting = false
        resumeUntilMs = -1
        windowOffMs = -1
        windowOffPager = null
    }

    private fun clearSurface() {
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
        /** One swipe of a travel-only pager moves a whole page: between half and 1.1 screen heights. */
        const val MIN_GLIDE_FRACTION = 0.5
        const val MAX_GLIDE_FRACTION = 1.1
        const val FIRST_PAGE = 1_000_000L
        /** A window change this soon before leaving the app is part of leaving it. */
        const val LEAVE_GRACE_MS = 2_000L
        /** Added to a travel-only pager's class name for the positions passed to the counter. */
        const val PAGES_SUFFIX = "#pages"
    }
}
