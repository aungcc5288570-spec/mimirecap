package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

sealed interface NaraVoiceDownloadState {
    val voiceId: String

    data class NotDownloaded(override val voiceId: String) : NaraVoiceDownloadState

    data class Downloading(
        override val voiceId: String,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val currentFileLabel: String,
    ) : NaraVoiceDownloadState

    data class Ready(
        override val voiceId: String,
        val totalBytes: Long,
        val fileCount: Int,
    ) : NaraVoiceDownloadState

    data class Error(
        override val voiceId: String,
        val message: String,
    ) : NaraVoiceDownloadState
}

data class NaraVoiceArtifacts(
    val voiceId: String,
    val rootRepoDir: File,
    val voiceDir: File,
    val encoderFile: File?,
    val decoderFile: File?,
    val monolithicModelFile: File?,
    val voiceJsonFile: File?,
    val configJsonFile: File?,
) {
    val hasVoiceJson: Boolean
        get() = voiceJsonFile?.let { file ->
            file.exists() && file.length() > 16L && !NaraMiniModelManager.looksLikeHtmlOrErrorText(file)
        } == true

    val hasNoBadExternalData: Boolean
        get() {
            val dataFiles = runCatching {
                voiceDir.listFiles()?.filter { it.isFile && it.name.endsWith(".onnx.data", ignoreCase = true) }.orEmpty()
            }.getOrDefault(emptyList())
            return dataFiles.none { it.length() <= 16L || NaraMiniModelManager.looksLikeHtmlOrErrorText(it) }
        }

    val isSplitKokoroReady: Boolean
        get() = encoderFile?.let { NaraMiniModelManager.isLikelyValidOnnxFile(it) } == true &&
            decoderFile?.let { NaraMiniModelManager.isLikelyValidOnnxFile(it) } == true &&
            hasVoiceJson &&
            hasNoBadExternalData

    val isMonolithicReady: Boolean
        get() = monolithicModelFile?.let { NaraMiniModelManager.isLikelyValidOnnxFile(it) } == true &&
            hasVoiceJson &&
            hasNoBadExternalData

    val isComplete: Boolean
        get() = isSplitKokoroReady || isMonolithicReady
}

private data class HfTreeEntry(
    val path: String,
    val type: String,
    val size: Long,
)

/**
 * Manages Hugging Face `YeeNyunn/nara-mini-v1` offline model assets inside
 * `context.filesDir/nara_mini_v1/`:
 * - Discovers files dynamically via Hugging Face model tree API
 * - Downloads shared `config.json` + optional lexicons and voice-specific ONNX + `voice.json`
 *   (falling back to `packages/nara-mini-1-<voice>.nara` ZIP bundle if `onnx/<voice>` is absent)
 * - Streams directly to `.tmp` files with HTTP Range resume, cancellation, and storage cleanup
 */
