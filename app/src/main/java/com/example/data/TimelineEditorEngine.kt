package com.example.data

import com.example.model.CropSpec
import com.example.model.TimelineClip
import com.example.model.TimelineClipRange
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

data class MappedTimelinePosition(
    val clipIndex: Int,
    val clip: TimelineClip,
    val sourcePositionMs: Long,
)

data class SplitResult(
    val clips: List<TimelineClip>,
    val selectedClipId: String?,
    val didSplit: Boolean,
)

object TimelineEditorEngine {

    private const val MIN_CLIP_SOURCE_MS = 350L

    fun computeClipRanges(clips: List<TimelineClip>): List<TimelineClipRange> {
        var cursorMs = 0L
        return clips.map { clip ->
            val start = cursorMs
            val end = start + clip.effectiveDurationMs
            cursorMs = end
            TimelineClipRange(
                clip = clip,
                timelineStartMs = start,
                timelineEndMs = end,
            )
        }
    }

    fun splitClipAtPlayhead(
        clips: List<TimelineClip>,
        playheadMs: Long,
        nextClipIdGenerator: () -> String,
    ): SplitResult {
        if (clips.isEmpty()) return SplitResult(clips, null, false)
        val ranges = computeClipRanges(clips)
        val targetRange = ranges.firstOrNull { playheadMs in it.timelineStartMs..it.timelineEndMs }
            ?: return SplitResult(clips, clips.first().id, false)

        val clip = targetRange.clip
        val timelineOffsetInClip = (playheadMs - targetRange.timelineStartMs).coerceAtLeast(0L)
        val sourceSplitMs = clip.sourceStartMs + (timelineOffsetInClip * clip.speed).roundToLong()

        val firstRawMs = sourceSplitMs - clip.sourceStartMs
        val secondRawMs = clip.sourceEndMs - sourceSplitMs
        if (firstRawMs < MIN_CLIP_SOURCE_MS || secondRawMs < MIN_CLIP_SOURCE_MS) {
            return SplitResult(clips, clip.id, false)
        }

        val firstHalf = clip.copy(
            sourceEndMs = sourceSplitMs,
        )
        val secondId = nextClipIdGenerator()
        val secondHalf = clip.copy(
            id = secondId,
            label = "${clip.label} (2)",
            sourceStartMs = sourceSplitMs,
        )

        val updated = buildList {
            clips.forEach { current ->
                if (current.id == clip.id) {
                    add(firstHalf)
                    add(secondHalf)
                } else {
                    add(current)
                }
            }
        }
        return SplitResult(updated, secondId, true)
    }

    fun insertFreezeFrameAtPlayhead(
        clips: List<TimelineClip>,
        playheadMs: Long,
        freezeDurationMs: Long = 2_000L,
        freezeImageUri: android.net.Uri? = null,
        nextClipIdGenerator: () -> String,
    ): SplitResult {
        if (clips.isEmpty()) return SplitResult(clips, null, false)
        val safeFreezeMs = freezeDurationMs.coerceIn(500L, 10_000L)
        val ranges = computeClipRanges(clips)
        val totalEnd = ranges.last().timelineEndMs
        val clampedPlayhead = playheadMs.coerceIn(0L, totalEnd)
        val targetRange = ranges.firstOrNull { clampedPlayhead in it.timelineStartMs..it.timelineEndMs }
            ?: ranges.last()

        val clip = targetRange.clip
        val timelineOffsetInClip = (clampedPlayhead - targetRange.timelineStartMs).coerceAtLeast(0L)
        val sourceSplitMs = if (clip.isFreezeFrame) {
            clip.sourceStartMs
        } else {
            (clip.sourceStartMs + (timelineOffsetInClip * clip.speed).roundToLong())
                .coerceIn(clip.sourceStartMs, clip.sourceEndMs)
        }

        val freezeId = nextClipIdGenerator()
        val freezeClip = TimelineClip(
            id = freezeId,
            label = "Freeze ${(safeFreezeMs / 1000f).let { if (it % 1f == 0f) "${it.toInt()}s" else "%.1fs".format(it) }}",
            sourceUri = clip.sourceUri,
            sourceStartMs = 0L,
            sourceEndMs = safeFreezeMs,
            speed = 1.0f,
            isFreezeFrame = true,
            freezeFrameImageUri = freezeImageUri ?: clip.freezeFrameImageUri,
        )

        val firstRawMs = sourceSplitMs - clip.sourceStartMs
        val secondRawMs = clip.sourceEndMs - sourceSplitMs

        val updated = buildList {
            clips.forEach { current ->
                if (current.id != clip.id) {
                    add(current)
                } else if (clip.isFreezeFrame || firstRawMs < MIN_CLIP_SOURCE_MS) {
                    add(freezeClip)
                    add(current)
                } else if (secondRawMs < MIN_CLIP_SOURCE_MS) {
                    add(current)
                    add(freezeClip)
                } else {
                    add(current.copy(sourceEndMs = sourceSplitMs))
                    add(freezeClip)
                    add(
                        current.copy(
                            id = nextClipIdGenerator(),
                            label = "${current.label} (2)",
                            sourceStartMs = sourceSplitMs,
                        )
                    )
                }
            }
        }
        return SplitResult(updated, freezeId, true)
    }

