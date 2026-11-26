package com.example.data

import com.example.model.AudioVideoSyncConfig
import com.example.model.BurmeseVoiceProfile
import com.example.model.PacingMismatchStrategy
import com.example.model.SegmentSyncStatus
import com.example.model.SrtCue
import com.example.model.SyncTimelineReport
import com.example.model.SyncedSegmentPlan
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

object SyncTimelinePlanner {

    private const val MIN_SPEED_RATE = 0.85f
    private const val MAX_SPEED_RATE = 1.38f
    private const val ALIGNED_TOLERANCE_MS = 220L
    private const val CUE_GAP_MS = 120L

    /**
     * Estimates spoken Burmese duration in milliseconds for pre-synthesis timeline inspection.
     * Burmese script packs ~11-13 visible characters per second at normal narration pace.
     */
    fun estimateBurmeseSpeechDurationMs(
        text: String,
        profile: BurmeseVoiceProfile,
    ): Long {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0L
        val nonSpaceCount = trimmed.count { !it.isWhitespace() }
        val sentencePauses = trimmed.count { it == '။' || it == '၊' || it == '.' || it == ',' }
        val baseCharsPerSecond = 11.5 * profile.defaultSpeechRate.toDouble()
        val speechMs = ((nonSpaceCount / baseCharsPerSecond) * 1000.0).roundToLong() + (sentencePauses * 180L)
        return speechMs.coerceAtLeast(1_200L)
    }

