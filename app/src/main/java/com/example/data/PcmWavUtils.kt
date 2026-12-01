package com.example.data

import com.example.model.AudioVideoSyncConfig
import com.example.model.SyncedSegmentPlan
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class PcmAudioData(
    val samplesMono: ShortArray,
    val sampleRate: Int,
) {
    val durationMs: Long
        get() = if (sampleRate <= 0) 0L else (samplesMono.size * 1000L) / sampleRate
}

object PcmWavUtils {

    const val TARGET_SAMPLE_RATE = 44_100

    /**
     * Parses a standard 16-bit PCM WAV file into mono samples + sampleRate.
     * Supports arbitrary RIFF chunks before `fmt ` and `data`, and downmixes stereo to mono cleanly.
     */
    fun parseWavPcm(wavBytes: ByteArray): PcmAudioData {
        require(wavBytes.size >= 44) { "Invalid WAV header" }
        val buffer = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN)

        val riff = ByteArray(4).also { buffer.get(it) }
        require(String(riff, Charsets.US_ASCII) == "RIFF") { "Missing RIFF header" }
        buffer.int // file size
        val wave = ByteArray(4).also { buffer.get(it) }
        require(String(wave, Charsets.US_ASCII) == "WAVE") { "Missing WAVE signature" }

        var sampleRate = TARGET_SAMPLE_RATE
        var channels = 1
        var bitsPerSample = 16
        var pcmBytes: ByteArray? = null

        while (buffer.remaining() >= 8) {
            val chunkIdBytes = ByteArray(4).also { buffer.get(it) }
            val chunkId = String(chunkIdBytes, Charsets.US_ASCII)
            val chunkSize = buffer.int.coerceAtLeast(0)
            val safeSize = min(chunkSize, buffer.remaining())

            when (chunkId) {
                "fmt " -> {
                    if (safeSize >= 16) {
                        val audioFormat = buffer.short.toInt() and 0xFFFF
                        require(audioFormat == 1) { "Only uncompressed PCM WAV is supported (format=$audioFormat)" }
                        channels = (buffer.short.toInt() and 0xFFFF).coerceAtLeast(1)
                        sampleRate = buffer.int.coerceAtLeast(8_000)
                        buffer.int // byteRate
                        buffer.short // blockAlign
                        bitsPerSample = (buffer.short.toInt() and 0xFFFF).coerceAtLeast(8)
                        val consumed = 16
                        if (safeSize > consumed) {
                            buffer.position(buffer.position() + (safeSize - consumed))
                        }
                    } else {
                        buffer.position(buffer.position() + safeSize)
                    }
                }
                "data" -> {
                    pcmBytes = ByteArray(safeSize).also { buffer.get(it) }
                }
                else -> {
                    buffer.position(buffer.position() + safeSize)
                }
            }
            if (chunkSize % 2 == 1 && buffer.hasRemaining()) {
                buffer.get()
            }
        }

        val rawData = pcmBytes ?: ByteArray(0)
        require(bitsPerSample == 16) { "Only 16-bit PCM WAV is supported (bits=$bitsPerSample)" }

        val shortCount = rawData.size / 2
        val rawBuffer = ByteBuffer.wrap(rawData).order(ByteOrder.LITTLE_ENDIAN)
        val mono = if (channels == 1) {
            ShortArray(shortCount) { rawBuffer.short }
        } else {
            val frames = shortCount / channels
            ShortArray(frames) {
                var sum = 0
                for (c in 0 until channels) {
                    sum += rawBuffer.short.toInt()
                }
                (sum / channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        return PcmAudioData(samplesMono = mono, sampleRate = sampleRate)
    }

    fun writeWavFile(
        file: File,
        monoSamples: ShortArray,
        sampleRate: Int = TARGET_SAMPLE_RATE,
    ) {
        val dataBytes = monoSamples.size * 2
        val totalSize = 36 + dataBytes
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM fmt chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // byteRate
            putShort(2) // blockAlign
            putShort(16) // bitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val pcmBuffer = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        monoSamples.forEach { pcmBuffer.putShort(it) }

        file.parentFile?.mkdirs()
        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBuffer.array())
            out.flush()
        }
    }

