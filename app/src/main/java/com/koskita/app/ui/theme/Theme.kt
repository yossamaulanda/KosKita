package com.koskita.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = KosGreen,
    onPrimary = KosWhite,
    primaryContainer = KosGreenLight,
    onPrimaryContainer = KosGreenDark,
    secondary = KosGreen,
    onSecondary = KosWhite,
    secondaryContainer = KosGreenLight,
    onSecondaryContainer = KosGreenDark,
    tertiary = KosOrange,
    onTertiary = KosText,
    tertiaryContainer = KosOrangeLight,
    onTertiaryContainer = KosText,
    background = KosWhite,
    onBackground = KosText,
    surface = KosWhite,
    onSurface = KosText,
    surfaceVariant = KosSurface,
    onSurfaceVariant = KosTextSecondary,
    surfaceContainerLowest = KosWhite,
    surfaceContainerLow = KosSurface,
    surfaceContainer = KosSurface,
    surfaceContainerHigh = KosSurface,
    outline = KosOutline,
    outlineVariant = KosOutline,
    error = KosRed,
    errorContainer = KosRedLight
)

private val KosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Tema KosKita selalu terang agar konsisten dengan identitas visual hijau-putih. */
@Composable
fun KosKitaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = KosTypography,
        shapes = KosShapes,
        content = content
    )
}
