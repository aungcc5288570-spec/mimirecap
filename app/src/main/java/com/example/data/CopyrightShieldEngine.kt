package com.example.data

import android.content.Context
import com.example.model.CopyrightShieldConfig
import com.example.model.CopyrightShieldPreset
import com.example.model.ShieldColorTone
import com.example.model.TimelineClip
import com.example.model.VideoUpscaleTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class ShieldShaderParams(
    val mirrorHorizontal: Boolean,
    val effectiveScale: Float,
    val rotationRadians: Float,
    val redGain: Float,
    val greenGain: Float,
    val blueGain: Float,
    val brightnessShift: Float,
    val contrastScale: Float,
    val vignetteStrength: Float,
    val bloodFilterEnabled: Boolean = false,
    val bloodFilterStrength: Float = 0.72f,
    val cinemaParallaxEnabled: Boolean = false,
    val cinemaParallaxStrength: Float = 0.70f,
    val smooth60FpsEnabled: Boolean = false,
    val aiSuperResEnabled: Boolean = false,
    val superResStrength: Float = 0.72f,
    val deblockDenoiseStrength: Float = 0.45f,
    val upscaleTarget: VideoUpscaleTarget = VideoUpscaleTarget.FULL_HD_1080P,
)

object CopyrightShieldEngine {

    fun sanitizeConfig(config: CopyrightShieldConfig): CopyrightShieldConfig {
        return config.copy(
            microZoomScale = config.microZoomScale.coerceIn(1.00f, 1.20f),
            subtleRotationDeg = config.subtleRotationDeg.coerceIn(-2.5f, 2.5f),
            brightnessShift = config.brightnessShift.coerceIn(-0.14f, 0.14f),
            contrastScale = config.contrastScale.coerceIn(0.85f, 1.22f),
            vignetteStrength = config.vignetteStrength.coerceIn(0.0f, 0.50f),
            sliceIntervalSec = config.sliceIntervalSec.coerceIn(3, 12),
            bypassSpeedMultiplier = config.bypassSpeedMultiplier.coerceIn(1.00f, 1.20f),
            bloodFilterStrength = config.bloodFilterStrength.coerceIn(0.0f, 1.0f),
            cinemaParallaxStrength = config.cinemaParallaxStrength.coerceIn(0.0f, 1.0f),
            superResStrength = config.superResStrength.coerceIn(0.0f, 1.0f),
            deblockDenoiseStrength = config.deblockDenoiseStrength.coerceIn(0.0f, 1.0f),
        )
    }

    fun applyPreset(preset: CopyrightShieldPreset): CopyrightShieldConfig {
        return when (preset) {
            CopyrightShieldPreset.OFF -> CopyrightShieldConfig(
                enabled = false,
                preset = CopyrightShieldPreset.OFF,
            )
            CopyrightShieldPreset.YOUTUBE_SAFE -> CopyrightShieldConfig(
                enabled = true,
                preset = CopyrightShieldPreset.YOUTUBE_SAFE,
                mirrorHorizontal = true,
                microZoomScale = 1.07f,
                subtleRotationDeg = 0.8f,
                colorTone = ShieldColorTone.CINEMA_WARM,
                brightnessShift = 0.02f,
                contrastScale = 1.06f,
                vignetteStrength = 0.14f,
                autoSliceEnabled = true,
                sliceIntervalSec = 5,
                bypassSpeedMultiplier = 1.04f,
                alternateSpeedJitter = true,
                bloodFilterEnabled = true,
                bloodFilterStrength = 0.72f,
                cinemaParallaxEnabled = true,
                cinemaParallaxStrength = 0.55f,
            )
            CopyrightShieldPreset.REELS_SAFE -> CopyrightShieldConfig(
                enabled = true,
                preset = CopyrightShieldPreset.REELS_SAFE,
                mirrorHorizontal = false,
                microZoomScale = 1.06f,
                subtleRotationDeg = 0.0f,
                colorTone = ShieldColorTone.CINEMA_WARM,
                brightnessShift = 0.02f,
                contrastScale = 1.06f,
                vignetteStrength = 0.14f,
                autoSliceEnabled = false,
                sliceIntervalSec = 5,
                bypassSpeedMultiplier = 1.05f,
                alternateSpeedJitter = false,
            )
            CopyrightShieldPreset.LIGHT_SHIELD -> CopyrightShieldConfig(
                enabled = true,
                preset = CopyrightShieldPreset.LIGHT_SHIELD,
                mirrorHorizontal = true,
                microZoomScale = 1.05f,
                subtleRotationDeg = 0.6f,
                colorTone = ShieldColorTone.VIVID_POP,
                brightnessShift = 0.01f,
                contrastScale = 1.05f,
                vignetteStrength = 0.10f,
                autoSliceEnabled = false,
                sliceIntervalSec = 6,
                bypassSpeedMultiplier = 1.04f,
                alternateSpeedJitter = false,
            )
            CopyrightShieldPreset.STRONG_SHIELD -> CopyrightShieldConfig(
                enabled = true,
                preset = CopyrightShieldPreset.STRONG_SHIELD,
                mirrorHorizontal = true,
                microZoomScale = 1.10f,
                subtleRotationDeg = 1.2f,
                colorTone = ShieldColorTone.CINEMA_WARM,
                brightnessShift = 0.03f,
                contrastScale = 1.09f,
                vignetteStrength = 0.22f,
                autoSliceEnabled = true,
                sliceIntervalSec = 5,
                bypassSpeedMultiplier = 1.08f,
                alternateSpeedJitter = true,
            )
        }
    }

