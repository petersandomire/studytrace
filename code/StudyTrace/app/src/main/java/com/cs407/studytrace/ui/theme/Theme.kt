package com.cs407.studytrace.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Cyan and yellow color schemes (T-40). Backgrounds stay neutral; cyan, yellow and mint are used for
// buttons, selected items, progress and other accents.
private val DarkColorScheme = darkColorScheme(
    primary = Cyan80,
    onPrimary = Cyan20,
    primaryContainer = Cyan30,
    onPrimaryContainer = Cyan90,
    inversePrimary = Cyan40,
    secondary = Yellow80,
    onSecondary = Yellow20,
    secondaryContainer = Yellow30,
    onSecondaryContainer = Yellow90,
    tertiary = Mint80,
    onTertiary = Mint20,
    tertiaryContainer = Mint30,
    onTertiaryContainer = Mint90,
    background = Neutral6,
    onBackground = Neutral90,
    surface = Neutral6,
    onSurface = Neutral90,
    surfaceVariant = NeutralVariant30,
    onSurfaceVariant = NeutralVariant80,
    inverseSurface = Neutral90,
    inverseOnSurface = Neutral20,
    outline = NeutralVariant60,
    outlineVariant = NeutralVariant30,
    surfaceDim = Neutral6,
    surfaceBright = Neutral24,
    surfaceContainerLowest = Neutral4,
    surfaceContainerLow = Neutral10,
    surfaceContainer = Neutral12,
    surfaceContainerHigh = Neutral17,
    surfaceContainerHighest = Neutral22,
)

private val LightColorScheme = lightColorScheme(
    primary = Cyan40,
    onPrimary = Neutral100,
    primaryContainer = Cyan90,
    onPrimaryContainer = Cyan10,
    inversePrimary = Cyan80,
    secondary = Yellow40,
    onSecondary = Neutral100,
    secondaryContainer = Yellow90,
    onSecondaryContainer = Yellow10,
    tertiary = Mint40,
    onTertiary = Neutral100,
    tertiaryContainer = Mint90,
    onTertiaryContainer = Mint10,
    background = Neutral98,
    onBackground = Neutral10,
    surface = Neutral98,
    onSurface = Neutral10,
    surfaceVariant = NeutralVariant90,
    onSurfaceVariant = NeutralVariant30,
    inverseSurface = Neutral20,
    inverseOnSurface = Neutral95,
    outline = NeutralVariant50,
    outlineVariant = NeutralVariant80,
    surfaceDim = Neutral87,
    surfaceBright = Neutral98,
    surfaceContainerLowest = Neutral100,
    surfaceContainerLow = Neutral96,
    surfaceContainer = Neutral94,
    surfaceContainerHigh = Neutral92,
    surfaceContainerHighest = Neutral90,
)

/** Cyan -> mint -> yellow, for accents such as the Home progress ring and the line under the top bar (T-40). */
val LocalAccentGradient = staticCompositionLocalOf { LightAccentGradient }

/**
 * The app's colors and type. darkTheme comes from the Appearance setting on the Profile tab (T-39),
 * which can follow the phone or force light or dark.
 */
@Composable
fun StudyTraceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Off so the app always uses the StudyTrace cyan and yellow colors instead of colors from the
    // phone's wallpaper (Android 12+)
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // Light status and navigation bar icons on dark screens, dark icons on light screens
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalAccentGradient provides if (darkTheme) DarkAccentGradient else LightAccentGradient,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}