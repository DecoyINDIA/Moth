package com.moth.app.measurement

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory bridge from the local tester service to Moth's own Counter screen. It carries only today's
 * unverified per-app counts keyed by package name; it is never sent or used for history or comparison.
 * (The service saves days separately in the on-phone DailyTallyStore.) It stays empty without the tester.
 */
object LiveTally {
    private val mutable = MutableStateFlow<List<Pair<String, Long>>>(emptyList())
    val counts: StateFlow<List<Pair<String, Long>>> = mutable.asStateFlow()
    @Volatile private var resetHandler: (() -> Unit)? = null

    /** Called by the tester service whenever a count changes or a watched app is first opened. */
    fun publish(counts: List<Pair<String, Long>>) { mutable.value = counts }

    /** The tester service registers how a Reset from Moth's screen clears its counts. */
    fun onReset(handler: () -> Unit) { resetHandler = handler }

    /** Clears every count. Main thread only, because the tester service also redraws its pill. */
    fun reset() {
        val handler = resetHandler
        if (handler != null) handler() else publish(emptyList())
    }
}
