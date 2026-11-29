package com.example.data

import com.example.model.BgmMixerConfig
import com.example.model.BgmMoodPreset
import com.example.model.OriginalAudioEnvelopeConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Pure-Kotlin DSP engine for procedural studio mood BGM synthesis, seamless looping,
 * RMS speech activity detection, fade-in/fade-out envelopes, and smooth speech-window Auto-Ducking.
 */
object BgmMixerEngine {

    /**
     * Synthesizes a smooth, musical, click-free looping 16-bit mono PCM bed for any studio mood preset.
     */
    fun synthesizeMoodBgmPcm(
        preset: BgmMoodPreset,
        durationMs: Long = 16_000L,
        sampleRate: Int = PcmWavUtils.TARGET_SAMPLE_RATE,
    ): ShortArray {
        val safeRate = sampleRate.coerceIn(8_000, 48_000)
        val totalSamples = ((durationMs.coerceIn(2_000L, 60_000L) / 1000.0) * safeRate)
            .roundToInt()
            .coerceAtLeast(1)

        if (preset == BgmMoodPreset.CUSTOM_FILE) {
            return ShortArray(totalSamples)
        }

        val fadeEdge = (safeRate * 0.03).roundToInt().coerceAtLeast(1)
        val out = ShortArray(totalSamples)
        val bpm = preset.bpm.coerceAtLeast(60).toDouble()
        val beatSec = 60.0 / bpm

        // Musical chord progressions (Hz) designed cleanly for Burmese recap storytelling
        val chords: List<DoubleArray> = when (preset) {
            BgmMoodPreset.SUSPENSE_PULSE -> listOf(
                doubleArrayOf(73.42, 110.00, 174.61, 261.63), // Dm7 low
                doubleArrayOf(65.41, 98.00, 155.56, 233.08),  // Cm7 low
                doubleArrayOf(58.27, 87.31, 138.59, 220.00),  // Bbmaj7
                doubleArrayOf(55.00, 82.41, 138.59, 207.65),  // A7sus/alt
            )
            BgmMoodPreset.LOFI_CHILL -> listOf(
                doubleArrayOf(130.81, 164.81, 196.00, 246.94), // Cmaj7
                doubleArrayOf(110.00, 130.81, 164.81, 196.00), // Am7
                doubleArrayOf(87.31, 130.81, 164.81, 220.00),  // Fmaj7
                doubleArrayOf(98.00, 123.47, 146.83, 196.00),  // G6
            )
            BgmMoodPreset.EPIC_DRAMA -> listOf(
                doubleArrayOf(73.42, 146.83, 220.00, 293.66),  // Dm power/octave
                doubleArrayOf(58.27, 116.54, 174.61, 233.08),  // Bb
                doubleArrayOf(87.31, 174.61, 220.00, 261.63),  // F
                doubleArrayOf(65.41, 130.81, 196.00, 261.63),  // C
            )
            BgmMoodPreset.ACTION_DRIVE -> listOf(
                doubleArrayOf(82.41, 164.81, 246.94, 329.63),  // Em
                doubleArrayOf(65.41, 130.81, 196.00, 261.63),  // C
                doubleArrayOf(73.42, 146.83, 220.00, 293.66),  // D
                doubleArrayOf(61.74, 123.47, 185.00, 246.94),  // Bm
            )
            BgmMoodPreset.CUSTOM_FILE -> emptyList()
        }

        val totalSec = totalSamples.toDouble() / safeRate
        val chordDurationSec = totalSec / chords.size.coerceAtLeast(1)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / safeRate
            val chordIdx = ((t / chordDurationSec).toInt()).coerceIn(0, chords.lastIndex)
            val localChordPhase = ((t % chordDurationSec) / chordDurationSec)
            val chordSwell = sin(PI * localChordPhase).coerceIn(0.18, 1.0)
            val notes = chords[chordIdx]

            val beatPhase = (t % beatSec) / beatSec
            val pulseEnv = when (preset) {
                BgmMoodPreset.SUSPENSE_PULSE -> 0.45 + 0.55 * kotlin.math.exp(-beatPhase * 4.5)
                BgmMoodPreset.ACTION_DRIVE -> 0.35 + 0.65 * kotlin.math.exp(-beatPhase * 6.5)
                BgmMoodPreset.LOFI_CHILL -> 0.65 + 0.35 * sin(PI * beatPhase)
                BgmMoodPreset.EPIC_DRAMA -> 0.55 + 0.45 * sin(2.0 * PI * t / chordDurationSec)
                BgmMoodPreset.CUSTOM_FILE -> 0.0
            }

            var sum = 0.0
            notes.forEachIndexed { idx, freq ->
                val harmonicWeight = when (idx) {
                    0 -> 0.44 * pulseEnv
                    1 -> 0.26 * chordSwell
                    2 -> 0.18 * chordSwell
                    else -> 0.12 * chordSwell
                }
                val tone = sin(2.0 * PI * freq * t)
                val warmHarmonic = if (preset == BgmMoodPreset.EPIC_DRAMA || preset == BgmMoodPreset.ACTION_DRIVE) {
                    0.22 * sin(2.0 * PI * (freq * 2.0) * t)
                } else {
                    0.10 * sin(2.0 * PI * (freq * 1.5) * t)
                }
                sum += harmonicWeight * (tone + warmHarmonic)
            }

            // Soft boundary loop smoothing
            val edgeGain = when {
                i < fadeEdge -> i.toDouble() / fadeEdge
                i >= totalSamples - fadeEdge -> ((totalSamples - 1 - i).coerceAtLeast(0)).toDouble() / fadeEdge
                else -> 1.0
            }

            val normalized = tanh(sum * 0.85) * 0.42 * edgeGain * Short.MAX_VALUE
            out[i] = normalized.roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        return out
    }

