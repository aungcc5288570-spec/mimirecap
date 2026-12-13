package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicInteger

enum class ApiKeySource {
    LOCAL_USER,
    BUILD_CONFIG,
    NONE,
}

enum class AiProvider(val displayName: String) {
    GEMINI("Google Gemini (7-Key Pool)"),
}

enum class GeminiModelOption(
    val modelId: String,
    val displayName: String,
) {
    FLASH_2_5("gemini-3.8-flash", "Gemini 3.8 Flash"),
    PRO_2_5("gemini-2.5-pro", "Gemini 2.5 Pro"),
}

enum class GeminiKeySlotStatus {
    EMPTY,
    READY,
    ACTIVE,
    LIMIT_REACHED,
}

data class GeminiKeySlot(
    val slotIndex: Int,
    val key: String = "",
    val maskedPreview: String = "",
    val status: GeminiKeySlotStatus = GeminiKeySlotStatus.EMPTY,
)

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

object GeminiApiKeyValidator {
    fun isValid(rawKey: String): Boolean {
        val cleaned = rawKey.trim()
        return (cleaned.startsWith("AIza") || cleaned.startsWith("AQ.")) && cleaned.length >= 12
    }
}

data class ApiKeyConfigState(
    val hasLocalKey: Boolean = false,
    val maskedPreview: String = "",
    val activeSource: ApiKeySource = ApiKeySource.NONE,
    val selectedProvider: AiProvider = AiProvider.GEMINI,
    val geminiModel: GeminiModelOption = GeminiModelOption.FLASH_2_5,
    val hasLocalGeminiKey: Boolean = false,
    val geminiMaskedPreview: String = "",
    val geminiSource: ApiKeySource = ApiKeySource.NONE,
    val geminiSlots: List<GeminiKeySlot> = List(TOTAL_GEMINI_SLOTS) { GeminiKeySlot(slotIndex = it) },
    val activeGeminiSlotIndex: Int = 0,
    val localAssemblyKey: String = "",
    val hasLocalAssemblyKey: Boolean = false,
    val assemblyMaskedPreview: String = "",
    val assemblySource: ApiKeySource = ApiKeySource.NONE,
    val assemblySlots: List<AssemblyKeySlot> = List(TOTAL_ASSEMBLY_SLOTS) { AssemblyKeySlot(slotIndex = it) },
    val activeAssemblySlotIndex: Int = 0,
    val geminiQuotaSaverEnabled: Boolean = true,
    val customGeminiRelayUrl: String = "",
    val autoRelayOnGeoBlock: Boolean = true,
    val preferRelayFirst: Boolean = false,
    val localLlmEndpointUrl: String = "",
) {
    val hasCustomRelayConfigured: Boolean
        get() = GeminiRelayRouter.isValidRelayUrl(customGeminiRelayUrl)

    val hasLocalLlmConfigured: Boolean
        get() = GeminiRelayRouter.normalizeLocalLlmEndpoint(localLlmEndpointUrl).isNotEmpty()

    val isConfigured: Boolean
        get() = activeSource != ApiKeySource.NONE

    val activeProviderConfigured: Boolean
        get() = geminiSource != ApiKeySource.NONE

    val configuredGeminiSlotCount: Int
        get() = geminiSlots.count { GeminiApiKeyValidator.isValid(it.key) }

    val readyGeminiSlotCount: Int
        get() = geminiSlots.count {
            GeminiApiKeyValidator.isValid(it.key) && it.status != GeminiKeySlotStatus.LIMIT_REACHED
        }

    val hasAnyLimitedGeminiSlot: Boolean
        get() = geminiSlots.any { it.status == GeminiKeySlotStatus.LIMIT_REACHED }

    val configuredAssemblySlotCount: Int
        get() = assemblySlots.count { it.key.isNotBlank() }

    val readyAssemblySlotCount: Int
        get() = assemblySlots.count {
            it.key.isNotBlank() && it.status != AssemblyKeySlotStatus.LIMIT_REACHED
        }

    val hasAnyLimitedAssemblySlot: Boolean
        get() = assemblySlots.any { it.status == AssemblyKeySlotStatus.LIMIT_REACHED }

    companion object {
        const val TOTAL_GEMINI_SLOTS = 7
        const val TOTAL_ASSEMBLY_SLOTS = 6
        const val MISSING_GEMINI_KEY_PROMPT =
            "Gemini API Key (AIza...) အနည်းဆုံး ၁ ခုကို Wallet/အကောင့် ထဲတွင် ထည့်သွင်းပါ"
    }
}

