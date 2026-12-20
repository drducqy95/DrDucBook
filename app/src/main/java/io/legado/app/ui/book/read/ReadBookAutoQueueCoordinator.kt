package io.legado.app.ui.book.read

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.domain.model.AiFailureKind
import io.legado.app.model.translation.TranslationChapterKey
import io.legado.app.model.translation.TranslationChapterState
import io.legado.app.model.translation.TranslationChapterStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal data class AutoQueueRequest(
    val bookUrl: String,
    val currentChapterIndex: Int,
    val provider: String,
    val targetLanguage: String,
    val nextChapterCount: Int,
)

internal data class AutoQueueSnapshot(
    val running: Boolean,
    val completedChapters: Int,
    val totalChapters: Int,
    val currentChapter: String,
    val message: String?,
)

internal data class AutoQueueMessages(
    val waitingWifi: String,
    val sourceFailed: (chapterTitle: String) -> String,
    val chapterTimeout: (chapterTitle: String) -> String,
    val chapterFailed: (chapterTitle: String, error: String) -> String,
)

/**
 * Stateful coordinator managing the following-chapters auto-translation and auto-rewrite queues
 * previously duplicated across ~480 lines inside [ReadBookViewModel].
 *
 * Unifies generation-guarded state updates, duplicate-request suppression, Wi-Fi gating,
 * source-cache preflight, per-chapter timeouts, and fail-fast pausing on auth/quota/config errors.
 */
