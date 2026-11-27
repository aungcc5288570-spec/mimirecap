package com.example.data

import com.example.model.GeneratedViralHook
import com.example.model.HookAngleType
import com.example.model.RecapRequest
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.ScriptNarrativeTone
import com.example.model.ViralScriptAnalysis
import com.example.model.ViralScriptConfig

/**
 * Pure-Kotlin Viral Recap Scriptwriter & Hook Reasoning Engine.
 * Handles narrative style directives, 3-second opening hooks, cliffhanger outros,
 * cross-part character consistency memory, AI JSON parsing, offline script diagnostics,
 * and synchronized .srt cue updates.
 */
object ViralHookScriptEngine {

    fun extractConfig(request: RecapRequest): ViralScriptConfig = when (request) {
        is RecapRequest.LocalVideo -> request.viralScriptConfig
        is RecapRequest.VideoUrl -> request.viralScriptConfig
        is RecapRequest.TextInput -> request.viralScriptConfig
    }

    /**
     * Builds detailed prompt instructions injected into Gemini / Groq chunk prompts.
     */
    fun buildScriptDirective(
        config: ViralScriptConfig,
        targetLanguage: RecapTargetLanguage,
        isFirstChunk: Boolean,
        isLastChunk: Boolean,
    ): String = buildString {
        append("Narrative Tone (${config.narrativeTone.shortLabel}): ${config.narrativeTone.promptDirective} ")
        if (isFirstChunk && config.enableOpeningHookBoost) {
            append("CRITICAL FIRST PARAGRAPH RULE: Start paragraph 1 with an irresistible 3-second viral opening hook (a shocking contrast, urgent question, or climax tease) that hooks viewers immediately in ${targetLanguage.promptName} before introducing the backstory. ")
        }
        if (isLastChunk && config.includeCliffhangerOutro) {
            append("ENDING RULE: Close the final paragraph with a punchy cliffhanger or thought-provoking closing line encouraging viewers to watch Part 2 / comment. ")
        }
        val notes = config.characterBibleNotes.trim()
        if (notes.isNotEmpty()) {
            append("Character & Fact Bible (KEEP 100% CONSISTENT across every part): $notes. ")
        }
    }

    /**
     * Builds a compact cross-chunk continuity summary combining user character notes,
     * recurring character entities, and the trailing plot beat so 2-hour multi-part recaps stay consistent.
     */
    fun extractContinuityMemory(
        previousMemory: String,
        chunkParagraphs: List<String>,
        userBibleNotes: String,
    ): String {
        val combinedText = chunkParagraphs.joinToString(" ")
        val detectedEntities = extractLikelyCharacterNames(combinedText)
        val latestBeat = chunkParagraphs.lastOrNull().orEmpty().trim().take(240)
        return buildString {
            val bible = userBibleNotes.trim()
            if (bible.isNotEmpty()) {
                append("Bible: ").append(bible.take(160)).append(". ")
            }
            if (detectedEntities.isNotEmpty()) {
                append("Names/Entities: ").append(detectedEntities.take(6).joinToString(", ")).append(". ")
            }
            if (latestBeat.isNotEmpty()) {
                append("Last beat: ").append(latestBeat)
            } else if (previousMemory.isNotBlank()) {
                append(previousMemory.take(220))
            }
        }.trim().take(420)
    }

    fun buildHookReasoningPrompt(
        sourceTitle: String,
        scriptText: String,
        config: ViralScriptConfig,
        targetLanguage: RecapTargetLanguage,
    ): String = buildString {
        append("You are an elite Viral Movie Recap Script Doctor & Retention Strategist.\n")
        append("Tone: ${config.narrativeTone.shortLabel} (${config.narrativeTone.promptDirective})\n")
        append("Target language for hooks, outro, and tips: ${targetLanguage.promptName}. ${targetLanguage.spokenRule}\n")
        if (config.characterBibleNotes.isNotBlank()) {
            append("Character Bible: ${config.characterBibleNotes.trim()}\n")
        }
        append("Analyze the recap script below and respond ONLY with a valid raw JSON object (no markdown fences) using these exact keys:\n")
        append("{\n")
        append("  \"retentionScore\": 86,\n")
        append("  \"hookStrengthLabel\": \"Strong Suspense Opening\",\n")
        append("  \"mysteryHook\": \"One 1-2 sentence curiosity-gap opening hook in ${targetLanguage.promptName}\",\n")
        append("  \"mysteryReason\": \"Short explanation why viewers stay past 3s\",\n")
        append("  \"climaxHook\": \"One 1-2 sentence dramatic flash-forward opening hook in ${targetLanguage.promptName}\",\n")
        append("  \"climaxReason\": \"Short retention reason\",\n")
        append("  \"twistHook\": \"One 1-2 sentence shocking contradiction/twist opening hook in ${targetLanguage.promptName}\",\n")
        append("  \"twistReason\": \"Short retention reason\",\n")
        append("  \"cliffhangerOutro\": \"One punchy closing cliffhanger / Part 2 CTA line in ${targetLanguage.promptName}\",\n")
        append("  \"characters\": [\"Name 1\", \"Name 2\"],\n")
        append("  \"pacingTips\": [\"Actionable pacing/editing tip 1\", \"Tip 2\"]\n")
        append("}\n\n")
        append("Source title: \"$sourceTitle\"\n")
        append("Script:\n\"\"\"\n${scriptText.trim().take(5500)}\n\"\"\"")
    }

