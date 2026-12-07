package com.moth.app.overlay

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/*
 * Count milestones (MTH-046). The ladder is 50, 100, 250, 500, 1,000, 1,500, 2,000, then every 500. Each milestone
 * plays an effect tier, bigger as the count climbs; after 2,000 every milestone plays the top tier. The pill's number
 * also takes the colour of the highest milestone reached and keeps it for as long as the count stays there.
 */

private val FIXED_MILESTONES = longArrayOf(50, 100, 250, 500, 1_000, 1_500, 2_000)

/** Effect tiers: Flicker, Halo, Dust, Edge light, Flight, Flare, Moth to flame. */
internal const val MILESTONE_TIERS = 7

/** Tiers built so far: Flicker, Halo and Dust. A higher milestone plays the highest one built. */
internal const val BUILT_MILESTONE_TIERS = 3

/** The milestone at [index] on the ladder. */
internal fun milestoneAt(index: Int): Long {
    require(index >= 0)
    return if (index < FIXED_MILESTONES.size) FIXED_MILESTONES[index]
    else FIXED_MILESTONES.last() + 500L * (index - FIXED_MILESTONES.size + 1)
}

/** Ladder index of the highest milestone at or below [count]; -1 below the first. */
internal fun milestoneIndexAt(count: Long): Int {
    if (count < FIXED_MILESTONES[0]) return -1
    if (count <= FIXED_MILESTONES.last()) return FIXED_MILESTONES.indexOfLast { it <= count }
    val past = (count - FIXED_MILESTONES.last()) / 500L
    return (FIXED_MILESTONES.size - 1 + past.coerceAtMost(Int.MAX_VALUE / 2L).toInt())
}

/**
 * Ladder index of the highest milestone crossed going from [previous] to [current], or null when none was. The first
 * value shown ([previous] null) crosses nothing, so a restarted counter does not replay a milestone it passed before;
 * nor does a count that stays or falls (a reset). A jump across several milestones plays only the highest.
 */
internal fun crossedMilestone(previous: Long?, current: Long): Int? {
    if (previous == null || current <= previous) return null
    val reached = milestoneIndexAt(current)
    return reached.takeIf { it >= 0 && it > milestoneIndexAt(previous) }
}

/** The effect tier, 0 until [MILESTONE_TIERS] - 1, for the milestone at ladder [index]. */
internal fun milestoneTier(index: Int): Int = index.coerceIn(0, MILESTONE_TIERS - 1)

/** The tier that actually plays for the milestone at ladder [index], while only some tiers are built. */
internal fun playedMilestoneTier(index: Int): Int = milestoneTier(index).coerceAtMost(BUILT_MILESTONE_TIERS - 1)

/**
 * The pill's pop: a damped spring's offset from its resting scale at [fraction] of the animation. It is 0 at both ends
 * and swings outward first; [amplitude] scales it.
 */
internal fun springPop(fraction: Float, amplitude: Float): Float {
    val f = fraction.coerceIn(0f, 1f)
    return amplitude * exp(-5f * f) * sin(2f * PI.toFloat() * 2.5f * f)
}

/**
 * How far the moth's wings fold at [fraction] of the pop: 0 open, 0.5 half folded. [flaps] beats over the first 60%,
 * ending open.
 */
internal fun wingFold(fraction: Float, flaps: Int): Float {
    if (fraction <= 0f || fraction >= WING_SPAN) return 0f
    return 0.5f * abs(sin(PI.toFloat() * flaps * fraction / WING_SPAN))
}

private const val WING_SPAN = 0.6f

/**
 * How open Dust's island card is at [progress] of the effect: opens over the first 22%, holds, closes between 62% and
 * 86%. 0 is the bare pill, 1 fully open.
 */
internal fun islandOpen(progress: Float): Float = when {
    progress <= 0f -> 0f
    progress < 0.62f -> easeOutCubic(segment(progress, 0f, 0.22f))
    else -> 1f - easeInOutCubic(segment(progress, 0.62f, 0.86f))
}

internal fun segment(value: Float, from: Float, to: Float): Float = ((value - from) / (to - from)).coerceIn(0f, 1f)

internal fun easeOutCubic(t: Float): Float { val u = 1f - t; return 1f - u * u * u }

internal fun easeInOutCubic(t: Float): Float =
    if (t < 0.5f) 4f * t * t * t else { val u = -2f * t + 2f; 1f - u * u * u / 2f }
