package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.model.AppUpdateReleaseInfo
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface ApkInstallLaunchResult {
    data object LaunchedInstaller : ApkInstallLaunchResult
    data object NeedsUnknownSourcesPermission : ApkInstallLaunchResult
    data class Failed(val message: String) : ApkInstallLaunchResult
}

/**
 * Checks GitHub Releases (`aungcc5/mimirecap/releases/latest`), downloads `.apk` assets with
 * streaming progress into `cacheDir/updates/`, and opens the Android Package Installer via
 * [FileProvider] + `Intent.ACTION_VIEW`.
 */
class AppUpdateManager(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build(),
) {

    fun checkLatestReleaseBlocking(
        currentVersionName: String,
        endpointUrl: String = GITHUB_LATEST_RELEASE_URL,
    ): AppUpdateReleaseInfo? {
        val request = Request.Builder()
            .url(endpointUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "MiniRecapStudio-Updater")
            .get()
            .build()

        val responseBody = runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                response.body?.string().orEmpty()
            }
        }.getOrNull().orEmpty()

        if (responseBody.isBlank()) return null

        val release = parseGitHubReleaseJson(responseBody) ?: return null
        if (!isRemoteVersionNewer(release.tagName, currentVersionName)) return null
        return release
    }

    fun downloadApkBlocking(
        release: AppUpdateReleaseInfo,
        cacheDir: File,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File {
        require(release.apkDownloadUrl.isNotBlank()) { "APK download URL is missing" }
        val updatesDir = File(cacheDir, "updates").apply { mkdirs() }

        // Clean stale cached APK files before downloading the new release.
        updatesDir.listFiles()?.forEach { existing ->
            if (existing.isFile && (existing.extension.equals("apk", ignoreCase = true) || existing.name.endsWith(".part"))) {
                runCatching { existing.delete() }
            }
        }

        val safeVersion = release.displayVersion.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
        val partFile = File(updatesDir, "mini_recap_${safeVersion}.apk.part")
        val targetApk = File(updatesDir, "mini_recap_${safeVersion}.apk")

        val request = Request.Builder()
            .url(release.apkDownloadUrl)
            .header("User-Agent", "MiniRecapStudio-Updater")
            .get()
            .build()

        onProgress(0, 0L, release.apkSizeBytes)

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed (HTTP ${response.code})")
            }
            val body = response.body ?: throw IllegalStateException("Empty APK response body")
            val totalBytes = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes

            body.byteStream().use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastEmittedPercent = -1

                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val pct = if (totalBytes > 0L) {
                            ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                        } else {
                            // Smooth indeterminate-style feedback if server omits Content-Length
                            ((downloaded / (256 * 1024L)).toInt() * 5).coerceIn(5, 95)
                        }
                        if (pct != lastEmittedPercent) {
                            lastEmittedPercent = pct
                            onProgress(pct, downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            require(partFile.exists() && partFile.length() > 1024L) { "Downloaded APK file is incomplete" }
            if (targetApk.exists()) targetApk.delete()
            if (!partFile.renameTo(targetApk)) {
                partFile.copyTo(targetApk, overwrite = true)
                partFile.delete()
            }
            onProgress(100, targetApk.length(), targetApk.length())
            return targetApk
        }
    }

    companion object {
        const val GITHUB_LATEST_RELEASE_URL =
            "https://api.github.com/repos/aungcc5/mimirecap/releases/latest"

        fun launchApkInstaller(
            context: Context,
            apkFile: File,
        ): ApkInstallLaunchResult {
            if (!apkFile.exists() || apkFile.length() <= 0L) {
                return ApkInstallLaunchResult.Failed("APK file not found")
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                return runCatching {
                    val settingsIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"),
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(settingsIntent)
                    ApkInstallLaunchResult.NeedsUnknownSourcesPermission
                }.getOrElse { e ->
                    ApkInstallLaunchResult.Failed(e.message ?: "Cannot open install permission settings")
                }
            }

            return runCatching {
                val authority = "${context.packageName}.fileprovider"
                val apkUri = FileProvider.getUriForFile(context, authority, apkFile)
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
                ApkInstallLaunchResult.LaunchedInstaller
            }.getOrElse { e ->
                ApkInstallLaunchResult.Failed(e.message ?: "Unable to launch package installer")
            }
        }

        fun parseGitHubReleaseJson(jsonText: String): AppUpdateReleaseInfo? {
            val root = runCatching { MiniJsonReader(jsonText).parseValue() as? Map<*, *> }.getOrNull()
                ?: return null

            if (root["draft"] == true) return null

            val rawTag = (root["tag_name"] as? String).orEmpty().trim()
            if (rawTag.isEmpty()) return null

            val assets = (root["assets"] as? List<*>)
                ?.mapNotNull { it as? Map<*, *> }
                .orEmpty()

            val apkAsset = assets.firstOrNull { asset ->
                val name = (asset["name"] as? String).orEmpty()
                val url = (asset["browser_download_url"] as? String).orEmpty()
                name.endsWith(".apk", ignoreCase = true) ||
                    url.substringBefore('?').endsWith(".apk", ignoreCase = true)
            } ?: return null

            val downloadUrl = (apkAsset["browser_download_url"] as? String).orEmpty().trim()
            if (downloadUrl.isEmpty()) return null

            val assetName = (apkAsset["name"] as? String).orEmpty().trim()
                .ifEmpty { "mini-recap-update.apk" }
            val assetSize = (apkAsset["size"] as? Number)?.toLong() ?: 0L
            val releaseNotes = (root["body"] as? String).orEmpty().trim()

            return AppUpdateReleaseInfo(
                tagName = rawTag,
                displayVersion = normalizeDisplayVersion(rawTag),
                releaseNotes = releaseNotes,
                apkDownloadUrl = downloadUrl,
                apkFileName = assetName,
                apkSizeBytes = assetSize,
            )
        }

        fun normalizeDisplayVersion(rawTag: String): String {
            val cleaned = rawTag.trim()
            if (cleaned.isEmpty()) return "v1.0.0"
            return if (cleaned.startsWith("v", ignoreCase = true)) {
                "v" + cleaned.drop(1)
            } else {
                "v$cleaned"
            }
        }

        fun isRemoteVersionNewer(remoteVersion: String, currentVersion: String): Boolean {
            val remote = parseSemVer(remoteVersion) ?: return false
            val current = parseSemVer(currentVersion) ?: return false

            val maxLen = maxOf(remote.numbers.size, current.numbers.size, 3)
            for (i in 0 until maxLen) {
                val r = remote.numbers.getOrElse(i) { 0 }
                val c = current.numbers.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            // Equal numeric core: stable (no prerelease) > prerelease
            if (!remote.isPrerelease && current.isPrerelease) return true
            return false
        }

        private data class ParsedSemVer(
            val numbers: List<Int>,
            val isPrerelease: Boolean,
        )

        private fun parseSemVer(raw: String): ParsedSemVer? {
            val trimmed = raw.trim().removePrefix("v").removePrefix("V")
            if (trimmed.isEmpty()) return null
            val corePart = trimmed.substringBefore('-').substringBefore('+')
            val isPre = trimmed.contains('-')
            val parts = corePart.split('.').mapNotNull { seg ->
                seg.takeWhile { it.isDigit() }.toIntOrNull()
            }
            if (parts.isEmpty()) return null
            return ParsedSemVer(numbers = parts, isPrerelease = isPre)
        }
    }
}

/**
 * Minimal pure-Kotlin JSON parser so GitHub release metadata parsing works reliably in both
 * Android runtime and pure-JVM unit tests without `org.json` mocking dependencies.
 */
private class MiniJsonReader(private val src: String) {
    private var idx = 0

    fun parseValue(): Any? {
        skipWs()
        if (idx >= src.length) return null
        return when (src[idx]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected char '${src[idx]}' at $idx")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        idx++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWs()
        if (idx < src.length && src[idx] == '}') {
            idx++
            return map
        }
        while (idx < src.length) {
            skipWs()
            val key = parseString()
            skipWs()
            if (idx >= src.length || src[idx] != ':') throw IllegalArgumentException("Expected ':' at $idx")
            idx++
            val value = parseValue()
            map[key] = value
            skipWs()
            if (idx < src.length && src[idx] == ',') {
                idx++
            } else if (idx < src.length && src[idx] == '}') {
                idx++
                break
            } else {
                break
            }
        }
        return map
    }

    private fun parseArray(): List<Any?> {
        idx++ // '['
        val list = ArrayList<Any?>()
        skipWs()
        if (idx < src.length && src[idx] == ']') {
            idx++
            return list
        }
        while (idx < src.length) {
            list.add(parseValue())
            skipWs()
            if (idx < src.length && src[idx] == ',') {
                idx++
            } else if (idx < src.length && src[idx] == ']') {
                idx++
                break
            } else {
                break
            }
        }
        return list
    }

    private fun parseString(): String {
        if (idx >= src.length || src[idx] != '"') throw IllegalArgumentException("Expected '\"' at $idx")
        idx++
        val sb = StringBuilder()
        while (idx < src.length) {
            val ch = src[idx++]
            if (ch == '"') return sb.toString()
            if (ch == '\\' && idx < src.length) {
                when (val esc = src[idx++]) {
                    '"', '\\', '/' -> sb.append(esc)
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (idx + 4 <= src.length) {
                            val hex = src.substring(idx, idx + 4)
                            idx += 4
                            hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                        }
                    }
                    else -> sb.append(esc)
                }
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun parseLiteral(expected: String, value: Any?): Any? {
        if (!src.startsWith(expected, startIndex = idx)) {
            throw IllegalArgumentException("Expected $expected at $idx")
        }
        idx += expected.length
        return value
    }

    private fun parseNumber(): Number {
        val start = idx
        if (src[idx] == '-') idx++
        while (idx < src.length && src[idx].isDigit()) idx++
        var isFloat = false
        if (idx < src.length && src[idx] == '.') {
            isFloat = true
            idx++
            while (idx < src.length && src[idx].isDigit()) idx++
        }
        if (idx < src.length && (src[idx] == 'e' || src[idx] == 'E')) {
            isFloat = true
            idx++
            if (idx < src.length && (src[idx] == '+' || src[idx] == '-')) idx++
            while (idx < src.length && src[idx].isDigit()) idx++
        }
        val numStr = src.substring(start, idx)
        return if (isFloat) {
            numStr.toDoubleOrNull() ?: 0.0
        } else {
            numStr.toLongOrNull() ?: 0L
        }
    }

    private fun skipWs() {
        while (idx < src.length && src[idx].isWhitespace()) idx++
    }
}
