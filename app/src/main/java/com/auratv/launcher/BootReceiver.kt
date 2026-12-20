package com.auratv.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Ensures AuraLauncherApp (and its embedded RemoteConfigServer) starts immediately after a TV reboot.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            // Application.onCreate() already starts RemoteConfigServer automatically.
            (context.applicationContext as? AuraLauncherApp)?.triggerWidgetRefresh()
        }
    }
}
