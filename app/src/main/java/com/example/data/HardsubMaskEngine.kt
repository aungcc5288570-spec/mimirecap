package com.example.data

import android.content.Context
import com.example.model.HardsubMaskConfig
import com.example.model.HardsubMaskMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NormalizedMaskRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = (right - left).coerceAtLeast(0.05f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.04f)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

data class HardsubMaskPreset(
    val id: String,
    val label: String,
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
)

/**
 * Pure-Kotlin geometry engine for Original Hardsub Cover / Blur Mask positioning and bounds clamping,
 * keeping live Compose drag gestures, normalized UV shader bounds, and Media3 BitmapOverlay anchors aligned.
 */
object HardsubMaskEngine {

    val PRESETS: List<HardsubMaskPreset> = listOf(
        HardsubMaskPreset(
            id = "bottom_subs",
            label = "Bottom Subs",
            centerX = 0.50f,
            centerY = 0.85f,
            width = 0.88f,
            height = 0.14f,
        ),
        HardsubMaskPreset(
            id = "lower_third",
            label = "Lower 3rd",
            centerX = 0.50f,
            centerY = 0.76f,
            width = 0.92f,
            height = 0.18f,
        ),
        HardsubMaskPreset(
            id = "top_banner",
            label = "Top Banner",
            centerX = 0.50f,
            centerY = 0.14f,
            width = 0.86f,
            height = 0.12f,
        ),
        HardsubMaskPreset(
            id = "full_strip",
            label = "Full Strip",
            centerX = 0.50f,
            centerY = 0.86f,
            width = 1.00f,
            height = 0.16f,
        ),
    )

    fun sanitizeConfig(config: HardsubMaskConfig): HardsubMaskConfig {
        val w = config.widthFraction.coerceIn(0.20f, 1.0f)
        val h = config.heightFraction.coerceIn(0.05f, 0.40f)
        val halfW = w / 2f
        val halfH = h / 2f
        val clampedX = config.centerXFraction.coerceIn(halfW, 1f - halfW)
        val clampedY = config.centerYFraction.coerceIn(halfH, 1f - halfH)
        return config.copy(
            widthFraction = w,
            heightFraction = h,
            centerXFraction = clampedX,
            centerYFraction = clampedY,
            intensity = config.intensity.coerceIn(0.30f, 1.0f),
            cornerRadiusDp = config.cornerRadiusDp.coerceIn(0f, 28f),
        )
    }

    fun computeNormalizedRect(config: HardsubMaskConfig): NormalizedMaskRect {
        val safe = sanitizeConfig(config)
        val halfW = safe.widthFraction / 2f
        val halfH = safe.heightFraction / 2f
        return NormalizedMaskRect(
            left = (safe.centerXFraction - halfW).coerceIn(0f, 1f),
            top = (safe.centerYFraction - halfH).coerceIn(0f, 1f),
            right = (safe.centerXFraction + halfW).coerceIn(0f, 1f),
            bottom = (safe.centerYFraction + halfH).coerceIn(0f, 1f),
        )
    }

    /**
     * Converts normalized top-down UI rect center into OpenGL / Media3 NDC coordinates in [-1, 1],
     * where Y = +1 is top and Y = -1 is bottom.
     */
    fun computeNdcCenter(config: HardsubMaskConfig): Pair<Float, Float> {
        val rect = computeNormalizedRect(config)
        val ndcX = (rect.centerX * 2f - 1f).coerceIn(-1f, 1f)
        val ndcY = (1f - rect.centerY * 2f).coerceIn(-1f, 1f)
        return ndcX to ndcY
    }

    /**
     * Converts normalized UI rect [left, top, right, bottom] (origin top-left) into
     * OpenGL texture UV rect [left, uvBottom, right, uvTop] (origin bottom-left).
     */
    fun computeGlUvRect(config: HardsubMaskConfig): FloatArray {
        val rect = computeNormalizedRect(config)
        val uvBottom = (1f - rect.bottom).coerceIn(0f, 1f)
        val uvTop = (1f - rect.top).coerceIn(0f, 1f)
        return floatArrayOf(rect.left, uvBottom, rect.right, uvTop)
    }

