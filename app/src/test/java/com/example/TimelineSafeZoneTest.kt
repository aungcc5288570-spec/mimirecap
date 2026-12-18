package com.example

import com.example.model.CanvasAspectRatio
import com.example.model.SocialSafeZonePreset
import com.example.model.TimelineEditorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineSafeZoneTest {

    @Test
    fun safeZonePreset_defaultsMatchCanvasRatio() {
        assertEquals(SocialSafeZonePreset.TIKTOK, SocialSafeZonePreset.defaultForCanvasRatio(CanvasAspectRatio.RATIO_9_16))
        assertEquals(SocialSafeZonePreset.TIKTOK, SocialSafeZonePreset.defaultForCanvasRatio(CanvasAspectRatio.RATIO_4_5))
        assertEquals(SocialSafeZonePreset.YOUTUBE_16_9, SocialSafeZonePreset.defaultForCanvasRatio(CanvasAspectRatio.RATIO_16_9))
        assertEquals(SocialSafeZonePreset.OFF, TimelineEditorState().safeZonePreset)
    }

    @Test
    fun safeZonePositionCheck_detectsBottomCaptionAndRightRailCollisions() {
        val tiktok = SocialSafeZonePreset.TIKTOK
        // Default subtitle Y = 0.75 is inside TikTok's bottom 25% caption/bar danger zone
        assertFalse(tiktok.isSubtitlePositionSafe(xFraction = 0.50f, yFraction = 0.78f))
        // Right action rail (x >= 0.85) is unsafe
        assertFalse(tiktok.isSubtitlePositionSafe(xFraction = 0.86f, yFraction = 0.60f))
        // Top UI bar (y <= 0.12) is unsafe
        assertFalse(tiktok.isSubtitlePositionSafe(xFraction = 0.45f, yFraction = 0.10f))
        // Recommended position is safe
        assertTrue(tiktok.isSubtitlePositionSafe(xFraction = 0.45f, yFraction = tiktok.recommendedSubtitleY))
        // OFF mode is always safe
        assertTrue(SocialSafeZonePreset.OFF.isSubtitlePositionSafe(xFraction = 0.90f, yFraction = 0.95f))
    }
}
