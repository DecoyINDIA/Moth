package com.moth.app.network

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moth.app.BuildConfig
import com.moth.app.ui.CityChoice
import com.moth.app.ui.LabScenario
import com.moth.app.ui.LabStatus
import com.moth.app.ui.MothComparisonUi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Real Android HTTP/JSON/clock integration with the loopback-only synthetic service. */
@RunWith(AndroidJUnit4::class)
class ComparisonLabInstrumentedTest {
    @Before fun requireLabVariant() {
        assertTrue("This source set must run only in the synthetic lab flavor", BuildConfig.SYNTHETIC_LAB)
    }

    @Test fun liveUpdatesUseTheMatchingCutoffAndDeleteTheirFixture() = runBlocking {
        withFixture(LabScenario.LIVE) { client, states ->
            val first = await(states) { it.labStatus == LabStatus.READY && it.labCutoffMinutes == 18 }
            assertAvailable(first)
            client.setDesiredMinutes(24)
            val updated = await(states) { it.labStatus == LabStatus.READY && it.labCutoffMinutes == 24 }
            assertAvailable(updated)
            assertEquals(24, updated.labOwnMinutes)
            assertTrue(requireNotNull(updated.labUpdatedEpochMillis) > requireNotNull(first.labUpdatedEpochMillis))
            // withFixture cancels the live request loop and requires successful HTTP deletion.
        }
    }

    @Test fun sparseCohortNeverDisplaysAComparisonBand() = runBlocking {
        withFixture(LabScenario.SPARSE) { _, states ->
            val sparse = await(states) { it.labStatus == LabStatus.SPARSE }
            assertNull(sparse.labBandLower)
            assertNull(sparse.labBandUpper)
            assertNull(sparse.labCutoffMinutes)
        }
    }

    @Test fun anActuallyExpiredSnapshotLosesItsBand() = runBlocking {
        withFixture(LabScenario.STALE) { _, states ->
            val ready = await(states) { it.labStatus == LabStatus.READY }
            assertAvailable(ready)
            val deadline = requireNotNull(ready.labExpiresAtElapsedMs)
            val stale = await(states) { it.labStatus == LabStatus.STALE }
            assertTrue("Expiry must use the Android elapsed clock", SystemClock.elapsedRealtime() >= deadline)
            assertNull(stale.labBandLower)
            assertNull(stale.labBandUpper)
            assertNull(stale.labCutoffMinutes)
        }
    }

    private fun assertAvailable(value: MothComparisonUi) {
        assertEquals(LabStatus.READY, value.labStatus)
        assertNotNull(value.labBandLower)
        assertNotNull(value.labBandUpper)
        assertTrue(requireNotNull(value.labBandLower) in 0..100)
        assertTrue(requireNotNull(value.labBandUpper) in 0..100)
        assertTrue(requireNotNull(value.labBandLower) <= requireNotNull(value.labBandUpper))
        assertTrue(requireNotNull(value.labExpiresAtElapsedMs) > SystemClock.elapsedRealtime())
    }

    private suspend fun await(
        states: ReceiveChannel<MothComparisonUi>,
        predicate: (MothComparisonUi) -> Boolean,
    ): MothComparisonUi = withTimeout(30_000) {
        states.receiveAsFlow().first { value ->
            assertFalse("Synthetic transport failed: ${value.labStatus}",
                value.labStatus in setOf(LabStatus.ERROR, LabStatus.OFFLINE))
            predicate(value)
        }
    }

    private suspend fun withFixture(
        scenario: LabScenario,
        check: suspend (ComparisonLabClient, ReceiveChannel<MothComparisonUi>) -> Unit,
    ) = coroutineScope {
        val client = ComparisonLabClient()
        val states = Channel<MothComparisonUi>(Channel.BUFFERED)
        val job = launch {
            client.run(MothComparisonUi(city = CityChoice.BHUBANESWAR, labAvailable = true,
                labOwnMinutes = 18, labScenario = scenario)) { states.send(it) }
        }
        try {
            check(client, states)
        } finally {
            withContext(NonCancellable) {
                withTimeout(7_000) {
                    job.cancel()
                    client.cancelConnection()
                    job.join()
                    assertTrue("The generated fixture must be deleted by the service", client.close())
                    assertTrue("Repeated scoped client cleanup must be harmless", client.close())
                    states.close()
                }
            }
        }
    }
}
