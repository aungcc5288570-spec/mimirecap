package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

data class MicRecordedSample(
    val wavFile: File,
    val wavBytes: ByteArray,
    val mono16kPcm: ShortArray,
    val durationMs: Long,
)

/**
 * Lightweight 16 kHz mono PCM microphone recorder for 1-Tap Voice Cloning inside the studio.
 * Caps captures at [MAX_DURATION_SEC] (15 seconds) to keep memory small and acoustic analysis fast.
 */
class MicVoiceSampleRecorder(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedSec = MutableStateFlow(0)
    val elapsedSec: StateFlow<Int> = _elapsedSec.asStateFlow()

    private val activeFlag = AtomicBoolean(false)
    private var workerThread: Thread? = null
    private var capturedSamples: ShortArray = ShortArray(0)
    private var capturedSampleCount: Int = 0
    private var recorderError: Throwable? = null

    fun hasRecordPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun startRecording(onAutoStopped: (() -> Unit)? = null): Result<Unit> {
        if (!hasRecordPermission()) {
            return Result.failure(SecurityException("Microphone permission not granted"))
        }
        if (activeFlag.get()) {
            return Result.success(Unit)
        }
        val minBufBytes = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBufBytes <= 0) {
            return Result.failure(IllegalStateException("AudioRecord is unavailable on this device"))
        }
        val bufferBytes = maxOf(minBufBytes * 2, 4096)
        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferBytes,
            )
        }.getOrElse { err ->
            return Result.failure(err)
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { record.release() }
            return Result.failure(IllegalStateException("Could not initialize microphone recorder"))
        }

        val maxSamples = SAMPLE_RATE * MAX_DURATION_SEC
        val pcmBuffer = ShortArray(maxSamples)
        capturedSamples = pcmBuffer
        capturedSampleCount = 0
        recorderError = null
        _elapsedSec.value = 0
        activeFlag.set(true)
        _isRecording.value = true

        workerThread = thread(start = true, isDaemon = true, name = "MicVoiceCloneRecorder") {
            val readChunk = ShortArray(1024)
            var autoCompleted = false
            try {
                record.startRecording()
                val startMs = System.currentTimeMillis()
                while (activeFlag.get() && capturedSampleCount < maxSamples) {
                    val read = record.read(readChunk, 0, readChunk.size)
                    if (read > 0) {
                        val copyCount = minOf(read, maxSamples - capturedSampleCount)
                        System.arraycopy(readChunk, 0, pcmBuffer, capturedSampleCount, copyCount)
                        capturedSampleCount += copyCount
                        val sec = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                            .coerceIn(0, MAX_DURATION_SEC)
                        _elapsedSec.value = sec
                    } else if (read < 0) {
                        break
                    }
                }
                if (capturedSampleCount >= maxSamples && activeFlag.get()) {
                    autoCompleted = true
                }
            } catch (t: Throwable) {
                recorderError = t
            } finally {
                activeFlag.set(false)
                _isRecording.value = false
                runCatching {
                    if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        record.stop()
                    }
                }
                runCatching { record.release() }
                if (autoCompleted) {
                    onAutoStopped?.invoke()
                }
            }
        }

        return Result.success(Unit)
    }

    fun stopAndBuildSample(): Result<MicRecordedSample> {
        activeFlag.set(false)
        runCatching { workerThread?.join(1_500L) }
        workerThread = null
        _isRecording.value = false

        recorderError?.let { err ->
            recorderError = null
            return Result.failure(err)
        }

        val count = capturedSampleCount.coerceIn(0, capturedSamples.size)
        if (count < SAMPLE_RATE / 2) {
            return Result.failure(IllegalStateException("Recording too short — speak for at least 1–2 seconds"))
        }

        val trimmed = capturedSamples.copyOf(count)
        val outDir = File(appContext.cacheDir, "mic_clone_samples").apply { mkdirs() }
        val outWav = File(outDir, "mic_sample_${System.currentTimeMillis()}.wav")
        PcmWavUtils.writeWavFile(outWav, trimmed, SAMPLE_RATE)
        val wavBytes = outWav.readBytes()
        val durationMs = (trimmed.size * 1000L) / SAMPLE_RATE

        return Result.success(
            MicRecordedSample(
                wavFile = outWav,
                wavBytes = wavBytes,
                mono16kPcm = trimmed,
                durationMs = durationMs,
            )
        )
    }

    fun cancelRecording() {
        activeFlag.set(false)
        runCatching { workerThread?.join(800L) }
        workerThread = null
        _isRecording.value = false
        _elapsedSec.value = 0
        capturedSampleCount = 0
        recorderError = null
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val MAX_DURATION_SEC = 15
    }
}
