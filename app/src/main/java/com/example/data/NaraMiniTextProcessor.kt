package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.math.abs

/**
 * Pure-Kotlin text normalizer, Burmese/English G2P phonemizer, vocabulary tokenizer,
 * and Kokoro/Nara Mini v1 `voice.json` style-vector resolver.
 *
 * Designed for `YeeNyunn/nara-mini-v1` (Kokoro-based Burmese + English 24 kHz TTS):
 * - Converts Myanmar & Arabic digits into spoken Burmese number words
 * - Parses downloaded exception lexicons (`lexicon.json` / `exceptions.json` / `rules.json`)
 * - Maps Burmese Unicode syllables and inline English words into Kokoro IPA phoneme tokens
 * - Resolves length-binned 256-dim style embeddings from `voice.json`
 */
object NaraMiniTextProcessor {

    const val MAX_KOKORO_PHONEME_TOKENS = 508

    data class VoiceMetadata(
        val voiceId: String,
        val vocab: Map<String, Int>,
        val styleByBin: Map<Int, FloatArray>,
        val orderedStyleRows: List<FloatArray>,
        val lengthBinCenters: List<Int>,
        val sampleRate: Int = 24_000,
        val maxVocabId: Int = Int.MAX_VALUE,
    ) {
        fun selectStyleVector(phonemeTokenCount: Int): FloatArray {
            if (lengthBinCenters.isNotEmpty() && styleByBin.isNotEmpty()) {
                val nearestCenter = lengthBinCenters.minByOrNull { abs(it - phonemeTokenCount) }
                if (nearestCenter != null) {
                    styleByBin[nearestCenter]?.let { return it }
                }
            }
            if (styleByBin.isNotEmpty()) {
                styleByBin[phonemeTokenCount]?.let { return it }
                val nearestKey = styleByBin.keys.minByOrNull { abs(it - phonemeTokenCount) }
                if (nearestKey != null) {
                    styleByBin[nearestKey]?.let { return it }
                }
            }
            if (orderedStyleRows.isNotEmpty()) {
                val idx = phonemeTokenCount.coerceIn(0, orderedStyleRows.lastIndex)
                return orderedStyleRows[idx]
            }
            return FloatArray(256)
        }
    }

    private val burmeseDigits = mapOf(
        '၀' to '0', '၁' to '1', '၂' to '2', '၃' to '3', '၄' to '4',
        '၅' to '5', '၆' to '6', '၇' to '7', '၈' to '8', '၉' to '9',
    )

    private val burmeseDigitWords = arrayOf(
        "သုည", "တစ်", "နှစ်", "သုံး", "လေး", "ငါး", "ခြောက်", "ခုနစ်", "ရှစ်", "ကိုး"
    )

    private val consonantIpa = mapOf(
        'က' to "k", 'ခ' to "kʰ", 'ဂ' to "g", 'ဃ' to "g", 'င' to "ŋ",
        'စ' to "s", 'ဆ' to "sʰ", 'ဇ' to "z", 'ဈ' to "z", 'ည' to "ɲ", 'ဉ' to "ɲ",
        'ဋ' to "t", 'ဌ' to "tʰ", 'ဍ' to "d", 'ဎ' to "d", 'ဏ' to "n",
        'တ' to "t", 'ထ' to "tʰ", 'ဒ' to "d", 'ဓ' to "d", 'န' to "n",
        'ပ' to "p", 'ဖ' to "pʰ", 'ဗ' to "b", 'ဘ' to "b", 'မ' to "m",
        'ယ' to "j", 'ရ' to "j", 'လ' to "l", 'ဝ' to "w",
        'သ' to "θ", 'ဟ' to "h", 'ဠ' to "l", 'အ' to "ʔ",
        'ဿ' to "θː", 'ဧ' to "ʔè", 'ဣ' to "ʔḭ", 'ဤ' to "ʔì", 'ဥ' to "ʔṵ", 'ဦ' to "ʔù",
        'ဩ' to "ʔɔ́", 'ဪ' to "ʔɔ̀", '၌' to "n̥aɪʔ", '၍' to "jwḛ", '၎' to "ləɡáʊɴ", '၏' to "ʔḭ",
    )

