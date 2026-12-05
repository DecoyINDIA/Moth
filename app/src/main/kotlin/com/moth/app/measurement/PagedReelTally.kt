package com.moth.app.measurement

/**
 * Unverified tester rule for scrolling in a watched app, used only by the local capture build. It uses
 * structure only (view class name, list positions, scroll distance, event time) and is not verified
 * measurement.
 *
 * One rule for every app (MTH-039): **an item counts once it has led its view for at least [dwellMs]**. The
 * leading item is the one at the top of a list (the reel on screen in a pager, the top post in a feed). It
 * starts leading when the view moves forward to it and stops when the view moves on, by event time, so it is
 * measured from when it settled until the next item settled or the visit ended, and includes the next swipe's
 * motion. Items skimmed past faster than that never count, however the app reports its scrolling; a pause of
 * [dwellMs] on a feed counts the post at the top. A timer calls [tick] so an item counts while the person is
 * still on it. Moving back makes no item lead, so nothing counts until the view moves forward again; an item
 * reached again by moving forward counts again.
 *
 * Each scrolling view class keeps its own leading item, so a list of one class never freezes or inflates a list
 * of another. Lists of the same class share one. Each scroll event is read with the best signal it carries:
 * 1. List positions (a pager page or a feed): the leading item changes when the first position moves forward, by
 *    any number of items, or drops far below where it was while scrolling forward (a fresh list, for example a
 *    video viewer opened from a timeline). A small drop while scrolling forward (a pager renumbering its pages)
 *    changes nothing.
 * 2. No position but a vertical scroll distance: each [pageHeight] of travel is one item, and the item more than
 *    half on screen leads.
 * 3. Neither (a pager that reports nothing): a burst of scroll events separated from that view's previous event
 *    by at least [quietMs] is one swipe, and the item it lands on leads from the last event of the burst.
 *    Direction is unknown here, so swiping back also counts.
 * Only sideways movement never counts. A view that has reported real movement sends zero-movement events on layout
 * passes (an item loading or a nested strip rebinding); those never change the leading item.
 * The item on screen when a view is first seen in a visit leads from then on; with positions, only if the view shows
 * a single item (not a feed or a strip). No event arrives while the person watches that item, so when the visit
 * reopened on an item ([startVisit] with onItem) or the app last reported a window ([screenShown]),
 * the next view first seen is taken to have led since then; otherwise from its own first event.
 * Android reports -1 for a distance it did not measure, and adds those -1s up when it batches events.
 */
