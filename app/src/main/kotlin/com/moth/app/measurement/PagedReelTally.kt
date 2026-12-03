package com.moth.app.measurement

/**
 * Unverified tester rule for a full-screen vertical pager, used only by the local capture build.
 * A scroll event that reports one page (from == to) names the visible page. The reel on screen when a
 * pager first appears counts once; after that only moving past the furthest page already seen counts, so
 * swiping back and forward again, or repeated events for the same page, add nothing.
 * It uses structure only (class name, window id, page index) and is not verified measurement.
 */
class PagedReelTally {
    var count = 0L
        private set
    private var pager: String? = null
    private var window = -1
    private var furthest = -1

    /** Returns true when [count] changed. */
    fun scrolled(className: String?, windowId: Int, fromIndex: Int, toIndex: Int): Boolean {
        if (className == null || fromIndex < 0 || fromIndex != toIndex) return false
        if (className != pager || windowId != window) {
            pager = className; window = windowId; furthest = toIndex; count++
            return true
        }
        if (toIndex > furthest) { furthest = toIndex; count++; return true }
        return false
    }

    fun reset() { count = 0; pager = null; window = -1; furthest = -1 }
}
