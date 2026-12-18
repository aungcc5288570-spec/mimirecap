package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.AutoSocialKit
import com.example.model.BurmeseVoiceProfile
import com.example.model.DashboardTool
import com.example.model.InputMode
import com.example.model.ProjectDraft
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.SocialPlatformPreset
import com.example.model.SrtCue
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private const val DRAFT_TAG = "ProjectDraftStore"
private const val DRAFTS_FILE_NAME = "mini_recap_project_drafts.json"
private const val MAX_SAVED_DRAFTS = 25

interface ProjectDraftRepository {
    val drafts: StateFlow<List<ProjectDraft>>
    suspend fun saveDraft(draft: ProjectDraft)
    suspend fun deleteDraft(draftId: String)
    suspend fun clearAll()
}

/**
 * Pure-Kotlin JSON serializer/deserializer for [ProjectDraft] lists so draft persistence
 * works identically on device and in fast pure-JVM unit tests.
 */
object ProjectDraftSerializer {

    fun serializeList(drafts: List<ProjectDraft>): String = buildString {
        append('[')
        drafts.forEachIndexed { idx, draft ->
            if (idx > 0) append(',')
            appendDraft(draft)
        }
        append(']')
    }

    fun deserializeList(rawJson: String): List<ProjectDraft> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("[")) return emptyList()
        val parsed = runCatching { SimpleJsonParser(trimmed).parseValue() }.getOrNull()
        val list = parsed as? List<*> ?: return emptyList()
        return list.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            mapToDraft(map)
        }
    }

    private fun StringBuilder.appendDraft(d: ProjectDraft) {
        append('{')
        kv("draftId", d.draftId); append(',')
        kv("title", d.title); append(',')
        kvNum("updatedAtMillis", d.updatedAtMillis); append(',')
        kv("tool", d.tool.name); append(',')
        kv("inputMode", d.inputMode.name); append(',')
        kvNullable("videoUriString", d.videoUriString); append(',')
        kvNullable("videoDisplayName", d.videoDisplayName); append(',')
        kvNum("videoDurationMs", d.videoDurationMs); append(',')
        kv("videoUrl", d.videoUrl); append(',')
        kv("textInput", d.textInput); append(',')
        kv("targetLanguage", d.targetLanguage.name); append(',')
        kvNum("chunkWindowMinutes", d.chunkWindowMinutes); append(',')
        kv("selectedVoice", d.selectedVoice.name); append(',')
        kvNum("ttsSpeechRate", d.ttsSpeechRate); append(',')
        kvNum("ttsPitch", d.ttsPitch); append(',')
        kvBool("hasScriptEdits", d.hasScriptEdits); append(',')
        kv("selectedSocialPlatform", d.selectedSocialPlatform.name); append(',')
        kvNullable("importedSrtFileName", d.importedSrtFileName); append(',')
        kvNum("importedSrtCueCount", d.importedSrtCueCount); append(',')
        append("\"recapResult\":")
        if (d.recapResult == null) {
            append("null")
        } else {
            appendRecapResult(d.recapResult)
        }
        append(',')
        append("\"socialKit\":")
        if (d.socialKit == null) {
            append("null")
        } else {
            appendSocialKit(d.socialKit)
        }
        append('}')
    }

    private fun StringBuilder.appendRecapResult(r: RecapResult) {
        append('{')
        kv("sourceTitle", r.sourceTitle); append(',')
        kvNum("durationMs", r.durationMs); append(',')
        kvBool("isDemoOutput", r.isDemoOutput); append(',')
        kv("toolUsed", r.toolUsed.name); append(',')
        kv("targetLanguage", r.targetLanguage.name); append(',')
        kvNum("processedChunkCount", r.processedChunkCount); append(',')
        append("\"paragraphs\":[")
        r.paragraphs.forEachIndexed { idx, p ->
            if (idx > 0) append(',')
            quoted(p)
        }
        append("],\"srtCues\":[")
        r.srtCues.forEachIndexed { idx, c ->
            if (idx > 0) append(',')
            append('{')
            kvNum("index", c.index); append(',')
            kvNum("startMs", c.startMs); append(',')
            kvNum("endMs", c.endMs); append(',')
            kv("text", c.text)
            append('}')
        }
        append("]}")
    }

    private fun StringBuilder.appendSocialKit(k: AutoSocialKit) {
        append('{')
        kvStringList("titles", k.titles); append(',')
        kv("openingHook", k.openingHook); append(',')
        kvStringList("thumbnailTexts", k.thumbnailTexts); append(',')
        kv("captionPost", k.captionPost); append(',')
        kvStringList("hashtags", k.hashtags); append(',')
        kv("platform", k.platform.name); append(',')
        kv("targetLanguage", k.targetLanguage.name); append(',')
        kvBool("isAiGenerated", k.isAiGenerated)
        append('}')
    }

    private fun StringBuilder.kv(key: String, value: String) {
        quoted(key); append(':'); quoted(value)
    }

    private fun StringBuilder.kvNullable(key: String, value: String?) {
        quoted(key); append(':')
        if (value == null) append("null") else quoted(value)
    }

    private fun StringBuilder.kvNum(key: String, value: Number) {
        quoted(key); append(':'); append(value.toString())
    }

    private fun StringBuilder.kvBool(key: String, value: Boolean) {
        quoted(key); append(':'); append(if (value) "true" else "false")
    }

    private fun StringBuilder.kvStringList(key: String, values: List<String>) {
        quoted(key); append(":[")
        values.forEachIndexed { idx, item ->
            if (idx > 0) append(',')
            quoted(item)
        }
        append(']')
    }

    private fun StringBuilder.quoted(s: String) {
        append('"')
        for (ch in s) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> {
                    if (ch.code < 0x20) {
                        append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }

    private fun mapToDraft(m: Map<*, *>): ProjectDraft? {
        val draftId = m["draftId"] as? String ?: return null
        val title = (m["title"] as? String).orEmpty().ifBlank { "Untitled Draft" }
        val tool = enumOrDefault(m["tool"] as? String, DashboardTool.RECAP)
        val inputMode = enumOrDefault(m["inputMode"] as? String, InputMode.FILE)
        val targetLanguage = enumOrDefault(m["targetLanguage"] as? String, RecapTargetLanguage.MYANMAR)
        val selectedVoice = enumOrDefault(m["selectedVoice"] as? String, BurmeseVoiceProfile.THIHA)
        val socialPlatform = enumOrDefault(m["selectedSocialPlatform"] as? String, SocialPlatformPreset.YOUTUBE_LONG)

        val recapMap = m["recapResult"] as? Map<*, *>
        val recapResult = recapMap?.let { mapToRecapResult(it) }
        val kitMap = m["socialKit"] as? Map<*, *>
        val socialKit = kitMap?.let { mapToSocialKit(it) }

        return ProjectDraft(
            draftId = draftId,
            title = title,
            updatedAtMillis = (m["updatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            tool = tool,
            inputMode = inputMode,
            videoUriString = m["videoUriString"] as? String,
            videoDisplayName = m["videoDisplayName"] as? String,
            videoDurationMs = (m["videoDurationMs"] as? Number)?.toLong() ?: 0L,
            videoUrl = (m["videoUrl"] as? String).orEmpty(),
            textInput = (m["textInput"] as? String).orEmpty(),
            targetLanguage = targetLanguage,
            chunkWindowMinutes = (m["chunkWindowMinutes"] as? Number)?.toInt() ?: 10,
            selectedVoice = selectedVoice,
            ttsSpeechRate = (m["ttsSpeechRate"] as? Number)?.toFloat() ?: 1.0f,
            ttsPitch = (m["ttsPitch"] as? Number)?.toFloat() ?: 1.0f,
            recapResult = recapResult,
            hasScriptEdits = m["hasScriptEdits"] as? Boolean ?: false,
            selectedSocialPlatform = socialPlatform,
            socialKit = socialKit,
            importedSrtFileName = m["importedSrtFileName"] as? String,
            importedSrtCueCount = (m["importedSrtCueCount"] as? Number)?.toInt() ?: 0,
        )
    }

    private fun mapToRecapResult(m: Map<*, *>): RecapResult {
        val paragraphs = (m["paragraphs"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val cues = (m["srtCues"] as? List<*>)?.mapIndexedNotNull { idx, item ->
            val cm = item as? Map<*, *> ?: return@mapIndexedNotNull null
            SrtCue(
                index = (cm["index"] as? Number)?.toInt() ?: (idx + 1),
                startMs = (cm["startMs"] as? Number)?.toLong() ?: 0L,
                endMs = (cm["endMs"] as? Number)?.toLong() ?: 1_000L,
                text = (cm["text"] as? String).orEmpty(),
            )
        }.orEmpty()
        val finalParagraphs = paragraphs.ifEmpty { cues.map { it.text }.filter { it.isNotBlank() } }
        val durationMs = (m["durationMs"] as? Number)?.toLong()
            ?: cues.lastOrNull()?.endMs
            ?: 60_000L
        return RecapResult(
            sourceTitle = (m["sourceTitle"] as? String).orEmpty().ifBlank { "Untitled Recap" },
            durationMs = durationMs,
            paragraphs = finalParagraphs,
            srtCues = cues,
            srtContent = SrtFormatter.renderSrt(cues),
            isDemoOutput = m["isDemoOutput"] as? Boolean ?: true,
            toolUsed = enumOrDefault(m["toolUsed"] as? String, DashboardTool.RECAP),
            targetLanguage = enumOrDefault(m["targetLanguage"] as? String, RecapTargetLanguage.MYANMAR),
            processedChunkCount = (m["processedChunkCount"] as? Number)?.toInt() ?: 1,
        )
    }

    private fun mapToSocialKit(m: Map<*, *>): AutoSocialKit {
        return AutoSocialKit(
            titles = (m["titles"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            openingHook = (m["openingHook"] as? String).orEmpty(),
            thumbnailTexts = (m["thumbnailTexts"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            captionPost = (m["captionPost"] as? String).orEmpty(),
            hashtags = (m["hashtags"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            platform = enumOrDefault(m["platform"] as? String, SocialPlatformPreset.YOUTUBE_LONG),
            targetLanguage = enumOrDefault(m["targetLanguage"] as? String, RecapTargetLanguage.MYANMAR),
            isAiGenerated = m["isAiGenerated"] as? Boolean ?: false,
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, defaultVal: T): T {
        if (name.isNullOrBlank()) return defaultVal
        return runCatching { enumValueOf<T>(name) }.getOrDefault(defaultVal)
    }

    private class SimpleJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) error("Unexpected end of JSON")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                require(pos < src.length && src[pos] == ':') { "Expected ':' at $pos" }
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == '}') {
                    pos++
                    break
                } else {
                    error("Expected ',' or '}' at $pos")
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list += parseValue()
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == ']') {
                    pos++
                    break
                } else {
                    error("Expected ',' or ']' at $pos")
                }
            }
            return list
        }

        private fun parseString(): String {
            require(src[pos] == '"') { "Expected '\"' at $pos" }
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\' && pos < src.length) {
                    val esc = src[pos++]
                    when (esc) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4)
                                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseBoolean(): Boolean {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else if (src.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                error("Invalid boolean at $pos")
            }
        }

        private fun parseNull(): Any? {
            if (src.startsWith("null", pos)) {
                pos += 4
                return null
            }
            error("Invalid null at $pos")
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length && (src[pos].isDigit() || src[pos] in "-+.eE")) {
                pos++
            }
            val token = src.substring(start, pos)
            return if (token.contains('.') || token.contains('e', true)) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }
    }
}

/**
 * Atomic file-backed repository storing project drafts under [Context.getFilesDir]
 * so 1-hour `.srt` timelines and generated Social Kits survive app restarts cleanly.
 */
class FileProjectDraftStore(
    context: Context,
) : ProjectDraftRepository {

    private val appContext = context.applicationContext
    private val mutex = Mutex()
    private val draftExceptionHandler = CoroutineExceptionHandler { _, t ->
        Log.e(DRAFT_TAG, "Uncaught draft store coroutine error", t)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + draftExceptionHandler)
    private val draftsFile: File
        get() = File(appContext.filesDir, DRAFTS_FILE_NAME)

    private val _drafts = MutableStateFlow<List<ProjectDraft>>(emptyList())
    override val drafts: StateFlow<List<ProjectDraft>> = _drafts.asStateFlow()

    init {
        scope.launch {
            runCatching { loadInitialDrafts() }
                .onFailure { e -> Log.e(DRAFT_TAG, "Initial draft load failed", e) }
        }
    }

    private suspend fun loadInitialDrafts() = mutex.withLock {
        runCatching {
            if (draftsFile.exists()) {
                val raw = draftsFile.readText(Charsets.UTF_8)
                val loaded = ProjectDraftSerializer.deserializeList(raw)
                    .sortedByDescending { it.updatedAtMillis }
                    .take(MAX_SAVED_DRAFTS)
                _drafts.value = loaded
            }
        }.onFailure { e ->
            Log.e(DRAFT_TAG, "Failed to read saved project drafts", e)
        }
    }

    override suspend fun saveDraft(draft: ProjectDraft) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = (_drafts.value.filterNot { it.draftId == draft.draftId } + draft)
                .sortedByDescending { it.updatedAtMillis }
                .take(MAX_SAVED_DRAFTS)
            _drafts.value = updated
            writeAtomicLocked(updated)
        }
    }

    override suspend fun deleteDraft(draftId: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = _drafts.value.filterNot { it.draftId == draftId }
            _drafts.value = updated
            writeAtomicLocked(updated)
        }
    }

    override suspend fun clearAll() = withContext(Dispatchers.IO) {
        mutex.withLock {
            _drafts.value = emptyList()
            runCatching {
                if (draftsFile.exists()) draftsFile.delete()
            }
            Unit
        }
    }

    private fun writeAtomicLocked(drafts: List<ProjectDraft>) {
        runCatching {
            appContext.filesDir.mkdirs()
            val json = ProjectDraftSerializer.serializeList(drafts)
            val tmpFile = File(appContext.filesDir, "$DRAFTS_FILE_NAME.tmp")
            tmpFile.writeText(json, Charsets.UTF_8)
            if (!tmpFile.renameTo(draftsFile)) {
                draftsFile.writeText(json, Charsets.UTF_8)
                tmpFile.delete()
            }
        }.onFailure { e ->
            Log.e(DRAFT_TAG, "Failed to persist project drafts", e)
        }
    }
}