class PagedReelTally(
    private val pageHeight: Int,
    private val quietMs: Long = 600,
    private val dwellMs: Long = MIN_LEAD_MS,
) {
    var count = 0L
        private set
    private val views = HashMap<String, ViewTrack>()
    private var visitStartMs = NONE
    /** Whether no view has been seen yet in this visit. */
    private var visitFresh = true

    private class ViewTrack {
        var index = -1L
        var page = -1L
        var offset = 0L
        var lastEventMs = -1L
        var movesX = false
        var movesY = false
        /** When the leading item started leading, while it is not counted yet; [NONE] otherwise. */
        var since = NONE
    }

    init { require(pageHeight > 0 && quietMs > 0 && dwellMs >= 0) }

    /**
     * A visit began at [nowMs], on the event clock. With [onItem] the person is known to be on an item from the start
     * (an app reopening on a reel surface it was left on), so the item on screen in the first view seen leads from
     * [nowMs]. Otherwise every first sight leads from its own event: the visit's start may have been on another screen.
     */
    fun startVisit(nowMs: Long, onItem: Boolean = false) {
        visitStartMs = if (onItem) nowMs else NONE
        visitFresh = true
    }

    /** The view the person was on left the screen at [nowMs] (scrolling showed the reel surface is gone): no item leads. */
    fun interrupt(nowMs: Long): Boolean {
        val before = count
        views.values.forEach { leave(it, nowMs) }
        return count != before
    }

    /**
     * The app reported a window at [nowMs] (coming to the front, a tab, a sheet or another screen): the item on screen
     * in the next view first seen has been there at most since then. The item that leads keeps leading: an app may
     * send window events between swipes, so a window alone does not show the person left it.
     */
    fun screenShown(nowMs: Long) {
        visitStartMs = nowMs
        visitFresh = true
    }

    /** Returns true when [count] changed. */
    fun scrolled(
        className: String?, fromIndex: Int, toIndex: Int,
        deltaY: Int = -1, eventTimeMs: Long = 0, deltaX: Int = -1,
    ): Boolean {
        if (className == null) return false
        val before = count
        val view = views.getOrPut(className) { ViewTrack() }
        // Batched unmeasured events add their -1s on both axes alike.
        val unmeasured = deltaY < 0 && deltaX == deltaY
        val movedY = !unmeasured && deltaY != 0 && deltaY != -1
        val movedX = !unmeasured && deltaX != 0 && deltaX != -1
        val reportedBefore = view.movesX || view.movesY
        val reportedYBefore = view.movesY
        if (movedX) view.movesX = true
        if (movedY) view.movesY = true
        // Sideways (a carousel or a strip) is not the next item.
        if (!(movedX && !movedY)) {
            val layoutPass = deltaX == 0 && deltaY == 0
            when {
                fromIndex >= 0 || toIndex >= 0 -> byPosition(view, fromIndex, toIndex, movedY, deltaY, reportedBefore, eventTimeMs)
                movedY -> byDistance(view, deltaY, eventTimeMs)
                layoutPass && reportedYBefore -> Unit // a view that reports distance when it really moves
                else -> byBurst(view, eventTimeMs)
            }
        }
        tick(eventTimeMs)
        return count != before
    }

    private fun byPosition(
        view: ViewTrack, from: Int, to: Int, movedY: Boolean, deltaY: Int, reportedBefore: Boolean, eventTimeMs: Long,
    ) {
        val position = (if (from >= 0) from else to).toLong()
        val shown = if (from in 0..to) to - from + 1 else 1
        if (view.index < 0) {
            view.index = position
            // A feed or a strip showing several items is often a list the person only passes; its top post leads
            // once the feed moves forward.
            val since = firstSight(eventTimeMs)
            if (shown == 1) view.since = since
            return
        }
        // A view that never reports distance (an older list) moves only by position, so every event counts as movement.
        if (!movedY && reportedBefore) return
        val step = position - view.index
        view.index = position
        val back = if (movedY) deltaY < 0 else step < 0
        when {
            step == 0L -> Unit
            back -> leave(view, eventTimeMs)
            step > 0 -> arrive(view, eventTimeMs)
            // Scrolling forward but far back in the order: a new list from its start.
            step < -maxOf(3, 2 * shown) -> arrive(view, eventTimeMs)
            else -> Unit // a small drop while scrolling forward: a pager renumbering its pages
        }
    }

    private fun byDistance(view: ViewTrack, deltaY: Int, eventTimeMs: Long) {
        view.offset = (view.offset + deltaY).coerceAtLeast(0)
        // An item leads once it is more than half on screen.
        val page = (view.offset + pageHeight / 2) / pageHeight
        val previous = view.page
        view.page = page
        when {
            previous < 0 -> view.since = firstSight(eventTimeMs)
            page > previous -> arrive(view, eventTimeMs)
            page < previous -> leave(view, eventTimeMs)
        }
    }

    private fun byBurst(view: ViewTrack, eventTimeMs: Long) {
        val quiet = view.lastEventMs < 0 || eventTimeMs - view.lastEventMs >= quietMs
        view.lastEventMs = eventTimeMs
        when {
            quiet -> arrive(view, eventTimeMs)
            // Still moving: the item the swipe lands on leads from the last event of the burst.
            view.since != NONE -> view.since = eventTimeMs
        }
    }

    private fun firstSight(eventTimeMs: Long): Long {
        val fromVisit = visitFresh && visitStartMs != NONE && visitStartMs <= eventTimeMs
        visitFresh = false
        return if (fromVisit) visitStartMs else eventTimeMs
    }

    /** The view moved forward to another item at [atMs]: the one that led stops leading and the new one starts. */
    private fun arrive(view: ViewTrack, atMs: Long) {
        leave(view, atMs)
        view.since = atMs
    }

    /** The leading item stopped leading at [atMs]: it counts if it led long enough and was not counted yet. */
    private fun leave(view: ViewTrack, atMs: Long) {
        due(view, atMs)
        view.since = NONE
    }

    private fun due(view: ViewTrack, nowMs: Long) {
        if (view.since != NONE && nowMs - view.since >= dwellMs) {
            count++
            view.since = NONE
        }
    }

    /** Counts every leading item that has led for [dwellMs] by [nowMs]. Returns true when [count] changed. */
    fun tick(nowMs: Long): Boolean {
        val before = count
        views.values.forEach { due(it, nowMs) }
        return count != before
    }

    /** When the next leading item will have led long enough to count, on the event clock; [NONE] if none is waiting. */
    fun nextDueMs(): Long = views.values.filter { it.since != NONE }.minOfOrNull { it.since + dwellMs } ?: NONE

    /**
     * The viewer left this app at [nowMs]: the items that led long enough count, the count stays, and the next visit
     * starts every view from a new baseline. [NONE] counts nothing more (counting closed). Returns true when [count]
     * changed.
     */
    fun endVisit(nowMs: Long): Boolean {
        val before = count
        if (nowMs != NONE) views.values.forEach { leave(it, nowMs) }
        views.clear()
        visitStartMs = NONE
        visitFresh = true
        return count != before
    }

    /** Clears the count and every view; the item on screen when a view is next seen leads from that event. */
    fun reset() {
        count = 0
        views.clear()
        visitFresh = false
    }

    companion object {
        /** An item counts once it has led its view this long (owner decision, MTH-039: at least 1 second). */
        const val MIN_LEAD_MS = 1_000L
        /** No time: nothing is waiting, or the visit start is unknown. */
        const val NONE = -1L
    }
}
