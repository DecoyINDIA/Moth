package com.moth.app.measurement

import com.moth.core.AgeBand
import com.moth.core.CountSignalKind
import com.moth.core.DetectorApproval
import com.moth.core.DetectorIdentity
import com.moth.core.DetectorRegistry
import com.moth.core.EvidenceSource
import com.moth.core.FeedId
import com.moth.core.FeedSessionEngine
import com.moth.core.FeedSurface
import com.moth.core.InstagramReelsDetector
import com.moth.core.MeasurementKind
import com.moth.core.RegionPolicy
import com.moth.core.SessionSnapshot
import com.moth.core.SessionState
import com.moth.core.StructuralLayout
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

/** All names/approvals here are invented test fixtures, never bundled detector evidence. */
class StructuralEventMapperTest {
    private val now = Instant.parse("2026-12-01T12:00:00Z")
    private val permit = ObservationPermit(AgeBand.AGE_18_24, "TEST", true, 7, now.minusSeconds(10), now.plusSeconds(300))

    private fun profile(source: EvidenceSource = EvidenceSource.SYNTHETIC_FIXTURE, feed: FeedId = FeedId.INSTAGRAM_REELS): StructuralProfile {
        val identity = DetectorIdentity(feed, feed.packageName, 123, 1, 37, "test-device-not-real-evidence")
        return StructuralProfile(
            DetectorApproval(identity, "unit-test-only", source, now.minusSeconds(30), now.plusSeconds(600),
                if (feed == FeedId.INSTAGRAM_REELS) CountSignalKind.SINGLE_PAGE_INDEX else CountSignalKind.STABLE_EXPOSURE_INDEX),
            RegionPolicy("TEST", "unit-test-policy-only", now.minusSeconds(30), now.plusSeconds(500), setOf(AgeBand.AGE_18_24)),
            "unit-test-platform", "unit-test-privacy", "unit-test-security", "unit-test-integration", setOf("0".repeat(64)),
            setOf("fixture.FeedWindow"), setOf("fixture.FeedList"),
            mapOf("fixture.Comments" to FeedSurface.COMMENTS, "fixture.Nested" to FeedSurface.NESTED),
            if (feed == FeedId.INSTAGRAM_REELS) StructuralLayout.PAGED_FEED else StructuralLayout.INDEXED_EXPOSURE,
            IndexField.FROM_INDEX, 250, 2_000,
        )
    }

    private fun event(kind: MetadataEventKind = MetadataEventKind.WINDOW_STATE, at: Long = 1_000,
        className: String = if (kind == MetadataEventKind.WINDOW_STATE) "fixture.FeedWindow" else "fixture.FeedList",
        window: Int = 9, from: Int? = 4, to: Int? = 4, packageName: String? = FeedId.INSTAGRAM_REELS.packageName,
        eventAt: Long = at): StructuralEventMetadata =
        StructuralEventMetadata(kind, packageName, className, window, from, to, eventAt, at)

    @Test fun bundledProfilesAreEmptyAndSyntheticApprovalsCannotAuthorizeObservation() {
        assertTrue(BundledObservationProfiles.all.isEmpty())
        assertFalse(profile().permits(permit, now))
        assertFalse(profile(EvidenceSource.REAL_DEVICE).permits(null, now))
    }

    @Test fun permitRequiresAgeRegionConsentAndUnexpiredExternalRecords() {
        val p = profile(EvidenceSource.REAL_DEVICE)
        assertTrue(p.permits(permit, now))
        assertFalse(p.permits(permit.copy(age = AgeBand.UNDER_13), now))
        assertFalse(p.permits(permit.copy(age = AgeBand.UNKNOWN), now))
        assertFalse(p.permits(permit.copy(residenceRegion = "UNREVIEWED"), now))
        assertFalse(p.permits(permit.copy(monitoringConsent = false), now))
        assertFalse(p.permits(permit, permit.expiresAt))
        assertFalse(p.copy(approval = p.approval.copy(expiresAt = now)).permits(permit, now))
        assertFalse(p.copy(policy = p.policy.copy(expiresAt = now)).permits(permit, now))
    }

