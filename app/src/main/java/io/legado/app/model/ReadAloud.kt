package io.legado.app.model

import android.content.Context
import android.content.Intent
import android.os.Bundle
import io.legado.app.constant.AppLog
import io.legado.app.constant.EventBus
import io.legado.app.constant.IntentAction
import io.legado.app.constant.Status
import io.legado.app.data.appDb
import io.legado.app.data.entities.HttpTTS
import io.legado.app.domain.model.PlaybackTimer
import io.legado.app.domain.model.StableTranslationChunk
import io.legado.app.service.BaseReadAloudService
import io.legado.app.service.HttpReadAloudService
import io.legado.app.service.LocalTtsReadAloudService
import io.legado.app.service.TTSReadAloudService
import io.legado.app.help.config.AppConfig
import io.legado.app.model.tts.LocalTtsModelRegistry
import io.legado.app.model.tts.parseLocalTtsEngine
import io.legado.app.model.translation.TranslationChapterState
import io.legado.app.model.translation.TranslationChapterStatus
import io.legado.app.ui.config.readConfig.ReadConfig
import io.legado.app.utils.LogUtils
import io.legado.app.utils.StringUtils
import io.legado.app.utils.postEvent
import io.legado.app.utils.startForegroundServiceCompat
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import splitties.init.appCtx
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object ReadAloud {
    private var aloudClass: Class<*> = getReadAloudClass()
    val ttsEngine get() = ReadBook.book?.getTtsEngine()
        ?: ReadConfig.ttsEngine
        ?: LocalTtsModelRegistry(appCtx).list().firstOrNull()?.id
    var httpTTS: HttpTTS? = null

    /** BaseReadAloudService.isRun is process-local; keep a marker for the local TTS process. */
    @Volatile
    private var localSessionStarted = false

    @Volatile
    private var localSessionPaused = false

    @Volatile
    private var localSessionId = 0L

    @Volatile
    var localChapterIndex = -1

    @Volatile
    private var localTranslationStreamActive = false

    @Volatile
    private var localTranslationStreamOpen = false

    @Volatile
    private var localTranslationStreamBookUrl = ""

    private var localTranslationSentChunks: Map<Int, StableTranslationChunk> = emptyMap()

    private val translationSpeechStates = ConcurrentHashMap<Pair<String, Int>, TranslationChapterState>()

    private var chapterWaitJob: Job? = null

    val isLocalSessionRunning: Boolean
        get() = localSessionStarted

    val isLocalSessionPaused: Boolean
        get() = localSessionPaused

    fun isLocalTranslationStreamFor(bookUrl: String, chapterIndex: Int): Boolean =
        localTranslationStreamActive &&
            localTranslationStreamBookUrl == bookUrl &&
            localChapterIndex == chapterIndex

    private fun initialTranslationChunks(state: TranslationChapterState): List<StableTranslationChunk> {
        val chunks = state.stableTranslatedChunks
        if (state.status != TranslationChapterStatus.Translating) {
            return chunks.values.sortedBy { it.index }
        }
        return buildList {
            var nextIndex = 0
            while (true) {
                val chunk = chunks[nextIndex] ?: break
                add(chunk)
                nextIndex++
            }
        }
    }

    private fun takeTranslationChunksForAppend(
        state: TranslationChapterState,
        nextChunkIndex: Int,
        streamOpen: Boolean,
    ): List<StableTranslationChunk> {
        val chunks = state.stableTranslatedChunks
        if (!streamOpen) {
            return chunks.values
                .asSequence()
                .filter { it.index >= nextChunkIndex }
                .sortedBy { it.index }
                .toList()
        }
        return buildList {
            var nextIndex = nextChunkIndex
            while (true) {
                val chunk = chunks[nextIndex] ?: break
                add(chunk)
                nextIndex++
            }
        }
    }

    private fun committedTranslationChunks(state: TranslationChapterState): Map<Int, StableTranslationChunk> {
        if (state.stableTranslatedChunks.isNotEmpty()) return state.stableTranslatedChunks
        val completedContent = state.translatedContent
            ?.takeIf { state.status == TranslationChapterStatus.Translated && it.isNotBlank() }
            ?: return emptyMap()
        return mapOf(
            0 to StableTranslationChunk(
                index = 0,
                translatedContent = completedContent,
                sourceStartOffset = 0,
                sourceLength = completedContent.length,
            ),
        )
    }

    private fun translationChunksJson(chunks: List<StableTranslationChunk>): org.json.JSONArray =
        org.json.JSONArray().apply {
            chunks.forEach { chunk ->
                put(
                    org.json.JSONObject().apply {
                        put("index", chunk.index)
                        put("text", chunk.translatedContent)
                        put("sourceStartOffset", chunk.sourceStartOffset)
                        put("sourceLength", chunk.sourceLength)
                    },
                )
            }
        }

    private fun appendTranslationParagraphs(
        paragraphs: org.json.JSONArray,
        chunk: StableTranslationChunk,
    ) {
        val lines = chunk.translatedContent
            .replace("\r\n", "\n")
            .split(Regex("\\n+"))
            .filter(String::isNotBlank)
        if (lines.isEmpty()) return
        val totalWeight = lines.sumOf { it.length.coerceAtLeast(1) }
        var sourceOffset = chunk.sourceStartOffset
        var remainingSourceLength = chunk.sourceLength.coerceAtLeast(0)
        lines.forEachIndexed { index, line ->
            val sourceLength = if (index == lines.lastIndex) {
                remainingSourceLength
            } else {
                (chunk.sourceLength.toLong() * line.length.coerceAtLeast(1) / totalWeight)
                    .toInt()
                    .coerceIn(0, remainingSourceLength)
            }
            paragraphs.put(
                org.json.JSONObject().apply {
                    put("text", line.replace(Regex("[袮꧁]"), " "))
                    put("chapterPosition", sourceOffset)
                    put("sourceLength", sourceLength)
                },
            )
            sourceOffset += sourceLength
            remainingSourceLength -= sourceLength
        }
    }

    fun updateTranslationSpeechState(bookUrl: String, state: TranslationChapterState) {
        translationSpeechStates[bookUrl to state.key.chapterIndex] = state
        if (state.status == TranslationChapterStatus.Idle) return
        if (!isLocalTranslationStreamFor(bookUrl, state.key.chapterIndex)) return

        val speechState = state.copy(stableTranslatedChunks = committedTranslationChunks(state))
        val streamOpen = state.status == TranslationChapterStatus.Translating
        val chunks = takeTranslationChunksForAppend(speechState, 0, streamOpen)
        val chunksChanged = speechState.stableTranslatedChunks != localTranslationSentChunks
        if (chunks.isEmpty() && !chunksChanged && streamOpen == localTranslationStreamOpen) return

        localTranslationSentChunks = speechState.stableTranslatedChunks.toMap()
        localTranslationStreamOpen = streamOpen
        val intent = Intent(appCtx, LocalTtsReadAloudService::class.java).apply {
            action = IntentAction.localTtsAppendTranslationChunks
            putExtra("localTtsSessionId", localSessionId)
            putExtra("translationStreamOpen", streamOpen)
            putExtra("translatedChunks", translationChunksJson(chunks).toString())
        }
        runCatching { appCtx.startForegroundServiceCompat(intent) }
            .onFailure { AppLog.put("Không thể cập nhật chunk dịch cho TTS local\n${it.localizedMessage}", it) }
    }

    fun isCurrentLocalSessionEvent(sessionId: Long): Boolean =
        sessionId == 0L || localSessionId == 0L || sessionId == localSessionId

    fun updateLocalSessionState(state: Int, sessionId: Long = 0L): Boolean {
        if (!isCurrentLocalSessionEvent(sessionId)) return false
        localSessionStarted = state != Status.STOP
        localSessionPaused = state == Status.PAUSE
        if (state == Status.STOP) {
            localChapterIndex = -1
            localTranslationStreamActive = false
            localTranslationStreamOpen = false
            localTranslationSentChunks = emptyMap()
            io.legado.app.model.audio.TtsBgmPlayer.stop()
        } else if (state == Status.PAUSE) {
            io.legado.app.model.audio.TtsBgmPlayer.pause()
        } else if (state == Status.PLAY) {
            io.legado.app.model.audio.TtsBgmPlayer.play(appCtx)
        }
        return true
    }

    internal fun getReadAloudClass(): Class<*> {
        val ttsEngine = ttsEngine
        if (ttsEngine.isNullOrBlank()) {
            val defaultLocal = LocalTtsModelRegistry(appCtx).list().firstOrNull()
            if (defaultLocal != null) {
                return LocalTtsReadAloudService::class.java
            }
            return TTSReadAloudService::class.java
        }
        if (parseLocalTtsEngine(ttsEngine) != null || LocalTtsModelRegistry(appCtx).get(ttsEngine) != null) {
            return LocalTtsReadAloudService::class.java
        }
        val httpTtsId = ttsEngine.toLongOrNull()
        if (httpTtsId != null) {
            httpTTS = appDb.httpTTSDao.get(httpTtsId)
            if (httpTTS != null) {
                return HttpReadAloudService::class.java
            }
        }
        return TTSReadAloudService::class.java
    }

    fun upReadAloudClass() {
        stop(appCtx)
        aloudClass = getReadAloudClass()
    }

    fun play(
        context: Context,
        play: Boolean = true,
        pageIndex: Int = ReadBook.durPageIndex,
        startPos: Int = 0
    ) {
        if (aloudClass == HttpReadAloudService::class.java && httpTTS == null) {
            ttsEngine?.toLongOrNull()?.let { id ->
                httpTTS = appDb.httpTTSDao.get(id)
            }
        }
        val intent = Intent(context, aloudClass)
        intent.action = IntentAction.play
        intent.putExtra("play", play)
        intent.putExtra("pageIndex", pageIndex)
        intent.putExtra("startPos", startPos)
        if (aloudClass == LocalTtsReadAloudService::class.java) {
            localSessionId = System.nanoTime().takeIf { it != 0L } ?: 1L
            val textChapter = ReadBook.curTextChapter
            if (textChapter == null || !textChapter.isCompleted) {
                waitForChapterReadyAndPlay(context, play, pageIndex, startPos)
                return
            }
            chapterWaitJob?.cancel()
            chapterWaitJob = null
            localChapterIndex = textChapter.chapter.index
            val bookUrl = ReadBook.book?.bookUrl.orEmpty()
            val translationState = translationSpeechStates[bookUrl to localChapterIndex]
                ?.takeIf { state ->
                    state.status == TranslationChapterStatus.Translating ||
                        state.status == TranslationChapterStatus.Failed ||
                        state.status == TranslationChapterStatus.Cancelled ||
                        (state.status == TranslationChapterStatus.Translated &&
                            state.stableTranslatedChunks.isNotEmpty())
                }
            val translationStream = translationState != null
            val streamChunks = translationState?.let(::initialTranslationChunks).orEmpty()
            localTranslationStreamActive = translationStream
            localTranslationStreamOpen = translationState?.status == TranslationChapterStatus.Translating
            localTranslationStreamBookUrl = bookUrl
            localTranslationSentChunks = translationState?.stableTranslatedChunks?.toMap().orEmpty()
            val readAloudByPage = ReadConfig.readAloudByPage
            val paragraphs = textChapter.getParagraphs(readAloudByPage)
            if (paragraphs.isEmpty() && !translationStream) {
                context.toastOnUi("Chương hiện tại chưa sẵn sàng để đọc")
                return
            }
            val initialCharPos = (textChapter.getReadLength(pageIndex) + startPos).coerceAtLeast(0)
            val page = textChapter.getPage(pageIndex)
            var pos = startPos
            if (pos > 0 && page != null) {
                for (paragraph in page.paragraphs) {
                    val tmp = pos - paragraph.length - 1
                    if (tmp < 0) break
                    pos = tmp
                }
            }
            val initialParagraphNum = textChapter.getParagraphNum(initialCharPos + 1, readAloudByPage) - 1
            val initialParagraphIndex = if (initialParagraphNum in paragraphs.indices) {
                initialParagraphNum
            } else {
                paragraphs.indexOfFirst { initialCharPos in it.chapterIndices }.takeIf { it >= 0 } ?: 0
            }
            if (!readAloudByPage && initialParagraphIndex in paragraphs.indices) {
                pos = 0 // Luôn đọc trọn vẹn từ đầu đoạn văn, không cắt xén chữ khi bấm chuyển sang đọc TTS
            }

            val sessionFile = File(appCtx.cacheDir, "local_tts_read_aloud_session.json")
            runCatching {
                sessionFile.parentFile?.mkdirs()
                val rootJson = org.json.JSONObject().apply {
                    put("chapterIndex", textChapter.chapter.index)
                    put("chapterTitle", textChapter.chapter.title)
                    put("bookName", ReadBook.book?.name.orEmpty())
                    put("bookAuthor", ReadBook.book?.author.orEmpty())
                    put("bookUrl", ReadBook.book?.bookUrl.orEmpty())
                    put("coverUrl", ReadBook.book?.coverUrl.orEmpty())
                    put("initialPageIndex", pageIndex)
                    put("initialCharPos", if (translationStream) 0 else initialCharPos)
                    put("initialParagraphIndex", if (translationStream) 0 else initialParagraphIndex)
                    put("initialParagraphStartPos", if (translationStream || aloudClass == LocalTtsReadAloudService::class.java) 0 else pos)
                    val pArray = org.json.JSONArray()
                    if (translationStream) {
                        streamChunks.forEach { chunk -> appendTranslationParagraphs(pArray, chunk) }
                    } else {
                        for (p in paragraphs) {
                            pArray.put(org.json.JSONObject().apply {
                                put("text", p.text.replace(Regex("[袮꧁]"), " "))
                                put("chapterPosition", p.chapterPosition)
                                put("sourceLength", 0)
                            })
                        }
                    }
                    put("paragraphs", pArray)
                    put("translationStreamMode", translationStream)
                    put("translationStreamOpen", localTranslationStreamOpen)
                    put("lastTranslationChunkIndex", streamChunks.maxOfOrNull { it.index } ?: -1)
                    val nextChapter = ReadBook.nextTextChapter
                    if (nextChapter != null && nextChapter.isCompleted) {
                        val nextPArray = org.json.JSONArray()
                        val nextParagraphs = nextChapter.getParagraphs(readAloudByPage)
                        for (p in nextParagraphs.take(4)) {
                            val clean = p.text.replace(Regex("[袮꧁]"), " ").trim()
                            if (clean.isNotEmpty()) nextPArray.put(clean)
                        }
                        put("nextChapterParagraphs", nextPArray)
                    }
                }
                sessionFile.writeText(rootJson.toString(), Charsets.UTF_8)
            }.onFailure { error ->
                AppLog.put("Không thể chuẩn bị nội dung cho TTS local\n${error.localizedMessage}", error)
                context.toastOnUi("Không thể chuẩn bị nội dung đọc")
                return
            }
            intent.putExtra("localTtsSessionFile", sessionFile.absolutePath)
            intent.putExtra("localTtsEngine", ttsEngine.orEmpty())
            intent.putExtra("localTtsSessionId", localSessionId)
            localSessionStarted = true
            localSessionPaused = !play
        }
        LogUtils.d("ReadAloud", intent.toString())
        try {
            if (play) {
                io.legado.app.model.audio.TtsBgmPlayer.play(context)
            }
            context.startForegroundServiceCompat(intent)
        } catch (e: Exception) {
            val msg = "启动朗读服务出错\n${e.localizedMessage}"
            AppLog.put(msg, e)
            context.toastOnUi(msg)
        }
    }

    fun playByEventBus(
        play: Boolean = true,
        pageIndex: Int = ReadBook.durPageIndex,
        startPos: Int = 0
    ) {
        val bundle = Bundle().apply {
            putBoolean("play", play)
            putInt("pageIndex", pageIndex)
            putInt("startPos", startPos)
        }
        postEvent(EventBus.READ_ALOUD_PLAY, bundle)
    }

    fun pause(context: Context) {
        io.legado.app.model.audio.TtsBgmPlayer.pause()
        if (BaseReadAloudService.isRun || localSessionStarted) {
            localSessionPaused = true
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.pause
            if (aloudClass == LocalTtsReadAloudService::class.java) {
                intent.putExtra("localTtsSessionId", localSessionId)
            }
            context.startForegroundServiceCompat(intent)
        }
    }

    fun resume(context: Context) {
        io.legado.app.model.audio.TtsBgmPlayer.play(context)
        if (BaseReadAloudService.isRun || localSessionStarted) {
            localSessionPaused = false
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.resume
            if (aloudClass == LocalTtsReadAloudService::class.java) {
                intent.putExtra("localTtsSessionId", localSessionId)
            }
            context.startForegroundServiceCompat(intent)
        }
    }

    fun waitForChapterReadyAndPlay(
        context: Context,
        play: Boolean = true,
        pageIndex: Int = ReadBook.durPageIndex,
        startPos: Int = 0,
        timeoutMs: Long = 10000L,
    ) {
        chapterWaitJob?.cancel()
        chapterWaitJob = CoroutineScope(Dispatchers.Main).launch {
            val startTime = System.currentTimeMillis()
            while (isActive && (System.currentTimeMillis() - startTime) < timeoutMs) {
                val chapter = ReadBook.curTextChapter
                if (chapter != null && chapter.isCompleted) {
                    chapterWaitJob = null
                    play(context, play, pageIndex, startPos)
                    return@launch
                }
                delay(200)
            }
            if (isActive) {
                chapterWaitJob = null
                context.toastOnUi("Chương hiện tại chưa sẵn sàng để đọc")
            }
        }
    }

    fun stop(context: Context) {
        io.legado.app.model.audio.TtsBgmPlayer.stop()
        chapterWaitJob?.cancel()
        chapterWaitJob = null
        localChapterIndex = -1
        localTranslationStreamActive = false
        localTranslationStreamOpen = false
        localTranslationSentChunks = emptyMap()
        if (BaseReadAloudService.isRun || localSessionStarted) {
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.stop
            if (aloudClass == LocalTtsReadAloudService::class.java) {
                intent.putExtra("localTtsSessionId", localSessionId)
            }
            context.startForegroundServiceCompat(intent)
            localSessionStarted = false
            localSessionPaused = false
        }
    }

    fun prevParagraph(context: Context) {
        if (BaseReadAloudService.isRun || localSessionStarted) {
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.prevParagraph
            if (aloudClass == LocalTtsReadAloudService::class.java) {
                intent.putExtra("localTtsSessionId", localSessionId)
            }
            context.startForegroundServiceCompat(intent)
        }
    }

    fun nextParagraph(context: Context) {
        if (BaseReadAloudService.isRun || localSessionStarted) {
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.nextParagraph
            if (aloudClass == LocalTtsReadAloudService::class.java) {
                intent.putExtra("localTtsSessionId", localSessionId)
            }
            context.startForegroundServiceCompat(intent)
        }
    }

    fun prevChapter(context: Context) {
        if (BaseReadAloudService.isRun || localSessionStarted) {
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.prev
            if (aloudClass == LocalTtsReadAloudService::class.java) {
                intent.putExtra("localTtsSessionId", localSessionId)
            }
            context.startForegroundServiceCompat(intent)
        }
    }

    fun nextChapter(context: Context) {
        if (BaseReadAloudService.isRun || localSessionStarted) {
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.next
            if (aloudClass == LocalTtsReadAloudService::class.java) {
                intent.putExtra("localTtsSessionId", localSessionId)
            }
            context.startForegroundServiceCompat(intent)
        }
    }

    fun upTtsSpeechRate(context: Context) {
        if (BaseReadAloudService.isRun || localSessionStarted) {
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.upTtsSpeechRate
            context.startForegroundServiceCompat(intent)
        }
    }

    fun upTtsPitch(context: Context) {
        if (BaseReadAloudService.isRun || localSessionStarted) {
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.upTtsPitch
            context.startForegroundServiceCompat(intent)
        }
    }

    fun syncLayout(context: Context = appCtx) {
        if (BaseReadAloudService.isRun || localSessionStarted) {
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.syncReadAloudLayout
            context.startForegroundServiceCompat(intent)
        }
    }

    fun setTimer(context: Context, minute: Int) {
        if (BaseReadAloudService.isRun || localSessionStarted) {
            val intent = Intent(context, aloudClass)
            intent.action = IntentAction.setTimer
            intent.putExtra("minute", PlaybackTimer.normalize(minute))
            context.startForegroundServiceCompat(intent)
        }
    }

}
