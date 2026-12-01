package com.moth.app.data

import com.moth.core.FeedId
import com.moth.core.MeasurementKind
import com.moth.core.SessionEndReason
import com.moth.core.SessionRecord
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.time.Instant

data class HistoryEntry(val record: SessionRecord, val markedUseful: Boolean = false)
data class HistorySnapshot(
    val entries: List<HistoryEntry> = emptyList(),
    val active: SessionRecord? = null,
    val observedActive: SessionRecord? = null,
)

/** Bounded aggregate format: v1 lacks usefulness; v2 lacks the separate observed checkpoint. */
object HistoryCodec {
    const val MAX_ENTRIES = 10_000
    const val MAX_BYTES = 4 * 1024 * 1024
    private const val MAGIC = 0x4D4F5448
    private const val VERSION = 3

    fun encode(value: HistorySnapshot): ByteArray {
        require(value.entries.size <= MAX_ENTRIES)
        validateIdentifiers(value)
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(MAGIC)
            out.writeInt(VERSION)
            out.writeInt(value.entries.size)
            value.entries.forEach { entry -> out.record(entry.record); out.writeBoolean(entry.markedUseful) }
            out.writeBoolean(value.active != null)
            value.active?.let { out.record(it) }
            out.writeBoolean(value.observedActive != null)
            value.observedActive?.let { out.record(it) }
        }
        return bytes.toByteArray().also { require(it.size <= MAX_BYTES) }
    }

    fun decode(bytes: ByteArray): HistorySnapshot {
        require(bytes.size <= MAX_BYTES)
        return DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            require(input.readInt() == MAGIC) { "Unsupported history file" }
            val version = input.readInt()
            require(version in 1..VERSION) { "Unsupported history version" }
            val count = input.readInt()
            require(count in 0..MAX_ENTRIES)
            val entries = List(count) { HistoryEntry(input.record(), if (version >= 2) input.readBoolean() else false) }
            val active = if (input.readBoolean()) input.record() else null
            val observed = if (version >= 3 && input.readBoolean()) input.record() else null
            require(input.available() == 0) { "Unexpected trailing history data" }
            HistorySnapshot(entries, active, observed).also(::validateIdentifiers)
        }
    }

    private fun validateIdentifiers(value: HistorySnapshot) {
        val records = value.entries.map { it.record } + listOfNotNull(value.active, value.observedActive)
        require(records.map { it.id }.toSet().size == records.size)
        require(value.observedActive == null || value.observedActive.kind == MeasurementKind.QUALIFIED_FEED)
    }

    /** Only the last durable interval survives a restart; no missing time or items are inferred. */
    fun recoverInterrupted(snapshot: HistorySnapshot): HistorySnapshot {
        validateIdentifiers(snapshot)
        val recovered = listOfNotNull(snapshot.active, snapshot.observedActive).map {
            HistoryEntry(it.copy(endReason = SessionEndReason.PROCESS_INTERRUPTED))
        }
        return HistorySnapshot((snapshot.entries + recovered).takeLast(MAX_ENTRIES))
    }

    private fun DataOutputStream.record(r: SessionRecord) {
        require(r.id.length in 1..64)
        require(r.kind != MeasurementKind.SYNTHETIC) { "Synthetic fixtures cannot enter personal history" }
        writeUTF(r.id)
        writeUTF(r.kind.name)
        writeLong(r.startedAt.toEpochMilli())
        writeLong(r.endedAt.toEpochMilli())
        writeLong(r.measuredDurationMs)
        writeLong(r.unknownDurationMs)
        writeLong(r.exposureCount ?: -1)
        writeBoolean(r.countComplete)
        writeUTF(r.feed?.name ?: "")
        writeInt(r.detectorVersion ?: -1)
        writeUTF(r.endReason.name)
    }

    private fun DataInputStream.record(): SessionRecord {
        val id = readUTF().also { require(it.length in 1..64) }
        val kind = MeasurementKind.valueOf(readUTF())
        require(kind != MeasurementKind.SYNTHETIC)
        val start = Instant.ofEpochMilli(readLong())
        val end = Instant.ofEpochMilli(readLong())
        val duration = readLong()
        val unknown = readLong()
        val count = readLong().also { require(it >= -1) }.takeIf { it >= 0 }
        val complete = readBoolean()
        val feed = readUTF().takeIf(String::isNotEmpty)?.let(FeedId::valueOf)
        val detector = readInt().also { require(it >= -1) }.takeIf { it >= 0 }
        val reason = SessionEndReason.valueOf(readUTF())
        return SessionRecord(id, kind, start, end, duration, unknown, count, complete, feed, detector, reason)
    }

    fun retained(snapshot: HistorySnapshot, now: Instant, days: Int): HistorySnapshot {
        require(days in setOf(0, 7, 14, 30))
        if (days == 0) return HistorySnapshot()
        val cutoff = now.minusSeconds(days * 86_400L)
        return snapshot.copy(entries = snapshot.entries.filter { it.record.endedAt >= cutoff }
            .takeLast(MAX_ENTRIES), active = snapshot.active?.takeIf { it.endedAt >= cutoff },
            observedActive = snapshot.observedActive?.takeIf { it.endedAt >= cutoff })
    }
}

