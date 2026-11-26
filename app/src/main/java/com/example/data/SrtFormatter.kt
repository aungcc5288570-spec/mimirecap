package com.example.data

import com.example.model.ContentSegment
import com.example.model.SrtCue
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

object SrtFormatter {

    fun formatDurationMmSs(durationMs: Long): String {
        val totalSeconds = max(0L, durationMs / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatDurationReadable(durationMs: Long): String {
        val totalSeconds = max(0L, durationMs / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatSrtTimestamp(ms: Long): String {
        val clamped = max(0L, ms)
        val hours = clamped / 3_600_000L
        val minutes = (clamped % 3_600_000L) / 60_000L
        val seconds = (clamped % 60_000L) / 1_000L
        val millis = clamped % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }

    fun buildCues(paragraphs: List<String>, totalDurationMs: Long): List<SrtCue> {
        val cleaned = paragraphs.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return emptyList()

        val effectiveTotalMs = max(totalDurationMs, cleaned.size * 4_500L)
        val weights = cleaned.map { max(12, it.length) }
        val totalWeight = weights.sum().toDouble()

        val cues = mutableListOf<SrtCue>()
        var cursorMs = 0L

        cleaned.forEachIndexed { index, text ->
            val startMs = cursorMs
            val endMs = if (index == cleaned.lastIndex) {
                effectiveTotalMs
            } else {
                val slice = ((weights[index] / totalWeight) * effectiveTotalMs).roundToLong()
                val minEnd = startMs + 2_500L
                val remainingNeeded = (cleaned.lastIndex - index) * 2_500L
                val maxAllowedEnd = max(minEnd, effectiveTotalMs - remainingNeeded)
                (startMs + slice).coerceIn(minEnd, maxAllowedEnd)
            }

            cues += SrtCue(
                index = index + 1,
                startMs = startMs,
                endMs = max(startMs + 1_000L, endMs),
                text = text,
            )
            cursorMs = endMs + 150L
            if (cursorMs >= effectiveTotalMs && index < cleaned.lastIndex) {
                cursorMs = endMs
            }
        }
        return cues
    }

    fun renderSrt(cues: List<SrtCue>): String {
        if (cues.isEmpty()) return ""
        return buildString {
            cues.forEachIndexed { idx, cue ->
                append(cue.index)
                append('\n')
                append(formatSrtTimestamp(cue.startMs))
                append(" --> ")
                append(formatSrtTimestamp(cue.endMs))
                append('\n')
                append(cue.text)
                append('\n')
                if (idx < cues.lastIndex) {
                    append('\n')
                }
            }
        }
    }

    /**
     * Splits an arbitrary script or paragraph list into clean sequential [ContentSegment] chapters.
     * Supports Burmese (`။`) and English sentence/paragraph boundaries as well as fixed target part counts.
     */
    fun splitContentIntoSegments(
        rawText: String,
        targetParts: Int = 0,
        totalDurationMs: Long = 60_000L,
        existingCues: List<SrtCue> = emptyList(),
    ): List<ContentSegment> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        // Break down into atomic clauses/paragraphs first
        val paragraphs = trimmed.split(Regex("""\n\s*\n+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val units = if (paragraphs.size >= 2) {
            paragraphs
        } else {
            trimmed.split(Regex("""(?<=[။.!?])\s+|\n+"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .ifEmpty { listOf(trimmed) }
        }

        val desiredCount = when {
            targetParts > 0 -> targetParts.coerceIn(1, units.size.coerceAtLeast(1))
            units.size <= 6 -> units.size
            else -> 5
        }

        val groupedBlocks: List<String> = if (desiredCount == 1) {
            listOf(units.joinToString("\n\n"))
        } else if (desiredCount >= units.size) {
            units
        } else {
            val chunkSize = ceil(units.size.toDouble() / desiredCount.toDouble()).toInt().coerceAtLeast(1)
            units.chunked(chunkSize).map { it.joinToString("\n") }
        }

        val cues = if (existingCues.size == groupedBlocks.size) {
            existingCues
        } else {
            buildCues(groupedBlocks, totalDurationMs)
        }

        return groupedBlocks.mapIndexed { idx, block ->
            val cue = cues.getOrNull(idx)
            val firstLine = block.lineSequence().firstOrNull().orEmpty().trim()
            val snippet = if (firstLine.length > 34) firstLine.take(34) + "…" else firstLine
            val title = "Part ${idx + 1} • $snippet"
            val words = block.split(Regex("""\s+""")).count { it.isNotBlank() }
            ContentSegment(
                partNumber = idx + 1,
                title = title,
                body = block,
                startMs = cue?.startMs ?: 0L,
                endMs = cue?.endMs ?: 0L,
                wordCount = words,
            )
        }
    }
}
