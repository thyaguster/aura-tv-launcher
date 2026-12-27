package com.auratv.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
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
    val blurMod = if (theme.wallpaperBlurDp > 0) {
        Modifier.fillMaxSize().blur(theme.wallpaperBlurDp.coerceIn(0, 24).dp)
    } else {
        Modifier.fillMaxSize()
    }
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF06090F))) {
        Box(modifier = blurMod) {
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
            WallpaperMode.ARCTIC_MIST -> ArcticMistCanvas()
            WallpaperMode.ROYAL_VELVET -> RoyalVelvetCanvas()
            WallpaperMode.CARBON_WAVE -> CarbonWaveCanvas(accentColor)
            WallpaperMode.DEEP_OCEAN -> DeepOceanCanvas()
            WallpaperMode.SOLAR_ECLIPSE -> SolarEclipseCanvas()
            WallpaperMode.SYNTHWAVE_DUSK -> SynthwaveDuskCanvas()
            WallpaperMode.PORTUGAL_LOWPOLY -> AsyncImage(
                model = "file:///android_asset/wallpapers/portugal_lowpoly.jpg",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            WallpaperMode.FIGUEIRA_RELOGIO -> AsyncImage(
                model = "file:///android_asset/wallpapers/figueira_relogio.jpg",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            WallpaperMode.FIGUEIRA_RELOGIO_SOL -> AsyncImage(
                model = "file:///android_asset/wallpapers/figueira_relogio_sol.jpg",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            WallpaperMode.FIGUEIRA_PARQUE_SOL -> AsyncImage(
                model = "file:///android_asset/wallpapers/figueira_parque_sol.jpg",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            WallpaperMode.DARK_AURORA -> DarkAuroraCanvas(accentColor)
        }
        }

        // Configurable dim scrim (with optional Auto Night Dimming) so text & glass cards always pop on TV
        val effectiveDim = if (theme.autoNightDim) {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val s = theme.nightStartHour.coerceIn(0, 23)
            val e = theme.nightEndHour.coerceIn(0, 23)
            val isNight = if (s <= e) hour in s until e else (hour >= s || hour < e)
            if (isNight) maxOf(theme.dimOpacity, theme.nightDimOpacity) else theme.dimOpacity
        } else {
            theme.dimOpacity
        }.coerceIn(0f, 0.9f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = effectiveDim))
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

@Composable
private fun ArcticMistCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0A141E), Color(0xFF10202E), Color(0xFF060C12))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF7DD3FC).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(size.width * 0.32f, size.height * 0.28f),
                radius = size.width * 0.48f
            ),
            radius = size.width * 0.48f,
            center = Offset(size.width * 0.32f, size.height * 0.28f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.78f, size.height * 0.70f),
                radius = size.width * 0.42f
            ),
            radius = size.width * 0.42f,
            center = Offset(size.width * 0.78f, size.height * 0.70f)
        )
    }
}

@Composable
private fun RoyalVelvetCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF12071E), Color(0xFF1C0C2E), Color(0xFF08040E))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFC084FC).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(size.width * 0.65f, size.height * 0.32f),
                radius = size.width * 0.45f
            ),
            radius = size.width * 0.45f,
            center = Offset(size.width * 0.65f, size.height * 0.32f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6366F1).copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.20f, size.height * 0.75f),
                radius = size.width * 0.40f
            ),
            radius = size.width * 0.40f,
            center = Offset(size.width * 0.20f, size.height * 0.75f)
        )
    }
}

@Composable
private fun CarbonWaveCanvas(accentColor: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF0A0C10), Color(0xFF161A22), Color(0xFF090B0E)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
        val step = 28f
        var x = -size.height
        while (x < size.width) {
            drawLine(
                color = Color.White.copy(alpha = 0.025f),
                start = Offset(x, 0f),
                end = Offset(x + size.height, size.height),
                strokeWidth = 2f
            )
            x += step
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.64f),
                radius = size.width * 0.48f
            ),
            radius = size.width * 0.48f,
            center = Offset(size.width * 0.5f, size.height * 0.64f)
        )
    }
}

@Composable
private fun DeepOceanCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF040F1C), Color(0xFF071B2E), Color(0xFF030811))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0EA5E9).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(size.width * 0.24f, size.height * 0.55f),
                radius = size.width * 0.46f
            ),
            radius = size.width * 0.46f,
            center = Offset(size.width * 0.24f, size.height * 0.55f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF14B8A6).copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.78f, size.height * 0.30f),
                radius = size.width * 0.40f
            ),
            radius = size.width * 0.40f,
            center = Offset(size.width * 0.78f, size.height * 0.30f)
        )
    }
}

@Composable
private fun SolarEclipseCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF060507), Color(0xFF100A08), Color(0xFF050406))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF59E0B).copy(alpha = 0.34f),
                    Color(0xFFEA580C).copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.50f, size.height * 0.42f),
                radius = size.width * 0.38f
            ),
            radius = size.width * 0.38f,
            center = Offset(size.width * 0.50f, size.height * 0.42f)
        )
        drawCircle(
            color = Color(0xFF070608),
            radius = size.width * 0.14f,
            center = Offset(size.width * 0.50f, size.height * 0.42f)
        )
    }
}

@Composable
private fun SynthwaveDuskCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0B061A), Color(0xFF1A0B2E), Color(0xFF070814))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFEC4899).copy(alpha = 0.28f), Color.Transparent),
                center = Offset(size.width * 0.28f, size.height * 0.62f),
                radius = size.width * 0.45f
            ),
            radius = size.width * 0.45f,
            center = Offset(size.width * 0.28f, size.height * 0.62f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF22D3EE).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(size.width * 0.74f, size.height * 0.34f),
                radius = size.width * 0.42f
            ),
            radius = size.width * 0.42f,
            center = Offset(size.width * 0.74f, size.height * 0.34f)
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFEC4899).copy(alpha = 0.6f),
                    Color(0xFF22D3EE).copy(alpha = 0.6f),
                    Color.Transparent
                )
            ),
            start = Offset(0f, size.height * 0.64f),
            end = Offset(size.width, size.height * 0.64f),
            strokeWidth = 3f
        )
    }
}
