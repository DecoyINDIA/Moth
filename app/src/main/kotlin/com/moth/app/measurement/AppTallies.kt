package com.moth.app.measurement

/**
 * Unverified tester counts kept per app, used only by the local capture build. Counts survive leaving
 * an app, switching to another one and coming back; only [reset] clears them. Each app keeps its own
 * pager baseline, so returning to an app counts the item on screen once, as a new visit. [total] is the
 * sum over every app. This class keeps counts in memory; the capture service saves each day's counts to the
 * on-phone daily record and puts today's back with [restore] after a restart. Nothing is sent.
 */
class AppTallies(private val pageHeight: Int) {
    private val byApp = LinkedHashMap<String, PagedReelTally>()
    private var current: String? = null

    val total: Long get() = byApp.values.sumOf { it.count }

    /** Apps seen so far, in the order first seen, each with its own count. */
    fun counts(): List<Pair<String, Long>> = byApp.map { it.key to it.value.count }

    /** [app] is now on screen. Switching away from the previous app ends its visit but keeps its count. */
    fun open(app: String) {
        if (app == current) return
        leave()
        current = app
        byApp.getOrPut(app) { PagedReelTally(pageHeight) }
    }

    /** No watched app is on screen. */
    fun leave() {
        current?.let { byApp[it]?.endVisit() }
        current = null
    }

    /** Returns true when [total] changed. Ignored unless [open] named an app. */
    fun scrolled(
        className: String?, fromIndex: Int, toIndex: Int,
        deltaY: Int = -1, eventTimeMs: Long = 0, deltaX: Int = -1,
    ): Boolean = current?.let { byApp[it] }?.scrolled(className, fromIndex, toIndex, deltaY, eventTimeMs, deltaX) ?: false

    /** Adds [count] items already counted earlier today for [app] (from the saved daily record). */
    fun restore(app: String, count: Long) {
        byApp.getOrPut(app) { PagedReelTally(pageHeight) }.restore(count)
    }

    fun reset() { byApp.values.forEach { it.reset() } }
}
