package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import com.example.model.HardsubMaskConfig
import com.example.model.HardsubMaskMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Downscaled grayscale frame grid used by [AutoHardsubSpotterEngine] for pure-Kotlin and
 * unit-testable multi-language subtitle-band localization.
 */
data class HardsubLumaFrame(
    val width: Int,
    val height: Int,
    val luma: IntArray,
)

data class AutoHardsubDetectionResult(
    val maskConfig: HardsubMaskConfig,
    val presetLabelMm: String,
    val confidencePercent: Int,
    val summaryMm: String,
    val detectedZoneY: Float,
)

sealed interface AutoHardsubScanState {
    data object Idle : AutoHardsubScanState
    data object Scanning : AutoHardsubScanState
    data class Detected(val result: AutoHardsubDetectionResult) : AutoHardsubScanState
    data object NotFound : AutoHardsubScanState
    data class Failed(val message: String) : AutoHardsubScanState
}

/**
 * Offline, Zero-API-Key Auto Hardsub Spotter.
 *
 * Detects burned-in movie/drama subtitles across ANY language (Chinese, Korean, Japanese,
 * Thai, English, Burmese) by sampling chronological video frames and measuring persistent
 * high-contrast horizontal text-stroke transitions + dark-bordered bright glyph density in
 * subtitle corridors (lower third / bottom / top banner) isolated by quiet margin rows.
 */
object AutoHardsubSpotterEngine {

    private const val TARGET_SAMPLE_WIDTH = 224
    private const val CONTRAST_JUMP_THRESHOLD = 38
    private const val MIN_ROW_SCORE = 0.095f

    fun extractLumaFrame(
        bitmap: Bitmap,
        targetWidth: Int = TARGET_SAMPLE_WIDTH,
    ): HardsubLumaFrame {
        val srcW = bitmap.width.coerceAtLeast(1)
        val srcH = bitmap.height.coerceAtLeast(1)
        val safeW = targetWidth.coerceIn(64, srcW)
        val safeH = ((srcH.toFloat() / srcW.toFloat()) * safeW).roundToInt().coerceIn(36, 480)

        val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            bitmap.config == Bitmap.Config.HARDWARE
        val softwareSource = if (isHardware) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        } else {
            bitmap
        }

        val scaled = if (srcW != safeW || srcH != safeH) {
            Bitmap.createScaledBitmap(softwareSource, safeW, safeH, true)
        } else {
            softwareSource
        }