    fun buildFullScriptRewritePrompt(
        sourceTitle: String,
        scriptText: String,
        config: ViralScriptConfig,
        targetLanguage: RecapTargetLanguage,
    ): String = buildString {
        append("You are Mini Recap's master narrative scriptwriter. ")
        append("Rewrite the entire recap script below in ${targetLanguage.promptName} using the ${config.narrativeTone.shortLabel} voice.\n")
        append("${config.narrativeTone.promptDirective}\n")
        append("${targetLanguage.spokenRule}\n")
        if (config.enableOpeningHookBoost) {
            append("Start Paragraph 1 with a razor-sharp 3-second viral retention hook.\n")
        }
        if (config.includeCliffhangerOutro) {
            append("End the final paragraph with an engaging cliffhanger or Part 2 hook.\n")
        }
        if (config.characterBibleNotes.isNotBlank()) {
            append("Preserve these exact character names/notes: ${config.characterBibleNotes.trim()}\n")
        }
        append("Keep all core plot events accurate and preserve a natural spoken rhythm (4 to 8 paragraphs separated strictly by blank double newlines). ")
        append("Output ONLY the rewritten paragraphs with no markdown headers or bullet points.\n\n")
        append("Title: \"$sourceTitle\"\n")
        append("Original Script:\n\"\"\"\n${scriptText.trim().take(9000)}\n\"\"\"")
    }

    fun parseHookAnalysisResponse(
        rawResponse: String,
        sourceTitle: String,
        paragraphs: List<String>,
        config: ViralScriptConfig,
        targetLanguage: RecapTargetLanguage,
    ): ViralScriptAnalysis {
        val unfenced = stripCodeFences(rawResponse)
        val json = extractBalancedObject(unfenced) ?: unfenced
        val fallback = buildOfflineHookAnalysis(sourceTitle, paragraphs, config, targetLanguage)

        val score = extractJsonInt(json, "retentionScore")
            ?.coerceIn(35, 99)
            ?: fallback.retentionScore

        val hookLabel = extractJsonString(json, "hookStrengthLabel")
            ?.take(48)
            ?: fallback.hookStrengthLabel

        val mysteryText = extractJsonString(json, "mysteryHook")
            ?: fallback.hooks.getOrNull(0)?.hookText.orEmpty()
        val mysteryReason = extractJsonString(json, "mysteryReason")
            ?: fallback.hooks.getOrNull(0)?.retentionReason.orEmpty()

        val climaxText = extractJsonString(json, "climaxHook")
            ?: fallback.hooks.getOrNull(1)?.hookText.orEmpty()
        val climaxReason = extractJsonString(json, "climaxReason")
            ?: fallback.hooks.getOrNull(1)?.retentionReason.orEmpty()

        val twistText = extractJsonString(json, "twistHook")
            ?: fallback.hooks.getOrNull(2)?.hookText.orEmpty()
        val twistReason = extractJsonString(json, "twistReason")
            ?: fallback.hooks.getOrNull(2)?.retentionReason.orEmpty()

        val outro = extractJsonString(json, "cliffhangerOutro")
            ?: fallback.cliffhangerOutro

        val characters = extractJsonStringArray(json, "characters")
            .filter { it.isNotBlank() }
            .distinct()
            .take(8)
            .ifEmpty { fallback.detectedCharacters }

        val pacingTips = extractJsonStringArray(json, "pacingTips")
            .filter { it.isNotBlank() }
            .distinct()
            .take(4)
            .ifEmpty { fallback.pacingTips }

        return ViralScriptAnalysis(
            retentionScore = score,
            hookStrengthLabel = hookLabel,
            hooks = listOf(
                GeneratedViralHook(HookAngleType.MYSTERY_QUESTION, mysteryText, mysteryReason),
                GeneratedViralHook(HookAngleType.CLIMAX_FLASHFORWARD, climaxText, climaxReason),
                GeneratedViralHook(HookAngleType.TWIST_CONTRADICTION, twistText, twistReason),
            ),
            cliffhangerOutro = outro,
            detectedCharacters = characters,
            pacingTips = pacingTips,
            toneUsed = config.narrativeTone,
            isAiGenerated = true,
        )
    }

