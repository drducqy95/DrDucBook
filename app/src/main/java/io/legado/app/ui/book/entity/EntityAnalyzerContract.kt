package io.legado.app.ui.book.entity

import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import io.legado.app.domain.model.EntityAnalysisRange
import io.legado.app.domain.model.EntityCategory
import io.legado.app.domain.model.QuickDictionaryType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
data class EntityTranslationSuggestionUi(
    val provider: String,
    val providerLabel: String,
    val text: String,
)

enum class EntityAnalysisEngineMode(val label: String) {
    FAST_MINIRBT_NER("Quét siêu tốc (DrDuc NER)"),
    DEEP_REASONING("Phân tích sâu (Qwen/RWKV)"),
}

@Stable
data class EntityCandidateUi(
    val raw: String,
    val hanViet: String,
    val target: String,
    val type: QuickDictionaryType,
    val occurrences: Int,
    val chapterCount: Int,
    val firstChapterTitle: String,
    val context: String,
    val selected: Boolean = true,
    val category: EntityCategory = EntityCategory.PERSON,
    val origin: String = "unknown",
    val namingStyle: String = "traditional_han",
    val aiSuggestedTarget: String? = null,
    val aiSuggestedType: QuickDictionaryType? = null,
    val aiValid: Boolean? = null,
    val aiDescription: String = "",
    val relationships: ImmutableList<String> = persistentListOf(),
    val suggestions: ImmutableList<EntityTranslationSuggestionUi> = persistentListOf(),
    val isSuggesting: Boolean = false,
)

sealed interface EntityAnalyzerDialog {
    data class Edit(
        val raw: String,
        val hanViet: String,
        val target: String,
        val type: QuickDictionaryType,
        val category: EntityCategory,
    ) : EntityAnalyzerDialog

    data class ConfirmImport(val count: Int) : EntityAnalyzerDialog
}

@Stable
data class EntityAnalyzerUiState(
    val bookName: String = "",
    val analyzing: Boolean = true,
    val importing: Boolean = false,
    val scannedChapters: Int = 0,
    val totalChapters: Int = 0,
    val downloadedChapters: Int = 0,
    val trackedCandidates: Int = 0,
    val currentChapterTitle: String = "",
    val targetChapterCount: Int = 50,
    val candidateCount: Int = 0,
    val selectedCount: Int = 0,
    val searchQuery: String = "",
    val range: EntityAnalysisRange = EntityAnalysisRange.DEFAULT,
    val selectedCategory: EntityCategory? = null,
    val candidates: ImmutableList<EntityCandidateUi> = persistentListOf(),
    @StringRes val errorRes: Int? = null,
    val dialog: EntityAnalyzerDialog? = null,
    val aiEnriching: Boolean = false,
    val aiEnrichProgress: String = "",
    val aiEnrichAvailable: Boolean = false,
    val engineMode: EntityAnalysisEngineMode = EntityAnalysisEngineMode.FAST_MINIRBT_NER,
    val relationshipsCount: Int = 0,
)

sealed interface EntityAnalyzerIntent {
    data object Analyze : EntityAnalyzerIntent
    data object CancelAnalysis : EntityAnalyzerIntent
    data class SetRange(val range: EntityAnalysisRange) : EntityAnalyzerIntent
    data class SetCategoryFilter(val category: EntityCategory?) : EntityAnalyzerIntent
    data class SetEngineMode(val mode: EntityAnalysisEngineMode) : EntityAnalyzerIntent
    data class Search(val query: String) : EntityAnalyzerIntent
    data class ToggleCandidate(val raw: String) : EntityAnalyzerIntent
    data class RemoveCandidate(val raw: String) : EntityAnalyzerIntent
    data class UpdateCandidateTarget(val raw: String, val newTarget: String) : EntityAnalyzerIntent
    data class UpdateCandidateCategory(val raw: String, val category: EntityCategory) : EntityAnalyzerIntent
    data class RequestCandidateSuggestion(val raw: String, val provider: String) : EntityAnalyzerIntent
    data class ApplyCandidateSuggestion(val raw: String, val text: String) : EntityAnalyzerIntent
    data object SelectAll : EntityAnalyzerIntent
    data object SelectVisible : EntityAnalyzerIntent
    data object ClearSelection : EntityAnalyzerIntent
    data class EditCandidate(val raw: String) : EntityAnalyzerIntent
    data class UpdateEditHanViet(val value: String) : EntityAnalyzerIntent
    data class UpdateEditTarget(val value: String) : EntityAnalyzerIntent
    data class UpdateEditType(val value: QuickDictionaryType) : EntityAnalyzerIntent
    data class UpdateEditCategory(val value: EntityCategory) : EntityAnalyzerIntent
    data object SaveEdit : EntityAnalyzerIntent
    data object RequestImport : EntityAnalyzerIntent
    data object ConfirmImport : EntityAnalyzerIntent
    data object DismissDialog : EntityAnalyzerIntent
    data object EnrichWithAi : EntityAnalyzerIntent
    data object CancelAiEnrich : EntityAnalyzerIntent
}

sealed interface EntityAnalyzerEffect {
    data class ShowMessage(
        @StringRes val messageRes: Int,
        val count: Int? = null,
    ) : EntityAnalyzerEffect
}