    /**
     * Computes geometric zoom guaranteed to eliminate black corners caused by subtle rotation
     * on standard 16:9 / 9:16 frames: |cos(theta)| + aspectMax * |sin(theta)| approximation.
     */
    fun computeEffectiveScale(config: CopyrightShieldConfig): Float {
        val safe = sanitizeConfig(config)
        val rad = abs(safe.subtleRotationDeg) * (PI / 180.0)
        val rotationBoost = (cos(rad) + 1.85 * sin(rad)).toFloat().coerceAtLeast(1.0f)
        val parallaxOverscan = if (safe.cinemaParallaxEnabled) {
            1.05f + 0.045f * safe.cinemaParallaxStrength
        } else {
            1.0f
        }
        return maxOf(safe.microZoomScale, rotationBoost, parallaxOverscan).coerceIn(1.0f, 1.32f)
    }

    fun computeShaderParams(config: CopyrightShieldConfig): ShieldShaderParams {
        val safe = sanitizeConfig(config)
        val (rGain, gGain, bGain) = when (safe.colorTone) {
            ShieldColorTone.ORIGINAL -> Triple(1.00f, 1.00f, 1.00f)
            ShieldColorTone.CINEMA_WARM -> Triple(1.08f, 1.01f, 0.91f)
            ShieldColorTone.COOL_NOIR -> Triple(0.92f, 0.99f, 1.10f)
            ShieldColorTone.VIVID_POP -> Triple(1.04f, 1.04f, 1.04f)
        }
        val extraContrast = if (safe.colorTone == ShieldColorTone.VIVID_POP) 0.04f else 0f
        return ShieldShaderParams(
            mirrorHorizontal = safe.mirrorHorizontal,
            effectiveScale = computeEffectiveScale(safe),
            rotationRadians = (safe.subtleRotationDeg * (PI / 180.0)).toFloat(),
            redGain = rGain,
            greenGain = gGain,
            blueGain = bGain,
            brightnessShift = safe.brightnessShift,
            contrastScale = (safe.contrastScale + extraContrast).coerceIn(0.85f, 1.28f),
            vignetteStrength = safe.vignetteStrength,
            bloodFilterEnabled = safe.bloodFilterEnabled,
            bloodFilterStrength = safe.bloodFilterStrength,
            cinemaParallaxEnabled = safe.cinemaParallaxEnabled,
            cinemaParallaxStrength = safe.cinemaParallaxStrength,
            smooth60FpsEnabled = safe.smooth60FpsEnabled,
            aiSuperResEnabled = safe.aiSuperResEnabled,
            superResStrength = safe.superResStrength,
            deblockDenoiseStrength = safe.deblockDenoiseStrength,
            upscaleTarget = safe.upscaleTarget,
        )
    }

