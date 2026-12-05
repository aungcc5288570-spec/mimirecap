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
}

data class CastParagraphAssignment(
    val paragraphIndex: Int,
    val text: String,
    val role: VoiceCastRole,
    val config: NeuralVoiceConfig,
    val profile: BurmeseVoiceProfile,
)

/**
 * Automatically assigns contrasting Burmese character voices across recap paragraphs when
 * Auto Multi-Voice Cast mode is enabled, while keeping single-voice selection intact when disabled.
 */
object VoiceCastPlanner {

    private val femaleDialogueMarkers = listOf(
        "သူမ", "မိန်းကလေး", "ကောင်မလေး", "မမ", "သမီး", "အမေ", "ညီမ",
        "မင်းသမီး", "နီလာ", "မေသူ", "ချစ်သူ", "girl", "she said", "her voice",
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

    private val quotationRegex = Regex("[\"\u201C\u201D'\u2018\u2019「」].+?[\"\u201C\u201D'\u2018\u2019「」]")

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

        val edgeRotationPool = listOf(
            VoiceCastRole.STORY_WARM,
            VoiceCastRole.FEMALE_LIVELY,
            VoiceCastRole.ACTION_HERO,
            VoiceCastRole.FEMALE_DRAMA,
            VoiceCastRole.CINEMA_BASS,
            VoiceCastRole.FEMALE_SWEET,
        )

        var previousVoiceKey = ""
        return cleaned.mapIndexed { idx, para ->
            val detected = detectRoleForParagraph(para, idx, baseProfile)
            var role = if (idx == 0 && detected == VoiceCastRole.NARRATOR_BASE) {
                VoiceCastRole.NARRATOR_BASE
            } else if (detected == VoiceCastRole.NARRATOR_BASE && idx > 0) {
                // Keep multi-voice variety active even on narrative stretches by rotating expressive story voices
                edgeRotationPool[(idx - 1) % edgeRotationPool.size]
            } else {
                detected
            }

            var resolved = applyRoleToConfig(role, baseConfig, baseProfile)
            var voiceKey = "${resolved.second.name}:${resolved.first.effectiveVoiceId(resolved.second)}"
            if (idx > 0 && voiceKey == previousVoiceKey) {
                val alternateRole = edgeRotationPool.firstOrNull { candidate ->
                    val probe = applyRoleToConfig(candidate, baseConfig, baseProfile)
                    "${probe.second.name}:${probe.first.effectiveVoiceId(probe.second)}" != previousVoiceKey
                }
                if (alternateRole != null) {
                    role = alternateRole
                    resolved = applyRoleToConfig(role, baseConfig, baseProfile)
                    voiceKey = "${resolved.second.name}:${resolved.first.effectiveVoiceId(resolved.second)}"
                }
            }
            previousVoiceKey = voiceKey
            CastParagraphAssignment(
                paragraphIndex = idx,
                text = para,
                role = role,
                config = resolved.first,
                profile = resolved.second,
            )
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
                VoiceCastRole.STORY_WARM
            }
        }
        if (livelyHookMarkers.any { lower.contains(it) }) {
            return VoiceCastRole.FEMALE_LIVELY
        }
        if (hasQuote) {
            return if (index % 2 == 0) VoiceCastRole.FEMALE_SWEET else VoiceCastRole.ACTION_HERO
        }
        return VoiceCastRole.NARRATOR_BASE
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
            VoiceCastRole.FEMALE_SWEET -> "my-MM-NilarNeural#maythu"
            VoiceCastRole.FEMALE_DRAMA -> "my-MM-NilarNeural#sumyat"
            VoiceCastRole.FEMALE_LIVELY -> "my-MM-NilarNeural#zarchi"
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
                    VoiceCastRole.FEMALE_SWEET -> "Zephyr"
                    VoiceCastRole.FEMALE_DRAMA -> "Sulafat"
                    VoiceCastRole.FEMALE_LIVELY -> "Leda"
                }
                baseConfig.copy(geminiVoiceName = geminiVoice)
            }
            NeuralVoiceEngineType.OPENAI_TTS -> {
                val openAiVoice = when (role) {
                    VoiceCastRole.NARRATOR_BASE -> baseConfig.openAiVoice
                    VoiceCastRole.STORY_WARM -> "echo"
                    VoiceCastRole.ACTION_HERO -> "ash"
                    VoiceCastRole.VILLAIN_DARK,
                    VoiceCastRole.ELDER_SAGE,
                    VoiceCastRole.CINEMA_BASS -> "onyx"
                    VoiceCastRole.FEMALE_SWEET -> "nova"
                    VoiceCastRole.FEMALE_DRAMA -> "shimmer"
                    VoiceCastRole.FEMALE_LIVELY -> "coral"
                }
                baseConfig.copy(openAiVoice = openAiVoice)
            }
            NeuralVoiceEngineType.NARA_MINI -> {
                val naraVoice = when (role) {
                    VoiceCastRole.NARRATOR_BASE -> baseConfig.naraVoiceId
                    VoiceCastRole.STORY_WARM,
                    VoiceCastRole.ELDER_SAGE -> "ko-banyar"
                    VoiceCastRole.ACTION_HERO,
                    VoiceCastRole.VILLAIN_DARK,
                    VoiceCastRole.CINEMA_BASS -> "htet-myat"
                    VoiceCastRole.FEMALE_SWEET -> "shoon"
                    VoiceCastRole.FEMALE_DRAMA,
                    VoiceCastRole.FEMALE_LIVELY -> "thazin"
                }
                baseConfig.copy(naraVoiceId = naraVoice, edgeVoiceName = targetEdgeVoice)
            }
            NeuralVoiceEngineType.DEVICE_TTS,
            NeuralVoiceEngineType.ELEVENLABS,
            NeuralVoiceEngineType.FISH_AUDIO -> baseConfig.copy(edgeVoiceName = targetEdgeVoice)
        }
        return updatedConfig to targetProfile
    }
}
