package com.example.data

import com.example.model.AutoSocialKit
import com.example.model.DashboardTool
import com.example.model.ManualGeminiParsedResult
import com.example.model.ManualGeminiValidationStatus
import com.example.model.ManualTranscriptLine
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.ScriptNarrativeTone
import com.example.model.SocialPlatformPreset
import com.example.model.SrtCue
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

/**
 * Pure Kotlin engine for the "Gemini ဖြင့် ဘာသာပြန်ပါ" (Manual Copy -> Paste Result ->
 * Line Check -> Continue) workflow:
 * 1. Builds clean numbered/timestamped transcript lines from .srt cues, URL captions, or raw text.
 * 2. Generates the external Gemini copy payload with clear line-for-line & optional JSON instructions.
 * 3. Parses pasted plain text, numbered lines, .srt, or JSON (`title`, `caption`, `hashtags`, `lines`).
 * 4. Validates 1:1 line count parity against source transcript lines.
 * 5. Converts verified output into time-aligned [SrtCue]s and optional [AutoSocialKit] metadata.
 */
object ManualGeminiTranslateEngine {

    const val GEMINI_WEB_URL = "https://gemini.google.com/"

    private val linePrefixNumberRegex = Regex("""^\s*(?:\[(\d{1,5})\]|(\d{1,5})\s*[.):\]\-–])\s*""")
    private val leadingBracketTimestampRegex = Regex(
        """^\s*\[\s*((?:\d{1,2}:)?\d{1,2}:\d{2}(?:[.,]\d{1,3})?)(?:\s*(?:-|–|—|-->)\s*((?:\d{1,2}:)?\d{1,2}:\d{2}(?:[.,]\d{1,3})?))?\s*\]\s*[-–:]?\s*"""
    )
    private val leadingBareTimestampRegex = Regex(
        """^\s*((?:\d{1,2}:)?\d{1,2}:\d{2}(?:[.,]\d{1,3})?)\s*(?:(?:-|–|—|-->)\s*((?:\d{1,2}:)?\d{1,2}:\d{2}(?:[.,]\d{1,3})?))?\s+"""
    )
    private val bulletPrefixRegex = Regex("""^\s*[-•*]\s+""")
    private val hashtagRegex = Regex("""#[\p{L}\p{N}_]+""")

    fun fromCues(cues: List<SrtCue>): List<ManualTranscriptLine> {
        return cues
            .map { it.copy(text = it.text.replace('\n', ' ').trim()) }
            .filter { it.text.isNotEmpty() }
            .mapIndexed { idx, cue ->
                val startLabel = formatCompactMs(cue.startMs)
                val endLabel = formatCompactMs(cue.endMs)
                ManualTranscriptLine(
                    lineNumber = idx + 1,
                    startMs = cue.startMs,
                    endMs = cue.endMs,
                    timestampLabel = "$startLabel - $endLabel",
                    text = cue.text,
                )
            }
    }

    fun parseSourceTranscript(
        rawText: String,
        existingCues: List<SrtCue> = emptyList(),
        estimatedDurationMs: Long = 60_000L,
    ): List<ManualTranscriptLine> {
        if (existingCues.isNotEmpty()) {
            return fromCues(existingCues)
        }
        val trimmed = rawText.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) return emptyList()

        // Try SRT/VTT first when timestamps with arrows exist
        if (trimmed.contains("-->")) {
            val parsedSrt = runCatching {
                ExternalSrtImporter.parseSubtitleFile(trimmed, "transcript.srt")
            }.getOrNull()
            if (parsedSrt != null && parsedSrt.cues.isNotEmpty()) {
                return fromCues(parsedSrt.cues)
            }
        }

        val nonEmptyLines = trimmed
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        if (nonEmptyLines.isEmpty()) return emptyList()

        val rawItems: List<String> = if (nonEmptyLines.size >= 2) {
            nonEmptyLines
        } else {
            val single = nonEmptyLines.first()
            if (single.length > 180) {
                splitIntoTranscriptSentences(single)
            } else {
                listOf(single)
            }
        }

