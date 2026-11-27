package com.example.data

import com.example.model.RecapRequest
import com.example.model.TurboPipelineConfig
import com.example.model.VadTrimStats
import java.io.File
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure-Kotlin RMS Voice Activity Detection (VAD) silence compactor for extracted WAV slices.
 * Strips long dead-air or silent stretches (>700ms) while preserving natural word pauses
 * and 180ms speech lead-in/hangover padding so AssemblyAI and Groq Whisper upload smaller files
 * and transcribe significantly faster.
 */
object VadAudioTrimmer {

    fun extractConfig(request: RecapRequest): TurboPipelineConfig = when (request) {
        is RecapRequest.LocalVideo -> request.turboConfig
        is RecapRequest.VideoUrl -> request.turboConfig
        is RecapRequest.TextInput -> request.turboConfig
    }

    fun trimSilenceFromMonoPcm(
        samples: ShortArray,
        sampleRate: Int,
        minSilenceMs: Int = 700,
        paddingMs: Int = 180,
        rmsThreshold: Int = 260,
    ): Pair<ShortArray, VadTrimStats> {
        if (samples.isEmpty() || sampleRate <= 0) {
            return samples to VadTrimStats(
                originalDurationMs = 0L,
                keptDurationMs = 0L,
                savedPercent = 0,
                trimmedSilenceRegions = 0,
            )
        }

        val originalMs = (samples.size * 1000L) / sampleRate
        val frameMs = 30
        val frameSamples = max(1, (sampleRate * frameMs) / 1000)
        val totalFrames = ceil(samples.size.toDouble() / frameSamples).toInt().coerceAtLeast(1)

        if (totalFrames <= 4 || samples.size < sampleRate) {
            return samples to VadTrimStats(
                originalDurationMs = originalMs,
                keptDurationMs = originalMs,
                savedPercent = 0,
                trimmedSilenceRegions = 0,
            )
        }

        val isSpeechFrame = BooleanArray(totalFrames)
        for (f in 0 until totalFrames) {
            val start = f * frameSamples
            val end = min(samples.size, start + frameSamples)
            val count = end - start
            if (count <= 0) continue
            var sumSq = 0.0
            for (i in start until end) {
                val s = samples[i].toDouble()
                sumSq += s * s
            }
            val rms = sqrt(sumSq / count)
            if (rms >= rmsThreshold) {
                isSpeechFrame[f] = true
            }
        }

        val keepFrame = BooleanArray(totalFrames)
        val padFrames = ceil(paddingMs.toDouble() / frameMs).toInt().coerceAtLeast(1)
        for (f in 0 until totalFrames) {
            if (isSpeechFrame[f]) {
                val pStart = max(0, f - padFrames)
                val pEnd = min(totalFrames - 1, f + padFrames)
                for (p in pStart..pEnd) {
                    keepFrame[p] = true
                }
            }
        }

        // Bridge short silent gaps (< minSilenceMs) between speech islands so cadence stays natural
        val minSilenceFrames = ceil(minSilenceMs.toDouble() / frameMs).toInt().coerceAtLeast(2)
        var silenceRegionsTrimmed = 0
        var idx = 0
        while (idx < totalFrames) {
            if (!keepFrame[idx]) {
                val gapStart = idx
                while (idx < totalFrames && !keepFrame[idx]) {
                    idx++
                }
                val gapEnd = idx // exclusive
                val gapLen = gapEnd - gapStart
                val touchesLeftSpeech = gapStart > 0 && keepFrame[gapStart - 1]
                val touchesRightSpeech = gapEnd < totalFrames && keepFrame[gapEnd]
                if (touchesLeftSpeech && touchesRightSpeech && gapLen < minSilenceFrames) {
                    for (k in gapStart until gapEnd) {
                        keepFrame[k] = true
                    }
                } else if (gapLen >= minSilenceFrames) {
                    silenceRegionsTrimmed++
                }
            } else {
                idx++
            }
        }

        val keptFrameCount = keepFrame.count { it }
        // Safety fallback: never strip an ultra-quiet audio track below 15% of original length
        if (keptFrameCount == 0 || (keptFrameCount.toFloat() / totalFrames.toFloat()) < 0.15f) {
            return samples to VadTrimStats(
                originalDurationMs = originalMs,
                keptDurationMs = originalMs,
                savedPercent = 0,
                trimmedSilenceRegions = 0,
            )
        }

        if (keptFrameCount >= totalFrames) {
            return samples to VadTrimStats(
                originalDurationMs = originalMs,
                keptDurationMs = originalMs,
                savedPercent = 0,
                trimmedSilenceRegions = 0,
            )
        }

        // Build compact sample array with 60ms breathing room between merged speech islands
        val bridgeGapSamples = ((sampleRate * 60) / 1000).coerceAtLeast(0)
        val outList = ArrayList<Short>(keptFrameCount * frameSamples + 2048)
        var wasKeeping = false
        for (f in 0 until totalFrames) {
            if (keepFrame[f]) {
                if (!wasKeeping && outList.isNotEmpty() && bridgeGapSamples > 0) {
                    repeat(bridgeGapSamples) { outList.add(0) }
                }
                val start = f * frameSamples
                val end = min(samples.size, start + frameSamples)
                for (i in start until end) {
                    outList.add(samples[i])
                }
                wasKeeping = true
            } else {
                wasKeeping = false
            }
        }

        val compacted = outList.toShortArray()
        val keptMs = (compacted.size * 1000L) / sampleRate
        val savedPct = if (originalMs > 0L) {
            (((originalMs - keptMs).toFloat() / originalMs.toFloat()) * 100f).roundToInt().coerceIn(0, 85)
        } else {
            0
        }
        return compacted to VadTrimStats(
            originalDurationMs = originalMs,
            keptDurationMs = keptMs,
            savedPercent = savedPct,
            trimmedSilenceRegions = silenceRegionsTrimmed,
        )
    }

    /**
     * Rewrites [wavFile] in place if at least 8% dead silence can be compacted safely.
     */
    fun trimSilenceWavFileInPlace(wavFile: File): VadTrimStats? {
        if (!wavFile.exists() || wavFile.length() < 4_096L) return null
        return runCatching {
            val pcm = PcmWavUtils.parseWavPcm(wavFile.readBytes())
            val (trimmed, stats) = trimSilenceFromMonoPcm(
                samples = pcm.samplesMono,
                sampleRate = pcm.sampleRate,
            )
            if (stats.savedPercent >= 8 && trimmed.size >= pcm.sampleRate / 2) {
                PcmWavUtils.writeWavFile(wavFile, trimmed, pcm.sampleRate)
            }
            stats
        }.getOrNull()
    }
}
