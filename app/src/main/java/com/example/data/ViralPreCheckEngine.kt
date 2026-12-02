package com.example.data

import com.example.model.CopyrightPreCheckFlag
import com.example.model.CopyrightRiskLevel
import com.example.model.PreCheckPlatform
import com.example.model.PreCheckSeverity
import com.example.model.ViralPreCheckReport
import com.example.model.ViralPreCheckState
import com.example.model.ViralTitleSuggestion

object ViralPreCheckEngine {

    private val highRiskPiracyKeywords = listOf(
        "full movie",
        "full episode",
        "free download",
        "watch online",
        "movie download",
        "1080p full",
        "720p full",
        "bluray",
        "hdrip",
        "camrip",
        "web-dl",
        "mp4 download",
        "ဇာတ်ကားအပြည့်အစုံ",
        "တစ်ကားလုံး",
        "အပြည့်အစုံကြည့်",
        "ဒေါင်းလုဒ်",
        "telegram link",
    )

    private val rawBrandStudioKeywords = listOf(
        "netflix official",
        "disney+",
        "disney plus",
        "hbo max",
        "marvel studios",
        "crunchyroll",
        "iqiyi",
        "wetv official",
        "bilibili official",
        "official trailer",
        "official clip",
    )

    private val transformativeContextKeywords = listOf(
        "recap",
        "review",
        "explained",
        "summary",
        "story",
        "reaction",
        "commentary",
        "analysis",
        "သုံးသပ်",
        "အကျဉ်း",
        "ဇာတ်လမ်း",
        "စကားပြော",
        "ဘာသာပြန်",
        "အပိုင်း",
        "နောက်ခံစကား",
    )

    private val curiosityHookTriggers = listOf(
        "?",
        "?!",
        "!",
        "ဘာကြောင့်",
        "ဘယ်လို",
        "ဘာဖြစ်",
        "တကယ်လား",
        "မထင်မှတ်",
        "လျှို့ဝှက်",
        "နောက်ဆုံး",
        "အဆုံးသတ်",
        "အစစ်အမှန်",
        "သစ္စာဖောက်",
        "လက်စားချေ",
        "စွန့်ပစ်",
        "အနိုင်ကျင့်",
        "ကယ်တင်",
        "အစွမ်း",
        "ထောင်",
        "သရဲ",
        "why",
        "secret",
        "truth",
        "untold",
        "twist",
        "revenge",
        "survival",
        "betrayal",
        "ending",
        "shocking",
    )

    private val weakGreetingOpeners = listOf(
        "hello guys",
        "hi guys",
        "welcome back",
        "in this video",
        "today i will",
        "မင်္ဂလာပါ",
        "အားလုံးပဲ မင်္ဂလာပါ",
        "ဒီနေ့တော့",
        "ကျွန်တော်ဒီနေ့",
    )

    private val spamClickbaitKeywords = listOf(
        "click here",
        "sub4sub",
        "100% real",
        "free link in bio",
        "viral must watch",
        "share now",
        "subscribe now or",
    )

