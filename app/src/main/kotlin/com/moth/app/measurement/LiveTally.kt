package com.moth.app.measurement

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory bridge from the local tester service to Moth's own Counter screen. It carries only
 * unverified per-app counts keyed by package name; nothing here is stored, sent, or used for history
 * or comparison. It stays empty in builds without the tester service.
 */
object LiveTally {
    private val mutable = MutableStateFlow<List<Pair<String, Long>>>(emptyList())
    val counts: StateFlow<List<Pair<String, Long>>> = mutable.asStateFlow()
    @Volatile private var resetHandler: (() -> Unit)? = null
    @Volatile private var policyHandler: (() -> Unit)? = null

    /** Called by the tester service whenever a count changes or a watched app is first opened. */
    fun publish(counts: List<Pair<String, Long>>) { mutable.value = counts }

    /** The tester service registers how a Reset from Moth's screen clears its counts. */
    fun onReset(handler: () -> Unit) { resetHandler = handler }

    /** The tester service registers how it reacts when Moth's age answer or settings state changes. */
    fun onPolicyChanged(handler: () -> Unit) { policyHandler = handler }

    /** Moth's age answer or settings state changed. Main thread only; does nothing without the tester service. */
    fun policyChanged() { policyHandler?.invoke() }

    /** Clears every count. Main thread only, because the tester service also redraws its pill. */
    fun reset() {
        val handler = resetHandler
        if (handler != null) handler() else publish(emptyList())
    }
}