    fun planTimeline(
        cues: List<SrtCue>,
        measuredDurationsMs: Map<Int, Long>,
        videoDurationMs: Long,
        config: AudioVideoSyncConfig,
    ): SyncTimelineReport {
        if (cues.isEmpty()) {
            return SyncTimelineReport(
                segments = emptyList(),
                syncedCues = emptyList(),
                syncedSrtContent = "",
                totalTimelineMs = max(0L, videoDurationMs),
                maxDriftMs = 0L,
                mismatchedCount = 0,
            )
        }

        val segments = mutableListOf<SyncedSegmentPlan>()
        val syncedCues = mutableListOf<SrtCue>()
        var rippleCursorMs = max(0L, cues.first().startMs + config.timelineOffsetMs)
        var maxDriftMs = 0L
        var mismatchedCount = 0

        cues.forEach { cue ->
            val shiftedStart = max(0L, cue.startMs + config.timelineOffsetMs)
            val shiftedEnd = max(shiftedStart + 800L, cue.endMs + config.timelineOffsetMs)
            val targetSlotMs = max(800L, shiftedEnd - shiftedStart)
            val rawSpeechMs = measuredDurationsMs[cue.index]
                ?: estimateBurmeseSpeechDurationMs(cue.text, config.voiceProfile)

            val plan = when (config.pacingStrategy) {
                PacingMismatchStrategy.FIT_TO_TIMELINE -> {
                    if (rawSpeechMs > targetSlotMs + ALIGNED_TOLERANCE_MS) {
                        val desiredRate = rawSpeechMs.toFloat() / targetSlotMs.toFloat()
                        val clampedRate = desiredRate.coerceIn(MIN_SPEED_RATE, MAX_SPEED_RATE)
                        val scaledDurationMs = (rawSpeechMs / clampedRate).roundToLong()
                        val residualDrift = max(0L, scaledDurationMs - targetSlotMs)
                        val silencePad = max(0L, targetSlotMs - scaledDurationMs)
                        mismatchedCount++
                        maxDriftMs = max(maxDriftMs, residualDrift)
                        SyncedSegmentPlan(
                            cueIndex = cue.index,
                            text = cue.text,
                            targetStartMs = shiftedStart,
                            targetEndMs = shiftedEnd,
                            syncedStartMs = shiftedStart,
                            syncedEndMs = shiftedEnd,
                            measuredSpeechMs = rawSpeechMs,
                            appliedPlaybackRate = clampedRate,
                            silencePadMs = silencePad,
                            driftDeltaMs = rawSpeechMs - targetSlotMs,
                            status = SegmentSyncStatus.SPEED_SCALED,
                        )
                    } else if (rawSpeechMs + ALIGNED_TOLERANCE_MS < targetSlotMs) {
                        val silencePad = targetSlotMs - rawSpeechMs
                        SyncedSegmentPlan(
                            cueIndex = cue.index,
                            text = cue.text,
                            targetStartMs = shiftedStart,
                            targetEndMs = shiftedEnd,
                            syncedStartMs = shiftedStart,
                            syncedEndMs = shiftedEnd,
                            measuredSpeechMs = rawSpeechMs,
                            appliedPlaybackRate = 1.0f,
                            silencePadMs = silencePad,
                            driftDeltaMs = rawSpeechMs - targetSlotMs,
                            status = SegmentSyncStatus.PADDED,
                        )
                    } else {
                        val silencePad = max(0L, targetSlotMs - rawSpeechMs)
                        SyncedSegmentPlan(
                            cueIndex = cue.index,
                            text = cue.text,
                            targetStartMs = shiftedStart,
                            targetEndMs = shiftedEnd,
                            syncedStartMs = shiftedStart,
                            syncedEndMs = shiftedEnd,
                            measuredSpeechMs = rawSpeechMs,
                            appliedPlaybackRate = 1.0f,
                            silencePadMs = silencePad,
                            driftDeltaMs = rawSpeechMs - targetSlotMs,
                            status = SegmentSyncStatus.ALIGNED,
                        )
                    }
                }

                PacingMismatchStrategy.EXPAND_SUBTITLES -> {
                    val startMs = max(shiftedStart, rippleCursorMs)
                    val requiredDurationMs = max(targetSlotMs, rawSpeechMs)
                    val endMs = startMs + requiredDurationMs
                    rippleCursorMs = endMs + CUE_GAP_MS

                    val isRetimed = rawSpeechMs > targetSlotMs + ALIGNED_TOLERANCE_MS || startMs != shiftedStart
                    val status = when {
                        isRetimed -> SegmentSyncStatus.CUE_RETIMED
                        rawSpeechMs + ALIGNED_TOLERANCE_MS < targetSlotMs -> SegmentSyncStatus.PADDED
                        else -> SegmentSyncStatus.ALIGNED
                    }
                    if (isRetimed) {
                        mismatchedCount++
                    }
                    val silencePad = max(0L, requiredDurationMs - rawSpeechMs)
                    val drift = abs(startMs - shiftedStart)
                    maxDriftMs = max(maxDriftMs, drift)

                    SyncedSegmentPlan(
                        cueIndex = cue.index,
                        text = cue.text,
                        targetStartMs = shiftedStart,
                        targetEndMs = shiftedEnd,
                        syncedStartMs = startMs,
                        syncedEndMs = endMs,
                        measuredSpeechMs = rawSpeechMs,
                        appliedPlaybackRate = 1.0f,
                        silencePadMs = silencePad,
                        driftDeltaMs = rawSpeechMs - targetSlotMs,
                        status = status,
                    )
                }

                PacingMismatchStrategy.TRIM_PAUSE -> {
                    val overflow = rawSpeechMs - targetSlotMs
                    val status = when {
                        overflow > ALIGNED_TOLERANCE_MS -> {
                            mismatchedCount++
                            maxDriftMs = max(maxDriftMs, overflow)
                            SegmentSyncStatus.FADE_CAPPED
                        }
                        rawSpeechMs + ALIGNED_TOLERANCE_MS < targetSlotMs -> SegmentSyncStatus.PADDED
                        else -> SegmentSyncStatus.ALIGNED
                    }
                    SyncedSegmentPlan(
                        cueIndex = cue.index,
                        text = cue.text,
                        targetStartMs = shiftedStart,
                        targetEndMs = shiftedEnd,
                        syncedStartMs = shiftedStart,
                        syncedEndMs = shiftedEnd,
                        measuredSpeechMs = rawSpeechMs,
                        appliedPlaybackRate = 1.0f,
                        silencePadMs = max(0L, targetSlotMs - rawSpeechMs),
                        driftDeltaMs = overflow,
                        status = status,
                    )
                }
            }

            segments += plan
            syncedCues += SrtCue(
                index = cue.index,
                startMs = plan.syncedStartMs,
                endMs = plan.syncedEndMs,
                text = cue.text,
            )
        }

        val lastEndMs = syncedCues.lastOrNull()?.endMs ?: 0L
        val totalTimelineMs = max(videoDurationMs, lastEndMs)

        return SyncTimelineReport(
            segments = segments,
            syncedCues = syncedCues,
            syncedSrtContent = SrtFormatter.renderSrt(syncedCues),
            totalTimelineMs = totalTimelineMs,
            maxDriftMs = maxDriftMs,
            mismatchedCount = mismatchedCount,
        )
    }

    fun activeCueAt(cues: List<SrtCue>, positionMs: Long): SrtCue? {
        return cues.firstOrNull { positionMs in it.startMs..it.endMs }
    }
}
