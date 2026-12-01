package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AnimatedCaptionEngine
import com.example.data.FastMp4KeyframeCutter
import com.example.data.MiniRecapDatabase
import com.example.data.PlaceholderRecapAiRepository
import com.example.data.RoomWatchlistRepository
import com.example.data.SharedPreferencesApiKeyStore
import com.example.data.TimelineEditorEngine
import com.example.data.TtsSpeaker
import com.example.data.VideoAudioMuxer
import com.example.data.VideoMetadataReader
import com.example.model.AutoDisclaimerConfig
import com.example.model.BurmeseSubtitleFont
import com.example.model.BurmeseVoiceProfile
import com.example.model.CanvasAspectRatio
import com.example.model.OriginalAudioEnvelopeConfig
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import com.example.model.TimelineToolPanel
import com.example.model.TtsPlaybackState
import com.example.ui.MiniRecapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.Executor

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TimelineEditorTest {

    private lateinit var database: MiniRecapDatabase
    private lateinit var watchlistRepository: RoomWatchlistRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Application>()
        database = MiniRecapDatabase.createInMemory(context)
        watchlistRepository = RoomWatchlistRepository(database.watchlistDao())
        context.getSharedPreferences("mini_recap_local_api_keys", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `split clip at playhead creates two adjacent clips and guards too-short splits`() {
        val base = listOf(
            TimelineClip(
                id = "clip_1",
                label = "Clip 1",
                sourceUri = null,
                sourceStartMs = 0L,
                sourceEndMs = 10_000L,
                speed = 1.0f,
            )
        )

        // Near start (100ms < 350ms minimum) -> refused
        val tooEarly = TimelineEditorEngine.splitClipAtPlayhead(base, 100L) { "clip_2" }
        assertFalse(tooEarly.didSplit)
        assertEquals(1, tooEarly.clips.size)

        // Valid split at 4000ms
        val valid = TimelineEditorEngine.splitClipAtPlayhead(base, 4_000L) { "clip_2" }
        assertTrue(valid.didSplit)
        assertEquals(2, valid.clips.size)
        assertEquals("clip_2", valid.selectedClipId)
        assertEquals(0L, valid.clips[0].sourceStartMs)
        assertEquals(4_000L, valid.clips[0].sourceEndMs)
        assertEquals(4_000L, valid.clips[1].sourceStartMs)
        assertEquals(10_000L, valid.clips[1].sourceEndMs)
    }

    @Test
    fun `delete clip removes selected segment and keeps at least one clip`() {
        val twoClips = listOf(
            TimelineClip("clip_1", "Clip 1", null, 0L, 4_000L),
            TimelineClip("clip_2", "Clip 2", null, 4_000L, 10_000L),
        )

        val (afterDelete, nextSelected) = TimelineEditorEngine.deleteClip(twoClips, "clip_1")
        assertEquals(1, afterDelete.size)
        assertEquals("clip_2", afterDelete.first().id)
        assertEquals("clip_2", nextSelected)

        // Deleting last remaining clip is prevented
        val (afterRefusedDelete, keptId) = TimelineEditorEngine.deleteClip(afterDelete, "clip_2")
        assertEquals(1, afterRefusedDelete.size)
        assertEquals("clip_2", keptId)
    }

    @Test
    fun `speed update scales effective duration and maps timeline playhead to source time`() {
        val clips = TimelineEditorEngine.updateClipSpeed(
            clips = listOf(
                TimelineClip("clip_1", "Clip 1", null, 0L, 4_000L, speed = 1.0f),
                TimelineClip("clip_2", "Clip 2", null, 4_000L, 10_000L, speed = 1.0f),
            ),
            clipId = "clip_2",
            speed = 2.0f,
        )

        // Clip 1: 4000ms at 1x = 4000ms effective
        // Clip 2: 6000ms raw at 2x = 3000ms effective -> total 7000ms
        assertEquals(4_000L, clips[0].effectiveDurationMs)
        assertEquals(3_000L, clips[1].effectiveDurationMs)

        val mappedInSecondClip = TimelineEditorEngine.mapTimelineMsToSourceMs(clips, 5_500L)
        assertNotNull(mappedInSecondClip)
        assertEquals("clip_2", mappedInSecondClip!!.clip.id)
        // 1500ms into Clip 2 at 2x speed = sourceStart(4000) + 3000 = 7000ms
        assertEquals(7_000L, mappedInSecondClip.sourcePositionMs)
    }

    @Test
    fun `crop helper computes centered aspect crop and custom inset bounds`() {
        val squareFromLandscape = TimelineEditorEngine.buildCenteredCrop(
            presetLabel = "1:1",
            targetAspect = 1f,
            sourceAspect = 16f / 9f,
            existingBgColor = 0xFF090711,
        )
        assertEquals("1:1", squareFromLandscape.presetLabel)
        assertTrue(squareFromLandscape.left > 0.15f)
        assertTrue(squareFromLandscape.right < 0.85f)
        assertEquals(0f, squareFromLandscape.top, 0.001f)
        assertEquals(1f, squareFromLandscape.bottom, 0.001f)

        val custom = TimelineEditorEngine.adjustCropInsets(
            current = squareFromLandscape,
            horizontalTrim = 0.2f,
            verticalTrim = 0.1f,
            zoomScale = 1.4f,
        )
        assertEquals("Custom", custom.presetLabel)
        assertEquals(0.2f, custom.left, 0.001f)
        assertEquals(0.8f, custom.right, 0.001f)
        assertEquals(0.1f, custom.top, 0.001f)
        assertEquals(0.9f, custom.bottom, 0.001f)
        assertEquals(1.4f, custom.zoomScale, 0.001f)
    }

    @Test
    fun `viewModel timeline editor controls update clips fonts canvas and crop state`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val noOpTts = object : TtsSpeaker {
            override val state: StateFlow<TtsPlaybackState> = MutableStateFlow(TtsPlaybackState())
            override fun speakParagraphs(paragraphs: List<String>, profile: BurmeseVoiceProfile) {}
            override suspend fun synthesizeCueToWav(
                text: String,
                utteranceId: String,
                outFile: File,
                profile: BurmeseVoiceProfile,
            ): File? = null
            override fun stop() {}
            override fun shutdown() {}
        }

        val viewModel = MiniRecapViewModel(
            application = app,
            repository = PlaceholderRecapAiRepository(),
            metadataReader = VideoMetadataReader(app),
            ttsSpeaker = noOpTts,
            watchlistRepository = watchlistRepository,
            apiKeyStore = SharedPreferencesApiKeyStore(app, buildConfigKey = ""),
            videoAudioMuxer = VideoAudioMuxer(app, ioDispatcher = testDispatcher),
        )

        viewModel.openTimelineEditor()
        val opened = viewModel.timelineEditorState.value
        assertTrue(opened.isOpen)
        assertEquals(1, opened.clips.size)
        assertTrue(opened.subtitleCues.isNotEmpty())

        // Split & change speed & delete
        viewModel.updateTimelineEditorPlayhead(8_000L)
        viewModel.splitTimelineClipAtPlayhead()
        assertEquals(2, viewModel.timelineEditorState.value.clips.size)

        viewModel.setSelectedClipSpeed(1.5f)
        val selectedId = viewModel.timelineEditorState.value.selectedClipId
        val selectedClip = viewModel.timelineEditorState.value.clips.first { it.id == selectedId }
        assertEquals(1.5f, selectedClip.speed, 0.01f)

        viewModel.deleteSelectedTimelineClip()
        assertEquals(1, viewModel.timelineEditorState.value.clips.size)

        // Burmese font & styling
        viewModel.selectTimelineToolPanel(TimelineToolPanel.SUBTITLE_STYLE)
        viewModel.updateSubtitleStyle {
            it.copy(
                font = BurmeseSubtitleFont.MYANMAR_SANS_PRO,
                fontSizeSp = 22f,
                textColorArgb = 0xFFF5C451L,
                backgroundColorArgb = 0xCC3B1E6DL,
            )
        }
        val style = viewModel.timelineEditorState.value.subtitleStyle
        assertEquals(BurmeseSubtitleFont.MYANMAR_SANS_PRO, style.font)
        assertEquals(22f, style.fontSizeSp, 0.01f)
        assertEquals(0xFFF5C451L, style.textColorArgb)
        assertEquals(0xCC3B1E6DL, style.backgroundColorArgb)

        // Canvas & Crop
        viewModel.updateCanvasRatio(CanvasAspectRatio.RATIO_9_16)
        viewModel.updateCanvasBackground(0xFF23133AL)
        assertEquals(CanvasAspectRatio.RATIO_9_16, viewModel.timelineEditorState.value.canvasRatio)
        assertEquals(0xFF23133AL, viewModel.timelineEditorState.value.cropSpec.canvasBackgroundArgb)

        viewModel.applyCropPreset("9:16", 9f / 16f)
        assertEquals("9:16", viewModel.timelineEditorState.value.cropSpec.presetLabel)
        viewModel.resetCrop()
        assertEquals("Original", viewModel.timelineEditorState.value.cropSpec.presetLabel)

        viewModel.closeTimelineEditor()
        assertFalse(viewModel.timelineEditorState.value.isOpen)
    }

    @Test
    fun `subtitle drag clamps XY bounds and maps consistently to overlay alignment`() {
        val base = SubtitleStyleConfig()
        assertEquals(0.50f, base.horizontalPositionFraction, 0.001f)
        assertEquals(0.75f, base.verticalPositionFraction, 0.001f)

        val dragged = AnimatedCaptionEngine.applySubtitleDragDelta(
            style = base,
            dxFraction = -0.25f,
            dyFraction = -0.25f,
        )
        assertEquals(0.25f, dragged.horizontalPositionFraction, 0.001f)
        assertEquals(0.50f, dragged.verticalPositionFraction, 0.001f)

        val (xBias, yBias) = AnimatedCaptionEngine.computeSubtitleBiasAlignment(dragged)
        assertEquals(-0.50f, xBias, 0.001f)
        assertEquals(0.0f, yBias, 0.001f)

        val clamped = AnimatedCaptionEngine.applySubtitleDragDelta(
            style = base,
            dxFraction = 2.5f,
            dyFraction = -2.5f,
        )
        assertEquals(0.94f, clamped.horizontalPositionFraction, 0.001f)
        assertEquals(0.08f, clamped.verticalPositionFraction, 0.001f)
    }

    @Test
    fun `hex color parser and subtitle blur toggle controls update ViewModel and fast cut gate`() = runTest {
        assertEquals(0xFFFFFFFFL, AnimatedCaptionEngine.parseHexColorArgb("#FFFFFF"))
        assertEquals(0xFF38BDF8L, AnimatedCaptionEngine.parseHexColorArgb("38bdf8"))
        assertEquals(0xCC090711L, AnimatedCaptionEngine.parseHexColorArgb("#CC090711"))
        assertEquals(null, AnimatedCaptionEngine.parseHexColorArgb("#GGGGGG"))
        assertEquals("#38BDF8", AnimatedCaptionEngine.formatHexColor(0xFF38BDF8L))

        val app = ApplicationProvider.getApplicationContext<Application>()
        val noOpTts = object : TtsSpeaker {
            override val state: StateFlow<TtsPlaybackState> = MutableStateFlow(TtsPlaybackState())
            override fun speakParagraphs(paragraphs: List<String>, profile: BurmeseVoiceProfile) {}
            override suspend fun synthesizeCueToWav(
                text: String,
                utteranceId: String,
                outFile: File,
                profile: BurmeseVoiceProfile,
            ): File? = null
            override fun stop() {}
            override fun shutdown() {}
        }

        val viewModel = MiniRecapViewModel(
            application = app,
            repository = PlaceholderRecapAiRepository(),
            metadataReader = VideoMetadataReader(app),
            ttsSpeaker = noOpTts,
            watchlistRepository = watchlistRepository,
            apiKeyStore = SharedPreferencesApiKeyStore(app, buildConfigKey = ""),
            videoAudioMuxer = VideoAudioMuxer(app, ioDispatcher = testDispatcher),
        )

        viewModel.openTimelineEditor()
        viewModel.dragSubtitlePosition(0.15f, -0.20f)
        val afterDrag = viewModel.timelineEditorState.value.subtitleStyle
        assertEquals(0.65f, afterDrag.horizontalPositionFraction, 0.001f)
        assertEquals(0.55f, afterDrag.verticalPositionFraction, 0.001f)

        viewModel.updateSubtitleStyle {
            it.copy(
                enabled = false,
                fontSizeSp = 24f,
                borderSizePx = 4.5f,
                borderColorArgb = 0xFF38BDF8L,
            )
        }
        val updatedSub = viewModel.timelineEditorState.value.subtitleStyle
        assertFalse(updatedSub.enabled)
        assertEquals(24f, updatedSub.fontSizeSp, 0.001f)
        assertEquals(4.5f, updatedSub.borderSizePx, 0.001f)
        assertEquals(0xFF38BDF8L, updatedSub.borderColorArgb)

        viewModel.updateHardsubMask {
            it.copy(
                enabled = true,
                centerYFraction = 0.80f,
                widthFraction = 0.72f,
                heightFraction = 0.18f,
            )
        }
        val blurMask = viewModel.timelineEditorState.value.hardsubMask
        assertTrue(blurMask.enabled)
        assertEquals(0.80f, blurMask.centerYFraction, 0.001f)
        assertEquals(0.72f, blurMask.widthFraction, 0.001f)
        assertEquals(0.18f, blurMask.heightFraction, 0.001f)

        assertFalse(
            FastMp4KeyframeCutter.canFastCutParts(
                clipCount = 1,
                allSameUri = true,
                allNormalSpeed = true,
                hasSubtitles = true,
                disclaimerEnabled = false,
                watermarkEnabled = false,
                hardsubMaskEnabled = false,
                bgmEnabled = false,
                shieldEnabled = false,
                hasCropOrZoom = false,
            )
        )
        val disabledSubsState = TimelineEditorState(
            clips = listOf(TimelineClip("1", "Part 1", android.net.Uri.parse("file:///tmp/a.mp4"), 0L, 4_000L)),
            subtitleCues = listOf(SrtCue(1, 0L, 1_000L, "Hello")),
            subtitleStyle = SubtitleStyleConfig(enabled = false),
            disclaimerConfig = AutoDisclaimerConfig(enabled = false),
            originalAudioEnvelope = OriginalAudioEnvelopeConfig(
                duckOriginalAudio = false,
                backgroundBoostEnabled = false,
            ),
        )
        assertTrue(FastMp4KeyframeCutter.shouldUseFastCopyCut(disabledSubsState))
    }
}
