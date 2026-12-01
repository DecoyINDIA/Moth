package com.moth.app.data

import com.moth.core.MeasurementKind
import com.moth.core.FeedId
import com.moth.core.SessionEndReason
import com.moth.core.SessionRecord
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class HistoryCodecTest {
    private val start = Instant.parse("2026-12-01T00:00:00Z")
    private fun record(id: String = "session-1") = SessionRecord(id, MeasurementKind.MANUAL, start, start.plusSeconds(30), 30_000)
    private fun observed() = record("observed").copy(kind = MeasurementKind.QUALIFIED_FEED,
        feed = FeedId.INSTAGRAM_REELS, detectorVersion = 1, endReason = SessionEndReason.PROCESS_INTERRUPTED,
        exposureCount = 3, countComplete = true)

    @Test fun roundTripPreservesProvenanceAndUsefulness() {
        val snapshot = HistorySnapshot(listOf(HistoryEntry(record(), true)), record("active"), observed())
        assertEquals(snapshot, HistoryCodec.decode(HistoryCodec.encode(snapshot)))
    }

    @Test fun migrationFromVersionOneDoesNotInventUsefulness() {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use {
            it.writeInt(0x4D4F5448); it.writeInt(1); it.writeInt(1)
            it.writeUTF("old"); it.writeUTF("MANUAL"); it.writeLong(start.toEpochMilli())
            it.writeLong(start.plusSeconds(30).toEpochMilli()); it.writeLong(30_000)
            it.writeLong(0); it.writeLong(-1); it.writeBoolean(false); it.writeUTF("")
            it.writeInt(-1); it.writeUTF("USER_FINISHED"); it.writeBoolean(false)
        }
        val loaded = HistoryCodec.decode(bytes.toByteArray())
        assertFalse(loaded.entries.single().markedUseful)
        assertEquals(MeasurementKind.MANUAL, loaded.entries.single().record.kind)
    }

    @Test fun rejectsSyntheticHistoryAndTrailingOrTruncatedBytes() {
        assertThrows(IllegalArgumentException::class.java) {
            HistoryCodec.encode(HistorySnapshot(listOf(HistoryEntry(record().copy(kind = MeasurementKind.SYNTHETIC)))))
        }
        val bytes = HistoryCodec.encode(HistorySnapshot(listOf(HistoryEntry(record()))))
        assertThrows(IllegalArgumentException::class.java) { HistoryCodec.decode(bytes + byteArrayOf(1)) }
        assertThrows(java.io.EOFException::class.java) { HistoryCodec.decode(bytes.copyOf(bytes.size - 2)) }
    }

    @Test fun rejectsDuplicateIdentifiersAndHugeEntryDeclaration() {
        assertThrows(IllegalArgumentException::class.java) {
            HistoryCodec.encode(HistorySnapshot(listOf(HistoryEntry(record()), HistoryEntry(record()))))
        }
        assertThrows(IllegalArgumentException::class.java) {
            HistoryCodec.encode(HistorySnapshot(active = record("observed"), observedActive = observed()))
        }
        val huge = ByteArrayOutputStream()
        DataOutputStream(huge).use { it.writeInt(0x4D4F5448); it.writeInt(2); it.writeInt(Int.MAX_VALUE) }
        assertThrows(IllegalArgumentException::class.java) { HistoryCodec.decode(huge.toByteArray()) }
    }

    @Test fun retentionOffDiscardsActiveAndCompletedRecords() {
        val snapshot = HistorySnapshot(listOf(HistoryEntry(record())), record("active"), observed())
        assertEquals(HistorySnapshot(), HistoryCodec.retained(snapshot, start, 0))
        assertTrue(HistoryCodec.retained(snapshot, start.plusSeconds(8 * 86_400), 7).entries.isEmpty())
        assertNull(HistoryCodec.retained(snapshot, start.plusSeconds(8 * 86_400), 7).active)
        assertNull(HistoryCodec.retained(snapshot, start.plusSeconds(8 * 86_400), 7).observedActive)
    }

    @Test fun versionTwoMigrationPreservesManualCheckpointWithoutInventingObservation() {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use {
            it.writeInt(0x4D4F5448); it.writeInt(2); it.writeInt(0)
            it.writeBoolean(true); it.writeUTF("v2-active"); it.writeUTF("MANUAL")
            it.writeLong(start.toEpochMilli()); it.writeLong(start.plusSeconds(30).toEpochMilli())
            it.writeLong(30_000); it.writeLong(0); it.writeLong(-1); it.writeBoolean(false)
            it.writeUTF(""); it.writeInt(-1); it.writeUTF("PROCESS_INTERRUPTED")
        }
        val migrated = HistoryCodec.decode(bytes.toByteArray())
        assertEquals(30_000, requireNotNull(migrated.active).measuredDurationMs)
        assertNull(migrated.observedActive)
        assertEquals(migrated, HistoryCodec.decode(HistoryCodec.encode(migrated)))
    }

    @Test fun recoveryKeepsOnlyDurableManualAndObservedIntervalsWithoutBackfilling() {
        val active = record("manual-active")
        val feed = observed()
        val recovered = HistoryCodec.recoverInterrupted(HistorySnapshot(active = active, observedActive = feed))
        assertNull(recovered.active); assertNull(recovered.observedActive)
        assertEquals(2, recovered.entries.size)
        val savedFeed = recovered.entries.single { it.record.id == feed.id }.record
        assertEquals(feed.measuredDurationMs, savedFeed.measuredDurationMs)
        assertEquals(feed.exposureCount, savedFeed.exposureCount)
        assertEquals(feed.endedAt, savedFeed.endedAt)
        assertTrue(recovered.entries.all { it.record.endReason == SessionEndReason.PROCESS_INTERRUPTED })
        assertEquals(recovered, HistoryCodec.recoverInterrupted(recovered))
    }

    @Test fun observedCheckpointCannotContainManualOrSyntheticData() {
        assertThrows(IllegalArgumentException::class.java) { HistoryCodec.encode(HistorySnapshot(observedActive = record())) }
        assertThrows(IllegalArgumentException::class.java) {
            HistoryCodec.encode(HistorySnapshot(observedActive = observed().copy(kind = MeasurementKind.SYNTHETIC)))
        }
    }
}
