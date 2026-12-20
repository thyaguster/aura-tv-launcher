package com.auratv.launcher.data

import android.content.Context
import com.auratv.launcher.data.model.AppTileConfig
import com.auratv.launcher.data.model.LauncherConfig
import com.auratv.launcher.data.model.RowConfig
import com.auratv.launcher.data.model.RowStyle
import com.auratv.launcher.data.model.defaultWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ConfigRepository(private val context: Context, private val appDiscovery: AppDiscovery) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val configFile = File(context.filesDir, "config.json")
    val customBannersDir = File(context.filesDir, "custom_banners").apply { mkdirs() }
    val bannerLibraryDir = File(context.filesDir, "banner_library").apply { mkdirs() }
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

    fun exportFullBackupZip(): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            zos.putNextEntry(ZipEntry("config.json"))
            zos.write(exportJson().toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            if (customWallpaperFile.exists()) {
                zos.putNextEntry(ZipEntry("wallpaper.jpg"))
                zos.write(customWallpaperFile.readBytes())
                zos.closeEntry()
            }

            customBannersDir.listFiles()?.forEach { file ->
                if (file.isFile) {
                    zos.putNextEntry(ZipEntry("custom_banners/${file.name}"))
                    zos.write(file.readBytes())
                    zos.closeEntry()
                }
            }

            bannerLibraryDir.listFiles()?.forEach { file ->
                if (file.isFile) {
                    zos.putNextEntry(ZipEntry("banner_library/${file.name}"))
                    zos.write(file.readBytes())
                    zos.closeEntry()
                }
            }
        }
        return out.toByteArray()
    }

    fun importFullBackupZip(zipBytes: ByteArray): Result<LauncherConfig> {
        return runCatching {
            var importedConfig: LauncherConfig? = null
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory && !name.contains("..")) {
                        val bytes = zis.readBytes()
                        when {
                            name == "config.json" -> {
                                importedConfig = json.decodeFromString<LauncherConfig>(bytes.toString(Charsets.UTF_8))
                            }
                            name == "wallpaper.jpg" -> {
                                customWallpaperFile.writeBytes(bytes)
                            }
                            name.startsWith("custom_banners/") -> {
                                val fileName = name.removePrefix("custom_banners/").replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                if (fileName.isNotEmpty()) {
                                    File(customBannersDir, fileName).writeBytes(bytes)
                                }
                            }
                            name.startsWith("banner_library/") -> {
                                val fileName = name.removePrefix("banner_library/").replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                if (fileName.isNotEmpty()) {
                                    File(bannerLibraryDir, fileName).writeBytes(bytes)
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val cfg = importedConfig ?: error("ZIP backup is missing config.json")
            _imageVersion.value = System.currentTimeMillis()
            updateConfig(cfg)
            cfg
        }
    }

    fun listLibraryBanners(): List<String> =
        bannerLibraryDir.listFiles()?.filter { it.isFile }?.map { it.name }?.sorted() ?: emptyList()

    fun saveLibraryBanner(originalName: String, bytes: ByteArray): File {
        val safe = originalName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "banner_${System.currentTimeMillis()}.png" }
        val file = File(bannerLibraryDir, safe)
        file.writeBytes(bytes)
        _imageVersion.value = System.currentTimeMillis()
        return file
    }

    fun deleteLibraryBanner(name: String) {
        val safe = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        File(bannerLibraryDir, safe).delete()
        _imageVersion.value = System.currentTimeMillis()
    }

    fun getLibraryBannerFile(name: String): File? {
        val safe = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(bannerLibraryDir, safe)
        return if (file.exists()) file else null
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

    fun setTileBannerUrl(packageName: String, bannerUrl: String?) {
        if (bannerUrl == null) {
            getCustomBannerFile(packageName)?.delete()
        }
        _imageVersion.value = System.currentTimeMillis()
        updateTile(packageName) {
            it.copy(
                hasUploadedBanner = if (bannerUrl == null) false else it.hasUploadedBanner,
                customBannerUrl = bannerUrl
            )
        }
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
        val serialized = runCatching { json.encodeToString(cfg) }.getOrNull() ?: return
        ioScope.launch {
            runCatching { configFile.writeText(serialized) }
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
