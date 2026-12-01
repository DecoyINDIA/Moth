package com.moth.core

import java.time.Instant

enum class FeedId(val packageName: String) {
    INSTAGRAM_REELS("com.instagram.android"),
    X("com.twitter.android"),
}

enum class MeasurementKind { MANUAL, APP_TIME, QUALIFIED_FEED, SYNTHETIC }
enum class EvidenceSource { REAL_DEVICE, SYNTHETIC_FIXTURE }
enum class CountSignalKind { NONE, SINGLE_PAGE_INDEX, STABLE_EXPOSURE_INDEX }
enum class CapabilityStatus { UNVERIFIED, UNSUPPORTED_VERSION, EXPIRED, DISABLED, FEED_TIME_ONLY, EXPOSURES }

data class DetectorIdentity(
    val feed: FeedId,
    val packageName: String,
    val appVersion: Long,
    val detectorVersion: Int,
    val androidApi: Int,
    val deviceProfile: String = "unspecified",
) {
    init {
        require(appVersion >= 0)
        require(detectorVersion > 0)
        require(androidApi >= 1)
        require(deviceProfile.isNotBlank())
    }
}

data class DetectorApproval(
    val identity: DetectorIdentity,
    val evidenceReference: String,
    val source: EvidenceSource,
    val validFrom: Instant,
    val expiresAt: Instant,
    val countSignal: CountSignalKind = CountSignalKind.NONE,
    val minimumExposureDwellMs: Long = 500,
    val disabled: Boolean = false,
) {
    init {
        require(identity.packageName == identity.feed.packageName)
        require(evidenceReference.isNotBlank())
        require(expiresAt > validFrom)
        require(minimumExposureDwellMs in 1..60_000)
        require(identity.feed != FeedId.X || countSignal != CountSignalKind.SINGLE_PAGE_INDEX)
        require(source != EvidenceSource.REAL_DEVICE || identity.deviceProfile != "unspecified")
    }
}

data class DetectorCapability(
    val status: CapabilityStatus,
    val approval: DetectorApproval? = null,
) {
    init {
        when (status) {
            CapabilityStatus.EXPOSURES -> require(approval != null && approval.countSignal != CountSignalKind.NONE)
            CapabilityStatus.FEED_TIME_ONLY -> require(approval != null && approval.countSignal == CountSignalKind.NONE)
            else -> require(approval == null)
        }
    }
    val canMeasureFeed: Boolean get() = status == CapabilityStatus.FEED_TIME_ONLY || status == CapabilityStatus.EXPOSURES
    val canCount: Boolean get() = status == CapabilityStatus.EXPOSURES
    val kind: MeasurementKind get() = if (approval?.source == EvidenceSource.SYNTHETIC_FIXTURE) {
        MeasurementKind.SYNTHETIC
    } else MeasurementKind.QUALIFIED_FEED
}

/** No bundled real approvals: public builds cannot claim an untested detector is supported. */
class DetectorRegistry(private val approvals: List<DetectorApproval> = emptyList()) {
    init { require(approvals.map { it.identity }.distinct().size == approvals.size) }

    fun capability(identity: DetectorIdentity, now: Instant): DetectorCapability {
        if (identity.packageName != identity.feed.packageName) return DetectorCapability(CapabilityStatus.UNSUPPORTED_VERSION)
        val exact = approvals.singleOrNull { it.identity == identity }
        if (exact == null) return DetectorCapability(
            if (approvals.any { it.identity.feed == identity.feed }) CapabilityStatus.UNSUPPORTED_VERSION
            else CapabilityStatus.UNVERIFIED,
        )
        if (exact.disabled) return DetectorCapability(CapabilityStatus.DISABLED)
        if (now < exact.validFrom || now >= exact.expiresAt) return DetectorCapability(CapabilityStatus.EXPIRED)
        return DetectorCapability(
            if (exact.countSignal == CountSignalKind.NONE) CapabilityStatus.FEED_TIME_ONLY else CapabilityStatus.EXPOSURES,
            exact,
        )
    }
}

enum class FeedSurface { FEED, COMMENTS, NESTED, OTHER_APP, UNKNOWN, SCREEN_OFF, LOCKED, PERMISSION_REVOKED }
enum class StructuralLayout { PAGED_FEED, INDEXED_EXPOSURE, VARIABLE_HEIGHT_FEED, UNKNOWN }

/** Only structural metadata; intentionally cannot carry feed text, media or content identity. */
data class StructuralSignal(
    val identity: DetectorIdentity,
    val monotonicMs: Long,
    val sequence: Long,
    val surface: FeedSurface,
    val layout: StructuralLayout = StructuralLayout.UNKNOWN,
    val exposureIndex: Long? = null,
    val layoutEpoch: Long = 0,
) {
    init {
        require(monotonicMs >= 0)
        require(sequence >= 0)
        require(layoutEpoch >= 0)
        require(exposureIndex == null || exposureIndex >= 0)
    }
}

data class FeedObservation(
    val identity: DetectorIdentity,
    val monotonicMs: Long,
    val sequence: Long,
    val surface: FeedSurface,
    val exposureIndex: Long?,
    val layoutEpoch: Long,
    val capability: DetectorCapability,
)

/** Reels feasibility adapter. No production selector IDs have been guessed. */
class InstagramReelsDetector(private val registry: DetectorRegistry = DetectorRegistry()) {
    fun observe(signal: StructuralSignal, now: Instant): FeedObservation {
        val capability = if (signal.identity.feed == FeedId.INSTAGRAM_REELS) registry.capability(signal.identity, now)
            else DetectorCapability(CapabilityStatus.UNSUPPORTED_VERSION)
        val validLayout = signal.layout == StructuralLayout.PAGED_FEED &&
            capability.approval?.countSignal == CountSignalKind.SINGLE_PAGE_INDEX
        return normalize(signal, capability, signal.layout == StructuralLayout.PAGED_FEED, validLayout)
    }
}

/** X is separately gated; pixel distance and card heights are never counted as posts. */
class XFeedDetector(private val registry: DetectorRegistry = DetectorRegistry()) {
    fun observe(signal: StructuralSignal, now: Instant): FeedObservation {
        val capability = if (signal.identity.feed == FeedId.X) registry.capability(signal.identity, now)
            else DetectorCapability(CapabilityStatus.UNSUPPORTED_VERSION)
        val validLayout = signal.layout == StructuralLayout.INDEXED_EXPOSURE &&
            capability.approval?.countSignal == CountSignalKind.STABLE_EXPOSURE_INDEX
        val recognizedLayout = signal.layout == StructuralLayout.INDEXED_EXPOSURE ||
            signal.layout == StructuralLayout.VARIABLE_HEIGHT_FEED
        return normalize(signal, capability, recognizedLayout, validLayout)
    }
}

private fun normalize(signal: StructuralSignal, capability: DetectorCapability, recognizedLayout: Boolean, validCountLayout: Boolean): FeedObservation {
    val surface = if (signal.surface == FeedSurface.FEED && (!capability.canMeasureFeed || !recognizedLayout)) {
        FeedSurface.UNKNOWN
    } else signal.surface
    val index = if (surface == FeedSurface.FEED && capability.canCount && validCountLayout) signal.exposureIndex else null
    return FeedObservation(signal.identity, signal.monotonicMs, signal.sequence, surface, index, signal.layoutEpoch, capability)
}
