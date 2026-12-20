package com.example.data

import android.content.Context
import com.example.model.SavedLongVideoSession
import com.example.model.SplitterSplitMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface SavedLongVideoRepository {
    val sessions: StateFlow<List<SavedLongVideoSession>>
    fun upsertSession(session: SavedLongVideoSession): List<SavedLongVideoSession>
    fun markPartCompleted(sessionId: String, partNumber: Int): List<SavedLongVideoSession>
    fun deleteSession(sessionId: String): List<SavedLongVideoSession>
    fun getSession(sessionId: String): SavedLongVideoSession?
}

/**
 * Pure-Kotlin JSON codec for [SavedLongVideoSession] records so saved long-video
 * history works identically on Android devices and in pure-JVM unit tests.
 */
object SavedLongVideoJsonCodec {

    private const val MAX_SESSIONS = 24

    fun encodeList(sessions: List<SavedLongVideoSession>): String = buildString {
        append('[')
        sessions.take(MAX_SESSIONS).forEachIndexed { idx, s ->
            if (idx > 0) append(',')
            append('{')
            kv("id", s.id); append(',')
            kv("title", s.title); append(',')
            kvNullable("sourceUriString", s.sourceUriString); append(',')
            kv("sourceUrl", s.sourceUrl); append(',')
            kvNullable("playableStreamUrl", s.playableStreamUrl); append(',')
            kvLong("durationMs", s.durationMs); append(',')
            kv("splitMode", s.splitMode.name); append(',')
            kvInt("chunkMinutes", s.chunkMinutes); append(',')
            kvInt("chunkDurationSec", s.chunkDurationSec); append(',')
            kvInt("targetPartCount", s.targetPartCount); append(',')
            kvInt("totalPartsCount", s.totalPartsCount); append(',')
            append("\"completedPartNumbers\":[")
            s.completedPartNumbers.sorted().forEachIndexed { pIdx, pNum ->
                if (pIdx > 0) append(',')
                append(pNum)
            }
            append("],")
            kvLong("lastUpdatedMs", s.lastUpdatedMs)
            append('}')
        }
        append(']')
    }

