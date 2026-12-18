package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.model.ComicAspectMode
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.RecapTargetLanguage
import com.example.model.SrtCue
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.roundToInt

data class ComicPanelTimelineSpec(
    val panelCount: Int,
    val perPanelDurationMs: Long,
    val totalDurationMs: Long,
    val panelCues: List<Pair<Long, Long>>,
)

data class LoadedComicPanels(
    val title: String,
    val sourceTypeLabel: String,
    val bitmaps: List<Bitmap>,
    val totalPagesAvailable: Int,
)

data class KenBurnsCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun width(): Float = (right - left).coerceAtLeast(0f)
    fun height(): Float = (bottom - top).coerceAtLeast(0f)
}

/**
 * Engine for **Feature #10: PDF / Novel / Manhwa-Comic Panel to Video Recap**.
 *
 * - Renders PDF pages via `android.graphics.pdf.PdfRenderer` (or loads multi-panel comic/manhwa
 *   images cleanly via sampled Bitmap decoding).
 * - Synthesizes a hardware-accelerated smooth Ken-Burns pan/zoom H.264 MP4 slideshow via
 *   `MediaCodec.createInputSurface()` + `MediaMuxer` so every existing AI Recap, Burmese TTS
 *   Voiceover, Karaoke Subtitles, 4K Super-Res Upscaler, and Timeline Editor tool works seamlessly.
 * - Includes pure-JVM storyboard timing, pan crop math, and offline narrative cue generation.
 */
object ComicPdfRecapEngine {

    const val MAX_PANELS_PER_VIDEO = 24
    private const val EXPORT_FPS = 15

    fun computePanelTimelineSpec(
        panelCount: Int,
        secondsPerPanel: Float,
        maxCapMs: Long = MAX_RECAP_DURATION_MS,
    ): ComicPanelTimelineSpec {
        val safeCount = panelCount.coerceIn(1, 60)
        val rawPerPanelMs = (secondsPerPanel.coerceIn(1.5f, 12.0f) * 1000f).roundToLongSafe()
        val rawTotal = safeCount * rawPerPanelMs
        val clampedTotal = rawTotal.coerceAtMost(maxCapMs.coerceAtLeast(3_000L))
        val effectivePerPanel = (clampedTotal / safeCount).coerceAtLeast(1_200L)
        val cues = (0 until safeCount).map { idx ->
            val start = idx * effectivePerPanel
            val end = if (idx == safeCount - 1) {
                (start + effectivePerPanel).coerceAtLeast(start + 1_200L)
            } else {
                (idx + 1) * effectivePerPanel
            }
            start to end
        }
        return ComicPanelTimelineSpec(
            panelCount = safeCount,
            perPanelDurationMs = effectivePerPanel,
            totalDurationMs = cues.lastOrNull()?.second ?: 4_000L,
            panelCues = cues,
        )
    }

