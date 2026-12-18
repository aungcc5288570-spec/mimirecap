package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Play-policy compliant Foreground Service (`foregroundServiceType="dataSync"`) keeping MP4 video
 * rendering & multi-part batch exports alive when the screen turns off or the user switches apps.
 */
class ExportForegroundService : Service() {

    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate + kotlinx.coroutines.CoroutineExceptionHandler { _, t ->
            android.util.Log.e("ExportForegroundService", "Uncaught coroutine failure", t)
        }
    )
    private var observerJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        runCatching { ensureNotificationChannel(this) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL_EXPORT) {
            ExportJobRegistry.cancelActiveExport()
            runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
            stopSelf()
            return START_NOT_STICKY
        }

        val initialState = ExportJobRegistry.state.value
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        runCatching {
            ensureNotificationChannel(this)
            val initialNotif = buildProgressNotification(initialState)
            ServiceCompat.startForeground(this, PROGRESS_NOTIFICATION_ID, initialNotif, fgType)
        }

        if (!initialState.isRunning) {
            runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
            stopSelf()
            return START_NOT_STICKY
        }

        startObservingState()
        return START_NOT_STICKY
    }

    private fun startObservingState() {
        if (observerJob?.isActive == true) return
        observerJob = serviceScope.launch {
            val nm = runCatching {
                getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            }.getOrNull()
            var lastRenderedPercent = -1
            var lastDetail = ""

            ExportJobRegistry.state.collectLatest { state ->
                if (state.isRunning) {
                    val pct = (state.progress * 100f).roundToInt().coerceIn(0, 100)
                    if (pct != lastRenderedPercent || state.detail != lastDetail) {
                        lastRenderedPercent = pct
                        lastDetail = state.detail
                        runCatching {
                            nm?.notify(PROGRESS_NOTIFICATION_ID, buildProgressNotification(state))
                        }
                    }
                } else {
                    runCatching {
                        ServiceCompat.stopForeground(
                            this@ExportForegroundService,
                            ServiceCompat.STOP_FOREGROUND_REMOVE,
                        )
                    }
                    if (!state.wasCancelled) {
                        val summaryNotif = runCatching { buildFinishedNotification(state) }.getOrNull()
                        if (summaryNotif != null) {
                            runCatching {
                                nm?.notify(RESULT_NOTIFICATION_ID, summaryNotif)
                            }
                        }
                    }
                    stopSelf()
                }
            }
        }
    }

    private fun buildProgressNotification(state: BackgroundExportJobState): Notification {
        val pct = (state.progress * 100f).roundToInt().coerceIn(0, 100)
        val title = state.title.ifBlank { "Mini Recap Export" }
        val partPrefix = if (state.totalParts > 1 && state.currentPart > 0) {
            "Part ${state.currentPart}/${state.totalParts} • "
        } else {
            ""
        }
        val body = "${partPrefix}${state.detail.ifBlank { "Rendering MP4…" }} ($pct%)"

        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val cancelIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, ExportForegroundService::class.java).apply {
                action = ACTION_CANCEL_EXPORT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, pct, pct <= 0)
            .setContentIntent(openAppIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.export_fg_cancel_btn),
                cancelIntent,
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun buildFinishedNotification(state: BackgroundExportJobState): Notification? {
        val isSuccess = !state.completedMessage.isNullOrBlank()
        val isError = !state.errorMessage.isNullOrBlank()
        if (!isSuccess && !isError) return null

        val openAppIntent = PendingIntent.getActivity(
            this,
            102,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (isSuccess) {
            getString(R.string.export_fg_done_notif_title)
        } else {
            getString(R.string.export_fg_failed_notif_title)
        }
        val body = state.completedMessage ?: state.errorMessage.orEmpty()

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(
                if (isSuccess) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error
            )
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()
    }

    override fun onDestroy() {
        observerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "mini_recap_export_progress"
        const val PROGRESS_NOTIFICATION_ID = 4201
        const val RESULT_NOTIFICATION_ID = 4202
        const val ACTION_START_OR_SYNC = "com.example.action.START_OR_SYNC_EXPORT"
        const val ACTION_CANCEL_EXPORT = "com.example.action.CANCEL_EXPORT"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                if (nm.getNotificationChannel(CHANNEL_ID) != null) return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.export_fg_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = context.getString(R.string.export_fg_channel_desc)
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }
}
