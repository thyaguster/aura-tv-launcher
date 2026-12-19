package com.auratv.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.auratv.launcher.data.model.ThemeConfig
import com.auratv.launcher.data.model.WallpaperMode
import java.io.File

@Composable
fun WallpaperBackground(
    theme: ThemeConfig,
    accentColor: Color,
    uploadedWallpaperFile: File,
    imageVersion: Long,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF06090F))) {
        when (theme.wallpaperMode) {
            WallpaperMode.CUSTOM_UPLOAD -> {
                if (uploadedWallpaperFile.exists()) {
                    AsyncImage(
                        model = "${uploadedWallpaperFile.absolutePath}?v=$imageVersion",
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    DarkAuroraCanvas(accentColor)
                }
            }
            WallpaperMode.CUSTOM_URL -> {
                if (theme.wallpaperUrl.isNotBlank()) {
                    AsyncImage(
                        model = theme.wallpaperUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    DarkAuroraCanvas(accentColor)
                }
            }
            WallpaperMode.OBSIDIAN_MESH -> ObsidianMeshCanvas(accentColor)
            WallpaperMode.MIDNIGHT_GRADIENT -> MidnightGradientCanvas(accentColor)
            WallpaperMode.COSMIC_NEBULA -> CosmicNebulaCanvas()
            WallpaperMode.EMERALD_DEPTHS -> EmeraldDepthsCanvas()
            WallpaperMode.SUNSET_EMBER -> SunsetEmberCanvas()
            WallpaperMode.CYBER_GRID -> CyberGridCanvas(accentColor)
            WallpaperMode.PURE_OLED -> Box(modifier = Modifier.fillMaxSize().background(Color.Black))
            WallpaperMode.DARK_AURORA -> DarkAuroraCanvas(accentColor)
        }

        // Configurable dim scrim so text & glass cards always pop on TV
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = theme.dimOpacity.coerceIn(0f, 0.9f)))
        )

        // Subtle bottom vignette for dock contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.25f),
                        0.55f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.55f)
                    )
                )
        )
    }
}

@Composable
private fun DarkAuroraCanvas(accentColor: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF080D18),
                    Color(0xFF0B1221),
                    Color(0xFF05070B)
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(size.width * 0.22f, size.height * 0.62f),
                radius = size.width * 0.45f
            ),
            radius = size.width * 0.45f,
            center = Offset(size.width * 0.22f, size.height * 0.62f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6366F1).copy(alpha = 0.20f), Color.Transparent),
                center = Offset(size.width * 0.78f, size.height * 0.22f),
                radius = size.width * 0.42f
            ),
            radius = size.width * 0.42f,
            center = Offset(size.width * 0.78f, size.height * 0.22f)
        )
        // Sleek subtle horizon glow line reminiscent of the user's current wallpaper
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    accentColor.copy(alpha = 0.45f),
                    accentColor.copy(alpha = 0.70f),
                    accentColor.copy(alpha = 0.45f),
                    Color.Transparent
                )
            ),
            start = Offset(0f, size.height * 0.64f),
            end = Offset(size.width, size.height * 0.64f),
            strokeWidth = 3f
        )
    }
}

@Composable
private fun ObsidianMeshCanvas(accentColor: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF050608),
                    Color(0xFF0F131A),
                    Color(0xFF07090D)
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = size.width * 0.55f
            ),
            radius = size.width * 0.55f,
            center = Offset(size.width * 0.5f, size.height * 0.5f)
        )
    }
}

@Composable
private fun MidnightGradientCanvas(accentColor: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF0A1628),
                    Color(0xFF111827),
                    Color(0xFF1E1B4B)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.75f),
                radius = size.width * 0.35f
            ),
            radius = size.width * 0.35f,
            center = Offset(size.width * 0.85f, size.height * 0.75f)
        )
    }
}

@Composable
private fun CosmicNebulaCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF090418), Color(0xFF140A2B), Color(0xFF070A16))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFA855F7).copy(alpha = 0.28f), Color.Transparent),
                center = Offset(size.width * 0.24f, size.height * 0.26f),
                radius = size.width * 0.42f
            ),
            radius = size.width * 0.42f,
            center = Offset(size.width * 0.24f, size.height * 0.26f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFEC4899).copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.76f, size.height * 0.62f),
                radius = size.width * 0.38f
            ),
            radius = size.width * 0.38f,
            center = Offset(size.width * 0.76f, size.height * 0.62f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF22D3EE).copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.68f, size.height * 0.18f),
                radius = size.width * 0.32f
            ),
            radius = size.width * 0.32f,
            center = Offset(size.width * 0.68f, size.height * 0.18f)
        )
    }
}

@Composable
private fun EmeraldDepthsCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF041110), Color(0xFF071D1A), Color(0xFF030808))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF10B981).copy(alpha = 0.26f), Color.Transparent),
                center = Offset(size.width * 0.3f, size.height * 0.6f),
                radius = size.width * 0.48f
            ),
            radius = size.width * 0.48f,
            center = Offset(size.width * 0.3f, size.height * 0.6f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF06B6D4).copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.8f, size.height * 0.25f),
                radius = size.width * 0.38f
            ),
            radius = size.width * 0.38f,
            center = Offset(size.width * 0.8f, size.height * 0.25f)
        )
    }
}

@Composable
private fun SunsetEmberCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0F090A), Color(0xFF1C0E10), Color(0xFF090607))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF97316).copy(alpha = 0.26f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.72f),
                radius = size.width * 0.5f
            ),
            radius = size.width * 0.5f,
            center = Offset(size.width * 0.5f, size.height * 0.72f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE11D48).copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.28f),
                radius = size.width * 0.36f
            ),
            radius = size.width * 0.36f,
            center = Offset(size.width * 0.18f, size.height * 0.28f)
        )
    }
}

@Composable
private fun CyberGridCanvas(accentColor: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF050814), Color(0xFF0B1026), Color(0xFF04060D))
            )
        )
        val step = 64f
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = accentColor.copy(alpha = 0.08f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = accentColor.copy(alpha = 0.08f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += step
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.25f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.58f),
                radius = size.width * 0.45f
            ),
            radius = size.width * 0.45f,
            center = Offset(size.width * 0.5f, size.height * 0.58f)
        )
    }
}
