package com.example.data

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * World-Class Tool #1: AI Vocal Remover & Movie SFX Stem Splitter.
 *
 * Isolates movie sound effects, sub-bass impacts (< 220 Hz), high-frequency ambience (> 3.5 kHz),
 * and stereo side BGM/reverb while suppressing center-panned spoken foreign dialogue (220 Hz - 3.5 kHz)
 * cleanly in O(N) real-time DSP with soft-clip protection.
 */
object AudioStemSeparatorEngine {

    fun decodePcmBytesToMonoOrSfxStem(
        pcmBytes: ByteArray,
        channels: Int,
        isFloatPcm: Boolean,
        sampleRate: Int,
        vocalRemoverEnabled: Boolean,
        vocalRemoverStrength: Float,
    ): ShortArray? {
        val safeChannels = channels.coerceAtLeast(1)
        val safeRate = sampleRate.coerceIn(8_000, 96_000)

        val interleavedShorts = if (isFloatPcm) {
            if (pcmBytes.size < 4) return null
            val totalFloats = pcmBytes.size / 4
            val floatBuf = ByteBuffer.wrap(pcmBytes, 0, totalFloats * 4).order(ByteOrder.LITTLE_ENDIAN)
            ShortArray(totalFloats) {
                val f = floatBuf.float
                val clean = if (f.isFinite()) f.coerceIn(-1f, 1f) else 0f
                (clean * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        } else {
            if (pcmBytes.size < 2) return null
            val totalShorts = pcmBytes.size / 2
            val shortBuf = ByteBuffer.wrap(pcmBytes, 0, totalShorts * 2).order(ByteOrder.LITTLE_ENDIAN)
            ShortArray(totalShorts) { shortBuf.short }
        }

        if (vocalRemoverEnabled) {
            return extractMovieSfxStemFromInterleaved(
                interleavedPcm = interleavedShorts,
                channels = safeChannels,
                sampleRate = safeRate,
                strength = vocalRemoverStrength,
            )
        }

        return if (safeChannels == 1) {
            interleavedShorts
        } else {
            val frames = interleavedShorts.size / safeChannels
            ShortArray(frames) { frameIdx ->
                var sum = 0
                val base = frameIdx * safeChannels
                for (c in 0 until safeChannels) {
                    sum += interleavedShorts[base + c].toInt()
                }
                (sum / safeChannels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
    }

    /**
     * Extracts Movie SFX + Instrumental bed from stereo (or mono) interleaved 16-bit PCM:
     * - Stereo tracks: subtracts center-panned dialogue inside 220 Hz - 3.5 kHz while keeping Side (L-R),
     *   sub-bass impacts (< 220 Hz), and stereo high air (> 3.5 kHz).
     * - Mono tracks: notches the speech core (240 Hz - 3.3 kHz) while keeping impacts & high texture.
     */
    fun extractMovieSfxStemFromInterleaved(
        interleavedPcm: ShortArray,
        channels: Int,
        sampleRate: Int,
        strength: Float = 0.85f,
    ): ShortArray {
        val safeChannels = channels.coerceAtLeast(1)
        if (interleavedPcm.isEmpty() || safeChannels == 1) {
            return extractMovieSfxStemMonoFallback(
                monoPcm = interleavedPcm,
                sampleRate = sampleRate,
                strength = strength,
            )
        }

        val s = strength.coerceIn(0.0f, 1.0f)
        if (s <= 0.01f) {
            val frames = interleavedPcm.size / safeChannels
            return ShortArray(frames) { frameIdx ->
                var sum = 0
                val base = frameIdx * safeChannels
                for (c in 0 until safeChannels) sum += interleavedPcm[base + c].toInt()
                (sum / safeChannels).toShort()
            }
        }

        val sr = sampleRate.coerceIn(8_000, 96_000).toDouble()
        val alphaLow = (1.0 - exp(-2.0 * PI * 220.0 / sr)).toFloat()
        val alphaMid = (1.0 - exp(-2.0 * PI * 3_500.0 / sr)).toFloat()
        val alphaSideTilt = (1.0 - exp(-2.0 * PI * 140.0 / sr)).toFloat()

        val frames = interleavedPcm.size / safeChannels
        val out = ShortArray(frames)

        var lpLowState = 0f
        var lpMidState = 0f
        var hpSideState = 0f

        val vocalKeep = (1.0f - s * 0.92f).coerceIn(0.06f, 1.0f)
        val bassBoost = 1.0f + 0.28f * s
        val sideBoost = 1.10f + 0.55f * s
        val highKeep = 0.92f

        for (i in 0 until frames) {
            val base = i * safeChannels
            val left = interleavedPcm[base].toFloat()
            val right = interleavedPcm[base + 1].toFloat()

            val mid = (left + right) * 0.5f
            val sideRaw = (left - right) * 0.5f

            // Remove DC / sub-rumble drift from side channel
            hpSideState += alphaSideTilt * (sideRaw - hpSideState)
            val sideClean = sideRaw - hpSideState * 0.35f

            // Split mid into low-SFX (<220Hz), dialogue-core (220Hz-3.5kHz), and air (>3.5kHz)
            lpLowState += alphaLow * (mid - lpLowState)
            lpMidState += alphaMid * (mid - lpMidState)

            val lowMid = lpLowState
            val vocalBand = lpMidState - lpLowState
            val highMid = mid - lpMidState

            val sfxSample = (sideClean * sideBoost) +
                (lowMid * bassBoost) +
                (highMid * highKeep) +
                (vocalBand * vocalKeep)

            out[i] = softLimitSample(sfxSample)
        }
        return out
    }

    /**
     * Mono fallback vocal suppressor: preserves sub-bass SFX (< 240 Hz) and upper texture (> 3.3 kHz)
     * while attenuating the spoken voice formants in the 240 Hz - 3.3 kHz band.
     */
    fun extractMovieSfxStemMonoFallback(
        monoPcm: ShortArray,
        sampleRate: Int,
        strength: Float = 0.85f,
    ): ShortArray {
        if (monoPcm.isEmpty()) return monoPcm
        val s = strength.coerceIn(0.0f, 1.0f)
        if (s <= 0.01f) return monoPcm.copyOf()

        val sr = sampleRate.coerceIn(8_000, 96_000).toDouble()
        val alphaLow = (1.0 - exp(-2.0 * PI * 240.0 / sr)).toFloat()
        val alphaMid = (1.0 - exp(-2.0 * PI * 3_300.0 / sr)).toFloat()

        var lpLowState = 0f
        var lpMidState = 0f

        val vocalKeep = (1.0f - s * 0.84f).coerceIn(0.14f, 1.0f)
        val bassBoost = 1.0f + 0.22f * s
        val highKeep = 0.94f

        return ShortArray(monoPcm.size) { i ->
            val x = monoPcm[i].toFloat()
            lpLowState += alphaLow * (x - lpLowState)
            lpMidState += alphaMid * (x - lpMidState)

            val lowBand = lpLowState
            val vocalBand = lpMidState - lpLowState
            val highBand = x - lpMidState

            softLimitSample((lowBand * bassBoost) + (vocalBand * vocalKeep) + (highBand * highKeep))
        }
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
