package com.example

import com.example.data.AutoHardsubSpotterEngine
import com.example.data.BatchSplitExportPlanner
import com.example.data.FastMp4KeyframeCutter
import com.example.data.HardsubLumaFrame
import com.example.data.HardsubMaskEngine
import com.example.data.KenBurnsMotionEngine
import com.example.data.ViralClimaxIntroEngine
import com.example.model.AudioEnergyBucket
import com.example.model.ClimaxIntroPlan
import com.example.model.HardsubMaskMode
import com.example.model.KenBurnsMotionConfig
import com.example.model.KenBurnsMotionPreset
import com.example.model.SrtCue
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class KenBurnsAndHardsubSpotterTest {

    @Test
    fun kenBurnsMotionEngine_disabledReturnsIdentityTransform() {
        val off = KenBurnsMotionEngine.applyPreset(KenBurnsMotionPreset.OFF)
        assertFalse(off.enabled)
        val t = KenBurnsMotionEngine.evaluateMotionAt(
            timeMs = 4_200L,
            config = off,
            beatPeakTimesMs = listOf(4_200L),
        )
        assertEquals(1.0f, t.scale, 1e-4f)
        assertEquals(0.0f, t.panXNormalized, 1e-4f)
        assertEquals(0.0f, t.panYNormalized, 1e-4f)
    }

    @Test
    fun kenBurnsMotionEngine_zoomsSmoothlyPunchesOnBeatsAndNeverExposesBlackMargins() {
        val config = KenBurnsMotionEngine.applyPreset(KenBurnsMotionPreset.ACTION_PUNCH)
        assertTrue(config.enabled)

        val buckets = listOf(
            AudioEnergyBucket(0L, 1_000L, 0.25f),
            AudioEnergyBucket(3_000L, 4_000L, 0.92f),
            AudioEnergyBucket(7_500L, 8_500L, 0.88f),
        )
        val cues = listOf(
            SrtCue(1, 500L, 2_500L, "Normal narration."),
            SrtCue(2, 5_500L, 7_200L, "Sudden betrayal!"),
        )
        val peaks = KenBurnsMotionEngine.extractBeatPeaks(
            audioBuckets = buckets,
            cues = cues,
            totalDurationMs = 10_000L,
        )
        assertTrue("Expected extracted beat peaks", peaks.isNotEmpty())
        assertTrue("Expected beat peak near 3.5s audio climax", peaks.any { abs(it - 3_500L) <= 500L })

        val atPeak = KenBurnsMotionEngine.evaluateMotionAt(3_500L, config, peaks)
        val farFromPeak = KenBurnsMotionEngine.evaluateMotionAt(1_400L, config, peaks)
        assertTrue(
            "Punch-zoom at beat (${atPeak.scale}) should exceed calm interval zoom (${farFromPeak.scale})",
            atPeak.scale > farFromPeak.scale,
        )

        // Check bounds across full cycle: pan offsets must never touch UV edges (0 or 1)
        for (ms in 0L..12_000L step 200L) {
            val frame = KenBurnsMotionEngine.evaluateMotionAt(ms, config, peaks)
            assertTrue("Scale >= 1f at $ms", frame.scale >= 1.0f)
            val halfSpan = 0.5f / frame.scale
            val minUvX = 0.5f - halfSpan + frame.panXNormalized
            val maxUvX = 0.5f + halfSpan + frame.panXNormalized
            val minUvY = 0.5f - halfSpan + frame.panYNormalized
            val maxUvY = 0.5f + halfSpan + frame.panYNormalized
            assertTrue("UV X min >= 0 at $ms ($minUvX)", minUvX >= 0f)
            assertTrue("UV X max <= 1 at $ms ($maxUvX)", maxUvX <= 1f)
            assertTrue("UV Y min >= 0 at $ms ($minUvY)", minUvY >= 0f)
            assertTrue("UV Y max <= 1 at $ms ($maxUvY)", maxUvY <= 1f)
        }
    }

    @Test
    fun fastMp4KeyframeCutter_disablesPassthroughWhenKenBurnsEnabled() {
        val state = TimelineEditorState(
            clips = listOf(TimelineClip("c1", "Clip 1", null, 0L, 5_000L, 1.0f)),
            kenBurnsConfig = KenBurnsMotionConfig(enabled = false),
        )
        assertFalse(FastMp4KeyframeCutter.canFastCutParts(
            clipCount = 1,
            allSameUri = true,
            allNormalSpeed = true,
            hasSubtitles = false,
            disclaimerEnabled = false,
            watermarkEnabled = false,
            hardsubMaskEnabled = false,
            bgmEnabled = false,
            shieldEnabled = false,
            hasCropOrZoom = false,
            kenBurnsEnabled = true,
        ))
        assertTrue(FastMp4KeyframeCutter.canFastCutParts(
            clipCount = 1,
            allSameUri = true,
            allNormalSpeed = true,
            hasSubtitles = false,
            disclaimerEnabled = false,
            watermarkEnabled = false,
            hardsubMaskEnabled = false,
            bgmEnabled = false,
            shieldEnabled = false,
            hasCropOrZoom = false,
            kenBurnsEnabled = false,
        ))
        assertFalse(state.kenBurnsConfig.enabled)
    }

    @Test
    fun autoHardsubSpotter_detectsPersistentBottomSubtitlesAcrossFrames() {
        val w = 200
        val h = 120
        val frames = List(6) { frameIdx ->
            val luma = IntArray(w * h) { idx ->
                val y = idx / w
                val x = idx % w
                val bg = 32 + ((y + frameIdx * 7) % 14) // Smooth varying dark scene background
                // Burned-in crisp alternating bright/dark strokes at bottom row band y in [96..105] (~80%..88%)
                if (y in 96..105 && x in 36..164) {
                    if ((x + frameIdx) % 4 < 2) 235 else 15
                } else {
                    bg
                }
            }
            HardsubLumaFrame(width = w, height = h, luma = luma)
        }

        val detected = AutoHardsubSpotterEngine.analyzeLumaFramesForHardsubBand(
            frames = frames,
            preferredMode = HardsubMaskMode.BLUR_MASK,
        )
        assertNotNull("Expected bottom hardsub strip to be detected", detected)
        val result = detected!!
        assertTrue(result.maskConfig.enabled)
        assertEquals(HardsubMaskMode.BLUR_MASK, result.maskConfig.mode)
        assertTrue(
            "Detected centerY (${result.maskConfig.centerYFraction}) should center near ~0.84",
            result.maskConfig.centerYFraction in 0.76f..0.92f,
        )
        assertTrue(
            "Detected width (${result.maskConfig.widthFraction}) should cover subtitle span",
            result.maskConfig.widthFraction in 0.60f..0.96f,
        )
        assertTrue("Confidence should be >= 65%", result.confidencePercent >= 65)

        val normRect = HardsubMaskEngine.computeNormalizedRect(result.maskConfig)
        assertTrue(normRect.top >= 0f && normRect.bottom <= 1f)
    }

    @Test
    fun autoHardsubSpotter_detectsTopBannerAndReturnsNullForCleanFrames() {
        val w = 200
        val h = 120
        val topBannerFrames = List(5) { frameIdx ->
            val luma = IntArray(w * h) { idx ->
                val y = idx / w
                val x = idx % w
                if (y in 12..21 && x in 42..158) {
                    if ((x + frameIdx) % 4 < 2) 240 else 18
                } else {
                    45
                }
            }
            HardsubLumaFrame(width = w, height = h, luma = luma)
        }

        val topDetected = AutoHardsubSpotterEngine.analyzeLumaFramesForHardsubBand(
            frames = topBannerFrames,
            preferredMode = HardsubMaskMode.MOSAIC_PIXEL,
        )
        assertNotNull("Expected top banner hardsub to be detected", topDetected)
        assertTrue(
            "Detected Y (${topDetected!!.detectedZoneY}) should be in upper corridor <= 0.28",
            topDetected.detectedZoneY <= 0.28f,
        )
        assertEquals(HardsubMaskMode.MOSAIC_PIXEL, topDetected.maskConfig.mode)

        // Clean uniform / gentle gradient frames without burned-in subtitles must return null
        val cleanFrames = List(5) { frameIdx ->
            val luma = IntArray(w * h) { idx ->
                val y = idx / w
                (60 + (y / 3) + frameIdx).coerceIn(0, 255)
            }
            HardsubLumaFrame(width = w, height = h, luma = luma)
        }
        val cleanResult = AutoHardsubSpotterEngine.analyzeLumaFramesForHardsubBand(cleanFrames)
        assertNull("Clean frames should not trigger false hardsub mask", cleanResult)
    }

    @Test
    fun autoHardsubSpotter_mixedHeightFramesStillDetectWithoutInflatedConfidence() {
        val w = 200
        val heights = listOf(120, 240, 120, 240, 120, 240)
        val frames = heights.mapIndexed { frameIdx, h ->
            val bandTop = (h * 0.80f).toInt()
            val bandBottom = (h * 0.88f).toInt()
            val luma = IntArray(w * h) { idx ->
                val y = idx / w
                val x = idx % w
                if (y in bandTop..bandBottom && x in 36..164) {
                    if ((x + frameIdx) % 4 < 2) 240 else 12
                } else {
                    30
                }
            }
            HardsubLumaFrame(width = w, height = h, luma = luma)
        }

        val result = AutoHardsubSpotterEngine.analyzeLumaFramesForHardsubBand(frames)
        assertNotNull(result)
        assertTrue(result!!.confidencePercent in 65..98)
        assertTrue(result.maskConfig.centerYFraction in 0.76f..0.92f)
    }

    @Test
    fun batchSplitExportPlanner_rebasesKenBurnsBeatPeaksPerPartWindow() {
        val state = TimelineEditorState(
            clips = listOf(TimelineClip("c1", "Full Clip", null, 0L, 120_000L, 1.0f)),
            kenBurnsConfig = KenBurnsMotionEngine.applyPreset(KenBurnsMotionPreset.REELS_DYNAMIC),
            kenBurnsBeatPeaksMs = listOf(4_500L, 28_000L, 67_500L, 110_000L),
        )

        val parts = BatchSplitExportPlanner.planTimelineSplitParts(
            state = state,
            partDurationMs = 60_000L,
            includePartBadge = true,
            requireSourceUri = false,
        )

        assertEquals(2, parts.size)
        assertEquals(listOf(4_500L, 28_000L), parts[0].editorState.kenBurnsBeatPeaksMs)
        assertEquals(listOf(7_500L, 50_000L), parts[1].editorState.kenBurnsBeatPeaksMs)
    }

    @Test
    fun viralClimaxIntro_buildRebasedCuesIsIdempotentWithSmallOffset() {
        val plan = ClimaxIntroPlan(
            sourceStartMs = 45_000L,
            sourceEndMs = 48_000L,
            durationMs = 3_000L,
            hookTitle = "မထင်မှတ်ထားတဲ့ အဖြစ်အပျက်",
            teaserLabelMm = "🔥 3s Climax Intro",
            score = 92,
            audioPeakRatio = 0.85f,
        )
        val alreadyRebasedWithSmallNudge = listOf(
            SrtCue(1, 120L, 3_000L, "🔥 မထင်မှတ်ထားတဲ့ အဖြစ်အပျက်"),
            SrtCue(2, 3_200L, 6_000L, "ဇာတ်လမ်းအစ။"),
        )

        val onceMore = ViralClimaxIntroEngine.buildRebasedCuesWithClimaxIntro(
            mainCues = alreadyRebasedWithSmallNudge,
            introPlan = plan,
        )
        assertEquals(2, onceMore.size)
        assertEquals(3_200L, onceMore[1].startMs)
    }
}