        val hasAnyParsedTimestamp = rawItems.any { line ->
            val afterNum = line.replaceFirst(linePrefixNumberRegex, "")
            leadingBracketTimestampRegex.containsMatchIn(afterNum) ||
                leadingBareTimestampRegex.containsMatchIn(afterNum)
        }

        val parsedLines = mutableListOf<ManualTranscriptLine>()
        val safeTotalMs = max(estimatedDurationMs, rawItems.size * 3_500L)

        rawItems.forEachIndexed { idx, raw ->
            var body = raw.replaceFirst(linePrefixNumberRegex, "").trim()
            var startMs: Long? = null
            var endMs: Long? = null
            var tsLabel: String? = null

            val bracketMatch = leadingBracketTimestampRegex.find(body)
            if (bracketMatch != null) {
                val startStr = bracketMatch.groupValues[1]
                val endStr = bracketMatch.groupValues[2]
                startMs = ExternalSrtImporter.parseTimestampToMs(startStr)
                endMs = if (endStr.isNotBlank()) ExternalSrtImporter.parseTimestampToMs(endStr) else null
                tsLabel = if (endStr.isNotBlank()) "$startStr - $endStr" else startStr
                body = body.removeRange(bracketMatch.range).trim()
            } else {
                val bareMatch = leadingBareTimestampRegex.find(body)
                if (bareMatch != null) {
                    val startStr = bareMatch.groupValues[1]
                    val endStr = bareMatch.groupValues[2]
                    startMs = ExternalSrtImporter.parseTimestampToMs(startStr)
                    endMs = if (endStr.isNotBlank()) ExternalSrtImporter.parseTimestampToMs(endStr) else null
                    tsLabel = if (endStr.isNotBlank()) "$startStr - $endStr" else startStr
                    body = body.removeRange(bareMatch.range).trim()
                }
            }

            if (hasAnyParsedTimestamp && startMs != null && endMs == null) {
                endMs = startMs + 3_500L
            }

            val cleanBody = body.ifBlank { raw }
            parsedLines += ManualTranscriptLine(
                lineNumber = parsedLines.size + 1,
                startMs = startMs,
                endMs = endMs,
                timestampLabel = tsLabel,
                text = cleanBody,
            )
        }

        if (!hasAnyParsedTimestamp) {
            // Keep timestamps null unless explicitly present; cue timing will be auto-generated smoothly at Continue.
            return parsedLines
        }

