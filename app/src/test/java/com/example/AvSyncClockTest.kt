package com.example

import com.example.data.AvSyncClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AvSyncClockTest {

    @Test
    fun sampleIndexToPtsUs_hasZeroCumulativeDriftOverThreeHours() {
        val threeHoursSec = 3L * 3600L // 10,800s
        val expectedPtsUs = threeHoursSec * 1_000_000L

        for (rate in listOf(24_000, 44_100, 48_000)) {
            val totalSamples = threeHoursSec * rate.toLong()
            val actualPtsUs = AvSyncClock.sampleIndexToPtsUs(totalSamples, rate)
            assertEquals("Expected exact 0us drift at ${rate}Hz", expectedPtsUs, actualPtsUs)
        }
    }

    @Test
    fun msToSampleIndex_roundsAccuratelyWithoutTruncationDrift() {
        assertEquals(0, AvSyncClock.msToSampleIndex(0L, 44_100))
        assertEquals(44_100, AvSyncClock.msToSampleIndex(1_000L, 44_100))
        assertEquals(22_050, AvSyncClock.msToSampleIndex(500L, 44_100))
        assertEquals(48_000 * 10_800, AvSyncClock.msToSampleIndex(10_800_000L, 48_000))
        assertEquals(0, AvSyncClock.msToSampleIndex(-250L, 44_100))
    }

    @Test
    fun rebasePtsToZero_eliminatesNonZeroStartAndPrimingDelay() {
        assertEquals(0L, AvSyncClock.rebasePtsToZero(46_440L, 46_440L))
        assertEquals(33_333L, AvSyncClock.rebasePtsToZero(79_773L, 46_440L))
        assertEquals(0L, AvSyncClock.rebasePtsToZero(10_000L, 46_440L))
    }

    @Test
    fun resolveFrameDurationUs_supportsStandardFrameRates() {
        assertEquals(41_667L, AvSyncClock.resolveFrameDurationUs(24))
        assertEquals(40_000L, AvSyncClock.resolveFrameDurationUs(25))
        assertEquals(33_333L, AvSyncClock.resolveFrameDurationUs(30))
        assertEquals(20_000L, AvSyncClock.resolveFrameDurationUs(50))
        assertEquals(16_667L, AvSyncClock.resolveFrameDurationUs(60))
        assertEquals(AvSyncClock.DEFAULT_FRAME_DURATION_US, AvSyncClock.resolveFrameDurationUs(0))
        assertEquals(AvSyncClock.DEFAULT_FRAME_DURATION_US, AvSyncClock.resolveFrameDurationUs(-10))
    }

    @Test
    fun computeMonotonicPts_preservesCadenceAndPreventsDuplicates() {
        assertEquals(0L, AvSyncClock.computeMonotonicPts(0L, -1L, 16_667L))
        assertEquals(16_667L, AvSyncClock.computeMonotonicPts(16_667L, 0L, 16_667L))
        assertEquals(33_334L, AvSyncClock.computeMonotonicPts(16_667L, 16_667L, 16_667L))
        assertEquals(50_001L, AvSyncClock.computeMonotonicPts(10_000L, 33_334L, 16_667L))
    }

    @Test
    fun computeSegmentAdvanceUs_locksBothTracksToUnifiedBoundary() {
        val advance = AvSyncClock.computeSegmentAdvanceUs(
            maxVideoPtsUs = 60_000_000L,
            maxAudioPtsUs = 60_023_000L,
            frameDurationUs = 16_667L,
        )
        assertEquals(60_039_667L, advance)
    }

    @Test
    fun isHardwareCodecName_distinguishesHardwareFromSoftware() {
        assertTrue(AvSyncClock.isHardwareCodecName("c2.qti.avc.encoder"))
        assertTrue(AvSyncClock.isHardwareCodecName("c2.mtk.avc.encoder"))
        assertTrue(AvSyncClock.isHardwareCodecName("OMX.Exynos.AVC.Encoder"))
        assertFalse(AvSyncClock.isHardwareCodecName("c2.android.avc.encoder"))
        assertFalse(AvSyncClock.isHardwareCodecName("OMX.google.h264.encoder"))
        assertFalse(AvSyncClock.isHardwareCodecName("c2.vendor.sw.avc.encoder"))
        assertFalse(AvSyncClock.isHardwareCodecName(""))
    }

    @Test
    fun formatFriendlyGpuLabel_identifiesMajorPhoneSoCs() {
        assertEquals("Qualcomm GPU", AvSyncClock.formatFriendlyGpuLabel("c2.qti.avc.encoder"))
        assertEquals("MediaTek GPU", AvSyncClock.formatFriendlyGpuLabel("c2.mtk.avc.encoder"))
        assertEquals("Exynos GPU", AvSyncClock.formatFriendlyGpuLabel("c2.exynos.h264.encoder"))
        assertEquals("GPU Hardware", AvSyncClock.formatFriendlyGpuLabel("c2.custom.avc.encoder"))
        assertEquals("HW/SW Auto", AvSyncClock.formatFriendlyGpuLabel("c2.android.avc.encoder"))
        assertEquals("HW/SW Auto", AvSyncClock.formatFriendlyGpuLabel(null))
    }
}
