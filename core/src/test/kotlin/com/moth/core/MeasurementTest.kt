package com.moth.core

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeasurementTest {
    private val now = Instant.parse("2026-12-01T10:00:00Z")
    private val identity = DetectorIdentity(FeedId.INSTAGRAM_REELS, "com.instagram.android", 101, 1, 36)
    private val approval = DetectorApproval(identity, "synthetic-fixture-only", EvidenceSource.SYNTHETIC_FIXTURE,
        now.minusSeconds(60), now.plusSeconds(7200), CountSignalKind.SINGLE_PAGE_INDEX)
    private val registry = DetectorRegistry(listOf(approval))
    private val detector = InstagramReelsDetector(registry)

    private fun signal(ms: Long, seq: Long, index: Long? = 0, surface: FeedSurface = FeedSurface.FEED,
        epoch: Long = 0, layout: StructuralLayout = StructuralLayout.PAGED_FEED): FeedObservation = detector.observe(
        StructuralSignal(identity, ms, seq, surface, layout, index, epoch), now,
    )

    private fun engine(): FeedSessionEngine = FeedSessionEngine("fixture", identity, now, 0, registry.capability(identity, now))

    @Test fun `default registries never advertise real support`() {
        assertEquals(CapabilityStatus.UNVERIFIED, DetectorRegistry().capability(identity, now).status)
        assertEquals(FeedSurface.UNKNOWN, InstagramReelsDetector().observe(
            StructuralSignal(identity, 0, 0, FeedSurface.FEED, StructuralLayout.PAGED_FEED, 0), now,
        ).surface)
    }

    @Test fun `approval matches exact version detector Android version and package`() {
        for (changed in listOf(identity.copy(appVersion = 102), identity.copy(detectorVersion = 2),
            identity.copy(androidApi = 37), identity.copy(packageName = "other.app"), identity.copy(deviceProfile = "different-device"))) {
            assertFalse(registry.capability(changed, now).canMeasureFeed)
        }
        assertEquals(CapabilityStatus.EXPIRED, registry.capability(identity, approval.expiresAt).status)
        assertEquals(CapabilityStatus.EXPIRED, registry.capability(identity, approval.validFrom.minusMillis(1)).status)
        assertEquals(CapabilityStatus.DISABLED, DetectorRegistry(listOf(approval.copy(disabled = true))).capability(identity, now).status)
    }

    @Test fun `real approval requires an explicit device profile`() {
        assertFailsWith<IllegalArgumentException> { approval.copy(source = EvidenceSource.REAL_DEVICE) }
        assertEquals(EvidenceSource.REAL_DEVICE, approval.copy(source = EvidenceSource.REAL_DEVICE,
            identity = identity.copy(deviceProfile = "fixture-device-only")).source)
    }

    @Test fun `approval expires during stationary dwell without waiting for another feed event`() {
        val shortApproval = approval.copy(expiresAt = now.plusSeconds(2))
        val shortRegistry = DetectorRegistry(listOf(shortApproval))
        val engine = FeedSessionEngine("expires", identity, now, 0, shortRegistry.capability(identity, now))
        engine.accept(InstagramReelsDetector(shortRegistry).observe(
            StructuralSignal(identity, 0, 1, FeedSurface.FEED, StructuralLayout.PAGED_FEED, 0), now))
        val record = engine.finish(5000)
        assertEquals(2000L, record.measuredDurationMs)
        assertEquals(now.plusSeconds(2), record.endedAt)
        assertEquals(SessionEndReason.COMPATIBILITY_CHANGED, record.endReason)
    }

    @Test fun `synthetic evidence remains synthetic in records`() {
        val engine = engine()
        engine.accept(signal(0, 1))
        val record = engine.finish(1000)
        assertEquals(MeasurementKind.SYNTHETIC, record.kind)
        assertFalse(record.comparisonCandidate)
        assertEquals(0L, record.qualifiedFeedDurationMs)
    }

    @Test fun `first exposure requires minimum dwell and duplicate events do not recount`() {
        val engine = engine()
        engine.accept(signal(0, 1))
        assertEquals(0L, engine.heartbeat(499).verifiedExposureCount)
        assertEquals(1L, engine.heartbeat(500).verifiedExposureCount)
        engine.accept(signal(600, 1))
        engine.accept(signal(700, 2))
        assertEquals(1L, engine.heartbeat(1200).verifiedExposureCount)
    }

    @Test fun `reverse scrolling and revisits are exposures without unique content identity`() {
        val engine = engine()
        engine.accept(signal(0, 1, 0))
        engine.accept(signal(600, 2, 1))
        engine.accept(signal(1200, 3, 0))
        val end = engine.finish(1800)
        assertEquals(3L, end.visibleExposureCount)
        assertEquals(1800L, end.measuredDurationMs)
    }

    @Test fun `rapid flick and skipped indices do not invent unseen items`() {
        val engine = engine()
        engine.accept(signal(0, 1, 0))
        engine.accept(signal(100, 2, 1))
        engine.accept(signal(200, 3, 100))
        assertEquals(1L, engine.finish(800).visibleExposureCount)
    }

    @Test fun `stationary video time is counted without repeated exposure increments`() {
        val engine = engine()
        engine.accept(signal(0, 1, 8))
        val result = engine.finish(1_200_000)
        assertEquals(1_200_000L, result.measuredDurationMs)
        assertEquals(1L, result.visibleExposureCount)
    }

    @Test fun `comments pause feed time and returning to same exposure does not recount`() {
        val engine = engine()
        engine.accept(signal(0, 1, 0))
        engine.accept(signal(1000, 2, surface = FeedSurface.COMMENTS))
        engine.accept(signal(6000, 3, 0))
        val result = engine.finish(7000)
        assertEquals(2000L, result.measuredDurationMs)
        assertEquals(1L, result.visibleExposureCount)
    }

    @Test fun `user pause remains paused through feed events until explicit resume and a new signal`() {
        val engine = engine()
        engine.accept(signal(0, 1, 0))
        engine.pause(1000)
        engine.accept(signal(2000, 2, 1))
        assertEquals(SessionState.PAUSED, engine.heartbeat(3000).state)
        assertEquals(1000L, engine.snapshot().measuredDurationMs)
        engine.resume(3000)
        engine.accept(signal(4000, 3, 1))
        val record = engine.finish(5000)
        assertEquals(2000L, record.measuredDurationMs)
        assertEquals(2L, record.visibleExposureCount)
    }

    @Test fun `unknown intervals do not become feed time and partial count is hidden`() {
        val engine = engine()
        engine.accept(signal(0, 1, 0))
        engine.accept(signal(1000, 2, surface = FeedSurface.UNKNOWN))
        engine.accept(signal(6000, 3, 1))
        val result = engine.finish(7000)
        assertEquals(2000L, result.measuredDurationMs)
        assertEquals(5000L, result.unknownDurationMs)
        assertFalse(result.countComplete)
        assertNull(result.visibleExposureCount)
        assertEquals(2L, result.exposureCount)
    }

    @Test fun `missing index and unknown layout fail closed`() {
        val engine = engine()
        engine.accept(signal(0, 1, null))
        assertNull(engine.finish(1000).visibleExposureCount)
        assertEquals(FeedSurface.UNKNOWN, signal(0, 2, layout = StructuralLayout.UNKNOWN).surface)
    }

    @Test fun `index domain reset invalidates complete count`() {
        val engine = engine()
        engine.accept(signal(0, 1, 0))
        engine.accept(signal(1000, 2, 0, epoch = 1))
        assertNull(engine.finish(2000).visibleExposureCount)
    }

    @Test fun `screen lock revocation and app switch close at known boundary`() {
        val cases = mapOf(FeedSurface.SCREEN_OFF to SessionEndReason.SCREEN_OFF,
            FeedSurface.LOCKED to SessionEndReason.LOCKED,
            FeedSurface.PERMISSION_REVOKED to SessionEndReason.PERMISSION_REVOKED,
            FeedSurface.OTHER_APP to SessionEndReason.APP_SWITCH)
        for ((surface, reason) in cases) {
            val engine = engine()
            engine.accept(signal(0, 1))
            engine.accept(signal(1000, 2, surface = surface))
            val result = engine.finish(60_000)
            assertEquals(1000L, result.measuredDurationMs)
            assertEquals(reason, result.endReason)
        }
    }

    @Test fun `unexpected version stops counting and checkpoint never backfills a restart`() {
        val engine = engine()
        engine.accept(signal(0, 1))
        engine.heartbeat(1000)
        val checkpoint = engine.checkpoint()
        assertEquals(SessionEndReason.PROCESS_INTERRUPTED, checkpoint.endReason)
        assertEquals(1000L, checkpoint.measuredDurationMs)
        val changed = StructuralSignal(identity.copy(appVersion = 102), 2000, 2, FeedSurface.FEED, StructuralLayout.PAGED_FEED, 1)
        engine.accept(detector.observe(changed, now))
        assertEquals(SessionEndReason.COMPATIBILITY_CHANGED, engine.finish(50_000).endReason)
        assertEquals(2000L, engine.snapshot().measuredDurationMs)
        assertEquals(1000L, checkpoint.measuredDurationMs)
    }

    @Test fun `monotonic reset ends session without subtracting or adding a gap`() {
        val engine = engine()
        engine.accept(signal(0, 1))
        engine.heartbeat(1000)
        engine.accept(signal(500, 2))
        assertEquals(SessionEndReason.CLOCK_RESET, engine.snapshot().endReason)
        assertEquals(1000L, engine.finish(5000).measuredDurationMs)
    }

    @Test fun `X is separate and never uses a pager assumption`() {
        val xIdentity = DetectorIdentity(FeedId.X, "com.twitter.android", 200, 1, 36)
        assertFailsWith<IllegalArgumentException> { approval.copy(identity = xIdentity) }
        val xApproval = approval.copy(identity = xIdentity, countSignal = CountSignalKind.NONE)
        val xDetector = XFeedDetector(DetectorRegistry(listOf(xApproval)))
        val event = xDetector.observe(StructuralSignal(xIdentity, 0, 1, FeedSurface.FEED,
            StructuralLayout.VARIABLE_HEIGHT_FEED, 40), now)
        assertEquals(CapabilityStatus.FEED_TIME_ONLY, event.capability.status)
        assertNull(event.exposureIndex)
        assertTrue(event.capability.canMeasureFeed)
    }

    @Test fun `manual stopwatch excludes paused time and never supplies a count`() {
        val timer = ManualSessionTimer("manual", now, 0)
        assertEquals(1000L, timer.pause(1000))
        timer.resume(5000)
        val result = timer.finish(6000)
        assertEquals(2000L, result.measuredDurationMs)
        assertEquals(MeasurementKind.MANUAL, result.kind)
        assertNull(result.visibleExposureCount)
        assertFalse(result.comparisonCandidate)
    }
}
