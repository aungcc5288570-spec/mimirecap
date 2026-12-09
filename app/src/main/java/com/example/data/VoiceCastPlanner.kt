package com.example.data

import com.example.model.BurmeseVoiceProfile
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePresets
import java.util.Locale

enum class VoiceCastRole {
    NARRATOR_BASE,
    STORY_WARM,
    ACTION_HERO,
    VILLAIN_DARK,
    ELDER_SAGE,
    FEMALE_SWEET,
    FEMALE_DRAMA,
    FEMALE_LIVELY,
    CINEMA_BASS,
    FEMALE_CHILL,
    FEMALE_NEWS,
    MALE_SOFT,
    MALE_NEWS,
}

data class CastParagraphAssignment(
    val paragraphIndex: Int,
    val text: String,
    val role: VoiceCastRole,
    val config: NeuralVoiceConfig,
    val profile: BurmeseVoiceProfile,
    val devicePitchMultiplier: Float = 1.0f,
    val deviceRateMultiplier: Float = 1.0f,
)

/**
 * Automatically assigns contrasting Burmese character voices across recap paragraphs/lines when
 * Auto Multi-Voice Cast mode is enabled, while keeping single-voice selection intact when disabled.
 */
object VoiceCastPlanner {

    private val femaleDialogueMarkers = listOf(
        "သူမ", "မိန်းကလေး", "ကောင်မလေး", "မမ", "သမီး", "အမေ", "ညီမ",
        "မင်းသမီး", "နီလာ", "မေသူ", "ချစ်သူ", "girl", "she said", "her voice",
    )

    private val maleDialogueMarkers = listOf(
        "မင်းသား", "ကောင်လေး", "အစ်ကို", "ကိုကို", "လူငယ်", "ဘုရင်",
        "he said", "his voice", "boy",
    )

    private val villainDarkMarkers = listOf(
        "ဗီလိန်", "လူကြမ်း", "ခြိမ်းခြောက်", "သတ်", "လျှို့ဝှက်", "အမှောင်",
        "သစ္စာဖောက်", "မကောင်းဆိုးဝါး", "ကြောက်", "အန္တရာယ်", "villain", "killer", "monster",
    )

    private val elderSageMarkers = listOf(
        "ဦးကြီး", "အဘိုး", "ဆရာကြီး", "ဘုရင်", "ရှေးတုန်းက", "သမိုင်း",
        "ပညာရှိ", "အဖေ", "grandfather", "elder", "master",
    )

    private val actionHeroMarkers = listOf(
        "တိုက်ခိုက်", "ပေါက်ကွဲ", "သေနတ်", "ပြေး", "လက်သီး", "မောင်းနှင်",
        "စစ်တိုက်", "ခုန်", "အပြင်းအထန်", "action", "fight", "battle", "chase", "!",
    )

    private val dramaEmotionMarkers = listOf(
        "ငို", "မျက်ရည်", "ဝမ်းနည်း", "နှလုံးသား", "ခံစား", "ကြေကွဲ",
        "နာကျင်", "တောင်းပန်", "sad", "tears", "cry", "heartbreak",
    )

    private val livelyHookMarkers = listOf(
        "မင်္ဂလာပါ", "ကြည့်ရအောင်", "အံ့ဩ", "တကယ်တော့", "နောက်ဆုံးတော့",
        "မထင်မှတ်", "စိတ်ဝင်စား", "wow", "twist", "surprise",
    )

    private val newsDocMarkers = listOf(
        "သတင်း", "မှတ်တမ်း", "အစီရင်ခံ", "ပထမဦးစွာ", "အချက်အလက်", "report", "documentary",
    )

    private val quotationRegex = Regex("[\"\u201C\u201D'\u2018\u2019「」].+?[\"\u201C\u201D'\u2018\u2019「」]")
    private val sentenceBreakRegex = Regex("""(?<=[။.!?][”’"')」]?)\s+|(?<=။)(?=[^\s”’"')」])""")

