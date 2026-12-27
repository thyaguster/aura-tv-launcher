package com.auratv.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.auratv.launcher.service.HomeRedirectAccessibilityService
import com.auratv.launcher.ui.MainActivity

/**
 * Ensures AuraLauncherApp (and its embedded RemoteConfigServer) starts immediately after a TV reboot.
 * On locked-down devices where AuraTV cannot be set as the default HOME app, holding the
 * SYSTEM_ALERT_WINDOW permission allows launching MainActivity directly on boot.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val app = context.applicationContext as? AuraLauncherApp
            app?.triggerWidgetRefresh()

            val theme = app?.configRepository?.config?.value?.theme
            val overrideEnabled = theme?.overrideStockHome == true
            val bootPkg = theme?.bootLaunchPackage?.takeIf { it.isNotBlank() }
            if (HomeRedirectAccessibilityService.canDrawOverlays(context)) {
                if (bootPkg != null) {
                    val bootIntent = app?.appDiscovery?.getLaunchIntent(bootPkg)?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (bootIntent != null) {
                        runCatching { context.startActivity(bootIntent) }
                        return
                    }
                }
                if (overrideEnabled) {
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    runCatching { context.startActivity(launchIntent) }
                }
            }
        }
    }
}
