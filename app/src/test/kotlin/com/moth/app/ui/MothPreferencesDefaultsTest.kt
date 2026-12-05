package com.moth.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MothPreferencesDefaultsTest {
    @Test
    fun freshInstallDefaultsToLightTheme() {
        assertEquals(MothTheme.LIGHT, MothPreferencesUi().theme)
        assertEquals(MothTheme.LIGHT, MothUiState().preferences.theme)
    }
}