    fun analyzeLocally(state: ViralPreCheckState): ViralPreCheckReport {
        val platform = state.platform
        val title = state.draftTitle.trim()
        val hook = state.openingHook.trim()
        val body = state.descriptionOrScript.trim()
        val hashtagsRaw = state.hashtags.trim()
        val combinedTextLower = listOf(title, hook, body, hashtagsRaw)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .lowercase()

        // -----------------------------------------------------------------
        // 1. CTR & Hook Appeal Score (0..100)
        // -----------------------------------------------------------------
        var ctrScore = 0
        val titleStrengths = mutableListOf<String>()
        val titleWarnings = mutableListOf<String>()

        if (title.isEmpty()) {
            titleWarnings += "ခေါင်းစဉ် (Title) မထည့်ရသေးပါ — ကြည့်ရှုသူကို ဆွဲဆောင်မည့် Title တစ်ခု ထည့်ပါ။"
        } else {
            val charLen = title.length
            when {
                charLen in platform.idealTitleMinChars..platform.idealTitleMaxChars -> {
                    ctrScore += 28
                    titleStrengths += "${platform.label} Feed တွင် မပြတ်တောက်ဘဲ ထင်ရှားသော စာလုံးအရှည် ($charLen chars) ဖြစ်သည်။"
                }
                charLen in 12..platform.maxTitleChars -> {
                    ctrScore += 18
                    if (charLen < platform.idealTitleMinChars) {
                        titleWarnings += "Title တိုလွန်းသည် ($charLen chars) — စိတ်ဝင်စားဖွယ် Conflict သို့မဟုတ် Mystery ၁ ချက် ထပ်ဖြည့်ပါ။"
                    } else {
                        titleWarnings += "Title အနည်းငယ်ရှည်သည် ($charLen/${platform.maxTitleChars} chars) — Mobile Feed တွင် အဆုံးပိုင်း ပြတ်သွားနိုင်သည်။"
                    }
                }
                charLen > platform.maxTitleChars -> {
                    ctrScore += 8
                    titleWarnings += "${platform.label} ကန့်သတ်ချက် (${platform.maxTitleChars} chars) ကျော်နေသည် ($charLen chars) — အရေးကြီးစကားလုံးများ အစပိုင်းတွင် ထားပြီး ချုံ့ပါ။"
                }
                else -> {
                    ctrScore += 8
                    titleWarnings += "Title အလွန်တိုနေသည် ($charLen chars) — ဇာတ်လမ်းအဓိကအချက်ကို ပိုပေါ်လွင်အောင် ရေးပါ။"
                }
            }

            val lowerTitle = title.lowercase()
            val matchedTriggers = curiosityHookTriggers.count { lowerTitle.contains(it) }
            when {
                matchedTriggers >= 2 -> {
                    ctrScore += 26
                    titleStrengths += "စပ်စုချင်စိတ်နှင့် ဇာတ်ရှိန်မြင့် Trigger စကားလုံး $matchedTriggers ခု ပါဝင်သည်။"
                }
                matchedTriggers == 1 -> {
                    ctrScore += 18
                    titleStrengths += "စိတ်ဝင်စားဖွယ် Keyword ပါဝင်ပြီး 'ဘာကြောင့် / ဘာဖြစ်သွားလဲ' မေးခွန်းပုံစံ ထပ်ပေါင်းပါက CTR ပိုတက်နိုင်သည်။"
                }
                else -> {
                    ctrScore += 5
                    titleWarnings += "Curiosity / Twist စကားလုံး မပါသေးပါ — ဥပမာ 'ဘာကြောင့်...', 'မထင်မှတ်ဘဲ...', '?' တို့ ထည့်ကြည့်ပါ။"
                }
            }

            if (title.contains("|") || title.contains("—") || title.contains("•") || Regex("""\d+|[၀-၉]+""").containsMatchIn(title)) {
                ctrScore += 10
                titleStrengths += "ဖတ်ရလွယ်သော စာကြောင်းခွဲ (Divider / Number) ပါဝင်၍ မျက်စိဆွဲဆောင်မှု ကောင်းသည်။"
            }

            val hasTransformativeWordInTitle = transformativeContextKeywords.any { lowerTitle.contains(it) }
            if (hasTransformativeWordInTitle) {
                ctrScore += 8
                titleStrengths += "Recap / သုံးသပ်ချက် Context ရှင်းလင်းစွာ ပါဝင်သည်။"
            }

            // Penalties
            val latinLetters = title.filter { it in 'a'..'z' || it in 'A'..'Z' }
            if (latinLetters.length >= 8) {
                val upperRatio = latinLetters.count { it.isUpperCase() }.toFloat() / latinLetters.length
                if (upperRatio > 0.65f) {
                    ctrScore -= 10
                    titleWarnings += "စာလုံးအကြီး (ALL CAPS) များလွန်းပါက Spam ဟု သတ်မှတ်ခံရနိုင်သည်။"
                }
            }

            if (spamClickbaitKeywords.any { lowerTitle.contains(it) }) {
                ctrScore -= 16
                titleWarnings += "Clickbait / Spam ဆန်သော စကားလုံးများ ပါဝင်နေ၍ Reach ကျဆင်းနိုင်သည်။"
            }

            val hashtagCountInTitle = title.count { it == '#' }
            if (hashtagCountInTitle > 2) {
                ctrScore -= 8
                titleWarnings += "Title ထဲတွင် #Hashtag များလွန်းသည် ($hashtagCountInTitle ခု) — Hashtag များကို Description ထဲသို့ ရွှေ့ပါ။"
            }
        }

        // Hook quality (First 3 seconds retention)
        val hookFeedback: String = when {
            hook.isEmpty() -> {
                titleWarnings += "အဖွင့် Hook (ပထမ ၃ စက္ကန့်) မထည့်ရသေးပါ — ကြည့်ရှုသူ Scroll မကျော်သွားစေရန် အဖွင့်စာကြောင်း ထည့်ပါ။"
                "အဖွင့် ၃ စက္ကန့် Hook မပါသေးပါ။ ဇာတ်လမ်း၏ အရေးအကြီးဆုံး အလှည့်အပြောင်း သို့မဟုတ် မေးခွန်းတစ်ခုဖြင့် တိုက်ရိုက်စတင်ပါ။"
            }
            weakGreetingOpeners.any { hook.lowercase().startsWith(it) } -> {
                ctrScore += 6
                "အဖွင့်တွင် 'မင်္ဂလာပါ / Hello guys' ဖြင့် မစတင်ဘဲ ဇာတ်လမ်းပဋိပက္ခ (Conflict) ကို တန်းပြောပါက Retention ၃၀% ပိုကောင်းပါမည်။"
            }
            hook.length in 18..160 && curiosityHookTriggers.any { hook.lowercase().contains(it) } -> {
                ctrScore += 22
                titleStrengths += "ပထမ ၃ စက္ကန့် အဖွင့် Hook အားကောင်းပြီး ကြည့်ရှုသူကို ဆွဲခေါ်နိုင်သည်။"
                "အဖွင့် Hook ကောင်းမွန်ပါသည် — အသံအတက်အကျ (Pause & Stress) နှင့် Subtitle ထင်ရှားမှုတို့ဖြင့် ပထမ ၃ စက္ကန့်ကို ဖမ်းယူနိုင်မည်။"
            }
            else -> {
                ctrScore += 13
                "အဖွင့် Hook ရှိသော်လည်း 'မထင်မှတ်ဘဲ / ဘာကြောင့်' ကဲ့သို့ စပ်စုချင်စိတ်နှိုးဆွသည့် စကားလုံး တစ်လုံး ထပ်ဖြည့်ပါက ပိုထိရောက်မည်။"
            }
        }

        // Hashtag check
        val parsedTags = extractHashtags(hashtagsRaw)
        if (parsedTags.size in 2..platform.maxHashtags) {
            ctrScore += 6
        } else if (parsedTags.size > platform.maxHashtags + 3) {
            ctrScore -= 6
            titleWarnings += "Hashtag အရေအတွက် ${parsedTags.size} ခု များလွန်းသည် (${platform.label} အတွက် ${platform.maxHashtags} ခုအောက် ထားပါ)။"
        }

        val clampedCtr = ctrScore.coerceIn(0, 100)

        // -----------------------------------------------------------------
        // 2. Copyright & Reused-Content Pre-Check Score (0..100)
        // -----------------------------------------------------------------
        var safetyScore = 100
        val copyrightFlags = mutableListOf<CopyrightPreCheckFlag>()

        val piracyHits = highRiskPiracyKeywords.filter { combinedTextLower.contains(it) }
        if (piracyHits.isNotEmpty()) {
            val penalty = (piracyHits.size * 24).coerceAtMost(48)
            safetyScore -= penalty
            copyrightFlags += CopyrightPreCheckFlag(
                title = "Copyright Bot Trigger စကားလုံး တွေ့ရှိ (${piracyHits.take(3).joinToString(", ")})",
                detail = "Full Movie / Free Download / တစ်ကားလုံး ကဲ့သို့ စကားလုံးများသည် Content ID နှင့် Platform Policy စစ်ဆေးမှုကို တိုက်ရိုက် နှိုးဆွတတ်ပါသည်။",
                severity = PreCheckSeverity.CRITICAL,
                fixHint = "'Recap', 'ဇာတ်လမ်းအကျဉ်း', 'သုံးသပ်ချက်' ဟု ပြောင်းသုံးပါ။",
            )
        }

        val rawBrandHits = rawBrandStudioKeywords.filter { combinedTextLower.contains(it) }
        val hasTransformativeSignal = transformativeContextKeywords.any { combinedTextLower.contains(it) }
        if (rawBrandHits.isNotEmpty()) {
            safetyScore -= if (hasTransformativeSignal) 8 else 18
            copyrightFlags += CopyrightPreCheckFlag(
                title = "Studio / Official Brand အမည် ပါဝင်နေသည် (${rawBrandHits.take(2).joinToString(", ")})",
                detail = "တရားဝင် Channel / Studio အမည်တိုက်ရိုက်သုံးပါက Impersonation သို့မဟုတ် Trademark Warning တက်နိုင်ပါသည်။",
                severity = if (hasTransformativeSignal) PreCheckSeverity.WARNING else PreCheckSeverity.CRITICAL,
                fixHint = "Studio အမည်ဖယ်ရှားပြီး ကိုယ်ပိုင် Channel Style / Recap Title သုံးပါ။",
            )
        }

        if (!hasTransformativeSignal && (title.isNotBlank() || body.isNotBlank())) {
            safetyScore -= 12
            copyrightFlags += CopyrightPreCheckFlag(
                title = "Transformative / Recap Context မရှင်းလင်းသေးပါ",
                detail = "မူရင်းဗီဒီယိုကို ပြန်လည်သုံးသပ်/အကျဉ်းချုပ်ကြောင်း (Recap / Review / Commentary) Title သို့မဟုတ် Description တွင် မဖော်ပြရသေးပါ။",
                severity = PreCheckSeverity.WARNING,
                fixHint = "Title သို့မဟုတ် Description တွင် 'Recap / ဇာတ်လမ်းသုံးသပ်ချက်' ထည့်ပါ။",
            )
        }

        if (!state.hasVoiceover) {
            safetyScore -= 30
            copyrightFlags += CopyrightPreCheckFlag(
                title = "မြန်မာ Voiceover (နောက်ခံအသံ) မပါဝင်ပါ",
                detail = "ကိုယ်ပိုင်/AI နောက်ခံစကားပြော မပါဘဲ မူရင်းအသံသီးသန့်တင်ပါက Audio Content ID Match နှင့် Reused Content Demonetization ဖြစ်နိုင်ခြေ အလွန်မြင့်မားသည်။",
                severity = PreCheckSeverity.CRITICAL,
                fixHint = "Mini Recap ၏ မြန်မာ Voiceover (သီဟ / နီလာ) ထည့်သွင်းပြီးမှ Export လုပ်ပါ။",
            )
        } else {
            copyrightFlags += CopyrightPreCheckFlag(
                title = "Transformative Voiceover ပါဝင်ပြီး",
                detail = "မူရင်းအသံအစား ဇာတ်လမ်းရှင်းပြ နောက်ခံစကားပြော ပါဝင်သဖြင့် Fair Use အတွက် အားသာချက် ရှိသည်။",
                severity = PreCheckSeverity.PASS,
            )
        }

        if (!state.hasVisualShield) {
            safetyScore -= 18
            copyrightFlags += CopyrightPreCheckFlag(
                title = "Visual Copyright Shield ပိတ်ထားသည်",
                detail = "Video Frame များကို Zoom / Mirror / Hardsub Mask / Border Shield မခံထားပါက Visual Fingerprint Match မိနိုင်သည်။",
                severity = PreCheckSeverity.WARNING,
                fixHint = "Timeline Editor ရှိ Copyright Shield Preset ကို ဖွင့်ထားပါ။",
            )
        } else {
            copyrightFlags += CopyrightPreCheckFlag(
                title = "Visual Shield Protection အသင့်ရှိသည်",
                detail = "Crop/Border/Watermark Transform ပါဝင်၍ Visual Content ID Match ဖြစ်နိုင်ခြေကို လျှော့ချပေးနိုင်သည်။",
                severity = PreCheckSeverity.PASS,
            )
        }

        if (!state.hasSubtitles) {
            safetyScore -= 8
            copyrightFlags += CopyrightPreCheckFlag(
                title = "မြန်မာစာတန်းထိုး (Subtitles) မပါသေးပါ",
                detail = "စာတန်းထိုး ပါဝင်ခြင်းသည် ပညာပေး/သုံးသပ်ချက် (Transformative Context) ကို ပိုခိုင်မာစေပြီး Silent Viewer Retention တက်စေသည်။",
                severity = PreCheckSeverity.INFO,
                fixHint = "Export မလုပ်မီ Burmese Subtitles ဖွင့်ပါ။",
            )
        }

        if (!state.includeFairUseDisclaimer && platform == PreCheckPlatform.YOUTUBE) {
            safetyScore -= 8
            copyrightFlags += CopyrightPreCheckFlag(
                title = "Fair Use Disclaimer မပါဝင်ပါ",
                detail = "YouTube တွင် Section 107 Fair Use / Transformative Commentary ရှင်းလင်းချက် ထည့်ထားခြင်းက Appeal & Review အတွက် အထောက်အကူပြုသည်။",
                severity = PreCheckSeverity.INFO,
                fixHint = "အောက်ပါ Safe Description Draft ကို ကူးယူအသုံးပြုပါ။",
            )
        }

        if (state.durationSec > 600 && !state.hasVisualShield) {
            safetyScore -= 8
            copyrightFlags += CopyrightPreCheckFlag(
                title = "ဗီဒီယိုကြာမြင့်ချိန် ရှည်လျားသည် (${state.durationSec / 60}m+)",
                detail = "၁၀ မိနစ်အထက် ဗီဒီယိုများတွင် ဆက်တိုက် Clip တစ်ခုတည်းကို ၅ စက္ကန့်ထက်ပို၍ မထည့်ဘဲ ဖြတ်တောက်ပြသသင့်သည်။",
                severity = PreCheckSeverity.WARNING,
                fixHint = "Auto Split သို့မဟုတ် Clip Cut < 5s စနစ် သုံးပါ။",
            )
        }

        val clampedSafety = safetyScore.coerceIn(0, 100)
        val hasCriticalFlag = copyrightFlags.any { it.severity == PreCheckSeverity.CRITICAL }
        val riskLevel = when {
            clampedSafety >= 78 && !hasCriticalFlag -> CopyrightRiskLevel.LOW
            clampedSafety >= 52 -> CopyrightRiskLevel.MEDIUM
            else -> CopyrightRiskLevel.HIGH
        }

        val readinessLabel = when {
            clampedCtr >= 75 && riskLevel == CopyrightRiskLevel.LOW ->
                "Upload တင်ရန် အသင့်ဖြစ်ပြီး Viral ဖြစ်နိုင်ခြေ မြင့်မားသည်"
            riskLevel == CopyrightRiskLevel.HIGH ->
                "Upload မတင်မီ Copyright အန္တရာယ်ရှိသော အချက်များကို အရင်ပြင်ဆင်ပါ"
            clampedCtr < 60 ->
                "Copyright စိတ်ချရသော်လည်း Click ဆွဲဆောင်နိုင်ရန် Title & Hook ကို အားဖြည့်ပါ"
            else ->
                "အခြေအနေကောင်း — အကြံပြုထားသော Title/Hook ဖြင့် ပိုမိုကောင်းမွန်အောင် ချိန်ညှိနိုင်သည်"
        }

        val cleanSeedTopic = extractCleanTopic(title, hook, body)
        val suggestedTitles = buildLocalSuggestedTitles(cleanSeedTopic, platform)
        val suggestedHooks = buildLocalSuggestedHooks(cleanSeedTopic, hook)
        val recommendedHashtags = buildRecommendedHashtags(parsedTags, platform, cleanSeedTopic)
        val safeDescription = buildSafeDescriptionDraft(
            topic = cleanSeedTopic,
            hook = hook.ifBlank { suggestedHooks.first() },
            hashtags = recommendedHashtags,
            includeDisclaimer = state.includeFairUseDisclaimer,
        )

        return ViralPreCheckReport(
            ctrScore = clampedCtr,
            copyrightSafetyScore = clampedSafety,
            overallReadinessLabel = readinessLabel,
            riskLevel = riskLevel,
            hookFeedback = hookFeedback,
            titleStrengths = titleStrengths.distinct(),
            titleWarnings = titleWarnings.distinct(),
            copyrightFlags = copyrightFlags,
            suggestedTitles = suggestedTitles,
            suggestedHooks = suggestedHooks,
            recommendedHashtags = recommendedHashtags,
            safeDescriptionDraft = safeDescription,
            usedAiDeepAnalysis = false,
        )
    }

