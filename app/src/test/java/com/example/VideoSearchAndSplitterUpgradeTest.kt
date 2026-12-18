package com.example

import com.example.data.ManualGeminiTranslateEngine
import com.example.data.VideoPartSplitterEngine
import com.example.data.VideoSearchEngine
import com.example.model.ManualAiPromptPreset
import com.example.model.RecapTargetLanguage
import com.example.model.ScriptNarrativeTone
import com.example.model.VideoSearchPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSearchAndSplitterUpgradeTest {

    @Test
    fun parseYouTubeSearchHtml_extractsRenderersCleanly() {
        val sampleHtml = """
            <html><head><script>
            var ytInitialData = {
              "contents": {
                "twoColumnSearchResultsRenderer": {
                  "primaryContents": {
                    "sectionListRenderer": {
                      "contents": [{
                        "itemSectionRenderer": {
                          "contents": [{
                            "videoRenderer": {
                              "videoId": "dQw4w9WgXcQ",
                              "title": { "runs": [{ "text": "Action Movie Recap Full" }] },
                              "ownerText": { "runs": [{ "text": "Cinema Channel" }] },
                              "lengthText": { "simpleText": "14:25" },
                              "shortViewCountText": { "simpleText": "1.2M views" },
                              "thumbnail": { "thumbnails": [{ "url": "//i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg" }] }
                            }
                          }]
                        }
                      }]
                    }
                  }
                }
              }
            };</script></head><body></body></html>
        """.trimIndent()

        val items = VideoSearchEngine.parseYouTubeSearchHtml(sampleHtml)
        assertEquals(1, items.size)
        val first = items.first()
        assertEquals(VideoSearchPlatform.YOUTUBE, first.platform)
        assertEquals("Action Movie Recap Full", first.title)
        assertEquals("Cinema Channel", first.channelName)
        assertEquals("14:25", first.durationLabel)
        assertEquals("1.2M views", first.viewCountLabel)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", first.watchUrl)
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", first.thumbnailUrl)
    }

    @Test
    fun parseBilibiliSearchJson_stripsHighlightTagsAndNormalizesUrls() {
        val sampleJson = """
            {
              "code": 0,
              "data": {
                "result": [
                  {
                    "bvid": "BV1xx411c7mD",
                    "title": "<em class=\"keyword\">漫剧</em> 逆袭 <em>Full</em>",
                    "author": "BiliCreator",
                    "duration": "12:08",
                    "play": 254000,
                    "pic": "//i0.hdslb.com/bfs/archive/sample.jpg"
                  }
                ]
              }
            }
        """.trimIndent()

        val items = VideoSearchEngine.parseBilibiliSearchJson(sampleJson)
        assertEquals(1, items.size)
        val first = items.first()
        assertEquals(VideoSearchPlatform.BILIBILI, first.platform)
        assertEquals("漫剧 逆袭 Full", first.title)
        assertEquals("BiliCreator", first.channelName)
        assertEquals("12:08", first.durationLabel)
        assertEquals("254.0K views", first.viewCountLabel)
        assertEquals("https://www.bilibili.com/video/BV1xx411c7mD", first.watchUrl)
        assertEquals("https://i0.hdslb.com/bfs/archive/sample.jpg", first.thumbnailUrl)
    }

    @Test
    fun splitterLongPresets_supportsUpTo90MinutesAndEstimatesParts() {
        assertEquals(listOf(1, 2, 3, 4, 5, 10, 15, 20, 30, 45, 60, 90), VideoPartSplitterEngine.PRESET_LONG_MINUTES)
        val totalMs = 97 * 60_000L
        assertEquals(97, VideoPartSplitterEngine.estimatePartCountForMinutes(totalMs, 1))
        assertEquals(10, VideoPartSplitterEngine.estimatePartCountForMinutes(totalMs, 10))
        assertEquals(2, VideoPartSplitterEngine.estimatePartCountForMinutes(totalMs, 60))
        assertEquals(2, VideoPartSplitterEngine.estimatePartCountForMinutes(totalMs, 90))

        val parts60 = VideoPartSplitterEngine.buildParts(totalMs, chunkMinutes = 60)
        assertEquals(2, parts60.size)
        assertEquals(60 * 60_000L, parts60[0].endMs)
        assertEquals(totalMs, parts60[1].endMs)
    }

    @Test
    fun manualAiStandalonePrompt_includesGlossaryAndTopic() {
        val prompt = ManualGeminiTranslateEngine.buildStandaloneTopicPrompt(
            topicOrNotes = "Revenge cultivation manhwa recap episode 1",
            targetLanguage = RecapTargetLanguage.MYANMAR,
            narrativeTone = ScriptNarrativeTone.VIRAL_SUSPENSE,
            promptPreset = ManualAiPromptPreset.RECAP,
            characterGlossaryNotes = "Lin Feng = လင်းဖုန်း",
        )
        assertTrue(prompt.contains("Revenge cultivation manhwa recap episode 1"))
        assertTrue(prompt.contains("Lin Feng = လင်းဖုန်း"))
        assertTrue(prompt.contains("\"lines\""))
    }

    @Test
    fun videoSearchDurationFilter_parsesAndFiltersCorrectly() {
        assertEquals(865_000L, VideoSearchEngine.parseDurationLabelToMs("14:25"))
        assertEquals(5_045_000L, VideoSearchEngine.parseDurationLabelToMs("1:24:05"))

        val shortItem = com.example.model.VideoSearchResultItem(
            id = "s1",
            platform = VideoSearchPlatform.YOUTUBE,
            title = "Short Clip",
            channelName = "Ch",
            durationLabel = "3:10",
            viewCountLabel = "10K",
            watchUrl = "https://www.youtube.com/watch?v=short",
            thumbnailUrl = null,
        )
        val longItem = shortItem.copy(id = "l1", title = "Long Movie", durationLabel = "42:15")

        assertTrue(VideoSearchEngine.matchesDurationFilter(shortItem, com.example.model.VideoSearchDurationFilter.SHORT_UNDER_5M))
        assertTrue(!VideoSearchEngine.matchesDurationFilter(shortItem, com.example.model.VideoSearchDurationFilter.LONG_10M_PLUS))
        assertTrue(VideoSearchEngine.matchesDurationFilter(longItem, com.example.model.VideoSearchDurationFilter.LONG_10M_PLUS))
        assertTrue(!VideoSearchEngine.matchesDurationFilter(longItem, com.example.model.VideoSearchDurationFilter.SHORT_UNDER_5M))
    }

    @Test
    fun videoSearchOutcomeAndPaginationDefaults_behaveCleanly() {
        val outcome = kotlinx.coroutines.runBlocking {
            VideoSearchEngine.searchWithDiagnostics(query = "   ", platform = VideoSearchPlatform.ALL, page = 1)
        }
        assertTrue(outcome.items.isEmpty())
        assertTrue(!outcome.youtubeFailed)
        assertTrue(!outcome.bilibiliFailed)

        val uiState = com.example.model.VideoSearchUiState()
        assertEquals(1, uiState.currentPage)
        assertTrue(!uiState.isLoadingMore)
        assertTrue(!uiState.canLoadMore)

        val downloadState = com.example.model.UrlDirectDownloadState()
        assertTrue(!downloadState.isDownloading)
        assertTrue(!downloadState.isSaved)
        assertEquals(0f, downloadState.progress)
    }
}
