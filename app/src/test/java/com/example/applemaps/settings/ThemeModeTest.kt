package com.example.applemaps.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun `dark overrides system`() {
        assertEquals(true, ThemeMode.DARK.resolve(systemDark = false))
        assertEquals(false, ThemeMode.LIGHT.resolve(systemDark = true))
        assertEquals(true, ThemeMode.SYSTEM.resolve(systemDark = true))
    }
}
