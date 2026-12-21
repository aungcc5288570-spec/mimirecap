package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ApiKeySource
import com.example.data.FastMp4KeyframeCutter
import com.example.data.MiniRecapDatabase
import com.example.data.PcmWavUtils
import com.example.data.PlaceholderRecapAiRepository
import com.example.data.RoomWatchlistRepository
import com.example.data.SharedPreferencesApiKeyStore
import com.example.data.SyncTimelinePlanner
import com.example.data.TtsSpeaker
import com.example.data.VideoMetadataReader
import com.example.model.AudioVideoSyncConfig
import com.example.model.BurmeseVoiceProfile
import com.example.model.InputMode
import com.example.model.OriginalAudioEnvelopeConfig
import com.example.model.PacingMismatchStrategy
import com.example.model.RecapUiState
import com.example.model.SegmentSyncStatus
import com.example.model.SrtCue
import com.example.model.TtsPlaybackState
import com.example.ui.MiniRecapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.Executor
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioVideoSyncTest {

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
    fun `fit to timeline scales playback speed when speech exceeds slot and pads shorter slots`() {
        val cues = listOf(
            SrtCue(1, 0L, 5_000L, "ပထမစာကြောင်း"),
            SrtCue(2, 5_150L, 10_150L, "ဒုတိယစာကြောင်း"),
        )
        val measured = mapOf(
            1 to 6_250L, // 25% longer than 5000ms slot -> expects ~1.25x speed-up
            2 to 3_000L, // shorter than 5000ms slot -> expects 2000ms silence pad
        )

        val report = SyncTimelinePlanner.planTimeline(
            cues = cues,
            measuredDurationsMs = measured,
            videoDurationMs = 10_500L,
            config = AudioVideoSyncConfig(pacingStrategy = PacingMismatchStrategy.FIT_TO_TIMELINE),
        )

        assertEquals(2, report.segments.size)
        val seg1 = report.segments[0]
        assertEquals(SegmentSyncStatus.SPEED_SCALED, seg1.status)
        assertEquals(1.25f, seg1.appliedPlaybackRate, 0.02f)

        val seg2 = report.segments[1]
        assertEquals(SegmentSyncStatus.PADDED, seg2.status)
        assertEquals(1.0f, seg2.appliedPlaybackRate, 0.01f)
        assertEquals(2_000L, seg2.silencePadMs)
    }

    @Test
    fun `expand subtitles retimes cues monotonically without overlap when speech is longer`() {
        val cues = listOf(
            SrtCue(1, 0L, 4_000L, "အပိုဒ် ၁"),
            SrtCue(2, 4_150L, 8_150L, "အပိုဒ် ၂"),
        )
        val measured = mapOf(
            1 to 6_500L,
            2 to 4_000L,
        )

        val report = SyncTimelinePlanner.planTimeline(
            cues = cues,
            measuredDurationsMs = measured,
            videoDurationMs = 8_500L,
            config = AudioVideoSyncConfig(
                pacingStrategy = PacingMismatchStrategy.EXPAND_SUBTITLES,
                timelineOffsetMs = 200L,
            ),
        )

        val first = report.syncedCues[0]
        val second = report.syncedCues[1]
        assertEquals(200L, first.startMs)
        assertEquals(6_700L, first.endMs)
        assertTrue(second.startMs >= first.endMs)
        assertTrue(report.totalTimelineMs >= second.endMs)
        assertEquals(SegmentSyncStatus.CUE_RETIMED, report.segments[0].status)
    }

    @Test
    fun `pcm wav roundtrip time scaling and audio ducking preserve sync accuracy`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val sampleRate = 16_000
        val oneSecondSamples = ShortArray(sampleRate) { idx ->
            if (idx % 2 == 0) 4_000 else -4_000
        }

        val wavFile = File(app.cacheDir, "test_cue.wav")
        PcmWavUtils.writeWavFile(wavFile, oneSecondSamples, sampleRate)
        val parsed = PcmWavUtils.parseWavPcm(wavFile.readBytes())
        assertEquals(sampleRate, parsed.sampleRate)
        assertEquals(oneSecondSamples.size, parsed.samplesMono.size)

        // Speeding up 1.25x at same rate should yield ~80% of sample count
        val spedUp = PcmWavUtils.resampleAndTimeScaleMono(
            samples = parsed.samplesMono,
            srcRate = sampleRate,
            dstRate = sampleRate,
            speedFactor = 1.25f,
        )
        assertTrue(abs(spedUp.size - (sampleRate * 0.8f)) < 50f)

        // Mix 2s constant original tone with 0.5s voice window [500ms..1000ms] with ducking = 0.2f
        val twoSeconds = 44_100 * 2
        val original = ShortArray(twoSeconds) { 10_000 }
        val voice = ShortArray(twoSeconds) { idx ->
            val tMs = (idx * 1000L) / 44_100L
            if (tMs in 500L..1000L) 8_000 else 0
        }

        val mixed = PcmWavUtils.mixWithDucking(
            originalMonoPcm = original,
            voiceOverMonoPcm = voice,
            sampleRate = 44_100,
            activeWindowsMs = listOf(500L..1000L),
            config = AudioVideoSyncConfig(
                duckOriginalAudio = true,
                originalAudioGain = 1.0f,
                duckedOriginalGain = 0.2f,
                voiceOverGain = 1.0f,
            ),
        )

        // Outside duck window (e.g. t=100ms), original stays ~10_000
        val sampleOutside = mixed[(44_100 * 0.1).toInt()]
        assertEquals(10_000, sampleOutside.toInt())

        // Inside duck window (e.g. t=750ms), original(10_000*0.2=2_000) + voice(8_000) = ~10_000,
        // and with zero voice check original alone drops to 2_000:
        val mixedOrigOnly = PcmWavUtils.mixWithDucking(
            originalMonoPcm = original,
            voiceOverMonoPcm = ShortArray(twoSeconds),
            sampleRate = 44_100,
            activeWindowsMs = listOf(500L..1000L),
            config = AudioVideoSyncConfig(
                duckOriginalAudio = true,
                originalAudioGain = 1.0f,
                duckedOriginalGain = 0.2f,
                voiceOverGain = 1.0f,
            ),
        )
        assertEquals(2_000, mixedOrigOnly[(44_100 * 0.75).toInt()].toInt())
        wavFile.delete()
    }

    @Test
    fun `local api key store prioritizes local storage over build config fallback`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = SharedPreferencesApiKeyStore(
            context = context,
            buildConfigKey = "AIzaBuildConfigFallback1234",
        )

        assertEquals(ApiKeySource.BUILD_CONFIG, store.state.value.activeSource)
        assertFalse(store.state.value.hasLocalKey)
        assertEquals("AIzaBuildConfigFallback1234", store.getEffectiveApiKey())

        store.saveLocalApiKey("AIzaLocalUserSecret9876")
        assertEquals(ApiKeySource.LOCAL_USER, store.state.value.activeSource)
        assertTrue(store.state.value.hasLocalKey)
        assertEquals("AIzaLocalUserSecret9876", store.getEffectiveApiKey())
        assertEquals("AIza••••9876", store.state.value.maskedPreview)

        store.clearLocalApiKey()
        assertEquals(ApiKeySource.BUILD_CONFIG, store.state.value.activeSource)
        assertFalse(store.state.value.hasLocalKey)
        assertEquals("AIzaBuildConfigFallback1234", store.getEffectiveApiKey())
    }

    @Test
    fun `viewModel sync timeline updates active cue and prepares synced voice wav`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val synthFakeTts = object : TtsSpeaker {
            override val state: StateFlow<TtsPlaybackState> = MutableStateFlow(TtsPlaybackState(isReady = true))
            override fun speakParagraphs(paragraphs: List<String>, profile: BurmeseVoiceProfile) {}
            override suspend fun synthesizeCueToWav(
                text: String,
                utteranceId: String,
                outFile: File,
                profile: BurmeseVoiceProfile,
            ): File? {
                val samples = ShortArray(16_000) { 1_500 } // 1 second WAV per cue
                PcmWavUtils.writeWavFile(outFile, samples, 16_000)
                return outFile
            }
            override fun stop() {}
            override fun shutdown() {}
        }

        val baseNeuralStore = com.example.data.SharedPreferencesNeuralVoiceStore(app)
        val testNeuralStore = object : com.example.data.NeuralVoiceStore by baseNeuralStore {
            override val state: StateFlow<com.example.model.NeuralVoiceConfig> = MutableStateFlow(
                com.example.model.NeuralVoiceConfig(engine = com.example.model.NeuralVoiceEngineType.DEVICE_TTS)
            )
        }
        val viewModel = MiniRecapViewModel(
            application = app,
            repository = PlaceholderRecapAiRepository(),
            metadataReader = VideoMetadataReader(app),
            ttsSpeaker = synthFakeTts,
            watchlistRepository = watchlistRepository,
            apiKeyStore = SharedPreferencesApiKeyStore(app, buildConfigKey = ""),
            videoAudioMuxer = com.example.data.VideoAudioMuxer(app, ioDispatcher = testDispatcher),
            neuralVoiceStore = testNeuralStore,
        )

        val job1 = backgroundScope.launch { viewModel.syncReport.collect {} }
        val job2 = backgroundScope.launch { viewModel.activeSyncedCue.collect {} }

        viewModel.setInputMode(InputMode.TEXT)
        viewModel.updateTextInput("ဒါက စမ်းသပ်ရန် ဇာတ်လမ်းအကျဉ်းချုပ် စာသားဖြစ်ပါသည်။")
        viewModel.startRecap()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is RecapUiState.Success)
        assertNotNull(viewModel.syncReport.value)
        assertNotNull(viewModel.activeSyncedCue.value)
        assertEquals(1, viewModel.activeSyncedCue.value?.index)

        // Adjusting offset shifts cues and updates active cue cleanly
        viewModel.updateTimelineOffsetMs(500L)
        viewModel.updatePlayheadMs(100L)
        advanceUntilIdle()
        assertNull(viewModel.activeSyncedCue.value) // cue 1 starts at 500ms now

        viewModel.updatePlayheadMs(600L)
        advanceUntilIdle()
        assertEquals(1, viewModel.activeSyncedCue.value?.index)

        // Prepare synced voice WAV track using fake local speaker
        viewModel.prepareSyncedVoicePreview()
        advanceUntilIdle()
        val wavPath = viewModel.syncedVoiceWavPath.value
        assertNotNull(wavPath)
        assertTrue(File(wavPath!!).exists())

        job1.cancel()
        job2.cancel()
    }

    @Test
    fun `background boost envelope state syncs across ViewModel and disables keyframe fast copy`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MiniRecapViewModel(
            application = app,
            repository = PlaceholderRecapAiRepository(),
            metadataReader = VideoMetadataReader(app),
            ttsSpeaker = object : TtsSpeaker {
                override val state: StateFlow<TtsPlaybackState> = MutableStateFlow(TtsPlaybackState(isReady = true))
                override fun speakParagraphs(paragraphs: List<String>, profile: BurmeseVoiceProfile) {}
                override fun stop() {}
                override fun shutdown() {}
            },
            watchlistRepository = watchlistRepository,
            apiKeyStore = SharedPreferencesApiKeyStore(app, buildConfigKey = ""),
            videoAudioMuxer = com.example.data.VideoAudioMuxer(app, ioDispatcher = testDispatcher),
        )

        viewModel.updateBackgroundBoostGain(0.88f)
        viewModel.updateEnvelopeFadeMs(450L)
        assertEquals(0.88f, viewModel.syncConfig.value.backgroundBoostGain, 0.001f)
        assertEquals(450L, viewModel.syncConfig.value.envelopeFadeMs)
        assertEquals(0.88f, viewModel.timelineEditorState.value.originalAudioEnvelope.backgroundBoostGain, 0.001f)
        assertEquals(450L, viewModel.timelineEditorState.value.originalAudioEnvelope.fadeTransitionMs)

        viewModel.updateOriginalAudioEnvelope {
            it.copy(duckOriginalAudio = true, duckedOriginalGain = 0.25f, backgroundBoostEnabled = false, backgroundBoostGain = 0.72f)
        }
        assertFalse(viewModel.syncConfig.value.backgroundBoostEnabled)
        assertEquals(0.72f, viewModel.syncConfig.value.backgroundBoostGain, 0.001f)
        assertEquals(0.25f, viewModel.syncConfig.value.duckedOriginalGain, 0.001f)

        assertTrue(OriginalAudioEnvelopeConfig(duckOriginalAudio = false, backgroundBoostEnabled = true, backgroundBoostGain = 0.85f).needsAudioProcessing())
        assertFalse(OriginalAudioEnvelopeConfig(duckOriginalAudio = false, backgroundBoostEnabled = false, backgroundBoostGain = 1.0f).needsAudioProcessing())

        assertFalse(
            FastMp4KeyframeCutter.canFastCutParts(
                clipCount = 2,
                allSameUri = true,
                allNormalSpeed = true,
                hasSubtitles = false,
                disclaimerEnabled = false,
                watermarkEnabled = false,
                hardsubMaskEnabled = false,
                bgmEnabled = false,
                shieldEnabled = false,
                hasCropOrZoom = false,
                hasOriginalAudioEnvelope = true,
            )
        )
    }
}
