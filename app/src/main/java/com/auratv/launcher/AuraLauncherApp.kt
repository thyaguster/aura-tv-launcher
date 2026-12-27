package com.auratv.launcher

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import com.auratv.launcher.data.AppDiscovery
import com.auratv.launcher.data.ConfigRepository
import com.auratv.launcher.data.WidgetDataService
import com.auratv.launcher.server.RemoteConfigServer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuraLauncherApp : Application(), ImageLoaderFactory {
    lateinit var appDiscovery: AppDiscovery
        private set
    lateinit var configRepository: ConfigRepository
        private set
    lateinit var widgetDataService: WidgetDataService
        private set

    private var webServer: RemoteConfigServer? = null

    private val _widgetRefreshSignal = MutableStateFlow(0L)
    val widgetRefreshSignal: StateFlow<Long> = _widgetRefreshSignal.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        appDiscovery = AppDiscovery(this)
        configRepository = ConfigRepository(this, appDiscovery)
        widgetDataService = WidgetDataService()
        startRemoteServer()
    }

    fun triggerWidgetRefresh() {
        _widgetRefreshSignal.value = System.currentTimeMillis()
    }

    private fun startRemoteServer() {
        val port = configRepository.config.value.serverPort
        runCatching {
            webServer?.stop()
            webServer = RemoteConfigServer(
                context = this,
                port = port,
                configRepository = configRepository,
                appDiscovery = appDiscovery,
                onRefreshWidgets = { triggerWidgetRefresh() }
            ).also { it.start() }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(SvgDecoder.Factory())
                add(ImageDecoderDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }

    override fun onTerminate() {
        webServer?.stop()
        super.onTerminate()
    }
}
