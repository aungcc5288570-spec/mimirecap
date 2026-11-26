package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.model.AutoSocialKit
import com.example.model.ThumbnailAspectRatio
import com.example.model.ThumbnailBackgroundSource
import com.example.model.ThumbnailMakerState
import com.example.model.ThumbnailTemplateStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class PixelCropRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(1)
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

/**
 * Pure-Kotlin calculations for aspect-fill frame cropping, headline extraction, and timestamp labels,
 * paired with Android Canvas high-res PNG thumbnail rendering & MediaMetadataRetriever frame capture.
 */
object ThumbnailCoverEngine {

    val BADGE_PRESETS: List<String> = listOf(
        "MINI RECAP",
        "FULL STORY",
        "EPISODE 1",
        "ENDING EXPLAINED",
        "ဇာတ်လမ်းအနှစ်ချုပ်",
    )

    fun computeCoverDimensions(aspect: ThumbnailAspectRatio): Pair<Int, Int> {
        return aspect.exportWidth to aspect.exportHeight
    }

    /**
     * Computes a centered aspect-fill source crop rectangle so any video or photo fills the target
     * canvas cleanly with zero stretching or letterboxing.
     */
    fun computeCenterCropRect(
        srcWidth: Int,
        srcHeight: Int,
        dstWidth: Int,
        dstHeight: Int,
    ): PixelCropRect {
        val safeSrcW = srcWidth.coerceAtLeast(1)
        val safeSrcH = srcHeight.coerceAtLeast(1)
        val targetAspect = dstWidth.coerceAtLeast(1).toFloat() / dstHeight.coerceAtLeast(1).toFloat()
        val srcAspect = safeSrcW.toFloat() / safeSrcH.toFloat()

        return if (srcAspect > targetAspect) {
            val cropW = (safeSrcH * targetAspect).roundToInt().coerceIn(1, safeSrcW)
            val left = ((safeSrcW - cropW) / 2).coerceAtLeast(0)
            PixelCropRect(left = left, top = 0, right = left + cropW, bottom = safeSrcH)
        } else {
            val cropH = (safeSrcW / targetAspect).roundToInt().coerceIn(1, safeSrcH)
            val top = ((safeSrcH - cropH) / 2).coerceAtLeast(0)
            PixelCropRect(left = 0, top = top, right = safeSrcW, bottom = top + cropH)
        }
    }

    fun sanitizeHeadline(raw: String): String {
        return raw.trim()
            .replace(Regex("\\s+"), " ")
            .take(80)
    }