    private val defaultKokoroVocab: Map<String, Int> by lazy {
        // Fallback Kokoro v1.0 symbol inventory if `voice.json` / `config.json` omits `vocab`
        val symbols = listOf(
            ";", ":", ",", ".", "!", "?", "—", "…", "\"", "(", ")", "“", "”", " ",
            "A", "I", "O", "Q", "S", "T", "W", "Y", "ᵊ", "a", "b", "c", "d", "e", "f",
            "h", "i", "j", "k", "l", "m", "n", "o", "p", "q", "r", "s", "t", "u", "v",
            "w", "x", "y", "z", "ɑ", "ɐ", "ɒ", "æ", "β", "ɔ", "ɕ", "ç", "ɖ", "ð",
            "ʤ", "ə", "ɚ", "ɛ", "ɜ", "ɟ", "ɡ", "g", "ɥ", "ɨ", "ɪ", "ʝ", "ɯ", "ɰ",
            "ŋ", "ɳ", "ɲ", "ɴ", "ø", "ɵ", "ɸ", "θ", "œ", "ɹ", "ɾ", "ɻ", "ʁ", "ɽ",
            "ʂ", "ʃ", "ʈ", "ʧ", "ʊ", "ʋ", "ʌ", "ɣ", "ɤ", "χ", "ʎ", "ʒ", "ʔ", "ˈ",
            "ˌ", "ː", "ʰ", "ʲ", "↓", "→", "↗", "↘", "ᵻ", "n̥", "m̥", "ŋ̊", "ɲ̊", "l̥",
            "w̥", "aɪ", "aʊ", "eɪ", "oʊ", "ɔɪ", "ḭ", "ṵ", "ḛ", "ɔ́", "ɔ̀", "à", "á", "ì", "í",
            "ù", "ú", "è", "é", "ò", "ó", "ə̀", "ə́", "ɴ"
        )
        buildMap {
            put("<pad>", 0)
            symbols.forEachIndexed { idx, sym -> put(sym, idx + 1) }
        }
    }

    private val commonEnglishLexicon = mapOf(
        "hello" to "həˈloʊ",
        "world" to "wˈɜːld",
        "mini" to "mˈɪni",
        "recap" to "ɹˈiːkæp",
        "movie" to "mˈuːvi",
        "story" to "stˈɔːɹi",
        "action" to "ˈækʃən",
        "drama" to "dɹˈɑːmə",
        "thriller" to "θɹˈɪlə",
        "episode" to "ˈɛpɪsoʊd",
        "part" to "pˈɑːt",
        "ok" to "ˌoʊkˈeɪ",
        "ai" to "ˌeɪˈaɪ",
        "tts" to "tˌiːtˌiːˈɛs",
        "nara" to "nˈɑːɹə",
        "shoon" to "ʃˈuːn",
        "thazin" to "θəzˈɪn",
        "banyar" to "bənjˈɑː",
        "video" to "vˈɪdioʊ",
        "audio" to "ˈɔːdioʊ",
        "studio" to "stjˈuːdioʊ",
        "scene" to "sˈiːn",
        "boss" to "bˈɔːs",
        "hero" to "hˈɪəɹoʊ",
        "villain" to "vˈɪlən",
    )

