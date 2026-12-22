package com.example.data

import java.io.File

/**
 * Safely prunes orphaned temporary media caches (freeze frame PNGs, per-cue WAVs,
 * and mic clone samples) by age and total directory size while skipping any active paths.
 */
object TempCacheCleaner {

    data class CacheFolderPolicy(
        val dirName: String,
        val maxAgeMs: Long,
        val maxDirBytes: Long,
    )

    const val DEFAULT_MAX_AGE_MS = 24L * 60L * 60L * 1_000L // 24 hours
    const val DEFAULT_MAX_DIR_BYTES = 64L * 1024L * 1024L   // 64 MB per small cache folder
    const val MEDIA_MAX_AGE_MS = 48L * 60L * 60L * 1_000L   // 48 hours for audio/export outputs
    const val AUDIO_MAX_DIR_BYTES = 128L * 1024L * 1024L    // 128 MB
    const val VIDEO_MAX_DIR_BYTES = 512L * 1024L * 1024L    // 512 MB

    val DEFAULT_CACHE_POLICIES: List<CacheFolderPolicy> = listOf(
        CacheFolderPolicy("freeze_frames", DEFAULT_MAX_AGE_MS, DEFAULT_MAX_DIR_BYTES),
        CacheFolderPolicy("voice_batch_cues", DEFAULT_MAX_AGE_MS, DEFAULT_MAX_DIR_BYTES),
        CacheFolderPolicy("mic_clone_samples", DEFAULT_MAX_AGE_MS, DEFAULT_MAX_DIR_BYTES),
        CacheFolderPolicy("clone_tmp", DEFAULT_MAX_AGE_MS, DEFAULT_MAX_DIR_BYTES),
        CacheFolderPolicy("audio_output", MEDIA_MAX_AGE_MS, AUDIO_MAX_DIR_BYTES),
        CacheFolderPolicy("neural_voice_cache", MEDIA_MAX_AGE_MS, AUDIO_MAX_DIR_BYTES),
        CacheFolderPolicy("multi_dubs", MEDIA_MAX_AGE_MS, AUDIO_MAX_DIR_BYTES),
        CacheFolderPolicy("timeline_exports", MEDIA_MAX_AGE_MS, VIDEO_MAX_DIR_BYTES),
        CacheFolderPolicy("synced_exports", MEDIA_MAX_AGE_MS, VIDEO_MAX_DIR_BYTES),
        CacheFolderPolicy("video_proxies", MEDIA_MAX_AGE_MS, VIDEO_MAX_DIR_BYTES),
        CacheFolderPolicy("url_downloads", MEDIA_MAX_AGE_MS, VIDEO_MAX_DIR_BYTES),
        CacheFolderPolicy("comic_pdf_videos", MEDIA_MAX_AGE_MS, VIDEO_MAX_DIR_BYTES),
    )

    fun pruneTempMediaCaches(
        cacheDir: File,
        nowMs: Long = System.currentTimeMillis(),
        maxAgeMs: Long? = null,
        maxDirBytes: Long? = null,
        protectedPaths: Set<String> = emptySet(),
        policies: List<CacheFolderPolicy> = DEFAULT_CACHE_POLICIES,
    ): Int {
        var deletedCount = 0
        for (policy in policies) {
            val dir = File(cacheDir, policy.dirName)
            if (!dir.exists() || !dir.isDirectory) continue
            deletedCount += pruneSingleDirectory(
                dir = dir,
                nowMs = nowMs,
                maxAgeMs = maxAgeMs ?: policy.maxAgeMs,
                maxDirBytes = maxDirBytes ?: policy.maxDirBytes,
                protectedPaths = protectedPaths,
            )
        }
        return deletedCount
    }

    internal fun pruneSingleDirectory(
        dir: File,
        nowMs: Long = System.currentTimeMillis(),
        maxAgeMs: Long = DEFAULT_MAX_AGE_MS,
        maxDirBytes: Long = DEFAULT_MAX_DIR_BYTES,
        protectedPaths: Set<String> = emptySet(),
    ): Int {
        val files = dir.listFiles()?.filter { it.isFile } ?: return 0
        var deleted = 0

        // Pass 1: delete files older than maxAgeMs unless protected
        val remaining = mutableListOf<File>()
        for (file in files) {
            val isProtected = protectedPaths.contains(file.absolutePath)
            val ageMs = (nowMs - file.lastModified()).coerceAtLeast(0L)
            if (!isProtected && maxAgeMs > 0L && ageMs > maxAgeMs) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    deleted++
                } else {
                    remaining += file
                }
            } else {
                remaining += file
            }
        }

        // Pass 2: enforce maxDirBytes cap oldest-first (LRU approximation)
        var totalBytes = remaining.sumOf { it.length() }
        if (totalBytes > maxDirBytes && maxDirBytes >= 0L) {
            val oldestFirst = remaining.sortedBy { it.lastModified() }
            for (file in oldestFirst) {
                if (totalBytes <= maxDirBytes) break
                if (protectedPaths.contains(file.absolutePath)) continue
                val size = file.length()
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    totalBytes -= size
                    deleted++
                }
            }
        }
        return deleted
    }
}
