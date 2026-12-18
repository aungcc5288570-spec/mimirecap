package com.example.data

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

/**
 * Engine for **Feature #19: Hardware-Accelerated Fast Proxy Timeline Editor (Ultra Smooth Preview)**.
 *
 * - Heavy 1080p / 2K / 4K local video sources can stutter during real-time TextureView timeline
 *   scrubbing on mid-range Android devices.
 * - Transcodes heavy videos asynchronously to a lightweight **480p Fast Proxy MP4** (`~1.4 Mbps`,
 *   `0.5s` I-frame interval for instant seeking) stored under `cacheDir/video_proxies/`.
 * - Timeline preview (`MediaPlayer`) uses the 480p proxy when ready & enabled; Timeline MP4 export
 *   (`TimelineVideoExporter`) ALWAYS reads the original full-resolution `clips[i].sourceUri`.
 */
@OptIn(UnstableApi::class)
object FastProxyCacheEngine {

    const val PROXY_SHORT_EDGE_PX = 480
    private const val MIN_SOURCE_LONG_EDGE_FOR_PROXY = 960
    private const val PROXY_BITRATE_BPS = 1_400_000
    private const val PROXY_IFRAME_INTERVAL_SEC = 0.5f
    private const val MAX_CACHED_PROXIES = 6

    fun shouldGenerateProxy(
        sourceWidthPx: Int,
        sourceHeightPx: Int,
        durationMs: Long,
    ): Boolean {
        if (sourceWidthPx <= 0 || sourceHeightPx <= 0) return false
        val longEdge = maxOf(sourceWidthPx, sourceHeightPx)
        return longEdge >= MIN_SOURCE_LONG_EDGE_FOR_PROXY && durationMs >= 1_000L
    }

    fun computeProxyTargetDimensions(
        sourceWidthPx: Int,
        sourceHeightPx: Int,
        targetShortEdgePx: Int = PROXY_SHORT_EDGE_PX,
    ): Pair<Int, Int> {
        val sw = sourceWidthPx.coerceAtLeast(16)
        val sh = sourceHeightPx.coerceAtLeast(16)
        val shortEdge = minOf(sw, sh)
        if (shortEdge <= targetShortEdgePx) {
            return ((sw / 2) * 2) to ((sh / 2) * 2)
        }
        val scale = targetShortEdgePx.toFloat() / shortEdge.toFloat()
        val outW = (((sw * scale) / 2f).roundToInt() * 2).coerceAtLeast(240)
        val outH = (((sh * scale) / 2f).roundToInt() * 2).coerceAtLeast(240)
        return outW to outH
    }

    fun computeProxyCacheKey(
        sourceUriString: String,
        sourceWidthPx: Int,
        sourceHeightPx: Int,
        durationMs: Long,
    ): String {
        val input = "${sourceUriString.trim()}|${sourceWidthPx}x${sourceHeightPx}|$durationMs|v1"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }

    fun resolveProxyCacheFile(context: Context, cacheKey: String): File {
        val dir = File(context.cacheDir, "video_proxies").apply { mkdirs() }
        return File(dir, "proxy_${cacheKey}_480p.mp4")
    }

    fun evictOldProxiesIfNeeded(dir: File, maxFiles: Int = MAX_CACHED_PROXIES) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".mp4") } ?: return
        if (files.size <= maxFiles) return
        files.sortedBy { it.lastModified() }
            .take((files.size - maxFiles).coerceAtLeast(0))
            .forEach { runCatching { it.delete() } }
    }

    suspend fun getOrBuildFastProxy(
        context: Context,
        sourceUri: Uri,
        sourceWidthPx: Int,
        sourceHeightPx: Int,
        durationMs: Long,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.Main) {
        val cacheKey = computeProxyCacheKey(
            sourceUriString = sourceUri.toString(),
            sourceWidthPx = sourceWidthPx,
            sourceHeightPx = sourceHeightPx,
            durationMs = durationMs,
        )
        val cachedFile = resolveProxyCacheFile(context, cacheKey)
        if (cachedFile.exists() && cachedFile.length() > 8_192L) {
            cachedFile.setLastModified(System.currentTimeMillis())
            onProgress(1f)
            return@withContext cachedFile
        }

        val proxyDir = cachedFile.parentFile ?: File(context.cacheDir, "video_proxies").apply { mkdirs() }
        evictOldProxiesIfNeeded(proxyDir)

        val tempFile = File(proxyDir, "tmp_${cacheKey}_${System.nanoTime()}.mp4")
        if (tempFile.exists()) tempFile.delete()

        val (targetW, targetH) = computeProxyTargetDimensions(sourceWidthPx, sourceHeightPx)
        val shortEdge = minOf(targetW, targetH)
        val edited = EditedMediaItem.Builder(MediaItem.fromUri(sourceUri))
            .setEffects(
                Effects(
                    emptyList(),
                    listOf(Presentation.createForShortSide(shortEdge)),
                )
            )
            .build()

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(PROXY_BITRATE_BPS)
                    .setiFrameIntervalSeconds(PROXY_IFRAME_INTERVAL_SEC)
                    .build()
            )
            .build()

        suspendCancellableCoroutine { cont ->
            var progressJob: Job? = null
            val transformer = Transformer.Builder(context)
                .setEncoderFactory(encoderFactory)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(
                        composition: androidx.media3.transformer.Composition,
                        exportResult: ExportResult,
                    ) {
                        progressJob?.cancel()
                        onProgress(1f)
                        if (tempFile.exists() && tempFile.length() > 4_096L) {
                            runCatching {
                                if (cachedFile.exists()) cachedFile.delete()
                                if (!tempFile.renameTo(cachedFile)) {
                                    tempFile.copyTo(cachedFile, overwrite = true)
                                    tempFile.delete()
                                }
                            }
                        }
                        if (cont.isActive) {
                            cont.resume(if (cachedFile.exists()) cachedFile else tempFile)
                        }
                    }

                    override fun onError(
                        composition: androidx.media3.transformer.Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        progressJob?.cancel()
                        runCatching { tempFile.delete() }
                        if (cont.isActive) cont.resumeWithException(exportException)
                    }
                })
                .build()

            transformer.start(edited, tempFile.absolutePath)

            val holder = ProgressHolder()
            progressJob = CoroutineScope(Dispatchers.Main).launch {
                while (isActive && cont.isActive) {
                    val state = transformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress((holder.progress / 100f).coerceIn(0f, 0.99f))
                    }
                    delay(180L)
                }
            }

            cont.invokeOnCancellation {
                progressJob.cancel()
                runCatching { transformer.cancel() }
                runCatching { tempFile.delete() }
            }
        }
    }
}
