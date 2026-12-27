package com.auratv.launcher.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class OtaCheckResult(
    val currentVersion: String,
    val latestTag: String?,
    val apkDownloadUrl: String?,
    val releaseUrl: String?,
    val updateAvailable: Boolean,
    val error: String? = null
)

object OtaUpdateHelper {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun checkGitHubRelease(repo: String, currentVersion: String): OtaCheckResult =
        withContext(Dispatchers.IO) {
            val raw = repo.trim().trim('/')
            val apiUrl = when {
                raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true) -> {
                    val uri = runCatching { java.net.URI(raw) }.getOrNull()
                    val host = uri?.host?.lowercase().orEmpty()
                    val path = uri?.path?.trim('/')?.removeSuffix(".git").orEmpty()
                    if (!path.contains('/')) null
                    else if (host == "github.com") "https://api.github.com/repos/$path/releases/latest"
                    else {
                        val portPart = if ((uri?.port ?: -1) > 0) ":${uri!!.port}" else ""
                        "${uri!!.scheme}://$host$portPart/api/v1/repos/$path/releases/latest"
                    }
                }
                raw.contains('/') -> "https://api.github.com/repos/$raw/releases/latest"
                else -> null
            }
            if (apiUrl == null) {
                return@withContext OtaCheckResult(
                    currentVersion = currentVersion,
                    latestTag = null,
                    apkDownloadUrl = null,
                    releaseUrl = null,
                    updateAvailable = false,
                    error = "Set OTA repo (owner/repo or Gitea URL) in Web Panel first."
                )
            }
            runCatching {
                val req = Request.Builder()
                    .url(apiUrl)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext OtaCheckResult(
                            currentVersion = currentVersion,
                            latestTag = null,
                            apkDownloadUrl = null,
                            releaseUrl = null,
                            updateAvailable = false,
                            error = "GitHub returned HTTP ${resp.code}"
                        )
                    }
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val tag = json.optString("tag_name").removePrefix("v").trim()
                    val htmlUrl = json.optString("html_url").takeIf { it.isNotBlank() }
                    val assets = json.optJSONArray("assets")
                    var apkUrl: String? = null
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val a = assets.optJSONObject(i) ?: continue
                            val name = a.optString("name")
                            if (name.endsWith(".apk", ignoreCase = true)) {
                                apkUrl = a.optString("browser_download_url").takeIf { it.isNotBlank() }
                                break
                            }
                        }
                    }
                    val isNewer = tag.isNotBlank() && tag != currentVersion.removePrefix("v").trim()
                    OtaCheckResult(
                        currentVersion = currentVersion,
                        latestTag = tag.ifBlank { null },
                        apkDownloadUrl = apkUrl,
                        releaseUrl = htmlUrl,
                        updateAvailable = isNewer
                    )
                }
            }.getOrElse { err ->
                OtaCheckResult(
                    currentVersion = currentVersion,
                    latestTag = null,
                    apkDownloadUrl = null,
                    releaseUrl = null,
                    updateAvailable = false,
                    error = err.message ?: "Network error"
                )
            }
        }

    suspend fun downloadAndInstallApk(
        context: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(apkUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext "Download failed (HTTP ${resp.code})"
                val body = resp.body ?: return@withContext "Empty response body"
                val total = body.contentLength()
                val dir = File(context.cacheDir, "ota").apply { mkdirs() }
                val outFile = File(dir, "auratv-update.apk")
                body.byteStream().use { input ->
                    outFile.outputStream().use { output ->
                        val buf = ByteArray(16 * 1024)
                        var copied = 0L
                        var lastPct = -1
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            copied += read
                            if (total > 0) {
                                val pct = ((copied * 100) / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    withContext(Dispatchers.Main) { onProgress(pct) }
                                }
                            }
                        }
                    }
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
                null
            }
        }.getOrElse { it.message ?: "Install failed" }
    }
}
