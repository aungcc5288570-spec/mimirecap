package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiProvider
import com.example.data.ApiKeyConfigState
import com.example.data.ApiKeySource
import com.example.data.AutoDisclaimerFormatter
import com.example.data.DeviceMediaSaver
import com.example.data.GeminiKeySlotStatus
import com.example.data.GeminiModelOption
import com.example.data.MiniRecapDatabase
import com.example.data.PlaceholderRecapAiRepository
import com.example.data.RoomWatchlistRepository
import com.example.data.SharedPreferencesApiKeyStore
import com.example.data.SharedPreferencesDisclaimerStore
import com.example.data.TtsSpeaker
import com.example.data.VideoAudioMuxer
import com.example.data.VideoMetadataReader
import com.example.model.AutoDisclaimerConfig
import com.example.model.BurmeseVoiceProfile
import com.example.model.InputMode
import com.example.model.RecapUiState
import com.example.model.TtsPlaybackState
import com.example.ui.MiniRecapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultiProviderDisclaimerSaveTest {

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
        context.getSharedPreferences("mini_recap_disclaimer_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `api key store manages 7 Gemini slots with AIza validation and round-robin rotation`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = SharedPreferencesApiKeyStore(
            context = app,
            buildConfigKey = "AIzaEnvFallbackKey99",
            buildConfigAssemblyKey = "",
        )

        val initial = store.state.value
        assertEquals(AiProvider.GEMINI, initial.selectedProvider)
        assertEquals(ApiKeySource.BUILD_CONFIG, initial.geminiSource)
        assertEquals(ApiKeyConfigState.TOTAL_GEMINI_SLOTS, initial.geminiSlots.size)
        assertEquals(ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS, initial.assemblySlots.size)
        assertFalse(initial.hasLocalGeminiKey)

        // Reject invalid non-AIza / non-AQ. keys
        assertFalse(store.saveGeminiKeyAtSlot(0, "invalid_key_123456"))
        assertFalse(store.saveGeminiKeyAtSlot(1, "AIzaShort"))
        assertFalse(store.saveGeminiKeyAtSlot(2, "AQ.Short"))

        // Save valid AIza and AQ. keys across slots
        assertTrue(store.saveGeminiKeyAtSlot(0, "  AIzaSyGeminiKeySlot1_0001  "))
        assertTrue(store.saveGeminiKeyAtSlot(1, "  AQ.Ab8RN6Slot2Key_0002  "))
        assertTrue(store.saveGeminiKeyAtSlot(6, "  AQ.Ab8RN6Slot7Key_0007  "))
        store.selectGeminiModel(GeminiModelOption.PRO_2_5)

        val updated = store.state.value
        assertEquals(GeminiModelOption.PRO_2_5, updated.geminiModel)
        assertEquals(ApiKeySource.LOCAL_USER, updated.activeSource)
        assertEquals(3, updated.configuredGeminiSlotCount)
        assertEquals(3, updated.readyGeminiSlotCount)
        assertTrue(updated.activeProviderConfigured)

        val firstRound = store.getOrderedActiveGeminiKeys(advanceRoundRobin = true)
        val secondRound = store.getOrderedActiveGeminiKeys(advanceRoundRobin = true)
        assertEquals(0, firstRound.first().first)
        assertEquals(1, secondRound.first().first)

        // Marking slot 0 limited shifts active slot and lowers ready count
        store.markGeminiKeyLimited(0)
        val afterLimit = store.state.value
        assertEquals(GeminiKeySlotStatus.LIMIT_REACHED, afterLimit.geminiSlots[0].status)
        assertEquals(2, afterLimit.readyGeminiSlotCount)
        assertTrue(afterLimit.hasAnyLimitedGeminiSlot)

        store.resetGeminiKeyLimits()
        assertFalse(store.state.value.hasAnyLimitedGeminiSlot)
        assertEquals(3, store.state.value.readyGeminiSlotCount)

        // Gemini Quota Saver Mode defaults ON and persists when toggled
        assertTrue(store.state.value.geminiQuotaSaverEnabled)
        store.setGeminiQuotaSaverEnabled(false)
        assertFalse(store.state.value.geminiQuotaSaverEnabled)
        store.setGeminiQuotaSaverEnabled(true)
        assertTrue(store.state.value.geminiQuotaSaverEnabled)
    }

    @Test
    fun `auto disclaimer applies to recap script and srt and updates synchronously when toggled or edited`() = runTest {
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
            apiKeyStore = SharedPreferencesApiKeyStore(app, buildConfigKey = "", buildConfigAssemblyKey = ""),
            videoAudioMuxer = VideoAudioMuxer(app, ioDispatcher = testDispatcher),
            disclaimerStore = SharedPreferencesDisclaimerStore(app),
            deviceMediaSaver = DeviceMediaSaver(app, ioDispatcher = testDispatcher),
        )

        // Generate recap with default Auto Disclaimer enabled
        viewModel.setInputMode(InputMode.URL)
        viewModel.updateVideoUrl("https://example.com/movie-recap.mp4")
        viewModel.startRecap()
        advanceUntilIdle()

        val initialSuccess = viewModel.uiState.value as RecapUiState.Success
        val defaultText = AutoDisclaimerConfig.DEFAULT_DISCLAIMER_TEXT
        assertTrue(initialSuccess.result.fullScript.contains(defaultText))
        assertTrue(initialSuccess.result.srtContent.contains(defaultText))

        // Custom disclaimer update propagates live to RecapResult & TimelineEditorState
        val customDisclaimer = "Fair Use Copyright Disclaimer: Mini Recap Channel."
        viewModel.updateDisclaimerText(customDisclaimer)
        val editedSuccess = viewModel.uiState.value as RecapUiState.Success
        assertTrue(editedSuccess.result.fullScript.contains(customDisclaimer))
        assertTrue(editedSuccess.result.srtContent.contains(customDisclaimer))
        assertEquals(customDisclaimer, viewModel.timelineEditorState.value.disclaimerConfig.text)

        // Disabling Auto Disclaimer strips it cleanly from script and SRT
        viewModel.toggleAutoDisclaimer(false)
        val disabledSuccess = viewModel.uiState.value as RecapUiState.Success
        assertFalse(disabledSuccess.result.fullScript.contains(customDisclaimer))
        assertFalse(disabledSuccess.result.srtContent.contains(customDisclaimer))
        assertFalse(viewModel.timelineEditorState.value.disclaimerConfig.enabled)

        // Reset restores default disclaimer and re-enables it
        viewModel.resetDisclaimerToDefault()
        val resetSuccess = viewModel.uiState.value as RecapUiState.Success
        assertTrue(viewModel.disclaimerConfig.value.enabled)
        assertTrue(resetSuccess.result.fullScript.contains(defaultText))
        assertTrue(AutoDisclaimerFormatter.appendToCues(emptyList(), 5_000L, viewModel.disclaimerConfig.value).isNotEmpty())
    }

    @Test
    fun `device media saver emits incremental byte progress and writes complete video bytes`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val sourceFile = File(app.cacheDir, "sample_export_test.mp4").apply {
            writeBytes(ByteArray(180_000) { idx -> (idx % 127).toByte() })
        }
        val targetUri = Uri.parse("content://com.example.test.storage/mini_recap_out.mp4")
        val sinkStream = ByteArrayOutputStream()
        Shadows.shadowOf(app.contentResolver).registerOutputStream(targetUri, sinkStream)

        val progressEvents = mutableListOf<Triple<Float, Long, Long>>()
        val saver = DeviceMediaSaver(app, ioDispatcher = testDispatcher)
        val location = saver.saveVideoToUri(
            sourceFile = sourceFile,
            targetUri = targetUri,
            onProgress = { progress, copied, total ->
                progressEvents.add(Triple(progress, copied, total))
            },
        )

        assertEquals(targetUri.toString(), location.uriString)
        assertTrue(progressEvents.size >= 3)
        assertEquals(0f, progressEvents.first().first, 0.001f)
        assertEquals(1f, progressEvents.last().first, 0.001f)
        assertEquals(180_000L, progressEvents.last().second)
        assertEquals(180_000L, sinkStream.toByteArray().size.toLong())

        sourceFile.delete()
    }

    @Test
    fun `viewmodel saves validates and clears 7-slot Gemini and 6-slot Assembly keys locally`() = runTest(testDispatcher) {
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

        val defaultStore = SharedPreferencesApiKeyStore(app)
        assertEquals(ApiKeySource.NONE, defaultStore.state.value.geminiSource)
        assertNull(defaultStore.getEffectiveGeminiKey())

        val viewModel = MiniRecapViewModel(
            application = app,
            repository = PlaceholderRecapAiRepository(),
            metadataReader = VideoMetadataReader(app),
            ttsSpeaker = noOpTts,
            watchlistRepository = watchlistRepository,
            apiKeyStore = defaultStore,
            videoAudioMuxer = VideoAudioMuxer(app, ioDispatcher = testDispatcher),
            disclaimerStore = SharedPreferencesDisclaimerStore(app),
            deviceMediaSaver = DeviceMediaSaver(app, ioDispatcher = testDispatcher),
        )

        val emittedMessages = mutableListOf<String>()
        val collectorJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.snackbarEvents.collect { emittedMessages.add(it) }
        }
        advanceUntilIdle()

        // Invalid Gemini format emits validation error
        viewModel.saveLocalGeminiKeyAtSlot(0, "not_aiza_key_123")
        advanceUntilIdle()
        assertFalse(viewModel.apiKeyState.value.hasLocalGeminiKey)
        assertTrue(emittedMessages.any { it == app.getString(R.string.err_gemini_key_invalid_format) })

        // Save valid Gemini Keys across slots 1 and 7
        viewModel.saveLocalApiKey("  AIzaSyLocalUserTest1234  ")
        viewModel.saveLocalGeminiKeyAtSlot(6, "  AIzaSyLocalSlotSeven9999  ")
        viewModel.selectGeminiModel(GeminiModelOption.PRO_2_5)
        advanceUntilIdle()

        assertTrue(viewModel.apiKeyState.value.hasLocalGeminiKey)
        assertEquals(2, viewModel.apiKeyState.value.configuredGeminiSlotCount)
        assertEquals("AIzaSyLocalUserTest1234", defaultStore.getEffectiveGeminiKey())
        assertEquals(GeminiModelOption.PRO_2_5, viewModel.apiKeyState.value.geminiModel)
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_api_key_saved) })
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_gemini_key_slot_saved, 7) })

        viewModel.clearLocalApiKey()
        viewModel.clearLocalGeminiKeyAtSlot(6)
        advanceUntilIdle()

        assertFalse(viewModel.apiKeyState.value.hasLocalGeminiKey)
        assertEquals(0, viewModel.apiKeyState.value.configuredGeminiSlotCount)
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_api_key_cleared) })
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_gemini_key_slot_cleared, 7) })

        // Assembly Key 6-slot local persistence & ViewModel integration
        viewModel.saveLocalAssemblyKey("  aai_local_secret_9876  ")
        viewModel.saveLocalAssemblyKeyAtSlot(5, "  aai_local_slot6_6666  ")
        viewModel.updateSegmentSourceDraft("Part one opening.\n\nPart two conflict.\n\nPart three ending.")
        viewModel.setSegmentTargetCount(3)
        viewModel.splitContentIntoSegments()
        viewModel.updateTtsSpeechRate(1.15f)
        viewModel.updateTtsPitch(0.95f)
        advanceUntilIdle()

        assertTrue(viewModel.apiKeyState.value.hasLocalAssemblyKey)
        assertEquals(2, viewModel.apiKeyState.value.configuredAssemblySlotCount)
        assertEquals("aai_local_secret_9876", defaultStore.getEffectiveAssemblyKey())
        assertEquals(ApiKeySource.LOCAL_USER, viewModel.apiKeyState.value.assemblySource)
        assertEquals(3, viewModel.contentSegments.value.size)
        assertEquals(1.15f, viewModel.ttsSpeechRate.value, 0.01f)
        assertEquals(0.95f, viewModel.ttsPitch.value, 0.01f)
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_assembly_key_saved) })

        viewModel.clearLocalAssemblyKey()
        viewModel.clearLocalAssemblyKeyAtSlot(5)
        advanceUntilIdle()
        assertFalse(viewModel.apiKeyState.value.hasLocalAssemblyKey)
        assertNull(defaultStore.getEffectiveAssemblyKey())
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_assembly_key_cleared) })

        collectorJob.cancel()
    }
}
