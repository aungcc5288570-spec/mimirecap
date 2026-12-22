package com.example.data

import com.example.model.EmotionRealityPreset
import com.example.model.NeuralVoiceConfig
import com.example.model.SceneEmotion
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class EmotionProsodyTuning(
    val emotion: SceneEmotion,
    val rateMultiplier: Float,
    val pitchMultiplier: Float,
    val pauseMsAfter: Int,
    val actingDirectiveEn: String,
)

/**
 * Pure-JVM & zero-external-dependency engine for **Feature #11: AI Voice Emotion & Breathing Reality**.
 *
 * 1. Analyses Burmese & English script cues + punctuation to detect per-segment [SceneEmotion].
 * 2. Computes expressive rate, pitch, pause, and LLM/Neural TTS acting style directives.
 * 3. Injects organic, non-clipping human breath-intake transients (~160-210ms, filtered pink resonance
 *    around -34 dBFS) at natural phrase gaps so long AI narration sounds like a real human narrator.
 */
object VoiceRealityEngine {

    private val suspenseKeywords = listOf(
        "ကြောက်", "လန့်", "ထိတ်လန့်", "တိတ်တဆိတ်", "မှောင်", "လျှို့ဝှက်", "သံသယ", "နောက်ကွယ်",
        "အန္တရာယ်", "သတိ", "ဘာဖြစ်မလဲ", "မသိဘဲ", "dark", "shadow", "secret", "fear", "whisper",
        "danger", "suddenly", "silent", "creepy", "haunted",
    )

    private val actionKeywords = listOf(
        "တိုက်", "ပြေး", "ပစ်", "ပေါက်ကွဲ", "ခုန်", "မြန်မြန်", "အပြင်းအထန်", "လိုက်", "ဖမ်း",
        "ထိုး", "ကန်", "ဓား", "သေနတ်", "fight", "run", "chase", "explode", "attack", "fast",
        "battle", "strike", "escape", "crash", "boom",
    )

    private val twistKeywords = listOf(
        "တကယ်တော့", "မထင်မှတ်", "အံ့ဩ", "နောက်ဆုံးတော့", "လှည့်ကွက်", "ဖုံးကွယ်", "အမှန်တရား",
        "ဖြစ်နေခဲ့", "မဟုတ်ဘဲ", "twist", "actually", "truth", "reveal", "shocking", "betray",
        "unexpected", "turns out",
    )

    private val sadKeywords = listOf(
        "ငို", "ဝမ်းနည်း", "ကြေကွဲ", "သေဆုံး", "ဆုံးရှုံး", "ခွဲခွာ", "နာကျင်", "သနား", "မျက်ရည်",
        "စိတ်မကောင်း", "sad", "cry", "tears", "died", "loss", "heartbreak", "pain", "goodbye",
        "sorry", "grief",
    )

    private val romanceCalmKeywords = listOf(
        "ချစ်", "နွေးထွေး", "ပျော်ရွှင်", "အိပ်မက်", "ညင်သာ", "ငြိမ်းချမ်း", "ပြုံး", "သတိရ",
        "love", "warm", "smile", "dream", "gentle", "peace", "happy", "together", "heart",
    )

    fun detectSceneEmotion(
        text: String,
        preset: EmotionRealityPreset = EmotionRealityPreset.AUTO_SCENE_AWARE,
    ): SceneEmotion {
        when (preset) {
            EmotionRealityPreset.SUSPENSE_THRILLER -> return SceneEmotion.SUSPENSE
            EmotionRealityPreset.HEARTFELT_DRAMA -> return SceneEmotion.SAD
            EmotionRealityPreset.HYPE_ACTION -> return SceneEmotion.ACTION
            EmotionRealityPreset.AUTO_SCENE_AWARE -> Unit
        }

        val cleaned = text.trim()
        if (cleaned.isEmpty()) return SceneEmotion.NARRATION
        val lower = cleaned.lowercase(Locale.US)

        var twistScore = 0
        var suspenseScore = 0
        var actionScore = 0
        var sadScore = 0
        var calmScore = 0

        twistKeywords.forEach { if (lower.contains(it)) twistScore += 3 }
        suspenseKeywords.forEach { if (lower.contains(it)) suspenseScore += 2 }
        actionKeywords.forEach { if (lower.contains(it)) actionScore += 2 }
        sadKeywords.forEach { if (lower.contains(it)) sadScore += 2 }
        romanceCalmKeywords.forEach { if (lower.contains(it)) calmScore += 2 }

        if (cleaned.contains("?!") || cleaned.contains("!?") || cleaned.contains("!!")) {
            twistScore += 2
            actionScore += 1
        } else if (cleaned.contains("!")) {
            actionScore += 1
        }
        if (cleaned.contains("...") || cleaned.contains("…")) {
            suspenseScore += 2
            sadScore += 1
        }
        if (cleaned.contains("?") || cleaned.contains("လား")) {
            suspenseScore += 1
        }

        val bestScore = maxOf(twistScore, suspenseScore, actionScore, sadScore, calmScore)
        if (bestScore <= 0) return SceneEmotion.NARRATION

        return when (bestScore) {
            twistScore -> SceneEmotion.PLOT_TWIST
            actionScore -> SceneEmotion.ACTION
            suspenseScore -> SceneEmotion.SUSPENSE
            sadScore -> SceneEmotion.SAD
            else -> SceneEmotion.ROMANCE_CALM
        }
    }

