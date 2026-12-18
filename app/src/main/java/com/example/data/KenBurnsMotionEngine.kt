package com.example.data

import android.content.Context
import com.example.model.AudioEnergyBucket
import com.example.model.KenBurnsMotionConfig
import com.example.model.KenBurnsMotionPreset
import com.example.model.SrtCue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

data class KenBurnsFrameTransform(
    val scale: Float,
    val panXNormalized: Float,
    val panYNormalized: Float,
)

/**
 * Pure-Kotlin deterministic Auto Ken Burns & Beat Punch-Zoom motion engine.
 * - Continuously drives smooth zoom + subtle camera drift inside safe zoomed margins (zero black edges).
 * - Triggers crisp punch-zoom pulses locked onto audio energy peaks & dramatic subtitle beats.
 */
object KenBurnsMotionEngine {

    private const val MIN_BEAT_SEPARATION_MS = 1_800L
    private const val PUNCH_ATTACK_MS = 95f
    private const val PUNCH_RELEASE_MS = 380f

    fun sanitizeConfig(config: KenBurnsMotionConfig): KenBurnsMotionConfig {
        return config.copy(
            slowZoomAmount = config.slowZoomAmount.coerceIn(0.00f, 0.18f),
            punchStrength = config.punchStrength.coerceIn(0.00f, 0.15f),
            cycleDurationMs = config.cycleDurationMs.coerceIn(4_000L, 16_000L),
        )
    }

    fun applyPreset(preset: KenBurnsMotionPreset): KenBurnsMotionConfig {
        return when (preset) {
            KenBurnsMotionPreset.OFF -> KenBurnsMotionConfig(
                enabled = false,
                preset = KenBurnsMotionPreset.OFF,
            )

            KenBurnsMotionPreset.CINEMA_DRIFT -> KenBurnsMotionConfig(
                enabled = true,
                preset = KenBurnsMotionPreset.CINEMA_DRIFT,
                slowZoomAmount = 0.08f,
                panDriftEnabled = true,
                punchZoomOnBeats = false,
                punchStrength = 0.04f,
                cycleDurationMs = 9_500L,
            )

            KenBurnsMotionPreset.REELS_DYNAMIC -> KenBurnsMotionConfig(
                enabled = true,
                preset = KenBurnsMotionPreset.REELS_DYNAMIC,
                slowZoomAmount = 0.08f,
                panDriftEnabled = true,
                punchZoomOnBeats = true,
                punchStrength = 0.07f,
                cycleDurationMs = 7_500L,
            )

            KenBurnsMotionPreset.ACTION_PUNCH -> KenBurnsMotionConfig(
                enabled = true,
                preset = KenBurnsMotionPreset.ACTION_PUNCH,
                slowZoomAmount = 0.11f,
                panDriftEnabled = true,
                punchZoomOnBeats = true,
                punchStrength = 0.11f,
                cycleDurationMs = 6_000L,
            )
        }
    }

