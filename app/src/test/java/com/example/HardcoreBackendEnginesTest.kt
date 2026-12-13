package com.example

import com.example.data.AcousticSceneType
import com.example.data.ChunkedTimelineRenderEngine
import com.example.data.DeviceResourceGuard
import com.example.data.DeviceThermalTier
import com.example.data.GeminiRelayRouter
import com.example.data.NetRouteMode
import com.example.data.OnDeviceSpeechAndVocalEngine
import com.example.data.OnDeviceStoryLlmEngine
import com.example.data.RecapCheckpointEngine
import com.example.data.RecapCheckpointRecord
import com.example.data.RecapCheckpointStage
import com.example.model.AudioEnergyBucket
import com.example.model.DashboardTool
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.ScriptNarrativeTone
import com.example.model.SrtCue
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class HardcoreBackendEnginesTest {

    // -------------------------------------------------------------------------
    // System #1: On-Device Vocal Isolation + Speech Cadence + Burmese Length Pacer
    // -------------------------------------------------------------------------

    @Test
    fun vocalIsolation_suppressesWideStereoBgmAndPreservesCenterDialogue() {
        val sampleRate = 16_000
        val frames = 16_000 // 1 second
        val stereoBgmPlusVoice = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val t = i.toDouble() / sampleRate
            // Center vocal around 420 Hz
            val centerVoice = 9_000.0 * sin(2.0 * PI * 420.0 * t)
            // Wide anti-phase stereo ambience / rumble (60 Hz)
            val sideWash = 8_000.0 * sin(2.0 * PI * 60.0 * t)
            val l = (centerVoice + sideWash).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            val r = (centerVoice - sideWash).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            stereoBgmPlusVoice[i * 2] = l.toShort()
            stereoBgmPlusVoice[i * 2 + 1] = r.toShort()
        }

        val monoVocal = OnDeviceSpeechAndVocalEngine.isolateVocalMonoPcm(
            interleavedPcm = stereoBgmPlusVoice,
            sampleRate = sampleRate,
            channelCount = 2,
        )

        assertEquals(frames, monoVocal.size)
        val nonZero = monoVocal.count { abs(it.toInt()) > 500 }
        assertTrue("Isolated vocal track should preserve strong center vocal samples", nonZero > frames / 2)
    }

    @Test
    fun speechAnalyzer_detectsDialogueBurstsVsQuietSuspense() {
        val sampleRate = 16_000
        val durationSec = 2
        val totalSamples = sampleRate * durationSec
        val speechSignal = ShortArray(totalSamples)
        // Create 4 voiced bursts separated by silence (dialogue cadence)
        val segment = totalSamples / 8
        for (b in 0 until 4) {
            val start = b * 2 * segment
            for (i in start until (start + segment)) {
                val t = i.toDouble() / sampleRate
                speechSignal[i] = (6_000.0 * sin(2.0 * PI * 260.0 * t)).toInt().toShort()
            }
        }

        val dialogueInsight = OnDeviceSpeechAndVocalEngine.analyzeVocalWindowSamples(
            vocalMono = speechSignal,
            sampleRate = sampleRate,
            windowIndex = 0,
            startMs = 0L,
            endMs = 2_000L,
        )
        assertTrue("Expected burstCount >= 3 for dialogue pulses", dialogueInsight.burstCount >= 3)
        assertEquals(AcousticSceneType.DIALOGUE_HEAVY, dialogueInsight.sceneType)

        val quietSignal = ShortArray(totalSamples) { 25 }
        val quietInsight = OnDeviceSpeechAndVocalEngine.analyzeVocalWindowSamples(
            vocalMono = quietSignal,
            sampleRate = sampleRate,
            windowIndex = 1,
            startMs = 2_000L,
            endMs = 4_000L,
        )
        assertEquals(AcousticSceneType.SUSPENSE_QUIET, quietInsight.sceneType)
    }

    @Test
    fun burmeseCuePacer_trimsOversizedBurmeseTextAtNaturalBoundary() {
        val longBurmese = "ဒီအခန်းထဲမှာ ဇာတ်ကောင်တွေအားလုံး စိတ်လှုပ်ရှားစွာ ရင်ဆိုင်နေကြပြီး မထင်မှတ်ထားတဲ့ လျှို့ဝှက်ချက်ကြီးတစ်ခု ရုတ်တရက် ပေါ်ထွက်လာပါတယ်။ " +
            "အဲဒီနောက်မှာတော့ တစ်ဖွဲ့လုံး ထွက်ပြေးဖို့ ကြိုးစားကြရင်း နောက်ထပ် အန္တရာယ်အသစ်နဲ့ ထိပ်တိုက်တိုးမိသွားကြပြန်ပါတယ်။"
        val shortSlotCue = SrtCue(
            index = 1,
            startMs = 0L,
            endMs = 3_000L, // ~44 char budget at 1.24x speed
            text = longBurmese,
        )

        val balanced = OnDeviceSpeechAndVocalEngine.balanceBurmeseCueLengthsForPacing(
            cues = listOf(shortSlotCue),
            maxPlaybackRate = 1.24f,
        )
        assertEquals(1, balanced.size)
        val trimmed = balanced.first().text
        assertTrue("Expected paced Burmese line to shrink cleanly from ${longBurmese.length} to <= 50 chars", trimmed.length <= 50)
        assertTrue("Trimmed text should stay meaningful and non-empty", trimmed.length >= 20)
    }

    // -------------------------------------------------------------------------
    // System #3: Stage-by-Stage Crash Recovery Checkpoints
    // -------------------------------------------------------------------------

    @Test
    fun checkpointEngine_savesResumesAndExpiresCheckpointsCleanly() {
        val tempDir = createTempDirectory("checkpoint_test").toFile()
        try {
            val fp1 = RecapCheckpointEngine.computeFingerprint(
                sourceIdentifier = "content://media/video/42",
                durationMs = 300_000L,
                tool = DashboardTool.ORIGINAL_TO_RECAP,
                language = RecapTargetLanguage.MYANMAR,
            )
            val fp2 = RecapCheckpointEngine.computeFingerprint(
                sourceIdentifier = "content://media/video/43",
                durationMs = 300_000L,
                tool = DashboardTool.ORIGINAL_TO_RECAP,
                language = RecapTargetLanguage.MYANMAR,
            )
            assertNotEquals(fp1, fp2)

            val segFile = File(RecapCheckpointEngine.checkpointDirFor(tempDir, fp1), "render_seg_0.mp4").apply {
                writeBytes(ByteArray(4096) { 7 })
            }
            val wavFile = File(RecapCheckpointEngine.checkpointDirFor(tempDir, fp1), "voiceover.wav").apply {
                writeBytes(ByteArray(512) { 1 })
            }

            val sampleRecap = RecapResult(
                sourceTitle = "Action Movie.mp4",
                durationMs = 120_000L,
                paragraphs = listOf("အဖွင့်ဇာတ်လမ်း", "အလယ်ပိုင်း Climax", "ဇာတ်သိမ်းပိုင်း"),
                srtCues = listOf(
                    SrtCue(1, 0L, 40_000L, "အဖွင့်ဇာတ်လမ်း"),
                    SrtCue(2, 40_000L, 80_000L, "အလယ်ပိုင်း Climax"),
                    SrtCue(3, 80_000L, 120_000L, "ဇာတ်သိမ်းပိုင်း"),
                ),
                srtContent = "1\n00:00:00,000 --> 00:00:40,000\nအဖွင့်ဇာတ်လမ်း",
                isDemoOutput = false,
                toolUsed = DashboardTool.ORIGINAL_TO_RECAP,
                targetLanguage = RecapTargetLanguage.MYANMAR,
            )

            val now = 1_700_000_000_000L
            val record = RecapCheckpointRecord(
                fingerprint = fp1,
                sourceLabel = "Action Movie.mp4",
                stage = RecapCheckpointStage.SEGMENTS_PARTIAL,
                updatedAtMs = now,
                recapResult = sampleRecap,
                voiceWavPath = wavFile.absolutePath,
                completedSegmentPaths = mapOf(0 to segFile.absolutePath),
                totalSegments = 3,
            )
            RecapCheckpointEngine.saveCheckpoint(tempDir, record)

            val loaded = RecapCheckpointEngine.loadLatestResumableCheckpoint(tempDir, fp1, nowMs = now + 5_000L)
            assertNotNull(loaded)
            assertEquals(RecapCheckpointStage.SEGMENTS_PARTIAL, loaded?.stage)
            assertEquals(3, loaded?.recapResult?.paragraphs?.size)
            assertTrue(loaded?.hasValidVoiceWav() == true)
            assertEquals(1, loaded?.validSegmentFilesMap()?.size)

            // Expired (> 24h) auto-clears cleanly
            val expired = RecapCheckpointEngine.loadLatestResumableCheckpoint(
                tempDir,
                fp1,
                nowMs = now + 26L * 60L * 60L * 1000L,
            )
            assertNull(expired)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // -------------------------------------------------------------------------
    // System #4: Device RAM/Thermal Guard + Chunked Timeline Splitter
    // -------------------------------------------------------------------------

    @Test
    fun deviceResourceGuard_activatesChunkingAndThermalCooldownOnConstrainedHardware() {
        val constrained = DeviceResourceGuard.computeProfileFromMetrics(
            totalTimelineDurationMs = 180_000L,
            availableRamMb = 480L,
            isLowMemory = true,
            thermalTier = DeviceThermalTier.THROTTLING,
            batteryTempCelsius = 44.5f,
        )
        assertTrue(constrained.useChunkedRendering)
        assertEquals(45_000L, constrained.segmentDurationMs)
        assertEquals(1280, constrained.maxOutputLongEdgePx)
        assertTrue(constrained.cooldownPauseMs >= 1_500L)

        val shortCool = DeviceResourceGuard.computeProfileFromMetrics(
            totalTimelineDurationMs = 30_000L,
            availableRamMb = 2_400L,
            isLowMemory = false,
            thermalTier = DeviceThermalTier.COOL,
            batteryTempCelsius = 31.0f,
        )
        assertFalse(shortCool.useChunkedRendering)
        assertEquals(1920, shortCool.maxOutputLongEdgePx)
        assertEquals(0L, shortCool.cooldownPauseMs)
    }

    @Test
    fun chunkedTimelineEngine_splitsLongTimelineAndRebasesCuesAndBeats() {
        val state = TimelineEditorState(
            sourceTitle = "Five Min Movie",
            clips = listOf(
                TimelineClip("c1", "Clip 1", null, 0L, 120_000L, speed = 1.0f),
                TimelineClip("c2", "Clip 2", null, 120_000L, 180_000L, speed = 1.0f),
            ),
            subtitleCues = listOf(
                SrtCue(1, 5_000L, 20_000L, "အဖွင့်"),
                SrtCue(2, 65_000L, 95_000L, "အလယ်"),
                SrtCue(3, 130_000L, 175_000L, "အဆုံး"),
            ),
            kenBurnsBeatPeaksMs = listOf(10_000L, 70_000L, 145_000L),
        )

        val segments = ChunkedTimelineRenderEngine.splitTimelineIntoSegments(
            state = state,
            segmentDurationMs = 60_000L,
        )

        // 180s split at 60s -> 3 segments: [0..60s], [60..120s], [120..180s]
        assertEquals(3, segments.size)
        assertEquals(0L, segments[0].timelineStartMs)
        assertEquals(60_000L, segments[0].timelineEndMs)
        assertEquals(60_000L, segments[1].timelineStartMs)
        assertEquals(120_000L, segments[1].timelineEndMs)
        assertEquals(120_000L, segments[2].timelineStartMs)
        assertEquals(180_000L, segments[2].timelineEndMs)

        // Cue 2 (65s..95s) rebased into segment 1 -> 5s..35s
        val seg1Cues = segments[1].segmentState.subtitleCues
        assertEquals(1, seg1Cues.size)
        assertEquals(5_000L, seg1Cues[0].startMs)
        assertEquals(35_000L, seg1Cues[0].endMs)

        // Beat peak 145s rebased into segment 2 -> 25s
        assertEquals(listOf(25_000L), segments[2].segmentState.kenBurnsBeatPeaksMs)
    }

    // -------------------------------------------------------------------------
    // System #5: Multi-Relay Geo-Block Bypass Router + On-Device Story LLM
    // -------------------------------------------------------------------------

    @Test
    fun geminiRelayRouter_normalizesUrlsAndOrdersFailoverRoutesCorrectly() {
        assertEquals(
            "https://my-proxy.workers.dev/v1beta/models",
            GeminiRelayRouter.normalizeRelayBaseUrl("my-proxy.workers.dev/"),
        )
        assertEquals(
            "https://my-proxy.workers.dev/v1beta/models",
            GeminiRelayRouter.normalizeRelayBaseUrl("https://my-proxy.workers.dev/v1beta/models"),
        )
        assertEquals(
            "http://127.0.0.1:11434/v1/chat/completions",
            GeminiRelayRouter.normalizeLocalLlmEndpoint("127.0.0.1:11434"),
        )

        val directFirst = GeminiRelayRouter.resolveCandidateBaseUrls(
            customRelayUrl = "https://proxy.example.workers.dev",
            autoRelayOnGeoBlock = true,
            preferRelayFirst = false,
        )
        assertEquals(2, directFirst.size)
        assertEquals(NetRouteMode.DIRECT, directFirst[0].second)
        assertEquals(NetRouteMode.CUSTOM_RELAY, directFirst[1].second)

        val relayFirst = GeminiRelayRouter.resolveCandidateBaseUrls(
            customRelayUrl = "https://proxy.example.workers.dev",
            autoRelayOnGeoBlock = true,
            preferRelayFirst = true,
        )
        assertEquals(NetRouteMode.CUSTOM_RELAY, relayFirst[0].second)
        assertEquals(NetRouteMode.DIRECT, relayFirst[1].second)
    }

    @Test
    fun onDeviceStoryLlmEngine_generatesAcousticAwareBurmeseBeatsAcrossFullDuration() {
        val buckets = listOf(
            AudioEnergyBucket(0L, 30_000L, 0.35f),
            AudioEnergyBucket(30_000L, 60_000L, 0.85f), // climax spike
            AudioEnergyBucket(60_000L, 90_000L, 0.12f), // quiet suspense
            AudioEnergyBucket(90_000L, 120_000L, 0.42f),
        )
        val speechInsights = OnDeviceSpeechAndVocalEngine.buildInsightsFromEnergyBuckets(
            buckets = buckets,
            totalDurationMs = 120_000L,
            windowCount = 8,
        )

        val lines = OnDeviceStoryLlmEngine.synthesizeStoryBeats(
            sourceTitle = "Secret Mission",
            effectiveDurationMs = 120_000L,
            targetBeats = 8,
            speechAnalysis = speechInsights,
            audioBuckets = buckets,
            toolUsed = DashboardTool.ORIGINAL_TO_RECAP,
            targetLang = RecapTargetLanguage.MYANMAR,
            tone = ScriptNarrativeTone.VIRAL_SUSPENSE,
        )

        assertEquals(8, lines.size)
        assertTrue(lines.first().contains("Secret Mission"))
        assertTrue("Expected climax narrative marker in mid-video beat", lines.any { it.contains("အလှည့်အပြောင်း") || it.contains("Climax") })
    }
}
