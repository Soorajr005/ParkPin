package com.sooraj.parkpin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ParkPinLightColors = lightColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = VioletContainer,
    onPrimaryContainer = OnVioletContainer,
    secondary = Midnight,
    onSecondary = Color.White,
    background = SurfaceBackground,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFEEF0F6),
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = ErrorRed
)

@Composable
fun ParkPinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ParkPinLightColors,
        typography = Typography,
        content = content
    )
}