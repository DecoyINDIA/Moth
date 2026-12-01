package com.moth.app.network

import com.moth.app.ui.LabStatus
import com.moth.app.ui.MothComparisonUi

/** A display snapshot never owns the user's current fixture input. */
internal fun MothComparisonUi.acceptLabSnapshot(snapshot: MothComparisonUi, elapsedNowMs: Long): MothComparisonUi {
    val merged = snapshot.copy(labOwnMinutes = labOwnMinutes)
    val deadline = merged.labExpiresAtElapsedMs
    return if (merged.labStatus == LabStatus.READY && (deadline == null || elapsedNowMs >= deadline)) {
        merged.withoutLabSnapshot(LabStatus.STALE)
    } else merged
}

/** Remove the value and its provenance together before any asynchronous cleanup. */
internal fun MothComparisonUi.withoutLabSnapshot(status: LabStatus): MothComparisonUi = copy(
    labStatus = status,
    labBandLower = null,
    labBandUpper = null,
    labUpdatedEpochMillis = null,
    labCutoffMinutes = null,
    labExpiresAtElapsedMs = null,
)
