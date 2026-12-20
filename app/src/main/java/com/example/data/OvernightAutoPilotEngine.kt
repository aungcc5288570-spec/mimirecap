package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.AutoSocialKit
import com.example.model.BatchQueueConfig
import com.example.model.BatchQueueItem
import com.example.model.BatchQueueItemStatus
import com.example.model.BatchQueueSourceKind
import com.example.model.CapCutCaptionPreset
import com.example.model.DashboardTool
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.SelectedVideoInfo
import java.io.File
import java.util.UUID

data class PersistedBatchQueueSnapshot(
    val items: List<BatchQueueItem>,
    val config: BatchQueueConfig,
)

/**
 * Overnight Auto-Pilot Multi-Movie Queue Engine:
 * - Pure-Kotlin persistent queue storage (`filesDir/overnight_queue/queue_state.json`) so queued
 *   movies and completed outputs survive app restarts and recover interrupted items cleanly.
 * - Thermal & RAM inter-job cooldown planner built on [RenderSafetyProfile] to prevent SoC
 *   overheating and OOM crashes during multi-hour overnight runs.
 * - Multi-URL batch parser & ready-to-paste Social Kit bundle formatter.
 */
object OvernightAutoPilotEngine {

    private const val QUEUE_DIR_NAME = "overnight_queue"
    private const val QUEUE_FILE_NAME = "queue_state.json"

    fun queueRootDir(context: Context): File {
        return File(context.applicationContext.filesDir, QUEUE_DIR_NAME).apply { mkdirs() }
    }

    fun computeInterJobCooldownSeconds(profile: RenderSafetyProfile): Int {
        return when {
            profile.thermalTier == DeviceThermalTier.THROTTLING -> 16
            profile.thermalTier == DeviceThermalTier.WARM -> 9
            profile.isLowMemory || profile.availableRamMb < 650L -> 5
            else -> 0
        }
    }

