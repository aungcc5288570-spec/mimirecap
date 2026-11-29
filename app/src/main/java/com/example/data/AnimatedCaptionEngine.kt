package com.example.data

import com.example.model.CaptionAnimationStyle
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import com.example.model.WatermarkPosition
import kotlin.math.roundToInt

data class AnimatedCueFrame(
    val words: List<String>,
    val activeWordIndex: Int,
    val wordProgress: Float,
    val cueProgress: Float,
    val bounceScale: Float,
)

data class WatermarkAnchor(
    val overlayAnchorX: Float,
    val overlayAnchorY: Float,
    val backgroundAnchorX: Float,
    val backgroundAnchorY: Float,
)

/**
 * Pure-Kotlin engine driving Reels/TikTok animated word timing & Burmese syllable-safe
 * segmentation so live Compose preview and burned-in MP4 export stay frame-accurate.
 */
object AnimatedCaptionEngine {

    fun tokenizeForAnimation(text: String): List<String> {
        val normalized = text.trim().replace(Regex("\\s+"), " ")
        if (normalized.isEmpty()) return emptyList()

        val spaceTokens = normalized.split(" ").filter { it.isNotBlank() }
        val result = mutableListOf<String>()
        for (token in spaceTokens) {
            if (token.length > 10 && containsMyanmarScript(token)) {
                result.addAll(chunkMyanmarToken(token, targetClustersPerChunk = 4))
            } else if (token.length > 20) {
                // Long unbroken non-Myanmar string fallback
                var idx = 0
                while (idx < token.length) {
                    val end = (idx + 8).coerceAtMost(token.length)
                    result.add(token.substring(idx, end))
                    idx = end
                }
            } else {
                result.add(token)
            }
        }
        return result.ifEmpty { listOf(normalized) }
    }

    fun computeCueFrame(
        cue: SrtCue,
        timeMs: Long,
        style: CaptionAnimationStyle,
    ): AnimatedCueFrame {
        val words = tokenizeForAnimation(cue.text)
        if (words.isEmpty()) {
            return AnimatedCueFrame(
                words = emptyList(),
                activeWordIndex = -1,
                wordProgress = 0f,
                cueProgress = 0f,
                bounceScale = 1f,
            )
        }

        val durationMs = (cue.endMs - cue.startMs).coerceAtLeast(250L)
        val cueProgress = ((timeMs - cue.startMs).toFloat() / durationMs.toFloat()).coerceIn(0f, 0.9999f)

        if (style == CaptionAnimationStyle.STATIC) {
            return AnimatedCueFrame(
                words = words,
                activeWordIndex = -1,
                wordProgress = 0f,
                cueProgress = cueProgress,
                bounceScale = 1f,
            )
        }

        val scaledPos = cueProgress * words.size.toFloat()
        val activeIdx = scaledPos.toInt().coerceIn(0, words.lastIndex)
        val wordProgress = (scaledPos - activeIdx.toFloat()).coerceIn(0f, 1f)

        val bounceScale = if (style == CaptionAnimationStyle.POP_BOUNCE) {
            when {
                wordProgress < 0.22f -> {
                    val t = wordProgress / 0.22f
                    0.88f + (1.18f - 0.88f) * t
                }
                wordProgress < 0.55f -> {
                    val t = (wordProgress - 0.22f) / 0.33f
                    1.18f + (1.03f - 1.18f) * t
                }
                else -> 1.03f
            }
        } else {
            1.0f
        }

        return AnimatedCueFrame(
            words = words,
            activeWordIndex = activeIdx,
            wordProgress = wordProgress,
            cueProgress = cueProgress,
            bounceScale = bounceScale,
        )
    }

    fun computeExportCacheKey(
        cueIndex: Int,
        frame: AnimatedCueFrame,
        style: CaptionAnimationStyle,
    ): String {
        val scaleStep = if (style == CaptionAnimationStyle.POP_BOUNCE) {
            (frame.bounceScale * 20f).roundToInt()
        } else {
            0
        }
        return "$cueIndex:${style.name}:${frame.activeWordIndex}:$scaleStep"
    }

    fun computeWatermarkAnchor(position: WatermarkPosition): WatermarkAnchor {
        val overlayX = when (position) {
            WatermarkPosition.TOP_LEFT, WatermarkPosition.BOTTOM_LEFT -> -1f
            WatermarkPosition.TOP_RIGHT, WatermarkPosition.BOTTOM_RIGHT -> 1f
        }
        val overlayY = when (position) {
            WatermarkPosition.TOP_LEFT, WatermarkPosition.TOP_RIGHT -> 1f
            WatermarkPosition.BOTTOM_LEFT, WatermarkPosition.BOTTOM_RIGHT -> -1f
        }
        return WatermarkAnchor(
            overlayAnchorX = overlayX,
            overlayAnchorY = overlayY,
            backgroundAnchorX = position.ndcX,
            backgroundAnchorY = position.ndcY,
        )
    }

