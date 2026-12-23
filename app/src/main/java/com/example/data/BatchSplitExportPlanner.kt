package com.example.data

import android.net.Uri
import com.example.model.AutoDisclaimerConfig
import com.example.model.BgmMixerConfig
import com.example.model.CopyrightShieldConfig
import com.example.model.ExportResolutionPreset
import com.example.model.HardsubMaskConfig
import com.example.model.OriginalAudioEnvelopeConfig
import com.example.model.PartBadgeOverlayConfig
import com.example.model.SrtCue
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import com.example.model.VideoSplitPart
import com.example.model.WatermarkConfig
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

data class PlannedSplitExportPart(
    val partNumber: Int,
    val totalParts: Int,
    val durationMs: Long,
    val editorState: TimelineEditorState,
)

/**
 * Pure-Kotlin planner for slicing a [TimelineEditorState] (or selected [VideoSplitPart] list)
 * into sequential TikTok / YouTube Shorts / IG Reels part states (e.g., 60s / 90s / 3m),
 * keeping clip trims, speed scaling, and subtitle cue timestamps aligned starting from 00:00
 * for each exported MP4 file, and optionally attaching a `"PART X / N"` badge overlay.
 */
object BatchSplitExportPlanner {

    fun estimatePartCount(totalDurationMs: Long, partDurationSec: Int): Int {
        if (totalDurationMs <= 0L) return 0
        val chunkMs = partDurationSec.coerceIn(15, 1800) * 1000L
        return ceil(totalDurationMs.toDouble() / chunkMs.toDouble())
            .toInt()
            .coerceIn(1, 180)
    }

    fun planTimelineSplitParts(
        state: TimelineEditorState,
        partDurationMs: Long,
        includePartBadge: Boolean,
        requireSourceUri: Boolean = true,
    ): List<PlannedSplitExportPart> {
        val validClips = state.clips.filter { clip ->
            clip.effectiveDurationMs > 0L && (!requireSourceUri || clip.sourceUri != null)
        }
        if (validClips.isEmpty()) return emptyList()

        val totalTimelineMs = validClips.sumOf { it.effectiveDurationMs }.coerceAtLeast(1_000L)
        val chunkMs = partDurationMs.coerceIn(15_000L, 30 * 60_000L)
        val totalParts = ceil(totalTimelineMs.toDouble() / chunkMs.toDouble())
            .toInt()
            .coerceIn(1, 180)

        data class PlacedClip(
            val clip: TimelineClip,
            val timelineStartMs: Long,
            val timelineEndMs: Long,
        )

        val placedClips = ArrayList<PlacedClip>(validClips.size)
        var cursorMs = 0L
        validClips.forEach { clip ->
            val dur = clip.effectiveDurationMs
            placedClips += PlacedClip(
                clip = clip,
                timelineStartMs = cursorMs,
                timelineEndMs = cursorMs + dur,
            )
            cursorMs += dur
        }

        return (0 until totalParts).mapNotNull { partIndex ->
            val winStart = partIndex * chunkMs
            val winEnd = if (partIndex == totalParts - 1) {
                totalTimelineMs
            } else {
                min(totalTimelineMs, (partIndex + 1) * chunkMs)
            }
            if (winEnd <= winStart) return@mapNotNull null

            val slicedClips = mutableListOf<TimelineClip>()
            placedClips.forEachIndexed { clipIdx, placed ->
                val overlapStart = max(winStart, placed.timelineStartMs)
                val overlapEnd = min(winEnd, placed.timelineEndMs)
                if (overlapEnd > overlapStart) {
                    val speed = placed.clip.speed.coerceIn(0.5f, 2.0f)
                    val offsetInClipTimelineMs = overlapStart - placed.timelineStartMs
                    val overlapDurationTimelineMs = overlapEnd - overlapStart
                    val srcStart = placed.clip.sourceStartMs + (offsetInClipTimelineMs * speed).roundToLong()
                    val srcSpan = max(300L, (overlapDurationTimelineMs * speed).roundToLong())
                    val srcEnd = min(placed.clip.sourceEndMs, srcStart + srcSpan)
                        .coerceAtLeast(srcStart + 250L)

                    slicedClips += placed.clip.copy(
                        id = "${placed.clip.id}_p${partIndex + 1}_$clipIdx",
                        label = "Part ${partIndex + 1}/$totalParts • ${placed.clip.label}",
                        sourceStartMs = srcStart,
                        sourceEndMs = srcEnd,
                    )
                }
            }

            if (slicedClips.isEmpty()) return@mapNotNull null

            val partActualDurationMs = slicedClips.sumOf { it.effectiveDurationMs }.coerceAtLeast(1_000L)
            val rebasedCues = rebaseCuesForWindow(
                cues = state.subtitleCues,
                windowStartMs = winStart,
                windowEndMs = winEnd,
                partDurationMs = partActualDurationMs,
            )

            val rebasedBeatPeaks = state.kenBurnsBeatPeaksMs
                .asSequence()
                .filter { it in winStart..winEnd }
                .map { (it - winStart).coerceIn(0L, partActualDurationMs) }
                .distinct()
                .sorted()
                .toList()

            val partNum = partIndex + 1
            val partState = state.copy(
                clips = slicedClips,
                selectedClipId = slicedClips.firstOrNull()?.id,
                subtitleCues = rebasedCues,
                kenBurnsBeatPeaksMs = rebasedBeatPeaks,
                partBadge = PartBadgeOverlayConfig(
                    enabled = includePartBadge,
                    partNumber = partNum,
                    totalParts = totalParts,
                    prefixLabel = "PART",
                    topRight = state.partBadge.topRight,
                ),
                isExporting = false,
                exportProgress = 0f,
                exportedFilePath = null,
                exportError = null,
            )

            PlannedSplitExportPart(
                partNumber = partNum,
                totalParts = totalParts,
                durationMs = partActualDurationMs,
                editorState = partState,
            )
        }
    }

