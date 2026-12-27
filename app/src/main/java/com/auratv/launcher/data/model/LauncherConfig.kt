package com.auratv.launcher.data.model

import kotlinx.serialization.Serializable

@Serializable
data class CanvasRect(
    val xPct: Float,
    val yPct: Float,
    val wPct: Float,
    val hPct: Float
)

@Serializable
data class SavedThemePreset(
    val id: String,
    val name: String,
    val theme: ThemeConfig
)

@Serializable
data class TargetTvConfig(
    val id: String,
    val name: String,
    val url: String
)

@Serializable
data class LauncherConfig(
    val version: Int = 1,
    val theme: ThemeConfig = ThemeConfig(),
    val rows: List<RowConfig> = emptyList(),
    val widgets: List<WidgetConfig> = defaultWidgets(),
    val savedPresets: List<SavedThemePreset> = emptyList(),
    val targetTvs: List<TargetTvConfig> = emptyList(),
    val useFreeLayout: Boolean = false,
    val canvasLayout: Map<String, CanvasRect> = defaultCanvasLayout(),
    val serverPort: Int = 8080
)

fun defaultCanvasLayout(): Map<String, CanvasRect> = mapOf(
    "widget:clock" to CanvasRect(xPct = 4.5f, yPct = 4f, wPct = 36f, hPct = 24f),
    "widget:system" to CanvasRect(xPct = 4.5f, yPct = 29f, wPct = 39f, hPct = 9f),
    "widget:weather" to CanvasRect(xPct = 4.5f, yPct = 40f, wPct = 25f, hPct = 11f),
    "widget:football" to CanvasRect(xPct = 48f, yPct = 4f, wPct = 47.5f, hPct = 47f),
    "row:hero" to CanvasRect(xPct = 4.5f, yPct = 55f, wPct = 91f, hPct = 22f),
    "row:dock" to CanvasRect(xPct = 4.5f, yPct = 79f, wPct = 91f, hPct = 15f)
)

@Serializable
enum class WallpaperMode {
    DARK_AURORA,
    OBSIDIAN_MESH,
    MIDNIGHT_GRADIENT,
    COSMIC_NEBULA,
    EMERALD_DEPTHS,
    SUNSET_EMBER,
    CYBER_GRID,
    PURE_OLED,
    ARCTIC_MIST,
    ROYAL_VELVET,
    CARBON_WAVE,
    DEEP_OCEAN,
    SOLAR_ECLIPSE,
    SYNTHWAVE_DUSK,
    PORTUGAL_LOWPOLY,
    FIGUEIRA_RELOGIO,
    FIGUEIRA_RELOGIO_SOL,
    FIGUEIRA_PARQUE_SOL,
    CUSTOM_URL,
    CUSTOM_UPLOAD
}

@Serializable
enum class LabelVisibility {
    FOCUSED_ONLY,
    ALWAYS,
    NEVER
}

@Serializable
enum class CardEdgeStyle {
    GLASS,
    FLAT,
    SHARP,
    NEON
}

@Serializable
enum class FocusStyle {
    GLOW_BORDER,
    BORDER_ONLY,
    LIFT_ONLY
}

@Serializable
data class ThemeConfig(
    val wallpaperMode: WallpaperMode = WallpaperMode.DARK_AURORA,
    val wallpaperUrl: String = "",
    val dimOpacity: Float = 0.35f,
    val accentColorHex: String = "#38BDF8",
    val glassOpacity: Float = 0.14f,
    val cardCornerRadiusDp: Int = 16,
    val cardEdgeStyle: CardEdgeStyle = CardEdgeStyle.GLASS,
    val focusStyle: FocusStyle = FocusStyle.GLOW_BORDER,
    val focusScale: Float = 1.08f,
    val showCardShadow: Boolean = true,
    val widgetOpacity: Float = 0.46f,
    val showWidgetFrame: Boolean = true,
    val showMatchRowBg: Boolean = true,
    val showFixturesHeader: Boolean = true,
    val rowSpacingDp: Int = 14,
    val use24HourClock: Boolean = false,
    val showSeconds: Boolean = false,
    val datePattern: String = "EEE, d MMMM",
    val clockSizeSp: Int = 88,
    val clockWeight: String = "EXTRABOLD",
    val clockColorHex: String = "#FFFFFF",
    val showDate: Boolean = true,
    val dateSizeSp: Int = 22,
    val labelVisibility: LabelVisibility = LabelVisibility.FOCUSED_ONLY,
    val showPanelBadge: Boolean = true,
    val focusLockApps: Boolean = true,
    val showAllAppsBelowDock: Boolean = true,
    val overrideStockHome: Boolean = false,
    val customStockLauncherPackages: List<String> = emptyList(),
    val keyRemaps: Map<Int, String> = emptyMap(),
    val otaRepo: String = "",
    val hiddenAllAppsPackages: List<String> = emptyList(),
    val recentLaunchedPackages: List<String> = emptyList(),
    val wallpaperBlurDp: Int = 0,
    val bootLaunchPackage: String? = null,
    val pinCode: String? = null,
    val lockSettingsWithPin: Boolean = false,
    val lockedPackages: List<String> = emptyList(),
    val autoNightDim: Boolean = false,
    val nightDimOpacity: Float = 0.65f,
    val nightStartHour: Int = 23,
    val nightEndHour: Int = 7,
    val uiScale: Float = 1.0f,
    val safeMarginDp: Int = 0
)

