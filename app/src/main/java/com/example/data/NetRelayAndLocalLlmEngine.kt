package com.example.data

import com.example.model.AudioEnergyBucket
import com.example.model.DashboardTool
import com.example.model.RecapTargetLanguage
import com.example.model.RecapTimeWindow
import com.example.model.ScriptNarrativeTone
import com.example.model.SrtCue
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import kotlin.math.max

enum class NetRouteMode(val displayLabel: String) {
    DIRECT("Direct Google API"),
    CUSTOM_RELAY("Custom Proxy Relay"),
    LOCAL_LLM("On-Device Story LLM"),
}

/**
 * System #5: Multi-Relay Geo-Block Bypass Router & On-Device Story LLM Narrative Brain.
 *
 * 1. [GeminiRelayRouter]: normalizes custom proxy/worker base URLs (Cloudflare Workers, Vercel,
 *    private VPS reverse proxies) and builds candidate endpoints so Geo-Blocked regions
 *    (`HTTP 400 FAILED_PRECONDITION: User location is not supported`) fail over seamlessly without
 *    manual VPN toggling.
 * 2. [LocalLlmStoryBridge]: optional local/LAN OpenAI-compatible or Ollama endpoint client
 *    (e.g., Termux `http://127.0.0.1:11434/v1/chat/completions`) for offline local GGUF inference.
 * 3. [OnDeviceStoryLlmEngine]: pure-Kotlin built-in storytelling synthesizer combining System #1
 *    acoustic dialogue/action cadence insights with Burmese narrative arcs and natural pacing.
 */
object GeminiRelayRouter {

    const val DIRECT_GEMINI_REST_BASE = "https://generativelanguage.googleapis.com/v1beta/models"

    fun normalizeRelayBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val parsed = runCatching { URI(withScheme) }.getOrNull() ?: return ""
        val scheme = parsed.scheme?.lowercase().orEmpty()
        val host = parsed.host?.takeIf { it.isNotBlank() } ?: return ""
        if (scheme != "https" && scheme != "http") return ""
        // Allow user to paste root worker URL (`https://proxy.workers.dev`) or full `/v1beta/models` path
        return when {
            withScheme.endsWith("/v1beta/models") -> withScheme
            withScheme.endsWith("/v1beta") -> "$withScheme/models"
            else -> "$withScheme/v1beta/models"
        }
    }

    fun isValidRelayUrl(rawUrl: String): Boolean = normalizeRelayBaseUrl(rawUrl).isNotEmpty()

    /**
     * Returns ordered list of `(baseUrl, NetRouteMode)` to attempt for a Gemini REST call.
     */
    fun resolveCandidateBaseUrls(
        customRelayUrl: String,
        autoRelayOnGeoBlock: Boolean,
        preferRelayFirst: Boolean = false,
    ): List<Pair<String, NetRouteMode>> {
        val normalizedRelay = normalizeRelayBaseUrl(customRelayUrl)
        if (normalizedRelay.isEmpty()) {
            return listOf(DIRECT_GEMINI_REST_BASE to NetRouteMode.DIRECT)
        }
        return if (preferRelayFirst) {
            listOf(
                normalizedRelay to NetRouteMode.CUSTOM_RELAY,
                DIRECT_GEMINI_REST_BASE to NetRouteMode.DIRECT,
            )
        } else if (autoRelayOnGeoBlock) {
            listOf(
                DIRECT_GEMINI_REST_BASE to NetRouteMode.DIRECT,
                normalizedRelay to NetRouteMode.CUSTOM_RELAY,
            )
        } else {
            listOf(normalizedRelay to NetRouteMode.CUSTOM_RELAY)
        }
    }

    fun normalizeLocalLlmEndpoint(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
        val parsed = runCatching { URI(withScheme) }.getOrNull() ?: return ""
        if (parsed.host.isNullOrBlank()) return ""
        return when {
            withScheme.endsWith("/v1/chat/completions") ||
                withScheme.endsWith("/api/generate") ||
                withScheme.endsWith("/completion") -> withScheme
            else -> "$withScheme/v1/chat/completions"
        }
    }
}

