package com.moth.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ComparisonTest {
    private val now = Instant.parse("2026-12-01T12:00:00Z")
    private val city = CitySelection("IN-BBSR", "Bhubaneswar", ZoneId.of("Asia/Kolkata"))
    private val day = ComparisonDay.at(now, city.zoneId)
    private val cadence = ComparisonCadence(Duration.ofSeconds(60), Duration.ofMinutes(5))
    private val receipt = ContributionReceipt(3, 18, now.minusSeconds(90))
    private val snapshot = ComparisonSnapshot(ComparisonEnvironment.SYNTHETIC, city.id, "Bhubaneswar · synthetic cohort",
        AgeBand.AGE_18_24, 1, 1, day.startsAt, day.endsAt, now.minusSeconds(60), now.plusSeconds(240),
        CohortStatus.AVAILABLE, PercentileBand(60, 70), 3, 18)

    private fun result(
        data: ComparisonSnapshot? = snapshot,
        timestamp: Instant = now,
        own: ContributionReceipt? = receipt,
        kind: MeasurementKind = MeasurementKind.SYNTHETIC,
        syntheticBuild: Boolean = true,
        eligible: Boolean = false,
        selectedAge: AgeBand = AgeBand.AGE_18_24,
        active: Boolean = true,
        optedIn: Boolean = true,
    ): ComparisonResult = ComparisonEligibility.evaluate(data, city, selectedAge, day, 1, 1, own, timestamp,
        cadence, kind, active, optedIn, FeatureEligibility(realComparison = eligible), syntheticBuild)

    private fun reason(result: ComparisonResult) = assertIs<ComparisonResult.Suppressed>(result).reason

    @Test fun `session comparison reports actual cutoff and synthetic provenance`() {
        val available = assertIs<ComparisonResult.Available>(result())
        assertEquals(true, available.synthetic)
        assertEquals(now.minusSeconds(60), available.cutoff)
        assertEquals(Duration.ofSeconds(60), available.age)
        assertEquals(PercentileBand(60, 70), available.band)
    }

    @Test fun `production cannot show synthetic data as real and real data is gated`() {
        assertEquals(ComparisonSuppression.SYNTHETIC_NOT_ENABLED, reason(result(syntheticBuild = false)))
        val real = snapshot.copy(environment = ComparisonEnvironment.REAL)
        assertEquals(ComparisonSuppression.REAL_RELEASE_GATED, reason(result(real, kind = MeasurementKind.QUALIFIED_FEED)))
        for (kind in listOf(MeasurementKind.APP_TIME, MeasurementKind.MANUAL, MeasurementKind.SYNTHETIC)) {
            assertEquals(ComparisonSuppression.INVALID_MEASUREMENT, reason(result(real, kind = kind, eligible = true)))
        }
        assertIs<ComparisonResult.Available>(result(real, kind = MeasurementKind.QUALIFIED_FEED, eligible = true))
    }

    @Test fun `comparison is present only for an active opted-in session`() {
        assertEquals(ComparisonSuppression.OFF, reason(result(optedIn = false)))
        assertEquals(ComparisonSuppression.NO_ACTIVE_SESSION, reason(result(active = false)))
        assertEquals(ComparisonSuppression.NO_DATA, reason(result(data = null)))
    }

    @Test fun `fresh self total cannot be compared with older peers`() {
        assertEquals(ComparisonSuppression.SELF_NOT_IN_SNAPSHOT, reason(result(own = receipt.copy(qualifiedFeedMinutes = 19))))
        assertEquals(ComparisonSuppression.SELF_NOT_IN_SNAPSHOT, reason(result(own = receipt.copy(sequence = 4))))
        assertEquals(ComparisonSuppression.SELF_NOT_IN_SNAPSHOT, reason(result(own = receipt.copy(acceptedAt = now))))
        assertEquals(ComparisonSuppression.SELF_NOT_IN_SNAPSHOT, reason(result(own = null)))
    }

    @Test fun `cohort scope metric day and age cannot silently change`() {
        assertEquals(ComparisonSuppression.WRONG_COHORT, reason(result(snapshot.copy(cityId = "another-city"))))
        assertEquals(ComparisonSuppression.WRONG_COHORT, reason(result(selectedAge = AgeBand.AGE_16_17)))
        assertEquals(ComparisonSuppression.INCOMPATIBLE_METRIC, reason(result(snapshot.copy(coverageVersion = 2))))
        assertEquals(ComparisonSuppression.INCOMPATIBLE_METRIC, reason(result(snapshot.copy(metricVersion = 2))))
        val nextDay = snapshot.copy(dayStart = day.startsAt.plusSeconds(86_400), dayEnd = day.endsAt.plusSeconds(86_400),
            cutoff = snapshot.cutoff.plusSeconds(86_400), expiresAt = snapshot.expiresAt.plusSeconds(86_400))
        assertEquals(ComparisonSuppression.WRONG_WINDOW, reason(result(nextDay)))
    }

    @Test fun `stale future sparse and privacy suppressed snapshots show no band`() {
        assertEquals(ComparisonSuppression.STALE, reason(result(timestamp = snapshot.expiresAt)))
        assertEquals(ComparisonSuppression.FUTURE_DATA, reason(result(timestamp = snapshot.cutoff.minusMillis(1))))
        val cases = mapOf(CohortStatus.SPARSE to ComparisonSuppression.SPARSE,
            CohortStatus.PRIVACY_SUPPRESSED to ComparisonSuppression.PRIVACY,
            CohortStatus.BUDGET_EXHAUSTED to ComparisonSuppression.BUDGET_EXHAUSTED)
        for ((status, expected) in cases) assertEquals(expected, reason(result(snapshot.copy(status = status, band = null))))
    }

    @Test fun `comparison day uses selected city four am not phone zone or midnight`() {
        val zone = ZoneId.of("Asia/Kolkata")
        assertEquals(LocalDate.parse("2026-11-30"), ComparisonDay.at(Instant.parse("2026-11-30T22:29:59Z"), zone).date)
        assertEquals(LocalDate.parse("2026-12-01"), ComparisonDay.at(Instant.parse("2026-11-30T22:30:00Z"), zone).date)
    }

    @Test fun `city day boundaries follow daylight saving and can be 23 or 25 hours`() {
        val zone = ZoneId.of("America/New_York")
        assertEquals(Duration.ofHours(23), ComparisonDay.at(Instant.parse("2026-03-07T12:00:00Z"), zone).duration)
        assertEquals(Duration.ofHours(25), ComparisonDay.at(Instant.parse("2026-10-31T12:00:00Z"), zone).duration)
    }

    @Test fun `synthetic tie reference is consistent and sparse cohort is suppressed`() {
        assertNull(SyntheticComparison.band(18, List(99) { 18 }))
        assertEquals(PercentileBand(50, 60), SyntheticComparison.band(18, List(100) { 18 }))
        assertNull(SyntheticComparison.band(17, List(100) { 18 }))
        assertEquals(PercentileBand(90, 100), SyntheticComparison.band(99, (0L..99L).toList()))
    }
}
