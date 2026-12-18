package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.WatermarkConfig
import com.example.model.WatermarkPosition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

interface WatermarkStore {
    val state: StateFlow<WatermarkConfig>
    fun update(transform: (WatermarkConfig) -> WatermarkConfig)
    fun saveLogoFromUri(uri: Uri): Boolean
    fun clearLogo()
}

class SharedPreferencesWatermarkStore(
    context: Context,
) : WatermarkStore {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    override val state: StateFlow<WatermarkConfig> = _state.asStateFlow()

    override fun update(transform: (WatermarkConfig) -> WatermarkConfig) {
        val next = transform(_state.value).let { cfg ->
            cfg.copy(
                text = cfg.text.take(40),
                opacity = cfg.opacity.coerceIn(0.2f, 1.0f),
                scale = cfg.scale.coerceIn(0.6f, 1.6f),
            )
        }
        persist(next)
        _state.value = next
    }

    /**
     * Copies and downscales a Photo Picker logo image into app-private storage so that it
     * remains readable across app restarts and never requires storage permissions.
     */
    override fun saveLogoFromUri(uri: Uri): Boolean {
        val decoded = decodeSampledBitmap(appContext, uri, maxDimPx = 192) ?: return false
        val logoFile = File(appContext.filesDir, LOGO_FILE_NAME)
        val saved = runCatching {
            FileOutputStream(logoFile).use { out ->
                decoded.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            true
        }.getOrDefault(false)
        decoded.recycle()
        if (!saved) return false

        val localUri = Uri.fromFile(logoFile).toString()
        update { it.copy(logoUriString = localUri, enabled = true) }
        return true
    }

    override fun clearLogo() {
        runCatching { File(appContext.filesDir, LOGO_FILE_NAME).delete() }
        update { it.copy(logoUriString = null) }
    }

    private fun persist(config: WatermarkConfig) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putString(KEY_TEXT, config.text)
            .putString(KEY_LOGO_URI, config.logoUriString)
            .putString(KEY_POSITION, config.position.name)
            .putFloat(KEY_OPACITY, config.opacity)
            .putFloat(KEY_SCALE, config.scale)
            .apply()
    }

    private fun loadState(): WatermarkConfig {
        val posName = prefs.safeString(KEY_POSITION, WatermarkPosition.TOP_RIGHT.name)
        val position = WatermarkPosition.entries.firstOrNull { it.name == posName }
            ?: WatermarkPosition.TOP_RIGHT
        val savedLogo = prefs.safeString(KEY_LOGO_URI, null)?.takeIf { uriStr ->
            if (uriStr.startsWith("file://")) {
                val f = runCatching { Uri.parse(uriStr).path?.let(::File) }.getOrNull()
                f != null && f.exists()
            } else {
                true
            }
        }
        return WatermarkConfig(
            enabled = prefs.safeBoolean(KEY_ENABLED, false),
            text = prefs.safeString(KEY_TEXT, "@MiniRecap") ?: "@MiniRecap",
            logoUriString = savedLogo,
            position = position,
            opacity = prefs.safeFloat(KEY_OPACITY, 0.82f).coerceIn(0.2f, 1.0f),
            scale = prefs.safeFloat(KEY_SCALE, 1.0f).coerceIn(0.6f, 1.6f),
        )
    }

    companion object {
        private const val PREFS_NAME = "mini_recap_watermark_prefs"
        private const val LOGO_FILE_NAME = "channel_watermark_logo.png"
        private const val KEY_ENABLED = "wm_enabled"
        private const val KEY_TEXT = "wm_text"
        private const val KEY_LOGO_URI = "wm_logo_uri"
        private const val KEY_POSITION = "wm_position"
        private const val KEY_OPACITY = "wm_opacity"
        private const val KEY_SCALE = "wm_scale"

        fun decodeSampledBitmap(
            context: Context,
            uri: Uri,
            maxDimPx: Int,
        ): Bitmap? {
            return runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val rawMax = max(bounds.outWidth, bounds.outHeight)
                if (rawMax <= 0) return null
                var sample = 1
                while (rawMax / (sample * 2) >= maxDimPx) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                } ?: return null

                if (max(raw.width, raw.height) <= maxDimPx) {
                    raw
                } else {
                    val ratio = maxDimPx.toFloat() / max(raw.width, raw.height).toFloat()
                    val targetW = (raw.width * ratio).toInt().coerceAtLeast(16)
                    val targetH = (raw.height * ratio).toInt().coerceAtLeast(16)
                    Bitmap.createScaledBitmap(raw, targetW, targetH, true).also {
                        if (it !== raw) raw.recycle()
                    }
                }
            }.getOrNull()
        }
    }
}
