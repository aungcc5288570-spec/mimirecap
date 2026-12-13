package com.example.data

import android.content.Context
import com.example.model.DashboardTool
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.SrtCue
import java.io.File
import java.security.MessageDigest

enum class RecapCheckpointStage {
    RECAP_READY,
    VOICE_READY,
    SEGMENTS_PARTIAL,
    COMPLETED,
}

data class RecapCheckpointRecord(
    val fingerprint: String,
    val sourceLabel: String,
    val stage: RecapCheckpointStage,
    val updatedAtMs: Long,
    val recapResult: RecapResult? = null,
    val voiceWavPath: String? = null,
    val completedSegmentPaths: Map<Int, String> = emptyMap(),
    val totalSegments: Int = 0,
    val exportedMp4Path: String? = null,
) {
    fun hasValidVoiceWav(): Boolean {
        val path = voiceWavPath?.takeIf { it.isNotBlank() } ?: return false
        val f = File(path)
        return f.exists() && f.length() > 44L
    }

    fun validSegmentFilesMap(): Map<Int, File> {
        return completedSegmentPaths.mapNotNull { (idx, path) ->
            val f = File(path)
            if (f.exists() && f.length() > 1024L) idx to f else null
        }.toMap()
    }
}

/**
 * System #3: Stage-by-Stage Crash Recovery & Disk Checkpoint Manager.
 *
 * Persists completed AI/Offline Recap JSON, synthesized Burmese Voiceover WAV paths, and
 * chunked MP4 render segment files in app-private `filesDir/recap_checkpoints`.
 * If an export is interrupted by OOM, app kill, or user stop, the next run automatically resumes
 * from the last completed stage instead of restarting from 0%.
 */
object RecapCheckpointEngine {

    private const val CHECKPOINT_DIR_NAME = "recap_checkpoints"
    private const val MAX_AGE_MS = 24L * 60L * 60L * 1000L

    fun computeFingerprint(
        sourceIdentifier: String,
        durationMs: Long,
        tool: DashboardTool,
        language: RecapTargetLanguage,
        extraTag: String = "",
    ): String {
        val raw = "${sourceIdentifier.trim()}|$durationMs|${tool.name}|${language.name}|${extraTag.trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    fun checkpointRootDir(context: Context): File {
        return File(context.applicationContext.filesDir, CHECKPOINT_DIR_NAME).apply { mkdirs() }
    }

