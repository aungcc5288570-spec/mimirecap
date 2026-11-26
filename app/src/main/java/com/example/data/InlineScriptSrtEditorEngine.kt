package com.example.data

import com.example.model.RecapResult
import com.example.model.SrtCue
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Pure Kotlin state-transformation engine for inline editing of recap script paragraphs
 * and synchronized SubRip (.srt) cue timings.
 */
object InlineScriptSrtEditorEngine {

    const val MIN_CUE_DURATION_MS: Long = 500L
    const val DEFAULT_GAP_MS: Long = 150L
    const val DEFAULT_INSERT_DURATION_MS: Long = 4_000L

    /**
     * Guarantees a 1:1 list of indexed [SrtCue]s matching [RecapResult.paragraphs].
     */
    fun ensureAlignedCues(result: RecapResult): List<SrtCue> {
        if (result.paragraphs.isEmpty() && result.srtCues.isEmpty()) return emptyList()
        if (result.srtCues.size == result.paragraphs.size) {
            return reindexCues(result.srtCues.mapIndexed { idx, cue ->
                cue.copy(
                    index = idx + 1,
                    text = result.paragraphs[idx],
                    startMs = max(0L, cue.startMs),
                    endMs = max(max(0L, cue.startMs) + MIN_CUE_DURATION_MS, cue.endMs),
                )
            })
        }
        val sourceParagraphs = result.paragraphs.ifEmpty { result.srtCues.map { it.text } }
        return SrtFormatter.buildCues(sourceParagraphs, result.durationMs)
    }

    /**
     * Updates the text of cue/paragraph at zero-based [index] and rebuilds [RecapResult.srtContent].
     */
    fun updateCueText(result: RecapResult, index: Int, newText: String): RecapResult {
        val cues = ensureAlignedCues(result).toMutableList()
        if (index !in cues.indices) return result
        cues[index] = cues[index].copy(text = newText)
        return buildUpdatedResult(result, cues)
    }

    /**
     * Nudges cue boundaries by [deltaStartMs] and [deltaEndMs] while maintaining
     * monotonic non-overlapping cue ordering and at least [MIN_CUE_DURATION_MS].
     * When [deltaEndMs] pushes a cue past the start of following cues, subsequent
     * cues shift forward smoothly to preserve pacing and non-overlap.
     */
    fun adjustCueTiming(
        result: RecapResult,
        index: Int,
        deltaStartMs: Long,
        deltaEndMs: Long,
        preventOverlap: Boolean = true,
    ): RecapResult {
        val cues = ensureAlignedCues(result).toMutableList()
        if (index !in cues.indices) return result

        val current = cues[index]
        val prevEnd = if (preventOverlap && index > 0) cues[index - 1].endMs else 0L

        var newStart = max(prevEnd, current.startMs + deltaStartMs)
        var newEnd = current.endMs + deltaEndMs

        if (deltaStartMs != 0L && deltaEndMs == 0L) {
            // Adjusting start only: clamp against end - MIN_CUE_DURATION_MS
            val maxAllowedStart = max(prevEnd, current.endMs - MIN_CUE_DURATION_MS)
            newStart = newStart.coerceIn(prevEnd, maxAllowedStart)
            newEnd = max(newStart + MIN_CUE_DURATION_MS, current.endMs)
        } else {
            newEnd = max(newStart + MIN_CUE_DURATION_MS, newEnd)
        }

        cues[index] = current.copy(startMs = newStart, endMs = newEnd)

        if (preventOverlap && deltaEndMs > 0L) {
            cascadePushFollowingCues(cues, fromIndex = index)
        }

        return buildUpdatedResult(result, cues)
    }

    /**
     * Explicitly sets [startMs] and [endMs] for cue at zero-based [index], clamping against
     * previous cue boundaries and shifting overlapping following cues if needed.
     */
    fun setCueExactTiming(
        result: RecapResult,
        index: Int,
        startMs: Long,
        endMs: Long,
    ): RecapResult {
        val cues = ensureAlignedCues(result).toMutableList()
        if (index !in cues.indices) return result

        val prevEnd = if (index > 0) cues[index - 1].endMs else 0L
        val safeStart = max(prevEnd, max(0L, startMs))
        val safeEnd = max(safeStart + MIN_CUE_DURATION_MS, endMs)

        cues[index] = cues[index].copy(startMs = safeStart, endMs = safeEnd)
        cascadePushFollowingCues(cues, fromIndex = index)

        return buildUpdatedResult(result, cues)
    }

