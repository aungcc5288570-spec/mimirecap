package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.model.MAX_VIDEO_DURATION_MS
import com.example.model.RecapTimeWindow
import com.example.model.SrtCue
import com.example.model.TimelineClip
import com.example.model.VideoSplitPart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin planner & helpers for splitting long-form videos (e.g. 2-hour movies)
 * into selectable minute-based parts (4m, 5m, 7m, 8m, 10m, 15m or custom)
 * and preparing selected parts for targeted AI Recap or Timeline Clip cutting.
 */
object VideoPartSplitterEngine {

    val PRESET_CHUNK_MINUTES: List<Int> = listOf(3, 5, 7, 10, 15)
    val PRESET_LONG_MINUTES: List<Int> = listOf(1, 2, 3, 4, 5, 10, 15, 20, 30, 45, 60, 90)
    val PRESET_SHORT_SECONDS: List<Int> = listOf(60, 90, 180)
    val PRESET_PART_COUNTS: List<Int> = listOf(10, 20, 30, 50, 60)

    fun estimatePartCountForMinutes(totalDurationMs: Long, minutes: Int): Int {
        val clampedTotal = totalDurationMs.coerceIn(1_000L, MAX_VIDEO_DURATION_MS)
        val chunkMs = minutes.coerceIn(1, 90) * 60_000L
        return ceil(clampedTotal.toDouble() / chunkMs.toDouble()).toInt().coerceIn(1, 180)
    }

    fun buildParts(
        totalDurationMs: Long,
        chunkMinutes: Int = 3,
    ): List<VideoSplitPart> {
        val safeMinutes = chunkMinutes.coerceIn(1, 90)
        return buildPartsByDurationMs(
            totalDurationMs = totalDurationMs,
            partDurationMs = safeMinutes * 60_000L,
        )
    }

    fun buildPartsByCount(
        totalDurationMs: Long,
        targetPartCount: Int,
    ): List<VideoSplitPart> {
        val clampedDuration = totalDurationMs.coerceIn(1_000L, MAX_VIDEO_DURATION_MS)
        val requestedCount = targetPartCount.coerceIn(1, 120)
        val maxWholeSecondParts = (clampedDuration / 1_000L).toInt().coerceAtLeast(1)
        val effectiveCount = min(requestedCount, maxWholeSecondParts).coerceAtLeast(1)

        return (0 until effectiveCount).map { idx ->
            val start = (clampedDuration * idx) / effectiveCount
            val end = if (idx == effectiveCount - 1) {
                clampedDuration
            } else {
                min(clampedDuration, (clampedDuration * (idx + 1)) / effectiveCount)
            }
            val safeEnd = max(start + 1_000L, end)
            VideoSplitPart(
                partNumber = idx + 1,
                startMs = start,
                endMs = safeEnd,
                label = "${SrtFormatter.formatDurationReadable(start)} – ${SrtFormatter.formatDurationReadable(safeEnd)}",
            )
        }
    }

    fun buildPartsByDurationMs(
        totalDurationMs: Long,
        partDurationMs: Long,
    ): List<VideoSplitPart> {
        val clampedDuration = totalDurationMs.coerceIn(1_000L, MAX_VIDEO_DURATION_MS)
        val chunkMs = partDurationMs.coerceIn(15_000L, 90 * 60_000L)
        if (clampedDuration <= chunkMs) {
            return listOf(
                VideoSplitPart(
                    partNumber = 1,
                    startMs = 0L,
                    endMs = clampedDuration,
                    label = "${SrtFormatter.formatDurationReadable(0L)} – ${SrtFormatter.formatDurationReadable(clampedDuration)}",
                )
            )
        }

        val partCount = ceil(clampedDuration.toDouble() / chunkMs.toDouble())
            .toInt()
            .coerceIn(1, 180)

        return (0 until partCount).map { idx ->
            val start = idx * chunkMs
            val end = if (idx == partCount - 1) {
                clampedDuration
            } else {
                min(clampedDuration, (idx + 1) * chunkMs)
            }
            val safeEnd = max(start + 1_000L, end)
            VideoSplitPart(
                partNumber = idx + 1,
                startMs = start,
                endMs = safeEnd,
                label = "${SrtFormatter.formatDurationReadable(start)} – ${SrtFormatter.formatDurationReadable(safeEnd)}",
            )
        }
    }