@Serializable
enum class RowStyle {
    HERO,
    DOCK,
    GRID
}

@Serializable
data class RowConfig(
    val id: String,
    val title: String,
    val style: RowStyle = RowStyle.DOCK,
    val visibleSlots: Int = 4,
    val cardHeightDp: Int = 132,
    val showTitle: Boolean = false,
    val items: List<AppTileConfig> = emptyList()
)

@Serializable
enum class BannerFitMode {
    COVER,
    CONTAIN
}

@Serializable
data class AppTileConfig(
    val packageName: String,
    val customLabel: String? = null,
    val customBannerUrl: String? = null,
    val hasUploadedBanner: Boolean = false,
    val fitMode: BannerFitMode = BannerFitMode.COVER,
    val bannerScale: Float = 1.0f,
    val bannerOffsetX: Float = 0f,
    val bannerOffsetY: Float = 0f,
    val backgroundColorHex: String? = null,
    val hidden: Boolean = false
)

@Serializable
enum class WidgetType {
    CLOCK,
    FOOTBALL,
    WEATHER,
    SYSTEM_STATUS,
    ANDROID_WIDGET
}

@Serializable
enum class WidgetSlot {
    LEFT,
    RIGHT
}

@Serializable
data class WidgetConfig(
    val id: String,
    val type: WidgetType,
    val enabled: Boolean = true,
    val slot: WidgetSlot = WidgetSlot.RIGHT,
    val order: Int = 0,
    val opacityOverride: Float? = null,
    val showFrameOverride: Boolean? = null,
    val football: FootballWidgetSettings = FootballWidgetSettings(),
    val weather: WeatherWidgetSettings = WeatherWidgetSettings(),
    val androidWidget: AndroidWidgetSettings = AndroidWidgetSettings()
)

@Serializable
data class FootballWidgetSettings(
    val leagues: List<String> = listOf("eng.1", "por.1", "uefa.champions"),
    val favoriteTeams: List<String> = listOf(
        "Arsenal",
        "Manchester United",
        "Benfica",
        "FC Porto",
        "Sporting CP",
        "Rio Ave"
    ),
    val maxMatches: Int = 5,
    val onlyFavorites: Boolean = true,
    val refreshMinutes: Int = 5
)

@Serializable
data class WeatherWidgetSettings(
    val cityName: String = "Lisbon",
    val latitude: Double = 38.7223,
    val longitude: Double = -9.1393,
    val useFahrenheit: Boolean = false,
    val refreshMinutes: Int = 30
)

@Serializable
data class AndroidWidgetSettings(
    val appWidgetId: Int = -1,
    val label: String = "",
    val heightDp: Int = 180
)

fun defaultWidgets(): List<WidgetConfig> = listOf(
    WidgetConfig(
        id = "clock",
        type = WidgetType.CLOCK,
        enabled = true,
        slot = WidgetSlot.LEFT,
        order = 0
    ),
    WidgetConfig(
        id = "system",
        type = WidgetType.SYSTEM_STATUS,
        enabled = true,
        slot = WidgetSlot.LEFT,
        order = 1
    ),
    WidgetConfig(
        id = "weather",
        type = WidgetType.WEATHER,
        enabled = true,
        slot = WidgetSlot.LEFT,
        order = 2
    ),
    WidgetConfig(
        id = "football",
        type = WidgetType.FOOTBALL,
        enabled = true,
        slot = WidgetSlot.RIGHT,
        order = 0
    )
)
