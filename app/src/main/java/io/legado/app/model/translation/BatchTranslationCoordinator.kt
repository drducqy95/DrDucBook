package io.legado.app.model.translation

import androidx.compose.runtime.Stable
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.usecase.TranslateChapterUseCase
import io.legado.app.help.book.BookHelp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.atomic.AtomicBoolean

enum class BatchTranslationStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    CANCELLED,
}

@Stable
data class BatchTranslationState(
    val status: BatchTranslationStatus = BatchTranslationStatus.IDLE,
    val bookUrl: String = "",
    val bookName: String = "",
    val provider: String = TranslationConstants.PROVIDER_QUICK_TRANSLATOR,
    val targetLanguage: String = TranslationConstants.TARGET_VIETNAMESE,
    val startChapterIndex: Int = 0,
    val endChapterIndex: Int = 0,
    val currentChapterIndex: Int = 0,
    val currentChapterTitle: String = "",
    val totalChapters: Int = 0,
    val completedChapters: Int = 0,
    val skippedChapters: Int = 0,
    val failedChapters: Int = 0,
    val errorMessage: String? = null,
)

object BatchTranslationCoordinator : KoinComponent {

    private val translateChapterUseCase: TranslateChapterUseCase by inject()

    // Active chapter being translated by Reader (priority)
    @Volatile
    private var activeReaderBookUrl: String? = null
    @Volatile
    private var activeReaderChapterIndex: Int? = null

    private val _state = MutableStateFlow(BatchTranslationState())
    val state = _state.asStateFlow()

    private val isPaused = AtomicBoolean(false)
    private val isCancelled = AtomicBoolean(false)
    private var runningJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    fun onReaderTranslationStarted(bookUrl: String, chapterIndex: Int) {
        activeReaderBookUrl = bookUrl
        activeReaderChapterIndex = chapterIndex
    }

    fun onReaderTranslationFinished(bookUrl: String, chapterIndex: Int) {
        if (activeReaderBookUrl == bookUrl && activeReaderChapterIndex == chapterIndex) {
            activeReaderBookUrl = null
            activeReaderChapterIndex = null
        }
    }

    fun isReaderTranslating(bookUrl: String, chapterIndex: Int): Boolean {
        return activeReaderBookUrl == bookUrl && activeReaderChapterIndex == chapterIndex
    }

    fun start(
        book: Book,
        provider: String,
        targetLanguage: String = TranslationConstants.TARGET_VIETNAMESE,
        startIndex: Int = 0,
        endIndex: Int = -1,
        onNotificationUpdate: (title: String, message: String, progress: Int, max: Int) -> Unit = { _, _, _, _ -> },
    ) {
        runningJob?.cancel()
        isPaused.set(false)
        isCancelled.set(false)

        runningJob = scope.launch {
            val allChapters = appDb.bookChapterDao.getChapterList(book.bookUrl)
            if (allChapters.isEmpty()) {
                _state.update {
                    it.copy(
                        status = BatchTranslationStatus.CANCELLED,
                        errorMessage = "Danh sách chương trống",
                    )
                }
                return@launch
            }

            val start = startIndex.coerceIn(0, allChapters.size - 1)
            val end = (if (endIndex < 0) allChapters.size - 1 else endIndex).coerceIn(start, allChapters.size - 1)
            val selectedChapters = allChapters.subList(start, end + 1)
            val total = selectedChapters.size

            _state.update {
                BatchTranslationState(
                    status = BatchTranslationStatus.RUNNING,
                    bookUrl = book.bookUrl,
                    bookName = book.name,
                    provider = provider,
                    targetLanguage = targetLanguage,
                    startChapterIndex = start,
                    endChapterIndex = end,
                    totalChapters = total,
                    completedChapters = 0,
                    skippedChapters = 0,
                    failedChapters = 0,
                )
            }

            var completed = 0
            var skipped = 0
            var failed = 0

            for ((idx, chapter) in selectedChapters.withIndex()) {
                if (isCancelled.get()) {
                    _state.update { it.copy(status = BatchTranslationStatus.CANCELLED) }
                    return@launch
                }

                while (isPaused.get()) {
                    _state.update { it.copy(status = BatchTranslationStatus.PAUSED) }
                    delay(500)
                    if (isCancelled.get()) {
                        _state.update { it.copy(status = BatchTranslationStatus.CANCELLED) }
                        return@launch
                    }
                }
                _state.update { it.copy(status = BatchTranslationStatus.RUNNING) }

                // 1. If Reader is translating this exact chapter, yield to Reader (Reader has higher priority)
                while (isReaderTranslating(book.bookUrl, chapter.index)) {
                    delay(300)
                }

                _state.update {
                    it.copy(
                        currentChapterIndex = chapter.index,
                        currentChapterTitle = chapter.title,
                    )
                }

                onNotificationUpdate(
                    book.name,
                    "Chương ${idx + 1}/$total: ${chapter.title}",
                    idx + 1,
                    total,
                )

                // 2. Check if already has cache for this provider
                val hasCache = TranslationManager.hasTranslatedCache(book, chapter, provider, targetLanguage)
                if (hasCache) {
                    completed++
                    skipped++
                    _state.update {
                        it.copy(
                            completedChapters = completed,
                            skippedChapters = skipped,
                        )
                    }
                    continue
                }

                // Ensure original chapter content is cached / loaded
                val content = BookHelp.getContent(book, chapter)
                if (content.isNullOrBlank()) {
                    failed++
                    _state.update { it.copy(failedChapters = failed) }
                    continue
                }

                // 3. Translate sequentially
                val result = translateChapterUseCase.execute(
                    book = book,
                    bookChapter = chapter,
                    forceRetranslate = false,
                    provider = provider,
                    targetLanguage = targetLanguage,
                    onProgress = { },
                    onTranslateStarted = { },
                )

                if (result.isSuccess) {
                    completed++
                    _state.update { it.copy(completedChapters = completed) }
                } else {
                    failed++
                    _state.update { it.copy(failedChapters = failed) }
                }

                delay(50) // Cooperative scheduling
            }

            _state.update {
                it.copy(
                    status = BatchTranslationStatus.COMPLETED,
                    completedChapters = completed,
                )
            }
            onNotificationUpdate(
                book.name,
                "Hoàn thành dịch $completed/$total chương",
                total,
                total,
            )
        }
    }

    fun pause() {
        isPaused.set(true)
        _state.update { it.copy(status = BatchTranslationStatus.PAUSED) }
    }

    fun resume() {
        isPaused.set(false)
        _state.update { it.copy(status = BatchTranslationStatus.RUNNING) }
    }

    fun cancel() {
        isCancelled.set(true)
        runningJob?.cancel()
        _state.update { it.copy(status = BatchTranslationStatus.CANCELLED) }
    }
}
