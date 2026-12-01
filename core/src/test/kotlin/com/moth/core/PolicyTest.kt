package com.moth.core

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PolicyTest {
    private val now = Instant.parse("2026-12-01T00:00:00Z")
    private val reviewedAges = setOf(AgeBand.AGE_13_15, AgeBand.AGE_16_17, AgeBand.AGE_18_24, AgeBand.AGE_25_PLUS)
    private val hypotheticalPolicy = RegionPolicy("fixture-region", "fixture-only-not-legal-clearance",
        now.minusSeconds(60), now.plusSeconds(60), reviewedAges, reviewedAges)
    private val adultEvidence = ReleaseEvidence("measurement-fixture", "privacy-fixture", "security-fixture",
        "platform-fixture", "adult-safety-fixture", ageAssuranceReview = "assurance-fixture")

    @Test fun `no region approval permits manual tools except under thirteen`() {
        for (age in AgeBand.entries) {
            val result = Eligibility.evaluate(age, "IN", null, now, true, true, adultEvidence)
            assertEquals(age != AgeBand.UNDER_13, result.manualTools)
            assertFalse(result.monitoring)
            assertFalse(result.realComparison)
        }
    }

    @Test fun `unknown and underage cannot be turned on by consent or evidence`() {
        for (age in listOf(AgeBand.UNKNOWN, AgeBand.UNDER_13)) {
            val result = Eligibility.evaluate(age, "fixture-region", hypotheticalPolicy, now, true, true,
                adultEvidence.copy(olderTeenBehavioralReview = "older", youngerTeenBehavioralReview = "younger"))
            assertFalse(result.monitoring)
            assertFalse(result.realComparison)
            assertEquals(age != AgeBand.UNDER_13, result.manualTools)
        }
    }

    @Test fun `age and region consent expiry are separate decisions`() {
        val expired = Eligibility.evaluate(AgeBand.AGE_18_24, "fixture-region", hypotheticalPolicy,
            hypotheticalPolicy.expiresAt, true, true, adultEvidence)
        assertEquals(PolicyBlock.REVIEW_EXPIRED, expired.monitoringBlock)
        val wrongRegion = Eligibility.evaluate(AgeBand.AGE_18_24, "another-region", hypotheticalPolicy, now,
            true, true, adultEvidence)
        assertEquals(PolicyBlock.REGION_UNREVIEWED, wrongRegion.monitoringBlock)
        val declineMonitoring = Eligibility.evaluate(AgeBand.AGE_18_24, "fixture-region", hypotheticalPolicy, now,
            false, true, adultEvidence)
        assertFalse(declineMonitoring.realComparison)
        val declineComparison = Eligibility.evaluate(AgeBand.AGE_18_24, "fixture-region", hypotheticalPolicy, now,
            true, false, adultEvidence)
        assertTrue(declineComparison.monitoring)
        assertFalse(declineComparison.realComparison)
    }

    @Test fun `real comparison stays gated without all external reviews`() {
        val result = Eligibility.evaluate(AgeBand.AGE_18_24, "fixture-region", hypotheticalPolicy, now, true, true)
        assertTrue(result.monitoring)
        assertEquals(PolicyBlock.EXTERNAL_REVIEWS_REQUIRED, result.comparisonBlock)
        assertTrue(Eligibility.evaluate(AgeBand.AGE_18_24, "fixture-region", hypotheticalPolicy, now,
            true, true, adultEvidence).realComparison)
        assertFalse(Eligibility.evaluate(AgeBand.AGE_18_24, "fixture-region", hypotheticalPolicy, now,
            true, true, adultEvidence.copy(privacyReview = " ")).realComparison)
    }

    @Test fun `adult or older teen review cannot unlock younger teens`() {
        assertFalse(Eligibility.evaluate(AgeBand.AGE_16_17, "fixture-region", hypotheticalPolicy, now,
            true, true, adultEvidence).realComparison)
        val older = adultEvidence.copy(olderTeenBehavioralReview = "older-fixture")
        assertTrue(Eligibility.evaluate(AgeBand.AGE_16_17, "fixture-region", hypotheticalPolicy, now,
            true, true, older).realComparison)
        assertFalse(Eligibility.evaluate(AgeBand.AGE_13_15, "fixture-region", hypotheticalPolicy, now,
            true, true, older).realComparison)
        assertTrue(Eligibility.evaluate(AgeBand.AGE_13_15, "fixture-region", hypotheticalPolicy, now,
            true, true, older.copy(youngerTeenBehavioralReview = "younger-fixture")).realComparison)
    }

    @Test fun `adult-only jurisdiction excludes teens even with all other reviews`() {
        val adultOnly = hypotheticalPolicy.copy(monitoringAgeBands = setOf(AgeBand.AGE_18_24),
            comparisonAgeBands = setOf(AgeBand.AGE_18_24))
        val result = Eligibility.evaluate(AgeBand.AGE_16_17, "fixture-region", adultOnly, now, true, true,
            adultEvidence.copy(olderTeenBehavioralReview = "older"))
        assertEquals(PolicyBlock.AGE_NOT_APPROVED, result.monitoringBlock)
        assertFalse(result.realComparison)
    }
}
