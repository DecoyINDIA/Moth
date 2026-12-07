package com.moth.app.measurement

import com.moth.core.AgeBand
import com.moth.core.CountSignalKind
import com.moth.core.DetectorApproval
import com.moth.core.DetectorRegistry
import com.moth.core.Eligibility
import com.moth.core.EvidenceSource
import com.moth.core.FeedId
import com.moth.core.FeedSurface
import com.moth.core.MeasurementKind
import com.moth.core.RegionPolicy
import com.moth.core.SessionRecord
import com.moth.core.SessionSnapshot
import com.moth.core.SessionState
import com.moth.core.StructuralLayout
import com.moth.app.ui.OverlayEdge
import java.time.Instant

/** Implement only in an application-scoped owner that serializes with erase and consent changes. */
interface ObservationOwnerProvider { val observationOwner: ObservationOwner? }

interface ObservationOwner {
    fun currentPermit(): ObservationPermit?

    fun overlayOptions(): ObservationOverlayOptions

    /** Notify on revoke/delete or any permit revision change, before accepting another write. */
    fun addPermitInvalidationListener(listener: () -> Unit): AutoCloseable

    /** Re-check [permitRevision] inside the serialized persistence action; false must discard. */
    fun offerFinishedSession(record: SessionRecord, permitRevision: Long): Boolean

    /** Aggregate PROCESS_INTERRUPTED checkpoint; the same actor/revocation rules apply. */
    fun offerCheckpoint(record: SessionRecord, permitRevision: Long): Boolean
}

data class ObservationOverlayOptions(
    val showCount: Boolean = true,
    val showTime: Boolean = true,
    val edge: OverlayEdge = OverlayEdge.STATUS_BAR,
    val reducedMotion: Boolean = false,
    /** Settings > Touch feedback, which also covers milestone haptics. */
    val haptics: Boolean = true,
)

/** A local permit is not age assurance, legal approval, or permission to upload anything. */
data class ObservationPermit(
    val age: AgeBand,
    val residenceRegion: String,
    val monitoringConsent: Boolean,
    val revision: Long,
    val issuedAt: Instant,
    val expiresAt: Instant,
) {
    init { require(revision >= 0 && expiresAt > issuedAt && residenceRegion.isNotBlank()) }
}

enum class IndexField { NONE, FROM_INDEX, TO_INDEX }

/**
 * Exact validated metadata contract. Class names here describe Android structure, never content.
 * There are deliberately no real instances or guessed third-party selectors in this repository.
 */
data class StructuralProfile(
    val approval: DetectorApproval,
    val policy: RegionPolicy,
    val platformReview: String,
    val privacyReview: String,
    val securityReview: String,
    val integrationReview: String,
    val appSigningSha256: Set<String>,
    val feedWindowClasses: Set<String>,
    val feedScrollClasses: Set<String>,
    val excludedWindowClasses: Map<String, FeedSurface>,
    val layout: StructuralLayout,
    val indexField: IndexField,
    val maximumEventDelayMs: Long,
    val maximumContextAgeMs: Long,
) {
    init {
        require(listOf(platformReview, privacyReview, securityReview, integrationReview).all { it.isNotBlank() })
        require(appSigningSha256.isNotEmpty() && appSigningSha256.all { it.matches(Regex("[a-f0-9]{64}")) })
        require(feedWindowClasses.isNotEmpty() && feedScrollClasses.isNotEmpty())
        require(excludedWindowClasses.isNotEmpty())
        require((feedWindowClasses + feedScrollClasses + excludedWindowClasses.keys).all {
            it.length in 1..256 && it.matches(Regex("[A-Za-z_][A-Za-z0-9_.$]*"))
        })
        require(feedWindowClasses.intersect(excludedWindowClasses.keys).isEmpty())
        require(feedScrollClasses.intersect(excludedWindowClasses.keys).isEmpty())
        require(excludedWindowClasses.values.all { it in setOf(FeedSurface.COMMENTS, FeedSurface.NESTED, FeedSurface.UNKNOWN) })
        require(maximumEventDelayMs in 0..1_000)
        require(maximumContextAgeMs in 1_000..5_000)
        require(approval.countSignal != CountSignalKind.NONE || indexField == IndexField.NONE)
        require(approval.countSignal == CountSignalKind.NONE || indexField != IndexField.NONE)
        require(when (approval.identity.feed) {
            FeedId.INSTAGRAM_REELS -> layout == StructuralLayout.PAGED_FEED
            FeedId.X -> layout == StructuralLayout.VARIABLE_HEIGHT_FEED || layout == StructuralLayout.INDEXED_EXPOSURE
        })
        require(approval.countSignal != CountSignalKind.STABLE_EXPOSURE_INDEX || layout == StructuralLayout.INDEXED_EXPOSURE)
    }

    fun permits(permit: ObservationPermit?, now: Instant): Boolean = permit != null &&
        now >= permit.issuedAt && now < permit.expiresAt &&
        approval.source == EvidenceSource.REAL_DEVICE &&
        DetectorRegistry(listOf(approval)).capability(approval.identity, now).canMeasureFeed &&
        Eligibility.evaluate(permit.age, permit.residenceRegion, policy, now,
            permit.monitoringConsent, comparisonConsent = false).monitoring
}

/** Adding a real profile requires reviewed evidence and an explicit new source revision. */
object BundledObservationProfiles { val all: List<StructuralProfile> = emptyList() }

/** Only validated feed snapshots can reach the external bar; no manual, app-time or lab values. */
class MeasuredOverlayState private constructor(
    val feed: FeedId,
    val durationMs: Long,
    val exposures: Long?,
    val paused: Boolean,
    val validUntil: Instant,
) {
    companion object {
        fun from(snapshot: SessionSnapshot, profile: StructuralProfile, permit: ObservationPermit?,
            now: Instant, contextExpiresAt: Instant): MeasuredOverlayState? {
            if (!profile.permits(permit, now) || snapshot.kind != MeasurementKind.QUALIFIED_FEED ||
                snapshot.state !in setOf(SessionState.OBSERVING_FEED, SessionState.PAUSED) || contextExpiresAt <= now) return null
            val deadline = minOf(contextExpiresAt, profile.approval.expiresAt, profile.policy.expiresAt,
                requireNotNull(permit).expiresAt)
            return MeasuredOverlayState(profile.approval.identity.feed, snapshot.measuredDurationMs,
                snapshot.visibleExposureCount, snapshot.state == SessionState.PAUSED, deadline)
        }
    }
}
