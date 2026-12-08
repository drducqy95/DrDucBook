package io.legado.app.ui.config.tts.replace

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.entities.TtsWordReplace
import io.legado.app.data.repository.TtsWordReplaceRepository
import io.legado.app.help.text.TtsWordProcessor
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.writeToOutputStream
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import splitties.init.appCtx

class TtsWordReplaceViewModel(
    private val repository: TtsWordReplaceRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TtsWordReplaceUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<TtsWordReplaceEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.flowAll().collectLatest { allRules ->
                _uiState.update { current ->
                    val groups = listOf("Tất cả") + allRules.mapNotNull { it.group?.takeIf { g -> g.isNotBlank() } }.distinct()
                    val filtered = applyFilter(allRules, current.searchQuery, current.selectedGroup)
                    current.copy(
                        rules = allRules.toImmutableList(),
                        availableGroups = groups.toImmutableList(),
                        filteredRules = filtered.toImmutableList(),
                    )
                }
            }
        }
    }

    fun onIntent(intent: TtsWordReplaceIntent) {
        when (intent) {
            is TtsWordReplaceIntent.UpdateSearchQuery -> updateSearchQuery(intent.query)
            is TtsWordReplaceIntent.SelectGroup -> selectGroup(intent.group)
            is TtsWordReplaceIntent.ToggleRule -> toggleRule(intent.id, intent.enabled)
            is TtsWordReplaceIntent.OpenAddRuleDialog -> openAddDialog()
            is TtsWordReplaceIntent.OpenEditRuleDialog -> openEditDialog(intent.rule)
            is TtsWordReplaceIntent.DismissRuleDialog -> dismissRuleDialog()
            is TtsWordReplaceIntent.SaveRule -> saveRule(intent.rule)
            is TtsWordReplaceIntent.RequestDeleteRule -> requestDelete(intent.rule)
            is TtsWordReplaceIntent.DismissDeleteConfirm -> dismissDeleteConfirm()
            is TtsWordReplaceIntent.ConfirmDeleteRule -> confirmDelete()
            is TtsWordReplaceIntent.RequestResetToDefault -> _uiState.update { it.copy(showResetConfirmDialog = true) }
            is TtsWordReplaceIntent.DismissResetConfirm -> _uiState.update { it.copy(showResetConfirmDialog = false) }
            is TtsWordReplaceIntent.ConfirmResetToDefault -> resetToDefault()
            is TtsWordReplaceIntent.UpdatePreviewSample -> updatePreviewSample(intent.text)
            is TtsWordReplaceIntent.ImportRulesFromUri -> importRules(intent.uri)
            is TtsWordReplaceIntent.ExportRulesToUri -> exportRules(intent.uri)
        }
    }

    private fun importRules(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val fileName = uri.lastPathSegment
                val stream = appCtx.contentResolver.openInputStream(uri)
                val rules: List<TtsWordReplace> = stream?.use { s ->
                    io.legado.app.help.text.TtsDictionaryParser.parse(s, fileName)
                } ?: emptyList()
                if (rules.isEmpty()) {
                    _effects.tryEmit(TtsWordReplaceEffect.ShowToast("File không chứa quy tắc hợp lệ (hỗ trợ JSON, TXT, MD)!"))
                    return@launch
                }
                val prepared = rules.map { it.copy(id = 0) }
                repository.insert(*prepared.toTypedArray())
                _effects.tryEmit(TtsWordReplaceEffect.ShowToast("Đã nhập thành công ${rules.size} quy tắc từ điển"))
            } catch (e: Throwable) {
                _effects.tryEmit(TtsWordReplaceEffect.ShowToast("Lỗi nhập file: ${e.message}"))
            }
        }
    }

    private fun exportRules(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val allRules = repository.getAll()
                val stream = appCtx.contentResolver.openOutputStream(uri)
                stream?.use { s ->
                    GSON.writeToOutputStream(s, allRules)
                }
                _effects.tryEmit(TtsWordReplaceEffect.ShowToast("Đã xuất ${allRules.size} quy tắc ra file JSON"))
            } catch (e: Throwable) {
                _effects.tryEmit(TtsWordReplaceEffect.ShowToast("Lỗi xuất file: ${e.message}"))
            }
        }
    }

    private fun updateSearchQuery(query: String) {
        _uiState.update { current ->
            val filtered = applyFilter(current.rules, query, current.selectedGroup)
            current.copy(searchQuery = query, filteredRules = filtered.toImmutableList())
        }
    }

    private fun selectGroup(group: String) {
        _uiState.update { current ->
            val filtered = applyFilter(current.rules, current.searchQuery, group)
            current.copy(selectedGroup = group, filteredRules = filtered.toImmutableList())
        }
    }

    private fun toggleRule(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(id, enabled)
        }
    }

    private fun openAddDialog() {
        val blankRule = TtsWordReplace(
            ruleName = "",
            group = if (_uiState.value.selectedGroup != "Tất cả") _uiState.value.selectedGroup else "Tùy chỉnh",
            pattern = "",
            replacement = "",
            isRegex = false,
            isEnabled = true,
            order = (_uiState.value.rules.maxOfOrNull { it.order } ?: 0) + 10,
        )
        val preview = computePreview(blankRule, _uiState.value.previewSampleText)
        _uiState.update {
            it.copy(
                editingRule = blankRule,
                isNewRule = true,
                previewResultText = preview,
            )
        }
    }

    private fun openEditDialog(rule: TtsWordReplace) {
        val preview = computePreview(rule, _uiState.value.previewSampleText)
        _uiState.update {
            it.copy(
                editingRule = rule.copy(),
                isNewRule = false,
                previewResultText = preview,
            )
        }
    }

    private fun dismissRuleDialog() {
        _uiState.update { it.copy(editingRule = null) }
    }

    private fun saveRule(rule: TtsWordReplace) {
        if (rule.pattern.isBlank()) {
            _effects.tryEmit(TtsWordReplaceEffect.ShowToast("Cụm từ gốc không được để trống!"))
            return
        }
        viewModelScope.launch {
            if (_uiState.value.isNewRule || rule.id == 0L) {
                repository.insert(rule)
                _effects.tryEmit(TtsWordReplaceEffect.ShowToast("Đã thêm quy tắc phát âm"))
            } else {
                repository.update(rule)
                _effects.tryEmit(TtsWordReplaceEffect.ShowToast("Đã lưu quy tắc"))
            }
            _uiState.update { it.copy(editingRule = null) }
        }
    }

    private fun requestDelete(rule: TtsWordReplace) {
        _uiState.update { it.copy(deleteConfirmRule = rule) }
    }

    private fun dismissDeleteConfirm() {
        _uiState.update { it.copy(deleteConfirmRule = null) }
    }

    private fun confirmDelete() {
        val rule = _uiState.value.deleteConfirmRule ?: return
        viewModelScope.launch {
            repository.delete(rule)
            _uiState.update { it.copy(deleteConfirmRule = null) }
            _effects.tryEmit(TtsWordReplaceEffect.ShowToast("Đã xóa quy tắc"))
        }
    }

    private fun resetToDefault() {
        viewModelScope.launch {
            repository.resetToDefault()
            _uiState.update { it.copy(showResetConfirmDialog = false) }
            _effects.tryEmit(TtsWordReplaceEffect.ShowToast("Đã khôi phục quy tắc mặc định"))
        }
    }

    private fun updatePreviewSample(sample: String) {
        val currentRule = _uiState.value.editingRule
        val result = if (currentRule != null) {
            computePreview(currentRule, sample)
        } else ""
        _uiState.update {
            it.copy(previewSampleText = sample, previewResultText = result)
        }
    }

    private fun computePreview(rule: TtsWordReplace, sampleText: String): String {
        return TtsWordProcessor.testRule(
            sampleText = sampleText,
            patternStr = rule.pattern,
            replacementStr = rule.replacement,
            isRegex = rule.isRegex,
        )
    }

    private fun applyFilter(
        rules: List<TtsWordReplace>,
        query: String,
        group: String,
    ): List<TtsWordReplace> {
        return rules.filter { rule ->
            val matchesGroup = group == "Tất cả" || rule.group.equals(group, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                rule.ruleName.contains(query, ignoreCase = true) ||
                rule.pattern.contains(query, ignoreCase = true) ||
                rule.replacement.contains(query, ignoreCase = true) ||
                (rule.group?.contains(query, ignoreCase = true) == true)
            matchesGroup && matchesQuery
        }
    }
}
