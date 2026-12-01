package com.moth.core

import java.time.Instant
import java.time.Duration

enum class SessionState { READY, OBSERVING_FEED, PAUSED, UNKNOWN, ENDED }
enum class SessionEndReason {
    USER_FINISHED, SCREEN_OFF, LOCKED, PERMISSION_REVOKED, APP_SWITCH,
    COMPATIBILITY_CHANGED, CLOCK_RESET, PROCESS_INTERRUPTED,
}

/** Aggregate-only storage contract. Unknown and app intervals never become qualified feed time. */
data class SessionRecord(
    val id: String,
    val kind: MeasurementKind,
    val startedAt: Instant,
    val endedAt: Instant,
    val measuredDurationMs: Long,
    val unknownDurationMs: Long = 0,
    val exposureCount: Long? = null,
    val countComplete: Boolean = false,
    val feed: FeedId? = null,
    val detectorVersion: Int? = null,
    val endReason: SessionEndReason = SessionEndReason.USER_FINISHED,
) {
    init {
        require(id.isNotBlank())
        require(endedAt >= startedAt)
        require(measuredDurationMs >= 0 && unknownDurationMs >= 0)
        require(measuredDurationMs <= Duration.between(startedAt, endedAt).toMillis())
        require(unknownDurationMs <= Duration.between(startedAt, endedAt).toMillis() - measuredDurationMs)
        require(exposureCount == null || exposureCount >= 0)
        require(kind == MeasurementKind.QUALIFIED_FEED || kind == MeasurementKind.SYNTHETIC || exposureCount == null)
        require(kind != MeasurementKind.QUALIFIED_FEED || feed != null)
    }

    val qualifiedFeedDurationMs: Long get() = if (kind == MeasurementKind.QUALIFIED_FEED) measuredDurationMs else 0
    val visibleExposureCount: Long? get() = exposureCount.takeIf { countComplete }
    val comparisonCandidate: Boolean get() = kind == MeasurementKind.QUALIFIED_FEED && measuredDurationMs > 0
}

data class SessionSnapshot(
    val kind: MeasurementKind,
    val state: SessionState,
    val measuredDurationMs: Long,
    val unknownDurationMs: Long,
    val verifiedExposureCount: Long,
    val countComplete: Boolean,
    val endReason: SessionEndReason?,
) {
    val visibleExposureCount: Long? get() = verifiedExposureCount.takeIf { countComplete }
}

/**
 * Monotonic, aggregate-only state machine. Call heartbeat only while the observing service
 * confirms the display/context is current; it is not a mechanism for estimating lost time.
 * A process restart creates a new engine and closes the saved checkpoint as interrupted.
 */
