package com.auratv.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.ByteArrayOutputStream

@Serializable
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isLeanback: Boolean,
    val hasBanner: Boolean
)

class AppDiscovery(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    // In-memory LRU cache of decoded app banners/icons so Home, Menu, and All Apps scroll at a locked 60fps
    private val visualCache = LruCache<String, Pair<ImageBitmap, Boolean>>(96)

    suspend fun loadCachedVisual(packageName: String, mode: String = "auto"): Pair<ImageBitmap, Boolean>? {
        val cacheKey = "$packageName:$mode"
        visualCache.get(cacheKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            val raw = when (mode) {
                "icon" -> loadAppIconOnly(packageName)
                "banner" -> loadAppBannerOnly(packageName) ?: loadAppVisual(packageName)
                else -> loadAppVisual(packageName)
            } ?: return@withContext null
            val (drawable, isBanner) = raw
            val w = if (isBanner) 360 else 160
            val h = if (isBanner) 202 else 160
            runCatching {
                val img = drawable.toBitmap(w, h).asImageBitmap()
                val entry = img to isBanner
                visualCache.put(cacheKey, entry)
                entry
            }.getOrNull()
        }
    }

    fun getCachedVisual(packageName: String, mode: String = "auto"): Pair<ImageBitmap, Boolean>? =
        visualCache.get("$packageName:$mode")

    fun loadAppIconOnly(packageName: String): Pair<Drawable, Boolean>? {
        return runCatching { pm.getApplicationIcon(packageName) to false }.getOrNull()
    }

    fun loadAppBannerOnly(packageName: String): Pair<Drawable, Boolean>? {
        return runCatching {
            val leanback = pm.getLeanbackLaunchIntentForPackage(packageName)
            if (leanback != null) {
                val ri = resolveActivityCompat(leanback)
                if (ri != null) {
                    val banner = ri.activityInfo.loadBanner(pm)
                        ?: pm.getApplicationBanner(packageName)
                    if (banner != null) return banner to true
                }
            }
            pm.getApplicationBanner(packageName)?.let { it to true }
        }.getOrNull()
    }

    fun loadAppVisualPngBytes(packageName: String, mode: String = "auto"): ByteArray? {
        val visual = when (mode) {
            "icon" -> loadAppIconOnly(packageName)
            "banner" -> loadAppBannerOnly(packageName) ?: loadAppVisual(packageName)
            else -> loadAppVisual(packageName)
        } ?: return null
        val drawable = visual.first
        val isBanner = visual.second
        val targetW = if (isBanner) 320 else 192
        val targetH = if (isBanner) 180 else 192
        val bitmap = drawableToBitmap(drawable, targetW, targetH)
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
            out.toByteArray()
        }
    }

    fun clearVisualCache() {
        visualCache.evictAll()
    }

    fun getInstalledApps(): List<InstalledAppInfo> {
        val ownPkg = context.packageName
        val map = LinkedHashMap<String, InstalledAppInfo>()

        // 1. Leanback TV apps first (preferred for banners)
        val leanbackIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        val leanbackList = queryIntentActivitiesCompat(leanbackIntent)
        for (ri in leanbackList) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == ownPkg) continue
            val label = ri.loadLabel(pm).toString().ifBlank { pkg }
            val hasBanner = hasTvBanner(ri)
            map[pkg] = InstalledAppInfo(pkg, label, isLeanback = true, hasBanner = hasBanner)
        }

        // 2. Standard launcher apps (sideloaded apps)
        val mobileIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val mobileList = queryIntentActivitiesCompat(mobileIntent)
        for (ri in mobileList) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == ownPkg || map.containsKey(pkg)) continue
            val label = ri.loadLabel(pm).toString().ifBlank { pkg }
            val hasBanner = hasTvBanner(ri)
            map[pkg] = InstalledAppInfo(pkg, label, isLeanback = false, hasBanner = hasBanner)
        }

        return map.values.sortedBy { it.label.lowercase() }
    }

    fun getLaunchIntent(packageName: String): Intent? {
        return pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
    }

    fun loadAppVisual(packageName: String): Pair<Drawable, Boolean>? {
        return try {
            val leanback = pm.getLeanbackLaunchIntentForPackage(packageName)
            if (leanback != null) {
                val ri = resolveActivityCompat(leanback)
                if (ri != null) {
                    val banner = ri.activityInfo.loadBanner(pm)
                        ?: pm.getApplicationBanner(packageName)
                    if (banner != null) return banner to true
                }
            }
            val appBanner = pm.getApplicationBanner(packageName)
            if (appBanner != null) return appBanner to true

            val appIcon = pm.getApplicationIcon(packageName)
            appIcon to false
        } catch (_: Exception) {
            null
        }
    }

    private fun hasTvBanner(ri: ResolveInfo): Boolean {
        return try {
            ri.activityInfo.banner != 0 || ri.activityInfo.applicationInfo.banner != 0
        } catch (_: Exception) {
            false
        }
    }

    private fun drawableToBitmap(drawable: Drawable, width: Int, height: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, width, height, true)
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    @Suppress("DEPRECATION")
    private fun queryIntentActivitiesCompat(intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.queryIntentActivities(intent, 0)
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveActivityCompat(intent: Intent): ResolveInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.resolveActivity(intent, 0)
        }
    }
}