        // Fill any gaps in start/end proportionally if some lines lacked explicit end
        return parsedLines.mapIndexed { idx, line ->
            val nextStart = parsedLines.getOrNull(idx + 1)?.startMs
            val resolvedStart = line.startMs ?: ((safeTotalMs * idx) / max(1, parsedLines.size))
            val resolvedEnd = line.endMs
                ?: nextStart?.let { max(resolvedStart + 800L, it - 120L) }
                ?: (resolvedStart + 3_500L)
            line.copy(
                startMs = resolvedStart,
                endMs = max(resolvedStart + 600L, resolvedEnd),
                timestampLabel = line.timestampLabel ?: "${formatCompactMs(resolvedStart)} - ${formatCompactMs(resolvedEnd)}",
            )
        }
    }

    fun buildTimedTranscriptFromWindowTexts(
        windowTexts: List<Pair<Pair<Long, Long>, String>>,
    ): List<ManualTranscriptLine> {
        val out = mutableListOf<ManualTranscriptLine>()
        for ((bounds, rawWindowText) in windowTexts) {
            val cleaned = rawWindowText.trim()
            if (cleaned.isEmpty()) continue
            val sentences = splitIntoTranscriptSentences(cleaned)
            val startMs = bounds.first
            val endMs = max(startMs + 2_000L, bounds.second)
            val cues = SrtFormatter.buildCues(sentences, endMs - startMs)
            cues.forEach { local ->
                val absStart = startMs + local.startMs
                val absEnd = max(absStart + 800L, minOf(endMs, startMs + local.endMs))
                out += ManualTranscriptLine(
                    lineNumber = out.size + 1,
                    startMs = absStart,
                    endMs = absEnd,
                    timestampLabel = "${formatCompactMs(absStart)} - ${formatCompactMs(absEnd)}",
                    text = local.text,
                )
            }
        }
        return out
    }

    fun buildCopyPromptPayload(
        sourceLines: List<ManualTranscriptLine>,
        sourceTitle: String,
        targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
        toolUsed: DashboardTool = DashboardTool.RECAP,
        narrativeTone: ScriptNarrativeTone = ScriptNarrativeTone.VIRAL_SUSPENSE,
    ): String {
        val lineCount = sourceLines.size
        val hasTimestamps = sourceLines.any { it.hasTimestamp }
        val langLabel = targetLanguage.promptName
        val modeDesc = when (toolUsed) {
            DashboardTool.RECAP,
            DashboardTool.ORIGINAL_TO_RECAP,
            DashboardTool.RECAP_TO_RECAP -> "natural storytelling spoken-style ${targetLanguage.promptName} movie recap"
            DashboardTool.DUBBING -> "natural lip-sync friendly spoken ${targetLanguage.promptName} dubbing lines"
            DashboardTool.SUBTITLES,
            DashboardTool.SRT -> "clear concise ${targetLanguage.promptName} subtitle lines"
            else -> "natural spoken-style $langLabel recap/translation"
        }

        return buildString {
            append("You are an expert ${targetLanguage.promptName} translator and storytelling recap writer (${narrativeTone.shortLabel} tone).\n")
            if (sourceTitle.isNotBlank()) {
                append("Source Title: \"$sourceTitle\"\n")
            }
            append("Task: Translate and adapt EVERY single line below into a $modeDesc.\n")
            append("STRICT RULES:\n")
            append("1) Keep the EXACT line count: you MUST output $lineCount translated lines (Line 1 to Line $lineCount) in the same order — do NOT merge, skip, or add lines.\n")
            if (hasTimestamps) {
                append("2) Preserve meaning anchored to each line's timestamp/line number.\n")
                append("3) Output clean JSON ONLY (preferred) using this schema:\n")
            } else {
                append("2) Output clean JSON ONLY (preferred) using this schema:\n")
            }
            append("{\n")
            append("  \"title\": \"Catchy ${targetLanguage.promptName} video/thumbnail title\",\n")
            append("  \"caption\": \"Short engaging 1-2 sentence social post caption\",\n")
            append("  \"hashtags\": [\"#MiniRecap\", \"#MovieRecap\", \"#Recap\"],\n")
            append("  \"lines\": [\n")
            append("    \"1. translated line 1\",\n")
            append("    \"2. translated line 2\"\n")
            append("    /* ... ALL $lineCount lines from 1 to $lineCount ... */\n")
            append("  ]\n")
            append("}\n")
            append("(Alternative: if not using JSON, output exact $lineCount numbered lines `1. ...` to `$lineCount. ...` matching every line 1-to-1.)\n\n")
            append("TRANSCRIPT ($lineCount lines):\n")
            sourceLines.forEach { line ->
                if (!line.timestampLabel.isNullOrBlank()) {
                    append("${line.lineNumber}. [${line.timestampLabel}] ${line.text}\n")
                } else {
                    append("${line.lineNumber}. ${line.text}\n")
                }
            }
        }.trimEnd()
    }

    fun parseAndValidatePastedResult(
        rawPastedText: String,
        sourceLines: List<ManualTranscriptLine>,
    ): ManualGeminiParsedResult {
        val expectedCount = sourceLines.size
        val trimmed = rawPastedText.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) {
            return ManualGeminiParsedResult(
                validationStatus = ManualGeminiValidationStatus.EMPTY,
                expectedLineCount = expectedCount,
                actualLineCount = 0,
            )
        }

        val unfenced = stripCodeFences(trimmed)
        val jsonBlock = extractBalancedJsonObject(unfenced)

        var extractedTitle: String? = null
        var extractedCaption: String? = null
        var extractedHashtags: List<String> = emptyList()
        var jsonLines: List<String> = emptyList()
        var isJsonDetected = false

        if (jsonBlock != null) {
            val jsonParsed = parseJsonFieldsSafely(jsonBlock)
            isJsonDetected = jsonParsed.validJson
            extractedTitle = jsonParsed.title
            extractedCaption = jsonParsed.caption
            extractedHashtags = jsonParsed.hashtags
            jsonLines = jsonParsed.lines
        }

        // If JSON had metadata only (no "lines" array inside), parse remaining text outside the JSON block
        val remainingTextOutsideJson = if (jsonBlock != null) {
            unfenced.replace(jsonBlock, "").trim()
        } else {
            unfenced
        }

        val resolvedLines: List<String> = when {
            jsonLines.isNotEmpty() -> jsonLines
            remainingTextOutsideJson.isNotBlank() -> {
                val inlineMeta = extractPlainTextMetadataAndLines(remainingTextOutsideJson)
                if (extractedTitle.isNullOrBlank()) extractedTitle = inlineMeta.title
                if (extractedCaption.isNullOrBlank()) extractedCaption = inlineMeta.caption
                if (extractedHashtags.isEmpty()) extractedHashtags = inlineMeta.hashtags
                inlineMeta.lines
            }
            !isJsonDetected -> {
                val inlineMeta = extractPlainTextMetadataAndLines(unfenced)
                if (extractedTitle.isNullOrBlank()) extractedTitle = inlineMeta.title
                if (extractedCaption.isNullOrBlank()) extractedCaption = inlineMeta.caption
                if (extractedHashtags.isEmpty()) extractedHashtags = inlineMeta.hashtags
                inlineMeta.lines
            }
            else -> emptyList()
        }

        // Also salvage any #hashtags from caption if hashtags list was empty
        if (extractedHashtags.isEmpty() && !extractedCaption.isNullOrBlank()) {
            extractedHashtags = hashtagRegex.findAll(extractedCaption).map { it.value }.distinct().toList()
        }

        val cleanedLines = resolvedLines
            .map { cleanTranslatedLine(it) }
            .filter { it.isNotEmpty() }

        val actualCount = cleanedLines.size
        val status = when {
            actualCount == 0 -> ManualGeminiValidationStatus.EMPTY
            expectedCount > 0 && actualCount == expectedCount -> ManualGeminiValidationStatus.EXACT_MATCH
            expectedCount == 0 && actualCount > 0 -> ManualGeminiValidationStatus.EXACT_MATCH
            else -> ManualGeminiValidationStatus.MISMATCH
        }

        return ManualGeminiParsedResult(
            translatedLines = cleanedLines,
            extractedTitle = extractedTitle?.takeIf { it.isNotBlank() },
            extractedCaption = extractedCaption?.takeIf { it.isNotBlank() },
            extractedHashtags = extractedHashtags,
            isJsonDetected = isJsonDetected,
            validationStatus = status,
            expectedLineCount = expectedCount,
            actualLineCount = actualCount,
        )
    }

    fun buildCuesFromVerifiedTranslation(
        sourceLines: List<ManualTranscriptLine>,
        translatedLines: List<String>,
        fallbackDurationMs: Long,
    ): List<SrtCue> {
        val cleaned = translatedLines.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return emptyList()

        val hasTimedSource = sourceLines.size == cleaned.size &&
            sourceLines.all { it.startMs != null && it.endMs != null }

        if (hasTimedSource) {
            return cleaned.mapIndexed { idx, text ->
                val src = sourceLines[idx]
                val s = max(0L, src.startMs ?: 0L)
                val e = max(s + 800L, src.endMs ?: (s + 3_500L))
                SrtCue(
                    index = idx + 1,
                    startMs = s,
                    endMs = e,
                    text = text,
                )
            }
        }

        val effectiveDurationMs = max(fallbackDurationMs, cleaned.size * 3_500L)
        return SrtFormatter.buildCues(cleaned, effectiveDurationMs)
    }

    fun buildSocialKitFromManualGemini(
        parsed: ManualGeminiParsedResult,
        recapResult: RecapResult,
        platform: SocialPlatformPreset,
    ): AutoSocialKit {
        val baseKit = AutoSocialKitGenerator.buildDemoKit(recapResult, platform)
        val hasCustomMeta = !parsed.extractedTitle.isNullOrBlank() ||
            !parsed.extractedCaption.isNullOrBlank() ||
            parsed.extractedHashtags.isNotEmpty()
        if (!hasCustomMeta) return baseKit

        val mergedTitles = buildList {
            parsed.extractedTitle?.takeIf { it.isNotBlank() }?.let { add(it.trim()) }
            baseKit.titles.forEach { t ->
                if (none { it.equals(t, ignoreCase = true) }) add(t)
            }
        }.take(3)

        val mergedThumbTexts = buildList {
            parsed.extractedTitle?.takeIf { it.isNotBlank() }?.let { title ->
                val shortHeadline = title.trim()
                if (shortHeadline.length <= 44) {
                    add(shortHeadline)
                } else {
                    add(shortHeadline.take(38).trimEnd() + "…")
                }
            }
            baseKit.thumbnailTexts.forEach { b ->
                if (none { it.equals(b, ignoreCase = true) }) add(b)
            }
        }.take(4)

        val mergedCaption = parsed.extractedCaption?.takeIf { it.isNotBlank() } ?: baseKit.captionPost
        val mergedTags = if (parsed.extractedHashtags.isNotEmpty()) {
            AutoSocialKitGenerator.normalizeHashtags(
                rawTags = parsed.extractedHashtags,
                targetLanguage = recapResult.targetLanguage,
                platform = platform,
                sourceTitle = parsed.extractedTitle ?: recapResult.sourceTitle,
            )
        } else {
            baseKit.hashtags
        }

        return baseKit.copy(
            titles = mergedTitles,
            thumbnailTexts = mergedThumbTexts,
            captionPost = mergedCaption,
            hashtags = mergedTags,
            isAiGenerated = true,
        )
    }

    internal fun cleanTranslatedLine(raw: String): String {
        var s = raw.trim()
        // Strip leading line index prefix ("1.", "1)", "[1]") & optional timestamp ("[00:00 - 00:05]")
        s = s.replaceFirst(linePrefixNumberRegex, "")
        s = s.replaceFirst(leadingBracketTimestampRegex, "")
        s = s.replaceFirst(bulletPrefixRegex, "")
        return s.trim()
    }

    private fun splitIntoTranscriptSentences(raw: String): List<String> {
        val normalized = raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
        if (normalized.isEmpty()) return emptyList()

        val split = normalized.split(Regex("""(?<=[။.!?])\s+|\n+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (split.size >= 2) return split

        // Fallback chunking if a long unbroken block has no punctuation/newlines
        val words = normalized.split(Regex("""\s+""")).filter { it.isNotEmpty() }
        if (words.size <= 16) return listOf(normalized)
        return words.chunked(14).map { it.joinToString(" ") }
    }

    private data class JsonExtractionOutput(
        val validJson: Boolean = false,
        val title: String? = null,
        val caption: String? = null,
        val hashtags: List<String> = emptyList(),
        val lines: List<String> = emptyList(),
    )

    private fun parseJsonFieldsSafely(jsonText: String): JsonExtractionOutput {
        val viaOrgJson = runCatching {
            val obj = JSONObject(jsonText)
            val title = obj.optString("title", "").trim().ifBlank {
                obj.optJSONArray("titles")?.optString(0, "")?.trim().orEmpty()
            }.ifBlank { null }

            val caption = listOf("caption", "captionPost", "description", "post_caption")
                .firstNotNullOfOrNull { key ->
                    obj.optString(key, "").trim().takeIf { it.isNotEmpty() }
                }

            val hashtags = extractHashtagsFromJson(obj)
            val lines = extractLinesFromJson(obj)

            JsonExtractionOutput(
                validJson = true,
                title = title,
                caption = caption,
                hashtags = hashtags,
                lines = lines,
            )
        }.getOrNull()

        if (viaOrgJson != null) return viaOrgJson

        // Fallback if malformed trailing comma or non-standard escaping
        val title = Regex(""""title"\s*:\s*"((?:\\.|[^"\\])*)"""").find(jsonText)
            ?.groupValues?.getOrNull(1)?.let { unescapeJson(it).trim() }?.takeIf { it.isNotEmpty() }
        val caption = Regex(""""(?:caption|captionPost|description)"\s*:\s*"((?:\\.|[^"\\])*)"""").find(jsonText)
            ?.groupValues?.getOrNull(1)?.let { unescapeJson(it).trim() }?.takeIf { it.isNotEmpty() }
        val tags = hashtagRegex.findAll(jsonText).map { it.value }.distinct().toList()

        return JsonExtractionOutput(
            validJson = title != null || caption != null || tags.isNotEmpty(),
            title = title,
            caption = caption,
            hashtags = tags,
            lines = emptyList(),
        )
    }

    private fun extractHashtagsFromJson(obj: JSONObject): List<String> {
        val arr = obj.optJSONArray("hashtags") ?: obj.optJSONArray("tags")
        val list = mutableListOf<String>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val raw = arr.optString(i, "").trim()
                if (raw.isNotEmpty()) {
                    val clean = raw.removePrefix("#").trim()
                    if (clean.isNotEmpty()) list += "#$clean"
                }
            }
        } else {
            val str = obj.optString("hashtags", "").trim().ifBlank {
                obj.optString("tags", "").trim()
            }
            if (str.isNotEmpty()) {
                val found = hashtagRegex.findAll(str).map { it.value }.toList()
                if (found.isNotEmpty()) {
                    list += found
                } else {
                    str.split(Regex("""[\s,]+"""))
                        .map { it.trim().removePrefix("#") }
                        .filter { it.isNotEmpty() }
                        .forEach { list += "#$it" }
                }
            }
        }
        return list.distinct()
    }

    private fun extractLinesFromJson(obj: JSONObject): List<String> {
        val candidateKeys = listOf("lines", "translations", "translated_lines", "subtitles", "cues", "recap", "script")
        for (key in candidateKeys) {
            val rawVal = obj.opt(key) ?: continue
            when (rawVal) {
                is JSONArray -> {
                    val out = mutableListOf<String>()
                    for (i in 0 until rawVal.length()) {
                        when (val item = rawVal.opt(i)) {
                            is String -> {
                                val t = item.trim()
                                if (t.isNotEmpty()) out += t
                            }
                            is JSONObject -> {
                                val itemText = listOf("text", "translation", "translated", "burmese", "line", "content", "mm")
                                    .firstNotNullOfOrNull { k ->
                                        item.optString(k, "").trim().takeIf { it.isNotEmpty() }
                                    }
                                if (!itemText.isNullOrEmpty()) out += itemText
                            }
                        }
                    }
                    if (out.isNotEmpty()) return out
                }
                is String -> {
                    val lines = rawVal.replace("\r\n", "\n")
                        .lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toList()
                    if (lines.isNotEmpty()) return lines
                }
            }
        }
        return emptyList()
    }

    private data class PlainMetaAndLines(
        val title: String? = null,
        val caption: String? = null,
        val hashtags: List<String> = emptyList(),
        val lines: List<String> = emptyList(),
    )

    private fun extractPlainTextMetadataAndLines(text: String): PlainMetaAndLines {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return PlainMetaAndLines()

        // Check if user pasted raw SRT/VTT subtitles directly
        if (trimmed.contains("-->") && Regex("""\d{1,2}:\d{2}(?::\d{2})?[,.]\d{1,3}\s*-->""").containsMatchIn(trimmed)) {
            val srtDoc = runCatching { ExternalSrtImporter.parseSubtitleFile(trimmed, "gemini.srt") }.getOrNull()
            if (srtDoc != null && srtDoc.cues.isNotEmpty()) {
                return PlainMetaAndLines(lines = srtDoc.cues.map { it.text.replace('\n', ' ').trim() })
            }
        }

        var foundTitle: String? = null
        var foundCaption: String? = null
        val foundTags = mutableListOf<String>()
        val contentLines = mutableListOf<String>()

        val titlePrefix = Regex("""^(?:Title|ခေါင်းစဉ်)\s*:\s*(.+)$""", RegexOption.IGNORE_CASE)
        val captionPrefix = Regex("""^(?:Caption|Description|စာသားအကျဉ်း)\s*:\s*(.+)$""", RegexOption.IGNORE_CASE)
        val tagsPrefix = Regex("""^(?:Hashtags|Tags)\s*:\s*(.+)$""", RegexOption.IGNORE_CASE)

        val normalizedLines = trimmed
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        for (line in normalizedLines) {
            if (line == "```" || line.startsWith("```")) continue
            val tMatch = titlePrefix.matchEntire(line)
            if (tMatch != null && foundTitle == null) {
                foundTitle = tMatch.groupValues[1].trim()
                continue
            }
            val cMatch = captionPrefix.matchEntire(line)
            if (cMatch != null && foundCaption == null) {
                foundCaption = cMatch.groupValues[1].trim()
                continue
            }
            val hMatch = tagsPrefix.matchEntire(line)
            if (hMatch != null) {
                val rawTagPart = hMatch.groupValues[1]
                val tags = hashtagRegex.findAll(rawTagPart).map { it.value }.toList()
                if (tags.isNotEmpty()) {
                    foundTags += tags
                } else {
                    rawTagPart.split(Regex("""[\s,]+"""))
                        .map { it.trim().removePrefix("#") }
                        .filter { it.isNotEmpty() }
                        .forEach { foundTags += "#$it" }
                }
                continue
            }
            contentLines += line
        }

        return PlainMetaAndLines(
            title = foundTitle,
            caption = foundCaption,
            hashtags = foundTags.distinct(),
            lines = contentLines,
        )
    }

    private fun stripCodeFences(raw: String): String {
        val t = raw.trim()
        if (!t.contains("```")) return t
        val fenceRegex = Regex("""```(?:json|JSON|txt|srt)?\s*([\s\S]*?)\s*```""")
        val match = fenceRegex.find(t)
        return if (match != null) {
            val inside = match.groupValues[1].trim()
            val outside = t.replace(match.value, "").trim()
            if (outside.isBlank()) inside else "$inside\n$outside"
        } else {
            t.replace(Regex("""^```[a-zA-Z]*\s*"""), "")
                .replace(Regex("""\s*```$"""), "")
                .trim()
        }
    }

    private fun extractBalancedJsonObject(src: String): String? {
        val start = src.indexOf('{')
        if (start < 0) return null
        var depth = 0
        var inStr = false
        var escaped = false
        for (i in start until src.length) {
            val ch = src[i]
            if (inStr) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inStr = false
                }
            } else {
                when (ch) {
                    '"' -> inStr = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return src.substring(start, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun unescapeJson(raw: String): String = raw
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")
        .replace("\\n", "\n")
        .replace("\\r", "\r")
        .replace("\\t", "\t")

    private fun formatCompactMs(ms: Long): String {
        val safe = max(0L, ms)
        val totalSec = safe / 1_000L
        val hours = totalSec / 3_600L
        val mins = (totalSec % 3_600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
