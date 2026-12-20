package com.example

import com.example.data.PlaceholderRecapAiRepository
import com.example.data.VideoPartSplitterEngine
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.RECAP_15_MIN_LIMIT_WARNING_MM
import com.example.model.RecapRequest
import com.example.model.RecapTargetLanguage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPartSplitterEngineTest {

    @Test
    fun buildParts_splitsTwoHourVideoIntoExact4m5m7m8mParts() {
        val twoHoursMs = 7_200_000L // 120 minutes (2 hours)

        val parts4m = VideoPartSplitterEngine.buildParts(twoHoursMs, chunkMinutes = 4)
        assertEquals(30, parts4m.size)
        assertEquals(0L, parts4m.first().startMs)
        assertEquals(240_000L, parts4m.first().endMs)
        assertEquals(twoHoursMs, parts4m.last().endMs)

        val parts5m = VideoPartSplitterEngine.buildParts(twoHoursMs, chunkMinutes = 5)
        assertEquals(24, parts5m.size)
        assertEquals(300_000L, parts5m[0].durationMs)

        val parts7m = VideoPartSplitterEngine.buildParts(twoHoursMs, chunkMinutes = 7)
        assertEquals(18, parts7m.size) // 17 * 7 = 119m + 1m tail
        assertEquals(17 * 7 * 60_000L, parts7m.last().startMs)
        assertEquals(twoHoursMs, parts7m.last().endMs)

        val parts8m = VideoPartSplitterEngine.buildParts(twoHoursMs, chunkMinutes = 8)
        assertEquals(15, parts8m.size)
        assertEquals(480_000L, parts8m[0].durationMs)
    }

    @Test
    fun buildSelectedRecapWindowsAndClips_preservesOrderAndExactSlices() {
        val twoHoursMs = 7_200_000L
        val parts5m = VideoPartSplitterEngine.buildParts(twoHoursMs, chunkMinutes = 5)
        // User selects Part 4 (15:00-20:00) and Part 10 (45:00-50:00) out of order
        val picked = listOf(parts5m[9], parts5m[3])

        val windows = VideoPartSplitterEngine.buildSelectedRecapWindows(picked)
        assertEquals(2, windows.size)
        assertEquals(900_000L, windows[0].startMs)
        assertEquals(1_200_000L, windows[0].endMs)
        assertEquals(2_700_000L, windows[1].startMs)
        assertEquals(3_000_000L, windows[1].endMs)

        val clips = VideoPartSplitterEngine.buildTimelineClipsFromParts(sourceUri = null, selectedParts = picked)
        assertEquals(2, clips.size)
        assertEquals("part_4", clips[0].id)
        assertEquals(900_000L, clips[0].sourceStartMs)
        assertEquals("part_10", clips[1].id)
        assertEquals(2_700_000L, clips[1].sourceStartMs)
    }

    @Test
    fun repository_honorsSelectedWindowsAndBuildsRelativeAlignedSrt() = runTest {
        val twoHoursMs = 7_200_000L
        val parts7m = VideoPartSplitterEngine.buildParts(twoHoursMs, chunkMinutes = 7)
        val picked = listOf(parts7m[4], parts7m[5]) // Part 5 & Part 6 = 14 minutes total
        val selectedWindows = VideoPartSplitterEngine.buildSelectedRecapWindows(picked)

        val repo = PlaceholderRecapAiRepository()
        val result = repo.generateLongFormRecap(
            request = RecapRequest.TextInput(
                text = "2 hour movie transcript sample.",
                targetLanguage = RecapTargetLanguage.MYANMAR,
                chunkWindowMinutes = 7,
                selectedWindows = selectedWindows,
            ),
            onProgressDetail = { _, _, _ -> },
        )

        assertEquals(2, result.processedChunkCount)
        assertEquals(840_000L, result.durationMs) // 14:00 (2 x 7 min parts)
        assertFalse(result.isTruncatedAtMaxLimit)
        assertTrue(result.srtCues.isNotEmpty())
        assertEquals(0L, result.srtCues.first().startMs)
        assertTrue(result.srtCues.last().endMs <= 840_000L)
    }

    @Test
    fun buildParts_supports3m5mAnd50Or60PartCounts() {
        val twoHoursMs = 7_200_000L
        val parts3m = VideoPartSplitterEngine.buildParts(twoHoursMs, chunkMinutes = 3)
        assertEquals(40, parts3m.size)
        assertEquals(180_000L, parts3m.first().durationMs)
        assertEquals(twoHoursMs, parts3m.last().endMs)

        val parts50 = VideoPartSplitterEngine.buildPartsByCount(twoHoursMs, targetPartCount = 50)
        assertEquals(50, parts50.size)
        assertEquals(0L, parts50.first().startMs)
        assertEquals(twoHoursMs, parts50.last().endMs)
        for (i in 1 until parts50.size) {
            assertEquals(parts50[i - 1].endMs, parts50[i].startMs)
        }

        val oneHourMs = 3_600_000L
        val parts60 = VideoPartSplitterEngine.buildPartsByCount(oneHourMs, targetPartCount = 60)
        assertEquals(60, parts60.size)
        assertEquals(60_000L, parts60.first().durationMs)
        assertEquals(oneHourMs, parts60.last().endMs)
    }

    @Test
    fun repository_allowsFull3HourSelectedWindowsAndCapsOver3HoursWithWarning() = runTest {
        val twoHoursMs = 7_200_000L
        val parts5m = VideoPartSplitterEngine.buildParts(twoHoursMs, chunkMinutes = 5)
        // Select 4 parts = 20 minutes (now fully allowed under 3-hour Recap limit)
        val picked20m = parts5m.take(4)
        val selected20mWindows = VideoPartSplitterEngine.buildSelectedRecapWindows(picked20m)

        val repo = PlaceholderRecapAiRepository()
        val result20m = repo.generateLongFormRecap(
            request = RecapRequest.TextInput(
                text = "20 minute selected slice sample.",
                targetLanguage = RecapTargetLanguage.MYANMAR,
                chunkWindowMinutes = 5,
                selectedWindows = selected20mWindows,
            ),
            onProgressDetail = { _, _, _ -> },
        )

        assertFalse(result20m.isTruncatedAtMaxLimit)
        assertEquals(1_200_000L, result20m.durationMs)
        assertEquals(4, result20m.processedChunkCount)
        assertTrue(result20m.srtCues.isNotEmpty())
        assertTrue(result20m.srtCues.last().endMs <= 1_200_000L)

        // Select 13 × 15-min windows = 195 minutes (> 3-hour Recap limit -> caps cleanly at 3:00:00)
        val fifteenMinMs = 15 * 60_000L
        val selectedOver3h = (0 until 13).map { idx ->
            com.example.model.RecapTimeWindow(
                chunkIndex = idx,
                totalChunks = 13,
                startMs = idx * fifteenMinMs,
                endMs = (idx + 1) * fifteenMinMs,
                label = "Part ${idx + 1}",
            )
        }
        val resultOver3h = repo.generateLongFormRecap(
            request = RecapRequest.TextInput(
                text = "Over 3 hour selected slice sample.",
                targetLanguage = RecapTargetLanguage.MYANMAR,
                chunkWindowMinutes = 15,
                selectedWindows = selectedOver3h,
            ),
            onProgressDetail = { _, _, _ -> },
        )
        assertTrue(resultOver3h.isTruncatedAtMaxLimit)
        assertEquals(MAX_RECAP_DURATION_MS, resultOver3h.durationMs)
        assertEquals(11_700_000L, resultOver3h.sourceOriginalDurationMs)
        assertEquals(RECAP_15_MIN_LIMIT_WARNING_MM, resultOver3h.limitNoticeMessage)
        assertEquals(12, resultOver3h.processedChunkCount)
        assertTrue(resultOver3h.srtCues.last().endMs <= MAX_RECAP_DURATION_MS)
    }

    @Test
    fun savedLongVideoCodec_roundTripsAndTracksRemainingParts() {
        val s1 = com.example.model.SavedLongVideoSession(
            id = "vid_1",
            title = "Movie \"Ep 1\" - ဇာတ်လမ်း",
            sourceUriString = "content://media/video/1",
            sourceUrl = "",
            durationMs = 600_000L,
            splitMode = com.example.model.SplitterSplitMode.BY_DURATION,
            chunkMinutes = 5,
            chunkDurationSec = 300,
            targetPartCount = 2,
            totalPartsCount = 2,
            completedPartNumbers = setOf(1),
            lastUpdatedMs = 1_000L,
        )
        val s2 = com.example.model.SavedLongVideoSession(
            id = "vid_2",
            title = "Full Series",
            sourceUrl = "https://example.com/movie.mp4",
            durationMs = 900_000L,
            splitMode = com.example.model.SplitterSplitMode.BY_PART_COUNT,
            chunkMinutes = 3,
            chunkDurationSec = 180,
            targetPartCount = 5,
            totalPartsCount = 5,
            completedPartNumbers = setOf(1, 2, 3, 4, 5),
            lastUpdatedMs = 2_000L,
        )

        val encoded = com.example.data.SavedLongVideoJsonCodec.encodeList(listOf(s1, s2))
        val decoded = com.example.data.SavedLongVideoJsonCodec.decodeList(encoded)
        assertEquals(2, decoded.size)
        // Sorted by lastUpdatedMs descending
        assertEquals("vid_2", decoded[0].id)
        assertFalse(decoded[0].hasRemainingParts)

        val restored1 = decoded[1]
        assertEquals("vid_1", restored1.id)
        assertEquals("Movie \"Ep 1\" - ဇာတ်လမ်း", restored1.title)
        assertEquals(1, restored1.completedPartsCount)
        assertTrue(restored1.hasRemainingParts)
        assertEquals(2, restored1.nextPartNumber)

        val updatedList = com.example.data.SavedLongVideoJsonCodec.upsertSorted(
            current = decoded,
            incoming = restored1.copy(completedPartNumbers = setOf(1, 2), lastUpdatedMs = 5_000L),
        )
        assertEquals("vid_1", updatedList[0].id)
        assertFalse(updatedList[0].hasRemainingParts)
    }

    @Test
    fun exportResolutionPreset_computesRealEvenDimensions() {
        val hd = com.example.data.CanvasLayoutMath.computeExportDimensions(
            canvasRatio = com.example.model.CanvasAspectRatio.RATIO_16_9,
            sourceWidth = 1920,
            sourceHeight = 1080,
            targetLongEdgePx = com.example.model.ExportResolutionPreset.HD_720P.longEdgePx,
        )
        assertEquals(1280, hd.width)
        assertEquals(720, hd.height)

        val fhd = com.example.data.CanvasLayoutMath.computeExportDimensions(
            canvasRatio = com.example.model.CanvasAspectRatio.RATIO_16_9,
            sourceWidth = 1920,
            sourceHeight = 1080,
            targetLongEdgePx = com.example.model.ExportResolutionPreset.FULL_HD_1080P.longEdgePx,
        )
        assertEquals(1920, fhd.width)
        assertEquals(1080, fhd.height)

        val uhd = com.example.data.CanvasLayoutMath.computeExportDimensions(
            canvasRatio = com.example.model.CanvasAspectRatio.RATIO_16_9,
            sourceWidth = 1920,
            sourceHeight = 1080,
            targetLongEdgePx = com.example.model.ExportResolutionPreset.UHD_4K.longEdgePx,
        )
        assertEquals(3840, uhd.width)
        assertEquals(2160, uhd.height)
    }
}