    /**
     * Shifts every cue timestamp globally by [offsetMs], clamping cleanly at 00:00.0
     * while preserving internal spacing between cues.
     */
    fun shiftAllCues(result: RecapResult, offsetMs: Long): RecapResult {
        val cues = ensureAlignedCues(result)
        if (cues.isEmpty() || offsetMs == 0L) return result

        val minStart = cues.minOf { it.startMs }
        val effectiveOffset = if (offsetMs < 0L) {
            max(offsetMs, -minStart)
        } else {
            offsetMs
        }
        if (effectiveOffset == 0L) return result

        val shifted = cues.map { cue ->
            val start = max(0L, cue.startMs + effectiveOffset)
            val end = max(start + MIN_CUE_DURATION_MS, cue.endMs + effectiveOffset)
            cue.copy(startMs = start, endMs = end)
        }
        return buildUpdatedResult(result, shifted)
    }

    /**
     * Inserts a new editable cue immediately after [afterIndex], cascading later cues
     * forward so timelines remain non-overlapping.
     */
    fun insertCueAfter(
        result: RecapResult,
        afterIndex: Int,
        defaultText: String = "",
    ): RecapResult {
        val cues = ensureAlignedCues(result).toMutableList()
        if (cues.isEmpty()) {
            val single = listOf(
                SrtCue(
                    index = 1,
                    startMs = 0L,
                    endMs = DEFAULT_INSERT_DURATION_MS,
                    text = defaultText,
                )
            )
            return buildUpdatedResult(result, single)
        }
        val insertPos = (afterIndex + 1).coerceIn(0, cues.size)
        val anchorEnd = if (insertPos > 0) cues[insertPos - 1].endMs else 0L
        val newStart = anchorEnd + DEFAULT_GAP_MS
        val newEnd = newStart + DEFAULT_INSERT_DURATION_MS

        cues.add(
            insertPos,
            SrtCue(
                index = insertPos + 1,
                startMs = newStart,
                endMs = newEnd,
                text = defaultText,
            ),
        )
        cascadePushFollowingCues(cues, fromIndex = insertPos)
        return buildUpdatedResult(result, cues)
    }

    /**
     * Deletes the cue at [index] unless it is the only remaining cue.
     */
    fun deleteCueAt(result: RecapResult, index: Int): RecapResult {
        val cues = ensureAlignedCues(result).toMutableList()
        if (cues.size <= 1 || index !in cues.indices) return result
        cues.removeAt(index)
        return buildUpdatedResult(result, cues)
    }

    /**
     * Splits cue at [index] into two sequential cues at its temporal midpoint,
     * splitting text near a sentence or whitespace midpoint when possible.
     */
    fun splitCueAtMidpoint(result: RecapResult, index: Int): RecapResult {
        val cues = ensureAlignedCues(result).toMutableList()
        if (index !in cues.indices) return result

        val target = cues[index]
        val duration = target.endMs - target.startMs
        if (duration < MIN_CUE_DURATION_MS * 2L + DEFAULT_GAP_MS) {
            return result
        }

        val midMs = target.startMs + duration / 2L
        val gapHalf = DEFAULT_GAP_MS / 2L
        val firstEnd = max(target.startMs + MIN_CUE_DURATION_MS, midMs - gapHalf)
        val secondStart = firstEnd + DEFAULT_GAP_MS
        val secondEnd = max(secondStart + MIN_CUE_DURATION_MS, target.endMs)

        val (firstText, secondText) = splitTextNearMidpoint(target.text)

        cues[index] = target.copy(
            endMs = firstEnd,
            text = firstText,
        )
        cues.add(
            index + 1,
            SrtCue(
                index = index + 2,
                startMs = secondStart,
                endMs = secondEnd,
                text = secondText,
            ),
        )
        cascadePushFollowingCues(cues, fromIndex = index + 1)
        return buildUpdatedResult(result, cues)
    }