/**
 * Local-first storage interface for the 7-slot Gemini API Key pool & 6-slot AssemblyAI Key pool.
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
    fun getOrderedActiveGeminiKeys(advanceRoundRobin: Boolean = false): List<Pair<Int, String>> {
        val single = getEffectiveGeminiKey()?.trim().orEmpty()
        return if (GeminiApiKeyValidator.isValid(single)) listOf(0 to single) else emptyList()
    }
    fun saveGeminiKeyAtSlot(slotIndex: Int, rawKey: String): Boolean {
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            if (slotIndex == 0) clearLocalApiKey()
            return true
        }
        if (!GeminiApiKeyValidator.isValid(cleaned)) return false
        if (slotIndex == 0) saveLocalApiKey(cleaned)
        return true
    }
    fun clearGeminiKeyAtSlot(slotIndex: Int) {
        if (slotIndex == 0) clearLocalApiKey()
    }
    fun selectActiveGeminiSlot(slotIndex: Int) {}
    fun markGeminiKeyLimited(slotIndex: Int) {}
    fun resetGeminiKeyLimits() {}

    fun getEffectiveAssemblyKey(): String? = null
    fun getLocalAssemblyKey(): String = ""
    fun saveLocalAssemblyKey(rawKey: String) {}
    fun clearLocalAssemblyKey() {}
    fun getOrderedActiveAssemblyKeys(advanceRoundRobin: Boolean = false): List<Pair<Int, String>> {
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

    fun selectGeminiModel(model: GeminiModelOption)
    fun setGeminiQuotaSaverEnabled(enabled: Boolean) {}
    fun saveCustomGeminiRelayUrl(rawUrl: String) {}
    fun setAutoRelayOnGeoBlock(enabled: Boolean) {}
    fun setPreferRelayFirst(enabled: Boolean) {}
    fun saveLocalLlmEndpointUrl(rawUrl: String) {}
}

class SharedPreferencesApiKeyStore @JvmOverloads constructor(
    context: Context,
    private val buildConfigKey: String = "",
    private val buildConfigAssemblyKey: String = "",
) : LocalApiKeyStore {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val geminiRoundRobinCursor = AtomicInteger(0)
    private val assemblyRoundRobinCursor = AtomicInteger(0)

    private val _state = MutableStateFlow(computeState())
    override val state: StateFlow<ApiKeyConfigState> = _state.asStateFlow()

    override fun getEffectiveApiKey(): String? = getEffectiveGeminiKey()

    override fun getLocalApiKey(): String = readValidGeminiSlotKey(0)

    override fun saveLocalApiKey(rawKey: String) {
        saveGeminiKeyAtSlot(0, rawKey)
    }

    override fun clearLocalApiKey() {
        clearGeminiKeyAtSlot(0)
    }

    override fun getEffectiveGeminiKey(): String? {
        return getOrderedActiveGeminiKeys(advanceRoundRobin = false).firstOrNull()?.second
    }

    override fun getOrderedActiveGeminiKeys(advanceRoundRobin: Boolean): List<Pair<Int, String>> {
        val limited = getLimitedGeminiSlotSet()
        val activeSlot = resolveActiveGeminiSlotIndex(
            preferred = getStoredActiveGeminiSlot(),
            limited = limited,
        )

        val readyLocal = mutableListOf<Pair<Int, String>>()
        val seenKeys = mutableSetOf<String>()
        for (offset in 0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS) {
            val idx = (activeSlot + offset) % ApiKeyConfigState.TOTAL_GEMINI_SLOTS
            val key = readValidGeminiSlotKey(idx)
            if (key.isNotEmpty() && idx !in limited && seenKeys.add(key)) {
                readyLocal += idx to key
            }
        }

        val rotatedLocal = if (advanceRoundRobin && readyLocal.size > 1) {
            val start = (geminiRoundRobinCursor.getAndIncrement() and Int.MAX_VALUE) % readyLocal.size
            if (start == 0) readyLocal else readyLocal.drop(start) + readyLocal.take(start)
        } else {
            if (advanceRoundRobin && readyLocal.size == 1) {
                geminiRoundRobinCursor.getAndIncrement()
            }
            readyLocal
        }

        val ordered = rotatedLocal.toMutableList()
        val buildGemini = validBuildConfigKeyOrNull(buildConfigKey, PLACEHOLDER_GEMINI_KEY)
            ?.takeIf { GeminiApiKeyValidator.isValid(it) }
        if (buildGemini != null && seenKeys.add(buildGemini)) {
            ordered += -1 to buildGemini
        }
        return ordered
    }

    override fun saveGeminiKeyAtSlot(slotIndex: Int, rawKey: String): Boolean {
        if (slotIndex !in 0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS) return false
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            clearGeminiKeyAtSlot(slotIndex)
            return true
        }
        if (!GeminiApiKeyValidator.isValid(cleaned)) {
            return false
        }

        val limited = getLimitedGeminiSlotSet().toMutableSet()
        limited.remove(slotIndex)
        val currentActive = getStoredActiveGeminiSlot()
        val shouldSwitchActive = readValidGeminiSlotKey(currentActive).isEmpty() || currentActive in limited

        prefs.edit()
            .putString(geminiPrefKeyForSlot(slotIndex), cleaned)
            .putStringSet(KEY_GEMINI_LIMITED_SLOTS, limited.map { it.toString() }.toSet())
            .apply {
                if (shouldSwitchActive) {
                    putInt(KEY_GEMINI_ACTIVE_SLOT, slotIndex)
                }
            }
            .apply()
        _state.value = computeState()
        return true
    }

    override fun clearGeminiKeyAtSlot(slotIndex: Int) {
        if (slotIndex !in 0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS) return
        val limited = getLimitedGeminiSlotSet().toMutableSet()
        limited.remove(slotIndex)
        val editor = prefs.edit()
            .remove(geminiPrefKeyForSlot(slotIndex))
            .putStringSet(KEY_GEMINI_LIMITED_SLOTS, limited.map { it.toString() }.toSet())

        val currentActive = getStoredActiveGeminiSlot()
        if (currentActive == slotIndex) {
            val fallbackSlot = (0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS)
                .firstOrNull { it != slotIndex && readValidGeminiSlotKey(it).isNotEmpty() && it !in limited }
                ?: (0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS)
                    .firstOrNull { it != slotIndex && readValidGeminiSlotKey(it).isNotEmpty() }
                ?: 0
            editor.putInt(KEY_GEMINI_ACTIVE_SLOT, fallbackSlot)
        }
        editor.apply()
        _state.value = computeState()
    }

    override fun selectActiveGeminiSlot(slotIndex: Int) {
        if (slotIndex !in 0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS) return
        if (readValidGeminiSlotKey(slotIndex).isEmpty()) return
        val limited = getLimitedGeminiSlotSet().toMutableSet()
        limited.remove(slotIndex)
        prefs.edit()
            .putInt(KEY_GEMINI_ACTIVE_SLOT, slotIndex)
            .putStringSet(KEY_GEMINI_LIMITED_SLOTS, limited.map { it.toString() }.toSet())
            .apply()
        _state.value = computeState()
    }

    override fun markGeminiKeyLimited(slotIndex: Int) {
        if (slotIndex !in 0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS) return
        if (readValidGeminiSlotKey(slotIndex).isEmpty()) return
        val limited = getLimitedGeminiSlotSet().toMutableSet()
        limited.add(slotIndex)

        val nextReadySlot = (1 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS)
            .map { (slotIndex + it) % ApiKeyConfigState.TOTAL_GEMINI_SLOTS }
            .firstOrNull { idx -> readValidGeminiSlotKey(idx).isNotEmpty() && idx !in limited }

        prefs.edit()
            .putStringSet(KEY_GEMINI_LIMITED_SLOTS, limited.map { it.toString() }.toSet())
            .apply {
                if (nextReadySlot != null) {
                    putInt(KEY_GEMINI_ACTIVE_SLOT, nextReadySlot)
                }
            }
            .apply()
        _state.value = computeState()
    }

    override fun resetGeminiKeyLimits() {
        val firstConfigured = (0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS)
            .firstOrNull { readValidGeminiSlotKey(it).isNotEmpty() }
            ?: 0
        geminiRoundRobinCursor.set(0)
        prefs.edit()
            .remove(KEY_GEMINI_LIMITED_SLOTS)
            .putInt(KEY_GEMINI_ACTIVE_SLOT, firstConfigured)
            .apply()
        _state.value = computeState()
    }

    override fun getLocalAssemblyKey(): String {
        return readAssemblySlotKey(0)
    }

    override fun getEffectiveAssemblyKey(): String? {
        return getOrderedActiveAssemblyKeys(advanceRoundRobin = false).firstOrNull()?.second
    }

    override fun saveLocalAssemblyKey(rawKey: String) {
        saveAssemblyKeyAtSlot(0, rawKey)
    }

    override fun clearLocalAssemblyKey() {
        clearAssemblyKeyAtSlot(0)
    }

    override fun getOrderedActiveAssemblyKeys(advanceRoundRobin: Boolean): List<Pair<Int, String>> {
        val limited = getLimitedAssemblySlotSet()
        val activeSlot = resolveActiveAssemblySlotIndex(
            preferred = getStoredActiveAssemblySlot(),
            limited = limited,
        )
        val readyLocal = mutableListOf<Pair<Int, String>>()
        val seenKeys = mutableSetOf<String>()

        for (offset in 0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS) {
            val idx = (activeSlot + offset) % ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS
            val key = readAssemblySlotKey(idx)
            if (key.isNotBlank() && idx !in limited && seenKeys.add(key)) {
                readyLocal += idx to key
            }
        }

        val rotatedLocal = if (advanceRoundRobin && readyLocal.size > 1) {
            val start = (assemblyRoundRobinCursor.getAndIncrement() and Int.MAX_VALUE) % readyLocal.size
            if (start == 0) readyLocal else readyLocal.drop(start) + readyLocal.take(start)
        } else {
            if (advanceRoundRobin && readyLocal.size == 1) {
                assemblyRoundRobinCursor.getAndIncrement()
            }
            readyLocal
        }

        val ordered = rotatedLocal.toMutableList()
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
        assemblyRoundRobinCursor.set(0)
        prefs.edit()
            .remove(KEY_ASSEMBLY_LIMITED_SLOTS)
            .putInt(KEY_ASSEMBLY_ACTIVE_SLOT, firstConfigured)
            .apply()
        _state.value = computeState()
    }

    override fun selectGeminiModel(model: GeminiModelOption) {
        prefs.edit().putString(KEY_GEMINI_MODEL, model.name).apply()
        _state.value = computeState()
    }

    override fun setGeminiQuotaSaverEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GEMINI_QUOTA_SAVER, enabled).apply()
        _state.value = computeState()
    }

    override fun saveCustomGeminiRelayUrl(rawUrl: String) {
        val cleaned = rawUrl.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_CUSTOM_GEMINI_RELAY).apply()
        } else {
            val normalized = GeminiRelayRouter.normalizeRelayBaseUrl(cleaned)
            if (normalized.isNotEmpty()) {
                prefs.edit().putString(KEY_CUSTOM_GEMINI_RELAY, normalized).apply()
            }
        }
        _state.value = computeState()
    }

    override fun setAutoRelayOnGeoBlock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_RELAY_ON_GEO, enabled).apply()
        _state.value = computeState()
    }

    override fun setPreferRelayFirst(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PREFER_RELAY_FIRST, enabled).apply()
        _state.value = computeState()
    }

    override fun saveLocalLlmEndpointUrl(rawUrl: String) {
        val cleaned = rawUrl.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_LOCAL_LLM_ENDPOINT).apply()
        } else {
            val normalized = GeminiRelayRouter.normalizeLocalLlmEndpoint(cleaned)
            if (normalized.isNotEmpty()) {
                prefs.edit().putString(KEY_LOCAL_LLM_ENDPOINT, normalized).apply()
            }
        }
        _state.value = computeState()
    }

    private fun readValidGeminiSlotKey(slotIndex: Int): String {
        val raw = prefs.getString(geminiPrefKeyForSlot(slotIndex), "").orEmpty().trim()
        return if (GeminiApiKeyValidator.isValid(raw)) raw else ""
    }

    private fun geminiPrefKeyForSlot(slotIndex: Int): String {
        return if (slotIndex == 0) KEY_GEMINI_API else "${KEY_GEMINI_SLOT_PREFIX}_$slotIndex"
    }

    private fun getStoredActiveGeminiSlot(): Int {
        return prefs.getInt(KEY_GEMINI_ACTIVE_SLOT, 0)
            .coerceIn(0, ApiKeyConfigState.TOTAL_GEMINI_SLOTS - 1)
    }

    private fun getLimitedGeminiSlotSet(): Set<Int> {
        return prefs.getStringSet(KEY_GEMINI_LIMITED_SLOTS, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .filter { it in 0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS }
            .toSet()
    }

    private fun resolveActiveGeminiSlotIndex(preferred: Int, limited: Set<Int>): Int {
        val preferredKey = readValidGeminiSlotKey(preferred)
        if (preferredKey.isNotEmpty() && preferred !in limited) return preferred
        val firstReady = (0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS)
            .firstOrNull { readValidGeminiSlotKey(it).isNotEmpty() && it !in limited }
        if (firstReady != null) return firstReady
        if (preferredKey.isNotEmpty()) return preferred
        return (0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS)
            .firstOrNull { readValidGeminiSlotKey(it).isNotEmpty() }
            ?: 0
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

    private fun resolveActiveAssemblySlotIndex(preferred: Int, limited: Set<Int>): Int {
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
        val geminiModel = prefs.getString(KEY_GEMINI_MODEL, null)
            ?.let { runCatching { GeminiModelOption.valueOf(it) }.getOrNull() }
            ?: GeminiModelOption.FLASH_2_5

        val limitedGeminiSlots = getLimitedGeminiSlotSet()
        val activeGeminiSlot = resolveActiveGeminiSlotIndex(
            preferred = getStoredActiveGeminiSlot(),
            limited = limitedGeminiSlots,
        )
        val geminiSlotList = (0 until ApiKeyConfigState.TOTAL_GEMINI_SLOTS).map { idx ->
            val key = readValidGeminiSlotKey(idx)
            val status = when {
                key.isEmpty() -> GeminiKeySlotStatus.EMPTY
                idx in limitedGeminiSlots -> GeminiKeySlotStatus.LIMIT_REACHED
                idx == activeGeminiSlot -> GeminiKeySlotStatus.ACTIVE
                else -> GeminiKeySlotStatus.READY
            }
            GeminiKeySlot(
                slotIndex = idx,
                key = key,
                maskedPreview = maskKey(key),
                status = status,
            )
        }
        val anyLocalGeminiConfigured = geminiSlotList.any { it.key.isNotEmpty() }
        val activeLocalGeminiKey = geminiSlotList.firstOrNull {
            it.slotIndex == activeGeminiSlot && it.key.isNotEmpty()
        }?.key ?: geminiSlotList.firstOrNull { it.key.isNotEmpty() }?.key.orEmpty()

        val buildGemini = validBuildConfigKeyOrNull(buildConfigKey, PLACEHOLDER_GEMINI_KEY)
            ?.takeIf { GeminiApiKeyValidator.isValid(it) }
        val geminiSource = when {
            anyLocalGeminiConfigured -> ApiKeySource.LOCAL_USER
            buildGemini != null -> ApiKeySource.BUILD_CONFIG
            else -> ApiKeySource.NONE
        }
        val activeGemini = activeLocalGeminiKey.ifBlank { buildGemini.orEmpty() }
        val geminiMask = maskKey(activeGemini)

        val limitedAssemblySlots = getLimitedAssemblySlotSet()
        val activeAssemblySlot = resolveActiveAssemblySlotIndex(
            preferred = getStoredActiveAssemblySlot(),
            limited = limitedAssemblySlots,
        )
        val assemblySlotList = (0 until ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS).map { idx ->
            val key = readAssemblySlotKey(idx)
            val status = when {
                key.isBlank() -> AssemblyKeySlotStatus.EMPTY
                idx in limitedAssemblySlots -> AssemblyKeySlotStatus.LIMIT_REACHED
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
        val primaryLocalAssembly = assemblySlotList.firstOrNull()?.key.orEmpty()
        val anyLocalAssemblyConfigured = assemblySlotList.any { it.key.isNotBlank() }
        val activeLocalAssemblyKey = assemblySlotList.firstOrNull {
            it.slotIndex == activeAssemblySlot && it.key.isNotBlank()
        }?.key ?: assemblySlotList.firstOrNull { it.key.isNotBlank() }?.key.orEmpty()

        val buildAssembly = validBuildConfigKeyOrNull(buildConfigAssemblyKey, PLACEHOLDER_ASSEMBLY_KEY)
        val assemblySource = when {
            anyLocalAssemblyConfigured -> ApiKeySource.LOCAL_USER
            buildAssembly != null -> ApiKeySource.BUILD_CONFIG
            else -> ApiKeySource.NONE
        }
        val activeAssembly = activeLocalAssemblyKey.ifBlank { buildAssembly.orEmpty() }

        return ApiKeyConfigState(
            hasLocalKey = anyLocalGeminiConfigured,
            maskedPreview = geminiMask,
            activeSource = geminiSource,
            selectedProvider = AiProvider.GEMINI,
            geminiModel = geminiModel,
            hasLocalGeminiKey = anyLocalGeminiConfigured,
            geminiMaskedPreview = geminiMask,
            geminiSource = geminiSource,
            geminiSlots = geminiSlotList,
            activeGeminiSlotIndex = activeGeminiSlot,
            localAssemblyKey = primaryLocalAssembly,
            hasLocalAssemblyKey = primaryLocalAssembly.isNotBlank(),
            assemblyMaskedPreview = maskKey(activeAssembly),
            assemblySource = assemblySource,
            assemblySlots = assemblySlotList,
            activeAssemblySlotIndex = activeAssemblySlot,
            geminiQuotaSaverEnabled = prefs.getBoolean(KEY_GEMINI_QUOTA_SAVER, true),
            customGeminiRelayUrl = prefs.getString(KEY_CUSTOM_GEMINI_RELAY, "").orEmpty(),
            autoRelayOnGeoBlock = prefs.getBoolean(KEY_AUTO_RELAY_ON_GEO, true),
            preferRelayFirst = prefs.getBoolean(KEY_PREFER_RELAY_FIRST, false),
            localLlmEndpointUrl = prefs.getString(KEY_LOCAL_LLM_ENDPOINT, "").orEmpty(),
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
        private const val KEY_GEMINI_SLOT_PREFIX = "gemini_api_key_slot"
        private const val KEY_GEMINI_ACTIVE_SLOT = "gemini_active_slot_index"
        private const val KEY_GEMINI_LIMITED_SLOTS = "gemini_limited_slots"
        private const val KEY_ASSEMBLY_API = "assembly_api_key_local"
        private const val KEY_ASSEMBLY_SLOT_PREFIX = "assembly_api_key_slot"
        private const val KEY_ASSEMBLY_ACTIVE_SLOT = "assembly_active_slot_index"
        private const val KEY_ASSEMBLY_LIMITED_SLOTS = "assembly_limited_slots"
        private const val KEY_GEMINI_MODEL = "gemini_model_option"
        private const val KEY_GEMINI_QUOTA_SAVER = "gemini_quota_saver_enabled"
        private const val KEY_CUSTOM_GEMINI_RELAY = "custom_gemini_relay_url"
        private const val KEY_AUTO_RELAY_ON_GEO = "auto_relay_on_geo_block"
        private const val KEY_PREFER_RELAY_FIRST = "prefer_gemini_relay_first"
        private const val KEY_LOCAL_LLM_ENDPOINT = "local_llm_endpoint_url"
        private const val PLACEHOLDER_GEMINI_KEY = "MY_GEMINI_API_KEY"
        private const val PLACEHOLDER_ASSEMBLY_KEY = "MY_ASSEMBLY_API_KEY"
    }
}
