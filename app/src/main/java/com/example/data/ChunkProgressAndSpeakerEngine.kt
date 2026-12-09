package com.example.data

import com.example.model.ManualTranscriptLine
import com.example.model.ProcessingStage

data class SpeakerContextAnalysis(
    val detectedSpeakers: List<String> = emptyList(),
    val labeledLineCount: Int = 0,
    val badgeSummaryMm: String? = null,
    val promptDirective: String = "",
) {
    val hasSpeakerContext: Boolean
        get() = detectedSpeakers.isNotEmpty()
}

data class ParsedChunkProgressMeta(
    val completedChunks: Int = 0,
    val totalChunks: Int = 0,
    val currentChunkIndex: Int = 0,
)

/**
 * Pure-Kotlin helper extracting speaker/character distinctions from subtitles, transcripts,
 * and character bible notes, plus structured chunk progress parsing across multi-part runs.
 */
object ChunkProgressAndSpeakerEngine {

    private val bracketSpeakerRegex = Regex("""^\s*[\[(]([\p{L}\p{N}_.\-\s]{1,28})[\])]\s*[:\-–]?\s*(.+)$""")
    private val colonSpeakerRegex = Regex("""^\s*([\p{L}][\p{L}\p{N}_.\-\s]{0,24})\s*:\s+(.+)$""")
    private val dashTurnRegex = Regex("""^\s*[-–—]\s+(.+)$""")
    private val nonSpeakerPrefixes = setOf(
        "http", "https", "ftp", "note", "notes", "tip", "title", "caption", "hashtags", "tags", "scene", "part", "cue",
    )

    private val progressFractionRegex = Regex("""(\d+)\s*/\s*(\d+)""")
    private val structuredMetaRegex = Regex("""\[\[CHUNK:(\d+)/(\d+):(\d+)\]\]""")

    fun formatStructuredChunkMarker(
        completedChunks: Int,
        totalChunks: Int,
        currentChunkIndex: Int,
        cleanDetail: String,
    ): String {
        val safeTotal = totalChunks.coerceAtLeast(1)
        val safeCompleted = completedChunks.coerceIn(0, safeTotal)
        val safeCurrent = currentChunkIndex.coerceIn(0, safeTotal - 1)
        return "[[CHUNK:$safeCompleted/$safeTotal:$safeCurrent]] $cleanDetail".trim()
    }

    fun stripStructuredChunkMarker(detail: String?): String? {
        if (detail == null) return null
        return detail.replace(structuredMetaRegex, "").trim().takeIf { it.isNotEmpty() }
    }

    fun parseChunkProgressMeta(
        detail: String?,
        stage: ProcessingStage,
        progress: Float,
    ): ParsedChunkProgressMeta {
        if (!detail.isNullOrBlank()) {
            structuredMetaRegex.find(detail)?.let { m ->
                val completed = m.groupValues[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
                val total = m.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: 1
                val current = m.groupValues[3].toIntOrNull()?.coerceIn(0, total - 1) ?: 0
                return ParsedChunkProgressMeta(
                    completedChunks = completed.coerceIn(0, total),
                    totalChunks = total,
                    currentChunkIndex = current,
                )
            }

            // Fallback match for "Part X/Y" / "Transcribed X/Y" / "Turbo Script X/Y"
            progressFractionRegex.find(detail)?.let { m ->
                val num = m.groupValues[1].toIntOrNull() ?: 0
                val total = m.groupValues[2].toIntOrNull() ?: 0
                if (total >= 1 && num in 0..total) {
                    val isDoneNotice = detail.contains("Transcribed", ignoreCase = true) ||
                        detail.contains("Turbo Script", ignoreCase = true) ||
                        detail.contains("ရပြီ") ||
                        detail.contains("aligned", ignoreCase = true)
                    val completed = if (isDoneNotice) num else (num - 1).coerceAtLeast(0)
                    val current = if (isDoneNotice) num.coerceAtMost(total - 1) else (num - 1).coerceIn(0, total - 1)
                    return ParsedChunkProgressMeta(
                        completedChunks = completed.coerceIn(0, total),
                        totalChunks = total,
                        currentChunkIndex = current,
                    )
                }
            }
        }

        return when (stage) {
            ProcessingStage.BUILDING_SUBTITLES -> {
                if (progress >= 0.99f) {
                    ParsedChunkProgressMeta(completedChunks = 1, totalChunks = 1, currentChunkIndex = 0)
                } else {
                    ParsedChunkProgressMeta(completedChunks = 0, totalChunks = 1, currentChunkIndex = 0)
                }
            }
            else -> ParsedChunkProgressMeta(completedChunks = 0, totalChunks = 1, currentChunkIndex = 0)
        }
    }

    /**
     * Separates optional speaker/character tag from a transcript line without altering timestamps.
     */
    fun extractSpeakerLabelAndText(rawLine: String): Pair<String?, String> {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) return null to ""

        bracketSpeakerRegex.matchEntire(trimmed)?.let { match ->
            val candidate = match.groupValues[1].trim()
            val body = match.groupValues[2].trim()
            if (isValidSpeakerName(candidate) && body.isNotEmpty()) {
                return candidate to body
            }
        }

        colonSpeakerRegex.matchEntire(trimmed)?.let { match ->
            val candidate = match.groupValues[1].trim()
            val body = match.groupValues[2].trim()
            if (isValidSpeakerName(candidate) && body.isNotEmpty()) {
                return candidate to body
            }
        }

        dashTurnRegex.matchEntire(trimmed)?.let { match ->
            val body = match.groupValues[1].trim()
            if (body.isNotEmpty()) {
                return "Dialogue" to body
            }
        }

        return null to trimmed
    }

