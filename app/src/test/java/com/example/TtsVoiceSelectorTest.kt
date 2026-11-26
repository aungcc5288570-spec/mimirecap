package com.example

import com.example.data.TtsVoiceSelector
import com.example.data.VoiceDescriptor
import com.example.model.BurmeseVoiceProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TtsVoiceSelectorTest {

    @Test
    fun `selects male burmese voice for Thiha and female burmese voice for Nila`() {
        val voices = listOf(
            VoiceDescriptor("en-us-x-sfg-local", "en", false, 400, emptySet()),
            VoiceDescriptor("my-mm-x-mya-female-local", "my", false, 400, setOf("female")),
            VoiceDescriptor("my-mm-x-mya-male-local", "my", false, 400, setOf("male")),
        )

        val thiha = TtsVoiceSelector.selectTuning(voices, BurmeseVoiceProfile.THIHA)
        assertTrue(thiha.hasBurmeseVoice)
        assertEquals("my-mm-x-mya-male-local", thiha.voiceName)
        assertTrue(thiha.pitch < 1.0f)

        val nila = TtsVoiceSelector.selectTuning(voices, BurmeseVoiceProfile.NILA)
        assertTrue(nila.hasBurmeseVoice)
        assertEquals("my-mm-x-mya-female-local", nila.voiceName)
        assertTrue(nila.pitch > 1.0f)
    }

    @Test
    fun `uses distinct voices and pitch adjustment when burmese voices lack gender labels`() {
        val voices = listOf(
            VoiceDescriptor("my-mm-voice-a", "my", false, 400, emptySet()),
            VoiceDescriptor("my-mm-voice-b", "my", false, 400, emptySet()),
        )

        val thiha = TtsVoiceSelector.selectTuning(voices, BurmeseVoiceProfile.THIHA)
        val nila = TtsVoiceSelector.selectTuning(voices, BurmeseVoiceProfile.NILA)

        assertTrue(thiha.hasBurmeseVoice)
        assertTrue(nila.hasBurmeseVoice)
        assertEquals("my-mm-voice-a", thiha.voiceName)
        assertEquals("my-mm-voice-b", nila.voiceName)
        assertTrue(thiha.pitch < nila.pitch)
    }

    @Test
    fun `falls back gracefully with pitch separation when no burmese voice is installed`() {
        val voices = listOf(
            VoiceDescriptor("en-us-male-local", "en", false, 400, setOf("male")),
            VoiceDescriptor("en-us-female-local", "en", false, 400, setOf("female")),
        )

        val thiha = TtsVoiceSelector.selectTuning(voices, BurmeseVoiceProfile.THIHA)
        val nila = TtsVoiceSelector.selectTuning(voices, BurmeseVoiceProfile.NILA)

        assertFalse(thiha.hasBurmeseVoice)
        assertFalse(nila.hasBurmeseVoice)
        assertEquals("en-us-male-local", thiha.voiceName)
        assertEquals("en-us-female-local", nila.voiceName)
        assertTrue(thiha.pitch < nila.pitch)
    }
}
