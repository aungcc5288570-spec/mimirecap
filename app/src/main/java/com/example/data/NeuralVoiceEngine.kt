package com.example.data

import com.example.model.BurmeseVoiceProfile
import com.example.model.ClonedVoiceEntry
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Pure-Kotlin + OkHttp engine for ultra-human Neural AI Voice synthesis and Voice Cloning.
 * Supports:
 * - Azure Speech Neural TTS (Burmese `my-MM-ThihaNeural` / `my-MM-NilarNeural` + Multilingual) returning native 24kHz 16-bit PCM WAV
 * - ElevenLabs (`eleven_flash_v2_5` / `eleven_multilingual_v2`) returning 24kHz signed 16-bit LE PCM + Instant Voice Clone
 * - Fish Audio TTS & Cloned Reference IDs returning WAV
 * - OpenAI `gpt-4o-mini-tts` with acting instructions returning 24kHz 16-bit LE PCM
 */
class NeuralVoiceEngine(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build(),
) {

    fun synthesizeToWavFileBlocking(
        text: String,
        outFile: File,
        config: NeuralVoiceConfig,
        profile: BurmeseVoiceProfile,
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        cacheDir: File? = null,
    ): File {
        val cleaned = text.trim()
        require(cleaned.isNotEmpty()) { "Text must not be empty" }
        require(config.engine != NeuralVoiceEngineType.DEVICE_TTS) { "Device TTS does not use cloud synthesis" }

        val activeVoiceId = resolveActiveVoiceId(config, profile)
        val modelId = resolveActiveModelId(config)
        val extraVariant = when (config.engine) {
            NeuralVoiceEngineType.GEMINI_TTS -> config.geminiActingStyle.trim()
            NeuralVoiceEngineType.OPENAI_TTS -> config.openAiActingStyle.trim()
            else -> ""
        }
        val cacheKey = computeCacheKey(
            engine = config.engine,
            voiceId = activeVoiceId,
            modelId = modelId,
            speechRate = speechRate,
            pitch = pitch,
            text = cleaned,
            extraVariant = extraVariant,
        )

        val cachedFile = cacheDir?.let { File(it, "nv_$cacheKey.wav") }
        if (cachedFile != null && cachedFile.exists() && cachedFile.length() > 44L) {
            outFile.parentFile?.mkdirs()
            cachedFile.copyTo(outFile, overwrite = true)
            return outFile
        }

        val synthBytes = when (config.engine) {
            NeuralVoiceEngineType.GEMINI_TTS -> synthesizeGeminiWavBytes(
                text = cleaned,
                apiKey = config.geminiApiKey.trim(),
                modelId = modelId,
                voiceName = activeVoiceId,
                actingStyle = config.geminiActingStyle,
            )
            NeuralVoiceEngineType.AZURE_NEURAL_MM -> synthesizeAzureWavBytes(
                text = cleaned,
                apiKey = config.azureKey.trim(),
                region = config.azureRegion.trim(),
                voiceName = activeVoiceId,
                speechRate = speechRate,
                pitch = pitch,
            )
            NeuralVoiceEngineType.ELEVENLABS -> synthesizeElevenLabsWavBytes(
                text = cleaned,
                apiKey = config.elevenLabsKey.trim(),
                voiceId = activeVoiceId,
                modelId = modelId,
            )
            NeuralVoiceEngineType.FISH_AUDIO -> synthesizeFishAudioWavBytes(
                text = cleaned,
                apiKey = config.fishAudioKey.trim(),
                referenceId = activeVoiceId,
            )
            NeuralVoiceEngineType.OPENAI_TTS -> synthesizeOpenAiWavBytes(
                text = cleaned,
                apiKey = config.openAiKey.trim(),
                voice = activeVoiceId,
                instructions = config.openAiActingStyle,
                speed = speechRate,
            )
            NeuralVoiceEngineType.DEVICE_TTS -> error("Unsupported")
        }

        outFile.parentFile?.mkdirs()
        outFile.writeBytes(synthBytes)

        if (cachedFile != null) {
            runCatching {
                cacheDir.mkdirs()
                outFile.copyTo(cachedFile, overwrite = true)
            }
        }
        return outFile
    }

    fun cloneVoiceWithElevenLabsBlocking(
        apiKey: String,
        voiceName: String,
        audioBytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): ClonedVoiceEntry {
        val cleanedKey = apiKey.trim()
        val cleanedName = voiceName.trim().ifBlank { "My Custom Voice" }
        require(cleanedKey.isNotEmpty()) { "ElevenLabs API key is required for voice cloning" }
        require(audioBytes.isNotEmpty()) { "Voice sample file is empty" }

        val safeMime = mimeType.ifBlank { "audio/mpeg" }
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("name", cleanedName)
            .addFormDataPart("description", "Mini Recap Studio instant voice clone")
            .addFormDataPart(
                "files",
                fileName.ifBlank { "voice_sample.mp3" },
                audioBytes.toRequestBody(safeMime.toMediaType()),
            )
            .build()

        val request = Request.Builder()
            .url(ELEVENLABS_VOICE_ADD_URL)
            .header("xi-api-key", cleanedKey)
            .post(requestBody)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(
                    "ElevenLabs clone failed (${response.code}): ${extractErrorMessage(bodyText)}"
                )
            }
            val voiceId = parseElevenLabsClonedVoiceId(bodyText)
                ?: throw IllegalStateException("ElevenLabs response missing voice_id")
            return ClonedVoiceEntry(
                voiceId = voiceId,
                name = cleanedName,
                provider = NeuralVoiceEngineType.ELEVENLABS,
            )
        }
    }

    private fun synthesizeGeminiWavBytes(
        text: String,
        apiKey: String,
        modelId: String,
        voiceName: String,
        actingStyle: String,
    ): ByteArray {
        require(apiKey.isNotEmpty()) { "Gemini API key required" }
        val safeModel = modelId.ifBlank { NeuralVoiceConfig().geminiTtsModel.modelId }
        val payload = buildGeminiTtsJsonPayload(
            text = text,
            voiceName = voiceName,
            actingStyle = actingStyle,
        )
        val url = "$GEMINI_API_BASE/$safeModel:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Gemini TTS error (${response.code}): ${extractErrorMessage(bodyText)}")
            }
            val (sampleRate, decodedAudio) = parseGeminiTtsAudioPayload(bodyText)
            require(decodedAudio.size >= 4) { "Gemini TTS returned empty audio stream" }
            return if (isValidPcmWavBytes(decodedAudio)) {
                decodedAudio
            } else {
                wrapRawPcmAsWavBytes(decodedAudio, sampleRate)
            }
        }
    }

    private fun synthesizeAzureWavBytes(
        text: String,
        apiKey: String,
        region: String,
        voiceName: String,
        speechRate: Float,
        pitch: Float,
    ): ByteArray {
        require(apiKey.isNotEmpty() && region.isNotEmpty()) { "Azure Speech Key & Region required" }
        val ssml = buildAzureSsml(
            text = text,
            voiceName = voiceName,
            speechRate = speechRate,
            pitch = pitch,
        )
        val endpoint = "https://$region.tts.speech.microsoft.com/cognitiveservices/v1"
        val request = Request.Builder()
            .url(endpoint)
            .header("Ocp-Apim-Subscription-Key", apiKey)
            .header("Content-Type", "application/ssml+xml; charset=utf-8")
            .header("X-Microsoft-OutputFormat", AZURE_PCM_WAV_FORMAT)
            .header("User-Agent", "MiniRecapStudio")
            .post(ssml.toRequestBody("application/ssml+xml; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                throw IllegalStateException("Azure TTS error (${response.code}): ${bytes.decodeToString().take(180)}")
            }
            require(isValidPcmWavBytes(bytes)) { "Azure TTS returned non-WAV audio payload" }
            return bytes
        }
    }

    private fun synthesizeElevenLabsWavBytes(
        text: String,
        apiKey: String,
        voiceId: String,
        modelId: String,
    ): ByteArray {
        require(apiKey.isNotEmpty()) { "ElevenLabs API key required" }
        val payload = buildElevenLabsJsonPayload(text = text, modelId = modelId)
        val url = "https://api.elevenlabs.io/v1/text-to-speech/$voiceId?output_format=pcm_24000"
        val request = Request.Builder()
            .url(url)
            .header("xi-api-key", apiKey)
            .header("Accept", "application/octet-stream")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                throw IllegalStateException("ElevenLabs error (${response.code}): ${extractErrorMessage(bytes.decodeToString())}")
            }
            require(bytes.size >= 4) { "ElevenLabs returned empty PCM stream" }
            return wrapRawPcmAsWavBytes(bytes, NEURAL_PCM_SAMPLE_RATE)
        }
    }

    private fun synthesizeFishAudioWavBytes(
        text: String,
        apiKey: String,
        referenceId: String,
    ): ByteArray {
        require(apiKey.isNotEmpty()) { "Fish Audio API key required" }
        val payload = buildFishAudioJsonPayload(text = text, referenceId = referenceId)
        val request = Request.Builder()
            .url(FISH_AUDIO_TTS_URL)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                throw IllegalStateException("Fish Audio error (${response.code}): ${extractErrorMessage(bytes.decodeToString())}")
            }
            if (isValidPcmWavBytes(bytes)) {
                return bytes
            }
            throw IllegalStateException("Fish Audio response was not valid 16-bit PCM WAV")
        }
    }

    private fun synthesizeOpenAiWavBytes(
        text: String,
        apiKey: String,
        voice: String,
        instructions: String,
        speed: Float,
    ): ByteArray {
        require(apiKey.isNotEmpty()) { "OpenAI API key required" }
        val payload = buildOpenAiTtsJsonPayload(
            text = text,
            voice = voice,
            styleInstructions = instructions,
            speed = speed,
        )
        val request = Request.Builder()
            .url(OPENAI_TTS_URL)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                throw IllegalStateException("OpenAI TTS error (${response.code}): ${extractErrorMessage(bytes.decodeToString())}")
            }
            require(bytes.size >= 4) { "OpenAI TTS returned empty PCM stream" }
            return wrapRawPcmAsWavBytes(bytes, NEURAL_PCM_SAMPLE_RATE)
        }
    }

    companion object {
        const val NEURAL_PCM_SAMPLE_RATE = 24_000
        const val AZURE_PCM_WAV_FORMAT = "riff-24khz-16bit-mono-pcm"
        const val GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
        const val ELEVENLABS_VOICE_ADD_URL = "https://api.elevenlabs.io/v1/voices/add"
        const val FISH_AUDIO_TTS_URL = "https://api.fish.audio/v1/tts"
        const val OPENAI_TTS_URL = "https://api.openai.com/v1/audio/speech"

        fun resolveActiveVoiceId(
            config: NeuralVoiceConfig,
            profile: BurmeseVoiceProfile,
        ): String = when (config.engine) {
            NeuralVoiceEngineType.DEVICE_TTS -> profile.name
            NeuralVoiceEngineType.GEMINI_TTS -> config.geminiVoiceName.ifBlank {
                if (profile == BurmeseVoiceProfile.NILA) {
                    NeuralVoiceConfig.DEFAULT_GEMINI_VOICE_FEMALE
                } else {
                    NeuralVoiceConfig.DEFAULT_GEMINI_VOICE
                }
            }
            NeuralVoiceEngineType.AZURE_NEURAL_MM -> config.azureVoiceName.ifBlank {
                if (profile == BurmeseVoiceProfile.NILA) {
                    NeuralVoiceConfig.DEFAULT_AZURE_VOICE_FEMALE
                } else {
                    NeuralVoiceConfig.DEFAULT_AZURE_VOICE_MALE
                }
            }
            NeuralVoiceEngineType.ELEVENLABS ->
                config.elevenLabsVoiceId.ifBlank { NeuralVoiceConfig.DEFAULT_ELEVENLABS_VOICE_ID }
            NeuralVoiceEngineType.FISH_AUDIO ->
                config.fishReferenceId.ifBlank { NeuralVoiceConfig.DEFAULT_FISH_VOICE_ID }
            NeuralVoiceEngineType.OPENAI_TTS ->
                config.openAiVoice.ifBlank { NeuralVoiceConfig.DEFAULT_OPENAI_VOICE }
        }

        fun resolveActiveModelId(config: NeuralVoiceConfig): String = when (config.engine) {
            NeuralVoiceEngineType.DEVICE_TTS -> "device"
            NeuralVoiceEngineType.GEMINI_TTS -> config.geminiTtsModel.modelId
            NeuralVoiceEngineType.AZURE_NEURAL_MM -> "azure-neural"
            NeuralVoiceEngineType.ELEVENLABS -> config.elevenLabsModel.modelId
            NeuralVoiceEngineType.FISH_AUDIO -> "fish-speech-1.5"
            NeuralVoiceEngineType.OPENAI_TTS -> "gpt-4o-mini-tts"
        }

        fun escapeXml(raw: String): String {
            return buildString(raw.length + 16) {
                raw.forEach { ch ->
                    when (ch) {
                        '&' -> append("&amp;")
                        '<' -> append("&lt;")
                        '>' -> append("&gt;")
                        '"' -> append("&quot;")
                        '\'' -> append("&apos;")
                        else -> append(ch)
                    }
                }
            }
        }

        fun formatSsmlRatePercent(rateMultiplier: Float): String {
            val pct = ((rateMultiplier.coerceIn(0.6f, 1.6f) - 1.0f) * 100f).roundToInt()
            return if (pct >= 0) "+$pct%" else "$pct%"
        }

        fun formatSsmlPitchPercent(pitchMultiplier: Float): String {
            val pct = ((pitchMultiplier.coerceIn(0.7f, 1.4f) - 1.0f) * 100f).roundToInt()
            return if (pct >= 0) "+$pct%" else "$pct%"
        }

        fun buildAzureSsml(
            text: String,
            voiceName: String,
            speechRate: Float = 1.0f,
            pitch: Float = 1.0f,
        ): String {
            val localeTag = when {
                voiceName.startsWith("my-MM", ignoreCase = true) -> "my-MM"
                voiceName.length >= 5 && voiceName[2] == '-' -> voiceName.substring(0, 5)
                else -> "en-US"
            }
            val rateStr = formatSsmlRatePercent(speechRate)
            val pitchStr = formatSsmlPitchPercent(pitch)
            val escapedText = escapeXml(text.trim())
            return """
                |<speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="$localeTag">
                |  <voice name="$voiceName">
                |    <prosody rate="$rateStr" pitch="$pitchStr">$escapedText</prosody>
                |  </voice>
                |</speak>
            """.trimMargin()
        }

        fun escapeJsonString(raw: String): String {
            return buildString(raw.length + 16) {
                raw.forEach { ch ->
                    when (ch) {
                        '\\' -> append("\\\\")
                        '"' -> append("\\\"")
                        '\n' -> append("\\n")
                        '\r' -> append("\\r")
                        '\t' -> append("\\t")
                        else -> {
                            if (ch.code < 0x20) {
                                append(String.format(Locale.US, "\\u%04x", ch.code))
                            } else {
                                append(ch)
                            }
                        }
                    }
                }
            }
        }

        fun buildElevenLabsJsonPayload(
            text: String,
            modelId: String,
            stability: Float = 0.45f,
            similarityBoost: Float = 0.80f,
        ): String {
            val safeText = escapeJsonString(text.trim())
            val safeModel = escapeJsonString(modelId.trim())
            val st = String.format(Locale.US, "%.2f", stability.coerceIn(0f, 1f))
            val sim = String.format(Locale.US, "%.2f", similarityBoost.coerceIn(0f, 1f))
            return """{"text":"$safeText","model_id":"$safeModel","voice_settings":{"stability":$st,"similarity_boost":$sim,"use_speaker_boost":true}}"""
        }

        fun buildFishAudioJsonPayload(
            text: String,
            referenceId: String,
        ): String {
            val safeText = escapeJsonString(text.trim())
            val safeRef = escapeJsonString(referenceId.trim())
            return if (safeRef.isNotEmpty()) {
                """{"text":"$safeText","reference_id":"$safeRef","format":"wav","normalize":true}"""
            } else {
                """{"text":"$safeText","format":"wav","normalize":true}"""
            }
        }

        fun buildOpenAiTtsJsonPayload(
            text: String,
            voice: String,
            styleInstructions: String,
            speed: Float = 1.0f,
        ): String {
            val safeText = escapeJsonString(text.trim())
            val safeVoice = escapeJsonString(voice.trim())
            val safeInstr = escapeJsonString(styleInstructions.trim())
            val safeSpeed = String.format(Locale.US, "%.2f", speed.coerceIn(0.6f, 1.6f))
            return """{"model":"gpt-4o-mini-tts","input":"$safeText","voice":"$safeVoice","instructions":"$safeInstr","response_format":"pcm","speed":$safeSpeed}"""
        }

        fun buildGeminiTtsJsonPayload(
            text: String,
            voiceName: String,
            actingStyle: String = "",
        ): String {
            val cleanedText = text.trim()
            val cleanedStyle = actingStyle.trim()
            val composedPrompt = if (cleanedStyle.isNotEmpty()) {
                "$cleanedStyle: $cleanedText"
            } else {
                cleanedText
            }
            val safePrompt = escapeJsonString(composedPrompt)
            val safeVoice = escapeJsonString(voiceName.trim().ifEmpty { NeuralVoiceConfig.DEFAULT_GEMINI_VOICE })
            return """{"contents":[{"parts":[{"text":"$safePrompt"}]}],"generationConfig":{"responseModalities":["AUDIO"],"speechConfig":{"voiceConfig":{"prebuiltVoiceConfig":{"voiceName":"$safeVoice"}}}}}"""
        }

        fun parseGeminiTtsAudioPayload(jsonBody: String): Pair<Int, ByteArray> {
            val mimeMatch = Regex(""""mimeType"\s*:\s*"([^"]+)"""").find(jsonBody)?.groupValues?.getOrNull(1).orEmpty()
            val rateMatch = Regex("""rate=(\d+)""").find(mimeMatch)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val sampleRate = rateMatch?.takeIf { it in 8_000..96_000 } ?: NEURAL_PCM_SAMPLE_RATE

            val dataB64 = Regex(""""data"\s*:\s*"([A-Za-z0-9+/=_\-\s]+)"""")
                .find(jsonBody)
                ?.groupValues
                ?.getOrNull(1)
                ?.filterNot { it.isWhitespace() }
                .orEmpty()

            require(dataB64.isNotEmpty()) {
                val errHint = extractErrorMessage(jsonBody)
                "Gemini TTS returned no inline audio data ($errHint)"
            }
            return sampleRate to decodeBase64PureKotlin(dataB64)
        }

        fun decodeBase64PureKotlin(encoded: String): ByteArray {
            val clean = encoded.trim()
                .replace('-', '+')
                .replace('_', '/')
                .filterNot { it.isWhitespace() }
            if (clean.isEmpty()) return ByteArray(0)

            val out = java.io.ByteArrayOutputStream((clean.length * 3) / 4)
            var buffer = 0
            var bitsCollected = 0
            for (ch in clean) {
                if (ch == '=') break
                val value = when (ch) {
                    in 'A'..'Z' -> ch.code - 'A'.code
                    in 'a'..'z' -> ch.code - 'a'.code + 26
                    in '0'..'9' -> ch.code - '0'.code + 52
                    '+' -> 62
                    '/' -> 63
                    else -> continue
                }
                buffer = (buffer shl 6) or value
                bitsCollected += 6
                if (bitsCollected >= 8) {
                    bitsCollected -= 8
                    out.write((buffer ushr bitsCollected) and 0xFF)
                }
            }
            return out.toByteArray()
        }

        fun parseElevenLabsClonedVoiceId(jsonBody: String): String? {
            val regex = Regex(""""voice_id"\s*:\s*"([^"]+)"""")
            return regex.find(jsonBody)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
        }

        fun extractErrorMessage(bodyText: String): String {
            val msgRegex = Regex(""""message"\s*:\s*"([^"]+)"""")
            return msgRegex.find(bodyText)?.groupValues?.getOrNull(1)
                ?: bodyText.replace('\n', ' ').trim().take(160).ifEmpty { "Unknown network error" }
        }

        fun isValidPcmWavBytes(bytes: ByteArray): Boolean {
            if (bytes.size <= 44) return false
            val riff = String(bytes, 0, 4, Charsets.US_ASCII)
            val wave = String(bytes, 8, 4, Charsets.US_ASCII)
            return riff == "RIFF" && wave == "WAVE"
        }

        fun wrapRawPcmAsWavBytes(
            rawPcmLeBytes: ByteArray,
            sampleRate: Int = NEURAL_PCM_SAMPLE_RATE,
        ): ByteArray {
            val dataBytes = rawPcmLeBytes.size
            val totalSize = 36 + dataBytes
            val out = ByteArray(44 + dataBytes)
            // RIFF header
            "RIFF".toByteArray(Charsets.US_ASCII).copyInto(out, 0)
            writeLeInt(out, 4, totalSize)
            "WAVE".toByteArray(Charsets.US_ASCII).copyInto(out, 8)
            "fmt ".toByteArray(Charsets.US_ASCII).copyInto(out, 12)
            writeLeInt(out, 16, 16) // PCM chunk size
            writeLeShort(out, 20, 1) // AudioFormat = 1 (PCM)
            writeLeShort(out, 22, 1) // Mono
            writeLeInt(out, 24, sampleRate)
            writeLeInt(out, 28, sampleRate * 2)
            writeLeShort(out, 32, 2) // BlockAlign
            writeLeShort(out, 34, 16) // BitsPerSample
            "data".toByteArray(Charsets.US_ASCII).copyInto(out, 36)
            writeLeInt(out, 40, dataBytes)
            rawPcmLeBytes.copyInto(out, 44)
            return out
        }

        private fun writeLeInt(dest: ByteArray, offset: Int, value: Int) {
            dest[offset] = (value and 0xFF).toByte()
            dest[offset + 1] = ((value ushr 8) and 0xFF).toByte()
            dest[offset + 2] = ((value ushr 16) and 0xFF).toByte()
            dest[offset + 3] = ((value ushr 24) and 0xFF).toByte()
        }

        private fun writeLeShort(dest: ByteArray, offset: Int, value: Int) {
            dest[offset] = (value and 0xFF).toByte()
            dest[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        }

        fun computeCacheKey(
            engine: NeuralVoiceEngineType,
            voiceId: String,
            modelId: String,
            speechRate: Float,
            pitch: Float,
            text: String,
            extraVariant: String = "",
        ): String {
            val raw = "${engine.name}|$voiceId|$modelId|${formatSsmlRatePercent(speechRate)}|${formatSsmlPitchPercent(pitch)}|$extraVariant|$text"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }
    }
}
