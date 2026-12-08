package io.legado.app.ui.config.tts.replace

import androidx.compose.runtime.Stable
import io.legado.app.data.entities.TtsWordReplace
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
data class TtsWordReplaceUiState(
    val searchQuery: String = "",
    val selectedGroup: String = "Tất cả",
    val availableGroups: ImmutableList<String> = persistentListOf(),
    val rules: ImmutableList<TtsWordReplace> = persistentListOf(),
    val filteredRules: ImmutableList<TtsWordReplace> = persistentListOf(),
    val editingRule: TtsWordReplace? = null,
    val isNewRule: Boolean = false,
    val previewSampleText: String = "Dr. John đọc tại https://truyen.xyz với vận tốc 100km...",
    val previewResultText: String = "",
    val showResetConfirmDialog: Boolean = false,
    val deleteConfirmRule: TtsWordReplace? = null,
)

sealed interface TtsWordReplaceIntent {
    data class UpdateSearchQuery(val query: String) : TtsWordReplaceIntent
    data class SelectGroup(val group: String) : TtsWordReplaceIntent
    data class ToggleRule(val id: Long, val enabled: Boolean) : TtsWordReplaceIntent
    data object OpenAddRuleDialog : TtsWordReplaceIntent
    data class OpenEditRuleDialog(val rule: TtsWordReplace) : TtsWordReplaceIntent
    data object DismissRuleDialog : TtsWordReplaceIntent
    data class SaveRule(val rule: TtsWordReplace) : TtsWordReplaceIntent
    data class RequestDeleteRule(val rule: TtsWordReplace) : TtsWordReplaceIntent
    data object DismissDeleteConfirm : TtsWordReplaceIntent
    data object ConfirmDeleteRule : TtsWordReplaceIntent
    data object RequestResetToDefault : TtsWordReplaceIntent
    data object DismissResetConfirm : TtsWordReplaceIntent
    data object ConfirmResetToDefault : TtsWordReplaceIntent
    data class UpdatePreviewSample(val text: String) : TtsWordReplaceIntent
    data class ImportRulesFromUri(val uri: android.net.Uri) : TtsWordReplaceIntent
    data class ExportRulesToUri(val uri: android.net.Uri) : TtsWordReplaceIntent
}

sealed interface TtsWordReplaceEffect {
    data class ShowToast(val message: String) : TtsWordReplaceEffect
}
