package com.example

import com.example.data.AppUpdateManager
import com.example.model.AppUpdateCheckResult
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AppUpdateManagerTest {

    @Test
    fun constants_pointToPublicSpecRepoLatestAndListEndpoints() {
        assertEquals(
            "https://api.github.com/repos/aungcc5288570-spec/mimirecap/releases/latest",
            AppUpdateManager.GITHUB_LATEST_RELEASE_URL,
        )
        assertEquals(
            "https://api.github.com/repos/aungcc5288570-spec/mimirecap/releases",
            AppUpdateManager.GITHUB_RELEASES_LIST_URL,
        )
    }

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
                  "browser_download_url": "https://github.com/aungcc5288570-spec/mimirecap/releases/download/v1.0.2/checksums.txt"
                },
                {
                  "name": "app-debug.apk",
                  "size": 45678912,
                  "browser_download_url": "https://github.com/aungcc5288570-spec/mimirecap/releases/download/v1.0.2/app-debug.apk"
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
            "https://github.com/aungcc5288570-spec/mimirecap/releases/download/v1.0.2/app-debug.apk",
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
    fun isRemoteVersionNewer_comparesSemVerAndVersionCodeAccurately() {
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v1.0.2", "1.0"))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v1.0.2", "1.0.0"))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("1.1.0", "1.0.9"))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v2.0.0", "v1.9.9"))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v1.0.2", "1.0.2-beta.1"))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v1.0.0+5", "1.0", currentVersionCode = 1))

        assertFalse(AppUpdateManager.isRemoteVersionNewer("v1.0.0+3", "1.0", currentVersionCode = 5))
        assertFalse(AppUpdateManager.isRemoteVersionNewer("v1.0.0", "1.0"))
        assertFalse(AppUpdateManager.isRemoteVersionNewer("v1.0", "1.0.0"))
        assertFalse(AppUpdateManager.isRemoteVersionNewer("v0.9.9", "1.0"))
        assertFalse(AppUpdateManager.isRemoteVersionNewer("invalid", "1.0"))
        assertFalse(AppUpdateManager.isRemoteVersionNewer("v1.0.21", "1.0.21", currentVersionCode = 21))
        assertFalse(AppUpdateManager.isRemoteVersionNewer("v1.0.21", "1.0.22", currentVersionCode = 22))
        assertTrue(AppUpdateManager.isRemoteVersionNewer("v1.0.22", "1.0.21", currentVersionCode = 21))
    }

    @Test
    fun normalizeDisplayVersion_ensuresLeadingLowercaseV() {
        assertEquals("v1.0.2", AppUpdateManager.normalizeDisplayVersion("1.0.2"))
        assertEquals("v1.0.2", AppUpdateManager.normalizeDisplayVersion("v1.0.2"))
        assertEquals("v1.0.2", AppUpdateManager.normalizeDisplayVersion("V1.0.2"))
    }

    @Test
    fun checkLatestReleaseDetailedBlocking_distinguishesUpdateUpToDateMissingApkAndErrors() {
        fun managerWithHttpResponse(code: Int, body: String): AppUpdateManager {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("Mock HTTP $code")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                }
                .build()
            return AppUpdateManager(httpClient = client)
        }

        val newerJson = """
            {
              "tag_name": "v1.0.12",
              "draft": false,
              "html_url": "https://github.com/aungcc5288570-spec/mimirecap/releases/tag/v1.0.12",
              "body": "Latest CI build",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 12345678,
                  "browser_download_url": "https://github.com/aungcc5288570-spec/mimirecap/releases/download/v1.0.12/app-debug.apk"
                }
              ]
            }
        """.trimIndent()
        val updateResult = managerWithHttpResponse(200, newerJson)
            .checkLatestReleaseDetailedBlocking(currentVersionName = "1.0", currentVersionCode = 1)
        assertTrue(updateResult is AppUpdateCheckResult.UpdateAvailable)
        assertEquals("v1.0.12", (updateResult as AppUpdateCheckResult.UpdateAvailable).release.tagName)

        val sameVersionJson = """
            {
              "tag_name": "v1.0.0",
              "draft": false,
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 1000,
                  "browser_download_url": "https://example.com/app-debug.apk"
                }
              ]
            }
        """.trimIndent()
        val upToDateResult = managerWithHttpResponse(200, sameVersionJson)
            .checkLatestReleaseDetailedBlocking(currentVersionName = "1.0", currentVersionCode = 1)
        assertTrue(upToDateResult is AppUpdateCheckResult.UpToDate)
        assertFalse((upToDateResult as AppUpdateCheckResult.UpToDate).noReleasesPublished)

        val noApkNewerJson = """
            {
              "tag_name": "v1.0.15",
              "draft": false,
              "html_url": "https://github.com/aungcc5288570-spec/mimirecap/releases/tag/v1.0.15",
              "assets": []
            }
        """.trimIndent()
        val missingApkResult = managerWithHttpResponse(200, noApkNewerJson)
            .checkLatestReleaseDetailedBlocking(currentVersionName = "1.0", currentVersionCode = 1)
        assertTrue(missingApkResult is AppUpdateCheckResult.MissingApkAsset)

        val serverError500 = managerWithHttpResponse(500, """{"message":"Server Error"}""")
            .checkLatestReleaseDetailedBlocking(currentVersionName = "1.0", currentVersionCode = 1)
        assertTrue(serverError500 is AppUpdateCheckResult.Error)
        assertEquals(500, (serverError500 as AppUpdateCheckResult.Error).httpCode)
        assertTrue(serverError500.message.contains("Server Error"))

        val ioExceptionManager = AppUpdateManager(
            httpClient = OkHttpClient.Builder()
                .addInterceptor { throw IOException("Network unreachable") }
                .build(),
        )
        val networkErr = ioExceptionManager.checkLatestReleaseDetailedBlocking("1.0", 1)
        assertTrue(networkErr is AppUpdateCheckResult.Error)
        assertNull((networkErr as AppUpdateCheckResult.Error).httpCode)
        assertTrue(networkErr.message.contains("Network unreachable"))
    }

    @Test
    fun checkLatestReleaseDetailedBlocking_fallsBackToReleasesListOn404AndHandlesEmptyReleasesAsUpToDate() {
        val requestedUrls = mutableListOf<String>()

        fun managerWithRouting(handler: (url: String) -> Pair<Int, String>): AppUpdateManager {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val url = chain.request().url.toString()
                    requestedUrls += url
                    val (code, body) = handler(url)
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("Mock HTTP $code")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                }
                .build()
            return AppUpdateManager(httpClient = client)
        }

        // Case 1: /releases/latest returns 404, /releases returns first published release with APK
        requestedUrls.clear()
        val fallbackListJson = """
            [
              {
                "tag_name": "v1.2.0-beta.1",
                "draft": false,
                "prerelease": true,
                "html_url": "https://github.com/aungcc5288570-spec/mimirecap/releases/tag/v1.2.0-beta.1",
                "body": "First pre-release build",
                "assets": [
                  {
                    "name": "app-debug.apk",
                    "size": 25000000,
                    "browser_download_url": "https://github.com/aungcc5288570-spec/mimirecap/releases/download/v1.2.0-beta.1/app-debug.apk"
                  }
                ]
              },
              {
                "tag_name": "v1.0.5",
                "draft": false,
                "assets": []
              }
            ]
        """.trimIndent()

        val fallbackUpdate = managerWithRouting { url ->
            if (url.endsWith("/releases/latest")) {
                404 to """{"message":"Not Found"}"""
            } else {
                200 to fallbackListJson
            }
        }.checkLatestReleaseDetailedBlocking(currentVersionName = "1.0", currentVersionCode = 1)

        assertEquals(
            listOf(
                AppUpdateManager.GITHUB_LATEST_RELEASE_URL,
                AppUpdateManager.GITHUB_RELEASES_LIST_URL,
            ),
            requestedUrls,
        )
        assertTrue(fallbackUpdate is AppUpdateCheckResult.UpdateAvailable)
        assertEquals("v1.2.0-beta.1", (fallbackUpdate as AppUpdateCheckResult.UpdateAvailable).release.tagName)

        // Case 2: /releases/latest returns 404 AND /releases is empty [] -> UpToDate(noReleasesPublished = true), NO error
        requestedUrls.clear()
        val emptyReleasesResult = managerWithRouting { url ->
            if (url.endsWith("/releases/latest")) {
                404 to """{"message":"Not Found"}"""
            } else {
                200 to "[]"
            }
        }.checkLatestReleaseDetailedBlocking(currentVersionName = "1.0", currentVersionCode = 1)

        assertTrue(emptyReleasesResult is AppUpdateCheckResult.UpToDate)
        assertTrue((emptyReleasesResult as AppUpdateCheckResult.UpToDate).noReleasesPublished)

        // Case 3: Both /releases/latest and /releases return 404 -> UpToDate(noReleasesPublished = true), NO HTTP 404 error
        val double404Result = managerWithRouting {
            404 to """{"message":"Not Found"}"""
        }.checkLatestReleaseDetailedBlocking(currentVersionName = "1.0", currentVersionCode = 1)

        assertTrue(double404Result is AppUpdateCheckResult.UpToDate)
        assertTrue((double404Result as AppUpdateCheckResult.UpToDate).noReleasesPublished)
    }
}
