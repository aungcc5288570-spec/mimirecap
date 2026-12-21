package com.example

import com.example.data.ExportDurationAuditResult
import com.example.data.TimelineEditorEngine
import com.example.model.ClonedVoiceEntry
import com.example.model.NeuralVoiceEngineType
import com.example.model.SrtCue
import com.example.model.TimelineClip
import com.example.model.VoiceBatchStudioState
import com.example.model.VoiceCueGenStatus
import com.example.model.VoiceCueItemState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProFeaturesIntegrationTest {

    @Test
    fun exportDurationAudit_flagsMismatchAboveTolerance() {
        val result = ExportDurationAuditResult.evaluate(
            targetDurationMs = 10_000L,
            videoTrackDurationMs = 8_000L,
            audioTrackDurationMs = 9_900L,
            containerDurationMs = 9_900L,
            toleranceMs = 1_500L,
        )
        assertTrue(result.hasMismatch)
        assertEquals(2_000L, result.maxDriftMs)
        assertEquals("00:10.00", ExportDurationAuditResult.formatPreciseDuration(10_000L))
    }

    @Test
    fun exportDurationAudit_marksSyncedWithinTolerance() {
        val result = ExportDurationAuditResult.evaluate(
            targetDurationMs = 60_000L,
            videoTrackDurationMs = 59_500L,
            audioTrackDurationMs = 60_200L,
            containerDurationMs = 60_200L,
            toleranceMs = 1_500L,
        )
        assertFalse(result.hasMismatch)
        assertEquals(700L, result.maxDriftMs)
    }

    @Test
    fun timelineFreezeFrame_splitsMiddleClipAndInsertsFreeze() {
        val clip = TimelineClip(
            id = "clip_1",
            label = "Clip 1",
            sourceUri = null,
            sourceStartMs = 0L,
            sourceEndMs = 10_000L,
        )
        var seq = 2
        val res = TimelineEditorEngine.insertFreezeFrameAtPlayhead(
            clips = listOf(clip),
            playheadMs = 4_000L,
            freezeDurationMs = 2_000L,
            freezeImageUri = null,
            nextClipIdGenerator = { "clip_${seq++}" },
        )
        assertTrue(res.didSplit)
        assertEquals(3, res.clips.size)
        val freezeClip = res.clips[1]
        assertTrue(freezeClip.isFreezeFrame)
        assertEquals(2_000L, freezeClip.effectiveDurationMs)
        assertEquals(12_000L, res.clips.sumOf { it.effectiveDurationMs })
        assertNotNull(res.selectedClipId)
        assertEquals(freezeClip.id, res.selectedClipId)
    }

    @Test
    fun voiceBatchStudioState_tracksMicRecordingAndClonedVoices() {
        val clone = ClonedVoiceEntry(
            voiceId = "my-MM-ThihaNeural#freeclone_p0_r0_w10_c10_myvoice",
            name = "My Clone",
            provider = NeuralVoiceEngineType.EDGE_TTS,
        )
        val state = VoiceBatchStudioState(
            isOpen = true,
            activeVoiceId = clone.voiceId,
            availableClonedVoices = listOf(clone),
            recordingCueIndex = 0,
            recordingElapsedSec = 3,
            items = listOf(
                VoiceCueItemState(
                    index = 0,
                    cue = SrtCue(index = 1, startMs = 0L, endMs = 3_000L, text = "မင်္ဂလာပါ"),
                    status = VoiceCueGenStatus.READY,
                    audioFilePath = "/tmp/cue_mic_0.wav",
                    durationMs = 2_400L,
                    isUserRecorded = true,
                ),
            ),
        )
        assertEquals(1, state.completedCount)
        assertTrue(state.items.first().isUserRecorded)
        assertEquals(clone.voiceId, state.activeVoiceId)
        assertEquals(1, state.availableClonedVoices.size)
        assertEquals(0, state.recordingCueIndex)
        assertEquals(3, state.recordingElapsedSec)
    }

    @Test
    fun normalizePcmLengthToDurationMs_padsShortAndTrimsLongAudio() {
        val sampleRate = 16_000
        val shortPcm = ShortArray(8_000) { 1_000 } // 0.5s
        val padded = com.example.data.AndroidAudioCodecHelper.normalizePcmLengthToDurationMs(
            pcm = shortPcm,
            sampleRate = sampleRate,
            targetDurationMs = 1_000L,
        )
        assertEquals(16_000, padded.size)
        assertEquals(1_000.toShort(), padded[0])
        assertEquals(0.toShort(), padded[15_999])

        val longPcm = ShortArray(24_000) { 500 } // 1.5s
        val trimmed = com.example.data.AndroidAudioCodecHelper.normalizePcmLengthToDurationMs(
            pcm = longPcm,
            sampleRate = sampleRate,
            targetDurationMs = 1_000L,
        )
        assertEquals(16_000, trimmed.size)
    }

    @Test
    fun exportDiagnosticReport_containsExactMetricsAndRetryFlag() {
        val audit = ExportDurationAuditResult.evaluate(
            targetDurationMs = 10_000L,
            videoTrackDurationMs = 8_000L,
            audioTrackDurationMs = 10_000L,
            containerDurationMs = 10_000L,
        )
        val report = audit.buildDiagnosticReport(
            sourceTitle = "Test Clip",
            resolutionLabel = "1080×1920",
            clipCount = 4,
            freezeClipCount = 1,
            strictSyncRetry = true,
        )
        assertTrue(report.contains("Target: 00:10.00 (10000ms)"))
        assertTrue(report.contains("Video Track: 00:08.00 (8000ms)"))
        assertTrue(report.contains("Max Drift: 2000ms"))
        assertTrue(report.contains("Clips: 4 (Freeze Frames: 1)"))
        assertTrue(report.contains("Sync-Safe Retry Mode: true"))
    }

    @Test
    fun voiceBatchStudio_resetAiCuesPreservesMicAndTextEditClearsMic() {
        val state = VoiceBatchStudioState(
            isOpen = true,
            voiceChangedNeedsRegen = true,
            items = listOf(
                VoiceCueItemState(
                    index = 0,
                    cue = SrtCue(index = 1, startMs = 0L, endMs = 2_000L, text = "AI line"),
                    status = VoiceCueGenStatus.READY,
                    audioFilePath = "/tmp/ai_0.wav",
                    isUserRecorded = false,
                ),
                VoiceCueItemState(
                    index = 1,
                    cue = SrtCue(index = 2, startMs = 2_000L, endMs = 4_000L, text = "Mic line"),
                    status = VoiceCueGenStatus.READY,
                    audioFilePath = "/tmp/mic_1.wav",
                    isUserRecorded = true,
                ),
            ),
        )
        val afterReset = state.resetAiCuesForNewVoice()
        assertFalse(afterReset.voiceChangedNeedsRegen)
        assertEquals(VoiceCueGenStatus.IDLE, afterReset.items[0].status)
        assertEquals(VoiceCueGenStatus.READY, afterReset.items[1].status)
        assertTrue(afterReset.items[1].isUserRecorded)

        val afterEdit = afterReset.applyCueTextEdit(cueIndex = 1, newText = "Mic line edited")
        assertEquals(VoiceCueGenStatus.IDLE, afterEdit.items[1].status)
        assertFalse(afterEdit.items[1].isUserRecorded)
    }

    @Test
    fun tempCacheCleaner_prunesExpiredAndOversizedWhileProtectingActive() {
        val dir = java.nio.file.Files.createTempDirectory("cache_cleaner_test").toFile()
        try {
            val nowMs = 1_000_000_000L
            val expired = java.io.File(dir, "old.wav").apply {
                writeBytes(ByteArray(1_024))
                setLastModified(nowMs - 48L * 60L * 60L * 1_000L)
            }
            val protectedExpired = java.io.File(dir, "active_old.wav").apply {
                writeBytes(ByteArray(1_024))
                setLastModified(nowMs - 48L * 60L * 60L * 1_000L)
            }
            val recentOlder = java.io.File(dir, "recent_1.wav").apply {
                writeBytes(ByteArray(2_048))
                setLastModified(nowMs - 60_000L)
            }
            val recentNewer = java.io.File(dir, "recent_2.wav").apply {
                writeBytes(ByteArray(2_048))
                setLastModified(nowMs - 10_000L)
            }

            val deleted = com.example.data.TempCacheCleaner.pruneSingleDirectory(
                dir = dir,
                nowMs = nowMs,
                maxAgeMs = 24L * 60L * 60L * 1_000L,
                maxDirBytes = 3_200L, // fits active_old (1024) + recent_2 (2048) = 3072
                protectedPaths = setOf(protectedExpired.absolutePath),
            )
            assertEquals(2, deleted)
            assertFalse(expired.exists())
            assertTrue(protectedExpired.exists())
            assertFalse(recentOlder.exists())
            assertTrue(recentNewer.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun buildSrtAlignedVoiceTrackFromWavFiles_resamplesMixedRatesAndAlignsToSrtStart() {
        val dir = java.nio.file.Files.createTempDirectory("srt_align_test").toFile()
        try {
            // Cue 1: 16 kHz Mic recording (0.5s at 00:00)
            val mic16kWav = java.io.File(dir, "mic_0.wav")
            com.example.data.PcmWavUtils.writeWavFile(
                file = mic16kWav,
                monoSamples = ShortArray(8_000) { 12_000 },
                sampleRate = 16_000,
            )
            // Cue 2: 24 kHz Edge AI clip (0.5s at 00:02)
            val ai24kWav = java.io.File(dir, "ai_1.wav")
            com.example.data.PcmWavUtils.writeWavFile(
                file = ai24kWav,
                monoSamples = ShortArray(12_000) { -10_000 },
                sampleRate = 24_000,
            )
            val outWav = java.io.File(dir, "aligned.wav")
            val result = com.example.data.PcmWavUtils.buildSrtAlignedVoiceTrackFromWavFiles(
                entries = listOf(
                    SrtCue(index = 1, startMs = 0L, endMs = 600L, text = "Mic line") to mic16kWav,
                    SrtCue(index = 2, startMs = 2_000L, endMs = 2_600L, text = "AI line") to ai24kWav,
                ),
                totalDurationMs = 3_000L,
                targetSampleRate = 24_000,
                outWavFile = outWav,
            )
            assertEquals(24_000, result.sampleRate)
            assertEquals(72_000L, result.totalSamples) // 3.0s at 24 kHz
            val parsed = com.example.data.PcmWavUtils.parseWavPcm(outWav.readBytes())
            assertEquals(24_000, parsed.sampleRate)
            assertEquals(72_000, parsed.samplesMono.size)
            // Gap around 1.0s (sample 24_000) must be silence
            assertEquals(0.toShort(), parsed.samplesMono[24_000])
            // Midpoint of Cue 2 (~2.25s = sample 54_000) must carry AI signal
            assertTrue(kotlin.math.abs(parsed.samplesMono[54_000].toInt()) > 5_000)
        } finally {
            dir.deleteRecursively()
        }
    }
}
