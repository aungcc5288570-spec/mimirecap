package com.example

import com.example.data.CopyrightShieldEngine
import com.example.model.CopyrightShieldConfig
import com.example.model.CopyrightShieldPreset
import com.example.model.ShieldColorTone
import com.example.model.TimelineClip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyrightShieldEngineTest {

    @Test
    fun applyPreset_configuresExpectedShieldProfilesAndScore() {
        val off = CopyrightShieldEngine.applyPreset(CopyrightShieldPreset.OFF)
        assertFalse(off.enabled)
        assertEquals(0, CopyrightShieldEngine.estimateProtectionScore(off))

        val light = CopyrightShieldEngine.applyPreset(CopyrightShieldPreset.LIGHT_SHIELD)
        assertTrue(light.enabled)
        assertTrue(light.mirrorHorizontal)
        assertTrue(CopyrightShieldEngine.estimateProtectionScore(light) >= 50)

        val strong = CopyrightShieldEngine.applyPreset(CopyrightShieldPreset.STRONG_SHIELD)
        assertTrue(strong.enabled)
        assertTrue(strong.mirrorHorizontal)
        assertTrue(strong.autoSliceEnabled)
        assertTrue(strong.alternateSpeedJitter)
        assertTrue(CopyrightShieldEngine.estimateProtectionScore(strong) >= 85)

        val yt = CopyrightShieldEngine.applyPreset(CopyrightShieldPreset.YOUTUBE_SAFE)
        assertTrue(yt.enabled)
        assertTrue(yt.autoSliceEnabled)
        assertEquals(5, yt.sliceIntervalSec)
        assertTrue(yt.bloodFilterEnabled)
        assertTrue(yt.cinemaParallaxEnabled)
        assertTrue(yt.alternateSpeedJitter)
        assertTrue(CopyrightShieldEngine.estimateProtectionScore(yt) >= 85)
    }

    @Test
    fun computeEffectiveScale_boostsScaleToPreventBlackCornersOnRotation() {
        val unrotated = CopyrightShieldConfig(
            enabled = true,
            microZoomScale = 1.00f,
            subtleRotationDeg = 0.0f,
        )
        assertEquals(1.00f, CopyrightShieldEngine.computeEffectiveScale(unrotated), 0.001f)

        val tilted = CopyrightShieldConfig(
            enabled = true,
            microZoomScale = 1.00f,
            subtleRotationDeg = 2.0f,
        )
        // Must auto-boost > 1.06x so rotated corners never expose black triangles
        assertTrue(CopyrightShieldEngine.computeEffectiveScale(tilted) > 1.06f)
    }

    @Test
    fun sliceClipsForCopyrightBypass_splitsClipsContinuouslyWithAlternatingSpeedJitter() {
        val sourceClip = TimelineClip(
            id = "clip_1",
            label = "Movie Part 1",
            sourceUri = null,
            sourceStartMs = 0L,
            sourceEndMs = 15_000L,
            speed = 1.0f,
        )

        val sliced = CopyrightShieldEngine.sliceClipsForCopyrightBypass(
            clips = listOf(sourceClip),
            intervalSec = 5,
            baseSpeed = 1.06f,
            alternateJitter = true,
        )

        assertEquals(3, sliced.size)
        assertEquals(0L, sliced.first().sourceStartMs)
        assertEquals(5_000L, sliced[0].sourceEndMs)
        assertEquals(5_000L, sliced[1].sourceStartMs)
        assertEquals(10_000L, sliced[1].sourceEndMs)
        assertEquals(10_000L, sliced[2].sourceStartMs)
        assertEquals(15_000L, sliced[2].sourceEndMs)

        // Alternating jitter (+0.03x vs -0.02x around 1.06x)
        assertEquals(1.09f, sliced[0].speed, 0.001f)
        assertEquals(1.04f, sliced[1].speed, 0.001f)
        assertEquals(1.09f, sliced[2].speed, 0.001f)
    }

    @Test
    fun computeShaderParams_appliesColorLutAndContrastClamping() {
        val config = CopyrightShieldConfig(
            enabled = true,
            mirrorHorizontal = true,
            colorTone = ShieldColorTone.CINEMA_WARM,
            brightnessShift = 0.99f, // clamped
            contrastScale = 2.5f, // clamped
            vignetteStrength = 0.25f,
        )

        val params = CopyrightShieldEngine.computeShaderParams(config)
        assertTrue(params.mirrorHorizontal)
        assertTrue(params.redGain > params.blueGain)
        assertEquals(0.14f, params.brightnessShift, 0.001f)
        assertEquals(1.22f, params.contrastScale, 0.001f)
        assertEquals(0.25f, params.vignetteStrength, 0.001f)
    }
}
