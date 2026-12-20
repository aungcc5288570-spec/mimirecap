package com.example.data

import com.example.model.AudioEnergyBucket
import com.example.model.AutoSocialKit
import com.example.model.DashboardTool
import com.example.model.ManualAiPromptPreset
import com.example.model.ManualGeminiParsedResult
import com.example.model.ManualGeminiValidationStatus
import com.example.model.ManualTranscriptLine
import com.example.model.MAX_VIDEO_DURATION_MS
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
                val (detectedSpeaker, _) = ChunkProgressAndSpeakerEngine.extractSpeakerLabelAndText(cue.text)
                ManualTranscriptLine(
                    lineNumber = idx + 1,
                    startMs = cue.startMs,
                    endMs = cue.endMs,
                    timestampLabel = "$startLabel - $endLabel",
                    text = cue.text,
                    speakerLabel = detectedSpeaker?.takeIf { it != "Dialogue" },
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
            val (detectedSpeaker, _) = ChunkProgressAndSpeakerEngine.extractSpeakerLabelAndText(cleanBody)
            parsedLines += ManualTranscriptLine(
                lineNumber = parsedLines.size + 1,
                startMs = startMs,
                endMs = endMs,
                timestampLabel = tsLabel,
                text = cleanBody,
                speakerLabel = detectedSpeaker?.takeIf { it != "Dialogue" },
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

    /**
     * Generates full-duration timed scene beat lines for ChatGPT / Manual Gemini when the user
     * selects a local video or URL without an AssemblyAI key or imported .srt file.
     * Covers the entire timeline edge-to-edge (e.g. ~23 timed beats for a 5-minute video).
     */
    fun buildAutoTimedSceneTranscript(
        durationMs: Long,
        sourceTitle: String,
        audioBuckets: List<AudioEnergyBucket> = emptyList(),
        contextSummary: String = "",
    ): List<ManualTranscriptLine> {
        val safeDurationMs = durationMs.coerceIn(15_000L, MAX_VIDEO_DURATION_MS)
        val beatCount = LocalAutoRecapEngine.recommendedBeatCountForDuration(safeDurationMs)
            .coerceIn(6, 180)
        val stepMs = max(1_000L, safeDurationMs / beatCount)
        val avgEnergy = if (audioBuckets.isNotEmpty()) {
            audioBuckets.map { it.normalizedEnergy.toDouble() }.average().toFloat()
        } else {
            0.35f
        }
        val cleanTitle = sourceTitle.trim().ifBlank { "Video" }
        val cleanSummary = contextSummary.trim().take(180)

        return (0 until beatCount).map { idx ->
            val start = idx * stepMs
            val end = if (idx == beatCount - 1) safeDurationMs else ((idx + 1) * stepMs)
            val localPeak = audioBuckets
                .filter { it.endMs >= start && it.startMs <= end }
                .maxOfOrNull { it.normalizedEnergy } ?: 0.3f
            val isClimax = localPeak >= max(0.58f, avgEnergy * 1.45f)
            val ratio = idx.toFloat() / max(1, beatCount - 1).toFloat()

            val beatLabel = when {
                idx == 0 -> "Opening hook & setup for \"$cleanTitle\"${if (cleanSummary.isNotBlank()) " ($cleanSummary)" else ""}"
                idx == beatCount - 1 -> "Closing climax outcome & final recap ending (${formatCompactMs(safeDurationMs)} full finish)"
                isClimax -> "High-energy climax / dramatic spike beat (${(localPeak * 100).toInt()}% audio intensity)"
                ratio < 0.28f -> "Early act character & conflict introduction"
                ratio < 0.62f -> "Middle turning point & escalating confrontation"
                else -> "Late-stage tension buildup toward finale"
            }

            ManualTranscriptLine(
                lineNumber = idx + 1,
                startMs = start,
                endMs = end,
                timestampLabel = "${formatCompactMs(start)} - ${formatCompactMs(end)}",
                text = beatLabel,
            )
        }
    }

    fun defaultPresetForTool(toolUsed: DashboardTool): ManualAiPromptPreset = when (toolUsed) {
        DashboardTool.SUBTITLES,
        DashboardTool.SRT -> ManualAiPromptPreset.SUBTITLES
        DashboardTool.DUBBING -> ManualAiPromptPreset.TRANSLATE
        else -> ManualAiPromptPreset.RECAP
    }

    fun computeTotalChunks(totalLines: Int, chunkSize: Int = 18): Int {
        if (totalLines <= 0) return 1
        val safeSize = chunkSize.coerceIn(6, 60)
        return ((totalLines + safeSize - 1) / safeSize).coerceAtLeast(1)
    }

    fun sliceLinesForChunk(
        sourceLines: List<ManualTranscriptLine>,
        chunkIndex: Int,
        chunkSize: Int = 18,
    ): List<ManualTranscriptLine> {
        if (sourceLines.isEmpty()) return emptyList()
        val total = computeTotalChunks(sourceLines.size, chunkSize)
        val safeSize = chunkSize.coerceIn(6, 60)
        val safeIdx = chunkIndex.coerceIn(0, total - 1)
        val from = safeIdx * safeSize
        val to = minOf(sourceLines.size, from + safeSize)
        return sourceLines.subList(from, to)
    }

    fun buildCopyPromptPayload(
        sourceLines: List<ManualTranscriptLine>,
        sourceTitle: String,
        targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
        toolUsed: DashboardTool = DashboardTool.RECAP,
        narrativeTone: ScriptNarrativeTone = ScriptNarrativeTone.VIRAL_SUSPENSE,
        promptPreset: ManualAiPromptPreset = defaultPresetForTool(toolUsed),
        includeSpeakerContext: Boolean = true,
        characterBibleNotes: String = "",
        chunkIndex: Int = 0,
        totalChunks: Int = 1,
    ): String {
        val lineCount = sourceLines.size
        val hasTimestamps = sourceLines.any { it.hasTimestamp }
        val langLabel = targetLanguage.promptName
        val speakerAnalysis = if (includeSpeakerContext) {
            ChunkProgressAndSpeakerEngine.analyzeSpeakerContextFromLines(
                lines = sourceLines,
                characterBibleNotes = characterBibleNotes,
            )
        } else {
            SpeakerContextAnalysis()
        }

        if (toolUsed == DashboardTool.DUBBING && promptPreset != ManualAiPromptPreset.HOOK_TITLES) {
            val firstId = if (totalChunks > 1) 1 else (sourceLines.firstOrNull()?.lineNumber ?: 1)
            val lastId = if (totalChunks > 1) lineCount else (sourceLines.lastOrNull()?.lineNumber ?: lineCount)
            val cleanGlossary = characterBibleNotes.trim()
            return buildString {
                append("Task: Dubbing into $langLabel, part ${chunkIndex + 1}/$totalChunks (IDs $firstId-$lastId), source language auto-detect.\n")
                if (sourceTitle.isNotBlank()) {
                    append("Title: \"$sourceTitle\"\n")
                }
                if (speakerAnalysis.hasSpeakerContext) {
                    append("${speakerAnalysis.promptDirective}\n")
                }
                if (cleanGlossary.isNotEmpty()) {
                    append("Character Glossary (keep names & pronouns consistent):\n$cleanGlossary\n")
                }
                append("Rules:\n")
                append("1) Translate EVERY line naturally for spoken $langLabel dubbing, matching each Duration pacing tightly so the voice fits on time.\n")
                append("2) Keep the EXACT count of $lineCount items (IDs $firstId to $lastId) — do NOT merge, skip, or reorder.\n")
                append("3) Output ONLY a valid JSON array using this exact schema (no markdown explanation):\n")
                append("[{\"id\":$firstId,\"text\":\"...\"},{\"id\":${(firstId + 1).coerceAtMost(lastId)},\"text\":\"...\"}]\n\n")
                sourceLines.forEachIndexed { localIdx, line ->
                    val displayId = if (totalChunks > 1) localIdx + 1 else line.lineNumber
                    val durMs = if (line.startMs != null && line.endMs != null && line.endMs > line.startMs) {
                        line.endMs - line.startMs
                    } else {
                        2_500L
                    }
                    val durSec = String.format(java.util.Locale.US, "%.1f", durMs / 1000.0)
                    val speakerTag = line.speakerLabel?.takeIf { includeSpeakerContext && it.isNotBlank() }
                        ?.let { sp ->
                            val trimmed = line.text.trimStart()
                            if (trimmed.startsWith("[$sp]", ignoreCase = true) ||
                                trimmed.startsWith("$sp:", ignoreCase = true)
                            ) {
                                ""
                            } else {
                                "[$sp] "
                            }
                        }.orEmpty()
                    append("ID: $displayId | Duration: ${durSec}s | Text: $speakerTag${line.text}\n")
                }
            }.trimEnd()
        }

        val modeDesc = when (promptPreset) {
            ManualAiPromptPreset.RECAP ->
                "natural storytelling spoken-style $langLabel movie/story recap (${narrativeTone.shortLabel} tone)"
            ManualAiPromptPreset.TRANSLATE ->
                "faithful, natural everyday spoken-style $langLabel line-by-line translation keeping original meaning intact"
            ManualAiPromptPreset.SUBTITLES ->
                "concise, clear, timing-synced $langLabel .srt subtitle lines (1-2 short clauses per cue)"
            ManualAiPromptPreset.HOOK_TITLES ->
                "3 high-CTR viral $langLabel Hook Titles (1. Curiosity/Mystery, 2. High-Stakes Suspense, 3. Punchy Twist) plus social caption, hashtags, and aligned $langLabel recap lines"
        }

        return buildString {
            append("You are an expert $langLabel translator, subtitle editor, and viral video recap writer (${narrativeTone.shortLabel} tone).\n")
            if (sourceTitle.isNotBlank()) {
                append("Source Title: \"$sourceTitle\"\n")
            }
            if (totalChunks > 1) {
                append("Batch Segment: Part ${chunkIndex + 1} of $totalChunks\n")
            }
            append("Preset Mode: ${promptPreset.labelMm} (${promptPreset.badgeShort})\n")
            if (speakerAnalysis.hasSpeakerContext) {
                append("${speakerAnalysis.promptDirective}\n")
            }
            append("Task: Process EVERY single transcript line below into a $modeDesc.\n")
            append("STRICT RULES:\n")
            if (promptPreset == ManualAiPromptPreset.HOOK_TITLES) {
                append("1) Provide 3 strong viral Hook Titles in \"titles\" (distinct angles: curiosity, suspense, twist) and set \"title\" to the #1 best hook title.\n")
                append("2) Also output $lineCount translated lines (Line 1 to Line $lineCount) in \"lines\" keeping the exact order (or omit \"lines\" if you only want the 3 Hook Titles).\n")
                append("3) Output clean JSON ONLY (preferred) using this schema:\n")
            } else {
                append("1) Keep the EXACT line count: you MUST output $lineCount translated lines (Line 1 to Line $lineCount) in the same order — do NOT merge, skip, or add lines.\n")
                if (hasTimestamps) {
                    val spanEnd = sourceLines.lastOrNull()?.endMs
                    val spanNote = if (spanEnd != null && spanEnd >= 120_000L) {
                        " Cover the FULL ${formatCompactMs(spanEnd)} timeline cleanly from start to finish."
                    } else {
                        ""
                    }
                    append("2) Preserve meaning anchored to each line's timestamp/line number.$spanNote\n")
                    append("3) Also generate 3 catchy viral Hook Titles in \"titles\" and set \"title\" to the best one.\n")
                    append("4) Output clean JSON ONLY (preferred) using this schema:\n")
                } else {
                    append("2) Also generate 3 catchy viral Hook Titles in \"titles\" and set \"title\" to the best one.\n")
                    append("3) Output clean JSON ONLY (preferred) using this schema:\n")
                }
            }
            append("{\n")
            append("  \"title\": \"Best main viral $langLabel hook title\",\n")
            append("  \"titles\": [\n")
            append("    \"Hook Title 1 (Mystery / Curiosity)\",\n")
            append("    \"Hook Title 2 (High-Stakes Suspense)\",\n")
            append("    \"Hook Title 3 (Emotional / Viral Twist)\"\n")
            append("  ],\n")
            append("  \"caption\": \"Short engaging 1-2 sentence social post caption\",\n")
            append("  \"hashtags\": [\"#MiniRecap\", \"#MovieRecap\", \"#Recap\"],\n")
            append("  \"lines\": [\n")
            append("    \"1. translated line 1\",\n")
            append("    \"2. translated line 2\"\n")
            append("    /* ... ALL $lineCount lines from 1 to $lineCount ... */\n")
            append("  ]\n")
            append("}\n")
            if (promptPreset == ManualAiPromptPreset.HOOK_TITLES) {
                append("(Alternative: if not using JSON, output 3 numbered Hook Titles `1. ...` `2. ...` `3. ...` OR exact $lineCount numbered lines matching 1-to-1.)\n\n")
            } else {
                append("(Alternative: if not using JSON, output exact $lineCount numbered lines `1. ...` to `$lineCount. ...` matching every line 1-to-1.)\n\n")
            }
            append("TRANSCRIPT ($lineCount lines):\n")
            sourceLines.forEachIndexed { localIdx, line ->
                val displayIdx = if (totalChunks > 1) localIdx + 1 else line.lineNumber
                val speakerTag = line.speakerLabel?.takeIf { includeSpeakerContext && it.isNotBlank() }
                    ?.let { sp ->
                        // Avoid duplicating if raw text already begins with this speaker name
                        val trimmed = line.text.trimStart()
                        if (trimmed.startsWith("[$sp]", ignoreCase = true) ||
                            trimmed.startsWith("$sp:", ignoreCase = true)
                        ) {
                            ""
                        } else {
                            "[$sp] "
                        }
                    }.orEmpty()
                if (!line.timestampLabel.isNullOrBlank()) {
                    append("$displayIdx. [${line.timestampLabel}] $speakerTag${line.text}\n")
                } else {
                    append("$displayIdx. $speakerTag${line.text}\n")
                }
            }
        }.trimEnd()
    }

    fun buildStandaloneTopicPrompt(
        topicOrNotes: String,
        targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
        narrativeTone: ScriptNarrativeTone = ScriptNarrativeTone.VIRAL_SUSPENSE,
        promptPreset: ManualAiPromptPreset = ManualAiPromptPreset.RECAP,
        characterGlossaryNotes: String = "",
    ): String {
        val langLabel = targetLanguage.promptName
        val cleanTopic = topicOrNotes.trim().ifBlank { "Movie / Drama / Story Viral Recap" }
        val cleanGlossary = characterGlossaryNotes.trim()
        return buildString {
            append("You are an expert $langLabel viral movie/story recap writer (${narrativeTone.shortLabel} tone).\n")
            append("Mode: ${promptPreset.labelMm} (${promptPreset.badgeShort})\n")
            append("Topic / Story Notes: $cleanTopic\n")
            if (cleanGlossary.isNotEmpty()) {
                append("Character Glossary / Extra Notes:\n$cleanGlossary\n")
            }
            append("\nOutput clean JSON with:\n")
            append("{\n")
            append("  \"title\": \"Best viral $langLabel hook title\",\n")
            append("  \"titles\": [\"Hook 1\", \"Hook 2\", \"Hook 3\"],\n")
            append("  \"caption\": \"Short 1-2 sentence social caption\",\n")
            append("  \"hashtags\": [\"#MiniRecap\", \"#MovieRecap\"],\n")
            append("  \"lines\": [\"1. natural spoken line 1\", \"2. natural spoken line 2\", \"...\"]\n")
            append("}")
        }.trimEnd()
    }

    fun parseAndValidatePastedResult(
        rawPastedText: String,
        sourceLines: List<ManualTranscriptLine>,
        promptPreset: ManualAiPromptPreset = ManualAiPromptPreset.RECAP,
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
        val firstObjIdx = unfenced.indexOf('{')
        val firstArrIdx = unfenced.indexOf('[')
        val preferTopLevelArray = firstArrIdx >= 0 && (firstObjIdx < 0 || firstArrIdx < firstObjIdx)
        val jsonArrayBlock = if (preferTopLevelArray) extractBalancedJsonArray(unfenced) else null
        val jsonBlock = if (jsonArrayBlock == null) extractBalancedJsonObject(unfenced) else null

        var extractedTitle: String? = null
        var extractedTitles: List<String> = emptyList()
        var extractedCaption: String? = null
        var extractedHashtags: List<String> = emptyList()
        var jsonLines: List<String> = emptyList()
        var isJsonDetected = false

        if (jsonArrayBlock != null) {
            val arrayParsed = parseJsonArrayLinesSafely(jsonArrayBlock)
            if (arrayParsed.isNotEmpty()) {
                isJsonDetected = true
                jsonLines = arrayParsed
            }
        }
        if (jsonLines.isEmpty() && jsonBlock != null) {
            val jsonParsed = parseJsonFieldsSafely(jsonBlock)
            isJsonDetected = jsonParsed.validJson
            extractedTitle = jsonParsed.title
            extractedTitles = jsonParsed.titles
            extractedCaption = jsonParsed.caption
            extractedHashtags = jsonParsed.hashtags
            jsonLines = jsonParsed.lines
        }

        // If JSON had metadata only (no "lines" array inside), parse remaining text outside the JSON block
        val remainingTextOutsideJson = when {
            jsonArrayBlock != null -> unfenced.replace(jsonArrayBlock, "").trim()
            jsonBlock != null -> unfenced.replace(jsonBlock, "").trim()
            else -> unfenced
        }

        val resolvedLines: List<String> = when {
            jsonLines.isNotEmpty() -> jsonLines
            remainingTextOutsideJson.isNotBlank() -> {
                val inlineMeta = extractPlainTextMetadataAndLines(remainingTextOutsideJson)
                if (extractedTitle.isNullOrBlank()) extractedTitle = inlineMeta.title
                if (extractedTitles.isEmpty()) extractedTitles = inlineMeta.titles
                if (extractedCaption.isNullOrBlank()) extractedCaption = inlineMeta.caption
                if (extractedHashtags.isEmpty()) extractedHashtags = inlineMeta.hashtags
                inlineMeta.lines
            }
            !isJsonDetected -> {
                val inlineMeta = extractPlainTextMetadataAndLines(unfenced)
                if (extractedTitle.isNullOrBlank()) extractedTitle = inlineMeta.title
                if (extractedTitles.isEmpty()) extractedTitles = inlineMeta.titles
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

        var cleanedLines = resolvedLines
            .map { cleanTranslatedLine(it) }
            .filter { it.isNotEmpty() }

        var finalTitles = buildList<String> {
            extractedTitles.forEach { t ->
                val clean = cleanTranslatedLine(t)
                if (clean.isNotEmpty() && none { it.equals(clean, ignoreCase = true) }) add(clean)
            }
            extractedTitle?.takeIf { it.isNotBlank() }?.let { single ->
                val clean = single.trim()
                if (none { it.equals(clean, ignoreCase = true) }) add(0, clean)
            }
        }.take(3)

        // In HOOK_TITLES preset, if user pasted 1..3 numbered hook titles without transcript lines, recognize them cleanly
        if (promptPreset == ManualAiPromptPreset.HOOK_TITLES &&
            finalTitles.isEmpty() &&
            cleanedLines.size in 1..3 &&
            expectedCount != cleanedLines.size
        ) {
            finalTitles = cleanedLines
            cleanedLines = emptyList()
        }

        val finalMainTitle = extractedTitle?.takeIf { it.isNotBlank() } ?: finalTitles.firstOrNull()
        val actualCount = cleanedLines.size
        val hookTitlesAccepted = promptPreset == ManualAiPromptPreset.HOOK_TITLES &&
            finalTitles.isNotEmpty() &&
            cleanedLines.isEmpty()

        val status = when {
            hookTitlesAccepted -> ManualGeminiValidationStatus.EXACT_MATCH
            actualCount == 0 -> ManualGeminiValidationStatus.EMPTY
            expectedCount > 0 && actualCount == expectedCount -> ManualGeminiValidationStatus.EXACT_MATCH
            expectedCount == 0 && actualCount > 0 -> ManualGeminiValidationStatus.EXACT_MATCH
            else -> ManualGeminiValidationStatus.MISMATCH
        }

        return ManualGeminiParsedResult(
            translatedLines = cleanedLines,
            extractedTitle = finalMainTitle,
            extractedTitles = finalTitles,
            extractedCaption = extractedCaption?.takeIf { it.isNotBlank() },
            extractedHashtags = extractedHashtags,
            isJsonDetected = isJsonDetected,
            validationStatus = status,
            expectedLineCount = expectedCount,
            actualLineCount = actualCount,
            hookTitlesOnlyAccepted = hookTitlesAccepted,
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
            parsed.extractedTitles.isNotEmpty() ||
            !parsed.extractedCaption.isNullOrBlank() ||
            parsed.extractedHashtags.isNotEmpty()
        if (!hasCustomMeta) return baseKit

        val mergedTitles = buildList<String> {
            parsed.extractedTitles.forEach { t ->
                val trimmed = t.trim()
                if (trimmed.isNotEmpty() && none { it.equals(trimmed, ignoreCase = true) }) {
                    add(trimmed)
                }
            }
            parsed.extractedTitle?.takeIf { it.isNotBlank() }?.let { t ->
                val trimmed = t.trim()
                if (none { it.equals(trimmed, ignoreCase = true) }) add(0, trimmed)
            }
            baseKit.titles.forEach { t ->
                if (none { it.equals(t, ignoreCase = true) }) add(t)
            }
        }.take(3)

        val mergedThumbTexts = buildList<String> {
            mergedTitles.forEach { title ->
                val shortHeadline = title.trim()
                val fitted = if (shortHeadline.length <= 44) {
                    shortHeadline
                } else {
                    shortHeadline.take(38).trimEnd() + "…"
                }
                if (none { it.equals(fitted, ignoreCase = true) }) add(fitted)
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
                sourceTitle = parsed.extractedTitle ?: mergedTitles.firstOrNull() ?: recapResult.sourceTitle,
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
        val titles: List<String> = emptyList(),
        val caption: String? = null,
        val hashtags: List<String> = emptyList(),
        val lines: List<String> = emptyList(),
    )

    private fun parseJsonFieldsSafely(jsonText: String): JsonExtractionOutput {
        val viaOrgJson = runCatching {
            val obj = JSONObject(jsonText)
            val titlesList = buildList<String> {
                listOf("titles", "hook_titles", "hooks").forEach { key ->
                    val arr = obj.optJSONArray(key)
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.optString(i, "").trim()
                            if (item.isNotEmpty() && none { it.equals(item, ignoreCase = true) }) {
                                add(item)
                            }
                        }
                    }
                }
            }.take(3)
            val title = obj.optString("title", "").trim().ifBlank {
                titlesList.firstOrNull().orEmpty()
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
                titles = titlesList,
                caption = caption,
                hashtags = hashtags,
                lines = lines,
            )
        }.getOrNull()

        if (viaOrgJson != null) return viaOrgJson

        // Fallback if malformed trailing comma, pure-JVM stubbed org.json, or non-standard escaping
        val titlesList = extractJsonStringArrayFallback(jsonText, listOf("titles", "hook_titles", "hooks")).take(3)
        val title = Regex(""""title"\s*:\s*"((?:\\.|[^"\\])*)"""").find(jsonText)
            ?.groupValues?.getOrNull(1)?.let { unescapeJson(it).trim() }?.takeIf { it.isNotEmpty() }
            ?: titlesList.firstOrNull()
        val caption = Regex(""""(?:caption|captionPost|description)"\s*:\s*"((?:\\.|[^"\\])*)"""").find(jsonText)
            ?.groupValues?.getOrNull(1)?.let { unescapeJson(it).trim() }?.takeIf { it.isNotEmpty() }
        val tags = hashtagRegex.findAll(jsonText).map { it.value }.distinct().toList()
        val fallbackLines = extractJsonStringArrayFallback(
            jsonText,
            listOf("lines", "translations", "translated_lines", "subtitles", "cues", "recap", "script"),
        )

        return JsonExtractionOutput(
            validJson = title != null || titlesList.isNotEmpty() || caption != null || tags.isNotEmpty() || fallbackLines.isNotEmpty(),
            title = title,
            titles = titlesList.ifEmpty { listOfNotNull(title) },
            caption = caption,
            hashtags = tags,
            lines = fallbackLines,
        )
    }

    private fun extractJsonStringArrayFallback(jsonText: String, candidateKeys: List<String>): List<String> {
        for (key in candidateKeys) {
            val arrayRegex = Regex(""""$key"\s*:\s*\[([\s\S]*?)\]""")
            val match = arrayRegex.find(jsonText) ?: continue
            val inside = match.groupValues[1]
            val items = Regex(""""((?:\\.|[^"\\])*)"""").findAll(inside)
                .map { unescapeJson(it.groupValues[1]).trim() }
                .filter { it.isNotEmpty() }
                .toList()
            if (items.isNotEmpty()) return items
        }
        return emptyList()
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
        val titles: List<String> = emptyList(),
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
        val foundTitles = mutableListOf<String>()
        var foundCaption: String? = null
        val foundTags = mutableListOf<String>()
        val contentLines = mutableListOf<String>()

        val titlePrefix = Regex("""^(?:Hook\s*Title\s*\d*|Title\s*\d*|ခေါင်းစဉ်\s*\d*)\s*:\s*(.+)$""", RegexOption.IGNORE_CASE)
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
            if (tMatch != null) {
                val parsedT = tMatch.groupValues[1].trim()
                if (parsedT.isNotEmpty()) {
                    if (foundTitle == null) foundTitle = parsedT
                    if (foundTitles.none { it.equals(parsedT, ignoreCase = true) }) {
                        foundTitles += parsedT
                    }
                }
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
            titles = foundTitles.take(3),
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

    private fun parseJsonArrayLinesSafely(jsonArrayText: String): List<String> {
        val viaOrgJson = runCatching {
            val arr = JSONArray(jsonArrayText)
            val keyed = mutableListOf<Triple<Int?, Int, String>>()
            for (i in 0 until arr.length()) {
                when (val item = arr.opt(i)) {
                    is JSONObject -> {
                        val idVal = if (item.has("id") && !item.isNull("id")) {
                            item.optInt("id", -1).takeIf { it >= 0 }
                        } else {
                            null
                        }
                        val itemText = listOf("text", "translation", "translated", "burmese", "line", "content", "mm")
                            .firstNotNullOfOrNull { k ->
                                item.optString(k, "").trim().takeIf { it.isNotEmpty() }
                            }
                        if (!itemText.isNullOrEmpty()) {
                            keyed += Triple(idVal, i, itemText)
                        }
                    }
                    is String -> {
                        val t = item.trim()
                        if (t.isNotEmpty()) keyed += Triple(null, i, t)
                    }
                }
            }
            if (keyed.isEmpty()) return@runCatching emptyList()
            val allHaveIds = keyed.all { it.first != null }
            val ordered = if (allHaveIds) {
                keyed.sortedWith(compareBy({ it.first ?: Int.MAX_VALUE }, { it.second }))
            } else {
                keyed
            }
            ordered.map { it.third }
        }.getOrNull()
        if (!viaOrgJson.isNullOrEmpty()) return viaOrgJson

        // Fallback regex parser for JVM unit tests (where org.json can be stubbed) or minor trailing commas
        val objectRegex = Regex("""\{([\s\S]*?)\}""")
        val keyedFallback = mutableListOf<Triple<Int?, Int, String>>()
        objectRegex.findAll(jsonArrayText).forEachIndexed { idx, match ->
            val body = match.groupValues[1]
            val idVal = Regex(""""id"\s*:\s*(\d+)""").find(body)
                ?.groupValues?.getOrNull(1)?.toIntOrNull()
            val textVal = Regex(""""(?:text|translation|translated|burmese|line|content|mm)"\s*:\s*"((?:\\.|[^"\\])*)"""")
                .find(body)?.groupValues?.getOrNull(1)?.let { unescapeJson(it).trim() }
            if (!textVal.isNullOrEmpty()) {
                keyedFallback += Triple(idVal, idx, textVal)
            }
        }
        if (keyedFallback.isNotEmpty()) {
            val allHaveIds = keyedFallback.all { it.first != null }
            val ordered = if (allHaveIds) {
                keyedFallback.sortedWith(compareBy({ it.first ?: Int.MAX_VALUE }, { it.second }))
            } else {
                keyedFallback
            }
            return ordered.map { it.third }
        }
        return emptyList()
    }

    private fun extractBalancedJsonArray(src: String): String? =
        extractBalancedContainer(src, openChar = '[', closeChar = ']')

    private fun extractBalancedJsonObject(src: String): String? =
        extractBalancedContainer(src, openChar = '{', closeChar = '}')

    private fun extractBalancedContainer(src: String, openChar: Char, closeChar: Char): String? {
        val start = src.indexOf(openChar)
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
                    openChar -> depth++
                    closeChar -> {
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