class FeedSessionEngine(
    private val sessionId: String,
    private val identity: DetectorIdentity,
    private val startedAt: Instant,
    private val startedMonotonicMs: Long,
    private val initialCapability: DetectorCapability,
) {
    init {
        require(sessionId.isNotBlank())
        require(startedMonotonicMs >= 0)
        require(initialCapability.canMeasureFeed)
        require(initialCapability.approval?.identity == identity)
        val approval = requireNotNull(initialCapability.approval)
        require(startedAt >= approval.validFrom && startedAt < approval.expiresAt)
    }

    private var state = SessionState.READY
    private var lastMs = startedMonotonicMs
    private var lastSequence = -1L
    private var durationMs = 0L
    private var unknownMs = 0L
    private var exposures = 0L
    private var countComplete = initialCapability.canCount
    private var reason: SessionEndReason? = null
    private var userPaused = false
    private var candidateKey: Pair<Long, Long>? = null
    private var candidateStartMs = startedMonotonicMs
    private var candidateCounted = false
    private val minimumDwellMs = requireNotNull(initialCapability.approval).minimumExposureDwellMs
    private val approvalLeaseMs = Math.addExact(startedMonotonicMs,
        Duration.between(startedAt, requireNotNull(initialCapability.approval).expiresAt).toMillis())

    fun accept(observation: FeedObservation): SessionSnapshot {
        if (state == SessionState.ENDED || observation.sequence <= lastSequence) return snapshot()
        if (observation.monotonicMs < lastMs) {
            endAtLastObservation(SessionEndReason.CLOCK_RESET)
            return snapshot()
        }
        advance(observation.monotonicMs)
        if (state == SessionState.ENDED) return snapshot()
        lastSequence = observation.sequence
        if (observation.identity != identity || observation.capability.kind != initialCapability.kind ||
            !observation.capability.canMeasureFeed) {
            countComplete = false
            endAtLastObservation(SessionEndReason.COMPATIBILITY_CHANGED)
            return snapshot()
        }
        when (observation.surface) {
            FeedSurface.SCREEN_OFF -> endAtLastObservation(SessionEndReason.SCREEN_OFF)
            FeedSurface.LOCKED -> endAtLastObservation(SessionEndReason.LOCKED)
            FeedSurface.PERMISSION_REVOKED -> endAtLastObservation(SessionEndReason.PERMISSION_REVOKED)
            FeedSurface.OTHER_APP -> endAtLastObservation(SessionEndReason.APP_SWITCH)
            FeedSurface.COMMENTS, FeedSurface.NESTED -> {
                state = SessionState.PAUSED
                // Returning from a sheet to the same already-counted exposure does not count twice.
                candidateStartMs = lastMs
            }
            FeedSurface.UNKNOWN -> {
                if (userPaused) state = SessionState.PAUSED else {
                    state = SessionState.UNKNOWN
                    countComplete = false
                    candidateKey = null
                }
            }
            FeedSurface.FEED -> {
                if (userPaused) {
                    state = SessionState.PAUSED
                    return snapshot()
                }
                val priorState = state
                state = SessionState.OBSERVING_FEED
                val index = observation.exposureIndex
                if (!observation.capability.canCount || index == null) {
                    countComplete = false
                    candidateKey = null
                } else {
                    val newKey = observation.layoutEpoch to index
                    if (candidateKey != newKey) {
                        // A recycled/reset index domain is not a proved new item.
                        if (candidateKey != null && candidateKey?.first != observation.layoutEpoch) countComplete = false
                        candidateKey = newKey
                        candidateStartMs = lastMs
                        candidateCounted = false
                    } else if (priorState != SessionState.OBSERVING_FEED) {
                        candidateStartMs = lastMs
                    }
                }
            }
        }
        return snapshot()
    }

    fun heartbeat(monotonicMs: Long): SessionSnapshot {
        if (state != SessionState.ENDED) {
            if (monotonicMs < lastMs) endAtLastObservation(SessionEndReason.CLOCK_RESET)
            else advance(monotonicMs)
        }
        return snapshot()
    }

    fun pause(monotonicMs: Long): SessionSnapshot {
        heartbeat(monotonicMs)
        if (state != SessionState.ENDED) {
            userPaused = true
            state = SessionState.PAUSED
        }
        return snapshot()
    }

    /** Resume is intentional; a fresh classified signal is required before accumulating again. */
    fun resume(monotonicMs: Long): SessionSnapshot {
        heartbeat(monotonicMs)
        if (state != SessionState.ENDED && userPaused) {
            userPaused = false
            state = SessionState.READY
            candidateStartMs = lastMs
        }
        return snapshot()
    }

    fun finish(monotonicMs: Long, endReason: SessionEndReason = SessionEndReason.USER_FINISHED): SessionRecord {
        heartbeat(monotonicMs)
        if (state != SessionState.ENDED) endAtLastObservation(endReason)
        return record()
    }

    /** Save this aggregate only. After a crash, preserve it without extending to restart time. */
    fun checkpoint(): SessionRecord = record(SessionEndReason.PROCESS_INTERRUPTED)

    fun snapshot(): SessionSnapshot = SessionSnapshot(
        initialCapability.kind, state, durationMs, unknownMs, exposures, countComplete, reason,
    )

    private fun advance(nowMs: Long) {
        val boundedNowMs = nowMs.coerceAtMost(approvalLeaseMs)
        val delta = boundedNowMs - lastMs
        when (state) {
            SessionState.OBSERVING_FEED -> {
                durationMs = Math.addExact(durationMs, delta)
                if (candidateKey != null && !candidateCounted && boundedNowMs - candidateStartMs >= minimumDwellMs) {
                    exposures = Math.addExact(exposures, 1)
                    candidateCounted = true
                }
            }
            SessionState.UNKNOWN -> unknownMs = Math.addExact(unknownMs, delta)
            else -> Unit
        }
        lastMs = boundedNowMs
        if (nowMs >= approvalLeaseMs) endAtLastObservation(SessionEndReason.COMPATIBILITY_CHANGED)
    }

    private fun endAtLastObservation(endReason: SessionEndReason) {
        state = SessionState.ENDED
        reason = endReason
    }

    private fun record(defaultReason: SessionEndReason = SessionEndReason.USER_FINISHED): SessionRecord = SessionRecord(
        id = sessionId,
        kind = initialCapability.kind,
        startedAt = startedAt,
        endedAt = startedAt.plusMillis(lastMs - startedMonotonicMs),
        measuredDurationMs = durationMs,
        unknownDurationMs = unknownMs,
        exposureCount = exposures.takeIf { initialCapability.canCount },
        countComplete = countComplete,
        feed = identity.feed,
        detectorVersion = identity.detectorVersion,
        endReason = reason ?: defaultReason,
    )
}

/** A user-started stopwatch, always labeled Manual time and never comparison eligible. */
class ManualSessionTimer(
    private val id: String,
    private val startedAt: Instant,
    private val startedMonotonicMs: Long,
) {
    private var lastMs = startedMonotonicMs
    private var durationMs = 0L
    private var active = true
    private var ended = false
    private var endReason = SessionEndReason.USER_FINISHED

    init { require(id.isNotBlank()); require(startedMonotonicMs >= 0) }

    fun tick(monotonicMs: Long): Long {
        if (ended) return durationMs
        if (monotonicMs < lastMs) {
            active = false
            ended = true
            endReason = SessionEndReason.CLOCK_RESET
            return durationMs
        }
        if (active) durationMs = Math.addExact(durationMs, monotonicMs - lastMs)
        lastMs = monotonicMs
        return durationMs
    }

    fun pause(monotonicMs: Long): Long = tick(monotonicMs).also { active = false }
    fun resume(monotonicMs: Long): Long = tick(monotonicMs).also { if (!ended) active = true }

    fun checkpoint(): SessionRecord = SessionRecord(
        id, MeasurementKind.MANUAL, startedAt, startedAt.plusMillis(lastMs - startedMonotonicMs), durationMs,
        endReason = SessionEndReason.PROCESS_INTERRUPTED,
    )

    fun finish(monotonicMs: Long): SessionRecord {
        tick(monotonicMs)
        ended = true
        active = false
        return checkpoint().copy(endReason = endReason)
    }
}
