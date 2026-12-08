package io.legado.app.service

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.lifecycleScope
import com.drducbook.app.R
import io.legado.app.base.BaseService
import io.legado.app.constant.AppConst
import io.legado.app.constant.IntentAction
import io.legado.app.constant.NotificationId
import io.legado.app.model.audiobook.AudiobookExportCoordinator
import io.legado.app.ui.main.MainActivity
import io.legado.app.utils.activityPendingIntent
import io.legado.app.utils.servicePendingIntent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import splitties.init.appCtx
import splitties.systemservices.notificationManager

class AudiobookExportService : BaseService() {

    private var notificationTitle = "Xuất Sách Nói"
    private var notificationMsg = "Đang chuẩn bị..."
    private var progressCurrent = 0
    private var progressMax = 100
    private var wakeLock: android.os.PowerManager.WakeLock? = null

    override fun onCreate() {
        notificationTitle = "Studio Sách Nói"
        notificationMsg = "Đang khởi động tiến trình xuất..."
        super.onCreate()
        val powerManager = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        wakeLock = powerManager?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "io.legado.app:AudiobookExportWakeLock")?.apply {
            setReferenceCounted(false)
            acquire(12 * 60 * 60 * 1000L)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationId.AudiobookExportService,
                createNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(NotificationId.AudiobookExportService, createNotification())
        }
        observeCoordinatorState()
    }

    private fun observeCoordinatorState() {
        lifecycleScope.launch {
            AudiobookExportCoordinator.state.collectLatest { state ->
                when (state.status) {
                    "RUNNING" -> {
                        notificationTitle = state.bookName.ifBlank { "Xuất Sách Nói" }
                        notificationMsg = if (state.totalChapters > 0) {
                            val percent = ((state.completedChapters.toFloat() / state.totalChapters) * 100).toInt()
                            "Chương ${state.completedChapters}/${state.totalChapters} ($percent%) - ${state.currentChapterTitle}"
                        } else {
                            "Đang tổng hợp giọng đọc..."
                        }
                        progressCurrent = state.completedChapters
                        progressMax = state.totalChapters.coerceAtLeast(1)
                        upNotification()
                    }
                    "COMPLETED" -> {
                        notificationMsg = "Xuất sách nói hoàn tất!"
                        upNotification()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    "CANCELLED" -> {
                        notificationMsg = state.errorMessage ?: "Đã hủy tiến trình"
                        upNotification()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    else -> Unit
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            IntentAction.stop -> {
                AudiobookExportCoordinator.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDestroy() {
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null
        super.onDestroy()
    }

    private fun upNotification() {
        val notification = createNotification()
        notificationManager.notify(NotificationId.AudiobookExportService, notification)
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, AppConst.channelIdDownload)
            .setSmallIcon(R.drawable.ic_volume_up)
            .setContentTitle(notificationTitle)
            .setContentText(notificationMsg)
            .setOngoing(true)
            .setProgress(progressMax, progressCurrent, false)
            .setContentIntent(activityPendingIntent<MainActivity>("main"))
            .addAction(
                R.drawable.ic_stop_black_24dp,
                getString(R.string.cancel),
                servicePendingIntent<AudiobookExportService>(IntentAction.stop),
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, AudiobookExportService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AudiobookExportService::class.java).apply {
                action = IntentAction.stop
            }
            context.startService(intent)
        }
    }
}