internal class ReadBookAutoQueueCoordinator(
    private val scope: CoroutineScope,
    private val chapterTimeoutMillis: Long = AUTO_TRANSLATION_CHAPTER_TIMEOUT_MILLIS,
    private val getChapter: suspend (bookUrl: String, index: Int) -> BookChapter?,
    private val hasCache: suspend (Book, BookChapter, String, String) -> Boolean,
    private val ensureSourceCached: suspend (Book, BookChapter) -> Boolean,
    private val startTranslationTask: (Book, BookChapter, String, String) -> StateFlow<TranslationChapterState>?,
    private val startRewriteTask: (Book, BookChapter) -> StateFlow<TranslationChapterState>?,
    private val cancelTask: (TranslationChapterKey) -> Unit,
    private val isWifiConnected: () -> Boolean,
    private val messages: AutoQueueMessages,
    private val onTranslationQueueChanged: (AutoQueueSnapshot) -> Unit,
    private val onRewriteQueueChanged: (AutoQueueSnapshot) -> Unit,
) {
    private val translationLane = QueueLane(onStateChanged = onTranslationQueueChanged)
    private val rewriteLane = QueueLane(onStateChanged = onRewriteQueueChanged)

    private class QueueLane(
        val onStateChanged: (AutoQueueSnapshot) -> Unit,
    ) {
        var job: Job? = null
        var taskKey: TranslationChapterKey? = null
        var generation: Long = 0L
        var lastRequest: AutoQueueRequest? = null
        var snapshot: AutoQueueSnapshot = AutoQueueSnapshot(
            running = false,
            completedChapters = 0,
            totalChapters = 0,
            currentChapter = "",
            message = null,
        )

        inline fun update(gen: Long, transform: AutoQueueSnapshot.() -> AutoQueueSnapshot) {
            if (gen != generation) return
            snapshot = transform(snapshot)
            onStateChanged(snapshot)
        }
    }

    fun maybeStartTranslationQueue(
        enabled: Boolean,
        isCurrentTranslating: Boolean,
        hasActiveTaskForCurrentChapter: Boolean,
        book: Book,
        currentChapterIndex: Int,
        chapterSize: Int,
        provider: String,
        targetLanguage: String,
        nextChapterCount: Int,
        requiresNetwork: Boolean,
    ) {
        if (!enabled || isCurrentTranslating || hasActiveTaskForCurrentChapter) return
        val request = AutoQueueRequest(
            bookUrl = book.bookUrl,
            currentChapterIndex = currentChapterIndex,
            provider = provider,
            targetLanguage = targetLanguage,
            nextChapterCount = nextChapterCount,
        )
        if (translationLane.snapshot.running || translationLane.lastRequest == request) return
        startFollowingTranslations(
            enabled = enabled,
            book = book,
            currentChapterIndex = currentChapterIndex,
            chapterSize = chapterSize,
            provider = provider,
            targetLanguage = targetLanguage,
            nextChapterCount = nextChapterCount,
            wifiOnly = requiresNetwork,
        )
    }

    fun startFollowingTranslations(
        enabled: Boolean,
        book: Book,
        currentChapterIndex: Int,
        chapterSize: Int,
        provider: String,
        targetLanguage: String,
        nextChapterCount: Int,
        wifiOnly: Boolean,
    ) {
        if (!enabled) return
        if (wifiOnly && !isWifiConnected()) {
            stopTranslationQueue(message = messages.waitingWifi)
            return
        }
        startLane(
            lane = translationLane,
            book = book,
            currentChapterIndex = currentChapterIndex,
            chapterSize = chapterSize,
            provider = provider,
            targetLanguage = targetLanguage,
            nextChapterCount = nextChapterCount,
            launcher = { targetBook, chapter ->
                startTranslationTask(targetBook, chapter, provider, targetLanguage)
            },
        )
    }

    fun stopTranslationQueue(
        resetProgress: Boolean = true,
        message: String? = null,
        clearLastRequest: Boolean = true,
    ) = stopLane(translationLane, resetProgress, message, clearLastRequest)

    fun maybeStartRewriteQueue(
        enabled: Boolean,
        isVietnameseSource: Boolean,
        hasActiveTaskForCurrentChapter: Boolean,
        book: Book,
        currentChapterIndex: Int,
        chapterSize: Int,
        provider: String,
        targetLanguage: String,
        nextChapterCount: Int,
    ) {
        if (!enabled || !isVietnameseSource || hasActiveTaskForCurrentChapter) return
        val request = AutoQueueRequest(
            bookUrl = book.bookUrl,
            currentChapterIndex = currentChapterIndex,
            provider = provider,
            targetLanguage = targetLanguage,
            nextChapterCount = nextChapterCount,
        )
        if (rewriteLane.snapshot.running || rewriteLane.lastRequest == request) return
        startFollowingRewrites(
            enabled = enabled,
            book = book,
            currentChapterIndex = currentChapterIndex,
            chapterSize = chapterSize,
            provider = provider,
            targetLanguage = targetLanguage,
            nextChapterCount = nextChapterCount,
        )
    }

    fun startFollowingRewrites(
        enabled: Boolean,
        book: Book,
        currentChapterIndex: Int,
        chapterSize: Int,
        provider: String,
        targetLanguage: String,
        nextChapterCount: Int,
    ) {
        if (!enabled) return
        startLane(
            lane = rewriteLane,
            book = book,
            currentChapterIndex = currentChapterIndex,
            chapterSize = chapterSize,
            provider = provider,
            targetLanguage = targetLanguage,
            nextChapterCount = nextChapterCount,
            launcher = startRewriteTask,
        )
    }

    fun stopRewriteQueue(
        resetProgress: Boolean = true,
        message: String? = null,
        clearLastRequest: Boolean = true,
    ) = stopLane(rewriteLane, resetProgress, message, clearLastRequest)

    fun cancelAll() {
        stopTranslationQueue()
        stopRewriteQueue()
    }

    private fun startLane(
        lane: QueueLane,
        book: Book,
        currentChapterIndex: Int,
        chapterSize: Int,
        provider: String,
        targetLanguage: String,
        nextChapterCount: Int,
        launcher: (Book, BookChapter) -> StateFlow<TranslationChapterState>?,
    ) {
        val lastChapterIndex = (currentChapterIndex + nextChapterCount)
            .coerceAtMost((chapterSize - 1).coerceAtLeast(currentChapterIndex))
        if (nextChapterCount <= 0 || lastChapterIndex <= currentChapterIndex) {
            stopLane(lane, resetProgress = true, message = null, clearLastRequest = true)
            return
        }

        stopLane(lane, resetProgress = false, message = null, clearLastRequest = false)
        lane.lastRequest = AutoQueueRequest(
            bookUrl = book.bookUrl,
            currentChapterIndex = currentChapterIndex,
            provider = provider,
            targetLanguage = targetLanguage,
            nextChapterCount = nextChapterCount,
        )
        val gen = ++lane.generation
        val total = lastChapterIndex - currentChapterIndex
        lane.update(gen) {
            copy(
                running = true,
                completedChapters = 0,
                totalChapters = total,
                currentChapter = "",
                message = null,
            )
        }
        lane.job = scope.launch {
            try {
                var completed = 0
                for (index in (currentChapterIndex + 1)..lastChapterIndex) {
                    val chapter = getChapter(book.bookUrl, index) ?: break
                    lane.update(gen) { copy(currentChapter = chapter.title) }

                    if (hasCache(book, chapter, provider, targetLanguage)) {
                        completed += 1
                        lane.update(gen) { copy(completedChapters = completed) }
                        continue
                    }

                    if (!ensureSourceCached(book, chapter)) {
                        completed += 1
                        lane.update(gen) {
                            copy(
                                completedChapters = completed,
                                message = messages.sourceFailed(chapter.title),
                            )
                        }
                        continue
                    }

                    val flow = launcher(book, chapter)
                    if (flow == null) {
                        completed += 1
                        lane.update(gen) { copy(completedChapters = completed) }
                        continue
                    }
                    lane.taskKey = flow.value.key
                    val terminalState = withTimeoutOrNull(chapterTimeoutMillis) {
                        flow.first { state ->
                            state.status == TranslationChapterStatus.Translated ||
                                state.status == TranslationChapterStatus.Failed ||
                                state.status == TranslationChapterStatus.Cancelled
                        }
                    }
                    if (terminalState == null) {
                        lane.taskKey?.let(cancelTask)
                        lane.taskKey = null
                        lane.update(gen) {
                            copy(message = messages.chapterTimeout(chapter.title))
                        }
                        break
                    }
                    lane.taskKey = null
                    val pauseQueue = terminalState.failure?.kind in PAUSE_QUEUE_FAILURES
                    if (pauseQueue) {
                        lane.update(gen) {
                            copy(
                                message = terminalState.errorMessage
                                    ?: terminalState.failure?.userMessage,
                            )
                        }
                        break
                    }
                    completed += 1
                    lane.update(gen) {
                        copy(
                            completedChapters = completed,
                            message = terminalState.errorMessage?.let { error ->
                                messages.chapterFailed(chapter.title, error)
                            } ?: message,
                        )
                    }
                }
            } finally {
                lane.taskKey = null
                lane.update(gen) {
                    copy(
                        running = false,
                        currentChapter = "",
                    )
                }
            }
        }
    }

    private fun stopLane(
        lane: QueueLane,
        resetProgress: Boolean,
        message: String?,
        clearLastRequest: Boolean,
    ) {
        lane.generation += 1
        lane.job?.cancel()
        lane.job = null
        lane.taskKey?.let(cancelTask)
        lane.taskKey = null
        if (clearLastRequest) {
            lane.lastRequest = null
        }
        val next = lane.snapshot.copy(
            running = false,
            completedChapters = if (resetProgress) 0 else lane.snapshot.completedChapters,
            totalChapters = if (resetProgress) 0 else lane.snapshot.totalChapters,
            currentChapter = "",
            message = message,
        )
        lane.snapshot = next
        lane.onStateChanged(next)
    }

    private companion object {
        val PAUSE_QUEUE_FAILURES = setOf(
            AiFailureKind.ROUTE_UNAVAILABLE,
            AiFailureKind.AUTHENTICATION,
            AiFailureKind.QUOTA,
            AiFailureKind.CONFIGURATION,
        )
    }
}