    /**
     * Splits raw paragraphs into natural spoken beats so multi-sentence paragraphs switch
     * voices line-by-line / sentence-by-sentence when Multi-Voice Cast is enabled.
     */
    fun splitIntoCastBeats(
        paragraphs: List<String>,
        varietyCastEnabled: Boolean,
        maxChars: Int = 360,
    ): List<String> {
        val rawLines = paragraphs
            .flatMap { it.split(Regex("""\r?\n+""")) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (rawLines.isEmpty()) return emptyList()

        if (!varietyCastEnabled) {
            return rawLines.flatMap { line ->
                EdgeFreeTtsClient.splitTextForFreeTts(line, maxChars = maxChars).ifEmpty { listOf(line) }
            }
        }

        val sentenceBeats = mutableListOf<String>()
        rawLines.forEach { line ->
            val split = line.split(sentenceBreakRegex)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (split.size <= 1) {
                sentenceBeats += line
            } else {
                var idx = 0
                while (idx < split.size) {
                    val current = split[idx]
                    val hasExplicitQuote = quotationRegex.containsMatchIn(current)
                    if (current.length < 16 && !hasExplicitQuote && idx + 1 < split.size) {
                        val merged = "$current ${split[idx + 1]}".trim()
                        sentenceBeats += merged
                        idx += 2
                    } else if (current.length < 12 && !hasExplicitQuote && sentenceBeats.isNotEmpty()) {
                        sentenceBeats[sentenceBeats.lastIndex] = "${sentenceBeats.last()} $current".trim()
                        idx++
                    } else {
                        sentenceBeats += current
                        idx++
                    }
                }
            }
        }

        val clauseExpandedBeats = sentenceBeats.flatMap { beat ->
            splitLongClauseOrQuoteBeat(beat)
        }

        return clauseExpandedBeats.flatMap { beat ->
            EdgeFreeTtsClient.splitTextForFreeTts(beat, maxChars = maxChars).ifEmpty { listOf(beat) }
        }
    }

    private val clauseOrQuoteBreakRegex = Regex("""(?<=၊)\s*|(?<=[\u201D”"])\s+|(?=\s+[\u201C“"])""")

    private fun splitLongClauseOrQuoteBeat(beat: String): List<String> {
        val trimmed = beat.trim()
        if (trimmed.length <= 115) return listOf(trimmed)
        val rawParts = trimmed.split(clauseOrQuoteBreakRegex)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (rawParts.size <= 1) return listOf(trimmed)

        val mergedParts = mutableListOf<String>()
        rawParts.forEach { part ->
            if (mergedParts.isNotEmpty() && (mergedParts.last().length < 28 || part.length < 24)) {
                mergedParts[mergedParts.lastIndex] = "${mergedParts.last()} $part".trim()
            } else {
                mergedParts += part
            }
        }
        return if (mergedParts.size >= 2) mergedParts else listOf(trimmed)
    }

    fun planParagraphCast(
        paragraphs: List<String>,
        baseConfig: NeuralVoiceConfig,
        baseProfile: BurmeseVoiceProfile,
        varietyCastEnabled: Boolean,
    ): List<CastParagraphAssignment> {
        val cleaned = paragraphs.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return emptyList()
        if (!varietyCastEnabled) {
            return cleaned.mapIndexed { idx, para ->
                CastParagraphAssignment(
                    paragraphIndex = idx,
                    text = para,
                    role = VoiceCastRole.NARRATOR_BASE,
                    config = baseConfig,
                    profile = baseProfile,
                )
            }
        }

        // Strict alternating Male <-> Female pool spanning all 14 Burmese Edge personas so every
        // consecutive line shifts speaker gender and vocal timbre even on plain narrative scripts.
        val rotationPool = if (baseProfile == BurmeseVoiceProfile.THIHA) {
            listOf(
                VoiceCastRole.FEMALE_LIVELY,
                VoiceCastRole.STORY_WARM,
                VoiceCastRole.FEMALE_SWEET,
                VoiceCastRole.ACTION_HERO,
                VoiceCastRole.FEMALE_DRAMA,
                VoiceCastRole.CINEMA_BASS,
                VoiceCastRole.FEMALE_CHILL,
                VoiceCastRole.MALE_SOFT,
                VoiceCastRole.FEMALE_NEWS,
                VoiceCastRole.MALE_NEWS,
                VoiceCastRole.ELDER_SAGE,
                VoiceCastRole.VILLAIN_DARK,
            )
        } else {
            listOf(
                VoiceCastRole.STORY_WARM,
                VoiceCastRole.FEMALE_LIVELY,
                VoiceCastRole.ACTION_HERO,
                VoiceCastRole.FEMALE_SWEET,
                VoiceCastRole.CINEMA_BASS,
                VoiceCastRole.FEMALE_DRAMA,
                VoiceCastRole.MALE_SOFT,
                VoiceCastRole.FEMALE_CHILL,
                VoiceCastRole.MALE_NEWS,
                VoiceCastRole.FEMALE_NEWS,
                VoiceCastRole.VILLAIN_DARK,
                VoiceCastRole.ELDER_SAGE,
            )
        }

        var previousVoiceKey = ""
        var previousProfile: BurmeseVoiceProfile? = null
        var neutralRotationCursor = 0

        return cleaned.mapIndexed { idx, para ->
            val detected = detectRoleForParagraph(para, idx, baseProfile)
            var role = when {
                idx == 0 && detected == VoiceCastRole.NARRATOR_BASE -> VoiceCastRole.NARRATOR_BASE
                detected == VoiceCastRole.NARRATOR_BASE -> {
                    val picked = rotationPool[neutralRotationCursor % rotationPool.size]
                    neutralRotationCursor++
                    picked
                }
                else -> detected
            }

            var resolved = applyRoleToConfig(role, baseConfig, baseProfile)
            var voiceKey = resolveVoiceDedupeKey(role, resolved.first, resolved.second)
            val isNeutralTurn = detected == VoiceCastRole.NARRATOR_BASE
            if (idx > 0 && (voiceKey == previousVoiceKey || (isNeutralTurn && resolved.second == previousProfile))) {
                val contrastingCandidate = rotationPool.firstOrNull { candidate ->
                    val probe = applyRoleToConfig(candidate, baseConfig, baseProfile)
                    val candidateKey = resolveVoiceDedupeKey(candidate, probe.first, probe.second)
                    candidateKey != previousVoiceKey && probe.second != previousProfile
                } ?: rotationPool.firstOrNull { candidate ->
                    val probe = applyRoleToConfig(candidate, baseConfig, baseProfile)
                    resolveVoiceDedupeKey(candidate, probe.first, probe.second) != previousVoiceKey
                }
                if (contrastingCandidate != null) {
                    role = contrastingCandidate
                    resolved = applyRoleToConfig(role, baseConfig, baseProfile)
                    voiceKey = resolveVoiceDedupeKey(role, resolved.first, resolved.second)
                }
            }
            previousVoiceKey = voiceKey
            previousProfile = resolved.second
            val deviceTuning = deviceTimbreForRole(role)
            CastParagraphAssignment(
                paragraphIndex = idx,
                text = para,
                role = role,
                config = resolved.first,
                profile = resolved.second,
                devicePitchMultiplier = deviceTuning.first,
                deviceRateMultiplier = deviceTuning.second,
            )
        }
    }

    private fun resolveVoiceDedupeKey(
        role: VoiceCastRole,
        config: NeuralVoiceConfig,
        profile: BurmeseVoiceProfile,
    ): String {
        return when (config.engine) {
            NeuralVoiceEngineType.DEVICE_TTS,
            NeuralVoiceEngineType.ELEVENLABS,
            NeuralVoiceEngineType.FISH_AUDIO -> "${profile.name}:${role.name}"
            else -> "${profile.name}:${config.effectiveVoiceId(profile)}"
        }
    }

    fun detectRoleForParagraph(
        text: String,
        index: Int,
        baseProfile: BurmeseVoiceProfile,
    ): VoiceCastRole {
        val lower = text.lowercase(Locale.US)
        val hasQuote = quotationRegex.containsMatchIn(text) ||
            lower.contains("ပြောလိုက်") || lower.contains("မေးလိုက်") || lower.contains("အော်ပြော")

        if (villainDarkMarkers.any { lower.contains(it) }) {
            return VoiceCastRole.VILLAIN_DARK
        }
        if (elderSageMarkers.any { lower.contains(it) }) {
            return VoiceCastRole.ELDER_SAGE
        }
        if (femaleDialogueMarkers.any { lower.contains(it) }) {
            return if (dramaEmotionMarkers.any { lower.contains(it) }) {
                VoiceCastRole.FEMALE_DRAMA
            } else {
                VoiceCastRole.FEMALE_SWEET
            }
        }
        if (actionHeroMarkers.any { lower.contains(it) }) {
            return VoiceCastRole.ACTION_HERO
        }
        if (dramaEmotionMarkers.any { lower.contains(it) }) {
            return if (baseProfile == BurmeseVoiceProfile.NILA || index % 2 == 1) {
                VoiceCastRole.FEMALE_DRAMA
            } else {
                VoiceCastRole.MALE_SOFT
            }
        }
        if (newsDocMarkers.any { lower.contains(it) }) {
            return if (index % 2 == 0) VoiceCastRole.MALE_NEWS else VoiceCastRole.FEMALE_NEWS
        }
        if (livelyHookMarkers.any { lower.contains(it) }) {
            return VoiceCastRole.FEMALE_LIVELY
        }
        if (hasQuote) {
            return when {
                maleDialogueMarkers.any { lower.contains(it) } -> {
                    if (index % 2 == 0) VoiceCastRole.MALE_SOFT else VoiceCastRole.ACTION_HERO
                }
                index % 2 == 0 -> VoiceCastRole.FEMALE_SWEET
                else -> VoiceCastRole.ACTION_HERO
            }
        }
        return VoiceCastRole.NARRATOR_BASE
    }

    private fun deviceTimbreForRole(role: VoiceCastRole): Pair<Float, Float> = when (role) {
        VoiceCastRole.NARRATOR_BASE -> 1.00f to 1.00f
        VoiceCastRole.STORY_WARM -> 0.94f to 0.94f
        VoiceCastRole.ACTION_HERO -> 1.12f to 1.12f
        VoiceCastRole.VILLAIN_DARK -> 0.78f to 0.88f
        VoiceCastRole.ELDER_SAGE -> 0.86f to 0.87f
        VoiceCastRole.CINEMA_BASS -> 0.82f to 0.91f
        VoiceCastRole.MALE_SOFT -> 0.91f to 0.93f
        VoiceCastRole.MALE_NEWS -> 1.04f to 1.07f
        VoiceCastRole.FEMALE_SWEET -> 1.09f to 1.05f
        VoiceCastRole.FEMALE_DRAMA -> 0.91f to 0.91f
        VoiceCastRole.FEMALE_LIVELY -> 1.15f to 1.13f
        VoiceCastRole.FEMALE_CHILL -> 0.94f to 0.93f
        VoiceCastRole.FEMALE_NEWS -> 1.05f to 1.07f
    }

    private fun applyRoleToConfig(
        role: VoiceCastRole,
        baseConfig: NeuralVoiceConfig,
        baseProfile: BurmeseVoiceProfile,
    ): Pair<NeuralVoiceConfig, BurmeseVoiceProfile> {
        if (role == VoiceCastRole.NARRATOR_BASE) {
            return baseConfig to baseProfile
        }

        val targetEdgeVoice = when (role) {
            VoiceCastRole.NARRATOR_BASE -> baseConfig.effectiveVoiceId(baseProfile)
            VoiceCastRole.STORY_WARM -> "my-MM-ThihaNeural#chan"
            VoiceCastRole.ACTION_HERO -> "my-MM-ThihaNeural#kyawzin"
            VoiceCastRole.VILLAIN_DARK -> "my-MM-ThihaNeural#villain"
            VoiceCastRole.ELDER_SAGE -> "my-MM-ThihaNeural#elder"
            VoiceCastRole.CINEMA_BASS -> "my-MM-ThihaNeural#minkhant"
            VoiceCastRole.MALE_SOFT -> "my-MM-ThihaNeural#kohtet"
            VoiceCastRole.MALE_NEWS -> "my-MM-ThihaNeural#aungmyo"
            VoiceCastRole.FEMALE_SWEET -> "my-MM-NilarNeural#maythu"
            VoiceCastRole.FEMALE_DRAMA -> "my-MM-NilarNeural#sumyat"
            VoiceCastRole.FEMALE_LIVELY -> "my-MM-NilarNeural#zarchi"
            VoiceCastRole.FEMALE_CHILL -> "my-MM-NilarNeural#mamachill"
            VoiceCastRole.FEMALE_NEWS -> "my-MM-NilarNeural#hninwai"
        }
        val targetProfile = if (NeuralVoicePresets.isFemaleVoice(NeuralVoiceEngineType.EDGE_TTS, targetEdgeVoice, false)) {
            BurmeseVoiceProfile.NILA
        } else {
            BurmeseVoiceProfile.THIHA
        }

        val effectiveEngine = if (baseConfig.engine == NeuralVoiceEngineType.EDGE_TTS || !baseConfig.isEngineReady(baseConfig.engine)) {
            NeuralVoiceEngineType.EDGE_TTS
        } else {
            baseConfig.engine
        }

        val updatedConfig = when (effectiveEngine) {
            NeuralVoiceEngineType.EDGE_TTS,
            NeuralVoiceEngineType.AZURE_NEURAL_MM -> baseConfig.copy(
                edgeVoiceName = targetEdgeVoice,
                azureVoiceName = targetEdgeVoice,
            )
            NeuralVoiceEngineType.GEMINI_TTS -> {
                val geminiVoice = when (role) {
                    VoiceCastRole.NARRATOR_BASE -> baseConfig.geminiVoiceName
                    VoiceCastRole.STORY_WARM -> "Enceladus"
                    VoiceCastRole.ACTION_HERO -> "Fenrir"
                    VoiceCastRole.VILLAIN_DARK -> "Alnilam"
                    VoiceCastRole.ELDER_SAGE -> "Iapetus"
                    VoiceCastRole.CINEMA_BASS -> "Algenib"
                    VoiceCastRole.MALE_SOFT -> "Umbriel"
                    VoiceCastRole.MALE_NEWS -> "Rasalgethi"
                    VoiceCastRole.FEMALE_SWEET -> "Zephyr"
                    VoiceCastRole.FEMALE_DRAMA -> "Sulafat"
                    VoiceCastRole.FEMALE_LIVELY -> "Leda"
                    VoiceCastRole.FEMALE_CHILL -> "Callirrhoe"
                    VoiceCastRole.FEMALE_NEWS -> "Erinome"
                }
                baseConfig.copy(geminiVoiceName = geminiVoice)
            }
            NeuralVoiceEngineType.OPENAI_TTS -> {
                val openAiVoice = when (role) {
                    VoiceCastRole.NARRATOR_BASE -> baseConfig.openAiVoice
                    VoiceCastRole.STORY_WARM,
                    VoiceCastRole.MALE_SOFT -> "echo"
                    VoiceCastRole.ACTION_HERO,
                    VoiceCastRole.MALE_NEWS -> "ash"
                    VoiceCastRole.VILLAIN_DARK,
                    VoiceCastRole.ELDER_SAGE,
                    VoiceCastRole.CINEMA_BASS -> "onyx"
                    VoiceCastRole.FEMALE_SWEET -> "nova"
                    VoiceCastRole.FEMALE_DRAMA,
                    VoiceCastRole.FEMALE_CHILL -> "shimmer"
                    VoiceCastRole.FEMALE_LIVELY,
                    VoiceCastRole.FEMALE_NEWS -> "coral"
                }
                baseConfig.copy(openAiVoice = openAiVoice)
            }
            NeuralVoiceEngineType.NARA_MINI -> {
                val naraVoice = when (role) {
                    VoiceCastRole.NARRATOR_BASE -> baseConfig.naraVoiceId
                    VoiceCastRole.STORY_WARM,
                    VoiceCastRole.ELDER_SAGE,
                    VoiceCastRole.MALE_SOFT -> "ko-banyar"
                    VoiceCastRole.ACTION_HERO,
                    VoiceCastRole.VILLAIN_DARK,
                    VoiceCastRole.CINEMA_BASS,
                    VoiceCastRole.MALE_NEWS -> "htet-myat"
                    VoiceCastRole.FEMALE_SWEET,
                    VoiceCastRole.FEMALE_CHILL -> "shoon"
                    VoiceCastRole.FEMALE_DRAMA,
                    VoiceCastRole.FEMALE_LIVELY,
                    VoiceCastRole.FEMALE_NEWS -> "thazin"
                }
                baseConfig.copy(naraVoiceId = naraVoice, edgeVoiceName = targetEdgeVoice)
            }
            NeuralVoiceEngineType.ELEVENLABS -> {
                val elevenVoice = when (role) {
                    VoiceCastRole.NARRATOR_BASE -> baseConfig.elevenLabsVoiceId
                    VoiceCastRole.ACTION_HERO,
                    VoiceCastRole.VILLAIN_DARK,
                    VoiceCastRole.CINEMA_BASS -> "2EiwWnXFnvU5JabPnv8n"
                    VoiceCastRole.STORY_WARM,
                    VoiceCastRole.ELDER_SAGE,
                    VoiceCastRole.MALE_SOFT,
                    VoiceCastRole.MALE_NEWS -> "pNInz6obpgDQGcFmaJgB"
                    VoiceCastRole.FEMALE_SWEET,
                    VoiceCastRole.FEMALE_LIVELY -> "EXAVITQu4vr4xnSDxMaL"
                    VoiceCastRole.FEMALE_DRAMA,
                    VoiceCastRole.FEMALE_CHILL,
                    VoiceCastRole.FEMALE_NEWS -> "21m00Tcm4TlvDq8ikWAM"
                }
                baseConfig.copy(elevenLabsVoiceId = elevenVoice, edgeVoiceName = targetEdgeVoice)
            }
            NeuralVoiceEngineType.FISH_AUDIO -> {
                val fishRef = when (role) {
                    VoiceCastRole.NARRATOR_BASE -> baseConfig.fishReferenceId
                    VoiceCastRole.STORY_WARM,
                    VoiceCastRole.ACTION_HERO,
                    VoiceCastRole.VILLAIN_DARK,
                    VoiceCastRole.ELDER_SAGE,
                    VoiceCastRole.CINEMA_BASS,
                    VoiceCastRole.MALE_SOFT,
                    VoiceCastRole.MALE_NEWS -> "7f92f8afb8ec43bf81429cc1c9199cb1"
                    VoiceCastRole.FEMALE_SWEET,
                    VoiceCastRole.FEMALE_DRAMA,
                    VoiceCastRole.FEMALE_LIVELY,
                    VoiceCastRole.FEMALE_CHILL,
                    VoiceCastRole.FEMALE_NEWS -> "54e3a85ac9594ffa83264bc8a42f0651"
                }
                baseConfig.copy(fishReferenceId = fishRef, edgeVoiceName = targetEdgeVoice)
            }
            NeuralVoiceEngineType.DEVICE_TTS -> baseConfig.copy(edgeVoiceName = targetEdgeVoice)
        }
        return updatedConfig to targetProfile
    }
}
