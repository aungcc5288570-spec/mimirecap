package com.example.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.example.model.AudioEnergyBucket
import com.example.model.HighlightCategory
import com.example.model.HighlightClipLength
import com.example.model.HighlightMoment
import com.example.model.SrtCue
import com.example.model.TimelineClip
import java.nio.ByteBuffer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Multi-signal Auto Highlight & Climax Finder.
 * Combines fast MediaExtractor audio packet energy sampling across local movies with
 * Burmese/English narrative climax keywords, dialogue density, and structural story-arc scoring.
 */
object AutoHighlightEngine {

    private val twistKeywords = listOf(
        "လျှို့ဝှက်", "အမှန်တရား", "သစ္စာဖောက်", "ထင်မှတ်မထား", "အလှည့်အပြောင်း",
        "ပေါ်ထွက်", "လိမ်လည်", "ထောင်ချောက်", "မထင်မှတ်",
        "twist", "secret", "betray", "reveal", "truth", "trap", "shock", "plot",
    )

    private val actionKeywords = listOf(
        "တိုက်ပွဲ", "တိုက်ခိုက်", "ပေါက်ကွဲ", "ပြေး", "ဖမ်း", "သေ", "ပစ်", "ထိပ်တိုက်",
        "အန္တရာယ်", "ကယ်တင်", "အော်", "fight", "chase", "explode", "attack", "kill",
        "shoot", "battle", "crash", "danger", "escape", "rescue",
    )

    private val climaxKeywords = listOf(
        "နောက်ဆုံး", "အဆုံးသတ်", "အကြီးဆုံး", "ရင်ခုန်", "ကြောက်မက်", "အံ့ဩ",
        "climax", "final", "showdown", "ending", "critical", "intense",
    )