    /**
     * Formats milliseconds for compact editor chips: `MM:SS.d` under 1 hour, `HH:MM:SS.d` >= 1 hour.
     */
    fun formatEditableTimestamp(ms: Long): String {
        val clamped = max(0L, ms)
        val hours = clamped / 3_600_000L
        val minutes = (clamped % 3_600_000L) / 60_000L
        val seconds = (clamped % 60_000L) / 1_000L
        val tenths = (clamped % 1_000L) / 100L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d.%d", hours, minutes, seconds, tenths)
        } else {
            String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
        }
    }

    /**
     * Parses user-entered timestamps in any common format:
     * - `MM:SS`, `MM:SS.d`, `MM:SS.mmm`, `MM:SS,mmm`
     * - `HH:MM:SS`, `HH:MM:SS.mmm`, `HH:MM:SS,mmm`
     * - Plain seconds (`12`, `12.5`, `12.5s`)
     * Returns `null` if invalid or negative.
     */
    fun parseFlexibleTimestampMs(raw: String): Long? {
        val cleaned = raw.trim().removeSuffix("s").removeSuffix("S").trim()
        if (cleaned.isEmpty() || cleaned.startsWith("-")) return null

        val colonParts = cleaned.split(":")
        return when (colonParts.size) {
            1 -> {
                val normalized = cleaned.replace(',', '.')
                val sec = normalized.toDoubleOrNull() ?: return null
                if (sec < 0.0) return null
                (sec * 1000.0).roundToLong()
            }
            2 -> {
                val mins = colonParts[0].toLongOrNull() ?: return null
                val secs = colonParts[1].replace(',', '.').toDoubleOrNull() ?: return null
                if (mins < 0L || secs < 0.0 || secs >= 60.0) return null
                (mins * 60_000L) + (secs * 1000.0).roundToLong()
            }
            3 -> {
                val hrs = colonParts[0].toLongOrNull() ?: return null
                val mins = colonParts[1].toLongOrNull() ?: return null
                val secs = colonParts[2].replace(',', '.').toDoubleOrNull() ?: return null
                if (hrs < 0L || mins < 0L || mins >= 60L || secs < 0.0 || secs >= 60.0) return null
                (hrs * 3_600_000L) + (mins * 60_000L) + (secs * 1000.0).roundToLong()
            }
            else -> null
        }
    }

    private fun cascadePushFollowingCues(cues: MutableList<SrtCue>, fromIndex: Int) {
        for (i in (fromIndex + 1) until cues.size) {
            val prev = cues[i - 1]
            val next = cues[i]
            val minNextStart = prev.endMs + DEFAULT_GAP_MS
            if (next.startMs < minNextStart) {
                val shift = minNextStart - next.startMs
                cues[i] = next.copy(
                    startMs = next.startMs + shift,
                    endMs = max(next.startMs + shift + MIN_CUE_DURATION_MS, next.endMs + shift),
                )
            } else {
                break
            }
        }
    }

    private fun reindexCues(cues: List<SrtCue>): List<SrtCue> =
        cues.mapIndexed { idx, cue -> cue.copy(index = idx + 1) }

    private fun buildUpdatedResult(base: RecapResult, rawCues: List<SrtCue>): RecapResult {
        val normalized = reindexCues(rawCues)
        val paragraphs = normalized.map { it.text }
        val maxEnd = normalized.maxOfOrNull { it.endMs } ?: base.durationMs
        return base.copy(
            durationMs = max(base.durationMs, maxEnd),
            paragraphs = paragraphs,
            srtCues = normalized,
            srtContent = SrtFormatter.renderSrt(normalized),
        )
    }

    private fun splitTextNearMidpoint(text: String): Pair<String, String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return "" to ""
        val mid = trimmed.length / 2
        // Prefer sentence break or whitespace near midpoint
        val breakChars = charArrayOf('။', '.', '!', '?', ' ', '\n')
        var bestIdx = -1
        var bestDist = Int.MAX_VALUE
        for (i in 1 until trimmed.length - 1) {
            if (trimmed[i] in breakChars) {
                val dist = kotlin.math.abs(i - mid)
                if (dist < bestDist) {
                    bestDist = dist
                    bestIdx = i
                }
            }
        }
        return if (bestIdx > 0 && bestDist <= (trimmed.length / 3).coerceAtLeast(10)) {
            val splitAt = if (trimmed[bestIdx] == ' ' || trimmed[bestIdx] == '\n') bestIdx else bestIdx + 1
            val left = trimmed.substring(0, splitAt).trim()
            val right = trimmed.substring(splitAt).trim()
            if (left.isNotEmpty() && right.isNotEmpty()) {
                left to right
            } else {
                trimmed to ""
            }
        } else {
            val words = trimmed.split(Regex("""\s+""")).filter { it.isNotEmpty() }
            if (words.size >= 2) {
                val half = words.size / 2
                words.take(half).joinToString(" ") to words.drop(half).joinToString(" ")
            } else {
                trimmed to ""
            }
        }
    }
}