class NaraMiniModelManager private constructor(
    context: Context,
    baseClient: OkHttpClient,
) {
    private val appContext = context.applicationContext
    private val rootDir: File by lazy {
        File(appContext.filesDir, ROOT_DIR_NAME).apply {
            runCatching { mkdirs() }
        }
    }

    private val downloadClient: OkHttpClient = baseClient.newBuilder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val cancelledVoices = ConcurrentHashMap.newKeySet<String>()
    private val sessionCloseListeners = ConcurrentHashMap.newKeySet<(String) -> Unit>()

    private val _downloadStates = MutableStateFlow<Map<String, NaraVoiceDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, NaraVoiceDownloadState>> = _downloadStates.asStateFlow()

    init {
        runCatching { refreshAllStates() }
    }

    fun registerOnVoiceDeletedListener(listener: (String) -> Unit) {
        sessionCloseListeners += listener
    }

    fun refreshAllStates(): Map<String, NaraVoiceDownloadState> {
        val next = LinkedHashMap<String, NaraVoiceDownloadState>()
        SUPPORTED_VOICES.forEach { voiceId ->
            val current = _downloadStates.value[voiceId]
            if (current is NaraVoiceDownloadState.Downloading && activeCalls.containsKey(voiceId)) {
                next[voiceId] = current
            } else {
                next[voiceId] = runCatching { inspectDiskState(voiceId) }
                    .getOrElse { NaraVoiceDownloadState.NotDownloaded(voiceId) }
            }
        }
        _downloadStates.value = next
        return next
    }

    fun getReadyVoices(): Set<String> {
        return SUPPORTED_VOICES.filter { resolveArtifacts(it).isComplete }.toSet()
    }

    fun isVoiceReady(voiceId: String): Boolean = resolveArtifacts(voiceId).isComplete

    fun getRootRepoDir(): File = rootDir

    fun resolveArtifacts(voiceId: String): NaraVoiceArtifacts {
        val cleanVoice = sanitizeVoiceId(voiceId)
        val voiceDir = File(rootDir, "voices/$cleanVoice")
        val allVoiceFiles = runCatching {
            voiceDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") }.orEmpty()
        }.getOrDefault(emptyList())

        val encoderFile = allVoiceFiles.firstOrNull {
            it.name.endsWith(".onnx", ignoreCase = true) && it.name.contains("encoder", ignoreCase = true)
        }
        val decoderCandidates = allVoiceFiles.filter {
            it.name.endsWith(".onnx", ignoreCase = true) && it.name.contains("decoder", ignoreCase = true)
        }
        val decoderFile = decoderCandidates.firstOrNull {
            it.name.contains("int8", ignoreCase = true) || it.name.contains("quant", ignoreCase = true)
        } ?: decoderCandidates.firstOrNull()

        val monolithicModelFile = allVoiceFiles.firstOrNull {
            it.name.endsWith(".onnx", ignoreCase = true) &&
                !it.name.contains("encoder", ignoreCase = true) &&
                !it.name.contains("decoder", ignoreCase = true)
        }

        val voiceJsonFile = allVoiceFiles.firstOrNull {
            it.name.equals("voice.json", ignoreCase = true)
        } ?: allVoiceFiles.firstOrNull {
            it.name.endsWith(".json", ignoreCase = true) && it.name.contains("voice", ignoreCase = true)
        }

        val configJsonFile = runCatching {
            File(rootDir, "config.json").takeIf { it.exists() && it.length() > 2L }
        }.getOrNull() ?: allVoiceFiles.firstOrNull { it.name.equals("config.json", ignoreCase = true) }

        return NaraVoiceArtifacts(
            voiceId = cleanVoice,
            rootRepoDir = rootDir,
            voiceDir = voiceDir,
            encoderFile = encoderFile,
            decoderFile = decoderFile,
            monolithicModelFile = monolithicModelFile,
            voiceJsonFile = voiceJsonFile,
            configJsonFile = configJsonFile,
        )
    }

    private fun inspectDiskState(voiceId: String): NaraVoiceDownloadState {
        val artifacts = resolveArtifacts(voiceId)
        if (!artifacts.isComplete) {
            return NaraVoiceDownloadState.NotDownloaded(voiceId)
        }
        val voiceFiles = runCatching {
            artifacts.voiceDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") }.orEmpty()
        }.getOrDefault(emptyList())
        val totalBytes = voiceFiles.sumOf { runCatching { it.length() }.getOrDefault(0L) }
        return NaraVoiceDownloadState.Ready(
            voiceId = voiceId,
            totalBytes = totalBytes,
            fileCount = voiceFiles.size,
        )
    }

    fun cancelDownload(voiceId: String) {
        val cleanVoice = sanitizeVoiceId(voiceId)
        cancelledVoices += cleanVoice
        activeCalls.remove(cleanVoice)?.cancel()
        setVoiceState(inspectDiskState(cleanVoice))
    }

    suspend fun deleteVoice(voiceId: String) = withContext(Dispatchers.IO) {
        invalidateCorruptVoice(voiceId)
    }

    fun invalidateCorruptVoice(voiceId: String) {
        val cleanVoice = sanitizeVoiceId(voiceId)
        cancelledVoices += cleanVoice
        activeCalls.remove(cleanVoice)?.cancel()
        sessionCloseListeners.forEach { listener -> runCatching { listener(cleanVoice) } }
        val voiceDir = File(rootDir, "voices/$cleanVoice")
        if (voiceDir.exists()) {
            voiceDir.deleteRecursively()
        }
        setVoiceState(NaraVoiceDownloadState.NotDownloaded(cleanVoice))
    }

    suspend fun downloadVoice(voiceId: String): Result<NaraVoiceArtifacts> = withContext(Dispatchers.IO) {
        val cleanVoice = sanitizeVoiceId(voiceId)
        cancelledVoices.remove(cleanVoice)
        val existing = resolveArtifacts(cleanVoice)
        if (existing.isComplete) {
            val ready = inspectDiskState(cleanVoice)
            setVoiceState(ready)
            return@withContext Result.success(existing)
        }

        val voiceDir = File(rootDir, "voices/$cleanVoice").apply { mkdirs() }
        setVoiceState(
            NaraVoiceDownloadState.Downloading(
                voiceId = cleanVoice,
                progress = 0.02f,
                downloadedBytes = 0L,
                totalBytes = 0L,
                currentFileLabel = "Preparing Nara Mini $cleanVoice...",
            )
        )

        return@withContext runCatching {
            val rootEntries = fetchRepoTree("")
            ensureNotCancelled(cleanVoice)

            // 1. Download shared config + any lexicon/rule/vocab JSON files at repo root
            val sharedJsonEntries = rootEntries.filter { entry ->
                entry.type == "file" && (
                    entry.path.equals("config.json", ignoreCase = true) ||
                        entry.path.equals("vocab.json", ignoreCase = true) ||
                        entry.path.equals("tokens.json", ignoreCase = true) ||
                        entry.path.equals("tokenizer.json", ignoreCase = true) ||
                        entry.path.contains("lexicon", ignoreCase = true) ||
                        entry.path.contains("exception", ignoreCase = true) ||
                        entry.path.contains("rules", ignoreCase = true)
                    ) && entry.path.endsWith(".json", ignoreCase = true)
            }
            for (entry in sharedJsonEntries) {
                val targetFile = File(rootDir, File(entry.path).name)
                if (!targetFile.exists() || targetFile.length() < 4L || looksLikeHtmlOrErrorText(targetFile)) {
                    downloadSingleFile(
                        voiceId = cleanVoice,
                        repoPath = entry.path,
                        destFile = targetFile,
                        label = targetFile.name,
                        completedBefore = 0L,
                        overallExpectedBytes = entry.size.coerceAtLeast(1024L),
                    )
                }
            }

            // 2. Discover voice ONNX folder (`onnx/<voice>`)
            val onnxVoiceEntries = runCatching { fetchRepoTree("onnx/$cleanVoice") }
                .getOrElse { emptyList() }
                .filter { it.type == "file" }

            if (onnxVoiceEntries.isNotEmpty()) {
                val selectedEntries = selectOptimalVoiceFiles(onnxVoiceEntries)
                val totalExpected = selectedEntries.sumOf { it.size.coerceAtLeast(1024L) }
                var completedBytes = 0L

                for (entry in selectedEntries) {
                    ensureNotCancelled(cleanVoice)
                    val localName = File(entry.path).name
                    val destFile = File(voiceDir, localName)
                    if (!destFile.exists() ||
                        (entry.size > 0L && destFile.length() != entry.size) ||
                        looksLikeHtmlOrErrorText(destFile)
                    ) {
                        downloadSingleFile(
                            voiceId = cleanVoice,
                            repoPath = entry.path,
                            destFile = destFile,
                            label = localName,
                            completedBefore = completedBytes,
                            overallExpectedBytes = totalExpected,
                        )
                    }
                    completedBytes += if (entry.size > 0L) entry.size else destFile.length()
                }
            } else {
                // Fallback: check `.nara` package archive under `packages/`
                val pkgEntries = runCatching { fetchRepoTree("packages") }.getOrElse { emptyList() }
                val pkgMatch = pkgEntries.firstOrNull { entry ->
                    entry.type == "file" &&
                        entry.path.contains(cleanVoice, ignoreCase = true) &&
                        (entry.path.endsWith(".nara", ignoreCase = true) || entry.path.endsWith(".zip", ignoreCase = true))
                } ?: throw IOException("HuggingFace repo missing files for voice '$cleanVoice'")

                val archiveFile = File(voiceDir, File(pkgMatch.path).name)
                downloadSingleFile(
                    voiceId = cleanVoice,
                    repoPath = pkgMatch.path,
                    destFile = archiveFile,
                    label = archiveFile.name,
                    completedBefore = 0L,
                    overallExpectedBytes = pkgMatch.size.coerceAtLeast(1024L),
                )
                extractNaraArchive(archiveFile, voiceDir)
                archiveFile.delete()
            }

            val artifacts = resolveArtifacts(cleanVoice)
            if (!artifacts.isComplete) {
                throw IOException("Downloaded files for '$cleanVoice' are incomplete (missing ONNX or voice.json)")
            }
            setVoiceState(inspectDiskState(cleanVoice))
            artifacts
        }.onFailure { err ->
            if (err is CancellationException || cancelledVoices.contains(cleanVoice)) {
                setVoiceState(inspectDiskState(cleanVoice))
            } else {
                setVoiceState(
                    NaraVoiceDownloadState.Error(
                        voiceId = cleanVoice,
                        message = err.message ?: "Nara Mini download failed",
                    )
                )
            }
        }
    }

    private fun selectOptimalVoiceFiles(entries: List<HfTreeEntry>): List<HfTreeEntry> {
        val result = mutableListOf<HfTreeEntry>()
        val encoders = entries.filter { it.path.endsWith(".onnx", ignoreCase = true) && it.path.contains("encoder", ignoreCase = true) }
        val decoders = entries.filter { it.path.endsWith(".onnx", ignoreCase = true) && it.path.contains("decoder", ignoreCase = true) }
        val otherOnnx = entries.filter {
            it.path.endsWith(".onnx", ignoreCase = true) &&
                !it.path.contains("encoder", ignoreCase = true) &&
                !it.path.contains("decoder", ignoreCase = true)
        }
        val metadataFiles = entries.filter {
            it.path.endsWith(".json", ignoreCase = true) ||
                it.path.endsWith(".onnx.data", ignoreCase = true)
        }

        if (encoders.isNotEmpty() && decoders.isNotEmpty()) {
            // Prefer FP32 encoder + INT8 quantized decoder if present for fast mobile inference & smaller download
            val bestEncoder = encoders.firstOrNull { !it.path.contains("fp16", ignoreCase = true) } ?: encoders.first()
            val bestDecoder = decoders.firstOrNull {
                it.path.contains("int8", ignoreCase = true) || it.path.contains("quant", ignoreCase = true)
            } ?: decoders.first()
            result += bestEncoder
            result += bestDecoder
        } else if (otherOnnx.isNotEmpty()) {
            val bestMonolithic = otherOnnx.firstOrNull {
                it.path.contains("int8", ignoreCase = true) || it.path.contains("quant", ignoreCase = true)
            } ?: otherOnnx.first()
            result += bestMonolithic
        } else {
            result += entries.filter { it.path.endsWith(".onnx", ignoreCase = true) }
        }

        result += metadataFiles
        return result.distinctBy { it.path }
    }

    private fun fetchRepoTree(subPath: String): List<HfTreeEntry> {
        val cleanSub = subPath.trim('/')
        var lastError: Throwable? = null
        for (apiBase in listOf(HF_API_BASE, HF_MIRROR_API_BASE)) {
            val apiUrl = if (cleanSub.isEmpty()) {
                "$apiBase/tree/main"
            } else {
                "$apiBase/tree/main/$cleanSub"
            }
            val req = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            val attempt = runCatching {
                downloadClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IOException("HuggingFace HTTP ${resp.code} listing $cleanSub")
                    }
                    val arr = JSONArray(body)
                    val list = ArrayList<HfTreeEntry>(arr.length())
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val path = obj.optString("path", "").trim()
                        val type = obj.optString("type", "").trim()
                        val size = obj.optLong("size", 0L)
                        if (path.isNotEmpty()) {
                            list += HfTreeEntry(path = path, type = type, size = size)
                        }
                    }
                    list
                }
            }
            attempt.getOrNull()?.let { return it }
            lastError = attempt.exceptionOrNull()
        }
        throw (lastError as? IOException ?: IOException(lastError?.message ?: "HuggingFace tree failed", lastError))
    }

    private fun downloadSingleFile(
        voiceId: String,
        repoPath: String,
        destFile: File,
        label: String,
        completedBefore: Long,
        overallExpectedBytes: Long,
    ) {
        ensureNotCancelled(voiceId)
        destFile.parentFile?.mkdirs()
        val tmpFile = File(destFile.parentFile, "${destFile.name}.tmp")
        var lastError: Throwable? = null
        val trimmedPath = repoPath.trimStart('/')

        for (resolveBase in listOf(HF_RESOLVE_BASE, HF_MIRROR_RESOLVE_BASE)) {
            ensureNotCancelled(voiceId)
            val existingBytes = if (tmpFile.exists()) tmpFile.length() else 0L
            val encodedUrl = "$resolveBase/$trimmedPath"
            val reqBuilder = Request.Builder()
                .url(encodedUrl)
                .header("User-Agent", USER_AGENT)
                .get()
            if (existingBytes > 0L) {
                reqBuilder.header("Range", "bytes=$existingBytes-")
            }

            val call = downloadClient.newCall(reqBuilder.build())
            activeCalls[voiceId] = call
            val attempt = runCatching {
                call.execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        if (resp.code == 416 && existingBytes > 0L) {
                            tmpFile.delete()
                        }
                        throw IOException("HTTP ${resp.code} downloading $label")
                    }
                    val isResumed = resp.code == 206 && existingBytes > 0L
                    val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.US)
                    if (contentType.contains("text/html")) {
                        runCatching { tmpFile.delete() }
                        throw IOException("Server returned HTML page instead of $label")
                    }
                    val body = resp.body ?: throw IOException("Empty response body for $label")
                    val bodyRemaining = body.contentLength().coerceAtLeast(0L)
                    val fileTotal = if (isResumed && bodyRemaining > 0L) existingBytes + bodyRemaining else bodyRemaining
                    val denom = maxOf(overallExpectedBytes, completedBefore + fileTotal, 1L)

                    var writtenForFile = if (isResumed) existingBytes else 0L
                    var lastUiUpdateMs = 0L

                    FileOutputStream(tmpFile, isResumed).use { fos ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                ensureNotCancelled(voiceId)
                                val read = input.read(buffer)
                                if (read <= 0) break
                                fos.write(buffer, 0, read)
                                writtenForFile += read
                                val now = System.currentTimeMillis()
                                if (now - lastUiUpdateMs >= 120L) {
                                    lastUiUpdateMs = now
                                    val overallDone = completedBefore + writtenForFile
                                    val frac = (overallDone.toFloat() / denom.toFloat()).coerceIn(0.02f, 0.99f)
                                    setVoiceState(
                                        NaraVoiceDownloadState.Downloading(
                                            voiceId = voiceId,
                                            progress = frac,
                                            downloadedBytes = overallDone,
                                            totalBytes = denom,
                                            currentFileLabel = label,
                                        )
                                    )
                                }
                            }
                        }
                    }
                    if (!validateDownloadedFile(tmpFile, destFile.name)) {
                        runCatching { tmpFile.delete() }
                        throw IOException("Downloaded file $label failed integrity verification")
                    }
                    if (destFile.exists()) destFile.delete()
                    if (!tmpFile.renameTo(destFile)) {
                        tmpFile.copyTo(destFile, overwrite = true)
                        tmpFile.delete()
                    }
                }
            }
            activeCalls.remove(voiceId, call)
            if (attempt.isSuccess) return
            val err = attempt.exceptionOrNull()
            if (err is CancellationException || cancelledVoices.contains(voiceId)) {
                throw (err ?: CancellationException("Download cancelled for $voiceId"))
            }
            lastError = err
        }
        throw (lastError as? IOException ?: IOException(lastError?.message ?: "Failed downloading $label", lastError))
    }

    private fun validateDownloadedFile(file: File, targetFileName: String): Boolean {
        if (!file.exists() || file.length() <= 16L) return false
        if (looksLikeHtmlOrErrorText(file)) return false
        val lower = targetFileName.lowercase(Locale.US)
        if (lower.endsWith(".json")) {
            return runCatching {
                val raw = file.readText().trim()
                if (raw.startsWith("{")) {
                    org.json.JSONObject(raw)
                    true
                } else if (raw.startsWith("[")) {
                    JSONArray(raw)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
        if (lower.endsWith(".onnx")) {
            return isLikelyValidOnnxFile(file)
        }
        if (lower.endsWith(".onnx.data")) {
            return file.length() > 16L && !looksLikeHtmlOrErrorText(file)
        }
        return true
    }

    private fun extractNaraArchive(archiveFile: File, voiceDir: File) {
        val canonicalRoot = rootDir.canonicalFile
        val canonicalVoice = voiceDir.canonicalFile
        ZipInputStream(archiveFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val safeName = File(entry.name).name
                    if (safeName.isNotEmpty() && !safeName.startsWith(".") && !safeName.contains("..")) {
                        val isSharedConfig = safeName.equals("config.json", ignoreCase = true) ||
                            safeName.contains("lexicon", ignoreCase = true)
                        val baseDir = if (isSharedConfig) canonicalRoot else canonicalVoice
                        val target = File(baseDir, safeName).canonicalFile
                        if (target.path.startsWith(baseDir.path + File.separator)) {
                            target.parentFile?.mkdirs()
                            FileOutputStream(target).use { out -> zis.copyTo(out) }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun ensureNotCancelled(voiceId: String) {
        if (cancelledVoices.contains(voiceId)) {
            throw CancellationException("Download cancelled for $voiceId")
        }
    }

    private fun setVoiceState(state: NaraVoiceDownloadState) {
        _downloadStates.update { current ->
            val mutable = current.toMutableMap()
            mutable[state.voiceId] = state
            mutable
        }
    }

    companion object {
        const val HF_REPO_ID = "YeeNyunn/nara-mini-v1"
        private const val HF_API_BASE = "https://huggingface.co/api/models/$HF_REPO_ID"
        private const val HF_RESOLVE_BASE = "https://huggingface.co/$HF_REPO_ID/resolve/main"
        private const val HF_MIRROR_API_BASE = "https://hf-mirror.com/api/models/$HF_REPO_ID"
        private const val HF_MIRROR_RESOLVE_BASE = "https://hf-mirror.com/$HF_REPO_ID/resolve/main"
        private const val ROOT_DIR_NAME = "nara_mini_v1"
        private const val USER_AGENT = "MiniRecapStudio-Android/1.0"

        val SUPPORTED_VOICES = listOf("shoon", "thazin", "ko-banyar", "htet-myat")

        @Volatile
        private var instance: NaraMiniModelManager? = null

        fun getInstance(context: Context, okHttpClient: OkHttpClient = OkHttpClient()): NaraMiniModelManager {
            return instance ?: synchronized(this) {
                instance ?: NaraMiniModelManager(context.applicationContext, okHttpClient).also {
                    instance = it
                }
            }
        }

        fun sanitizeVoiceId(raw: String): String {
            val clean = raw.trim().lowercase(Locale.US)
            return if (clean in SUPPORTED_VOICES) clean else "shoon"
        }

        fun formatMegabytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            return String.format(Locale.US, "%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
        }

        fun looksLikeHtmlOrErrorText(file: File): Boolean {
            if (!file.exists() || !file.isFile || file.length() <= 0L) return true
            return runCatching {
                val headBuf = ByteArray(minOf(128L, file.length()).toInt())
                file.inputStream().use { it.read(headBuf) }
                val head = String(headBuf, Charsets.UTF_8).trimStart().lowercase(Locale.US)
                head.startsWith("<!doctype") ||
                    head.startsWith("<html") ||
                    head.startsWith("<?xml") ||
                    head.startsWith("<head") ||
                    head.startsWith("<body") ||
                    head.startsWith("entry not found")
            }.getOrDefault(true)
        }

        fun isLikelyValidOnnxFile(file: File): Boolean {
            if (!file.exists() || !file.isFile || file.length() <= 4096L) return false
            if (looksLikeHtmlOrErrorText(file)) return false
            return runCatching {
                val headBuf = ByteArray(minOf(32L, file.length()).toInt())
                file.inputStream().use { it.read(headBuf) }
                val text = String(headBuf, Charsets.UTF_8).trimStart()
                // Reject plain JSON/text error responses saved with .onnx extension
                !text.startsWith("{") && !text.startsWith("[")
            }.getOrDefault(false)
        }

        fun isValidVoiceJsonContent(jsonText: String): Boolean {
            val trimmed = jsonText.trim()
            if (trimmed.isEmpty() || !trimmed.startsWith("{")) return false
            return runCatching {
                val obj = org.json.JSONObject(trimmed)
                obj.has("style_vectors") ||
                    obj.has("styles") ||
                    obj.has("style") ||
                    obj.has("voice") ||
                    obj.has("vectors") ||
                    obj.has("bins") ||
                    obj.has("vocab")
            }.getOrDefault(false)
        }
    }
}