    /**
     * Picks high-contrast dark foreground text when the active pill highlight is bright,
     * otherwise pure white.
     */
    fun contrastInkOnColor(argb: Long): Long {
        val r = ((argb shr 16) and 0xFF).toFloat() / 255f
        val g = ((argb shr 8) and 0xFF).toFloat() / 255f
        val b = (argb and 0xFF).toFloat() / 255f
        val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
        return if (luminance > 0.58f) 0xFF090711L else 0xFFFFFFFFL
    }

    fun sanitizeSubtitlePosition(
        xFraction: Float,
        yFraction: Float,
    ): Pair<Float, Float> {
        return xFraction.coerceIn(0.06f, 0.94f) to yFraction.coerceIn(0.08f, 0.92f)
    }

    fun applySubtitleDragDelta(
        style: SubtitleStyleConfig,
        dxFraction: Float,
        dyFraction: Float,
    ): SubtitleStyleConfig {
        val (nx, ny) = sanitizeSubtitlePosition(
            xFraction = style.horizontalPositionFraction + dxFraction,
            yFraction = style.verticalPositionFraction + dyFraction,
        )
        return style.copy(
            horizontalPositionFraction = nx,
            verticalPositionFraction = ny,
        )
    }

    /**
     * Maps normalized [0.06..0.94] X and [0.08..0.92] Y into Compose BiasAlignment [-0.88..0.88] /
     * [-0.84..0.84], which aligns identically with Media3 OverlaySettings when both overlayFrameAnchor
     * and backgroundFrameAnchor use (xBias, -yBias).
     */
    fun computeSubtitleBiasAlignment(style: SubtitleStyleConfig): Pair<Float, Float> {
        val (sx, sy) = sanitizeSubtitlePosition(
            xFraction = style.horizontalPositionFraction,
            yFraction = style.verticalPositionFraction,
        )
        val xBias = (sx * 2f - 1f).coerceIn(-0.88f, 0.88f)
        val yBias = (sy * 2f - 1f).coerceIn(-0.84f, 0.84f)
        return xBias to yBias
    }

    fun parseHexColorArgb(rawInput: String): Long? {
        val cleaned = rawInput.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        if (cleaned.length != 6 && cleaned.length != 8) return null
        val parsed = cleaned.toLongOrNull(16) ?: return null
        return if (cleaned.length == 6) {
            0xFF000000L or parsed
        } else {
            parsed and 0xFFFFFFFFL
        }
    }

    fun formatHexColor(argb: Long, includeAlpha: Boolean = false): String {
        val masked = if (includeAlpha) (argb and 0xFFFFFFFFL) else (argb and 0x00FFFFFFL)
        val width = if (includeAlpha) 8 else 6
        return "#" + masked.toString(16).uppercase().padStart(width, '0')
    }

    private fun containsMyanmarScript(text: String): Boolean {
        return text.any { ch -> ch.code in 0x1000..0x109F }
    }

    /**
     * Splits a long Myanmar token along grapheme/syllable cluster boundaries (never splitting
     * virama-stacked consonants or dependent vowel/medial/asat marks away from their base).
     */
    private fun chunkMyanmarToken(
        token: String,
        targetClustersPerChunk: Int,
    ): List<String> {
        val clusters = splitMyanmarClusters(token)
        if (clusters.size <= targetClustersPerChunk) return listOf(token)

        val chunks = mutableListOf<String>()
        val sb = StringBuilder()
        var count = 0
        for (cluster in clusters) {
            sb.append(cluster)
            count++
            val endsWithPunctuation = cluster == "၊" || cluster == "။" || cluster == "," || cluster == "."
            if (count >= targetClustersPerChunk || (endsWithPunctuation && sb.isNotEmpty())) {
                chunks.add(sb.toString())
                sb.clear()
                count = 0
            }
        }
        if (sb.isNotEmpty()) {
            if (chunks.isNotEmpty() && count == 1) {
                // Merge trailing orphan 1-cluster fragment into previous chunk for visual balance
                val last = chunks.removeAt(chunks.lastIndex)
                chunks.add(last + sb.toString())
            } else {
                chunks.add(sb.toString())
            }
        }
        return chunks
    }

    internal fun splitMyanmarClusters(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val clusters = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val code = ch.code
            val isCombining = isMyanmarDependentMark(code) || code == 0x200C || code == 0x200D
            if (current.isEmpty()) {
                current.append(ch)
            } else if (isCombining) {
                current.append(ch)
            } else if (current.last().code == 0x1039) {
                // Virama (\u1039) stacks the next consonant onto the current cluster
                current.append(ch)
            } else {
                clusters.add(current.toString())
                current.clear()
                current.append(ch)
            }
            i++
        }
        if (current.isNotEmpty()) {
            clusters.add(current.toString())
        }
        return clusters
    }

    private fun isMyanmarDependentMark(code: Int): Boolean {
        return code in 0x102B..0x103E ||
            code in 0x1056..0x1059 ||
            code in 0x105E..0x1060 ||
            code in 0x1062..0x1064 ||
            code in 0x1067..0x106D ||
            code in 0x1071..0x1074 ||
            code in 0x1082..0x108D ||
            code in 0x109A..0x109D ||
            code in 0x0300..0x036F
    }
}
