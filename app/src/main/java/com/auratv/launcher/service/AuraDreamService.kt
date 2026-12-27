package com.auratv.launcher.service

import android.service.dreams.DreamService
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.auratv.launcher.AuraLauncherApp
import com.auratv.launcher.data.FootballMatch
import com.auratv.launcher.data.WeatherSnapshot
import com.auratv.launcher.data.model.WidgetType
import com.auratv.launcher.ui.components.ClockWidget
import com.auratv.launcher.ui.components.FootballFixturesWidget
import com.auratv.launcher.ui.components.WallpaperBackground
import com.auratv.launcher.ui.components.WeatherWidget
import com.auratv.launcher.ui.theme.AuraTVTheme
import com.auratv.launcher.ui.theme.parseColorHex
import kotlinx.coroutines.delay

/**
 * Android TV Ambient Screensaver (DreamService) reusing the user's AuraTV wallpaper,
 * clock, weather, and football fixtures.
 */
class AuraDreamService : DreamService(), LifecycleOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true

        val app = applicationContext as? AuraLauncherApp ?: return
        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@AuraDreamService)
            setViewTreeSavedStateRegistryOwner(this@AuraDreamService)
            setContent {
                val config by app.configRepository.config.collectAsState()
                val imageVersion by app.configRepository.imageVersion.collectAsState()
                val accentColor = remember(config.theme.accentColorHex) {
                    parseColorHex(config.theme.accentColorHex, Color(0xFF38BDF8))
                }
                val weatherWidget = remember(config.widgets) {
                    config.widgets.firstOrNull { it.type == WidgetType.WEATHER && it.enabled }
                }
                val footballWidget = remember(config.widgets) {
                    config.widgets.firstOrNull { it.type == WidgetType.FOOTBALL && it.enabled }
                }
                var weather by remember { mutableStateOf<WeatherSnapshot?>(null) }
                var matches by remember { mutableStateOf<List<FootballMatch>>(emptyList()) }

                LaunchedEffect(weatherWidget?.weather) {
                    val ww = weatherWidget ?: return@LaunchedEffect
                    while (true) {
                        weather = app.widgetDataService.fetchWeather(ww.weather)
                        delay(ww.weather.refreshMinutes.coerceAtLeast(5) * 60_000L)
                    }
                }
                LaunchedEffect(footballWidget?.football) {
                    val fw = footballWidget ?: return@LaunchedEffect
                    while (true) {
                        matches = app.widgetDataService.fetchFootballMatches(fw.football)
                        delay(fw.football.refreshMinutes.coerceAtLeast(1) * 60_000L)
                    }
                }

                AuraTVTheme(accentColor = accentColor) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        WallpaperBackground(
                            theme = config.theme,
                            accentColor = accentColor,
                            uploadedWallpaperFile = app.configRepository.customWallpaperFile,
                            imageVersion = imageVersion
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 56.dp, vertical = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(
                                modifier = Modifier.weight(0.5f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ClockWidget(theme = config.theme)
                                if (weatherWidget != null) {
                                    WeatherWidget(
                                        cityName = weatherWidget.weather.cityName,
                                        weather = weather,
                                        glassOpacity = config.theme.widgetOpacity,
                                        accentColor = accentColor,
                                        showFrame = config.theme.showWidgetFrame,
                                        onClick = null
                                    )
                                }
                            }
                            Spacer(Modifier.width(24.dp))
                            if (footballWidget != null) {
                                FootballFixturesWidget(
                                    matches = matches,
                                    loading = false,
                                    glassOpacity = config.theme.widgetOpacity,
                                    accentColor = accentColor,
                                    showFrame = config.theme.showWidgetFrame,
                                    showRowBg = config.theme.showMatchRowBg,
                                    showHeader = config.theme.showFixturesHeader,
                                    onClick = null,
                                    modifier = Modifier.weight(0.45f)
                                )
                            }
                        }
                    }
                }
            }
        }
        setContentView(composeView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onDreamingStopped() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onDreamingStopped()
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }
}
