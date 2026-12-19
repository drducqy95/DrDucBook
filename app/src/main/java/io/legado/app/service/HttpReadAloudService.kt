package io.legado.app.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.offline.DefaultDownloaderFactory
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.Downloader
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import com.script.ScriptException
import com.drducbook.app.R
import io.legado.app.constant.AppLog
import io.legado.app.constant.AppPattern
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.HttpTTS
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.ContentProcessor
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.help.exoplayer.InputStreamDataSource
import io.legado.app.help.http.okHttpClient
import io.legado.app.help.text.SpeechTextMapping
import io.legado.app.help.text.compactSpeechTextWithOffsets
import io.legado.app.model.ReadAloud
import io.legado.app.model.ReadBook
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.ui.book.read.page.entities.TextChapter
import io.legado.app.ui.book.read.page.provider.ChapterProvider
import io.legado.app.ui.config.readConfig.ReadConfig
import io.legado.app.utils.FileUtils
import io.legado.app.help.coroutine.ReadAloudWatchdog
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.printOnDebug
import io.legado.app.utils.servicePendingIntent
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Response
import org.mozilla.javascript.WrappedException
import splitties.init.appCtx
import java.io.File
import java.io.InputStream
import java.net.ConnectException
import java.net.SocketTimeoutException

/**
 * 在线朗读
 */