    /**
     * Extracts deterministic Punch-Zoom beat timestamps from sampled audio energy peaks and
     * narrative cue transitions so zooms snap onto real climax hits even without API keys.
     */
    fun extractBeatPeaks(
        audioBuckets: List<AudioEnergyBucket>,
        cues: List<SrtCue>,
        totalDurationMs: Long,
        maxPeaks: Int = 36,
    ): List<Long> {
        val safeTotal = totalDurationMs.coerceAtLeast(1_000L)
        data class ScoredBeat(val timeMs: Long, val score: Float)

        val candidates = mutableListOf<ScoredBeat>()

        // 1. Audio transient & local-peak hits
        audioBuckets.forEachIndexed { idx, bucket ->
            val midMs = ((bucket.startMs + bucket.endMs) / 2L).coerceIn(300L, safeTotal)
            val prevEnergy = audioBuckets.getOrNull(idx - 1)?.normalizedEnergy ?: 0f
            val nextEnergy = audioBuckets.getOrNull(idx + 1)?.normalizedEnergy ?: 0f
            val isLocalPeak = bucket.normalizedEnergy >= prevEnergy && bucket.normalizedEnergy >= nextEnergy
            val jump = (bucket.normalizedEnergy - prevEnergy).coerceAtLeast(0f)
            if (bucket.normalizedEnergy >= 0.62f && (isLocalPeak || jump >= 0.18f)) {
                candidates += ScoredBeat(
                    timeMs = midMs,
                    score = bucket.normalizedEnergy * 100f + jump * 35f,
                )
            }
        }

        // 2. Dramatic narrative cue boundaries (especially exclamation/question/scene changes)
        cues.forEachIndexed { idx, cue ->
            if (cue.startMs in 300L..safeTotal) {
                val dramatic = cue.text.contains('!') ||
                    cue.text.contains('?') ||
                    cue.text.contains("🔥") ||
                    cue.text.contains("။") ||
                    idx % 3 == 0
                if (dramatic) {
                    val baseScore = if (cue.text.contains('!') || cue.text.contains('?')) 76f else 54f
                    candidates += ScoredBeat(timeMs = cue.startMs, score = baseScore)
                }
            }
        }

        // 3. Fallback steady rhythmic anchors if neither audio nor cues supplied beats
        if (candidates.isEmpty() && safeTotal >= 4_000L) {
            var t = 2_800L
            while (t < safeTotal - 800L) {
                candidates += ScoredBeat(timeMs = t, score = 45f)
                t += 4_200L
            }
        }

        // Non-maximum suppression keeping crisp separation between punch zooms
        val picked = mutableListOf<Long>()
        for (item in candidates.sortedByDescending { it.score }) {
            if (picked.none { existing -> abs(existing - item.timeMs) < MIN_BEAT_SEPARATION_MS }) {
                picked += item.timeMs
                if (picked.size >= maxPeaks.coerceIn(1, 64)) break
            }
        }
        return picked.sorted()
    }

    /**
     * Evaluates the GPU Ken Burns + Beat Punch-Zoom transform at [timeMs].
     * Guarantees `abs(panXNormalized)` and `abs(panYNormalized)` remain strictly within the
     * cropped UV margin `(scale - 1f) / (2f * scale)` so no black edge ever becomes visible.
     */
    fun evaluateMotionAt(
        timeMs: Long,
        config: KenBurnsMotionConfig,
        beatPeakTimesMs: List<Long> = emptyList(),
    ): KenBurnsFrameTransform {
        if (!config.enabled) {
            return KenBurnsFrameTransform(scale = 1.0f, panXNormalized = 0f, panYNormalized = 0f)
        }
        val safe = sanitizeConfig(config)
        val tMs = timeMs.coerceAtLeast(0L)
        val cycleMs = safe.cycleDurationMs.toDouble()
        val phase = 2.0 * PI * (tMs.toDouble() / cycleMs)

        // Smooth ping-pong Ken Burns breathing zoom: always keeps >= 1.015f base cushion when enabled
        val baseCushion = if (safe.slowZoomAmount > 0.001f || safe.panDriftEnabled) 0.018f else 0f
        val zoomOscillation = (0.5 * (1.0 - cos(phase))).toFloat() * safe.slowZoomAmount

        // Punch-Zoom burst envelope around nearest audio/cue beat peak
        var punchPulse = 0f
        if (safe.punchZoomOnBeats && safe.punchStrength > 0.001f && beatPeakTimesMs.isNotEmpty()) {
            for (peakMs in beatPeakTimesMs) {
                val dt = (tMs - peakMs).toFloat()
                if (dt >= -PUNCH_ATTACK_MS && dt <= PUNCH_RELEASE_MS) {
                    val env = if (dt < 0f) {
                        val u = ((dt + PUNCH_ATTACK_MS) / PUNCH_ATTACK_MS).coerceIn(0f, 1f)
                        u * u * (3f - 2f * u) // smoothstep attack
                    } else {
                        val u = (dt / PUNCH_RELEASE_MS).coerceIn(0f, 1f)
                        (1f - u).pow(2.1f) // crisp punchy decay
                    }
                    if (env > punchPulse) {
                        punchPulse = env
                    }
                }
            }
        }

        val scale = (1.0f + baseCushion + zoomOscillation + punchPulse * safe.punchStrength)
            .coerceIn(1.0f, 1.38f)

        val maxSafePan = (((scale - 1f) / (2f * scale)) * 0.78f).coerceAtLeast(0f)
        val (panX, panY) = if (safe.panDriftEnabled && maxSafePan > 1e-4f) {
            val rawX = sin(phase * 0.55).toFloat() * maxSafePan * 0.85f
            val rawY = cos(phase * 0.42 + 0.7).toFloat() * maxSafePan * 0.65f
            rawX.coerceIn(-maxSafePan, maxSafePan) to rawY.coerceIn(-maxSafePan, maxSafePan)
        } else {
            0f to 0f
        }

        return KenBurnsFrameTransform(
            scale = scale,
            panXNormalized = panX,
            panYNormalized = panY,
        )
    }
}

