package com.cs407.studytrace.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.cs407.studytrace.Helpers.ThemeMode
import com.cs407.studytrace.Helpers.parseThemeMode
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * The app's Appearance setting (System default, Light or Dark).
 *
 * It is a setting for this phone rather than for one account, so it is kept in SharedPreferences
 * and stays the same after signing out or switching accounts.
 */
class ThemeRepository(private val prefs: SharedPreferences) {

    /** The saved setting, or System default if nothing has been chosen yet. */
    fun currentThemeMode(): ThemeMode = parseThemeMode(prefs.getString(KEY_THEME_MODE, null))

    /** Emits the setting now and again every time it changes, so the whole app switches at once. */
    fun observeThemeMode(): Flow<ThemeMode> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            // key is null when the whole file is cleared
            if (key == null || key == KEY_THEME_MODE) trySend(currentThemeMode())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(currentThemeMode())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /** Saves the new setting on the phone. */
    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"

        // Builds the repository with its own SharedPreferences file
        fun create(context: Context): ThemeRepository =
            ThemeRepository(context.applicationContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE))
    }
}
