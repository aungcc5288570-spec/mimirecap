package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Downloads a resolved HTTP/HTTPS progressive video stream into app cache so that
 * inline playback, split part preview, MediaMetadataRetriever thumbnails, fast MP4 cuts,
 * and Save to Gallery all operate smoothly on a local MP4 file.
 */
object UrlVideoDownloader {

    private val defaultHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun cacheFileForUrl(context: Context, streamUrl: String): File {
        val dir = File(context.cacheDir, "url_downloads").apply { mkdirs() }
        val hash = sha256Short(streamUrl)
        return File(dir, "video_$hash.mp4")
    }

    fun isHlsManifestUrl(url: String): Boolean {
        val clean = url.trim().substringBefore('?').substringBefore('#').lowercase()
        return clean.endsWith(".m3u8") || clean.endsWith(".m3u")
    }

    fun isLikelyHtmlOrTextErrorBytes(prefix: ByteArray): Boolean {
        if (prefix.isEmpty()) return false
        val trimmed = String(prefix, 0, minOf(prefix.size, 128), Charsets.UTF_8)
            .trimStart()
            .lowercase()
        return trimmed.startsWith("<!doctype") ||
            trimmed.startsWith("<html") ||
            trimmed.startsWith("<?xml") ||
            trimmed.startsWith("<head") ||
            trimmed.startsWith("<body") ||
            trimmed.startsWith("#extm3u") ||
            trimmed.startsWith("{\"error\"")
    }

    fun isLikelyValidVideoContainerPrefix(prefix: ByteArray): Boolean {
        if (prefix.size < 12) return false
        if (isLikelyHtmlOrTextErrorBytes(prefix)) return false
        // MP4/MOV ISO BMFF box headers (`ftyp`, `moov`, `mdat`, `free`, `wide`, `skip`, `pnot`)
        val box4 = String(prefix, 4, 4, Charsets.US_ASCII)
        if (box4 in setOf("ftyp", "moov", "mdat", "free", "wide", "skip", "pnot", "uuid")) return true
        // WebM / Matroska EBML header: 1A 45 DF A3
        if ((prefix[0].toInt() and 0xFF) == 0x1A &&
            (prefix[1].toInt() and 0xFF) == 0x45 &&
            (prefix[2].toInt() and 0xFF) == 0xDF &&
            (prefix[3].toInt() and 0xFF) == 0xA3
        ) return true
        // FLV
        if (prefix[0] == 'F'.code.toByte() && prefix[1] == 'L'.code.toByte() && prefix[2] == 'V'.code.toByte()) return true
        // RIFF / AVI
        if (prefix[0] == 'R'.code.toByte() && prefix[1] == 'I'.code.toByte() && prefix[2] == 'F'.code.toByte() && prefix[3] == 'F'.code.toByte()) return true
        // MPEG-TS sync byte 0x47
        if ((prefix[0].toInt() and 0xFF) == 0x47) return true
        return true
    }

    fun isLikelyValidCachedVideoFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() <= 32_768L) return false
        val head = runCatching {
            val buf = ByteArray(128)
            file.inputStream().use { input ->
                val n = input.read(buf)
                if (n > 0) buf.copyOf(n) else ByteArray(0)
            }
        }.getOrDefault(ByteArray(0))
        if (head.size < 12) return false
        if (isLikelyHtmlOrTextErrorBytes(head)) return false
        return isLikelyValidVideoContainerPrefix(head)
    }

    suspend fun downloadToCache(
        context: Context,
        streamUrl: String,
        headers: Map<String, String> = emptyMap(),
        httpClient: OkHttpClient = defaultHttpClient,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _, _ -> },
    ): File = withContext(Dispatchers.IO) {
        val trimmedUrl = streamUrl.trim()
        require(trimmedUrl.startsWith("http://", ignoreCase = true) || trimmedUrl.startsWith("https://", ignoreCase = true)) {
            "Invalid video download URL"
        }
        require(!isHlsManifestUrl(trimmedUrl)) {
            "HLS (.m3u8) stream cannot be directly downloaded as a single MP4 file."
        }

        val targetFile = cacheFileForUrl(context, trimmedUrl)
        if (targetFile.exists()) {
            if (isLikelyValidCachedVideoFile(targetFile)) {
                onProgress(1f, targetFile.length(), targetFile.length())
                return@withContext targetFile
            } else {
                runCatching { targetFile.delete() }
            }
        }

        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
        if (tempFile.exists()) runCatching { tempFile.delete() }

        val candidateUrls = if (trimmedUrl.startsWith("http://", ignoreCase = true)) {
            listOf(trimmedUrl, "https://" + trimmedUrl.substringAfter("://"))
        } else {
            listOf(trimmedUrl)
        }

        var lastError: Throwable? = null
        try {
            for (attemptUrl in candidateUrls) {
                val attempt = runCatching {
                    downloadSingleAttempt(
                        attemptUrl = attemptUrl,
                        headers = headers,
                        httpClient = httpClient,
                        tempFile = tempFile,
                        onProgress = onProgress,
                    )
                }
                val copiedBytes = attempt.getOrNull()
                if (copiedBytes != null) {
                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        runCatching { tempFile.delete() }
                    }
                    onProgress(1f, copiedBytes, copiedBytes)
                    return@withContext targetFile
                }
                lastError = attempt.exceptionOrNull()
                runCatching { tempFile.delete() }
                if (lastError is kotlinx.coroutines.CancellationException) throw lastError
            }
            val msg = lastError?.message
            if (msg?.contains("CLEARTEXT", ignoreCase = true) == true) {
                throw IllegalStateException("HTTP cleartext video stream blocked by Android security — HTTPS link required.")
            }
            throw (lastError ?: IllegalStateException("Video download failed"))
        } finally {
            if (tempFile.exists()) runCatching { tempFile.delete() }
        }
    }

    private suspend fun downloadSingleAttempt(
        attemptUrl: String,
        headers: Map<String, String>,
        httpClient: OkHttpClient,
        tempFile: File,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Long {
        val reqBuilder = Request.Builder()
            .url(attemptUrl)
            .get()
        if (headers.none { it.key.equals("User-Agent", ignoreCase = true) }) {
            reqBuilder.header("User-Agent", DEFAULT_VIDEO_UA)
        }
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) {
                reqBuilder.header(k, v)
            }
        }

        httpClient.newCall(reqBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Video download failed (HTTP ${response.code})")
            }
            val body = response.body ?: throw IllegalStateException("Empty video response body")
            val contentType = response.header("Content-Type").orEmpty().lowercase()
            if (contentType.startsWith("text/html") ||
                contentType.contains("mpegurl") ||
                contentType.contains("application/json")
            ) {
                throw IllegalStateException("URL returned a webpage/playlist instead of a direct MP4 video ($contentType)")
            }

            val totalBytes = body.contentLength()
            var copiedBytes = 0L
            var headerChecked = false
            val buf = ByteArray(64 * 1024)

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buf)
                        if (read < 0) break
                        if (!headerChecked && read > 0) {
                            headerChecked = true
                            val prefix = buf.copyOf(minOf(read, 128))
                            if (isLikelyHtmlOrTextErrorBytes(prefix)) {
                                throw IllegalStateException("URL returned HTML/error response instead of video data")
                            }
                        }
                        output.write(buf, 0, read)
                        copiedBytes += read
                        val frac = if (totalBytes > 0L) {
                            (copiedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            (copiedBytes.toFloat() / (copiedBytes.toFloat() + 4_000_000f)).coerceIn(0.05f, 0.92f)
                        }
                        onProgress(frac, copiedBytes, totalBytes)
                    }
                    output.flush()
                }
            }

            if (copiedBytes <= 4_096L || !isLikelyValidCachedVideoFile(tempFile)) {
                throw IllegalStateException("Downloaded video file is empty or corrupt")
            }
            return copiedBytes
        }
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    const val DEFAULT_VIDEO_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
}