object LocalLlmStoryBridge {

    fun generateViaLocalEndpointBlocking(
        httpClient: OkHttpClient,
        endpointUrl: String,
        prompt: String,
        modelName: String = "gemma",
    ): String {
        val normalizedUrl = GeminiRelayRouter.normalizeLocalLlmEndpoint(endpointUrl)
        require(normalizedUrl.isNotEmpty()) { "Local LLM endpoint URL is empty or invalid" }

        val bodyJson = if (normalizedUrl.endsWith("/api/generate")) {
            JSONObject().apply {
                put("model", modelName.ifBlank { "gemma" })
                put("prompt", prompt)
                put("stream", false)
            }.toString()
        } else {
            JSONObject().apply {
                put("model", modelName.ifBlank { "local-model" })
                put("temperature", 0.65)
                put(
                    "messages",
                    JSONArray().apply {
                        put(
                            JSONObject().apply {
                                put("role", "system")
                                put(
                                    "content",
                                    "You are a cinematic Burmese movie recap storyteller. Output natural spoken Myanmar narration with accurate timestamps.",
                                )
                            }
                        )
                        put(
                            JSONObject().apply {
                                put("role", "user")
                                put("content", prompt)
                            }
                        )
                    },
                )
            }.toString()
        }

        val request = Request.Builder()
            .url(normalizedUrl)
            .header("Content-Type", "application/json")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Local LLM HTTP ${response.code}: ${raw.take(200)}")
            }
            val json = JSONObject(raw)
            // Ollama `/api/generate`
            val ollamaResp = json.optString("response").trim()
            if (ollamaResp.isNotEmpty()) return ollamaResp
            // OpenAI-compatible `/v1/chat/completions`
            val choices = json.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val first = choices.optJSONObject(0)
                val content = first?.optJSONObject("message")?.optString("content")?.trim()
                    ?: first?.optString("text")?.trim()
                if (!content.isNullOrEmpty()) return content
            }
            throw IllegalStateException("Local LLM returned empty text response")
        }
    }
}

object OnDeviceStoryLlmEngine {

