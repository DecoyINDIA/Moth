package com.moth.app.measurement

/**
 * Unverified tester rule for scrolling in a watched app, used only by the local capture build. It uses
 * structure only (view class name, list positions, scroll distance, event time) and is not verified
 * measurement. Each scrolling view class keeps its own position, so a list of one class never freezes or
 * inflates a list of another. Lists of the same class share one position and rely on the rules below. Moving forward to a new item counts; moving back only moves the position, so an item reached
 * again by swiping forward counts again. Each scroll event is read with the best signal it carries:
 * 1. List positions (a pager page or a feed): each item that moves fully past the top counts. A reel
 *    pager counts one per swipe whether or not the next page peeks in at rest; a feed counts the posts
 *    scrolled past. A drop to a much lower position while scrolling forward is a fresh list (for
 *    example a video viewer opened from a timeline); it counts at most once per [quietMs]. A forward leap too large for one scroll step is
 *    another list of the same class, so it moves the position without counting.
 * 2. No position but a vertical scroll distance: each further [pageHeight] of forward scrolling is one item.
 * 3. Neither (a pager that reports nothing): a burst of scroll events separated from that view's previous
 *    event by at least [quietMs] is one swipe. Direction is unknown here, so swiping back also counts.
 * Only sideways movement never counts. A view that has reported real movement sends zero-movement events
 * on layout passes (an item loading or a nested strip rebinding); those never count. Sideways movement
 * alone never turns off burst timing for a view.
 * The item on screen when a view is first seen in a visit counts once; with positions, only if the view
 * shows a single item (not a feed or a strip).
 * Android reports -1 for a distance it did not measure, and adds those -1s up when it batches events.
 */
class PagedReelTally(private val pageHeight: Int, private val quietMs: Long = 600) {
    var count = 0L
        private set
    private val views = HashMap<String, ViewTrack>()

    private class ViewTrack {
        var index = -1L
        var page = -1L
        var offset = 0L
        var lastEventMs = -1L
        var lastFreshListMs = -1L
        var movesX = false
        var movesY = false
    }

    init { require(pageHeight > 0 && quietMs > 0) }

    /** Returns true when [count] changed. */
    fun scrolled(
        className: String?, fromIndex: Int, toIndex: Int,
        deltaY: Int = -1, eventTimeMs: Long = 0, deltaX: Int = -1,
    ): Boolean {
        if (className == null) return false
        val view = views.getOrPut(className) { ViewTrack() }
        // Batched unmeasured events add their -1s on both axes alike.
        val unmeasured = deltaY < 0 && deltaX == deltaY
        val movedY = !unmeasured && deltaY != 0 && deltaY != -1
        val movedX = !unmeasured && deltaX != 0 && deltaX != -1
        val reportedBefore = view.movesX || view.movesY
        val reportedYBefore = view.movesY
        if (movedX) view.movesX = true
        if (movedY) view.movesY = true
        if (movedX && !movedY) return false // sideways (a carousel or a strip), not the next item
        val layoutPass = deltaX == 0 && deltaY == 0
        return when {
            fromIndex >= 0 || toIndex >= 0 -> byPosition(view, fromIndex, toIndex, movedY, deltaY, reportedBefore, eventTimeMs)
            movedY -> byDistance(view, deltaY)
            layoutPass && reportedYBefore -> false // a view that reports distance when it really moves
            else -> byBurst(view, eventTimeMs)
        }
    }

    private fun byPosition(
        view: ViewTrack, from: Int, to: Int, movedY: Boolean, deltaY: Int, reportedBefore: Boolean, eventTimeMs: Long,
    ): Boolean {
        val position = (if (from >= 0) from else to).toLong()
        val shown = if (from in 0..to) to - from + 1 else 1
        if (view.index < 0) {
            view.index = position
            return shown == 1 && add(1)
        }
        // A view that never reports distance (an older list) moves only by position, so every event counts as movement.
        if (!movedY && reportedBefore) return false
        val step = position - view.index
        val leap = maxOf(3, 2 * shown)
        view.index = position
        return when {
            movedY && deltaY < 0 -> false // scrolling back
            step in 1..leap -> add(step)
            // Scrolling forward but far back in the order: a new list from its start. Its first item counts.
            step < -leap && movedY -> shown <= 2 && freshList(view, eventTimeMs)
            else -> false
        }
    }

    /** Two lists of one class whose events interleave would look like a fresh list each time: count once per quiet gap. */
    private fun freshList(view: ViewTrack, eventTimeMs: Long): Boolean {
        val quiet = view.lastFreshListMs < 0 || eventTimeMs - view.lastFreshListMs >= quietMs
        view.lastFreshListMs = eventTimeMs
        return quiet && add(1)
    }

    private fun byDistance(view: ViewTrack, deltaY: Int): Boolean {
        view.offset = (view.offset + deltaY).coerceAtLeast(0)
        // An item counts once it is more than half on screen.
        val page = (view.offset + pageHeight / 2) / pageHeight
        val previous = view.page
        view.page = page
        return when {
            previous < 0 -> add(1)
            page > previous -> add(page - previous)
            else -> false
        }
    }

    private fun byBurst(view: ViewTrack, eventTimeMs: Long): Boolean {
        val quiet = view.lastEventMs < 0 || eventTimeMs - view.lastEventMs >= quietMs
        view.lastEventMs = eventTimeMs
        return quiet && add(1)
    }

    private fun add(items: Long): Boolean {
        count += items
        return true
    }

    /** The viewer left this app: the count stays, but the next visit starts every view from a new baseline. */
    fun endVisit() = views.clear()

    fun reset() { count = 0; endVisit() }
}
