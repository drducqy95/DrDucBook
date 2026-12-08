package io.legado.app.service

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import io.legado.app.constant.AppLog
import io.legado.app.constant.AppPattern
import io.legado.app.constant.IntentAction
import io.legado.app.help.coroutine.ReadAloudWatchdog
import io.legado.app.help.text.SpeechTextMapping
import io.legado.app.help.text.TtsWordProcessor
import io.legado.app.help.text.compactSpeechTextWithOffsets
import io.legado.app.model.ReadAloud
import io.legado.app.model.tts.LocalTtsSynthesis
import io.legado.app.model.tts.parseLocalTtsEngine
import io.legado.app.ui.config.readConfig.ReadConfig
import io.legado.app.utils.servicePendingIntent
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/** On-device, file-backed TTS playback for imported ONNX voice models. */
class LocalTtsReadAloudService : BaseReadAloudService(), Player.Listener {
    companion object {
        private const val TAG = "LocalTTS"
        private const val PREFETCH_LOOKAHEAD_COUNT = 6
        private const val SYNTHESIS_TIMEOUT_MS_BASE = 120_000L
        private const val BUFFERING_TIMEOUT_MS = 25_000L
        private const val MAX_BUFFERING_RECOVERY_ATTEMPTS = 2
    }

    private val player by lazy { ExoPlayer.Builder(this).build() }
    private val bufferingWatchdog by lazy { ReadAloudWatchdog(lifecycleScope) }
    private var generationJob: Job? = null
    private var advanceJob: Job? = null
    private var pendingAdvanceParagraph: Int? = null
    private var pendingAdvanceApplyInterval = false
    private var bufferingRetryParagraph: Int? = null
    private var bufferingRetryCount = 0
    private var prefetchJob: Job? = null
    private var prefetchGeneration = 0L
    private var progressTrackingJob: Job? = null
    private var currentParagraphMapping: SpeechTextMapping? = null
    private var currentParagraphSourceStart = 0
    private var currentParagraphSourceLength = 0
    private var paragraphSourceLengths: List<Int> = emptyList()
    private var nextChapterPrefetchTexts: List<String> = emptyList()
    private var translationStreamMode = false
    private var translationStreamOpen = false
    private var lastTranslationChunkIndex = -1
    private val pendingTranslationAppendIntents = java.util.concurrent.CopyOnWriteArrayList<Intent>()
    private var currentlyPrefetchingIndex: Int? = null
    @Volatile
    private var localSessionId = 0L
    private val sessionLoadLock = Any()
    @Volatile
    private var sessionLoadGeneration = 0L
    private var pendingProgress: Int? = null
    private var sessionBookName: String = ""
    private var sessionBookAuthor: String = ""
    private var sessionBookUrl: String = ""
    private var sessionCoverUrl: String = ""
    private var sessionChapterTitle: String = ""
    private var sessionChapterIndex: Int = -1
    private var consecutiveFailures = 0
    private val maxConsecutiveFailures = 3
    private var isReloadReceiverRegistered = false
    private val modelReloadReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: Intent?) {
            when (intent?.action) {
                IntentAction.localTtsReloadModels -> {
                    LocalTtsSynthesis.clearCache(this@LocalTtsReadAloudService)
                    android.util.Log.i(TAG, "Đã reload LocalTtsSynthesis cache từ broadcast IPC")
                }
                IntentAction.localTtsReloadRules -> {
                    clearPrefetch()
                    TtsWordProcessor.forceReloadFromDb()
                    LocalTtsSynthesis.clearCache(this@LocalTtsReadAloudService)
                    android.util.Log.i(TAG, "Đã reload TtsWordProcessor rules và audio cache từ broadcast IPC")
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent.action == IntentAction.localTtsReloadModels) {
            LocalTtsSynthesis.clearCache(this)
            android.util.Log.i(TAG, "Đã reload LocalTtsSynthesis cache từ start intent")
            return START_NOT_STICKY
        }
        if (intent.action == IntentAction.localTtsReloadRules) {
            clearPrefetch()
            TtsWordProcessor.forceReloadFromDb()
            LocalTtsSynthesis.clearCache(this)
            android.util.Log.i(TAG, "Đã reload TtsWordProcessor rules và audio cache từ start intent")
            return START_NOT_STICKY
        }
        val incomingSessionId = intent.getLongExtra("localTtsSessionId", 0L)
        if (intent.action == IntentAction.localTtsAppendTranslationChunks) {
            if (incomingSessionId != 0L && incomingSessionId != localSessionId) {
                return START_NOT_STICKY
            }
            if (!translationStreamMode) {
                pendingTranslationAppendIntents += intent
                return START_NOT_STICKY
            }
            appendTranslationChunks(intent)
            return START_NOT_STICKY
        }
        if (incomingSessionId != 0L) {
            synchronized(sessionLoadLock) {
                localSessionId = incomingSessionId
            }
        }
        when (intent.action) {
            IntentAction.prevParagraph -> {
                skipToPrevParagraph()
                return START_NOT_STICKY
            }
            IntentAction.nextParagraph -> {
                skipToNextParagraph()
                return START_NOT_STICKY
            }
        }
        super.onStartCommand(intent, flags, startId)
        return START_NOT_STICKY
    }

    override fun publishReadAloudState(state: Int) {
        super.publishReadAloudState(state)
        sendBroadcast(
            Intent(IntentAction.localTtsState)
                .setPackage(packageName)
                .putExtra("state", state)
                .putExtra("localTtsSessionId", localSessionId)
        )
    }

    override fun onCreate() {
        super.onCreate()
        player.addListener(this)
        applySpeechRate()
        TtsWordProcessor.forceReloadFromDb()
        try {
            val filter = android.content.IntentFilter().apply {
                addAction(IntentAction.localTtsReloadModels)
                addAction(IntentAction.localTtsReloadRules)
            }
            androidx.core.content.ContextCompat.registerReceiver(
                this,
                modelReloadReceiver,
                filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            isReloadReceiverRegistered = true
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        lifecycleScope.launch { io.legado.app.model.tts.TtsResourceCoordinator.releaseReaderPriority() }
        if (isReloadReceiverRegistered) {
            runCatching { unregisterReceiver(modelReloadReceiver) }
            isReloadReceiverRegistered = false
        }
        bufferingWatchdog.disarm()
        generationJob?.cancel()
        advanceJob?.cancel()
        clearPrefetch()
        stopProgressTracking()
        player.release()
        LocalTtsSynthesis.clearCache()
        consecutiveFailures = 0
        super.onDestroy()
    }

    /**
     * The local model service is intentionally isolated in :tts_onnx. ReadBook and the event bus
     * are process-local, so receive a file-backed chapter snapshot prepared by ReadAloud instead
     * of trying to resolve the main-process singleton here.
     */
    override fun newReadAloud(play: Boolean, pageIndex: Int, startPos: Int) {
        val request = synchronized(sessionLoadLock) {
            sessionLoadGeneration += 1
            sessionLoadGeneration to localSessionId
        }
        val requestGeneration = request.first
        val requestSessionId = request.second
        translationStreamMode = false
        translationStreamOpen = false
        lastTranslationChunkIndex = -1
        pendingTranslationAppendIntents.clear()
        generationJob?.cancel()
        advanceJob?.cancel()
        advanceJob = null
        pendingAdvanceParagraph = null
        clearPrefetch()
        nextChapterPrefetchTexts = emptyList()
        stopProgressTracking()
        player.stop()
        player.clearMediaItems()
        val path = sessionFilePath
        if (path.isNullOrBlank()) {
            failPlayback("Không nhận được nội dung chương cho TTS local")
            return
        }
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { File(path).readText(Charsets.UTF_8) }
                .onSuccess { rawContent ->
                    if (requestGeneration != sessionLoadGeneration || requestSessionId != localSessionId) {
                        return@onSuccess
                    }
                    var paragraphs: List<String> = emptyList()
                    var offsets: List<Int> = emptyList()
                    var sourceLengths: List<Int> = emptyList()
                    var nextChapterTexts: List<String> = emptyList()
                    var initialParagraphIndex = -1
                    var initialParagraphStartPos = 0
                    var initialCharPos = -1
                    var streamMode = false
                    var streamOpen = false
                    var lastChunkIndex = -1

                    if (rawContent.trimStart().startsWith("{")) {
                        runCatching {
                            val json = org.json.JSONObject(rawContent)
                            sessionBookName = json.optString("bookName", "")
                            sessionBookAuthor = json.optString("bookAuthor", "")
                            sessionBookUrl = json.optString("bookUrl", "")
                            sessionCoverUrl = json.optString("coverUrl", "")
                            sessionChapterTitle = json.optString("chapterTitle", "")
                            sessionChapterIndex = json.optInt("chapterIndex", -1)
                            streamMode = json.optBoolean("translationStreamMode", false)
                            streamOpen = json.optBoolean("translationStreamOpen", false)
                            lastChunkIndex = json.optInt("lastTranslationChunkIndex", -1)
                            val pArray = json.optJSONArray("paragraphs")
                            if (pArray != null) {
                                val pList = ArrayList<String>(pArray.length())
                                val oList = ArrayList<Int>(pArray.length())
                                val sList = ArrayList<Int>(pArray.length())
                                for (i in 0 until pArray.length()) {
                                    val item = pArray.getJSONObject(i)
                                    pList.add(item.getString("text"))
                                    oList.add(item.getInt("chapterPosition"))
                                    sList.add(item.optInt("sourceLength", 0).coerceAtLeast(0))
                                }
                                paragraphs = pList
                                offsets = oList
                                sourceLengths = sList
                            }
                            initialParagraphIndex = json.optInt("initialParagraphIndex", -1)
                            initialParagraphStartPos = json.optInt("initialParagraphStartPos", 0)
                            initialCharPos = json.optInt("initialCharPos", -1)
                            val nextArray = json.optJSONArray("nextChapterParagraphs")
                            if (nextArray != null) {
                                val nList = ArrayList<String>(nextArray.length())
                                for (i in 0 until nextArray.length()) {
                                    val text = nextArray.optString(i)
                                    if (text.isNotBlank()) nList.add(text)
                                }
                                nextChapterTexts = nList
                            }
                        }
                    }

                    if (paragraphs.isEmpty()) {
                        paragraphs = rawContent.split('\n')
                        var currentPos = 0
                        offsets = paragraphs.map { p ->
                            val pos = currentPos
                            currentPos += p.length + 1
                            pos
                        }
                        sourceLengths = List(paragraphs.size) { 0 }
                    }

                    if (paragraphs.none(::isSpeakableText) && !(streamMode && streamOpen)) {
                        launch(Dispatchers.Main) {
                            if (requestGeneration != sessionLoadGeneration || requestSessionId != localSessionId) {
                                return@launch
                            }
                            failPlayback("Chương hiện tại không có nội dung để đọc")
                        }
                        return@onSuccess
                    }

                    var targetIndex = if (paragraphs.isEmpty()) {
                        0
                    } else if (initialParagraphIndex in paragraphs.indices) {
                        initialParagraphIndex
                    } else if (initialCharPos >= 0) {
                        offsets.indexOfLast { it <= initialCharPos }.coerceAtLeast(0)
                    } else {
                        var remaining = startPos.coerceAtLeast(0)
                        var p = 0
                        while (p < paragraphs.lastIndex && remaining > paragraphs[p].length) {
                            remaining -= paragraphs[p].length + 1
                            p++
                        }
                        p
                    }

                    while (targetIndex < paragraphs.size && !isSpeakableText(paragraphs[targetIndex])) {
                        targetIndex++
                    }
                    if (targetIndex >= paragraphs.size) {
                        targetIndex = paragraphs.indices.firstOrNull { isSpeakableText(paragraphs[it]) } ?: 0
                    }

                    if (requestGeneration != sessionLoadGeneration || requestSessionId != localSessionId) {
                        return@onSuccess
                    }

                    val requestAccepted = synchronized(sessionLoadLock) {
                        if (requestGeneration != sessionLoadGeneration || requestSessionId != localSessionId) {
                            false
                        } else {
                            contentList = paragraphs
                            paragraphOffsets = offsets
                            paragraphSourceLengths = sourceLengths
                            nextChapterPrefetchTexts = nextChapterTexts
                            translationStreamMode = streamMode
                            translationStreamOpen = streamOpen
                            lastTranslationChunkIndex = lastChunkIndex
                            nowSpeak = when {
                                paragraphs.isEmpty() && streamMode && streamOpen -> -1
                                paragraphs.isEmpty() -> 0
                                else -> targetIndex.coerceIn(0, paragraphs.lastIndex)
                            }
                            paragraphStartPos = if (targetIndex == initialParagraphIndex) {
                                initialParagraphStartPos.coerceAtLeast(0)
                            } else {
                                0
                            }
                            readAloudNumber = paragraphOffsets.getOrElse(nowSpeak) { 0 } + paragraphStartPos
                            this@LocalTtsReadAloudService.pageIndex = pageIndex
                            true
                        }
                    }
                    if (!requestAccepted) return@onSuccess

                    launch(Dispatchers.Main) {
                        if (requestGeneration != sessionLoadGeneration || requestSessionId != localSessionId) {
                            return@launch
                        }
                        if (translationStreamMode && pendingTranslationAppendIntents.isNotEmpty()) {
                            val pendingIntents = pendingTranslationAppendIntents.toList()
                            pendingTranslationAppendIntents.clear()
                            pendingIntents.forEach(::appendTranslationChunks)
                        } else {
                            pendingTranslationAppendIntents.clear()
                        }
                        upMediaMetadata(showContent = true)
                        if (play) play() else pageChanged = true
                    }
                }
                .onFailure { error ->
                    if (requestGeneration != sessionLoadGeneration || requestSessionId != localSessionId) {
                        return@onFailure
                    }
                    lifecycleScope.launch(Dispatchers.Main) {
                        if (requestGeneration != sessionLoadGeneration || requestSessionId != localSessionId) {
                            return@launch
                        }
                        AppLog.put("Không thể đọc snapshot TTS local\n${error.localizedMessage}", error)
                        failPlayback("Không thể đọc nội dung chương")
                    }
                }
        }
    }

    private fun normalizeTtsParagraph(value: String): String = value
        .replace('\u00A0', ' ')
        .replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    private var activeEngineOverride: String? = null

    private fun resolveActiveEngineReference(): String {
        activeEngineOverride?.let { if (parseLocalTtsEngine(it) != null) return it }
        val ref = sessionTtsEngine ?: ReadAloud.ttsEngine.orEmpty()
        if (parseLocalTtsEngine(ref) != null) return ref
        val firstModel = io.legado.app.model.tts.LocalTtsModelRegistry(this).list().firstOrNull() ?: return ref
        val fallback = "local-tts:${firstModel.id}:${firstModel.defaultVoiceId}"
        activeEngineOverride = fallback
        return fallback
    }

    override fun play() {
        lifecycleScope.launch { io.legado.app.model.tts.TtsResourceCoordinator.acquireReaderPriority() }
        pageChanged = false
        if (!requestFocus()) return
        if (contentList.isEmpty()) {
            if (translationStreamMode && translationStreamOpen) {
                super.play()
                requestAdvanceAfter(nowSpeak, applyInterval = false)
                return
            }
            AppLog.putDebug("Danh sách đọc bằng model local đang trống")
            failPlayback("Chương hiện tại chưa sẵn sàng để đọc")
            return
        }
        super.play()

        // Check if full chapter audio already cached in AudiobookStudio
        if (nowSpeak <= 0 && paragraphStartPos == 0 && sessionBookName.isNotBlank() && sessionChapterIndex >= 0) {
            val engineReference = resolveActiveEngineReference()
            val parsed = parseLocalTtsEngine(engineReference)
            val modelId = parsed?.modelId ?: engineReference
            val voiceId = parsed?.voiceId ?: 0
            val cachedFile = io.legado.app.model.audiobook.AudiobookStorage.getValidChapterAudioFile(
                sessionBookName,
                sessionChapterIndex,
                modelId,
                voiceId
            )
            if (cachedFile != null) {
                player.stop()
                player.clearMediaItems()
                val mediaItem = MediaItem.Builder()
                    .setUri(Uri.fromFile(cachedFile))
                    .setMediaId("cached_chapter_${sessionChapterIndex}")
                    .build()
                player.setMediaItem(mediaItem)
                applySpeechRate()
                player.prepare()
                if (!pause) {
                    notifyDucking(true)
                    player.play()
                }
                upMediaMetadata(showContent = true)
                return
            }
        }

        synthesizeCurrentParagraph()
    }

    private fun synthesizeCurrentParagraph() {
        val engineReference = resolveActiveEngineReference()
        if (parseLocalTtsEngine(engineReference) == null) {
            failPlayback("Cấu hình model TTS local không hợp lệ")
            return
        }
        val request = speechRequestFor(
            paragraphIndex = nowSpeak,
            paragraphStartPosition = paragraphStartPos,
            engineReference = engineReference,
        )
        if (request == null) {
            val next = nextSpeechRequestAfter(nowSpeak, engineReference)
            if (next != null) {
                nowSpeak = next.paragraphIndex
                readAloudNumber = chapterOffsetForParagraph(nowSpeak)
                paragraphStartPos = 0
                synthesizeCurrentParagraph()
            } else {
                nextChapter()
            }
            return
        }

        playNextRequest(request)
    }

    private fun playNextRequest(request: LocalTtsRequest) {
        generationJob?.cancel()
        generationJob = lifecycleScope.launch {
            try {
                val timeoutMs = (SYNTHESIS_TIMEOUT_MS_BASE + request.text.length * 150L).coerceIn(120_000L, 360_000L)
                android.util.Log.i(TAG, "playNextRequest: paragraph=${request.paragraphIndex}, len=${request.text.length}, timeout=${timeoutMs}ms, raw='${request.sourceRawText.take(80)}', processed='${request.text.take(80)}'")
                // 1. Check if already in disk cache (from prefetch)
                val cached = LocalTtsSynthesis.getCachedWav(
                    context = this@LocalTtsReadAloudService,
                    engineReference = request.engineReference,
                    text = request.text,
                )
                val wav = if (cached != null) {
                    cached
                } else {
                    val isPrefetchingTarget = (currentlyPrefetchingIndex == request.paragraphIndex && prefetchJob?.isActive == true)
                    if (isPrefetchingTarget) {
                        withTimeoutOrNull(timeoutMs) {
                            while (prefetchJob?.isActive == true && currentlyPrefetchingIndex == request.paragraphIndex) {
                                val ready = LocalTtsSynthesis.getCachedWav(
                                    context = this@LocalTtsReadAloudService,
                                    engineReference = request.engineReference,
                                    text = request.text,
                                )
                                if (ready != null) return@withTimeoutOrNull ready
                                delay(60)
                            }
                            LocalTtsSynthesis.getCachedWav(
                                context = this@LocalTtsReadAloudService,
                                engineReference = request.engineReference,
                                text = request.text,
                            ) ?: synthesizeToWav(request)
                        }
                    } else {
                        clearPrefetch()
                        withTimeoutOrNull(timeoutMs) {
                            synthesizeToWav(request)
                        }
                    }
                }

                if (wav == null || !wav.isFile || wav.length() <= LocalTtsSynthesis.WAV_HEADER_SIZE) {
                    consecutiveFailures++
                    android.util.Log.w(TAG, "Tổng hợp TTS đoạn ${request.paragraphIndex} không có âm thanh hoặc quá thời gian chờ ($consecutiveFailures/$maxConsecutiveFailures)")
                    AppLog.put("Tổng hợp TTS đoạn ${request.paragraphIndex} thất bại ($consecutiveFailures/$maxConsecutiveFailures)")
                    if (consecutiveFailures >= maxConsecutiveFailures) {
                        withContext(Dispatchers.Main) {
                            failPlayback("Tổng hợp TTS thất bại liên tiếp $maxConsecutiveFailures đoạn. Đã tạm dừng đọc để kiểm tra model giọng đọc.")
                        }
                        return@launch
                    }
                    withContext(Dispatchers.Main) {
                        skipToNextParagraph()
                    }
                    return@launch
                }

                consecutiveFailures = 0

                withContext(Dispatchers.Main.immediate) {
                    if (pause) return@withContext
                    val currentMediaId = player.currentMediaItem?.mediaId
                    val isCurrentTarget = (currentMediaId == request.paragraphIndex.toString())
                    if (isCurrentTarget) {
                        fillQueueFromCache(request.paragraphIndex, request.engineReference)
                        if (!pause && !player.isPlaying) {
                            notifyDucking(true)
                            player.play()
                        }
                    } else {
                        var targetPlaylistIndex = -1
                        for (i in 0 until player.mediaItemCount) {
                            if (player.getMediaItemAt(i).mediaId == request.paragraphIndex.toString()) {
                                targetPlaylistIndex = i
                                break
                            }
                        }
                        if (targetPlaylistIndex >= 0) {
                            // Track is already in queue
                            val isCurrentlyPlayingOther = player.isPlaying && player.currentMediaItemIndex != targetPlaylistIndex
                            if (!isCurrentlyPlayingOther) {
                                if (player.currentMediaItemIndex != targetPlaylistIndex) {
                                    player.seekToDefaultPosition(targetPlaylistIndex)
                                }
                                fillQueueFromCache(request.paragraphIndex, request.engineReference)
                                if (!pause && !player.isPlaying) {
                                    notifyDucking(true)
                                    player.play()
                                }
                            }
                        } else {
                            val mediaItem = MediaItem.Builder()
                                .setUri(Uri.fromFile(wav))
                                .setMediaId(request.paragraphIndex.toString())
                                .build()
                            val isInitialStart = (player.mediaItemCount == 0 || player.playbackState == Player.STATE_IDLE)
                            if (isInitialStart) {
                                player.setMediaItem(mediaItem)
                                applySpeechRate()

                                // Warm-start Pre-buffering: Nếu đoạn khởi đầu quá ngắn (< 3.5s, ví dụ Tiêu đề chương),
                                // Chỉ kiểm tra cache đã có sẵn (getCachedWav) để nạp vào playlist,
                                // TUYỆT ĐỐI KHÔNG gọi synthesizeToWav đồng bộ tại đây vì sẽ block audio playback của đoạn 0!
                                val sampleRate = 24000
                                val audioBytes = (wav.length() - LocalTtsSynthesis.WAV_HEADER_SIZE).coerceAtLeast(0)
                                val durationSec = audioBytes.toFloat() / (sampleRate * 2)
                                if (durationSec < 3.5f) {
                                    val immediateNext = nextSpeechRequestAfter(request.paragraphIndex, request.engineReference)
                                    if (immediateNext != null) {
                                        val nextWav = LocalTtsSynthesis.getCachedWav(this@LocalTtsReadAloudService, immediateNext.engineReference, immediateNext.text)
                                        if (nextWav != null && nextWav.isFile && nextWav.length() > LocalTtsSynthesis.WAV_HEADER_SIZE) {
                                            val nextItem = MediaItem.Builder()
                                                .setUri(Uri.fromFile(nextWav))
                                                .setMediaId(immediateNext.paragraphIndex.toString())
                                                .build()
                                            player.addMediaItem(nextItem)
                                            android.util.Log.i(TAG, "Warm-start pre-buffering: Đã nạp trước Đoạn ${immediateNext.paragraphIndex} cùng Đoạn ${request.paragraphIndex} từ cache")
                                        }
                                    }
                                }

                                player.prepare()
                                if (!pause) {
                                    notifyDucking(true)
                                    player.play()
                                }
                            } else {
                                player.addMediaItem(mediaItem)
                                // TUYỆT ĐỐI KHÔNG seek khi player đang phát (isPlaying = true)
                                // Chỉ seek khi player đã kết thúc danh sách trước đó (STATE_ENDED)
                                if (player.playbackState == Player.STATE_ENDED) {
                                    val newIndex = player.mediaItemCount - 1
                                    player.seekToDefaultPosition(newIndex)
                                    player.prepare()
                                    if (!pause) {
                                        notifyDucking(true)
                                        player.play()
                                    }
                                }
                            }
                            fillQueueFromCache(request.paragraphIndex, request.engineReference)

                            // Warm-up buffering: Luôn kiểm tra và nạp ngay đoạn tiếp theo nếu đã có sẵn trong cache
                            val immediateNext = nextSpeechRequestAfter(request.paragraphIndex, request.engineReference)
                            if (immediateNext != null) {
                                val nextWav = LocalTtsSynthesis.getCachedWav(this@LocalTtsReadAloudService, immediateNext.engineReference, immediateNext.text)
                                if (nextWav != null && nextWav.isFile && nextWav.length() > LocalTtsSynthesis.WAV_HEADER_SIZE) {
                                    val alreadyQueued = (0 until player.mediaItemCount).any {
                                        player.getMediaItemAt(it).mediaId == immediateNext.paragraphIndex.toString()
                                    }
                                    if (!alreadyQueued) {
                                        val nextItem = MediaItem.Builder()
                                            .setUri(Uri.fromFile(nextWav))
                                            .setMediaId(immediateNext.paragraphIndex.toString())
                                            .build()
                                        player.addMediaItem(nextItem)
                                        android.util.Log.i(TAG, "Warm-up buffering: Đã nạp đoạn ${immediateNext.paragraphIndex} vào hàng đợi trước khi phát.")
                                    }
                                }
                            }
                        }
                    }

                    // Chỉ cập nhật nowSpeak và mapping khi đoạn này đang thực sự phát hoặc player chưa phát
                    val activePlayingMediaId = player.currentMediaItem?.mediaId
                    if (activePlayingMediaId == request.paragraphIndex.toString() || !player.isPlaying) {
                        nowSpeak = request.paragraphIndex
                        readAloudNumber = chapterOffsetForParagraph(request.paragraphIndex) + request.paragraphStartPosition
                        paragraphStartPos = request.paragraphStartPosition
                        pendingProgress = readAloudNumber + 1
                        currentParagraphMapping = compactSpeechTextWithOffsets(
                            request.sourceRawText,
                            readAloudNumber,
                            LocalTtsSynthesis.speechTextScope(this@LocalTtsReadAloudService, request.engineReference),
                        )
                        currentParagraphSourceStart = readAloudNumber
                        currentParagraphSourceLength = paragraphSourceLengths
                            .getOrElse(request.paragraphIndex) { 0 }
                        publishPendingProgress()
                        startProgressTracking()
                        upMediaMetadata(showContent = true)
                    }
                }

                if (!pause && nowSpeak == request.paragraphIndex) {
                    triggerPrefetchPipeline(request.paragraphIndex, request.engineReference)
                }
            } catch (error: Throwable) {
                if (error is CancellationException) return@launch
                AppLog.put("Lỗi tổng hợp giọng đọc local\n${error.localizedMessage}", error, true)
                android.util.Log.e(TAG, "Lỗi tổng hợp đoạn ${request.paragraphIndex}: ${error.localizedMessage}", error)
                withContext(Dispatchers.Main) {
                    skipToNextParagraph()
                }
            }
        }
    }

    private fun requestAdvanceAfter(paragraphIndex: Int, applyInterval: Boolean) {
        if (pause) {
            pendingAdvanceParagraph = paragraphIndex
            pendingAdvanceApplyInterval = applyInterval
            return
        }
        advanceJob?.cancel()
        pendingAdvanceParagraph = null
        advanceJob = lifecycleScope.launch {
            if (pause) {
                pendingAdvanceParagraph = paragraphIndex
                pendingAdvanceApplyInterval = applyInterval
                return@launch
            }

            val engineReference = resolveActiveEngineReference()
            val nextRequest = nextSpeechRequestAfter(paragraphIndex, engineReference)
            if (nextRequest == null) {
                if (translationStreamMode && translationStreamOpen) {
                    pendingAdvanceParagraph = paragraphIndex
                    pendingAdvanceApplyInterval = applyInterval
                    return@launch
                }
                autoCacheCompletedChapter(engineReference)
                nextChapter()
                return@launch
            }

            if (applyInterval) {
                val interval = ReadConfig.ttsParagraphInterval.toLong().coerceAtLeast(0)
                if (interval > 0) delay(interval)
            }
            if (!pause) {
                playNextRequest(nextRequest)
            }
        }
    }

    private fun autoCacheCompletedChapter(engineReference: String) {
        val bookName = sessionBookName
        val chapterIdx = sessionChapterIndex
        val chapterTitle = sessionChapterTitle
        if (bookName.isBlank() || chapterIdx < 0 || contentList.isEmpty()) return

        val parsed = parseLocalTtsEngine(engineReference)
        val modelId = parsed?.modelId ?: engineReference
        val voiceId = parsed?.voiceId ?: 0
        val registry = io.legado.app.model.tts.LocalTtsModelRegistry(this@LocalTtsReadAloudService)
        val voiceName = registry.get(modelId)?.voices?.firstOrNull { it.id == voiceId }?.name
            ?: (parsed?.voiceId?.toString() ?: "Default")

        if (io.legado.app.model.audiobook.AudiobookStorage.isChapterCached(bookName, chapterIdx, modelId, voiceId)) {
            return
        }

        val allTexts = contentList.toList()
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val speakableParagraphs = allTexts.map { normalizeTtsParagraph(it) }.filter { isSpeakableText(it) }
                if (speakableParagraphs.isEmpty()) return@launch

                val pcmBuffers = mutableListOf<FloatArray>()
                var detectedSampleRate = 24000

                for (text in speakableParagraphs) {
                    val wav = LocalTtsSynthesis.getCachedWav(
                        context = this@LocalTtsReadAloudService,
                        engineReference = engineReference,
                        text = text,
                    ) ?: continue

                    if (wav.isFile && wav.length() > LocalTtsSynthesis.WAV_HEADER_SIZE) {
                        val (samples, sRate) = io.legado.app.model.audiobook.AudiobookStorage.readWavSamplesAndRate(wav)
                        if (samples.isNotEmpty()) {
                            pcmBuffers.add(samples)
                            detectedSampleRate = sRate
                        }
                    }
                }

                if (pcmBuffers.isEmpty()) return@launch

                val totalSamplesCount = pcmBuffers.sumOf { it.size }
                val mergedPcm = FloatArray(totalSamplesCount)
                var offset = 0
                for (buf in pcmBuffers) {
                    System.arraycopy(buf, 0, mergedPcm, offset, buf.size)
                    offset += buf.size
                }

                io.legado.app.model.audiobook.AudiobookStorage.saveChapterAudio(
                    bookName = bookName,
                    bookAuthor = sessionBookAuthor,
                    bookUrl = sessionBookUrl,
                    coverUrl = sessionCoverUrl,
                    chapterIndex = chapterIdx,
                    chapterTitle = chapterTitle,
                    pcmSamples = mergedPcm,
                    sampleRate = detectedSampleRate,
                    modelId = modelId,
                    voiceId = voiceId,
                    voiceName = voiceName,
                    format = "mp3",
                )
                android.util.Log.i(TAG, "Tự động lưu sách nói chương $chapterIdx của $bookName thành công")
            } catch (e: Throwable) {
                android.util.Log.w(TAG, "Lỗi tự động lưu cache sách nói: ${e.localizedMessage}")
            }
        }
    }

    private fun appendTranslationChunks(intent: Intent) {
        if (!translationStreamMode) return
        val chunks = runCatching {
            org.json.JSONArray(intent.getStringExtra("translatedChunks").orEmpty())
        }.getOrNull()
        val appendedTexts = mutableListOf<String>()
        val appendedOffsets = mutableListOf<Int>()
        val appendedSourceLengths = mutableListOf<Int>()
        if (chunks != null) {
            for (i in 0 until chunks.length()) {
                val chunk = chunks.optJSONObject(i) ?: continue
                val chunkIndex = chunk.optInt("index", -1)
                if (chunkIndex < 0 || chunkIndex <= lastTranslationChunkIndex) continue

                val translatedContent = chunk.optString("text").replace("\r\n", "\n")
                val sourceStart = chunk.optInt("sourceStartOffset", 0).coerceAtLeast(0)
                val sourceLength = chunk.optInt("sourceLength", 0).coerceAtLeast(0)
                val lines = translatedContent.split(Regex("\\n+"))
                    .filter(String::isNotBlank)
                val totalWeight = lines.sumOf { it.length.coerceAtLeast(1) }.coerceAtLeast(1)
                var sourceOffset = sourceStart
                var remainingSourceLength = sourceLength
                lines.forEachIndexed { lineIndex, line ->
                    val lineSourceLength = if (lineIndex == lines.lastIndex) {
                        remainingSourceLength
                    } else {
                        (sourceLength.toLong() * line.length.coerceAtLeast(1) / totalWeight)
                            .toInt()
                            .coerceIn(0, remainingSourceLength)
                    }
                    appendedTexts += line
                    appendedOffsets += sourceOffset
                    appendedSourceLengths += lineSourceLength
                    sourceOffset += lineSourceLength
                    remainingSourceLength -= lineSourceLength
                }
                lastTranslationChunkIndex = chunkIndex
            }
        }

        if (appendedTexts.isNotEmpty()) {
            contentList = contentList + appendedTexts
            paragraphOffsets = paragraphOffsets + appendedOffsets
            paragraphSourceLengths = paragraphSourceLengths + appendedSourceLengths
            clearPrefetch()
        }
        translationStreamOpen = intent.getBooleanExtra("translationStreamOpen", translationStreamOpen)

        val waitingParagraph = pendingAdvanceParagraph
        if (waitingParagraph != null && !pause && (appendedTexts.isNotEmpty() || !translationStreamOpen)) {
            lifecycleScope.launch {
                advanceJob?.join()
                val paragraph = pendingAdvanceParagraph ?: return@launch
                val applyInterval = pendingAdvanceApplyInterval
                if (!pause) requestAdvanceAfter(paragraph, applyInterval)
            }
        }
    }

    private fun isSpeakableText(value: String): Boolean {
        val engineReference = resolveActiveEngineReference()
        val scope = LocalTtsSynthesis.speechTextScope(this, engineReference)
        val normalized = compactSpeechTextWithOffsets(value, scope = scope).speechText
        return normalized.isNotEmpty() &&
            normalized.any { it.isLetterOrDigit() } &&
            !normalized.matches(AppPattern.notReadAloudRegex)
    }

    private fun notifyDucking(duck: Boolean) {
        if (duck) {
            io.legado.app.model.audio.TtsBgmPlayer.duck()
            sendBroadcast(Intent(IntentAction.localTtsDuck).setPackage(packageName))
        } else {
            io.legado.app.model.audio.TtsBgmPlayer.unduck()
            sendBroadcast(Intent(IntentAction.localTtsUnduck).setPackage(packageName))
        }
    }

    private fun armBufferingWatchdog(bufferingParagraph: Int) {
        bufferingWatchdog.armFixed(BUFFERING_TIMEOUT_MS) {
            lifecycleScope.launch {
                val currentParagraph = player.currentMediaItem?.mediaId?.toIntOrNull() ?: nowSpeak
                if (pause || player.playbackState != Player.STATE_BUFFERING || currentParagraph != bufferingParagraph) {
                    return@launch
                }

                if (bufferingRetryParagraph != bufferingParagraph) {
                    bufferingRetryParagraph = bufferingParagraph
                    bufferingRetryCount = 0
                }
                if (bufferingRetryCount < MAX_BUFFERING_RECOVERY_ATTEMPTS) {
                    bufferingRetryCount++
                    AppLog.put("Local TTS buffering đoạn $bufferingParagraph quá ${BUFFERING_TIMEOUT_MS / 1000}s; thử phát lại cùng đoạn")
                    runCatching {
                        player.prepare()
                        player.play()
                    }.onFailure { error ->
                        AppLog.put("Không thể nạp lại đoạn TTS $bufferingParagraph\n${error.localizedMessage}", error)
                    }
                    armBufferingWatchdog(bufferingParagraph)
                } else {
                    AppLog.put("Local TTS vẫn buffering sau khi thử lại; tự động chuyển sang đoạn kế tiếp")
                    android.util.Log.w(TAG, "Local TTS vẫn buffering đoạn $bufferingParagraph sau retry; tự động chuyển đoạn")
                    skipToNextParagraph()
                }
            }
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        android.util.Log.i(TAG, "[TTS-EXO] onPlaybackStateChanged: state=$playbackState, currentIdx=${player.currentMediaItemIndex}, count=${player.mediaItemCount}, mediaId=${player.currentMediaItem?.mediaId}")
        when (playbackState) {
            Player.STATE_BUFFERING -> {
                notifyDucking(false)
                val bufferingParagraph = player.currentMediaItem?.mediaId?.toIntOrNull() ?: nowSpeak
                armBufferingWatchdog(bufferingParagraph)
            }
            Player.STATE_READY -> {
                bufferingWatchdog.disarm()
                bufferingRetryParagraph = null
                bufferingRetryCount = 0
                if (!pause) {
                    notifyDucking(true)
                    player.play()
                    publishPendingProgress()
                    startProgressTracking()
                }
            }
            Player.STATE_ENDED -> {
                notifyDucking(false)
                bufferingWatchdog.disarm()
                stopProgressTracking()
                val currentMediaId = player.currentMediaItem?.mediaId.orEmpty()
                if (currentMediaId.startsWith("cached_chapter_")) {
                    nextChapter()
                    return
                }

                // Nếu trong playlist vẫn còn item kế tiếp, tự động seek sang và phát tiếp
                if (player.currentMediaItemIndex < player.mediaItemCount - 1) {
                    val nextIndex = player.currentMediaItemIndex + 1
                    val nextItem = player.getMediaItemAt(nextIndex)
                    android.util.Log.i(TAG, "ExoPlayer STATE_ENDED nhưng playlist còn item, seek sang index=$nextIndex (id=${nextItem.mediaId})")
                    player.seekToDefaultPosition(nextIndex)
                    player.prepare()
                    player.play()
                    return
                }

                val endedParagraph = currentMediaId.toIntOrNull() ?: nowSpeak
                requestAdvanceAfter(endedParagraph, applyInterval = true)
            }
            Player.STATE_IDLE -> {
                notifyDucking(false)
                bufferingWatchdog.disarm()
            }
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) {
            startProgressTracking()
        } else {
            stopProgressTracking()
            publishPendingProgress()
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        android.util.Log.i(TAG, "[TTS-EXO] onMediaItemTransition: nextPara=${mediaItem?.mediaId}, reason=$reason, count=${player.mediaItemCount}")
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) return
        val nextParagraph = mediaItem?.mediaId?.toIntOrNull() ?: return
        if (nextParagraph == nowSpeak && currentParagraphMapping?.isEmpty == false) {
            android.util.Log.i(TAG, "[TTS-EXO] onMediaItemTransition: nextParagraph=$nextParagraph is already active nowSpeak with mapping, skipping redundant reinit.")
            return
        }
        onParagraphTransition(nextParagraph)
    }

    private fun onParagraphTransition(nextParagraph: Int) {
        advanceJob?.cancel()
        advanceJob = null

        val engineReference = resolveActiveEngineReference()
        nowSpeak = nextParagraph
        readAloudNumber = chapterOffsetForParagraph(nextParagraph)
        paragraphStartPos = 0
        val source = contentList.getOrNull(nextParagraph).orEmpty()
        android.util.Log.i(TAG, "onParagraphTransition: para=$nextParagraph, srcLen=${source.length}, src='${source.take(80)}'")
        currentParagraphMapping = compactSpeechTextWithOffsets(
            source,
            readAloudNumber,
            LocalTtsSynthesis.speechTextScope(this, engineReference),
        )
        currentParagraphSourceStart = readAloudNumber
        currentParagraphSourceLength = paragraphSourceLengths.getOrElse(nextParagraph) { 0 }
        bufferingRetryParagraph = null
        bufferingRetryCount = 0
        pendingProgress = readAloudNumber + 1
        if (!pause) {
            notifyDucking(true)
            player.play()
            publishPendingProgress()
            startProgressTracking()
        }
        upMediaMetadata(showContent = true)
        pendingAdvanceParagraph = null

        if (player.currentMediaItemIndex > 2) {
            player.removeMediaItems(0, player.currentMediaItemIndex - 1)
        }

        fillQueueFromCache(nextParagraph, engineReference)

        val isPrefetchingAhead = (prefetchJob?.isActive == true && (currentlyPrefetchingIndex ?: -1) > nextParagraph)
        if (!isPrefetchingAhead) {
            triggerPrefetchPipeline(nextParagraph, engineReference)
        }
    }

    private fun fillQueueFromCache(fromIndex: Int, engineReference: String) {
        if (pause) return
        if (ReadConfig.ttsParagraphInterval > 0) return
        var cursor = if (player.mediaItemCount > 0) {
            player.getMediaItemAt(player.mediaItemCount - 1).mediaId.toIntOrNull() ?: fromIndex
        } else {
            fromIndex
        }
        while (player.mediaItemCount < 4) {
            val nextReq = nextSpeechRequestAfter(cursor, engineReference) ?: break
            val cachedWav = LocalTtsSynthesis.getCachedWav(
                context = this,
                engineReference = nextReq.engineReference,
                text = nextReq.text,
            )
            if (cachedWav != null && cachedWav.isFile && cachedWav.length() > LocalTtsSynthesis.WAV_HEADER_SIZE) {
                val alreadyQueued = (0 until player.mediaItemCount).any {
                    player.getMediaItemAt(it).mediaId == nextReq.paragraphIndex.toString()
                }
                if (!alreadyQueued) {
                    val nextItem = MediaItem.Builder()
                        .setUri(Uri.fromFile(cachedWav))
                        .setMediaId(nextReq.paragraphIndex.toString())
                        .build()
                    player.addMediaItem(nextItem)
                    AppLog.putDebug("Local TTS đã xếp hàng từ cache: paragraph=${nextReq.paragraphIndex}, count=${player.mediaItemCount}")
                    if (player.playbackState == Player.STATE_ENDED) {
                        val targetIndex = player.mediaItemCount - 1
                        android.util.Log.i(TAG, "ExoPlayer STATE_ENDED trong fillQueue, seek sang targetIndex=$targetIndex (paragraph=${nextReq.paragraphIndex})")
                        player.seekToDefaultPosition(targetIndex)
                        player.prepare()
                        player.play()
                    }
                }
                cursor = nextReq.paragraphIndex
            } else {
                break
            }
        }
    }

    private fun queueNextMediaItemIfReady(paragraphIndex: Int, wav: File) {
        if (pause) return
        if (ReadConfig.ttsParagraphInterval > 0) return
        if (!wav.isFile || wav.length() <= LocalTtsSynthesis.WAV_HEADER_SIZE) return
        val engineReference = resolveActiveEngineReference()
        for (i in 0 until player.mediaItemCount) {
            if (player.getMediaItemAt(i).mediaId == paragraphIndex.toString()) return
        }
        val lastQueuedParagraph = if (player.mediaItemCount > 0) {
            player.getMediaItemAt(player.mediaItemCount - 1).mediaId.toIntOrNull() ?: nowSpeak
        } else {
            nowSpeak
        }
        val immediateNext = nextSpeechRequestAfter(lastQueuedParagraph, engineReference) ?: return
        if (immediateNext.paragraphIndex != paragraphIndex) return
        if (player.mediaItemCount >= 4) return

        val nextItem = MediaItem.Builder()
            .setUri(Uri.fromFile(wav))
            .setMediaId(paragraphIndex.toString())
            .build()
        player.addMediaItem(nextItem)
        AppLog.putDebug("Local TTS đã xếp hàng đoạn tiếp theo: paragraph=$paragraphIndex, count=${player.mediaItemCount}")
        if (player.playbackState == Player.STATE_ENDED) {
            val targetIndex = player.mediaItemCount - 1
            android.util.Log.i(TAG, "ExoPlayer STATE_ENDED khi nạp đoạn $paragraphIndex, seek sang targetIndex=$targetIndex")
            player.seekToDefaultPosition(targetIndex)
            player.prepare()
            player.play()
        }
    }

    private fun triggerPrefetchPipeline(fromIndex: Int, engineReference: String) {
        val activePrefetching = currentlyPrefetchingIndex
        // Không hủy prefetch nếu đang xử lý đoạn kế tiếp hợp lệ trong cửa sổ lookahead
        if (prefetchJob?.isActive == true && activePrefetching != null && activePrefetching in (fromIndex + 1)..(fromIndex + 3)) {
            android.util.Log.i(TAG, "Prefetch đang tổng hợp đoạn $activePrefetching trong cửa sổ lookahead, giữ nguyên không hủy.")
            return
        }

        prefetchJob?.cancel()
        val pipelineGeneration = ++prefetchGeneration
        currentlyPrefetchingIndex = null
        prefetchJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                delay(20)
                var currentParagraph = fromIndex
                var stepsRemaining = PREFETCH_LOOKAHEAD_COUNT
                while (stepsRemaining > 0) {
                    ensureActive()
                    val nextRequest = nextSpeechRequestAfter(currentParagraph, engineReference)
                    if (nextRequest != null) {
                        currentParagraph = nextRequest.paragraphIndex
                        currentlyPrefetchingIndex = currentParagraph

                        val cached = LocalTtsSynthesis.getCachedWav(
                            context = this@LocalTtsReadAloudService,
                            engineReference = nextRequest.engineReference,
                            text = nextRequest.text,
                        )
                        val wav = if (cached != null) {
                            cached
                        } else {
                            ensureActive()
                            runCatching { synthesizeToWav(nextRequest) }.getOrNull()
                        }

                        if (wav != null && wav.isFile && wav.length() > LocalTtsSynthesis.WAV_HEADER_SIZE) {
                            withContext(Dispatchers.Main) {
                                queueNextMediaItemIfReady(nextRequest.paragraphIndex, wav)
                            }
                        }
                        stepsRemaining--
                        delay(30)
                    } else {
                        break
                    }
                }

                val nextChapterTexts = nextChapterPrefetchTexts
                if (nextChapterTexts.isNotEmpty() && stepsRemaining > 0) {
                    for (text in nextChapterTexts) {
                        if (stepsRemaining <= 0) break
                        ensureActive()
                        val norm = normalizeTtsParagraph(text)
                        if (!isSpeakableText(norm)) continue
                        val cached = LocalTtsSynthesis.getCachedWav(
                            context = this@LocalTtsReadAloudService,
                            engineReference = engineReference,
                            text = norm,
                        )
                        if (cached == null) {
                            android.util.Log.i(TAG, "Prefetching next chapter text (${norm.take(30)}...)")
                            runCatching { synthesizeToWav(engineReference, norm) }
                        }
                        stepsRemaining--
                        delay(30)
                    }
                }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                AppLog.putDebug("Local TTS prefetch pipeline: ${error.localizedMessage}")
            } finally {
                if (prefetchGeneration == pipelineGeneration) {
                    currentlyPrefetchingIndex = null
                }
            }
        }
    }

    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
        notifyDucking(false)
        bufferingWatchdog.disarm()
        AppLog.put("Lỗi phát audio local: ${error.localizedMessage}", error)
        android.util.Log.e(TAG, "Player error: ${error.localizedMessage}", error)
        val failedParagraph = player.currentMediaItem?.mediaId?.toIntOrNull() ?: nowSpeak
        lifecycleScope.launch {
            var recovered = false
            for (attempt in 1..2) {
                delay(1000L * attempt)
                if (pause || nowSpeak != failedParagraph) return@launch
                runCatching {
                    player.prepare()
                    player.play()
                }.onSuccess {
                    if (player.playerError == null) {
                        recovered = true
                        return@launch
                    }
                }
            }
            if (!recovered && !pause && nowSpeak == failedParagraph) {
                AppLog.put("Không thể phát đoạn audio $failedParagraph -> bỏ qua đoạn")
                android.util.Log.w(TAG, "Không thể phát đoạn audio $failedParagraph -> skipToNextParagraph")
                skipToNextParagraph()
            }
        }
    }

    override fun playStop() {
        lifecycleScope.launch { io.legado.app.model.tts.TtsResourceCoordinator.releaseReaderPriority() }
        notifyDucking(false)
        bufferingWatchdog.disarm()
        bufferingRetryParagraph = null
        bufferingRetryCount = 0
        consecutiveFailures = 0
        generationJob?.cancel()
        advanceJob?.cancel()
        advanceJob = null
        pendingAdvanceParagraph = null
        clearPrefetch()
        stopProgressTracking()
        player.stop()
        player.clearMediaItems()
    }

    override fun pauseReadAloud(abandonFocus: Boolean) {
        lifecycleScope.launch { io.legado.app.model.tts.TtsResourceCoordinator.releaseReaderPriority() }
        notifyDucking(false)
        bufferingWatchdog.disarm()
        super.pauseReadAloud(abandonFocus)
        clearPrefetch()
        stopProgressTracking()
        player.pause()
    }

    private fun skipToPrevParagraph() {
        if (contentList.isEmpty()) return
        playStop()
        var prev = nowSpeak - 1
        while (prev >= 0 && !isSpeakableText(contentList[prev])) {
            prev--
        }
        if (prev >= 0) {
            nowSpeak = prev
            paragraphStartPos = 0
            readAloudNumber = chapterOffsetForParagraph(prev)
            pendingProgress = readAloudNumber + 1
            publishPendingProgress()
            upMediaMetadata(showContent = true)
            play()
        } else {
            prevChapter()
        }
    }

    private fun skipToNextParagraph() {
        if (contentList.isEmpty()) return
        playStop()
        var next = nowSpeak + 1
        while (next < contentList.size && !isSpeakableText(contentList[next])) {
            next++
        }
        if (next < contentList.size) {
            nowSpeak = next
            paragraphStartPos = 0
            readAloudNumber = chapterOffsetForParagraph(next)
            pendingProgress = readAloudNumber + 1
            publishPendingProgress()
            upMediaMetadata(showContent = true)
            play()
        } else {
            if (consecutiveFailures > 0) {
                failPlayback("Không thể phát âm thanh các đoạn trong chương này.")
            } else {
                nextChapter()
            }
        }
    }

    override fun resumeReadAloud() {
        lifecycleScope.launch { io.legado.app.model.tts.TtsResourceCoordinator.acquireReaderPriority() }
        val pendingParagraph = pendingAdvanceParagraph
        if (pendingParagraph != null) {
            val applyInterval = pendingAdvanceApplyInterval
            pendingAdvanceParagraph = null
            super.resumeReadAloud()
            requestAdvanceAfter(pendingParagraph, applyInterval)
            return
        }

        if (advanceJob?.isActive == true) {
            super.resumeReadAloud()
            return
        }
        if (generationJob?.isActive == true) {
            super.resumeReadAloud()
            if (player.playbackState == Player.STATE_READY) player.play()
            return
        }

        if (pageChanged || player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
            play()
        } else {
            super.resumeReadAloud()
            player.play()
            publishPendingProgress()
            val engineReference = resolveActiveEngineReference()
            if (prefetchJob?.isActive != true) {
                triggerPrefetchPipeline(nowSpeak, engineReference)
            }
        }
    }

    override fun upSpeechRate(reset: Boolean) {
        applySpeechRate()
        if (reset && !pause && player.playbackState == Player.STATE_IDLE) play()
    }

    override fun upPitch(reset: Boolean) {
        applySpeechRate()
        if (reset && !pause && player.playbackState == Player.STATE_IDLE) play()
    }

    override fun nextChapter() {
        playStop()
        sendBroadcast(android.content.Intent(IntentAction.localTtsNext).setPackage(packageName))
    }

    override fun prevChapter() {
        playStop()
        sendBroadcast(android.content.Intent(IntentAction.localTtsPrev).setPackage(packageName))
    }

    private fun applySpeechRate() {
        val rate = ReadConfig.ttsSpeechRate.takeIf { it > 0 } ?: 5
        val speed = if (ReadConfig.ttsFollowSys) 1f else (rate + 5) / 10f
        val pitch = if (ReadConfig.ttsFollowSys) 1f else ReadConfig.pitchPlay
        player.playbackParameters = androidx.media3.common.PlaybackParameters(
            speed.coerceIn(0.25f, 3f),
            pitch.coerceIn(0.5f, 2f)
        )
    }

    private fun failPlayback(message: String) {
        AppLog.put("LocalTTS: $message")
        toastOnUi(message)
        consecutiveFailures = 0
        if (!pause) pauseReadAloud()
    }

    private fun speechRequestFor(
        paragraphIndex: Int,
        paragraphStartPosition: Int,
        engineReference: String,
    ): LocalTtsRequest? {
        val source = contentList.getOrNull(paragraphIndex) ?: return null
        // Đọc TTS offline luôn phát trọn vẹn từ đầu đoạn văn (start = 0) để không bao giờ nuốt chữ hay cắt đôi ngữ nghĩa
        val start = 0
        val rawSegment = source
        val text = normalizeTtsParagraph(rawSegment)
        if (!isSpeakableText(text)) return null
        return LocalTtsRequest(
            paragraphIndex = paragraphIndex,
            paragraphStartPosition = start,
            engineReference = engineReference,
            text = text,
            sourceRawText = rawSegment,
        )
    }

    private fun snapToWordOrSentenceStart(text: String, pos: Int): Int {
        if (pos <= 0) return 0
        if (pos >= text.length) return text.length
        // Tìm dấu ngắt câu gần nhất (.!?;\n…) trước vị trí pos để đọc trọn vẹn câu
        var lastSentenceDelim = -1
        for (i in (pos - 1) downTo 0) {
            val ch = text[i]
            if (ch == '.' || ch == '!' || ch == '?' || ch == ';' || ch == '\n' || ch == '…') {
                lastSentenceDelim = i
                break
            }
        }
        if (lastSentenceDelim >= 0) {
            var start = lastSentenceDelim + 1
            while (start < pos && text[start].isWhitespace()) {
                start++
            }
            if (start < pos) return start
        }

        // Fallback: Lùi về đầu từ gần nhất để không cắt đôi chữ tiếng Việt
        var wordStart = pos
        while (wordStart > 0 && !text[wordStart - 1].isWhitespace()) {
            wordStart--
        }
        return wordStart
    }

    private fun nextSpeechRequestAfter(
        paragraphIndex: Int,
        engineReference: String,
    ): LocalTtsRequest? {
        var index = paragraphIndex + 1
        while (index < contentList.size) {
            val req = speechRequestFor(index, 0, engineReference)
            if (req != null) return req
            android.util.Log.w(TAG, "SKIP paragraph $index (not speakable): '${contentList.getOrNull(index)?.take(60)}'")
            index++
        }
        return null
    }

    private suspend fun synthesizeToWav(request: LocalTtsRequest): File =
        withContext(Dispatchers.Default) {
            LocalTtsSynthesis.synthesizeToWav(
                context = this@LocalTtsReadAloudService,
                engineReference = request.engineReference,
                text = request.text,
            )
        }

    private suspend fun synthesizeToWav(engineReference: String, text: String): File =
        withContext(Dispatchers.Default) {
            LocalTtsSynthesis.synthesizeToWav(
                context = this@LocalTtsReadAloudService,
                engineReference = engineReference,
                text = text,
            )
        }

    private fun clearPrefetch() {
        prefetchGeneration++
        prefetchJob?.cancel()
        prefetchJob = null
        currentlyPrefetchingIndex = null
    }

    private fun startProgressTracking() {
        stopProgressTracking()
        progressTrackingJob = lifecycleScope.launch {
            var lastReportedOffset = -1
            while (isActive) {
                if (player.isPlaying) {
                    val duration = player.duration
                    val currentPos = player.currentPosition
                    val mapping = currentParagraphMapping
                    if (duration > 200L && mapping != null && mapping.length > 0) {
                        // 120ms latency compensation for audio hardware buffer
                        val compensatedPos = (currentPos - 120L).coerceAtLeast(0L)
                        val progressRatio = (compensatedPos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                        val speechCharIndex = (progressRatio * mapping.length).toInt().coerceIn(0, mapping.length)
                        val chapterCharOffset = if (translationStreamMode) {
                            currentParagraphSourceStart +
                                (progressRatio * currentParagraphSourceLength).toInt()
                        } else {
                            mapping.originalOffsetFor(speechCharIndex)
                        }

                        if (chapterCharOffset != lastReportedOffset) {
                            lastReportedOffset = chapterCharOffset
                            readAloudNumber = chapterCharOffset
                            upTtsProgress(readAloudNumber + 1)
                            sendBroadcast(
                                Intent(IntentAction.localTtsProgress)
                                    .setPackage(packageName)
                                    .putExtra("chapterStart", readAloudNumber + 1)
                                    .putExtra("localTtsSessionId", localSessionId)
                            )
                        }
                    }
                }
                delay(250)
            }
        }
    }

    private fun stopProgressTracking() {
        progressTrackingJob?.cancel()
        progressTrackingJob = null
    }

    private fun publishPendingProgress() {
        val progress = pendingProgress ?: return
        pendingProgress = null
        upTtsProgress(progress)
        sendBroadcast(
            Intent(IntentAction.localTtsProgress)
                .setPackage(packageName)
                .putExtra("chapterStart", progress)
                .putExtra("localTtsSessionId", localSessionId)
        )
    }

    override fun aloudServicePendingIntent(actionStr: String): PendingIntent? =
        servicePendingIntent<LocalTtsReadAloudService>(actionStr)

}

private data class LocalTtsRequest(
    val paragraphIndex: Int,
    val paragraphStartPosition: Int,
    val engineReference: String,
    val text: String,
    val sourceRawText: String,
)