    /**
     * Generates cohesive, emotionally varied Burmese (or English) recap lines from acoustic
     * dialogue/climax/suspense insights ([VideoSpeechAnalysisResult]) without requiring internet.
     */
    fun synthesizeStoryBeats(
        sourceTitle: String,
        effectiveDurationMs: Long,
        targetBeats: Int,
        speechAnalysis: VideoSpeechAnalysisResult,
        audioBuckets: List<AudioEnergyBucket>,
        toolUsed: DashboardTool,
        targetLang: RecapTargetLanguage,
        tone: ScriptNarrativeTone,
        windows: List<RecapTimeWindow> = emptyList(),
    ): List<String> {
        val safeBeats = targetBeats.coerceIn(6, 65)
        val totalLabel = SrtFormatter.formatDurationReadable(effectiveDurationMs)
        val stepMs = max(1_000L, effectiveDurationMs / safeBeats)

        val avgEnergy = if (audioBuckets.isNotEmpty()) {
            audioBuckets.map { it.normalizedEnergy.toDouble() }.average().toFloat()
        } else {
            0.35f
        }

        return (0 until safeBeats).map { idx ->
            val beatStart = idx * stepMs
            val beatEnd = if (idx == safeBeats - 1) effectiveDurationMs else ((idx + 1) * stepMs)
            val midMs = (beatStart + beatEnd) / 2L
            val timeRange = "${SrtFormatter.formatDurationMmSs(beatStart)}-${SrtFormatter.formatDurationMmSs(beatEnd)}"
            val ratio = idx.toFloat() / max(1, safeBeats - 1).toFloat()

            val matchingSpeech = speechAnalysis.windows.firstOrNull { win ->
                midMs in win.startMs..win.endMs
            } ?: speechAnalysis.windows.getOrNull(
                ((idx.toFloat() / safeBeats.toFloat()) * speechAnalysis.windows.size).toInt()
                    .coerceIn(0, (speechAnalysis.windows.size - 1).coerceAtLeast(0))
            )

            val localEnergy = audioBuckets
                .filter { it.endMs >= beatStart && it.startMs <= beatEnd }
                .maxOfOrNull { it.normalizedEnergy } ?: matchingSpeech?.vocalRmsNormalized ?: 0.35f
            val isClimaxBeat = matchingSpeech?.sceneType == AcousticSceneType.ACTION_CLIMAX ||
                localEnergy >= max(0.58f, avgEnergy * 1.45f)

            if (targetLang != RecapTargetLanguage.MYANMAR) {
                return@map buildEnglishStoryLine(
                    idx = idx,
                    safeBeats = safeBeats,
                    sourceTitle = sourceTitle,
                    totalLabel = totalLabel,
                    timeRange = timeRange,
                    midMs = midMs,
                    ratio = ratio,
                    isClimaxBeat = isClimaxBeat,
                    sceneType = matchingSpeech?.sceneType,
                )
            }

            buildBurmeseStoryLine(
                idx = idx,
                safeBeats = safeBeats,
                sourceTitle = sourceTitle,
                totalLabel = totalLabel,
                timeRange = timeRange,
                ratio = ratio,
                isClimaxBeat = isClimaxBeat,
                sceneType = matchingSpeech?.sceneType,
                speechRatio = matchingSpeech?.speechPresenceRatio ?: 0.35f,
                toolUsed = toolUsed,
                tone = tone,
            )
        }
    }

    private fun buildEnglishStoryLine(
        idx: Int,
        safeBeats: Int,
        sourceTitle: String,
        totalLabel: String,
        timeRange: String,
        midMs: Long,
        ratio: Float,
        isClimaxBeat: Boolean,
        sceneType: AcousticSceneType?,
    ): String {
        return when {
            idx == 0 -> "[$timeRange] Opening hook for \"$sourceTitle\" ($totalLabel) — setting up the core premise and central tension."
            idx == safeBeats - 1 -> "[$timeRange] Closing recap and final takeaway rounding out the complete $totalLabel timeline."
            isClimaxBeat -> "[$timeRange] High-energy turning point around ${SrtFormatter.formatDurationMmSs(midMs)} as stakes suddenly spike."
            sceneType == AcousticSceneType.DIALOGUE_HEAVY -> "[$timeRange] Rapid character dialogue exchange uncovering crucial motivations and hidden friction."
            sceneType == AcousticSceneType.SUSPENSE_QUIET -> "[$timeRange] Tense quiet beat building anticipation right before the next major shift."
            ratio < 0.30f -> "[$timeRange] Early progression introducing key players and the opening conflict."
            ratio < 0.72f -> "[$timeRange] Rising middle escalation with decisive turns and shifting alliances."
            else -> "[$timeRange] Late-stage showdown driving straight toward the final resolution."
        }
    }

