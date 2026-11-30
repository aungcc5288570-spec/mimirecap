package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.example.model.AppUpdateCheckResult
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
 * Checks GitHub Releases (`aungcc5288570-spec/mimirecap/releases/latest` with fallback to
 * `/releases`), downloads `.apk` assets with streaming progress into `cacheDir/updates/`, and
 * opens the Android Package Installer via [FileProvider] + `Intent.ACTION_VIEW`.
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
        currentVersionCode: Int = 1,
        endpointUrl: String = GITHUB_LATEST_RELEASE_URL,
    ): AppUpdateReleaseInfo? {
        return when (
            val result = checkLatestReleaseDetailedBlocking(
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                endpointUrl = endpointUrl,
            )
        ) {
            is AppUpdateCheckResult.UpdateAvailable -> result.release
            else -> null
        }
    }

    fun checkLatestReleaseDetailedBlocking(
        currentVersionName: String,
        currentVersionCode: Int = 1,
        endpointUrl: String = GITHUB_LATEST_RELEASE_URL,
        releasesFallbackUrl: String = resolveReleasesFallbackUrl(endpointUrl),
    ): AppUpdateCheckResult {
        safeLogD("Checking latest release: url=$endpointUrl, local=$currentVersionName (code=$currentVersionCode)")
        return try {
            httpClient.newCall(buildGitHubGetRequest(endpointUrl)).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (response.code == 404) {
                    safeLogW(
                        "GitHub /releases/latest returned HTTP 404; falling back to releases list: $releasesFallbackUrl"
                    )
                    return checkFirstReleaseFromListBlocking(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode,
                        releasesUrl = releasesFallbackUrl,
                    )
                }

                if (!response.isSuccessful) {
                    val apiMsg = extractGitHubErrorMessage(rawBody)
                        ?: response.message.takeIf { it.isNotBlank() }
                        ?: "HTTP ${response.code}"
                    safeLogW("GitHub latest release HTTP ${response.code}: $apiMsg")
                    return AppUpdateCheckResult.Error(
                        httpCode = response.code,
                        message = "HTTP ${response.code}: $apiMsg",
                    )
                }

                if (rawBody.isBlank()) {
                    safeLogW("GitHub latest release returned empty response body")
                    return AppUpdateCheckResult.Error(
                        httpCode = response.code,
                        message = "Empty response from GitHub Releases API",
                    )
                }

                val parsed = parseGitHubReleasePayload(rawBody)
                if (parsed == null) {
                    safeLogW("Failed to parse GitHub release JSON")
                    return AppUpdateCheckResult.Error(
                        httpCode = response.code,
                        message = "Invalid release metadata from GitHub",
                    )
                }

                evaluateParsedRelease(
                    parsed = parsed,
                    httpCode = response.code,
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                )
            }
        } catch (e: Exception) {
            safeLogE("GitHub release check failed", e)
            AppUpdateCheckResult.Error(
                httpCode = null,
                message = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e::class.java.simpleName,
            )
        }
    }

    private fun checkFirstReleaseFromListBlocking(
        currentVersionName: String,
        currentVersionCode: Int,
        releasesUrl: String,
    ): AppUpdateCheckResult {
        safeLogD("Checking releases list fallback: url=$releasesUrl")
        httpClient.newCall(buildGitHubGetRequest(releasesUrl)).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (response.code == 404) {
                safeLogD("GitHub releases list returned HTTP 404; treating as no releases published yet")
                return AppUpdateCheckResult.UpToDate(
                    latestTagName = "",
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                    noReleasesPublished = true,
                )
            }

            if (!response.isSuccessful) {
                val apiMsg = extractGitHubErrorMessage(rawBody)
                    ?: response.message.takeIf { it.isNotBlank() }
                    ?: "HTTP ${response.code}"
                safeLogW("GitHub releases list HTTP ${response.code}: $apiMsg")
                return AppUpdateCheckResult.Error(
                    httpCode = response.code,
                    message = "HTTP ${response.code}: $apiMsg",
                )
            }

            val parsedFirst = parseFirstPublishedReleaseFromArray(rawBody)
            if (parsedFirst == null) {
                safeLogD("GitHub releases list is empty or has no published releases")
                return AppUpdateCheckResult.UpToDate(
                    latestTagName = "",
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                    noReleasesPublished = true,
                )
            }

            return evaluateParsedRelease(
                parsed = parsedFirst,
                httpCode = response.code,
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
            )
        }
    }

    private fun evaluateParsedRelease(
        parsed: ParsedGitHubReleasePayload,
        httpCode: Int,
        currentVersionName: String,
        currentVersionCode: Int,
    ): AppUpdateCheckResult {
        if (parsed.isDraft) {
            safeLogD("Latest release ${parsed.tagName} is marked draft; treating as up to date")
            return AppUpdateCheckResult.UpToDate(
                latestTagName = parsed.tagName.ifBlank { currentVersionName },
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                noReleasesPublished = parsed.tagName.isBlank(),
            )
        }

        if (parsed.tagName.isBlank()) {
            safeLogW("GitHub release payload missing tag_name")
            return AppUpdateCheckResult.Error(
                httpCode = httpCode,
                message = "GitHub release tag_name is missing",
            )
        }

        val newer = isRemoteVersionNewer(
            remoteVersion = parsed.tagName,
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode,
        )
        safeLogD(
            "Release comparison: remote=${parsed.tagName} vs local=$currentVersionName (code=$currentVersionCode) -> newer=$newer, hasApk=${parsed.release != null}"
        )

        if (!newer) {
            return AppUpdateCheckResult.UpToDate(
                latestTagName = parsed.tagName,
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
            )
        }

        val release = parsed.release
        if (release == null) {
            safeLogW("Newer release ${parsed.tagName} found but no .apk asset attached")
            return AppUpdateCheckResult.MissingApkAsset(
                releaseTag = parsed.tagName,
                releaseUrl = parsed.htmlUrl,
            )
        }

        safeLogD("Update available: ${release.displayVersion} (${release.apkFileName})")
        return AppUpdateCheckResult.UpdateAvailable(release)
    }

    private fun buildGitHubGetRequest(url: String): Request {
        return Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("Cache-Control", "no-cache")
            .header("User-Agent", "MiniRecapStudio-Updater")
            .get()
            .build()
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
        private const val TAG = "AppUpdateManager"

        const val GITHUB_LATEST_RELEASE_URL =
            "https://api.github.com/repos/aungcc5288570-spec/mimirecap/releases/latest"

        const val GITHUB_RELEASES_LIST_URL =
            "https://api.github.com/repos/aungcc5288570-spec/mimirecap/releases"

        internal fun resolveReleasesFallbackUrl(latestEndpointUrl: String): String {
            val trimmed = latestEndpointUrl.trim().trimEnd('/')
            return if (trimmed.endsWith("/releases/latest")) {
                trimmed.removeSuffix("/latest")
            } else {
                GITHUB_RELEASES_LIST_URL
            }
        }

        private val SEMVER_REGEX = Regex("""(\d+(?:\.\d+)*)(-[0-9A-Za-z.-]+)?(?:\+(\d+))?""")

        private fun safeLogD(msg: String) {
            try {
                Log.d(TAG, msg)
            } catch (_: Throwable) {
                // Ignored in pure JVM unit tests without Android runtime
            }
        }

        private fun safeLogW(msg: String) {
            try {
                Log.w(TAG, msg)
            } catch (_: Throwable) {
                // Ignored in pure JVM unit tests
            }
        }

        private fun safeLogE(msg: String, tr: Throwable? = null) {
            try {
                if (tr != null) Log.e(TAG, msg, tr) else Log.e(TAG, msg)
            } catch (_: Throwable) {
                // Ignored in pure JVM unit tests
            }
        }

        private fun extractGitHubErrorMessage(rawBody: String): String? {
            if (rawBody.isBlank()) return null
            val root = runCatching { MiniJsonReader(rawBody).parseValue() as? Map<*, *> }.getOrNull()
                ?: return null
            return (root["message"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        }

        internal data class ParsedGitHubReleasePayload(
            val isDraft: Boolean,
            val tagName: String,
            val htmlUrl: String,
            val release: AppUpdateReleaseInfo?,
        )

        internal fun parseGitHubReleasePayload(jsonText: String): ParsedGitHubReleasePayload? {
            val root = runCatching { MiniJsonReader(jsonText).parseValue() as? Map<*, *> }.getOrNull()
                ?: return null
            return parseGitHubReleaseMap(root)
        }

        internal fun parseFirstPublishedReleaseFromArray(jsonText: String): ParsedGitHubReleasePayload? {
            if (jsonText.isBlank()) return null
            val array = runCatching { MiniJsonReader(jsonText).parseValue() as? List<*> }.getOrNull()
                ?: return null
            val releaseMaps = array.mapNotNull { it as? Map<*, *> }
            if (releaseMaps.isEmpty()) return null
            val parsedList = releaseMaps.map { parseGitHubReleaseMap(it) }
            return parsedList.firstOrNull { !it.isDraft }
        }

        private fun parseGitHubReleaseMap(root: Map<*, *>): ParsedGitHubReleasePayload {

            val isDraft = root["draft"] == true
            val rawTag = (root["tag_name"] as? String).orEmpty().trim()
            val htmlUrl = (root["html_url"] as? String).orEmpty().trim()
            if (isDraft || rawTag.isEmpty()) {
                return ParsedGitHubReleasePayload(
                    isDraft = isDraft,
                    tagName = rawTag,
                    htmlUrl = htmlUrl,
                    release = null,
                )
            }

            val assets = (root["assets"] as? List<*>)
                ?.mapNotNull { it as? Map<*, *> }
                .orEmpty()

            val apkAsset = assets.firstOrNull { asset ->
                val name = (asset["name"] as? String).orEmpty()
                val url = (asset["browser_download_url"] as? String).orEmpty()
                val contentType = (asset["content_type"] as? String).orEmpty()
                name.endsWith(".apk", ignoreCase = true) ||
                    url.substringBefore('?').endsWith(".apk", ignoreCase = true) ||
                    contentType.equals("application/vnd.android.package-archive", ignoreCase = true)
            }

            val downloadUrl = (apkAsset?.get("browser_download_url") as? String).orEmpty().trim()
            val releaseInfo = if (apkAsset != null && downloadUrl.isNotEmpty()) {
                val assetName = (apkAsset["name"] as? String).orEmpty().trim()
                    .ifEmpty { "mini-recap-update.apk" }
                val assetSize = (apkAsset["size"] as? Number)?.toLong() ?: 0L
                val releaseNotes = (root["body"] as? String).orEmpty().trim()
                AppUpdateReleaseInfo(
                    tagName = rawTag,
                    displayVersion = normalizeDisplayVersion(rawTag),
                    releaseNotes = releaseNotes,
                    apkDownloadUrl = downloadUrl,
                    apkFileName = assetName,
                    apkSizeBytes = assetSize,
                )
            } else {
                null
            }

            return ParsedGitHubReleasePayload(
                isDraft = false,
                tagName = rawTag,
                htmlUrl = htmlUrl,
                release = releaseInfo,
            )
        }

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
            return parseGitHubReleasePayload(jsonText)?.release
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
            return isRemoteVersionNewer(
                remoteVersion = remoteVersion,
                currentVersionName = currentVersion,
                currentVersionCode = 1,
            )
        }

        fun isRemoteVersionNewer(
            remoteVersion: String,
            currentVersionName: String,
            currentVersionCode: Int,
        ): Boolean {
            val remote = parseSemVer(remoteVersion) ?: return false
            val current = parseSemVer(currentVersionName) ?: return false

            val maxLen = maxOf(remote.numbers.size, current.numbers.size, 3)
            for (i in 0 until maxLen) {
                val r = remote.numbers.getOrElse(i) { 0 }
                val c = current.numbers.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            // Equal numeric core: stable (no prerelease) > prerelease
            if (!remote.isPrerelease && current.isPrerelease) return true
            if (remote.isPrerelease && !current.isPrerelease) return false

            val remoteBuild = remote.buildCode
            if (remoteBuild != null && remoteBuild > currentVersionCode) return true
            return false
        }

        private data class ParsedSemVer(
            val numbers: List<Int>,
            val isPrerelease: Boolean,
            val buildCode: Int?,
        )

        private fun parseSemVer(raw: String): ParsedSemVer? {
            val match = SEMVER_REGEX.find(raw.trim()) ?: return null
            val corePart = match.groupValues[1]
            val prePart = match.groupValues[2]
            val buildPart = match.groupValues[3]
            val parts = corePart.split('.').mapNotNull { it.toIntOrNull() }
            if (parts.isEmpty()) return null
            return ParsedSemVer(
                numbers = parts,
                isPrerelease = prePart.isNotEmpty(),
                buildCode = buildPart.toIntOrNull(),
            )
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
