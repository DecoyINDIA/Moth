package com.moth.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgeBandMappingTest {
    @Test
    fun allUiAgeStatesMapExhaustivelyToCore() {
        val expected = mapOf(
            AgeBand.UNKNOWN to com.moth.core.AgeBand.UNKNOWN,
            AgeBand.UNDER_13 to com.moth.core.AgeBand.UNDER_13,
            // A 13+ confirmation carries no band: no band-specific approval can apply.
            AgeBand.AGE_13_PLUS to com.moth.core.AgeBand.UNKNOWN,
        )
        assertEquals(AgeBand.entries.size, expected.size)
        AgeBand.entries.forEach { band -> assertEquals(expected[band], band.toCore()) }
    }

    @Test
    fun storedValuesFromEarlierBuildsMigrate() {
        assertEquals(AgeBand.UNKNOWN, AgeBand.fromStored("UNKNOWN"))
        assertEquals(AgeBand.UNDER_13, AgeBand.fromStored("UNDER_13"))
        assertEquals(AgeBand.AGE_13_PLUS, AgeBand.fromStored("AGE_13_PLUS"))
        listOf("TEEN_13_15", "TEEN_16_17", "ADULT_18_24", "ADULT_25_PLUS").forEach {
            assertEquals(AgeBand.AGE_13_PLUS, AgeBand.fromStored(it))
        }
        assertNull(AgeBand.fromStored("ADULT"))
        assertNull(AgeBand.fromStored(""))
    }

    @Test
    fun comparisonCityComesOnlyFromKnownTimeZones() {
        assertEquals(CityChoice.BHUBANESWAR, CityChoice.fromZone("Asia/Kolkata"))
        assertEquals(CityChoice.BHUBANESWAR, CityChoice.fromZone("Asia/Calcutta"))
        assertEquals(CityChoice.LONDON, CityChoice.fromZone("Europe/London"))
        assertEquals(CityChoice.NEW_YORK, CityChoice.fromZone("America/New_York"))
        assertNull(CityChoice.fromZone("Europe/Berlin"))
        assertNull(CityChoice.fromZone("UTC"))
        CityChoice.entries.forEach { assertEquals(it, CityChoice.fromZone(it.zone)) }
        // Every comparison zone is a real zone id.
        CityChoice.entries.forEach { java.time.ZoneId.of(it.zone) }
    }
}