    private fun buildBurmeseStoryLine(
        idx: Int,
        safeBeats: Int,
        sourceTitle: String,
        totalLabel: String,
        timeRange: String,
        ratio: Float,
        isClimaxBeat: Boolean,
        sceneType: AcousticSceneType?,
        speechRatio: Float,
        toolUsed: DashboardTool,
        tone: ScriptNarrativeTone,
    ): String {
        if (idx == 0) {
            return when (toolUsed) {
                DashboardTool.NEWS_VIDEO ->
                    "[$timeRange] \"$sourceTitle\" ($totalLabel) သတင်းအစီအစဉ် အစမှာ အဓိက ဖြစ်ရပ်နဲ့ နောက်ခံအကြောင်းအရာကို စတင်တင်ဆက်ထားပါတယ်။"
                DashboardTool.ORIGINAL_TO_RECAP ->
                    "[$timeRange] \"$sourceTitle\" ($totalLabel) ဇာတ်လမ်းအဖွင့်မှာ အဓိကဇာတ်ကောင်တွေရဲ့ အခြေအနေနဲ့ စိတ်ဝင်စားဖွယ် ဇာတ်အိမ်ကို မြင်တွေ့ရပါတယ်။"
                else ->
                    "[$timeRange] \"$sourceTitle\" ($totalLabel) ဗီဒီယိုအစပိုင်းမှာတော့ ပရိသတ်တွေ ချက်ချင်းစိတ်ဝင်စားသွားစေမယ့် ဇာတ်အိမ်အဖွင့်ကို စတင်ပြသထားပါတယ်။"
            }
        }
        if (idx == safeBeats - 1) {
            return "[$timeRange] ဇာတ်သိမ်းပိုင်း ($totalLabel ပြည့်) မှာတော့ အဓိကဖြစ်ရပ်တစ်ခုလုံးရဲ့ ရလဒ်နဲ့ မှတ်သားစရာ အနှစ်ချုပ်ကို ထိထိမိမိ ပြန်သုံးသပ်ပြပြီး အဆုံးသတ်ထားပါတယ်။"
        }

        if (isClimaxBeat) {
            return when (tone) {
                ScriptNarrativeTone.VIRAL_SUSPENSE ->
                    "[$timeRange] ဒီအခန်းမှာတော့ မထင်မှတ်ထားတဲ့ အလှည့်အပြောင်းတစ်ခု ရုတ်တရက်ပေါ်လာပြီး တင်းမာမှုအမြင့်ဆုံးကို ရောက်ရှိသွားပါတယ်။"
                ScriptNarrativeTone.COMEDY_ROAST ->
                    "[$timeRange] ဟောဒီအခိုက်အတန့်မှာတော့ အသံနဲ့ ဖြစ်ရပ်တွေ ရုတ်တရက်ပေါက်ကွဲသွားပြီး ပရိသတ်တွေ ရယ်မောစရာ ဟာသအခန်းဖြစ်လာပါတယ်။"
                ScriptNarrativeTone.ACTION_ADRENALINE ->
                    "[$timeRange] အရှိန်အဟုန်အပြင်းဆုံး Climax အပိုင်းမှာ ရင်တထိတ်ထိတ် ထိပ်တိုက်တွေ့ဆုံမှုတွေ ဆက်တိုက်ဖြစ်ပေါ်လာပါတယ်။"
                else ->
                    "[$timeRange] ဇာတ်လမ်းရဲ့ အရေးကြီးဆုံး Climax အခိုက်အတန့်မှာ အသံအတက်အကျနဲ့အတူ အဓိကအပြောင်းအလဲကြီး စတင်ဖြစ်ပေါ်လာပါတယ်။"
            }
        }

        val dialogueLines = listOf(
            "[$timeRange] ဇာတ်ကောင်တွေကြား အပြန်အလှန် စကားပြောခန်းထဲမှာ မထင်မှတ်တဲ့ သဲလွန်စနဲ့ သဘောထားကွဲလွဲမှုတွေ စတင်ပေါ်လာပါတယ်။",
            "[$timeRange] ဒီစကားဝိုင်းအတွင်းမှာပဲ နောက်ကွယ်က ဖုံးကွယ်ထားတဲ့ ရည်ရွယ်ချက်တချို့ တဖြည်းဖြည်း ပေါ်လွင်လာတာ တွေ့ရပါတယ်။",
            "[$timeRange] အချင်းချင်း အကြိတ်အနယ် ဆွေးနွေးငြင်းခုံမှုတွေကနေ နောက်တစ်ဆင့် ဆုံးဖြတ်ချက်ကြီးတစ်ခုဆီ ဦးတည်လာပါတယ်။",
        )
        val quietSuspenseLines = listOf(
            "[$timeRange] တိတ်ဆိတ်ငြိမ်သက်နေတဲ့ ဒီအခန်းကတော့ မကြာခင်ဖြစ်လာမယ့် အရေးကြီးအလှည့်အပြောင်းအတွက် ကြိုတင်တင်းမာမှုတည်ဆောက်နေတာ ဖြစ်ပါတယ်။",
            "[$timeRange] အသံတိတ် အရိပ်အယောင်တွေကြားထဲကနေ ဇာတ်ကောင်ရဲ့ စိတ်ခံစားချက်နဲ့ လျှို့ဝှက်အကြံအစည်ကို ခံစားမိစေပါတယ်။",
        )
        val progressionLinesEarly = listOf(
            "[$timeRange] အစပိုင်း ဇာတ်ရှိန်တည်ဆောက်မှုအဖြစ် ဇာတ်ကောင်တွေကြားက ဆက်နွှယ်မှုနဲ့ ဦးတည်ချက်အသစ်ကို အဆင့်လိုက် ချိတ်ဆက်ပြသွားပါတယ်။",
            "[$timeRange] ပထမအဆင့် ဖြစ်ရပ်တွေမှာ အဓိကဇာတ်ကောင် ရင်ဆိုင်ရမယ့် စိန်ခေါ်မှုအသစ်တွေ စတင်ပေါ်ပေါက်လာပါတယ်။",
        )
        val progressionLinesMid = listOf(
            "[$timeRange] အလယ်ပိုင်းမှာတော့ အခက်အခဲအသစ်တွေ ဆင့်ကဲဖြစ်ပေါ်လာပြီး အခြေအနေတွေက ပိုမိုရှုပ်ထွေးလာပါတယ်။",
            "[$timeRange] ဇာတ်ရှိန်တဖြည်းဖြည်း မြင့်တက်လာချိန်မှာ မထင်မှတ်ထားတဲ့ အထောက်အထားတချို့ ထပ်မံတွေ့ရှိလာပါတယ်။",
        )
        val progressionLinesLate = listOf(
            "[$timeRange] နိဂုံးချုပ်နီးကပ်လာချိန်မှာတော့ ရှုပ်ထွေးနေတဲ့ အချက်အလက်တွေ တဖြည်းဖြည်း ရှင်းလင်းသွားပြီး နောက်ဆုံးအဖြေဆီ ရောက်ရှိလာပါတယ်။",
            "[$timeRange] အဆုံးသတ်ပိုင်းဆီ ဦးတည်လာတာနဲ့အမျှ အဓိကရွေးချယ်မှုတွေရဲ့ အကျိုးဆက်ကို ထင်ထင်ရှားရှား မြင်တွေ့လာရပါတယ်။",
        )

        return when {
            sceneType == AcousticSceneType.DIALOGUE_HEAVY || speechRatio >= 0.45f ->
                dialogueLines[idx % dialogueLines.size]
            sceneType == AcousticSceneType.SUSPENSE_QUIET ->
                quietSuspenseLines[idx % quietSuspenseLines.size]
            ratio < 0.28f ->
                progressionLinesEarly[idx % progressionLinesEarly.size]
            ratio < 0.72f ->
                progressionLinesMid[idx % progressionLinesMid.size]
            else ->
                progressionLinesLate[idx % progressionLinesLate.size]
        }
    }

    /**
     * Refines [SrtCue] lines with [OnDeviceSpeechAndVocalEngine.balanceBurmeseCueLengthsForPacing]
     * so TTS narration doesn't rush past 1.24x playback speed.
     */
    fun applyNaturalPacingToResultCues(cues: List<SrtCue>): List<SrtCue> {
        return OnDeviceSpeechAndVocalEngine.balanceBurmeseCueLengthsForPacing(
            cues = cues,
            maxPlaybackRate = 1.24f,
        )
    }
}
