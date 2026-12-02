package com.example

import com.example.data.UrlMetadataAndCaptionExtractor
import com.example.data.UrlVideoDownloader
import com.example.model.EpisodeSplitterState
import com.example.model.SplitterPreviewTarget
import com.example.model.UrlSourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitterUrlVideoTest {

    @Test
    fun `extractBalancedJsonObject isolates nested streamingData formats in ytInitialPlayerResponse`() {
        val html = """
            <html><script>var ytInitialPlayerResponse = {"videoDetails":{"title":"Action Recap","lengthSeconds":"620"},"streamingData":{"formats":[{"itag":22,"mimeType":"video/mp4","url":"https://r1---sn.googlevideo.com/videoplayback?itag=22"}]}};</script></html>
        """.trimIndent()

        val json = UrlMetadataAndCaptionExtractor.extractBalancedJsonObject(
            html,
            "var ytInitialPlayerResponse = ",
        )
        assertNotNull(json)
        assertTrue(json!!.contains("\"itag\":22"))
        assertTrue(json.contains("videoplayback?itag=22"))
    }

    @Test
    fun `parseHtmlPageMetadata extracts embedded progressive mp4 and skips blob urls`() {
        val html = """
            <html>
              <head>
                <meta property="og:title" content="Sample Film Clip" />
                <meta property="og:image" content="/thumb/poster.jpg" />
              </head>
              <body>
                <video src="blob:https://example.com/1234-5678"></video>
                <video>
                  <source src="https://cdn.example.com/streams/master.m3u8" type="application/x-mpegURL" />
                  <source src="/media/movie_720p.mp4?token=xyz" type="video/mp4" />
                </video>
              </body>
            </html>
        """.trimIndent()

        val meta = UrlMetadataAndCaptionExtractor.parseHtmlPageMetadata("https://example.com/watch/12", html)
        assertEquals(UrlSourceKind.DIRECT_VIDEO, meta.sourceKind)
        assertEquals("https://example.com/media/movie_720p.mp4?token=xyz", meta.playableVideoUrl)
        assertEquals("https://example.com/thumb/poster.jpg", meta.thumbnailUrl)
        assertTrue(meta.playableVideoHeaders.containsKey("User-Agent"))
    }

    @Test
    fun `extractEmbeddedVideoUrlFromHtml decodes escaped social json playable url`() {
        val html = """
            <html>
              <head><meta property="og:title" content="Reel Video" /></head>
              <body>
                <script>
                  var config = {"playable_url_quality_hd":"https:\/\/video.cdn.example.net\/v\/hd_clip.mp4?efg=123\u0026oe=999"};
                </script>
              </body>
            </html>
        """.trimIndent()

        val extracted = UrlMetadataAndCaptionExtractor.extractEmbeddedVideoUrlFromHtml("https://social.example.com/r/1", html)
        assertEquals("https://video.cdn.example.net/v/hd_clip.mp4?efg=123&oe=999", extracted)
    }

    @Test
    fun `extractEmbeddedVideoUrlFromHtml extracts opengraph og video secure url`() {
        val html = """
            <html>
              <head>
                <meta property="og:video:secure_url" content="https://cdn.example.com/video/clip.mp4?hd=1" />
              </head>
            </html>
        """.trimIndent()

        val extracted = UrlMetadataAndCaptionExtractor.extractEmbeddedVideoUrlFromHtml("https://example.com/v/1", html)
        assertEquals("https://cdn.example.com/video/clip.mp4?hd=1", extracted)
    }

    @Test
    fun `url video downloader hls check and splitter playable state flag work properly`() {
        assertTrue(UrlVideoDownloader.isHlsManifestUrl("https://cdn.example.com/live/index.m3u8?auth=1"))
        assertTrue(UrlVideoDownloader.isHlsManifestUrl("https://cdn.example.com/playlist.m3u"))
        assertFalse(UrlVideoDownloader.isHlsManifestUrl("https://cdn.example.com/videos/episode1.mp4?download=1"))

        val emptyState = EpisodeSplitterState()
        assertFalse(emptyState.hasPlayableSource)

        val streamUrl = "https://cdn.example.com/videos/episode1.mp4"
        val urlStreamState = EpisodeSplitterState(
            playableStreamUrl = streamUrl,
            playableStreamHeaders = mapOf("User-Agent" to "UA"),
            totalDurationMs = 300_000L,
        )
        assertTrue(urlStreamState.hasPlayableSource)

        val previewTarget = SplitterPreviewTarget(
            partNumber = 1,
            title = "Part 1",
            startMs = 0L,
            endMs = 180_000L,
            sourceHeaders = mapOf("User-Agent" to "UA"),
        )
        assertEquals("UA", previewTarget.sourceHeaders["User-Agent"])
        assertNull(previewTarget.exportedFilePath)
    }
}
