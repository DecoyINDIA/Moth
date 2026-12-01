package com.moth.core

import java.time.Instant

enum class AgeBand {
    UNKNOWN, UNDER_13, AGE_13_15, AGE_16_17, AGE_18_24, AGE_25_PLUS;

    val isTeen: Boolean get() = this == AGE_13_15 || this == AGE_16_17
    val isAdult: Boolean get() = this == AGE_18_24 || this == AGE_25_PLUS
}

/** A reviewed, bundled policy record. User preferences and locale are never policy evidence. */
data class RegionPolicy(
    val regionCode: String,
    val approvalReference: String,
    val validFrom: Instant,
    val expiresAt: Instant,
    val monitoringAgeBands: Set<AgeBand> = emptySet(),
    val comparisonAgeBands: Set<AgeBand> = emptySet(),
) {
    init {
        require(regionCode.isNotBlank())
        require(approvalReference.isNotBlank())
        require(expiresAt > validFrom)
        require(monitoringAgeBands.none { it == AgeBand.UNKNOWN || it == AgeBand.UNDER_13 })
        require(comparisonAgeBands.all { it in monitoringAgeBands })
    }

    fun currentAt(now: Instant): Boolean = now >= validFrom && now < expiresAt
}

/** Empty by default. These references describe external review, not self-declared age. */
data class ReleaseEvidence(
    val measurementReview: String? = null,
    val privacyReview: String? = null,
    val securityReview: String? = null,
    val platformReview: String? = null,
    val adultBehavioralReview: String? = null,
    val olderTeenBehavioralReview: String? = null,
    val youngerTeenBehavioralReview: String? = null,
    val ageAssuranceReview: String? = null,
) {
    fun comparisonReadyFor(age: AgeBand): Boolean {
        val common = listOf(measurementReview, privacyReview, securityReview, platformReview,
            adultBehavioralReview, ageAssuranceReview).all { !it.isNullOrBlank() }
        return common && when (age) {
            AgeBand.AGE_13_15 -> !youngerTeenBehavioralReview.isNullOrBlank() &&
                !olderTeenBehavioralReview.isNullOrBlank()
            AgeBand.AGE_16_17 -> !olderTeenBehavioralReview.isNullOrBlank()
            AgeBand.AGE_18_24, AgeBand.AGE_25_PLUS -> true
            AgeBand.UNKNOWN, AgeBand.UNDER_13 -> false
        }
    }
}

enum class PolicyBlock {
    UNKNOWN_AGE, UNDER_AGE, REGION_UNREVIEWED, REVIEW_EXPIRED, AGE_NOT_APPROVED,
    CONSENT_REQUIRED, COMPARISON_NOT_APPROVED, EXTERNAL_REVIEWS_REQUIRED,
}

data class FeatureEligibility(
    val manualTools: Boolean = true,
    val monitoring: Boolean = false,
    val realComparison: Boolean = false,
    val monitoringBlock: PolicyBlock? = null,
    val comparisonBlock: PolicyBlock? = null,
)

object Eligibility {
    fun evaluate(
        age: AgeBand,
        residenceRegion: String?,
        policy: RegionPolicy?,
        now: Instant,
        monitoringConsent: Boolean,
        comparisonConsent: Boolean,
        evidence: ReleaseEvidence = ReleaseEvidence(),
    ): FeatureEligibility {
        val monitoringBlock = when {
            age == AgeBand.UNKNOWN -> PolicyBlock.UNKNOWN_AGE
            age == AgeBand.UNDER_13 -> PolicyBlock.UNDER_AGE
            residenceRegion.isNullOrBlank() || policy == null || policy.regionCode != residenceRegion ->
                PolicyBlock.REGION_UNREVIEWED
            !policy.currentAt(now) -> PolicyBlock.REVIEW_EXPIRED
            age !in policy.monitoringAgeBands -> PolicyBlock.AGE_NOT_APPROVED
            !monitoringConsent -> PolicyBlock.CONSENT_REQUIRED
            else -> null
        }
        val comparisonBlock = when {
            monitoringBlock != null -> monitoringBlock
            policy == null || age !in policy.comparisonAgeBands -> PolicyBlock.COMPARISON_NOT_APPROVED
            !comparisonConsent -> PolicyBlock.CONSENT_REQUIRED
            !evidence.comparisonReadyFor(age) -> PolicyBlock.EXTERNAL_REVIEWS_REQUIRED
            else -> null
        }
        return FeatureEligibility(
            manualTools = age != AgeBand.UNDER_13,
            monitoring = monitoringBlock == null,
            realComparison = comparisonBlock == null,
            monitoringBlock = monitoringBlock,
            comparisonBlock = comparisonBlock,
        )
    }
}