    fun planSeparateSplitterParts(
        sourceTitle: String,
        sourceUri: Uri?,
        selectedParts: List<VideoSplitPart>,
        disclaimerConfig: AutoDisclaimerConfig,
        watermarkConfig: WatermarkConfig,
        hardsubMask: HardsubMaskConfig,
        bgmConfig: BgmMixerConfig,
        copyrightShield: CopyrightShieldConfig,
        includePartBadge: Boolean,
        originalAudioEnvelope: OriginalAudioEnvelopeConfig = OriginalAudioEnvelopeConfig(
            duckOriginalAudio = false,
            backgroundBoostEnabled = false,
        ),
        exportResolutionPreset: ExportResolutionPreset = ExportResolutionPreset.FULL_HD_1080P,
    ): List<PlannedSplitExportPart> {
        val ordered = selectedParts.sortedBy { it.partNumber }
        if (ordered.isEmpty()) return emptyList()
        val total = ordered.size

        return ordered.mapIndexed { idx, part ->
            val partNum = idx + 1
            val clip = TimelineClip(
                id = "split_part_${part.partNumber}",
                label = "Part ${part.partNumber} (${part.label})",
                sourceUri = sourceUri,
                sourceStartMs = part.startMs,
                sourceEndMs = part.endMs,
                speed = 1.0f,
            )
            val state = TimelineEditorState(
                sourceTitle = "$sourceTitle • Part ${part.partNumber}",
                clips = listOf(clip),
                selectedClipId = clip.id,
                subtitleCues = emptyList(),
                partBadge = PartBadgeOverlayConfig(
                    enabled = includePartBadge,
                    partNumber = part.partNumber,
                    totalParts = total,
                    prefixLabel = "PART",
                    topRight = false,
                ),
                disclaimerConfig = disclaimerConfig,
                watermarkConfig = watermarkConfig,
                hardsubMask = hardsubMask,
                bgmConfig = bgmConfig,
                originalAudioEnvelope = originalAudioEnvelope,
                copyrightShield = copyrightShield,
                exportResolutionPreset = exportResolutionPreset,
            )
            PlannedSplitExportPart(
                partNumber = part.partNumber,
                totalParts = total,
                durationMs = part.durationMs,
                editorState = state,
            )
        }
    }

    private fun rebaseCuesForWindow(
        cues: List<SrtCue>,
        windowStartMs: Long,
        windowEndMs: Long,
        partDurationMs: Long,
    ): List<SrtCue> {
        if (cues.isEmpty()) return emptyList()
        val result = mutableListOf<SrtCue>()
        var nextIndex = 1
        cues.forEach { cue ->
            if (cue.endMs > windowStartMs && cue.startMs < windowEndMs && cue.text.isNotBlank()) {
                val localStart = (cue.startMs - windowStartMs).coerceAtLeast(0L)
                val localEnd = (cue.endMs - windowStartMs)
                    .coerceAtMost(partDurationMs)
                    .coerceAtLeast(localStart + 350L)
                if (localStart < partDurationMs) {
                    result += cue.copy(
                        index = nextIndex++,
                        startMs = localStart,
                        endMs = localEnd.coerceAtMost(partDurationMs),
                    )
                }
            }
        }
        return result
    }
}