    fun buildAiPrompt(state: ViralPreCheckState): String {
        val cleanedScript = state.descriptionOrScript.trim().take(2500)
        return """
            You are a senior Myanmar YouTube/TikTok/Facebook Reels viral strategist and Copyright Fair-Use compliance auditor.
            Analyze the creator's upcoming Recap upload metadata and return ONLY valid JSON (no markdown fences, no commentary outside JSON).

            Platform: ${state.platform.label} (max title chars: ${state.platform.maxTitleChars}, ideal: ${state.platform.idealTitleMinChars}-${state.platform.idealTitleMaxChars})
            Draft Title: "${state.draftTitle.trim()}"
            Opening 3s Hook: "${state.openingHook.trim()}"
            Script / Description: "$cleanedScript"
            Hashtags: "${state.hashtags.trim()}"
            Video Duration: ${state.durationSec}s
            Creator Safeguards Active -> Voiceover Narration: ${state.hasVoiceover}, Visual Copyright Shield: ${state.hasVisualShield}, Burmese Subtitles: ${state.hasSubtitles}, Fair-Use Disclaimer: ${state.includeFairUseDisclaimer}

            Return exact JSON object with these keys:
            {
              "ctrScore": 0-100 integer,
              "copyrightSafetyScore": 0-100 integer,
              "overallReadinessLabel": "concise Burmese summary verdict",
              "hookFeedback": "concise Burmese advice on improving the first 3 seconds hook",
              "titleStrengths": ["Burmese bullet 1", "Burmese bullet 2"],
              "titleWarnings": ["Burmese warning 1"],
              "copyrightFlags": [
                {"title": "Burmese flag title", "detail": "Burmese explanation", "severity": "PASS|INFO|WARNING|CRITICAL", "fixHint": "Burmese actionable fix"}
              ],
              "suggestedTitles": [
                {"styleLabel": "Mystery Hook", "title": "Natural high-CTR Burmese title <= ${state.platform.idealTitleMaxChars} chars (NO piracy terms like Full Movie/Download)", "estimatedCtrScore": 85-96, "reason": "Why it wins clicks in Burmese"},
                {"styleLabel": "Plot Twist", "title": "Natural high-CTR Burmese title", "estimatedCtrScore": 84-95, "reason": "Reason in Burmese"},
                {"styleLabel": "Safe Algorithmic", "title": "Natural Burmese recap title", "estimatedCtrScore": 80-92, "reason": "Reason in Burmese"}
              ],
              "suggestedHooks": [
                "Punchy 1-2 sentence Burmese 3-second opening voiceover hook",
                "Alternative urgent Burmese opening hook"
              ],
              "recommendedHashtags": ["#MovieRecapMM", "#မြန်မာဇာတ်လမ်းအကျဉ်း", "..."],
              "safeDescriptionDraft": "Ready-to-paste Burmese + English Fair Use description with hashtags"
            }
        """.trimIndent()
    }

