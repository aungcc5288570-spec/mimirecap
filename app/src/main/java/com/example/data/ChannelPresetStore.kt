package com.example.data

import android.content.Context
import com.example.model.AutoColorPaletteMode
import com.example.model.BgmMixerConfig
import com.example.model.BgmMoodPreset
import com.example.model.BuiltInChannelPresets
import com.example.model.BurmeseSubtitleFont
import com.example.model.BurmeseVoiceProfile
import com.example.model.CaptionAnimationStyle
import com.example.model.CaptionPhraseGrouping
import com.example.model.ChannelAudioMixPresetConfig
import com.example.model.ChannelStylePreset
import com.example.model.ChannelVoicePresetConfig
import com.example.model.CopyrightShieldConfig
import com.example.model.CopyrightShieldPreset
import com.example.model.ExportResolutionPreset
import com.example.model.GeminiTtsModelOption
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePresets
import com.example.model.ShieldColorTone
import com.example.model.SubtitleLanguageMode
import com.example.model.SubtitleStyleConfig
import com.example.model.VideoUpscaleTarget
import com.example.model.WatermarkConfig
import com.example.model.WatermarkPosition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

interface ChannelPresetRepository {
    val presets: StateFlow<List<ChannelStylePreset>>
    val activePresetId: StateFlow<String?>
    fun savePreset(preset: ChannelStylePreset): ChannelStylePreset
    fun deletePreset(presetId: String)
    fun setActivePresetId(presetId: String?)
}

/**
 * Pure-Kotlin JSON codec for [ChannelStylePreset] lists so preset persistence
 * works identically on device and in pure-JVM unit tests without org.json stubs.
 */
object ChannelPresetJsonCodec {

    fun encodeList(presets: List<ChannelStylePreset>): String = buildString {
        append('[')
        presets.forEachIndexed { idx, preset ->
            if (idx > 0) append(',')
            appendPreset(preset)
        }
        append(']')
    }

