package io.legado.app.ui.book.source.hub

import android.app.Application
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drducbook.app.R
import io.legado.app.constant.AppLog
import io.legado.app.data.appDb
import io.legado.app.data.dao.BookSourceDao
import io.legado.app.data.repository.online_source.OnlineBookSourceRepository
import io.legado.app.domain.model.OnlineBookSourceItem
import io.legado.app.domain.model.OnlineSourceCollectionItem
import io.legado.app.domain.usecase.TranslateDynamicUiTextUseCase
import io.legado.app.domain.usecase.containsCjk
import io.legado.app.ui.config.translation.TranslationConfig
import io.legado.app.utils.NetworkUtils
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import io.legado.app.data.entities.BookSource
import io.legado.app.domain.gateway.BookSourceHealthProbeGateway
import io.legado.app.domain.gateway.VbookSourceHealthProbeGateway
import io.legado.app.domain.model.BookSourceHealthStatus
import io.legado.app.domain.model.VbookImportPreview
import io.legado.app.domain.model.VbookImportPreviewItem
import io.legado.app.domain.sourcehealth.SourceCheckClassifier
import io.legado.app.domain.sourcehealth.SourceCheckProfile
import io.legado.app.domain.usecase.ImportVbookRegistryUseCase
import kotlinx.coroutines.launch

private const val DEFAULT_VBOOK_STORE_URL = "https://www.vbookext.me/api/plugin.json"

