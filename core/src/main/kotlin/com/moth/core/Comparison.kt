package com.moth.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class CitySelection(val id: String, val displayName: String, val zoneId: ZoneId) {
    init { require(id.isNotBlank() && displayName.isNotBlank()) }
}

data class ComparisonDay(
    val date: LocalDate,
    val zoneId: ZoneId,
    val startsAt: Instant,
    val endsAt: Instant,
) {
    init { require(endsAt > startsAt) }
    val duration: Duration get() = Duration.between(startsAt, endsAt)

    companion object {
        /** Proposed 04:00 city reset; local dates, not fixed 24-hour arithmetic, handle DST. */
        fun at(now: Instant, zoneId: ZoneId, resetTime: LocalTime = LocalTime.of(4, 0)): ComparisonDay {
            val local = now.atZone(zoneId)
            val localDate = if (local.toLocalTime() < resetTime) local.toLocalDate().minusDays(1) else local.toLocalDate()
            return ComparisonDay(
                localDate, zoneId,
                localDate.atTime(resetTime).atZone(zoneId).toInstant(),
                localDate.plusDays(1).atTime(resetTime).atZone(zoneId).toInstant(),
            )
        }
    }
}

enum class ComparisonEnvironment { SYNTHETIC, REAL }
enum class CohortStatus { AVAILABLE, SPARSE, PRIVACY_SUPPRESSED, BUDGET_EXHAUSTED }

data class PercentileBand(val lowerInclusive: Int, val upperInclusive: Int) {
    init {
        require(lowerInclusive in 0..90 && lowerInclusive % 10 == 0)
        require(upperInclusive == lowerInclusive + 10)
    }
}

/** Rates are study configuration, never a fixed product promise or a privacy guarantee. */
data class ComparisonCadence(val refreshInterval: Duration, val maximumAge: Duration) {
    init {
        require(!refreshInterval.isZero && !refreshInterval.isNegative)
        require(maximumAge >= refreshInterval)
        require(maximumAge <= Duration.ofHours(1))
    }
}

data class ContributionReceipt(
    val sequence: Long,
    val qualifiedFeedMinutes: Long,
    val acceptedAt: Instant,
) {
    init { require(sequence > 0 && qualifiedFeedMinutes >= 0) }
}

/** No peer identities, exact cohort count, ordered scores, public board, or raw activity. */
data class ComparisonSnapshot(
    val environment: ComparisonEnvironment,
    val cityId: String,
    val scopeLabel: String,
    val ageBand: AgeBand,
    val coverageVersion: Int,
    val metricVersion: Int,
    val dayStart: Instant,
    val dayEnd: Instant,
    val cutoff: Instant,
    val expiresAt: Instant,
    val status: CohortStatus,
    val band: PercentileBand?,
    val ownContributionSequence: Long?,
    val ownMinutesAtCutoff: Long?,
) {
    init {
        require(cityId.isNotBlank() && scopeLabel.isNotBlank())
        require(coverageVersion > 0 && metricVersion > 0)
        require(dayEnd > dayStart)
        require(cutoff >= dayStart && cutoff < dayEnd)
        require(expiresAt > cutoff)
        require(status != CohortStatus.AVAILABLE || (band != null && ownContributionSequence != null && ownMinutesAtCutoff != null))
        require(status == CohortStatus.AVAILABLE || band == null)
        require(ownMinutesAtCutoff == null || ownMinutesAtCutoff >= 0)
    }
}

enum class ComparisonSuppression {
    OFF, NO_ACTIVE_SESSION, NO_DATA, SYNTHETIC_NOT_ENABLED, REAL_RELEASE_GATED,
    INVALID_MEASUREMENT, WRONG_COHORT, WRONG_WINDOW, FUTURE_DATA, STALE,
    SPARSE, PRIVACY, BUDGET_EXHAUSTED, SELF_NOT_IN_SNAPSHOT, INCOMPATIBLE_METRIC,
}

sealed interface ComparisonResult {
    data class Suppressed(val reason: ComparisonSuppression) : ComparisonResult
    data class Available(
        val band: PercentileBand,
        val scopeLabel: String,
        val cutoff: Instant,
        val age: Duration,
        val synthetic: Boolean,
    ) : ComparisonResult
}