    /**
     * Computes a smooth Ken-Burns source crop rectangle (`0f..sourceW`, `0f..sourceH`) that covers
     * the target video frame cleanly while gently zooming/panning across comic & manhwa artwork.
     */
    fun computeKenBurnsSourceRectF(
        sourceW: Int,
        sourceH: Int,
        targetW: Int,
        targetH: Int,
        panelIndex: Int,
        progress: Float,
    ): KenBurnsCropRect {
        val sw = sourceW.coerceAtLeast(16).toFloat()
        val sh = sourceH.coerceAtLeast(16).toFloat()
        val tw = targetW.coerceAtLeast(16).toFloat()
        val th = targetH.coerceAtLeast(16).toFloat()
        val t = progress.coerceIn(0f, 1f)

        val srcAspect = sw / sh
        val dstAspect = tw / th

        // Base cover rectangle fitting destination aspect inside source bounds
        val baseCropW: Float
        val baseCropH: Float
        if (srcAspect > dstAspect) {
            baseCropH = sh
            baseCropW = sh * dstAspect
        } else {
            baseCropW = sw
            baseCropH = sw / dstAspect
        }

        // Tall vertical manhwa strip -> gentle top-to-bottom or slight zoom travel
        val isTallScrollPanel = sh > sw * 1.45f && baseCropH < sh * 0.90f
        if (isTallScrollPanel) {
            val maxYOffset = (sh - baseCropH).coerceAtLeast(0f)
            val zoomFactor = 1.0f + (0.04f * t)
            val cropW = (baseCropW / zoomFactor).coerceAtLeast(32f)
            val cropH = (baseCropH / zoomFactor).coerceAtLeast(32f)
            val x = ((sw - cropW) / 2f).coerceAtLeast(0f)
            val yTravel = maxYOffset * if (panelIndex % 2 == 0) t else (1f - t * 0.65f)
            val y = yTravel.coerceIn(0f, (sh - cropH).coerceAtLeast(0f))
            return KenBurnsCropRect(x, y, x + cropW, y + cropH)
        }

        // Standard comic panel or PDF page -> subtle zoom-in + alternating drift
        val zoom = if (panelIndex % 2 == 0) {
            1.02f + 0.08f * t
        } else {
            1.10f - 0.07f * t
        }
        val cropW = (baseCropW / zoom).coerceIn(32f, sw)
        val cropH = (baseCropH / zoom).coerceIn(32f, sh)
        val slackX = (sw - cropW).coerceAtLeast(0f)
        val slackY = (sh - cropH).coerceAtLeast(0f)
        val dirX = if (panelIndex % 3 == 0) t else (1f - t)
        val x = (slackX * 0.5f) + (slackX * 0.35f * (dirX - 0.5f))
        val y = (slackY * 0.5f) + (slackY * 0.25f * (t - 0.5f))
        val clampedX = x.coerceIn(0f, slackX)
        val clampedY = y.coerceIn(0f, slackY)
        return KenBurnsCropRect(clampedX, clampedY, clampedX + cropW, clampedY + cropH)
    }

    fun buildComicRecapContextNotes(
        sourceLabel: String,
        sourceTypeLabel: String,
        panelCount: Int,
        totalDurationMs: Long,
        userNotes: String,
    ): String {
        val cleanNotes = userNotes.trim()
        val durationSec = (totalDurationMs / 1000L).coerceAtLeast(3L)
        return buildString {
            append("[COMIC/PDF STORYBOARD SOURCE] Title: ")
            append(sourceLabel.ifBlank { "Manhwa / Comic Story" })
            append(" | Format: ").append(sourceTypeLabel.ifBlank { "Comic Panels" })
            append(" | Total Panels/Pages: ").append(panelCount)
            append(" | Slideshow Video Duration: ").append(durationSec).append("s. ")
            append("Narrate each visual panel chronologically with dramatic Burmese movie/manhwa recap energy, character actions, and cliffhangers.")
            if (cleanNotes.isNotEmpty()) {
                append("\nUser Story Context / Notes:\n").append(cleanNotes)
            }
        }
    }

    fun buildComicOfflineScriptFallback(
        title: String,
        panelCount: Int,
        totalDurationMs: Long,
        notes: String,
        targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
    ): List<SrtCue> {
        val safeCount = panelCount.coerceIn(1, 24)
        val perCueMs = (totalDurationMs / safeCount).coerceAtLeast(1_500L)
        val noteLines = notes.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        val displayTitle = title.trim().ifBlank { "Comic Recap" }

        return (0 until safeCount).map { idx ->
            val start = idx * perCueMs
            val end = if (idx == safeCount - 1) totalDurationMs.coerceAtLeast(start + 1_500L) else (idx + 1) * perCueMs
            val customHint = noteLines.getOrNull(idx)
            val text = when {
                customHint != null -> customHint
                targetLanguage == RecapTargetLanguage.MYANMAR -> when (idx) {
                    0 -> "ဒီနေ့မှာတော့ 「$displayTitle」 ရဲ့ စိတ်ဝင်စားဖွယ် ဇာတ်လမ်းအစပိုင်းကို ကြည့်ရှုကြရအောင်..."
                    safeCount - 1 -> "နောက်ဆုံးအခန်းမှာတော့ မထင်မှတ်ထားတဲ့ လှည့်ကွက်တစ်ခု ဖြစ်ပေါ်လာပြီး ဇာတ်လမ်းက ပိုပြီးရင်ခုန်စရာ ဖြစ်လာပါတော့တယ်။"
                    else -> "အခန်း (${idx + 1}) မှာတော့ ဇာတ်ကောင်တွေကြား အရေးကြီးတဲ့ အဖြစ်အပျက်တစ်ခု ဆက်လက်ဖြစ်ပွားနေပါတယ်။"
                }
                else -> when (idx) {
                    0 -> "Let's dive into the opening scene of $displayTitle as tension begins to build."
                    safeCount - 1 -> "In this final panel, an unexpected twist raises the stakes for everyone involved."
                    else -> "In scene ${idx + 1}, the confrontation deepens and new secrets come to light."
                }
            }
            SrtCue(index = idx + 1, startMs = start, endMs = end, text = text)
        }
    }

