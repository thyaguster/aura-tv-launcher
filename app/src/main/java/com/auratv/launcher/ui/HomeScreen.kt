package com.auratv.launcher.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auratv.launcher.AuraLauncherApp
import com.auratv.launcher.data.FootballMatch
import com.auratv.launcher.data.WeatherSnapshot
import com.auratv.launcher.data.model.AppTileConfig
import com.auratv.launcher.data.model.RowConfig
import com.auratv.launcher.data.model.RowStyle
import com.auratv.launcher.data.model.WidgetSlot
import com.auratv.launcher.data.model.WidgetType
import com.auratv.launcher.ui.components.AppTileCard
import com.auratv.launcher.ui.components.ClockWidget
import com.auratv.launcher.ui.components.FootballFixturesWidget
import com.auratv.launcher.ui.components.NativeAndroidWidgetView
import com.auratv.launcher.ui.components.QuickMenuDialog
import com.auratv.launcher.ui.components.SystemStatusWidget
import com.auratv.launcher.ui.components.TileContextDialog
import com.auratv.launcher.ui.components.WallpaperBackground
import com.auratv.launcher.ui.components.WeatherWidget
import com.auratv.launcher.ui.theme.AuraTVTheme
import com.auratv.launcher.ui.theme.parseColorHex
import com.auratv.launcher.util.DeviceInfoHelper
import kotlinx.coroutines.delay

private data class ContextMenuTarget(
    val rowId: String,
    val index: Int,
    val rowSize: Int,
    val tile: AppTileConfig,
    val label: String
)

