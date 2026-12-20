package com.auratv.launcher.server

import android.content.Context
import android.content.Intent
import com.auratv.launcher.data.AppDiscovery
import com.auratv.launcher.data.ConfigRepository
import com.auratv.launcher.data.model.LauncherConfig
import com.auratv.launcher.util.DeviceInfoHelper
import fi.iki.elonen.NanoHTTPD
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.net.URLDecoder

class RemoteConfigServer(
    private val context: Context,
    private val port: Int,
    private val configRepository: ConfigRepository,
    private val appDiscovery: AppDiscovery,
    private val onRefreshWidgets: () -> Unit
) : NanoHTTPD(port) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri
        val method = session.method

        // CORS preflight support
        if (method == Method.OPTIONS) {
            return withCors(newFixedLengthResponse(Response.Status.OK, "text/plain", ""))
        }

        return try {
            val response = when {
                method == Method.GET && (uri == "/" || uri == "/index.html") -> serveWebPanel()
                method == Method.GET && uri == "/api/config" -> serveGetConfig()
                method == Method.PUT && uri == "/api/config" -> servePutConfig(session)
                method == Method.GET && uri == "/api/config/export" -> serveExportConfig()
                method == Method.POST && uri == "/api/config/import" -> serveImportConfig(session)
                method == Method.GET && uri == "/api/backup/zip" -> serveExportZip()
                method == Method.POST && uri == "/api/backup/restore" -> serveImportZip(session)
                method == Method.GET && uri == "/api/apps" -> serveGetApps()
                method == Method.GET && uri.startsWith("/api/apps/") && uri.endsWith("/image") -> {
                    val rawPkg = uri.removePrefix("/api/apps/").removeSuffix("/image")
                    val pkg = URLDecoder.decode(rawPkg, "UTF-8")
                    val mode = session.parameters["mode"]?.firstOrNull() ?: "auto"
                    serveAppImage(pkg, mode)
                }
                method == Method.POST && uri == "/api/upload/banner" -> serveUploadBanner(session)
                method == Method.DELETE && uri == "/api/upload/banner" -> serveDeleteBanner(session)
                method == Method.POST && uri == "/api/upload/wallpaper" -> serveUploadWallpaper(session)
                method == Method.GET && uri == "/api/wallpaper" -> serveWallpaper()
                method == Method.GET && uri == "/api/presets" -> servePresetsManifest()
                method == Method.GET && uri.startsWith("/api/presets/") && uri.endsWith(".svg") -> {
                    val fileName = uri.removePrefix("/api/presets/").replace(Regex("[^a-zA-Z0-9._-]"), "")
                    servePresetBanner(fileName)
                }
                method == Method.GET && uri == "/api/status" -> serveStatus()
                method == Method.POST && uri == "/api/action/launch" -> serveLaunchApp(session)
                method == Method.POST && uri == "/api/action/refresh-widgets" -> {
                    onRefreshWidgets()
                    jsonOk("""{"ok":true}""")
                }
                else -> newFixedLengthResponse(
                    Response.Status.NOT_FOUND,
                    "application/json",
                    """{"error":"Not found"}"""
                )
            }
            withCors(response)
        } catch (e: Exception) {
            withCors(
                newFixedLengthResponse(
                    Response.Status.INTERNAL_ERROR,
                    "application/json",
                    json.encodeToString(buildJsonObject {
                        put("error", e.message ?: "Internal server error")
                    })
                )
            )
        }
    }

    private fun serveWebPanel(): Response {
        val html = context.assets.open("web/index.html").bufferedReader().use { it.readText() }
        return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
    }

    private fun serveGetConfig(): Response {
        return jsonOk(configRepository.exportJson())
    }

    private fun servePutConfig(session: IHTTPSession): Response {
        val body = readBodyString(session)
        val parsed = runCatching { json.decodeFromString<LauncherConfig>(body) }.getOrNull()
            ?: return badRequest("Invalid LauncherConfig JSON")
        configRepository.updateConfig(parsed)
        onRefreshWidgets()
        return jsonOk(configRepository.exportJson())
    }

    private fun serveExportConfig(): Response {
        val resp = newFixedLengthResponse(
            Response.Status.OK,
            "application/json",
            configRepository.exportJson()
        )
        resp.addHeader("Content-Disposition", "attachment; filename=\"auratv-config.json\"")
        return resp
    }

    private fun serveImportConfig(session: IHTTPSession): Response {
        val body = readBodyString(session)
        val result = configRepository.importJson(body)
        return result.fold(
            onSuccess = {
                onRefreshWidgets()
                jsonOk(configRepository.exportJson())
            },
            onFailure = { badRequest("Invalid config JSON: ${it.message}") }
        )
    }

    private fun serveExportZip(): Response {
        val bytes = configRepository.exportFullBackupZip()
        val resp = newFixedLengthResponse(
            Response.Status.OK,
            "application/zip",
            ByteArrayInputStream(bytes),
            bytes.size.toLong()
        )
        resp.addHeader("Content-Disposition", "attachment; filename=\"auratv-full-backup.zip\"")
        return resp
    }

    private fun serveImportZip(session: IHTTPSession): Response {
        val bytes = readUploadedFileOrBody(session)
            ?: return badRequest("No backup ZIP uploaded")
        val result = configRepository.importFullBackupZip(bytes)
        return result.fold(
            onSuccess = {
                onRefreshWidgets()
                jsonOk(configRepository.exportJson())
            },
            onFailure = { badRequest("Invalid backup ZIP: ${it.message}") }
        )
    }

    private fun serveGetApps(): Response {
        configRepository.refreshInstalledApps()
        val apps = configRepository.installedApps.value
        return jsonOk(json.encodeToString(apps))
    }

    private fun serveAppImage(packageName: String, mode: String = "auto"): Response {
        if (mode == "auto") {
            val custom = configRepository.getCustomBannerFile(packageName)
            if (custom != null && custom.exists()) {
                return newChunkedResponse(
                    Response.Status.OK,
                    guessImageMime(custom.readBytes().take(12).toByteArray()),
                    FileInputStream(custom)
                ).apply { addHeader("Cache-Control", "no-store") }
            }
        }
        val bytes = appDiscovery.loadAppVisualPngBytes(packageName, mode)
            ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "No image")
        return newFixedLengthResponse(
            Response.Status.OK,
            "image/png",
            ByteArrayInputStream(bytes),
            bytes.size.toLong()
        ).apply { addHeader("Cache-Control", "max-age=300") }
    }

    private fun serveUploadBanner(session: IHTTPSession): Response {
        val pkg = session.parameters["pkg"]?.firstOrNull()
            ?: return badRequest("Missing pkg query param")
        val bytes = readUploadedFileOrBody(session)
            ?: return badRequest("No image uploaded")
        configRepository.saveCustomBanner(pkg, bytes)
        return jsonOk("""{"ok":true}""")
    }

    private fun serveDeleteBanner(session: IHTTPSession): Response {
        val pkg = session.parameters["pkg"]?.firstOrNull()
            ?: return badRequest("Missing pkg query param")
        configRepository.deleteCustomBanner(pkg)
        return jsonOk("""{"ok":true}""")
    }

    private fun serveUploadWallpaper(session: IHTTPSession): Response {
        val bytes = readUploadedFileOrBody(session)
            ?: return badRequest("No image uploaded")
        configRepository.saveCustomWallpaper(bytes)
        configRepository.updateConfig {
            it.copy(theme = it.theme.copy(wallpaperMode = com.auratv.launcher.data.model.WallpaperMode.CUSTOM_UPLOAD))
        }
        return jsonOk("""{"ok":true}""")
    }

    private fun serveWallpaper(): Response {
        val file = configRepository.customWallpaperFile
        if (!file.exists()) {
            return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "No wallpaper")
        }
        val headerBytes = file.inputStream().use { ins ->
            val buf = ByteArray(12)
            val read = ins.read(buf)
            if (read > 0) buf.copyOf(read) else ByteArray(0)
        }
        return newChunkedResponse(
            Response.Status.OK,
            guessImageMime(headerBytes),
            FileInputStream(file)
        ).apply { addHeader("Cache-Control", "no-store") }
    }

    private fun servePresetsManifest(): Response {
        val text = context.assets.open("banners/manifest.json").bufferedReader().use { it.readText() }
        return jsonOk(text)
    }

    private fun servePresetBanner(fileName: String): Response {
        return runCatching {
            val svg = context.assets.open("banners/$fileName").bufferedReader().use { it.readText() }
            newFixedLengthResponse(Response.Status.OK, "image/svg+xml; charset=utf-8", svg)
                .apply { addHeader("Cache-Control", "max-age=3600") }
        }.getOrElse {
            newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Preset not found")
        }
    }

    private fun serveStatus(): Response {
        val snap = DeviceInfoHelper.getSystemStatus(context)
        val obj = buildJsonObject {
            put("deviceModel", snap.deviceModel)
            put("androidVersion", snap.androidVersion)
            put("ipAddress", snap.ipAddress)
            put("ramUsedMb", snap.ramUsedMb)
            put("ramTotalMb", snap.ramTotalMb)
            put("storageFreeGb", snap.storageFreeGb)
            put("storageTotalGb", snap.storageTotalGb)
            put("uptimeFormatted", snap.uptimeFormatted)
            put("port", port)
            put("panelUrl", "http://${snap.ipAddress}:$port")
        }
        return jsonOk(json.encodeToString(obj))
    }

    private fun serveLaunchApp(session: IHTTPSession): Response {
        val pkg = session.parameters["pkg"]?.firstOrNull()
            ?: return badRequest("Missing pkg query param")
        val intent = appDiscovery.getLaunchIntent(pkg)
            ?: return badRequest("App not launchable: $pkg")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return jsonOk("""{"ok":true}""")
    }

    private fun readBodyString(session: IHTTPSession): String {
        val files = HashMap<String, String>()
        session.parseBody(files)
        files["postData"]?.let { return it }
        // NanoHTTPD writes PUT request bodies to a temporary file path under files["content"]
        files["content"]?.let { path ->
            val f = File(path)
            return if (f.exists()) f.readText(Charsets.UTF_8) else path
        }
        return ""
    }

    private fun readUploadedFileOrBody(session: IHTTPSession): ByteArray? {
        val contentType = session.headers["content-type"]?.lowercase().orEmpty()
        return if (contentType.contains("multipart/form-data")) {
            val files = HashMap<String, String>()
            session.parseBody(files)
            val tmpPath = files["file"] ?: files.values.firstOrNull() ?: return null
            val tmpFile = File(tmpPath)
            if (tmpFile.exists()) tmpFile.readBytes() else null
        } else {
            val len = session.headers["content-length"]?.toIntOrNull() ?: 0
            if (len <= 0) return null
            val buf = ByteArray(len)
            var readTotal = 0
            while (readTotal < len) {
                val r = session.inputStream.read(buf, readTotal, len - readTotal)
                if (r <= 0) break
                readTotal += r
            }
            if (readTotal > 0) buf.copyOf(readTotal) else null
        }
    }

    private fun guessImageMime(bytes: ByteArray): String {
        if (bytes.size >= 4 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        ) return "image/png"
        if (bytes.size >= 12 &&
            bytes[0] == 0x52.toByte() && bytes[1] == 0x49.toByte() &&
            bytes[8] == 0x57.toByte() && bytes[9] == 0x45.toByte()
        ) return "image/webp"
        return "image/jpeg"
    }

    private fun jsonOk(body: String): Response =
        newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", body)

    private fun badRequest(msg: String): Response =
        newFixedLengthResponse(
            Response.Status.BAD_REQUEST,
            "application/json; charset=utf-8",
            json.encodeToString(buildJsonObject { put("error", msg) })
        )

    private fun withCors(response: Response): Response {
        response.addHeader("Access-Control-Allow-Origin", "*")
        response.addHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
        response.addHeader("Access-Control-Allow-Headers", "Content-Type")
        return response
    }
}
