package com.example.data

import com.example.model.VideoSearchDurationFilter
import com.example.model.VideoSearchPlatform
import com.example.model.VideoSearchResultItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Real public search engine for YouTube & Bilibili videos (no paid API key required, zero mock data).
 *
 * - **YouTube**: Fetches `https://www.youtube.com/results?search_query=...` and extracts `ytInitialData`
 *   `videoRenderer` items cleanly.
 * - **Bilibili**: Queries `https://api.bilibili.com/x/web-interface/search/type?search_type=video&keyword=...`
 *   with browser headers and strips Bilibili `<em class="keyword">` highlight tags.
 *
 * Uses a self-contained RFC-8259 Kotlin JSON parser so both Android runtime and pure JVM unit tests
 * parse payloads without relying on Android `org.json` framework stubs.
 */
object VideoSearchEngine {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val ytInitialDataRegex = Regex("""var\s+ytInitialData\s*=\s*(\{.+?\})\s*;\s*</script>""", RegexOption.DOT_MATCHES_ALL)
    private val ytInitialDataAltRegex = Regex("""window\["ytInitialData"\]\s*=\s*(\{.+?\})\s*;""", RegexOption.DOT_MATCHES_ALL)

    suspend fun search(
        query: String,
        platform: VideoSearchPlatform = VideoSearchPlatform.ALL,
        maxPerSource: Int = 12,
    ): List<VideoSearchResultItem> {
        return searchWithDiagnostics(
            query = query,
            platform = platform,
            page = 1,
            maxPerSource = maxPerSource,
        ).items
    }

    suspend fun searchWithDiagnostics(
        query: String,
        platform: VideoSearchPlatform = VideoSearchPlatform.ALL,
        page: Int = 1,
        maxPerSource: Int = 12,
    ): com.example.model.VideoSearchOutcome = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext com.example.model.VideoSearchOutcome(emptyList())
        val safePage = page.coerceAtLeast(1)

