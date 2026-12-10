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

    @Test
    fun quotaSaver_cachesIdenticalPromptsAndSkips404ModelAfterFallback() = runTest {
        val networkCalls = mutableListOf<Pair<String, String>>()
        val err404 = GeminiRecapAiRepository.parseGeminiErrorResponseSafely(
            404,
            """{"error":{"code":404,"message":"models/gemini-2.5-pro is not found","status":"NOT_FOUND"}}""",
        )

        val repo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.PRO_2_5 },
            geminiFailoverCandidatesProvider = { listOf(0 to "AIzaSyQuotaSaverKey01") },
            quotaSaverEnabledProvider = { true },
            customTextGenerator = { _, modelId, prompt ->
                networkCalls += modelId to prompt
                if (modelId == "gemini-2.5-pro") throw err404
                "Recap: $prompt"
            },
        )

        val first = repo.generateRawText("Same prompt alpha")
        val secondCached = repo.generateRawText("Same prompt alpha")
        val thirdDistinct = repo.generateRawText("Different prompt beta")

        assertEquals("Recap: Same prompt alpha", first)
        assertEquals("Recap: Same prompt alpha", secondCached)
        assertEquals("Recap: Different prompt beta", thirdDistinct)
        // Call 1 tried pro (404) -> flash (hit). Call 2 hit cache (0 calls). Call 3 skipped pro and used flash directly.
        assertEquals(
            listOf(
                "gemini-2.5-pro" to "Same prompt alpha",
                "gemini-3.8-flash" to "Same prompt alpha",
                "gemini-3.8-flash" to "Different prompt beta",
            ),
            networkCalls,
        )
    }

    @Test
    fun quotaSaver_transientRpmRotatesKeysWithCooldownWithoutMarkingLimitReached() = runTest {
        val limitedSlots = mutableListOf<Int>()
        val attemptedKeys = mutableListOf<Pair<String, String>>()
        var fakeNowMs = 10_000L

        val repo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.FLASH_2_5 },
            geminiFailoverCandidatesProvider = {
                listOf(
                    0 to "AIzaSyBurstKeySlot01",
                    1 to "AIzaSyReadyKeySlot02",
                )
            },
            onGeminiSlotLimitReached = { slot -> limitedSlots += slot },
            quotaSaverEnabledProvider = { true },
            customTextGenerator = { apiKey, _, prompt ->
                attemptedKeys += apiKey to prompt
                if (apiKey == "AIzaSyBurstKeySlot01" && fakeNowMs < 65_000L) {
                    throw IllegalStateException("HTTP 429 RESOURCE_EXHAUSTED: Rate limit exceeded, retry in 15s")
                }
                "OK from $apiKey"
            },
        ).apply {
            nowMsProvider = { fakeNowMs }
        }

        // First prompt: Slot 0 hits transient RPM -> switches to Slot 1 WITHOUT marking Slot 0 limited
        val r1 = repo.generateRawText("Prompt one")
        assertEquals("OK from AIzaSyReadyKeySlot02", r1)
        assertTrue(limitedSlots.isEmpty())

        // Second distinct prompt 5s later: Slot 0 is in cooldown, so goes straight to Slot 1 (saves failed call)
        fakeNowMs = 15_000L
        val r2 = repo.generateRawText("Prompt two")
        assertEquals("OK from AIzaSyReadyKeySlot02", r2)
        assertEquals(
            listOf(
                "AIzaSyBurstKeySlot01" to "Prompt one",
                "AIzaSyReadyKeySlot02" to "Prompt one",
                "AIzaSyReadyKeySlot02" to "Prompt two",
            ),
            attemptedKeys,
        )

        // After cooldown expires (>60s), Slot 0 becomes eligible again
        fakeNowMs = 80_000L
        val r3 = repo.generateRawText("Prompt three")
        assertEquals("OK from AIzaSyBurstKeySlot01", r3)
    }

    @Test
    fun repository_503HighDemandFallsBackToHealthyGeminiModelAndRetriesPass() = runTest {
        val limitedSlots = mutableListOf<Int>()
        val attemptedCalls = mutableListOf<Pair<String, String>>()
        var fakeNowMs = 1_000L

        val repo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.FLASH_2_5 },
            geminiFailoverCandidatesProvider = { listOf(0 to "AIzaSySingleUserKey01") },
            onGeminiSlotLimitReached = { slot -> limitedSlots += slot },
            quotaSaverEnabledProvider = { true },
            customTextGenerator = { _, modelId, prompt ->
                attemptedCalls += modelId to prompt
                if (modelId == "gemini-3.8-flash") {
                    throw GeminiRecapAiRepository.parseGeminiErrorResponseSafely(
                        503,
                        """{"error":{"code":503,"message":"This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.","status":"UNAVAILABLE"}}""",
                    )
                }
                "မြန်မာ Recap အောင်မြင်စွာ ထွက်ရှိပါပြီ ($modelId)"
            },
        ).apply {
            nowMsProvider = { fakeNowMs }
        }

        // First call: gemini-3.8-flash returns 503 UNAVAILABLE -> automatically falls back to gemini-2.5-flash on the same single key!
        val first = repo.generateRawText("Movie recap prompt 1")
        assertEquals("မြန်မာ Recap အောင်မြင်စွာ ထွက်ရှိပါပြီ (gemini-2.5-flash)", first)
        assertTrue(limitedSlots.isEmpty())

        // Second call within 60s skips congested gemini-3.8-flash and goes straight to gemini-2.5-flash!
        fakeNowMs = 10_000L
        val second = repo.generateRawText("Movie recap prompt 2")
        assertEquals("မြန်မာ Recap အောင်မြင်စွာ ထွက်ရှိပါပြီ (gemini-2.5-flash)", second)

        assertEquals(
            listOf(
                "gemini-3.8-flash" to "Movie recap prompt 1",
                "gemini-2.5-flash" to "Movie recap prompt 1",
                "gemini-2.5-flash" to "Movie recap prompt 2",
            ),
            attemptedCalls,
        )

        // When all models return 503 on pass 1 and recover on pass 2, automatic pass retry succeeds
        var callsForSpikeTest = 0
        val spikeRepo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.FLASH_2_5 },
            geminiFailoverCandidatesProvider = { listOf(0 to "AIzaSySingleUserKey02") },
            onGeminiSlotLimitReached = { slot -> limitedSlots += slot },
            customTextGenerator = { _, modelId, _ ->
                callsForSpikeTest++
                if (callsForSpikeTest <= 5) {
                    throw IllegalStateException("HTTP 503 UNAVAILABLE: This model is currently experiencing high demand.")
                }
                "Recovered on pass 2 ($modelId)"
            },
        ).apply {
            allowPassRetryInTests = true
        }
        val recovered = spikeRepo.generateRawText("Spike prompt")
        assertTrue(recovered.startsWith("Recovered on pass 2"))
        assertTrue(limitedSlots.isEmpty())
    }

    @Test
    fun repository_routesZeroKeyRequestsToBuiltInAiAndPrioritizesUserKeysWhenPresent() = runTest {
        var userKeys: List<Pair<Int, String>> = emptyList()
        val firebaseCalls = mutableListOf<String>()
        val userKeyCalls = mutableListOf<String>()

        val repo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.FLASH_2_5 },
            geminiFailoverCandidatesProvider = { userKeys },
            customTextGenerator = { apiKey, _, prompt ->
                userKeyCalls += "$apiKey:$prompt"
                "UserKeyRecap: $prompt"
            },
            firebaseAiAvailableProvider = { true },
            firebaseAiTextGenerator = { prompt, _, _ ->
                firebaseCalls += prompt
                "ပထမစာပိုဒ် (Built-in AI No-Key)။\n\nဒုတိယစာပိုဒ် ဘာသာပြန်ပြီးစီးပါသည်။"
            },
        )

        // Zero-key recap & text generation both succeed via Built-in AI
        val zeroKeyRecap = repo.generateLongFormRecap(
            request = RecapRequest.TextInput(
                text = "A mysterious traveler discovers a hidden Burmese manuscript.",
                toolMode = DashboardTool.RECAP,
            ),
            onProgressDetail = { _, _, _ -> },
        )
        assertFalse(zeroKeyRecap.isDemoOutput)
        assertEquals(2, zeroKeyRecap.paragraphs.size)
        assertEquals(1, firebaseCalls.size)
        assertTrue(userKeyCalls.isEmpty())

        val zeroKeyText = repo.generateRawText("Zero key studio prompt")
        assertTrue(zeroKeyText.contains("Built-in AI No-Key"))
        assertEquals(2, firebaseCalls.size)

        // When user adds a Gemini API key, 7-Key Pool is prioritized over Built-in AI
        userKeys = listOf(0 to "AIzaSyPriorityUserKey01")
        val userKeyResult = repo.generateRawText("With user key prompt")
        assertEquals("UserKeyRecap: With user key prompt", userKeyResult)
        assertEquals(1, userKeyCalls.size)
        assertEquals(2, firebaseCalls.size)
    }

    @Test
    fun repository_shortCircuitsGeoLocationBlockedErrorImmediatelyWithoutPenalizingKeys() = runTest {
        val pool = (1..7).map { idx -> (idx - 1) to "AIzaSyGeoPoolKey0000$idx" }
        val limitedSlots = mutableListOf<Int>()
        val attemptedCalls = mutableListOf<Pair<String, String>>()
        var firebaseCalled = false

        val geoJson = """
            {
              "error": {
                "code": 400,
                "message": "User location is not supported for the API use.",
                "status": "FAILED_PRECONDITION"
              }
            }
        """.trimIndent()
        val parsedGeoError = GeminiRecapAiRepository.parseGeminiErrorResponseSafely(400, geoJson)

        assertTrue(GeminiRecapAiRepository.isGeoLocationBlockedError(parsedGeoError))
        assertFalse(GeminiRecapAiRepository.isModelNotFoundError(parsedGeoError))
        assertFalse(GeminiRecapAiRepository.isModelOverloadedOrUnavailableError(parsedGeoError))
        assertFalse(GeminiRecapAiRepository.isTransientRateLimitError(parsedGeoError))
        assertFalse(GeminiRecapAiRepository.isGeminiKeyLimitOrAuthError(parsedGeoError))

        val repo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.FLASH_2_5 },
            geminiFailoverCandidatesProvider = { pool },
            onGeminiSlotLimitReached = { slot -> limitedSlots += slot },
            customTextGenerator = { apiKey, modelId, _ ->
                attemptedCalls += apiKey to modelId
                throw parsedGeoError
            },
            firebaseAiAvailableProvider = { true },
            firebaseAiTextGenerator = { _, _, _ ->
                firebaseCalled = true
                "should not be called"
            },
        ).apply {
            allowPassRetryInTests = true
        }

        try {
            repo.generateLongFormRecap(
                request = RecapRequest.TextInput(
                    text = "A mysterious traveler discovers a hidden Burmese manuscript.",
                    toolMode = DashboardTool.RECAP,
                ),
                onProgressDetail = { _, _, _ -> },
            )
            fail("Expected geo-location error to short-circuit and throw")
        } catch (expected: Exception) {
            assertTrue(GeminiRecapAiRepository.isGeoLocationBlockedError(expected))
        }

        assertEquals(1, attemptedCalls.size)
        assertTrue(limitedSlots.isEmpty())
        assertFalse(firebaseCalled)
    }
}