@Composable
fun HomeScreen(
    app: AuraLauncherApp,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    onPickAndroidWidget: () -> Unit,
    onStartVoiceSearch: () -> Unit = {},
    voiceSearchResult: String? = null,
    onVoiceResultConsumed: () -> Unit = {},
    showQuickMenuSignal: Int,
    showAllAppsSignal: Int = 0,
    backPressSignal: Int = 0,
    homeIntentSignal: Int = 0,
    windowFocusSignal: Int = 0
) {
    val context = LocalContext.current
    val config by app.configRepository.config.collectAsState()
    val installedApps by app.configRepository.installedApps.collectAsState()
    val imageVersion by app.configRepository.imageVersion.collectAsState()
    val refreshSignal by app.widgetRefreshSignal.collectAsState()

    val appLabelMap = remember(installedApps) {
        installedApps.associate { it.packageName to it.label }
    }
    val accentColor = remember(config.theme.accentColorHex) {
        parseColorHex(config.theme.accentColorHex, Color(0xFF38BDF8))
    }

    // Live widget data
    val footballWidget = remember(config.widgets) {
        config.widgets.firstOrNull { it.type == WidgetType.FOOTBALL && it.enabled }
    }
    val weatherWidget = remember(config.widgets) {
        config.widgets.firstOrNull { it.type == WidgetType.WEATHER && it.enabled }
    }

    var matches by remember { mutableStateOf<List<FootballMatch>>(emptyList()) }
    var matchesLoading by remember { mutableStateOf(false) }
    var weather by remember { mutableStateOf<WeatherSnapshot?>(null) }

    LaunchedEffect(footballWidget?.football, refreshSignal) {
        val fw = footballWidget ?: return@LaunchedEffect
        while (true) {
            matchesLoading = true
            matches = app.widgetDataService.fetchFootballMatches(fw.football)
            matchesLoading = false
            delay(fw.football.refreshMinutes.coerceAtLeast(1) * 60_000L)
        }
    }

    LaunchedEffect(weatherWidget?.weather, refreshSignal) {
        val ww = weatherWidget ?: return@LaunchedEffect
        while (true) {
            weather = app.widgetDataService.fetchWeather(ww.weather)
            delay(ww.weather.refreshMinutes.coerceAtLeast(5) * 60_000L)
        }
    }

    var showQuickMenu by remember { mutableStateOf(false) }
    var showLocalSettings by remember { mutableStateOf(false) }
    var settingsInitialTab by remember { mutableStateOf(com.auratv.launcher.ui.components.SettingsTab.CLOCK) }
    var showWeatherDetail by remember { mutableStateOf(false) }
    var showFixturesDetail by remember { mutableStateOf(false) }
    var contextTarget by remember { mutableStateOf<ContextMenuTarget?>(null) }
    var bannerPickerTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var allAppsContextTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    // All Apps slide-up drawer state (kept separate from the fixed Home screen so nothing ever shifts or scrolls!)
    var showAllAppsSheet by remember { mutableStateOf(false) }
    var drawerQuery by remember { mutableStateOf("") }
    var drawerFilter by remember { mutableStateOf(com.auratv.launcher.ui.components.AppDrawerFilter.ALL) }
    val pinnedPackages = remember(config.rows) {
        config.rows.flatMap { r -> r.items.filterNot { it.hidden }.map { it.packageName } }.toSet()
    }
    val hiddenSet = remember(config.theme.hiddenAllAppsPackages) {
        config.theme.hiddenAllAppsPackages.toSet()
    }
    val recentOrder = remember(config.theme.recentLaunchedPackages) {
        config.theme.recentLaunchedPackages.withIndex().associate { it.value to it.index }
    }
    val filteredDrawerApps = remember(installedApps, drawerQuery, drawerFilter, pinnedPackages, hiddenSet, recentOrder) {
        val q = drawerQuery.trim().lowercase()
        val base = installedApps.filter { info ->
            val isHidden = info.packageName in hiddenSet
            val matchFilter = when (drawerFilter) {
                com.auratv.launcher.ui.components.AppDrawerFilter.ALL -> !isHidden
                com.auratv.launcher.ui.components.AppDrawerFilter.RECENT -> !isHidden && info.packageName in recentOrder
                com.auratv.launcher.ui.components.AppDrawerFilter.TV -> !isHidden && info.isLeanback
                com.auratv.launcher.ui.components.AppDrawerFilter.SIDELOADED -> !isHidden && !info.isLeanback
                com.auratv.launcher.ui.components.AppDrawerFilter.UNPINNED -> !isHidden && info.packageName !in pinnedPackages
                com.auratv.launcher.ui.components.AppDrawerFilter.HIDDEN -> isHidden
            }
            val matchQuery = q.isEmpty() ||
                info.label.lowercase().contains(q) ||
                info.packageName.lowercase().contains(q)
            matchFilter && matchQuery
        }
        if (drawerFilter == com.auratv.launcher.ui.components.AppDrawerFilter.RECENT) {
            base.sortedBy { recentOrder[it.packageName] ?: Int.MAX_VALUE }
        } else {
            base
        }
    }

    LaunchedEffect(voiceSearchResult) {
        if (!voiceSearchResult.isNullOrBlank()) {
            drawerQuery = voiceSearchResult
            showAllAppsSheet = true
            onVoiceResultConsumed()
        }
    }

    // Back-button focus toggle: normally D-pad stays strictly on app cards;
    // pressing Back unlocks the top widget/menu controls (and pressing Back again returns to apps).
    var topControlsUnlocked by remember { mutableStateOf(false) }
    // Remember last focused app tile so returning from an app or pressing Back lands right back on it
    var lastFocusedTileKey by remember { mutableStateOf<String?>(null) }
    val tileFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val firstAppFocus = remember { FocusRequester() }
    val topBarFocus = remember { FocusRequester() }
    val allAppsFirstFocus = remember { FocusRequester() }
    val lockToApps = config.theme.focusLockApps && !topControlsUnlocked

    LaunchedEffect(showAllAppsSheet) {
        if (showAllAppsSheet) {
            delay(120L)
            runCatching { allAppsFirstFocus.requestFocus() }
        }
    }

    fun focusLastOrFirstApp() {
        val last = lastFocusedTileKey?.let { tileFocusRequesters[it] }
        val focused = last != null && runCatching { last.requestFocus() }.isSuccess
        if (!focused) {
            runCatching { firstAppFocus.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        if (config.theme.focusLockApps) {
            focusLastOrFirstApp()
        }
    }

    LaunchedEffect(homeIntentSignal) {
        if (homeIntentSignal > 0) {
            showAllAppsSheet = false
            showQuickMenu = false
            showLocalSettings = false
            showWeatherDetail = false
            showFixturesDetail = false
            contextTarget = null
            bannerPickerTarget = null
            allAppsContextTarget = null
            topControlsUnlocked = false
            delay(80L)
            focusLastOrFirstApp()
        }
    }

    LaunchedEffect(windowFocusSignal) {
        if (windowFocusSignal > 0 &&
            !showAllAppsSheet &&
            !showQuickMenu &&
            !showLocalSettings &&
            !showWeatherDetail &&
            !showFixturesDetail &&
            contextTarget == null &&
            !topControlsUnlocked
        ) {
            delay(80L)
            focusLastOrFirstApp()
        }
    }

    LaunchedEffect(showQuickMenuSignal) {
        if (showQuickMenuSignal > 0) showQuickMenu = true
    }

    LaunchedEffect(showAllAppsSignal) {
        if (showAllAppsSignal > 0) showAllAppsSheet = true
    }

    LaunchedEffect(backPressSignal) {
        if (backPressSignal > 0) {
            when {
                showAllAppsSheet -> {
                    showAllAppsSheet = false
                    focusLastOrFirstApp()
                }
                config.theme.focusLockApps -> {
                    topControlsUnlocked = !topControlsUnlocked
                    if (topControlsUnlocked) runCatching { topBarFocus.requestFocus() }
                    else focusLastOrFirstApp()
                }
            }
        }
    }

    val panelIp = remember(refreshSignal) { DeviceInfoHelper.getLocalIpAddress() }
    val panelUrl = "http://$panelIp:${config.serverPort}"
    val showLockedDeviceHint = remember(config.theme.overrideStockHome, windowFocusSignal) {
        !config.theme.overrideStockHome &&
            com.auratv.launcher.service.HomeRedirectAccessibilityService.isKnownLockedBrand() &&
            !com.auratv.launcher.service.HomeRedirectAccessibilityService.isDefaultHome(context)
    }

    var pendingPinAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun launchApp(pkg: String) {
        val doLaunch = {
            if (pkg.startsWith("http://", ignoreCase = true) || pkg.startsWith("https://", ignoreCase = true)) {
                val urlIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(pkg)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(urlIntent) }
            } else {
                val intent = app.appDiscovery.getLaunchIntent(pkg)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    app.configRepository.updateConfig { cfg ->
                        val updated = (listOf(pkg) + cfg.theme.recentLaunchedPackages.filterNot { it == pkg }).take(30)
                        cfg.copy(theme = cfg.theme.copy(recentLaunchedPackages = updated))
                    }
                    runCatching { context.startActivity(intent) }
                }
            }
        }
        val pin = config.theme.pinCode?.takeIf { it.isNotBlank() }
        if (pin != null && pkg in config.theme.lockedPackages) {
            val label = appLabelMap[pkg] ?: pkg
            pendingPinAction = "Enter PIN to open $label" to { doLaunch() }
        } else {
            doLaunch()
        }
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, config.theme.uiScale) {
        val factor = config.theme.uiScale.coerceIn(0.85f, 1.15f)
        Density(
            density = baseDensity.density * factor,
            fontScale = baseDensity.fontScale * factor
        )
    }
    val safeMargin = config.theme.safeMarginDp.coerceIn(0, 48).dp

    AuraTVTheme(accentColor = accentColor) {
        CompositionLocalProvider(LocalDensity provides scaledDensity) {
        Box(modifier = Modifier.fillMaxSize()) {
            WallpaperBackground(
                theme = config.theme,
                accentColor = accentColor,
                uploadedWallpaperFile = app.configRepository.customWallpaperFile,
                imageVersion = imageVersion
            )

            if (config.useFreeLayout && config.canvasLayout.isNotEmpty()) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(safeMargin)) {
                    val totalW = maxWidth
                    val totalH = maxHeight

                    // Widgets positioned on the 16:9 drawingboard
                    config.widgets.filter { it.enabled }.forEach { w ->
                        val rect = config.canvasLayout["widget:${w.id}"] ?: return@forEach
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = totalW * (rect.xPct / 100f),
                                    y = totalH * (rect.yPct / 100f)
                                )
                                .width(totalW * (rect.wPct.coerceIn(10f, 100f) / 100f))
                                .heightIn(max = totalH * (rect.hPct.coerceIn(8f, 100f) / 100f))
                        ) {
                            when (w.type) {
                                WidgetType.CLOCK -> ClockWidget(theme = config.theme)
                                WidgetType.WEATHER -> WeatherWidget(
                                    cityName = w.weather.cityName,
                                    weather = weather,
                                    glassOpacity = w.opacityOverride ?: config.theme.widgetOpacity,
                                    accentColor = accentColor,
                                    showFrame = w.showFrameOverride ?: config.theme.showWidgetFrame,
                                    onClick = { showWeatherDetail = true }
                                )
                                WidgetType.SYSTEM_STATUS -> SystemStatusWidget(
                                    serverPort = config.serverPort,
                                    glassOpacity = w.opacityOverride ?: config.theme.widgetOpacity,
                                    accentColor = accentColor,
                                    showPanelBadge = config.theme.showPanelBadge,
                                    showFrame = w.showFrameOverride ?: config.theme.showWidgetFrame,
                                    onClick = {
                                        settingsInitialTab = com.auratv.launcher.ui.components.SettingsTab.REMOTE
                                        showLocalSettings = true
                                    }
                                )
                                WidgetType.FOOTBALL -> FootballFixturesWidget(
                                    matches = matches,
                                    loading = matchesLoading,
                                    glassOpacity = w.opacityOverride ?: config.theme.widgetOpacity,
                                    accentColor = accentColor,
                                    showFrame = w.showFrameOverride ?: config.theme.showWidgetFrame,
                                    showRowBg = config.theme.showMatchRowBg,
                                    showHeader = config.theme.showFixturesHeader,
                                    onClick = { showFixturesDetail = true }
                                )
                                WidgetType.ANDROID_WIDGET -> NativeAndroidWidgetView(
                                    settings = w.androidWidget,
                                    appWidgetHost = appWidgetHost,
                                    appWidgetManager = appWidgetManager,
                                    glassOpacity = config.theme.widgetOpacity
                                )
                            }
                        }
                    }

                    // App rows positioned on the 16:9 drawingboard
                    config.rows.forEach { row ->
                        val visibleItems = row.items.filterNot { it.hidden }
                        if (visibleItems.isEmpty()) return@forEach
                        val rect = config.canvasLayout["row:${row.id}"] ?: return@forEach
                        if (rect.wPct <= 0f) return@forEach
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = totalW * (rect.xPct / 100f),
                                    y = totalH * (rect.yPct / 100f)
                                )
                                .width(totalW * (rect.wPct.coerceIn(20f, 100f) / 100f))
                        ) {
                            AppRowSection(
                                row = row,
                                visibleItems = visibleItems,
                                app = app,
                                appLabelMap = appLabelMap,
                                accentColor = accentColor,
                                theme = config.theme,
                                imageVersion = imageVersion,
                                onLaunch = ::launchApp,
                                tileFocusRequesters = tileFocusRequesters,
                                onTileFocused = { key ->
                                    lastFocusedTileKey = key
                                    if (topControlsUnlocked) topControlsUnlocked = false
                                },
                                onLongPress = { idx, tile, label ->
                                    contextTarget = ContextMenuTarget(
                                        rowId = row.id,
                                        index = idx,
                                        rowSize = visibleItems.size,
                                        tile = tile,
                                        label = label
                                    )
                                }
                            )
                        }
                    }

                    // Always keep a compact Menu trigger accessible in Drawingboard mode
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                    ) {
                        SettingsIconButton(
                            accentColor = accentColor,
                            onClick = { showQuickMenu = true }
                        )
                    }
                }
            } else if (!showAllAppsSheet) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = 44.dp + safeMargin,
                        vertical = 14.dp + safeMargin
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Widget Area (bounded height so widgets can never overlap or push app rows off-screen)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 276.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                        val leftWidgets = config.widgets
                            .filter { it.enabled && it.slot == WidgetSlot.LEFT }
                            .sortedBy { it.order }
                        val rightWidgets = config.widgets
                            .filter { it.enabled && it.slot == WidgetSlot.RIGHT }
                            .sortedBy { it.order }

                        Column(
                            modifier = Modifier.weight(0.46f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            leftWidgets.forEach { w ->
                                when (w.type) {
                                    WidgetType.CLOCK -> ClockWidget(theme = config.theme)
                                    WidgetType.WEATHER -> Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        WeatherWidget(
                                            cityName = w.weather.cityName,
                                            weather = weather,
                                            glassOpacity = w.opacityOverride ?: config.theme.widgetOpacity,
                                            accentColor = accentColor,
                                            showFrame = w.showFrameOverride ?: config.theme.showWidgetFrame,
                                            onClick = if (lockToApps) null else { { showWeatherDetail = true } }
                                        )
                                        SettingsIconButton(
                                            accentColor = accentColor,
                                            enabled = !lockToApps,
                                            onClick = { showQuickMenu = true },
                                            modifier = Modifier.focusRequester(topBarFocus)
                                        )
                                    }
                                    WidgetType.SYSTEM_STATUS -> SystemStatusWidget(
                                        serverPort = config.serverPort,
                                        glassOpacity = w.opacityOverride ?: config.theme.widgetOpacity,
                                        accentColor = accentColor,
                                        showPanelBadge = config.theme.showPanelBadge,
                                        showFrame = w.showFrameOverride ?: config.theme.showWidgetFrame,
                                        onClick = if (lockToApps) null else {
                                            {
                                                settingsInitialTab = com.auratv.launcher.ui.components.SettingsTab.REMOTE
                                                showLocalSettings = true
                                            }
                                        }
                                    )
                                    WidgetType.FOOTBALL -> FootballFixturesWidget(
                                        matches = matches,
                                        loading = matchesLoading,
                                        glassOpacity = w.opacityOverride ?: config.theme.widgetOpacity,
                                        accentColor = accentColor,
                                        showFrame = w.showFrameOverride ?: config.theme.showWidgetFrame,
                                        showRowBg = config.theme.showMatchRowBg,
                                        showHeader = config.theme.showFixturesHeader,
                                        onClick = if (lockToApps) null else { { showFixturesDetail = true } },
                                        modifier = Modifier.heightIn(max = 272.dp)
                                    )
                                    WidgetType.ANDROID_WIDGET -> NativeAndroidWidgetView(
                                        settings = w.androidWidget,
                                        appWidgetHost = appWidgetHost,
                                        appWidgetManager = appWidgetManager,
                                        glassOpacity = config.theme.widgetOpacity
                                    )
                                }
                            }
                            if (leftWidgets.none { it.type == WidgetType.WEATHER }) {
                                SettingsIconButton(
                                    accentColor = accentColor,
                                    onClick = { showQuickMenu = true }
                                )
                            }
                        }

                        Spacer(Modifier.width(24.dp))

                        Column(
                            modifier = Modifier.weight(0.54f),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rightWidgets.forEach { w ->
                                when (w.type) {
                                    WidgetType.FOOTBALL -> FootballFixturesWidget(
                                        matches = matches,
                                        loading = matchesLoading,
                                        glassOpacity = w.opacityOverride ?: config.theme.widgetOpacity,
                                        accentColor = accentColor,
                                        showFrame = w.showFrameOverride ?: config.theme.showWidgetFrame,
                                        showRowBg = config.theme.showMatchRowBg,
                                        showHeader = config.theme.showFixturesHeader,
                                        onClick = if (lockToApps) null else { { showFixturesDetail = true } },
                                        modifier = Modifier.heightIn(max = 272.dp)
                                    )
                                    WidgetType.WEATHER -> WeatherWidget(
                                        cityName = w.weather.cityName,
                                        weather = weather,
                                        glassOpacity = w.opacityOverride ?: config.theme.widgetOpacity,
                                        accentColor = accentColor,
                                        showFrame = w.showFrameOverride ?: config.theme.showWidgetFrame,
                                        onClick = if (lockToApps) null else { { showWeatherDetail = true } },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    WidgetType.SYSTEM_STATUS -> SystemStatusWidget(
                                        serverPort = config.serverPort,
                                        glassOpacity = w.opacityOverride ?: config.theme.widgetOpacity,
                                        accentColor = accentColor,
                                        showPanelBadge = config.theme.showPanelBadge,
                                        showFrame = w.showFrameOverride ?: config.theme.showWidgetFrame,
                                        onClick = if (lockToApps) null else {
                                            {
                                                settingsInitialTab = com.auratv.launcher.ui.components.SettingsTab.REMOTE
                                                showLocalSettings = true
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    WidgetType.CLOCK -> ClockWidget(theme = config.theme)
                                    WidgetType.ANDROID_WIDGET -> NativeAndroidWidgetView(
                                        settings = w.androidWidget,
                                        appWidgetHost = appWidgetHost,
                                        appWidgetManager = appWidgetManager,
                                        glassOpacity = config.theme.widgetOpacity
                                    )
                                }
                            }
                        }
                    }

                // App Rows (Hero, Dock, Custom Rows) — fixed on screen so nothing shifts or centers unexpectedly
                val visibleRows = config.rows.filter { r -> r.items.any { !it.hidden } }
                val firstRowId = visibleRows.firstOrNull()?.id
                val lastRowId = visibleRows.lastOrNull()?.id
                visibleRows.forEach { row ->
                    val visibleItems = row.items.filterNot { it.hidden }
                    Box(
                        modifier = Modifier.onPreviewKeyEvent { ev ->
                            if (config.theme.showAllAppsBelowDock &&
                                !showAllAppsSheet &&
                                row.id == lastRowId &&
                                ev.type == KeyEventType.KeyDown &&
                                ev.key == Key.DirectionDown
                            ) {
                                showAllAppsSheet = true
                                true
                            } else {
                                false
                            }
                        }
                    ) {
                        AppRowSection(
                            row = row,
                            visibleItems = visibleItems,
                            app = app,
                            appLabelMap = appLabelMap,
                            accentColor = accentColor,
                            theme = config.theme,
                            imageVersion = imageVersion,
                            firstTileFocusRequester = if (row.id == firstRowId) firstAppFocus else null,
                            onLaunch = ::launchApp,
                            tileFocusRequesters = tileFocusRequesters,
                            onTileFocused = { key ->
                                lastFocusedTileKey = key
                                if (topControlsUnlocked) topControlsUnlocked = false
                            },
                            onLongPress = { idx, tile, label ->
                                contextTarget = ContextMenuTarget(
                                    rowId = row.id,
                                    index = idx,
                                    rowSize = visibleItems.size,
                                    tile = tile,
                                    label = label
                                )
                            }
                        )
                    }
                }
            }
            }

            // Full-screen slide-up All Apps drawer (only visible when pressing Down past Quick Dock!)
            AnimatedVisibility(
                visible = showAllAppsSheet,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                @OptIn(ExperimentalFoundationApi::class)
                val tvBringIntoViewSpec = com.auratv.launcher.ui.components.rememberTvBringIntoViewSpec()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF06090F).copy(alpha = 0.96f))
                        .padding(
                            horizontal = (36.dp + safeMargin),
                            vertical = (16.dp + safeMargin)
                        )
                ) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                        com.auratv.launcher.ui.components.AllAppsHeader(
                            totalCount = filteredDrawerApps.size,
                            query = drawerQuery,
                            activeFilter = drawerFilter,
                            accentColor = accentColor,
                            onQueryChange = { drawerQuery = it },
                            onFilterChange = { drawerFilter = it },
                            onVoiceSearch = onStartVoiceSearch
                        )
                    }
                    @OptIn(ExperimentalFoundationApi::class)
                    CompositionLocalProvider(LocalBringIntoViewSpec provides tvBringIntoViewSpec) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp, start = 8.dp, end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val chunks = filteredDrawerApps.chunked(6)
                            if (chunks.isEmpty()) {
                                item(key = "sheet_empty") {
                                    Text(
                                        text = "No apps match your search/filter.",
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(vertical = 24.dp)
                                    )
                                }
                            } else {
                                itemsIndexed(chunks, key = { idx, _ -> "sheet_row_$idx" }) { rowIdx, chunk ->
                                    com.auratv.launcher.ui.components.AllAppsGridRow(
                                        appsChunk = chunk,
                                        columns = 6,
                                        app = app,
                                        theme = config.theme,
                                        accentColor = accentColor,
                                        imageVersion = imageVersion,
                                        firstTileFocusRequester = if (rowIdx == 0) allAppsFirstFocus else null,
                                        onLaunch = { pkg ->
                                            showAllAppsSheet = false
                                            launchApp(pkg)
                                        },
                                        onPinToFirstRow = { pkg ->
                                            val label = appLabelMap[pkg] ?: pkg
                                            allAppsContextTarget = pkg to label
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showLockedDeviceHint && !showAllAppsSheet && !showQuickMenu && !showLocalSettings) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp + safeMargin, end = 44.dp + safeMargin)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF0F172A).copy(alpha = 0.85f))
                        .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Not Default Home • Press Menu → Settings → Remote & Health",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            pendingPinAction?.let { (pinTitle, action) ->
                com.auratv.launcher.ui.components.PinPromptDialog(
                    title = pinTitle,
                    expectedPin = config.theme.pinCode.orEmpty(),
                    accentColor = accentColor,
                    onSuccess = {
                        pendingPinAction = null
                        action()
                    },
                    onDismiss = { pendingPinAction = null }
                )
            }

            if (showQuickMenu) {
                QuickMenuDialog(
                    panelUrl = panelUrl,
                    accentColor = accentColor,
                    installedApps = installedApps,
                    appDiscovery = app.appDiscovery,
                    imageVersion = imageVersion,
                    rows = config.rows,
                    savedPresets = config.savedPresets,
                    onApplyPreset = { preset ->
                        app.configRepository.updateConfig { it.copy(theme = preset.theme) }
                    },
                    onDismiss = { showQuickMenu = false },
                    onLaunchApp = ::launchApp,
                    onPinToRow = { pkg, rowId ->
                        app.configRepository.moveTileToRow(pkg, rowId)
                    },
                    onPickAndroidWidget = onPickAndroidWidget,
                    onRefreshWidgets = { app.triggerWidgetRefresh() },
                    onOpenLocalSettings = {
                        val pin = config.theme.pinCode?.takeIf { it.isNotBlank() }
                        if (pin != null && config.theme.lockSettingsWithPin) {
                            pendingPinAction = "Enter PIN for Settings" to {
                                settingsInitialTab = com.auratv.launcher.ui.components.SettingsTab.CLOCK
                                showLocalSettings = true
                            }
                        } else {
                            settingsInitialTab = com.auratv.launcher.ui.components.SettingsTab.CLOCK
                            showLocalSettings = true
                        }
                    }
                )
            }

            if (showLocalSettings) {
                com.auratv.launcher.ui.components.LocalSettingsDialog(
                    config = config,
                    panelUrl = panelUrl,
                    accentColor = accentColor,
                    initialTab = settingsInitialTab,
                    onUpdateConfig = { transform -> app.configRepository.updateConfig(transform) },
                    onPickAndroidWidget = onPickAndroidWidget,
                    onRefreshWidgets = { app.triggerWidgetRefresh() },
                    onDismiss = { showLocalSettings = false }
                )
            }

            if (showWeatherDetail) {
                com.auratv.launcher.ui.components.WeatherDetailDialog(
                    cityName = weatherWidget?.weather?.cityName ?: "Weather",
                    weather = weather,
                    accentColor = accentColor,
                    onRefresh = { app.triggerWidgetRefresh() },
                    onDismiss = { showWeatherDetail = false }
                )
            }

            if (showFixturesDetail && footballWidget != null) {
                com.auratv.launcher.ui.components.FixturesDetailDialog(
                    matches = matches,
                    leagues = footballWidget.football.leagues,
                    favoritesOnly = footballWidget.football.onlyFavorites,
                    loading = matchesLoading,
                    accentColor = accentColor,
                    onToggleFavoritesOnly = {
                        app.configRepository.updateConfig { cfg ->
                            cfg.copy(
                                widgets = cfg.widgets.map {
                                    if (it.id == footballWidget.id) {
                                        it.copy(football = it.football.copy(onlyFavorites = !it.football.onlyFavorites))
                                    } else it
                                }
                            )
                        }
                    },
                    onRefresh = { app.triggerWidgetRefresh() },
                    onDismiss = { showFixturesDetail = false }
                )
            }

            contextTarget?.let { target ->
                TileContextDialog(
                    appLabel = target.label,
                    packageName = target.tile.packageName,
                    rowId = target.rowId,
                    index = target.index,
                    rowSize = target.rowSize,
                    rows = config.rows,
                    accentColor = accentColor,
                    onDismiss = { contextTarget = null },
                    onMoveLeft = {
                        app.configRepository.moveTileInRow(target.rowId, target.index, target.index - 1)
                    },
                    onMoveRight = {
                        app.configRepository.moveTileInRow(target.rowId, target.index, target.index + 1)
                    },
                    onMoveToRow = { newRowId ->
                        app.configRepository.moveTileToRow(target.tile.packageName, newRowId)
                    },
                    onChangeBanner = {
                        bannerPickerTarget = target.tile.packageName to target.label
                    },
                    onRemove = {
                        app.configRepository.removeTileFromRow(target.rowId, target.tile.packageName)
                    },
                    onHide = {
                        app.configRepository.setTileHidden(target.tile.packageName, true)
                    },
                    showPinLockOption = !config.theme.pinCode.isNullOrBlank(),
                    isPinLocked = target.tile.packageName in config.theme.lockedPackages,
                    onTogglePinLock = {
                        val pkg = target.tile.packageName
                        val locked = pkg in config.theme.lockedPackages
                        val toggle = {
                            app.configRepository.updateConfig { cfg ->
                                val cur = cfg.theme.lockedPackages
                                val next = if (pkg in cur) cur - pkg else cur + pkg
                                cfg.copy(theme = cfg.theme.copy(lockedPackages = next))
                            }
                        }
                        if (locked) {
                            pendingPinAction = "Enter PIN to unlock ${target.label}" to toggle
                        } else {
                            toggle()
                        }
                    }
                )
            }

            allAppsContextTarget?.let { (pkg, label) ->
                com.auratv.launcher.ui.components.AllAppsContextDialog(
                    appLabel = label,
                    packageName = pkg,
                    rows = config.rows,
                    isHiddenInAllApps = pkg in hiddenSet,
                    showPinLockOption = !config.theme.pinCode.isNullOrBlank(),
                    isPinLocked = pkg in config.theme.lockedPackages,
                    accentColor = accentColor,
                    onDismiss = { allAppsContextTarget = null },
                    onLaunch = {
                        showAllAppsSheet = false
                        launchApp(pkg)
                    },
                    onAddToRow = { rowId ->
                        app.configRepository.moveTileToRow(pkg, rowId)
                    },
                    onToggleHiddenInAllApps = {
                        app.configRepository.updateConfig { cfg ->
                            val cur = cfg.theme.hiddenAllAppsPackages
                            val next = if (pkg in cur) cur - pkg else cur + pkg
                            cfg.copy(theme = cfg.theme.copy(hiddenAllAppsPackages = next))
                        }
                    },
                    onTogglePinLock = {
                        val locked = pkg in config.theme.lockedPackages
                        val toggle = {
                            app.configRepository.updateConfig { cfg ->
                                val cur = cfg.theme.lockedPackages
                                val next = if (pkg in cur) cur - pkg else cur + pkg
                                cfg.copy(theme = cfg.theme.copy(lockedPackages = next))
                            }
                        }
                        if (locked) {
                            pendingPinAction = "Enter PIN to unlock $label" to toggle
                        } else {
                            toggle()
                        }
                    }
                )
            }

            bannerPickerTarget?.let { (pkg, label) ->
                com.auratv.launcher.ui.components.BannerPickerDialog(
                    appLabel = label,
                    packageName = pkg,
                    accentColor = accentColor,
                    onSelectBannerUrl = { url ->
                        app.configRepository.setTileBannerUrl(pkg, url)
                    },
                    onDismiss = { bannerPickerTarget = null }
                )
            }
        }
        }
    }
}