    fun decodeList(rawJson: String): List<ChannelStylePreset> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("[")) return emptyList()
        val parsed = runCatching { MiniJsonParser(trimmed).parseValue() }.getOrNull()
        val list = parsed as? List<*> ?: return emptyList()
        return list.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            mapToPreset(map)
        }
    }

    private fun StringBuilder.appendPreset(p: ChannelStylePreset) {
        append('{')
        kv("id", p.id); append(',')
        kv("name", p.name); append(',')
        kv("tagline", p.tagline); append(',')
        kvBool("isBuiltInStarter", p.isBuiltInStarter); append(',')
        kvNum("updatedAtMs", p.updatedAtMs); append(',')
        append("\"voice\":"); appendVoice(p.voice); append(',')
        append("\"bgm\":"); appendBgm(p.bgm); append(',')
        append("\"audioMix\":"); appendAudioMix(p.audioMix); append(',')
        append("\"watermark\":"); appendWatermark(p.watermark); append(',')
        append("\"subtitleStyle\":"); appendSubtitleStyle(p.subtitleStyle); append(',')
        append("\"copyrightShield\":"); appendCopyrightShield(p.copyrightShield); append(',')
        kv("exportResolutionPreset", p.exportResolutionPreset.name)
        append('}')
    }

    private fun StringBuilder.appendVoice(v: ChannelVoicePresetConfig) {
        append('{')
        kv("voiceProfile", v.voiceProfile.name); append(',')
        kv("neuralEngine", v.neuralEngine.name); append(',')
        kv("selectedVoiceId", v.selectedVoiceId); append(',')
        kv("geminiTtsModel", v.geminiTtsModel.name); append(',')
        kvNum("speechRate", v.speechRate); append(',')
        kvNum("pitch", v.pitch); append(',')
        kvBool("voiceVarietyCastEnabled", v.voiceVarietyCastEnabled); append(',')
        kvBool("autoLoudnessCompressorEnabled", v.autoLoudnessCompressorEnabled); append(',')
        kvNum("compressorStrength", v.compressorStrength); append(',')
        kvBool("softDeEsserEnabled", v.softDeEsserEnabled); append(',')
        kvNum("deEsserStrength", v.deEsserStrength)
        append('}')
    }

    private fun StringBuilder.appendBgm(b: BgmMixerConfig) {
        append('{')
        kvBool("enabled", b.enabled); append(',')
        kv("moodPreset", b.moodPreset.name); append(',')
        kvNullable("customAudioPath", b.customAudioPath); append(',')
        kvNullable("customAudioDisplayName", b.customAudioDisplayName); append(',')
        kvNum("bgmVolume", b.bgmVolume); append(',')
        kvBool("autoDuckEnabled", b.autoDuckEnabled); append(',')
        kvNum("duckedBgmScale", b.duckedBgmScale); append(',')
        kvNum("fadeInMs", b.fadeInMs); append(',')
        kvNum("fadeOutMs", b.fadeOutMs); append(',')
        kvBool("loopToFitVideo", b.loopToFitVideo); append(',')
        kvNum("duckRampMs", b.duckRampMs); append(',')
        kvNum("bgmPitchMultiplier", b.bgmPitchMultiplier); append(',')
        kvBool("bgmAntiFingerprintEq", b.bgmAntiFingerprintEq)
        append('}')
    }

    private fun StringBuilder.appendAudioMix(m: ChannelAudioMixPresetConfig) {
        append('{')
        kvNum("voiceOverGain", m.voiceOverGain); append(',')
        kvBool("duckOriginalAudio", m.duckOriginalAudio); append(',')
        kvNum("duckedOriginalGain", m.duckedOriginalGain); append(',')
        kvBool("backgroundBoostEnabled", m.backgroundBoostEnabled); append(',')
        kvNum("backgroundBoostGain", m.backgroundBoostGain); append(',')
        kvNum("originalPitchShift", m.originalPitchShift); append(',')
        kvBool("antiFingerprintEqEnabled", m.antiFingerprintEqEnabled)
        append('}')
    }

    private fun StringBuilder.appendWatermark(w: WatermarkConfig) {
        append('{')
        kvBool("enabled", w.enabled); append(',')
        kv("text", w.text); append(',')
        kvNullable("logoUriString", w.logoUriString); append(',')
        kv("position", w.position.name); append(',')
        kvNum("opacity", w.opacity); append(',')
        kvNum("scale", w.scale)
        append('}')
    }

    private fun StringBuilder.appendSubtitleStyle(s: SubtitleStyleConfig) {
        append('{')
        kvBool("enabled", s.enabled); append(',')
        kv("font", s.font.name); append(',')
        kvNum("fontSizeSp", s.fontSizeSp); append(',')
        kvNum("textColorArgb", s.textColorArgb); append(',')
        kvNum("backgroundColorArgb", s.backgroundColorArgb); append(',')
        kvNum("backgroundCornerRadiusDp", s.backgroundCornerRadiusDp); append(',')
        kvNum("horizontalPositionFraction", s.horizontalPositionFraction); append(',')
        kvNum("verticalPositionFraction", s.verticalPositionFraction); append(',')
        kvNum("borderSizePx", s.borderSizePx); append(',')
        kvNum("borderColorArgb", s.borderColorArgb); append(',')
        kv("captionAnimation", s.captionAnimation.name); append(',')
        kvNum("highlightColorArgb", s.highlightColorArgb); append(',')
        kv("phraseGrouping", s.phraseGrouping.name); append(',')
        kvNum("highlightScaleMultiplier", s.highlightScaleMultiplier); append(',')
        kvBool("emphasizeUppercaseEnglish", s.emphasizeUppercaseEnglish); append(',')
        kv("languageMode", s.languageMode.name); append(',')
        kv("autoColorMode", s.autoColorMode.name); append(',')
        kvNum("secondaryTextColorArgb", s.secondaryTextColorArgb); append(',')
        kvNum("secondaryFontSizeScale", s.secondaryFontSizeScale); append(',')
        kvNum("letterSpacingSp", s.letterSpacingSp); append(',')
        kvNum("lineGapDp", s.lineGapDp); append(',')
        kvBool("shadowEnabled", s.shadowEnabled); append(',')
        kvBool("showBackgroundBox", s.showBackgroundBox); append(',')
        kvBool("boldText", s.boldText); append(',')
        kvBool("secondaryLineOnTop", s.secondaryLineOnTop)
        append('}')
    }

    private fun StringBuilder.appendCopyrightShield(c: CopyrightShieldConfig) {
        append('{')
        kvBool("enabled", c.enabled); append(',')
        kv("preset", c.preset.name); append(',')
        kvBool("mirrorHorizontal", c.mirrorHorizontal); append(',')
        kvNum("microZoomScale", c.microZoomScale); append(',')
        kvNum("subtleRotationDeg", c.subtleRotationDeg); append(',')
        kv("colorTone", c.colorTone.name); append(',')
        kvNum("brightnessShift", c.brightnessShift); append(',')
        kvNum("contrastScale", c.contrastScale); append(',')
        kvNum("vignetteStrength", c.vignetteStrength); append(',')
        kvBool("autoSliceEnabled", c.autoSliceEnabled); append(',')
        kvNum("sliceIntervalSec", c.sliceIntervalSec); append(',')
        kvNum("bypassSpeedMultiplier", c.bypassSpeedMultiplier); append(',')
        kvBool("alternateSpeedJitter", c.alternateSpeedJitter); append(',')
        kvBool("bloodFilterEnabled", c.bloodFilterEnabled); append(',')
        kvNum("bloodFilterStrength", c.bloodFilterStrength); append(',')
        kvBool("cinemaParallaxEnabled", c.cinemaParallaxEnabled); append(',')
        kvNum("cinemaParallaxStrength", c.cinemaParallaxStrength); append(',')
        kvBool("smooth60FpsEnabled", c.smooth60FpsEnabled); append(',')
        kvBool("aiSuperResEnabled", c.aiSuperResEnabled); append(',')
        kvNum("superResStrength", c.superResStrength); append(',')
        kvNum("deblockDenoiseStrength", c.deblockDenoiseStrength); append(',')
        kv("upscaleTarget", c.upscaleTarget.name)
        append('}')
    }

    private fun mapToPreset(map: Map<*, *>): ChannelStylePreset? {
        val id = (map["id"] as? String)?.trim()?.ifEmpty { null } ?: return null
        val name = (map["name"] as? String)?.trim()?.ifEmpty { null } ?: return null
        val tagline = (map["tagline"] as? String).orEmpty()
        val isBuiltInStarter = (map["isBuiltInStarter"] as? Boolean) ?: false
        val updatedAtMs = (map["updatedAtMs"] as? Number)?.toLong() ?: 0L

        val voiceMap = map["voice"] as? Map<*, *>
        val bgmMap = map["bgm"] as? Map<*, *>
        val audioMixMap = map["audioMix"] as? Map<*, *>
        val wmMap = map["watermark"] as? Map<*, *>
        val subMap = map["subtitleStyle"] as? Map<*, *>
        val shieldMap = map["copyrightShield"] as? Map<*, *>

        val resolutionPreset = (map["exportResolutionPreset"] as? String)
            ?.let { raw -> ExportResolutionPreset.entries.firstOrNull { it.name == raw } }
            ?: ExportResolutionPreset.FULL_HD_1080P

        return ChannelStylePreset(
            id = id,
            name = name,
            tagline = tagline,
            isBuiltInStarter = isBuiltInStarter,
            updatedAtMs = updatedAtMs,
            voice = mapToVoice(voiceMap),
            bgm = mapToBgm(bgmMap),
            audioMix = mapToAudioMix(audioMixMap),
            watermark = mapToWatermark(wmMap),
            subtitleStyle = mapToSubtitleStyle(subMap),
            copyrightShield = mapToCopyrightShield(shieldMap),
            exportResolutionPreset = resolutionPreset,
        )
    }

    private fun mapToVoice(map: Map<*, *>?): ChannelVoicePresetConfig {
        if (map == null) return ChannelVoicePresetConfig()
        val profile = (map["voiceProfile"] as? String)
            ?.let { raw -> BurmeseVoiceProfile.entries.firstOrNull { it.name == raw } }
            ?: BurmeseVoiceProfile.THIHA
        val engine = (map["neuralEngine"] as? String)
            ?.let { raw -> NeuralVoiceEngineType.entries.firstOrNull { it.name == raw } }
            ?: NeuralVoiceEngineType.EDGE_TTS
        val geminiModel = (map["geminiTtsModel"] as? String)
            ?.let { raw -> GeminiTtsModelOption.entries.firstOrNull { it.name == raw } }
            ?: GeminiTtsModelOption.FLASH_2_5_TTS
        val defaultVoice = NeuralVoicePresets.defaultVoiceFor(engine, profile)
        val selectedVoice = (map["selectedVoiceId"] as? String)?.trim()?.ifEmpty { null } ?: defaultVoice
        return ChannelVoicePresetConfig(
            voiceProfile = profile,
            neuralEngine = engine,
            selectedVoiceId = selectedVoice,
            geminiTtsModel = geminiModel,
            speechRate = ((map["speechRate"] as? Number)?.toFloat() ?: 1.0f).coerceIn(0.6f, 1.8f),
            pitch = ((map["pitch"] as? Number)?.toFloat() ?: 1.0f).coerceIn(0.6f, 1.5f),
            voiceVarietyCastEnabled = (map["voiceVarietyCastEnabled"] as? Boolean) ?: false,
            autoLoudnessCompressorEnabled = (map["autoLoudnessCompressorEnabled"] as? Boolean) ?: true,
            compressorStrength = ((map["compressorStrength"] as? Number)?.toFloat() ?: 0.65f).coerceIn(0.15f, 1.0f),
            softDeEsserEnabled = (map["softDeEsserEnabled"] as? Boolean) ?: true,
            deEsserStrength = ((map["deEsserStrength"] as? Number)?.toFloat() ?: 0.65f).coerceIn(0.15f, 1.0f),
        )
    }

    private fun mapToBgm(map: Map<*, *>?): BgmMixerConfig {
        if (map == null) return BgmMixerConfig()
        val mood = (map["moodPreset"] as? String)
            ?.let { raw -> BgmMoodPreset.entries.firstOrNull { it.name == raw } }
            ?: BgmMoodPreset.SUSPENSE_PULSE
        return BgmMixerConfig(
            enabled = (map["enabled"] as? Boolean) ?: false,
            moodPreset = mood,
            customAudioPath = map["customAudioPath"] as? String,
            customAudioDisplayName = map["customAudioDisplayName"] as? String,
            bgmVolume = ((map["bgmVolume"] as? Number)?.toFloat() ?: 0.36f).coerceIn(0f, 1f),
            autoDuckEnabled = (map["autoDuckEnabled"] as? Boolean) ?: true,
            duckedBgmScale = ((map["duckedBgmScale"] as? Number)?.toFloat() ?: 0.25f).coerceIn(0.05f, 0.90f),
            fadeInMs = ((map["fadeInMs"] as? Number)?.toLong() ?: 800L).coerceIn(0L, 5_000L),
            fadeOutMs = ((map["fadeOutMs"] as? Number)?.toLong() ?: 1_200L).coerceIn(0L, 5_000L),
            loopToFitVideo = (map["loopToFitVideo"] as? Boolean) ?: true,
            duckRampMs = ((map["duckRampMs"] as? Number)?.toLong() ?: 180L).coerceIn(40L, 600L),
            bgmPitchMultiplier = ((map["bgmPitchMultiplier"] as? Number)?.toFloat() ?: 1.0f).coerceIn(0.92f, 1.08f),
            bgmAntiFingerprintEq = (map["bgmAntiFingerprintEq"] as? Boolean) ?: false,
        )
    }

    private fun mapToAudioMix(map: Map<*, *>?): ChannelAudioMixPresetConfig {
        if (map == null) return ChannelAudioMixPresetConfig()
        return ChannelAudioMixPresetConfig(
            voiceOverGain = ((map["voiceOverGain"] as? Number)?.toFloat() ?: 1.0f).coerceIn(0.5f, 1.6f),
            duckOriginalAudio = (map["duckOriginalAudio"] as? Boolean) ?: true,
            duckedOriginalGain = ((map["duckedOriginalGain"] as? Number)?.toFloat() ?: 0.18f).coerceIn(0f, 1f),
            backgroundBoostEnabled = (map["backgroundBoostEnabled"] as? Boolean) ?: true,
            backgroundBoostGain = ((map["backgroundBoostGain"] as? Number)?.toFloat() ?: 1.0f).coerceIn(0f, 1f),
            originalPitchShift = ((map["originalPitchShift"] as? Number)?.toFloat() ?: 1.0f).coerceIn(0.92f, 1.08f),
            antiFingerprintEqEnabled = (map["antiFingerprintEqEnabled"] as? Boolean) ?: false,
        )
    }

    private fun mapToWatermark(map: Map<*, *>?): WatermarkConfig {
        if (map == null) return WatermarkConfig()
        val pos = (map["position"] as? String)
            ?.let { raw -> WatermarkPosition.entries.firstOrNull { it.name == raw } }
            ?: WatermarkPosition.TOP_RIGHT
        return WatermarkConfig(
            enabled = (map["enabled"] as? Boolean) ?: false,
            text = (map["text"] as? String ?: "@MiniRecap").take(40),
            logoUriString = map["logoUriString"] as? String,
            position = pos,
            opacity = ((map["opacity"] as? Number)?.toFloat() ?: 0.82f).coerceIn(0.2f, 1.0f),
            scale = ((map["scale"] as? Number)?.toFloat() ?: 1.0f).coerceIn(0.6f, 1.6f),
        )
    }

    private fun mapToSubtitleStyle(map: Map<*, *>?): SubtitleStyleConfig {
        if (map == null) return SubtitleStyleConfig()
        val font = (map["font"] as? String)
            ?.let { raw -> BurmeseSubtitleFont.entries.firstOrNull { it.name == raw } }
            ?: BurmeseSubtitleFont.NOTO_SANS_MYANMAR
        val anim = (map["captionAnimation"] as? String)
            ?.let { raw -> CaptionAnimationStyle.entries.firstOrNull { it.name == raw } }
            ?: CaptionAnimationStyle.STATIC
        val grouping = (map["phraseGrouping"] as? String)
            ?.let { raw -> CaptionPhraseGrouping.entries.firstOrNull { it.name == raw } }
            ?: CaptionPhraseGrouping.FULL_CUE
        val languageMode = (map["languageMode"] as? String)
            ?.let { raw -> SubtitleLanguageMode.entries.firstOrNull { it.name == raw } }
            ?: SubtitleLanguageMode.MYANMAR_ONLY
        val autoColorMode = (map["autoColorMode"] as? String)
            ?.let { raw -> AutoColorPaletteMode.entries.firstOrNull { it.name == raw } }
            ?: AutoColorPaletteMode.SINGLE_COLOR
        return SubtitleStyleConfig(
            enabled = (map["enabled"] as? Boolean) ?: true,
            font = font,
            fontSizeSp = ((map["fontSizeSp"] as? Number)?.toFloat() ?: 16f).coerceIn(10f, 36f),
            textColorArgb = (map["textColorArgb"] as? Number)?.toLong() ?: 0xFFFFFFFFL,
            backgroundColorArgb = (map["backgroundColorArgb"] as? Number)?.toLong() ?: 0xB8000000L,
            backgroundCornerRadiusDp = ((map["backgroundCornerRadiusDp"] as? Number)?.toFloat() ?: 10f).coerceIn(0f, 24f),
            horizontalPositionFraction = ((map["horizontalPositionFraction"] as? Number)?.toFloat() ?: 0.50f).coerceIn(0.10f, 0.90f),
            verticalPositionFraction = ((map["verticalPositionFraction"] as? Number)?.toFloat() ?: 0.75f).coerceIn(0.10f, 0.92f),
            borderSizePx = ((map["borderSizePx"] as? Number)?.toFloat() ?: 2.4f).coerceIn(0f, 10f),
            borderColorArgb = (map["borderColorArgb"] as? Number)?.toLong() ?: 0xFF000000L,
            captionAnimation = anim,
            highlightColorArgb = (map["highlightColorArgb"] as? Number)?.toLong() ?: 0xFFF5C451L,
            phraseGrouping = grouping,
            highlightScaleMultiplier = ((map["highlightScaleMultiplier"] as? Number)?.toFloat() ?: 1.18f).coerceIn(1.0f, 1.5f),
            emphasizeUppercaseEnglish = (map["emphasizeUppercaseEnglish"] as? Boolean) ?: false,
            languageMode = languageMode,
            autoColorMode = autoColorMode,
            secondaryTextColorArgb = (map["secondaryTextColorArgb"] as? Number)?.toLong() ?: 0xFFFDE68AL,
            secondaryFontSizeScale = ((map["secondaryFontSizeScale"] as? Number)?.toFloat() ?: 0.78f).coerceIn(0.5f, 1.2f),
            letterSpacingSp = ((map["letterSpacingSp"] as? Number)?.toFloat() ?: 0f).coerceIn(-1f, 6f),
            lineGapDp = ((map["lineGapDp"] as? Number)?.toFloat() ?: 2f).coerceIn(0f, 16f),
            shadowEnabled = (map["shadowEnabled"] as? Boolean) ?: true,
            showBackgroundBox = (map["showBackgroundBox"] as? Boolean) ?: true,
            boldText = (map["boldText"] as? Boolean) ?: true,
            secondaryLineOnTop = (map["secondaryLineOnTop"] as? Boolean) ?: false,
        )
    }

    private fun mapToCopyrightShield(map: Map<*, *>?): CopyrightShieldConfig {
        if (map == null) return CopyrightShieldConfig()
        val preset = (map["preset"] as? String)
            ?.let { raw -> CopyrightShieldPreset.entries.firstOrNull { it.name == raw } }
            ?: CopyrightShieldPreset.OFF
        val tone = (map["colorTone"] as? String)
            ?.let { raw -> ShieldColorTone.entries.firstOrNull { it.name == raw } }
            ?: ShieldColorTone.ORIGINAL
        val upscaleTarget = (map["upscaleTarget"] as? String)
            ?.let { raw -> VideoUpscaleTarget.entries.firstOrNull { it.name == raw } }
            ?: VideoUpscaleTarget.FULL_HD_1080P
        return CopyrightShieldEngine.sanitizeConfig(
            CopyrightShieldConfig(
                enabled = (map["enabled"] as? Boolean) ?: false,
                preset = preset,
                mirrorHorizontal = (map["mirrorHorizontal"] as? Boolean) ?: false,
                microZoomScale = (map["microZoomScale"] as? Number)?.toFloat() ?: 1.00f,
                subtleRotationDeg = (map["subtleRotationDeg"] as? Number)?.toFloat() ?: 0.0f,
                colorTone = tone,
                brightnessShift = (map["brightnessShift"] as? Number)?.toFloat() ?: 0.0f,
                contrastScale = (map["contrastScale"] as? Number)?.toFloat() ?: 1.00f,
                vignetteStrength = (map["vignetteStrength"] as? Number)?.toFloat() ?: 0.0f,
                autoSliceEnabled = (map["autoSliceEnabled"] as? Boolean) ?: false,
                sliceIntervalSec = (map["sliceIntervalSec"] as? Number)?.toInt() ?: 5,
                bypassSpeedMultiplier = (map["bypassSpeedMultiplier"] as? Number)?.toFloat() ?: 1.00f,
                alternateSpeedJitter = (map["alternateSpeedJitter"] as? Boolean) ?: false,
                bloodFilterEnabled = (map["bloodFilterEnabled"] as? Boolean) ?: false,
                bloodFilterStrength = (map["bloodFilterStrength"] as? Number)?.toFloat() ?: 0.72f,
                cinemaParallaxEnabled = (map["cinemaParallaxEnabled"] as? Boolean) ?: false,
                cinemaParallaxStrength = (map["cinemaParallaxStrength"] as? Number)?.toFloat() ?: 0.70f,
                smooth60FpsEnabled = (map["smooth60FpsEnabled"] as? Boolean) ?: false,
                aiSuperResEnabled = (map["aiSuperResEnabled"] as? Boolean) ?: false,
                superResStrength = (map["superResStrength"] as? Number)?.toFloat() ?: 0.72f,
                deblockDenoiseStrength = (map["deblockDenoiseStrength"] as? Number)?.toFloat() ?: 0.45f,
                upscaleTarget = upscaleTarget,
            )
        )
    }

    private fun StringBuilder.kv(key: String, value: String) {
        quoted(key); append(':'); quoted(value)
    }

    private fun StringBuilder.kvNullable(key: String, value: String?) {
        quoted(key); append(':')
        if (value == null) append("null") else quoted(value)
    }

    private fun StringBuilder.kvNum(key: String, value: Number) {
        quoted(key); append(':'); append(value.toString())
    }

    private fun StringBuilder.kvBool(key: String, value: Boolean) {
        quoted(key); append(':'); append(if (value) "true" else "false")
    }

    private fun StringBuilder.quoted(s: String) {
        append('"')
        for (ch in s) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            val out = LinkedHashMap<String, Any?>()
            pos++ // '{'
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return out
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (pos < src.length && src[pos] == ':') pos++
                val value = parseValue()
                out[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == '}') {
                    pos++
                    break
                } else {
                    break
                }
            }
            return out
        }

        private fun parseArray(): List<Any?> {
            val out = ArrayList<Any?>()
            pos++ // '['
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return out
            }
            while (pos < src.length) {
                out.add(parseValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == ']') {
                    pos++
                    break
                } else {
                    break
                }
            }
            return out
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '"') break
                if (c == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length && src[pos] in "-0123456789.eE+") {
                pos++
            }
            val token = src.substring(start, pos)
            return if (token.contains('.') || token.contains('e', ignoreCase = true)) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }
    }
}

