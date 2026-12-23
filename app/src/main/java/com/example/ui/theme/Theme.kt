package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = WooPurpleLight,
    onPrimary = Color.White,
    primaryContainer = WooPurpleDark,
    onPrimaryContainer = WooPurpleContainer,
    secondary = WooAccentOrange,
    secondaryContainer = Color(0xFF4D1C0F),
    background = WooBackgroundDark,
    surface = WooSurfaceDark,
    surfaceVariant = WooSurfaceVariantDark,
    onBackground = WooTextPrimaryDark,
    onSurface = WooTextPrimaryDark,
    onSurfaceVariant = WooTextSecondaryDark
)

private val LightColorScheme = lightColorScheme(
    primary = WooPurple,
    onPrimary = Color.White,
    primaryContainer = WooPurpleContainer,
    onPrimaryContainer = WooOnPurpleContainer,
    secondary = WooAccentOrange,
    secondaryContainer = WooAccentOrangeLight,
    background = WooBackgroundLight,
    surface = WooSurfaceLight,
    surfaceVariant = WooSurfaceVariantLight,
    onBackground = WooTextPrimaryLight,
    onSurface = WooTextPrimaryLight,
    onSurfaceVariant = WooTextSecondaryLight
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // defaultDarkTheme: true as specified in environment config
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
