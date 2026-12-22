package com.example.data

import com.example.model.AutoColorPaletteMode
import com.example.model.BurmeseSubtitleFont
import com.example.model.CapCutCaptionPreset
import com.example.model.CaptionAnimationStyle
import com.example.model.CaptionPhraseGrouping
import com.example.model.SrtCue
import com.example.model.SubtitleLanguageMode
import com.example.model.SubtitleStyleConfig
import com.example.model.WatermarkPosition
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

data class AnimatedCueFrame(
    val words: List<String>,
    val activeWordIndex: Int,
    val wordProgress: Float,
    val cueProgress: Float,
    val bounceScale: Float,
    val visibleWords: List<String> = words,
    val visibleActiveWordIndex: Int = activeWordIndex,
    val chunkIndex: Int = 0,
    val totalChunks: Int = 1,
    val slideOffsetFraction: Float = 0f,
)

data class WatermarkAnchor(
    val overlayAnchorX: Float,
    val overlayAnchorY: Float,
    val backgroundAnchorX: Float,
    val backgroundAnchorY: Float,
)

/**
 * Pure-Kotlin engine driving CapCut/Reels/TikTok word-by-word animated timing,
 * rolling phrase chunking (1/2/3 words or full line), and Burmese syllable-safe
 * segmentation so live Compose preview and burned-in MP4 export stay frame-accurate.
 */
object AnimatedCaptionEngine {

    const val SUBTITLE_BAR_WIDTH_FRACTION: Float = 0.94f
    const val DEFAULT_SUBTITLE_VERTICAL_FRACTION: Float = 0.75f
    const val DEFAULT_SUBTITLE_BG_ARGB: Long = 0xB8000000L

    /**
     * 6-color auto rainbow palette requested by user:
     * Yellow (ဝါ), Green (စိမ်း), Red (နီ), Blue (ပြာ), Brown (အညို), Pink (ပန်းရောင်).
     */
    val AUTO_RAINBOW_PALETTE: List<Long> = listOf(
        0xFFFFEA00L, // Yellow (ဝါ)
        0xFF34D399L, // Green (စိမ်း)
        0xFFFF4D6DL, // Red (နီ)
        0xFF38BDF8L, // Blue (ပြာ)
        0xFFC88A55L, // Brown (အညို)
        0xFFF472B6L, // Pink (ပန်းရောင်)
    )

    data class BilingualCueLines(
        val topLine: String,
        val bottomLine: String? = null,
        val topIsSecondary: Boolean = false,
    )

    fun resolveAutoColorArgb(
        mode: AutoColorPaletteMode,
        cueIndex: Int,
        wordIndex: Int,
        fallbackArgb: Long,
    ): Long {
        if (AUTO_RAINBOW_PALETTE.isEmpty()) return fallbackArgb
        return when (mode) {
            AutoColorPaletteMode.SINGLE_COLOR -> fallbackArgb
            AutoColorPaletteMode.AUTO_RAINBOW_WORDS -> {
                val idx = ((cueIndex * 3 + wordIndex).mod(AUTO_RAINBOW_PALETTE.size) + AUTO_RAINBOW_PALETTE.size) % AUTO_RAINBOW_PALETTE.size
                AUTO_RAINBOW_PALETTE[idx]
            }
            AutoColorPaletteMode.AUTO_RAINBOW_LINES -> {
                val idx = (cueIndex.mod(AUTO_RAINBOW_PALETTE.size) + AUTO_RAINBOW_PALETTE.size) % AUTO_RAINBOW_PALETTE.size
                AUTO_RAINBOW_PALETTE[idx]
            }
        }
    }