    fun applyDragDelta(
        config: HardsubMaskConfig,
        dxFraction: Float,
        dyFraction: Float,
    ): HardsubMaskConfig {
        return sanitizeConfig(
            config.copy(
                centerXFraction = config.centerXFraction + dxFraction,
                centerYFraction = config.centerYFraction + dyFraction,
            )
        )
    }

    fun applyPreset(
        current: HardsubMaskConfig,
        preset: HardsubMaskPreset,
    ): HardsubMaskConfig {
        return sanitizeConfig(
            current.copy(
                enabled = true,
                centerXFraction = preset.centerX,
                centerYFraction = preset.centerY,
                widthFraction = preset.width,
                heightFraction = preset.height,
            )
        )
    }
}

interface HardsubMaskStore {
    val state: StateFlow<HardsubMaskConfig>
    fun update(transform: (HardsubMaskConfig) -> HardsubMaskConfig)
    fun resetDefault()
}

class SharedPreferencesHardsubMaskStore(
    context: Context,
) : HardsubMaskStore {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _state = MutableStateFlow(loadState())
    override val state: StateFlow<HardsubMaskConfig> = _state.asStateFlow()

    override fun update(transform: (HardsubMaskConfig) -> HardsubMaskConfig) {
        val next = HardsubMaskEngine.sanitizeConfig(transform(_state.value))
        persist(next)
        _state.value = next
    }

    override fun resetDefault() {
        val defaults = HardsubMaskConfig(enabled = _state.value.enabled)
        persist(defaults)
        _state.value = defaults
    }

    private fun persist(config: HardsubMaskConfig) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putString(KEY_MODE, config.mode.name)
            .putFloat(KEY_CENTER_X, config.centerXFraction)
            .putFloat(KEY_CENTER_Y, config.centerYFraction)
            .putFloat(KEY_WIDTH, config.widthFraction)
            .putFloat(KEY_HEIGHT, config.heightFraction)
            .putFloat(KEY_INTENSITY, config.intensity)
            .putFloat(KEY_RADIUS, config.cornerRadiusDp)
            .putLong(KEY_TINT_COLOR, config.tintColorArgb)
            .apply()
    }

    private fun loadState(): HardsubMaskConfig {
        val modeName = prefs.safeString(KEY_MODE, HardsubMaskMode.BLUR_MASK.name)
        val mode = HardsubMaskMode.entries.firstOrNull { it.name == modeName }
            ?: HardsubMaskMode.BLUR_MASK
        return HardsubMaskEngine.sanitizeConfig(
            HardsubMaskConfig(
                enabled = prefs.safeBoolean(KEY_ENABLED, false),
                mode = mode,
                centerXFraction = prefs.safeFloat(KEY_CENTER_X, 0.50f),
                centerYFraction = prefs.safeFloat(KEY_CENTER_Y, 0.85f),
                widthFraction = prefs.safeFloat(KEY_WIDTH, 0.88f),
                heightFraction = prefs.safeFloat(KEY_HEIGHT, 0.14f),
                intensity = prefs.safeFloat(KEY_INTENSITY, 0.85f),
                cornerRadiusDp = prefs.safeFloat(KEY_RADIUS, 10f),
                tintColorArgb = prefs.safeLong(KEY_TINT_COLOR, 0xE6090711L),
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "mini_recap_hardsub_mask_prefs"
        private const val KEY_ENABLED = "mask_enabled"
        private const val KEY_MODE = "mask_mode"
        private const val KEY_CENTER_X = "mask_center_x"
        private const val KEY_CENTER_Y = "mask_center_y"
        private const val KEY_WIDTH = "mask_width"
        private const val KEY_HEIGHT = "mask_height"
        private const val KEY_INTENSITY = "mask_intensity"
        private const val KEY_RADIUS = "mask_radius"
        private const val KEY_TINT_COLOR = "mask_tint_color"
    }
}