    fun loadExternalLexicon(repoDir: File): Map<String, String> {
        val loaded = LinkedHashMap<String, String>()
        val candidateNames = listOf("lexicon.json", "exceptions.json", "burmese_lexicon.json", "pronunciations.json")
        candidateNames.forEach { fileName ->
            val file = File(repoDir, fileName)
            if (file.exists() && file.isFile && file.length() > 2L) {
                runCatching {
                    val obj = JSONObject(file.readText())
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next().trim()
                        val v = obj.optString(k, "").trim()
                        if (k.isNotEmpty() && v.isNotEmpty()) {
                            loaded[k] = v
                        }
                    }
                }
            }
        }
        return loaded
    }

    fun parseVoiceMetadata(
        voiceId: String,
        voiceJsonText: String,
        configJsonText: String? = null,
    ): VoiceMetadata {
        val voiceJson = JSONObject(voiceJsonText)
        val configJson = configJsonText?.takeIf { it.isNotBlank() }?.let {
            runCatching { JSONObject(it) }.getOrNull()
        }

        val vocab = LinkedHashMap<String, Int>()
        val vocabObj = voiceJson.optJSONObject("vocab")
            ?: configJson?.optJSONObject("vocab")
            ?: voiceJson.optJSONObject("token_to_id")
            ?: configJson?.optJSONObject("token_to_id")
        if (vocabObj != null) {
            val keys = vocabObj.keys()
            while (keys.hasNext()) {
                val sym = keys.next()
                val id = vocabObj.optInt(sym, -1)
                if (id >= 0) vocab[sym] = id
            }
        } else {
            val vocabArr = voiceJson.optJSONArray("vocab")
                ?: configJson?.optJSONArray("vocab")
                ?: voiceJson.optJSONArray("symbols")
                ?: configJson?.optJSONArray("symbols")
            if (vocabArr != null) {
                for (i in 0 until vocabArr.length()) {
                    val sym = vocabArr.optString(i, "")
                    if (sym.isNotEmpty()) vocab[sym] = i
                }
            }
        }
        val finalVocab = if (vocab.isNotEmpty()) vocab else defaultKokoroVocab
        val modelVocabCount = listOfNotNull(
            configJson?.optInt("n_token", -1)?.takeIf { it > 0 },
            voiceJson.optInt("n_token", -1).takeIf { it > 0 },
            configJson?.optInt("vocab_size", -1)?.takeIf { it > 0 },
            voiceJson.optInt("vocab_size", -1).takeIf { it > 0 },
            configJson?.optInt("num_tokens", -1)?.takeIf { it > 0 },
            voiceJson.optInt("num_tokens", -1).takeIf { it > 0 },
        ).firstOrNull()
        val computedMaxVocabId = modelVocabCount?.let { it - 1 }
            ?: (finalVocab.values.maxOrNull()?.coerceAtLeast(1) ?: Int.MAX_VALUE)

        val centers = mutableListOf<Int>()
        val centersArr = voiceJson.optJSONArray("length_bin_centers")
            ?: voiceJson.optJSONArray("bin_centers")
            ?: voiceJson.optJSONArray("lengths")
        if (centersArr != null) {
            for (i in 0 until centersArr.length()) {
                centers += centersArr.optInt(i)
            }
        }

        val styleByBin = LinkedHashMap<Int, FloatArray>()
        val orderedRows = mutableListOf<FloatArray>()

        val mapStyleObj = voiceJson.optJSONObject("style_vectors")
            ?: voiceJson.optJSONObject("styles")
            ?: voiceJson.optJSONObject("bins")
        if (mapStyleObj != null) {
            val keys = mapStyleObj.keys().asSequence().toList()
            val sortedKeys = keys.sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
            sortedKeys.forEachIndexed { idx, key ->
                val vec = parseFloatVector(mapStyleObj.opt(key))
                if (vec != null && vec.isNotEmpty()) {
                    val binId = key.toIntOrNull() ?: centers.getOrNull(idx) ?: idx
                    styleByBin[binId] = vec
                    orderedRows += vec
                }
            }
        } else {
            val arrStyle = voiceJson.optJSONArray("style_vectors")
                ?: voiceJson.optJSONArray("styles")
                ?: voiceJson.optJSONArray("style")
                ?: voiceJson.optJSONArray("voice")
                ?: voiceJson.optJSONArray("vectors")
            if (arrStyle != null) {
                // Either [N][256], [N][1][256], or a flat single 256-dim vector
                val first = arrStyle.opt(0)
                if (first is Number) {
                    parseFloatVector(arrStyle)?.let { vec ->
                        styleByBin[0] = vec
                        orderedRows += vec
                    }
                } else {
                    for (i in 0 until arrStyle.length()) {
                        val vec = parseFloatVector(arrStyle.opt(i))
                        if (vec != null && vec.isNotEmpty()) {
                            val binKey = centers.getOrNull(i) ?: i
                            styleByBin[binKey] = vec
                            orderedRows += vec
                        }
                    }
                }
            }
        }

        val sampleRate = voiceJson.optInt("sample_rate", configJson?.optInt("sample_rate", 24_000) ?: 24_000)
            .coerceIn(16_000, 48_000)

        return VoiceMetadata(
            voiceId = voiceId,
            vocab = finalVocab,
            styleByBin = styleByBin,
            orderedStyleRows = orderedRows,
            lengthBinCenters = centers,
            sampleRate = sampleRate,
            maxVocabId = computedMaxVocabId,
        )
    }

    private fun parseFloatVector(raw: Any?): FloatArray? {
        val arr = raw as? JSONArray ?: return null
        if (arr.length() == 0) return null
        val first = arr.opt(0)
        // Unwrap [1, 256] nested vector if needed
        if (first is JSONArray && arr.length() == 1) {
            return parseFloatVector(first)
        }
        val out = FloatArray(arr.length())
        for (i in 0 until arr.length()) {
            out[i] = arr.optDouble(i, 0.0).toFloat()
        }
        return out
    }

    fun splitTextIntoSynthesisChunks(text: String, maxChars: Int = 220): List<String> {
        val normalized = text.trim()
        if (normalized.isEmpty()) return emptyList()
        val rawSentences = normalized
            .replace("\r\n", "\n")
            .split(Regex("(?<=[။.!?\\n])\\s*"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val result = mutableListOf<String>()
        val current = StringBuilder()

        fun flush() {
            val s = current.toString().trim()
            if (s.isNotEmpty()) result += s
            current.clear()
        }

        for (sentence in rawSentences) {
            if (sentence.length > maxChars) {
                flush()
                val clauses = sentence.split(Regex("(?<=[၊,;:])\\s*"))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                for (clause in clauses) {
                    if (clause.length > maxChars) {
                        flush()
                        var start = 0
                        while (start < clause.length) {
                            var end = (start + maxChars).coerceAtMost(clause.length)
                            if (end < clause.length) {
                                val minSafe = (start + maxChars / 2).coerceAtLeast(start + 1)
                                while (end > minSafe && (clause[end] in '\u102B'..'\u103E' || clause[end - 1] == '\u1039')) {
                                    end--
                                }
                            }
                            result += clause.substring(start, end).trim()
                            start = end
                        }
                    } else if (current.length + clause.length + 1 > maxChars) {
                        flush()
                        current.append(clause)
                    } else {
                        if (current.isNotEmpty()) current.append(' ')
                        current.append(clause)
                    }
                }
            } else if (current.length + sentence.length + 1 > maxChars) {
                flush()
                current.append(sentence)
            } else {
                if (current.isNotEmpty()) current.append(' ')
                current.append(sentence)
            }
        }
        flush()
        return result.ifEmpty { listOf(normalized) }
    }

    fun normalizeBurmeseText(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw.trim()
            .replace("“", "\"")
            .replace("”", "\"")
            .replace("’", "'")
            .replace("‘", "'")
            .replace("…", "...")

        // Convert percentages (e.g., 50%, ၅၀%)
        text = Regex("([0-9၀-၉]+(?:\\.[0-9၀-၉]+)?)\\s*%").replace(text) { match ->
            "${convertNumberTokenToBurmeseWords(match.groupValues[1])} ရာခိုင်နှုန်း"
        }

        // Convert decimal and integer tokens (Myanmar or Western numerals)
        text = Regex("[0-9၀-၉]+(?:,[0-9၀-၉]{3})*(?:\\.[0-9၀-၉]+)?").replace(text) { match ->
            val cleanedNum = match.value.replace(",", "")
            convertNumberTokenToBurmeseWords(cleanedNum)
        }

        return text.replace(Regex("\\s+"), " ").trim()
    }

    fun convertNumberTokenToBurmeseWords(token: String): String {
        val ascii = buildString(token.length) {
            token.forEach { ch ->
                append(burmeseDigits[ch] ?: ch)
            }
        }
        if (ascii.contains('.')) {
            val parts = ascii.split('.', limit = 2)
            val intPart = integerStringToBurmese(parts[0])
            val decPart = parts.getOrElse(1) { "" }.map { d ->
                burmeseDigitWords.getOrNull(d.digitToIntOrNull() ?: 0) ?: ""
            }.joinToString(" ")
            return "$intPart ဒသမ $decPart".trim()
        }
        return integerStringToBurmese(ascii)
    }

    private fun integerStringToBurmese(ascii: String): String {
        val trimmed = ascii.trimStart('0')
        if (trimmed.isEmpty()) return burmeseDigitWords[0]
        val value = trimmed.toLongOrNull()
        if (value == null || value > 99_999_999L) {
            // Read digit-by-digit for phone numbers, years > 99M, IDs
            return ascii.mapNotNull { ch ->
                ch.digitToIntOrNull()?.let { burmeseDigitWords[it] }
            }.joinToString(" ")
        }
        return numberToBurmeseWords(value)
    }

    private fun numberToBurmeseWords(n: Long): String {
        if (n == 0L) return burmeseDigitWords[0]
        if (n in 1L..9L) return burmeseDigitWords[n.toInt()]
        val units = listOf(
            10_000_000L to "ကုဋေ",
            1_000_000L to "သန်း",
            100_000L to "သိန်း",
            10_000L to "သောင်း",
            1_000L to "ထောင်",
            100L to "ရာ",
            10L to "ဆယ်",
        )
        val out = StringBuilder()
        var rem = n
        for ((unitVal, unitName) in units) {
            if (rem >= unitVal) {
                val q = rem / unitVal
                rem %= unitVal
                val prefix = if (q <= 9L) burmeseDigitWords[q.toInt()] else numberToBurmeseWords(q)
                out.append(prefix).append(unitName)
                if (rem > 0L) out.append(' ')
            }
        }
        if (rem > 0L) {
            out.append(burmeseDigitWords[rem.toInt()])
        }
        return out.toString().trim()
    }

    fun textToPhonemes(
        text: String,
        externalLexicon: Map<String, String> = emptyMap(),
    ): String {
        val normalized = normalizeBurmeseText(text)
        if (normalized.isEmpty()) return ""
        val sb = StringBuilder(normalized.length * 2)
        var i = 0
        while (i < normalized.length) {
            val ch = normalized[i]
            when {
                ch == '။' -> {
                    sb.append(". ")
                    i++
                }
                ch == '၊' -> {
                    sb.append(", ")
                    i++
                }
                ch in setOf('.', ',', '!', '?', ';', ':', '-', '—') -> {
                    sb.append(ch)
                    i++
                }
                ch.isWhitespace() -> {
                    if (sb.isNotEmpty() && sb.last() != ' ') sb.append(' ')
                    i++
                }
                isMyanmarChar(ch) -> {
                    val start = i
                    while (i < normalized.length && isMyanmarChar(normalized[i])) i++
                    val burmeseRun = normalized.substring(start, i)
                    val matchedLexicon = externalLexicon[burmeseRun]
                    if (matchedLexicon != null) {
                        sb.append(matchedLexicon)
                    } else {
                        sb.append(phonemizeBurmeseRun(burmeseRun, externalLexicon))
                    }
                    sb.append(' ')
                }
                ch.isLetter() -> {
                    val start = i
                    while (i < normalized.length && (normalized[i].isLetter() || normalized[i] == '\'')) i++
                    val engWord = normalized.substring(start, i)
                    val lexHit = externalLexicon[engWord]
                        ?: externalLexicon[engWord.lowercase(Locale.US)]
                        ?: commonEnglishLexicon[engWord.lowercase(Locale.US)]
                    sb.append(lexHit ?: phonemizeEnglishWord(engWord))
                    sb.append(' ')
                }
                else -> i++
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun isMyanmarChar(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x1000..0x109F) || (code in 0xAA60..0xAA7F)
    }

    private fun phonemizeBurmeseRun(
        run: String,
        externalLexicon: Map<String, String>,
    ): String {
        // Check whole-word and multi-syllable dictionary hits first, else syllable-by-syllable G2P
        externalLexicon[run]?.let { return it }
        val syllables = splitBurmeseSyllables(run)
        return syllables.joinToString(" ") { syl ->
            externalLexicon[syl] ?: phonemizeBurmeseSyllable(syl)
        }.trim()
    }

    private fun splitBurmeseSyllables(run: String): List<String> {
        if (run.isEmpty()) return emptyList()
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var idx = 0
        while (idx < run.length) {
            val ch = run[idx]
            val isBaseConsonantOrVowel = (ch in 'က'..'အ') || (ch in listOf('ဣ', 'ဤ', 'ဥ', 'ဦ', 'ဧ', 'ဩ', 'ဪ'))
            val nextIsAsatOrVirama = idx + 1 < run.length && (run[idx + 1] == '\u103A' || run[idx + 1] == '\u1039')
            val prevIsVirama = idx > 0 && run[idx - 1] == '\u1039'
            if (isBaseConsonantOrVowel && !nextIsAsatOrVirama && !prevIsVirama && cur.isNotEmpty()) {
                result += cur.toString()
                cur.clear()
            }
            cur.append(ch)
            idx++
        }
        if (cur.isNotEmpty()) result += cur.toString()
        return result
    }

    private fun phonemizeBurmeseSyllable(syl: String): String {
        if (syl.isEmpty()) return ""
        val first = syl[0]
        val onset = StringBuilder(consonantIpa[first] ?: "")
        val hasHa = syl.contains('\u103E') // ှ
        val hasYa = syl.contains('\u103B') // ျ
        val hasRa = syl.contains('\u103C') // ြ
        val hasWa = syl.contains('\u103D') // ွ

        if (hasHa) {
            when (first) {
                'မ' -> onset.clear().append("m̥")
                'န', 'ဏ' -> onset.clear().append("n̥")
                'င' -> onset.clear().append("ŋ̊")
                'ည', 'ဉ' -> onset.clear().append("ɲ̊")
                'လ' -> onset.clear().append("l̥")
                'ဝ' -> onset.clear().append("w̥")
                'ယ', 'ရ' -> onset.clear().append("ʃ")
            }
        }
        if ((hasYa || hasRa) && first in setOf('က', 'ခ', 'ဂ', 'ပ', 'ဖ', 'ဗ', 'ဘ', 'မ')) {
            if (first in setOf('က', 'ခ', 'ဂ')) {
                when (first) {
                    'က' -> onset.clear().append("tɕ")
                    'ခ' -> onset.clear().append("tɕʰ")
                    'ဂ' -> onset.clear().append("dʑ")
                }
            } else {
                onset.append('j')
            }
        }
        if (hasWa) onset.append('w')

        val asatIdx = syl.indexOf('\u103A')
        val finalConsonant = if (asatIdx > 0) syl[asatIdx - 1] else null
        val hasI = syl.contains('\u102D')
        val hasIi = syl.contains('\u102E')
        val hasU = syl.contains('\u102F')
        val hasUu = syl.contains('\u1030')
        val hasE = syl.contains('\u1031')
        val hasAi = syl.contains('\u1032')
        val hasA = syl.contains('\u102B') || syl.contains('\u102C')
        val hasAnusvara = syl.contains('\u1036') // ံ
        val isCreaky = syl.contains('\u1037') // ့
        val isHigh = syl.contains('\u1038') // း

        val rime = when {
            finalConsonant == 'က' -> when {
                hasE && hasA -> "aʊʔ"
                hasI && hasU -> "aɪʔ"
                hasE -> "ɛʔ"
                else -> "ɛʔ"
            }
            finalConsonant == 'င' -> when {
                hasE && hasA -> "aʊɴ"
                hasI && hasU -> "aɪɴ"
                else -> "ɪɴ"
            }
            finalConsonant in listOf('စ', 'ည', 'ဉ', 'ယ') -> when {
                hasE && hasA -> "ɔ́"
                finalConsonant == 'စ' -> "ɪʔ"
                finalConsonant == 'ယ' -> "ɛ̀"
                else -> "ɪɴ"
            }
            finalConsonant in listOf('တ', 'ပ', 'ဒ', 'ဗ') -> when {
                hasI -> "eɪʔ"
                hasU -> "oʊʔ"
                hasE && hasA -> "aʊʔ"
                hasAi -> "aɪʔ"
                else -> "aʔ"
            }
            finalConsonant in listOf('န', 'မ', 'ဏ') || hasAnusvara -> when {
                hasI -> "eɪɴ"
                hasU -> "oʊɴ"
                hasE && hasA -> "aʊɴ"
                else -> "àɴ"
            }
            hasE && hasA -> if (isHigh) "ɔ́" else if (isCreaky) "ɔ̰" else "ɔ̀"
            hasI && hasU -> if (isHigh) "ó" else if (isCreaky) "o̰" else "ò"
            hasIi -> if (isHigh) "í" else if (isCreaky) "ḭ" else "ì"
            hasI -> "ḭ"
            hasUu -> if (isHigh) "ú" else if (isCreaky) "ṵ" else "ù"
            hasU -> "ṵ"
            hasE -> if (isHigh) "é" else if (isCreaky) "ḛ" else "è"
            hasAi -> if (isHigh) "ɛ́" else if (isCreaky) "ɛ̰" else "ɛ̀"
            hasA -> if (isHigh) "á" else if (isCreaky) "a̰" else "à"
            else -> if (isHigh) "á" else if (isCreaky) "a̰" else "a"
        }
        return onset.toString() + rime
    }

    private fun phonemizeEnglishWord(word: String): String {
        val w = word.lowercase(Locale.US)
        val out = StringBuilder(w.length * 2)
        var i = 0
        while (i < w.length) {
            val sub2 = if (i + 1 < w.length) w.substring(i, i + 2) else ""
            when (sub2) {
                "sh" -> { out.append("ʃ"); i += 2; continue }
                "ch" -> { out.append("tʃ"); i += 2; continue }
                "th" -> { out.append("θ"); i += 2; continue }
                "ph" -> { out.append("f"); i += 2; continue }
                "ng" -> { out.append("ŋ"); i += 2; continue }
                "oo" -> { out.append("uː"); i += 2; continue }
                "ee", "ea" -> { out.append("iː"); i += 2; continue }
                "ai", "ay" -> { out.append("eɪ"); i += 2; continue }
                "oa", "ow" -> { out.append("oʊ"); i += 2; continue }
            }
            when (val c = w[i]) {
                'a' -> out.append("æ")
                'e' -> if (i != w.lastIndex || w.length <= 2) out.append("ɛ")
                'i' -> out.append("ɪ")
                'o' -> out.append("ɑ")
                'u' -> out.append("ʌ")
                'c' -> out.append("k")
                'j' -> out.append("dʒ")
                'q' -> out.append("k")
                'r' -> out.append("ɹ")
                'x' -> out.append("ks")
                'y' -> out.append(if (i == 0) "j" else "i")
                in 'a'..'z' -> out.append(c)
                else -> Unit
            }
            i++
        }
        return out.toString()
    }

    /**
     * Converts phoneme string into Kokoro token IDs bounded by BOS=0 and EOS=0.
     */
    fun tokenizePhonemes(
        phonemes: String,
        vocab: Map<String, Int>,
        maxTokenId: Int = Int.MAX_VALUE,
    ): LongArray {
        val ids = ArrayList<Long>(phonemes.length + 2)
        ids.add(0L)
        var i = 0
        while (i < phonemes.length && ids.size < MAX_KOKORO_PHONEME_TOKENS) {
            // Try longest-match up to 3 chars so multi-char IPA symbols like `n̥` or `aɪ` match first
            var matched = false
            for (len in 3 downTo 1) {
                if (i + len <= phonemes.length) {
                    val cand = phonemes.substring(i, i + len)
                    val tokenId = vocab[cand]
                    if (tokenId != null && tokenId in 0..maxTokenId) {
                        ids.add(tokenId.toLong())
                        i += len
                        matched = true
                        break
                    }
                }
            }
            if (!matched) {
                i++
            }
        }
        ids.add(0L)
        return ids.toLongArray()
    }
}