    fun checkpointDirFor(rootDir: File, fingerprint: String): File {
        val safeId = fingerprint.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "default" }
        return File(rootDir, safeId).apply { mkdirs() }
    }

    fun saveCheckpoint(
        rootDir: File,
        record: RecapCheckpointRecord,
    ): File {
        val dir = checkpointDirFor(rootDir, record.fingerprint)
        val file = File(dir, "checkpoint.json")
        val json = serializeRecordToJson(record)
        file.writeText(json, Charsets.UTF_8)
        return file
    }

    fun loadLatestResumableCheckpoint(
        rootDir: File,
        fingerprint: String,
        nowMs: Long = System.currentTimeMillis(),
    ): RecapCheckpointRecord? {
        val dir = File(rootDir, fingerprint.replace(Regex("[^A-Za-z0-9_-]"), "_"))
        val file = File(dir, "checkpoint.json")
        if (!file.exists()) return null
        val parsed = runCatching {
            deserializeRecordFromJson(file.readText(Charsets.UTF_8))
        }.getOrNull() ?: return null

        if (nowMs - parsed.updatedAtMs > MAX_AGE_MS) {
            clearCheckpoint(rootDir, fingerprint)
            return null
        }
        if (parsed.stage == RecapCheckpointStage.COMPLETED) {
            return null
        }
        return parsed
    }

    fun findMostRecentResumableCheckpoint(
        rootDir: File,
        nowMs: Long = System.currentTimeMillis(),
    ): RecapCheckpointRecord? {
        if (!rootDir.exists() || !rootDir.isDirectory) return null
        val candidates = rootDir.listFiles()?.mapNotNull { sub ->
            if (!sub.isDirectory) return@mapNotNull null
            val f = File(sub, "checkpoint.json")
            if (!f.exists()) return@mapNotNull null
            runCatching { deserializeRecordFromJson(f.readText(Charsets.UTF_8)) }.getOrNull()
        }.orEmpty()

        return candidates
            .filter {
                it.stage != RecapCheckpointStage.COMPLETED &&
                    (nowMs - it.updatedAtMs <= MAX_AGE_MS) &&
                    (it.recapResult != null || it.validSegmentFilesMap().isNotEmpty())
            }
            .maxByOrNull { it.updatedAtMs }
    }

    fun clearCheckpoint(rootDir: File, fingerprint: String) {
        val safeId = fingerprint.replace(Regex("[^A-Za-z0-9_-]"), "_")
        runCatching { File(rootDir, safeId).deleteRecursively() }
    }

    fun pruneExpiredCheckpoints(
        rootDir: File,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        if (!rootDir.exists() || !rootDir.isDirectory) return
        rootDir.listFiles()?.forEach { sub ->
            if (sub.isDirectory) {
                val f = File(sub, "checkpoint.json")
                val ageMs = if (f.exists()) nowMs - f.lastModified() else nowMs - sub.lastModified()
                if (ageMs > MAX_AGE_MS) {
                    runCatching { sub.deleteRecursively() }
                }
            }
        }
    }

    internal fun serializeRecordToJson(record: RecapCheckpointRecord): String {
        val root = linkedMapOf<String, Any?>(
            "fingerprint" to record.fingerprint,
            "sourceLabel" to record.sourceLabel,
            "stage" to record.stage.name,
            "updatedAtMs" to record.updatedAtMs,
            "voiceWavPath" to (record.voiceWavPath ?: ""),
            "totalSegments" to record.totalSegments,
            "exportedMp4Path" to (record.exportedMp4Path ?: ""),
            "completedSegmentPaths" to record.completedSegmentPaths.entries.associate { (idx, path) ->
                idx.toString() to path
            },
        )
        record.recapResult?.let { recap ->
            root["recapResult"] = serializeRecapResultToMap(recap)
        }
        return encodeJsonValue(root)
    }

    internal fun deserializeRecordFromJson(rawJson: String): RecapCheckpointRecord {
        val obj = parseJsonObject(rawJson)
        val stage = runCatching {
            RecapCheckpointStage.valueOf(obj.stringOrDefault("stage", RecapCheckpointStage.RECAP_READY.name))
        }.getOrDefault(RecapCheckpointStage.RECAP_READY)

        val segMap = mutableMapOf<Int, String>()
        val segObj = obj.objOrNull("completedSegmentPaths")
        segObj?.forEach { (k, v) ->
            val idx = k.toIntOrNull() ?: return@forEach
            val p = v?.toString()?.takeIf { it.isNotBlank() } ?: return@forEach
            segMap[idx] = p
        }

        val recapObj = obj.objOrNull("recapResult")
        val recap = recapObj?.let { deserializeRecapResultFromMap(it) }

        return RecapCheckpointRecord(
            fingerprint = obj.stringOrDefault("fingerprint"),
            sourceLabel = obj.stringOrDefault("sourceLabel"),
            stage = stage,
            updatedAtMs = obj.longOrDefault("updatedAtMs", 0L),
            recapResult = recap,
            voiceWavPath = obj.stringOrDefault("voiceWavPath").takeIf { it.isNotBlank() },
            completedSegmentPaths = segMap,
            totalSegments = obj.intOrDefault("totalSegments", 0),
            exportedMp4Path = obj.stringOrDefault("exportedMp4Path").takeIf { it.isNotBlank() },
        )
    }

    private fun serializeRecapResultToMap(result: RecapResult): Map<String, Any?> {
        return linkedMapOf(
            "sourceTitle" to result.sourceTitle,
            "durationMs" to result.durationMs,
            "srtContent" to result.srtContent,
            "isDemoOutput" to result.isDemoOutput,
            "toolUsed" to result.toolUsed.name,
            "targetLanguage" to result.targetLanguage.name,
            "processedChunkCount" to result.processedChunkCount,
            "isTruncatedAtMaxLimit" to result.isTruncatedAtMaxLimit,
            "sourceOriginalDurationMs" to result.sourceOriginalDurationMs,
            "limitNoticeMessage" to (result.limitNoticeMessage ?: ""),
            "paragraphs" to result.paragraphs,
            "srtCues" to result.srtCues.map { cue ->
                linkedMapOf(
                    "index" to cue.index,
                    "startMs" to cue.startMs,
                    "endMs" to cue.endMs,
                    "text" to cue.text,
                )
            },
        )
    }

    private fun deserializeRecapResultFromMap(obj: Map<String, Any?>): RecapResult {
        val paragraphs = obj.listOrEmpty("paragraphs").mapNotNull { item ->
            item?.toString()?.takeIf { it.isNotBlank() }
        }
        val cues = obj.listOrEmpty("srtCues").mapIndexedNotNull { i, item ->
            @Suppress("UNCHECKED_CAST")
            val c = item as? Map<String, Any?> ?: return@mapIndexedNotNull null
            SrtCue(
                index = c.intOrDefault("index", i + 1),
                startMs = c.longOrDefault("startMs", 0L),
                endMs = c.longOrDefault("endMs", 1_000L),
                text = c.stringOrDefault("text"),
            )
        }
        val tool = runCatching {
            DashboardTool.valueOf(obj.stringOrDefault("toolUsed", DashboardTool.RECAP.name))
        }.getOrDefault(DashboardTool.RECAP)
        val lang = runCatching {
            RecapTargetLanguage.valueOf(obj.stringOrDefault("targetLanguage", RecapTargetLanguage.MYANMAR.name))
        }.getOrDefault(RecapTargetLanguage.MYANMAR)

        return RecapResult(
            sourceTitle = obj.stringOrDefault("sourceTitle"),
            durationMs = obj.longOrDefault("durationMs", 30_000L),
            paragraphs = paragraphs,
            srtCues = cues,
            srtContent = obj.stringOrDefault("srtContent"),
            isDemoOutput = obj.booleanOrDefault("isDemoOutput", false),
            toolUsed = tool,
            targetLanguage = lang,
            processedChunkCount = obj.intOrDefault("processedChunkCount", 1),
            isTruncatedAtMaxLimit = obj.booleanOrDefault("isTruncatedAtMaxLimit", false),
            sourceOriginalDurationMs = obj.longOrDefault("sourceOriginalDurationMs", 30_000L),
            limitNoticeMessage = obj.stringOrDefault("limitNoticeMessage").takeIf { it.isNotBlank() },
        )
    }

    private fun Map<String, Any?>.stringOrDefault(key: String, default: String = ""): String {
        val v = this[key] ?: return default
        return v as? String ?: v.toString()
    }

    private fun Map<String, Any?>.longOrDefault(key: String, default: Long): Long {
        val v = this[key] ?: return default
        return when (v) {
            is Number -> v.toLong()
            is String -> v.toLongOrNull() ?: default
            else -> default
        }
    }

    private fun Map<String, Any?>.intOrDefault(key: String, default: Int): Int {
        val v = this[key] ?: return default
        return when (v) {
            is Number -> v.toInt()
            is String -> v.toIntOrNull() ?: default
            else -> default
        }
    }

    private fun Map<String, Any?>.booleanOrDefault(key: String, default: Boolean): Boolean {
        val v = this[key] ?: return default
        return when (v) {
            is Boolean -> v
            is String -> v.toBooleanStrictOrNull() ?: default
            else -> default
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.objOrNull(key: String): Map<String, Any?>? {
        return this[key] as? Map<String, Any?>
    }

    private fun Map<String, Any?>.listOrEmpty(key: String): List<Any?> {
        return (this[key] as? List<*>) ?: emptyList()
    }

    private fun encodeJsonValue(value: Any?): String = buildString {
        appendJsonValue(this, value)
    }

    private fun appendJsonValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Number -> sb.append(value.toString())
            is String -> appendJsonString(sb, value)
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    appendJsonString(sb, k?.toString() ?: "")
                    sb.append(':')
                    appendJsonValue(sb, v)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (item in value) {
                    if (!first) sb.append(',')
                    first = false
                    appendJsonValue(sb, item)
                }
                sb.append(']')
            }
            else -> appendJsonString(sb, value.toString())
        }
    }

    private fun appendJsonString(sb: StringBuilder, text: String) {
        sb.append('"')
        for (ch in text) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    private fun parseJsonObject(json: String): Map<String, Any?> {
        val parser = PureJsonParser(json)
        val value = parser.parseValue()
        @Suppress("UNCHECKED_CAST")
        return value as? Map<String, Any?> ?: throw IllegalArgumentException("Expected JSON object")
    }

    private class PureJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val c = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '$c' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseBoolean(): Boolean {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else if (src.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                throw IllegalArgumentException("Invalid boolean at $pos")
            }
        }

        private fun parseNull(): Any? {
            if (src.startsWith("null", pos)) {
                pos += 4
                return null
            }
            throw IllegalArgumentException("Invalid null at $pos")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(): Char {
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return src[pos]
        }

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at $pos")
            }
            pos++
        }
    }
}
