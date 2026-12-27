package com.auratv.launcher.util

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager

data class TvInputEntry(
    val id: String,
    val label: String,
    val type: Int
)

object TvInputHelper {

    fun getAvailableInputs(context: Context): List<TvInputEntry> {
        val mgr = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return emptyList()
        return runCatching {
            mgr.tvInputList
                .filter { info ->
                    !info.isHidden(context) &&
                        (info.type == TvInputInfo.TYPE_HDMI ||
                            info.type == TvInputInfo.TYPE_COMPOSITE ||
                            info.type == TvInputInfo.TYPE_COMPONENT ||
                            info.type == TvInputInfo.TYPE_DISPLAY_PORT ||
                            info.type == TvInputInfo.TYPE_TUNER)
                }
                .map { info ->
                    val label = info.loadCustomLabel(context)?.toString()?.takeIf { it.isNotBlank() }
                        ?: info.loadLabel(context).toString().takeIf { it.isNotBlank() }
                        ?: info.id
                    TvInputEntry(id = info.id, label = label, type = info.type)
                }
                .distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    fun launchInput(context: Context, inputId: String): Boolean {
        val uri = TvContract.buildChannelUriForPassthroughInput(inputId)
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
