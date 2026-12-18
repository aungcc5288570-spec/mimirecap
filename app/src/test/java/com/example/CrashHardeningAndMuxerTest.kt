package com.example

import android.content.SharedPreferences
import android.media.MediaCodec
import android.media.MediaExtractor
import android.os.Build
import com.example.data.ChunkedTimelineRenderEngine
import com.example.data.OvernightAutoPilotEngine
import com.example.data.RecapCheckpointEngine
import com.example.data.safeBoolean
import com.example.data.safeFloat
import com.example.data.safeInt
import com.example.data.safeLong
import com.example.data.safeString
import com.example.data.safeStringSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class CrashHardeningAndMuxerTest {

    @Test
    fun mapExtractorFlagsToCodecFlags_mapsSyncPartialAndStripsEncrypted() {
        val syncOnly = ChunkedTimelineRenderEngine.mapExtractorFlagsToCodecFlags(
            sampleFlags = MediaExtractor.SAMPLE_FLAG_SYNC,
            sdkInt = Build.VERSION_CODES.O,
        )
        assertEquals(MediaCodec.BUFFER_FLAG_KEY_FRAME, syncOnly)

        val partialAndEncrypted = ChunkedTimelineRenderEngine.mapExtractorFlagsToCodecFlags(
            sampleFlags = MediaExtractor.SAMPLE_FLAG_SYNC or
                MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME or
                MediaExtractor.SAMPLE_FLAG_ENCRYPTED,
            sdkInt = Build.VERSION_CODES.O,
        )
        assertEquals(
            MediaCodec.BUFFER_FLAG_KEY_FRAME or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME,
            partialAndEncrypted,
        )

        val preOreoPartial = ChunkedTimelineRenderEngine.mapExtractorFlagsToCodecFlags(
            sampleFlags = MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME,
            sdkInt = Build.VERSION_CODES.N,
        )
        assertEquals(0, preOreoPartial)

        val zeroFlags = ChunkedTimelineRenderEngine.mapExtractorFlagsToCodecFlags(
            sampleFlags = 0,
            sdkInt = Build.VERSION_CODES.O,
        )
        assertEquals(0, zeroFlags)
    }

    @Test
    fun safePrefs_recoversFromTypeMismatchesAndNonFiniteFloats() {
        val prefs = InMemoryCorruptiblePrefs(
            initial = linkedMapOf(
                "bool_key" to 123,
                "int_key" to "not_an_int",
                "long_key" to true,
                "float_key" to "not_a_float",
                "nan_float_key" to Float.NaN,
                "str_key" to 999L,
                "set_key" to "single_string",
                "valid_bool" to true,
                "valid_str" to "hello",
            )
        )

        assertFalse(prefs.safeBoolean("bool_key", false))
        assertEquals(42, prefs.safeInt("int_key", 42))
        assertEquals(9_000L, prefs.safeLong("long_key", 9_000L))
        assertEquals(0.75f, prefs.safeFloat("float_key", 0.75f), 0.0001f)
        assertEquals(1.0f, prefs.safeFloat("nan_float_key", 1.0f), 0.0001f)
        assertEquals("fallback", prefs.safeString("str_key", "fallback"))
        assertEquals(setOf("a"), prefs.safeStringSet("set_key", setOf("a")))

        // Valid values still read cleanly
        assertTrue(prefs.safeBoolean("valid_bool", false))
        assertEquals("hello", prefs.safeString("valid_str", null))

        // Corrupted keys were cleaned up
        assertFalse(prefs.contains("bool_key"))
        assertFalse(prefs.contains("int_key"))
        assertFalse(prefs.contains("long_key"))
        assertFalse(prefs.contains("float_key"))
        assertFalse(prefs.contains("str_key"))
        assertFalse(prefs.contains("set_key"))
    }

    @Test
    fun corruptCheckpointAndQueueJson_returnNullGracefullyWithoutCrashing() {
        val root = createTempDirectory("crash_hardening_test").toFile()
        try {
            val cpDir = File(root, "corrupt_fp").apply { mkdirs() }
            File(cpDir, "checkpoint.json").writeText("{bad_json_truncated")
            assertNull(RecapCheckpointEngine.loadLatestResumableCheckpoint(root, "corrupt_fp"))
            assertNull(RecapCheckpointEngine.findMostRecentResumableCheckpoint(root))

            val queueRoot = File(root, "overnight_queue").apply { mkdirs() }
            File(queueRoot, "queue_state.json").writeText("[not_an_object")
            assertNull(OvernightAutoPilotEngine.loadQueueState(queueRoot))
        } finally {
            root.deleteRecursively()
        }
    }

    private class InMemoryCorruptiblePrefs(
        initial: MutableMap<String, Any?>,
    ) : SharedPreferences {
        private val data = initial

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()

        override fun getString(key: String?, defValue: String?): String? {
            if (!data.containsKey(key)) return defValue
            return data[key] as String?
        }

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
            if (!data.containsKey(key)) return defValues
            return data[key] as MutableSet<String>?
        }

        override fun getInt(key: String?, defValue: Int): Int {
            if (!data.containsKey(key)) return defValue
            return data[key] as Int
        }

        override fun getLong(key: String?, defValue: Long): Long {
            if (!data.containsKey(key)) return defValue
            return data[key] as Long
        }

        override fun getFloat(key: String?, defValue: Float): Float {
            if (!data.containsKey(key)) return defValue
            return data[key] as Float
        }

        override fun getBoolean(key: String?, defValue: Boolean): Boolean {
            if (!data.containsKey(key)) return defValue
            return data[key] as Boolean
        }

        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val removals = mutableListOf<String>()
            private val updates = mutableMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply {
                if (key != null) updates[key] = value
            }

            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
                if (key != null) updates[key] = values
            }

            override fun putInt(key: String?, value: Int) = apply {
                if (key != null) updates[key] = value
            }

            override fun putLong(key: String?, value: Long) = apply {
                if (key != null) updates[key] = value
            }

            override fun putFloat(key: String?, value: Float) = apply {
                if (key != null) updates[key] = value
            }

            override fun putBoolean(key: String?, value: Boolean) = apply {
                if (key != null) updates[key] = value
            }

            override fun remove(key: String?) = apply {
                if (key != null) removals += key
            }

            override fun clear() = apply { clearAll = true }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) data.clear()
                removals.forEach { data.remove(it) }
                data.putAll(updates)
            }
        }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    }
}