    fun resolveTargetUpscaleLongEdgePx(
        config: CopyrightShieldConfig,
        safetyProfile: RenderSafetyProfile,
    ): Int {
        if (!config.aiSuperResEnabled) return 0
        val desired = config.upscaleTarget.targetLongEdgePx
        if (desired <= 0) return 0
        val hardwareMax = when {
            safetyProfile.isLowMemory || safetyProfile.thermalTier == DeviceThermalTier.THROTTLING -> 1280
            safetyProfile.thermalTier == DeviceThermalTier.WARM -> 2560
            else -> 3840
        }
        return desired.coerceAtMost(hardwareMax)
    }

    fun resolveTargetEncoderBitrateBps(config: CopyrightShieldConfig): Int {
        val upscaleBps = if (config.aiSuperResEnabled) {
            when (config.upscaleTarget) {
                VideoUpscaleTarget.UHD_4K -> 18_000_000
                VideoUpscaleTarget.QHD_2K -> 12_000_000
                VideoUpscaleTarget.FULL_HD_1080P -> 8_500_000
                VideoUpscaleTarget.NATIVE -> 7_500_000
            }
        } else {
            0
        }
        val fpsBps = if (config.smooth60FpsEnabled) 8_000_000 else 0
        return maxOf(upscaleBps, fpsBps)
    }

    /**
     * Slices timeline clips into fixed [intervalSec] chunks and applies base speed + subtle alternating
     * speed jitter (+0.03x / -0.02x) so audio-visual fingerprints break without hurting voice pacing.
     */
    fun sliceClipsForCopyrightBypass(
        clips: List<TimelineClip>,
        intervalSec: Int,
        baseSpeed: Float,
        alternateJitter: Boolean,
        sliceIdPrefix: String = "shield_slice",
    ): List<TimelineClip> {
        if (clips.isEmpty()) return emptyList()
        val chunkMs = intervalSec.coerceIn(3, 12) * 1000L
        val safeBaseSpeed = baseSpeed.coerceIn(0.5f, 2.0f)
        var sliceCounter = 0

        return buildList {
            for (clip in clips) {
                val totalRaw = clip.rawDurationMs
                if (totalRaw <= chunkMs + 450L) {
                    val jitterOffset = if (alternateJitter) {
                        if (sliceCounter % 2 == 0) 0.03f else -0.02f
                    } else {
                        0f
                    }
                    val targetSpeed = (clip.speed * safeBaseSpeed + jitterOffset).coerceIn(0.5f, 2.0f)
                    add(
                        clip.copy(
                            id = "${sliceIdPrefix}_${++sliceCounter}",
                            speed = targetSpeed,
                        )
                    )
                    continue
                }

                var cursor = clip.sourceStartMs
                var subPart = 1
                while (cursor < clip.sourceEndMs) {
                    val remaining = clip.sourceEndMs - cursor
                    val step = if (remaining <= chunkMs + 600L) remaining else chunkMs
                    val end = (cursor + step).coerceAtMost(clip.sourceEndMs)
                    val jitterOffset = if (alternateJitter) {
                        if (sliceCounter % 2 == 0) 0.03f else -0.02f
                    } else {
                        0f
                    }
                    val targetSpeed = (clip.speed * safeBaseSpeed + jitterOffset).coerceIn(0.5f, 2.0f)
                    add(
                        TimelineClip(
                            id = "${sliceIdPrefix}_${++sliceCounter}",
                            label = "${clip.label} • S$subPart",
                            sourceUri = clip.sourceUri,
                            sourceStartMs = cursor,
                            sourceEndMs = end,
                            speed = targetSpeed,
                        )
                    )
                    subPart++
                    cursor = end
                }
            }
        }
    }