    fun buildOfflineHookAnalysis(
        sourceTitle: String,
        paragraphs: List<String>,
        config: ViralScriptConfig,
        targetLanguage: RecapTargetLanguage,
    ): ViralScriptAnalysis {
        val cleanTitle = sourceTitle.trim().ifBlank { "this story" }
        val firstPara = paragraphs.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val lastPara = paragraphs.lastOrNull { it.isNotBlank() }?.trim().orEmpty()
        val combined = paragraphs.joinToString("\n")
        val wordishCount = combined.split(Regex("""\s+""")).count { it.isNotBlank() }

        val score = computeLocalRetentionScore(paragraphs, config, wordishCount)
        val characters = (parseUserBibleTokens(config.characterBibleNotes) +
            extractLikelyCharacterNames(combined))
            .distinct()
            .take(8)

        val hooks: List<GeneratedViralHook>
        val outro: String
        val tips: List<String>
        val label: String

        if (targetLanguage == RecapTargetLanguage.MYANMAR) {
            label = when {
                score >= 82 -> "Strong Retention Hook"
                score >= 68 -> "Good Story Flow"
                else -> "Needs Stronger 3s Hook"
            }
            hooks = when (config.narrativeTone) {
                ScriptNarrativeTone.ACTION_ADRENALINE -> listOf(
                    GeneratedViralHook(
                        HookAngleType.MYSTERY_QUESTION,
                        "စက္ကန့်ပိုင်းအတွင်း အသက်ဘေးက လွတ်မြောက်ဖို့ \"$cleanTitle\" ထဲက သူ ဘာကို စွန့်လွှတ်လိုက်ရသလဲ?",
                        "အရေးပေါ်အခြေအနေ မေးခွန်းကြောင့် ပထမ ၃ စက္ကန့်မှာ Scroll မကျော်ဘဲ ဆက်ကြည့်စေပါတယ်",
                    ),
                    GeneratedViralHook(
                        HookAngleType.CLIMAX_FLASHFORWARD,
                        "ရန်သူတွေ ဝိုင်းထားတဲ့ကြားက တစ်ယောက်တည်း ပြန်တိုက်ထုတ်ခဲ့တဲ့ \"$cleanTitle\" ရဲ့ အကြမ်းဆုံးည — အစကနေ ပြန်ကြည့်ရအောင်!",
                        "Climax အခန်းကို အရင်ပြောပြပြီး အစကို ပြန်ဆွဲခေါ်တဲ့ နည်းဗျူဟာ",
                    ),
                    GeneratedViralHook(
                        HookAngleType.TWIST_CONTRADICTION,
                        "အားနည်းတဲ့သူလို့ အထင်သေးခံခဲ့ရသူက တကယ်တမ်း ဘယ်သူမှ မယှဉ်နိုင်တဲ့ ခေါင်းဆောင် ဖြစ်နေတဲ့အခါ…",
                        "Underdog Twist ပုံစံက Watch-Time ကို သိသိသာသာ တက်စေပါတယ်",
                    ),
                )
                ScriptNarrativeTone.HORROR_MYSTERY -> listOf(
                    GeneratedViralHook(
                        HookAngleType.MYSTERY_QUESTION,
                        "တံခါးပိတ်ထားတဲ့ အခန်းထဲမှာ ညတိုင်း ကြားနေရတဲ့ အသံပိုင်ရှင်က တကယ်ပဲ လူဟုတ်ရဲ့လား?",
                        "ကြောက်စရာ Curiosity Gap ဖွင့်ပေးလို့ အဖြေသိချင်စိတ်နဲ့ ဆက်ကြည့်စေပါတယ်",
                    ),
                    GeneratedViralHook(
                        HookAngleType.CLIMAX_FLASHFORWARD,
                        "အဲဒီမှန်ထဲကို မကြည့်မိခင်အထိ သူတို့မိသားစု ပျော်နေခဲ့ကြသေးတယ် — ဒါပေမဲ့ မနက်မိုးလင်းတော့ တစ်ယောက်မှ မရှိတော့ပါဘူး!",
                        "အတိတ်နဲ့ အနာဂတ် ခြားနားချက်ကြောင့် Suspense တက်စေပါတယ်",
                    ),
                    GeneratedViralHook(
                        HookAngleType.TWIST_CONTRADICTION,
                        "ကိုယ့်ကို ကယ်တင်ပေးနေတယ် ထင်ခဲ့တဲ့သူကပဲ တကယ်တမ်း အန္တရာယ်အကြီးဆုံး ဖြစ်နေခဲ့မယ်ဆိုရင်…",
                        "သံသယနဲ့ သစ္စာဖောက်မှု Twist က Viewer Retention ကို ထိန်းပေးပါတယ်",
                    ),
                )
                else -> listOf(
                    GeneratedViralHook(
                        HookAngleType.MYSTERY_QUESTION,
                        "လူတိုင်း ယုံကြည်ထားတဲ့ အမှန်တရားက လိမ်ညာမှုတစ်ခုပဲ ဖြစ်နေမယ်ဆိုရင် \"$cleanTitle\" ထဲက သူ ဘယ်လို ရင်ဆိုင်မလဲ?",
                        "ပထမ ၃ စက္ကန့်အတွင်း စိတ်ဝင်စားဖွယ် မေးခွန်းနဲ့ Viewer ကို ဖမ်းထားနိုင်ပါတယ်",
                    ),
                    GeneratedViralHook(
                        HookAngleType.CLIMAX_FLASHFORWARD,
                        "နောက်ဆုံး ၅ မိနစ်မှာ ကြည့်ရှုသူတိုင်း ပါးစပ်အဟောင်းသား ဖြစ်သွားစေမယ့် \"$cleanTitle\" ရဲ့ အလှည့်အပြောင်း — အစကနေ စလိုက်ရအောင်!",
                        "အဆုံးသတ် Twist ရှိကြောင်း ကြိုပြောထားလို့ ပြီးဆုံးအောင် ကြည့်ရှုနှုန်း တက်စေပါတယ်",
                    ),
                    GeneratedViralHook(
                        HookAngleType.TWIST_CONTRADICTION,
                        if (firstPara.isNotBlank()) {
                            "\"${firstPara.take(75)}…\" — ဒါပေမဲ့ မထင်မှတ်ထားတဲ့ နောက်ကွယ်က လျှို့ဝှက်ချက်က အခုမှ စတင်မှာပါ!"
                        } else {
                            "သာမန်နေ့ရက်လေးတစ်ခုလို့ ထင်ခဲ့ပေမဲ့ အဲဒီဆုံးဖြတ်ချက်တစ်ခုက ဇာတ်လမ်းတစ်ခုလုံးကို ပြောင်းလဲပစ်လိုက်ပါတယ်!"
                        },
                        "အဖွင့်စာကြောင်းကို Dramatic Contrast နဲ့ ချိတ်ဆက်ပေးထားပါတယ်",
                    ),
                )
            }
            outro = if (lastPara.contains("အပိုင်း") || lastPara.contains("Part", ignoreCase = true)) {
                "ဒီအလှည့်အပြောင်းပြီးနောက် ဘာဆက်ဖြစ်မလဲ? Part 2 မလွတ်ရအောင် Follow / Subscribe နှိပ်ထားပြီး Comment မှာ ခန့်မှန်းပေးခဲ့ပါဦး!"
            } else {
                "ဇာတ်လမ်းရဲ့ နောက်ဆုံးလျှို့ဝှက်ချက်ကို မြင်ပြီး ဘယ်လိုထင်မိလဲ? Part 2 ဆက်တင်ပေးစေချင်ရင် Comment မှာ ရေးပေးခဲ့ပါဦး!"
            }
            tips = buildList {
                if (paragraphs.size < 4) {
                    add("စာပိုဒ် ၅–၇ ပိုဒ်ခွဲရေးပါက TTS အသံထွက်နဲ့ ဗီဒီယို Scene အကူးအပြောင်း ပိုသွက်လက်ပါမယ်")
                } else {
                    add("စာပိုဒ် ${paragraphs.size} ပိုဒ် ပါဝင်တာကြောင့် Voice-Over Rhythm အချိန်ကိုက် ညီညွတ်ပါတယ်")
                }
                if (characters.isEmpty()) {
                    add("Character Bible ထဲမှာ အဓိကဇာတ်ကောင်နာမည် ထည့်ပေးထားရင် အပိုင်းခွဲတိုင်း နာမည်တည်ငြိမ်ပါမယ်")
                } else {
                    add("ဇာတ်ကောင်အမည် (${characters.take(3).joinToString(", ")}) တည်ငြိမ်စွာ ပါဝင်ပါတယ်")
                }
                add("ပထမ ၃ စက္ကန့် Hook စာကြောင်းဖတ်ချိန်မှာ Subtitle Font အကြီးနဲ့ ဗီဒီယို Zoom-in အနည်းငယ် ထည့်သုံးပါ")
            }
        } else {
            label = if (score >= 80) "High Retention Hook" else "Solid Narrative Pace"
            hooks = listOf(
                GeneratedViralHook(
                    HookAngleType.MYSTERY_QUESTION,
                    "What would you sacrifice if the one person you trusted in \"$cleanTitle\" was hiding the truth all along?",
                    "Curiosity gap stops viewers from swiping within the first 3 seconds",
                ),
                GeneratedViralHook(
                    HookAngleType.CLIMAX_FLASHFORWARD,
                    "This single five-second choice turns everything upside down in \"$cleanTitle\" — here is how it started.",
                    "Flash-forward tease boosts average watch duration",
                ),
                GeneratedViralHook(
                    HookAngleType.TWIST_CONTRADICTION,
                    "Everyone underestimated them at first, until the final twist proved they were three steps ahead.",
                    "Contrast framing keeps viewers waiting for the payoff",
                ),
            )
            outro = "Did you see that ending twist coming? Drop your theory below and follow for Part 2!"
            tips = listOf(
                "Keep opening lines under 16 words so the 3-second audio hook lands before a scene cut.",
                "Add a short visual beat pause right before the twist paragraph.",
            )
        }

        return ViralScriptAnalysis(
            retentionScore = score,
            hookStrengthLabel = label,
            hooks = hooks,
            cliffhangerOutro = outro,
            detectedCharacters = characters,
            pacingTips = tips,
            toneUsed = config.narrativeTone,
            isAiGenerated = false,
        )
    }