    fun loadPdfPages(
        context: Context,
        pdfUri: Uri,
        maxPages: Int = MAX_PANELS_PER_VIDEO,
        maxDimPx: Int = 1080,
    ): LoadedComicPanels {
        val displayName = resolveUriDisplayName(context, pdfUri, "PDF Story")
        val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(pdfUri, "r")
            ?: error("Unable to open selected PDF document")
        val bitmaps = mutableListOf<Bitmap>()
        var totalPages = 0
        pfd.use { fd ->
            PdfRenderer(fd).use { renderer ->
                totalPages = renderer.pageCount.coerceAtLeast(0)
                val renderCount = minOf(totalPages, maxPages.coerceIn(1, MAX_PANELS_PER_VIDEO))
                for (i in 0 until renderCount) {
                    renderer.openPage(i).use { page ->
                        val rawW = page.width.coerceAtLeast(1)
                        val rawH = page.height.coerceAtLeast(1)
                        val scale = (maxDimPx.toFloat() / maxOf(rawW, rawH).toFloat()).coerceAtMost(2.5f)
                        val outW = (rawW * scale).roundToInt().coerceIn(320, maxDimPx)
                        val outH = (rawH * scale).roundToInt().coerceIn(320, maxDimPx)
                        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        canvas.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps += bmp
                    }
                }
            }
        }
        require(bitmaps.isNotEmpty()) { "Selected PDF contains zero readable pages" }
        return LoadedComicPanels(
            title = displayName,
            sourceTypeLabel = "PDF Document",
            bitmaps = bitmaps,
            totalPagesAvailable = totalPages,
        )
    }

    fun loadImagePanels(
        context: Context,
        uris: List<Uri>,
        maxPanels: Int = MAX_PANELS_PER_VIDEO,
        maxDimPx: Int = 1080,
    ): LoadedComicPanels {
        val selected = uris.take(maxPanels.coerceIn(1, MAX_PANELS_PER_VIDEO))
        val bitmaps = mutableListOf<Bitmap>()
        for (uri in selected) {
            decodeSampledBitmap(context, uri, maxDimPx)?.let { bitmaps += it }
        }
        require(bitmaps.isNotEmpty()) { "Unable to decode any selected comic panel images" }
        val firstName = resolveUriDisplayName(context, selected.first(), "Manhwa Panels")
        val label = if (selected.size > 1) "$firstName (+${selected.size - 1})" else firstName
        return LoadedComicPanels(
            title = label,
            sourceTypeLabel = "Manhwa / Comic Panels",
            bitmaps = bitmaps,
            totalPagesAvailable = uris.size,
        )
    }