    @Test fun scrollingCannotEstablishOrChangeTrustedWindow() {
        val mapper = StructuralEventMapper(profile())
        assertEquals(FeedSurface.UNKNOWN, mapper.map(event(MetadataEventKind.SCROLLED)).surface)
        assertEquals(FeedSurface.FEED, mapper.map(event(at = 1_001)).surface)
        val known = mapper.map(event(MetadataEventKind.SCROLLED, at = 1_002))
        assertEquals(FeedSurface.FEED, known.surface)
        assertEquals(4L, known.exposureIndex)
        assertEquals(FeedSurface.UNKNOWN, mapper.map(event(MetadataEventKind.SCROLLED, at = 1_003, window = 10)).surface)
        assertEquals(FeedSurface.UNKNOWN, mapper.map(event(MetadataEventKind.SCROLLED, at = 1_004)).surface)
    }

    @Test fun commentsUnknownAndOtherAppsClearContext() {
        for ((className, expected) in listOf("fixture.Comments" to FeedSurface.COMMENTS,
            "fixture.Nested" to FeedSurface.NESTED, "fixture.Unknown" to FeedSurface.UNKNOWN)) {
            val mapper = StructuralEventMapper(profile())
            mapper.map(event())
            assertEquals(expected, mapper.map(event(at = 1_010, className = className)).surface)
            assertEquals(FeedSurface.UNKNOWN, mapper.map(event(MetadataEventKind.SCROLLED, at = 1_020)).surface)
        }
        val mapper = StructuralEventMapper(profile())
        mapper.map(event())
        assertEquals(FeedSurface.OTHER_APP, mapper.map(event(at = 1_010, packageName = "fixture.other")).surface)
        assertEquals(FeedSurface.UNKNOWN, mapper.map(event(MetadataEventKind.SCROLLED, at = 1_020)).surface)
    }

    @Test fun delayedFutureAndReversedEventsCannotExtendAFeedLease() {
        for (bad in listOf(event(at = 1_300, eventAt = 1_000), event(at = 1_100, eventAt = 1_101),
            event(at = 999), event(at = 1_100, window = -1))) {
            val mapper = StructuralEventMapper(profile())
            mapper.map(event())
            assertEquals(FeedSurface.UNKNOWN, mapper.map(bad).surface)
            assertEquals(FeedSurface.UNKNOWN, mapper.map(event(MetadataEventKind.SCROLLED, at = 2_000)).surface)
        }
    }

    @Test fun broadWindowChangesRequireFreshPositiveClassification() {
        val mapper = StructuralEventMapper(profile())
        mapper.map(event())
        assertEquals(FeedSurface.UNKNOWN, mapper.map(event(MetadataEventKind.WINDOWS_CHANGED, at = 1_001)).surface)
        assertEquals(FeedSurface.UNKNOWN, mapper.map(event(MetadataEventKind.SCROLLED, at = 1_002)).surface)
        assertEquals(FeedSurface.FEED, mapper.map(event(at = 1_003)).surface)
    }

    @Test fun singlePageCountNeverInfersMultipleOrMissingIndexes() {
        val mapper = StructuralEventMapper(profile())
        assertNull(mapper.map(event()).exposureIndex)
        assertNull(mapper.map(event(MetadataEventKind.SCROLLED, at = 1_001, from = 4, to = 6)).exposureIndex)
        assertNull(mapper.map(event(MetadataEventKind.SCROLLED, at = 1_002, from = null, to = null)).exposureIndex)
        assertNull(mapper.map(event(MetadataEventKind.SCROLLED, at = 1_003, from = -1, to = -1)).exposureIndex)
        assertEquals(9L, mapper.map(event(MetadataEventKind.SCROLLED, at = 1_004, from = 9, to = 9)).exposureIndex)
    }

