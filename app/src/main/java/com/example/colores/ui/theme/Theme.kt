package com.example.colores.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NeoPopDarkScheme = darkColorScheme(
    primary            = CredGreen,
    onPrimary          = BgBlack,
    primaryContainer   = SurfaceLight,
    onPrimaryContainer = CredGreen,

    secondary          = CredCopper,
    onSecondary        = BgBlack,
    secondaryContainer = SurfaceLight,
    onSecondaryContainer = CredCopper,

    background         = BgBlack,
    onBackground       = TextPrimary,

    surface            = SurfaceDark,
    onSurface          = TextPrimary,
    surfaceVariant     = SurfaceLight,
    onSurfaceVariant   = TextMuted,

    outline            = BorderOutline,
    outlineVariant     = BorderEdgeDark,
)

@Composable
fun ColoresTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeoPopDarkScheme,
        typography  = Typography,
        content     = content
    )
}