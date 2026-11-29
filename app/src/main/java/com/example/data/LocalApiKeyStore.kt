package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ApiKeySource {
    LOCAL_USER,
    BUILD_CONFIG,
    NONE,
}

enum class AiProvider(val displayName: String) {
    GROQ("Groq • Default (Llama 3.3)"),
    GEMINI("Google Gemini (Optional)"),
}

enum class GeminiModelOption(
    val modelId: String,
    val displayName: String,
) {
    FLASH_2_5("gemini-2.5-flash", "Gemini 2.5 Flash"),
    PRO_2_5("gemini-2.5-pro", "Gemini 2.5 Pro"),
}

enum class GroqWhisperModel(
    val modelId: String,
    val displayName: String,
    val speedBadge: String,
) {
    WHISPER_V3_TURBO("whisper-large-v3-turbo", "Whisper Large V3 Turbo", "Ultra Fast"),
    WHISPER_V3("whisper-large-v3", "Whisper Large V3", "High Accuracy"),
}

enum class GroqLlmModel(
    val modelId: String,
    val displayName: String,
) {
    LLAMA_3_3_70B("llama-3.3-70b-versatile", "Llama 3.3 70B Versatile"),
    LLAMA_3_1_8B("llama-3.1-8b-instant", "Llama 3.1 8B Instant"),
}

enum class AssemblyKeySlotStatus {
    EMPTY,
    READY,
    ACTIVE,
    LIMIT_REACHED,
}

data class AssemblyKeySlot(
    val slotIndex: Int,
    val key: String = "",
    val maskedPreview: String = "",
    val status: AssemblyKeySlotStatus = AssemblyKeySlotStatus.EMPTY,
)

data class ApiKeyConfigState(
    val hasLocalKey: Boolean = false,
    val maskedPreview: String = "",
    val activeSource: ApiKeySource = ApiKeySource.NONE,
    val selectedProvider: AiProvider = AiProvider.GROQ,
    val geminiModel: GeminiModelOption = GeminiModelOption.FLASH_2_5,
    val groqWhisperModel: GroqWhisperModel = GroqWhisperModel.WHISPER_V3_TURBO,
    val groqLlmModel: GroqLlmModel = GroqLlmModel.LLAMA_3_3_70B,
    val hasLocalGeminiKey: Boolean = false,
    val geminiMaskedPreview: String = "",
    val geminiSource: ApiKeySource = ApiKeySource.NONE,
    val hasLocalGroqKey: Boolean = false,
    val groqMaskedPreview: String = "",
    val groqSource: ApiKeySource = ApiKeySource.NONE,
    val localAssemblyKey: String = "",
    val hasLocalAssemblyKey: Boolean = false,
    val assemblyMaskedPreview: String = "",
    val assemblySource: ApiKeySource = ApiKeySource.NONE,
    val assemblySlots: List<AssemblyKeySlot> = List(TOTAL_ASSEMBLY_SLOTS) { AssemblyKeySlot(slotIndex = it) },
    val activeAssemblySlotIndex: Int = 0,
) {
    val isConfigured: Boolean
        get() = activeSource != ApiKeySource.NONE

    val activeProviderConfigured: Boolean
        get() = when (selectedProvider) {
            AiProvider.GEMINI -> geminiSource != ApiKeySource.NONE
            AiProvider.GROQ -> groqSource != ApiKeySource.NONE
        }

    val configuredAssemblySlotCount: Int
        get() = assemblySlots.count { it.key.isNotBlank() }

    val readyAssemblySlotCount: Int
        get() = assemblySlots.count {
            it.key.isNotBlank() && it.status != AssemblyKeySlotStatus.LIMIT_REACHED
        }

    val hasAnyLimitedAssemblySlot: Boolean
        get() = assemblySlots.any { it.status == AssemblyKeySlotStatus.LIMIT_REACHED }

    companion object {
        const val TOTAL_ASSEMBLY_SLOTS = 6
    }
}

/**
 * Local-first storage interface for multi-provider AI API keys & model choices.
 * Keys saved by the user stay strictly in private on-device storage (MODE_PRIVATE)
 * and take priority over any build-time BuildConfig placeholder or environment key.
 */
interface LocalApiKeyStore {
    val state: StateFlow<ApiKeyConfigState>
    fun getEffectiveApiKey(): String?
    fun getLocalApiKey(): String
    fun saveLocalApiKey(rawKey: String)
    fun clearLocalApiKey()

