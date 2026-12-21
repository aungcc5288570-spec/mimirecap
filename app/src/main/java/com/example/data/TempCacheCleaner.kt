package com.example.data

import java.io.File

/**
 * Safely prunes orphaned temporary media caches (freeze frame PNGs, per-cue WAVs,
 * and mic clone samples) by age and total directory size while skipping any active paths.
 */
object TempCacheCleaner {

    const val DEFAULT_MAX_AGE_MS = 24L * 60L * 60L * 1_000L // 24 hours
    const val DEFAULT_MAX_DIR_BYTES = 64L * 1024L * 1024L   // 64 MB per cache folder

    private val TARGET_CACHE_SUBDIRS = listOf(
        "freeze_frames",
        "voice_batch_cues",
        "mic_clone_samples",
    )

    fun pruneTempMediaCaches(
        cacheDir: File,
        nowMs: Long = System.currentTimeMillis(),
        maxAgeMs: Long = DEFAULT_MAX_AGE_MS,
        maxDirBytes: Long = DEFAULT_MAX_DIR_BYTES,
        protectedPaths: Set<String> = emptySet(),
    ): Int {
        var deletedCount = 0
        for (dirName in TARGET_CACHE_SUBDIRS) {
            val dir = File(cacheDir, dirName)
            if (!dir.exists() || !dir.isDirectory) continue
            deletedCount += pruneSingleDirectory(
                dir = dir,
                nowMs = nowMs,
                maxAgeMs = maxAgeMs,
                maxDirBytes = maxDirBytes,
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
