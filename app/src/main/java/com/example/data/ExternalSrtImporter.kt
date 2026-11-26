package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.ImportedSrtDocument
import com.example.model.SrtCue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Parses external `.srt` and `.vtt` subtitle files from Android Storage (SAF) or raw text
 * into validated [ImportedSrtDocument] objects ready for the Inline Editor, TTS, or AI Translation.
 */
object ExternalSrtImporter {

    private val TIME_RANGE_REGEX = Regex(
        """^\s*((?:\d{1,2}:)?\d{1,2}:\d{2}(?:[,.]\d{1,3})?)\s*-->\s*((?:\d{1,2}:)?\d{1,2}:\d{2}(?:[,.]\d{1,3})?)(?:\s+.*)?$"""
    )
    private val HTML_TAG_REGEX = Regex("""</?(?:i|b|u|s|font|c|v|ruby|rt)[^>]*>""", RegexOption.IGNORE_CASE)
    private val ASS_OVERRIDE_REGEX = Regex("""\{\\[^}]+\}""")

    suspend fun readFromUri(context: Context, uri: Uri): ImportedSrtDocument =
        withContext(Dispatchers.IO) {
            val fileName = queryDisplayName(context, uri) ?: "imported_subtitles.srt"
            val rawContent = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalStateException("Could not open selected subtitle file.")
            parseSubtitleFile(rawContent = rawContent, fileName = fileName)
        }

    fun parseSubtitleFile(
        rawContent: String,
        fileName: String = "imported.srt",
    ): ImportedSrtDocument {
        val normalized = rawContent
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()

        require(normalized.isNotEmpty()) {
            "Subtitle file is empty."
        }

        val blocks = normalized.split(Regex("""\n\s*\n+"""))
        val rawCues = mutableListOf<SrtCue>()

        for (block in blocks) {
            val lines = block.lines()
                .map { it.trimEnd() }
                .dropWhile { it.isBlank() }
                .dropLastWhile { it.isBlank() }
            if (lines.isEmpty()) continue

            val firstUpper = lines.first().trim().uppercase()
            if (firstUpper.startsWith("WEBVTT") ||
                firstUpper.startsWith("NOTE") ||
                firstUpper.startsWith("STYLE") ||
                firstUpper.startsWith("REGION")
            ) {
                continue
            }

            val arrowIndex = lines.indexOfFirst { TIME_RANGE_REGEX.matches(it) }
            if (arrowIndex < 0) continue

            val match = TIME_RANGE_REGEX.matchEntire(lines[arrowIndex]) ?: continue
            val startMs = parseTimestampToMs(match.groupValues[1]) ?: continue
            val parsedEndMs = parseTimestampToMs(match.groupValues[2]) ?: continue
            val endMs = maxOf(startMs + 400L, parsedEndMs)

            val rawBodyLines = lines.drop(arrowIndex + 1)
                .map { sanitizeSubtitleLine(it) }
                .filter { it.isNotEmpty() }
            if (rawBodyLines.isEmpty()) continue

            val text = rawBodyLines.joinToString("\n")
            rawCues += SrtCue(
                index = rawCues.size + 1,
                startMs = startMs,
                endMs = endMs,
                text = text,
            )
        }

        require(rawCues.isNotEmpty()) {
            "No valid .srt or .vtt subtitle cues found in $fileName."
        }

        val sortedCues = rawCues
            .sortedBy { it.startMs }
            .mapIndexed { idx, cue -> cue.copy(index = idx + 1) }

        val cleanTitle = fileName
            .substringAfterLast('/')
            .replace(Regex("""\.(srt|vtt|txt)$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifEmpty { "Imported Subtitles" }

        val plainScript = sortedCues.joinToString("\n\n") { it.text }
        val renderedSrt = SrtFormatter.renderSrt(sortedCues)
        val totalDurationMs = sortedCues.maxOfOrNull { it.endMs } ?: 0L

        return ImportedSrtDocument(
            fileName = fileName,
            sourceTitle = cleanTitle,
            cues = sortedCues,
            plainScript = plainScript,
            rawSrtContent = renderedSrt,
            totalDurationMs = totalDurationMs,
        )
    }

    internal fun parseTimestampToMs(raw: String): Long? {
        val cleaned = raw.trim().replace(',', '.')
        val parts = cleaned.split(':')
        return when (parts.size) {
            3 -> {
                val hours = parts[0].toLongOrNull() ?: return null
                val mins = parts[1].toLongOrNull() ?: return null
                val secMillis = parseSecondsAndMillis(parts[2]) ?: return null
                (hours * 3_600_000L) + (mins * 60_000L) + secMillis
            }
            2 -> {
                val mins = parts[0].toLongOrNull() ?: return null
                val secMillis = parseSecondsAndMillis(parts[1]) ?: return null
                (mins * 60_000L) + secMillis
            }
            else -> null
        }
    }

    private fun parseSecondsAndMillis(secPart: String): Long? {
        val split = secPart.split('.')
        val secs = split.getOrNull(0)?.toLongOrNull() ?: return null
        val msStr = split.getOrNull(1)
        val millis = when {
            msStr.isNullOrEmpty() -> 0L
            msStr.length == 1 -> (msStr.toLongOrNull() ?: return null) * 100L
            msStr.length == 2 -> (msStr.toLongOrNull() ?: return null) * 10L
            else -> msStr.take(3).toLongOrNull() ?: return null
        }
        return (secs * 1_000L) + millis
    }

    private fun sanitizeSubtitleLine(line: String): String {
        return line
            .replace(ASS_OVERRIDE_REGEX, "")
            .replace(HTML_TAG_REGEX, "")
            .trim()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