class SharedPreferencesChannelPresetStore(
    context: Context,
) : ChannelPresetRepository {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private var customPresets: List<ChannelStylePreset> = loadCustomPresets()

    private val _presets = MutableStateFlow(buildCombinedList(customPresets))
    override val presets: StateFlow<List<ChannelStylePreset>> = _presets.asStateFlow()

    private val _activePresetId = MutableStateFlow(
        prefs.safeString(KEY_ACTIVE_PRESET_ID, null)?.takeIf { id ->
            _presets.value.any { it.id == id }
        }
    )
    override val activePresetId: StateFlow<String?> = _activePresetId.asStateFlow()

    override fun savePreset(preset: ChannelStylePreset): ChannelStylePreset {
        val cleanName = preset.name.trim().take(36).ifEmpty { "My Channel Preset" }
        val normalized = preset.copy(
            name = cleanName,
            isBuiltInStarter = false,
            updatedAtMs = if (preset.updatedAtMs > 0L) preset.updatedAtMs else System.currentTimeMillis(),
        )
        customPresets = (listOf(normalized) + customPresets.filterNot { it.id == normalized.id })
            .take(MAX_CUSTOM_PRESETS)
        persistCustomPresets(customPresets)
        _presets.value = buildCombinedList(customPresets)
        setActivePresetId(normalized.id)
        return normalized
    }

    override fun deletePreset(presetId: String) {
        val target = customPresets.firstOrNull { it.id == presetId } ?: return
        customPresets = customPresets.filterNot { it.id == target.id }
        persistCustomPresets(customPresets)
        _presets.value = buildCombinedList(customPresets)
        if (_activePresetId.value == presetId) {
            setActivePresetId(null)
        }
    }

    override fun setActivePresetId(presetId: String?) {
        val valid = presetId?.takeIf { id -> _presets.value.any { it.id == id } }
        _activePresetId.value = valid
        prefs.edit().putString(KEY_ACTIVE_PRESET_ID, valid).apply()
    }

    private fun buildCombinedList(custom: List<ChannelStylePreset>): List<ChannelStylePreset> {
        return custom + BuiltInChannelPresets.all
    }

    private fun loadCustomPresets(): List<ChannelStylePreset> {
        return runCatching {
            val raw = prefs.safeString(KEY_CUSTOM_PRESETS, null).orEmpty()
            ChannelPresetJsonCodec.decodeList(raw)
                .filter { !it.isBuiltInStarter }
                .map { preset ->
                    val safeLogo = preset.watermark.logoUriString?.takeIf { uriStr ->
                        if (uriStr.startsWith("file://")) {
                            val path = runCatching { java.net.URI(uriStr).path }.getOrNull()
                            path != null && File(path).exists()
                        } else {
                            true
                        }
                    }
                    val safeBgmPath = preset.bgm.customAudioPath?.takeIf { runCatching { File(it).exists() }.getOrDefault(false) }
                    preset.copy(
                        watermark = preset.watermark.copy(logoUriString = safeLogo),
                        bgm = if (preset.bgm.moodPreset == BgmMoodPreset.CUSTOM_FILE && safeBgmPath == null) {
                            preset.bgm.copy(
                                moodPreset = BgmMoodPreset.SUSPENSE_PULSE,
                                customAudioPath = null,
                                customAudioDisplayName = null,
                            )
                        } else {
                            preset.bgm.copy(customAudioPath = safeBgmPath)
                        },
                    )
                }
                .take(MAX_CUSTOM_PRESETS)
        }.getOrDefault(emptyList())
    }

    private fun persistCustomPresets(list: List<ChannelStylePreset>) {
        prefs.edit().putString(KEY_CUSTOM_PRESETS, ChannelPresetJsonCodec.encodeList(list)).apply()
    }

    companion object {
        private const val PREFS_NAME = "mini_recap_channel_presets_prefs"
        private const val KEY_CUSTOM_PRESETS = "channel_presets_json"
        private const val KEY_ACTIVE_PRESET_ID = "active_channel_preset_id"
        private const val MAX_CUSTOM_PRESETS = 20
    }
}
