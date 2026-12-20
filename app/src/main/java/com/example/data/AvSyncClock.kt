package com.example.data

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import kotlin.math.max

/**
 * Sample-accurate integer clock & hardware codec utilities shared across all
 * Recap / Dubbing / Timeline / Chunked export pipelines to guarantee:
 * - Zero cumulative floating-point or rounding drift (even over 3+ hour exports)
 * - Exact 0µs start alignment for both video frame 0 and AAC packet 0
 * - Direct preference for hardware GPU video encoders on device
 */
object AvSyncClock {

    const val DEFAULT_FRAME_RATE = 30
    const val DEFAULT_FRAME_DURATION_US = 33_333L

    /**
     * Converts a 0-based audio sample index into rounded presentation microseconds
     * using exact integer arithmetic (zero cumulative drift).
     */
    fun sampleIndexToPtsUs(sampleIndex: Long, sampleRate: Int): Long {
        val safeRate = sampleRate.coerceAtLeast(1).toLong()
        val safeIndex = sampleIndex.coerceAtLeast(0L)
        return (safeIndex * 1_000_000L + (safeRate / 2L)) / safeRate
    }

    /**
     * Converts milliseconds into a rounded integer sample index.
     */
    fun msToSampleIndex(timeMs: Long, sampleRate: Int): Int {
        val safeRate = sampleRate.coerceAtLeast(1).toLong()
        val safeMs = timeMs.coerceAtLeast(0L)
        val raw = (safeMs * safeRate + 500L) / 1_000L
        return raw.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    }

    /**
     * Shifts a raw extractor/encoder PTS so the first valid sample starts at exact 0µs.
     */
    fun rebasePtsToZero(rawPtsUs: Long, firstSamplePtsUs: Long): Long {
        val anchor = firstSamplePtsUs.coerceAtLeast(0L)
        return (rawPtsUs - anchor).coerceAtLeast(0L)
    }

    /**
     * Resolves exact nominal frame duration in microseconds from track frame rate.
     */
    fun resolveFrameDurationUs(frameRate: Int): Long {
        if (frameRate !in 1..240) return DEFAULT_FRAME_DURATION_US
        return (1_000_000L + (frameRate / 2)) / frameRate.toLong()
    }

    /**
     * Safely reads frame rate from a [MediaFormat], falling back to [DEFAULT_FRAME_RATE].
     */
    fun extractFrameDurationUs(videoFormat: MediaFormat?): Long {
        if (videoFormat == null) return DEFAULT_FRAME_DURATION_US
        val fps = runCatching {
            when {
                videoFormat.containsKey(MediaFormat.KEY_FRAME_RATE) -> {
                    videoFormat.getInteger(MediaFormat.KEY_FRAME_RATE)
                }
                else -> DEFAULT_FRAME_RATE
            }
        }.getOrDefault(DEFAULT_FRAME_RATE)
        return resolveFrameDurationUs(fps)
    }

    /**
     * Enforces strictly monotonic non-decreasing PTS while preserving the real frame cadence.
     */
    fun computeMonotonicPts(
        candidatePtsUs: Long,
        lastWrittenPtsUs: Long,
        frameDurationUs: Long = DEFAULT_FRAME_DURATION_US,
    ): Long {
        val safeCandidate = candidatePtsUs.coerceAtLeast(0L)
        val step = frameDurationUs.coerceAtLeast(1_000L)
        return if (lastWrittenPtsUs < 0L || safeCandidate > lastWrittenPtsUs) {
            safeCandidate
        } else {
            lastWrittenPtsUs + step
        }
    }

    /**
     * Computes the unified end-of-segment offset so stitched video and audio chunks
     * stay locked to the exact same timeline boundary without progressive drift.
     */
    fun computeSegmentAdvanceUs(
        maxVideoPtsUs: Long,
        maxAudioPtsUs: Long,
        frameDurationUs: Long = DEFAULT_FRAME_DURATION_US,
    ): Long {
        val step = frameDurationUs.coerceAtLeast(1_000L)
        val longestTrackUs = max(maxVideoPtsUs.coerceAtLeast(0L), maxAudioPtsUs.coerceAtLeast(0L))
        return max(longestTrackUs + step, step)
    }

    /**
     * Returns true if a MediaCodec name belongs to a hardware/GPU accelerated codec
     * rather than a CPU software fallback (`OMX.google.*`, `c2.android.*`, `.sw.`).
     */
    fun isHardwareCodecName(codecName: String): Boolean {
        val lower = codecName.lowercase()
        if (lower.isBlank()) return false
        val isSoftware = lower.startsWith("omx.google.") ||
            lower.startsWith("c2.android.") ||
            lower.contains(".sw.") ||
            lower.contains("software") ||
            lower.contains("google.avc") ||
            lower.contains("google.h264")
        return !isSoftware
    }

    /**
     * Queries the device's available encoders and returns the name of a real hardware GPU
     * encoder for [mimeType] (e.g. `video/avc`), or null if only software codecs exist.
     */
    fun detectHardwareVideoEncoderName(mimeType: String = MediaFormat.MIMETYPE_VIDEO_AVC): String? {
        return runCatching {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos
                .asSequence()
                .filter { info ->
                    info.isEncoder &&
                        info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
                }
                .firstOrNull { info -> isHardwareCodecName(info.name) }
                ?.name
        }.getOrNull()
    }

    /**
     * Formats a concise human-readable hardware vendor tag from a raw Android codec name
     * (e.g. `c2.qti.avc.encoder` -> `Snapdragon GPU`, `c2.mtk.avc.encoder` -> `MediaTek GPU`).
     */
    fun formatFriendlyGpuLabel(codecName: String?): String {
        val lower = codecName?.lowercase().orEmpty()
        return when {
            lower.contains("qti") || lower.contains("qcom") -> "Qualcomm GPU"
            lower.contains("mtk") -> "MediaTek GPU"
            lower.contains("exynos") || lower.contains("s5p") || lower.contains("samsung") -> "Exynos GPU"
            lower.contains("tensor") || lower.contains("google") && isHardwareCodecName(lower) -> "Tensor GPU"
            lower.contains("hisi") || lower.contains("kirin") -> "Kirin GPU"
            lower.contains("unisoc") || lower.contains("sprd") -> "Unisoc GPU"
            lower.isNotBlank() && isHardwareCodecName(lower) -> "GPU Hardware"
            else -> "HW/SW Auto"
        }
    }
}
