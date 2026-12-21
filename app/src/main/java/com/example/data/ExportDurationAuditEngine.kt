package com.example.data

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import java.io.File
import kotlin.math.abs

data class ExportDurationAuditResult(
    val targetDurationMs: Long,
    val videoTrackDurationMs: Long,
    val audioTrackDurationMs: Long,
    val containerDurationMs: Long,
    val hasMismatch: Boolean,
    val maxDriftMs: Long,
) {
    val summaryFormatted: String
        get() {
            val targetText = formatPreciseDuration(targetDurationMs)
            val videoText = formatPreciseDuration(videoTrackDurationMs)
            val fileText = formatPreciseDuration(containerDurationMs)
            return "$targetText · $videoText · $fileText"
        }

    fun buildDiagnosticReport(
        sourceTitle: String = "",
        resolutionLabel: String = "",
        clipCount: Int = 0,
        freezeClipCount: Int = 0,
        strictSyncRetry: Boolean = false,
    ): String = buildString {
        appendLine("Mini Recap Export Duration Audit")
        if (sourceTitle.isNotBlank()) appendLine("Title: $sourceTitle")
        if (resolutionLabel.isNotBlank()) appendLine("Resolution: $resolutionLabel")
        appendLine("Target: ${formatPreciseDuration(targetDurationMs)} (${targetDurationMs}ms)")
        appendLine("Video Track: ${formatPreciseDuration(videoTrackDurationMs)} (${videoTrackDurationMs}ms)")
        appendLine("Audio Track: ${formatPreciseDuration(audioTrackDurationMs)} (${audioTrackDurationMs}ms)")
        appendLine("File Container: ${formatPreciseDuration(containerDurationMs)} (${containerDurationMs}ms)")
        appendLine("Max Drift: ${maxDriftMs}ms (Mismatch: $hasMismatch)")
        if (clipCount > 0) appendLine("Clips: $clipCount (Freeze Frames: $freezeClipCount)")
        appendLine("Sync-Safe Retry Mode: $strictSyncRetry")
    }.trim()

    companion object {
        const val DEFAULT_TOLERANCE_MS = 1_500L

        fun formatPreciseDuration(durationMs: Long): String {
            val safe = durationMs.coerceAtLeast(0L)
            val totalSeconds = safe / 1000L
            val centis = (safe % 1000L) / 10L
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0L) {
                "%d:%02d:%02d.%02d".format(hours, minutes, seconds, centis)
            } else {
                "%02d:%02d.%02d".format(minutes, seconds, centis)
            }
        }

        fun evaluate(
            targetDurationMs: Long,
            videoTrackDurationMs: Long,
            audioTrackDurationMs: Long,
            containerDurationMs: Long,
            toleranceMs: Long = DEFAULT_TOLERANCE_MS,
        ): ExportDurationAuditResult {
            val safeTarget = targetDurationMs.coerceAtLeast(0L)
            val safeVideo = videoTrackDurationMs.coerceAtLeast(0L)
            val safeAudio = audioTrackDurationMs.coerceAtLeast(0L)
            val safeContainer = containerDurationMs.coerceAtLeast(0L)
            val effectiveTolerance = toleranceMs.coerceAtLeast(250L)

            val drifts = buildList {
                if (safeTarget > 0L && safeContainer > 0L) add(abs(safeTarget - safeContainer))
                if (safeTarget > 0L && safeVideo > 0L) add(abs(safeTarget - safeVideo))
                if (safeVideo > 0L && safeContainer > 0L) add(abs(safeVideo - safeContainer))
                if (safeVideo > 0L && safeAudio > 0L) add(abs(safeVideo - safeAudio))
            }
            val maxDrift = drifts.maxOrNull() ?: 0L
            return ExportDurationAuditResult(
                targetDurationMs = safeTarget,
                videoTrackDurationMs = safeVideo,
                audioTrackDurationMs = safeAudio,
                containerDurationMs = safeContainer,
                hasMismatch = maxDrift > effectiveTolerance,
                maxDriftMs = maxDrift,
            )
        }
    }
}

object ExportDurationAuditEngine {

    fun inspectExportedFile(
        filePath: String,
        targetDurationMs: Long,
        toleranceMs: Long = ExportDurationAuditResult.DEFAULT_TOLERANCE_MS,
    ): ExportDurationAuditResult? {
        val file = File(filePath)
        if (!file.exists() || file.length() <= 0L) return null

        var containerMs = 0L
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            containerMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L
        } catch (_: Throwable) {
            containerMs = 0L
        } finally {
            runCatching { retriever.release() }
        }

        var videoTrackMs = 0L
        var audioTrackMs = 0L
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                    runCatching { format.getLong(MediaFormat.KEY_DURATION) }.getOrDefault(0L)
                } else {
                    0L
                }
                val durationMs = (durationUs / 1_000L).coerceAtLeast(0L)
                if (mime.startsWith("video/") && videoTrackMs == 0L) {
                    videoTrackMs = durationMs
                } else if (mime.startsWith("audio/") && audioTrackMs == 0L) {
                    audioTrackMs = durationMs
                }
            }
        } catch (_: Throwable) {
            // Keep retriever fallback values when extractor cannot inspect container tracks
        } finally {
            runCatching { extractor.release() }
        }

        val resolvedVideo = if (videoTrackMs > 0L) videoTrackMs else containerMs
        val resolvedContainer = if (containerMs > 0L) containerMs else maxOf(videoTrackMs, audioTrackMs)
        return ExportDurationAuditResult.evaluate(
            targetDurationMs = targetDurationMs,
            videoTrackDurationMs = resolvedVideo,
            audioTrackDurationMs = audioTrackMs,
            containerDurationMs = resolvedContainer,
            toleranceMs = toleranceMs,
        )
    }
}