    /**
     * Splits raw cue text into primary (MM) and optional secondary (ENG) lines.
     * Supports explicit [SrtCue.secondaryText], newline-separated bilingual cues, and `|` delimiters.
     */
    fun extractBilingualPair(cue: SrtCue): Pair<String, String?> {
        val explicitSecondary = cue.secondaryText?.trim()?.takeIf { it.isNotEmpty() }
        if (explicitSecondary != null) {
            return normalizeSingleLineText(cue.text) to normalizeSingleLineText(explicitSecondary)
        }
        val raw = cue.text.replace("\r\n", "\n").replace('\r', '\n').trim()
        val lines = raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size >= 2) {
            val primary = lines.first()
            val secondary = lines.drop(1).joinToString(" ")
            return primary to secondary
        }
        if (raw.contains(" | ")) {
            val parts = raw.split(" | ", limit = 2).map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size == 2) {
                return parts[0] to parts[1]
            }
        }
        return normalizeSingleLineText(raw) to null
    }

    fun resolveCueLinesForDisplay(
        cue: SrtCue,
        languageMode: SubtitleLanguageMode,
        secondaryLineOnTop: Boolean = false,
    ): BilingualCueLines {
        val (mmRaw, enRaw) = extractBilingualPair(cue)
        val mm = mmRaw.ifBlank { cue.text.trim() }
        val en = enRaw?.takeIf { it.isNotBlank() }
        return when (languageMode) {
            SubtitleLanguageMode.MYANMAR_ONLY -> BilingualCueLines(
                topLine = mm,
                bottomLine = null,
                topIsSecondary = false,
            )
            SubtitleLanguageMode.ENGLISH_ONLY -> BilingualCueLines(
                topLine = en ?: mm,
                bottomLine = null,
                topIsSecondary = en != null,
            )
            SubtitleLanguageMode.BILINGUAL_MM_ENG -> {
                if (en == null) {
                    BilingualCueLines(topLine = mm, bottomLine = null, topIsSecondary = false)
                } else if (secondaryLineOnTop) {
                    BilingualCueLines(topLine = en, bottomLine = mm, topIsSecondary = true)
                } else {
                    BilingualCueLines(topLine = mm, bottomLine = en, topIsSecondary = false)
                }
            }
        }
    }

    fun normalizeSingleLineText(raw: String): String {
        return raw
            .replace('\r', ' ')
            .replace('\n', ' ')
            .replace('\t', ' ')
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    fun computeAutoFitTextSize(
        desiredSize: Float,
        minSize: Float,
        availableWidth: Float,
        measuredWidthAtDesired: Float,
        safetyFactor: Float = 0.97f,
    ): Float {
        if (desiredSize <= minSize) return minSize
        if (availableWidth <= 0f || measuredWidthAtDesired <= 0f) return desiredSize
        val safeTarget = availableWidth * safetyFactor.coerceIn(0.75f, 1.0f)
        if (measuredWidthAtDesired <= safeTarget) return desiredSize
        val scaled = desiredSize * (safeTarget / measuredWidthAtDesired)
        return scaled.coerceIn(minSize, desiredSize)
    }

    fun tokenizeForAnimation(text: String): List<String> {
        val normalized = normalizeSingleLineText(text)
        if (normalized.isEmpty()) return emptyList()

        val spaceTokens = normalized.split(" ").filter { it.isNotBlank() }
        val result = mutableListOf<String>()
        for (token in spaceTokens) {
            if (token.length > 10 && containsMyanmarScript(token)) {
                result.addAll(chunkMyanmarToken(token, targetClustersPerChunk = 4))
            } else if (token.length > 20) {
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

    fun formatWordForDisplay(word: String, emphasizeUppercaseEnglish: Boolean): String {
        if (!emphasizeUppercaseEnglish || word.isEmpty()) return word
        // Uppercases ASCII/Latin letters without altering Myanmar script codepoints
        val sb = StringBuilder(word.length)
        for (ch in word) {
            if (ch in 'a'..'z') {
                sb.append(ch.uppercaseChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun computeCueFrame(
        cue: SrtCue,
        timeMs: Long,
        style: SubtitleStyleConfig,
    ): AnimatedCueFrame {
        return computeCueFrame(
            cue = cue,
            timeMs = timeMs,
            style = style.captionAnimation,
            phraseGrouping = style.phraseGrouping,
            highlightScaleMultiplier = style.highlightScaleMultiplier,
        )
    }

    fun computeCueFrame(
        cue: SrtCue,
        timeMs: Long,
        style: CaptionAnimationStyle,
        phraseGrouping: CaptionPhraseGrouping = CaptionPhraseGrouping.FULL_CUE,
        highlightScaleMultiplier: Float = 1.18f,
    ): AnimatedCueFrame {
        val words = tokenizeForAnimation(cue.text)
        if (words.isEmpty()) {
            return AnimatedCueFrame(
                words = emptyList(),
                activeWordIndex = -1,
                wordProgress = 0f,
                cueProgress = 0f,
                bounceScale = 1f,
                visibleWords = emptyList(),
                visibleActiveWordIndex = -1,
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
                visibleWords = words,
                visibleActiveWordIndex = -1,
                chunkIndex = 0,
                totalChunks = 1,
                slideOffsetFraction = 0f,
            )
        }

        val timings = computeBlendedWordRanges(words)
        var activeIdx = timings.indexOfFirst { cueProgress >= it.first && cueProgress < it.second }
        if (activeIdx < 0) activeIdx = words.lastIndex
        val activeRange = timings[activeIdx]
        val span = (activeRange.second - activeRange.first).coerceAtLeast(0.0001f)
        val wordProgress = ((cueProgress - activeRange.first) / span).coerceIn(0f, 1f)

        val peakScale = highlightScaleMultiplier.coerceIn(1.04f, 1.38f)
        val settleScale = (1f + (peakScale - 1f) * 0.28f).coerceAtLeast(1.02f)

        val bounceScale = when (style) {
            CaptionAnimationStyle.POP_BOUNCE,
            CaptionAnimationStyle.HORMOZI_PUNCH,
            CaptionAnimationStyle.KARAOKE_POP_PILL -> {
                when {
                    wordProgress < 0.22f -> {
                        val t = wordProgress / 0.22f
                        0.88f + (peakScale - 0.88f) * t
                    }
                    wordProgress < 0.55f -> {
                        val t = (wordProgress - 0.22f) / 0.33f
                        peakScale + (settleScale - peakScale) * t
                    }
                    else -> settleScale
                }
            }
            CaptionAnimationStyle.WORD_REVEAL -> {
                if (wordProgress < 0.25f) {
                    val t = wordProgress / 0.25f
                    0.90f + ((1f + (peakScale - 1f) * 0.5f) - 0.90f) * t
                } else {
                    1.0f
                }
            }
            else -> 1.0f
        }

        val slideOffsetFraction = when (style) {
            CaptionAnimationStyle.HORMOZI_PUNCH,
            CaptionAnimationStyle.WORD_REVEAL,
            CaptionAnimationStyle.KARAOKE_POP_PILL -> {
                if (wordProgress < 0.28f) (1f - wordProgress / 0.28f) else 0f
            }
            else -> 0f
        }

        val groupSize = phraseGrouping.maxWords
        val (visibleWords, visibleActiveIdx, chunkIdx, totalChunks) = if (groupSize > 0 && words.size > groupSize) {
            val total = ceil(words.size.toDouble() / groupSize.toDouble()).toInt().coerceAtLeast(1)
            val cIdx = (activeIdx / groupSize).coerceIn(0, total - 1)
            val start = cIdx * groupSize
            val end = (start + groupSize).coerceAtMost(words.size)
            SliceWindow(
                visibleWords = words.subList(start, end),
                visibleActiveIdx = (activeIdx - start).coerceIn(0, (end - start - 1).coerceAtLeast(0)),
                chunkIdx = cIdx,
                totalChunks = total,
            )
        } else {
            SliceWindow(
                visibleWords = words,
                visibleActiveIdx = activeIdx,
                chunkIdx = 0,
                totalChunks = 1,
            )
        }

        return AnimatedCueFrame(
            words = words,
            activeWordIndex = activeIdx,
            wordProgress = wordProgress,
            cueProgress = cueProgress,
            bounceScale = bounceScale,
            visibleWords = visibleWords,
            visibleActiveWordIndex = visibleActiveIdx,
            chunkIndex = chunkIdx,
            totalChunks = totalChunks,
            slideOffsetFraction = slideOffsetFraction,
        )
    }

    private data class SliceWindow(
        val visibleWords: List<String>,
        val visibleActiveIdx: Int,
        val chunkIdx: Int,
        val totalChunks: Int,
    )

    private fun computeBlendedWordRanges(words: List<String>): List<Pair<Float, Float>> {
        val n = words.size
        if (n <= 1) return listOf(0f to 1f)

        val clusterCounts = words.map { word ->
            if (containsMyanmarScript(word)) {
                splitMyanmarClusters(word).size.coerceAtLeast(1).toFloat()
            } else {
                word.length.coerceAtLeast(1).toFloat()
            }
        }
        val totalClusters = clusterCounts.sum().coerceAtLeast(1f)
        val uniformWeight = 1f / n.toFloat()

        // Blend 65% uniform rhythm + 35% syllable/character weight for natural Reels pacing
        val rawWeights = clusterCounts.map { c ->
            0.65f * uniformWeight + 0.35f * (c / totalClusters)
        }
        val normSum = rawWeights.sum().coerceAtLeast(0.0001f)

        val ranges = ArrayList<Pair<Float, Float>>(n)
        var cursor = 0f
        rawWeights.forEachIndexed { idx, w ->
            val fraction = w / normSum
            val next = if (idx == n - 1) 1f else (cursor + fraction).coerceAtMost(1f)
            ranges += cursor to next
            cursor = next
        }
        return ranges
    }

    fun computeExportCacheKey(
        cueIndex: Int,
        frame: AnimatedCueFrame,
        style: CaptionAnimationStyle,
        phraseGrouping: CaptionPhraseGrouping = CaptionPhraseGrouping.FULL_CUE,
        uppercaseEnglish: Boolean = false,
        styleConfig: SubtitleStyleConfig? = null,
        secondaryText: String? = null,
    ): String {
        val scaleStep = when (style) {
            CaptionAnimationStyle.POP_BOUNCE,
            CaptionAnimationStyle.HORMOZI_PUNCH,
            CaptionAnimationStyle.WORD_REVEAL,
            CaptionAnimationStyle.KARAOKE_POP_PILL -> (frame.bounceScale * 20f).roundToInt()
            else -> 0
        }
        val slideStep = (frame.slideOffsetFraction * 8f).roundToInt()
        val extra = if (styleConfig != null) {
            buildString {
                append(':')
                append(styleConfig.languageMode.name)
                append(':')
                append(styleConfig.autoColorMode.name)
                append(':')
                append(styleConfig.showBackgroundBox)
                append(':')
                append(styleConfig.boldText)
                append(':')
                append(styleConfig.shadowEnabled)
                append(':')
                append(styleConfig.secondaryLineOnTop)
                append(':')
                append(styleConfig.secondaryTextColorArgb)
                append(':')
                append((styleConfig.secondaryFontSizeScale * 100f).roundToInt())
                append(':')
                append((styleConfig.letterSpacingSp * 10f).roundToInt())
                append(':')
                append((styleConfig.lineGapDp * 10f).roundToInt())
                append(':')
                append(secondaryText.orEmpty().hashCode())
            }
        } else {
            ""
        }
        return "$cueIndex:${style.name}:${phraseGrouping.name}:$uppercaseEnglish:${frame.chunkIndex}:${frame.visibleActiveWordIndex}:$scaleStep:$slideStep$extra"
    }

    fun applyCapCutPreset(
        current: SubtitleStyleConfig,
        preset: CapCutCaptionPreset,
    ): SubtitleStyleConfig {
        return when (preset) {
            CapCutCaptionPreset.VIRAL_KARAOKE_PILL -> current.copy(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
                fontSizeSp = 21f,
                textColorArgb = 0xFFFFFFFFL,
                borderColorArgb = 0xFF000000L,
                borderSizePx = 3.2f,
                backgroundColorArgb = 0x99090711L,
                backgroundCornerRadiusDp = 12f,
                captionAnimation = CaptionAnimationStyle.KARAOKE_POP_PILL,
                highlightColorArgb = 0xFF34D399L,
                phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
                highlightScaleMultiplier = 1.20f,
                emphasizeUppercaseEnglish = true,
            )
            CapCutCaptionPreset.MYANMAR_REELS_POP -> current.copy(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
                fontSizeSp = 22f,
                textColorArgb = 0xFFFFFFFFL,
                borderColorArgb = 0xFF090711L,
                borderSizePx = 3.6f,
                backgroundColorArgb = 0xB8090711L,
                backgroundCornerRadiusDp = 12f,
                captionAnimation = CaptionAnimationStyle.KARAOKE_POP_PILL,
                highlightColorArgb = 0xFFF5C451L,
                phraseGrouping = CaptionPhraseGrouping.PUNCH_2_WORDS,
                highlightScaleMultiplier = 1.22f,
                emphasizeUppercaseEnglish = false,
            )
            CapCutCaptionPreset.HORMOZI_GOLD -> current.copy(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
                fontSizeSp = 22f,
                textColorArgb = 0xFFFFFFFFL,
                borderColorArgb = 0xFF000000L,
                borderSizePx = 4.0f,
                backgroundColorArgb = 0x00000000L,
                captionAnimation = CaptionAnimationStyle.HORMOZI_PUNCH,
                highlightColorArgb = 0xFFFFEA00L,
                phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
                highlightScaleMultiplier = 1.22f,
                emphasizeUppercaseEnglish = true,
            )
            CapCutCaptionPreset.CAPCUT_PURPLE_BOX -> current.copy(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
                fontSizeSp = 20f,
                textColorArgb = 0xFFFFFFFFL,
                borderColorArgb = 0xFF090711L,
                borderSizePx = 2.5f,
                backgroundColorArgb = 0xCC1E1233L,
                captionAnimation = CaptionAnimationStyle.WORD_BOX,
                highlightColorArgb = 0xFFF5C451L,
                phraseGrouping = CaptionPhraseGrouping.PUNCH_2_WORDS,
                highlightScaleMultiplier = 1.16f,
                emphasizeUppercaseEnglish = false,
            )
            CapCutCaptionPreset.TIKTOK_NEON -> current.copy(
                enabled = true,
                font = BurmeseSubtitleFont.MYANMAR_SANS_PRO,
                fontSizeSp = 20f,
                textColorArgb = 0xFFFFFFFFL,
                borderColorArgb = 0xFF090711L,
                borderSizePx = 3.0f,
                backgroundColorArgb = 0x99090711L,
                captionAnimation = CaptionAnimationStyle.KARAOKE_GLOW,
                highlightColorArgb = 0xFF22D3EEL,
                phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
                highlightScaleMultiplier = 1.15f,
                emphasizeUppercaseEnglish = false,
            )
            CapCutCaptionPreset.VIRAL_REVEAL -> current.copy(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
                fontSizeSp = 21f,
                textColorArgb = 0xFFFFFFFFL,
                borderColorArgb = 0xFF000000L,
                borderSizePx = 3.5f,
                backgroundColorArgb = 0x00000000L,
                captionAnimation = CaptionAnimationStyle.WORD_REVEAL,
                highlightColorArgb = 0xFFFB7185L,
                phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
                highlightScaleMultiplier = 1.20f,
                emphasizeUppercaseEnglish = true,
            )
            CapCutCaptionPreset.MYANMAR_CLASSIC -> current.copy(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
                fontSizeSp = 16f,
                textColorArgb = 0xFFFFFFFFL,
                borderColorArgb = 0xFF000000L,
                borderSizePx = 2.4f,
                backgroundColorArgb = DEFAULT_SUBTITLE_BG_ARGB,
                backgroundCornerRadiusDp = 10f,
                captionAnimation = CaptionAnimationStyle.STATIC,
                highlightColorArgb = 0xFFF5C451L,
                phraseGrouping = CaptionPhraseGrouping.FULL_CUE,
                highlightScaleMultiplier = 1.12f,
                emphasizeUppercaseEnglish = false,
            )
        }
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
        return "#" + masked.toString(16).uppercase(Locale.US).padStart(width, '0')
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
