package com.auratv.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.auratv.launcher.data.model.CardEdgeStyle
import com.auratv.launcher.data.model.FocusStyle
import com.auratv.launcher.data.model.LabelVisibility
import com.auratv.launcher.data.model.LauncherConfig
import com.auratv.launcher.data.model.RowStyle
import com.auratv.launcher.data.model.WallpaperMode
import com.auratv.launcher.data.model.WidgetSlot
import com.auratv.launcher.data.model.WidgetType
import com.auratv.launcher.data.model.defaultWidgets
import com.auratv.launcher.service.HomeRedirectAccessibilityService
import com.auratv.launcher.ui.theme.parseColorHex
import com.auratv.launcher.util.DeviceInfoHelper
import com.auratv.launcher.util.QrCodeHelper

enum class SettingsTab(val label: String, val icon: ImageVector) {
    CLOCK("Clock & Date", Icons.Rounded.AccessTime),
    THEME("Theme & Look", Icons.Rounded.Palette),
    WIDGETS("Widgets", Icons.Rounded.Widgets),
    ROWS("Rows & Layout", Icons.Rounded.ViewCarousel),
    REMOTE("Health & Info", Icons.Rounded.Wifi)
}

@Composable
fun LocalSettingsDialog(
    config: LauncherConfig,
    panelUrl: String,
    accentColor: Color,
    initialTab: SettingsTab = SettingsTab.CLOCK,
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit,
    onPickAndroidWidget: () -> Unit,
    onRefreshWidgets: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var advancedMode by remember { mutableStateOf(false) }
    var showDefaultHomeGuide by remember { mutableStateOf(false) }
    var healthTick by remember { mutableStateOf(0) }
    val context = LocalContext.current
    val healthSnap = remember(healthTick, activeTab) { DeviceInfoHelper.getSystemStatus(context) }
    val qrBitmap = remember(panelUrl) {
        if (panelUrl.startsWith("http://") && !panelUrl.contains("Offline")) {
            QrCodeHelper.generate(panelUrl, 220)?.asImageBitmap()
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.80f))
                .padding(32.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF0B111E).copy(alpha = 0.97f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .padding(22.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Left category rail
                Column(
                    modifier = Modifier
                        .width(230.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, null, tint = accentColor, modifier = Modifier.size(24.dp))
                        Text("Settings", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }

                    SettingsTab.entries.forEach { tab ->
                        SettingsNavItem(
                            icon = tab.icon,
                            label = tab.label,
                            selected = activeTab == tab,
                            accentColor = accentColor,
                            onClick = { activeTab = tab }
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    ToggleSettingRow(
                        title = "Advanced",
                        checked = advancedMode,
                        accentColor = accentColor,
                        onToggle = { advancedMode = !advancedMode }
                    )

                    SettingsNavItem(
                        icon = Icons.Rounded.Close,
                        label = "Done",
                        selected = false,
                        accentColor = Color.White,
                        onClick = onDismiss
                    )
                }

                // Right content area
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        SettingsTab.CLOCK -> {
                            val t = config.theme
                            item { SectionHeader("Clock & Date Customization") }
                            item {
                                StepperSettingRow(
                                    title = "Clock Size",
                                    valueText = "${t.clockSizeSp}sp",
                                    accentColor = accentColor,
                                    onDecrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(clockSizeSp = (c.theme.clockSizeSp - 4).coerceIn(48, 128)))
                                        }
                                    },
                                    onIncrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(clockSizeSp = (c.theme.clockSizeSp + 4).coerceIn(48, 128)))
                                        }
                                    }
                                )
                            }
                            item {
                                val weights = listOf("NORMAL", "MEDIUM", "SEMIBOLD", "BOLD", "EXTRABOLD")
                                CycleSettingRow(
                                    title = "Clock Weight",
                                    valueText = t.clockWeight,
                                    accentColor = accentColor,
                                    onClick = {
                                        val next = weights[(weights.indexOf(t.clockWeight) + 1) % weights.size]
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(clockWeight = next)) }
                                    }
                                )
                            }
                            item {
                                ColorSwatchRow(
                                    title = "Clock Color",
                                    selectedHex = t.clockColorHex,
                                    colors = listOf("#FFFFFF", "#E2E8F0", "#BAE6FD", "#38BDF8", "#34D399", "#FBBF24", "#A78BFA"),
                                    accentColor = accentColor,
                                    onSelect = { hex ->
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(clockColorHex = hex)) }
                                    }
                                )
                            }
                            item {
                                ToggleSettingRow(
                                    title = "24-Hour Clock",
                                    checked = t.use24HourClock,
                                    accentColor = accentColor,
                                    onToggle = {
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(use24HourClock = !c.theme.use24HourClock)) }
                                    }
                                )
                            }
                            item {
                                ToggleSettingRow(
                                    title = "Show Seconds",
                                    checked = t.showSeconds,
                                    accentColor = accentColor,
                                    onToggle = {
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(showSeconds = !c.theme.showSeconds)) }
                                    }
                                )
                            }
                            item {
                                ToggleSettingRow(
                                    title = "Show Date",
                                    checked = t.showDate,
                                    accentColor = accentColor,
                                    onToggle = {
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(showDate = !c.theme.showDate)) }
                                    }
                                )
                            }
                            item {
                                StepperSettingRow(
                                    title = "Date Size",
                                    valueText = "${t.dateSizeSp}sp",
                                    accentColor = accentColor,
                                    onDecrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(dateSizeSp = (c.theme.dateSizeSp - 2).coerceIn(14, 38)))
                                        }
                                    },
                                    onIncrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(dateSizeSp = (c.theme.dateSizeSp + 2).coerceIn(14, 38)))
                                        }
                                    }
                                )
                            }
                            item {
                                val patterns = listOf("EEE, d MMMM", "EEEE, MMM d", "dd/MM/yyyy", "MMM d, yyyy", "EEE d MMM")
                                CycleSettingRow(
                                    title = "Date Format",
                                    valueText = t.datePattern,
                                    accentColor = accentColor,
                                    onClick = {
                                        val next = patterns[(patterns.indexOf(t.datePattern) + 1) % patterns.size]
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(datePattern = next)) }
                                    }
                                )
                            }
                        }

                        SettingsTab.THEME -> {
                            val t = config.theme
                            if (config.savedPresets.isNotEmpty()) {
                                item { SectionHeader("My Saved Presets") }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        config.savedPresets.forEach { preset ->
                                            SmallChipButton(preset.name, false, accentColor) {
                                                onUpdateConfig { c -> c.copy(theme = preset.theme) }
                                            }
                                        }
                                    }
                                }
                            }
                            item { SectionHeader("Theme, Wallpaper & Cards") }
                            item {
                                val modes = WallpaperMode.entries
                                CycleSettingRow(
                                    title = "Wallpaper Mode",
                                    valueText = t.wallpaperMode.name.replace('_', ' '),
                                    accentColor = accentColor,
                                    onClick = {
                                        val next = modes[(modes.indexOf(t.wallpaperMode) + 1) % modes.size]
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(wallpaperMode = next)) }
                                    }
                                )
                            }
                            item {
                                ColorSwatchRow(
                                    title = "Accent Color",
                                    selectedHex = t.accentColorHex,
                                    colors = listOf("#38BDF8", "#6366F1", "#22D3EE", "#34D399", "#FBBF24", "#FB7185", "#A78BFA"),
                                    accentColor = accentColor,
                                    onSelect = { hex ->
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(accentColorHex = hex)) }
                                    }
                                )
                            }
                            item {
                                StepperSettingRow(
                                    title = "Background Dim",
                                    valueText = "${(t.dimOpacity * 100).toInt()}%",
                                    accentColor = accentColor,
                                    onDecrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(dimOpacity = (c.theme.dimOpacity - 0.05f).coerceIn(0f, 0.85f)))
                                        }
                                    },
                                    onIncrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(dimOpacity = (c.theme.dimOpacity + 0.05f).coerceIn(0f, 0.85f)))
                                        }
                                    }
                                )
                            }
                            item {
                                StepperSettingRow(
                                    title = "Glass Opacity",
                                    valueText = "${(t.glassOpacity * 100).toInt()}%",
                                    accentColor = accentColor,
                                    onDecrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(glassOpacity = (c.theme.glassOpacity - 0.04f).coerceIn(0f, 0.5f)))
                                        }
                                    },
                                    onIncrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(glassOpacity = (c.theme.glassOpacity + 0.04f).coerceIn(0f, 0.5f)))
                                        }
                                    }
                                )
                            }
                            item {
                                StepperSettingRow(
                                    title = "Card Corner Radius",
                                    valueText = "${t.cardCornerRadiusDp}dp",
                                    accentColor = accentColor,
                                    onDecrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(cardCornerRadiusDp = (c.theme.cardCornerRadiusDp - 2).coerceIn(4, 32)))
                                        }
                                    },
                                    onIncrease = {
                                        onUpdateConfig { c ->
                                            c.copy(theme = c.theme.copy(cardCornerRadiusDp = (c.theme.cardCornerRadiusDp + 2).coerceIn(4, 32)))
                                        }
                                    }
                                )
                            }
                            item {
                                val modes = LabelVisibility.entries
                                CycleSettingRow(
                                    title = "App Labels",
                                    valueText = t.labelVisibility.name.replace('_', ' '),
                                    accentColor = accentColor,
                                    onClick = {
                                        val next = modes[(modes.indexOf(t.labelVisibility) + 1) % modes.size]
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(labelVisibility = next)) }
                                    }
                                )
                            }
                            item {
                                ToggleSettingRow(
                                    title = "Show Panel IP in System Bar",
                                    checked = t.showPanelBadge,
                                    accentColor = accentColor,
                                    onToggle = {
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(showPanelBadge = !c.theme.showPanelBadge)) }
                                    }
                                )
                            }
                            if (advancedMode) {
                                item { Spacer(Modifier.height(6.dp)); SectionHeader("Advanced Card & Focus Styling") }
                                item {
                                    val styles = CardEdgeStyle.entries
                                    CycleSettingRow(
                                        title = "Card Edge Style",
                                        valueText = t.cardEdgeStyle.name,
                                        accentColor = accentColor,
                                        onClick = {
                                            val next = styles[(styles.indexOf(t.cardEdgeStyle) + 1) % styles.size]
                                            onUpdateConfig { c -> c.copy(theme = c.theme.copy(cardEdgeStyle = next)) }
                                        }
                                    )
                                }
                                item {
                                    val fStyles = FocusStyle.entries
                                    CycleSettingRow(
                                        title = "Focus Style",
                                        valueText = t.focusStyle.name.replace('_', ' '),
                                        accentColor = accentColor,
                                        onClick = {
                                            val next = fStyles[(fStyles.indexOf(t.focusStyle) + 1) % fStyles.size]
                                            onUpdateConfig { c -> c.copy(theme = c.theme.copy(focusStyle = next)) }
                                        }
                                    )
                                }
                                item {
                                    StepperSettingRow(
                                        title = "Focus Zoom",
                                        valueText = "${String.format("%.2f", t.focusScale)}x",
                                        accentColor = accentColor,
                                        onDecrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(focusScale = (c.theme.focusScale - 0.02f).coerceIn(1.02f, 1.14f)))
                                            }
                                        },
                                        onIncrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(focusScale = (c.theme.focusScale + 0.02f).coerceIn(1.02f, 1.14f)))
                                            }
                                        }
                                    )
                                }
                                item {
                                    StepperSettingRow(
                                        title = "Row Gap / Spacing",
                                        valueText = "${t.rowSpacingDp}dp",
                                        accentColor = accentColor,
                                        onDecrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(rowSpacingDp = (c.theme.rowSpacingDp - 2).coerceIn(6, 26)))
                                            }
                                        },
                                        onIncrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(rowSpacingDp = (c.theme.rowSpacingDp + 2).coerceIn(6, 26)))
                                            }
                                        }
                                    )
                                }
                                item {
                                    ToggleSettingRow(
                                        title = "Card Drop Shadow",
                                        checked = t.showCardShadow,
                                        accentColor = accentColor,
                                        onToggle = {
                                            onUpdateConfig { c -> c.copy(theme = c.theme.copy(showCardShadow = !c.theme.showCardShadow)) }
                                        }
                                    )
                                }
                                item {
                                    StepperSettingRow(
                                        title = "Widget Card Opacity",
                                        valueText = "${(t.widgetOpacity * 100).toInt()}%",
                                        accentColor = accentColor,
                                        onDecrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(widgetOpacity = (c.theme.widgetOpacity - 0.05f).coerceIn(0f, 0.90f)))
                                            }
                                        },
                                        onIncrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(widgetOpacity = (c.theme.widgetOpacity + 0.05f).coerceIn(0f, 0.90f)))
                                            }
                                        }
                                    )
                                }
                                item {
                                    ToggleSettingRow(
                                        title = "Show Widget Outer Frame",
                                        checked = t.showWidgetFrame,
                                        accentColor = accentColor,
                                        onToggle = {
                                            onUpdateConfig { c -> c.copy(theme = c.theme.copy(showWidgetFrame = !c.theme.showWidgetFrame)) }
                                        }
                                    )
                                }
                                item {
                                    ToggleSettingRow(
                                        title = "Fixture Row Pill Background",
                                        checked = t.showMatchRowBg,
                                        accentColor = accentColor,
                                        onToggle = {
                                            onUpdateConfig { c -> c.copy(theme = c.theme.copy(showMatchRowBg = !c.theme.showMatchRowBg)) }
                                        }
                                    )
                                }
                                item {
                                    ToggleSettingRow(
                                        title = "Show Fixtures Header & Icon",
                                        checked = t.showFixturesHeader,
                                        accentColor = accentColor,
                                        onToggle = {
                                            onUpdateConfig { c -> c.copy(theme = c.theme.copy(showFixturesHeader = !c.theme.showFixturesHeader)) }
                                        }
                                    )
                                }
                                item {
                                    StepperSettingRow(
                                        title = "Global UI Scale",
                                        valueText = "${(t.uiScale * 100).toInt()}%",
                                        accentColor = accentColor,
                                        onDecrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(uiScale = (c.theme.uiScale - 0.05f).coerceIn(0.85f, 1.15f)))
                                            }
                                        },
                                        onIncrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(uiScale = (c.theme.uiScale + 0.05f).coerceIn(0.85f, 1.15f)))
                                            }
                                        }
                                    )
                                }
                                item {
                                    StepperSettingRow(
                                        title = "Screen Safe Margin (Overscan)",
                                        valueText = "${t.safeMarginDp}dp",
                                        accentColor = accentColor,
                                        onDecrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(safeMarginDp = (c.theme.safeMarginDp - 4).coerceIn(0, 48)))
                                            }
                                        },
                                        onIncrease = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(safeMarginDp = (c.theme.safeMarginDp + 4).coerceIn(0, 48)))
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        SettingsTab.WIDGETS -> {
                            item { SectionHeader("Top Widgets") }
                            config.widgets.forEach { w ->
                                item(key = "w_${w.id}") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = w.type.name.replace('_', ' '),
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        SmallChipButton(
                                            text = if (w.enabled) "ON" else "OFF",
                                            highlighted = w.enabled,
                                            accentColor = accentColor,
                                            onClick = {
                                                onUpdateConfig { c ->
                                                    c.copy(widgets = c.widgets.map {
                                                        if (it.id == w.id) it.copy(enabled = !it.enabled) else it
                                                    })
                                                }
                                            }
                                        )
                                        SmallChipButton(
                                            text = w.slot.name,
                                            highlighted = false,
                                            accentColor = accentColor,
                                            onClick = {
                                                val next = if (w.slot == WidgetSlot.LEFT) WidgetSlot.RIGHT else WidgetSlot.LEFT
                                                onUpdateConfig { c ->
                                                    c.copy(widgets = c.widgets.map {
                                                        if (it.id == w.id) it.copy(slot = next) else it
                                                    })
                                                }
                                            }
                                        )
                                        if (w.type != WidgetType.CLOCK) {
                                            val frameLabel = when (w.showFrameOverride) {
                                                null -> "Frame: Auto"
                                                true -> "Frame: ON"
                                                false -> "Frame: OFF"
                                            }
                                            SmallChipButton(
                                                text = frameLabel,
                                                highlighted = w.showFrameOverride != null,
                                                accentColor = accentColor,
                                                onClick = {
                                                    val next = when (w.showFrameOverride) {
                                                        null -> false
                                                        false -> true
                                                        true -> null
                                                    }
                                                    onUpdateConfig { c ->
                                                        c.copy(widgets = c.widgets.map {
                                                            if (it.id == w.id) it.copy(showFrameOverride = next) else it
                                                        })
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            val football = config.widgets.firstOrNull { it.type == WidgetType.FOOTBALL }
                            if (football != null) {
                                item { Spacer(Modifier.height(6.dp)); SectionHeader("Football Fixtures") }
                                item {
                                    ToggleSettingRow(
                                        title = "Favorites Only",
                                        checked = football.football.onlyFavorites,
                                        accentColor = accentColor,
                                        onToggle = {
                                            onUpdateConfig { c ->
                                                c.copy(widgets = c.widgets.map {
                                                    if (it.id == football.id) it.copy(football = it.football.copy(onlyFavorites = !it.football.onlyFavorites)) else it
                                                })
                                            }
                                        }
                                    )
                                }
                                item {
                                    StepperSettingRow(
                                        title = "Max Matches",
                                        valueText = "${football.football.maxMatches}",
                                        accentColor = accentColor,
                                        onDecrease = {
                                            onUpdateConfig { c ->
                                                c.copy(widgets = c.widgets.map {
                                                    if (it.id == football.id) it.copy(football = it.football.copy(maxMatches = (it.football.maxMatches - 1).coerceIn(1, 8))) else it
                                                })
                                            }
                                        },
                                        onIncrease = {
                                            onUpdateConfig { c ->
                                                c.copy(widgets = c.widgets.map {
                                                    if (it.id == football.id) it.copy(football = it.football.copy(maxMatches = (it.football.maxMatches + 1).coerceIn(1, 8))) else it
                                                })
                                            }
                                        }
                                    )
                                }
                            }

                            val weather = config.widgets.firstOrNull { it.type == WidgetType.WEATHER }
                            if (weather != null) {
                                item { Spacer(Modifier.height(6.dp)); SectionHeader("Weather (${weather.weather.cityName})") }
                                item {
                                    CycleSettingRow(
                                        title = "Temperature Unit",
                                        valueText = if (weather.weather.useFahrenheit) "Fahrenheit (°F)" else "Celsius (°C)",
                                        accentColor = accentColor,
                                        onClick = {
                                            onUpdateConfig { c ->
                                                c.copy(widgets = c.widgets.map {
                                                    if (it.id == weather.id) it.copy(weather = it.weather.copy(useFahrenheit = !it.weather.useFahrenheit)) else it
                                                })
                                            }
                                        }
                                    )
                                }
                            }

                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                                    SmallChipButton("Refresh Widgets Now", true, accentColor, onRefreshWidgets)
                                    SmallChipButton("Bind Android Widget", false, accentColor) {
                                        onDismiss()
                                        onPickAndroidWidget()
                                    }
                                }
                            }
                        }

                        SettingsTab.ROWS -> {
                            item { SectionHeader("App Rows & Layout") }
                            item {
                                ToggleSettingRow(
                                    title = "Lock D-Pad to Apps (Back opens top bar)",
                                    checked = config.theme.focusLockApps,
                                    accentColor = accentColor,
                                    onToggle = {
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(focusLockApps = !c.theme.focusLockApps)) }
                                    }
                                )
                            }
                            item {
                                ToggleSettingRow(
                                    title = "Show All Apps Below Dock (scroll Down)",
                                    checked = config.theme.showAllAppsBelowDock,
                                    accentColor = accentColor,
                                    onToggle = {
                                        onUpdateConfig { c -> c.copy(theme = c.theme.copy(showAllAppsBelowDock = !c.theme.showAllAppsBelowDock)) }
                                    }
                                )
                            }
                            item {
                                Text(
                                    text = "Tip: Hold OK on any app on the home screen to move left/right, switch rows, or hide it.",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            config.rows.forEachIndexed { idx, row ->
                                item(key = "row_${row.id}") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(row.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                            Text("${row.items.count { !it.hidden }} apps", color = Color.White.copy(0.55f), fontSize = 11.sp)
                                        }
                                        SmallChipButton(
                                            text = row.style.name,
                                            highlighted = true,
                                            accentColor = accentColor,
                                            onClick = {
                                                val styles = RowStyle.entries
                                                val next = styles[(styles.indexOf(row.style) + 1) % styles.size]
                                                onUpdateConfig { c ->
                                                    c.copy(rows = c.rows.map { if (it.id == row.id) it.copy(style = next) else it })
                                                }
                                            }
                                        )
                                        SmallChipButton(
                                            text = if (row.showTitle) "Title ON" else "Title OFF",
                                            highlighted = false,
                                            accentColor = accentColor,
                                            onClick = {
                                                onUpdateConfig { c ->
                                                    c.copy(rows = c.rows.map { if (it.id == row.id) it.copy(showTitle = !it.showTitle) else it })
                                                }
                                            }
                                        )
                                        SmallChipButton(
                                            text = "${row.cardHeightDp}dp",
                                            highlighted = false,
                                            accentColor = accentColor,
                                            onClick = {
                                                val presets = listOf(56, 64, 76, 88, 100, 112, 128, 144)
                                                val next = presets.firstOrNull { it > row.cardHeightDp } ?: presets.first()
                                                onUpdateConfig { c ->
                                                    c.copy(rows = c.rows.map { if (it.id == row.id) it.copy(cardHeightDp = next) else it })
                                                }
                                            }
                                        )
                                        if (idx > 0) {
                                            SmallChipButton("↑", false, accentColor) {
                                                onUpdateConfig { c ->
                                                    val list = c.rows.toMutableList()
                                                    val item = list.removeAt(idx)
                                                    list.add(idx - 1, item)
                                                    c.copy(rows = list)
                                                }
                                            }
                                        }
                                        if (idx < config.rows.size - 1) {
                                            SmallChipButton("↓", false, accentColor) {
                                                onUpdateConfig { c ->
                                                    val list = c.rows.toMutableList()
                                                    val item = list.removeAt(idx)
                                                    list.add(idx + 1, item)
                                                    c.copy(rows = list)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsTab.REMOTE -> {
                            val snap = healthSnap
                            val ramPct = if (snap.ramTotalMb > 0) (snap.ramUsedMb.toFloat() / snap.ramTotalMb).coerceIn(0f, 1f) else 0f
                            val ramFreeMb = (snap.ramTotalMb - snap.ramUsedMb).coerceAtLeast(0L)
                            val storageUsedGb = (snap.storageTotalGb - snap.storageFreeGb).coerceAtLeast(0.0)
                            val storagePct = if (snap.storageTotalGb > 0) (storageUsedGb / snap.storageTotalGb).toFloat().coerceIn(0f, 1f) else 0f
                            val healthLabel = when {
                                ramPct > 0.90f || storagePct > 0.92f -> "Attention"
                                ramPct > 0.78f || storagePct > 0.85f -> "Moderate Load"
                                else -> "Healthy"
                            }
                            val healthColor = when (healthLabel) {
                                "Healthy" -> Color(0xFF34D399)
                                "Moderate Load" -> Color(0xFFFBBF24)
                                else -> Color(0xFFF87171)
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SectionHeader("Device Health & Storage")
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(healthColor.copy(alpha = 0.18f))
                                                .border(1.dp, healthColor.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Text(healthLabel, color = healthColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    SmallChipButton("↻ Refresh", false, accentColor) { healthTick++ }
                                }
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    DonutStatCard(
                                        title = "Memory (RAM)",
                                        percent = ramPct,
                                        subtitle = "${snap.ramUsedMb} / ${snap.ramTotalMb} MB used\n$ramFreeMb MB free",
                                        ringColor = if (ramPct > 0.90f) Color(0xFFF87171) else if (ramPct > 0.78f) Color(0xFFFBBF24) else accentColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    DonutStatCard(
                                        title = "Internal Storage",
                                        percent = storagePct,
                                        subtitle = "${String.format("%.1f", storageUsedGb)} / ${snap.storageTotalGb} GB used\n${snap.storageFreeGb} GB free",
                                        ringColor = if (storagePct > 0.90f) Color(0xFFF87171) else if (storagePct > 0.82f) Color(0xFFFBBF24) else Color(0xFF34D399),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    InfoMiniCard("Device", snap.deviceModel, Modifier.weight(1f))
                                    InfoMiniCard("OS", "${snap.androidVersion} (API ${android.os.Build.VERSION.SDK_INT})", Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    InfoMiniCard("Local IP / Panel", panelUrl, Modifier.weight(1f))
                                    InfoMiniCard("Uptime", snap.uptimeFormatted, Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (qrBitmap != null) {
                                        Image(
                                            bitmap = qrBitmap,
                                            contentDescription = "QR Code",
                                            modifier = Modifier.size(96.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Remote Web Control Panel", color = accentColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                        Text(panelUrl, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Scan or open on phone/PC for Drawingboard, banner library, ZIP backups & Multi-TV Push.", color = Color.White.copy(0.68f), fontSize = 11.sp)
                                    }
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SmallChipButton("Set as Default Home", true, accentColor) {
                                        showDefaultHomeGuide = true
                                    }
                                    SmallChipButton("Reset Widgets to Default", false, Color(0xFFF59E0B)) {
                                        onUpdateConfig { c -> c.copy(widgets = defaultWidgets()) }
                                    }
                                }
                            }
                            item {
                                val a11yEnabled = HomeRedirectAccessibilityService.isServiceEnabled(context)
                                val overlayGranted = HomeRedirectAccessibilityService.canDrawOverlays(context)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "Locked Devices (Fire TV Stick / Google TV)",
                                        color = accentColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "If this device blocks changing the default Home app, enable Accessibility Override so AuraTV automatically replaces the stock launcher when Home is pressed.",
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 11.sp
                                    )
                                    ToggleSettingRow(
                                        title = "Override Stock Home (Accessibility)",
                                        checked = config.theme.overrideStockHome,
                                        accentColor = accentColor,
                                        onToggle = {
                                            onUpdateConfig { c ->
                                                c.copy(theme = c.theme.copy(overrideStockHome = !c.theme.overrideStockHome))
                                            }
                                        }
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        InfoMiniCard(
                                            label = "Accessibility Service",
                                            value = if (a11yEnabled) "Enabled ✓" else "Not Enabled",
                                            modifier = Modifier.weight(1f)
                                        )
                                        InfoMiniCard(
                                            label = "Boot Overlay Permission",
                                            value = if (overlayGranted) "Granted ✓" else "Not Granted",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SmallChipButton("Accessibility Settings", a11yEnabled, accentColor) {
                                            runCatching {
                                                context.startActivity(
                                                    android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                        SmallChipButton("Allow Display Over Apps", overlayGranted, accentColor) {
                                            runCatching {
                                                context.startActivity(
                                                    android.content.Intent(
                                                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                        android.net.Uri.parse("package:${context.packageName}")
                                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        "Open the Web Panel ($panelUrl) → Health & Sync for copyable ADB commands for Fire OS 7/8 & Android 13+.",
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            item {
                                val scope = rememberCoroutineScope()
                                var otaStatus by remember { mutableStateOf<String?>(null) }
                                var otaApkUrl by remember { mutableStateOf<String?>(null) }
                                var otaReleaseUrl by remember { mutableStateOf<String?>(null) }
                                var otaChecking by remember { mutableStateOf(false) }
                                var otaDownloading by remember { mutableStateOf(false) }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Updates (GitHub / Gitea Releases OTA)",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Current version: v${com.auratv.launcher.BuildConfig.VERSION_NAME} • Repo: ${config.theme.otaRepo.ifBlank { "Not configured (set in Web Panel)" }}",
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 11.sp
                                    )
                                    if (otaStatus != null) {
                                        Text(
                                            otaStatus!!,
                                            color = if (otaApkUrl != null || otaReleaseUrl != null) Color(0xFF34D399) else Color.White.copy(alpha = 0.8f),
                                            fontSize = 12.sp
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SmallChipButton(
                                            text = if (otaChecking) "Checking..." else "Check for Updates",
                                            highlighted = true,
                                            accentColor = accentColor,
                                            onClick = {
                                                if (otaChecking || otaDownloading) return@SmallChipButton
                                                otaChecking = true
                                                scope.launch {
                                                    val res = com.auratv.launcher.util.OtaUpdateHelper.checkGitHubRelease(
                                                        config.theme.otaRepo,
                                                        com.auratv.launcher.BuildConfig.VERSION_NAME
                                                    )
                                                    otaChecking = false
                                                    if (res.error != null) {
                                                        otaStatus = res.error
                                                        otaApkUrl = null
                                                        otaReleaseUrl = null
                                                    } else if (res.updateAvailable) {
                                                        otaStatus = "Update available: v${res.latestTag}"
                                                        otaApkUrl = res.apkDownloadUrl
                                                        otaReleaseUrl = res.releaseUrl
                                                    } else {
                                                        otaStatus = "Up to date (v${res.latestTag ?: res.currentVersion})"
                                                        otaApkUrl = null
                                                        otaReleaseUrl = null
                                                    }
                                                }
                                            }
                                        )
                                        if (otaApkUrl != null) {
                                            SmallChipButton(
                                                text = if (otaDownloading) "Downloading..." else "Download & Install",
                                                highlighted = true,
                                                accentColor = Color(0xFF34D399),
                                                onClick = {
                                                    if (otaDownloading) return@SmallChipButton
                                                    otaDownloading = true
                                                    otaStatus = "Downloading APK..."
                                                    scope.launch {
                                                        val err = com.auratv.launcher.util.OtaUpdateHelper.downloadAndInstallApk(
                                                            context,
                                                            otaApkUrl!!
                                                        ) { pct -> otaStatus = "Downloading APK... $pct%" }
                                                        otaDownloading = false
                                                        otaStatus = err ?: "Installer launched ✓"
                                                    }
                                                }
                                            )
                                        } else if (otaReleaseUrl != null) {
                                            SmallChipButton("Open Release Page", false, Color(0xFF34D399)) {
                                                runCatching {
                                                    context.startActivity(
                                                        android.content.Intent(
                                                            android.content.Intent.ACTION_VIEW,
                                                            android.net.Uri.parse(otaReleaseUrl)
                                                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDefaultHomeGuide) {
        DefaultHomeGuideDialog(
            accentColor = accentColor,
            onDismiss = { showDefaultHomeGuide = false }
        )
    }
}

@Composable
private fun InfoMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun DonutStatCard(
    title: String,
    percent: Float,
    subtitle: String,
    ringColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * percent.coerceIn(0f, 1f),
                    useCenter = false,
                    style = stroke
                )
            }
            Text(
                text = "${(percent * 100).toInt()}%",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun SettingsNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    focused -> accentColor.copy(alpha = 0.28f)
                    selected -> Color.White.copy(alpha = 0.10f)
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = when {
                    focused -> accentColor
                    selected -> accentColor.copy(alpha = 0.45f)
                    else -> Color.Transparent
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, null, tint = if (focused || selected) accentColor else Color.White.copy(0.7f), modifier = Modifier.size(18.dp))
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = if (focused || selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    checked: Boolean,
    accentColor: Color,
    onToggle: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (focused) accentColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
            .border(if (focused) 2.dp else 1.dp, if (focused) accentColor else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable(interactionSource = src, indication = null, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (checked) accentColor else Color.White.copy(alpha = 0.15f))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (checked) "ON" else "OFF",
                color = if (checked) Color(0xFF05101A) else Color.White.copy(0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CycleSettingRow(
    title: String,
    valueText: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (focused) accentColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
            .border(if (focused) 2.dp else 1.dp, if (focused) accentColor else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(valueText, color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StepperSettingRow(
    title: String,
    valueText: String,
    accentColor: Color,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallChipButton("−", false, accentColor, onDecrease)
            Text(valueText, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(56.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            SmallChipButton("+", false, accentColor, onIncrease)
        }
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    selectedHex: String,
    colors: List<String>,
    accentColor: Color,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEach { hex ->
                val src = remember { MutableInteractionSource() }
                val focused by src.collectIsFocusedAsState()
                val isSelected = selectedHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(if (focused) 30.dp else 26.dp)
                        .clip(CircleShape)
                        .background(parseColorHex(hex))
                        .border(
                            width = if (focused) 3.dp else if (isSelected) 2.dp else 1.dp,
                            color = if (focused || isSelected) accentColor else Color.White.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .clickable(interactionSource = src, indication = null) { onSelect(hex) }
                )
            }
        }
    }
}

@Composable
private fun SmallChipButton(
    text: String,
    highlighted: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    focused -> accentColor.copy(alpha = 0.32f)
                    highlighted -> accentColor.copy(alpha = 0.18f)
                    else -> Color.White.copy(alpha = 0.08f)
                }
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused || highlighted) accentColor else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