    /**
     * Prepends or inserts the chosen 3-second opening hook at the start of the script
     * and rebuilds synchronized .srt cues so voice-over and timeline stay aligned.
     */
    fun prependOrApplyOpeningHook(
        result: RecapResult,
        hookText: String,
    ): RecapResult {
        val cleanedHook = hookText.trim()
        if (cleanedHook.isEmpty()) return result

        val existing = result.paragraphs.toMutableList()
        if (existing.isEmpty()) {
            existing += cleanedHook
        } else if (existing.first().trim() == cleanedHook) {
            return result
        } else if (existing.first().length <= 160 && existing.size > 1 && existing.first().contains("?")) {
            existing[0] = cleanedHook
        } else {
            existing.add(0, cleanedHook)
        }

        val rebuiltCues = SrtFormatter.buildCues(existing, result.durationMs)
        return result.copy(
            paragraphs = existing,
            srtCues = rebuiltCues,
            srtContent = SrtFormatter.renderSrt(rebuiltCues),
        )
    }

    fun appendCliffhangerOutro(
        result: RecapResult,
        outroText: String,
    ): RecapResult {
        val cleanedOutro = outroText.trim()
        if (cleanedOutro.isEmpty()) return result
        val existing = result.paragraphs.toMutableList()
        if (existing.lastOrNull()?.trim() == cleanedOutro) return result
        existing += cleanedOutro
        val rebuiltCues = SrtFormatter.buildCues(existing, result.durationMs)
        return result.copy(
            paragraphs = existing,
            srtCues = rebuiltCues,
            srtContent = SrtFormatter.renderSrt(rebuiltCues),
        )
    }

