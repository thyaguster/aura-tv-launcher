package com.auratv.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

fun parseColorHex(hex: String?, fallback: Color = Color(0xFF38BDF8)): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex.trim()))
    }.getOrDefault(fallback)
}

@Composable
fun AuraTVTheme(
    accentColor: Color = Color(0xFF38BDF8),
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = accentColor,
        secondary = Color(0xFF818CF8),
        background = Color(0xFF070A10),
        surface = Color(0xFF0F172A),
        onBackground = Color(0xFFF8FAFC),
        onSurface = Color(0xFFF1F5F9)
    )
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