    fun parseMultiUrlInput(
        rawText: String,
        existingUrls: Set<String> = emptySet(),
    ): List<BatchQueueItem> {
        val seen = existingUrls.map { it.trim() }.toMutableSet()
        return rawText
            .lineSequence()
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                    (line.startsWith("https://", ignoreCase = true) ||
                        line.startsWith("http://", ignoreCase = true)) &&
                    line.length >= 12
            }
            .mapNotNull { url ->
                if (!seen.add(url)) return@mapNotNull null
                val cleanSlug = url
                    .substringBefore('?')
                    .substringAfterLast('/')
                    .takeIf { it.isNotBlank() && it.length >= 3 }
                    ?: url.removePrefix("https://").removePrefix("http://").take(42)
                BatchQueueItem(
                    id = UUID.randomUUID().toString(),
                    title = cleanSlug.take(48),
                    sourceKind = BatchQueueSourceKind.VIDEO_URL,
                    videoUrl = url,
                    stageLabel = "Queued",
                )
            }
            .toList()
    }

    fun formatSocialKitClipboardBundle(
        sourceTitle: String,
        kit: AutoSocialKit,
    ): String = buildString {
        val primaryTitle = kit.titles.firstOrNull()?.takeIf { it.isNotBlank() } ?: sourceTitle
        appendLine("🎬 $primaryTitle")
        if (kit.openingHook.isNotBlank()) {
            appendLine()
            appendLine("🔥 3s Hook: ${kit.openingHook.trim()}")
        }
        if (kit.captionPost.isNotBlank()) {
            appendLine()
            appendLine(kit.captionPost.trim())
        }
        if (kit.hashtags.isNotEmpty()) {
            appendLine()
            append(kit.hashtags.joinToString(" "))
        }
    }.trim()

    /**
     * Converts a pre-attached `.srt` / Manual AI script directly into a [RecapResult]
     * with ZERO Gemini API calls and ZERO quota consumption.
     */
    fun buildRecapFromAttachedSrt(
        title: String,
        durationMs: Long,
        srtContent: String,
        language: RecapTargetLanguage,
        toolMode: DashboardTool,
    ): RecapResult? {
        val cues = runCatching {
            ExternalSrtImporter.parseSubtitleFile(rawContent = srtContent, fileName = "$title.srt").cues
        }.getOrDefault(emptyList()).filter { it.text.isNotBlank() }
        if (cues.isEmpty()) return null
        val paragraphs = cues.map { it.text.trim() }
        val resolvedDurationMs = maxOf(durationMs, cues.lastOrNull()?.endMs ?: 0L, 1_000L)
        val cleanTitle = title.ifBlank { "Offline Queue Recap" }
        return RecapResult(
            sourceTitle = cleanTitle,
            durationMs = resolvedDurationMs,
            paragraphs = paragraphs,
            srtCues = cues,
            srtContent = SrtFormatter.renderSrt(cues),
            isDemoOutput = false,
            toolUsed = toolMode,
            targetLanguage = language,
        )
    }

    fun saveQueueState(
        rootDir: File,
        items: List<BatchQueueItem>,
        config: BatchQueueConfig,
    ): File {
        if (!rootDir.exists()) rootDir.mkdirs()
        val file = File(rootDir, QUEUE_FILE_NAME)
        val payload = linkedMapOf<String, Any?>(
            "savedAtMs" to System.currentTimeMillis(),
            "config" to serializeConfig(config),
            "items" to items.take(60).map(::serializeItem),
        )
        file.writeText(encodeJson(payload), Charsets.UTF_8)
        return file
    }

    fun loadQueueState(
        rootDir: File,
        pendingResetLabel: String = "Ready to Resume",
    ): PersistedBatchQueueSnapshot? {
        val file = File(rootDir, QUEUE_FILE_NAME)
        if (!file.exists()) return null
        val obj = runCatching { parseJsonObject(file.readText(Charsets.UTF_8)) }.getOrNull()
            ?: return null

        val config = obj.objOrNull("config")?.let(::deserializeConfig) ?: BatchQueueConfig()
        val items = obj.listOrEmpty("items").mapNotNull { raw ->
            @Suppress("UNCHECKED_CAST")
            val map = raw as? Map<String, Any?> ?: return@mapNotNull null
            deserializeItem(map, pendingResetLabel)
        }
        return PersistedBatchQueueSnapshot(items = items, config = config)
    }

    private fun serializeConfig(config: BatchQueueConfig): Map<String, Any?> = linkedMapOf(
        "zeroQuotaOfflineMode" to config.zeroQuotaOfflineMode,
        "autoRetryTransientOnce" to config.autoRetryTransientOnce,
        "autoClimaxIntro" to config.autoClimaxIntro,
        "autoKenBurnsZoom" to config.autoKenBurnsZoom,
        "autoDetectHardsub" to config.autoDetectHardsub,
        "burnKaraokeSubtitles" to config.burnKaraokeSubtitles,
        "karaokePreset" to config.karaokePreset.name,
        "autoSaveToGallery" to config.autoSaveToGallery,
        "thermalSafeInterJobCooldown" to config.thermalSafeInterJobCooldown,
        "autoExportThumbnailCover" to config.autoExportThumbnailCover,
        "autoGenerateSocialKit" to config.autoGenerateSocialKit,
        "autoSplitPartsEnabled" to config.autoSplitPartsEnabled,
        "splitPartDurationSec" to config.splitPartDurationSec,
    )

    private fun deserializeConfig(obj: Map<String, Any?>): BatchQueueConfig {
        val preset = runCatching {
            CapCutCaptionPreset.valueOf(obj.stringOrDefault("karaokePreset", CapCutCaptionPreset.VIRAL_KARAOKE_PILL.name))
        }.getOrDefault(CapCutCaptionPreset.VIRAL_KARAOKE_PILL)
        return BatchQueueConfig(
            zeroQuotaOfflineMode = obj.booleanOrDefault("zeroQuotaOfflineMode", true),
            autoRetryTransientOnce = obj.booleanOrDefault("autoRetryTransientOnce", true),
            autoClimaxIntro = obj.booleanOrDefault("autoClimaxIntro", true),
            autoKenBurnsZoom = obj.booleanOrDefault("autoKenBurnsZoom", true),
            autoDetectHardsub = obj.booleanOrDefault("autoDetectHardsub", true),
            burnKaraokeSubtitles = obj.booleanOrDefault("burnKaraokeSubtitles", true),
            karaokePreset = preset,
            autoSaveToGallery = obj.booleanOrDefault("autoSaveToGallery", true),
            thermalSafeInterJobCooldown = obj.booleanOrDefault("thermalSafeInterJobCooldown", true),
            autoExportThumbnailCover = obj.booleanOrDefault("autoExportThumbnailCover", true),
            autoGenerateSocialKit = obj.booleanOrDefault("autoGenerateSocialKit", true),
            autoSplitPartsEnabled = obj.booleanOrDefault("autoSplitPartsEnabled", false),
            splitPartDurationSec = obj.intOrDefault("splitPartDurationSec", 180).coerceIn(30, 600),
        )
    }

    private fun serializeItem(item: BatchQueueItem): Map<String, Any?> {
        val infoMap = item.videoInfo?.let { info ->
            linkedMapOf<String, Any?>(
                "uriString" to info.uri.toString(),
                "displayName" to info.displayName,
                "durationMs" to info.durationMs,
                "fileSizeBytes" to (info.fileSizeBytes ?: 0L),
                "width" to (info.width ?: 0),
                "height" to (info.height ?: 0),
            )
        }
        return linkedMapOf(
            "id" to item.id,
            "title" to item.title,
            "sourceKind" to item.sourceKind.name,
            "videoInfo" to infoMap,
            "videoUrl" to (item.videoUrl ?: ""),
            "durationMs" to item.durationMs,
            "status" to item.status.name,
            "progress" to item.progress.toDouble(),
            "stageLabel" to item.stageLabel,
            "exportedMp4Path" to (item.exportedMp4Path ?: ""),
            "voiceWavPath" to (item.voiceWavPath ?: ""),
            "savedToGallery" to item.savedToGallery,
            "errorMessage" to (item.errorMessage ?: ""),
            "cueCount" to item.cueCount,
            "thumbnailPath" to (item.thumbnailPath ?: ""),
            "thumbnailSavedToGallery" to item.thumbnailSavedToGallery,
            "socialKitCopyText" to (item.socialKitCopyText ?: ""),
            "splitPartCount" to item.splitPartCount,
            "attachedSrtContent" to (item.attachedSrtContent ?: ""),
        )
    }

    private fun deserializeItem(
        obj: Map<String, Any?>,
        pendingResetLabel: String,
    ): BatchQueueItem? {
        val id = obj.stringOrDefault("id").takeIf { it.isNotBlank() } ?: return null
        val title = obj.stringOrDefault("title").ifBlank { "Video" }
        val sourceKind = runCatching {
            BatchQueueSourceKind.valueOf(obj.stringOrDefault("sourceKind", BatchQueueSourceKind.LOCAL_VIDEO.name))
        }.getOrDefault(BatchQueueSourceKind.LOCAL_VIDEO)

        val infoMap = obj.objOrNull("videoInfo")
        val videoInfo = infoMap?.let { im ->
            val uriStr = im.stringOrDefault("uriString")
            if (uriStr.isBlank()) {
                null
            } else {
                val parsedUri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@let null
                val fileSize = im.longOrDefault("fileSizeBytes", 0L).takeIf { it > 0L }
                val w = im.intOrDefault("width", 0).takeIf { it > 0 }
                val h = im.intOrDefault("height", 0).takeIf { it > 0 }
                SelectedVideoInfo(
                    uri = parsedUri,
                    displayName = im.stringOrDefault("displayName").ifBlank { title },
                    durationMs = im.longOrDefault("durationMs", 0L),
                    fileSizeBytes = fileSize,
                    width = w,
                    height = h,
                    thumbnail = null,
                )
            }
        }

        val rawStatus = runCatching {
            BatchQueueItemStatus.valueOf(obj.stringOrDefault("status", BatchQueueItemStatus.PENDING.name))
        }.getOrDefault(BatchQueueItemStatus.PENDING)

        // Crash recovery: any interrupted PROCESSING item reverts cleanly to PENDING
        val status = if (rawStatus == BatchQueueItemStatus.PROCESSING) {
            BatchQueueItemStatus.PENDING
        } else {
            rawStatus
        }

        val stageLabel = if (rawStatus == BatchQueueItemStatus.PROCESSING) {
            pendingResetLabel
        } else {
            obj.stringOrDefault("stageLabel", "Queued")
        }

        val mp4Path = obj.stringOrDefault("exportedMp4Path").takeIf { path ->
            path.isNotBlank() && File(path).exists()
        }
        val wavPath = obj.stringOrDefault("voiceWavPath").takeIf { path ->
            path.isNotBlank() && File(path).exists()
        }
        val thumbPath = obj.stringOrDefault("thumbnailPath").takeIf { path ->
            path.isNotBlank() && File(path).exists()
        }

        return BatchQueueItem(
            id = id,
            title = title,
            sourceKind = sourceKind,
            videoInfo = videoInfo,
            videoUrl = obj.stringOrDefault("videoUrl").takeIf { it.isNotBlank() },
            durationMs = obj.longOrDefault("durationMs", 0L),
            status = status,
            progress = if (rawStatus == BatchQueueItemStatus.PROCESSING) 0f else obj.floatOrDefault("progress", 0f),
            stageLabel = stageLabel,
            exportedMp4Path = mp4Path,
            voiceWavPath = wavPath,
            savedToGallery = obj.booleanOrDefault("savedToGallery", false),
            errorMessage = obj.stringOrDefault("errorMessage").takeIf { it.isNotBlank() },
            cueCount = obj.intOrDefault("cueCount", 0),
            thumbnailPath = thumbPath,
            thumbnailSavedToGallery = obj.booleanOrDefault("thumbnailSavedToGallery", false),
            socialKitCopyText = obj.stringOrDefault("socialKitCopyText").takeIf { it.isNotBlank() },
            splitPartCount = obj.intOrDefault("splitPartCount", 0),
            attachedSrtContent = obj.stringOrDefault("attachedSrtContent").takeIf { it.isNotBlank() },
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

    private fun Map<String, Any?>.floatOrDefault(key: String, default: Float): Float {
        val v = this[key] ?: return default
        return when (v) {
            is Number -> v.toFloat()
            is String -> v.toFloatOrNull() ?: default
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

    private fun encodeJson(value: Any?): String = buildString {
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
        val value = PureJsonReader(json).parseValue()
        @Suppress("UNCHECKED_CAST")
        return value as? Map<String, Any?> ?: throw IllegalArgumentException("Expected JSON object")
    }

    private class PureJsonReader(private val src: String) {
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
