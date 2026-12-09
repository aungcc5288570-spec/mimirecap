package com.example

import com.example.data.GeminiRecapAiRepository
import com.example.data.LongFormRecapEngine
import com.example.data.PcmWavUtils
import com.example.data.ViralClimaxIntroEngine
import com.example.model.AudioEnergyBucket
import com.example.model.DashboardTool
import com.example.model.RecapRequest
import com.example.model.RecapTargetLanguage
import com.example.model.RecapTimeWindow
import com.example.model.SrtCue
import com.example.model.TimelineClip
import com.example.model.ZeroKeyAutoPipelineState
import com.example.model.ZeroKeyAutoPipelineStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class ZeroKeyAndClimaxIntroTest {

    @Test
    fun fitWavBytesToBudget_shrinksOversizedWavToValidRiffUnderBudget() {
        val sampleRate = 8_000
        val totalSamples = sampleRate * 25 // ~400 KB raw PCM
        val rawWav = ByteArray(44 + totalSamples * 2)
        val bb = ByteBuffer.wrap(rawWav).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII))
        bb.putInt(36 + totalSamples * 2)
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))
        bb.put("fmt ".toByteArray(Charsets.US_ASCII))
        bb.putInt(16)
        bb.putShort(1)
        bb.putShort(1)
        bb.putInt(sampleRate)
        bb.putInt(sampleRate * 2)
        bb.putShort(2)
        bb.putShort(16)
        bb.put("data".toByteArray(Charsets.US_ASCII))
        bb.putInt(totalSamples * 2)
        for (i in 0 until totalSamples) {
            bb.putShort(((i % 120) * 140).toShort())
        }

        val maxBudget = 40_000
        val compacted = LongFormRecapEngine.fitWavBytesToBudget(rawWav, maxBytes = maxBudget)
        assertNotNull(compacted)
        val bytes = compacted!!
        assertTrue("Compacted WAV must stay under budget: ${bytes.size}", bytes.size <= maxBudget)
        assertEquals("RIFF", String(bytes.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(bytes.copyOfRange(8, 12), Charsets.US_ASCII))
        val parsed = PcmWavUtils.parseWavPcm(bytes)
        assertEquals(sampleRate, parsed.sampleRate)
        assertTrue("Compacted WAV should preserve non-empty PCM samples", parsed.samplesMono.size >= 1500)
    }

    @Test
    fun geminiRepository_buildsDualMultimodalPromptAndRoutesZeroKeyFirebaseFallback() = runBlocking {
        var firebaseCalled = false
        val repo = GeminiRecapAiRepository(
            context = null,
            firebaseAiAvailableProvider = { true },
            firebaseAiTextGenerator = { prompt, _, _ ->
                firebaseCalled = true
                assertTrue(prompt.contains("DUAL MULTIMODAL INPUT"))
                "အပိုင်း (၁) ဇာတ်လမ်းအဖွင့်။\n\nအပိုင်း (၂) အဓိက ဇာတ်ရှိန်မြင့်တက်မှု။"
            },
        )

        val request = RecapRequest.TextInput(
            text = "Scene action dialogue",
            toolMode = DashboardTool.RECAP,
            targetLanguage = RecapTargetLanguage.MYANMAR,
        )
        val prompt = repo.buildChunkPrompt(
            request = request,
            sourceTitle = "Action Mystery",
            durationMs = 60_000L,
            toolUsed = DashboardTool.ORIGINAL_TO_RECAP,
            targetLang = RecapTargetLanguage.MYANMAR,
            window = RecapTimeWindow(0, 1, 0L, 60_000L, "00:00-01:00"),
            chunkTextOverride = "",
            previousContext = "",
            hasVisualFrames = true,
            hasInlineAudio = true,
        )

        assertTrue(prompt.contains("DUAL MULTIMODAL INPUT (VISUAL SCENE FRAMES + AUDIO CLIP)"))
        val generated = repo.generateTextWithGeminiFailover(prompt = prompt)
        assertTrue(firebaseCalled)
        assertTrue(generated.contains("ဇာတ်လမ်းအဖွင့်"))
    }

    @Test
    fun viralClimaxIntroEngine_selectsPeakAfterIntroAndPrependsClipsAndCuesCleanly() {
        val shortResult = ViralClimaxIntroEngine.selectBestClimaxIntroMoment(
            cues = emptyList(),
            paragraphs = listOf("Too short"),
            totalDurationMs = 5_000L,
        )
        assertNull(shortResult)

        val cues = listOf(
            SrtCue(1, 0L, 5_000L, "Opening calm setup"),
            SrtCue(2, 5_000L, 18_000L, "Climax twist shocking discovery gunshots"),
            SrtCue(3, 18_000L, 30_000L, "Final showdown escape"),
        )
        val buckets = listOf(
            AudioEnergyBucket(0L, 2_000L, 0.12f),
            AudioEnergyBucket(10_000L, 12_000L, 0.94f),
            AudioEnergyBucket(22_000L, 24_000L, 0.55f),
        )

        val plan = ViralClimaxIntroEngine.selectBestClimaxIntroMoment(
            cues = cues,
            paragraphs = cues.map { it.text },
            totalDurationMs = 30_000L,
            audioBuckets = buckets,
            hookTitle = "နောက်ဆုံးမိနစ်မှာ အားလုံး ထိတ်လန့်သွားတဲ့ လျှို့ဝှက်ချက်!",
        )
        assertNotNull(plan)
        val p = plan!!
        assertTrue("Intro duration should be ~1.5s..3.2s", p.durationMs in 1_500L..3_200L)
        assertTrue("Selected climax should occur after opening zone", p.sourceEndMs > 4_000L)
        assertTrue(p.teaserLabelMm.contains("3s Climax Intro"))

        val mainClips = listOf(
            TimelineClip(
                id = "clip_1",
                label = "Clip 1",
                sourceUri = null,
                sourceStartMs = 0L,
                sourceEndMs = 30_000L,
            )
        )
        val prepended = ViralClimaxIntroEngine.buildClimaxIntroPrependedClips(mainClips, null, p)
        val prependedTwice = ViralClimaxIntroEngine.buildClimaxIntroPrependedClips(prepended, null, p)
        assertEquals(2, prependedTwice.size)
        assertEquals(ViralClimaxIntroEngine.CLIMAX_INTRO_CLIP_ID, prependedTwice.first().id)

        val rebased = ViralClimaxIntroEngine.buildRebasedCuesWithClimaxIntro(cues, p)
        assertEquals(4, rebased.size)
        assertEquals(0L, rebased.first().startMs)
        assertEquals(p.durationMs, rebased.first().endMs)
        assertTrue(rebased.first().text.startsWith("🔥 "))
        assertEquals(p.durationMs, rebased[1].startMs)
        assertEquals(p.durationMs + 5_000L, rebased[2].startMs)
    }

    @Test
    fun viralClimaxIntroEngine_whooshImpactSfxIsNonSilentAndClippedSafely() {
        val sampleRate = 24_000
        val riser = ViralClimaxIntroEngine.synthesizeImpactWhooshRiserPcm(
            sampleRate = sampleRate,
            durationMs = 2_800L,
        )
        assertTrue(riser.size > sampleRate * 2)
        val maxAbs = riser.maxOf { abs(it.toInt()) }
        assertTrue("Riser SFX must be audible ($maxAbs)", maxAbs > 2_500)
        assertTrue("Riser SFX must not clip ($maxAbs)", maxAbs < 22_000)

        val baseTrack = ShortArray(sampleRate * 4) { 4_000 }
        val blended = ViralClimaxIntroEngine.overlayWhooshRiserAtStart(
            trackPcm = baseTrack,
            sampleRate = sampleRate,
            introDurationMs = 2_800L,
        )
        assertEquals(baseTrack.size, blended.size)
        // Tail after intro duration stays untouched
        assertEquals(4_000.toShort(), blended.last())
    }

    @Test
    fun zeroKeyPipelineState_exposesSafeDefaultsAndRunningFlags() {
        val initial = ZeroKeyAutoPipelineState()
        assertTrue(initial.config.autoClimaxIntro)
        assertTrue(initial.config.autoExportMp4)
        assertTrue(initial.config.includeImpactSfx)
        assertFalse(initial.isRunning)

        val running = initial.copy(
            status = ZeroKeyAutoPipelineStatus.Running(
                stepIndex = 2,
                totalSteps = 4,
                stageTitle = "Stage 2",
                detail = "Scanning",
                progress = 0.45f,
            )
        )
        assertTrue(running.isRunning)
    }
}