        val readable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            scaled.config == Bitmap.Config.HARDWARE
        ) {
            scaled.copy(Bitmap.Config.ARGB_8888, false) ?: scaled
        } else {
            scaled
        }

        val pixels = IntArray(safeW * safeH)
        readable.getPixels(pixels, 0, safeW, 0, 0, safeW, safeH)
        if (readable !== scaled && readable !== softwareSource && readable !== bitmap) {
            readable.recycle()
        }
        if (scaled !== softwareSource && scaled !== bitmap) {
            scaled.recycle()
        }
        if (softwareSource !== bitmap) {
            softwareSource.recycle()
        }

        val luma = IntArray(pixels.size) { idx ->
            val p = pixels[idx]
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            ((77 * r + 150 * g + 29 * b) ushr 8).coerceIn(0, 255)
        }
        return HardsubLumaFrame(width = safeW, height = safeH, luma = luma)
    }

    /**
     * Scans a local video URI across 7 evenly-spaced keyframes on [Dispatchers.IO] without
     * network calls or API keys and locates any persistent burned-in subtitle strip.
     */
    suspend fun scanVideoForHardsubBand(
        context: Context,
        videoUri: Uri,
        durationMsHint: Long = 0L,
        preferredMode: HardsubMaskMode = HardsubMaskMode.BLUR_MASK,
        tintColorArgb: Long = 0xE6090711L,
    ): AutoHardsubDetectionResult? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<HardsubLumaFrame>()
        try {
            retriever.setDataSource(context, videoUri)
            val metaDurationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val totalMs = max(durationMsHint, metaDurationMs).coerceAtLeast(4_000L)

            val sampleFractions = listOf(0.10f, 0.22f, 0.35f, 0.48f, 0.62f, 0.76f, 0.88f)
            for (frac in sampleFractions) {
                val timeUs = (totalMs * frac).toLong().coerceIn(250L, totalMs - 200L) * 1000L
                val rawBmp = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: continue
                try {
                    frames += extractLumaFrame(rawBmp)
                } finally {
                    rawBmp.recycle()
                }
            }
        } catch (_: Throwable) {
            return@withContext null
        } finally {
            runCatching { retriever.release() }
        }

        if (frames.isEmpty()) return@withContext null
        analyzeLumaFramesForHardsubBand(
            frames = frames,
            preferredMode = preferredMode,
            tintColorArgb = tintColorArgb,
        )
    }

    /**
     * Pure-Kotlin analyzer detecting persistent horizontal subtitle strips from pre-extracted luma grids.
     * Supports bottom subtitles (`y = 0.60..0.96`) and top caption banners (`y = 0.04..0.24`).
     */
    fun analyzeLumaFramesForHardsubBand(
        frames: List<HardsubLumaFrame>,
        preferredMode: HardsubMaskMode = HardsubMaskMode.BLUR_MASK,
        tintColorArgb: Long = 0xE6090711L,
    ): AutoHardsubDetectionResult? {
        val validFrames = frames.filter { it.width >= 32 && it.height >= 24 && it.luma.size >= it.width * it.height }
        if (validFrames.isEmpty()) return null

        val refHeight = validFrames.first().height
        val rowAggScores = FloatArray(refHeight)
        val rowHitCounts = IntArray(refHeight)
        val rowLeftEdges = Array(refHeight) { mutableListOf<Float>() }
        val rowRightEdges = Array(refHeight) { mutableListOf<Float>() }

        for (frame in validFrames) {
            val w = frame.width
            val h = frame.height
            val colStart = (w * 0.10f).roundToInt().coerceIn(2, w - 10)
            val colEnd = (w * 0.90f).roundToInt().coerceIn(colStart + 6, w - 2)
            val scanSpan = (colEnd - colStart + 1).coerceAtLeast(1)

            val frameRowScores = FloatArray(h)
            val frameRowLeft = FloatArray(h) { -1f }
            val frameRowRight = FloatArray(h) { -1f }

            for (y in 0 until h) {
                val offset = y * w
                var sumLuma = 0
                for (x in colStart..colEnd) {
                    sumLuma += frame.luma[offset + x]
                }
                val meanLuma = sumLuma / scanSpan

                var strokeEdges = 0
                var extremeGlyphPixels = 0
                var firstActive = -1
                var lastActive = -1

                for (x in (colStart + 2)..colEnd) {
                    val px = frame.luma[offset + x]
                    val prev2 = frame.luma[offset + x - 2]
                    val dx = abs(px - prev2)
                    val isStrokeEdge = dx >= CONTRAST_JUMP_THRESHOLD
                    val isHighContrastGlyph = px >= meanLuma + 46 || px <= meanLuma - 46

                    if (isStrokeEdge) {
                        strokeEdges++
                    }
                    if (isStrokeEdge || isHighContrastGlyph) {
                        if (isHighContrastGlyph && dx >= 20) {
                            extremeGlyphPixels++
                        }
                        if (firstActive < 0) firstActive = x
                        lastActive = x
                    }
                }

                val edgeDensity = strokeEdges.toFloat() / scanSpan.toFloat()
                val glyphDensity = extremeGlyphPixels.toFloat() / scanSpan.toFloat()
                val rawSpanFraction = if (firstActive in 0..lastActive) {
                    (lastActive - firstActive).toFloat() / w.toFloat()
                } else {
                    0f
                }

                // True subtitles produce dense short alternating stroke edges spread horizontally
                val spanFactor = when {
                    rawSpanFraction < 0.08f -> 0.25f
                    rawSpanFraction <= 0.78f -> 1.0f
                    else -> 0.85f
                }
                val combined = (edgeDensity * 0.65f + glyphDensity * 0.55f) * spanFactor
                frameRowScores[y] = combined
                if (firstActive >= 0 && lastActive > firstActive) {
                    frameRowLeft[y] = firstActive.toFloat() / w.toFloat()
                    frameRowRight[y] = lastActive.toFloat() / w.toFloat()
                }
            }

            // Quiet-band isolation check: subtract background neighborhood busyness so noisy wallpapers
            // (brick walls, rain, full-screen foliage) don't score like crisp isolated subtitle strips.
            // Map across reference grid rows [0 until refHeight] exactly once per frame so varying-height
            // frames neither leave zero-hit holes nor double-count rowHitCounts.
            val marginRows = max(2, (h * 0.06f).roundToInt())
            val frameIsolated = FloatArray(h) { y ->
                val topMarginY = (y - marginRows).coerceIn(0, h - 1)
                val botMarginY = (y + marginRows).coerceIn(0, h - 1)
                val neighborNoise = min(frameRowScores[topMarginY], frameRowScores[botMarginY])
                (frameRowScores[y] - neighborNoise * 0.45f).coerceAtLeast(0f)
            }
            for (ry in 0 until refHeight) {
                val binStart = ((ry.toFloat() / refHeight.toFloat()) * h.toFloat()).toInt().coerceIn(0, h - 1)
                val binEnd = (((ry + 1).toFloat() / refHeight.toFloat()) * h.toFloat() - 1f)
                    .roundToInt()
                    .coerceIn(binStart, h - 1)
                var bestY = binStart
                var bestIso = frameIsolated[binStart]
                for (sy in (binStart + 1)..binEnd) {
                    if (frameIsolated[sy] > bestIso) {
                        bestIso = frameIsolated[sy]
                        bestY = sy
                    }
                }
                rowAggScores[ry] += bestIso
                if (bestIso >= MIN_ROW_SCORE && frameRowLeft[bestY] >= 0f) {
                    rowHitCounts[ry]++
                    rowLeftEdges[ry] += frameRowLeft[bestY]
                    rowRightEdges[ry] += frameRowRight[bestY]
                }
            }
        }

        val frameCount = validFrames.size
        val minHitsRequired = if (frameCount == 1) 1 else max(2, (frameCount * 0.35f).roundToInt())

        data class DetectedCluster(
            val startYFrac: Float,
            val endYFrac: Float,
            val leftFrac: Float,
            val rightFrac: Float,
            val peakScore: Float,
            val coverageRatio: Float,
            val isBottomZone: Boolean,
        )

        fun findBestClusterInZone(
            zoneStartFrac: Float,
            zoneEndFrac: Float,
            isBottomZone: Boolean,
        ): DetectedCluster? {
            val yStart = (zoneStartFrac * refHeight).roundToInt().coerceIn(0, refHeight - 1)
            val yEnd = (zoneEndFrac * refHeight).roundToInt().coerceIn(yStart, refHeight - 1)

            var bestCluster: DetectedCluster? = null
            var curStart = -1
            var curEnd = -1
            var gapAllowance = 0

            fun flushCluster(startIdx: Int, endIdx: Int) {
                if (startIdx < 0 || endIdx < startIdx) return
                val spanRows = endIdx - startIdx + 1
                val heightFrac = spanRows.toFloat() / refHeight.toFloat()
                // Ignore razor-thin 1px glitches or giant >35% screen blocks
                if (heightFrac < 0.025f || heightFrac > 0.34f) return

                var scoreSum = 0f
                var maxRowHits = 0
                val leftSamples = mutableListOf<Float>()
                val rightSamples = mutableListOf<Float>()
                for (ry in startIdx..endIdx) {
                    scoreSum += rowAggScores[ry] / frameCount.toFloat()
                    maxRowHits = max(maxRowHits, rowHitCounts[ry])
                    leftSamples += rowLeftEdges[ry]
                    rightSamples += rowRightEdges[ry]
                }
                val avgRowScore = scoreSum / spanRows.toFloat()
                val coverageRatio = (maxRowHits.toFloat() / frameCount.toFloat()).coerceIn(0f, 1f)
                val clusterQuality = avgRowScore * (0.65f + coverageRatio * 0.55f) *
                    (1.0f + min(0.25f, heightFrac * 1.4f))

                if (avgRowScore < MIN_ROW_SCORE * 0.72f) return

                val sortedLeft = leftSamples.sorted()
                val sortedRight = rightSamples.sorted()
                val p15Left = sortedLeft.getOrElse((sortedLeft.size * 0.15f).toInt()) { 0.10f }
                val p85Right = sortedRight.getOrElse((sortedRight.size * 0.85f).toInt().coerceAtMost(sortedRight.lastIndex)) { 0.90f }

                val cand = DetectedCluster(
                    startYFrac = startIdx.toFloat() / refHeight.toFloat(),
                    endYFrac = (endIdx + 1).toFloat() / refHeight.toFloat(),
                    leftFrac = p15Left,
                    rightFrac = p85Right,
                    peakScore = clusterQuality,
                    coverageRatio = coverageRatio,
                    isBottomZone = isBottomZone,
                )
                if (bestCluster == null || cand.peakScore > bestCluster!!.peakScore) {
                    bestCluster = cand
                }
            }

            for (y in yStart..yEnd) {
                val active = rowHitCounts[y] >= minHitsRequired
                if (active) {
                    if (curStart < 0) curStart = y
                    curEnd = y
                    gapAllowance = max(1, (refHeight * 0.025f).roundToInt())
                } else if (curStart >= 0) {
                    if (gapAllowance > 0) {
                        gapAllowance--
                    } else {
                        flushCluster(curStart, curEnd)
                        curStart = -1
                        curEnd = -1
                    }
                }
            }
            flushCluster(curStart, curEnd)
            return bestCluster
        }

        // Primary subtitle zone: bottom / lower third; secondary zone: top caption banner
        val bottomCluster = findBestClusterInZone(
            zoneStartFrac = 0.60f,
            zoneEndFrac = 0.96f,
            isBottomZone = true,
        )
        val topCluster = findBestClusterInZone(
            zoneStartFrac = 0.04f,
            zoneEndFrac = 0.26f,
            isBottomZone = false,
        )

        val winner = when {
            bottomCluster != null && topCluster != null -> {
                // Slightly prefer bottom subtitles unless top banner score is clearly dominant
                if (topCluster.peakScore > bottomCluster.peakScore * 1.25f) topCluster else bottomCluster
            }
            bottomCluster != null -> bottomCluster
            else -> topCluster
        } ?: return null

        val paddedTop = (winner.startYFrac - 0.026f).coerceIn(0.02f, 0.92f)
        val paddedBottom = (winner.endYFrac + 0.028f).coerceIn(paddedTop + 0.06f, 0.98f)
        val centerY = ((paddedTop + paddedBottom) / 2f).coerceIn(0.08f, 0.94f)
        val heightFrac = (paddedBottom - paddedTop).coerceIn(0.09f, 0.30f)

        val rawWidth = ((winner.rightFrac - winner.leftFrac) + 0.12f).coerceIn(0.62f, 0.96f)
        val detectedCenterX = ((winner.leftFrac + winner.rightFrac) / 2f).coerceIn(0.35f, 0.65f)
        // Center horizontally cleanly when near middle
        val finalCenterX = if (abs(detectedCenterX - 0.50f) < 0.08f) 0.50f else detectedCenterX

        val maskConfig = HardsubMaskEngine.sanitizeConfig(
            HardsubMaskConfig(
                enabled = true,
                mode = preferredMode,
                centerXFraction = finalCenterX,
                centerYFraction = centerY,
                widthFraction = rawWidth,
                heightFraction = heightFrac,
                intensity = 0.88f,
                cornerRadiusDp = 10f,
                tintColorArgb = tintColorArgb,
            )
        )

        val confidence = (62f + winner.coverageRatio * 24f + min(12f, winner.peakScore * 38f))
            .roundToInt()
            .coerceIn(65, 98)

        val zoneLabelMm = when {
            !winner.isBottomZone -> "Top Banner စာတန်း"
            maskConfig.centerYFraction < 0.80f -> "Lower 3rd စာတန်း"
            maskConfig.heightFraction >= 0.17f -> "2-Line Hardsub စာတန်း"
            else -> "Bottom Hardsub စာတန်း"
        }
        val yPct = (maskConfig.centerYFraction * 100f).roundToInt()
        val summaryMm = "$zoneLabelMm • Y:$yPct% • $confidence%"

        return AutoHardsubDetectionResult(
            maskConfig = maskConfig,
            presetLabelMm = zoneLabelMm,
            confidencePercent = confidence,
            summaryMm = summaryMm,
            detectedZoneY = maskConfig.centerYFraction,
        )
    }
}
