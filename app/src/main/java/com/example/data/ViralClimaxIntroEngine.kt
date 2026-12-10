package com.example.data

import android.net.Uri
import com.example.model.AudioEnergyBucket
import com.example.model.ClimaxIntroPlan
import com.example.model.HighlightClipLength
import com.example.model.SrtCue
import com.example.model.TimelineClip
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Pure Kotlin/DSP engine for Feature #3: Auto 3-Second Viral Climax Intro.
 * 1. Selects the highest-impact spoiler-free climax teaser window (default ~2.8s) from later in the video.
 * 2. Prepends that climax clip right at 00:00 cleanly ahead of the main timeline clips.
 * 3. Places an attention-grabbing Hook Title opener cue at 00:00..02.8s and rebases main cues smoothly.
 * 4. Synthesizes a copyright-free cinematic Whoosh + Sub-Bass Impact Riser for 00:00..02.8s.
 */
object ViralClimaxIntroEngine {

    const val DEFAULT_CLIMAX_INTRO_MS = 2_800L
    const val CLIMAX_INTRO_CLIP_ID = "climax_intro_clip"
    const val CLIMAX_INTRO_CUE_TAG = "🔥 HOOK: "

    fun selectBestClimaxIntroMoment(
        cues: List<SrtCue>,
        paragraphs: List<String>,
        totalDurationMs: Long,
        audioBuckets: List<AudioEnergyBucket> = emptyList(),
        hookTitle: String = "",
        introDurationMs: Long = DEFAULT_CLIMAX_INTRO_MS,
    ): ClimaxIntroPlan? {
        val safeTotalMs = max(
            totalDurationMs,
            cues.maxOfOrNull { it.endMs } ?: 0L,
        )
        if (safeTotalMs < 8_000L) return null

        val targetIntroMs = introDurationMs
            .coerceIn(1_800L, min(3_200L, safeTotalMs / 3L))
            .coerceAtLeast(1_500L)

        val candidates = AutoHighlightEngine.detectHighlights(
            cues = cues,
            paragraphs = paragraphs,
            totalDurationMs = safeTotalMs,
            audioBuckets = audioBuckets,
            clipLength = HighlightClipLength.REELS_30S,
            maxCount = 6,
        )

        // Prefer a genuine climax teaser occurring after the first 15% of the video
        val teaserZoneFloorMs = (safeTotalMs * 0.15).toLong()
        val chosen = candidates
            .filter { ((it.startMs + it.endMs) / 2L) >= teaserZoneFloorMs }
            .maxByOrNull { it.score }
            ?: candidates.maxByOrNull { it.score }

        val anchorMidMs = if (chosen != null) {
            ((chosen.startMs + chosen.endMs) / 2L).coerceIn(
                targetIntroMs / 2L,
                max(targetIntroMs / 2L, safeTotalMs - targetIntroMs / 2L),
            )
        } else {
            (safeTotalMs * 0.62).toLong()
        }

        val startMs = (anchorMidMs - targetIntroMs / 2L)
            .coerceIn(0L, (safeTotalMs - targetIntroMs).coerceAtLeast(0L))
        val endMs = (startMs + targetIntroMs).coerceAtMost(safeTotalMs)
        val actualDurationMs = (endMs - startMs).coerceAtLeast(1_200L)

        val openingParagraph = paragraphs.firstOrNull()?.trim().orEmpty()
        val openingCueText = cues.firstOrNull()?.text?.trim().orEmpty()
        val providedHook = hookTitle.trim()
        val isDuplicateOpener = providedHook.isNotEmpty() && (
            providedHook == openingParagraph ||
                providedHook == openingCueText ||
                (openingParagraph.length >= 16 && openingParagraph.startsWith(providedHook.take(24)))
            )
        val distinctClimaxCue = chosen?.matchedCueText?.trim()?.takeIf { candidate ->
            candidate.isNotEmpty() &&
                candidate != openingParagraph &&
                candidate != openingCueText
        } ?: cues.lastOrNull()?.text?.trim()?.takeIf { candidate ->
            cues.size > 1 && candidate.isNotEmpty() && candidate != openingParagraph && candidate != openingCueText
        }

        val cleanHook = when {
            providedHook.isNotEmpty() && !isDuplicateOpener -> providedHook
            !distinctClimaxCue.isNullOrEmpty() -> distinctClimaxCue
            else -> "မထင်မှတ်ထားတဲ့ အလှည့်အပြောင်း!"
        }.take(58)

        val timeRangeLabel = "${SrtFormatter.formatDurationReadable(startMs)} – ${SrtFormatter.formatDurationReadable(endMs)}"
        val score = chosen?.score ?: 80
        val audioRatio = chosen?.audioPeakRatio ?: 0.65f
        val teaserLabel = "🔥 3s Climax Intro ($timeRangeLabel • Score $score)"

        return ClimaxIntroPlan(
            sourceStartMs = startMs,
            sourceEndMs = endMs,
            durationMs = actualDurationMs,
            hookTitle = cleanHook,
            teaserLabelMm = teaserLabel,
            score = score,
            audioPeakRatio = audioRatio,
        )
    }