@SuppressLint("UnsafeOptInUsageError")
class HttpReadAloudService : BaseReadAloudService(),
    Player.Listener {
    private val exoPlayer: ExoPlayer by lazy {
        ExoPlayer.Builder(this).build()
    }
    private val bufferingWatchdog by lazy { ReadAloudWatchdog(lifecycleScope) }

    // 改为外部存储
    private val ttsFolderPath: String by lazy {
        val baseDir = externalCacheDir ?: cacheDir
        baseDir.absolutePath + File.separator + "httpTTS" + File.separator
    }

    private val cache by lazy {
        val baseDir = externalCacheDir ?: cacheDir
        SimpleCache(
            File(baseDir, "httpTTS_cache"),
            LeastRecentlyUsedCacheEvictor(128 * 1024 * 1024),
            StandaloneDatabaseProvider(appCtx)
        )
    }
    private val cacheDataSinkFactory by lazy {
        CacheDataSink.Factory()
            .setCache(cache)
    }
    private val loadErrorHandlingPolicy by lazy {
        CustomLoadErrorHandlingPolicy()
    }
    private var speechRate: Int = ReadConfig.speechRatePlay + 5
    private var downloadTask: Coroutine<*>? = null
    private var playIndexJob: Job? = null
    private var downloadErrorNo: Int = 0
    private var playErrorNo = 0
    private val downloadTaskActiveLock = Mutex()

    override fun onCreate() {
        super.onCreate()
        exoPlayer.addListener(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        bufferingWatchdog.disarm()
        downloadTask?.cancel()
        exoPlayer.release()
        cache.release()
        Coroutine.async {
            removeCacheFile()
        }
    }

    override fun play() {
        pageChanged = false
        exoPlayer.stop()
        if (!requestFocus()) return
        if (contentList.isEmpty()) {
            AppLog.putDebug("朗读列表为空")
            ReadBook.readAloud()
        } else if (!skipNonSpeechParagraphs()) {
            nextChapter()
        } else {
            super.play()
            if (ReadConfig.streamReadAloudAudio) {
                downloadAndPlayAudiosStream()
            } else {
                downloadAndPlayAudios()
            }
        }
    }

    override fun playStop() {
        bufferingWatchdog.disarm()
        io.legado.app.model.audio.TtsBgmPlayer.unduck()
        exoPlayer.stop()
        playIndexJob?.cancel()
    }

    private fun updateNextPos() {
        readAloudNumber += contentList[nowSpeak].length + 1 - paragraphStartPos
        paragraphStartPos = 0
        var nextIndex = nowSpeak + 1
        while (nextIndex < contentList.size && !isSpeakableText(contentList[nextIndex])) {
            readAloudNumber += contentList[nextIndex].length + 1
            nextIndex++
        }
        if (nextIndex < contentList.size) {
            nowSpeak = nextIndex
        } else {
            nextChapter()
        }
    }

    private fun downloadAndPlayAudios() {
        exoPlayer.clearMediaItems()
        downloadTask?.cancel()
        downloadTask = execute {
            downloadTaskActiveLock.withLock {
                ensureActive()
                val httpTts = ReadAloud.httpTTS
                    ?: ReadAloud.ttsEngine?.toLongOrNull()?.let { appDb.httpTTSDao.get(it) }
                    ?: throw NoStackTraceException("tts is null")
                
                contentList.forEachIndexed { index, content ->
                    ensureActive()
                    if (index < nowSpeak) return@forEachIndexed
                    if (!isSpeakableText(content)) return@forEachIndexed
                    var text = content
                    if (paragraphStartPos > 0 && index == nowSpeak) {
                        text = text.substring(paragraphStartPos)
                    }
                    // 计算文件名时，会自动调用修正后的 md5SpeakFileName
                    val fileName = md5SpeakFileName(text)
                    val speakText = cleanSpeechText(text)
                    if (speakText.isEmpty()) {
                        AppLog.put("阅读段落内容为空，使用无声音频代替。\n朗读文本：$text")
                        createSilentSound(fileName)
                    } else if (!hasSpeakFile(fileName)) {
                        runCatching {
                            val inputStream = getSpeakStream(httpTts, speakText)
                            if (inputStream != null) {
                                createSpeakFile(fileName, inputStream)
                            } else {
                                createSilentSound(fileName)
                            }
                        }.onFailure {
                            when (it) {
                                is CancellationException -> Unit
                                else -> pauseReadAloud()
                            }
                            return@execute
                        }
                    }
                    val file = getSpeakFileAsMd5(fileName)
                    val mediaItem = MediaItem.fromUri(Uri.fromFile(file))
                    launch(Main) {
                        if (ReadConfig.ttsParagraphInterval > 0) {
                            if (index == nowSpeak && exoPlayer.mediaItemCount == 0) {
                                exoPlayer.setMediaItem(mediaItem)
                                if (!pause) {
                                    exoPlayer.prepare()
                                }
                            }
                        } else {
                            if (exoPlayer.mediaItemCount == 0) {
                                exoPlayer.setMediaItem(mediaItem)
                                if (!pause) {
                                    exoPlayer.prepare()
                                }
                            } else {
                                exoPlayer.addMediaItem(mediaItem)
                            }
                        }
                    }
                }
                preDownloadAudios(httpTts)
            }
        }.onError {
            AppLog.put("Lỗi khi tải âm thanh đọc\n${it.localizedMessage}", it, true)
        }
    }

    private suspend fun getPreDownloadChapter(
        book: Book,
        chapter: BookChapter,
    ): Pair<TextChapter, List<String>>? {
        val content = BookHelp.getContent(book, chapter) ?: return null
        val contentProcessor = ContentProcessor.get(book.name, book.origin)
        val displayTitle = chapter.getDisplayTitle(
            contentProcessor.getTitleReplaceRules(),
            book.getUseReplaceRule(),
        )
        val processedContent = contentProcessor.getContent(
            book,
            chapter,
            content,
            includeTitle = false,
        )
        val textChapter = ChapterProvider.getTextChapterAsync(
            CoroutineScope(currentCoroutineContext()),
            book,
            chapter,
            displayTitle,
            processedContent,
            ReadBook.simulatedChapterSize,
        )
        for (ignored in textChapter.layoutChannel) {
            currentCoroutineContext().ensureActive()
        }
        val contentList = textChapter
            .getNeedReadAloud(0, ReadConfig.readAloudByPage, 0)
            .split("\n")
            .filter(String::isNotBlank)
        return textChapter to contentList
    }

    private suspend fun preDownloadAudios(httpTts: HttpTTS) {
        val book = ReadBook.book ?: return
        val currentIdx = ReadBook.durChapterIndex
        val limit = ReadConfig.audioPreDownloadNum
        
        try {
            for (i in 1..limit) {
                currentCoroutineContext().ensureActive()
                
                val targetIndex = currentIdx + i
                val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, targetIndex) ?: break
                
                val (textChapter, contentList) =
                    getPreDownloadChapter(book, chapter) ?: continue

                contentList.forEach { content ->
                    currentCoroutineContext().ensureActive()
                    if (!isSpeakableText(content)) return@forEach
                    
                    val fileName = md5SpeakFileName(content, textChapter)
                    
                    val speakText = cleanSpeechText(content)
                    if (speakText.isEmpty()) {
                        createSilentSound(fileName)
                    } else if (!hasSpeakFile(fileName)) {
                        runCatching {
                            val inputStream = getSpeakStream(httpTts, speakText)
                            if (inputStream != null) {
                                createSpeakFile(fileName, inputStream)
                            } else {
                                createSilentSound(fileName)
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            AppLog.put("听书预下载异常: ${e.localizedMessage}", e)
        }
    }

    private fun downloadAndPlayAudiosStream() {
        exoPlayer.clearMediaItems()
        downloadTask?.cancel()
        downloadTask = execute {
            downloadTaskActiveLock.withLock {
                ensureActive()
                val httpTts = ReadAloud.httpTTS
                    ?: ReadAloud.ttsEngine?.toLongOrNull()?.let { appDb.httpTTSDao.get(it) }
                    ?: throw NoStackTraceException("tts is null")
                val downloaderChannel = Channel<Downloader>()
                launch {
                    for (downloader in downloaderChannel) {
                        downloader.download(null)
                    }
                }
                contentList.forEachIndexed { index, content ->
                    ensureActive()
                    if (index < nowSpeak) return@forEachIndexed
                    if (!isSpeakableText(content)) return@forEachIndexed
                    var text = content
                    if (paragraphStartPos > 0 && index == nowSpeak) {
                        text = text.substring(paragraphStartPos)
                    }
                    val speakText = cleanSpeechText(text)
                    if (speakText.isEmpty()) {
                        AppLog.put("阅读段落内容为空，使用无声音频代替。\n朗读文本：$speakText")
                    }
                    val fileName = md5SpeakFileName(text)
                    val dataSourceFactory = createDataSourceFactory(httpTts, speakText)
                    val downloader = createDownloader(dataSourceFactory, fileName)
                    downloaderChannel.send(downloader)
                    val mediaSource = createMediaSource(dataSourceFactory, fileName)
                    launch(Main) {
                        if (ReadConfig.ttsParagraphInterval > 0) {
                            if (index == nowSpeak && exoPlayer.mediaItemCount == 0) {
                                exoPlayer.setMediaSource(mediaSource)
                                if (!pause) {
                                    exoPlayer.prepare()
                                }
                            }
                        } else {
                            if (exoPlayer.mediaItemCount == 0) {
                                exoPlayer.setMediaSource(mediaSource)
                                if (!pause) {
                                    exoPlayer.prepare()
                                }
                            } else {
                                exoPlayer.addMediaSource(mediaSource)
                            }
                        }
                    }
                }
                preDownloadAudiosStream(httpTts, downloaderChannel)
            }
        }.onError {
            AppLog.put("Lỗi khi tải âm thanh đọc\n${it.localizedMessage}", it, true)
        }
    }

    private suspend fun preDownloadAudiosStream(
        httpTts: HttpTTS,
        downloaderChannel: Channel<Downloader>
    ) {
        val book = ReadBook.book ?: return
        val currentIdx = ReadBook.durChapterIndex
        val limit = ReadConfig.audioPreDownloadNum
        
        try {
            for (i in 1..limit) {
                currentCoroutineContext().ensureActive()
                val targetIndex = currentIdx + i
                val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, targetIndex) ?: break
                
                val (textChapter, contentList) =
                    getPreDownloadChapter(book, chapter) ?: continue
                
                contentList.forEach { content ->
                    currentCoroutineContext().ensureActive()
                    if (!isSpeakableText(content)) return@forEach
                    val fileName = md5SpeakFileName(content, textChapter)
                    
                    val speakText = cleanSpeechText(content)
                    val dataSourceFactory = createDataSourceFactory(httpTts, speakText)
                    val downloader = createDownloader(dataSourceFactory, fileName)
                    downloaderChannel.send(downloader)
                }
            }
        } catch (e: Exception) {
            AppLog.put("听书流式预下载异常: ${e.localizedMessage}", e)
        }
    }

    private fun createDataSourceFactory(
        httpTts: HttpTTS,
        speakText: String
    ): CacheDataSource.Factory {
        val upstreamFactory = DataSource.Factory {
            InputStreamDataSource {
                if (speakText.isEmpty()) {
                    null
                } else {
                    kotlin.runCatching {
                        runBlocking(lifecycleScope.coroutineContext[Job] ?: kotlin.coroutines.EmptyCoroutineContext) {
                            getSpeakStream(httpTts, speakText)
                        }
                    }.onFailure {
                        when (it) {
                            is InterruptedException,
                            is CancellationException -> Unit

                            else -> pauseReadAloud()
                        }
                    }.getOrThrow()
                } ?: resources.openRawResource(R.raw.silent_sound)
            }
        }
        val factory = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setCacheWriteDataSinkFactory(cacheDataSinkFactory)
        return factory
    }

    private fun createDownloader(factory: CacheDataSource.Factory, fileName: String): Downloader {
        val uri = fileName.toUri()
        val request = DownloadRequest.Builder(fileName, uri).build()
        return DefaultDownloaderFactory(factory, okHttpClient.dispatcher.executorService)
            .createDownloader(request)
    }

    private fun createMediaSource(factory: DataSource.Factory, fileName: String): MediaSource {
        return DefaultMediaSourceFactory(this)
            .setDataSourceFactory(factory)
            .setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
            .createMediaSource(MediaItem.fromUri(fileName))
    }

    private suspend fun getSpeakStream(
        httpTts: HttpTTS,
        speakText: String
    ): InputStream? {
        while (true) {
            try {
                if (httpTts.url.startsWith(io.legado.app.help.vbook.VbookTtsEngine.URI_SCHEME)) {
                    val uri = Uri.parse(httpTts.url)
                    val pluginId = uri.host?.takeIf(String::isNotBlank)
                        ?: uri.path?.trim('/')?.takeIf(String::isNotBlank)
                        ?: throw java.io.IOException("Mã plugin VBook TTS không hợp lệ: ${httpTts.url}")
                    val voice = uri.getQueryParameter("voice").orEmpty()
                    val stream = io.legado.app.help.vbook.VbookTtsEngine.synthesize(
                        context = this,
                        pluginId = pluginId,
                        voice = voice,
                        text = speakText,
                    )
                    downloadErrorNo = 0
                    return stream
                }
                val analyzeUrl = AnalyzeUrl(
                    httpTts.url,
                    speakText = speakText,
                    speakSpeed = speechRate,
                    source = httpTts,
                    readTimeout = 300 * 1000L,
                    coroutineContext = currentCoroutineContext()
                )
                var response = analyzeUrl.getResponseAwait()
                currentCoroutineContext().ensureActive()
                val checkJs = httpTts.loginCheckJs
                if (checkJs?.isNotBlank() == true) {
                    response = analyzeUrl.evalJS(checkJs, response) as Response
                }
                response.headers["Content-Type"]?.let { contentType ->
                    val contentType = contentType.substringBefore(";")
                    val ct = httpTts.contentType
                    if (contentType == "application/json" || contentType.startsWith("text/")) {
                        throw NoStackTraceException(response.body.string())
                    } else if (ct?.isNotBlank() == true) {
                        if (!contentType.matches(ct.toRegex())) {
                            throw NoStackTraceException(
                                "TTS服务器返回错误：" + response.body.string()
                            )
                        }
                    }
                }
                currentCoroutineContext().ensureActive()
                response.body.byteStream().let { stream ->
                    downloadErrorNo = 0
                    return stream
                }
            } catch (e: Exception) {
                when (e) {
                    is CancellationException -> throw e
                    is ScriptException, is WrappedException -> {
                        AppLog.put("Lỗi script JS\n${e.localizedMessage}", e, true)
                        e.printOnDebug()
                        throw e
                    }

                    is SocketTimeoutException, is ConnectException -> {
                        downloadErrorNo++
                        if (downloadErrorNo > 5) {
                            val msg = "Lỗi kết nối hoặc quá thời gian TTS quá 5 lần\n${e.localizedMessage}"
                            AppLog.put(msg, e, true)
                            throw e
                        }
                    }

                    else -> {
                        downloadErrorNo++
                        val msg = "Lỗi tải TTS\n${e.localizedMessage}"
                        AppLog.put(msg, e)
                        e.printOnDebug()
                        if (downloadErrorNo > 5) {
                            val msg1 = "Máy chủ TTS bị lỗi 5 lần liên tiếp, đã tạm dừng đọc."
                            AppLog.put(msg1, e, true)
                            throw e
                        } else {
                            AppLog.put("Lỗi tải âm thanh TTS, dùng âm thanh yên lặng thay thế.\nVăn bản đọc: $speakText")
                            break
                        }
                    }
                }
            }
        }
        return null
    }

    /**
     * 生成音频文件名
     */
    private fun md5SpeakFileName(content: String, textChapter: TextChapter? = this.textChapter): String {
        val titleToUse = textChapter?.chapter?.title ?: ""
        return MD5Utils.md5Encode16(titleToUse) + "_" +
                MD5Utils.md5Encode16("${ReadAloud.httpTTS?.url}-|-$speechRate-|-$content")
    }

    private fun createSilentSound(fileName: String) {
        val file = createSpeakFile(fileName)
        file.writeBytes(resources.openRawResource(R.raw.silent_sound).readBytes())
    }

    private fun hasSpeakFile(name: String): Boolean {
        return FileUtils.exist("${ttsFolderPath}$name.mp3")
    }

    private fun getSpeakFileAsMd5(name: String): File {
        return File("${ttsFolderPath}$name.mp3")
    }

    private fun createSpeakFile(name: String): File {
        return FileUtils.createFileIfNotExist("${ttsFolderPath}$name.mp3")
    }

    private fun createSpeakFile(name: String, inputStream: InputStream) {
        FileUtils.createFileIfNotExist("${ttsFolderPath}$name.mp3").outputStream().use { out ->
            inputStream.use {
                it.copyTo(out)
            }
        }
    }

    /**
     * 移除缓存文件
     * 如果时间设置为0，则不再保护当前章节，退出即全删。
     */
    private fun removeCacheFile() {
        val keepTime = ReadConfig.audioCacheCleanTime
        // 只有当时间大于0时，才需要保护当前章节。如果为0，说明用户想彻底不留缓存。
        val protectCurrentChapter = keepTime > 0
        val titleMd5 = if (protectCurrentChapter) MD5Utils.md5Encode16(this.textChapter?.chapter?.title ?: "") else ""

        FileUtils.listDirsAndFiles(ttsFolderPath)?.forEach {
            val isSilentSound = it.length() == 2160L

            // 判断逻辑：
            // 1. 如果是无声文件 -> 删
            // 2. 如果保留时间设为0 -> 删 (不管是不是当前章节)
            // 3. 如果保留时间>0 -> 保护当前章节，且只删过期的
            val shouldDelete = if (keepTime == 0L) {
                // 模式：即听即焚 (保留时间0)
                true
            } else {
                // 模式：保留一段时间
                // 条件：(不是当前章节) 且 (时间过期了)
                !it.name.startsWith(titleMd5) && (System.currentTimeMillis() - it.lastModified() > keepTime)
            }

            if (shouldDelete || isSilentSound) {
                FileUtils.delete(it.absolutePath)
            }
        }
    }


    override fun pauseReadAloud(abandonFocus: Boolean) {
        bufferingWatchdog.disarm()
        super.pauseReadAloud(abandonFocus)
        kotlin.runCatching {
            playIndexJob?.cancel()
            exoPlayer.pause()
        }
    }

    override fun resumeReadAloud() {
        super.resumeReadAloud()
        kotlin.runCatching {
            if (pageChanged) {
                play()
            } else {
                exoPlayer.play()
                upPlayPos()
            }
        }
    }

    private fun upPlayPos() {
        playIndexJob?.cancel()
        if (textChapter == null) return
        val trackedSpeak = nowSpeak
        val trackedParagraphStartPos = paragraphStartPos
        val paragraphBase = chapterOffsetForParagraph(trackedSpeak)
        playIndexJob = lifecycleScope.launch {
            if (exoPlayer.duration <= 0) {
                upTtsProgress(paragraphBase + trackedParagraphStartPos + 1)
                return@launch
            }
            var sourceText = contentList.getOrNull(trackedSpeak).orEmpty()
            if (trackedParagraphStartPos > 0) {
                sourceText = sourceText.substring(trackedParagraphStartPos.coerceAtMost(sourceText.length))
            }
            val mapping = compactSpeechTextWithOffsets(sourceText, trackedParagraphStartPos)
            val speakTextLength = mapping.text.length
            if (speakTextLength <= 0) {
                return@launch
            }
            while (
                isActive &&
                !pause &&
                trackedSpeak == nowSpeak &&
                exoPlayer.playbackState != Player.STATE_ENDED
            ) {
                val duration = exoPlayer.duration
                if (duration <= 0) break
                val compensatedPos = (exoPlayer.currentPosition - 120L).coerceAtLeast(0L)
                val normalizedOffset = (speakTextLength * compensatedPos / duration)
                    .toInt()
                    .coerceIn(0, speakTextLength)
                val originalStart = mapping.originalOffsetFor(
                    normalizedOffset = normalizedOffset,
                    fallback = trackedParagraphStartPos + normalizedOffset,
                )
                val chapterPosition = paragraphBase + originalStart
                readAloudNumber = chapterPosition
                updateReadAloudProgressSnapshot(chapterPosition + 1)
                moveToReadAloudPage(chapterPosition)
                upTtsProgress(chapterPosition + 1)
                delay(100)
            }
        }
    }

    /**
     * 更新朗读速度
     */
    override fun upSpeechRate(reset: Boolean) {
        downloadTask?.cancel()
        exoPlayer.stop()
        speechRate = ReadConfig.speechRatePlay + 5
        if (ReadConfig.streamReadAloudAudio) {
            downloadAndPlayAudiosStream()
        } else {
            downloadAndPlayAudios()
        }
    }

    override fun upPitch(reset: Boolean) {
        val speed = if (ReadConfig.ttsFollowSys) 1f else (ReadConfig.ttsSpeechRate + 5) / 10f
        val pitch = if (ReadConfig.ttsFollowSys) 1f else ReadConfig.pitchPlay
        exoPlayer.playbackParameters = androidx.media3.common.PlaybackParameters(
            speed.coerceIn(0.25f, 3f),
            pitch.coerceIn(0.5f, 2f)
        )
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        super.onPlaybackStateChanged(playbackState)
        when (playbackState) {
            Player.STATE_IDLE -> {
                // 空闲
                bufferingWatchdog.disarm()
                io.legado.app.model.audio.TtsBgmPlayer.unduck()
            }

            Player.STATE_BUFFERING -> {
                // 缓冲中
                io.legado.app.model.audio.TtsBgmPlayer.unduck()
                bufferingWatchdog.armFixed(8000L) {
                    AppLog.put("HttpTTS buffering quá 8s, tự động chuyển đoạn tiếp theo")
                    updateNextPos()
                    exoPlayer.stop()
                    exoPlayer.clearMediaItems()
                    if (!pause) {
                        play()
                    }
                }
            }

            Player.STATE_READY -> {
                // 准备好
                bufferingWatchdog.disarm()
                if (pause) return
                io.legado.app.model.audio.TtsBgmPlayer.duck()
                exoPlayer.play()
                upPlayPos()
            }

            Player.STATE_ENDED -> {
                // 结束
                bufferingWatchdog.disarm()
                io.legado.app.model.audio.TtsBgmPlayer.unduck()
                playErrorNo = 0
                val interval = ReadConfig.ttsParagraphInterval.toLong()
                if (interval > 0) {
                    val hasNextSpeech = contentList
                        .drop((nowSpeak + 1).coerceAtMost(contentList.size))
                        .any(::isSpeakableText)
                    updateNextPos()
                    exoPlayer.stop()
                    exoPlayer.clearMediaItems()
                    if (!pause && hasNextSpeech) {
                        AppLog.putDebug("HttpTTS段落开始停顿: $interval 毫秒")
                        execute {
                            delay(interval)
                            if (!pause) {
                                launch(Main) {
                                    if (!pause) {
                                        play()
                                        AppLog.putDebug("HttpTTS段落停顿结束，恢复播放")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    updateNextPos()
                    exoPlayer.stop()
                    exoPlayer.clearMediaItems()
                }
            }
        }
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        when (reason) {
            Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED -> {
                if (!timeline.isEmpty && exoPlayer.playbackState == Player.STATE_IDLE) {
                    exoPlayer.prepare()
                }
            }

            else -> {}
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) return
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            playErrorNo = 0
        }
        updateNextPos()
        upPlayPos()
        upMediaMetadata(showContent = true)
    }

    override fun onPlayerError(error: PlaybackException) {
        bufferingWatchdog.disarm()
        super.onPlayerError(error)
        AppLog.put("朗读错误\n${contentList[nowSpeak]}", error)
        deleteCurrentSpeakFile()
        playErrorNo++
        if (playErrorNo >= 5) {
            val message = getString(
                R.string.read_aloud_consecutive_errors,
                error.localizedMessage ?: getString(R.string.unknown_error)
            )
            toastOnUi(message)
            AppLog.put(message, error)
            pauseReadAloud()
        } else {
            if (exoPlayer.hasNextMediaItem()) {
                exoPlayer.seekToNextMediaItem()
                exoPlayer.prepare()
            } else {
                exoPlayer.clearMediaItems()
                updateNextPos()
            }
        }
    }

    private fun normalizeSpeechText(value: String): String = value
        .replace('\u00A0', ' ')
        .replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun cleanSpeechText(value: String): String {
        val normalized = normalizeSpeechText(value)
        return normalized.takeUnless { it.isBlank() || it.matches(AppPattern.notReadAloudRegex) }.orEmpty()
    }

    private fun isSpeakableText(value: String): Boolean = cleanSpeechText(value).isNotEmpty()

    private fun skipNonSpeechParagraphs(): Boolean {
        while (nowSpeak in contentList.indices && !isSpeakableText(contentList[nowSpeak])) {
            nowSpeak++
            paragraphStartPos = 0
            readAloudNumber = chapterOffsetForParagraph(nowSpeak)
        }
        return nowSpeak in contentList.indices
    }

    private fun deleteCurrentSpeakFile() {
        if (ReadConfig.streamReadAloudAudio) {
            return
        }
        val mediaItem = exoPlayer.currentMediaItem ?: return
        val filePath = mediaItem.localConfiguration!!.uri.path!!
        File(filePath).delete()
    }

    override fun aloudServicePendingIntent(actionStr: String): PendingIntent? {
        return servicePendingIntent<HttpReadAloudService>(actionStr)
    }

    class CustomLoadErrorHandlingPolicy : DefaultLoadErrorHandlingPolicy(0) {
        override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
            return C.TIME_UNSET
        }
    }

}