@Composable
private fun AppRowSection(
    row: RowConfig,
    visibleItems: List<AppTileConfig>,
    app: AuraLauncherApp,
    appLabelMap: Map<String, String>,
    accentColor: Color,
    theme: com.auratv.launcher.data.model.ThemeConfig,
    imageVersion: Long,
    firstTileFocusRequester: FocusRequester? = null,
    tileFocusRequesters: MutableMap<String, FocusRequester>? = null,
    onLaunch: (String) -> Unit,
    onTileFocused: ((String) -> Unit)? = null,
    onLongPress: (Int, AppTileConfig, String) -> Unit
) {
    // Honor custom row cardHeightDp when changed from defaults, while staying true 16:9 by default
    val cardHeight = when {
        row.cardHeightDp in 52..200 && row.cardHeightDp != 152 && row.cardHeightDp != 96 -> row.cardHeightDp.dp
        row.style == RowStyle.HERO -> 112.dp
        row.style == RowStyle.DOCK -> 64.dp
        else -> 84.dp
    }
    val spacing = theme.rowSpacingDp.coerceIn(6, 26).dp

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (row.showTitle && row.title.isNotBlank()) {
            Text(
                text = row.title,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        // When items fit on screen, stretch evenly edge-to-edge so left/right edges align cleanly with the clock & fixtures
        if (visibleItems.size <= row.visibleSlots) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                visibleItems.forEachIndexed { index, tile ->
                    val label = tile.customLabel?.takeIf { it.isNotBlank() }
                        ?: appLabelMap[tile.packageName]
                        ?: tile.packageName
                    val tileKey = "${row.id}:${tile.packageName}"
                    val tileRequester = if (index == 0 && firstTileFocusRequester != null) {
                        firstTileFocusRequester
                    } else {
                        remember(tileKey) { FocusRequester() }
                    }
                    tileFocusRequesters?.put(tileKey, tileRequester)
                    AppTileCard(
                        tile = tile,
                        displayLabel = label,
                        appDiscovery = app.appDiscovery,
                        customBannerFile = app.configRepository.getCustomBannerFile(tile.packageName),
                        imageVersion = imageVersion,
                        accentColor = accentColor,
                        cornerRadiusDp = theme.cardCornerRadiusDp,
                        cardEdgeStyle = theme.cardEdgeStyle,
                        focusStyle = theme.focusStyle,
                        focusScale = theme.focusScale,
                        showCardShadow = theme.showCardShadow,
                        cardHeight = cardHeight,
                        labelVisibility = theme.labelVisibility,
                        onClick = { onLaunch(tile.packageName) },
                        onLongClick = { onLongPress(index, tile, label) },
                        onFocused = { onTileFocused?.invoke(tileKey) },
                        tileFocusRequester = tileRequester,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            // Fit an exact integer number of whole tiles across the full row width so no tile is ever clipped/cut off at the edge
            val slots = row.visibleSlots.coerceAtLeast(1)
            val listState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            var windowStart by remember(row.id, visibleItems.size, slots) { mutableStateOf(0) }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val exactCardWidth = ((maxWidth - spacing * (slots - 1)) / slots).coerceAtLeast(64.dp)
                // Extend clip bounds into the screen margin by focusGutter (< spacing) so focused edge tiles
                // can scale & glow without border clipping while off-screen tiles stay 100% hidden
                val focusGutter = (spacing - 2.dp).coerceIn(4.dp, 10.dp)
                LazyRow(
                    state = listState,
                    modifier = Modifier.requiredWidth(maxWidth + focusGutter * 2),
                    contentPadding = PaddingValues(horizontal = focusGutter),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    itemsIndexed(visibleItems, key = { idx, t -> "${row.id}_${t.packageName}_$idx" }) { index, tile ->
                        val label = tile.customLabel?.takeIf { it.isNotBlank() }
                            ?: appLabelMap[tile.packageName]
                            ?: tile.packageName
                        val tileKey = "${row.id}:${tile.packageName}"
                        val tileRequester = if (index == 0 && firstTileFocusRequester != null) {
                            firstTileFocusRequester
                        } else {
                            remember(tileKey) { FocusRequester() }
                        }
                        tileFocusRequesters?.put(tileKey, tileRequester)
                        AppTileCard(
                            tile = tile,
                            displayLabel = label,
                            appDiscovery = app.appDiscovery,
                            customBannerFile = app.configRepository.getCustomBannerFile(tile.packageName),
                            imageVersion = imageVersion,
                            accentColor = accentColor,
                            cornerRadiusDp = theme.cardCornerRadiusDp,
                            cardEdgeStyle = theme.cardEdgeStyle,
                            focusStyle = theme.focusStyle,
                            focusScale = theme.focusScale,
                            showCardShadow = theme.showCardShadow,
                            cardHeight = cardHeight,
                            labelVisibility = theme.labelVisibility,
                            onClick = { onLaunch(tile.packageName) },
                            onLongClick = { onLongPress(index, tile, label) },
                            onFocused = {
                                val maxStart = (visibleItems.size - slots).coerceAtLeast(0)
                                val newStart = when {
                                    index < windowStart -> index
                                    index >= windowStart + slots -> (index - slots + 1).coerceAtMost(maxStart)
                                    else -> windowStart
                                }
                                if (newStart != windowStart) {
                                    windowStart = newStart
                                    scope.launch { listState.animateScrollToItem(newStart) }
                                }
                                onTileFocused?.invoke(tileKey)
                            },
                            tileFocusRequester = tileRequester,
                            modifier = Modifier.width(exactCardWidth)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsIconButton(
    accentColor: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (focused) accentColor.copy(alpha = 0.28f)
                else Color(0xFF0F172A).copy(alpha = 0.50f)
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) accentColor else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp)
            )
            .then(
                if (enabled) Modifier.clickable(interactionSource = src, indication = null, onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = "Apps & Settings",
            tint = if (focused) accentColor else Color.White.copy(alpha = 0.78f),
            modifier = Modifier.size(20.dp)
        )
        if (focused) {
            Text(
                text = "Menu",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
