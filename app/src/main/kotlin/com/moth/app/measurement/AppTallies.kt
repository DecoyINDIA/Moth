package com.moth.app.measurement

/**
 * Unverified tester counts kept per app, used only by the local capture build. Counts survive leaving
 * an app, switching to another one and coming back; only [reset] clears them. Each app keeps its own
 * leading items, so returning to an app makes the item on screen lead again, as a new visit. [total] is the
 * sum over every app. Times are on the event clock (uptime). Nothing here is stored or sent; it lives in memory
 * for as long as the service does.
 */
class AppTallies(private val pageHeight: Int, private val dwellMs: Long = PagedReelTally.MIN_LEAD_MS) {
    private val byApp = LinkedHashMap<String, PagedReelTally>()
    private var current: String? = null

    val total: Long get() = byApp.values.sumOf { it.count }

    /** Apps seen so far, in the order first seen, each with its own count. */
    fun counts(): List<Pair<String, Long>> = byApp.map { it.key to it.value.count }

    /**
     * [app] came on screen at [nowMs], on an item already if [onItem] (see [PagedReelTally.startVisit]). Switching
     * away from the previous app ends its visit but keeps its count. Returns true when [total] changed.
     */
    fun open(app: String, nowMs: Long, onItem: Boolean = false): Boolean {
        if (app == current) return false
        val changed = leave(nowMs)
        current = app
        byApp.getOrPut(app) { PagedReelTally(pageHeight, dwellMs = dwellMs) }.startVisit(nowMs, onItem)
        return changed
    }

    /** The open app's reel surface left the screen at [nowMs]. Returns true when [total] changed. */
    fun interrupt(nowMs: Long): Boolean = current?.let { byApp[it] }?.interrupt(nowMs) ?: false

    /** The open app reported a window at [nowMs]; see [PagedReelTally.screenShown]. */
    fun screenShown(nowMs: Long) { current?.let { byApp[it] }?.screenShown(nowMs) }

    /** No watched app is on screen since [nowMs]. Returns true when [total] changed. */
    fun leave(nowMs: Long): Boolean {
        val changed = current?.let { byApp[it]?.endVisit(nowMs) } ?: false
        current = null
        return changed
    }

    /** Returns true when [total] changed. Ignored unless [open] named an app. */
    fun scrolled(
        className: String?, fromIndex: Int, toIndex: Int,
        deltaY: Int = -1, eventTimeMs: Long = 0, deltaX: Int = -1,
    ): Boolean = current?.let { byApp[it] }?.scrolled(className, fromIndex, toIndex, deltaY, eventTimeMs, deltaX) ?: false

    /** Counts the open app's items that have led long enough by [nowMs]. Returns true when [total] changed. */
    fun tick(nowMs: Long): Boolean = current?.let { byApp[it] }?.tick(nowMs) ?: false

    /** When the open app's next item is due to count, on the event clock; [PagedReelTally.NONE] if none. */
    fun nextDueMs(): Long = current?.let { byApp[it] }?.nextDueMs() ?: PagedReelTally.NONE

    fun reset() { byApp.values.forEach { it.reset() } }
}
