package com.moth.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AgeBandMappingTest {
    @Test
    fun allUiAgeBandsMapExhaustivelyToCore() {
        val expected = mapOf(
            AgeBand.UNKNOWN to com.moth.core.AgeBand.UNKNOWN,
            AgeBand.UNDER_13 to com.moth.core.AgeBand.UNDER_13,
            AgeBand.TEEN_13_15 to com.moth.core.AgeBand.AGE_13_15,
            AgeBand.TEEN_16_17 to com.moth.core.AgeBand.AGE_16_17,
            AgeBand.ADULT_18_24 to com.moth.core.AgeBand.AGE_18_24,
            AgeBand.ADULT_25_PLUS to com.moth.core.AgeBand.AGE_25_PLUS,
        )
        assertEquals(AgeBand.entries.size, expected.size)
        AgeBand.entries.forEach { band ->
            assertEquals(expected[band], band.toCore())
        }
    }
}