    fun computeProsodyTuning(
        emotion: SceneEmotion,
        expressiveness: Float,
    ): EmotionProsodyTuning {
        val factor = expressiveness.coerceIn(0f, 1f)
        val rateMult = 1.0f + (emotion.rateMult - 1.0f) * factor
        val pitchMult = 1.0f + (emotion.pitchMult - 1.0f) * factor
        val pauseMs = (emotion.pauseMsAfter * (0.45f + factor * 0.55f)).roundToInt().coerceIn(50, 320)
        return EmotionProsodyTuning(
            emotion = emotion,
            rateMultiplier = rateMult.coerceIn(0.84f, 1.18f),
            pitchMultiplier = pitchMult.coerceIn(0.88f, 1.14f),
            pauseMsAfter = pauseMs,
            actingDirectiveEn = emotion.actingCueEn,
        )
    }

    fun buildExpressiveActingStyle(
        baseStyle: String,
        emotion: SceneEmotion,
        config: NeuralVoiceConfig,
    ): String {
        val cleanedBase = baseStyle.trim()
        if (!config.voiceRealityEnabled) return cleanedBase
        val exprPct = (config.emotionExpressiveness.coerceIn(0f, 1f) * 100f).roundToInt()
        val breathNote = if (config.breathingRealism >= 0.25f) {
            "Articulate every word with crisp studio clarity and clean consonants. Include subtle, natural human breath pauses between phrases."
        } else {
            "Articulate every word with crisp studio clarity, clean consonants, and natural pacing."
        }
        val directive = "${emotion.actingCueEn} Expressiveness: ${exprPct}%. $breathNote"
        return if (cleanedBase.isBlank()) {
            directive
        } else {
            "$cleanedBase $directive"
        }
    }

    /**
     * Synthesizes a subtle, organic human breath-intake sample buffer (zero-mean, Hann-windowed,
     * bandpass-warmed pink-noise + soft chest breath resonance) at `-34 dBFS` peak so listeners
     * perceive natural human breathing without distracting hiss or digital clicks.
     */
    fun synthesizeOrganicBreathSamples(
        sampleRate: Int,
        durationMs: Int,
        strength: Float,
        seed: Int = 17,
    ): ShortArray {
        val clStrength = strength.coerceIn(0f, 1f)
        if (clStrength < 0.04f || durationMs < 40 || sampleRate < 8_000) return ShortArray(0)
        val count = ((sampleRate * durationMs.coerceIn(60, 260)) / 1000).coerceAtLeast(64)
        val out = ShortArray(count)

        // Peak amplitude tuned softly between ~-42 dBFS and ~-34 dBFS so breaths feel organic without hiss
        val targetPeak = 140.0 + clStrength * 360.0
        var prng = 0x5EED1234L xor seed.toLong()
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0
        var hpPrevX = 0.0
        var hpPrevY = 0.0
        var lpState = 0.0
        val lpAlpha = (2.0 * PI * 2_600.0) / (2.0 * PI * 2_600.0 + sampleRate)

        val raw = DoubleArray(count)
        var maxAbs = 1e-6

        for (i in 0 until count) {
            prng = prng * 6364136223846793005L + 1442695040888963407L
            val white = (((prng ushr 33).toDouble() / Int.MAX_VALUE.toDouble()) * 2.0 - 1.0)
            // Soft pink spectral tilt
            b0 = 0.997 * b0 + white * 0.029
            b1 = 0.985 * b1 + white * 0.032
            b2 = 0.950 * b2 + white * 0.048
            val pink = (b0 + b1 + b2 + white * 0.05)

            // Gentle high-pass (~220Hz) to remove sub-rumble thump
            val hp = 0.94 * (hpPrevY + pink - hpPrevX)
            hpPrevX = pink
            hpPrevY = hp

            // Smooth low-pass (~2.6kHz) to eliminate sibilant air hiss
            lpState += lpAlpha * (hp - lpState)

            val phase = i.toDouble() / (count - 1).coerceAtLeast(1)
            // Skewed asymmetric breath contour: quick soft onset, smooth fade before word start
            val hann = 0.5 * (1.0 - cos(2.0 * PI * phase))
            val airResonance = 1.0 + 0.12 * sin(2.0 * PI * 420.0 * (i.toDouble() / sampleRate))
            val shaped = lpState * hann * airResonance
            raw[i] = shaped
            val a = abs(shaped)
            if (a > maxAbs) maxAbs = a
        }

        val scale = targetPeak / maxAbs
        for (i in 0 until count) {
            out[i] = (raw[i] * scale).roundToInt().coerceIn(-900, 900).toShort()
        }
        return out
    }

