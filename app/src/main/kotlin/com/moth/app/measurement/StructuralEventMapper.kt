package com.moth.app.measurement

import com.moth.core.CountSignalKind
import com.moth.core.FeedSurface
import com.moth.core.StructuralLayout
import com.moth.core.StructuralSignal

enum class MetadataEventKind { WINDOW_STATE, SCROLLED, WINDOWS_CHANGED }

/** Bounded ephemeral metadata only. Never store or log this object. */
data class StructuralEventMetadata(
    val kind: MetadataEventKind,
    val packageName: String?,
    val className: String?,
    val windowId: Int,
    val fromIndex: Int?,
    val toIndex: Int?,
    val eventUptimeMs: Long,
    val receivedUptimeMs: Long,
) {
    init {
        require(packageName == null || packageName.length in 1..256)
        require(className == null || className.length in 1..256)
        require(eventUptimeMs >= 0 && receivedUptimeMs >= 0)
    }
}

/** A scroll event never establishes a feed window on its own. Unknown transitions clear trust. */
class StructuralEventMapper(private val profile: StructuralProfile) {
    private var trustedWindow: Int? = null
    private var epoch = 0L
    private var sequence = 0L
    private var lastReceipt = -1L

    fun map(metadata: StructuralEventMetadata): StructuralSignal {
        val surface = classify(metadata)
        val index = if (surface == FeedSurface.FEED && metadata.kind == MetadataEventKind.SCROLLED) {
            val candidate = when (profile.indexField) {
                IndexField.NONE -> null
                IndexField.FROM_INDEX -> metadata.fromIndex
                IndexField.TO_INDEX -> metadata.toIndex
            }
            if (profile.approval.countSignal == CountSignalKind.SINGLE_PAGE_INDEX &&
                (metadata.fromIndex == null || metadata.fromIndex != metadata.toIndex)) null
            else candidate?.takeIf { it >= 0 }?.toLong()
        } else null
        return StructuralSignal(profile.approval.identity, metadata.receivedUptimeMs, sequence++, surface,
            if (surface == FeedSurface.FEED) profile.layout else StructuralLayout.UNKNOWN, index, epoch)
    }

    private fun classify(m: StructuralEventMetadata): FeedSurface {
        val previousReceipt = lastReceipt
        lastReceipt = m.receivedUptimeMs
        if (m.receivedUptimeMs < previousReceipt || m.eventUptimeMs > m.receivedUptimeMs ||
            m.receivedUptimeMs - m.eventUptimeMs > profile.maximumEventDelayMs || m.windowId < 0) {
            trustedWindow = null; return FeedSurface.UNKNOWN
        }
        if (m.packageName != profile.approval.identity.packageName) {
            trustedWindow = null; return if (m.packageName == null) FeedSurface.UNKNOWN else FeedSurface.OTHER_APP
        }
        if (m.kind == MetadataEventKind.WINDOWS_CHANGED) {
            trustedWindow = null; return FeedSurface.UNKNOWN
        }
        if (m.className in profile.excludedWindowClasses) {
            trustedWindow = null; return profile.excludedWindowClasses.getValue(requireNotNull(m.className))
        }
        if (m.kind == MetadataEventKind.WINDOW_STATE && m.className in profile.feedWindowClasses) {
            if (trustedWindow != m.windowId) { trustedWindow = m.windowId; epoch++ }
            return FeedSurface.FEED
        }
        if (m.kind == MetadataEventKind.SCROLLED && trustedWindow == m.windowId && m.className in profile.feedScrollClasses) {
            return FeedSurface.FEED
        }
        trustedWindow = null
        return FeedSurface.UNKNOWN
    }

    fun invalidate() { trustedWindow = null }

    fun interrupt(surface: FeedSurface, uptimeMs: Long): StructuralSignal {
        require(surface != FeedSurface.FEED)
        trustedWindow = null
        return StructuralSignal(profile.approval.identity, uptimeMs, sequence++, surface,
            StructuralLayout.UNKNOWN, null, epoch)
    }
}
