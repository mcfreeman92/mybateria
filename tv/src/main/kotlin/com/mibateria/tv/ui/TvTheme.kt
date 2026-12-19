package com.mibateria.tv.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.ui.unit.dp

/** High-contrast dark palette (all text on the backgrounds is well above 7:1). */
object TvColors {
    val Background = Color(0xFF0B0F14)
    val Surface = Color(0xFF151B22)
    val Outline = Color(0xFF3A4654)
    val Text = Color(0xFFFFFFFF)
    val TextDim = Color(0xFFB8C4D0)
    val Accent = Color(0xFF4FC3F7)
    val Charging = Color(0xFF4ADE80)
    val Discharging = Color(0xFFFFB74D)
    val Warning = Color(0xFFFF6B6B)
}

@Composable
fun TvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = TvColors.Accent,
            background = TvColors.Background,
            surface = TvColors.Surface,
            onBackground = TvColors.Text,
            onSurface = TvColors.Text,
        ),
    ) {
        // Overscan-safe area: 5% of a 960x540 dp screen on every side.
        Box(Modifier.fillMaxSize().background(TvColors.Background).padding(horizontal = 48.dp, vertical = 27.dp)) {
            content()
        }
    }
}
