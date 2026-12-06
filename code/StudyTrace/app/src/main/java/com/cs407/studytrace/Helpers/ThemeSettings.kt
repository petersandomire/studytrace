package com.cs407.studytrace.Helpers

/** The Appearance setting on the Profile tab (T-39). */
enum class ThemeMode { System, Light, Dark }

/** Turns a saved value back into a ThemeMode. Anything missing or unknown follows the phone. */
fun parseThemeMode(saved: String?): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.System

/** Whether the app should use its dark colors for this setting. */
fun useDarkTheme(mode: ThemeMode, systemInDarkTheme: Boolean): Boolean = when (mode) {
    ThemeMode.System -> systemInDarkTheme
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}