    fun buildSelectedRecapWindows(
        selectedParts: List<VideoSplitPart>,
    ): List<RecapTimeWindow> {
        val ordered = selectedParts.sortedBy { it.partNumber }
        if (ordered.isEmpty()) return emptyList()
        return ordered.mapIndexed { idx, part ->
            RecapTimeWindow(
                chunkIndex = idx,
                totalChunks = ordered.size,
                startMs = part.startMs,
                endMs = part.endMs,
                label = "Part ${part.partNumber} (${part.label})",
            )
        }
    }

    fun buildTimelineClipsFromParts(
        sourceUri: Uri?,
        selectedParts: List<VideoSplitPart>,
    ): List<TimelineClip> {
        return selectedParts.sortedBy { it.partNumber }.map { part ->
            TimelineClip(
                id = "part_${part.partNumber}",
                label = "Part ${part.partNumber} (${part.label})",
                sourceUri = sourceUri,
                sourceStartMs = part.startMs,
                sourceEndMs = part.endMs,
                speed = 1.0f,
            )
        }
    }

    /**
     * Builds sequentially aligned .srt cues starting from 00:00 across the combined duration
     * of [selectedWindows], so extracted part recaps sync cleanly with cut clips and voice-over.
     */
    fun buildRelativeSelectedCues(
        perWindowParagraphs: List<List<String>>,
        selectedWindows: List<RecapTimeWindow>,
    ): List<SrtCue> {
        if (perWindowParagraphs.isEmpty() || selectedWindows.isEmpty()) return emptyList()
        val allCues = mutableListOf<SrtCue>()
        var globalIndex = 1
        var cursorOffsetMs = 0L

        perWindowParagraphs.forEachIndexed { idx, paragraphs ->
            val window = selectedWindows.getOrElse(idx) { selectedWindows.last() }
            val spanMs = (window.endMs - window.startMs).coerceAtLeast(2_000L)
            val localCues = SrtFormatter.buildCues(paragraphs, spanMs)
            localCues.forEach { local ->
                val absStart = cursorOffsetMs + local.startMs
                val absEnd = max(absStart + 1_000L, min(cursorOffsetMs + spanMs, cursorOffsetMs + local.endMs))
                allCues += SrtCue(
                    index = globalIndex++,
                    startMs = absStart,
                    endMs = absEnd,
                    text = local.text,
                )
            }
            cursorOffsetMs += spanMs
        }
        return allCues
    }

    suspend fun capturePartThumbnail(
        context: Context,
        videoUri: Uri,
        timestampMs: Long,
        headers: Map<String, String> = emptyMap(),
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            val scheme = videoUri.scheme?.lowercase().orEmpty()
            if (scheme == "http" || scheme == "https") {
                val resolvedHeaders = if (headers.isEmpty()) {
                    mapOf("User-Agent" to UrlVideoDownloader.DEFAULT_VIDEO_UA)
                } else {
                    headers
                }
                retriever.setDataSource(videoUri.toString(), resolvedHeaders)
            } else {
                retriever.setDataSource(context, videoUri)
            }
            val frame = retriever.getFrameAtTime(
                timestampMs.coerceAtLeast(0L) * 1_000L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
            ) ?: return@withContext null

            val maxDim = 280
            if (frame.width <= maxDim && frame.height <= maxDim) {
                frame
            } else {
                val ratio = frame.width.toFloat() / frame.height.toFloat().coerceAtLeast(1f)
                val targetW = if (frame.width >= frame.height) maxDim else (maxDim * ratio).toInt().coerceAtLeast(1)
                val targetH = if (frame.height > frame.width) maxDim else (maxDim / ratio).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(frame, targetW, targetH, true)
                if (scaled != frame) frame.recycle()
                scaled
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
