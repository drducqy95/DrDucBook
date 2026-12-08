package io.legado.app.ui.book.entity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drducbook.app.R
import io.legado.app.domain.gateway.CachedChapterGateway
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.model.EntityAnalysisCandidate
import io.legado.app.domain.model.EntityAnalysisRange
import io.legado.app.domain.model.EntityCategory
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.usecase.AnalyzeDownloadedEntitiesUseCase
import io.legado.app.domain.usecase.EnrichEntitiesWithAiUseCase
import io.legado.app.domain.usecase.ImportEntityCandidatesUseCase
import io.legado.app.domain.usecase.TranslateChapterUseCase
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EntityAnalyzerViewModel(
    private val bookUrl: String,
    private val analyzeDownloadedEntities: AnalyzeDownloadedEntitiesUseCase,
    private val importEntityCandidates: ImportEntityCandidatesUseCase,
    private val enrichEntitiesWithAi: EnrichEntitiesWithAiUseCase,
    private val translateChapterUseCase: TranslateChapterUseCase,
    private val cachedChapterGateway: CachedChapterGateway,
    private val quickTranslationGateway: QuickTranslationGateway,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EntityAnalyzerUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<EntityAnalyzerEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private var allCandidates: List<EntityCandidateUi> = emptyList()
    private var analysisJob: Job? = null
    private var enrichJob: Job? = null

    init {
        analyze()
    }

    fun onIntent(intent: EntityAnalyzerIntent) {
        when (intent) {
            EntityAnalyzerIntent.Analyze -> analyze()
            EntityAnalyzerIntent.CancelAnalysis -> cancelAnalysis()
            is EntityAnalyzerIntent.SetRange -> {
                _uiState.update { it.copy(range = intent.range) }
                analyze()
            }
            is EntityAnalyzerIntent.SetEngineMode -> {
                _uiState.update { it.copy(engineMode = intent.mode) }
                analyze()
            }
            is EntityAnalyzerIntent.SetCategoryFilter -> {
                _uiState.update { it.copy(selectedCategory = intent.category) }
                publishCandidates()
            }
            EntityAnalyzerIntent.EnrichWithAi -> enrichWithAi()
            EntityAnalyzerIntent.CancelAiEnrich -> cancelAiEnrich()
            is EntityAnalyzerIntent.Search -> {
                _uiState.update { it.copy(searchQuery = intent.query) }
                publishCandidates()
            }
            is EntityAnalyzerIntent.ToggleCandidate -> updateCandidate(intent.raw) {
                copy(selected = !selected)
            }
            is EntityAnalyzerIntent.RemoveCandidate -> removeCandidate(intent.raw)
            is EntityAnalyzerIntent.UpdateCandidateTarget -> updateCandidate(intent.raw) {
                copy(target = intent.newTarget)
            }
            is EntityAnalyzerIntent.UpdateCandidateCategory -> updateCandidate(intent.raw) {
                copy(
                    category = intent.category,
                    type = intent.category.defaultTargetDict,
                )
            }
            is EntityAnalyzerIntent.RequestCandidateSuggestion -> {
                requestCandidateSuggestion(intent.raw, intent.provider)
            }
            is EntityAnalyzerIntent.ApplyCandidateSuggestion -> updateCandidate(intent.raw) {
                copy(target = intent.text)
            }
            EntityAnalyzerIntent.SelectAll -> {
                allCandidates = allCandidates.map { it.copy(selected = true) }
                publishCandidates()
            }
            EntityAnalyzerIntent.SelectVisible -> selectVisible()
            EntityAnalyzerIntent.ClearSelection -> {
                allCandidates = allCandidates.map { it.copy(selected = false) }
                publishCandidates()
            }
            is EntityAnalyzerIntent.EditCandidate -> openEditor(intent.raw)
            is EntityAnalyzerIntent.UpdateEditHanViet -> updateEdit {
                copy(hanViet = intent.value)
            }
            is EntityAnalyzerIntent.UpdateEditTarget -> updateEdit {
                copy(target = intent.value)
            }
            is EntityAnalyzerIntent.UpdateEditType -> updateEdit {
                copy(type = intent.value)
            }
            is EntityAnalyzerIntent.UpdateEditCategory -> updateEdit {
                copy(category = intent.value, type = intent.value.defaultTargetDict)
            }
            EntityAnalyzerIntent.SaveEdit -> saveEdit()
            EntityAnalyzerIntent.RequestImport -> requestImport()
            EntityAnalyzerIntent.ConfirmImport -> confirmImport()
            EntityAnalyzerIntent.DismissDialog -> _uiState.update { it.copy(dialog = null) }
        }
    }

    private fun analyze() {
        analysisJob?.cancel()
        allCandidates = emptyList()
        val currentRange = _uiState.value.range
        _uiState.update {
            EntityAnalyzerUiState(
                bookName = it.bookName,
                analyzing = true,
                range = currentRange,
            )
        }
        analysisJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    analyzeDownloadedEntities(bookUrl, range = currentRange) { progress ->
                        _uiState.update {
                            it.copy(
                                scannedChapters = progress.scannedChapters,
                                totalChapters = progress.totalChapters,
                                downloadedChapters = progress.downloadedChapters,
                                trackedCandidates = progress.trackedCandidates,
                                currentChapterTitle = progress.currentChapterTitle,
                                targetChapterCount = progress.targetChapterCount,
                            )
                        }
                    }
                }
                val relMap = mutableMapOf<String, MutableList<String>>()
                result.relationships.forEach { rel ->
                    val appSuffix = if (rel.appellation.isNotBlank()) " (${rel.appellation})" else ""
                    relMap.getOrPut(rel.source) { mutableListOf() }.add("${rel.relationship}: ${rel.target}$appSuffix")
                    relMap.getOrPut(rel.target) { mutableListOf() }.add("${rel.relationship} của ${rel.source}$appSuffix")
                }
                allCandidates = result.candidates.map { candidate ->
                    val ui = candidate.toUi()
                    val rels = relMap[candidate.raw]?.distinct()?.toImmutableList() ?: persistentListOf()
                    ui.copy(relationships = rels)
                }
                _uiState.update {
                    it.copy(
                        bookName = result.bookName,
                        analyzing = false,
                        totalChapters = result.totalChapters,
                        scannedChapters = result.downloadedChapters.coerceAtMost(result.totalChapters),
                        downloadedChapters = result.downloadedChapters,
                        trackedCandidates = result.candidates.size,
                        relationshipsCount = result.relationships.size,
                        aiEnrichAvailable = result.candidates.isNotEmpty(),
                        errorRes = if (result.downloadedChapters == 0) {
                            R.string.entity_analyzer_no_downloaded_chapters
                        } else {
                            null
                        },
                    )
                }
                publishCandidates()
            } catch (_: CancellationException) {
                _uiState.update { it.copy(analyzing = false) }
            } catch (e: Throwable) {
                android.util.Log.e("EntityAnalyzerVM", "Analyze failed for $bookUrl", e)
                runCatching { io.legado.app.constant.AppLog.put("EntityAnalyzerVM: Analyze failed for $bookUrl", e) }
                _uiState.update {
                    it.copy(
                        analyzing = false,
                        errorRes = R.string.entity_analyzer_failed,
                    )
                }
            }
        }
    }

    private fun cancelAnalysis() {
        analysisJob?.cancel()
        analysisJob = null
        _uiState.update { it.copy(analyzing = false) }
    }

    private fun enrichWithAi() {
        if (_uiState.value.aiEnriching) return
        val candidates = allCandidates.filter { it.aiValid == null }
        if (candidates.isEmpty()) return

        enrichJob?.cancel()
        _uiState.update { it.copy(aiEnriching = true, aiEnrichProgress = "0/${candidates.size}") }

        enrichJob = viewModelScope.launch {
            try {
                val batches = candidates.chunked(AI_ENRICH_BATCH_SIZE)
                var processed = 0

                batches.forEach { batch ->
                    ensureActive()
                    val inputs = batch.map { c ->
                        EnrichEntitiesWithAiUseCase.EnrichmentInput(
                            raw = c.raw,
                            hanViet = c.hanViet,
                            currentTarget = c.target,
                            currentType = c.type.name,
                            occurrences = c.occurrences,
                            context = c.context,
                        )
                    }
                    val results = withContext(Dispatchers.IO) {
                        enrichEntitiesWithAi(
                            bookName = _uiState.value.bookName,
                            candidates = inputs,
                        )
                    }
                    val resultMap = results.associateBy { it.raw }
                    allCandidates = allCandidates.map { c ->
                        val result = resultMap[c.raw]
                        if (result != null) {
                            c.copy(
                                aiSuggestedTarget = result.suggestedTarget,
                                aiSuggestedType = result.suggestedType,
                                aiValid = result.isValid,
                                aiDescription = result.description,
                                target = if (result.isValid) result.suggestedTarget else c.target,
                                type = if (result.isValid) result.suggestedType else c.type,
                                selected = if (!result.isValid) false else c.selected,
                            )
                        } else {
                            c
                        }
                    }
                    processed += batch.size
                    _uiState.update { it.copy(aiEnrichProgress = "$processed/${candidates.size}") }
                    publishCandidates()
                }

                _uiState.update { it.copy(aiEnriching = false) }
                _effects.tryEmit(
                    EntityAnalyzerEffect.ShowMessage(R.string.entity_analyzer_ai_enrich_done)
                )
            } catch (_: CancellationException) {
                _uiState.update { it.copy(aiEnriching = false) }
            } catch (_: Throwable) {
                _uiState.update { it.copy(aiEnriching = false) }
                _effects.tryEmit(
                    EntityAnalyzerEffect.ShowMessage(R.string.entity_analyzer_ai_enrich_failed)
                )
            }
        }
    }

    private fun cancelAiEnrich() {
        enrichJob?.cancel()
        enrichJob = null
        _uiState.update { it.copy(aiEnriching = false) }
    }

    private fun selectVisible() {
        val visible = _uiState.value.candidates.mapTo(hashSetOf()) { it.raw }
        allCandidates = allCandidates.map { candidate ->
            if (candidate.raw in visible) candidate.copy(selected = true) else candidate
        }
        publishCandidates()
    }

    private fun removeCandidate(raw: String) {
        allCandidates = allCandidates.filterNot { it.raw == raw }
        publishCandidates()
    }

    private fun openEditor(raw: String) {
        val candidate = allCandidates.firstOrNull { it.raw == raw } ?: return
        _uiState.update {
            it.copy(
                dialog = EntityAnalyzerDialog.Edit(
                    raw = candidate.raw,
                    hanViet = candidate.hanViet,
                    target = candidate.target,
                    type = candidate.type,
                    category = candidate.category,
                )
            )
        }
    }

    private inline fun updateEdit(
        transform: EntityAnalyzerDialog.Edit.() -> EntityAnalyzerDialog.Edit,
    ) {
        _uiState.update { state ->
            val editor = state.dialog as? EntityAnalyzerDialog.Edit
            state.copy(dialog = editor?.transform() ?: state.dialog)
        }
    }

    private fun saveEdit() {
        val editor = _uiState.value.dialog as? EntityAnalyzerDialog.Edit ?: return
        updateCandidate(editor.raw) {
            copy(
                hanViet = editor.hanViet.trim(),
                target = editor.target.trim(),
                type = editor.type,
                category = editor.category,
            )
        }
        _uiState.update { it.copy(dialog = null) }
    }

    private fun requestImport() {
        val count = allCandidates.count { it.selected }
        if (count <= 0 || _uiState.value.importing) return
        _uiState.update { it.copy(dialog = EntityAnalyzerDialog.ConfirmImport(count)) }
    }

    private fun confirmImport() {
        if (_uiState.value.importing) return
        val selected = allCandidates.filter { it.selected }
        if (selected.isEmpty()) {
            _uiState.update { it.copy(dialog = null) }
            return
        }
        val entities = selected.map { it.toDomain() }
        _uiState.update { it.copy(importing = true, dialog = null) }
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    importEntityCandidates(bookUrl, entities)
                }
            }
            result.onSuccess { imported ->
                val importedSources = selected.mapTo(hashSetOf()) { it.raw }
                allCandidates = allCandidates.filterNot { it.raw in importedSources }
                _uiState.update { it.copy(importing = false) }
                publishCandidates()
                _effects.tryEmit(
                    EntityAnalyzerEffect.ShowMessage(
                        messageRes = R.string.entity_analyzer_imported,
                        count = imported,
                    )
                )
            }.onFailure {
                _uiState.update { it.copy(importing = false) }
                _effects.tryEmit(
                    EntityAnalyzerEffect.ShowMessage(R.string.entity_analyzer_import_failed)
                )
            }
        }
    }

    private inline fun updateCandidate(
        raw: String,
        transform: EntityCandidateUi.() -> EntityCandidateUi,
    ) {
        allCandidates = allCandidates.map { candidate ->
            if (candidate.raw == raw) candidate.transform() else candidate
        }
        publishCandidates()
    }

    private fun publishCandidates() {
        val query = _uiState.value.searchQuery.trim()
        val filterCategory = _uiState.value.selectedCategory
        val visible = allCandidates.asSequence()
            .filter { candidate ->
                filterCategory == null || candidate.category == filterCategory
            }
            .filter { candidate ->
                query.isEmpty() ||
                    candidate.raw.contains(query, ignoreCase = true) ||
                    candidate.hanViet.contains(query, ignoreCase = true) ||
                    candidate.target.contains(query, ignoreCase = true) ||
                    candidate.category.label.contains(query, ignoreCase = true) ||
                    candidate.firstChapterTitle.contains(query, ignoreCase = true)
            }
            .toList()
            .toImmutableList()
        _uiState.update {
            it.copy(
                candidates = visible,
                candidateCount = allCandidates.size,
                selectedCount = allCandidates.count(EntityCandidateUi::selected),
            )
        }
    }

    private fun requestCandidateSuggestion(raw: String, provider: String) {
        if (provider !in TranslationConstants.providerValues) return
        val candidate = allCandidates.firstOrNull { it.raw == raw } ?: return
        updateCandidate(raw) { copy(isSuggesting = true) }

        viewModelScope.launch {
            try {
                if (provider == TranslationConstants.PROVIDER_HAN_VIET) {
                    val hanViet = withContext(Dispatchers.IO) {
                        runCatching { quickTranslationGateway.hanViet(raw) }.getOrNull()?.trim().orEmpty()
                    }
                    val formatted = if (candidate.type == QuickDictionaryType.NAME) {
                        hanViet.toVietnameseNameCase()
                    } else {
                        hanViet.replaceFirstChar { it.lowercase() }
                    }
                    applySuggestionResult(raw, provider, "Hán Việt", formatted)
                    return@launch
                }

                val book = withContext(Dispatchers.IO) {
                    cachedChapterGateway.getBook(bookUrl)
                }

                val result = withContext(Dispatchers.IO) {
                    translateChapterUseCase.executeSuggestion(
                        text = raw,
                        provider = provider,
                        book = book,
                        previousContext = candidate.context,
                    )
                }

                result.onSuccess { translated ->
                    val cleaned = translated.trim()
                    val formatted = if (candidate.type == QuickDictionaryType.NAME) {
                        cleaned.toVietnameseNameCase()
                    } else {
                        cleaned
                    }
                    applySuggestionResult(raw, provider, providerLabel(provider), formatted)
                }.onFailure {
                    updateCandidate(raw) { copy(isSuggesting = false) }
                    _effects.tryEmit(
                        EntityAnalyzerEffect.ShowMessage(
                            R.string.quick_dictionary_suggestion_failed
                        )
                    )
                }
            } catch (_: CancellationException) {
                updateCandidate(raw) { copy(isSuggesting = false) }
            } catch (_: Throwable) {
                updateCandidate(raw) { copy(isSuggesting = false) }
                _effects.tryEmit(
                    EntityAnalyzerEffect.ShowMessage(
                        R.string.quick_dictionary_suggestion_failed
                    )
                )
            }
        }
    }

    private fun applySuggestionResult(
        raw: String,
        provider: String,
        providerLabel: String,
        translatedText: String,
    ) {
        updateCandidate(raw) {
            val suggestion = EntityTranslationSuggestionUi(
                provider = provider,
                providerLabel = providerLabel,
                text = translatedText,
            )
            val updated = (suggestions.filterNot { it.provider == provider } + suggestion).toImmutableList()
            copy(
                target = translatedText,
                suggestions = updated,
                isSuggesting = false,
            )
        }
    }

    private fun providerLabel(provider: String): String =
        if (provider == TranslationConstants.PROVIDER_HAN_VIET) "Hán Việt"
        else TranslationConstants.providerValues.zip(TranslationConstants.providerDisplayNames)
            .firstOrNull { it.first == provider }?.second ?: provider

    private fun String.toVietnameseNameCase(): String =
        split(Regex("\\s+"))
            .filter(String::isNotBlank)
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { it.titlecase() }
            }

    private fun EntityAnalysisCandidate.toUi(): EntityCandidateUi {
        val initialSuggestions = buildList {
            if (hanViet.isNotBlank()) {
                add(
                    EntityTranslationSuggestionUi(
                        provider = TranslationConstants.PROVIDER_HAN_VIET,
                        providerLabel = "Hán Việt",
                        text = if (type == QuickDictionaryType.NAME) hanViet.toVietnameseNameCase() else hanViet,
                    )
                )
            }
            if (origin != "unknown" && origin != "han" && target.isNotBlank()) {
                val originTag = when (origin) {
                    "japanese" -> "Nhật"
                    "korean" -> "Hàn"
                    "western" -> "Tây"
                    else -> origin
                }
                add(
                    EntityTranslationSuggestionUi(
                        provider = "reconstructed_$origin",
                        providerLabel = "Tái tạo ($originTag)",
                        text = target,
                    )
                )
            }
        }.toImmutableList()

        return EntityCandidateUi(
            raw = raw,
            hanViet = hanViet,
            target = target,
            type = type,
            occurrences = occurrences,
            chapterCount = chapterCount,
            firstChapterTitle = firstChapterTitle,
            context = context,
            category = category,
            origin = origin,
            namingStyle = namingStyle,
            suggestions = initialSuggestions,
        )
    }

    private fun EntityCandidateUi.toDomain() = EntityAnalysisCandidate(
        raw = raw,
        hanViet = hanViet,
        target = target,
        type = type,
        occurrences = occurrences,
        chapterCount = chapterCount,
        firstChapterTitle = firstChapterTitle,
        context = context,
        category = category,
        origin = origin,
        namingStyle = namingStyle,
    )

    private companion object {
        const val AI_ENRICH_BATCH_SIZE = 50
    }
}
