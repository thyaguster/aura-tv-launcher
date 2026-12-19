package com.auratv.launcher.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import kotlinx.serialization.Serializable
import java.net.Inet4Address
import java.net.NetworkInterface

@Serializable
data class SystemStatusSnapshot(
    val deviceModel: String,
    val androidVersion: String,
    val ipAddress: String,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val storageFreeGb: Double,
    val storageTotalGb: Double,
    val uptimeFormatted: String
)

object DeviceInfoHelper {

    fun getLocalIpAddress(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            val candidates = mutableListOf<String>()
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        candidates.add(addr.hostAddress ?: continue)
                    }
                }
            }
            candidates.firstOrNull { it.startsWith("192.168.") || it.startsWith("10.") || it.startsWith("172.") }
                ?: candidates.firstOrNull()
                ?: "Offline"
        } catch (_: Exception) {
            "Offline"
        }
    }

    fun getSystemStatus(context: Context): SystemStatusSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024 * 1024)
        val usedRamMb = (memInfo.totalMem - memInfo.availMem) / (1024 * 1024)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val blockSize = statFs.blockSizeLong
        val totalStorageGb = (statFs.blockCountLong * blockSize) / (1024.0 * 1024.0 * 1024.0)
        val freeStorageGb = (statFs.availableBlocksLong * blockSize) / (1024.0 * 1024.0 * 1024.0)

        val uptimeSec = SystemClock.elapsedRealtime() / 1000
        val days = uptimeSec / 86400
        val hours = (uptimeSec % 86400) / 3600
        val mins = (uptimeSec % 3600) / 60
        val uptimeStr = buildString {
            if (days > 0) append("${days}d ")
            append("${hours}h ${mins}m")
        }

        val model = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        return SystemStatusSnapshot(
            deviceModel = model,
            androidVersion = "Android ${Build.VERSION.RELEASE}",
            ipAddress = getLocalIpAddress(),
            ramUsedMb = usedRamMb,
            ramTotalMb = totalRamMb,
            storageFreeGb = Math.round(freeStorageGb * 10.0) / 10.0,
            storageTotalGb = Math.round(totalStorageGb * 10.0) / 10.0,
            uptimeFormatted = uptimeStr
        )
    }
}
