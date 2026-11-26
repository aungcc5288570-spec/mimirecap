package com.example.data

import com.example.model.AutoSocialKit
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.SocialPlatformPreset

/**
 * Builds structured AI prompts, parses JSON/text social-kit responses in pure Kotlin,
 * and produces labeled offline Demo templates when no API key is configured.
 */
object AutoSocialKitGenerator {

    fun buildPrompt(
        sourceTitle: String,
        scriptText: String,
        platform: SocialPlatformPreset,
        targetLanguage: RecapTargetLanguage,
    ): String = buildString {
        append("You are an expert viral social media strategist for Mini Recap. ")
        append("Platform: ${platform.label} (${platform.aspectHint}). ")
        append("Target language: ${targetLanguage.promptName}. ")
        append("Respond ONLY with a valid raw JSON object (no markdown fences) with exact keys:\n")
        append("{\n")
        append("  \"titles\": [\"title 1\", \"title 2\", \"title 3\"],\n")
        append("  \"openingHook\": \"one punchy 3-second spoken opening line\",\n")
        append("  \"thumbnailTexts\": [\"2-4 WORD IMPACT\", \"SECOND BADGE\", \"THIRD BADGE\"],\n")
        append("  \"captionPost\": \"short engaging 2-sentence social description with CTA\",\n")
        append("  \"hashtags\": [\"#tag1\", \"#tag2\", \"#tag3\", \"#tag4\", \"#tag5\", \"#tag6\", \"#tag7\", \"#tag8\"]\n")
        append("}\n\n")
        append("Source title: \"$sourceTitle\"\n")
        append("Recap script excerpt:\n\"\"\"\n${scriptText.trim().take(4500)}\n\"\"\"")
    }

