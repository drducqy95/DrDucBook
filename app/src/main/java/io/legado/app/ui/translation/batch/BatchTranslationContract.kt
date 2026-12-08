package io.legado.app.ui.translation.batch

import androidx.compose.runtime.Stable
import io.legado.app.data.entities.Book
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.model.translation.BatchTranslationState
import io.legado.app.model.translation.BatchTranslationStatus
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
data class BatchTranslationBookUi(
    val bookUrl: String,
    val name: String,
    val author: String,
    val totalChapters: Int,
    val displayName: String = name,
)

@Stable
data class BatchTranslationUiState(
    val books: ImmutableList<BatchTranslationBookUi> = persistentListOf(),
    val selectedBookUrl: String = "",
    val selectedProvider: String = TranslationConstants.PROVIDER_QUICK_TRANSLATOR,
    val targetLanguage: String = TranslationConstants.TARGET_VIETNAMESE,
    val allChapters: Boolean = true,
    val startChapterIndex: Int = 0,
    val endChapterIndex: Int = 0,
    val totalChaptersInBook: Int = 0,
    val coordinatorState: BatchTranslationState = BatchTranslationState(),
    val isExporting: Boolean = false,
    val exportFormat: String = "epub3",
    val exportFormats: ImmutableList<String> = persistentListOf("epub3", "epub2", "txt", "pdf", "html", "cbz"),
)

sealed interface BatchTranslationIntent {
    data class SelectBook(val bookUrl: String) : BatchTranslationIntent
    data class SelectProvider(val provider: String) : BatchTranslationIntent
    data class ToggleAllChapters(val all: Boolean) : BatchTranslationIntent
    data class ChangeStartIndex(val index: Int) : BatchTranslationIntent
    data class ChangeEndIndex(val index: Int) : BatchTranslationIntent
    data object Start : BatchTranslationIntent
    data object Pause : BatchTranslationIntent
    data object Resume : BatchTranslationIntent
    data object Cancel : BatchTranslationIntent
    data class SelectExportFormat(val format: String) : BatchTranslationIntent
    data object ExportEbook : BatchTranslationIntent
}

sealed interface BatchTranslationEffect {
    data class ShowToast(val message: String) : BatchTranslationEffect
}
