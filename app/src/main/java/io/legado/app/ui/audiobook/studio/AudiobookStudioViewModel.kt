package io.legado.app.ui.audiobook.studio

import android.app.Application
import android.media.MediaPlayer
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.appDb
import io.legado.app.domain.model.AudiobookChapterDisplayItem
import io.legado.app.domain.model.ChapterAudioFilter
import io.legado.app.domain.usecase.TranslateDynamicUiTextUseCase
import io.legado.app.domain.usecase.containsCjk
import io.legado.app.help.book.BookHelp
import io.legado.app.model.audiobook.AudiobookExportCoordinator
import io.legado.app.model.audiobook.AudiobookExporter
import io.legado.app.model.audiobook.AudiobookStorage
import io.legado.app.model.translation.TranslationManager
import io.legado.app.model.tts.LocalTtsModelRegistry
import io.legado.app.service.AudiobookExportService
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AudiobookStudioViewModel(
    application: Application,
    private val translateDynamicUiTextUseCase: TranslateDynamicUiTextUseCase,
) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val modelRegistry = LocalTtsModelRegistry(context)

    private val _uiState = MutableStateFlow(AudiobookStudioUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<AudiobookStudioEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressTrackingJob: Job? = null

    companion object {
        private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}.*""")

        fun sanitizeAuthor(author: String?): String {
            if (author.isNullOrBlank()) return "Không rõ"
            val trimmed = author.trim()
            if (ISO_DATE_REGEX.matches(trimmed)) return "Không rõ"
            return trimmed
        }
    }

    init {
        loadData()
        observeExportProgress()
        checkAndResumeExport()
    }

    fun onIntent(intent: AudiobookStudioIntent) {
        when (intent) {
            AudiobookStudioIntent.Refresh -> loadData()
            is AudiobookStudioIntent.VoiceCloned -> loadData(selectVoiceId = intent.voiceId)
            is AudiobookStudioIntent.SelectTab -> _uiState.update { it.copy(selectedTab = intent.tab) }
            is AudiobookStudioIntent.OpenVoiceCloning -> _uiState.update { it.copy(showVoiceCloningDialog = intent.show) }
            is AudiobookStudioIntent.DeleteAudiobook -> deleteAudiobook(intent.bookName)
            is AudiobookStudioIntent.OpenExportDialog -> _uiState.update { it.copy(showExportDialogForBook = intent.item) }
            is AudiobookStudioIntent.ExportAudiobookSaf -> exportSaf(intent.bookName, intent.treeUri)
            is AudiobookStudioIntent.WizardSelectBook -> selectWizardBook(intent.book)
            is AudiobookStudioIntent.WizardSetChapterRange -> _uiState.update {
                it.copy(wizardStartChapter = intent.start, wizardEndChapter = intent.end)
            }
            is AudiobookStudioIntent.WizardSelectModel -> selectWizardModel(intent.model)
            is AudiobookStudioIntent.WizardSelectVoice -> _uiState.update { it.copy(wizardSelectedVoice = intent.voice) }
            is AudiobookStudioIntent.WizardSetSpeed -> _uiState.update { it.copy(wizardSpeed = intent.speed) }
            is AudiobookStudioIntent.WizardSetFormat -> _uiState.update {
                it.copy(wizardFormat = intent.format, wizardBitrateKbps = intent.bitrate)
            }
            AudiobookStudioIntent.StartBatchExport -> startBatchExport()
            AudiobookStudioIntent.CancelBatchExport -> cancelBatchExport()

            // Chapter Browser & Single/Folder Export Intents
            is AudiobookStudioIntent.SelectBookForChapters -> loadChapterBrowser(intent.bookName)
            is AudiobookStudioIntent.SetChapterFilter -> _uiState.update { it.copy(chapterFilter = intent.filter) }
            is AudiobookStudioIntent.GenerateSingleChapter -> generateSingleChapter(intent.bookName, intent.chapterIndex, intent.forceRegenerate)
            is AudiobookStudioIntent.GenerateMissingChapters -> generateMissingChapters(intent.bookName)
            is AudiobookStudioIntent.RegenerateAllChapters -> regenerateAllChapters(intent.bookName)
            is AudiobookStudioIntent.ExportSingleChapterSaf -> exportSingleChapter(intent.bookName, intent.fileName, intent.targetUri)
            is AudiobookStudioIntent.ShareChapterAudio -> shareChapter(intent.bookName, intent.fileName)

            // Playback Intents
            is AudiobookStudioIntent.PlayChapterAudio -> playChapterAudio(intent.bookName, intent.chapterIndex, intent.autoPlayNext)
            AudiobookStudioIntent.TogglePlayPause -> togglePlayPause()
            is AudiobookStudioIntent.SeekToPlayback -> seekTo(intent.positionMs)
            AudiobookStudioIntent.StopPlayback -> stopPlayback()
            is AudiobookStudioIntent.PlayNextChapter -> playNextChapter(intent.bookName)
            is AudiobookStudioIntent.PlayPreviousChapter -> playPreviousChapter(intent.bookName)
            is AudiobookStudioIntent.PlayAllChapters -> playAllChapters(intent.bookName)
        }
    }

    private fun loadData(selectVoiceId: Int? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val rawAudiobooks = AudiobookStorage.listAllAudiobooks()
            val books = appDb.bookDao.all.toImmutableList()
            val models = modelRegistry.list().toImmutableList()

            // Translate audiobook items if needed
            val audiobooks = rawAudiobooks.map { item ->
                val dispName = if (item.bookName.containsCjk()) {
                    translateDynamicUiTextUseCase.executeBookName(
                        scopeKey = "audiobook:${item.bookName}:name",
                        originalText = item.bookName,
                    ).getOrElse { item.bookName }
                } else item.bookName

                val cleanAuthor = sanitizeAuthor(item.bookAuthor)
                val dispAuthor = if (cleanAuthor.containsCjk()) {
                    translateDynamicUiTextUseCase.execute(
                        scopeKey = "audiobook:${item.bookName}:author",
                        originalText = cleanAuthor,
                    ).getOrElse { cleanAuthor }
                } else cleanAuthor

                item.copy(
                    displayBookName = dispName,
                    displayAuthor = dispAuthor,
                )
            }.toImmutableList()

            val curState = _uiState.value
            val currentModelId = curState.wizardSelectedModel?.id
            val currentVoiceId = selectVoiceId ?: curState.wizardSelectedVoice?.id

            val updatedModel = models.firstOrNull { it.id == currentModelId } ?: models.firstOrNull()
            val updatedVoice = updatedModel?.voices?.firstOrNull { it.id == currentVoiceId }
                ?: updatedModel?.voices?.firstOrNull()

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    audiobooks = audiobooks,
                    bookshelfBooks = books,
                    availableModels = models,
                    wizardSelectedModel = updatedModel,
                    wizardSelectedVoice = updatedVoice,
                    wizardSelectedBook = state.wizardSelectedBook ?: books.firstOrNull(),
                )
            }

            // Asynchronously resolve translations for bookshelf books
            translateBookshelfBooks(books)
        }
    }

    private fun translateBookshelfBooks(books: List<io.legado.app.data.entities.Book>) {
        viewModelScope.launch(Dispatchers.IO) {
            val namesMap = mutableMapOf<String, String>()
            val authorsMap = mutableMapOf<String, String>()

            for (book in books) {
                if (book.name.containsCjk()) {
                    val translatedName = translateDynamicUiTextUseCase.executeBookName(
                        scopeKey = "book:${book.bookUrl}:name",
                        originalText = book.name,
                        book = book,
                    ).getOrElse { book.name }
                    namesMap[book.bookUrl] = translatedName
                }
                val cleaned = sanitizeAuthor(book.author)
                if (cleaned.containsCjk()) {
                    val translatedAuthor = translateDynamicUiTextUseCase.execute(
                        scopeKey = "book:${book.bookUrl}:author",
                        originalText = cleaned,
                        book = book,
                    ).getOrElse { cleaned }
                    authorsMap[book.bookUrl] = translatedAuthor
                } else if (cleaned != book.author) {
                    authorsMap[book.bookUrl] = cleaned
                }
            }

            if (namesMap.isNotEmpty() || authorsMap.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(
                        translatedBookNames = (state.translatedBookNames + namesMap).toImmutableMap(),
                        translatedBookAuthors = (state.translatedBookAuthors + authorsMap).toImmutableMap(),
                    )
                }
            }
        }
    }

    private fun observeExportProgress() {
        viewModelScope.launch {
            AudiobookExportCoordinator.state.collectLatest { progress ->
                val percent = if (progress.totalChapters > 0) {
                    ((progress.completedChapters.toFloat() / progress.totalChapters) * 100).toInt()
                } else 0
                _uiState.update {
                    it.copy(
                        isExporting = progress.isRunning,
                        exportProgressPercent = percent,
                        exportStatusText = "${progress.completedChapters}/${progress.totalChapters} - ${progress.currentChapterTitle}",
                    )
                }
                if (progress.status == "COMPLETED") {
                    loadData()
                    val currentSelected = _uiState.value.selectedBookForChapters
                    if (currentSelected != null) {
                        loadChapterBrowser(currentSelected.name)
                    }
                    _effects.tryEmit(AudiobookStudioEffect.ShowToast("Xuất sách nói hoàn tất!"))
                }
            }
        }
    }

    private fun loadChapterBrowser(bookName: String?) {
        if (bookName.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    selectedBookForChapters = null,
                    selectedBookManifest = null,
                    chapterDisplayItems = persistentListOf(),
                    isChapterBrowserLoading = false,
                )
            }
            return
        }

        _uiState.update { it.copy(isChapterBrowserLoading = true) }

        viewModelScope.launch(Dispatchers.IO) {
            val manifest = AudiobookStorage.loadManifest(bookName)
            val allBooks = appDb.bookDao.all
            val book = allBooks.firstOrNull { it.name == bookName }
                ?: (if (manifest?.bookUrl?.isNotBlank() == true) appDb.bookDao.getBook(manifest.bookUrl) else null)

            if (book == null) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isChapterBrowserLoading = false) }
                    _effects.tryEmit(AudiobookStudioEffect.ShowToast("Không tìm thấy thông tin truyện trong giá sách"))
                }
                return@launch
            }

            val chapters = appDb.bookChapterDao.getChapterList(book.bookUrl)
            val bookDir = AudiobookStorage.getBookDir(bookName)

            val displayItems = chapters.map { ch ->
                val audioInfo = manifest?.chapters?.firstOrNull { it.index == ch.index }
                val hasAudio = if (audioInfo != null) {
                    val file = File(bookDir, audioInfo.fileName)
                    file.isFile && file.length() > 1024L
                } else false

                val isTextCached = BookHelp.hasContent(book, ch)
                val isTranslated = TranslationManager.hasTranslatedCache(book, ch)
                val peeked = translateDynamicUiTextUseCase.peekCachedTranslation(ch.title)

                AudiobookChapterDisplayItem(
                    index = ch.index,
                    title = ch.title,
                    hasAudioFile = hasAudio,
                    fileName = audioInfo?.fileName,
                    durationMs = audioInfo?.durationMs ?: 0L,
                    sizeBytes = audioInfo?.sizeBytes ?: 0L,
                    voiceId = audioInfo?.voiceId ?: (manifest?.voiceId ?: 0),
                    voiceName = manifest?.voiceName.orEmpty(),
                    format = audioInfo?.format ?: (manifest?.format ?: "mp3"),
                    isTextCached = isTextCached,
                    isTranslated = isTranslated,
                    displayTitle = peeked ?: ch.title,
                )
            }.toImmutableList()

            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        selectedBookForChapters = book,
                        selectedBookManifest = manifest,
                        chapterDisplayItems = displayItems,
                        isChapterBrowserLoading = false,
                    )
                }
            }

            // Batch translate chapter titles in background if titles contain CJK
            val hasCjkTitles = chapters.any { it.title.containsCjk() }
            if (hasCjkTitles) {
                val contextText = chapters.take(100).joinToString("\n") { it.title }
                val batches = chapters.chunked(50)
                for ((bIdx, batch) in batches.withIndex()) {
                    val titles = batch.map { it.title }
                    val translatedTitles = translateDynamicUiTextUseCase.executeChapterTitles(
                        scopeKey = "audiobook:${book.bookUrl}:b$bIdx",
                        originalLines = titles,
                        book = book,
                        chapterIndices = batch.map { it.index },
                        contextText = contextText,
                    ).getOrNull()

                    if (!translatedTitles.isNullOrEmpty()) {
                        val titleMap = batch.mapIndexed { idx, ch -> ch.index to translatedTitles[idx] }.toMap()
                        _uiState.update { state ->
                            val updated = state.chapterDisplayItems.map { item ->
                                val newTitle = titleMap[item.index]
                                if (newTitle != null) item.copy(displayTitle = newTitle) else item
                            }.toImmutableList()
                            state.copy(chapterDisplayItems = updated)
                        }
                    }
                }
            }
        }
    }

    private fun playChapterAudio(bookName: String, chapterIndex: Int, autoPlayNext: Boolean = true) {
        val state = _uiState.value
        val item = state.chapterDisplayItems.firstOrNull { it.index == chapterIndex } ?: return
        val fileName = item.fileName
        if (!item.hasAudioFile || fileName.isNullOrBlank()) {
            _effects.tryEmit(AudiobookStudioEffect.ShowToast("Chương ${chapterIndex + 1} chưa có file âm thanh!"))
            return
        }

        val bookDir = AudiobookStorage.getBookDir(bookName)
        val audioFile = File(bookDir, fileName)
        if (!audioFile.isFile) {
            _effects.tryEmit(AudiobookStudioEffect.ShowToast("Không tìm thấy file audio trên thiết bị!"))
            return
        }

        stopPlaybackInternal()

        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(audioFile.absolutePath)
                prepare()
                setOnCompletionListener {
                    if (_uiState.value.playbackAutoPlayNext) {
                        playNextChapter(bookName)
                    } else {
                        stopPlayback()
                    }
                }
                start()
            }
            mediaPlayer = mp
            val dur = mp.duration.toLong().coerceAtLeast(0L)

            _uiState.update {
                it.copy(
                    playbackPlayingIndex = chapterIndex,
                    playbackIsPlaying = true,
                    playbackProgressMs = 0L,
                    playbackDurationMs = if (dur > 0L) dur else item.durationMs,
                    playbackAutoPlayNext = autoPlayNext,
                )
            }

            startProgressTracking()
        }.onFailure { e ->
            _effects.tryEmit(AudiobookStudioEffect.ShowToast("Lỗi phát audio: ${e.localizedMessage}"))
        }
    }

    private fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        val isPlaying = mp.isPlaying
        if (isPlaying) {
            mp.pause()
            _uiState.update { it.copy(playbackIsPlaying = false) }
        } else {
            mp.start()
            _uiState.update { it.copy(playbackIsPlaying = true) }
            startProgressTracking()
        }
    }

    private fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        runCatching {
            mp.seekTo(positionMs.toInt())
            _uiState.update { it.copy(playbackProgressMs = positionMs) }
        }
    }

    private fun stopPlayback() {
        stopPlaybackInternal()
        _uiState.update {
            it.copy(
                playbackPlayingIndex = null,
                playbackIsPlaying = false,
                playbackProgressMs = 0L,
                playbackDurationMs = 0L,
            )
        }
    }

    private fun stopPlaybackInternal() {
        progressTrackingJob?.cancel()
        progressTrackingJob = null
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    private fun playNextChapter(bookName: String) {
        val state = _uiState.value
        val currentIndex = state.playbackPlayingIndex ?: -1
        val nextItem = state.chapterDisplayItems.firstOrNull { it.index > currentIndex && it.hasAudioFile }
        if (nextItem != null) {
            playChapterAudio(bookName, nextItem.index, state.playbackAutoPlayNext)
        } else {
            stopPlayback()
            _effects.tryEmit(AudiobookStudioEffect.ShowToast("Đã phát hết danh sách chương có audio"))
        }
    }

    private fun playPreviousChapter(bookName: String) {
        val state = _uiState.value
        val currentIndex = state.playbackPlayingIndex ?: 0
        val prevItem = state.chapterDisplayItems.lastOrNull { it.index < currentIndex && it.hasAudioFile }
        if (prevItem != null) {
            playChapterAudio(bookName, prevItem.index, state.playbackAutoPlayNext)
        } else {
            val curItem = state.chapterDisplayItems.firstOrNull { it.index == currentIndex }
            if (curItem != null) {
                seekTo(0L)
            }
        }
    }

    private fun playAllChapters(bookName: String) {
        val state = _uiState.value
        val firstItem = state.chapterDisplayItems.firstOrNull { it.hasAudioFile }
        if (firstItem != null) {
            playChapterAudio(bookName, firstItem.index, autoPlayNext = true)
        } else {
            _effects.tryEmit(AudiobookStudioEffect.ShowToast("Chưa có chương nào có file audio để phát!"))
        }
    }

    private fun startProgressTracking() {
        progressTrackingJob?.cancel()
        progressTrackingJob = viewModelScope.launch(Dispatchers.Main) {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && mp.isPlaying) {
                    val pos = mp.currentPosition.toLong()
                    _uiState.update { it.copy(playbackProgressMs = pos) }
                }
                delay(500)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopPlaybackInternal()
    }

    private fun generateSingleChapter(bookName: String, chapterIndex: Int, forceRegenerate: Boolean) {
        val state = _uiState.value
        val book = state.selectedBookForChapters ?: state.wizardSelectedBook ?: return
        val model = state.wizardSelectedModel ?: return
        val voice = state.wizardSelectedVoice ?: return

        _effects.tryEmit(AudiobookStudioEffect.ShowToast("Bắt đầu tạo sách nói chương ${chapterIndex + 1}"))
        AudiobookExportService.start(context)
        AudiobookExportCoordinator.startExport(
            context = context,
            bookUrl = book.bookUrl,
            startChapterIndex = chapterIndex,
            endChapterIndex = chapterIndex,
            modelId = model.id,
            voiceId = voice.id,
            voiceName = voice.name,
            format = state.wizardFormat,
            bitrateKbps = state.wizardBitrateKbps,
            speed = state.wizardSpeed,
            forceRegenerate = forceRegenerate,
            specificChapterIndices = listOf(chapterIndex),
        )
    }

    private fun generateMissingChapters(bookName: String) {
        val state = _uiState.value
        val book = state.selectedBookForChapters ?: return
        val model = state.wizardSelectedModel ?: return
        val voice = state.wizardSelectedVoice ?: return

        val missingIndices = state.chapterDisplayItems.filter { !it.hasAudioFile }.map { it.index }
        if (missingIndices.isEmpty()) {
            _effects.tryEmit(AudiobookStudioEffect.ShowToast("Tất cả các chương đã có file sách nói!"))
            return
        }

        _effects.tryEmit(AudiobookStudioEffect.ShowToast("Bắt đầu tạo ${missingIndices.size} chương còn thiếu..."))
        AudiobookExportService.start(context)
        AudiobookExportCoordinator.startExport(
            context = context,
            bookUrl = book.bookUrl,
            startChapterIndex = missingIndices.first(),
            endChapterIndex = missingIndices.last(),
            modelId = model.id,
            voiceId = voice.id,
            voiceName = voice.name,
            format = state.wizardFormat,
            bitrateKbps = state.wizardBitrateKbps,
            speed = state.wizardSpeed,
            forceRegenerate = false,
            specificChapterIndices = missingIndices,
        )
    }

    private fun regenerateAllChapters(bookName: String) {
        val state = _uiState.value
        val book = state.selectedBookForChapters ?: return
        val model = state.wizardSelectedModel ?: return
        val voice = state.wizardSelectedVoice ?: return

        _effects.tryEmit(AudiobookStudioEffect.ShowToast("Bắt đầu tạo lại toàn bộ sách nói với giọng: ${voice.name}"))
        AudiobookExportService.start(context)
        AudiobookExportCoordinator.startExport(
            context = context,
            bookUrl = book.bookUrl,
            startChapterIndex = 0,
            endChapterIndex = (state.chapterDisplayItems.size - 1).coerceAtLeast(0),
            modelId = model.id,
            voiceId = voice.id,
            voiceName = voice.name,
            format = state.wizardFormat,
            bitrateKbps = state.wizardBitrateKbps,
            speed = state.wizardSpeed,
            forceRegenerate = true,
        )
    }

    private fun exportSingleChapter(bookName: String, fileName: String, targetUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = AudiobookExporter.exportSingleFile(context, bookName, fileName, targetUri)
            withContext(Dispatchers.Main) {
                result.onSuccess {
                    _effects.tryEmit(AudiobookStudioEffect.ShowToast("Đã xuất file $fileName thành công!"))
                }.onFailure { err ->
                    _effects.tryEmit(AudiobookStudioEffect.ShowToast("Lỗi xuất file: ${err.localizedMessage}"))
                }
            }
        }
    }

    private fun shareChapter(bookName: String, fileName: String) {
        val bookDir = AudiobookStorage.getBookDir(bookName)
        val file = File(bookDir, fileName)
        if (file.isFile) {
            _effects.tryEmit(AudiobookStudioEffect.ShareAudioFile(file, fileName))
        } else {
            _effects.tryEmit(AudiobookStudioEffect.ShowToast("Không tìm thấy file âm thanh trên đĩa"))
        }
    }

    private fun selectWizardBook(book: io.legado.app.data.entities.Book) {
        viewModelScope.launch(Dispatchers.IO) {
            val count = appDb.bookChapterDao.getChapterCount(book.bookUrl)
            _uiState.update {
                it.copy(
                    wizardSelectedBook = book,
                    wizardStartChapter = 0,
                    wizardEndChapter = (count - 1).coerceAtLeast(0),
                )
            }
        }
    }

    private fun selectWizardModel(model: io.legado.app.model.tts.LocalTtsModel) {
        _uiState.update {
            it.copy(
                wizardSelectedModel = model,
                wizardSelectedVoice = model.voices.firstOrNull(),
            )
        }
    }

    private fun startBatchExport() {
        val state = _uiState.value
        val book = state.wizardSelectedBook ?: return
        val model = state.wizardSelectedModel ?: return
        val voice = state.wizardSelectedVoice ?: return

        _uiState.update { it.copy(selectedTab = 0) }
        _effects.tryEmit(AudiobookStudioEffect.ShowToast("Bắt đầu xuất sách nói: ${book.name}"))

        AudiobookExportService.start(context)
        AudiobookExportCoordinator.startExport(
            context = context,
            bookUrl = book.bookUrl,
            startChapterIndex = state.wizardStartChapter,
            endChapterIndex = state.wizardEndChapter,
            modelId = model.id,
            voiceId = voice.id,
            voiceName = voice.name,
            format = state.wizardFormat,
            bitrateKbps = state.wizardBitrateKbps,
            speed = state.wizardSpeed,
        )
    }

    private fun cancelBatchExport() {
        AudiobookExportService.stop(context)
        AudiobookExportCoordinator.stop(context)
    }

    private fun checkAndResumeExport() {
        if (AudiobookExportCoordinator.state.value.isRunning) return
        val saved = AudiobookExportCoordinator.getResumeJob(context) ?: return
        viewModelScope.launch(Dispatchers.IO) {
            AudiobookExportService.start(context)
            AudiobookExportCoordinator.startExport(
                context = context,
                bookUrl = saved.bookUrl,
                startChapterIndex = saved.startChapterIndex,
                endChapterIndex = saved.endChapterIndex,
                modelId = saved.modelId,
                voiceId = saved.voiceId,
                voiceName = saved.voiceName,
                format = saved.format,
                bitrateKbps = saved.bitrateKbps,
                speed = saved.speed,
                forceRegenerate = saved.forceRegenerate,
                specificChapterIndices = saved.specificChapterIndices,
            )
            _effects.tryEmit(AudiobookStudioEffect.ShowToast("Tiếp tục xuất dở sách nói: ${saved.bookName}"))
        }
    }

    private fun deleteAudiobook(bookName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            AudiobookStorage.deleteAudiobook(bookName)
            loadData()
            _effects.tryEmit(AudiobookStudioEffect.ShowToast("Đã xóa sách nói: $bookName"))
        }
    }

    private fun exportSaf(bookName: String, treeUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = AudiobookExporter.exportToFolder(context, bookName, treeUri)
            withContext(Dispatchers.Main) {
                result.onSuccess { count ->
                    _effects.tryEmit(AudiobookStudioEffect.ShowToast("Đã xuất $count file ra thư mục thành công!"))
                }.onFailure { err ->
                    _effects.tryEmit(AudiobookStudioEffect.ShowToast("Lỗi xuất file: ${err.localizedMessage}"))
                }
            }
        }
    }
}