    /**
     * Parses AI model JSON output (tolerating markdown code fences and surrounding prose)
     * into an [AutoSocialKit]. Falls back cleanly to line extraction if partial JSON/text.
     */
    fun parseAiSocialKitResponse(
        rawResponse: String,
        fallbackTitle: String,
        platform: SocialPlatformPreset,
        targetLanguage: RecapTargetLanguage,
    ): AutoSocialKit {
        val unfenced = stripCodeFences(rawResponse)
        val jsonObject = extractBalancedObject(unfenced) ?: unfenced

        val titles = extractJsonStringArray(jsonObject, "titles")
            .ifEmpty { listOfNotNull(extractJsonString(jsonObject, "title")) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)

        val openingHook = extractJsonString(jsonObject, "openingHook")
            ?: extractJsonString(jsonObject, "hook")
            ?: ""

        val thumbnailTexts = extractJsonStringArray(jsonObject, "thumbnailTexts")
            .ifEmpty { listOfNotNull(extractJsonString(jsonObject, "thumbnailText")) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(4)

        val captionPost = extractJsonString(jsonObject, "captionPost")
            ?: extractJsonString(jsonObject, "caption")
            ?: extractJsonString(jsonObject, "description")
            ?: ""

        val rawTags = extractJsonStringArray(jsonObject, "hashtags")
            .ifEmpty {
                Regex("""#[\p{L}\p{N}_]+""").findAll(rawResponse).map { it.value }.toList()
            }
        val hashtags = normalizeHashtags(rawTags, targetLanguage, platform)

        val finalTitles = titles.ifEmpty {
            listOf(fallbackTitle.ifBlank { "Mini Recap Highlight" })
        }
        val finalHook = openingHook.ifBlank {
            rawResponse.lineSequence().map { it.trim() }.firstOrNull {
                it.isNotEmpty() && !it.startsWith("{") && !it.startsWith("[") && !it.startsWith("`")
            }.orEmpty()
        }
        val finalThumbs = thumbnailTexts.ifEmpty {
            defaultThumbnailBadges(targetLanguage)
        }

        return AutoSocialKit(
            titles = finalTitles,
            openingHook = finalHook,
            thumbnailTexts = finalThumbs,
            captionPost = captionPost.ifBlank { finalHook },
            hashtags = hashtags,
            platform = platform,
            targetLanguage = targetLanguage,
            isAiGenerated = true,
        )
    }

    /**
     * Builds an instant Demo Social Kit from the generated [RecapResult] when no AI key is active.
     */
    fun buildDemoKit(
        result: RecapResult,
        platform: SocialPlatformPreset,
    ): AutoSocialKit {
        val cleanTitle = result.sourceTitle.trim().ifEmpty { result.toolUsed.title }
        val firstLine = result.paragraphs.firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(140)
            .orEmpty()

        val titles: List<String>
        val hook: String
        val thumbs: List<String>
        val caption: String

        if (result.targetLanguage == RecapTargetLanguage.MYANMAR) {
            titles = when (platform) {
                SocialPlatformPreset.YOUTUBE_LONG -> listOf(
                    "$cleanTitle — အပြည့်အစုံ ဇာတ်လမ်းအနှစ်ချုပ် (Burmese Recap)",
                    "မထင်မှတ်ထားတဲ့ အလှည့်အပြောင်း | $cleanTitle ရှင်းတမ်း",
                    "$cleanTitle ကို မိနစ်ပိုင်းအတွင်း အလွယ်တကူ နားလည်စေမည့် Recap",
                )
                SocialPlatformPreset.TIKTOK_REELS -> listOf(
                    "၃ စက္ကန့်အတွင်း စိတ်ဝင်စားသွားမယ့် $cleanTitle 🔥",
                    "$cleanTitle ရဲ့ အဓိကဇာတ်ကွက် အနှစ်ချုပ်",
                    "ဒီအပိုင်းကို မလွတ်တမ်းကြည့်သင့်တဲ့ $cleanTitle",
                )
                SocialPlatformPreset.FACEBOOK_RECAP -> listOf(
                    "$cleanTitle — ကြည့်ရှုသူတိုင်း နှစ်သက်မယ့် မြန်မာစကားပြေ Recap",
                    "ဇာတ်လမ်းအစအဆုံး ရင်ခုန်စရာ $cleanTitle ဇာတ်ကြောင်း",
                    "$cleanTitle ၏ အရေးကြီးဆုံး အခန်းကဏ္ဍများ စုစည်းမှု",
                )
            }
            hook = if (firstLine.isNotBlank()) {
                "\"$firstLine\" — ဒီဇာတ်လမ်းရဲ့ နောက်ကွယ်က လျှို့ဝှက်ချက်ကို အတူတူ ကြည့်လိုက်ရအောင်!"
            } else {
                "ပထမ ၃ စက္ကန့်မှာပဲ ရင်ခုန်သွားစေမယ့် \"$cleanTitle\" ရဲ့ အဓိကဇာတ်ကွက်ကို ပြောပြပေးမယ်!"
            }
            thumbs = listOf("လျှို့ဝှက်ချက်ပေါ်ပြီ!", "100% RECAP", "မထင်မှတ်တဲ့အဆုံးသတ်")
            caption = "🎬 $cleanTitle (${SrtFormatter.formatDurationReadable(result.durationMs)})\n" +
                "မြန်မာစကားပြေ ဇာတ်လမ်းအနှစ်ချုပ်နှင့် စာတန်းထိုးအပြည့်အစုံ — ကြိုက်နှစ်သက်ပါက Like & Share လုပ်ပေးပါဦး!"
        } else {
            titles = listOf(
                "$cleanTitle — Complete Story Recap & Breakdown",
                "The Hidden Twist Behind $cleanTitle Explained",
                "Everything You Need to Know: $cleanTitle (${platform.label})",
            )
            hook = if (firstLine.isNotBlank()) {
                "$firstLine — here is why this moment changes everything."
            } else {
                "Stop scrolling! Here is the wildest twist inside $cleanTitle in under a minute."
            }
            thumbs = defaultThumbnailBadges(result.targetLanguage)
            caption = "Watch the full ${result.targetLanguage.promptName} recap for $cleanTitle. Save & share for part 2!"
        }

        val hashtags = normalizeHashtags(emptyList(), result.targetLanguage, platform, cleanTitle)

        return AutoSocialKit(
            titles = titles,
            openingHook = hook,
            thumbnailTexts = thumbs,
            captionPost = caption,
            hashtags = hashtags,
            platform = platform,
            targetLanguage = result.targetLanguage,
            isAiGenerated = false,
        )
    }

    internal fun normalizeHashtags(
        rawTags: List<String>,
        targetLanguage: RecapTargetLanguage,
        platform: SocialPlatformPreset,
        sourceTitle: String = "",
    ): List<String> {
        val cleaned = rawTags
            .map { tag ->
                val bare = tag.trim().removePrefix("#").replace(Regex("""[^\p{L}\p{N}_]"""), "")
                if (bare.isNotEmpty()) "#$bare" else ""
            }
            .filter { it.length > 1 }
            .toMutableList()

        val defaults = buildList {
            add("#MiniRecap")
            if (targetLanguage == RecapTargetLanguage.MYANMAR) {
                add("#MyanmarRecap")
                add("#MovieRecapMM")
            } else {
                add("#Recap")
                add("#StoryExplained")
            }
            when (platform) {
                SocialPlatformPreset.YOUTUBE_LONG -> {
                    add("#YouTubeRecap")
                    add("#MovieSummary")
                }
                SocialPlatformPreset.TIKTOK_REELS -> {
                    add("#TikTokRecap")
                    add("#Reels")
                    add("#ViralShorts")
                }
                SocialPlatformPreset.FACEBOOK_RECAP -> {
                    add("#FacebookReels")
                    add("#StoryTime")
                }
            }
            val titleSlug = sourceTitle.replace(Regex("""[^\p{L}\p{N}]"""), "").take(18)
            if (titleSlug.length >= 3) {
                add("#$titleSlug")
            }
        }

        for (tag in defaults) {
            if (cleaned.size >= 8) break
            if (cleaned.none { it.equals(tag, ignoreCase = true) }) {
                cleaned += tag
            }
        }
        return cleaned.distinctBy { it.lowercase() }.take(12)
    }

    private fun defaultThumbnailBadges(lang: RecapTargetLanguage): List<String> =
        if (lang == RecapTargetLanguage.MYANMAR) {
            listOf("အံ့ဩစရာ!", "FULL RECAP", "လှည့်ကွက်")
        } else {
            listOf("SHOCKING TWIST!", "FULL RECAP", "DON'T MISS THIS")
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

    private fun extractJsonString(json: String, key: String): String? {
        val keyRegex = Regex(""""${Regex.escape(key)}"\s*:\s*""")
        val m = keyRegex.find(json) ?: return null
        val idx = m.range.last + 1
        if (idx >= json.length || json[idx] != '"') return null
        return readQuotedJsonString(json, idx)?.first?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun extractJsonStringArray(json: String, key: String): List<String> {
        val keyRegex = Regex(""""${Regex.escape(key)}"\s*:\s*\[""")
        val m = keyRegex.find(json) ?: return emptyList()
        var pos = m.range.last + 1
        val out = mutableListOf<String>()
        while (pos < json.length) {
            when (val ch = json[pos]) {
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
                val next = src[i + 1]
                when (next) {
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
