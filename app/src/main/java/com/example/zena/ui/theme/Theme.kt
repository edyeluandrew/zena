package com.example.zena.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ZenaDarkColorScheme = darkColorScheme(
    primary = ZenaVoiceBlue,
    secondary = ZenaActionGreen,
    tertiary = ZenaIntentPurple,
    background = ZenaBackground,
    surface = ZenaSurface,
    error = ZenaDanger,
    onPrimary = ZenaBackground,
    onSecondary = ZenaBackground,
    onTertiary = ZenaBackground,
    onBackground = ZenaText,
    onSurface = ZenaText,
    onError = ZenaBackground,
    outline = ZenaMuted,
    surfaceVariant = ZenaSurface
)

@Composable
fun ZenaTheme(
    content: @Composable () -> Unit
) {
    // Zena is dark-theme only — no light scheme, no dynamic colors
    MaterialTheme(
        colorScheme = ZenaDarkColorScheme,
        typography = ZenaTypography,
        content = content
    )
}