    @Test fun xUsesItsSeparateValidatedIndexAndLayoutContract() {
        val mapper = StructuralEventMapper(profile(feed = FeedId.X))
        mapper.map(event(packageName = FeedId.X.packageName))
        val signal = mapper.map(event(MetadataEventKind.SCROLLED, at = 1_001, from = 5, to = 9, packageName = FeedId.X.packageName))
        assertEquals(StructuralLayout.INDEXED_EXPOSURE, signal.layout)
        assertEquals(5L, signal.exposureIndex)
    }

    @Test fun knownWindowRepeatsKeepEpochButInvalidationStartsNewDomain() {
        val mapper = StructuralEventMapper(profile())
        val first = mapper.map(event())
        assertEquals(first.layoutEpoch, mapper.map(event(at = 1_001)).layoutEpoch)
        val interrupt = mapper.interrupt(FeedSurface.UNKNOWN, 1_002)
        assertTrue(interrupt.sequence > first.sequence)
        val renewed = mapper.map(event(at = 1_003))
        assertTrue(renewed.sequence > interrupt.sequence)
        assertTrue(renewed.layoutEpoch > first.layoutEpoch)
    }

    @Test fun missingInitialIndexProducesPartialCountRatherThanFabricatedZero() {
        val p = profile()
        val mapper = StructuralEventMapper(p)
        val registry = DetectorRegistry(listOf(p.approval))
        val detector = InstagramReelsDetector(registry)
        val engine = FeedSessionEngine("fixture", p.approval.identity, now, 1_000,
            registry.capability(p.approval.identity, now))
        engine.accept(detector.observe(mapper.map(event()), now))
        engine.accept(detector.observe(mapper.map(event(MetadataEventKind.SCROLLED, at = 1_100)), now))
        assertNull(engine.heartbeat(1_700).visibleExposureCount)
        assertEquals(MeasurementKind.SYNTHETIC, engine.snapshot().kind)
        assertEquals(700L, engine.snapshot().measuredDurationMs)
    }

    @Test fun externalBarRejectsNonFeedUntrustedExpiredAndUnknownSnapshots() {
        val p = profile(EvidenceSource.REAL_DEVICE)
        val snapshot = SessionSnapshot(MeasurementKind.QUALIFIED_FEED, SessionState.OBSERVING_FEED,
            18_000, 0, 4, true, null)
        for (kind in listOf(MeasurementKind.MANUAL, MeasurementKind.APP_TIME, MeasurementKind.SYNTHETIC)) {
            assertNull(MeasuredOverlayState.from(snapshot.copy(kind = kind), p, permit, now, now.plusSeconds(2)))
        }
        assertNull(MeasuredOverlayState.from(snapshot, profile(), permit, now, now.plusSeconds(2)))
        assertNull(MeasuredOverlayState.from(snapshot, p, null, now, now.plusSeconds(2)))
        assertNull(MeasuredOverlayState.from(snapshot, p, permit, now, now))
        assertNull(MeasuredOverlayState.from(snapshot.copy(state = SessionState.UNKNOWN), p, permit, now, now.plusSeconds(2)))
        val frame = requireNotNull(MeasuredOverlayState.from(snapshot.copy(countComplete = false), p, permit, now, now.plusSeconds(2)))
        assertNull(frame.exposures)
        assertEquals(18_000L, frame.durationMs)
        assertEquals(now.plusSeconds(2), frame.validUntil)
    }

    @Test fun conflictingWindowDefinitionsAndMissingEvidenceAreRejected() {
        val p = profile()
        assertThrows(IllegalArgumentException::class.java) { p.copy(excludedWindowClasses = mapOf("fixture.FeedWindow" to FeedSurface.NESTED)) }
        assertThrows(IllegalArgumentException::class.java) { p.copy(excludedWindowClasses = emptyMap()) }
        assertThrows(IllegalArgumentException::class.java) { p.copy(integrationReview = "") }
        assertThrows(IllegalArgumentException::class.java) { p.copy(appSigningSha256 = emptySet()) }
        assertThrows(IllegalArgumentException::class.java) { p.copy(maximumContextAgeMs = 60_000) }
        assertThrows(IllegalArgumentException::class.java) { p.copy(indexField = IndexField.NONE) }
    }
}