    fun analyzeSpeakerContextFromLines(
        lines: List<ManualTranscriptLine>,
        characterBibleNotes: String = "",
    ): SpeakerContextAnalysis {
        val rawTexts = lines.map { line ->
            if (!line.speakerLabel.isNullOrBlank()) {
                "${line.speakerLabel}: ${line.text}"
            } else {
                line.text
            }
        }
        return analyzeSpeakerContext(rawTexts = rawTexts, characterBibleNotes = characterBibleNotes)
    }

    fun analyzeSpeakerContext(
        rawTexts: List<String>,
        characterBibleNotes: String = "",
    ): SpeakerContextAnalysis {
        val speakers = LinkedHashSet<String>()
        var labeledCount = 0

        rawTexts.forEach { raw ->
            raw.lineSequence().forEach { line ->
                val (label, _) = extractSpeakerLabelAndText(line)
                if (!label.isNullOrBlank()) {
                    speakers += label
                    labeledCount++
                }
            }
        }

        // Also parse character bible notes (e.g. "Min Min = Hero, Nilar = Detective")
        characterBibleNotes
            .split(Regex("""[,;\n]+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { entry ->
                val name = entry.substringBefore('=').substringBefore(':').trim()
                if (name.length in 2..28 && !name.all { it.isDigit() }) {
                    speakers += name
                }
            }

        val list = speakers.toList().take(8)
        if (list.isEmpty()) {
            return SpeakerContextAnalysis()
        }

        val previewNames = list.take(3).joinToString(", ") + if (list.size > 3) " +" + (list.size - 3) else ""
        val badgeSummaryMm = "${list.size} ဦး ($previewNames)"
        val promptDirective = buildString {
            append("SPEAKER / CHARACTER CONTEXT DETECTED (${list.size}): ${list.joinToString(", ")}.\n")
            if (characterBibleNotes.isNotBlank()) {
                append("Character Reference Notes: ${characterBibleNotes.trim().take(300)}\n")
            }
            append(
                "Keep every speaker/character distinct and consistent — do not confuse dialogue turns or swap character roles across lines."
            )
        }

        return SpeakerContextAnalysis(
            detectedSpeakers = list,
            labeledLineCount = labeledCount,
            badgeSummaryMm = badgeSummaryMm,
            promptDirective = promptDirective,
        )
    }

    private fun isValidSpeakerName(candidate: String): Boolean {
        if (candidate.length !in 2..28) return false
        val lower = candidate.lowercase()
        if (lower in nonSpeakerPrefixes) return false
        // Reject pure numbers or clock digits (e.g., 01:20)
        if (candidate.all { it.isDigit() || it == ':' || it == '.' || it == '-' }) return false
        // Reject too many words (> 3 words is usually a sentence before a colon)
        val wordCount = candidate.split(Regex("""\s+""")).count { it.isNotBlank() }
        return wordCount in 1..3
    }
}
