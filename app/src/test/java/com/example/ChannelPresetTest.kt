package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChannelPresetJsonCodec
import com.example.data.SharedPreferencesChannelPresetStore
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
import com.example.model.NeuralVoiceEngineType
import com.example.model.ShieldColorTone
import com.example.model.SubtitleLanguageMode
import com.example.model.SubtitleStyleConfig
import com.example.model.VideoUpscaleTarget
import com.example.model.WatermarkConfig
import com.example.model.WatermarkPosition
import com.example.ui.MiniRecapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChannelPresetTest {

    @Test
    fun codecRoundTrip_preservesAllFiveSettingDomainsAndHandlesCorruptInput() {
        val original = ChannelStylePreset(
            id = "ch_custom_1",
            name = "မြန်မာ \"Mystery\" Studio",
            tagline = "နီလာ • Mystery Doc • Strong Shield",
            isBuiltInStarter = false,
            voice = ChannelVoicePresetConfig(
                voiceProfile = BurmeseVoiceProfile.NILA,
                neuralEngine = NeuralVoiceEngineType.EDGE_TTS,
                selectedVoiceId = "my-MM-NilarNeural#sweet",
                geminiTtsModel = GeminiTtsModelOption.PRO_2_5_TTS,
                speechRate = 1.15f,
                pitch = 0.94f,
                voiceVarietyCastEnabled = false,
                autoLoudnessCompressorEnabled = true,
                compressorStrength = 0.78f,
                softDeEsserEnabled = false,
                deEsserStrength = 0.45f,
            ),
            bgm = BgmMixerConfig(
                enabled = true,
                moodPreset = BgmMoodPreset.MYSTERY_DOC,
                bgmVolume = 0.44f,
                autoDuckEnabled = true,
                duckedBgmScale = 0.22f,
                fadeInMs = 950L,
                fadeOutMs = 1450L,
                loopToFitVideo = false,
                duckRampMs = 240L,
                bgmPitchMultiplier = 0.97f,
                bgmAntiFingerprintEq = true,
            ),
            audioMix = ChannelAudioMixPresetConfig(
                voiceOverGain = 1.25f,
                duckOriginalAudio = false,
                duckedOriginalGain = 0.30f,
                backgroundBoostEnabled = false,
                backgroundBoostGain = 0.75f,
                originalPitchShift = 1.03f,
                antiFingerprintEqEnabled = true,
            ),
            watermark = WatermarkConfig(
                enabled = true,
                text = "@MysteryMM",
                logoUriString = null,
                position = WatermarkPosition.BOTTOM_LEFT,
                opacity = 0.72f,
                scale = 1.25f,
            ),
            subtitleStyle = SubtitleStyleConfig(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SERIF_MYANMAR,
                fontSizeSp = 21f,
                textColorArgb = 0xFFFFEA00L,
                backgroundColorArgb = 0xCC110B1FL,
                backgroundCornerRadiusDp = 14f,
                horizontalPositionFraction = 0.48f,
                verticalPositionFraction = 0.66f,
                borderSizePx = 3.2f,
                borderColorArgb = 0xFF101010L,
                captionAnimation = CaptionAnimationStyle.HORMOZI_PUNCH,
                highlightColorArgb = 0xFF22D3EEL,
                phraseGrouping = CaptionPhraseGrouping.PUNCH_2_WORDS,
                highlightScaleMultiplier = 1.30f,
                emphasizeUppercaseEnglish = true,
                languageMode = SubtitleLanguageMode.BILINGUAL_MM_ENG,
                autoColorMode = AutoColorPaletteMode.AUTO_RAINBOW_WORDS,
                secondaryTextColorArgb = 0xFF38BDF8L,
                secondaryFontSizeScale = 0.86f,
                letterSpacingSp = 1.5f,
                lineGapDp = 6f,
                shadowEnabled = false,
                showBackgroundBox = false,
                boldText = false,
                secondaryLineOnTop = true,
            ),
            copyrightShield = CopyrightShieldConfig(
                enabled = true,
                preset = CopyrightShieldPreset.STRONG_SHIELD,
                mirrorHorizontal = true,
                microZoomScale = 1.11f,
                subtleRotationDeg = 1.3f,
                colorTone = ShieldColorTone.COOL_NOIR,
                brightnessShift = 0.04f,
                contrastScale = 1.10f,
                vignetteStrength = 0.24f,
                autoSliceEnabled = true,
                sliceIntervalSec = 6,
                bypassSpeedMultiplier = 1.07f,
                alternateSpeedJitter = true,
                bloodFilterEnabled = true,
                bloodFilterStrength = 0.65f,
                cinemaParallaxEnabled = true,
                cinemaParallaxStrength = 0.58f,
                smooth60FpsEnabled = true,
                aiSuperResEnabled = true,
                superResStrength = 0.80f,
                deblockDenoiseStrength = 0.52f,
                upscaleTarget = VideoUpscaleTarget.QHD_2K,
            ),
            exportResolutionPreset = ExportResolutionPreset.QHD_1440P,
            updatedAtMs = 1_760_000_000_000L,
        )

        val json = ChannelPresetJsonCodec.encodeList(listOf(original))
        val decoded = ChannelPresetJsonCodec.decodeList(json)
        assertEquals(1, decoded.size)
        val restored = decoded.first()

        assertEquals(original.id, restored.id)
        assertEquals(original.name, restored.name)
        assertEquals(original.voice, restored.voice)
        assertEquals(original.bgm, restored.bgm)
        assertEquals(original.audioMix, restored.audioMix)
        assertEquals(original.watermark, restored.watermark)
        assertEquals(original.subtitleStyle, restored.subtitleStyle)
        assertEquals(original.copyrightShield, restored.copyrightShield)
        assertEquals(original.exportResolutionPreset, restored.exportResolutionPreset)
        assertEquals(original.updatedAtMs, restored.updatedAtMs)

        // Corrupt JSON degrades safely
        assertTrue(ChannelPresetJsonCodec.decodeList("not-json").isEmpty())
        assertTrue(ChannelPresetJsonCodec.decodeList("{}").isEmpty())
    }

    @Test
    fun viewModel_saveApplyOverwriteAndDeleteChannelPresetRestoresAllSettings() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = SharedPreferencesChannelPresetStore(app)
        val viewModel = MiniRecapViewModel(
            application = app,
            channelPresetRepository = store,
        )

        // Starter templates loaded by default
        assertTrue(viewModel.channelPresets.value.size >= BuiltInChannelPresets.all.size)

        // 1. Customize Voice, BGM + Mix, Watermark, Subtitle Style, Copyright Shield
        viewModel.selectVoice(BurmeseVoiceProfile.NILA)
        viewModel.selectNeuralVoiceEngine(NeuralVoiceEngineType.EDGE_TTS)
        viewModel.selectEdgeNeuralVoice("my-MM-NilarNeural#sweet")
        viewModel.selectGeminiTtsModel(GeminiTtsModelOption.PRO_2_5_TTS)
        viewModel.updateTtsSpeechRate(1.16f)
        viewModel.updateTtsPitch(0.95f)
        viewModel.toggleVoiceVarietyCast(false)
        viewModel.toggleAutoLoudnessCompressor(false)
        viewModel.toggleSoftDeEsser(true)

        viewModel.updateBgmConfig {
            it.copy(
                enabled = true,
                moodPreset = BgmMoodPreset.HORROR_DARK,
                bgmVolume = 0.42f,
                autoDuckEnabled = true,
            )
        }
        viewModel.updateVoiceOverGain(1.22f)
        viewModel.updateDuckedOriginalGain(0.14f)

        viewModel.updateWatermarkConfig {
            it.copy(
                enabled = true,
                text = "@TestCreatorMM",
                position = WatermarkPosition.BOTTOM_LEFT,
                opacity = 0.75f,
                scale = 1.2f,
            )
        }

        viewModel.updateSubtitleStyle {
            it.copy(
                font = BurmeseSubtitleFont.NOTO_SERIF_MYANMAR,
                fontSizeSp = 20f,
                captionAnimation = CaptionAnimationStyle.KARAOKE_GLOW,
                verticalPositionFraction = 0.68f,
            )
        }

        viewModel.applyCopyrightShieldPreset(CopyrightShieldPreset.STRONG_SHIELD)
        viewModel.selectVideoUpscaleTarget(VideoUpscaleTarget.QHD_2K)
        assertEquals(ExportResolutionPreset.QHD_1440P, viewModel.timelineEditorState.value.exportResolutionPreset)

        // 2. Save custom Channel Style Preset
        viewModel.saveCurrentChannelPreset("My Horror Channel")
        val saved = viewModel.channelPresets.value.firstOrNull { it.name == "My Horror Channel" }
        assertNotNull(saved)
        assertFalse(saved!!.isBuiltInStarter)
        assertEquals(saved.id, viewModel.activeChannelPresetId.value)

        // 3. Apply built-in TikTok starter preset (changes all categories away from custom)
        viewModel.applyChannelPreset("starter_tiktok_action")
        assertEquals("starter_tiktok_action", viewModel.activeChannelPresetId.value)
        assertEquals(BurmeseVoiceProfile.THIHA, viewModel.selectedVoice.value)
        assertEquals(GeminiTtsModelOption.FLASH_2_5_TTS, viewModel.neuralVoiceConfig.value.geminiTtsModel)
        assertEquals(ExportResolutionPreset.FULL_HD_1080P, viewModel.timelineEditorState.value.exportResolutionPreset)
        assertEquals(BgmMoodPreset.ACTION_DRIVE, viewModel.timelineEditorState.value.bgmConfig.moodPreset)
        assertEquals("@ActionReelsMM", viewModel.timelineEditorState.value.watermarkConfig.text)
        assertEquals(CaptionAnimationStyle.HORMOZI_PUNCH, viewModel.timelineEditorState.value.subtitleStyle.captionAnimation)
        assertEquals(CopyrightShieldPreset.LIGHT_SHIELD, viewModel.timelineEditorState.value.copyrightShield.preset)

        // 4. One-tap restore custom Channel Style Preset
        viewModel.applyChannelPreset(saved.id)
        assertEquals(saved.id, viewModel.activeChannelPresetId.value)
        assertEquals(BurmeseVoiceProfile.NILA, viewModel.selectedVoice.value)
        assertEquals("my-MM-NilarNeural#sweet", viewModel.neuralVoiceConfig.value.edgeVoiceName)
        assertEquals(GeminiTtsModelOption.PRO_2_5_TTS, viewModel.neuralVoiceConfig.value.geminiTtsModel)
        assertEquals(ExportResolutionPreset.QHD_1440P, viewModel.timelineEditorState.value.exportResolutionPreset)
        assertEquals(1.16f, viewModel.ttsSpeechRate.value, 0.01f)
        assertEquals(0.95f, viewModel.ttsPitch.value, 0.01f)
        assertFalse(viewModel.voiceVarietyCastEnabled.value)
        assertFalse(viewModel.neuralVoiceConfig.value.autoLoudnessCompressorEnabled)
        assertEquals(BgmMoodPreset.HORROR_DARK, viewModel.timelineEditorState.value.bgmConfig.moodPreset)
        assertEquals(0.42f, viewModel.timelineEditorState.value.bgmConfig.bgmVolume, 0.01f)
        assertEquals(1.22f, viewModel.syncConfig.value.voiceOverGain, 0.01f)
        assertEquals("@TestCreatorMM", viewModel.timelineEditorState.value.watermarkConfig.text)
        assertEquals(WatermarkPosition.BOTTOM_LEFT, viewModel.timelineEditorState.value.watermarkConfig.position)
        assertEquals(BurmeseSubtitleFont.NOTO_SERIF_MYANMAR, viewModel.timelineEditorState.value.subtitleStyle.font)
        assertEquals(CaptionAnimationStyle.KARAOKE_GLOW, viewModel.timelineEditorState.value.subtitleStyle.captionAnimation)
        assertEquals(20f, viewModel.timelineEditorState.value.subtitleStyle.fontSizeSp, 0.01f)
        assertEquals(CopyrightShieldPreset.STRONG_SHIELD, viewModel.timelineEditorState.value.copyrightShield.preset)
        assertTrue(viewModel.timelineEditorState.value.copyrightShield.mirrorHorizontal)

        // Bidirectional sync check: Export Resolution -> AI Super-Res upscaleTarget
        viewModel.selectTimelineExportResolution(ExportResolutionPreset.UHD_4K)
        assertEquals(VideoUpscaleTarget.UHD_4K, viewModel.timelineEditorState.value.copyrightShield.upscaleTarget)
        viewModel.selectTimelineExportResolution(ExportResolutionPreset.HD_720P)
        assertEquals(VideoUpscaleTarget.NATIVE, viewModel.timelineEditorState.value.copyrightShield.upscaleTarget)

        // 5. Protected starter templates cannot be deleted; custom preset can be deleted
        viewModel.deleteChannelPreset("starter_cinema_recap")
        assertTrue(viewModel.channelPresets.value.any { it.id == "starter_cinema_recap" })

        viewModel.deleteChannelPreset(saved.id)
        assertFalse(viewModel.channelPresets.value.any { it.id == saved.id })
        assertNull(viewModel.activeChannelPresetId.value)
    }
}