        coroutineScope {
            val ytDeferred = if (platform == VideoSearchPlatform.ALL || platform == VideoSearchPlatform.YOUTUBE) {
                async {
                    runCatching { searchYouTube(cleanQuery, safePage * maxPerSource) }
                }
            } else null

            val biliDeferred = if (platform == VideoSearchPlatform.ALL || platform == VideoSearchPlatform.BILIBILI) {
                async {
                    runCatching { searchBilibili(cleanQuery, safePage, maxPerSource) }
                }
            } else null

            val ytResult = ytDeferred?.await()
            val biliResult = biliDeferred?.await()
            val ytItems = ytResult?.getOrNull().orEmpty()
            val biliItems = biliResult?.getOrNull().orEmpty()

            val merged = if (platform == VideoSearchPlatform.ALL) {
                val list = mutableListOf<VideoSearchResultItem>()
                val maxLen = maxOf(ytItems.size, biliItems.size)
                for (i in 0 until maxLen) {
                    if (i < ytItems.size) list += ytItems[i]
                    if (i < biliItems.size) list += biliItems[i]
                }
                list
            } else {
                ytItems + biliItems
            }

            com.example.model.VideoSearchOutcome(
                items = merged.distinctBy { it.watchUrl },
                youtubeFailed = ytResult?.isFailure == true,
                bilibiliFailed = biliResult?.isFailure == true,
            )
        }
    }

    private fun searchYouTube(query: String, limit: Int): List<VideoSearchResultItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://www.youtube.com/results?search_query=$encoded&hl=en&gl=US")
            .header("User-Agent", DESKTOP_UA)
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        val html = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw java.io.IOException("YouTube HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
        return parseYouTubeSearchHtml(html, limit)
    }

    private fun searchBilibili(query: String, page: Int, limit: Int): List<VideoSearchResultItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://api.bilibili.com/x/web-interface/search/type?search_type=video&keyword=$encoded&page=$page")
            .header("User-Agent", DESKTOP_UA)
            .header("Referer", "https://www.bilibili.com/")
            .header("Origin", "https://www.bilibili.com")
            .header("Cookie", "buvid3=minirecap-${System.currentTimeMillis() % 999999}infoc;")
            .build()
        val jsonText = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw java.io.IOException("Bilibili HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
        return parseBilibiliSearchJson(jsonText, limit)
    }

    fun parseYouTubeSearchHtml(html: String, limit: Int = 15): List<VideoSearchResultItem> {
        if (html.isBlank()) return emptyList()
        val match = ytInitialDataRegex.find(html) ?: ytInitialDataAltRegex.find(html) ?: return emptyList()
        val jsonStr = match.groupValues.getOrNull(1) ?: return emptyList()
        val root = runCatching { JsonReaderLite(jsonStr).parseObject() }.getOrNull() ?: return emptyList()

        val collected = mutableListOf<VideoSearchResultItem>()
        collectYouTubeVideoRenderers(root, collected, limit)
        return collected.distinctBy { it.watchUrl }.take(limit)
    }

    @Suppress("UNCHECKED_CAST")
    private fun collectYouTubeVideoRenderers(
        node: Any?,
        out: MutableList<VideoSearchResultItem>,
        limit: Int,
    ) {
        if (out.size >= limit || node == null) return
        when (node) {
            is Map<*, *> -> {
                val renderer = node["videoRenderer"] as? Map<*, *>
                if (renderer != null) {
                    val videoId = (renderer["videoId"] as? String)?.trim().orEmpty()
                    if (videoId.isNotEmpty()) {
                        val title = extractYtRunsText(renderer["title"] as? Map<*, *>)
                        val channel = extractYtRunsText(renderer["ownerText"] as? Map<*, *>)
                            .ifBlank { extractYtRunsText(renderer["longBylineText"] as? Map<*, *>) }
                            .ifBlank { "YouTube" }
                        val duration = ((renderer["lengthText"] as? Map<*, *>)?.get("simpleText") as? String).orEmpty()
                            .ifBlank { extractYtRunsText(renderer["lengthText"] as? Map<*, *>) }
                            .ifBlank { "Video" }
                        val views = ((renderer["shortViewCountText"] as? Map<*, *>)?.get("simpleText") as? String).orEmpty()
                            .ifBlank { ((renderer["viewCountText"] as? Map<*, *>)?.get("simpleText") as? String).orEmpty() }
                        val thumbnails = ((renderer["thumbnail"] as? Map<*, *>)?.get("thumbnails") as? List<*>)
                        val thumb = (thumbnails?.lastOrNull() as? Map<*, *>)?.get("url") as? String
                            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

                        if (title.isNotBlank()) {
                            out += VideoSearchResultItem(
                                id = "yt_$videoId",
                                platform = VideoSearchPlatform.YOUTUBE,
                                title = title,
                                channelName = channel,
                                durationLabel = duration,
                                viewCountLabel = views,
                                watchUrl = "https://www.youtube.com/watch?v=$videoId",
                                thumbnailUrl = normalizeUrl(thumb),
                            )
                            if (out.size >= limit) return
                        }
                    }
                }
                for ((_, value) in node) {
                    if (out.size >= limit) break
                    collectYouTubeVideoRenderers(value, out, limit)
                }
            }
            is List<*> -> {
                for (item in node) {
                    if (out.size >= limit) break
                    collectYouTubeVideoRenderers(item, out, limit)
                }
            }
        }
    }

    private fun extractYtRunsText(obj: Map<*, *>?): String {
        if (obj == null) return ""
        val simple = (obj["simpleText"] as? String).orEmpty()
        if (simple.isNotBlank()) return simple.trim()
        val runs = obj["runs"] as? List<*> ?: return ""
        return buildString {
            for (run in runs) {
                val text = (run as? Map<*, *>)?.get("text") as? String
                if (text != null) append(text)
            }
        }.trim()
    }

    fun parseBilibiliSearchJson(jsonText: String, limit: Int = 15): List<VideoSearchResultItem> {
        if (jsonText.isBlank()) return emptyList()
        val root = runCatching { JsonReaderLite(jsonText).parseObject() }.getOrNull() ?: return emptyList()
        val code = (root["code"] as? Number)?.toInt() ?: -1
        if (code != 0) return emptyList()
        val dataObj = root["data"] as? Map<*, *> ?: return emptyList()
        val results = dataObj["result"] as? List<*> ?: return emptyList()

        val items = mutableListOf<VideoSearchResultItem>()
        for (entry in results) {
            if (items.size >= limit) break
            val obj = entry as? Map<*, *> ?: continue
            val bvid = (obj["bvid"] as? String)?.trim().orEmpty()
            if (bvid.isEmpty()) continue
            val rawTitle = (obj["title"] as? String).orEmpty()
            val cleanTitle = stripHtmlTags(rawTitle).ifBlank { bvid }
            val author = stripHtmlTags((obj["author"] as? String).orEmpty()).ifBlank { "Bilibili" }
            val duration = (obj["duration"] as? String)?.trim()?.ifBlank { "Video" } ?: "Video"
            val playCount = (obj["play"] as? Number)?.toLong() ?: 0L
            val viewsLabel = when {
                playCount >= 1_000_000L -> String.format(Locale.US, "%.1fM views", playCount / 1_000_000f)
                playCount >= 1_000L -> String.format(Locale.US, "%.1fK views", playCount / 1_000f)
                playCount > 0L -> "$playCount views"
                else -> ""
            }
            val thumb = normalizeUrl(obj["pic"] as? String)
            items += VideoSearchResultItem(
                id = "bili_$bvid",
                platform = VideoSearchPlatform.BILIBILI,
                title = cleanTitle,
                channelName = author,
                durationLabel = duration,
                viewCountLabel = viewsLabel,
                watchUrl = "https://www.bilibili.com/video/$bvid",
                thumbnailUrl = thumb,
            )
        }
        return items
    }

    fun stripHtmlTags(raw: String): String {
        return raw
            .replace(htmlTagRegex, "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun parseDurationLabelToMs(label: String): Long? {
        val clean = label.trim()
        if (clean.isEmpty() || !clean.contains(':')) return null
        val parts = clean.split(':').mapNotNull { it.trim().toLongOrNull() }
        if (parts.size !in 2..3) return null
        val totalSeconds = when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> return null
        }
        return totalSeconds.coerceAtLeast(1L) * 1_000L
    }

    fun matchesDurationFilter(
        item: VideoSearchResultItem,
        filter: VideoSearchDurationFilter,
    ): Boolean {
        if (filter == VideoSearchDurationFilter.ALL) return true
        val ms = parseDurationLabelToMs(item.durationLabel) ?: return false
        return when (filter) {
            VideoSearchDurationFilter.ALL -> true
            VideoSearchDurationFilter.SHORT_UNDER_5M -> ms < 5 * 60_000L
            VideoSearchDurationFilter.LONG_10M_PLUS -> ms >= 10 * 60_000L
        }
    }

    private fun normalizeUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return when {
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("http://") -> "https://${trimmed.removePrefix("http://")}"
            trimmed.startsWith("https://") -> trimmed
            else -> null
        }
    }

    /**
     * Lightweight RFC-8259 JSON parser avoiding Android `org.json` stubs.
     */
    private class JsonReaderLite(private val src: String) {
        private var pos = 0

        @Suppress("UNCHECKED_CAST")
        fun parseObject(): Map<String, Any?>? {
            skipWhitespace()
            return readValue() as? Map<String, Any?>
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun readValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> readBoolean()
                'n' -> readNull()
                else -> readNumber()
            }
        }

        private fun readObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            pos++ // '{'
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                if (pos >= src.length || src[pos] != '"') break
                val key = readString()
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') break
                pos++ // ':'
                val value = readValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun readArray(): List<Any?> {
            val list = ArrayList<Any?>()
            pos++ // '['
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(readValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun readString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) break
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
                                if (pos + 4 <= src.length) {
                                    val hex = src.substring(pos, pos + 4)
                                    pos += 4
                                    hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun readBoolean(): Boolean {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else {
                pos += 5
                false
            }
        }

        private fun readNull(): Any? {
            if (src.startsWith("null", pos)) pos += 4
            return null
        }

        private fun readNumber(): Number {
            val start = pos
            while (pos < src.length) {
                val c = src[pos]
                if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                    pos++
                } else {
                    break
                }
            }
            val token = src.substring(start, pos)
            return token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0L
        }
    }
}