    fun getEffectiveGeminiKey(): String?
    fun getEffectiveGroqKey(): String?
    fun saveLocalGroqKey(rawKey: String)
    fun clearLocalGroqKey()
    fun getEffectiveAssemblyKey(): String? = null
    fun getLocalAssemblyKey(): String = ""
    fun saveLocalAssemblyKey(rawKey: String) {}
    fun clearLocalAssemblyKey() {}
    fun getOrderedActiveAssemblyKeys(): List<Pair<Int, String>> {
        val single = getEffectiveAssemblyKey()?.trim().orEmpty()
        return if (single.isNotEmpty()) listOf(0 to single) else emptyList()
    }
    fun saveAssemblyKeyAtSlot(slotIndex: Int, rawKey: String) {
        if (slotIndex == 0) saveLocalAssemblyKey(rawKey)
    }
    fun clearAssemblyKeyAtSlot(slotIndex: Int) {
        if (slotIndex == 0) clearLocalAssemblyKey()
    }
    fun selectActiveAssemblySlot(slotIndex: Int) {}
    fun markAssemblyKeyLimited(slotIndex: Int) {}
    fun resetAssemblyKeyLimits() {}
    fun selectProvider(provider: AiProvider)
    fun selectGeminiModel(model: GeminiModelOption)
    fun selectGroqWhisperModel(model: GroqWhisperModel)
    fun selectGroqLlmModel(model: GroqLlmModel)
}