    fun estimateProtectionScore(config: CopyrightShieldConfig): Int {
        if (!config.enabled && !config.cinemaParallaxEnabled) return 0
        val safe = sanitizeConfig(config)
        var score = 0
        if (safe.enabled && safe.mirrorHorizontal) score += 24
        if (safe.enabled && safe.microZoomScale >= 1.03f) {
            score += ((safe.microZoomScale - 1.0f) * 180f).roundToInt().coerceIn(8, 20)
        }
        if (safe.enabled && abs(safe.subtleRotationDeg) >= 0.3f) score += 12
        if (safe.enabled && (safe.colorTone != ShieldColorTone.ORIGINAL ||
            abs(safe.contrastScale - 1f) >= 0.03f ||
            abs(safe.brightnessShift) >= 0.02f)
        ) {
            score += 18
        }
        if (safe.enabled && safe.vignetteStrength >= 0.06f) score += 8
        if (safe.enabled && (safe.bypassSpeedMultiplier >= 1.03f || safe.alternateSpeedJitter)) score += 12
        if (safe.enabled && safe.autoSliceEnabled) score += 10
        if (safe.cinemaParallaxEnabled) score += 14
        return score.coerceIn(0, 100)
    }
}

interface CopyrightShieldStore {
    val state: StateFlow<CopyrightShieldConfig>
    fun update(transform: (CopyrightShieldConfig) -> CopyrightShieldConfig)
    fun applyPreset(preset: CopyrightShieldPreset)
    fun resetDefault()
}

