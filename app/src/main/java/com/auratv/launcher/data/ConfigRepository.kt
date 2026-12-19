package com.auratv.launcher.data

import android.content.Context
import com.auratv.launcher.data.model.AppTileConfig
import com.auratv.launcher.data.model.LauncherConfig
import com.auratv.launcher.data.model.RowConfig
import com.auratv.launcher.data.model.RowStyle
import com.auratv.launcher.data.model.defaultWidgets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class ConfigRepository(private val context: Context, private val appDiscovery: AppDiscovery) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val configFile = File(context.filesDir, "config.json")
    val customBannersDir = File(context.filesDir, "custom_banners").apply { mkdirs() }
    val customWallpaperFile = File(context.filesDir, "wallpaper.jpg")

    private val _config = MutableStateFlow(loadOrCreateDefault())
    val config: StateFlow<LauncherConfig> = _config.asStateFlow()

    private val _installedApps = MutableStateFlow(appDiscovery.getInstalledApps())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _imageVersion = MutableStateFlow(System.currentTimeMillis())
    val imageVersion: StateFlow<Long> = _imageVersion.asStateFlow()

    fun refreshInstalledApps() {
        _installedApps.value = appDiscovery.getInstalledApps()
    }

    fun updateConfig(newConfig: LauncherConfig) {
        _config.value = newConfig
        save(newConfig)
    }

    fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        val updated = transform(_config.value)
        updateConfig(updated)
    }

    fun exportJson(): String = json.encodeToString(_config.value)

    fun importJson(rawJson: String): Result<LauncherConfig> {
        return runCatching {
            val parsed = json.decodeFromString<LauncherConfig>(rawJson)
            updateConfig(parsed)
            parsed
        }
    }

    fun saveCustomBanner(packageName: String, bytes: ByteArray): File {
        val safeName = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(customBannersDir, "$safeName.img")
        file.writeBytes(bytes)
        _imageVersion.value = System.currentTimeMillis()
        updateTile(packageName) { it.copy(hasUploadedBanner = true, customBannerUrl = null) }
        return file
    }

    fun deleteCustomBanner(packageName: String) {
        getCustomBannerFile(packageName)?.delete()
        _imageVersion.value = System.currentTimeMillis()
        updateTile(packageName) { it.copy(hasUploadedBanner = false) }
    }

    fun getCustomBannerFile(packageName: String): File? {
        val safeName = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(customBannersDir, "$safeName.img")
        return if (file.exists()) file else null
    }

    fun saveCustomWallpaper(bytes: ByteArray): File {
        customWallpaperFile.writeBytes(bytes)
        _imageVersion.value = System.currentTimeMillis()
        return customWallpaperFile
    }

    fun moveTileInRow(rowId: String, fromIndex: Int, toIndex: Int) {
        updateConfig { cfg ->
            cfg.copy(
                rows = cfg.rows.map { row ->
                    if (row.id != rowId) return@map row
                    val mutable = row.items.toMutableList()
                    if (fromIndex !in mutable.indices || toIndex !in mutable.indices) return@map row
                    val item = mutable.removeAt(fromIndex)
                    mutable.add(toIndex, item)
                    row.copy(items = mutable)
                }
            )
        }
    }

    fun moveTileToRow(packageName: String, targetRowId: String) {
        updateConfig { cfg ->
            var extracted: AppTileConfig? = null
            val stripped = cfg.rows.map { row ->
                val found = row.items.firstOrNull { it.packageName == packageName }
                if (found != null) extracted = found
                row.copy(items = row.items.filterNot { it.packageName == packageName })
            }
            val tile = extracted ?: AppTileConfig(packageName = packageName)
            cfg.copy(
                rows = stripped.map { row ->
                    if (row.id == targetRowId) row.copy(items = row.items + tile) else row
                }
            )
        }
    }

    fun setTileHidden(packageName: String, hidden: Boolean) {
        updateTile(packageName) { it.copy(hidden = hidden) }
    }

    fun removeTileFromRow(rowId: String, packageName: String) {
        updateConfig { cfg ->
            cfg.copy(
                rows = cfg.rows.map { row ->
                    if (row.id != rowId) return@map row
                    row.copy(items = row.items.filterNot { it.packageName == packageName })
                }
            )
        }
    }

    private fun updateTile(packageName: String, transform: (AppTileConfig) -> AppTileConfig) {
        updateConfig { cfg ->
            cfg.copy(
                rows = cfg.rows.map { row ->
                    row.copy(
                        items = row.items.map { item ->
                            if (item.packageName == packageName) transform(item) else item
                        }
                    )
                }
            )
        }
    }

    private fun save(cfg: LauncherConfig) {
        runCatching {
            configFile.writeText(json.encodeToString(cfg))
        }
    }

    private fun loadOrCreateDefault(): LauncherConfig {
        if (configFile.exists()) {
            val loaded = runCatching {
                json.decodeFromString<LauncherConfig>(configFile.readText())
            }.getOrNull()
            if (loaded != null && loaded.rows.isNotEmpty()) {
                return loaded
            }
        }
        val created = createInitialConfig(appDiscovery.getInstalledApps())
        save(created)
        return created
    }

    private fun createInitialConfig(apps: List<InstalledAppInfo>): LauncherConfig {
        val preferredHero = listOf(
            "tivimate", "iptv", "smarttube", "youtube", "stremio", "magellan", "kodi", "netflix"
        )
        val preferredDock = listOf(
            "rumble", "dazn", "rtp", "prime", "amazon", "spotify", "plex", "twitch", "disney"
        )

        val heroItems = mutableListOf<AppTileConfig>()
        val dockItems = mutableListOf<AppTileConfig>()
        val used = mutableSetOf<String>()

        fun pickMatching(keywords: List<String>, limit: Int, target: MutableList<AppTileConfig>) {
            for (kw in keywords) {
                if (target.size >= limit) break
                val match = apps.firstOrNull { app ->
                    app.packageName !in used &&
                        (app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw))
                }
                if (match != null) {
                    used.add(match.packageName)
                    target.add(AppTileConfig(packageName = match.packageName))
                }
            }
        }

        pickMatching(preferredHero, 4, heroItems)
        pickMatching(preferredDock, 7, dockItems)

        // Fill remaining slots with leanback apps
        val remaining = apps.filter { it.packageName !in used }
            .sortedByDescending { (if (it.hasBanner) 2 else 0) + (if (it.isLeanback) 1 else 0) }

        for (app in remaining) {
            if (heroItems.size < 4) {
                used.add(app.packageName)
                heroItems.add(AppTileConfig(packageName = app.packageName))
            } else if (dockItems.size < 7) {
                used.add(app.packageName)
                dockItems.add(AppTileConfig(packageName = app.packageName))
            } else {
                break
            }
        }

        return LauncherConfig(
            rows = listOf(
                RowConfig(
                    id = "hero",
                    title = "Favorites",
                    style = RowStyle.HERO,
                    visibleSlots = 4,
                    cardHeightDp = 152,
                    showTitle = false,
                    items = heroItems
                ),
                RowConfig(
                    id = "dock",
                    title = "Quick Dock",
                    style = RowStyle.DOCK,
                    visibleSlots = 7,
                    cardHeightDp = 96,
                    showTitle = false,
                    items = dockItems
                )
            ),
            widgets = defaultWidgets()
        )
    }
}