interface KenBurnsMotionStore {
    val state: StateFlow<KenBurnsMotionConfig>
    fun update(transform: (KenBurnsMotionConfig) -> KenBurnsMotionConfig)
    fun applyPreset(preset: KenBurnsMotionPreset)
    fun resetDefault()
}

class SharedPreferencesKenBurnsStore(
    context: Context,
) : KenBurnsMotionStore {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _state = MutableStateFlow(loadState())
    override val state: StateFlow<KenBurnsMotionConfig> = _state.asStateFlow()

    override fun update(transform: (KenBurnsMotionConfig) -> KenBurnsMotionConfig) {
        val next = KenBurnsMotionEngine.sanitizeConfig(transform(_state.value))
        persist(next)
        _state.value = next
    }

    override fun applyPreset(preset: KenBurnsMotionPreset) {
        val next = KenBurnsMotionEngine.applyPreset(preset)
        persist(next)
        _state.value = next
    }

    override fun resetDefault() {
        val defaults = KenBurnsMotionConfig()
        persist(defaults)
        _state.value = defaults
    }

    private fun persist(config: KenBurnsMotionConfig) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putString(KEY_PRESET, config.preset.name)
            .putFloat(KEY_SLOW_ZOOM, config.slowZoomAmount)
            .putBoolean(KEY_PAN_DRIFT, config.panDriftEnabled)
            .putBoolean(KEY_PUNCH_BEATS, config.punchZoomOnBeats)
            .putFloat(KEY_PUNCH_STRENGTH, config.punchStrength)
            .putLong(KEY_CYCLE_MS, config.cycleDurationMs)
            .apply()
    }

    private fun loadState(): KenBurnsMotionConfig {
        val presetName = prefs.safeString(KEY_PRESET, KenBurnsMotionPreset.OFF.name)
        val preset = KenBurnsMotionPreset.entries.firstOrNull { it.name == presetName }
            ?: KenBurnsMotionPreset.OFF
        return KenBurnsMotionEngine.sanitizeConfig(
            KenBurnsMotionConfig(
                enabled = prefs.safeBoolean(KEY_ENABLED, false),
                preset = preset,
                slowZoomAmount = prefs.safeFloat(KEY_SLOW_ZOOM, 0.08f),
                panDriftEnabled = prefs.safeBoolean(KEY_PAN_DRIFT, true),
                punchZoomOnBeats = prefs.safeBoolean(KEY_PUNCH_BEATS, true),
                punchStrength = prefs.safeFloat(KEY_PUNCH_STRENGTH, 0.07f),
                cycleDurationMs = prefs.safeLong(KEY_CYCLE_MS, 8_000L),
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "mini_recap_ken_burns_motion_prefs"
        private const val KEY_ENABLED = "kb_enabled"
        private const val KEY_PRESET = "kb_preset"
        private const val KEY_SLOW_ZOOM = "kb_slow_zoom"
        private const val KEY_PAN_DRIFT = "kb_pan_drift"
        private const val KEY_PUNCH_BEATS = "kb_punch_beats"
        private const val KEY_PUNCH_STRENGTH = "kb_punch_strength"
        private const val KEY_CYCLE_MS = "kb_cycle_ms"
    }
}