    fun parseAiResponse(
        rawResponse: String,
        baselineState: ViralPreCheckState,
    ): ViralPreCheckReport {
        val localBaseline = analyzeLocally(baselineState)
        val cleaned = rawResponse.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        if (cleaned.isBlank()) {
            return localBaseline
        }

        val parsedCtr = extractJsonIntField(cleaned, "ctrScore")
            ?.coerceIn(0, 100)
            ?: localBaseline.ctrScore

        val rawSafety = extractJsonIntField(cleaned, "copyrightSafetyScore")
            ?.coerceIn(0, 100)
            ?: localBaseline.copyrightSafetyScore

        // Guardrail: never let AI overrate copyright safety when critical local triggers exist
        val hasLocalCritical = localBaseline.copyrightFlags.any { it.severity == PreCheckSeverity.CRITICAL }
        val guardedSafety = if (hasLocalCritical) {
            minOf(rawSafety, localBaseline.copyrightSafetyScore + 8).coerceIn(0, 69)
        } else {
            rawSafety
        }

        val readiness = extractJsonStringField(cleaned, "overallReadinessLabel")
            ?.takeIf { it.isNotBlank() }
            ?: localBaseline.overallReadinessLabel

        val hookFeedback = extractJsonStringField(cleaned, "hookFeedback")
            ?.takeIf { it.isNotBlank() }
            ?: localBaseline.hookFeedback

        val aiStrengths = extractJsonStringArray(cleaned, "titleStrengths")
            .ifEmpty { localBaseline.titleStrengths }
        val aiWarnings = extractJsonStringArray(cleaned, "titleWarnings")
            .ifEmpty { localBaseline.titleWarnings }

        val aiFlags = extractJsonObjectArray(cleaned, "copyrightFlags").mapNotNull { obj ->
            val title = extractJsonStringField(obj, "title")?.trim().orEmpty()
            val detail = extractJsonStringField(obj, "detail")?.trim().orEmpty()
            if (title.isBlank() && detail.isBlank()) return@mapNotNull null
            val severityStr = extractJsonStringField(obj, "severity")?.uppercase().orEmpty()
            val severity = when {
                severityStr.contains("CRIT") -> PreCheckSeverity.CRITICAL
                severityStr.contains("WARN") -> PreCheckSeverity.WARNING
                severityStr.contains("PASS") -> PreCheckSeverity.PASS
                else -> PreCheckSeverity.INFO
            }
            CopyrightPreCheckFlag(
                title = title.ifBlank { "Compliance Note" },
                detail = detail,
                severity = severity,
                fixHint = extractJsonStringField(obj, "fixHint")?.trim().orEmpty(),
            )
        }

        val mergedFlags = mergeCriticalFlags(
            localFlags = localBaseline.copyrightFlags,
            aiFlags = aiFlags,
        )

        val aiSuggestedTitles = extractJsonObjectArray(cleaned, "suggestedTitles").mapNotNull { obj ->
            val title = extractJsonStringField(obj, "title")?.trim().orEmpty()
            if (title.isBlank()) return@mapNotNull null
            ViralTitleSuggestion(
                styleLabel = extractJsonStringField(obj, "styleLabel")?.trim().orEmpty().ifBlank { "AI Suggestion" },
                title = title,
                estimatedCtrScore = (extractJsonIntField(obj, "estimatedCtrScore") ?: 88).coerceIn(60, 99),
                reason = extractJsonStringField(obj, "reason")?.trim().orEmpty().ifBlank { "မြန်မာပရိသတ်အကြိုက် High-CTR ခေါင်းစဉ်" },
            )
        }.ifEmpty { localBaseline.suggestedTitles }

        val aiHooks = extractJsonStringArray(cleaned, "suggestedHooks")
            .ifEmpty { localBaseline.suggestedHooks }

        val aiHashtags = extractJsonStringArray(cleaned, "recommendedHashtags")
            .map { tag -> if (tag.startsWith("#")) tag else "#$tag" }
            .distinct()
            .take(baselineState.platform.maxHashtags)
            .ifEmpty { localBaseline.recommendedHashtags }

        val aiDesc = extractJsonStringField(cleaned, "safeDescriptionDraft")
            ?.takeIf { it.isNotBlank() }
            ?: localBaseline.safeDescriptionDraft

        val anyCritical = mergedFlags.any { it.severity == PreCheckSeverity.CRITICAL }
        val finalRisk = when {
            guardedSafety >= 78 && !anyCritical -> CopyrightRiskLevel.LOW
            guardedSafety >= 52 -> CopyrightRiskLevel.MEDIUM
            else -> CopyrightRiskLevel.HIGH
        }

        return ViralPreCheckReport(
            ctrScore = parsedCtr,
            copyrightSafetyScore = guardedSafety,
            overallReadinessLabel = readiness,
            riskLevel = finalRisk,
            hookFeedback = hookFeedback,
            titleStrengths = aiStrengths,
            titleWarnings = aiWarnings,
            copyrightFlags = mergedFlags,
            suggestedTitles = aiSuggestedTitles,
            suggestedHooks = aiHooks,
            recommendedHashtags = aiHashtags,
            safeDescriptionDraft = aiDesc,
            usedAiDeepAnalysis = true,
        )
    }

