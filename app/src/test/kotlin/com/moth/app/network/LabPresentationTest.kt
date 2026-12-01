package com.moth.app.network

import com.moth.app.ui.LabStatus
import com.moth.app.ui.MothComparisonUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LabPresentationTest {
    private val snapshot = MothComparisonUi(labAvailable = true, labStatus = LabStatus.READY,
        labOwnMinutes = 18, labCutoffMinutes = 18, labBandLower = 30, labBandUpper = 40,
        labUpdatedEpochMillis = 1_000, labExpiresAtElapsedMs = 5_000)

    @Test fun `queued response preserves a more recent user input and the distinct cutoff receipt`() {
        val accepted = snapshot.copy(labOwnMinutes = 24).acceptLabSnapshot(snapshot, 4_999)
        assertEquals(24, accepted.labOwnMinutes)
        assertEquals(18, accepted.labCutoffMinutes)
        assertEquals(LabStatus.READY, accepted.labStatus)
    }

    @Test fun `a response already expired in the command queue never becomes ready`() {
        val accepted = snapshot.acceptLabSnapshot(snapshot, 5_000)
        assertEquals(LabStatus.STALE, accepted.labStatus)
        assertNull(accepted.labBandLower)
        assertNull(accepted.labCutoffMinutes)
        assertNull(accepted.labExpiresAtElapsedMs)
    }

    @Test fun `missing freshness evidence fails closed even if response says ready`() {
        val accepted = snapshot.acceptLabSnapshot(snapshot.copy(labExpiresAtElapsedMs = null), 1)
        assertEquals(LabStatus.STALE, accepted.labStatus)
        assertNull(accepted.labBandUpper)
    }

    @Test fun `stop removes the whole snapshot while keeping the selected fixture input`() {
        val stopped = snapshot.withoutLabSnapshot(LabStatus.IDLE)
        assertEquals(18, stopped.labOwnMinutes)
        assertEquals(LabStatus.IDLE, stopped.labStatus)
        assertNull(stopped.labBandLower)
        assertNull(stopped.labBandUpper)
        assertNull(stopped.labUpdatedEpochMillis)
        assertNull(stopped.labCutoffMinutes)
        assertNull(stopped.labExpiresAtElapsedMs)
    }
}
