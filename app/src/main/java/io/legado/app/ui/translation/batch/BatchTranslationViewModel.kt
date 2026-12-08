package io.legado.app.ui.translation.batch

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drducbook.app.R
import io.legado.app.constant.IntentAction
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.domain.usecase.TranslateChapterUseCase
import io.legado.app.help.book.isNotShelf
import io.legado.app.model.translation.BatchTranslationCoordinator
import io.legado.app.model.translation.TranslationManager
import io.legado.app.service.BatchTranslationService
import io.legado.app.service.ExportBookService
import io.legado.app.service.export.EbookExportContentSource
import io.legado.app.service.export.EbookExportImageOptimization
import io.legado.app.ui.config.otherConfig.OtherConfig
import io.legado.app.utils.FileDoc
import io.legado.app.utils.checkWrite
import io.legado.app.utils.startService
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class BatchTranslationViewModel(
    private val application: Application,
    private val translateChapterUseCase: TranslateChapterUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BatchTranslationUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<BatchTranslationEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    init {
        loadBooks()
        observeCoordinator()
    }

    private fun loadBooks() {
        viewModelScope.launch(Dispatchers.IO) {
            val books = appDb.bookDao.all.filterNot { it.isNotShelf }
            val bookUis = books.map { book ->
                val totalCh = appDb.bookChapterDao.getChapterCount(book.bookUrl)
                val dynamicName = translateChapterUseCase.executeDynamicBookName(book.bookUrl, book.name)
                    .getOrNull()
                    ?.takeIf(String::isNotBlank)
                    ?: book.name
                BatchTranslationBookUi(
                    bookUrl = book.bookUrl,
                    name = book.name,
                    author = book.author,
                    totalChapters = totalCh,
                    displayName = dynamicName,
                )
            }.toImmutableList()

            _uiState.update { state ->
                val selectedUrl = if (state.selectedBookUrl.isNotBlank() && bookUis.any { it.bookUrl == state.selectedBookUrl }) {
                    state.selectedBookUrl
                } else {
                    bookUis.firstOrNull()?.bookUrl.orEmpty()
                }
                val selectedBook = bookUis.firstOrNull { it.bookUrl == selectedUrl }
                val totalCh = selectedBook?.totalChapters ?: 0
                state.copy(
                    books = bookUis,
                    selectedBookUrl = selectedUrl,
                    totalChaptersInBook = totalCh,
                    endChapterIndex = (totalCh - 1).coerceAtLeast(0),
                )
            }
        }
    }

    private fun observeCoordinator() {
        viewModelScope.launch {
            BatchTranslationCoordinator.state.collectLatest { coordState ->
                _uiState.update { it.copy(coordinatorState = coordState) }
            }
        }
    }

    fun onIntent(intent: BatchTranslationIntent) {
        when (intent) {
            is BatchTranslationIntent.SelectBook -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val totalCh = appDb.bookChapterDao.getChapterCount(intent.bookUrl)
                    _uiState.update {
                        it.copy(
                            selectedBookUrl = intent.bookUrl,
                            totalChaptersInBook = totalCh,
                            startChapterIndex = 0,
                            endChapterIndex = (totalCh - 1).coerceAtLeast(0),
                        )
                    }
                }
            }
            is BatchTranslationIntent.SelectProvider -> {
                _uiState.update { it.copy(selectedProvider = intent.provider) }
            }
            is BatchTranslationIntent.ToggleAllChapters -> {
                _uiState.update { it.copy(allChapters = intent.all) }
            }
            is BatchTranslationIntent.ChangeStartIndex -> {
                _uiState.update { it.copy(startChapterIndex = intent.index.coerceAtLeast(0)) }
            }
            is BatchTranslationIntent.ChangeEndIndex -> {
                _uiState.update { it.copy(endChapterIndex = intent.index.coerceAtLeast(it.startChapterIndex)) }
            }
            BatchTranslationIntent.Start -> {
                val state = _uiState.value
                val bookUrl = state.selectedBookUrl
                if (bookUrl.isBlank()) {
                    _effects.tryEmit(BatchTranslationEffect.ShowToast("Vui lòng chọn truyện"))
                    return
                }
                val startIdx = if (state.allChapters) 0 else state.startChapterIndex
                val endIdx = if (state.allChapters) state.totalChaptersInBook - 1 else state.endChapterIndex

                BatchTranslationService.start(
                    context = application,
                    bookUrl = bookUrl,
                    provider = state.selectedProvider,
                    targetLanguage = state.targetLanguage,
                    startIndex = startIdx,
                    endIndex = endIdx,
                )
            }
            BatchTranslationIntent.Pause -> BatchTranslationCoordinator.pause()
            BatchTranslationIntent.Resume -> BatchTranslationCoordinator.resume()
            BatchTranslationIntent.Cancel -> {
                BatchTranslationCoordinator.cancel()
                BatchTranslationService.stop(application)
            }
            is BatchTranslationIntent.SelectExportFormat -> {
                _uiState.update { it.copy(exportFormat = intent.format) }
            }
            BatchTranslationIntent.ExportEbook -> exportTranslatedBook()
        }
    }

    private fun exportTranslatedBook() {
        val state = _uiState.value
        val bookUrl = state.selectedBookUrl
        if (bookUrl.isBlank()) {
            _effects.tryEmit(BatchTranslationEffect.ShowToast("Vui lòng chọn truyện"))
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val book = appDb.bookDao.getBook(bookUrl)
                if (book == null) {
                    withContext(Dispatchers.Main) {
                        _effects.tryEmit(BatchTranslationEffect.ShowToast("Không tìm thấy truyện trong thư viện"))
                    }
                    return@launch
                }

                val savedPath = OtherConfig.ebookExportTreeUri
                val canReuse = !savedPath.isNullOrBlank() && runCatching {
                    FileDoc.fromDir(savedPath).checkWrite()
                }.getOrDefault(false)

                val exportPath = if (canReuse) {
                    savedPath
                } else {
                    val dir = File(application.getExternalFilesDir(null) ?: application.filesDir, "export")
                    if (!dir.exists()) dir.mkdirs()
                    dir.absolutePath
                }

                val scope = if (state.allChapters) "all" else "${state.startChapterIndex + 1}-${state.endChapterIndex + 1}"

                withContext(Dispatchers.Main) {
                    application.startService<ExportBookService> {
                        action = IntentAction.start
                        putExtra("bookUrl", bookUrl)
                        putExtra("exportType", state.exportFormat)
                        putExtra("exportPath", exportPath)
                        putExtra("exportScope", scope)
                        putExtra("exportContentSource", EbookExportContentSource.TRANSLATION.value)
                        putExtra("translationProvider", state.selectedProvider)
                        putExtra("targetLanguage", state.targetLanguage)
                        putExtra("exportImageOptimization", EbookExportImageOptimization.ORIGINAL.value)
                        putExtra("epubSize", Int.MAX_VALUE)
                    }

                    _effects.tryEmit(
                        BatchTranslationEffect.ShowToast(
                            "Đang bắt đầu xuất ${state.exportFormat.uppercase()} (Khóa nguồn: ${state.selectedProvider}). Vui lòng xem tiến độ tại thông báo hệ thống."
                        )
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _effects.tryEmit(
                        BatchTranslationEffect.ShowToast("Lỗi xuất ebook: ${e.localizedMessage}")
                    )
                }
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }
}
