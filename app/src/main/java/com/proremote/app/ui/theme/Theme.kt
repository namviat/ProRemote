package com.proremote.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ProColorScheme = lightColorScheme(
    primary = SignalOrange,
    onPrimary = Ink,
    primaryContainer = Mustard,
    onPrimaryContainer = Ink,
    secondary = Rubber,
    onSecondary = Cream,
    secondaryContainer = Sage,
    onSecondaryContainer = Ink,
    tertiary = Sky,
    onTertiary = Ink,
    background = Paper,
    onBackground = Ink,
    surface = PaperLight,
    onSurface = Ink,
    surfaceVariant = PaperDeep,
    onSurfaceVariant = InkSoft,
    outline = Hairline,
    outlineVariant = PaperDeep,
    error = Oxblood,
    onError = Cream
)

private val ProShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ProRemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ProColorScheme,
        typography = ProTypography,
        shapes = ProShapes,
        content = content
    )
}
