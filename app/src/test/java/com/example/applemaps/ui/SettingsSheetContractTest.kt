package com.example.applemaps.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSheetContractTest {
    @Test
    fun `map styles match controller values`() {
        assertEquals(listOf("Standard", "Transit", "Satellite", "Hybrid"), SETTINGS_MAP_STYLES)
    }

    @Test
    fun `theme modes are system light dark`() {
        assertEquals(listOf("System", "Light", "Dark"), SETTINGS_THEME_LABELS)
    }
}