class BookSourceHubViewModel(
    private val application: Application,
    private val repository: OnlineBookSourceRepository,
    private val translateDynamicUiTextUseCase: TranslateDynamicUiTextUseCase,
    private val importVbookRegistryUseCase: ImportVbookRegistryUseCase,
    private val bookSourceHealthProbeGateway: BookSourceHealthProbeGateway,
    private val vbookSourceHealthProbeGateway: VbookSourceHealthProbeGateway,
    private val bookSourceDao: BookSourceDao = appDb.bookSourceDao,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookSourceHubUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<BookSourceHubEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private var searchJob: Job? = null
    private var translateYckceoJob: Job? = null
    private var translateBundlesJob: Job? = null

    private var rawYckceoSources: List<OnlineBookSourceItem> = emptyList()
    private var rawMiaoGongZiBundles: List<OnlineSourceCollectionItem> = emptyList()
    private var vbookPreviewCache: VbookImportPreview? = null

    init {
        loadInitialData()
        observeInstalledSources()
        observeTranslationSetting()
    }

    private fun observeInstalledSources() {
        viewModelScope.launch(Dispatchers.IO) {
            bookSourceDao.flowAll().collect { sources ->
                val urls = sources.mapNotNull {
                    it.bookSourceUrl.takeIf(String::isNotBlank)?.let(::normalizeSourceUrl)
                }.toSet()
                val names = sources.mapNotNull {
                    it.bookSourceName.takeIf(String::isNotBlank)?.trim()?.lowercase()
                }.toSet()
                _uiState.update {
                    it.copy(
                        installedUrls = urls.toImmutableSet(),
                        installedNames = names.toImmutableSet(),
                    )
                }
            }
        }
    }

    private fun normalizeSourceUrl(url: String): String =
        (NetworkUtils.getBaseUrl(url) ?: url).trimEnd('/').lowercase()

    private fun observeTranslationSetting() {
        viewModelScope.launch {
            snapshotFlow { TranslationConfig.dynamicUiTranslationEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) {
                        if (rawYckceoSources.isNotEmpty()) {
                            translateYckceoSources(rawYckceoSources)
                        }
                        if (rawMiaoGongZiBundles.isNotEmpty()) {
                            translateMiaoGongZiBundles(rawMiaoGongZiBundles)
                        }
                    } else {
                        translateYckceoJob?.cancel()
                        translateBundlesJob?.cancel()
                        _uiState.update {
                            it.copy(
                                yckceoSources = rawYckceoSources.toImmutableList(),
                                miaogongziBundles = rawMiaoGongZiBundles.toImmutableList(),
                            )
                        }
                    }
                }
        }
    }

    fun onIntent(intent: BookSourceHubIntent) {
        when (intent) {
            is BookSourceHubIntent.SwitchTab -> {
                _uiState.update { it.copy(currentTab = intent.tab) }
                if (intent.tab == BookSourceHubTab.YCKCEO && _uiState.value.yckceoSources.isEmpty()) {
                    searchYckceo()
                } else if (intent.tab == BookSourceHubTab.MIAOGONGZI && _uiState.value.miaogongziBundles.isEmpty()) {
                    loadMiaoGongZi()
                } else if (intent.tab == BookSourceHubTab.VBOOK) {
                    if (vbookPreviewCache == null) {
                        loadVbookStore()
                    } else {
                        filterVbookSources(_uiState.value.searchQuery)
                    }
                }
            }
            is BookSourceHubIntent.ChangeSearchQuery -> {
                _uiState.update { it.copy(searchQuery = intent.query) }
                searchJob?.cancel()
                searchJob = viewModelScope.launch(Dispatchers.IO) {
                    if (_uiState.value.currentTab == BookSourceHubTab.VBOOK) {
                        filterVbookSources(intent.query)
                    } else {
                        delay(500)
                        searchYckceo()
                    }
                }
            }
            is BookSourceHubIntent.ChangeCategory -> {
                _uiState.update { it.copy(selectedCategory = intent.category) }
                searchYckceo()
            }
            BookSourceHubIntent.Search -> {
                searchJob?.cancel()
                if (_uiState.value.currentTab == BookSourceHubTab.VBOOK) {
                    filterVbookSources(_uiState.value.searchQuery)
                } else {
                    searchYckceo()
                }
            }
            BookSourceHubIntent.LoadInitialData -> loadInitialData()
            is BookSourceHubIntent.ImportYckceoSource -> importYckceo(intent.item)
            is BookSourceHubIntent.ImportBundle -> importBundle(intent.item)
            is BookSourceHubIntent.ImportVbookSource -> importVbook(intent.item)
            is BookSourceHubIntent.ToggleSelectSource -> toggleSelectSource(intent.id)
            BookSourceHubIntent.SelectAllSources -> selectAllSources()
            BookSourceHubIntent.ClearSourceSelection -> clearSourceSelection()
            BookSourceHubIntent.ImportSelectedSources -> importSelectedSources()
            BookSourceHubIntent.ToggleFilterUninstalled -> {
                _uiState.update { it.copy(showOnlyUninstalled = !it.showOnlyUninstalled) }
            }
        }
    }

    private fun toggleSelectSource(id: String) {
        _uiState.update { state ->
            val selected = state.selectedSourceIds.toMutableSet()
            if (!selected.add(id)) selected.remove(id)
            state.copy(selectedSourceIds = selected.toImmutableSet())
        }
    }

    private fun selectAllSources() {
        val allIds = _uiState.value.yckceoSources.map { it.id }.toSet()
        _uiState.update { it.copy(selectedSourceIds = allIds.toImmutableSet()) }
    }

    private fun clearSourceSelection() {
        _uiState.update { it.copy(selectedSourceIds = persistentSetOf()) }
    }

    private fun loadInitialData() {
        searchYckceo()
        loadMiaoGongZi()
        loadVbookStore()
    }

    private fun searchYckceo() {
        searchJob?.cancel()
        val query = _uiState.value.searchQuery
        val category = _uiState.value.selectedCategory
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val results = repository.searchYckceo(query = query, page = 1, category = category)
                rawYckceoSources = results
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        yckceoSources = results.toImmutableList(),
                    )
                }
                if (TranslationConfig.dynamicUiTranslationEnabled) {
                    translateYckceoSources(results)
                }
            } catch (e: Exception) {
                AppLog.put("searchYckceo error", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.localizedMessage,
                    )
                }
            }
        }
    }

    private fun translateYckceoSources(items: List<OnlineBookSourceItem>) {
        if (!TranslationConfig.dynamicUiTranslationEnabled || items.isEmpty()) return
        translateYckceoJob?.cancel()
        translateYckceoJob = viewModelScope.launch(Dispatchers.IO) {
            val names = items.map(OnlineBookSourceItem::name)
            val translatedNames = translateDynamicUiTextUseCase.executeLines(
                scopeKey = "hub:yckceo:names",
                originalLines = names,
                contextText = names.joinToString("\n"),
            ).getOrElse { names }

            val distinctAuthors = items.mapNotNull(OnlineBookSourceItem::author)
                .filter { it.containsCjk() }
                .distinct()
            val authorTranslations = distinctAuthors.associateWith { author ->
                translateDynamicUiTextUseCase.executeAuthorName(
                    scopeKey = "hub:author",
                    originalText = author,
                ).getOrElse { author }
            }

            val distinctTimes = items.mapNotNull(OnlineBookSourceItem::updateTime)
                .filter { it.containsCjk() }
                .distinct()
            val timeTranslations = distinctTimes.associateWith { time ->
                translateDynamicUiTextUseCase.execute(
                    scopeKey = "hub:time",
                    originalText = time,
                ).getOrElse { time }
            }

            val translatedItems = items.mapIndexed { index, item ->
                item.copy(
                    name = translatedNames.getOrElse(index) { item.name },
                    author = item.author?.let { authorTranslations[it] ?: it },
                    updateTime = item.updateTime?.let { timeTranslations[it] ?: it },
                )
            }

            _uiState.update { current ->
                if (current.yckceoSources.map(OnlineBookSourceItem::id) == items.map(OnlineBookSourceItem::id)) {
                    current.copy(yckceoSources = translatedItems.toImmutableList())
                } else {
                    current
                }
            }
        }
    }

    private fun loadMiaoGongZi() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bundles = repository.getMiaoGongZiBundles()
                rawMiaoGongZiBundles = bundles
                _uiState.update {
                    it.copy(miaogongziBundles = bundles.toImmutableList())
                }
                if (TranslationConfig.dynamicUiTranslationEnabled) {
                    translateMiaoGongZiBundles(bundles)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun translateMiaoGongZiBundles(bundles: List<OnlineSourceCollectionItem>) {
        if (!TranslationConfig.dynamicUiTranslationEnabled || bundles.isEmpty()) return
        translateBundlesJob?.cancel()
        translateBundlesJob = viewModelScope.launch(Dispatchers.IO) {
            val titles = bundles.map(OnlineSourceCollectionItem::title)
            val translatedTitles = translateDynamicUiTextUseCase.executeLines(
                scopeKey = "hub:miaogongzi:titles",
                originalLines = titles,
                contextText = titles.joinToString("\n"),
            ).getOrElse { titles }

            val descriptions = bundles.map(OnlineSourceCollectionItem::description)
            val translatedDescriptions = translateDynamicUiTextUseCase.executeLines(
                scopeKey = "hub:miaogongzi:descs",
                originalLines = descriptions,
                contextText = descriptions.joinToString("\n"),
            ).getOrElse { descriptions }

            val distinctAuthors = bundles.map(OnlineSourceCollectionItem::author)
                .filter { it.containsCjk() }
                .distinct()
            val authorTranslations = distinctAuthors.associateWith { author ->
                translateDynamicUiTextUseCase.executeAuthorName(
                    scopeKey = "hub:author",
                    originalText = author,
                ).getOrElse { author }
            }

            val translatedBundles = bundles.mapIndexed { index, bundle ->
                bundle.copy(
                    title = translatedTitles.getOrElse(index) { bundle.title },
                    description = translatedDescriptions.getOrElse(index) { bundle.description },
                    author = authorTranslations[bundle.author] ?: bundle.author,
                )
            }

            _uiState.update { current ->
                if (current.miaogongziBundles.map(OnlineSourceCollectionItem::downloadUrl) == bundles.map(OnlineSourceCollectionItem::downloadUrl)) {
                    current.copy(miaogongziBundles = translatedBundles.toImmutableList())
                } else {
                    current
                }
            }
        }
    }

    private fun checkHealthAndNotify(source: BookSource) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val probeResult = if (source.bookSourceUrl.startsWith("vbook://")) {
                    vbookSourceHealthProbeGateway.probe(source, SourceCheckProfile.QUICK)
                } else {
                    bookSourceHealthProbeGateway.probe(source, SourceCheckProfile.QUICK)
                }
                val latency = probeResult.stages.fold(0L) { acc, stage -> acc + (stage.latencyMs ?: 0L) }.coerceAtLeast(10L)
                val statusEvidence = SourceCheckClassifier.classify(
                    stages = probeResult.stages,
                    startedAt = 0L,
                    finishedAt = latency,
                )
                val isHealthy = statusEvidence.status == BookSourceHealthStatus.HEALTHY ||
                    statusEvidence.status == BookSourceHealthStatus.DEGRADED
                val statusLabel = if (isHealthy) {
                    "Khỏe mạnh"
                } else {
                    "Kém (${statusEvidence.failureStep ?: "Lỗi"})"
                }
                val msg = application.getString(
                    R.string.source_hub_health_report,
                    source.bookSourceName,
                    statusLabel,
                    latency,
                )
                _effects.tryEmit(BookSourceHubEffect.ShowToast(msg))
            } catch (e: Exception) {
                AppLog.put("Health check error: ${e.message}", e)
                _effects.tryEmit(
                    BookSourceHubEffect.ShowToast(
                        application.getString(R.string.source_hub_imported_success, 1)
                    )
                )
            }
        }
    }

    private fun filterVbookSources(query: String) {
        val allItems = vbookPreviewCache?.items ?: return
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            val q = query.trim().lowercase()
            allItems.filter { item ->
                item.name.lowercase().contains(q) ||
                    item.author.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.pluginId.lowercase().contains(q)
            }
        }
        _uiState.update {
            it.copy(vbookSources = filtered.toImmutableList())
        }
    }

    private fun loadVbookStore() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val preview = importVbookRegistryUseCase.preview(DEFAULT_VBOOK_STORE_URL)
                vbookPreviewCache = preview
                val query = _uiState.value.searchQuery
                val items = if (query.isBlank()) {
                    preview.items
                } else {
                    val q = query.trim().lowercase()
                    preview.items.filter { item ->
                        item.name.lowercase().contains(q) ||
                            item.author.lowercase().contains(q) ||
                            item.description.lowercase().contains(q) ||
                            item.pluginId.lowercase().contains(q)
                    }
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        vbookSources = items.toImmutableList(),
                    )
                }
            } catch (e: Exception) {
                AppLog.put("Failed to load Vbook store: ${e.message}", e)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun importVbook(item: VbookImportPreviewItem) {
        val id = item.pluginId
        viewModelScope.launch(Dispatchers.IO) {
            val preview = vbookPreviewCache ?: run {
                runCatching { importVbookRegistryUseCase.preview(DEFAULT_VBOOK_STORE_URL) }.getOrNull()
            } ?: return@launch
            vbookPreviewCache = preview

            _uiState.update { it.copy(importingIds = (it.importingIds + id).toImmutableList()) }
            try {
                val report = importVbookRegistryUseCase.install(
                    preview = preview,
                    selectedPluginIds = setOf(item.pluginId),
                    allowDowngrade = true,
                )
                val success = report.results.firstOrNull { it.pluginId == item.pluginId }?.installed == true
                if (success) {
                    val installedSource = bookSourceDao.getBookSource("vbook://${item.pluginId}")
                    if (installedSource != null) {
                        checkHealthAndNotify(installedSource)
                    } else {
                        _effects.tryEmit(
                            BookSourceHubEffect.ShowToast(
                                application.getString(R.string.source_hub_imported_success, 1)
                            )
                        )
                    }
                } else {
                    _effects.tryEmit(
                        BookSourceHubEffect.ShowToast(
                            application.getString(
                                R.string.source_hub_import_failed,
                                report.results.firstOrNull()?.message ?: "Lỗi cài đặt"
                            )
                        )
                    )
                }
            } catch (e: Exception) {
                _effects.tryEmit(
                    BookSourceHubEffect.ShowToast(
                        application.getString(R.string.source_hub_import_failed, e.localizedMessage ?: "Lỗi")
                    )
                )
            } finally {
                _uiState.update { it.copy(importingIds = (it.importingIds - id).toImmutableList()) }
            }
        }
    }

    private fun importYckceo(item: OnlineBookSourceItem) {
        val id = item.id
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(importingIds = (it.importingIds + id).toImmutableList()) }
            try {
                val count = repository.importFromUrl(item.downloadUrl)
                val imported = bookSourceDao.getBookSource(item.id)
                    ?: bookSourceDao.all.firstOrNull { it.bookSourceName.equals(item.name, ignoreCase = true) }
                if (imported != null) {
                    checkHealthAndNotify(imported)
                } else {
                    _effects.tryEmit(
                        BookSourceHubEffect.ShowToast(
                            application.getString(R.string.source_hub_imported_success, count)
                        )
                    )
                }
            } catch (e: Exception) {
                _effects.tryEmit(
                    BookSourceHubEffect.ShowToast(
                        application.getString(R.string.source_hub_import_failed, e.localizedMessage ?: "Lỗi")
                    )
                )
            } finally {
                _uiState.update { it.copy(importingIds = (it.importingIds - id).toImmutableList()) }
            }
        }
    }

    private fun importBundle(item: OnlineSourceCollectionItem) {
        val id = item.downloadUrl
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(importingIds = (it.importingIds + id).toImmutableList()) }
            try {
                val count = repository.importFromUrl(item.downloadUrl)
                _effects.tryEmit(
                    BookSourceHubEffect.ShowToast(
                        application.getString(R.string.source_hub_imported_success, count)
                    )
                )
            } catch (e: Exception) {
                _effects.tryEmit(
                    BookSourceHubEffect.ShowToast(
                        application.getString(R.string.source_hub_import_failed, e.localizedMessage ?: "Lỗi")
                    )
                )
            } finally {
                _uiState.update { it.copy(importingIds = (it.importingIds - id).toImmutableList()) }
            }
        }
    }

    private fun importSelectedSources() {
        val selectedIds = _uiState.value.selectedSourceIds
        if (selectedIds.isEmpty() || _uiState.value.isBatchImporting) return
        val itemsToImport = _uiState.value.yckceoSources.filter { it.id in selectedIds }
        if (itemsToImport.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isBatchImporting = true,
                    batchProgress = 0 to itemsToImport.size,
                )
            }
            var totalImportedCount = 0
            var successSourceCount = 0
            var failedSourceCount = 0

            itemsToImport.forEachIndexed { index, item ->
                _uiState.update { it.copy(batchProgress = (index + 1) to itemsToImport.size) }
                try {
                    val count = repository.importFromUrl(item.downloadUrl)
                    if (count > 0) {
                        totalImportedCount += count
                        successSourceCount++
                    } else {
                        failedSourceCount++
                    }
                } catch (e: Exception) {
                    AppLog.put("Batch import error for ${item.name}", e)
                    failedSourceCount++
                }
            }

            _uiState.update {
                it.copy(
                    isBatchImporting = false,
                    batchProgress = null,
                    selectedSourceIds = persistentSetOf(),
                )
            }
            _effects.tryEmit(
                BookSourceHubEffect.ShowToast(
                    application.getString(R.string.source_hub_imported_success, totalImportedCount)
                )
            )
        }
    }
}
