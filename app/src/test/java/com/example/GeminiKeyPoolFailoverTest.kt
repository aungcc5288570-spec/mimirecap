package com.example

import com.example.data.ApiKeyConfigState
import com.example.data.GeminiApiKeyValidator
import com.example.data.GeminiKeySlot
import com.example.data.GeminiKeySlotStatus
import com.example.data.GeminiModelOption
import com.example.data.GeminiRecapAiRepository
import com.example.model.DashboardTool
import com.example.model.GeminiTextGenerationStyle
import com.example.model.RecapRequest
import com.example.model.RecapSpeedPreset
import com.example.model.TurboPipelineConfig
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

class GeminiKeyPoolFailoverTest {

    @Test
    fun validator_acceptsValidAizaAndAqKeysAndRejectsInvalidOnes() {
        assertTrue(GeminiApiKeyValidator.isValid("AIzaSyValidKey123456"))
        assertTrue(GeminiApiKeyValidator.isValid("  AIzaSyTrimmed98765  "))
        assertTrue(GeminiApiKeyValidator.isValid("AQ.Ab8RN6TestKey123456"))
        assertTrue(GeminiApiKeyValidator.isValid("  AQ.Ab8RNTrimmed98765  "))
        assertFalse(GeminiApiKeyValidator.isValid(""))
        assertFalse(GeminiApiKeyValidator.isValid("   "))
        assertFalse(GeminiApiKeyValidator.isValid("AIzaShort"))
        assertFalse(GeminiApiKeyValidator.isValid("AQ.Short"))
        assertFalse(GeminiApiKeyValidator.isValid("aq.LowercaseNotAllowed123"))
        assertFalse(GeminiApiKeyValidator.isValid("gsk_123456789012345"))
        assertFalse(GeminiApiKeyValidator.isValid("not_aiza_key_12345"))
    }

    @Test
    fun apiKeyConfigState_tracksSevenGeminiSlotsAndCountsCorrectly() {
        val slots = listOf(
            GeminiKeySlot(0, "AIzaSySlotOne111111", "AIza••••1111", GeminiKeySlotStatus.LIMIT_REACHED),
            GeminiKeySlot(1, "AIzaSySlotTwo222222", "AIza••••2222", GeminiKeySlotStatus.ACTIVE),
            GeminiKeySlot(2, "AIzaSySlotThree3333", "AIza••••3333", GeminiKeySlotStatus.READY),
            GeminiKeySlot(3, "", "", GeminiKeySlotStatus.EMPTY),
            GeminiKeySlot(4, "AIzaSySlotFive55555", "AIza••••5555", GeminiKeySlotStatus.READY),
            GeminiKeySlot(5, "", "", GeminiKeySlotStatus.EMPTY),
            GeminiKeySlot(6, "AIzaSySlotSeven7777", "AIza••••7777", GeminiKeySlotStatus.READY),
        )
        val state = ApiKeyConfigState(
            geminiSlots = slots,
            activeGeminiSlotIndex = 1,
        )

        assertEquals(7, ApiKeyConfigState.TOTAL_GEMINI_SLOTS)
        assertEquals(5, state.configuredGeminiSlotCount)
        assertEquals(4, state.readyGeminiSlotCount)
        assertTrue(state.hasAnyLimitedGeminiSlot)
    }

    @Test
    fun repository_throwsExactMissingKeyPromptWhenNoValidGeminiKeyConfigured() = runTest {
        val repo = GeminiRecapAiRepository(
            context = null,
            geminiFailoverCandidatesProvider = { listOf(0 to "invalid_non_aiza_key") },
            customTextGenerator = { _, _, _ -> "unused" },
        )

        try {
            repo.generateLongFormRecap(
                request = RecapRequest.TextInput(
                    text = "A short test paragraph.",
                    toolMode = DashboardTool.RECAP,
                ),
                onProgressDetail = { _, _, _ -> },
            )
            fail("Expected IllegalStateException with missing Gemini key prompt")
        } catch (expected: IllegalStateException) {
            assertEquals(ApiKeyConfigState.MISSING_GEMINI_KEY_PROMPT, expected.message)
        }

        try {
            repo.generateTextOutput(
                userPrompt = "Write a hook",
                style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                contextText = null,
            )
            fail("Expected IllegalStateException on generateTextOutput when no Gemini key is set")
        } catch (expected: IllegalStateException) {
            assertEquals(ApiKeyConfigState.MISSING_GEMINI_KEY_PROMPT, expected.message)
        }
    }

