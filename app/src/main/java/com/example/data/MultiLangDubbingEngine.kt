package com.example.data

import com.example.model.BurmeseVoiceProfile
import com.example.model.DollarSafeConfig
import com.example.model.DubbedLanguageOutput
import com.example.model.DubbingLanguage
import com.example.model.NeuralVoiceConfig
import com.example.model.SrtCue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Multi-Language Dubbing Factory (#8 + #15):
 * Translates Burmese recap scripts & time-coded SRT cues into 5 global markets
 * (`MM`, `EN`, `TH`, `ID` Bahasa Gaul, `JP`) with Cultural Slang hooks + localized viral
 * `[TITLE]` / `[HOOK]` / `[TAGS]`, synthesizes native voiceovers via [NeuralVoiceEngine],
 * optionally scrubs flagged terms with [DollarSafeCensorEngine], and outputs synchronized `.wav` + `.srt`.
 */
object MultiLangDubbingEngine {

    data class TranslatedDubPack(
        val lines: List<String>,
        val viralTitle: String = "",
        val viralHook: String = "",
        val viralHashtags: String = "",
    )

    private val NUMBERED_LINE_REGEX = Regex("""^\s*(?:\[(\d+)\]|(\d+)\s*[.)\]:-])\s*(.+)$""")
    private val TITLE_LINE_REGEX = Regex("""^\s*(?:\[\s*TITLE\s*\]\s*[:\-]?|TITLE\s*[:\-])\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val HOOK_LINE_REGEX = Regex("""^\s*(?:\[\s*HOOK\s*\]\s*[:\-]?|HOOK\s*[:\-])\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val TAGS_LINE_REGEX = Regex("""^\s*(?:\[\s*TAGS?\s*\]\s*[:\-]?|TAGS?\s*[:\-])\s*(.+)$""", RegexOption.IGNORE_CASE)

    suspend fun translateLinesForDubbing(
        lines: List<String>,
        targetLanguage: DubbingLanguage,
        useCulturalSlang: Boolean = true,
        translator: suspend (String) -> String,
    ): List<String> = translatePackForDubbing(
        lines = lines,
        targetLanguage = targetLanguage,
        useCulturalSlang = useCulturalSlang,
        translator = translator,
    ).lines

    suspend fun translatePackForDubbing(
        lines: List<String>,
        targetLanguage: DubbingLanguage,
        useCulturalSlang: Boolean = true,
        translator: suspend (String) -> String,
    ): TranslatedDubPack = withContext(Dispatchers.IO) {
        if (lines.isEmpty() || targetLanguage == DubbingLanguage.BURMESE) {
            return@withContext TranslatedDubPack(
                lines = lines,
                viralTitle = defaultViralTitle(targetLanguage, lines.firstOrNull().orEmpty()),
                viralHook = defaultViralHook(targetLanguage, lines.firstOrNull().orEmpty()),
                viralHashtags = defaultViralHashtags(targetLanguage),
            )
        }
        val out = MutableList(lines.size) { lines[it] }
        var viralTitle = ""
        var viralHook = ""
        var viralTags = ""
        val batchSize = 20
        var offset = 0
        while (offset < lines.size) {
            val end = minOf(offset + batchSize, lines.size)
            val batch = lines.subList(offset, end)
            val includeMetadata = offset == 0
            val prompt = buildTranslationPrompt(
                batchLines = batch,
                targetLanguage = targetLanguage,
                useCulturalSlang = useCulturalSlang,
                includeMetadataHeader = includeMetadata,
            )
            val rawReply = translator(prompt)
            val parsedPack = parseTranslationPack(
                rawResponse = rawReply,
                expectedCount = batch.size,
                fallbacks = batch,
                targetLanguage = targetLanguage,
            )
            for (i in batch.indices) {
                out[offset + i] = parsedPack.lines[i]
            }
            if (includeMetadata) {
                viralTitle = parsedPack.viralTitle
                viralHook = parsedPack.viralHook
                viralTags = parsedPack.viralHashtags
            }
            offset = end
        }
        TranslatedDubPack(
            lines = out,
            viralTitle = viralTitle.ifBlank { defaultViralTitle(targetLanguage, out.firstOrNull().orEmpty()) },
            viralHook = viralHook.ifBlank { defaultViralHook(targetLanguage, out.firstOrNull().orEmpty()) },
            viralHashtags = viralTags.ifBlank { defaultViralHashtags(targetLanguage) },
        )
    }

    internal fun buildTranslationPrompt(
        batchLines: List<String>,
        targetLanguage: DubbingLanguage,
        useCulturalSlang: Boolean = true,
        includeMetadataHeader: Boolean = true,
    ): String {
        val langInstruction = when (targetLanguage) {
            DubbingLanguage.ENGLISH -> if (useCulturalSlang) {
                "punchy US TikTok/YouTube Shorts movie-recap slang English (native creator cadence like 'No way he actually...', 'Wait till the ending', crisp and gripping—never stiff textbook phrasing)"
            } else {
                "natural, engaging cinematic English spoken narration (concise match for movie recap voiceover pacing)"
            }
            DubbingLanguage.THAI -> if (useCulturalSlang) {
                "natural, viral Thai movie-recap creator slang (ภาษาไทยสไตล์ช่องสปอยหนังสุดมันส์ วัยรุ่นไทยฟังแล้วอิน เช่น 'พีคจัด', 'ช็อตฟีลสุดๆ', กระชับเข้าปาก)"
            } else {
                "natural, expressive spoken Thai (ภาษาไทยธรรมชาติสำหรับพากย์เสียงสรุปหนัง) with smooth conversational phrasing"
            }
            DubbingLanguage.INDONESIAN -> if (useCulturalSlang) {
                "trendy Bahasa Indonesia Gaul / Jakarta TikTok movie-recap slang (gaya kreator viral seperti 'Gila sih ini', 'Plot twist-nya bikin merinding', santai tapi tegang)"
            } else {
                "natural spoken Indonesian movie recap narration (Bahasa Indonesia yang alami dan enak didengar)"
            }
            DubbingLanguage.JAPANESE -> if (useCulturalSlang) {
                "viral Japanese YouTube Shorts / anime-movie recap narration slang (視聴者が引き込まれる自然な口語・『まさかの展開…』『鳥肌モノ』などテンポ重視)"
            } else {
                "natural, expressive spoken Japanese movie recap narration (自然な日本語の映画解説ナレーション)"
            }
            DubbingLanguage.BURMESE -> "natural spoken Burmese movie recap narration"
        }
        return buildString {
            appendLine("Adapt and translate every numbered subtitle/voiceover line below into $langInstruction.")
            appendLine("CRITICAL RULES:")
            if (includeMetadataHeader) {
                appendLine("- Start with 3 short header lines in the TARGET language:")
                appendLine("  [TITLE] Viral clickable short title (max 65 chars)")
                appendLine("  [HOOK] Punchy 1-sentence opening scroll-stopper hook")
                appendLine("  [TAGS] 4 localized hashtags (e.g. #movierecap #viral ...)")
            }
            appendLine("- Then return EXACTLY ${batchLines.size} numbered lines using format [1] ..., [2] ..., etc.")
            appendLine("- Do NOT merge, skip, add commentary, or wrap in markdown code fences.")
            appendLine("- Keep sentence length natural for matching voiceover timing.")
            appendLine()
            batchLines.forEachIndexed { idx, line ->
                val compact = line.replace('\n', ' ').trim()
                appendLine("[${idx + 1}] $compact")
            }
        }
    }

    fun parseNumberedTranslatedLines(
        rawResponse: String,
        expectedCount: Int,
        fallbacks: List<String>,
    ): List<String> {
        return parseTranslationPack(
            rawResponse = rawResponse,
            expectedCount = expectedCount,
            fallbacks = fallbacks,
            targetLanguage = DubbingLanguage.ENGLISH,
        ).lines
    }

    fun parseTranslationPack(
        rawResponse: String,
        expectedCount: Int,
        fallbacks: List<String>,
        targetLanguage: DubbingLanguage = DubbingLanguage.ENGLISH,
    ): TranslatedDubPack {
        val cleaned = rawResponse
            .replace("```", "")
            .replace("\r\n", "\n")
            .trim()
        val lines = cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val byIndex = mutableMapOf<Int, String>()
        val unnumbered = mutableListOf<String>()
        var title = ""
        var hook = ""
        var tags = ""

        for (line in lines) {
            val titleMatch = TITLE_LINE_REGEX.find(line)
            if (titleMatch != null) {
                title = titleMatch.groupValues[1].trim()
                continue
            }
            val hookMatch = HOOK_LINE_REGEX.find(line)
            if (hookMatch != null) {
                hook = hookMatch.groupValues[1].trim()
                continue
            }
            val tagsMatch = TAGS_LINE_REGEX.find(line)
            if (tagsMatch != null) {
                tags = tagsMatch.groupValues[1].trim()
                continue
            }
            val match = NUMBERED_LINE_REGEX.find(line)
            if (match != null) {
                val idxStr = match.groupValues[1].ifEmpty { match.groupValues[2] }
                val idx = idxStr.toIntOrNull()
                val text = match.groupValues[3].trim()
                if (idx != null && idx in 1..expectedCount && text.isNotEmpty()) {
                    byIndex[idx - 1] = text
                    continue
                }
            }
            if (!line.startsWith("Here", ignoreCase = true) && !line.startsWith("Translation", ignoreCase = true)) {
                unnumbered += line
            }
        }

        val resolvedLines = List(expectedCount) { i ->
            byIndex[i]?.takeIf { it.isNotBlank() }
                ?: unnumbered.getOrNull(i)?.takeIf { it.isNotBlank() }
                ?: fallbacks.getOrElse(i) { "" }
        }
        return TranslatedDubPack(
            lines = resolvedLines,
            viralTitle = title.ifBlank { defaultViralTitle(targetLanguage, resolvedLines.firstOrNull().orEmpty()) },
            viralHook = hook.ifBlank { defaultViralHook(targetLanguage, resolvedLines.firstOrNull().orEmpty()) },
            viralHashtags = tags.ifBlank { defaultViralHashtags(targetLanguage) },
        )
    }

    private fun defaultViralTitle(language: DubbingLanguage, firstLine: String): String {
        val lead = firstLine.trim().take(48)
        return when (language) {
            DubbingLanguage.BURMESE -> lead.ifBlank { "ဒီဇာတ်ကားရဲ့ Plot Twist က အရမ်းကြမ်းတယ်!" }
            DubbingLanguage.ENGLISH -> if (lead.isNotBlank()) "You Won't Believe This: $lead" else "Nobody Saw This Ending Coming"
            DubbingLanguage.THAI -> if (lead.isNotBlank()) "พีคจัด! $lead" else "ดูให้จบ ช็อตสุดท้ายโคตรหักมุม!"
            DubbingLanguage.INDONESIAN -> if (lead.isNotBlank()) "Gila Sih! $lead" else "Plot Twist Paling Bikin Merinding!"
            DubbingLanguage.JAPANESE -> if (lead.isNotBlank()) "衝撃展開… $lead" else "ラスト10秒のどんでん返しがヤバすぎる"
        }
    }

    private fun defaultViralHook(language: DubbingLanguage, firstLine: String): String {
        val lead = firstLine.trim().take(80)
        return when (language) {
            DubbingLanguage.BURMESE -> lead.ifBlank { "နောက်ဆုံးအခန်းအထိ မျက်တောင်မခတ်ဘဲ ကြည့်လိုက်ပါ..." }
            DubbingLanguage.ENGLISH -> lead.ifBlank { "Wait until the final 10 seconds—everything flips." }
            DubbingLanguage.THAI -> lead.ifBlank { "อย่าเพิ่งเลื่อนผ่าน จุดหักมุมอยู่ท้ายคลิป!" }
            DubbingLanguage.INDONESIAN -> lead.ifBlank { "Jangan skip, ending-nya beneran di luar dugaan!" }
            DubbingLanguage.JAPANESE -> lead.ifBlank { "絶対に最後まで見て…この結末は予想できない。" }
        }
    }

    private fun defaultViralHashtags(language: DubbingLanguage): String = when (language) {
        DubbingLanguage.BURMESE -> "#movierecap #myanmarrecap #filmreview #viral"
        DubbingLanguage.ENGLISH -> "#movierecap #filmexplained #plottwist #shorts"
        DubbingLanguage.THAI -> "#สปอยหนัง #เล่าหนัง #รีวิวหนัง #viral"
        DubbingLanguage.INDONESIAN -> "#alurcerita #reviewfilm #plottwist #fyp"
        DubbingLanguage.JAPANESE -> "#映画紹介 #映画解説 #考察 #ショート"
    }

    suspend fun generateLanguageDubBlocking(
        language: DubbingLanguage,
        sourceScript: String,
        sourceCues: List<SrtCue>,
        workDir: File,
        neuralVoiceEngine: NeuralVoiceEngine,
        voiceConfig: NeuralVoiceConfig,
        voiceProfile: BurmeseVoiceProfile,
        speechRate: Float,
        pitch: Float,
        dollarSafeConfig: DollarSafeConfig,
        useCulturalSlang: Boolean = true,
        translator: suspend (String) -> String,
        onSegmentProgress: ((Int, Int) -> Unit)? = null,
    ): DubbedLanguageOutput = withContext(Dispatchers.IO) {
        workDir.mkdirs()
        val isFemale = voiceProfile == BurmeseVoiceProfile.NILA
        val targetVoiceId = if (language == DubbingLanguage.BURMESE) {
            voiceConfig.edgeVoiceName.ifBlank { language.edgeVoiceForGender(isFemale) }
        } else {
            language.edgeVoiceForGender(isFemale)
        }
        val voiceLabel = if (language == DubbingLanguage.BURMESE) {
            voiceConfig.activeVoiceLabel(voiceProfile)
        } else {
            targetVoiceId.substringBefore('#')
        }

        val effectiveCues = if (sourceCues.isNotEmpty()) {
            sourceCues
        } else {
            val paras = EdgeFreeTtsClient.splitTextForFreeTts(sourceScript.trim(), maxChars = 320)
            paras.mapIndexed { idx, p ->
                SrtCue(
                    index = idx + 1,
                    startMs = idx * 4_000L,
                    endMs = (idx + 1) * 4_000L,
                    text = p,
                )
            }
        }
        require(effectiveCues.isNotEmpty()) { "No cues or script text to dub" }

        val translatedPack = if (language == DubbingLanguage.BURMESE) {
            TranslatedDubPack(
                lines = effectiveCues.map { it.text },
                viralTitle = defaultViralTitle(DubbingLanguage.BURMESE, effectiveCues.first().text),
                viralHook = defaultViralHook(DubbingLanguage.BURMESE, effectiveCues.first().text),
                viralHashtags = defaultViralHashtags(DubbingLanguage.BURMESE),
            )
        } else {
            translatePackForDubbing(
                lines = effectiveCues.map { it.text },
                targetLanguage = language,
                useCulturalSlang = useCulturalSlang,
                translator = translator,
            )
        }
        val translatedLines = translatedPack.lines

        val finalCues = effectiveCues.mapIndexed { idx, cue ->
            val rawText = translatedLines.getOrElse(idx) { cue.text }.trim().ifBlank { cue.text }
            val safeText = if (dollarSafeConfig.enabled && dollarSafeConfig.censorSubtitles) {
                DollarSafeCensorEngine.maskSensitiveText(rawText)
            } else {
                rawText
            }
            cue.copy(text = safeText)
        }

        // Batch cues into speakable paragraphs (~300 chars) so TTS stays natural and fast
        val synthBatches = mutableListOf<Pair<String, String>>()
        val batchBuilder = StringBuilder()
        for (i in finalCues.indices) {
            val rawLine = translatedLines.getOrElse(i) { finalCues[i].text }.trim()
            if (rawLine.isEmpty()) continue
            if (batchBuilder.isNotEmpty() && batchBuilder.length + rawLine.length > 300) {
                val combined = batchBuilder.toString().trim()
                synthBatches += combined to combined
                batchBuilder.clear()
            }
            if (batchBuilder.isNotEmpty()) batchBuilder.append(' ')
            batchBuilder.append(rawLine)
        }
        if (batchBuilder.isNotEmpty()) {
            val combined = batchBuilder.toString().trim()
            synthBatches += combined to combined
        }
        require(synthBatches.isNotEmpty()) { "No speakable text after translation" }

        val segWavs = mutableListOf<File>()
        val cacheSubDir = File(workDir, "cache_${language.code}").apply { mkdirs() }
        val stamp = System.currentTimeMillis()
        try {
            synthBatches.forEachIndexed { idx, (spokenText, _) ->
                val segWav = File(workDir, "seg_${language.code}_${idx}_$stamp.wav")
                neuralVoiceEngine.synthesizeMultiLangAudioBlocking(
                    text = spokenText,
                    languageCode = language.code,
                    preferredEdgeVoiceId = targetVoiceId,
                    outWavFile = segWav,
                    outMp3File = null,
                    config = voiceConfig,
                    profile = voiceProfile,
                    speechRate = speechRate,
                    pitch = pitch,
                    cacheDir = cacheSubDir,
                )
                if (dollarSafeConfig.enabled && dollarSafeConfig.censorAudioBeep) {
                    DollarSafeCensorEngine.applyBeepCensorToWavFileIfNeeded(segWav, spokenText)
                }
                if (segWav.exists() && segWav.length() > 44L) {
                    segWavs += segWav
                }
                onSegmentProgress?.invoke(idx + 1, synthBatches.size)
            }
            require(segWavs.isNotEmpty()) { "Could not synthesize audio segments for ${language.displayLabel}" }

            val outWav = File(workDir, "mini_recap_dub_${language.code}_$stamp.wav")
            val concat = PcmWavUtils.concatenateMonoWavFiles(
                wavFiles = segWavs,
                pauseMs = 180,
                targetSampleRate = null,
                outWavFile = outWav,
            )
            val durationMs = (concat.totalSamples * 1000L) / concat.sampleRate.coerceAtLeast(1)
            val fullTranslatedScript = finalCues.joinToString("\n\n") { it.text }
            val srtContent = SrtFormatter.renderSrt(finalCues)

            DubbedLanguageOutput(
                language = language,
                translatedScript = fullTranslatedScript,
                translatedCues = finalCues,
                srtContent = srtContent,
                wavFilePath = outWav.absolutePath,
                durationMs = durationMs,
                voiceLabel = voiceLabel,
                localizedTitle = translatedPack.viralTitle,
                localizedHook = translatedPack.viralHook,
                localizedHashtags = translatedPack.viralHashtags,
            )
        } finally {
            segWavs.forEach { runCatching { it.delete() } }
        }
    }
}