    fun buildClimaxIntroPrependedClips(
        mainClips: List<TimelineClip>,
        sourceUri: Uri?,
        introPlan: ClimaxIntroPlan,
    ): List<TimelineClip> {
        val withoutOldIntro = mainClips.filterNot { it.id == CLIMAX_INTRO_CLIP_ID }
        val resolvedUri = sourceUri ?: withoutOldIntro.firstOrNull { it.sourceUri != null }?.sourceUri
        val introClip = TimelineClip(
            id = CLIMAX_INTRO_CLIP_ID,
            label = "🔥 3s Climax Intro",
            sourceUri = resolvedUri,
            sourceStartMs = introPlan.sourceStartMs,
            sourceEndMs = introPlan.sourceEndMs.coerceAtLeast(introPlan.sourceStartMs + 1_200L),
            speed = 1.0f,
        )
        return listOf(introClip) + withoutOldIntro
    }

    fun buildRebasedCuesWithClimaxIntro(
        mainCues: List<SrtCue>,
        introPlan: ClimaxIntroPlan,
    ): List<SrtCue> {
        // Strip previous injected climax cue if user re-applies cleanly
        val cleanMain = mainCues.filterNot { it.index == 1 && it.startMs <= 500L && it.text.startsWith("🔥 ") }
        val shiftMs = if (mainCues.any { it.index == 1 && it.startMs <= 500L && it.text.startsWith("🔥 ") }) {
            0L
        } else {
            introPlan.durationMs
        }
        val baseOffset = cleanMain.firstOrNull()?.startMs?.let { firstStart ->
            if (shiftMs == 0L && firstStart >= introPlan.durationMs) 0L else introPlan.durationMs
        } ?: introPlan.durationMs

        val hookCueText = if (introPlan.hookTitle.startsWith("🔥")) {
            introPlan.hookTitle
        } else {
            "🔥 ${introPlan.hookTitle}"
        }

        val rebased = mutableListOf<SrtCue>()
        rebased += SrtCue(
            index = 1,
            startMs = 0L,
            endMs = introPlan.durationMs,
            text = hookCueText,
        )
        cleanMain.forEachIndexed { idx, cue ->
            val shiftedStart = (cue.startMs + baseOffset).coerceAtLeast(introPlan.durationMs)
            val shiftedEnd = max(shiftedStart + 600L, cue.endMs + baseOffset)
            rebased += cue.copy(
                index = idx + 2,
                startMs = shiftedStart,
                endMs = shiftedEnd,
            )
        }
        return rebased
    }

    /**
     * Synthesizes a clean copyright-free cinematic Whoosh Riser + Sub-Bass Impact Hit
     * over [durationMs] at [sampleRate] Hz mono PCM. Peak amplitude stays <= ~0.42 full-scale.
     */
    fun synthesizeImpactWhooshRiserPcm(
        sampleRate: Int,
        durationMs: Long = DEFAULT_CLIMAX_INTRO_MS,
    ): ShortArray {
        val safeRate = sampleRate.coerceIn(8_000, 48_000)
        val totalSamples = ((durationMs.coerceIn(800L, 5_000L) / 1000.0) * safeRate).roundToInt().coerceAtLeast(safeRate / 2)
        val out = ShortArray(totalSamples)

        val dropPoint = (totalSamples * 0.78).roundToInt().coerceIn(1, totalSamples - 1)
        var lfsr = 0x5A3C96E1L
        var lpState = 0.0
        var subPhase = 0.0

        for (i in 0 until totalSamples) {
            // Deterministic white-ish PRNG noise for smooth swoosh texture
            lfsr = (lfsr * 1664525L + 1013904223L) and 0xFFFFFFFFL
            val white = ((lfsr and 0xFFFF).toDouble() / 32768.0) - 1.0

            val sample = if (i < dropPoint) {
                val progress = i.toDouble() / dropPoint.toDouble()
                val riserEnv = progress.pow(2.1) * 0.24
                // Gradually open low-pass filter alpha from 0.04 to 0.35 for whoosh sweep
                val alpha = 0.04 + 0.31 * progress
                lpState += alpha * (white - lpState)

                val sweepFreq = 65.0 + 185.0 * progress.pow(1.6)
                subPhase += (2.0 * PI * sweepFreq) / safeRate
                val tone = sin(subPhase) * progress.pow(2.3) * 0.14
                lpState * riserEnv * 2.4 + tone
            } else {
                // Deep cinematic boom impact decaying smoothly across tail
                val after = (i - dropPoint).toDouble() / max(1, totalSamples - dropPoint).toDouble()
                val boomEnv = exp(-after * 5.8) * 0.42
                val dropFreq = 112.0 * exp(-after * 2.4) + 38.0
                subPhase += (2.0 * PI * dropFreq) / safeRate
                val boom = sin(subPhase) * boomEnv

                val airBurst = exp(-after * 9.0) * 0.12
                lpState += 0.22 * (white - lpState)
                boom + lpState * airBurst
            }

            val soft = tanh(sample) * 0.46
            out[i] = (soft * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    /**
     * Blends the Whoosh + Impact Riser cleanly into the opening [introDurationMs] of a PCM track.
     */
    fun overlayWhooshRiserAtStart(
        trackPcm: ShortArray,
        sampleRate: Int,
        introDurationMs: Long,
    ): ShortArray {
        val riser = synthesizeImpactWhooshRiserPcm(sampleRate = sampleRate, durationMs = introDurationMs)
        val out = trackPcm.copyOf()
        val mixCount = min(out.size, riser.size)
        for (i in 0 until mixCount) {
            val mixed = out[i].toInt() + riser[i].toInt()
            out[i] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