    private fun mergeCriticalFlags(
        localFlags: List<CopyrightPreCheckFlag>,
        aiFlags: List<CopyrightPreCheckFlag>,
    ): List<CopyrightPreCheckFlag> {
        if (aiFlags.isEmpty()) return localFlags
        val localCritical = localFlags.filter { it.severity == PreCheckSeverity.CRITICAL }
        val merged = (localCritical + aiFlags).distinctBy { it.title.lowercase().take(28) }
        return merged.take(8)
    }

    private fun extractCleanTopic(title: String, hook: String, body: String): String {
        val raw = title.ifBlank { hook }.ifBlank {
            body.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        }.trim()
        if (raw.isBlank()) return "လျှို့ဝှက်ဇာတ်လမ်း"
        var sanitized = raw
        (highRiskPiracyKeywords + rawBrandStudioKeywords + spamClickbaitKeywords).forEach { bad ->
            sanitized = sanitized.replace(Regex(Regex.escape(bad), RegexOption.IGNORE_CASE), " ")
        }
        sanitized = sanitized.replace(Regex("""#\S+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return sanitized.take(48).ifBlank { "စိတ်လှုပ်ရှားဖွယ် ဇာတ်လမ်း" }
    }

    private fun buildLocalSuggestedTitles(
        topic: String,
        platform: PreCheckPlatform,
    ): List<ViralTitleSuggestion> {
        val core = topic.trim().trimEnd('?', '!', '|', '-')
        val options = listOf(
            ViralTitleSuggestion(
                styleLabel = "Mystery Hook",
                title = "ဘာကြောင့် သူတို့အားလုံး ဖုံးကွယ်ထားကြတာလဲ? | $core (မြန်မာစကားပြော Recap)",
                estimatedCtrScore = 91,
                reason = "မေးခွန်း + Mystery Conflict ဖြင့် Click-Through Rate ကို မြှင့်တင်ပေးပြီး Fair-Use Context ရှင်းလင်းသည်။",
            ),
            ViralTitleSuggestion(
                styleLabel = "Plot Twist",
                title = "မထင်မှတ်ထားတဲ့ နောက်ဆုံးအလှည့်အပြောင်း — $core ဇာတ်လမ်းအကျဉ်း",
                estimatedCtrScore = 88,
                reason = "အဆုံးသတ်အပေါ် စပ်စုချင်စိတ်ဖြစ်စေပြီး Piracy/Full Movie Trigger စကားလုံးများ လုံးဝမပါဝင်ပါ။",
            ),
            ViralTitleSuggestion(
                styleLabel = "Safe Clean Recap",
                title = "$core — အစအဆုံး ဇာတ်လမ်းသုံးသပ်ချက် | Mini Recap",
                estimatedCtrScore = 83,
                reason = "${platform.label} Algorithm နှင့် Copyright Bot များအတွက် စိတ်ချရဆုံး ဖွဲ့စည်းပုံ ဖြစ်သည်။",
            ),
        )
        return options.map { s ->
            if (s.title.length > platform.maxTitleChars) {
                s.copy(title = s.title.take(platform.maxTitleChars - 1).trimEnd() + "…")
            } else {
                s
            }
        }
    }

    private fun buildLocalSuggestedHooks(
        topic: String,
        existingHook: String,
    ): List<String> {
        val hook1 = "ပထမ ၃ စက္ကန့်အတွင်းမှာတင် $topic ထဲက မထင်မှတ်ထားတဲ့ လျှို့ဝှက်ချက်ကြီး ပေါ်သွားခဲ့ပါတယ် — ဘာတွေဆက်ဖြစ်မလဲ ကြည့်လိုက်ရအောင်!"
        val hook2 = "သာမန်လူတစ်ယောက်လို့ ထင်ရပေမယ့် နောက်ကွယ်မှာ အားလုံးကို ပြောင်းလဲပစ်မယ့် အစီအစဉ်ရှိနေတာကို ဘယ်သူမှ မသိခဲ့ကြပါဘူး..."
        return if (existingHook.isNotBlank() && existingHook.length >= 25) {
            listOf(hook1, hook2)
        } else {
            listOf(hook1, hook2)
        }
    }

    private fun buildRecommendedHashtags(
        existingTags: List<String>,
        platform: PreCheckPlatform,
        topic: String,
    ): List<String> {
        val base = when (platform) {
            PreCheckPlatform.YOUTUBE -> listOf(
                "#MovieRecapMM",
                "#ဇာတ်လမ်းအကျဉ်း",
                "#MyanmarRecap",
                "#MovieReviewMM",
                "#StoryTelling",
            )
            PreCheckPlatform.TIKTOK_REELS -> listOf(
                "#MovieRecapMM",
                "#RecapMyanmar",
                "#ဇာတ်လမ်းတို",
                "#TikTokRecap",
                "#FYPMyanmar",
            )
            PreCheckPlatform.FACEBOOK_REELS -> listOf(
                "#MovieRecapMM",
                "#မြန်မာဇာတ်လမ်းအကျဉ်း",
                "#FBReelsMM",
                "#MovieReview",
                "#StoryRecap",
            )
        }
        val cleanExisting = existingTags.filter { tag ->
            val lower = tag.lowercase()
            !lower.contains("fullmovie") && !lower.contains("freedownload") && !lower.contains("1080p")
        }
        val topicTag = topic.split(" ")
            .firstOrNull { it.length in 3..14 && it.all { ch -> ch.isLetterOrDigit() } }
            ?.let { "#${it}Recap" }
        return (cleanExisting + listOfNotNull(topicTag) + base)
            .distinctBy { it.lowercase() }
            .take(platform.maxHashtags)
    }

    private fun buildSafeDescriptionDraft(
        topic: String,
        hook: String,
        hashtags: List<String>,
        includeDisclaimer: Boolean,
    ): String {
        return buildString {
            appendLine("🎬 $topic — မြန်မာစကားပြော ဇာတ်လမ်းအကျဉ်း & သုံးသပ်ချက်")
            appendLine()
            appendLine(hook)
            appendLine()
            if (includeDisclaimer) {
                appendLine("⚖️ Fair Use Disclaimer:")
                appendLine("This video is a transformative commentary, review, and Burmese storytelling recap produced for educational and entertainment purposes under Fair Use (Section 107 of the Copyright Act). All original visual materials belong to their respective owners.")
                appendLine()
            }
            if (hashtags.isNotEmpty()) {
                append(hashtags.joinToString(" "))
            }
        }.trim()
    }

    private fun extractHashtags(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return Regex("""#[\p{L}\p{M}0-9_]+""")
            .findAll(raw)
            .map { it.value }
            .toList()
    }

    // -------------------------------------------------------------------------
    // Pure-Kotlin Lightweight JSON Field Extractors (Android + JVM Test Safe)
    // -------------------------------------------------------------------------

    internal fun extractJsonStringField(json: String, fieldName: String): String? {
        val pattern = Regex(""""${Regex.escape(fieldName)}"\s*:\s*"((?:\\.|[^"\\])*)"""")
        val match = pattern.find(json) ?: return null
        return unescapeJson(match.groupValues[1])
    }

    internal fun extractJsonIntField(json: String, fieldName: String): Int? {
        val pattern = Regex(""""${Regex.escape(fieldName)}"\s*:\s*(-?\d+)""")
        return pattern.find(json)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    internal fun extractJsonStringArray(json: String, fieldName: String): List<String> {
        val arrayBody = extractJsonBracketSlice(json, fieldName, '[', ']') ?: return emptyList()
        val itemRegex = Regex(""""((?:\\.|[^"\\])*)"""")
        return itemRegex.findAll(arrayBody)
            .map { unescapeJson(it.groupValues[1]).trim() }
            .filter { it.isNotBlank() }
            .toList()
    }

    internal fun extractJsonObjectArray(json: String, fieldName: String): List<String> {
        val arrayBody = extractJsonBracketSlice(json, fieldName, '[', ']') ?: return emptyList()
        val objects = mutableListOf<String>()
        var i = 0
        var depth = 0
        var inQuotes = false
        var objStart = -1
        while (i < arrayBody.length) {
            val ch = arrayBody[i]
            if (ch == '\\' && inQuotes && i + 1 < arrayBody.length) {
                i += 2
                continue
            }
            if (ch == '"') {
                inQuotes = !inQuotes
            } else if (!inQuotes) {
                if (ch == '{') {
                    if (depth == 0) objStart = i
                    depth++
                } else if (ch == '}') {
                    depth--
                    if (depth == 0 && objStart >= 0) {
                        objects += arrayBody.substring(objStart, i + 1)
                        objStart = -1
                    }
                }
            }
            i++
        }
        return objects
    }

    private fun extractJsonBracketSlice(
        json: String,
        fieldName: String,
        openChar: Char,
        closeChar: Char,
    ): String? {
        val keyRegex = Regex(""""${Regex.escape(fieldName)}"\s*:\s*""")
        val keyMatch = keyRegex.find(json) ?: return null
        var idx = keyMatch.range.last + 1
        while (idx < json.length && json[idx].isWhitespace()) idx++
        if (idx >= json.length || json[idx] != openChar) return null
        var depth = 0
        var inQuotes = false
        val start = idx
        while (idx < json.length) {
            val ch = json[idx]
            if (ch == '\\' && inQuotes && idx + 1 < json.length) {
                idx += 2
                continue
            }
            if (ch == '"') {
                inQuotes = !inQuotes
            } else if (!inQuotes) {
                if (ch == openChar) depth++
                else if (ch == closeChar) {
                    depth--
                    if (depth == 0) {
                        return json.substring(start, idx + 1)
                    }
                }
            }
            idx++
        }
        return null
    }

    private fun unescapeJson(raw: String): String {
        if (!raw.contains('\\')) return raw
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                val next = raw[i + 1]
                when (next) {
                    '"' -> { sb.append('"'); i += 2 }
                    '\\' -> { sb.append('\\'); i += 2 }
                    '/' -> { sb.append('/'); i += 2 }
                    'b' -> { sb.append('\b'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'u' -> {
                        if (i + 5 < raw.length) {
                            val hex = raw.substring(i + 2, i + 6).toIntOrNull(16)
                            if (hex != null) {
                                sb.append(hex.toChar())
                                i += 6
                                continue
                            }
                        }
                        sb.append(next)
                        i += 2
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }
}
