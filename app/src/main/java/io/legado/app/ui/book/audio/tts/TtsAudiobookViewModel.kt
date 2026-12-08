package io.legado.app.ui.book.audio.tts

import android.os.Bundle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.constant.EventBus
import io.legado.app.constant.Status
import io.legado.app.data.appDb
import com.drducbook.app.R
import io.legado.app.domain.gateway.LocalTtsModelGateway
import io.legado.app.domain.usecase.TranslateDynamicUiTextUseCase
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.ContentProcessor
import io.legado.app.model.ReadAloud
import io.legado.app.model.ReadBook
import io.legado.app.model.tts.parseLocalTtsEngine
import io.legado.app.service.BaseReadAloudService
import io.legado.app.ui.book.read.page.entities.TextChapter
import io.legado.app.ui.book.read.page.provider.ChapterProvider
import io.legado.app.ui.config.readConfig.ReadConfig
import io.legado.app.utils.TTSCacheUtils
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import splitties.init.appCtx

class TtsAudiobookViewModel(
    private val translateDynamicUiTextUseCase: TranslateDynamicUiTextUseCase,
    private val localTtsModelGateway: LocalTtsModelGateway,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TtsAudiobookUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<TtsAudiobookEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private var textChapterLoadingJob: Job? = null
    private var translateTitleJob: Job? = null

    init {
        loadCurrentChapter()
        loadChapterList()
        collectEventBus()

        val bgmTracks = io.legado.app.model.audio.TtsBgmPlayer.getTracks(appCtx)
        val selectedBgm = bgmTracks.firstOrNull { it.isSelected } ?: bgmTracks.firstOrNull()
        _uiState.update {
            it.copy(
                speechRate = ReadConfig.ttsSpeechRate,
                pitch = ReadConfig.ttsPitch,
                followSys = ReadConfig.ttsFollowSys,
                bgmEnabled = ReadConfig.ttsBgmEnabled,
                bgmVolume = ReadConfig.ttsBgmVolume,
                bgmTrackName = selectedBgm?.name.orEmpty(),
                bgmTracks = bgmTracks.toImmutableList(),
                paragraphInterval = ReadConfig.ttsParagraphInterval,
            )
        }

        viewModelScope.launch {
            localTtsModelGateway.observeModels().collect { models ->
                _uiState.update { it.copy(availableModels = models) }
                updateCurrentTtsDisplay()
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            localTtsModelGateway.refresh()
            loadCacheSize()
        }
        updateCurrentTtsDisplay()
    }

    fun onIntent(intent: TtsAudiobookIntent) {
        when (intent) {
            TtsAudiobookIntent.TogglePlayPause -> togglePlayPause()
            TtsAudiobookIntent.PrevParagraph -> ReadAloud.prevParagraph(appCtx)
            TtsAudiobookIntent.NextParagraph -> ReadAloud.nextParagraph(appCtx)
            TtsAudiobookIntent.PrevChapter -> {
                ReadAloud.prevChapter(appCtx)
                val targetIdx = (_uiState.value.chapterIndex - 1).coerceAtLeast(0)
                loadCurrentChapter(targetIdx)
            }
            TtsAudiobookIntent.NextChapter -> {
                ReadAloud.nextChapter(appCtx)
                val targetIdx = (_uiState.value.chapterIndex + 1).coerceAtMost((_uiState.value.chapterSize - 1).coerceAtLeast(0))
                loadCurrentChapter(targetIdx)
            }
            is TtsAudiobookIntent.JumpToParagraph -> jumpToParagraph(intent.paragraphIndex)
            TtsAudiobookIntent.ToggleDisplayMode -> {
                val nextMode = if (_uiState.value.displayMode == AudiobookDisplayMode.DISC_COVER) {
                    AudiobookDisplayMode.LYRICS_TEXT
                } else {
                    AudiobookDisplayMode.DISC_COVER
                }
                _uiState.update { it.copy(displayMode = nextMode) }
            }
            is TtsAudiobookIntent.SetDisplayMode -> {
                _uiState.update { it.copy(displayMode = intent.mode) }
            }
            is TtsAudiobookIntent.SetTimer -> {
                ReadAloud.setTimer(appCtx, intent.minute)
                _uiState.update { it.copy(timerMinute = intent.minute, showTimerMenu = false) }
            }
            is TtsAudiobookIntent.ShowTimerSheet -> {
                _uiState.update { it.copy(showTimerMenu = intent.show) }
            }
            is TtsAudiobookIntent.SetSpeechRate -> {
                ReadConfig.ttsSpeechRate = intent.rate
                ReadAloud.upTtsSpeechRate(appCtx)
                _uiState.update { it.copy(speechRate = intent.rate) }
            }
            is TtsAudiobookIntent.SetPitch -> {
                ReadConfig.ttsPitch = intent.pitch
                ReadAloud.upTtsPitch(appCtx)
                _uiState.update { it.copy(pitch = intent.pitch) }
            }
            is TtsAudiobookIntent.SetFollowSys -> {
                ReadConfig.ttsFollowSys = intent.follow
                _uiState.update { it.copy(followSys = intent.follow) }
            }
            is TtsAudiobookIntent.ShowSpeedPitchDialog -> {
                _uiState.update { it.copy(showSpeedPitchDialog = intent.show) }
            }
            is TtsAudiobookIntent.ShowChapterSheet -> {
                _uiState.update { it.copy(showChapterSheet = intent.show) }
                if (intent.show && _uiState.value.chapterList.isEmpty()) {
                    loadChapterList()
                }
            }
            is TtsAudiobookIntent.SelectChapter -> selectChapter(intent.index)
            is TtsAudiobookIntent.SetBgmEnabled -> {
                val isRunning = _uiState.value.isPlaying && !_uiState.value.isPaused
                io.legado.app.model.audio.TtsBgmPlayer.setEnabled(appCtx, intent.enabled, isRunning)
                _uiState.update { it.copy(bgmEnabled = intent.enabled) }
            }
            is TtsAudiobookIntent.SetBgmVolume -> {
                io.legado.app.model.audio.TtsBgmPlayer.setVolume(intent.volume)
                _uiState.update { it.copy(bgmVolume = intent.volume) }
            }
            is TtsAudiobookIntent.ShowBgmSheet -> {
                if (intent.show) {
                    val tracks = io.legado.app.model.audio.TtsBgmPlayer.getTracks(appCtx)
                    val selected = tracks.firstOrNull { it.isSelected } ?: tracks.firstOrNull()
                    _uiState.update {
                        it.copy(
                            showBgmSheet = true,
                            bgmTracks = tracks.toImmutableList(),
                            bgmTrackName = selected?.name.orEmpty()
                        )
                    }
                } else {
                    val isRunning = _uiState.value.isPlaying && !_uiState.value.isPaused
                    io.legado.app.model.audio.TtsBgmPlayer.stopPreview(appCtx, isRunning)
                    _uiState.update { it.copy(showBgmSheet = false) }
                }
            }
            is TtsAudiobookIntent.SelectBgmTrack -> {
                io.legado.app.model.audio.TtsBgmPlayer.selectTrack(appCtx, intent.path)
                val tracks = io.legado.app.model.audio.TtsBgmPlayer.getTracks(appCtx)
                val selected = tracks.firstOrNull { it.isSelected }
                _uiState.update {
                    it.copy(
                        bgmTracks = tracks.toImmutableList(),
                        bgmTrackName = selected?.name.orEmpty()
                    )
                }
            }
            is TtsAudiobookIntent.DeleteBgmTrack -> {
                io.legado.app.model.audio.TtsBgmPlayer.removeTrack(appCtx, intent.path)
                val tracks = io.legado.app.model.audio.TtsBgmPlayer.getTracks(appCtx)
                val selected = tracks.firstOrNull { it.isSelected }
                _uiState.update {
                    it.copy(
                        bgmTracks = tracks.toImmutableList(),
                        bgmTrackName = selected?.name.orEmpty()
                    )
                }
            }
            is TtsAudiobookIntent.AddBgmTrack -> {
                val newTrack = io.legado.app.model.audio.TtsBgmPlayer.addTrack(appCtx, intent.uri)
                val tracks = io.legado.app.model.audio.TtsBgmPlayer.getTracks(appCtx)
                _uiState.update {
                    it.copy(
                        bgmTracks = tracks.toImmutableList(),
                        bgmTrackName = newTrack?.name ?: it.bgmTrackName
                    )
                }
            }
            is TtsAudiobookIntent.PreviewBgmTrack -> {
                io.legado.app.model.audio.TtsBgmPlayer.preview(appCtx, intent.path)
            }
            TtsAudiobookIntent.StopPreviewBgm -> {
                val isRunning = _uiState.value.isPlaying && !_uiState.value.isPaused
                io.legado.app.model.audio.TtsBgmPlayer.stopPreview(appCtx, isRunning)
            }
            TtsAudiobookIntent.BackToReader -> {
                _effects.tryEmit(TtsAudiobookEffect.NavigateBackToReader)
            }
            is TtsAudiobookIntent.SelectLocalVoice -> selectLocalVoice(intent.modelId, intent.voiceId)
            TtsAudiobookIntent.SelectSystemTts -> selectSystemTts()
            is TtsAudiobookIntent.SetParagraphInterval -> setParagraphInterval(intent.intervalMs)
            TtsAudiobookIntent.ClearAudioCache -> clearAudioCache()
            is TtsAudiobookIntent.ShowVoicePickerSheet -> {
                _uiState.update { it.copy(showVoicePickerSheet = intent.show) }
            }
        }
    }

    private fun updateCurrentTtsDisplay() {
        val configured = ReadConfig.ttsEngine
        if (configured.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    ttsEngineTitle = appCtx.getString(R.string.system_tts),
                    currentModelId = null,
                    currentVoiceId = null,
                    isSystemTts = true,
                )
            }
            return
        }

        val ref = parseLocalTtsEngine(configured)
        if (ref != null) {
            val model = _uiState.value.availableModels.firstOrNull { it.id == ref.modelId }
                ?: localTtsModelGateway.getModelInfo(ref.modelId)
            val modelName = model?.name ?: "Local TTS (${ref.modelId.take(8)})"
            val voiceName = model?.voices?.firstOrNull { it.id == ref.voiceId }?.name
                ?: "Giọng #${ref.voiceId}"
            _uiState.update {
                it.copy(
                    ttsEngineTitle = "$modelName • $voiceName",
                    currentModelId = ref.modelId,
                    currentVoiceId = ref.voiceId,
                    isSystemTts = false,
                )
            }
            return
        }

        val httpId = configured.toLongOrNull()
        if (httpId != null) {
            viewModelScope.launch {
                val httpName = withContext(Dispatchers.IO) { appDb.httpTTSDao.getName(httpId) }
                _uiState.update {
                    it.copy(
                        ttsEngineTitle = httpName ?: "HTTP TTS ($configured)",
                        currentModelId = null,
                        currentVoiceId = null,
                        isSystemTts = false,
                    )
                }
            }
            return
        }

        _uiState.update {
            it.copy(
                ttsEngineTitle = configured,
                currentModelId = null,
                currentVoiceId = null,
                isSystemTts = false,
            )
        }
    }

    private fun loadCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = TTSCacheUtils.getLocalTtsAudioCacheSizeBytes()
            _uiState.update { it.copy(audioCacheSizeBytes = bytes) }
        }
    }

    private fun selectLocalVoice(modelId: String, voiceId: Int) {
        viewModelScope.launch {
            val wasPlaying = (ReadAloud.isLocalSessionRunning && !ReadAloud.isLocalSessionPaused) || BaseReadAloudService.isPlay()
            runCatching {
                localTtsModelGateway.selectDefaultModel(modelId, voiceId)
            }.onSuccess {
                updateCurrentTtsDisplay()
                if (wasPlaying) {
                    ReadBook.readAloud(play = true)
                }
                _uiState.update { it.copy(showVoicePickerSheet = false) }
                _effects.tryEmit(TtsAudiobookEffect.ShowToast("Đã chọn: ${_uiState.value.ttsEngineTitle}"))
            }.onFailure { err ->
                _effects.tryEmit(TtsAudiobookEffect.ShowToast("Lỗi chọn giọng: ${err.localizedMessage}"))
            }
        }
    }

    private fun selectSystemTts() {
        viewModelScope.launch {
            val wasPlaying = (ReadAloud.isLocalSessionRunning && !ReadAloud.isLocalSessionPaused) || BaseReadAloudService.isPlay()
            ReadConfig.ttsEngine = null
            ReadBook.book?.setTtsEngine(null)
            ReadAloud.upReadAloudClass()
            updateCurrentTtsDisplay()
            if (wasPlaying) {
                ReadBook.readAloud(play = true)
            }
            _uiState.update { it.copy(showVoicePickerSheet = false) }
            _effects.tryEmit(TtsAudiobookEffect.ShowToast(appCtx.getString(R.string.system_tts)))
        }
    }

    private fun setParagraphInterval(intervalMs: Int) {
        ReadConfig.ttsParagraphInterval = intervalMs
        _uiState.update { it.copy(paragraphInterval = intervalMs) }
    }

    private fun clearAudioCache() {
        viewModelScope.launch(Dispatchers.IO) {
            TTSCacheUtils.clearTtsCache()
            loadCacheSize()
            _effects.tryEmit(TtsAudiobookEffect.ShowToast("Đã dọn dẹp bộ nhớ đệm audio"))
        }
    }

    private fun togglePlayPause() {
        val isLocalSessionRunning = ReadAloud.isLocalSessionRunning
        val isRunning = BaseReadAloudService.isRun || isLocalSessionRunning
        val isPaused = if (isLocalSessionRunning) {
            ReadAloud.isLocalSessionPaused
        } else {
            BaseReadAloudService.pause
        }
        if (isRunning) {
            if (isPaused) {
                ReadAloud.resume(appCtx)
                _uiState.update { it.copy(isPlaying = true, isPaused = false) }
            } else {
                ReadAloud.pause(appCtx)
                _uiState.update { it.copy(isPlaying = true, isPaused = true) }
            }
        } else {
            ReadBook.readAloud(play = true)
            _uiState.update { it.copy(isPlaying = true, isPaused = false) }
        }
    }

    private fun jumpToParagraph(paragraphIndex: Int) {
        val target = _uiState.value.paragraphs.getOrNull(paragraphIndex) ?: return
        ReadAloud.play(appCtx, play = true, pageIndex = 0, startPos = target.chapterPosition)
        ReadBook.syncReadAloudPage(_uiState.value.chapterIndex, target.chapterPosition)
        updateProgress(target.chapterPosition)
    }

    private fun selectChapter(index: Int) {
        _uiState.update { it.copy(showChapterSheet = false) }
        loadCurrentChapter(index)
        ReadBook.openChapter(index) {
            ReadAloud.waitForChapterReadyAndPlay(appCtx, play = true, pageIndex = 0, startPos = 0)
        }
    }

    private fun getCurrentActiveChapterIndex(): Int {
        val serviceChapter = if (ReadAloud.isLocalSessionRunning) {
            ReadAloud.localChapterIndex
        } else {
            BaseReadAloudService.currentChapterIndex
        }
        return when {
            serviceChapter >= 0 -> serviceChapter
            ReadBook.curTextChapter != null -> ReadBook.curTextChapter!!.chapter.index
            else -> ReadBook.durChapterIndex
        }
    }

    private fun loadCurrentChapter(targetIndex: Int? = null) {
        val book = ReadBook.book ?: return
        val chapterIndex = targetIndex ?: getCurrentActiveChapterIndex()
        val textChapter = when {
            ReadBook.curTextChapter?.chapter?.index == chapterIndex -> ReadBook.curTextChapter
            ReadBook.nextTextChapter?.chapter?.index == chapterIndex -> ReadBook.nextTextChapter
            ReadBook.prevTextChapter?.chapter?.index == chapterIndex -> ReadBook.prevTextChapter
            else -> null
        }

        val cachedDynamicTitle = ReadBook.getDynamicChapterTitle(book.bookUrl, chapterIndex)
        val rawChapterTitle = cachedDynamicTitle
            ?: textChapter?.chapter?.title
            ?: ReadBook.book?.durChapterTitle.orEmpty()

        val displayBookTitle = ReadBook.dynamicBookName ?: book.name
        val isLocalSessionRunning = ReadAloud.isLocalSessionRunning
        val isRunning = BaseReadAloudService.isRun || isLocalSessionRunning
        val isPaused = if (isLocalSessionRunning) {
            ReadAloud.isLocalSessionPaused
        } else {
            BaseReadAloudService.pause
        }

        _uiState.update { current ->
            val updatedChapterList = current.chapterList.map { item ->
                if (item.isCurrent != (item.index == chapterIndex)) {
                    item.copy(isCurrent = item.index == chapterIndex)
                } else {
                    item
                }
            }.toImmutableList()

            current.copy(
                bookUrl = book.bookUrl,
                bookTitle = displayBookTitle,
                bookAuthor = book.author,
                coverUrl = book.getDisplayCover(),
                chapterTitle = rawChapterTitle,
                chapterIndex = chapterIndex,
                chapterSize = ReadBook.chapterSize,
                isPlaying = isRunning,
                isPaused = isPaused,
                chapterList = updatedChapterList,
                speechRate = ReadConfig.ttsSpeechRate,
                pitch = ReadConfig.ttsPitch,
                followSys = ReadConfig.ttsFollowSys,
            )
        }

        // Apply text paragraphs if available
        if (textChapter != null && textChapter.isCompleted) {
            applyTextChapter(textChapter, chapterIndex)
        } else {
            // Asynchronously resolve text chapter
            loadTextChapterAsync(book.bookUrl, chapterIndex)
        }

        // Translate book title and author if not yet translated
        scheduleBookAndAuthorTranslation(book)

        // Translate current chapter title
        scheduleChapterTitleTranslation(book, chapterIndex, rawChapterTitle)
    }

    private fun applyTextChapter(textChapter: TextChapter, chapterIndex: Int) {
        if (textChapter.chapter.index != chapterIndex) return
        val durPos = if (ReadBook.durChapterIndex == chapterIndex) ReadBook.durChapterPos else 0
        val rawParagraphs = textChapter.getParagraphs(false).orEmpty()
        val totalLength = textChapter.lastReadLength

        val activeIndex = if (rawParagraphs.isNotEmpty()) {
            rawParagraphs.indexOfFirst { durPos in it.chapterIndices }
                .takeIf { it >= 0 }
                ?: rawParagraphs.indexOfLast { it.chapterPosition <= durPos }.coerceAtLeast(0)
        } else {
            0
        }

        val paragraphItems = rawParagraphs.mapIndexed { idx, p ->
            ParagraphItemUi(
                index = idx,
                text = p.text.trim(),
                chapterPosition = p.chapterPosition,
                isCurrent = (idx == activeIndex),
            )
        }.toImmutableList()

        val percent = if (totalLength > 0) (durPos.toFloat() / totalLength).coerceIn(0f, 1f) else 0f

        _uiState.update {
            if (it.chapterIndex == chapterIndex) {
                it.copy(
                    paragraphs = paragraphItems,
                    currentParagraphIndex = activeIndex,
                    currentChapterPos = durPos,
                    totalChapterLength = totalLength,
                    progressPercent = percent,
                )
            } else {
                it
            }
        }
    }

    private fun loadTextChapterAsync(bookUrl: String, chapterIndex: Int) {
        textChapterLoadingJob?.cancel()
        textChapterLoadingJob = viewModelScope.launch(Dispatchers.IO) {
            val book = ReadBook.book?.takeIf { it.bookUrl == bookUrl } ?: return@launch
            // 1. Wait briefly for ReadBook memory state
            var retries = 0
            while (retries < 10) {
                val candidate = ReadBook.curTextChapter?.takeIf { it.chapter.index == chapterIndex && it.isCompleted }
                    ?: ReadBook.nextTextChapter?.takeIf { it.chapter.index == chapterIndex && it.isCompleted }
                if (candidate != null) {
                    withContext(Dispatchers.Main) {
                        applyTextChapter(candidate, chapterIndex)
                    }
                    return@launch
                }
                delay(200)
                retries++
            }

            // 2. Fallback: Parse from database / cache directly
            val chapter = appDb.bookChapterDao.getChapter(bookUrl, chapterIndex) ?: return@launch
            val content = BookHelp.getContent(book, chapter) ?: return@launch
            val contentProcessor = ContentProcessor.get(book.name, book.origin)
            val displayTitle = ReadBook.getDynamicChapterTitle(book.bookUrl, chapter.index)
                ?: chapter.getDisplayTitle(contentProcessor.getTitleReplaceRules(), book.getUseReplaceRule())
            val processedContent = contentProcessor.getContent(book, chapter, content, includeTitle = false)
            val fallbackChapter = ChapterProvider.getTextChapterAsync(
                CoroutineScope(Dispatchers.IO),
                book,
                chapter,
                displayTitle,
                processedContent,
                ReadBook.simulatedChapterSize
            )
            withContext(Dispatchers.Main) {
                applyTextChapter(fallbackChapter, chapterIndex)
            }
        }
    }

    private fun scheduleBookAndAuthorTranslation(book: io.legado.app.data.entities.Book) {
        viewModelScope.launch(Dispatchers.IO) {
            val translatedName = translateDynamicUiTextUseCase.executeBookName(
                scopeKey = "audiobook-book-name:${book.bookUrl}",
                originalText = book.name,
                book = book,
            ).getOrElse { book.name }

            if (translatedName != book.name) {
                ReadBook.dynamicBookName = translatedName
                _uiState.update { it.copy(bookTitle = translatedName) }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            val translatedAuthor = translateDynamicUiTextUseCase.executeAuthorName(
                scopeKey = "audiobook-book-author:${book.bookUrl}",
                originalText = book.author,
                book = book,
            ).getOrElse { book.author }

            if (translatedAuthor != book.author) {
                _uiState.update { it.copy(bookAuthor = translatedAuthor) }
            }
        }
    }

    private fun scheduleChapterTitleTranslation(
        book: io.legado.app.data.entities.Book,
        chapterIndex: Int,
        rawTitle: String
    ) {
        translateTitleJob?.cancel()
        translateTitleJob = viewModelScope.launch(Dispatchers.IO) {
            val translated = translateDynamicUiTextUseCase.executeChapterTitle(
                scopeKey = "audiobook-chapter-title:${book.bookUrl}",
                originalText = rawTitle,
                book = book,
                chapterIndex = chapterIndex,
                contextText = rawTitle,
            ).getOrElse { rawTitle }

            ReadBook.setDynamicChapterTitle(book.bookUrl, chapterIndex, translated)
            _uiState.update {
                if (it.chapterIndex == chapterIndex) {
                    it.copy(chapterTitle = translated)
                } else {
                    it
                }
            }
        }
    }

    private fun loadChapterList() {
        val book = ReadBook.book ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val rawList = appDb.bookChapterDao.getChapterList(book.bookUrl)
            val currentIdx = _uiState.value.chapterIndex

            val initialItems = rawList.map { chapter ->
                val title = ReadBook.getDynamicChapterTitle(book.bookUrl, chapter.index)
                    ?: chapter.getDisplayTitle(useReplace = false)
                AudiobookChapterItemUi(
                    index = chapter.index,
                    title = title,
                    isCurrent = (chapter.index == currentIdx),
                )
            }.toImmutableList()

            _uiState.update { it.copy(chapterList = initialItems) }

            // Batch translate chapter titles for the TOC
            val batches = rawList.chunked(50)
            val translatedMap = mutableMapOf<Int, String>()

            batches.forEachIndexed { batchIndex, batch ->
                val titles = batch.map { it.getDisplayTitle(useReplace = false) }
                val translatedBatch = translateDynamicUiTextUseCase.executeChapterTitles(
                    scopeKey = "audiobook-toc:${book.bookUrl}:b$batchIndex",
                    originalLines = titles,
                    book = book,
                    chapterIndices = batch.map { it.index },
                ).getOrNull()

                if (translatedBatch != null && translatedBatch.size == batch.size) {
                    batch.forEachIndexed { idx, ch ->
                        val translatedTitle = translatedBatch[idx]
                        translatedMap[ch.index] = translatedTitle
                        ReadBook.setDynamicChapterTitle(book.bookUrl, ch.index, translatedTitle)
                    }
                }
            }

            if (translatedMap.isNotEmpty()) {
                val updatedItems = rawList.map { chapter ->
                    val finalTitle = translatedMap[chapter.index]
                        ?: ReadBook.getDynamicChapterTitle(book.bookUrl, chapter.index)
                        ?: chapter.getDisplayTitle(useReplace = false)
                    AudiobookChapterItemUi(
                        index = chapter.index,
                        title = finalTitle,
                        isCurrent = (chapter.index == _uiState.value.chapterIndex),
                    )
                }.toImmutableList()
                _uiState.update { it.copy(chapterList = updatedItems) }
            }
        }
    }

    private fun updateProgress(chapterStart: Int) {
        val activeChapter = getCurrentActiveChapterIndex()
        if (activeChapter != _uiState.value.chapterIndex) {
            loadCurrentChapter(activeChapter)
            return
        }

        val paragraphs = _uiState.value.paragraphs
        if (paragraphs.isEmpty()) {
            loadCurrentChapter(activeChapter)
            return
        }

        val activeIndex = paragraphs.indexOfFirst {
            chapterStart in it.chapterPosition until (it.chapterPosition + it.text.length + 1)
        }.takeIf { it >= 0 }
            ?: paragraphs.indexOfLast { it.chapterPosition <= chapterStart }.coerceAtLeast(0)

        val totalLength = _uiState.value.totalChapterLength.coerceAtLeast(1)
        val percent = (chapterStart.toFloat() / totalLength).coerceIn(0f, 1f)

        if (_uiState.value.currentParagraphIndex != activeIndex || _uiState.value.currentChapterPos != chapterStart) {
            val updatedList = paragraphs.map { p ->
                if (p.isCurrent != (p.index == activeIndex)) {
                    p.copy(isCurrent = (p.index == activeIndex))
                } else {
                    p
                }
            }.toImmutableList()

            _uiState.update {
                it.copy(
                    currentChapterPos = chapterStart,
                    currentParagraphIndex = activeIndex,
                    progressPercent = percent,
                    paragraphs = updatedList,
                )
            }
        }
    }

    private inline fun <reified T> eventFlow(tag: String) = callbackFlow {
        val obs = androidx.lifecycle.Observer<T> { trySend(it) }
        com.jeremyliao.liveeventbus.LiveEventBus.get<T>(tag).observeForever(obs)
        awaitClose {
            com.jeremyliao.liveeventbus.LiveEventBus.get<T>(tag).removeObserver(obs)
        }
    }

    private inline fun <reified T> eventFlowSticky(tag: String) = callbackFlow {
        val obs = androidx.lifecycle.Observer<T> { trySend(it) }
        com.jeremyliao.liveeventbus.LiveEventBus.get<T>(tag).observeStickyForever(obs)
        awaitClose {
            com.jeremyliao.liveeventbus.LiveEventBus.get<T>(tag).removeObserver(obs)
        }
    }

    private fun collectEventBus() {
        viewModelScope.launch {
            eventFlow<Int>(EventBus.ALOUD_STATE).collect { state ->
                val isPlaying = state != Status.STOP
                val isPaused = state == Status.PAUSE
                _uiState.update {
                    it.copy(
                        isPlaying = isPlaying,
                        isPaused = isPaused,
                    )
                }
            }
        }

        viewModelScope.launch {
            eventFlowSticky<Int>(EventBus.TTS_PROGRESS).collect { chapterStart ->
                updateProgress(chapterStart)
            }
        }

        viewModelScope.launch {
            eventFlow<Bundle>(EventBus.READ_ALOUD_PLAY).collect {
                loadCurrentChapter()
            }
        }

        viewModelScope.launch {
            eventFlow<Int>(EventBus.READ_ALOUD_DS).collect { minute ->
                _uiState.update { it.copy(timerMinute = minute.coerceAtLeast(0)) }
            }
        }

        viewModelScope.launch {
            eventFlow<Boolean>(EventBus.REFRESH_BOOK_CONTENT).collect {
                loadCurrentChapter()
            }
        }

        viewModelScope.launch {
            eventFlow<Boolean>(EventBus.UP_SEEK_BAR).collect {
                loadCurrentChapter()
            }
        }
    }
}