    fun applyRewrittenParagraphs(
        result: RecapResult,
        newParagraphs: List<String>,
    ): RecapResult {
        val cleaned = newParagraphs.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return result
        val rebuiltCues = SrtFormatter.buildCues(cleaned, result.durationMs)
        return result.copy(
            paragraphs = cleaned,
            srtCues = rebuiltCues,
            srtContent = SrtFormatter.renderSrt(rebuiltCues),
            isDemoOutput = false,
        )
    }

    fun extractLikelyCharacterNames(text: String): List<String> {
        val stopWords = setOf(
            "The", "This", "That", "When", "After", "Before", "Then", "Meanwhile",
            "Part", "Recap", "Mini", "Movie", "Video", "Chapter", "However", "While",
            "Because", "Finally", "Suddenly", "Inside", "Outside", "Under", "About",
            "Copyright", "Disclaimer", "Fair", "Use", "Burmese", "English",
        )
        val englishNames = Regex("""\b([A-Z][a-z]{2,14}(?:\s+[A-Z][a-z]{2,14})?)\b""")
            .findAll(text)
            .map { it.groupValues[1].trim() }
            .filter { candidate ->
                val firstWord = candidate.substringBefore(' ')
                firstWord !in stopWords && candidate !in stopWords
            }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(6)

        return englishNames
    }

