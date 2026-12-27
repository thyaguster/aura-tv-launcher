package com.auratv.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.auratv.launcher.AuraLauncherApp
import com.auratv.launcher.ui.MainActivity

/**
 * Accessibility-based fallback for locked-down devices (Fire TV Stick / Google TV / OEM TVs)
 * that block changing the default HOME app or intercept KEYCODE_HOME at the firmware level.
 *
 * When enabled in AuraTV settings, any time a known stock launcher window comes to the foreground,
 * AuraTV is immediately brought back to the front.
 */
class HomeRedirectAccessibilityService : AccessibilityService() {

    private var lastRedirectMs = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val app = applicationContext as? AuraLauncherApp ?: return
        val theme = app.configRepository.config.value.theme
        if (!theme.overrideStockHome) return
        if (isPaused()) return

        if (pkg in STOCK_LAUNCHER_PACKAGES || pkg in theme.customStockLauncherPackages) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastRedirectMs < REDIRECT_COOLDOWN_MS) return
            lastRedirectMs = now

            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
            }
            runCatching { startActivity(intent) }
        }
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null || event.action != KeyEvent.ACTION_DOWN || event.repeatCount != 0) {
            return super.onKeyEvent(event)
        }
        recordKey(event.keyCode)
        if (captureNextKeyForRemap) {
            captureNextKeyForRemap = false
            return true
        }
        val app = applicationContext as? AuraLauncherApp ?: return super.onKeyEvent(event)
        val target = app.configRepository.config.value.theme.keyRemaps[event.keyCode]
            ?.takeIf { it.isNotBlank() }
            ?: return super.onKeyEvent(event)

        when (target) {
            ACTION_ALL_APPS -> {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_AURATV_ACTION, ACTION_ALL_APPS)
                }
                runCatching { startActivity(intent) }
                return true
            }
            ACTION_QUICK_MENU -> {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_AURATV_ACTION, ACTION_QUICK_MENU)
                }
                runCatching { startActivity(intent) }
                return true
            }
            ACTION_STOCK_HOME -> {
                openStockLauncherTemporarily(this)
                return true
            }
            else -> {
                val launch = app.appDiscovery.getLaunchIntent(target)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (launch != null) {
                    runCatching { startActivity(launch) }
                    return true
                }
            }
        }
        return super.onKeyEvent(event)
    }

    override fun onInterrupt() {
        // No persistent state to clean up.
    }

    companion object {
        private const val REDIRECT_COOLDOWN_MS = 650L
        const val EXTRA_AURATV_ACTION = "auratv_action"
        const val ACTION_ALL_APPS = "action:all_apps"
        const val ACTION_QUICK_MENU = "action:quick_menu"
        const val ACTION_STOCK_HOME = "action:stock_home"

        @Volatile
        private var pauseUntilElapsedMs: Long = 0L

        @Volatile
        var lastKeyCode: Int = 0
            private set

        @Volatile
        var lastKeyLabel: String = ""
            private set

        @Volatile
        var lastKeyTimestampMs: Long = 0L
            private set

        @Volatile
        var captureNextKeyForRemap: Boolean = false

        fun recordKey(keyCode: Int) {
            lastKeyCode = keyCode
            lastKeyLabel = KeyEvent.keyCodeToString(keyCode)
            lastKeyTimestampMs = System.currentTimeMillis()
        }

        fun pauseTemporarily(durationMs: Long = 15_000L) {
            pauseUntilElapsedMs = SystemClock.elapsedRealtime() + durationMs
        }

        fun isPaused(): Boolean = SystemClock.elapsedRealtime() < pauseUntilElapsedMs

        fun openStockLauncherTemporarily(context: Context, durationMs: Long = 15_000L) {
            pauseTemporarily(durationMs)
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val candidates = context.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            val stock = candidates.firstOrNull { it.activityInfo?.packageName != context.packageName }
            val launchIntent = if (stock?.activityInfo != null) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    setClassName(stock.activityInfo.packageName, stock.activityInfo.name)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(launchIntent) }
        }

        fun isDefaultHome(context: Context): Boolean {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val resolved = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            return resolved?.activityInfo?.packageName == context.packageName
        }

        fun isKnownLockedBrand(): Boolean {
            val hay = "${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL}".lowercase()
            return listOf("amazon", "aft", "google", "tcl", "hisense", "philips", "xiaomi").any { hay.contains(it) }
        }

        val STOCK_LAUNCHER_PACKAGES = setOf(
            "com.amazon.tv.launcher",
            "com.amazon.firehomestarter",
            "com.google.android.apps.tv.launcherx",
            "com.google.android.tvlauncher",
            "com.android.tv.launcher",
            "com.tcl.tvweblauncher",
            "com.mi.android.tv.launcher",
            "com.hisense.tv.launcher"
        )

        fun componentName(context: Context): String =
            ComponentName(context, HomeRedirectAccessibilityService::class.java).flattenToShortString()

        fun isServiceEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val expectedShort = componentName(context)
            val expectedFull = ComponentName(context, HomeRedirectAccessibilityService::class.java).flattenToString()
            return enabled.split(':').any {
                it.equals(expectedShort, ignoreCase = true) || it.equals(expectedFull, ignoreCase = true)
            }
        }

        fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)
    }
}
