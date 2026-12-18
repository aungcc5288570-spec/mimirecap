package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BackgroundExportJobState(
    val isRunning: Boolean = false,
    val title: String = "",
    val detail: String = "",
    val progress: Float = 0f,
    val currentPart: Int = 0,
    val totalParts: Int = 0,
    val completedMessage: String? = null,
    val errorMessage: String? = null,
    val wasCancelled: Boolean = false,
)

class ExportProgressReporter internal constructor(
    private val onReport: (detail: String, progress: Float, currentPart: Int, totalParts: Int) -> Unit,
) {
    fun report(
        detail: String,
        progress: Float,
        currentPart: Int = 0,
        totalParts: Int = 0,
    ) {
        onReport(detail, progress.coerceIn(0f, 1f), currentPart, totalParts)
    }
}

/**
 * Coordinates long-running MP4 exports & batch split exports inside a dedicated application-scoped
 * coroutine + [ExportForegroundService], ensuring screen-off and app switching do not interrupt
 * rendering.
 */
object ExportJobRegistry {
    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate + kotlinx.coroutines.CoroutineExceptionHandler { _, t ->
            android.util.Log.e("ExportJobRegistry", "Uncaught background export error", t)
        }
    )

    private val _state = MutableStateFlow(BackgroundExportJobState())
    val state: StateFlow<BackgroundExportJobState> = _state.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    fun startBackgroundExport(
        context: Context,
        title: String,
        initialDetail: String,
        totalParts: Int = 1,
        startForegroundService: Boolean = true,
        onCancelled: () -> Unit = {},
        block: suspend (ExportProgressReporter) -> String,
    ): Job {
        activeJob?.cancel()

        _state.value = BackgroundExportJobState(
            isRunning = true,
            title = title,
            detail = initialDetail,
            progress = 0.02f,
            currentPart = if (totalParts > 1) 1 else 0,
            totalParts = totalParts,
            completedMessage = null,
            errorMessage = null,
            wasCancelled = false,
        )

        if (startForegroundService) {
            runCatching {
                val intent = Intent(context.applicationContext, ExportForegroundService::class.java).apply {
                    action = ExportForegroundService.ACTION_START_OR_SYNC
                }
                ContextCompat.startForegroundService(context.applicationContext, intent)
            }
        }

        val reporter = ExportProgressReporter { detail, progress, currentPart, parts ->
            val current = _state.value
            if (current.isRunning) {
                _state.value = current.copy(
                    detail = detail,
                    progress = progress,
                    currentPart = currentPart,
                    totalParts = if (parts > 0) parts else current.totalParts,
                )
            }
        }

        val job = serviceScope.launch {
            try {
                val completionSummary = block(reporter)
                _state.value = _state.value.copy(
                    isRunning = false,
                    progress = 1f,
                    detail = completionSummary,
                    completedMessage = completionSummary,
                    errorMessage = null,
                    wasCancelled = false,
                )
            } catch (ce: CancellationException) {
                runCatching { onCancelled() }
                _state.value = _state.value.copy(
                    isRunning = false,
                    wasCancelled = true,
                    errorMessage = null,
                    completedMessage = null,
                )
                throw ce
            } catch (t: Throwable) {
                android.util.Log.e("ExportJobRegistry", "Background export failed", t)
                val msg = t.message?.takeIf { it.isNotBlank() } ?: "MP4 Export failed"
                _state.value = _state.value.copy(
                    isRunning = false,
                    errorMessage = msg,
                    completedMessage = null,
                    wasCancelled = false,
                )
            }
        }
        activeJob = job
        return job
    }

    fun cancelActiveExport() {
        val job = activeJob
        if (job != null && job.isActive) {
            job.cancel(CancellationException("Cancelled by user"))
        }
        _state.value = _state.value.copy(
            isRunning = false,
            wasCancelled = true,
        )
    }

    fun clearOutcomeState() {
        val cur = _state.value
        if (!cur.isRunning) {
            _state.value = BackgroundExportJobState()
        }
    }
}
