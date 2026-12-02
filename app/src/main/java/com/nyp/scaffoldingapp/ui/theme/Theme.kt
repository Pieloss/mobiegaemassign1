package com.nyp.scaffoldingapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF1DB954),
    onPrimary = Color(0xFF000000),

    secondary = Color(0xFF1DB954),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF1DB954).copy(alpha = 0.20f), // Green translucent selected tab
    onSecondaryContainer = Color(0xFF1DB954), // Green selected icon

    background = Color(0xFF1C1C22), // Charcoal bg
    onBackground = Color(0xFFF5F5F7), // White-ish
    surface = Color(0xFF25252D),
    surfaceContainer = Color(0xFF25252D), // Nav bar color
    onSurface = Color(0xFFF5F5F7), // White-ish
    surfaceVariant = Color(0xFF32323C),
    onSurfaceVariant = Color(0xFFB0B0BC), // More muted variant
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1DB954),
    onPrimary = Color(0xFFFFFFFF),

    secondary = Color(0xFF15803D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF1DB954).copy(alpha = 0.20f),  // Green translucent selected tab
    onSecondaryContainer = Color(0xFF15803D),  // Green selected icon

    background = Color(0xFFF7F7F8), // White-ish
    onBackground = Color(0xFF121212),
    surface = Color(0xFFF6F6F6),
    surfaceContainer = Color(0xFFF0F0F2), // Nav bar color
    onSurface = Color(0xFF121212),
    surfaceVariant = Color(0xFFEAEAEA),
    onSurfaceVariant = Color(0xFF555555)  // More muted variant
)

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */

@Composable
fun ScaffoldingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}