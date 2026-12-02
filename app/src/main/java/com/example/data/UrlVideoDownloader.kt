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
        if (targetFile.exists() && targetFile.length() > 32_768L) {
            onProgress(1f, targetFile.length(), targetFile.length())
            return@withContext targetFile
        }

        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
        if (tempFile.exists()) tempFile.delete()

        val reqBuilder = Request.Builder()
            .url(trimmedUrl)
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
            if (contentType.startsWith("text/html") || contentType.contains("mpegurl")) {
                throw IllegalStateException("URL returned a webpage/playlist instead of a direct MP4 video ($contentType)")
            }

            val totalBytes = body.contentLength()
            var copiedBytes = 0L
            val buf = ByteArray(64 * 1024)

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buf)
                        if (read < 0) break
                        output.write(buf, 0, read)
                        copiedBytes += read
                        val frac = if (totalBytes > 0L) {
                            (copiedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            // Asymptotic indicator when Content-Length is omitted
                            (copiedBytes.toFloat() / (copiedBytes.toFloat() + 4_000_000f)).coerceIn(0.05f, 0.92f)
                        }
                        onProgress(frac, copiedBytes, totalBytes)
                    }
                    output.flush()
                }
            }

            if (copiedBytes <= 4_096L) {
                runCatching { tempFile.delete() }
                throw IllegalStateException("Downloaded video file is empty or invalid")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                runCatching { tempFile.delete() }
            }
            onProgress(1f, copiedBytes, if (totalBytes > 0L) totalBytes else copiedBytes)
            targetFile
        }
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    const val DEFAULT_VIDEO_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
}