    /**
     * Applies Scene-Emotion dynamic micro-contouring and weaves subtle organic human breath
     * intakes into natural phrase gaps / leading intake without disturbing audible speech PCM.
     */
    fun applyBreathingAndEmotionRealityMono(
        samples: ShortArray,
        sampleRate: Int,
        emotion: SceneEmotion,
        breathingRealism: Float,
        expressiveness: Float,
    ): ShortArray {
        if (samples.size < 640 || sampleRate < 8_000) return samples
        val breathAmt = breathingRealism.coerceIn(0f, 1f)
        val exprAmt = expressiveness.coerceIn(0f, 1f)
        if (breathAmt < 0.04f && exprAmt < 0.04f) return samples

        val copy = samples.copyOf()

        // 1) Inject natural breath intake into silent/quiet valley frames (>= 150ms low energy)
        if (breathAmt >= 0.08f) {
            val frameLen = (sampleRate / 50).coerceAtLeast(160) // 20ms analysis window
            val minGapFrames = 8 // >= 160ms quiet span
            val quietThreshold = 260.0
            var runStartFrame = -1
            var breathInjectedCount = 0
            val totalFrames = copy.size / frameLen

            for (f in 0..totalFrames) {
                val startIdx = f * frameLen
                val endIdx = minOf(copy.size, startIdx + frameLen)
                var sumSq = 0.0
                if (startIdx < endIdx) {
                    for (k in startIdx until endIdx) {
                        val v = copy[k].toDouble()
                        sumSq += v * v
                    }
                }
                val rms = if (startIdx < endIdx) sqrt(sumSq / (endIdx - startIdx)) else Double.MAX_VALUE
                val isQuiet = f < totalFrames && rms < quietThreshold

                if (isQuiet) {
                    if (runStartFrame < 0) runStartFrame = f
                } else {
                    if (runStartFrame >= 0) {
                        val runFrames = f - runStartFrame
                        // Avoid overwriting trailing tail; focus on inter-clause gaps followed by speech
                        if (runFrames >= minGapFrames && f < totalFrames && breathInjectedCount < 6) {
                            val breathMs = ((135 + breathAmt * 65f).roundToInt()).coerceIn(110, 210)
                            val breathBuf = synthesizeOrganicBreathSamples(
                                sampleRate = sampleRate,
                                durationMs = breathMs,
                                strength = breathAmt,
                                seed = breathInjectedCount * 31 + runStartFrame,
                            )
                            val gapStartSample = runStartFrame * frameLen
                            val gapEndSample = f * frameLen
                            val insertAt = (gapEndSample - breathBuf.size - (sampleRate / 45))
                                .coerceAtLeast(gapStartSample + (sampleRate / 100))
                            if (insertAt + breathBuf.size <= gapEndSample && insertAt >= 0) {
                                for (k in breathBuf.indices) {
                                    val mixed = copy[insertAt + k].toInt() + breathBuf[k].toInt()
                                    copy[insertAt + k] = mixed.coerceIn(-32767, 32767).toShort()
                                }
                                breathInjectedCount++
                            }
                        }
                        runStartFrame = -1
                    }
                }
            }
        }

        // 2) Subtle emotion micro-dynamics shaping (fade warmth / dramatic impact curve)
        if (exprAmt >= 0.1f) {
            val fadeInLen = minOf(copy.size / 16, (sampleRate * 0.035f).roundToInt())
            for (i in 0 until fadeInLen) {
                val w = i.toFloat() / fadeInLen.coerceAtLeast(1)
                copy[i] = (copy[i] * (0.65f + 0.35f * w)).roundToInt().toShort()
            }
            if (emotion == SceneEmotion.SAD || emotion == SceneEmotion.ROMANCE_CALM) {
                // Soft emotional tail taper (~90ms)
                val tailLen = minOf(copy.size / 8, ((sampleRate * (0.06f + 0.06f * exprAmt)).roundToInt()))
                val startTail = (copy.size - tailLen).coerceAtLeast(0)
                for (i in startTail until copy.size) {
                    val rem = (copy.size - i).toFloat() / tailLen.coerceAtLeast(1)
                    val mult = (0.35f + 0.65f * sqrt(rem.coerceIn(0f, 1f)))
                    copy[i] = (copy[i] * mult).roundToInt().toShort()
                }
            }
        }

        // 3) Prepend a brief gentle intake breath before the very first spoken word when requested
        if (breathAmt >= 0.35f) {
            val leadBreath = synthesizeOrganicBreathSamples(
                sampleRate = sampleRate,
                durationMs = (120 + (breathAmt * 55f).roundToInt()).coerceIn(110, 180),
                strength = breathAmt * 0.85f,
                seed = emotion.ordinal + 91,
            )
            val preGapSamples = (sampleRate * 22) / 1000
            if (leadBreath.isNotEmpty()) {
                val merged = ShortArray(leadBreath.size + preGapSamples + copy.size)
                leadBreath.copyInto(merged, destinationOffset = 0)
                copy.copyInto(merged, destinationOffset = leadBreath.size + preGapSamples)
                return merged
            }
        }

        return copy
    }
}