class SharedPreferencesCopyrightShieldStore(
    context: Context,
) : CopyrightShieldStore {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _state = MutableStateFlow(loadState())
    override val state: StateFlow<CopyrightShieldConfig> = _state.asStateFlow()

    override fun update(transform: (CopyrightShieldConfig) -> CopyrightShieldConfig) {
        val next = CopyrightShieldEngine.sanitizeConfig(transform(_state.value))
        persist(next)
        _state.value = next
    }

    override fun applyPreset(preset: CopyrightShieldPreset) {
        val next = CopyrightShieldEngine.applyPreset(preset)
        persist(next)
        _state.value = next
    }

    override fun resetDefault() {
        val defaults = CopyrightShieldConfig()
        persist(defaults)
        _state.value = defaults
    }

    private fun persist(config: CopyrightShieldConfig) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putString(KEY_PRESET, config.preset.name)
            .putBoolean(KEY_MIRROR, config.mirrorHorizontal)
            .putFloat(KEY_ZOOM, config.microZoomScale)
            .putFloat(KEY_ROTATION, config.subtleRotationDeg)
            .putString(KEY_COLOR_TONE, config.colorTone.name)
            .putFloat(KEY_BRIGHTNESS, config.brightnessShift)
            .putFloat(KEY_CONTRAST, config.contrastScale)
            .putFloat(KEY_VIGNETTE, config.vignetteStrength)
            .putBoolean(KEY_AUTO_SLICE, config.autoSliceEnabled)
            .putInt(KEY_SLICE_SEC, config.sliceIntervalSec)
            .putFloat(KEY_SPEED, config.bypassSpeedMultiplier)
            .putBoolean(KEY_JITTER, config.alternateSpeedJitter)
            .putBoolean(KEY_BLOOD_FILTER, config.bloodFilterEnabled)
            .putFloat(KEY_BLOOD_STRENGTH, config.bloodFilterStrength)
            .putBoolean(KEY_PARALLAX, config.cinemaParallaxEnabled)
            .putFloat(KEY_PARALLAX_STRENGTH, config.cinemaParallaxStrength)
            .putBoolean(KEY_SMOOTH_60FPS, config.smooth60FpsEnabled)
            .putBoolean(KEY_SUPER_RES, config.aiSuperResEnabled)
            .putFloat(KEY_SUPER_RES_STRENGTH, config.superResStrength)
            .putFloat(KEY_DEBLOCK_STRENGTH, config.deblockDenoiseStrength)
            .putString(KEY_UPSCALE_TARGET, config.upscaleTarget.name)
            .apply()
    }

    private fun loadState(): CopyrightShieldConfig {
        val presetName = prefs.safeString(KEY_PRESET, CopyrightShieldPreset.OFF.name)
        val preset = CopyrightShieldPreset.entries.firstOrNull { it.name == presetName }
            ?: CopyrightShieldPreset.OFF
        val toneName = prefs.safeString(KEY_COLOR_TONE, ShieldColorTone.ORIGINAL.name)
        val tone = ShieldColorTone.entries.firstOrNull { it.name == toneName }
            ?: ShieldColorTone.ORIGINAL
        val upscaleName = prefs.safeString(KEY_UPSCALE_TARGET, VideoUpscaleTarget.FULL_HD_1080P.name)
        val upscaleTarget = VideoUpscaleTarget.entries.firstOrNull { it.name == upscaleName }
            ?: VideoUpscaleTarget.FULL_HD_1080P

        return CopyrightShieldEngine.sanitizeConfig(
            CopyrightShieldConfig(
                enabled = prefs.safeBoolean(KEY_ENABLED, false),
                preset = preset,
                mirrorHorizontal = prefs.safeBoolean(KEY_MIRROR, false),
                microZoomScale = prefs.safeFloat(KEY_ZOOM, 1.00f),
                subtleRotationDeg = prefs.safeFloat(KEY_ROTATION, 0.0f),
                colorTone = tone,
                brightnessShift = prefs.safeFloat(KEY_BRIGHTNESS, 0.0f),
                contrastScale = prefs.safeFloat(KEY_CONTRAST, 1.00f),
                vignetteStrength = prefs.safeFloat(KEY_VIGNETTE, 0.0f),
                autoSliceEnabled = prefs.safeBoolean(KEY_AUTO_SLICE, false),
                sliceIntervalSec = prefs.safeInt(KEY_SLICE_SEC, 5),
                bypassSpeedMultiplier = prefs.safeFloat(KEY_SPEED, 1.00f),
                alternateSpeedJitter = prefs.safeBoolean(KEY_JITTER, false),
                bloodFilterEnabled = prefs.safeBoolean(KEY_BLOOD_FILTER, false),
                bloodFilterStrength = prefs.safeFloat(KEY_BLOOD_STRENGTH, 0.72f),
                cinemaParallaxEnabled = prefs.safeBoolean(KEY_PARALLAX, false),
                cinemaParallaxStrength = prefs.safeFloat(KEY_PARALLAX_STRENGTH, 0.70f),
                smooth60FpsEnabled = prefs.safeBoolean(KEY_SMOOTH_60FPS, false),
                aiSuperResEnabled = prefs.safeBoolean(KEY_SUPER_RES, false),
                superResStrength = prefs.safeFloat(KEY_SUPER_RES_STRENGTH, 0.72f),
                deblockDenoiseStrength = prefs.safeFloat(KEY_DEBLOCK_STRENGTH, 0.45f),
                upscaleTarget = upscaleTarget,
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "mini_recap_copyright_shield_prefs"
        private const val KEY_ENABLED = "shield_enabled"
        private const val KEY_PRESET = "shield_preset"
        private const val KEY_MIRROR = "shield_mirror"
        private const val KEY_ZOOM = "shield_zoom"
        private const val KEY_ROTATION = "shield_rotation"
        private const val KEY_COLOR_TONE = "shield_color_tone"
        private const val KEY_BRIGHTNESS = "shield_brightness"
        private const val KEY_CONTRAST = "shield_contrast"
        private const val KEY_VIGNETTE = "shield_vignette"
        private const val KEY_AUTO_SLICE = "shield_auto_slice"
        private const val KEY_SLICE_SEC = "shield_slice_sec"
        private const val KEY_SPEED = "shield_speed"
        private const val KEY_JITTER = "shield_jitter"
        private const val KEY_BLOOD_FILTER = "shield_blood_filter"
        private const val KEY_BLOOD_STRENGTH = "shield_blood_strength"
        private const val KEY_PARALLAX = "shield_cinema_parallax"
        private const val KEY_PARALLAX_STRENGTH = "shield_cinema_parallax_strength"
        private const val KEY_SMOOTH_60FPS = "shield_smooth_60fps"
        private const val KEY_SUPER_RES = "shield_ai_super_res"
        private const val KEY_SUPER_RES_STRENGTH = "shield_ai_super_res_strength"
        private const val KEY_DEBLOCK_STRENGTH = "shield_ai_deblock_strength"
        private const val KEY_UPSCALE_TARGET = "shield_upscale_target"
    }
}