/** Shared foreground-session checks. Real responses still require server-side enforcement. */
object ComparisonEligibility {
    fun evaluate(
        snapshot: ComparisonSnapshot?,
        city: CitySelection,
        ageBand: AgeBand,
        day: ComparisonDay,
        coverageVersion: Int,
        metricVersion: Int,
        receiptAtCutoff: ContributionReceipt?,
        now: Instant,
        cadence: ComparisonCadence,
        measurementKind: MeasurementKind,
        sessionActive: Boolean,
        optedIn: Boolean,
        eligibility: FeatureEligibility,
        syntheticBuild: Boolean = false,
    ): ComparisonResult {
        fun blocked(reason: ComparisonSuppression) = ComparisonResult.Suppressed(reason)
        if (!optedIn) return blocked(ComparisonSuppression.OFF)
        if (!sessionActive) return blocked(ComparisonSuppression.NO_ACTIVE_SESSION)
        if (snapshot == null) return blocked(ComparisonSuppression.NO_DATA)
        when (snapshot.environment) {
            ComparisonEnvironment.SYNTHETIC -> {
                if (!syntheticBuild) return blocked(ComparisonSuppression.SYNTHETIC_NOT_ENABLED)
                if (measurementKind != MeasurementKind.SYNTHETIC) return blocked(ComparisonSuppression.INVALID_MEASUREMENT)
            }
            ComparisonEnvironment.REAL -> {
                if (!eligibility.realComparison) return blocked(ComparisonSuppression.REAL_RELEASE_GATED)
                if (measurementKind != MeasurementKind.QUALIFIED_FEED) return blocked(ComparisonSuppression.INVALID_MEASUREMENT)
            }
        }
        if (snapshot.cityId != city.id || snapshot.ageBand != ageBand || ageBand == AgeBand.UNDER_13 || ageBand == AgeBand.UNKNOWN) {
            return blocked(ComparisonSuppression.WRONG_COHORT)
        }
        if (snapshot.coverageVersion != coverageVersion || snapshot.metricVersion != metricVersion) {
            return blocked(ComparisonSuppression.INCOMPATIBLE_METRIC)
        }
        if (city.zoneId != day.zoneId || snapshot.dayStart != day.startsAt || snapshot.dayEnd != day.endsAt ||
            now < day.startsAt || now >= day.endsAt) return blocked(ComparisonSuppression.WRONG_WINDOW)
        if (snapshot.cutoff > now) return blocked(ComparisonSuppression.FUTURE_DATA)
        val snapshotAge = Duration.between(snapshot.cutoff, now)
        if (now >= snapshot.expiresAt || snapshotAge >= cadence.maximumAge) return blocked(ComparisonSuppression.STALE)
        when (snapshot.status) {
            CohortStatus.SPARSE -> return blocked(ComparisonSuppression.SPARSE)
            CohortStatus.PRIVACY_SUPPRESSED -> return blocked(ComparisonSuppression.PRIVACY)
            CohortStatus.BUDGET_EXHAUSTED -> return blocked(ComparisonSuppression.BUDGET_EXHAUSTED)
            CohortStatus.AVAILABLE -> Unit
        }
        if (receiptAtCutoff == null || receiptAtCutoff.acceptedAt > snapshot.cutoff ||
            receiptAtCutoff.acceptedAt < day.startsAt || receiptAtCutoff.sequence != snapshot.ownContributionSequence ||
            receiptAtCutoff.qualifiedFeedMinutes != snapshot.ownMinutesAtCutoff) {
            return blocked(ComparisonSuppression.SELF_NOT_IN_SNAPSHOT)
        }
        return ComparisonResult.Available(
            requireNotNull(snapshot.band), snapshot.scopeLabel, snapshot.cutoff, snapshotAge,
            snapshot.environment == ComparisonEnvironment.SYNTHETIC,
        )
    }
}

/**
 * Reference statistic for synthetic fixtures only. Rounding a true percentile does not provide privacy.
 * Mirrors `synthetic_band` in `server/moth_compare.py:112`.
 */
object SyntheticComparison {
    fun band(ownMinutes: Long, syntheticCohortMinutes: List<Long>, minimumCohort: Int = 100): PercentileBand? {
        require(ownMinutes >= 0)
        require(minimumCohort >= 100)
        require(syntheticCohortMinutes.all { it >= 0 })
        if (syntheticCohortMinutes.size < minimumCohort || ownMinutes !in syntheticCohortMinutes) return null
        val smaller = syntheticCohortMinutes.count { it < ownMinutes }
        val equal = syntheticCohortMinutes.count { it == ownMinutes }
        val percentile = 100.0 * (smaller + equal * 0.5) / syntheticCohortMinutes.size
        val lower = ((percentile / 10).toInt() * 10).coerceIn(0, 90)
        return PercentileBand(lower, lower + 10)
    }
}
