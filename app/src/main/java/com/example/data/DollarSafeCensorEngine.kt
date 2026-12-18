package com.example.data

import com.example.model.DollarSafeCueHit
import com.example.model.DollarSafeReport
import com.example.model.SrtCue
import java.io.File
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * YouTube Dollar-Safe Censorship Engine (#12):
 * Scans Burmese & English recap scripts / SRT cues for monetization-risk triggers
 * (graphic violence, blood/gore, profanity), masks subtitles (`***`), and generates
 * broadcast 1000 Hz smooth-envelope PCM beep tones to scrub flagged speech windows.
 */
object DollarSafeCensorEngine {

    private data class SensitiveRule(
        val regex: Regex,
        val maskLength: Int = 3,
    )

    private val burmeseTriggers = listOf(
        "သတ်ပစ်",
        "သတ်ဖြတ်",
        "လည်ပင်းလှီး",
        "ခေါင်းဖြတ်",
        "သွေးထွက်",
        "သွေးသံတရဲရဲ",
        "မုဒိမ်း",
        "နှိပ်စက်",
        "လိင်ဆက်ဆံ",
        "ကိုယ့်ကိုယ်ကိုယ်သတ်သေ",
        "ကိုယ်သတ်သေ",
        "ဆဲဆို",
        "ခွေးသား",
        "ဖာသည်",
        "လီး",
        "စောက်",
    )

    private val englishTriggers = listOf(
        "fuck",
        "fucking",
        "motherfucker",
        "shit",
        "bitch",
        "bastard",
        "asshole",
        "dick",
        "kill",
        "killed",
        "killing",
        "murder",
        "murdered",
        "blood",
        "bloody",
        "gore",
        "torture",
        "rape",
        "suicide",
        "slaughter",
        "decapitate",
        "dismember",
    )

    private val rules: List<SensitiveRule> = buildList {
        burmeseTriggers.forEach { term ->
            add(SensitiveRule(Regex(Regex.escape(term))))
        }
        englishTriggers.forEach { term ->
            add(SensitiveRule(Regex("""\b${Regex.escape(term)}\b""", RegexOption.IGNORE_CASE)))
        }
    }

    fun findMatches(text: String): List<Pair<IntRange, String>> {
        if (text.isBlank()) return emptyList()
        val found = mutableListOf<Pair<IntRange, String>>()
        for (rule in rules) {
            rule.regex.findAll(text).forEach { match ->
                if (!match.range.isEmpty()) {
                    found += match.range to match.value
                }
            }
        }
        if (found.isEmpty()) return emptyList()
        val sorted = found.sortedBy { it.first.first }
        val merged = mutableListOf<Pair<IntRange, String>>()
        for (item in sorted) {
            val last = merged.lastOrNull()
            if (last != null && item.first.first <= last.first.last) {
                if (item.first.last > last.first.last) {
                    val combinedRange = last.first.first..item.first.last
                    merged[merged.lastIndex] = combinedRange to text.substring(combinedRange)
                }
            } else {
                merged += item
            }
        }
        return merged
    }

    fun maskSensitiveText(text: String): String {
        val matches = findMatches(text)
        if (matches.isEmpty()) return text
        val sb = StringBuilder(text.length)
        var cursor = 0
        for ((range, raw) in matches) {
            if (range.first > cursor) {
                sb.append(text, cursor, range.first)
            }
            val firstAscii = raw.firstOrNull()?.takeIf { it.code in 0x41..0x7A }
            if (firstAscii != null && raw.length >= 3) {
                sb.append(firstAscii).append("***")
            } else {
                sb.append("***")
            }
            cursor = (range.last + 1).coerceAtMost(text.length)
        }
        if (cursor < text.length) {
            sb.append(text, cursor, text.length)
        }
        return sb.toString()
    }

    fun findNormalizedMatchRanges(text: String): List<Pair<Float, Float>> {
        val matches = findMatches(text)
        if (matches.isEmpty() || text.isEmpty()) return emptyList()
        val len = text.length.coerceAtLeast(1).toFloat()
        return matches.map { (range, _) ->
            val startFrac = (range.first / len).coerceIn(0f, 0.94f)
            val rawEnd = ((range.last + 1) / len).coerceIn(startFrac + 0.04f, 1.0f)
            startFrac to rawEnd
        }
    }

    fun scanScriptAndCues(
        script: String,
        cues: List<SrtCue>,
    ): DollarSafeReport {
        val termSet = linkedSetOf<String>()
        var hitCount = 0
        val scriptMatches = findMatches(script)
        scriptMatches.forEach { (_, word) ->
            hitCount++
            termSet += word
        }

        val cueHits = cues.mapNotNull { cue ->
            val cueMatches = findMatches(cue.text)
            if (cueMatches.isEmpty()) {
                null
            } else {
                cueMatches.forEach { (_, w) -> termSet += w }
                if (scriptMatches.isEmpty()) {
                    hitCount += cueMatches.size
                }
                val normRanges = findNormalizedMatchRanges(cue.text)
                DollarSafeCueHit(
                    cueIndex = cue.index,
                    startMs = cue.startMs,
                    endMs = cue.endMs,
                    matchedTerms = cueMatches.map { it.second }.distinct(),
                    normalizedMatchRanges = normRanges,
                )
            }
        }

        return DollarSafeReport(
            scannedTextLength = script.length,
            totalHitCount = maxOf(hitCount, cueHits.size),
            flaggedTerms = termSet.toList(),
            cueHits = cueHits,
            censoredScriptPreview = maskSensitiveText(script),
        )
    }

    /**
     * Generates a smooth-tapered 1000 Hz broadcast TV censor tone with 15 ms cosine fade edges.
     */
    fun synthesizeCleanBeepSamples(
        durationMs: Int,
        sampleRate: Int,
        freqHz: Float = 1000f,
        peakAmplitude: Int = 11_000,
    ): ShortArray {
        val totalSamples = ((durationMs.coerceIn(120, 2_000) * sampleRate.toLong()) / 1000L)
            .toInt()
            .coerceAtLeast(1)
        val fadeSamples = ((15L * sampleRate) / 1000L).toInt().coerceIn(1, totalSamples / 3)
        val out = ShortArray(totalSamples)
        val omega = 2.0 * PI * freqHz.toDouble() / sampleRate.toDouble()
        for (i in 0 until totalSamples) {
            val fadeIn = if (i < fadeSamples) i.toFloat() / fadeSamples else 1f
            val fadeOut = if (i >= totalSamples - fadeSamples) {
                (totalSamples - 1 - i).toFloat() / fadeSamples
            } else {
                1f
            }
            val env = minOf(fadeIn, fadeOut).coerceIn(0f, 1f)
            val s = sin(omega * i) * peakAmplitude.toDouble() * env.toDouble()
            out[i] = s.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Replaces speech inside [rangesMs] on [samplesMono] with attenuated (8%) background + clean 1 kHz Beep.
     */
    fun overlayBeepAtRangesMono(
        samplesMono: ShortArray,
        sampleRate: Int,
        rangesMs: List<Pair<Long, Long>>,
    ): ShortArray {
        if (samplesMono.isEmpty() || rangesMs.isEmpty() || sampleRate <= 0) return samplesMono
        val out = samplesMono.copyOf()
        for ((rawStartMs, rawEndMs) in rangesMs) {
            val startIdx = ((rawStartMs.coerceAtLeast(0L) * sampleRate) / 1000L)
                .toInt()
                .coerceIn(0, out.lastIndex)
            val minBeepSamples = (sampleRate * 320L / 1000L).toInt()
            val endIdx = maxOf(
                startIdx + minBeepSamples,
                ((rawEndMs.coerceAtLeast(rawStartMs + 280L) * sampleRate) / 1000L).toInt(),
            ).coerceIn(startIdx + 1, out.size)
            val lenSamples = endIdx - startIdx
            val durMs = ((lenSamples * 1000L) / sampleRate).toInt().coerceIn(120, 2_000)
            val beep = synthesizeCleanBeepSamples(durationMs = durMs, sampleRate = sampleRate)
            val copyLen = minOf(lenSamples, beep.size)
            for (k in 0 until copyLen) {
                val orig = (out[startIdx + k] * 0.08f)
                val mixed = (orig + beep[k]).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out[startIdx + k] = mixed.toShort()
            }
        }
        return out
    }

    /**
     * Overlays 1000 Hz censor beeps onto a WAV file in-place when [text] contains flagged terms.
     */
    fun applyBeepCensorToWavFileIfNeeded(
        wavFile: File,
        text: String,
    ): Boolean {
        val normRanges = findNormalizedMatchRanges(text)
        if (normRanges.isEmpty() || !wavFile.exists() || wavFile.length() <= 44L) return false
        return runCatching {
            val parsed = PcmWavUtils.parseWavPcm(wavFile.readBytes())
            val durMs = parsed.durationMs.coerceAtLeast(350L)
            val msRanges = normRanges.map { (startFrac, endFrac) ->
                val sMs = (startFrac * durMs).toLong().coerceIn(0L, (durMs - 280L).coerceAtLeast(0L))
                val eMs = maxOf(sMs + 340L, (endFrac * durMs).toLong()).coerceAtMost(durMs)
                sMs to eMs
            }
            val censoredPcm = overlayBeepAtRangesMono(
                samplesMono = parsed.samplesMono,
                sampleRate = parsed.sampleRate,
                rangesMs = msRanges,
            )
            PcmWavUtils.writeWavFile(wavFile, censoredPcm, parsed.sampleRate)
            true
        }.getOrDefault(false)
    }
}
