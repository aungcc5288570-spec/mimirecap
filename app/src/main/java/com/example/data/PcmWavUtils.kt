package com.example.data

import com.example.model.AudioVideoSyncConfig
import com.example.model.SyncedSegmentPlan
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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

    /**
     * Converts sample rate and applies playback speed time-scaling via linear interpolation.
     * A `speedFactor > 1.0` produces fewer output samples (shorter duration).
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
            val srcPos = idx * step
            val i0 = srcPos.toInt().coerceIn(0, samples.lastIndex)
            val i1 = (i0 + 1).coerceIn(0, samples.lastIndex)
            val frac = srcPos - i0
            val interpolated = samples[i0] + (samples[i1] - samples[i0]) * frac
            interpolated.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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
     * When `config.duckOriginalAudio` is enabled, smoothly attenuates original audio to
     * `config.duckedOriginalGain` during active voice-over cue windows with a 120ms ramp.
     */
    fun mixWithDucking(
        originalMonoPcm: ShortArray?,
        voiceOverMonoPcm: ShortArray,
        sampleRate: Int,
        activeWindowsMs: List<LongRange>,
        config: AudioVideoSyncConfig,
    ): ShortArray {
        val outLen = max(originalMonoPcm?.size ?: 0, voiceOverMonoPcm.size).coerceAtLeast(1)
        val rampSamples = (sampleRate * 0.12).roundToInt().coerceAtLeast(1)
        val baseGain = config.originalAudioGain.coerceIn(0f, 1.5f)
        val duckedGain = if (config.duckOriginalAudio) {
            config.duckedOriginalGain.coerceIn(0f, 1.0f)
        } else {
            baseGain
        }
        val voiceGain = config.voiceOverGain.coerceIn(0f, 1.5f)

        val windowSamples = activeWindowsMs.map { range ->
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

            val origGain = if (!config.duckOriginalAudio || windowSamples.isEmpty()) {
                baseGain
            } else {
                computeDuckEnvelopeGain(idx, windowSamples, rampSamples, baseGain, duckedGain)
            }

            val mixed = (origSample * origGain) + (voiceSample * voiceGain)
            mixed.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun computeDuckEnvelopeGain(
        sampleIndex: Int,
        windowSamples: List<IntRange>,
        rampSamples: Int,
        baseGain: Float,
        duckedGain: Float,
    ): Float {
        var minFactor = 1.0f // 1.0 -> baseGain, 0.0 -> duckedGain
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
        return duckedGain + (baseGain - duckedGain) * minFactor
    }
}
