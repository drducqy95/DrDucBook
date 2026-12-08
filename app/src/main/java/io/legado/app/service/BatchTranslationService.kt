package io.legado.app.service

import android.app.Notification
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.lifecycle.lifecycleScope
import com.drducbook.app.R
import io.legado.app.base.BaseService
import io.legado.app.constant.AppConst
import io.legado.app.constant.IntentAction
import io.legado.app.constant.NotificationId
import io.legado.app.data.appDb
import io.legado.app.model.translation.BatchTranslationCoordinator
import io.legado.app.model.translation.BatchTranslationStatus
import io.legado.app.ui.main.MainActivity
import io.legado.app.utils.activityPendingIntent
import io.legado.app.utils.servicePendingIntent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import splitties.init.appCtx
import splitties.systemservices.notificationManager

class BatchTranslationService : BaseService() {

    private var notificationTitle = "Dịch hàng loạt"
    private var notificationMsg = "Đang chuẩn bị..."
    private var progressCurrent = 0
    private var progressMax = 100

    override fun onCreate() {
        notificationTitle = appCtx.getString(R.string.batch_translation_title)
        notificationMsg = appCtx.getString(R.string.service_starting)
        super.onCreate()
        observeCoordinatorState()
    }

    private fun observeCoordinatorState() {
        lifecycleScope.launch {
            BatchTranslationCoordinator.state.collectLatest { state ->
                when (state.status) {
                    BatchTranslationStatus.RUNNING -> {
                        notificationTitle = state.bookName.ifBlank { getString(R.string.batch_translation_title) }
                        notificationMsg = if (state.totalChapters > 0) {
                            getString(
                                R.string.batch_translation_progress_fmt,
                                state.bookName,
                                state.completedChapters,
                                state.totalChapters,
                                ((state.completedChapters.toFloat() / state.totalChapters) * 100).toInt(),
                            )
                        } else {
                            getString(R.string.batch_translation_status_running)
                        }
                        progressCurrent = state.completedChapters
                        progressMax = state.totalChapters.coerceAtLeast(1)
                        upNotification()
                    }
                    BatchTranslationStatus.PAUSED -> {
                        notificationMsg = getString(R.string.batch_translation_status_paused)
                        upNotification()
                    }
                    BatchTranslationStatus.COMPLETED -> {
                        notificationMsg = getString(R.string.batch_translation_status_completed)
                        upNotification()
                        stopSelf()
                    }
                    BatchTranslationStatus.CANCELLED -> {
                        notificationMsg = getString(R.string.batch_translation_status_cancelled)
                        upNotification()
                        stopSelf()
                    }
                    BatchTranslationStatus.IDLE -> Unit
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            IntentAction.start -> {
                val bookUrl = intent.getStringExtra(EXTRA_BOOK_URL).orEmpty()
                val provider = intent.getStringExtra(EXTRA_PROVIDER).orEmpty()
                val targetLanguage = intent.getStringExtra(EXTRA_TARGET_LANG).orEmpty()
                val startIdx = intent.getIntExtra(EXTRA_START_INDEX, 0)
                val endIdx = intent.getIntExtra(EXTRA_END_INDEX, -1)

                lifecycleScope.launch {
                    val book = appDb.bookDao.getBook(bookUrl)
                    if (book != null) {
                        BatchTranslationCoordinator.start(
                            book = book,
                            provider = provider,
                            targetLanguage = targetLanguage,
                            startIndex = startIdx,
                            endIndex = endIdx,
                            onNotificationUpdate = { title, msg, cur, max ->
                                notificationTitle = title
                                notificationMsg = msg
                                progressCurrent = cur
                                progressMax = max
                                upNotification()
                            }
                        )
                    } else {
                        stopSelf()
                    }
                }
            }
            IntentAction.pause -> BatchTranslationCoordinator.pause()
            IntentAction.resume -> BatchTranslationCoordinator.resume()
            IntentAction.stop -> {
                BatchTranslationCoordinator.cancel()
                stopSelf()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun upNotification() {
        notificationManager.notify(NotificationId.BatchTranslationService, buildNotification())
    }

    private fun buildNotification(): Notification {
        val state = BatchTranslationCoordinator.state.value
        val isPaused = state.status == BatchTranslationStatus.PAUSED

        return NotificationCompat.Builder(this, AppConst.channelIdBatchTranslation)
            .setSmallIcon(R.drawable.ic_translate)
            .setOngoing(true)
            .setContentTitle(notificationTitle)
            .setContentText(notificationMsg)
            .setProgress(progressMax, progressCurrent, progressMax <= 0)
            .setContentIntent(activityPendingIntent<MainActivity>("activity"))
            .apply {
                if (isPaused) {
                    addAction(
                        R.drawable.ic_play,
                        getString(R.string.batch_translation_resume_btn),
                        servicePendingIntent<BatchTranslationService>(IntentAction.resume, 1)
                    )
                } else {
                    addAction(
                        R.drawable.ic_pause,
                        getString(R.string.batch_translation_pause_btn),
                        servicePendingIntent<BatchTranslationService>(IntentAction.pause, 2)
                    )
                }
                addAction(
                    R.drawable.ic_stop_black_24dp,
                    getString(R.string.batch_translation_cancel_btn),
                    servicePendingIntent<BatchTranslationService>(IntentAction.stop, 3)
                )
            }
            .build()
    }

    companion object {
        const val EXTRA_BOOK_URL = "extra_book_url"
        const val EXTRA_PROVIDER = "extra_provider"
        const val EXTRA_TARGET_LANG = "extra_target_lang"
        const val EXTRA_START_INDEX = "extra_start_index"
        const val EXTRA_END_INDEX = "extra_end_index"

        fun start(
            context: Context,
            bookUrl: String,
            provider: String,
            targetLanguage: String,
            startIndex: Int = 0,
            endIndex: Int = -1,
        ) {
            val intent = Intent(context, BatchTranslationService::class.java).apply {
                action = IntentAction.start
                putExtra(EXTRA_BOOK_URL, bookUrl)
                putExtra(EXTRA_PROVIDER, provider)
                putExtra(EXTRA_TARGET_LANG, targetLanguage)
                putExtra(EXTRA_START_INDEX, startIndex)
                putExtra(EXTRA_END_INDEX, endIndex)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pause(context: Context) {
            context.startService(Intent(context, BatchTranslationService::class.java).apply {
                action = IntentAction.pause
            })
        }

        fun resume(context: Context) {
            context.startService(Intent(context, BatchTranslationService::class.java).apply {
                action = IntentAction.resume
            })
        }

        fun stop(context: Context) {
            context.startService(Intent(context, BatchTranslationService::class.java).apply {
                action = IntentAction.stop
            })
        }
    }
}
