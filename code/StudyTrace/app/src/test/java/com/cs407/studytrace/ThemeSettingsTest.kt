package com.cs407.studytrace

import com.cs407.studytrace.Helpers.ThemeMode
import com.cs407.studytrace.Helpers.parseThemeMode
import com.cs407.studytrace.Helpers.useDarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for the Appearance setting in ThemeSettings.kt (T-39). */
class ThemeSettingsTest {

    @Test
    fun parseThemeMode_readsEverySavedValue() {
        ThemeMode.entries.forEach { mode -> assertEquals(mode, parseThemeMode(mode.name)) }
    }

    @Test
    fun parseThemeMode_nothingSaved_followsThePhone() {
        assertEquals(ThemeMode.System, parseThemeMode(null))
    }

    @Test
    fun parseThemeMode_unknownValue_followsThePhone() {
        assertEquals(ThemeMode.System, parseThemeMode("night"))
        assertEquals(ThemeMode.System, parseThemeMode(""))
    }

    @Test
    fun useDarkTheme_systemDefault_matchesThePhone() {
        assertTrue(useDarkTheme(ThemeMode.System, systemInDarkTheme = true))
        assertFalse(useDarkTheme(ThemeMode.System, systemInDarkTheme = false))
    }

    @Test
    fun useDarkTheme_light_ignoresThePhone() {
        assertFalse(useDarkTheme(ThemeMode.Light, systemInDarkTheme = true))
        assertFalse(useDarkTheme(ThemeMode.Light, systemInDarkTheme = false))
    }

    @Test
    fun useDarkTheme_dark_ignoresThePhone() {
        assertTrue(useDarkTheme(ThemeMode.Dark, systemInDarkTheme = true))
        assertTrue(useDarkTheme(ThemeMode.Dark, systemInDarkTheme = false))
    }
}