    /**
     * Tiles or trims a mono BGM buffer cleanly to match [targetSamples] with soft crossfaded seams.
     */
    fun tileOrTrimBgmPcm(
        bgmMono: ShortArray,
        targetSamples: Int,
        sampleRate: Int,
        loop: Boolean,
    ): ShortArray {
        val safeTarget = targetSamples.coerceAtLeast(1)
        if (bgmMono.isEmpty()) return ShortArray(safeTarget)

        val out = ShortArray(safeTarget)
        val seamFade = (sampleRate * 0.015).roundToInt().coerceIn(1, bgmMono.size / 4)

        if (!loop) {
            val copyCount = min(safeTarget, bgmMono.size)
            for (i in 0 until copyCount) {
                val tailGain = if (i >= copyCount - seamFade) {
                    ((copyCount - 1 - i).coerceAtLeast(0)).toFloat() / seamFade.toFloat()
                } else {
                    1f
                }
                out[i] = (bgmMono[i] * tailGain).roundToInt().toShort()
            }
            return out
        }

        val len = bgmMono.size
        for (i in 0 until safeTarget) {
            val pos = i % len
            var sample = bgmMono[pos].toFloat()
            if (len > seamFade * 2) {
                if (pos < seamFade && i >= len) {
                    val alpha = pos.toFloat() / seamFade.toFloat()
                    sample *= alpha
                } else if (pos >= len - seamFade) {
                    val remain = (len - 1 - pos).coerceAtLeast(0)
                    val alpha = remain.toFloat() / seamFade.toFloat()
                    sample *= alpha
                }
            }
            out[i] = sample.roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    /**
     * Scans a mono PCM buffer in 50ms windows to detect spoken voice segments automatically
     * when no subtitle cue windows are present.
     */
    fun detectSpeechEnvelopeWindows(
        pcm: ShortArray,
        sampleRate: Int,
        rmsThreshold: Float = 0.045f,
        minHoldMs: Long = 350L,
    ): List<LongRange> {
        if (pcm.isEmpty() || sampleRate <= 0) return emptyList()
        val frameSamples = (sampleRate * 0.05).roundToInt().coerceAtLeast(1)
        val rawActiveRanges = mutableListOf<LongRange>()
        var currentStartMs: Long? = null
        var lastActiveEndMs = 0L

        var cursor = 0
        while (cursor < pcm.size) {
            val end = min(pcm.size, cursor + frameSamples)
            var sumSq = 0.0
            for (i in cursor until end) {
                val norm = pcm[i].toDouble() / Short.MAX_VALUE.toDouble()
                sumSq += norm * norm
            }
            val rms = sqrt(sumSq / (end - cursor).coerceAtLeast(1)).toFloat()
            val frameStartMs = (cursor * 1000L) / sampleRate
            val frameEndMs = (end * 1000L) / sampleRate

            if (rms >= rmsThreshold) {
                if (currentStartMs == null) {
                    currentStartMs = frameStartMs
                }
                lastActiveEndMs = frameEndMs
            } else if (currentStartMs != null && (frameEndMs - lastActiveEndMs) >= minHoldMs) {
                rawActiveRanges += currentStartMs..lastActiveEndMs
                currentStartMs = null
            }
            cursor = end
        }
        if (currentStartMs != null) {
            rawActiveRanges += currentStartMs..lastActiveEndMs
        }
        return mergeAndPadWindows(rawActiveRanges, padMs = 80L)
    }

    fun mergeAndPadWindows(
        windows: List<LongRange>,
        padMs: Long = 100L,
    ): List<LongRange> {
        if (windows.isEmpty()) return emptyList()
        val sorted = windows
            .map { (it.first - padMs).coerceAtLeast(0L)..(it.last + padMs).coerceAtLeast(it.first) }
            .sortedBy { it.first }

        val merged = mutableListOf<LongRange>()
        var curr = sorted.first()
        for (idx in 1 until sorted.size) {
            val next = sorted[idx]
            if (next.first <= curr.last + 120L) {
                curr = curr.first..max(curr.last, next.last)
            } else {
                merged += curr
                curr = next
            }
        }
        merged += curr
        return merged
    }

    /**
     * Computes instantaneous BGM gain combining normal loudness, smooth Fade-In/Out,
     * and smooth Auto-Ducking ramp whenever [sampleIndex] falls inside or near [windowSamples].
     */
    fun computeBgmSampleGain(
        sampleIndex: Int,
        totalSamples: Int,
        sampleRate: Int,
        windowSamples: List<IntRange>,
        config: BgmMixerConfig,
    ): Float {
        if (!config.enabled) return 0f

        val normalVol = config.bgmVolume.coerceIn(0f, 1.0f)
        val duckVol = if (config.autoDuckEnabled) {
            (normalVol * config.duckedBgmScale.coerceIn(0.05f, 0.90f))
        } else {
            normalVol
        }

        val duckFactor = if (!config.autoDuckEnabled || windowSamples.isEmpty()) {
            normalVol
        } else {
            val rampSamples = ((config.duckRampMs.coerceIn(40L, 600L) / 1000.0) * sampleRate)
                .roundToInt()
                .coerceAtLeast(1)
            computeSmoothDuckGain(
                sampleIndex = sampleIndex,
                windowSamples = windowSamples,
                rampSamples = rampSamples,
                baseGain = normalVol,
                duckedGain = duckVol,
            )
        }

        val fadeInSamples = ((config.fadeInMs.coerceIn(0L, 5_000L) / 1000.0) * sampleRate)
            .roundToInt()
        val fadeOutSamples = ((config.fadeOutMs.coerceIn(0L, 5_000L) / 1000.0) * sampleRate)
            .roundToInt()

        val fadeInGain = if (fadeInSamples > 0 && sampleIndex < fadeInSamples) {
            sampleIndex.toFloat() / fadeInSamples.toFloat()
        } else {
            1f
        }
        val remaining = (totalSamples - 1 - sampleIndex).coerceAtLeast(0)
        val fadeOutGain = if (fadeOutSamples > 0 && remaining < fadeOutSamples) {
            remaining.toFloat() / fadeOutSamples.toFloat()
        } else {
            1f
        }

        return duckFactor * min(fadeInGain, fadeOutGain).coerceIn(0f, 1f)
    }

    /**
     * Mixes optional [primaryAudioPcm] (video original track), optional [voiceOverPcm] (Burmese TTS),
     * and tiled/ducked [bgmMonoPcm] into a single clean 16-bit mono PCM track with soft-clip protection.
     */
    fun mixAudioTracksWithBgm(
        primaryAudioPcm: ShortArray?,
        voiceOverPcm: ShortArray?,
        bgmMonoPcm: ShortArray?,
        sampleRate: Int,
        activeSpeechWindowsMs: List<LongRange>,
        bgmConfig: BgmMixerConfig,
        primaryGain: Float = 1.0f,
        duckPrimaryOnVoice: Boolean = false,
        primaryDuckedGain: Float = 0.20f,
        voiceGain: Float = 1.0f,
        originalEnvelopeConfig: OriginalAudioEnvelopeConfig? = null,
    ): ShortArray {
        val outLen = maxOf(
            primaryAudioPcm?.size ?: 0,
            voiceOverPcm?.size ?: 0,
            if (bgmConfig.enabled) bgmMonoPcm?.size ?: 0 else 0,
        ).coerceAtLeast(1)

        val tiledBgm = if (bgmConfig.enabled && bgmMonoPcm != null && bgmMonoPcm.isNotEmpty()) {
            tileOrTrimBgmPcm(
                bgmMono = bgmMonoPcm,
                targetSamples = outLen,
                sampleRate = sampleRate,
                loop = bgmConfig.loopToFitVideo,
            )
        } else {
            null
        }

        val envCfg = originalEnvelopeConfig ?: OriginalAudioEnvelopeConfig(
            duckOriginalAudio = duckPrimaryOnVoice,
            duckedOriginalGain = primaryDuckedGain.coerceIn(0f, primaryGain.coerceAtLeast(0f)),
            backgroundBoostEnabled = true,
            backgroundBoostGain = primaryGain.coerceIn(0f, 1.5f),
            fadeTransitionMs = 320L,
        )

        val paddedWindows = mergeAndPadWindows(activeSpeechWindowsMs, padMs = 60L)
        val windowSamples = paddedWindows.map { range ->
            val s = ((range.first / 1000.0) * sampleRate).roundToInt().coerceIn(0, outLen)
            val e = ((range.last / 1000.0) * sampleRate).roundToInt().coerceIn(s, outLen)
            s..e
        }
        val origRampSamples = ((envCfg.fadeTransitionMs.coerceIn(60L, 1_500L) / 1000.0) * sampleRate)
            .roundToInt()
            .coerceAtLeast(1)

        val origHighGain = when {
            !envCfg.duckOriginalAudio && envCfg.backgroundBoostEnabled -> envCfg.backgroundBoostGain.coerceIn(0f, 1.5f)
            !envCfg.duckOriginalAudio && !envCfg.backgroundBoostEnabled -> primaryGain.coerceIn(0f, 1.5f)
            envCfg.backgroundBoostEnabled -> envCfg.backgroundBoostGain.coerceIn(0f, 1.5f)
            else -> envCfg.duckedOriginalGain.coerceIn(0f, 1.0f)
        }
        val origLowGain = if (envCfg.duckOriginalAudio) {
            min(envCfg.duckedOriginalGain.coerceIn(0f, 1.0f), origHighGain)
        } else {
            origHighGain
        }

        return ShortArray(outLen) { idx ->
            val origSample = if (primaryAudioPcm != null && idx < primaryAudioPcm.size) {
                primaryAudioPcm[idx].toFloat()
            } else {
                0f
            }
            val voiceSample = if (voiceOverPcm != null && idx < voiceOverPcm.size) {
                voiceOverPcm[idx].toFloat()
            } else {
                0f
            }
            val bgmSample = if (tiledBgm != null && idx < tiledBgm.size) {
                tiledBgm[idx].toFloat()
            } else {
                0f
            }

            val effPrimaryGain = if (!envCfg.duckOriginalAudio || windowSamples.isEmpty() || origHighGain == origLowGain) {
                origHighGain
            } else {
                computeSmoothDuckGain(
                    sampleIndex = idx,
                    windowSamples = windowSamples,
                    rampSamples = origRampSamples,
                    baseGain = origHighGain,
                    duckedGain = origLowGain,
                )
            }

            val effBgmGain = if (tiledBgm != null) {
                computeBgmSampleGain(
                    sampleIndex = idx,
                    totalSamples = outLen,
                    sampleRate = sampleRate,
                    windowSamples = windowSamples,
                    config = bgmConfig,
                )
            } else {
                0f
            }

            val summed = (origSample * effPrimaryGain) +
                (voiceSample * voiceGain) +
                (bgmSample * effBgmGain)

            softLimitSample(summed)
        }
    }

    /**
     * Computes instantaneous smooth original video background gain at [positionMs] for both
     * live MediaPlayer preview playback and envelope visualization.
     *
     * Uses a raised-cosine S-curve fade across [OriginalAudioEnvelopeConfig.fadeTransitionMs]
     * between [OriginalAudioEnvelopeConfig.duckedOriginalGain] during speech and
     * [OriginalAudioEnvelopeConfig.backgroundBoostGain] during silent gaps and through video end.
     */
    fun computeOriginalBackgroundGainAtMs(
        positionMs: Long,
        mergedSpeechWindowsMs: List<LongRange>,
        config: OriginalAudioEnvelopeConfig,
        fallbackUnityGain: Float = 1.0f,
    ): Float {
        if (!config.duckOriginalAudio) {
            return if (config.backgroundBoostEnabled) {
                config.backgroundBoostGain.coerceIn(0f, 1.0f)
            } else {
                fallbackUnityGain.coerceIn(0f, 1.5f)
            }
        }
        val duckGain = config.duckedOriginalGain.coerceIn(0f, 1.0f)
        if (!config.backgroundBoostEnabled) {
            return duckGain
        }
        val boostGain = config.backgroundBoostGain.coerceIn(0f, 1.0f)
        val effectiveLow = min(duckGain, boostGain)
        if (mergedSpeechWindowsMs.isEmpty() || effectiveLow == boostGain) {
            return boostGain
        }
        val rampMs = config.fadeTransitionMs.coerceIn(60L, 1_500L)
        return computeCosineWindowDuckGainMs(
            positionMs = positionMs,
            windowRangesMs = mergedSpeechWindowsMs,
            rampMs = rampMs,
            baseGain = boostGain,
            duckedGain = effectiveLow,
        )
    }

    /**
     * Computes instantaneous BGM loudness at [positionMs] matching [computeBgmSampleGain] for live preview.
     */
    fun computeBgmGainAtMs(
        positionMs: Long,
        totalDurationMs: Long,
        mergedSpeechWindowsMs: List<LongRange>,
        config: BgmMixerConfig,
    ): Float {
        if (!config.enabled) return 0f
        val normalVol = config.bgmVolume.coerceIn(0f, 1.0f)
        val duckVol = if (config.autoDuckEnabled) {
            (normalVol * config.duckedBgmScale.coerceIn(0.05f, 0.90f))
        } else {
            normalVol
        }
        val duckFactor = if (!config.autoDuckEnabled || mergedSpeechWindowsMs.isEmpty()) {
            normalVol
        } else {
            computeCosineWindowDuckGainMs(
                positionMs = positionMs,
                windowRangesMs = mergedSpeechWindowsMs,
                rampMs = config.duckRampMs.coerceIn(40L, 600L),
                baseGain = normalVol,
                duckedGain = duckVol,
            )
        }
        val fadeInMs = config.fadeInMs.coerceIn(0L, 5_000L)
        val fadeOutMs = config.fadeOutMs.coerceIn(0L, 5_000L)
        val fadeInGain = if (fadeInMs > 0L && positionMs < fadeInMs) {
            positionMs.coerceAtLeast(0L).toFloat() / fadeInMs.toFloat()
        } else {
            1f
        }
        val remaining = (totalDurationMs - positionMs).coerceAtLeast(0L)
        val fadeOutGain = if (fadeOutMs > 0L && remaining < fadeOutMs) {
            remaining.toFloat() / fadeOutMs.toFloat()
        } else {
            1f
        }
        return duckFactor * min(fadeInGain, fadeOutGain).coerceIn(0f, 1f)
    }

    internal fun computeCosineWindowDuckGainMs(
        positionMs: Long,
        windowRangesMs: List<LongRange>,
        rampMs: Long,
        baseGain: Float,
        duckedGain: Float,
    ): Float {
        val safeRamp = rampMs.coerceAtLeast(1L)
        var minFactor = 1.0f
        for (range in windowRangesMs) {
            if (positionMs in range) {
                return duckedGain
            }
            val distBefore = range.first - positionMs
            if (distBefore in 1..safeRamp) {
                val factor = distBefore.toFloat() / safeRamp.toFloat()
                if (factor < minFactor) minFactor = factor
            }
            val distAfter = positionMs - range.last
            if (distAfter in 1..safeRamp) {
                val factor = distAfter.toFloat() / safeRamp.toFloat()
                if (factor < minFactor) minFactor = factor
            }
        }
        val smoothFactor = (0.5 * (1.0 - cos(PI * minFactor.coerceIn(0f, 1f).toDouble()))).toFloat()
        return duckedGain + (baseGain - duckedGain) * smoothFactor
    }

    internal fun computeSmoothDuckGain(
        sampleIndex: Int,
        windowSamples: List<IntRange>,
        rampSamples: Int,
        baseGain: Float,
        duckedGain: Float,
    ): Float {
        var minFactor = 1.0f
        for (range in windowSamples) {
            if (sampleIndex in range) {
                return duckedGain
            }
            val distBefore = range.first - sampleIndex
            if (distBefore in 1..rampSamples) {
                val factor = distBefore.toFloat() / rampSamples.toFloat()
                if (factor < minFactor) minFactor = factor
            }
            val distAfter = sampleIndex - range.last
            if (distAfter in 1..rampSamples) {
                val factor = distAfter.toFloat() / rampSamples.toFloat()
                if (factor < minFactor) minFactor = factor
            }
        }
        val smoothFactor = (0.5 * (1.0 - cos(PI * minFactor.coerceIn(0f, 1f).toDouble()))).toFloat()
        return duckedGain + (baseGain - duckedGain) * smoothFactor
    }

    private fun softLimitSample(value: Float): Short {
        val absLimit = Short.MAX_VALUE.toFloat()
        val limited = if (kotlin.math.abs(value) > absLimit * 0.90f) {
            (tanh((value / absLimit).toDouble()) * absLimit).toFloat()
        } else {
            value
        }
        return limited.roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
}
