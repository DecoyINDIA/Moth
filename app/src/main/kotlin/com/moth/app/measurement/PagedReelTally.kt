package com.moth.app.measurement

/**
 * Unverified tester rule for a full-screen vertical pager, used only by the local capture build.
 * It uses structure only (class name, page index, scroll distance, event time) and is not verified
 * measurement. Each scroll event is read with the best signal it carries:
 * 1. One page reported (from == to): that index names the visible page.
 * 2. No index but a vertical scroll distance: each further [pageHeight] of forward scrolling is one page.
 * 3. Neither (for example YouTube's Shorts pager): a burst of scroll events separated from the previous
 *    one by at least [quietMs] is one swipe, so one more item. Direction is unknown here, so swiping
 *    back also counts, and any other index-less vertical scrolling of the same view class counts too.
 * The item on screen when a pager first appears counts once. With an index or a distance only moving
 * past the furthest page already seen counts, so swiping back and forward again adds nothing.
 * Android reports -1 for a distance it did not measure.
 */
class PagedReelTally(private val pageHeight: Int, private val quietMs: Long = 600) {
    var count = 0L
        private set
    private var pager: String? = null
    private var furthest = -1L
    private var offset = 0L
    private var lastBurstEventMs = -1L

    init { require(pageHeight > 0 && quietMs > 0) }

    /** Returns true when [count] changed. */
    fun scrolled(
        className: String?, fromIndex: Int, toIndex: Int,
        deltaY: Int = -1, eventTimeMs: Long = 0, deltaX: Int = -1,
    ): Boolean {
        if (className == null) return false
        val newPager = className != pager
        val measuredX = deltaX != 0 && deltaX != -1
        val measuredY = deltaY != 0 && deltaY != -1
        val page = when {
            fromIndex >= 0 && fromIndex == toIndex -> {
                if (newPager) { offset = 0; lastBurstEventMs = -1 }
                toIndex.toLong()
            }
            fromIndex >= 0 || toIndex >= 0 -> return false // several items on screen: a list, not a pager page
            measuredY -> {
                if (newPager) lastBurstEventMs = -1
                offset = ((if (newPager) 0 else offset) + deltaY).coerceAtLeast(0)
                // A page counts once it is more than half on screen.
                (offset + pageHeight / 2) / pageHeight
            }
            measuredX -> return false // sideways scrolling (a carousel), not the next item
            else -> {
                if (newPager) offset = 0
                val quiet = newPager || lastBurstEventMs < 0 || eventTimeMs - lastBurstEventMs >= quietMs
                lastBurstEventMs = eventTimeMs
                if (!quiet) return false
                if (newPager) 0 else furthest + 1
            }
        }
        if (newPager) {
            pager = className; furthest = page; count++
            return true
        }
        if (page > furthest) { count += page - furthest; furthest = page; return true }
        return false
    }

    /** The viewer left this pager: the count stays, but the next visit starts from a new baseline. */
    fun endVisit() { pager = null; furthest = -1; offset = 0; lastBurstEventMs = -1 }

    /** Adds items counted earlier, for example before the process restarted; the pager baseline is unchanged. */
    fun restore(items: Long) {
        require(items >= 0)
        count += items
    }

    fun reset() { count = 0; endVisit() }
}