    fun writeWavPcmBytes(
        file: File,
        pcmLeBytes: ByteArray,
        sampleRate: Int = TARGET_SAMPLE_RATE,
    ) {
        val dataBytes = pcmLeBytes.size
        val totalSize = 36 + dataBytes
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        file.parentFile?.mkdirs()
        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmLeBytes)
            out.flush()
        }
    }

    private fun catmullRomSample(samples: ShortArray, pos: Double): Double {
        val last = samples.lastIndex
        val i1 = pos.toInt().coerceIn(0, last)
        val t = (pos - i1).coerceIn(0.0, 1.0)
        val p0 = samples[(i1 - 1).coerceIn(0, last)].toDouble()
        val p1 = samples[i1].toDouble()
        val p2 = samples[(i1 + 1).coerceIn(0, last)].toDouble()
        val p3 = samples[(i1 + 2).coerceIn(0, last)].toDouble()
        val t2 = t * t
        val t3 = t2 * t
        return 0.5 * (
            (2.0 * p1) +
                (-p0 + p2) * t +
                (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2 +
                (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3
            )
    }

    /**
     * Converts sample rate and applies playback speed time-scaling via 4-point Catmull-Rom cubic interpolation
     * to prevent high-frequency aliasing or robotic shimmer.
     */
    fun resampleAndTimeScaleMono(
        samples: ShortArray,
        srcRate: Int,
        dstRate: Int,
        speedFactor: Float,
    ): ShortArray {
        if (samples.isEmpty()) return ShortArray(0)
        val safeRateRatio = dstRate.toDouble() / max(1, srcRate).toDouble()
        val safeSpeed = speedFactor.coerceIn(0.5f, 2.0f).toDouble()
        val effectiveScale = safeRateRatio / safeSpeed
        val outLength = max(1, (samples.size * effectiveScale).roundToInt())

        val step = (samples.size - 1).toDouble() / max(1, outLength - 1).toDouble()
        return ShortArray(outLength) { idx ->
            catmullRomSample(samples, idx * step)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /**
     * Smooth WSOLA + 4-point cubic pitch shifter that adjusts vocal pitch by [pitchFactor]
     * while preserving exact input duration and smooth vocal vowel formants for human-like speech.
     */
    fun pitchShiftPreserveDurationMono(
        samples: ShortArray,
        sampleRate: Int,
        pitchFactor: Float,
    ): ShortArray {
        if (samples.size < 256 || abs(pitchFactor - 1.0f) < 0.015f) {
            return samples.copyOf()
        }
        val clampedPitch = pitchFactor.coerceIn(0.68f, 1.35f).toDouble()
        val safeSr = sampleRate.coerceIn(8_000, 96_000)

        // Step 1: Smooth 50%-overlap 36ms Hann WSOLA so intermediate duration = N * pitchFactor
        val rawWin = (safeSr * 0.036).roundToInt().coerceIn(256, min(2048, samples.size))
        val winSize = (rawWin / 2) * 2
        val halfWin = max(1, winSize / 2)
        if (samples.size <= winSize + 4) {
            return samples.copyOf()
        }

        val hann = DoubleArray(winSize) { k ->
            0.5 * (1.0 - cos((2.0 * PI * k) / winSize))
        }
        val searchRadius = (safeSr * 0.014).roundToInt().coerceIn(32, halfWin)
        val synthesisHop = halfWin
        val analysisHop = synthesisHop / clampedPitch

        val scaledLen = max(winSize, (samples.size * clampedPitch).roundToInt())
        val outAcc = DoubleArray(scaledLen + winSize)
        val weightAcc = DoubleArray(scaledLen + winSize)

        for (k in 0 until winSize) {
            outAcc[k] += samples[k].toDouble() * hann[k]
            weightAcc[k] += hann[k]
        }

        var outPos = synthesisHop
        var frameIdx = 1
        while (outPos < scaledLen) {
            val nominalSrc = (frameIdx * analysisHop).roundToInt()
            val maxStart = samples.size - winSize
            if (nominalSrc > maxStart) break

            val minCand = max(0, nominalSrc - searchRadius)
            val maxCand = min(maxStart, nominalSrc + searchRadius)
            var bestCand = nominalSrc.coerceIn(minCand, maxCand)
            var bestScore = Double.NEGATIVE_INFINITY

            // Normalized cross-correlation across overlap tail (stride 2)
            var cand = minCand
            while (cand <= maxCand) {
                var dot = 0.0
                var normOut = 0.0
                var normCand = 0.0
                var i = 0
                while (i < halfWin) {
                    val oVal = outAcc[outPos + i]
                    val cVal = samples[cand + i].toDouble()
                    dot += oVal * cVal
                    normOut += oVal * oVal
                    normCand += cVal * cVal
                    i += 2
                }
                val denom = sqrt(normOut * normCand) + 1e-6
                val score = dot / denom
                if (score > bestScore) {
                    bestScore = score
                    bestCand = cand
                }
                cand += 2
            }

            for (k in 0 until winSize) {
                outAcc[outPos + k] += samples[bestCand + k].toDouble() * hann[k]
                weightAcc[outPos + k] += hann[k]
            }
            outPos += synthesisHop
            frameIdx++
        }

        val timeScaled = ShortArray(scaledLen) { idx ->
            val w = weightAcc[idx]
            val v = if (w > 1e-6) outAcc[idx] / w else 0.0
            v.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        // Step 2: 4-point cubic resample back to exact original samples.size (zero linear-aliasing metallic sheen)
        val step = (timeScaled.size - 1).toDouble() / max(1, samples.size - 1).toDouble()
        return ShortArray(samples.size) { idx ->
            catmullRomSample(timeScaled, idx * step)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /**
     * Shapes vocal timbre with sub-70Hz DC/rumble cleanup, natural chest warmth (~190Hz),
     * and crisp speech presence (~2.8kHz) while preserving human clarity and headroom.
     */
    fun shapeVoiceTimbreMono(
        samples: ShortArray,
        sampleRate: Int,
        warmthDb: Float = 0.0f,
        clarityDb: Float = 0.0f,
        isMaleTarget: Boolean = false,
    ): ShortArray {
        if (samples.isEmpty()) return ShortArray(0)
        val clampedWarmth = warmthDb.coerceIn(-4.0f, 5.0f)
        val clampedClarity = clarityDb.coerceIn(-4.0f, 5.0f)
        if (!isMaleTarget && abs(clampedWarmth) < 0.25f && abs(clampedClarity) < 0.25f) {
            return samples.copyOf()
        }

        val sr = sampleRate.coerceIn(8_000, 96_000).toDouble()
        val rumbleCutoff = 70.0
        val lowCutoff = 195.0
        val highCutoff = 2_800.0
        val rumbleAlpha = (2.0 * PI * rumbleCutoff) / (2.0 * PI * rumbleCutoff + sr)
        val lowAlpha = (2.0 * PI * lowCutoff) / (2.0 * PI * lowCutoff + sr)
        val highAlpha = (2.0 * PI * highCutoff) / (2.0 * PI * highCutoff + sr)

        val lowGain = java.lang.Math.pow(10.0, clampedWarmth / 20.0) - 1.0
        val effectiveHighDb = if (isMaleTarget) (clampedClarity - 0.5f) else clampedClarity
        val highGain = java.lang.Math.pow(10.0, effectiveHighDb / 20.0) - 1.0

        var rumbleState = 0.0
        var lowState = 0.0
        var highLowpassState = 0.0
        val floatOut = DoubleArray(samples.size)
        var peak = 1.0

        for (i in samples.indices) {
            val raw = samples[i].toDouble()
            rumbleState += rumbleAlpha * (raw - rumbleState)
            val x = raw - rumbleState
            lowState += lowAlpha * (x - lowState)
            highLowpassState += highAlpha * (x - highLowpassState)
            val highBand = x - highLowpassState
            val shaped = x + (lowState * lowGain) + (highBand * highGain)
            floatOut[i] = shaped
            val a = abs(shaped)
            if (a > peak) peak = a
        }

        val normScale = if (peak > 31_000.0) 31_000.0 / peak else 1.0
        return ShortArray(samples.size) { i ->
            (floatOut[i] * normScale).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /**
     * Places each synced voice-over segment onto a single timeline buffer aligned with `.srt` cues.
     * Applies smooth fade-in/out edges and hard-caps segment duration inside its synced cue window.
     */
    fun buildSyncedVoiceTrack(
        totalDurationMs: Long,
        sampleRate: Int,
        segmentBuffers: List<Pair<SyncedSegmentPlan, ShortArray>>,
    ): ShortArray {
        val totalSamples = max(1, ((totalDurationMs / 1000.0) * sampleRate).roundToInt())
        val output = IntArray(totalSamples)
        val fadeSamples = (sampleRate * 0.025).roundToInt().coerceAtLeast(1)

        segmentBuffers.forEach { (plan, rawSegment) ->
            if (rawSegment.isEmpty()) return@forEach
            val startSample = ((plan.syncedStartMs / 1000.0) * sampleRate).roundToInt().coerceIn(0, totalSamples - 1)
            val slotEndSample = ((plan.syncedEndMs / 1000.0) * sampleRate).roundToInt().coerceIn(startSample + 1, totalSamples)
            val maxWriteSamples = min(rawSegment.size, slotEndSample - startSample)

            for (i in 0 until maxWriteSamples) {
                var gain = 1.0
                if (i < fadeSamples) {
                    gain = i.toDouble() / fadeSamples
                } else if (i >= maxWriteSamples - fadeSamples) {
                    val remaining = (maxWriteSamples - 1 - i).coerceAtLeast(0)
                    gain = remaining.toDouble() / fadeSamples
                }
                val dstIdx = startSample + i
                output[dstIdx] += (rawSegment[i] * gain).roundToInt()
            }
        }

        return ShortArray(totalSamples) { i ->
            output[i].coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /**
     * Mixes the original video's mono PCM audio with the synced Burmese voice-over track.
     * Applies smooth raised-cosine transitions over [AudioVideoSyncConfig.envelopeFadeMs] between
     * [AudioVideoSyncConfig.duckedOriginalGain] during speech and [AudioVideoSyncConfig.backgroundBoostGain]
     * during silent gaps and through the end of the video.
     */
    fun mixWithDucking(
        originalMonoPcm: ShortArray?,
        voiceOverMonoPcm: ShortArray,
        sampleRate: Int,
        activeWindowsMs: List<LongRange>,
        config: AudioVideoSyncConfig,
    ): ShortArray {
        val outLen = max(originalMonoPcm?.size ?: 0, voiceOverMonoPcm.size).coerceAtLeast(1)
        val env = config.toOriginalAudioEnvelopeConfig()
        val rampSamples = ((env.fadeTransitionMs.coerceIn(60L, 1_500L) / 1000.0) * sampleRate)
            .roundToInt()
            .coerceAtLeast(1)

        val nonSpeechGain = when {
            !env.duckOriginalAudio && env.backgroundBoostEnabled -> env.backgroundBoostGain.coerceIn(0f, 1.5f)
            !env.duckOriginalAudio && !env.backgroundBoostEnabled -> config.originalAudioGain.coerceIn(0f, 1.5f)
            env.backgroundBoostEnabled -> env.backgroundBoostGain.coerceIn(0f, 1.5f)
            else -> env.duckedOriginalGain.coerceIn(0f, 1.0f)
        }
        val speechGain = if (env.duckOriginalAudio) {
            min(env.duckedOriginalGain.coerceIn(0f, 1.0f), nonSpeechGain)
        } else {
            nonSpeechGain
        }
        val voiceGain = config.voiceOverGain.coerceIn(0f, 1.5f)

        val mergedWindows = BgmMixerEngine.mergeAndPadWindows(activeWindowsMs, padMs = 0L)
        val windowSamples = mergedWindows.map { range ->
            val s = ((range.first / 1000.0) * sampleRate).roundToInt().coerceIn(0, outLen)
            val e = ((range.last / 1000.0) * sampleRate).roundToInt().coerceIn(s, outLen)
            s..e
        }

        return ShortArray(outLen) { idx ->
            val origSample = if (originalMonoPcm != null && idx < originalMonoPcm.size) {
                originalMonoPcm[idx].toFloat()
            } else {
                0f
            }
            val voiceSample = if (idx < voiceOverMonoPcm.size) {
                voiceOverMonoPcm[idx].toFloat()
            } else {
                0f
            }

            val origGain = if (!env.duckOriginalAudio || windowSamples.isEmpty() || nonSpeechGain == speechGain) {
                nonSpeechGain
            } else {
                BgmMixerEngine.computeSmoothDuckGain(
                    sampleIndex = idx,
                    windowSamples = windowSamples,
                    rampSamples = rampSamples,
                    baseGain = nonSpeechGain,
                    duckedGain = speechGain,
                )
            }

            val mixed = (origSample * origGain) + (voiceSample * voiceGain)
            mixed.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