    /**
     * Encodes [bitmaps] into a smooth Ken-Burns animated H.264 MP4 using Android's native
     * `MediaCodec` input surface + `MediaMuxer` (zero external native dependencies).
     */
    fun synthesizeKenBurnsSlideshowMp4(
        cacheDir: File,
        title: String,
        bitmaps: List<Bitmap>,
        aspectMode: ComicAspectMode,
        secondsPerPanel: Float,
        onProgress: (Float) -> Unit = {},
    ): File {
        require(bitmaps.isNotEmpty()) { "At least one page or comic panel bitmap is required" }
        val spec = computePanelTimelineSpec(
            panelCount = bitmaps.size,
            secondsPerPanel = secondsPerPanel,
        )
        val width = (aspectMode.width / 2) * 2
        val height = (aspectMode.height / 2) * 2

        val outDir = File(cacheDir, "comic_pdf_videos").apply { mkdirs() }
        val safeTitle = title.replace(Regex("""[^A-Za-z0-9._-]"""), "_").take(28).ifBlank { "comic" }
        val outFile = File(outDir, "${safeTitle}_${System.currentTimeMillis()}.mp4")
        if (outFile.exists()) outFile.delete()

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, if (width * height > 900_000) 2_600_000 else 1_800_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, EXPORT_FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var inputSurface: android.view.Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var encodedFrameIndex = 0L
        val frameDurationUs = 1_000_000L / EXPORT_FPS

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 11, 22) }

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) {
                encoder.signalEndOfInputStream()
            }
            val bufferInfo = MediaCodec.BufferInfo()
            while (true) {
                val outIndex = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) break
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer!!.addTrack(encoder.outputFormat)
                            muxer!!.start()
                            muxerStarted = true
                        }
                    }
                    outIndex >= 0 -> {
                        val encoded: ByteBuffer? = encoder.getOutputBuffer(outIndex)
                        if (encoded != null && bufferInfo.size > 0 &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                            muxerStarted
                        ) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            bufferInfo.presentationTimeUs = encodedFrameIndex * frameDurationUs
                            encodedFrameIndex++
                            muxer!!.writeSampleData(trackIndex, encoded, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }
        }

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            encoder.start()

            val framesPerPanel = ((spec.perPanelDurationMs / 1000.0) * EXPORT_FPS).roundToInt().coerceAtLeast(18)
            val totalFrames = bitmaps.size * framesPerPanel
            val dstRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
            val srcRect = Rect()
            var globalFrame = 0

            for ((panelIdx, bmp) in bitmaps.withIndex()) {
                for (f in 0 until framesPerPanel) {
                    val progress = if (framesPerPanel <= 1) 0f else f.toFloat() / (framesPerPanel - 1)
                    val cropF = computeKenBurnsSourceRectF(
                        sourceW = bmp.width,
                        sourceH = bmp.height,
                        targetW = width,
                        targetH = height,
                        panelIndex = panelIdx,
                        progress = progress,
                    )
                    srcRect.set(
                        cropF.left.roundToInt().coerceIn(0, bmp.width - 1),
                        cropF.top.roundToInt().coerceIn(0, bmp.height - 1),
                        cropF.right.roundToInt().coerceIn(1, bmp.width),
                        cropF.bottom.roundToInt().coerceIn(1, bmp.height),
                    )
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
                        canvas.drawBitmap(bmp, srcRect, dstRect, paint)
                        // Subtle edge vignette fade on first 3 & last 3 frames for cinematic panel cut
                        val edgeAlpha = when {
                            f < 3 -> ((3 - f) * 52).coerceIn(0, 180)
                            f > framesPerPanel - 4 -> ((f - (framesPerPanel - 4)) * 45).coerceIn(0, 180)
                            else -> 0
                        }
                        if (edgeAlpha > 0) {
                            canvas.drawColor(Color.argb(edgeAlpha, 8, 6, 14))
                        }
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drainEncoder(endOfStream = false)
                    globalFrame++
                    if (globalFrame % 6 == 0 || globalFrame == totalFrames) {
                        onProgress((globalFrame.toFloat() / totalFrames.coerceAtLeast(1)).coerceIn(0f, 0.98f))
                    }
                }
            }
            drainEncoder(endOfStream = true)
            onProgress(1.0f)
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }

        require(outFile.exists() && outFile.length() > 4_096L) {
            "Failed to generate Ken-Burns MP4 from comic/PDF panels"
        }
        return outFile
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return@runCatching null
            var inSample = 1
            while ((rawW / inSample) > maxDimPx * 2 || (rawH / inSample) > maxDimPx * 2) {
                inSample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = inSample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null
            val scale = maxDimPx.toFloat() / maxOf(decoded.width, decoded.height).coerceAtLeast(1)
            if (scale < 0.96f) {
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(32)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(32)
                val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }
        }.getOrNull()
    }

    private fun resolveUriDisplayName(context: Context, uri: Uri, fallback: String): String {
        val queried = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
        return queried?.trim()?.takeIf { it.isNotEmpty() } ?: fallback
    }

    private fun Float.roundToLongSafe(): Long = this.roundToInt().toLong()
}
