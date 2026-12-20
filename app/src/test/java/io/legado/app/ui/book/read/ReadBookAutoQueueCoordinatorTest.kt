package io.legado.app.ui.book.read

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.domain.model.AiFailureKind
import io.legado.app.domain.model.AiProviderFailure
import io.legado.app.model.translation.TranslationChapterKey
import io.legado.app.model.translation.TranslationChapterState
import io.legado.app.model.translation.TranslationChapterStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadBookAutoQueueCoordinatorTest {

    private val book = Book(bookUrl = "https://example.com/book", name = "TestBook")
    private val messages = AutoQueueMessages(
        waitingWifi = "waiting_wifi",
        sourceFailed = { title -> "source_failed:$title" },
        chapterTimeout = { title -> "timeout:$title" },
        chapterFailed = { title, err -> "failed:$title:$err" },
    )

    private fun chapter(index: Int) = BookChapter(
        url = "ch-$index",
        title = "Chapter $index",
        bookUrl = book.bookUrl,
        index = index,
    )

    private fun taskState(index: Int, status: TranslationChapterStatus, failure: AiProviderFailure? = null) =
        TranslationChapterState(
            key = TranslationChapterKey(book.bookUrl, index, "ai", "vi"),
            status = status,
            failure = failure,
            errorMessage = failure?.userMessage,
        )

    @Test
    fun waitsForWifiWhenNetworkRequiredAndOffline() = runBlocking {
        var lastSnapshot: AutoQueueSnapshot? = null
        val coordinator = ReadBookAutoQueueCoordinator(
            scope = this,
            getChapter = { _, idx -> chapter(idx) },
            hasCache = { _, _, _, _ -> false },
            ensureSourceCached = { _, _ -> true },
            startTranslationTask = { _, _, _, _ -> null },
            startRewriteTask = { _, _ -> null },
            cancelTask = {},
            isWifiConnected = { false },
            messages = messages,
            onTranslationQueueChanged = { lastSnapshot = it },
            onRewriteQueueChanged = {},
        )

        coordinator.startFollowingTranslations(
            enabled = true,
            book = book,
            currentChapterIndex = 0,
            chapterSize = 5,
            provider = "ai",
            targetLanguage = "vi",
            nextChapterCount = 2,
            wifiOnly = true,
        )
        assertEquals("waiting_wifi", lastSnapshot?.message)
        assertFalse(lastSnapshot?.running ?: true)
    }

    @Test
    fun translatesFollowingChaptersAndSuppressesDuplicateRequest() = runBlocking {
        val startedIndices = mutableListOf<Int>()
        var lastSnapshot: AutoQueueSnapshot? = null
        val finished = CompletableDeferred<AutoQueueSnapshot>()
        val coordinator = ReadBookAutoQueueCoordinator(
            scope = this,
            getChapter = { _, idx -> chapter(idx) },
            hasCache = { _, ch, _, _ -> ch.index == 1 },
            ensureSourceCached = { _, _ -> true },
            startTranslationTask = { _, ch, _, _ ->
                startedIndices += ch.index
                MutableStateFlow(taskState(ch.index, TranslationChapterStatus.Translated))
            },
            startRewriteTask = { _, _ -> null },
            cancelTask = {},
            isWifiConnected = { true },
            messages = messages,
            onTranslationQueueChanged = { snap ->
                lastSnapshot = snap
                if (!snap.running && snap.completedChapters == 2) {
                    finished.complete(snap)
                }
            },
            onRewriteQueueChanged = {},
        )

        coordinator.maybeStartTranslationQueue(
            enabled = true,
            isCurrentTranslating = false,
            hasActiveTaskForCurrentChapter = false,
            book = book,
            currentChapterIndex = 0,
            chapterSize = 5,
            provider = "ai",
            targetLanguage = "vi",
            nextChapterCount = 2,
            requiresNetwork = false,
        )
        val result = withTimeout(5_000L) { finished.await() }
        assertEquals(listOf(2), startedIndices)
        assertEquals(2, result.completedChapters)
        assertFalse(result.running)

        // Same request should be suppressed
        coordinator.maybeStartTranslationQueue(
            enabled = true,
            isCurrentTranslating = false,
            hasActiveTaskForCurrentChapter = false,
            book = book,
            currentChapterIndex = 0,
            chapterSize = 5,
            provider = "ai",
            targetLanguage = "vi",
            nextChapterCount = 2,
            requiresNetwork = false,
        )
        assertEquals(listOf(2), startedIndices)
        assertEquals(2, lastSnapshot?.completedChapters)
    }

    @Test
    fun pausesQueueImmediatelyOnAuthFailure() = runBlocking {
        val startedIndices = mutableListOf<Int>()
        val finished = CompletableDeferred<AutoQueueSnapshot>()
        val coordinator = ReadBookAutoQueueCoordinator(
            scope = this,
            getChapter = { _, idx -> chapter(idx) },
            hasCache = { _, _, _, _ -> false },
            ensureSourceCached = { _, _ -> true },
            startTranslationTask = { _, ch, _, _ ->
                startedIndices += ch.index
                MutableStateFlow(
                    taskState(
                        ch.index,
                        TranslationChapterStatus.Failed,
                        failure = AiProviderFailure(
                            kind = AiFailureKind.AUTHENTICATION,
                            provider = "ai",
                            model = "test-model",
                            attempt = 1,
                            technicalDetail = "Invalid API key",
                        ),
                    )
                )
            },
            startRewriteTask = { _, _ -> null },
            cancelTask = {},
            isWifiConnected = { true },
            messages = messages,
            onTranslationQueueChanged = { snap ->
                if (!snap.running && !snap.message.isNullOrBlank()) {
                    finished.complete(snap)
                }
            },
            onRewriteQueueChanged = {},
        )

        coordinator.startFollowingTranslations(
            enabled = true,
            book = book,
            currentChapterIndex = 0,
            chapterSize = 5,
            provider = "ai",
            targetLanguage = "vi",
            nextChapterCount = 3,
            wifiOnly = false,
        )
        val result = withTimeout(5_000L) { finished.await() }
        assertEquals(listOf(1), startedIndices)
        assertTrue(!result.message.isNullOrBlank())
        assertEquals(0, result.completedChapters)
    }
}
