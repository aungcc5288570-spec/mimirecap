package com.example

import com.example.data.ExternalSrtImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalSrtImporterTest {

    @Test
    fun `parseSubtitleFile parses BOM CRLF multi-line srt and strips styling tags`() {
        val raw = "\uFEFF1\r\n" +
            "00:00:01,500 --> 00:00:04,200\r\n" +
            "{\\an8}<i>ပထမအပိုဒ် စာတန်းထိုး</i>\r\n" +
            "ဒုတိယစာကြောင်း\r\n\r\n" +
            "2\r\n" +
            "00:00:05,000 --> 00:00:08,750\r\n" +
            "<font color=\"#FFD700\">Mystery Twist!</font>\r\n"

        val doc = ExternalSrtImporter.parseSubtitleFile(raw, "Movie_Clip_MM.srt")

        assertEquals("Movie_Clip_MM.srt", doc.fileName)
        assertEquals("Movie_Clip_MM", doc.sourceTitle)
        assertEquals(2, doc.cues.size)
        assertEquals(1, doc.cues[0].index)
        assertEquals(1_500L, doc.cues[0].startMs)
        assertEquals(4_200L, doc.cues[0].endMs)
        assertEquals("ပထမအပိုဒ် စာတန်းထိုး\nဒုတိယစာကြောင်း", doc.cues[0].text)
        assertEquals("Mystery Twist!", doc.cues[1].text)
        assertEquals(8_750L, doc.totalDurationMs)
        assertTrue(doc.plainScript.contains("ပထမအပိုဒ် စာတန်းထိုး"))
        assertTrue(doc.rawSrtContent.contains("00:00:05,000 --> 00:00:08,750"))
    }

    @Test
    fun `parseSubtitleFile parses WEBVTT files with short timestamps and ignores headers`() {
        val vtt = """
            WEBVTT
            Kind: captions
            Language: en

            NOTE This is a comment block

            STYLE
            ::cue { color: white; }

            00:12.500 --> 00:15.000 align:start position:0%
            First caption line

            00:02.000 --> 00:05.250
            Out of order earlier line
        """.trimIndent()

        val doc = ExternalSrtImporter.parseSubtitleFile(vtt, "lecture_notes.vtt")

        assertEquals("lecture_notes", doc.sourceTitle)
        assertEquals(2, doc.cues.size)
        // Sorted chronologically & re-indexed
        assertEquals(1, doc.cues[0].index)
        assertEquals(2_000L, doc.cues[0].startMs)
        assertEquals("Out of order earlier line", doc.cues[0].text)
        assertEquals(2, doc.cues[1].index)
        assertEquals(12_500L, doc.cues[1].startMs)
        assertEquals(15_000L, doc.cues[1].endMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parseSubtitleFile rejects invalid non-subtitle content`() {
        ExternalSrtImporter.parseSubtitleFile("Just plain prose without timestamps.", "bad.srt")
    }
}
