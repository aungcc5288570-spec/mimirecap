package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiProvider
import com.example.data.ApiKeySource
import com.example.data.AutoDisclaimerFormatter
import com.example.data.DeviceMediaSaver
import com.example.data.GeminiModelOption
import com.example.data.GroqLlmModel
import com.example.data.GroqRecapAiRepository
import com.example.data.GroqWhisperModel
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
import com.example.model.DashboardTool
import com.example.model.InputMode
import com.example.model.RecapRequest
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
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
import java.util.concurrent.Executor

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
        val directExecutor = Executor { it.run() }
        database = Room.inMemoryDatabaseBuilder(context, MiniRecapDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(directExecutor)
            .setTransactionExecutor(directExecutor)
            .build()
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
    fun `api key store switches between Gemini and Groq Whisper models with local-first key priority`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = SharedPreferencesApiKeyStore(
            context = app,
            buildConfigKey = "AIzaEnvFallbackKey99",
            buildConfigGroqKey = "MY_GROQ_API_KEY",
        )

        val initial = store.state.value
        assertEquals(AiProvider.GEMINI, initial.selectedProvider)
        assertEquals(ApiKeySource.BUILD_CONFIG, initial.geminiSource)
        assertEquals(ApiKeySource.NONE, initial.groqSource)
        assertFalse(initial.hasLocalGeminiKey)
        assertFalse(initial.hasLocalGroqKey)

        // Save local Groq key and switch provider + Whisper V3 + Llama 8B
        store.saveLocalGroqKey("gsk_local_secret_12345678")
        store.selectProvider(AiProvider.GROQ)
        store.selectGroqWhisperModel(GroqWhisperModel.WHISPER_V3)
        store.selectGroqLlmModel(GroqLlmModel.LLAMA_3_1_8B)
        store.selectGeminiModel(GeminiModelOption.PRO_2_5)

        val updated = store.state.value
        assertEquals(AiProvider.GROQ, updated.selectedProvider)
        assertEquals(GroqWhisperModel.WHISPER_V3, updated.groqWhisperModel)
        assertEquals(GroqLlmModel.LLAMA_3_1_8B, updated.groqLlmModel)
        assertEquals(GeminiModelOption.PRO_2_5, updated.geminiModel)
        assertEquals(ApiKeySource.LOCAL_USER, updated.activeSource)
        assertEquals("gsk_local_secret_12345678", store.getEffectiveGroqKey())
        assertTrue(updated.groqMaskedPreview.startsWith("gsk_"))
        assertTrue(updated.groqMaskedPreview.endsWith("5678"))
        assertTrue(updated.activeProviderConfigured)

        // Switching back to Whisper Turbo persists cleanly
        store.selectGroqWhisperModel(GroqWhisperModel.WHISPER_V3_TURBO)
        assertEquals(GroqWhisperModel.WHISPER_V3_TURBO, store.state.value.groqWhisperModel)

        store.clearLocalGroqKey()
        assertEquals(ApiKeySource.NONE, store.state.value.groqSource)
        assertFalse(store.state.value.activeProviderConfigured)
    }

    @Test
    fun `groq repository sends Bearer auth and parses Burmese script into RecapResult`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        var capturedAuthHeader = ""
        var capturedModel = ""
        var capturedUrl = ""

        val fakeClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                capturedAuthHeader = req.header("Authorization").orEmpty()
                capturedUrl = req.url.toString()

                val sink = Buffer()
                req.body?.writeTo(sink)
                val bodyJson = JSONObject(sink.readUtf8())
                capturedModel = bodyJson.optString("model")

                val completionJson = JSONObject().apply {
                    put(
                        "choices",
                        JSONArray().put(
                            JSONObject().apply {
                                put(
                                    "message",
                                    JSONObject().apply {
                                        put(
                                            "content",
                                            "ပထမအပိုဒ် မြန်မာ Recap ဇာတ်လမ်းအစ။\n\n" +
                                                "ဒုတိယအပိုဒ် ဇာတ်ရှိန်မြင့်တက်လာပုံ။\n\n" +
                                                "တတိယအပိုဒ် အဆုံးသတ်သုံးသပ်ချက်။",
                                        )
                                    }
                                )
                            }
                        )
                    )
                }.toString()

                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(completionJson.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val repo = GroqRecapAiRepository(
            context = app,
            apiKeyProvider = { "gsk_test_key_999" },
            whisperModelProvider = { GroqWhisperModel.WHISPER_V3_TURBO },
            llmModelProvider = { GroqLlmModel.LLAMA_3_3_70B },
            httpClient = fakeClient,
            baseUrl = "https://mock.groq.local/openai/v1",
        )

        val result = repo.generateBurmeseRecap(
            request = RecapRequest.TextInput(
                text = "A lonely astronaut repairs a solar relay before contact is lost.",
                toolMode = DashboardTool.RECAP,
            ),
            onStageChanged = { _, _ -> },
        )

        assertEquals("Bearer gsk_test_key_999", capturedAuthHeader)
        assertEquals("https://mock.groq.local/openai/v1/chat/completions", capturedUrl)
        assertEquals("llama-3.3-70b-versatile", capturedModel)
        assertFalse(result.isDemoOutput)
        assertEquals(3, result.paragraphs.size)
        assertEquals(3, result.srtCues.size)
        assertTrue(result.srtContent.contains("ပထမအပိုဒ်"))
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
            apiKeyStore = SharedPreferencesApiKeyStore(app, buildConfigKey = "", buildConfigGroqKey = ""),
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
    fun `viewmodel saves and clears Gemini and Groq keys locally without env fallback and emits confirmations`() = runTest(testDispatcher) {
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
        assertEquals(ApiKeySource.NONE, defaultStore.state.value.groqSource)
        assertNull(defaultStore.getEffectiveGeminiKey())
        assertNull(defaultStore.getEffectiveGroqKey())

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

        viewModel.saveLocalApiKey("  AIzaSyLocalUserTest1234  ")
        viewModel.selectGeminiModel(GeminiModelOption.PRO_2_5)
        advanceUntilIdle()

        assertTrue(viewModel.apiKeyState.value.hasLocalGeminiKey)
        assertEquals("AIzaSyLocalUserTest1234", defaultStore.getEffectiveGeminiKey())
        assertEquals(GeminiModelOption.PRO_2_5, viewModel.apiKeyState.value.geminiModel)
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_api_key_saved) })

        viewModel.saveLocalGroqKey("gsk_local_user_5678")
        viewModel.selectAiProvider(AiProvider.GROQ)
        viewModel.selectGroqWhisperModel(GroqWhisperModel.WHISPER_V3)
        viewModel.selectGroqLlmModel(GroqLlmModel.LLAMA_3_1_8B)
        advanceUntilIdle()

        assertEquals(AiProvider.GROQ, viewModel.apiKeyState.value.selectedProvider)
        assertEquals("gsk_local_user_5678", defaultStore.getEffectiveGroqKey())
        assertEquals(GroqWhisperModel.WHISPER_V3, viewModel.apiKeyState.value.groqWhisperModel)
        assertEquals(GroqLlmModel.LLAMA_3_1_8B, viewModel.apiKeyState.value.groqLlmModel)
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_groq_key_saved) })

        viewModel.clearLocalApiKey()
        viewModel.clearLocalGroqKey()
        advanceUntilIdle()

        assertFalse(viewModel.apiKeyState.value.hasLocalGeminiKey)
        assertFalse(viewModel.apiKeyState.value.hasLocalGroqKey)
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_api_key_cleared) })
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_groq_key_cleared) })

        // Assembly Key local persistence & ViewModel integration
        viewModel.saveLocalAssemblyKey("  aai_local_secret_9876  ")
        viewModel.updateSegmentSourceDraft("Part one opening.\n\nPart two conflict.\n\nPart three ending.")
        viewModel.setSegmentTargetCount(3)
        viewModel.splitContentIntoSegments()
        viewModel.updateTtsSpeechRate(1.15f)
        viewModel.updateTtsPitch(0.95f)
        advanceUntilIdle()

        assertTrue(viewModel.apiKeyState.value.hasLocalAssemblyKey)
        assertEquals("aai_local_secret_9876", defaultStore.getEffectiveAssemblyKey())
        assertEquals(ApiKeySource.LOCAL_USER, viewModel.apiKeyState.value.assemblySource)
        assertEquals(3, viewModel.contentSegments.value.size)
        assertEquals(1.15f, viewModel.ttsSpeechRate.value, 0.01f)
        assertEquals(0.95f, viewModel.ttsPitch.value, 0.01f)
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_assembly_key_saved) })

        viewModel.clearLocalAssemblyKey()
        advanceUntilIdle()
        assertFalse(viewModel.apiKeyState.value.hasLocalAssemblyKey)
        assertNull(defaultStore.getEffectiveAssemblyKey())
        assertTrue(emittedMessages.any { it == app.getString(R.string.msg_assembly_key_cleared) })

        collectorJob.cancel()
    }
}
