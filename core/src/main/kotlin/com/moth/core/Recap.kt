package com.moth.core

data class ActivityChoice(
    val id: String,
    val label: String,
    val estimatedSeconds: Long,
    val selected: Boolean = true,
    val offScreen: Boolean = false,
) {
    init {
        require(id.isNotBlank() && label.isNotBlank())
        require(estimatedSeconds in 1..86_400)
    }
}

data class ActivityEquivalent(val activity: ActivityChoice, val approximateUnits: Long)

object RecapEquivalents {
    /** A duration estimate, not a claim about completed reading, exercise, sleep or productivity. */
    fun forSession(session: SessionRecord, activities: List<ActivityChoice>): List<ActivityEquivalent> =
        forDuration(session.measuredDurationMs, activities)

    fun forDuration(durationMs: Long, activities: List<ActivityChoice>): List<ActivityEquivalent> {
        require(durationMs >= 0)
        return activities.filter { it.selected }.distinctBy { it.id }.mapNotNull {
            val units = durationMs / 1000 / it.estimatedSeconds
            ActivityEquivalent(it, units).takeIf { equivalent -> equivalent.approximateUnits > 0 }
        }
    }
}