    fun formatTimestampChip(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun buildDefaultHeadlineSuggestions(
        sourceTitle: String,
        kit: AutoSocialKit?,
        paragraphs: List<String>,
    ): List<String> {
        val candidates = linkedSetOf<String>()
        kit?.thumbnailTexts?.forEach { text ->
            sanitizeHeadline(text).takeIf { it.isNotBlank() }?.let(candidates::add)
        }
        kit?.titles?.forEach { title ->
            sanitizeHeadline(title).takeIf { it.isNotBlank() }?.let(candidates::add)
        }
        paragraphs.firstOrNull()?.let { firstPara ->
            val shortClause = firstPara
                .split(Regex("[။.!?\\n]+"))
                .firstOrNull { it.trim().length >= 8 }
                ?.let(::sanitizeHeadline)
            if (!shortClause.isNullOrBlank()) {
                candidates.add(shortClause.take(46))
            }
        }
        val cleanTitle = sanitizeHeadline(
            sourceTitle.substringBeforeLast('.')
        )
        if (cleanTitle.isNotBlank()) {
            candidates.add(cleanTitle)
        }
        if (candidates.isEmpty()) {
            candidates.add("မထင်မှတ်ထားတဲ့ ဇာတ်သိမ်း")
            candidates.add("လျှို့ဝှက်ချက်ကြီး ပေါ်ပေါက်ခြင်း")
            candidates.add("FULL STORY RECAP")
        }
        return candidates.toList().take(6)
    }

    suspend fun captureVideoFrame(
        context: Context,
        videoUri: Uri,
        timestampMs: Long,
        maxDimensionPx: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, videoUri)
            val timeUs = timestampMs.coerceAtLeast(0L) * 1000L
            val raw = runCatching {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull() ?: runCatching {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
            }.getOrNull() ?: return@withContext null

            scaleBitmapDown(raw, maxDimensionPx)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun renderHighResThumbnailBitmap(
        context: Context,
        state: ThumbnailMakerState,
    ): Bitmap = withContext(Dispatchers.IO) {
        val (outW, outH) = computeCoverDimensions(state.aspectRatio)
        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background layer (Video Frame / Picked Photo / Cinematic Gradient)
        val bgBitmap: Bitmap? = when (state.backgroundSource) {
            ThumbnailBackgroundSource.VIDEO_FRAME -> state.capturedFrameBitmap
            ThumbnailBackgroundSource.CUSTOM_IMAGE -> state.customImageUriString?.let { uriStr ->
                SharedPreferencesWatermarkStore.decodeSampledBitmap(
                    context = context,
                    uri = Uri.parse(uriStr),
                    maxDimPx = max(outW, outH),
                )
            }
            ThumbnailBackgroundSource.STUDIO_GRADIENT -> null
        }

        if (bgBitmap != null) {
            val crop = computeCenterCropRect(bgBitmap.width, bgBitmap.height, outW, outH)
            canvas.drawBitmap(
                bgBitmap,
                Rect(crop.left, crop.top, crop.right, crop.bottom),
                Rect(0, 0, outW, outH),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
            )
            if (state.backgroundSource == ThumbnailBackgroundSource.CUSTOM_IMAGE &&
                bgBitmap !== state.capturedFrameBitmap
            ) {
                bgBitmap.recycle()
            }
        } else {
            val studioBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    outW.toFloat(),
                    outH.toFloat(),
                    intArrayOf(0xFF1A0F32.toInt(), 0xFF0A0714.toInt(), 0xFF281709.toInt()),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), studioBgPaint)
        }

        val unitScale = minOf(outW, outH) / 720f
        val vignette = state.vignetteStrength.coerceIn(0f, 0.90f)

        // 2. Template Vignette & Decorative Backdrop Plate
        drawTemplateAtmosphere(
            canvas = canvas,
            w = outW.toFloat(),
            h = outH.toFloat(),
            template = state.templateStyle,
            vignette = vignette,
            unitScale = unitScale,
        )

        val typeface = runCatching {
            ResourcesCompat.getFont(context, state.font.fontResId)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        val padH = 56f * unitScale
        val padV = 46f * unitScale

        // 3. Top Badge Pill
        val badge = state.badgeText.trim()
        if (badge.isNotEmpty()) {
            drawBadgePill(
                canvas = canvas,
                badge = badge,
                typeface = typeface,
                left = padH,
                top = padV,
                unitScale = unitScale,
                centered = state.templateStyle == ThumbnailTemplateStyle.REELS_CENTER_POP,
                canvasWidth = outW.toFloat(),
            )
        }

        // 4. Headline Typography with bold contrast & drop shadow
        val headline = state.headlineText.trim().ifEmpty { "MINI RECAP COVER" }
        val textMaxW = (outW - padH * 2f).roundToInt().coerceAtLeast(180)
        val baseTextSize = (64f * state.textScale.coerceIn(0.75f, 1.45f) * unitScale)
            .coerceIn(32f, 132f)
        val alignment = when (state.templateStyle) {
            ThumbnailTemplateStyle.REELS_CENTER_POP,
            ThumbnailTemplateStyle.SPLIT_POSTER -> Layout.Alignment.ALIGN_CENTER
            ThumbnailTemplateStyle.CINEMA_BOTTOM,
            ThumbnailTemplateStyle.MINIMAL_CORNER -> Layout.Alignment.ALIGN_NORMAL
        }

        val strokePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = baseTextSize
            style = Paint.Style.STROKE
            strokeWidth = (7f * unitScale).coerceAtLeast(3f)
            color = 0xEE07050D.toInt()
        }
        val fillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = baseTextSize
            color = state.headlineColorArgb.toInt()
            setShadowLayer(12f * unitScale, 0f, 4f * unitScale, 0xDD000000.toInt())
        }