    /**
     * Samples up to 48 evenly-spaced windows along the audio track using compressed packet sizes
     * so even a 2-hour MP4 scans in ~1 second without decoding full PCM.
     */
    fun scanVideoAudioEnergyBuckets(
        context: Context,
        videoUri: Uri,
        durationMsHint: Long,
        bucketCount: Int = 48,
    ): List<AudioEnergyBucket> {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, videoUri, null)
            var audioTrackIndex = -1
            var trackDurationUs = 0L
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackDurationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                        format.getLong(MediaFormat.KEY_DURATION)
                    } else {
                        0L
                    }
                    break
                }
            }
            if (audioTrackIndex < 0) return emptyList()
            extractor.selectTrack(audioTrackIndex)

            val totalMs = max(
                durationMsHint,
                (trackDurationUs / 1000L),
            ).coerceAtLeast(3_000L)
            val safeBuckets = bucketCount.coerceIn(8, 64)
            val windowMs = (totalMs / safeBuckets).coerceAtLeast(500L)
            val buffer = ByteBuffer.allocate(64 * 1024)
            val rawEnergies = DoubleArray(safeBuckets)

            for (idx in 0 until safeBuckets) {
                val startMs = idx * windowMs
                val targetUs = startMs * 1000L
                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

                var packetBytes = 0L
                var samplesRead = 0
                val sampleEndUs = targetUs + min(1_600_000L, windowMs * 1000L)
                while (samplesRead < 24) {
                    val readSize = extractor.readSampleData(buffer, 0)
                    if (readSize <= 0) break
                    val sampleTimeUs = extractor.sampleTime
                    if (sampleTimeUs > sampleEndUs && samplesRead >= 4) break
                    packetBytes += readSize.toLong()
                    samplesRead++
                    if (!extractor.advance()) break
                }
                rawEnergies[idx] = if (samplesRead > 0) {
                    packetBytes.toDouble() / samplesRead.toDouble()
                } else {
                    0.0
                }
            }

            val minVal = rawEnergies.minOrNull() ?: 0.0
            val maxVal = rawEnergies.maxOrNull() ?: 1.0
            val span = (maxVal - minVal).takeIf { it > 1e-3 } ?: 1.0

            (0 until safeBuckets).map { idx ->
                val startMs = idx * windowMs
                val endMs = if (idx == safeBuckets - 1) totalMs else (startMs + windowMs)
                val normalized = ((rawEnergies[idx] - minVal) / span).toFloat().coerceIn(0.05f, 1.0f)
                AudioEnergyBucket(
                    startMs = startMs,
                    endMs = endMs.coerceAtLeast(startMs + 500L),
                    normalizedEnergy = normalized,
                )
            }
        } catch (_: Throwable) {
            emptyList()
        } finally {
            runCatching { extractor.release() }
        }
    }

    fun detectHighlights(
        cues: List<SrtCue>,
        paragraphs: List<String>,
        totalDurationMs: Long,
        audioBuckets: List<AudioEnergyBucket> = emptyList(),
        clipLength: HighlightClipLength = HighlightClipLength.REELS_30S,
        maxCount: Int = 5,
    ): List<HighlightMoment> {
        val safeTotalMs = max(
            totalDurationMs,
            cues.maxOfOrNull { it.endMs } ?: 0L,
        ).coerceAtLeast(15_000L)

        val clipDurationMs = (clipLength.seconds * 1000L)
            .coerceAtMost(safeTotalMs)
            .coerceAtLeast(4_000L)

        val effectiveCues = when {
            cues.isNotEmpty() -> cues
            paragraphs.isNotEmpty() -> synthesizeCuesFromParagraphs(paragraphs, safeTotalMs)
            else -> emptyList()
        }

        data class Candidate(
            val startMs: Long,
            val endMs: Long,
            val category: HighlightCategory,
            val score: Int,
            val audioRatio: Float,
            val reasonMm: String,
            val cueText: String,
        )

        val candidates = mutableListOf<Candidate>()

        // 1. Evaluate every cue as a potential climax anchor
        effectiveCues.forEach { cue ->
            val cueMidMs = (cue.startMs + cue.endMs) / 2L
            val windowStart = (cueMidMs - clipDurationMs / 3L)
                .coerceIn(0L, (safeTotalMs - clipDurationMs).coerceAtLeast(0L))
            val windowEnd = (windowStart + clipDurationMs).coerceAtMost(safeTotalMs)

            val nearbyCues = effectiveCues.filter {
                it.endMs >= windowStart && it.startMs <= windowEnd
            }
            val combinedText = nearbyCues.joinToString(" ") { it.text }
            val scored = scoreWindow(
                windowStartMs = windowStart,
                windowEndMs = windowEnd,
                totalDurationMs = safeTotalMs,
                text = combinedText,
                nearbyCueCount = nearbyCues.size,
                audioBuckets = audioBuckets,
            )

            candidates.add(
                Candidate(
                    startMs = windowStart,
                    endMs = windowEnd,
                    category = scored.category,
                    score = scored.score,
                    audioRatio = scored.audioRatio,
                    reasonMm = scored.reasonMm,
                    cueText = cue.text.trim(),
                )
            )
        }

        // 2. Also evaluate top audio-energy peaks even where subtitles are sparse
        audioBuckets
            .sortedByDescending { it.normalizedEnergy }
            .take(12)
            .forEach { bucket ->
                val midMs = (bucket.startMs + bucket.endMs) / 2L
                val windowStart = (midMs - clipDurationMs / 2L)
                    .coerceIn(0L, (safeTotalMs - clipDurationMs).coerceAtLeast(0L))
                val windowEnd = (windowStart + clipDurationMs).coerceAtMost(safeTotalMs)

                val nearbyCues = effectiveCues.filter {
                    it.endMs >= windowStart && it.startMs <= windowEnd
                }
                val combinedText = nearbyCues.joinToString(" ") { it.text }
                val scored = scoreWindow(
                    windowStartMs = windowStart,
                    windowEndMs = windowEnd,
                    totalDurationMs = safeTotalMs,
                    text = combinedText,
                    nearbyCueCount = nearbyCues.size,
                    audioBuckets = audioBuckets,
                )

                val previewText = nearbyCues.firstOrNull()?.text?.trim().orEmpty()
                    .ifBlank { "High-Energy Audio Peak (${(bucket.normalizedEnergy * 100).roundToInt()}%)" }

                candidates.add(
                    Candidate(
                        startMs = windowStart,
                        endMs = windowEnd,
                        category = scored.category,
                        score = scored.score,
                        audioRatio = scored.audioRatio,
                        reasonMm = scored.reasonMm,
                        cueText = previewText,
                    )
                )
            }

        if (candidates.isEmpty()) {
            // Fallback structural highlights if both cues and audio buckets are empty
            val anchors = listOf(0.05, 0.48, 0.82)
            anchors.forEachIndexed { idx, frac ->
                val startMs = ((safeTotalMs * frac).toLong())
                    .coerceIn(0L, (safeTotalMs - clipDurationMs).coerceAtLeast(0L))
                val endMs = (startMs + clipDurationMs).coerceAtMost(safeTotalMs)
                val cat = when (idx) {
                    0 -> HighlightCategory.OPENING_HOOK
                    1 -> HighlightCategory.PLOT_TWIST
                    else -> HighlightCategory.EMOTIONAL_CLIMAX
                }
                candidates.add(
                    Candidate(
                        startMs = startMs,
                        endMs = endMs,
                        category = cat,
                        score = 72 - idx * 4,
                        audioRatio = 0.5f,
                        reasonMm = "ဇာတ်လမ်းတည်ဆောက်ပုံအရ အရေးကြီးအခန်း (${(frac * 100).roundToInt()}%)",
                        cueText = "Highlight Scene #${idx + 1}",
                    )
                )
            }
        }

        // Non-maximum suppression: keep distinct peaks separated by >= 60% of clipDurationMs
        val minSeparationMs = (clipDurationMs * 0.6f).toLong().coerceAtLeast(3_000L)
        val picked = mutableListOf<Candidate>()
        for (candidate in candidates.sortedByDescending { it.score }) {
            val overlapsExisting = picked.any { existing ->
                val existingMid = (existing.startMs + existing.endMs) / 2L
                val candMid = (candidate.startMs + candidate.endMs) / 2L
                abs(existingMid - candMid) < minSeparationMs
            }
            if (!overlapsExisting) {
                picked.add(candidate)
                if (picked.size >= maxCount.coerceIn(1, 8)) break
            }
        }

        return picked.mapIndexed { idx, item ->
            val rank = idx + 1
            HighlightMoment(
                id = "hl_${rank}_${item.startMs}",
                rank = rank,
                category = item.category,
                titleMm = "#$rank ${item.category.labelMm}",
                reasonMm = item.reasonMm,
                startMs = item.startMs,
                endMs = item.endMs,
                score = item.score,
                audioPeakRatio = item.audioRatio,
                matchedCueText = item.cueText,
                isSelected = idx < 3,
            )
        }
    }

    private data class WindowScore(
        val score: Int,
        val category: HighlightCategory,
        val audioRatio: Float,
        val reasonMm: String,
    )

    private fun scoreWindow(
        windowStartMs: Long,
        windowEndMs: Long,
        totalDurationMs: Long,
        text: String,
        nearbyCueCount: Int,
        audioBuckets: List<AudioEnergyBucket>,
    ): WindowScore {
        val lower = text.lowercase(Locale.US)
        val twistHits = twistKeywords.count { lower.contains(it) }
        val actionHits = actionKeywords.count { lower.contains(it) }
        val climaxHits = climaxKeywords.count { lower.contains(it) }
        val punctuationHits = text.count { it == '!' || it == '?' || it == '။' }

        // 1. Keyword Climax Signal (0..42 pts)
        val keywordPts = min(42, twistHits * 15 + actionHits * 13 + climaxHits * 14 + min(6, punctuationHits * 2))

        // 2. Audio Energy Peak (0..32 pts)
        val overlappingAudio = audioBuckets.filter {
            it.endMs >= windowStartMs && it.startMs <= windowEndMs
        }
        val peakAudio = overlappingAudio.maxOfOrNull { it.normalizedEnergy } ?: 0f
        val audioPts = if (audioBuckets.isNotEmpty()) {
            (peakAudio * 32f).roundToInt()
        } else {
            // In script-only mode, allocate balanced pacing points from cue density
            min(22, nearbyCueCount * 6 + 6)
        }

        // 3. Dialogue / Event Density (0..14 pts)
        val densityPts = min(14, nearbyCueCount * 4 + min(6, text.length / 45))

        // 4. Story Structure Arc Position (0..12 pts)
        val midFrac = ((windowStartMs + windowEndMs) / 2.0) / totalDurationMs.coerceAtLeast(1L)
        val arcPts = when {
            midFrac <= 0.12 -> 10 // Opening hook zone
            midFrac in 0.42..0.58 -> 11 // Midpoint twist
            midFrac in 0.72..0.94 -> 12 // Climax finale
            else -> 6
        }

        val totalScore = (keywordPts + audioPts + densityPts + arcPts).coerceIn(25, 99)

        val category = when {
            twistHits > 0 && twistHits >= actionHits -> HighlightCategory.PLOT_TWIST
            actionHits > 0 || peakAudio >= 0.80f -> HighlightCategory.ACTION_PEAK
            climaxHits > 0 || midFrac in 0.72..0.94 -> HighlightCategory.EMOTIONAL_CLIMAX
            midFrac <= 0.12 -> HighlightCategory.OPENING_HOOK
            else -> HighlightCategory.SUSPENSE
        }

        val reasonMm = buildString {
            when (category) {
                HighlightCategory.PLOT_TWIST -> append("ဇာတ်လမ်းအလှည့်အပြောင်း / လျှို့ဝှက်ချက်ပေါ်ခန်း")
                HighlightCategory.ACTION_PEAK -> append("အသံလှိုင်းနှင့် Action အရှိန်အမြင့်ဆုံးအခန်း")
                HighlightCategory.EMOTIONAL_CLIMAX -> append("ဇာတ်ရှိန်အမြင့်ဆုံး Climax အခန်း")
                HighlightCategory.OPENING_HOOK -> append("ကြည့်ရှုသူကို ချက်ချင်းဆွဲဆောင်မည့် Opening Hook")
                HighlightCategory.SUSPENSE -> append("စိတ်လှုပ်ရှားဖွယ် စကားပြော/ဖြစ်ရပ် စုစည်းမှု")
            }
            if (audioBuckets.isNotEmpty()) {
                append(" • Audio ${(peakAudio * 100).roundToInt()}%")
            }
        }

        return WindowScore(
            score = totalScore,
            category = category,
            audioRatio = peakAudio,
            reasonMm = reasonMm,
        )
    }

    private fun synthesizeCuesFromParagraphs(
        paragraphs: List<String>,
        totalDurationMs: Long,
    ): List<SrtCue> {
        val cleaned = paragraphs.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return emptyList()
        val slotMs = (totalDurationMs / cleaned.size).coerceAtLeast(2_500L)
        return cleaned.mapIndexed { idx, text ->
            val start = idx * slotMs
            val end = if (idx == cleaned.lastIndex) totalDurationMs.coerceAtLeast(start + 2_500L) else (start + slotMs)
            SrtCue(
                index = idx + 1,
                startMs = start,
                endMs = end,
                text = text,
            )
        }
    }

    fun buildTimelineClipsFromHighlights(
        sourceUri: Uri?,
        moments: List<HighlightMoment>,
    ): List<TimelineClip> {
        return moments
            .filter { it.isSelected }
            .sortedBy { it.startMs }
            .mapIndexed { idx, moment ->
                TimelineClip(
                    id = "hl_clip_${idx + 1}_${moment.startMs}",
                    label = "#${moment.rank} ${moment.category.badge}",
                    sourceUri = sourceUri,
                    sourceStartMs = moment.startMs,
                    sourceEndMs = moment.endMs.coerceAtLeast(moment.startMs + 2_000L),
                    speed = 1.0f,
                )
            }
    }

    fun rebaseCuesForSelectedHighlights(
        cues: List<SrtCue>,
        selectedMoments: List<HighlightMoment>,
    ): List<SrtCue> {
        val ordered = selectedMoments.filter { it.isSelected }.sortedBy { it.startMs }
        if (ordered.isEmpty()) return cues
        val rebased = mutableListOf<SrtCue>()
        var timelineOffset = 0L
        var cueSeq = 1
        for (moment in ordered) {
            val matching = cues.filter { it.endMs > moment.startMs && it.startMs < moment.endMs }
            if (matching.isNotEmpty()) {
                for (cue in matching) {
                    val clippedStart = max(cue.startMs, moment.startMs) - moment.startMs + timelineOffset
                    val clippedEnd = min(cue.endMs, moment.endMs) - moment.startMs + timelineOffset
                    if (clippedEnd > clippedStart) {
                        rebased.add(
                            SrtCue(
                                index = cueSeq++,
                                startMs = clippedStart,
                                endMs = clippedEnd,
                                text = cue.text,
                            )
                        )
                    }
                }
            } else if (moment.matchedCueText.isNotBlank()) {
                rebased.add(
                    SrtCue(
                        index = cueSeq++,
                        startMs = timelineOffset,
                        endMs = timelineOffset + moment.durationMs,
                        text = moment.matchedCueText,
                    )
                )
            }
            timelineOffset += moment.durationMs
        }
        return if (rebased.isNotEmpty()) rebased else cues
    }

    fun formatHighlightSummaryText(moments: List<HighlightMoment>): String {
        if (moments.isEmpty()) return ""
        return buildString {
            append("🎬 Auto Highlights & Climax Moments\n")
            moments.forEach { m ->
                val startStr = SrtFormatter.formatDurationReadable(m.startMs)
                val endStr = SrtFormatter.formatDurationReadable(m.endMs)
                append("#${m.rank} [${m.score}/100] ${m.category.badge} • $startStr - $endStr\n")
                if (m.matchedCueText.isNotBlank()) {
                    append("   \"${m.matchedCueText.take(120)}\"\n")
                }
            }
        }.trim()
    }
}
