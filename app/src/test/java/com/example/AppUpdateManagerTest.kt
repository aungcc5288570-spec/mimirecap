package com.example

import com.example.data.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun parseGitHubReleaseJson_extractsVersionNotesAndApkAsset() {
        val sampleJson = """
            {
              "tag_name": "v1.0.2",
              "draft": false,
              "body": "- Gemini Native AI Voices added\n- Faster Myanmar Dubbing Sync",
              "assets": [
                {
                  "name": "checksums.txt",
                  "size": 128,
                  "browser_download_url": "https://github.com/aungcc5/mimirecap/releases/download/v1.0.2/checksums.txt"
                },
                {
                  "name": "app-debug.apk",
                  "size": 45678912,
                  "browser_download_url": "https://github.com/aungcc5/mimirecap/releases/download/v1.0.2/app-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateManager.parseGitHubReleaseJson(sampleJson)
        assertNotNull(parsed)
        requireNotNull(parsed)
        assertEquals("v1.0.2", parsed.tagName)
        assertEquals("v1.0.2", parsed.displayVersion)
        assertEquals(
            "- Gemini Native AI Voices added\n- Faster Myanmar Dubbing Sync",
            parsed.releaseNotes,
        )
        assertEquals(
            "https://github.com/aungcc5/mimirecap/releases/download/v1.0.2/app-debug.apk",
            parsed.apkDownloadUrl,
        )
        assertEquals("app-debug.apk", parsed.apkFileName)
        assertEquals(45678912L, parsed.apkSizeBytes)
    }

    @Test
    fun parseGitHubReleaseJson_skipsDraftAndMissingApk() {
        val draftJson = """
            {
              "tag_name": "v1.0.3",
              "draft": true,
              "body": "Draft",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 1000,
                  "browser_download_url": "https://example.com/app-debug.apk"
                }
              ]
            }
        """.trimIndent()
        assertNull(AppUpdateManager.parseGitHubReleaseJson(draftJson))

        val noApkJson = """
            {
              "tag_name": "v1.0.3",
              "draft": false,
              "body": "Source only",
              "assets": [
                {
                  "name": "notes.zip",
                  "size": 500,
                  "browser_download_url": "https://example.com/notes.zip"
                }
              ]
            }
        """.trimIndent()
        assertNull(AppUpdateManager.parseGitHubReleaseJson(noApkJson))
    }

    @Test
    fun isRemoteVersionNewer_comparesSemVerAccurately() {
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v1.0.2", "1.0"))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v1.0.2", "1.0.0"))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("1.1.0", "1.0.9"))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v2.0.0", "v1.9.9"))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v1.0.2", "1.0.2-beta.1"))

        assertFalse(AppUpdateManager.isRemoteVersionNewer("v1.0.0", "1.0"))
        assertFalse(AppUpdateManager.isRemoteVersionNewer("v1.0", "1.0.0"))
        assertFalse(AppUpdateManager.isRemoteVersionNewer("v0.9.9", "1.0"))
        assertFalse(AppUpdateManager.isRemoteVersionNewer("invalid", "1.0"))
    }

    @Test
    fun normalizeDisplayVersion_ensuresLeadingLowercaseV() {
        assertEquals("v1.0.2", AppUpdateManager.normalizeDisplayVersion("1.0.2"))
        assertEquals("v1.0.2", AppUpdateManager.normalizeDisplayVersion("v1.0.2"))
        assertEquals("v1.0.2", AppUpdateManager.normalizeDisplayVersion("V1.0.2"))
    }
}