        val strokeLayout = StaticLayout.Builder
            .obtain(headline, 0, headline.length, strokePaint, textMaxW)
            .setAlignment(alignment)
            .setMaxLines(3)
            .setLineSpacing(4f * unitScale, 1.05f)
            .build()

        val fillLayout = StaticLayout.Builder
            .obtain(headline, 0, headline.length, fillPaint, textMaxW)
            .setAlignment(alignment)
            .setMaxLines(3)
            .setLineSpacing(4f * unitScale, 1.05f)
            .build()

        val headlineY = when (state.templateStyle) {
            ThumbnailTemplateStyle.CINEMA_BOTTOM -> (outH - padV - 64f * unitScale - fillLayout.height)
            ThumbnailTemplateStyle.SPLIT_POSTER -> (outH * 0.77f - fillLayout.height / 2f)
            ThumbnailTemplateStyle.REELS_CENTER_POP -> (outH * 0.50f - fillLayout.height / 2f)
            ThumbnailTemplateStyle.MINIMAL_CORNER -> (outH - padV - 60f * unitScale - fillLayout.height)
        }.coerceIn(padV + 50f * unitScale, (outH - fillLayout.height - 40f * unitScale).coerceAtLeast(40f))

        if (state.templateStyle == ThumbnailTemplateStyle.REELS_CENTER_POP) {
            val boxPadH = 26f * unitScale
            val boxPadV = 20f * unitScale
            val maxLineW = (0 until fillLayout.lineCount)
                .maxOfOrNull { fillLayout.getLineWidth(it) }
                ?.coerceAtLeast(180f)
                ?: textMaxW.toFloat()
            val boxLeft = ((outW - maxLineW) / 2f - boxPadH).coerceAtLeast(24f)
            val boxRight = (boxLeft + maxLineW + boxPadH * 2f).coerceAtMost(outW - 24f)
            val cardRect = RectF(
                boxLeft,
                headlineY - boxPadV,
                boxRight,
                headlineY + fillLayout.height + boxPadV,
            )
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCC090711.toInt()
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xD9F5C451.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 3.5f * unitScale
            }
            canvas.drawRoundRect(cardRect, 22f * unitScale, 22f * unitScale, cardPaint)
            canvas.drawRoundRect(cardRect, 22f * unitScale, 22f * unitScale, borderPaint)
        }

        canvas.save()
        canvas.translate(padH, headlineY)
        strokeLayout.draw(canvas)
        fillLayout.draw(canvas)
        canvas.restore()

        // 5. Channel Handle & Optional Logo Footer
        val handle = state.channelTag.trim()
        val logoBitmap = if (state.showChannelLogo && !state.logoUriString.isNullOrBlank()) {
            SharedPreferencesWatermarkStore.decodeSampledBitmap(
                context = context,
                uri = Uri.parse(state.logoUriString),
                maxDimPx = (96 * unitScale).roundToInt().coerceIn(48, 160),
            )
        } else {
            null
        }
        if (handle.isNotEmpty() || logoBitmap != null) {
            drawChannelFooter(
                canvas = canvas,
                handle = handle,
                logo = logoBitmap,
                typeface = typeface,
                left = padH,
                bottom = outH - 26f * unitScale,
                unitScale = unitScale,
            )
            logoBitmap?.recycle()
        }

        bitmap
    }

    private fun drawTemplateAtmosphere(
        canvas: Canvas,
        w: Float,
        h: Float,
        template: ThumbnailTemplateStyle,
        vignette: Float,
        unitScale: Float,
    ) {
        val alphaTop = (vignette * 145).roundToInt().coerceIn(0, 220)
        val alphaBottom = (vignette * 235).roundToInt().coerceIn(0, 245)

        when (template) {
            ThumbnailTemplateStyle.CINEMA_BOTTOM -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        0f,
                        0f,
                        h,
                        intArrayOf(
                            Color.argb(alphaTop / 2, 9, 7, 17),
                            Color.argb(20, 9, 7, 17),
                            Color.argb(alphaBottom, 9, 7, 17),
                        ),
                        floatArrayOf(0f, 0.38f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w, h, paint)
            }

            ThumbnailTemplateStyle.SPLIT_POSTER -> {
                val splitY = h * 0.58f
                val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        splitY - 40f * unitScale,
                        0f,
                        h,
                        intArrayOf(
                            Color.TRANSPARENT,
                            Color.argb((vignette * 240).roundToInt().coerceIn(140, 250), 17, 11, 34),
                            Color.argb(248, 9, 7, 17),
                        ),
                        floatArrayOf(0f, 0.16f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, splitY - 40f * unitScale, w, h, platePaint)
                val goldLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFF5C451.toInt()
                    strokeWidth = 4f * unitScale
                }
                canvas.drawLine(w * 0.18f, splitY, w * 0.82f, splitY, goldLine)
            }

            ThumbnailTemplateStyle.REELS_CENTER_POP -> {
                val dim = Paint().apply {
                    color = Color.argb((vignette * 140).roundToInt().coerceIn(0, 180), 9, 7, 17)
                }
                canvas.drawRect(0f, 0f, w, h, dim)
            }

            ThumbnailTemplateStyle.MINIMAL_CORNER -> {
                val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        0f,
                        w * 0.72f,
                        h,
                        intArrayOf(
                            Color.TRANSPARENT,
                            Color.argb(alphaBottom, 9, 7, 17),
                        ),
                        floatArrayOf(0.35f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w, h, edge)
            }
        }
    }

    private fun drawBadgePill(
        canvas: Canvas,
        badge: String,
        typeface: Typeface,
        left: Float,
        top: Float,
        unitScale: Float,
        centered: Boolean,
        canvasWidth: Float,
    ) {
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 24f * unitScale
            color = 0xFF090711.toInt()
        }
        val textW = textPaint.measureText(badge)
        val fm = textPaint.fontMetrics
        val textH = fm.descent - fm.ascent
        val padH = 22f * unitScale
        val padV = 10f * unitScale
        val pillW = textW + padH * 2f
        val pillH = textH + padV * 2f
        val pillLeft = if (centered) (canvasWidth - pillW) / 2f else left
        val rect = RectF(pillLeft, top, pillLeft + pillW, top + pillH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF5C451.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, bgPaint)
        val baseline = rect.centerY() - ((fm.ascent + fm.descent) / 2f)
        canvas.drawText(badge, pillLeft + padH, baseline, textPaint)
    }

    private fun drawChannelFooter(
        canvas: Canvas,
        handle: String,
        logo: Bitmap?,
        typeface: Typeface,
        left: Float,
        bottom: Float,
        unitScale: Float,
    ) {
        val logoSize = if (logo != null) 38f * unitScale else 0f
        val gap = if (logo != null && handle.isNotEmpty()) 12f * unitScale else 0f
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 24f * unitScale
            color = Color.WHITE
            setShadowLayer(6f * unitScale, 0f, 2f * unitScale, 0xCC000000.toInt())
        }
        val fm = paint.fontMetrics
        val rowH = maxOf(logoSize, fm.descent - fm.ascent)
        val topY = bottom - rowH
        var cursorX = left

        if (logo != null && logoSize > 0f) {
            val scaled = Bitmap.createScaledBitmap(
                logo,
                logoSize.roundToInt().coerceAtLeast(16),
                logoSize.roundToInt().coerceAtLeast(16),
                true,
            )
            val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            val r = logoSize / 2f
            canvas.save()
            canvas.translate(cursorX, topY + (rowH - logoSize) / 2f)
            canvas.drawCircle(r, r, r, shaderPaint)
            canvas.restore()
            cursorX += logoSize + gap
        }

        if (handle.isNotEmpty()) {
            val baseline = (topY + rowH / 2f) - ((fm.ascent + fm.descent) / 2f)
            canvas.drawText(handle, cursorX, baseline, paint)
        }
    }

    private fun scaleBitmapDown(src: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(src.width, src.height)
        if (maxSide <= maxDim) return src
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val w = (src.width * ratio).roundToInt().coerceAtLeast(16)
        val h = (src.height * ratio).roundToInt().coerceAtLeast(16)
        return Bitmap.createScaledBitmap(src, w, h, true).also {
            if (it !== src) src.recycle()
        }
    }
}
