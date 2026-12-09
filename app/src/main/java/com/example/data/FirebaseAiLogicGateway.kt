package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val FIREBASE_AI_TAG = "FirebaseAiLogicGateway"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_PAYLOAD_BYTES = 14 * 1024 * 1024

/**
 * Zero-API-Key Gemini gateway powered by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses `gemini-4-hydrogen` (ThinkingLevel.LOW) by default with automatic transient failover to
 * `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL).
 */
class FirebaseAiLogicGateway(
    private val context: Context? = null,
) {
    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.65f
                topP = 0.95f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryModel: GenerativeModel by lazy {
        createModel(modelName = PRIMARY_MODEL_ID, level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = FALLBACK_MODEL_ID, level = ThinkingLevel.MINIMAL)
    }

    fun isAvailable(): Boolean {
        val ctx = context ?: return false
        return runCatching {
            if (FirebaseApp.getApps(ctx).isEmpty()) {
                FirebaseApp.initializeApp(ctx) != null
            } else {
                true
            }
        }.getOrDefault(false)
    }

    suspend fun generateText(
        prompt: String,
        visualFrames: List<LongFormRecapEngine.VideoSceneFrame> = emptyList(),
        inlineAudioWavBytes: ByteArray? = null,
    ): String {
        val cleanedPrompt = prompt.trim()
        require(cleanedPrompt.isNotEmpty()) { "Prompt must not be empty" }

        val decodedFrames = mutableListOf<Pair<String, Bitmap>>()
        return try {
            var remainingBytes = MAX_INLINE_PAYLOAD_BYTES
            for (frame in visualFrames) {
                if (frame.jpegBytes.isEmpty()) continue
                if (frame.jpegBytes.size > remainingBytes) break
                val bmp = BitmapFactory.decodeByteArray(frame.jpegBytes, 0, frame.jpegBytes.size)
                if (bmp != null) {
                    decodedFrames += frame.timestampLabel to bmp
                    remainingBytes -= frame.jpegBytes.size
                }
            }

            val safeAudio = inlineAudioWavBytes?.takeIf {
                it.isNotEmpty() && it.size <= remainingBytes
            }

            val requestContent = content {
                text(cleanedPrompt)
                decodedFrames.forEach { (timestampLabel, bitmap) ->
                    text("[Scene Frame @ $timestampLabel]")
                    image(bitmap)
                }
                if (safeAudio != null) {
                    inlineData(safeAudio, "audio/wav")
                }
            }

            val responseText = runWithFallback { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(requestContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                    }
                }
                accumulated.toString().trim()
            }

            if (responseText.isBlank()) {
                throw IllegalStateException("Firebase AI returned an empty response")
            }
            responseText
        } catch (e: TimeoutCancellationException) {
            Log.e(FIREBASE_AI_TAG, "Firebase AI request timed out after fallback attempt", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(FIREBASE_AI_TAG, "Firebase AI request failed: ${e.message}", e)
            throw e
        } finally {
            decodedFrames.forEach { (_, bmp) ->
                runCatching {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(FIREBASE_AI_TAG, "Primary model $PRIMARY_MODEL_ID timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL_ID", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(FIREBASE_AI_TAG, "Primary model $PRIMARY_MODEL_ID hit transient error; falling back to $FALLBACK_MODEL_ID", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    companion object {
        const val PRIMARY_MODEL_ID = "gemini-4-hydrogen"
        const val FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )

        internal fun isTransientAiFailure(e: Exception): Boolean {
            if (e is RequestTimeoutException || e is QuotaExceededException) {
                return true
            }
            if (e is ServerException) {
                val message = e.message.orEmpty().lowercase()
                if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                    return false
                }
                return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                    TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
            }
            return false
        }
    }
}
