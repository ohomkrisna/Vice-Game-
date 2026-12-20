package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ViceDarkColorScheme = darkColorScheme(
    primary = ViceCoral,
    onPrimary = ViceObsidian,
    secondary = ViceAqua,
    onSecondary = ViceObsidian,
    tertiary = ViceGold,
    onTertiary = ViceObsidian,
    background = ViceObsidian,
    onBackground = ViceWhite,
    surface = ViceMidnight,
    onSurface = ViceWhite,
    surfaceVariant = ViceSlate,
    onSurfaceVariant = ViceMuted,
    error = ViceDanger,
    onError = ViceWhite,
)

@Composable
fun ViceHorizonTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ViceDarkColorScheme,
        typography = ViceTypography,
        content = content,
    )
}
