package com.auratv.launcher.ui

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.auratv.launcher.AuraLauncherApp
import com.auratv.launcher.data.model.AndroidWidgetSettings
import com.auratv.launcher.data.model.WidgetConfig
import com.auratv.launcher.data.model.WidgetSlot
import com.auratv.launcher.data.model.WidgetType

class MainActivity : ComponentActivity() {

    private lateinit var app: AuraLauncherApp
    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost

    private val quickMenuSignal = mutableIntStateOf(0)
    private val allAppsSignal = mutableIntStateOf(0)
    private val backPressSignal = mutableIntStateOf(0)
    private val homeIntentSignal = mutableIntStateOf(0)
    private val windowFocusSignal = mutableIntStateOf(0)
    private val voiceQueryResult = mutableStateOf<String?>(null)
    private var pendingWidgetId = -1

    private val voiceSearchLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim()
            if (!spoken.isNullOrEmpty()) {
                voiceQueryResult.value = spoken
            }
        }
    }

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        val widgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && widgetId != -1) {
            val info = appWidgetManager.getAppWidgetInfo(widgetId)
            if (info?.configure != null) {
                pendingWidgetId = widgetId
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                configureWidgetLauncher.launch(cfgIntent)
            } else {
                saveBoundWidget(widgetId)
            }
        } else if (widgetId != -1) {
            appWidgetHost.deleteAppWidgetId(widgetId)
            pendingWidgetId = -1
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingWidgetId != -1) {
            saveBoundWidget(pendingWidgetId)
        } else if (pendingWidgetId != -1) {
            appWidgetHost.deleteAppWidgetId(pendingWidgetId)
        }
        pendingWidgetId = -1
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            app.configRepository.refreshInstalledApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        app = application as AuraLauncherApp
        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, APPWIDGET_HOST_ID)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, filter)

        setContent {
            HomeScreen(
                app = app,
                appWidgetHost = appWidgetHost,
                appWidgetManager = appWidgetManager,
                onPickAndroidWidget = ::launchWidgetPicker,
                onStartVoiceSearch = ::launchVoiceSearch,
                voiceSearchResult = voiceQueryResult.value,
                onVoiceResultConsumed = { voiceQueryResult.value = null },
                showQuickMenuSignal = quickMenuSignal.intValue,
                showAllAppsSignal = allAppsSignal.intValue,
                backPressSignal = backPressSignal.intValue,
                homeIntentSignal = homeIntentSignal.intValue,
                windowFocusSignal = windowFocusSignal.intValue
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        when (intent.getStringExtra(com.auratv.launcher.service.HomeRedirectAccessibilityService.EXTRA_AURATV_ACTION)) {
            com.auratv.launcher.service.HomeRedirectAccessibilityService.ACTION_ALL_APPS -> allAppsSignal.intValue++
            com.auratv.launcher.service.HomeRedirectAccessibilityService.ACTION_QUICK_MENU -> quickMenuSignal.intValue++
            else -> homeIntentSignal.intValue++
        }
    }

    override fun onResume() {
        super.onResume()
        windowFocusSignal.intValue++
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            windowFocusSignal.intValue++
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
        app.configRepository.refreshInstalledApps()
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost.stopListening() }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageReceiver) }
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        com.auratv.launcher.service.HomeRedirectAccessibilityService.recordKey(keyCode)
        if (com.auratv.launcher.service.HomeRedirectAccessibilityService.captureNextKeyForRemap) {
            com.auratv.launcher.service.HomeRedirectAccessibilityService.captureNextKeyForRemap = false
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_SETTINGS) {
            quickMenuSignal.intValue++
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    @Deprecated("Launcher toggles focus zone on back button instead of exiting")
    override fun onBackPressed() {
        backPressSignal.intValue++
    }

    private fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say an app name to search...")
        }
        runCatching { voiceSearchLauncher.launch(intent) }
    }

    private fun launchWidgetPicker() {
        val widgetId = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = widgetId
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        runCatching { pickWidgetLauncher.launch(intent) }.onFailure {
            appWidgetHost.deleteAppWidgetId(widgetId)
            pendingWidgetId = -1
        }
    }

    private fun saveBoundWidget(widgetId: Int) {
        val info = appWidgetManager.getAppWidgetInfo(widgetId)
        val label = info?.loadLabel(packageManager) ?: "Android Widget"
        app.configRepository.updateConfig { cfg ->
            val existingIdx = cfg.widgets.indexOfFirst { it.type == WidgetType.ANDROID_WIDGET }
            val updatedWidget = WidgetConfig(
                id = if (existingIdx >= 0) cfg.widgets[existingIdx].id else "android_widget",
                type = WidgetType.ANDROID_WIDGET,
                enabled = true,
                slot = WidgetSlot.RIGHT,
                order = 1,
                androidWidget = AndroidWidgetSettings(
                    appWidgetId = widgetId,
                    label = label,
                    heightDp = 180
                )
            )
            val newWidgets = if (existingIdx >= 0) {
                cfg.widgets.toMutableList().apply { this[existingIdx] = updatedWidget }
            } else {
                cfg.widgets + updatedWidget
            }
            cfg.copy(widgets = newWidgets)
        }
    }

    companion object {
        private const val APPWIDGET_HOST_ID = 2048
    }
}
