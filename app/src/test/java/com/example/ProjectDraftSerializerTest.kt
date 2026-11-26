package com.example

import com.example.data.ProjectDraftSerializer
import com.example.data.SrtFormatter
import com.example.model.AutoSocialKit
import com.example.model.BurmeseVoiceProfile
import com.example.model.DashboardTool
import com.example.model.InputMode
import com.example.model.ProjectDraft
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.SocialPlatformPreset
import com.example.model.SrtCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectDraftSerializerTest {

    @Test
    fun `serializeList and deserializeList roundtrip complete draft with Burmese script, cues, and social kit`() {
        val cues = listOf(
            SrtCue(1, 0L, 4_200L, "ပထမ \"အပိုဒ်\" စာတန်း။"),
            SrtCue(2, 4_350L, 9_000L, "Line two\nsecond row"),
        )
        val recap = RecapResult(
            sourceTitle = "Ocean Mystery Recap",
            durationMs = 9_000L,
            paragraphs = cues.map { it.text },
            srtCues = cues,
            srtContent = SrtFormatter.renderSrt(cues),
            isDemoOutput = false,
            toolUsed = DashboardTool.RECAP,
            targetLanguage = RecapTargetLanguage.MYANMAR,
            processedChunkCount = 2,
        )
        val kit = AutoSocialKit(
            titles = listOf("Title A", "Title \"B\""),
            openingHook = "၃ စက္ကန့် Hook!",
            thumbnailTexts = listOf("BIG TWIST", "FULL STORY"),
            captionPost = "Watch now!\nShare with friends.",
            hashtags = listOf("#MiniRecap", "#BurmeseRecap"),
            platform = SocialPlatformPreset.TIKTOK_REELS,
            targetLanguage = RecapTargetLanguage.MYANMAR,
            isAiGenerated = true,
        )
        val completedDraft = ProjectDraft(
            draftId = "draft-1",
            title = "Ocean Mystery Recap",
            updatedAtMillis = 1_760_000_000_000L,
            tool = DashboardTool.SRT,
            inputMode = InputMode.FILE,
            videoUriString = "content://media/external/video/42",
            videoDisplayName = "ocean.mp4",
            videoDurationMs = 9_000L,
            videoUrl = "",
            textInput = "",
            targetLanguage = RecapTargetLanguage.MYANMAR,
            chunkWindowMinutes = 5,
            selectedVoice = BurmeseVoiceProfile.NILA,
            ttsSpeechRate = 1.15f,
            ttsPitch = 0.95f,
            recapResult = recap,
            hasScriptEdits = true,
            selectedSocialPlatform = SocialPlatformPreset.TIKTOK_REELS,
            socialKit = kit,
            importedSrtFileName = "ocean.srt",
            importedSrtCueCount = 2,
        )
        val textOnlyDraft = ProjectDraft(
            draftId = "draft-2",
            title = "Draft URL Work",
            updatedAtMillis = 1_750_000_000_000L,
            tool = DashboardTool.NEWS_VIDEO,
            inputMode = InputMode.URL,
            videoUrl = "https://youtube.com/watch?v=dQw4w9WgXcQ",
            textInput = "Draft notes",
            recapResult = null,
            socialKit = null,
        )

        val encoded = ProjectDraftSerializer.serializeList(listOf(completedDraft, textOnlyDraft))
        val decoded = ProjectDraftSerializer.deserializeList(encoded)

        assertEquals(2, decoded.size)

        val d1 = decoded[0]
        assertEquals("draft-1", d1.draftId)
        assertEquals("Ocean Mystery Recap", d1.title)
        assertEquals(1_760_000_000_000L, d1.updatedAtMillis)
        assertEquals(DashboardTool.SRT, d1.tool)
        assertEquals(InputMode.FILE, d1.inputMode)
        assertEquals("content://media/external/video/42", d1.videoUriString)
        assertEquals("ocean.mp4", d1.videoDisplayName)
        assertEquals(5, d1.chunkWindowMinutes)
        assertEquals(BurmeseVoiceProfile.NILA, d1.selectedVoice)
        assertEquals(1.15f, d1.ttsSpeechRate, 0.01f)
        assertEquals(0.95f, d1.ttsPitch, 0.01f)
        assertTrue(d1.hasScriptEdits)
        assertEquals("ocean.srt", d1.importedSrtFileName)
        assertEquals(2, d1.importedSrtCueCount)

        val r1 = d1.recapResult
        assertNotNull(r1)
        assertEquals(2, r1!!.srtCues.size)
        assertEquals("ပထမ \"အပိုဒ်\" စာတန်း။", r1.srtCues[0].text)
        assertEquals("Line two\nsecond row", r1.srtCues[1].text)
        assertEquals(2, r1.processedChunkCount)

        val k1 = d1.socialKit
        assertNotNull(k1)
        assertEquals(listOf("Title A", "Title \"B\""), k1!!.titles)
        assertEquals("၃ စက္ကန့် Hook!", k1.openingHook)
        assertEquals(SocialPlatformPreset.TIKTOK_REELS, k1.platform)
        assertTrue(k1.isAiGenerated)

        val d2 = decoded[1]
        assertEquals("draft-2", d2.draftId)
        assertEquals(DashboardTool.NEWS_VIDEO, d2.tool)
        assertEquals(InputMode.URL, d2.inputMode)
        assertEquals("https://youtube.com/watch?v=dQw4w9WgXcQ", d2.videoUrl)
        assertNull(d2.recapResult)
        assertNull(d2.socialKit)
    }

    @Test
    fun `deserializeList returns emptyList cleanly on blank or malformed json`() {
        assertTrue(ProjectDraftSerializer.deserializeList("").isEmpty())
        assertTrue(ProjectDraftSerializer.deserializeList("not json").isEmpty())
        assertTrue(ProjectDraftSerializer.deserializeList("[{broken").isEmpty())
    }
}
