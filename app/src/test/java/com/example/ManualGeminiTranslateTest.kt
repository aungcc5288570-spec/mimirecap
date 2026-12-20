package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.ManualGeminiTranslateEngine
import com.example.data.MiniRecapDatabase
import com.example.data.PlaceholderRecapAiRepository
import com.example.data.RoomWatchlistRepository
import com.example.data.TtsSpeaker
import com.example.data.VideoMetadataReader
import com.example.model.BurmeseVoiceProfile
import com.example.model.DashboardTool
import com.example.model.InputMode
import com.example.model.ManualGeminiValidationStatus
import com.example.model.RecapTargetLanguage
import com.example.model.RecapUiState
import com.example.model.SocialKitUiState
import com.example.model.TtsPlaybackState
import com.example.ui.MiniRecapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ManualGeminiTranslateTest {

    private lateinit var database: MiniRecapDatabase
    private lateinit var repository: RoomWatchlistRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Application>()
        database = MiniRecapDatabase.createInMemory(context)
        repository = RoomWatchlistRepository(database.watchlistDao())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun parseSourceTranscript_preservesTimestampsAndLineNumbers() {
        val rawTranscript = """
            1. [00:00 - 00:04] A lone detective walks into the abandoned station.
            2. [00:04 - 00:09] He notices a glowing clock stopped at midnight.
            3. [00:09 - 00:14] Someone whispers his name from behind the pillar.
        """.trimIndent()

        val parsedLines = ManualGeminiTranslateEngine.parseSourceTranscript(rawTranscript)
        assertEquals(3, parsedLines.size)
        assertEquals(1, parsedLines[0].lineNumber)
        assertEquals("00:00 - 00:04", parsedLines[0].timestampLabel)
        assertEquals(0L, parsedLines[0].startMs)
        assertEquals(4_000L, parsedLines[0].endMs)
        assertEquals("A lone detective walks into the abandoned station.", parsedLines[0].text)

        val payload = ManualGeminiTranslateEngine.buildCopyPromptPayload(
            sourceLines = parsedLines,
            sourceTitle = "Midnight Station Mystery",
            targetLanguage = RecapTargetLanguage.MYANMAR,
            toolUsed = DashboardTool.RECAP,
        )
        assertTrue(payload.contains("3 translated lines"))
        assertTrue(payload.contains("\"title\""))
        assertTrue(payload.contains("\"caption\""))
        assertTrue(payload.contains("\"hashtags\""))
        assertTrue(payload.contains("1. [00:00 - 00:04] A lone detective walks into the abandoned station."))
    }

    @Test
    fun parseAndValidatePastedResult_supportsFencedJsonWithMetadataAndExactLineCount() {
        val sourceLines = ManualGeminiTranslateEngine.parseSourceTranscript(
            """
            1. [00:00 - 00:04] First scene line
            2. [00:04 - 00:08] Second scene line
            3. [00:08 - 00:12] Third scene line
            """.trimIndent()
        )

        val geminiJsonResponse = """
            Here is your Myanmar translation:
            ```json
            {
              "title": "သန်းခေါင်ယံ ဘူတာရုံ လျှို့ဝှက်ချက်",
              "caption": "မထင်မှတ်ထားတဲ့ အလှည့်အပြောင်းတွေနဲ့ သည်းထိတ်ရင်ဖို ဇာတ်လမ်းအကျဉ်း",
              "hashtags": ["#MovieRecapMM", "#MysteryRecap", "#MiniRecap"],
              "lines": [
                "1. စုံထောက်တစ်ဦးဟာ စွန့်ပစ်ထားတဲ့ ဘူတာရုံထဲ ဝင်လာခဲ့တယ်",
                "2. 2025 ခုနှစ် သန်းခေါင်ယံမှာ ရပ်တန့်နေတဲ့ နာရီတစ်လုံးကို တွေ့လိုက်ရတယ်",
                "3. တိုင်နောက်ကွယ်ကနေ သူ့နာမည်ကို တိုးတိုးလေး ခေါ်သံကြားလိုက်ရတယ်"
              ]
            }
            ```
        """.trimIndent()

        val result = ManualGeminiTranslateEngine.parseAndValidatePastedResult(geminiJsonResponse, sourceLines)
        assertTrue(result.isJsonDetected)
        assertTrue(result.isPassed)
        assertEquals(ManualGeminiValidationStatus.EXACT_MATCH, result.validationStatus)
        assertEquals(3, result.expectedLineCount)
        assertEquals(3, result.actualLineCount)
        assertEquals("သန်းခေါင်ယံ ဘူတာရုံ လျှို့ဝှက်ချက်", result.extractedTitle)
        assertEquals("မထင်မှတ်ထားတဲ့ အလှည့်အပြောင်းတွေနဲ့ သည်းထိတ်ရင်ဖို ဇာတ်လမ်းအကျဉ်း", result.extractedCaption)
        assertEquals(listOf("#MovieRecapMM", "#MysteryRecap", "#MiniRecap"), result.extractedHashtags)
        // Ensures year 2025 is NOT stripped as a line number while "1. ", "2. ", "3. " ARE stripped
        assertTrue(result.translatedLines[1].startsWith("2025 ခုနှစ်"))
        assertFalse(result.translatedLines[0].startsWith("1."))

        val cues = ManualGeminiTranslateEngine.buildCuesFromVerifiedTranslation(
            sourceLines = sourceLines,
            translatedLines = result.translatedLines,
            fallbackDurationMs = 15_000L,
        )
        assertEquals(3, cues.size)
        assertEquals(0L, cues[0].startMs)
        assertEquals(4_000L, cues[0].endMs)
        assertEquals(8_000L, cues[2].startMs)
        assertEquals(12_000L, cues[2].endMs)
    }

    @Test
    fun parseAndValidatePastedResult_flagsMismatchAndSupportsMetadataPlusNumberedLines() {
        val sourceLines = ManualGeminiTranslateEngine.parseSourceTranscript(
            """
            Line A
            Line B
            Line C
            """.trimIndent()
        )

        val mismatchResult = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
            "1. စာကြောင်း ၁\n2. စာကြောင်း ၂",
            sourceLines,
        )
        assertEquals(ManualGeminiValidationStatus.MISMATCH, mismatchResult.validationStatus)
        assertFalse(mismatchResult.isPassed)
        assertEquals(3, mismatchResult.expectedLineCount)
        assertEquals(2, mismatchResult.actualLineCount)

        val mixedMetaAndLines = """
            {"title": "Mystery Title", "caption": "Short recap caption", "hashtags": ["#Thriller"]}
            1. ပထမ စာကြောင်း
            2. ဒုတိယ စာကြောင်း
            3. တတိယ စာကြောင်း
        """.trimIndent()
        val mixedParsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(mixedMetaAndLines, sourceLines)
        assertEquals(ManualGeminiValidationStatus.EXACT_MATCH, mixedParsed.validationStatus)
        assertTrue(mixedParsed.isPassed)
        assertEquals("Mystery Title", mixedParsed.extractedTitle)
        assertEquals("Short recap caption", mixedParsed.extractedCaption)
        assertEquals(listOf("#Thriller"), mixedParsed.extractedHashtags)
        assertEquals(3, mixedParsed.translatedLines.size)
    }

    @Test
    fun viewModel_manualGeminiCopyPasteLineCheckContinueAndStopWorkflow_worksEndToEndWithoutBreakingAutoFlow() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeTts = object : TtsSpeaker {
            override val state: StateFlow<TtsPlaybackState> = MutableStateFlow(TtsPlaybackState())
            override fun speakParagraphs(paragraphs: List<String>, profile: BurmeseVoiceProfile) {}
            override fun stop() {}
            override fun shutdown() {}
        }

        val viewModel = MiniRecapViewModel(
            application = app,
            repository = PlaceholderRecapAiRepository(),
            metadataReader = VideoMetadataReader(app),
            ttsSpeaker = fakeTts,
            watchlistRepository = repository,
        )

        viewModel.toggleAutoVoiceAfterRecap(false)
        viewModel.openTool(DashboardTool.RECAP)
        viewModel.setInputMode(InputMode.TEXT)
        viewModel.updateTextInput(
            """
            1. [00:00 - 00:05] The hero opens the locked vault.
            2. [00:05 - 00:10] Inside lies a mysterious golden key.
            """.trimIndent()
        )

        viewModel.openManualGeminiTranslate()
        advanceUntilIdle()

        val openedState = viewModel.manualGeminiState.value
        assertTrue(openedState.isOpen)
        assertFalse(openedState.isPreparingTranscript)
        assertEquals(2, openedState.sourceLines.size)
        assertTrue(openedState.copyPayloadText.contains("2 translated lines"))

        viewModel.selectManualPromptPreset(com.example.model.ManualAiPromptPreset.SUBTITLES)
        assertEquals(com.example.model.ManualAiPromptPreset.SUBTITLES, viewModel.manualGeminiState.value.selectedPromptPreset)
        assertTrue(viewModel.manualGeminiState.value.copyPayloadText.contains(".srt subtitle lines"))

        viewModel.selectManualWebAiTarget(com.example.model.ExternalWebAiTarget.CHATGPT)
        assertEquals(com.example.model.ExternalWebAiTarget.CHATGPT, viewModel.manualGeminiState.value.selectedWebAiTarget)

        viewModel.selectManualPromptPreset(com.example.model.ManualAiPromptPreset.RECAP)
        viewModel.selectManualWebAiTarget(com.example.model.ExternalWebAiTarget.GEMINI)

        viewModel.markManualGeminiCopied(openedExternal = true)
        assertTrue(viewModel.manualGeminiState.value.hasCopiedToGemini)

        // Step 2a: Mismatch paste should keep Continue blocked
        viewModel.updateManualGeminiPastedResponse("1. သူရဲကောင်းက သေတ္တာကို ဖွင့်လိုက်တယ်")
        assertEquals(ManualGeminiValidationStatus.MISMATCH, viewModel.manualGeminiState.value.parsedResult.validationStatus)
        assertFalse(viewModel.manualGeminiState.value.parsedResult.isPassed)
        viewModel.applyManualGeminiTranslationAndContinue()
        assertFalse(viewModel.uiState.value is RecapUiState.Success)

        // Step 2b: Exact match JSON with title/caption/hashtags unlocks Continue and applies metadata
        viewModel.updateManualGeminiPastedResponse(
            """
            {
              "title": "ရွှေသော့တံ လျှို့ဝှက်ချက်",
              "caption": "သေတ္တာထဲက ရွှေသော့တံရဲ့ နောက်ကွယ်က အမှန်တရား",
              "hashtags": ["#GoldenKey", "#MyanmarRecap"],
              "lines": [
                "1. သူရဲကောင်းဟာ သော့ခတ်ထားတဲ့ သေတ္တာကြီးကို ဖွင့်လိုက်ပါတယ်",
                "2. အထဲမှာ ထူးဆန်းတဲ့ ရွှေသော့တံတစ်ချောင်း ရှိနေခဲ့ပါတယ်"
              ]
            }
            """.trimIndent()
        )

        val validState = viewModel.manualGeminiState.value
        assertEquals(ManualGeminiValidationStatus.EXACT_MATCH, validState.parsedResult.validationStatus)
        assertTrue(validState.parsedResult.isPassed)
        assertEquals(2, validState.parsedResult.actualLineCount)
        assertEquals(2, validState.parsedResult.expectedLineCount)

        // Step 3: Continue opens All-Parts-Done review; Confirm applies result, Social Kit caption/hashtags, and Thumbnail title
        viewModel.applyManualGeminiTranslationAndContinue()
        assertTrue(viewModel.manualGeminiState.value.isAllPartsCompletedReview)
        viewModel.confirmManualGeminiFinal()
        assertFalse(viewModel.manualGeminiState.value.isOpen)

        val successState = viewModel.uiState.value as? RecapUiState.Success
        assertTrue(successState != null)
        assertEquals("ရွှေသော့တံ လျှို့ဝှက်ချက်", successState!!.result.sourceTitle)
        assertEquals(2, viewModel.editableCues.value.size)
        assertTrue(successState.result.paragraphs.first().contains("သူရဲကောင်း"))
        assertEquals("ရွှေသော့တံ လျှို့ဝှက်ချက်", viewModel.thumbnailMakerState.value.headlineText)

        val socialKit = (viewModel.socialKitState.value as? SocialKitUiState.Ready)?.kit
        assertTrue(socialKit != null)
        assertEquals("သေတ္တာထဲက ရွှေသော့တံရဲ့ နောက်ကွယ်က အမှန်တရား", socialKit!!.captionPost)
        assertTrue(socialKit.hashtags.any { it.equals("#GoldenKey", ignoreCase = true) })

        // Verify Stop resets cleanly and backup API-key flow still works
        viewModel.openManualGeminiTranslate()
        advanceUntilIdle()
        assertTrue(viewModel.manualGeminiState.value.isOpen)
        viewModel.stopManualGeminiWorkflow()
        assertFalse(viewModel.manualGeminiState.value.isOpen)
        assertEquals(0, viewModel.manualGeminiState.value.sourceLines.size)

        viewModel.startRecap()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is RecapUiState.Success)
    }

    @Test
    fun dubbingPromptAndJsonArrayParser_roundTripCorrectly() {
        val sourceLines = listOf(
            com.example.model.ManualTranscriptLine(
                lineNumber = 1,
                startMs = 6_000L,
                endMs = 8_500L,
                timestampLabel = "00:06 - 00:08",
                text = "Who is there?",
            ),
            com.example.model.ManualTranscriptLine(
                lineNumber = 2,
                startMs = 9_000L,
                endMs = 12_000L,
                timestampLabel = "00:09 - 00:12",
                text = "Wait for me!",
            ),
        )
        val prompt = ManualGeminiTranslateEngine.buildCopyPromptPayload(
            sourceLines = sourceLines,
            sourceTitle = "Episode 1",
            targetLanguage = com.example.model.RecapTargetLanguage.MYANMAR,
            toolUsed = com.example.model.DashboardTool.DUBBING,
        )
        assertTrue(prompt.contains("Task: Dubbing into Burmese"))
        assertTrue(prompt.contains("ID: 1 | Duration: 2.5s | Text: Who is there?"))
        assertTrue(prompt.contains("ID: 2 | Duration: 3.0s | Text: Wait for me!"))
        assertTrue(prompt.contains("[{\"id\":1,\"text\":\"...\"}"))

        val rawResponse = """
            ```json
            [
              {"id": 2, "text": "ငါ့ကို စောင့်ဦး!"},
              {"id": 1, "text": "ဘယ်သူလဲ?"}
            ]
            ```
        """.trimIndent()
        val parsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
            rawPastedText = rawResponse,
            sourceLines = sourceLines,
            promptPreset = com.example.model.ManualAiPromptPreset.TRANSLATE,
        )
        assertTrue(parsed.isJsonDetected)
        assertEquals(ManualGeminiValidationStatus.EXACT_MATCH, parsed.validationStatus)
        assertTrue(parsed.isPassed)
        assertEquals(listOf("ဘယ်သူလဲ?", "ငါ့ကို စောင့်ဦး!"), parsed.translatedLines)
    }
}
