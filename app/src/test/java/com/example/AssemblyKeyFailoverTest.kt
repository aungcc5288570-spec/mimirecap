package com.example

import com.example.data.ApiKeyConfigState
import com.example.data.AssemblyKeySlot
import com.example.data.AssemblyKeySlotStatus
import com.example.data.LongFormRecapEngine
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AssemblyKeyFailoverTest {

    @Test
    fun isAssemblyKeyLimitOrAuthError_detectsHttpAndMessageLimits() {
        assertTrue(LongFormRecapEngine.isAssemblyKeyLimitOrAuthError(402, "Payment Required"))
        assertTrue(LongFormRecapEngine.isAssemblyKeyLimitOrAuthError(429, "Too Many Requests"))
        assertTrue(LongFormRecapEngine.isAssemblyKeyLimitOrAuthError(401, "Invalid API key"))
        assertTrue(LongFormRecapEngine.isAssemblyKeyLimitOrAuthError(403, "Forbidden"))
        assertTrue(
            LongFormRecapEngine.isAssemblyKeyLimitOrAuthError(
                null,
                "AssemblyAI error: Free tier credit balance exhausted",
            )
        )
        assertFalse(
            LongFormRecapEngine.isAssemblyKeyLimitOrAuthError(
                500,
                "Internal upstream gateway error",
            )
        )
    }

    @Test
    fun transcribeWithAssemblyAiFailover_autoSwitchesThroughExhaustedKeysToWorkingKey() {
        val dummyWav = File.createTempFile("assembly_failover_test", ".wav").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
            deleteOnExit()
        }

        val limitedSlots = mutableListOf<Int>()
        val attemptedAuthHeaders = mutableListOf<String>()

        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val auth = req.header("Authorization").orEmpty()
            val path = req.url.encodedPath
            if (path.endsWith("/upload")) {
                attemptedAuthHeaders += auth
            }

            when (auth) {
                "aai_key_1" -> {
                    // Key #1 fails immediately on /upload with 402 Payment Required
                    jsonResponse(req, 402, """{"error":"Account credit limit reached"}""")
                }
                "aai_key_2" -> {
                    // Key #2 succeeds upload, fails on /transcript with 429 rate limit
                    if (path.endsWith("/upload")) {
                        jsonResponse(req, 200, """{"upload_url":"https://cdn.assemblyai.com/audio/2"}""")
                    } else {
                        jsonResponse(req, 429, """{"error":"Rate limit exceeded for this key"}""")
                    }
                }
                "aai_key_3" -> {
                    // Key #3 fails during polling with JSON error mentioning free tier limit
                    when {
                        path.endsWith("/upload") ->
                            jsonResponse(req, 200, """{"upload_url":"https://cdn.assemblyai.com/audio/3"}""")
                        path.endsWith("/transcript") ->
                            jsonResponse(req, 200, """{"id":"tr_3"}""")
                        else ->
                            jsonResponse(req, 200, """{"id":"tr_3","status":"error","error":"Free tier max hours limit reached"}""")
                    }
                }
                "aai_key_4" -> {
                    // Key #4 succeeds cleanly end-to-end
                    when {
                        path.endsWith("/upload") ->
                            jsonResponse(req, 200, """{"upload_url":"https://cdn.assemblyai.com/audio/4"}""")
                        path.endsWith("/transcript") ->
                            jsonResponse(req, 200, """{"id":"tr_4"}""")
                        else ->
                            jsonResponse(req, 200, """{"id":"tr_4","status":"completed","text":"Verified Burmese recap source audio transcript"}""")
                    }
                }
                else -> jsonResponse(req, 200, """{"id":"unused","status":"completed","text":"unused"}""")
            }
        }

        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val candidates = listOf(
            0 to "aai_key_1",
            1 to "aai_key_2",
            2 to "aai_key_3",
            3 to "aai_key_4",
            4 to "aai_key_5",
            5 to "aai_key_6",
        )

        val transcript = LongFormRecapEngine.transcribeWithAssemblyAiFailover(
            wavFile = dummyWav,
            candidateKeys = candidates,
            httpClient = client,
            pollIntervalMs = 0L,
            onKeyLimitReached = { slotIdx, _ -> limitedSlots += slotIdx },
        )

        assertEquals("Verified Burmese recap source audio transcript", transcript)
        assertEquals(listOf(0, 1, 2), limitedSlots)
        assertEquals(listOf("aai_key_1", "aai_key_2", "aai_key_3", "aai_key_4"), attemptedAuthHeaders)
    }

    @Test
    fun apiKeyConfigState_tracksSixSlotsAndReadyCounts() {
        val slots = listOf(
            AssemblyKeySlot(0, "k1", "k1••1", AssemblyKeySlotStatus.LIMIT_REACHED),
            AssemblyKeySlot(1, "k2", "k2••2", AssemblyKeySlotStatus.ACTIVE),
            AssemblyKeySlot(2, "k3", "k3••3", AssemblyKeySlotStatus.READY),
            AssemblyKeySlot(3, "", "", AssemblyKeySlotStatus.EMPTY),
            AssemblyKeySlot(4, "k5", "k5••5", AssemblyKeySlotStatus.READY),
            AssemblyKeySlot(5, "", "", AssemblyKeySlotStatus.EMPTY),
        )
        val state = ApiKeyConfigState(
            assemblySlots = slots,
            activeAssemblySlotIndex = 1,
        )

        assertEquals(6, ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS)
        assertEquals(4, state.configuredAssemblySlotCount)
        assertEquals(3, state.readyAssemblySlotCount)
        assertTrue(state.hasAnyLimitedAssemblySlot)
    }

    @Test
    fun buildAssemblyAiTranscriptRequestBody_enablesLanguageDetectionByDefault() {
        val bodyWithDetect = LongFormRecapEngine.buildAssemblyAiTranscriptRequestBody(
            uploadUrl = "https://cdn.assemblyai.com/audio/demo.wav",
            enableLanguageDetection = true,
        )
        assertTrue(bodyWithDetect.contains("\"speech_models\":[\"universal-2\"]"))
        assertTrue(bodyWithDetect.contains("\"language_detection\":true"))
        assertTrue(bodyWithDetect.contains("\"audio_url\":\"https://cdn.assemblyai.com/audio/demo.wav\""))

        val bodyWithoutDetect = LongFormRecapEngine.buildAssemblyAiTranscriptRequestBody(
            uploadUrl = "https://cdn.assemblyai.com/audio/demo.wav",
            enableLanguageDetection = false,
        )
        assertFalse(bodyWithoutDetect.contains("language_detection"))
    }

    private fun jsonResponse(request: okhttp3.Request, code: Int, body: String): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "Error")
            .body(body.toResponseBody("application/json; charset=utf-8".toMediaType()))
            .build()
    }
}