    @Test
    fun repository_autoSwitchesThroughLimitedAndAuthFailedGeminiKeysUntilSuccess() = runTest {
        val candidatePool = listOf(
            0 to "AIzaSyQuotaKey00001",
            1 to "AIzaSyUnauthKey0002",
            2 to "AIzaSyPermDenied003",
            3 to "  AQ.Ab8RNWorkingKey004  ",
            4 to "AIzaSyBackupKey0005",
        )
        val attemptedKeys = mutableListOf<String>()
        val limitedSlots = mutableListOf<Int>()
        val switches = mutableListOf<Pair<Int, Int>>()

        val repo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.FLASH_2_5 },
            geminiFailoverCandidatesProvider = { candidatePool },
            onGeminiSlotLimitReached = { slot -> limitedSlots += slot },
            onGeminiKeySwitched = { from, to -> switches += from to to },
            customTextGenerator = { apiKey, _, _ ->
                attemptedKeys += apiKey
                when (apiKey) {
                    "AIzaSyQuotaKey00001" -> throw IllegalStateException("HTTP 429 RESOURCE_EXHAUSTED: Quota exceeded")
                    "AIzaSyUnauthKey0002" -> throw IllegalStateException("401 Unauthorized: API key expired")
                    "AIzaSyPermDenied003" -> throw IllegalStateException("403 Permission denied for API_KEY")
                    "AQ.Ab8RNWorkingKey004" -> "ပထမစာပိုဒ် မြန်မာ Recap။\n\nဒုတိယစာပိုဒ် အောင်မြင်စွာ ထွက်ရှိပါသည်။"
                    else -> "backup"
                }
            },
        )

        val result = repo.generateLongFormRecap(
            request = RecapRequest.TextInput(
                text = "A pilot rescues the crew before the orbital station burns up.",
                toolMode = DashboardTool.RECAP,
            ),
            onProgressDetail = { _, _, _ -> },
        )

        assertFalse(result.isDemoOutput)
        assertEquals(2, result.paragraphs.size)
        assertEquals(
            listOf(
                "AIzaSyQuotaKey00001",
                "AIzaSyUnauthKey0002",
                "AIzaSyPermDenied003",
                "AQ.Ab8RNWorkingKey004",
            ),
            attemptedKeys,
        )
        assertEquals(listOf(0, 1, 2), limitedSlots)
        assertEquals(listOf(0 to 1, 1 to 2, 2 to 3), switches)
    }

    @Test
    fun repository_distributesChunksAndSequentialTextCallsAcrossRoundRobinPool() = runTest {
        val pool = (1..7).map { idx -> (idx - 1) to "AIzaSyPoolKey00000$idx" }
        val rrCursor = AtomicInteger(0)

        val usedKeysInTurboRecap = Collections.synchronizedSet(mutableSetOf<String>())
        val sequentialTextKeys = mutableListOf<String>()

        val repo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.FLASH_2_5 },
            geminiFailoverCandidatesProvider = {
                val start = rrCursor.getAndIncrement() % pool.size
                pool.drop(start) + pool.take(start)
            },
            customTextGenerator = { apiKey, _, _ ->
                usedKeysInTurboRecap += apiKey
                sequentialTextKeys += apiKey
                "ပထမအပိုဒ်။\n\nဒုတိယအပိုဒ်။"
            },
        )

        // Sequential AI Text Studio calls rotate across configured keys
        repo.generateTextOutput("Call 1", GeminiTextGenerationStyle.NARRATION_HOOKS, null)
        repo.generateTextOutput("Call 2", GeminiTextGenerationStyle.NARRATION_HOOKS, null)
        repo.generateTextOutput("Call 3", GeminiTextGenerationStyle.NARRATION_HOOKS, null)
        assertEquals(
            listOf("AIzaSyPoolKey000001", "AIzaSyPoolKey000002", "AIzaSyPoolKey000003"),
            sequentialTextKeys.take(3),
        )

        // Parallel Turbo 3x multi-chunk recap distributes workers across distinct keys
        usedKeysInTurboRecap.clear()
        val longInput = (1..5).joinToString("\n\n") { idx ->
            "Part $idx " + "This is a detailed movie scene dialogue block for chunk testing. ".repeat(90)
        }
        val turboResult = repo.generateLongFormRecap(
            request = RecapRequest.TextInput(
                text = longInput,
                toolMode = DashboardTool.RECAP,
                turboConfig = TurboPipelineConfig(speedPreset = RecapSpeedPreset.TURBO_3X),
            ),
            onProgressDetail = { _, _, _ -> },
        )

        assertTrue(turboResult.processedChunkCount > 1)
        assertTrue(usedKeysInTurboRecap.size >= 2)
    }

    @Test
    fun repository_handles404AndMissingDetailsSafelyWithoutPenalizingKeyQuota() = runTest {
        assertEquals("gemini-3.8-flash", GeminiModelOption.FLASH_2_5.modelId)

        val missingDetailsErrorJson = """
            {
              "error": {
                "code": 404,
                "message": "models/gemini-2.5-pro is not found for API version v1beta",
                "status": "NOT_FOUND"
              }
            }
        """.trimIndent()
        val parsedErr = GeminiRecapAiRepository.parseGeminiErrorResponseSafely(404, missingDetailsErrorJson)
        assertEquals(404, parsedErr.httpCode)
        assertEquals("NOT_FOUND", parsedErr.apiStatus)
        assertTrue(GeminiRecapAiRepository.isModelNotFoundError(parsedErr))
        assertFalse(GeminiRecapAiRepository.isGeminiKeyLimitOrAuthError(parsedErr))

        val emptyJsonParsed = GeminiRecapAiRepository.parseGeminiGenerateContentTextSafely("""{"candidates":[{"content":{"parts":[{"text":"မြန်မာစကားပြေ Recap"}]}}]}""")
        assertEquals("မြန်မာစကားပြေ Recap", emptyJsonParsed)

        val limitedSlots = mutableListOf<Int>()
        val attemptedModels = mutableListOf<Pair<String, String>>()
        val repo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.PRO_2_5 },
            geminiFailoverCandidatesProvider = { listOf(0 to "  AQ.Ab8RNTestKey12345  ") },
            onGeminiSlotLimitReached = { slot -> limitedSlots += slot },
            customTextGenerator = { apiKey, modelId, _ ->
                attemptedModels += apiKey to modelId
                if (modelId == "gemini-2.5-pro") {
                    throw parsedErr
                }
                "ပထမစာပိုဒ် မြန်မာ Recap။\n\nဒုတိယစာပိုဒ် ၃ မိနစ်ဗီဒီယို အနှစ်ချုပ်။"
            },
        )

        val result = repo.generateLongFormRecap(
            request = RecapRequest.TextInput(
                text = "A 3-minute thriller movie recap test.",
                toolMode = DashboardTool.RECAP,
            ),
            onProgressDetail = { _, _, _ -> },
        )

        assertTrue(limitedSlots.isEmpty())
        assertEquals(
            listOf(
                "AQ.Ab8RNTestKey12345" to "gemini-2.5-pro",
                "AQ.Ab8RNTestKey12345" to "gemini-3.8-flash",
            ),
            attemptedModels,
        )
        assertEquals(2, result.paragraphs.size)
    }
}