    fun decodeList(rawJson: String?): List<SavedLongVideoSession> {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isEmpty() || !trimmed.startsWith("[")) return emptyList()
        val parsed = runCatching { SimpleJsonParser(trimmed).parseValue() }.getOrNull()
        val list = parsed as? List<*> ?: return emptyList()
        return list.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            mapToSession(map)
        }.sortedByDescending { it.lastUpdatedMs }
            .take(MAX_SESSIONS)
    }

    fun upsertSorted(
        current: List<SavedLongVideoSession>,
        incoming: SavedLongVideoSession,
    ): List<SavedLongVideoSession> {
        val filtered = current.filterNot { it.id == incoming.id }
        return (listOf(incoming) + filtered)
            .sortedByDescending { it.lastUpdatedMs }
            .take(MAX_SESSIONS)
    }

    private fun mapToSession(map: Map<*, *>): SavedLongVideoSession? {
        val id = (map["id"] as? String)?.trim().orEmpty()
        if (id.isEmpty()) return null
        val title = (map["title"] as? String)?.trim().orEmpty().ifBlank { "Long Video" }
        val sourceUriString = (map["sourceUriString"] as? String)?.takeIf { it.isNotBlank() }
        val sourceUrl = (map["sourceUrl"] as? String).orEmpty()
        val playableStreamUrl = (map["playableStreamUrl"] as? String)?.takeIf { it.isNotBlank() }
        val durationMs = (map["durationMs"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
        val splitModeRaw = map["splitMode"] as? String
        val splitMode = SplitterSplitMode.entries.firstOrNull { it.name == splitModeRaw }
            ?: SplitterSplitMode.BY_DURATION
        val chunkMinutes = (map["chunkMinutes"] as? Number)?.toInt()?.coerceIn(1, 90) ?: 3
        val chunkDurationSec = (map["chunkDurationSec"] as? Number)?.toInt()?.coerceIn(30, 1800) ?: 180
        val targetPartCount = (map["targetPartCount"] as? Number)?.toInt()?.coerceIn(2, 200) ?: 50
        val totalPartsCount = (map["totalPartsCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val completedList = (map["completedPartNumbers"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toInt()?.takeIf { n -> n > 0 } }
            ?.toSet()
            .orEmpty()
        val lastUpdatedMs = (map["lastUpdatedMs"] as? Number)?.toLong() ?: 0L

        return SavedLongVideoSession(
            id = id,
            title = title,
            sourceUriString = sourceUriString,
            sourceUrl = sourceUrl,
            playableStreamUrl = playableStreamUrl,
            durationMs = durationMs,
            splitMode = splitMode,
            chunkMinutes = chunkMinutes,
            chunkDurationSec = chunkDurationSec,
            targetPartCount = targetPartCount,
            totalPartsCount = totalPartsCount,
            completedPartNumbers = completedList,
            lastUpdatedMs = lastUpdatedMs,
        )
    }

    private fun StringBuilder.kv(key: String, value: String) {
        append('"').append(escape(key)).append("\":\"").append(escape(value)).append('"')
    }

    private fun StringBuilder.kvNullable(key: String, value: String?) {
        append('"').append(escape(key)).append("\":")
        if (value == null) append("null") else append('"').append(escape(value)).append('"')
    }

    private fun StringBuilder.kvLong(key: String, value: Long) {
        append('"').append(escape(key)).append("\":").append(value)
    }

    private fun StringBuilder.kvInt(key: String, value: Int) {
        append('"').append(escape(key)).append("\":").append(value)
    }

    private fun escape(s: String): String = buildString(s.length) {
        for (ch in s) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private class SimpleJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            val map = linkedMapOf<String, Any?>()
            pos++ // '{'
            skipWs()
            if (pos < src.length && src[pos] == '}') { pos++; return map }
            while (pos < src.length) {
                skipWs()
                val key = parseString()
                skipWs()
                if (pos < src.length && src[pos] == ':') pos++
                map[key] = parseValue()
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            pos++ // '['
            skipWs()
            if (pos < src.length && src[pos] == ']') { pos++; return list }
            while (pos < src.length) {
                list.add(parseValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') break
                if (ch == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '\\' -> sb.append('\\')
                        '"' -> sb.append('"')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> if (pos + 4 <= src.length) {
                            val hex = src.substring(pos, pos + 4)
                            hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length && src[pos] in "-+0123456789.eE") pos++
            val token = src.substring(start, pos)
            return if (token.contains('.') || token.contains('e', ignoreCase = true)) {
                token.toDoubleOrNull() ?: 0.0
            } else {
                token.toLongOrNull() ?: 0L
            }
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}

class SharedPreferencesSavedLongVideoStore(context: Context) : SavedLongVideoRepository {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _sessions = MutableStateFlow(loadFromPrefs())
    override val sessions: StateFlow<List<SavedLongVideoSession>> = _sessions.asStateFlow()

    private fun loadFromPrefs(): List<SavedLongVideoSession> {
        val raw = prefs.safeString(KEY_SESSIONS_JSON, null)
        return SavedLongVideoJsonCodec.decodeList(raw)
    }

    private fun persist(next: List<SavedLongVideoSession>) {
        _sessions.value = next
        runCatching {
            prefs.edit().putString(KEY_SESSIONS_JSON, SavedLongVideoJsonCodec.encodeList(next)).apply()
        }
    }

    override fun upsertSession(session: SavedLongVideoSession): List<SavedLongVideoSession> {
        val updated = SavedLongVideoJsonCodec.upsertSorted(_sessions.value, session)
        persist(updated)
        return updated
    }

    override fun markPartCompleted(sessionId: String, partNumber: Int): List<SavedLongVideoSession> {
        val existing = _sessions.value.firstOrNull { it.id == sessionId } ?: return _sessions.value
        val updatedSession = existing.copy(
            completedPartNumbers = existing.completedPartNumbers + partNumber,
            lastUpdatedMs = System.currentTimeMillis(),
        )
        return upsertSession(updatedSession)
    }

    override fun deleteSession(sessionId: String): List<SavedLongVideoSession> {
        val updated = _sessions.value.filterNot { it.id == sessionId }
        persist(updated)
        return updated
    }

    override fun getSession(sessionId: String): SavedLongVideoSession? {
        return _sessions.value.firstOrNull { it.id == sessionId }
    }

    companion object {
        private const val PREFS_NAME = "mini_recap_saved_long_videos"
        private const val KEY_SESSIONS_JSON = "sessions_json_v1"
    }
}