class SharedPreferencesApiKeyStore @JvmOverloads constructor(
    context: Context,
    private val buildConfigKey: String = "",
    private val buildConfigGroqKey: String = "",
    private val buildConfigAssemblyKey: String = "",
) : LocalApiKeyStore {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _state = MutableStateFlow(computeState())
    override val state: StateFlow<ApiKeyConfigState> = _state.asStateFlow()

    override fun getEffectiveApiKey(): String? = getEffectiveGeminiKey()

    override fun getLocalApiKey(): String {
        return prefs.getString(KEY_GEMINI_API, "").orEmpty().trim()
    }

    override fun saveLocalApiKey(rawKey: String) {
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            clearLocalApiKey()
            return
        }
        prefs.edit().putString(KEY_GEMINI_API, cleaned).apply()
        _state.value = computeState()
    }

    override fun clearLocalApiKey() {
        prefs.edit().remove(KEY_GEMINI_API).apply()
        _state.value = computeState()
    }

    override fun getEffectiveGeminiKey(): String? {
        val local = getLocalApiKey()
        if (local.isNotBlank()) return local
        return validBuildConfigKeyOrNull(buildConfigKey, PLACEHOLDER_GEMINI_KEY)
    }

    override fun getEffectiveGroqKey(): String? {
        val local = prefs.getString(KEY_GROQ_API, "").orEmpty().trim()
        if (local.isNotBlank()) return local
        return validBuildConfigKeyOrNull(buildConfigGroqKey, PLACEHOLDER_GROQ_KEY)
    }

    override fun saveLocalGroqKey(rawKey: String) {
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            clearLocalGroqKey()
            return
        }
        prefs.edit().putString(KEY_GROQ_API, cleaned).apply()
        _state.value = computeState()
    }

    override fun clearLocalGroqKey() {
        prefs.edit().remove(KEY_GROQ_API).apply()
        _state.value = computeState()
    }

    override fun getLocalAssemblyKey(): String {
        return readAssemblySlotKey(0)
    }

    override fun getEffectiveAssemblyKey(): String? {
        return getOrderedActiveAssemblyKeys().firstOrNull()?.second
    }

    override fun saveLocalAssemblyKey(rawKey: String) {
        saveAssemblyKeyAtSlot(0, rawKey)
    }

    override fun clearLocalAssemblyKey() {
        clearAssemblyKeyAtSlot(0)
    }

    override fun getOrderedActiveAssemblyKeys(): List<Pair<Int, String>> {
        val activeSlot = resolveActiveSlotIndex(
            preferred = getStoredActiveAssemblySlot(),
            limited = getLimitedAssemblySlotSet(),
        )
        val limited = getLimitedAssemblySlotSet()
        val ordered = mutableListOf<Pair<Int, String>>()
        val seenKeys = mutableSetOf<String>()

        for (offset in 0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS) {
            val idx = (activeSlot + offset) % ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS
            val key = readAssemblySlotKey(idx)
            if (key.isNotBlank() && idx !in limited && seenKeys.add(key)) {
                ordered += idx to key
            }
        }

        val buildAssembly = validBuildConfigKeyOrNull(buildConfigAssemblyKey, PLACEHOLDER_ASSEMBLY_KEY)
        if (buildAssembly != null && seenKeys.add(buildAssembly)) {
            ordered += -1 to buildAssembly
        }
        return ordered
    }

    override fun saveAssemblyKeyAtSlot(slotIndex: Int, rawKey: String) {
        if (slotIndex !in 0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS) return
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            clearAssemblyKeyAtSlot(slotIndex)
            return
        }
        val limited = getLimitedAssemblySlotSet().toMutableSet()
        limited.remove(slotIndex)
        val currentActive = getStoredActiveAssemblySlot()
        val shouldSwitchActive = readAssemblySlotKey(currentActive).isBlank() || currentActive in limited

        prefs.edit()
            .putString(assemblyPrefKeyForSlot(slotIndex), cleaned)
            .putStringSet(KEY_ASSEMBLY_LIMITED_SLOTS, limited.map { it.toString() }.toSet())
            .apply {
                if (shouldSwitchActive) {
                    putInt(KEY_ASSEMBLY_ACTIVE_SLOT, slotIndex)
                }
            }
            .apply()
        _state.value = computeState()
    }

    override fun clearAssemblyKeyAtSlot(slotIndex: Int) {
        if (slotIndex !in 0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS) return
        val limited = getLimitedAssemblySlotSet().toMutableSet()
        limited.remove(slotIndex)
        val editor = prefs.edit()
            .remove(assemblyPrefKeyForSlot(slotIndex))
            .putStringSet(KEY_ASSEMBLY_LIMITED_SLOTS, limited.map { it.toString() }.toSet())

        val currentActive = getStoredActiveAssemblySlot()
        if (currentActive == slotIndex) {
            val fallbackSlot = (0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS)
                .firstOrNull { it != slotIndex && readAssemblySlotKey(it).isNotBlank() && it !in limited }
                ?: (0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS)
                    .firstOrNull { it != slotIndex && readAssemblySlotKey(it).isNotBlank() }
                ?: 0
            editor.putInt(KEY_ASSEMBLY_ACTIVE_SLOT, fallbackSlot)
        }
        editor.apply()
        _state.value = computeState()
    }

    override fun selectActiveAssemblySlot(slotIndex: Int) {
        if (slotIndex !in 0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS) return
        if (readAssemblySlotKey(slotIndex).isBlank()) return
        val limited = getLimitedAssemblySlotSet().toMutableSet()
        limited.remove(slotIndex)
        prefs.edit()
            .putInt(KEY_ASSEMBLY_ACTIVE_SLOT, slotIndex)
            .putStringSet(KEY_ASSEMBLY_LIMITED_SLOTS, limited.map { it.toString() }.toSet())
            .apply()
        _state.value = computeState()
    }

    override fun markAssemblyKeyLimited(slotIndex: Int) {
        if (slotIndex !in 0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS) return
        if (readAssemblySlotKey(slotIndex).isBlank()) return
        val limited = getLimitedAssemblySlotSet().toMutableSet()
        limited.add(slotIndex)

        val nextReadySlot = (1 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS)
            .map { (slotIndex + it) % ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS }
            .firstOrNull { idx -> readAssemblySlotKey(idx).isNotBlank() && idx !in limited }

        prefs.edit()
            .putStringSet(KEY_ASSEMBLY_LIMITED_SLOTS, limited.map { it.toString() }.toSet())
            .apply {
                if (nextReadySlot != null) {
                    putInt(KEY_ASSEMBLY_ACTIVE_SLOT, nextReadySlot)
                }
            }
            .apply()
        _state.value = computeState()
    }

    override fun resetAssemblyKeyLimits() {
        val firstConfigured = (0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS)
            .firstOrNull { readAssemblySlotKey(it).isNotBlank() }
            ?: 0
        prefs.edit()
            .remove(KEY_ASSEMBLY_LIMITED_SLOTS)
            .putInt(KEY_ASSEMBLY_ACTIVE_SLOT, firstConfigured)
            .apply()
        _state.value = computeState()
    }

    override fun selectProvider(provider: AiProvider) {
        prefs.edit().putString(KEY_ACTIVE_PROVIDER, provider.name).apply()
        _state.value = computeState()
    }

    override fun selectGeminiModel(model: GeminiModelOption) {
        prefs.edit().putString(KEY_GEMINI_MODEL, model.name).apply()
        _state.value = computeState()
    }

    override fun selectGroqWhisperModel(model: GroqWhisperModel) {
        prefs.edit().putString(KEY_GROQ_WHISPER_MODEL, model.name).apply()
        _state.value = computeState()
    }

    override fun selectGroqLlmModel(model: GroqLlmModel) {
        prefs.edit().putString(KEY_GROQ_LLM_MODEL, model.name).apply()
        _state.value = computeState()
    }

    private fun readAssemblySlotKey(slotIndex: Int): String {
        return prefs.getString(assemblyPrefKeyForSlot(slotIndex), "").orEmpty().trim()
    }

    private fun assemblyPrefKeyForSlot(slotIndex: Int): String {
        return if (slotIndex == 0) KEY_ASSEMBLY_API else "${KEY_ASSEMBLY_SLOT_PREFIX}_$slotIndex"
    }

    private fun getStoredActiveAssemblySlot(): Int {
        return prefs.getInt(KEY_ASSEMBLY_ACTIVE_SLOT, 0)
            .coerceIn(0, ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS - 1)
    }

    private fun getLimitedAssemblySlotSet(): Set<Int> {
        return prefs.getStringSet(KEY_ASSEMBLY_LIMITED_SLOTS, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .filter { it in 0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS }
            .toSet()
    }

    private fun resolveActiveSlotIndex(preferred: Int, limited: Set<Int>): Int {
        val preferredKey = readAssemblySlotKey(preferred)
        if (preferredKey.isNotBlank() && preferred !in limited) return preferred
        val firstReady = (0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS)
            .firstOrNull { readAssemblySlotKey(it).isNotBlank() && it !in limited }
        if (firstReady != null) return firstReady
        if (preferredKey.isNotBlank()) return preferred
        return (0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS)
            .firstOrNull { readAssemblySlotKey(it).isNotBlank() }
            ?: 0
    }

    private fun computeState(): ApiKeyConfigState {
        val provider = prefs.getString(KEY_ACTIVE_PROVIDER, null)
            ?.let { runCatching { AiProvider.valueOf(it) }.getOrNull() }
            ?: AiProvider.GROQ

        val geminiModel = prefs.getString(KEY_GEMINI_MODEL, null)
            ?.let { runCatching { GeminiModelOption.valueOf(it) }.getOrNull() }
            ?: GeminiModelOption.FLASH_2_5

        val whisperModel = prefs.getString(KEY_GROQ_WHISPER_MODEL, null)
            ?.let { runCatching { GroqWhisperModel.valueOf(it) }.getOrNull() }
            ?: GroqWhisperModel.WHISPER_V3_TURBO

        val groqLlmModel = prefs.getString(KEY_GROQ_LLM_MODEL, null)
            ?.let { runCatching { GroqLlmModel.valueOf(it) }.getOrNull() }
            ?: GroqLlmModel.LLAMA_3_3_70B

        val localGemini = getLocalApiKey()
        val buildGemini = validBuildConfigKeyOrNull(buildConfigKey, PLACEHOLDER_GEMINI_KEY)
        val geminiSource = when {
            localGemini.isNotBlank() -> ApiKeySource.LOCAL_USER
            buildGemini != null -> ApiKeySource.BUILD_CONFIG
            else -> ApiKeySource.NONE
        }
        val activeGemini = localGemini.ifBlank { buildGemini.orEmpty() }

        val localGroq = prefs.getString(KEY_GROQ_API, "").orEmpty().trim()
        val buildGroq = validBuildConfigKeyOrNull(buildConfigGroqKey, PLACEHOLDER_GROQ_KEY)
        val groqSource = when {
            localGroq.isNotBlank() -> ApiKeySource.LOCAL_USER
            buildGroq != null -> ApiKeySource.BUILD_CONFIG
            else -> ApiKeySource.NONE
        }
        val activeGroq = localGroq.ifBlank { buildGroq.orEmpty() }

        val limitedSlots = getLimitedAssemblySlotSet()
        val activeAssemblySlot = resolveActiveSlotIndex(
            preferred = getStoredActiveAssemblySlot(),
            limited = limitedSlots,
        )
        val slotList = (0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS).map { idx ->
            val key = readAssemblySlotKey(idx)
            val status = when {
                key.isBlank() -> AssemblyKeySlotStatus.EMPTY
                idx in limitedSlots -> AssemblyKeySlotStatus.LIMIT_REACHED
                idx == activeAssemblySlot -> AssemblyKeySlotStatus.ACTIVE
                else -> AssemblyKeySlotStatus.READY
            }
            AssemblyKeySlot(
                slotIndex = idx,
                key = key,
                maskedPreview = maskKey(key),
                status = status,
            )
        }
        val primaryLocalAssembly = slotList.firstOrNull()?.key.orEmpty()
        val anyLocalAssemblyConfigured = slotList.any { it.key.isNotBlank() }
        val activeLocalAssemblyKey = slotList.firstOrNull {
            it.slotIndex == activeAssemblySlot && it.key.isNotBlank()
        }?.key ?: slotList.firstOrNull { it.key.isNotBlank() }?.key.orEmpty()

        val buildAssembly = validBuildConfigKeyOrNull(buildConfigAssemblyKey, PLACEHOLDER_ASSEMBLY_KEY)
        val assemblySource = when {
            anyLocalAssemblyConfigured -> ApiKeySource.LOCAL_USER
            buildAssembly != null -> ApiKeySource.BUILD_CONFIG
            else -> ApiKeySource.NONE
        }
        val activeAssembly = activeLocalAssemblyKey.ifBlank { buildAssembly.orEmpty() }

        val activeIsGroq = provider == AiProvider.GROQ
        return ApiKeyConfigState(
            hasLocalKey = if (activeIsGroq) localGroq.isNotBlank() else localGemini.isNotBlank(),
            maskedPreview = maskKey(if (activeIsGroq) activeGroq else activeGemini),
            activeSource = if (activeIsGroq) groqSource else geminiSource,
            selectedProvider = provider,
            geminiModel = geminiModel,
            groqWhisperModel = whisperModel,
            groqLlmModel = groqLlmModel,
            hasLocalGeminiKey = localGemini.isNotBlank(),
            geminiMaskedPreview = maskKey(activeGemini),
            geminiSource = geminiSource,
            hasLocalGroqKey = localGroq.isNotBlank(),
            groqMaskedPreview = maskKey(activeGroq),
            groqSource = groqSource,
            localAssemblyKey = primaryLocalAssembly,
            hasLocalAssemblyKey = primaryLocalAssembly.isNotBlank(),
            assemblyMaskedPreview = maskKey(activeAssembly),
            assemblySource = assemblySource,
            assemblySlots = slotList,
            activeAssemblySlotIndex = activeAssemblySlot,
        )
    }

    private fun validBuildConfigKeyOrNull(raw: String, placeholder: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == placeholder) return null
        return trimmed
    }

    private fun maskKey(key: String): String {
        if (key.isBlank()) return ""
        return if (key.length <= 8) {
            "••••" + key.takeLast(2)
        } else {
            key.take(4) + "••••" + key.takeLast(4)
        }
    }

    companion object {
        private const val PREFS_NAME = "mini_recap_local_api_keys"
        private const val KEY_GEMINI_API = "gemini_api_key_local"
        private const val KEY_GROQ_API = "groq_api_key_local"
        private const val KEY_ASSEMBLY_API = "assembly_api_key_local"
        private const val KEY_ASSEMBLY_SLOT_PREFIX = "assembly_api_key_slot"
        private const val KEY_ASSEMBLY_ACTIVE_SLOT = "assembly_active_slot_index"
        private const val KEY_ASSEMBLY_LIMITED_SLOTS = "assembly_limited_slots"
        private const val KEY_ACTIVE_PROVIDER = "ai_active_provider"
        private const val KEY_GEMINI_MODEL = "gemini_model_option"
        private const val KEY_GROQ_WHISPER_MODEL = "groq_whisper_model"
        private const val KEY_GROQ_LLM_MODEL = "groq_llm_model"
        private const val PLACEHOLDER_GEMINI_KEY = "MY_GEMINI_API_KEY"
        private const val PLACEHOLDER_GROQ_KEY = "MY_GROQ_API_KEY"
        private const val PLACEHOLDER_ASSEMBLY_KEY = "MY_ASSEMBLY_API_KEY"
    }
}