    fun deleteClip(
        clips: List<TimelineClip>,
        clipId: String?,
    ): Pair<List<TimelineClip>, String?> {
        if (clipId == null || clips.size <= 1) {
            return clips to (clipId ?: clips.firstOrNull()?.id)
        }
        val idx = clips.indexOfFirst { it.id == clipId }
        if (idx < 0) return clips to clips.firstOrNull()?.id

        val remaining = clips.filterNot { it.id == clipId }
        val nextSelected = remaining.getOrNull(idx.coerceAtMost(remaining.lastIndex))?.id
        return remaining to nextSelected
    }

    fun updateClipSpeed(
        clips: List<TimelineClip>,
        clipId: String?,
        speed: Float,
    ): List<TimelineClip> {
        if (clipId == null) return clips
        val clamped = speed.coerceIn(0.5f, 2.0f)
        return clips.map { clip ->
            if (clip.id == clipId) clip.copy(speed = clamped) else clip
        }
    }

    fun mapTimelineMsToSourceMs(
        clips: List<TimelineClip>,
        playheadMs: Long,
    ): MappedTimelinePosition? {
        if (clips.isEmpty()) return null
        val ranges = computeClipRanges(clips)
        val total = ranges.last().timelineEndMs
        val clamped = playheadMs.coerceIn(0L, total)

        ranges.forEachIndexed { index, range ->
            if (clamped <= range.timelineEndMs || index == ranges.lastIndex) {
                val offsetInClip = (clamped - range.timelineStartMs).coerceAtLeast(0L)
                val sourcePos = (range.clip.sourceStartMs + (offsetInClip * range.clip.speed).roundToLong())
                    .coerceIn(range.clip.sourceStartMs, range.clip.sourceEndMs)
                return MappedTimelinePosition(
                    clipIndex = index,
                    clip = range.clip,
                    sourcePositionMs = sourcePos,
                )
            }
        }
        return null
    }

    fun buildCenteredCrop(
        presetLabel: String,
        targetAspect: Float?,
        sourceAspect: Float,
        existingBgColor: Long,
    ): CropSpec {
        if (targetAspect == null || sourceAspect <= 0f) {
            return CropSpec(
                presetLabel = presetLabel,
                left = 0f,
                top = 0f,
                right = 1f,
                bottom = 1f,
                zoomScale = 1f,
                canvasBackgroundArgb = existingBgColor,
            )
        }

        val widthFrac: Float
        val heightFrac: Float
        if (sourceAspect > targetAspect) {
            // Source is wider than target -> crop horizontally
            widthFrac = (targetAspect / sourceAspect).coerceIn(0.25f, 1f)
            heightFrac = 1f
        } else {
            // Source is taller than target -> crop vertically
            widthFrac = 1f
            heightFrac = (sourceAspect / targetAspect).coerceIn(0.25f, 1f)
        }

        val left = ((1f - widthFrac) / 2f).coerceIn(0f, 0.45f)
        val top = ((1f - heightFrac) / 2f).coerceIn(0f, 0.45f)
        return CropSpec(
            presetLabel = presetLabel,
            left = left,
            top = top,
            right = (1f - left).coerceIn(0.55f, 1f),
            bottom = (1f - top).coerceIn(0.55f, 1f),
            zoomScale = 1f,
            canvasBackgroundArgb = existingBgColor,
        )
    }

    fun adjustCropInsets(
        current: CropSpec,
        horizontalTrim: Float,
        verticalTrim: Float,
        zoomScale: Float,
    ): CropSpec {
        val h = horizontalTrim.coerceIn(0f, 0.35f)
        val v = verticalTrim.coerceIn(0f, 0.35f)
        val right = max(h + 0.25f, 1f - h)
        val bottom = max(v + 0.25f, 1f - v)
        return current.copy(
            presetLabel = if (h == 0f && v == 0f) current.presetLabel else "Custom",
            left = min(h, right - 0.25f),
            top = min(v, bottom - 0.25f),
            right = right,
            bottom = bottom,
            zoomScale = zoomScale.coerceIn(1.0f, 2.5f),
        )
    }
}
