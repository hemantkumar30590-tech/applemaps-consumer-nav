package com.example.applemaps.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsStoreTest {
    @Test
    fun `defaults are apple-like`() {
        val s = AppSettings()
        assertEquals("Standard", s.mapStyle)
        assertEquals(ThemeMode.SYSTEM, s.theme)
        assertFalse(s.traffic)
        assertTrue(s.buildings3D)
        assertTrue(s.voiceGuidance)
    }

    @Test
    fun `map round trips every field`() {
        val s = AppSettings("Hybrid", ThemeMode.DARK, true, false, false)
        assertEquals(s, AppSettings.fromPrefs(s.toPrefsMap()))
    }
}