    private fun parseUserBibleTokens(notes: String): List<String> {
        if (notes.isBlank()) return emptyList()
        return notes.split(',', '\n', '•', ';')
            .map { it.trim() }
            .filter { it.length >= 2 }
            .take(6)
    }

    private fun computeLocalRetentionScore(
        paragraphs: List<String>,
        config: ViralScriptConfig,
        wordCount: Int,
    ): Int {
        var score = 56
        val first = paragraphs.firstOrNull().orEmpty()
        if (first.contains("?") || first.contains("!") || first.contains("？") || first.contains("—")) score += 10
        if (config.enableOpeningHookBoost) score += 9
        if (config.includeCliffhangerOutro) score += 6
        if (config.characterBibleNotes.isNotBlank()) score += 6
        if (paragraphs.size in 4..10) score += 7 else if (paragraphs.size >= 3) score += 4
        if (wordCount >= 40) score += 5
        return score.coerceIn(45, 97)
    }

    private fun stripCodeFences(raw: String): String {
        return raw.trim()
            .replace(Regex("""^```[a-zA-Z]*\s*"""), "")
            .replace(Regex("""\s*```$"""), "")
            .trim()
    }

    private fun extractBalancedObject(src: String): String? {
        val start = src.indexOf('{')
        if (start < 0) return null
        var depth = 0
        var inStr = false
        var escaped = false
        for (i in start until src.length) {
            val ch = src[i]
            if (inStr) {
                if (escaped) escaped = false
                else if (ch == '\\') escaped = true
                else if (ch == '"') inStr = false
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

    private fun extractJsonInt(json: String, key: String): Int? {
        val m = Regex(""""${Regex.escape(key)}"\s*:\s*(\d+)""").find(json) ?: return null
        return m.groupValues[1].toIntOrNull()
    }

    private fun extractJsonString(json: String, key: String): String? {
        val m = Regex(""""${Regex.escape(key)}"\s*:\s*"""").find(json) ?: return null
        val quoteStart = m.range.last
        return readQuotedJsonString(json, quoteStart)?.first?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun extractJsonStringArray(json: String, key: String): List<String> {
        val m = Regex(""""${Regex.escape(key)}"\s*:\s*\[""").find(json) ?: return emptyList()
        var pos = m.range.last + 1
        val out = mutableListOf<String>()
        while (pos < json.length) {
            when (json[pos]) {
                ']' -> break
                '"' -> {
                    val parsed = readQuotedJsonString(json, pos) ?: break
                    out += parsed.first.trim()
                    pos = parsed.second
                }
                else -> pos++
            }
        }
        return out.filter { it.isNotEmpty() }
    }

    private fun readQuotedJsonString(src: String, openQuoteIdx: Int): Pair<String, Int>? {
        if (openQuoteIdx >= src.length || src[openQuoteIdx] != '"') return null
        val sb = StringBuilder()
        var i = openQuoteIdx + 1
        while (i < src.length) {
            val ch = src[i]
            if (ch == '\\' && i + 1 < src.length) {
                when (val next = src[i + 1]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> sb.append(next)
                }
                i += 2
            } else if (ch == '"') {
                return sb.toString() to (i + 1)
            } else {
                sb.append(ch)
                i++
            }
        }
        return null
    }
}
