package io.legado.app.ui.book.read

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import android.util.Base64
import androidx.core.graphics.toColorInt
import androidx.lifecycle.viewModelScope
import com.drducbook.app.BuildConfig
import com.drducbook.app.R
import io.legado.app.base.BaseViewModel
import io.legado.app.constant.AppConst
import io.legado.app.constant.AppLog
import io.legado.app.constant.AppPattern
import io.legado.app.constant.BookType
import io.legado.app.constant.EventBus
import io.legado.app.constant.PreferKey
import io.legado.app.constant.ReadMenuBlurMode
import io.legado.app.constant.Status
import io.legado.app.data.appDb
import io.legado.app.data.entities.AiPromptPreset
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookContentProcess
import io.legado.app.data.entities.BookProgress
import io.legado.app.data.entities.Bookmark
import io.legado.app.data.entities.HighlightRule
import io.legado.app.data.entities.HttpTTS
import io.legado.app.data.entities.TranslationRevisionStatus
import io.legado.app.data.local.preferences.LocalPreferencesKeys
import io.legado.app.data.local.preferences.LocalPreferencesRepository
import io.legado.app.data.repository.HighlightRuleRepository
import io.legado.app.data.repository.ReadAloudSettingsRepository
import io.legado.app.data.repository.ReadBookStyleConfigRepository
import io.legado.app.data.repository.ReadPreferences
import io.legado.app.data.repository.ReadSettingsRepository
import io.legado.app.data.repository.UploadRepository
import io.legado.app.domain.gateway.AiArtifactGateway
import io.legado.app.domain.gateway.AiProfileGateway
import io.legado.app.domain.gateway.AiPromptPresetGateway
import io.legado.app.domain.gateway.AiRouterGateway
import io.legado.app.domain.gateway.BookContentProcessGateway
import io.legado.app.domain.gateway.DictionaryGateway
import io.legado.app.domain.gateway.QuickDictionaryGateway
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.gateway.TranslationCacheGateway
import io.legado.app.domain.model.dictionaryAwareContentHash
import io.legado.app.domain.usecase.containsCjk
import io.legado.app.domain.usecase.applyProviderConfigurationRevision
import io.legado.app.domain.model.AiFailureKind
import io.legado.app.domain.model.AiPromptCatalog
import io.legado.app.domain.model.AiTaskType
import io.legado.app.domain.model.ExternalAssetCatalog
import io.legado.app.domain.model.PlaybackTimer
import io.legado.app.domain.model.ReaderContentMode
import io.legado.app.domain.model.ReaderContentSnapshot
import io.legado.app.domain.model.MappedDisplayText
import io.legado.app.domain.model.MappedTranslation
import io.legado.app.domain.model.rebaseDisplayText
import io.legado.app.domain.model.supportsQuickDictionaryEditing
import io.legado.app.domain.model.ChapterContextCopyUiState
import io.legado.app.domain.model.ChapterContextVersionUi
import io.legado.app.domain.model.QuickDictionaryEntry
import io.legado.app.domain.model.VietnameseTranslationPostProcessor
import io.legado.app.domain.model.QuickDictionaryScope
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.domain.model.QuickDictionaryUniverse
import io.legado.app.domain.model.QuickTranslationPronounMode
import io.legado.app.domain.model.keyFor
import io.legado.app.domain.model.quickDictionaryUniverseKey
import io.legado.app.domain.model.alignedParagraphMapping
import io.legado.app.domain.model.ReadingProgress
import io.legado.app.domain.model.TextProcessAction
import io.legado.app.domain.model.TextProcessAnchor
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.model.translationCacheIdentity
import io.legado.app.domain.model.isStale
import io.legado.app.domain.model.toQuickPhoneticPair
import io.legado.app.domain.model.toQuickTranslationPair
import io.legado.app.domain.usecase.AiTextFactoryUseCase
import io.legado.app.domain.usecase.AccountEntitlementUseCase
import io.legado.app.domain.usecase.ChangeBookSourceUseCase
import io.legado.app.domain.usecase.CleanSelectedTextUseCase
import io.legado.app.domain.usecase.GenerateChapterSummaryUseCase
import io.legado.app.domain.usecase.GetReadingProgressUseCase
import io.legado.app.domain.usecase.SaveBookContentProcessUseCase
import io.legado.app.domain.usecase.UploadReadingProgressUseCase
import io.legado.app.domain.usecase.TranslationStoryMemoryUseCase
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.DefaultData
import io.legado.app.help.importFontFile
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.ContentProcessor
import io.legado.app.domain.model.TranslationContentSanitizer
import io.legado.app.help.book.isEpub
import io.legado.app.help.book.isLocal
import io.legado.app.help.book.isLocalModified
import io.legado.app.help.book.isLocalTxt
import io.legado.app.help.book.isMobi
import io.legado.app.help.book.removeType
import io.legado.app.help.book.simulatedTotalChapterNum
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.help.http.decompressed
import io.legado.app.help.http.newCallResponseBody
import io.legado.app.help.http.okHttpClient
import io.legado.app.help.http.text
import io.legado.app.help.source.getSourceType
import io.legado.app.lib.dialogs.SelectItem
import io.legado.app.model.CacheBook
import io.legado.app.model.ImageProvider
import io.legado.app.model.ReadAloud
import io.legado.app.model.ReadBook
import io.legado.app.model.SourceCallBack
import io.legado.app.model.activeReadAloudProgress
import io.legado.app.model.analyzeRule.AnalyzeRule
import io.legado.app.model.analyzeRule.AnalyzeRule.Companion.setChapter
import io.legado.app.model.analyzeRule.AnalyzeRule.Companion.setCoroutineContext
import io.legado.app.model.localBook.LocalBook
import io.legado.app.model.tts.LocalTtsModelImporter
import io.legado.app.model.tts.LocalTtsModelRegistry
import io.legado.app.model.tts.parseLocalTtsEngine
import io.legado.app.model.translation.TranslationManager
import io.legado.app.model.translation.TranslationChapterKey
import io.legado.app.model.translation.TranslationChapterState
import io.legado.app.model.translation.TranslationChapterStatus
import io.legado.app.model.translation.TranslationLogEntry
import io.legado.app.model.translation.TranslationLogType
import io.legado.app.model.webBook.WebBook
import io.legado.app.service.BaseReadAloudService
import io.legado.app.ui.book.changesource.ChangeSourceConfig
import io.legado.app.ui.book.read.page.entities.TextChapter
import io.legado.app.ui.book.read.page.entities.TextPage
import io.legado.app.ui.book.read.page.provider.TextChapterLayout
import io.legado.app.ui.book.searchContent.SearchResult
import io.legado.app.ui.config.otherConfig.OtherConfig
import io.legado.app.ui.config.readConfig.ReadConfig
import io.legado.app.ui.config.themeConfig.ThemeConfig
import io.legado.app.ui.config.translation.TranslationConfig
import io.legado.app.ui.quickdict.QuickDictionaryProviderUi
import io.legado.app.ui.quickdict.QuickDictionaryRequest
import io.legado.app.ui.quickdict.QuickDictionarySelectionAction
import io.legado.app.ui.quickdict.QuickDictionarySelectionAnchor
import io.legado.app.ui.quickdict.QuickDictionarySelectionAlternativeUi
import io.legado.app.ui.quickdict.QuickDictionarySelectionResolution
import io.legado.app.ui.quickdict.QuickDictionarySuggestionUi
import io.legado.app.ui.quickdict.QuickDictionaryUiState
import io.legado.app.ui.quickdict.StoryMemoryCategory
import io.legado.app.ui.quickdict.resolveQuickDictionarySelectionResult
import io.legado.app.ui.quickdict.withHanVietSuggestion
import io.legado.app.ui.widget.components.importComponents.BaseImportUiState
import io.legado.app.ui.widget.components.importComponents.ImportItemWrapper
import io.legado.app.ui.widget.components.importComponents.ImportStatus
import io.legado.app.utils.GSON
import io.legado.app.utils.ImageSaveUtils
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.StringUtils
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.hexString
import io.legado.app.utils.isAbsUrl
import io.legado.app.utils.isDataUrl
import io.legado.app.utils.isJsonArray
import io.legado.app.utils.isJsonObject
import io.legado.app.utils.isWifiConnect
import io.legado.app.utils.isTrue
import io.legado.app.utils.mapParallelSafe
import io.legado.app.utils.openUrl
import io.legado.app.utils.postEvent
import io.legado.app.utils.sendToClip
import io.legado.app.utils.toStringArray
import io.legado.app.utils.toastOnUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onEmpty
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.FileNotFoundException
import java.util.Date
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration.Companion.milliseconds
import androidx.core.graphics.ColorUtils as AndroidColorUtils

/**
 * 阅读界面 ViewModel — MVI/UDF 架构
 *
 * 实现 ReadBook.CallBack，桥接 ReadBook 单例回调到 StateFlow/Effect。
 * 保留 BaseViewModel 的 execute {} 模式用于后台任务。
 */
internal const val AUTO_TRANSLATION_CHAPTER_TIMEOUT_MILLIS = 25L * 60L * 1000L

class ReadBookViewModel(
    application: Application,
    private val getReadingProgressUseCase: GetReadingProgressUseCase,
    private val uploadReadingProgressUseCase: UploadReadingProgressUseCase,
    val translateChapterUseCase: io.legado.app.domain.usecase.TranslateChapterUseCase,
    private val readSettingsRepository: ReadSettingsRepository,
    private val readBookStyleConfigRepository: ReadBookStyleConfigRepository,
    private val readAloudSettingsRepository: ReadAloudSettingsRepository,
    private val localPreferencesRepository: LocalPreferencesRepository,
    private val highlightRuleRepository: HighlightRuleRepository,
    private val uploadRepository: UploadRepository,
    private val changeBookSourceUseCase: ChangeBookSourceUseCase,
    private val generateChapterSummaryUseCase: GenerateChapterSummaryUseCase,
    private val cleanSelectedTextUseCase: CleanSelectedTextUseCase,
    private val aiTextFactoryUseCase: AiTextFactoryUseCase,
    private val saveBookContentProcessUseCase: SaveBookContentProcessUseCase,
    private val bookContentProcessGateway: BookContentProcessGateway,
    private val aiArtifactGateway: AiArtifactGateway,
    private val aiPromptPresetGateway: AiPromptPresetGateway,
    private val aiProfileGateway: AiProfileGateway,
    private val aiRouterGateway: AiRouterGateway,
    private val dictionaryGateway: DictionaryGateway,
    private val quickDictionaryGateway: QuickDictionaryGateway,
    private val quickTranslationGateway: QuickTranslationGateway,
    private val accountEntitlementUseCase: AccountEntitlementUseCase,
    private val translationCacheGateway: TranslationCacheGateway,
    private val translationStoryMemoryUseCase: TranslationStoryMemoryUseCase,
) : BaseViewModel(application), ReadBook.CallBack {

    private data class MappedTranslationCacheKey(
        val chapterUrl: String,
        val rawContentHash: Int,
        val revision: Long,
    )

    private val mappedTranslationCache = object : LinkedHashMap<MappedTranslationCacheKey, MappedTranslation>(
        4,
        0.75f,
        true,
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<MappedTranslationCacheKey, MappedTranslation>?,
        ): Boolean = size > 4
    }

    // --- MVI State ---

    private val _uiState = MutableStateFlow(
        ReadBookUiState(
            isReadAloudRunning = BaseReadAloudService.isRun || ReadAloud.isLocalSessionRunning,
            isReadAloudPaused = if (ReadAloud.isLocalSessionRunning) {
                ReadAloud.isLocalSessionPaused
            } else {
                BaseReadAloudService.pause
            },
        )
    )
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ReadBookEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private val _readAloudProgress = MutableStateFlow(
        activeReadAloudProgress(
            isPlaying = BaseReadAloudService.isPlay(),
            currentProgress = BaseReadAloudService.currentProgress,
        )
    )
    val readAloudProgress = _readAloudProgress.asStateFlow()

    /** Reconcile the reader icon with the service, including isolated local TTS. */
    fun syncReadAloudState() {
        val running = BaseReadAloudService.isRun || ReadAloud.isLocalSessionRunning
        val paused = if (ReadAloud.isLocalSessionRunning) {
            ReadAloud.isLocalSessionPaused
        } else {
            BaseReadAloudService.pause
        }
        _uiState.update {
            if (it.isReadAloudRunning == running && it.isReadAloudPaused == paused) {
                it
            } else {
                it.copy(isReadAloudRunning = running, isReadAloudPaused = paused)
            }
        }
    }

    private suspend fun emitEffectWhenSubscribed(effect: ReadBookEffect) {
        _effects.subscriptionCount.first { it > 0 }
        _effects.emit(effect)
    }

    private fun closeReadMenu() {
        _uiState.update { it.copy(menuState = ReadBookMenuState()) }
    }

    private val sysEngines: List<TextToSpeech.EngineInfo> by lazy {
        val tts = TextToSpeech(context, null)
        val engines = tts.engines
        tts.shutdown()
        engines
    }

    private val _readPreferences = MutableStateFlow(ReadPreferences())
    val readPreferences = _readPreferences.asStateFlow()

    private var changeSourceCoroutine: Coroutine<*>? = null
    private var pendingBooksDirReloadChapterList: Boolean = false
    private var pendingContentEditCursorOffset: Int? = null
    private var pendingContentEditAnchor: String? = null
    private var pendingQuickDictionaryAnchor: QuickDictionarySelectionAnchor? = null
    private var pendingQuickDictionaryAlternatives: List<QuickDictionarySelectionAnchor> = emptyList()
    private var quickDictionaryRequestGeneration = 0
    private var observedQuickDictionaryRevision = quickDictionaryGateway.currentRevision
    private var chapterSummaryJob: Job? = null
    private var aiTextCleanJob: Job? = null
    private var aiTextRewriteJob: Job? = null
    private var translationUiJob: Job? = null
    private var dynamicChapterTitleJob: Job? = null
    private var dynamicChapterTitleKey: DynamicChapterTitleKey? = null
    private var dynamicChapterTitle: String? = null
    private var dynamicBookNameJob: Job? = null
    private var dynamicBookNameKey: String? = null
    private var dynamicSourceNameJob: Job? = null
    private var dynamicSourceNameKey: String? = null
    private var dynamicSourceDisplayName: String? = null
    private var autoTranslationJob: Job? = null
    private var autoTranslationTaskKey: TranslationChapterKey? = null
    private var autoTranslationGeneration: Long = 0L
    private var lastAutoTranslationRequest: AutoTranslationRequest? = null
    private var autoRewriteJob: Job? = null
    private var autoRewriteTaskKey: TranslationChapterKey? = null
    private var autoRewriteGeneration: Long = 0L
    private var lastAutoRewriteRequest: AutoTranslationRequest? = null
    private var pendingAiTextCleanRequest: PendingAiTextCleanRequest? = null
    private var pendingAiTextRewriteRequest: PendingAiTextRewriteRequest? = null

    val isInitFinish: Boolean get() = _uiState.value.isInitFinish

    fun setAutoPage(active: Boolean) {
        _uiState.update { it.copy(isAutoPage = active) }
    }

    init {
        ReadConfig.detectClickArea()
        ReadBook.register(this)
        refreshButtonConfigs()
        collectReadPreferences()
        collectReadAloudPreferences()
        collectEventBus()
        viewModelScope.launch(IO) {
            quickTranslationGateway.warmUp()
        }
    }

    // --- MVI Intent Dispatcher ---

    fun onIntent(intent: ReadBookIntent) {
        when (intent) {
            is ReadBookIntent.InitData -> {
                initData(intent.intent)
                justInitData = true
            }
            is ReadBookIntent.InitReadBookConfig -> initReadBookConfig(intent.intent)
            is ReadBookIntent.CheckSwitchDayNight -> checkSwitchDayNight(intent.lux)
            is ReadBookIntent.DismissReminder -> dismissReminder()
            is ReadBookIntent.NextPage -> ReadBook.moveToNextPage()
            is ReadBookIntent.PrevPage -> ReadBook.moveToPrevPage()
            is ReadBookIntent.NextChapter -> ReadBook.moveToNextChapter(upContent = true)
            is ReadBookIntent.PrevChapter -> ReadBook.moveToPrevChapter(upContent = true, toLast = false)
            is ReadBookIntent.OpenChapter -> openChapter(intent.index, intent.pos)
            is ReadBookIntent.SkipToPage -> ReadBook.skipToPage(intent.pageIndex)
            is ReadBookIntent.ToggleMenu -> _uiState.update {
                if (it.menuVisible) {
                    readBookStyleConfigRepository.save()
                    it.copy(menuState = ReadBookMenuState())
                } else {
                    it.copy(menuState = ReadBookMenuState(visible = true))
                }
            }

            is ReadBookIntent.ShowMenu -> _uiState.update {
                it.copy(menuState = ReadBookMenuState(visible = true))
            }

            is ReadBookIntent.HideMenu -> _uiState.update {
                readBookStyleConfigRepository.save()
                it.copy(menuState = ReadBookMenuState())
            }

            is ReadBookIntent.OpenReadMenuRoute -> _uiState.update {
                val currentStack = it.menuState.routeStack
                val nextStack = if (currentStack.lastOrNull() == intent.route) {
                    currentStack
                } else {
                    (currentStack + intent.route).toImmutableList()
                }
                it.copy(
                    menuState = it.menuState.copy(
                        visible = true,
                        routeStack = nextStack,
                    ),
                )
            }

            is ReadBookIntent.ReadMenuBack -> _uiState.update {
                if (it.menuState.canNavigateBack) {
                    readBookStyleConfigRepository.save()
                    val nextStack = it.menuState.routeStack.dropLast(1).toImmutableList()
                    it.copy(menuState = it.menuState.copy(routeStack = nextStack))
                } else {
                    readBookStyleConfigRepository.save()
                    it.copy(menuState = ReadBookMenuState())
                }
            }

            is ReadBookIntent.OpenSearch -> {
                closeReadMenu()
                _uiState.update { it.copy(searchContentQuery = intent.word ?: "") }
                ReadBook.book?.bookUrl?.let { bookUrl ->
                    _effects.tryEmit(ReadBookEffect.OpenSearchActivity(intent.word, bookUrl))
                }
            }

            is ReadBookIntent.ExitSearch -> exitSearch()
            is ReadBookIntent.ShowSearchMenu -> _uiState.update { it.copy(searchMenuVisible = true) }
            is ReadBookIntent.HideSearchMenu -> _uiState.update { it.copy(searchMenuVisible = false) }
            is ReadBookIntent.SetSearchResults -> {
                _uiState.update {
                    val results = intent.results.toImmutableList()
                    val index = intent.index.coerceSearchResultIndex(results.size)
                    it.copy(
                        searchResultList = results,
                        searchResultIndex = index,
                        isShowingSearchResult = true,
                        searchMenuVisible = true,
                        menuState = ReadBookMenuState(),
                        searchContentQuery = intent.query ?: it.searchContentQuery,
                    )
                }
            }

            is ReadBookIntent.SetSearchResultIndex -> {
                _uiState.update {
                    it.copy(
                        searchResultIndex = intent.index.coerceSearchResultIndex(
                            it.searchResultList.size
                        )
                    )
                }
            }

            is ReadBookIntent.SetShowingSearchResult -> {
                _uiState.update { it.copy(isShowingSearchResult = intent.value) }
            }

            is ReadBookIntent.NavigateSearchResultByOffset -> {
                navigateSearchResultByOffset(intent.offset)
            }

            is ReadBookIntent.NavigateToSearchResult -> {
                ReadBook.saveCurrentBookProgress()
                _uiState.update {
                    it.copy(
                        searchResultIndex = intent.index.coerceSearchResultIndex(
                            it.searchResultList.size
                        )
                    )
                }
                navigateToSearchResult(intent.result)
            }

            is ReadBookIntent.RestoreLastBookProgress -> {
                _uiState.update { it.copy(activeDialog = null) }
                ReadBook.restoreLastBookProgress()
            }

            is ReadBookIntent.KeepCurrentBookProgress -> {
                ReadBook.lastBookProgress = null
                _uiState.update { it.copy(activeDialog = null) }
            }

            is ReadBookIntent.ToggleReadAloud -> {
                val isStarting = !BaseReadAloudService.isRun && !ReadAloud.isLocalSessionRunning
                _effects.tryEmit(ReadBookEffect.ToggleReadAloud)
                if (isStarting) {
                    val url = ReadBook.book?.bookUrl.orEmpty()
                    _effects.tryEmit(ReadBookEffect.OpenTtsAudiobook(url))
                    _uiState.update { it.copy(menuState = ReadBookMenuState()) }
                }
            }

            is ReadBookIntent.ToggleAutoPage -> _effects.tryEmit(ReadBookEffect.ToggleAutoPage)
            is ReadBookIntent.StopAutoPage -> _effects.tryEmit(ReadBookEffect.StopAutoPage)
            is ReadBookIntent.RefreshCurrentChapter -> refreshCurrentChapter()
            is ReadBookIntent.RefreshAllChapters -> refreshAllChapters()
            is ReadBookIntent.RefreshContentAfter -> refreshContentAfter()
            is ReadBookIntent.ChangeReplaceRule -> changeReplaceRule(intent.enabled)
            is ReadBookIntent.ToggleTranslation -> toggleTranslation()
            is ReadBookIntent.ToggleBilingualMode -> toggleBilingualMode()
            is ReadBookIntent.SetBilingualStyle -> setBilingualStyle(intent.style)
            is ReadBookIntent.SelectReaderContentMode -> selectReaderContentMode(intent.mode)
            is ReadBookIntent.OpenTranslation -> openTranslationSheet()
            is ReadBookIntent.StartCurrentChapterTranslation -> startCurrentChapterTranslation()
            is ReadBookIntent.CancelCurrentChapterTranslation -> cancelCurrentChapterTranslation()
            is ReadBookIntent.SelectTranslationProvider -> {
                stopAutoTranslationQueue()
                TranslationConfig.llmProvider = intent.provider
                if (intent.provider == TranslationConstants.PROVIDER_QUICK_TRANSLATOR ||
                    intent.provider == TranslationConstants.PROVIDER_NMT
                ) {
                    TranslationConfig.llmTargetLanguage = TranslationConstants.TARGET_VIETNAMESE
                }
                openTranslationSheet()
                maybeStartAutoTranslationQueue()
            }
            is ReadBookIntent.SelectTranslationTargetLanguage -> {
                stopAutoTranslationQueue()
                if (TranslationConstants.supportsTargetLanguage(
                        TranslationConfig.llmProvider,
                        intent.language,
                    )
                ) {
                    TranslationConfig.llmTargetLanguage = intent.language
                }
                openTranslationSheet()
                maybeStartAutoTranslationQueue()
            }
            is ReadBookIntent.SelectPerBookAiModel -> {
                setPerBookAiModel(intent.modelProfileId)
            }
            is ReadBookIntent.SelectPerBookAiCombo -> {
                setPerBookAiCombo(intent.routeProfileId)
            }
            is ReadBookIntent.SelectQuickTranslationPronounMode -> {
                setQuickTranslationPronounModeForBook(intent.mode)
            }
            is ReadBookIntent.SelectMlKitSourceLanguage -> {
                setMlKitSourceLanguageForBook(intent.language)
            }
            is ReadBookIntent.SelectMlKitTargetLanguage -> {
                setMlKitTargetLanguageForBook(intent.language)
            }
            is ReadBookIntent.SetAutoTranslateEnabled -> {
                TranslationConfig.autoTranslateEnabled = intent.enabled
                _uiState.update {
                    it.copy(
                        translationProgress = it.translationProgress.copy(
                            autoTranslateEnabled = intent.enabled,
                        )
                    )
                }
                if (intent.enabled) {
                    maybeStartAutoTranslationQueue()
                } else {
                    stopAutoTranslationQueue()
                }
            }
            is ReadBookIntent.SetAutoTranslateWifiOnly -> {
                TranslationConfig.autoTranslateWifiOnly = intent.enabled
                _uiState.update {
                    it.copy(
                        translationProgress = it.translationProgress.copy(
                            autoTranslateWifiOnly = intent.enabled,
                        )
                    )
                }
                maybeStartAutoTranslationQueue()
            }
            is ReadBookIntent.SetAutoTranslateNextChapters -> {
                TranslationConfig.autoTranslateNextChapters = intent.count
                _uiState.update {
                    it.copy(
                        translationProgress = it.translationProgress.copy(
                            autoTranslateNextChapters = TranslationConfig.autoTranslateNextChapters,
                        )
                    )
                }
                maybeStartAutoTranslationQueue()
            }
            is ReadBookIntent.SetAutoRewriteEnabled -> {
                TranslationConfig.autoRewriteEnabled = intent.enabled
                _uiState.update {
                    it.copy(
                        aiTextRewrite = it.aiTextRewrite.copy(
                            autoRewriteEnabled = intent.enabled,
                        )
                    )
                }
                if (intent.enabled) {
                    maybeStartAutoRewriteQueue()
                } else {
                    stopAutoRewriteQueue()
                }
            }
            is ReadBookIntent.SetAutoRewriteNextChapters -> {
                TranslationConfig.autoRewriteNextChapters = intent.count
                _uiState.update {
                    it.copy(
                        aiTextRewrite = it.aiTextRewrite.copy(
                            autoRewriteNextChapters = TranslationConfig.autoRewriteNextChapters,
                        )
                    )
                }
                maybeStartAutoRewriteQueue()
            }
            is ReadBookIntent.SetInheritSeriesMemory -> {
                ReadBook.book?.let { currentBook ->
                    currentBook.setInheritSeriesMemory(intent.enabled)
                    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        appDb.bookDao.update(currentBook)
                    }
                    _uiState.update {
                        it.copy(
                            translationProgress = it.translationProgress.copy(
                                inheritSeriesMemory = intent.enabled,
                            )
                        )
                    }
                }
            }
            is ReadBookIntent.TogglePerBookTranslationPrompt -> togglePerBookTranslationPrompt(intent.enabled)
            is ReadBookIntent.LoadPresetIntoPerBookPrompt -> loadPresetIntoPerBookPrompt(intent.presetId)
            is ReadBookIntent.UpdatePerBookPromptText -> updatePerBookPromptText(intent.text)
            is ReadBookIntent.SavePerBookPrompt -> savePerBookPrompt()
            is ReadBookIntent.ClearPerBookTranslationPrompt -> clearPerBookTranslationPrompt()
            is ReadBookIntent.TogglePerBookRewritePrompt -> togglePerBookRewritePrompt(intent.enabled)
            is ReadBookIntent.LoadPresetIntoPerBookRewritePrompt -> loadPresetIntoPerBookRewritePrompt(intent.presetId)
            is ReadBookIntent.UpdatePerBookRewritePromptText -> updatePerBookRewritePromptText(intent.text)
            is ReadBookIntent.SavePerBookRewritePrompt -> savePerBookRewritePrompt()
            is ReadBookIntent.ClearPerBookRewritePrompt -> clearPerBookRewritePrompt()
            is ReadBookIntent.CopyTranslationLog -> {
                context.sendToClip(_uiState.value.translationProgress.logs.joinToString("\n"))
            }
            is ReadBookIntent.OpenTranslationRevision -> {
                openTranslationRevision()
            }
            is ReadBookIntent.OpenChapterContextCopy -> {
                openChapterContextCopy()
            }
            is ReadBookIntent.CopyChapterContext -> {
                copyChapterContext(intent.versionId)
            }
            is ReadBookIntent.OpenQuickDictionary -> openQuickDictionary(
                selectedText = intent.selectedText,
                chapterIndex = intent.chapterIndex,
                chapterPosition = intent.chapterPosition,
            )
            is ReadBookIntent.SetQuickDictionaryRaw -> setQuickDictionaryRaw(intent.value)
            is ReadBookIntent.SetQuickDictionaryHanViet -> updateQuickDictionary {
                copy(
                    hanViet = intent.value,
                    suggestions = withHanVietSuggestion(suggestions, intent.value),
                )
            }
            is ReadBookIntent.SetQuickDictionaryTarget -> updateQuickDictionary { copy(target = intent.value) }
            is ReadBookIntent.RequestQuickDictionarySuggestion -> {
                requestQuickDictionarySuggestion(intent.provider)
            }
            is ReadBookIntent.RequestQuickDictionaryMlKitPairSuggestion -> {
                requestQuickDictionaryMlKitPairSuggestion(intent.pair)
            }
            is ReadBookIntent.ApplyQuickDictionarySuggestion -> updateQuickDictionary {
                copy(target = intent.value)
            }
            is ReadBookIntent.SetQuickDictionaryType -> updateQuickDictionary {
                val newCat = if (intent.value == QuickDictionaryType.NAME && memoryCategory == StoryMemoryCategory.TERM) {
                    StoryMemoryCategory.CHARACTER
                } else {
                    memoryCategory
                }
                copy(type = intent.value, memoryCategory = newCat)
            }
            is ReadBookIntent.SetQuickDictionaryScope -> updateQuickDictionary {
                val universe = availableUniverses.firstOrNull()
                if (intent.value == QuickDictionaryScope.UNIVERSE &&
                    universeKey.isBlank() && universe != null
                ) {
                    copy(
                        scope = intent.value,
                        universeKey = universe.key,
                        universeName = universe.name,
                        contextMarkers = universe.contextMarkers.joinToString("\n"),
                    )
                } else {
                    copy(scope = intent.value)
                }
            }
            is ReadBookIntent.AdjustQuickDictionarySelection -> adjustQuickDictionarySelection(intent.action)
            is ReadBookIntent.SelectQuickDictionaryMappingAlternative ->
                selectQuickDictionaryMappingAlternative(intent.index)
            ReadBookIntent.DismissQuickDictionaryMappingAlternatives ->
                dismissQuickDictionaryMappingAlternatives()
            is ReadBookIntent.SelectQuickDictionaryUniverse -> selectQuickDictionaryUniverse(intent.key)
            is ReadBookIntent.SetQuickDictionaryUniverseName -> updateQuickDictionary {
                copy(universeName = intent.value)
            }
            is ReadBookIntent.SetQuickDictionaryContextMarkers -> updateQuickDictionary {
                copy(contextMarkers = intent.value)
            }
            is ReadBookIntent.SetQuickDictionarySaveToTranslationMemory -> updateQuickDictionary {
                copy(saveToTranslationMemory = intent.value)
            }
            is ReadBookIntent.SetQuickDictionaryMemoryCategory -> updateQuickDictionary {
                copy(memoryCategory = intent.value)
            }
            is ReadBookIntent.SetQuickDictionaryMemoryDescription -> updateQuickDictionary {
                copy(memoryDescription = intent.value)
            }
            is ReadBookIntent.SaveQuickDictionary -> saveQuickDictionary()
            is ReadBookIntent.OpenEntityAnalyzer -> {
                closeReadMenu()
                ReadBook.book?.bookUrl?.let { bookUrl ->
                    _effects.tryEmit(ReadBookEffect.OpenEntityAnalyzer(bookUrl))
                }
            }
            is ReadBookIntent.OpenChapterSummary -> openChapterSummary()
            is ReadBookIntent.OpenAiCurrentChapterRewrite -> openAiCurrentChapterRewrite()
            is ReadBookIntent.RetryChapterSummary -> retryChapterSummary()
            is ReadBookIntent.LoadContentProcesses -> loadContentProcesses()
            is ReadBookIntent.ToggleContentProcess -> toggleContentProcess(intent.id, intent.enabled)
            is ReadBookIntent.RequestDeleteContentProcess -> _uiState.update {
                it.copy(
                    contentProcessConfig = it.contentProcessConfig.copy(
                        deleteItem = intent.item
                    )
                )
            }
            is ReadBookIntent.ConfirmDeleteContentProcess -> deletePendingContentProcess()
            is ReadBookIntent.DismissDeleteContentProcess -> _uiState.update {
                it.copy(
                    contentProcessConfig = it.contentProcessConfig.copy(deleteItem = null)
                )
            }
            is ReadBookIntent.SelectAiRewritePreset -> selectAiRewritePreset(intent.presetId)
            is ReadBookIntent.SetAiRewriteTemporaryInstruction -> setAiRewriteTemporaryInstruction(
                intent.instruction
            )
            is ReadBookIntent.SelectAiRewriteHistory -> selectAiRewriteHistory(intent.artifactId)
            is ReadBookIntent.GenerateAiTextRewrite -> generateSelectedAiTextRewrite()
            is ReadBookIntent.RetryAiTextRewrite -> retryAiTextRewrite()
            is ReadBookIntent.ConfirmAiTextRewrite -> confirmAiTextRewrite()
            is ReadBookIntent.OpenAiRewritePresetConfig -> openAiRewritePresetConfig()
            is ReadBookIntent.CloseAiRewritePresetConfig -> closeAiRewritePresetConfig()
            is ReadBookIntent.AddAiRewritePreset -> startAddAiRewritePreset()
            is ReadBookIntent.EditAiRewritePreset -> startEditAiRewritePreset(intent.preset)
            is ReadBookIntent.SetAiRewritePresetName -> _uiState.update {
                it.copy(
                    aiRewritePresetConfig = it.aiRewritePresetConfig.copy(
                        editingName = intent.name,
                        errorMessage = null,
                    )
                )
            }
            is ReadBookIntent.SetAiRewritePresetInstruction -> _uiState.update {
                it.copy(
                    aiRewritePresetConfig = it.aiRewritePresetConfig.copy(
                        editingInstruction = intent.instruction,
                        errorMessage = null,
                    )
                )
            }
            is ReadBookIntent.SaveAiRewritePreset -> saveAiRewritePreset()
            is ReadBookIntent.CancelAiRewritePresetEdit -> clearAiRewritePresetDraft()
            is ReadBookIntent.RequestDeleteAiRewritePreset -> _uiState.update {
                it.copy(
                    aiRewritePresetConfig = it.aiRewritePresetConfig.copy(
                        deletePreset = intent.preset
                    )
                )
            }
            is ReadBookIntent.ConfirmDeleteAiRewritePreset -> deleteAiRewritePreset()
            is ReadBookIntent.DismissDeleteAiRewritePreset -> _uiState.update {
                it.copy(
                    aiRewritePresetConfig = it.aiRewritePresetConfig.copy(deletePreset = null)
                )
            }
            is ReadBookIntent.ChangeSourceBook -> changeTo(intent.book)
            is ReadBookIntent.ChangeSource -> changeTo(intent.book, intent.toc)
            is ReadBookIntent.AddSourceAsNewBook -> addToBookshelf(intent.book, intent.toc)
            is ReadBookIntent.OpenChapterResult -> openChapter(intent.index, intent.chapterPos)
            is ReadBookIntent.SourceEditResult -> upBookSource()
            is ReadBookIntent.ReplaceRuleResult -> replaceRuleChanged()
            is ReadBookIntent.BookInfoResult -> {
                if (intent.bookDeleted) {
                    _effects.tryEmit(ReadBookEffect.Finish)
                } else {
                    ReadBook.loadOrUpContent()
                }
            }
            is ReadBookIntent.FontFolderSelected -> {
                setFontFolder(intent.uri.toString())
                _uiState.update { it.copy(activeSheet = null) }
                _uiState.update { it.copy(activeSheet = ReadBookSheet.FontSelect) }
            }
            is ReadBookIntent.FontFileSelected -> importReaderFont(
                uri = intent.uri,
                isTitleFont = intent.isTitleFont,
            )
            is ReadBookIntent.SureNewProgress -> ReadBook.setProgress(intent.progress)
            is ReadBookIntent.SureSyncProgress -> ReadBook.setProgress(intent.progress)
            is ReadBookIntent.AddBookmark -> handleAddBookmark()
            is ReadBookIntent.SaveBookmark -> saveBookmark(intent.bookmark)
            is ReadBookIntent.DeleteBookmark -> deleteBookmark(intent.bookmark)
            is ReadBookIntent.CancelSelect -> _effects.tryEmit(ReadBookEffect.CancelSelect)
            is ReadBookIntent.UpSystemUiVisibility -> _effects.tryEmit(ReadBookEffect.UpSystemUiVisibility)
            is ReadBookIntent.UpContent -> ReadBook.loadOrUpContent()
            is ReadBookIntent.SetBrightness -> {
                ReadBookConfig.readBrightness = intent.value
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readBrightness = intent.value)) }
                viewModelScope.launch {
                    readSettingsRepository.setReadBrightness(intent.value)
                }
                _effects.tryEmit(ReadBookEffect.SetBrightness(intent.value))
            }

            is ReadBookIntent.ToggleBrightnessAuto -> {
                ReadBookConfig.brightnessAuto = intent.auto
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(brightnessAuto = intent.auto)) }
                viewModelScope.launch {
                    readSettingsRepository.setBrightnessAuto(intent.auto)
                }
                _effects.tryEmit(
                    ReadBookEffect.ToggleBrightnessAuto(
                        intent.auto,
                        _uiState.value.menuConfig.readBrightness
                    )
                )
            }
            is ReadBookIntent.SeekToChapter -> {
                ReadBook.saveCurrentBookProgress()
                openChapter(intent.index)
            }

            is ReadBookIntent.ShowSheet -> {
                if (intent.sheet is ReadBookSheet.HighlightRuleConfig) {
                    loadHighlightRules()
                    _uiState.update { it.copy(activeSheet = intent.sheet) }
                } else if (intent.sheet is ReadBookSheet.ContentProcesses) {
                    _uiState.update { it.copy(activeSheet = intent.sheet) }
                    loadContentProcesses()
                } else if (intent.sheet is ReadBookSheet.AiRewritePresetConfig) {
                    openAiRewritePresetConfig()
                } else {
                    _uiState.update { it.copy(activeSheet = intent.sheet) }
                }
            }
            is ReadBookIntent.DismissSheet -> {
                when (_uiState.value.activeSheet) {
                    is ReadBookSheet.ChapterSummary -> chapterSummaryJob?.cancel()
                    is ReadBookSheet.AiTextClean -> {
                        aiTextCleanJob?.cancel()
                        pendingAiTextCleanRequest = null
                    }
                    else -> Unit
                }
                _uiState.update {
                    if (it.activeSheet is ReadBookSheet.ChapterSummary) {
                        it.copy(
                            activeSheet = null,
                            chapterSummary = ChapterSummaryUiState(),
                        )
                    } else if (it.activeSheet is ReadBookSheet.AiTextClean) {
                        it.copy(
                            activeSheet = null,
                            aiTextClean = AiTextCleanUiState(),
                        )
                    } else if (it.activeSheet is ReadBookSheet.AiTextRewrite) {
                        it.copy(activeSheet = null)
                    } else if (it.activeSheet is ReadBookSheet.AiRewritePresetConfig) {
                        it.copy(
                            activeSheet = null,
                            aiRewritePresetConfig = AiRewritePresetConfigUiState(),
                        )
                    } else if (it.activeSheet is ReadBookSheet.ContentEdit) {
                        it.copy(
                            activeSheet = null,
                            contentEditText = "",
                            contentEditTitle = "",
                            contentEditCursorOffset = 0,
                            contentEditLoading = false,
                            contentEditSaveToSource = false,
                        )
                    } else if (it.activeSheet is ReadBookSheet.HighlightRuleConfig) {
                        it.copy(
                            activeSheet = null,
                            highlightRuleConfig = it.highlightRuleConfig.copy(
                                editingRule = null,
                                showNewRule = false,
                                deleteRule = null,
                                importState = BaseImportUiState.Idle,
                            ),
                        )
                    } else if (it.activeSheet is ReadBookSheet.ContentProcesses) {
                        it.copy(
                            activeSheet = null,
                            contentProcessConfig = ContentProcessConfigUiState(),
                        )
                    } else {
                        it.copy(activeSheet = null)
                    }
                }
            }
            is ReadBookIntent.SetActiveSheet -> _uiState.update {
                it.copy(activeSheet = intent.sheet)
            }
            is ReadBookIntent.ShowDialog -> _uiState.update { it.copy(activeDialog = intent.dialog) }
            is ReadBookIntent.DismissDialog -> _uiState.update { it.copy(activeDialog = null) }
            is ReadBookIntent.OpenEditChapterTitleDialog -> openEditChapterTitleDialog(intent.chapterIndex)
            is ReadBookIntent.SaveUserChapterTitle -> saveUserChapterTitle(intent.chapterIndex, intent.newTitle)
            is ReadBookIntent.ShowLogin -> {
                ReadBook.bookSource?.bookSourceUrl?.let { sourceUrl ->
                    _effects.tryEmit(ReadBookEffect.ShowLogin(sourceUrl))
                }
            }
            is ReadBookIntent.PayAction -> showPayDialog()
            is ReadBookIntent.ConfirmPayAction -> confirmPayAction()
            is ReadBookIntent.DisableSource -> disableSource()
            is ReadBookIntent.OpenSourceEditByUrl -> {
                _effects.tryEmit(ReadBookEffect.OpenSourceEdit(intent.sourceUrl))
            }
            is ReadBookIntent.OpenSourceEdit -> {
                ReadBook.bookSource?.let { src ->
                    _effects.tryEmit(ReadBookEffect.OpenSourceEdit(src.bookSourceUrl))
                }
            }
            is ReadBookIntent.OpenBookInfo -> {
                ReadBook.book?.let { book ->
                    closeReadMenu()
                    _effects.tryEmit(ReadBookEffect.OpenBookInfo(book.name, book.author, book.bookUrl))
                }
            }
            is ReadBookIntent.OpenChapterList -> {
                ReadBook.book?.bookUrl?.let { bookUrl ->
                    closeReadMenu()
                    _effects.tryEmit(ReadBookEffect.OpenChapterList(bookUrl))
                }
            }
            is ReadBookIntent.OpenChapterUrl -> openChapterUrl()
            is ReadBookIntent.ToggleReadUrlInBrowser -> toggleReadUrlInBrowser()
            is ReadBookIntent.OpenContentEdit -> openContentEdit()
            is ReadBookIntent.LoadContentEdit -> loadContentEdit()
            is ReadBookIntent.SaveContentEdit -> saveContentEdit(intent.content, intent.saveToSource)
            is ReadBookIntent.ResetContentEdit -> resetContentEdit()
            is ReadBookIntent.SetContentEditText -> {
                _uiState.update { it.copy(contentEditText = intent.text) }
            }
            is ReadBookIntent.SetContentEditSaveToSource -> {
                _uiState.update { it.copy(contentEditSaveToSource = intent.value) }
            }
            is ReadBookIntent.RefreshImage -> refreshImage(intent.src)
            is ReadBookIntent.SaveImage -> saveImage(intent.src)
            is ReadBookIntent.ReverseContent -> reverseContent()
            is ReadBookIntent.ReverseRemoveSameTitle -> reverseRemoveSameTitle()
            is ReadBookIntent.RetranslateCurrentChapter -> retranslateCurrentChapter()
            // Menu actions
            is ReadBookIntent.MenuUpdateToc -> {
                ReadBook.book?.let { book ->
                    if (book.isEpub) {
                        io.legado.app.help.book.BookHelp.clearCache(book)
                        io.legado.app.model.localBook.EpubFile.clear()
                    }
                    if (book.isMobi) {
                        io.legado.app.model.localBook.MobiFile.clear()
                    }
                    loadChapterList(book)
                }
            }

            is ReadBookIntent.MenuCoverProgress -> {
                ReadBook.book?.let {
                    ReadBook.uploadProgress(true) { context.toastOnUi(R.string.upload_book_success) }
                }
            }

            is ReadBookIntent.MenuSameTitleRemoved -> {
                ReadBook.book?.let {
                    val contentProcessor = ContentProcessor.get(it)
                    val textChapter = ReadBook.curTextChapter
                    if (textChapter != null
                        && !textChapter.sameTitleRemoved
                        && !contentProcessor.removeSameTitleCache.contains(
                            textChapter.chapter.getFileName("nr")
                        )
                    ) {
                        context.toastOnUi(R.string.duplicate_title_not_found)
                    }
                }
                reverseRemoveSameTitle()
            }

            is ReadBookIntent.MenuImageStyle -> {
                ReadBook.book?.setImageStyle(intent.style)
                if (intent.style == Book.imgStyleSingle) {
                    ReadBook.book?.setPageAnim(0)
                    _effects.tryEmit(ReadBookEffect.MenuImageStyleChanged(intent.style))
                }
                ReadBook.loadContent(false)
            }

            is ReadBookIntent.MenuGetProgress -> {
                ReadBook.book?.let { book ->
                    _effects.tryEmit(ReadBookEffect.SyncBookProgress(book))
                }
            }

            is ReadBookIntent.MenuChangeSource -> handleChangeSource()
            is ReadBookIntent.MenuBookChangeSource -> {
                _uiState.update { it.copy(activeSheet = ReadBookSheet.ChangeBookSource) }
            }
            is ReadBookIntent.MenuChapterChangeSource -> handleChapterChangeSource()
            is ReadBookIntent.MenuSettingReplace -> {
                closeReadMenu()
                _effects.tryEmit(ReadBookEffect.MenuSettingReplace)
            }
            is ReadBookIntent.MenuTocRegex -> {
                closeReadMenu()
                val book = ReadBook.book
                _effects.tryEmit(ReadBookEffect.MenuTocRegex(book?.bookUrl ?: "", book?.tocUrl))
            }
            is ReadBookIntent.TocRegexResult -> {
                ReadBook.book?.let {
                    it.tocUrl = intent.tocRegex
                    loadChapterList(it)
                }
            }
            is ReadBookIntent.MenuRefreshDur -> {
                ReadBook.book?.let { book ->
                    if (ReadBook.bookSource == null) {
                        _effects.tryEmit(ReadBookEffect.UpContent(0, true))
                    } else {
                        ReadBook.curTextChapter = null
                        _effects.tryEmit(ReadBookEffect.UpContent(0, true))
                        refreshContentDur(book)
                    }
                }
            }

            is ReadBookIntent.MenuRefreshAfter -> {
                ReadBook.book?.let { book ->
                    if (ReadBook.bookSource == null) {
                        _effects.tryEmit(ReadBookEffect.UpContent(0, true))
                    } else {
                        ReadBook.clearTextChapter()
                        _effects.tryEmit(ReadBookEffect.UpContent(0, true))
                        refreshContentAfter(book)
                    }
                }
            }

            is ReadBookIntent.MenuRefreshAll -> {
                ReadBook.book?.let { book ->
                    if (ReadBook.bookSource == null) {
                        _effects.tryEmit(ReadBookEffect.UpContent(0, true))
                    } else {
                        ReadBook.clearTextChapter()
                        _effects.tryEmit(ReadBookEffect.UpContent(0, true))
                        refreshContentAll(book)
                    }
                }
            }

            is ReadBookIntent.MenuEnableReplace -> {
                ReadBook.book?.let {
                    val enabled = !it.getUseReplaceRule()
                    it.setUseReplaceRule(enabled)
                    ReadBook.saveRead()
                    _uiState.update { state ->
                        state.copy(useReplaceRule = enabled, replaceRuleEnabled = enabled)
                    }
                    replaceRuleChanged()
                }
            }

            is ReadBookIntent.MenuReSegment -> {
                ReadBook.book?.let {
                    it.setReSegment(!it.getReSegment())
                    ReadBook.loadContent(false)
                }
            }

            is ReadBookIntent.MenuDelRubyTag -> {
                ReadBook.book?.let {
                    if (it.getDelTag(Book.rubyTag)) it.removeDelTag(Book.rubyTag)
                    else it.addDelTag(Book.rubyTag)
                    refreshContentAll(it)
                }
            }

            is ReadBookIntent.MenuDelHTag -> {
                ReadBook.book?.let {
                    if (it.getDelTag(Book.hTag)) it.removeDelTag(Book.hTag)
                    else it.addDelTag(Book.hTag)
                    refreshContentAll(it)
                }
            }

            is ReadBookIntent.MenuReverseContent -> {
                ReadBook.book?.let { reverseContent(it) }
            }

            is ReadBookIntent.RemoveFromBookshelf -> removeFromBookshelf()
            is ReadBookIntent.OnConfigUpdated -> {
                _uiState.update { it.copy(styleConfig = buildStyleConfig()) }
                _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(intent.actions))
            }

            is ReadBookIntent.UpdateConfig -> {
                handleConfigUpdate(intent.update)
            }
            is ReadBookIntent.AddHighlightRule -> _uiState.update {
                it.copy(highlightRuleConfig = it.highlightRuleConfig.copy(showNewRule = true))
            }

            is ReadBookIntent.EditHighlightRule -> _uiState.update {
                it.copy(highlightRuleConfig = it.highlightRuleConfig.copy(editingRule = intent.rule))
            }

            is ReadBookIntent.ToggleHighlightRule -> {
                val rules = _uiState.value.highlightRuleConfig.rules.map {
                    if (it.id == intent.rule.id) it.copy(enabled = intent.enabled) else it
                }
                saveHighlightRules(rules)
            }

            is ReadBookIntent.SaveHighlightRule -> {
                val currentRules = _uiState.value.highlightRuleConfig.rules
                val updatedRules = if (currentRules.any { it.id == intent.rule.id }) {
                    currentRules.map { if (it.id == intent.rule.id) intent.rule else it }
                } else {
                    currentRules + intent.rule
                }
                saveHighlightRules(updatedRules)
            }

            is ReadBookIntent.DismissHighlightRuleEdit -> _uiState.update {
                it.copy(
                    highlightRuleConfig = it.highlightRuleConfig.copy(
                        editingRule = null,
                        showNewRule = false,
                    ),
                )
            }

            is ReadBookIntent.RequestDeleteHighlightRule -> _uiState.update {
                it.copy(highlightRuleConfig = it.highlightRuleConfig.copy(deleteRule = intent.rule))
            }

            is ReadBookIntent.ConfirmDeleteHighlightRule -> deletePendingHighlightRule()
            is ReadBookIntent.DismissDeleteHighlightRule -> _uiState.update {
                it.copy(highlightRuleConfig = it.highlightRuleConfig.copy(deleteRule = null))
            }
            is ReadBookIntent.MoveHighlightRule -> moveHighlightRule(intent.from, intent.to)
            is ReadBookIntent.SaveHighlightRuleOrder -> {
                saveHighlightRules(_uiState.value.highlightRuleConfig.rules)
            }
            is ReadBookIntent.ImportHighlightRuleSource -> {
                importHighlightRuleSource(intent.text)
            }
            is ReadBookIntent.OpenHighlightRuleImportPicker -> {
                _effects.tryEmit(ReadBookEffect.OpenHighlightRuleImportPicker)
            }
            is ReadBookIntent.HighlightRuleImportFileSelected -> {
                importHighlightRuleFile(intent.uri)
            }
            is ReadBookIntent.CancelHighlightRuleImport -> cancelHighlightRuleImport()
            is ReadBookIntent.ToggleHighlightRuleImportSelection -> {
                toggleHighlightRuleImportSelection(intent.index)
            }
            is ReadBookIntent.ToggleHighlightRuleImportAll -> {
                toggleHighlightRuleImportAll(intent.isSelected)
            }
            is ReadBookIntent.UpdateHighlightRuleImportItem -> {
                updateHighlightRuleImportItem(intent.index, intent.rule)
            }
            is ReadBookIntent.SaveImportedHighlightRules -> saveImportedHighlightRules()
            is ReadBookIntent.ExportHighlightRules -> {
                _effects.tryEmit(ReadBookEffect.OpenHighlightRuleExportPicker)
            }
            is ReadBookIntent.ExportHighlightRulesAsUrl -> {
                exportHighlightRulesAsUrl()
            }
            is ReadBookIntent.ExportHighlightRulesToFile -> {
                exportHighlightRules(intent.uri)
            }
            is ReadBookIntent.SaveMenuCustomIcon -> saveMenuCustomIcon(intent.id, intent.uri)
            is ReadBookIntent.SaveTitleBarCustomIcon -> saveTitleBarCustomIcon(intent.id, intent.uri)
            is ReadBookIntent.OpenMenuCustomIconPicker -> {
                _effects.tryEmit(ReadBookEffect.OpenMenuCustomIconPicker(intent.id))
            }
            is ReadBookIntent.OpenTitleBarCustomIconPicker -> {
                _effects.tryEmit(ReadBookEffect.OpenTitleBarCustomIconPicker(intent.id))
            }
            is ReadBookIntent.SaveMenuButtonConfig -> saveMenuButtonConfig(intent.items)
            is ReadBookIntent.SaveTitleBarButtonConfig -> saveTitleBarButtonConfig(intent.items)

            is ReadBookIntent.KeepLightChanged -> {
                ReadConfig.keepLight = intent.value
                _readPreferences.update { it.copy(keepLight = intent.value) }
                viewModelScope.launch {
                    readSettingsRepository.setKeepLight(intent.value)
                }
                _effects.tryEmit(ReadBookEffect.UpScreenTimeOut)
            }
            is ReadBookIntent.SetOrientation -> {
                ReadConfig.screenOrientation = intent.value
                viewModelScope.launch {
                    readSettingsRepository.setScreenOrientation(intent.value)
                }
                _effects.tryEmit(ReadBookEffect.SetOrientation)
            }
            is ReadBookIntent.TextSelectAbleChanged -> _effects.tryEmit(
                ReadBookEffect.UpTextSelectAble(
                    intent.enabled
                )
            )

            is ReadBookIntent.MediaButtonPressed -> {
                if (intent.play) {
                    _effects.tryEmit(ReadBookEffect.ToggleReadAloud)
                } else {
                    ReadBook.readAloud(!BaseReadAloudService.pause)
                }
            }

            is ReadBookIntent.TtsProgress -> updateReadAloudProgress(intent.chapterStart)
            is ReadBookIntent.ReadAloudAction -> {
                openReadMenuRoute(ReadBookMenuRoute.ReadAloud)
            }
            is ReadBookIntent.OpenTtsAudiobook -> {
                val url = ReadBook.book?.bookUrl.orEmpty()
                _effects.tryEmit(ReadBookEffect.OpenTtsAudiobook(url))
            }
            is ReadBookIntent.ConfirmAddCurrentBookToBookshelf -> addCurrentBookToBookshelfAndFinish()
            is ReadBookIntent.ExitWithoutAddingCurrentBookToBookshelf -> removeCurrentNotShelfBookAndFinish()

            is ReadBookIntent.ShowReadAloudConfig -> {
                _uiState.update {
                    it.copy(
                        speakEngineName = computeSpeakEngineName(),
                        activeSheet = ReadBookSheet.ReadAloudConfig,
                    )
                }
                loadTtsEngineItems()
            }

            is ReadBookIntent.SelectSpeakEngine -> {
                showSpeakEngineConfig()
            }

            is ReadBookIntent.OpenPreDownloadNumPicker -> {
                _uiState.update {
                    it.copy(
                        preDownloadNum = ReadConfig.preDownloadNum,
                        activeSheet = ReadBookSheet.PreDownloadConfig,
                    )
                }
            }

            is ReadBookIntent.OpenParagraphIntervalPicker -> {
                _uiState.update {
                    it.copy(
                        readAloudParagraphInterval = ReadConfig.ttsParagraphInterval,
                        activeSheet = ReadBookSheet.ParagraphIntervalConfig,
                    )
                }
            }

            is ReadBookIntent.OpenCacheCleanTimePicker -> {
                _uiState.update {
                    it.copy(
                        audioCacheCleanTime = ReadConfig.audioCacheCleanTimeOrgin,
                        activeSheet = ReadBookSheet.AudioCacheCleanConfig,
                    )
                }
            }

            is ReadBookIntent.ApplySpeakEngine -> {
                ReadBook.book?.setTtsEngine(null)
                ReadConfig.ttsEngine = intent.value
                ReadAloud.upReadAloudClass()
                _uiState.update {
                    it.copy(
                        selectedTtsEngine = ReadAloud.ttsEngine,
                        speakEngineName = computeSpeakEngineName(),
                        activeSheet = ReadBookSheet.ReadAloudConfig,
                    )
                }
            }

            is ReadBookIntent.ApplyPreDownloadNum -> {
                ReadConfig.preDownloadNum = intent.value
                _uiState.update {
                    it.copy(
                        preDownloadNum = intent.value,
                        activeSheet = ReadBookSheet.ReadAloudConfig,
                    )
                }
            }

            is ReadBookIntent.ApplyAudioCacheCleanTime -> {
                ReadConfig.audioCacheCleanTimeOrgin = intent.value
                _uiState.update {
                    it.copy(
                        audioCacheCleanTime = intent.value,
                        activeSheet = ReadBookSheet.ReadAloudConfig,
                    )
                }
            }

            is ReadBookIntent.ApplyParagraphInterval -> {
                ReadConfig.ttsParagraphInterval = intent.value
                _uiState.update {
                    it.copy(
                        readAloudParagraphInterval = intent.value
                    )
                }
            }

            is ReadBookIntent.EditHttpTts -> {
                if (intent.engineId == null) {
                    _uiState.update {
                        it.copy(
                            editingHttpTts = HttpTTS(),
                            activeSheet = ReadBookSheet.HttpTtsEdit(),
                        )
                    }
                } else {
                    execute {
                        appDb.httpTTSDao.get(intent.engineId)
                    }.onSuccess { tts ->
                        _uiState.update {
                            it.copy(
                                editingHttpTts = tts,
                                activeSheet = ReadBookSheet.HttpTtsEdit(intent.engineId),
                            )
                        }
                    }
                }
            }

            is ReadBookIntent.DeleteHttpTts -> {
                execute {
                    appDb.httpTTSDao.get(intent.engineId)?.let { tts ->
                        appDb.httpTTSDao.delete(tts)
                    }
                }.onSuccess {
                    loadTtsEngineItems()
                    if (ReadAloud.ttsEngine == intent.engineId.toString()) {
                        ReadConfig.ttsEngine = null
                        ReadAloud.upReadAloudClass()
                    }
                }
            }

            is ReadBookIntent.SaveHttpTts -> {
                execute {
                    val currentIds = appDb.httpTTSDao.all.map(HttpTTS::id).toSet()
                    accountEntitlementUseCase.requireTtsModelCountAllowed(
                        (currentIds + intent.httpTTS.id).size
                    )
                    appDb.httpTTSDao.insert(intent.httpTTS)
                }.onSuccess {
                    loadTtsEngineItems()
                    _uiState.update {
                        it.copy(
                            editingHttpTts = null,
                            activeSheet = ReadBookSheet.SpeakEngineConfig,
                        )
                    }
                }.onError { error ->
                    _effects.tryEmit(
                        ReadBookEffect.ShowToast(
                            error.localizedMessage ?: context.getString(R.string.unknown_error)
                        )
                    )
                }
            }

            is ReadBookIntent.ApplySpeakEnginePerBook -> {
                ReadBook.book?.setTtsEngine(intent.value)
                ReadAloud.upReadAloudClass()
                _uiState.update {
                    it.copy(
                        selectedTtsEngine = ReadAloud.ttsEngine,
                        speakEngineName = computeSpeakEngineName(),
                        activeSheet = ReadBookSheet.ReadAloudConfig,
                    )
                }
            }

            is ReadBookIntent.OpenHttpTtsLogin -> {
                _effects.tryEmit(ReadBookEffect.OpenHttpTtsLogin(intent.engineId))
            }

            is ReadBookIntent.ImportHttpTtsJson -> {
                importHttpTtsSource(intent.json)
            }

            is ReadBookIntent.ImportHttpTtsSource -> {
                importHttpTtsSource(intent.text)
            }

            is ReadBookIntent.ExportAllHttpTts -> {
                _effects.tryEmit(ReadBookEffect.OpenHttpTtsExportPicker)
            }

            is ReadBookIntent.ExportAllHttpTtsAsUrl -> {
                execute {
                    val json = exportHttpTtsJson()
                    uploadRepository.upload(
                        fileName = "httpTTS.json",
                        file = json,
                        contentType = "application/json"
                    )
                }.onSuccess { url ->
                    context.sendToClip(url)
                    _effects.tryEmit(ReadBookEffect.ShowToast(context.getString(R.string.copy_url)))
                }
            }

            is ReadBookIntent.ExportHttpTtsToFile -> {
                execute {
                    val json = exportHttpTtsJson()
                    context.contentResolver.openOutputStream(intent.uri)?.use { os ->
                        os.write(json.toByteArray())
                    }
                }.onSuccess {
                    _effects.tryEmit(ReadBookEffect.ShowToast(context.getString(R.string.export_success)))
                }
            }

            is ReadBookIntent.ImportHttpTtsFile -> {
                _effects.tryEmit(ReadBookEffect.OpenHttpTtsImportPicker)
            }

            ReadBookIntent.ImportLocalTtsModel -> {
                execute {
                    accountEntitlementUseCase.requireLocalTtsImportAllowed(
                        installedUserLocalTtsModelCount()
                    )
                }.onSuccess {
                    _effects.tryEmit(ReadBookEffect.OpenLocalTtsModelImportPicker)
                }.onError { error ->
                    _effects.tryEmit(
                        ReadBookEffect.ShowToast(
                            error.localizedMessage ?: context.getString(R.string.unknown_error)
                        )
                    )
                }
            }

            ReadBookIntent.OpenLocalTtsModelCatalog -> {
                _effects.tryEmit(ReadBookEffect.OpenUrl(ExternalAssetCatalog.ttsPiperVoiceFolderUrl))
            }

            is ReadBookIntent.OpenLocalTtsModelCatalogItem -> {
                _effects.tryEmit(ReadBookEffect.OpenUrl(intent.url))
            }

            is ReadBookIntent.ImportLocalTtsModelSelected -> {
                _uiState.update { it.copy(isImportingLocalTtsModel = true) }
                execute {
                    accountEntitlementUseCase.requireLocalTtsImportAllowed(
                        installedUserLocalTtsModelCount()
                    )
                    LocalTtsModelImporter.import(context, intent.uri)
                }.onSuccess { model ->
                    _uiState.update { it.copy(isImportingLocalTtsModel = false) }
                    loadTtsEngineItems()
                    _effects.tryEmit(
                        ReadBookEffect.ShowToast(
                            context.getString(R.string.local_tts_model_imported, model.name)
                        )
                    )
                }.onError { error ->
                    _uiState.update { it.copy(isImportingLocalTtsModel = false) }
                    _effects.tryEmit(
                        ReadBookEffect.ShowToast(
                            context.getString(
                                R.string.local_tts_model_import_failed,
                                error.localizedMessage ?: context.getString(R.string.unknown_error)
                            )
                        )
                    )
                }
            }

            is ReadBookIntent.DeleteLocalTtsModel -> {
                execute {
                    val registry = LocalTtsModelRegistry(context)
                    check(registry.delete(intent.modelId)) {
                        context.getString(R.string.local_tts_model_delete_failed)
                    }
                    if (parseLocalTtsEngine(ReadConfig.ttsEngine)?.modelId == intent.modelId) {
                        ReadConfig.ttsEngine = null
                    }
                    if (parseLocalTtsEngine(ReadBook.book?.getTtsEngine())?.modelId == intent.modelId) {
                        ReadBook.book?.setTtsEngine(null)
                    }
                }.onSuccess {
                    ReadAloud.upReadAloudClass()
                    loadTtsEngineItems()
                    _uiState.update {
                        it.copy(
                            selectedTtsEngine = ReadAloud.ttsEngine,
                            speakEngineName = computeSpeakEngineName(),
                        )
                    }
                }.onError { error ->
                    _effects.tryEmit(
                        ReadBookEffect.ShowToast(error.localizedMessage ?: context.getString(R.string.unknown_error))
                    )
                }
            }

            is ReadBookIntent.ImportHttpTtsFileSelected -> {
                execute<String?> {
                    val text = context.contentResolver.openInputStream(intent.uri)
                        ?.use { it.reader().readText() }
                    text
                }.onSuccess { text ->
                    if (!text.isNullOrBlank()) importHttpTtsSource(text)
                }
            }

            ReadBookIntent.CancelHttpTtsImport -> cancelHttpTtsImport()

            is ReadBookIntent.ToggleHttpTtsImportSelection -> {
                toggleHttpTtsImportSelection(intent.index)
            }

            is ReadBookIntent.ToggleHttpTtsImportAll -> {
                toggleHttpTtsImportAll(intent.isSelected)
            }

            is ReadBookIntent.UpdateHttpTtsImportItem -> {
                updateHttpTtsImportItem(intent.index, intent.httpTTS)
            }

            ReadBookIntent.SaveImportedHttpTts -> saveImportedHttpTts()

            is ReadBookIntent.SetReadAloudIgnoreAudioFocus -> {
                viewModelScope.launch { readAloudSettingsRepository.setIgnoreAudioFocus(intent.value) }
            }
            is ReadBookIntent.SetReadAloudPauseOnPhoneCall -> {
                viewModelScope.launch { readAloudSettingsRepository.setPauseReadAloudWhilePhoneCalls(intent.value) }
            }
            is ReadBookIntent.SetReadAloudWakeLock -> {
                viewModelScope.launch { readAloudSettingsRepository.setReadAloudWakeLock(intent.value) }
            }
            is ReadBookIntent.SetReadAloudMediaButtonPerNext -> {
                viewModelScope.launch { readAloudSettingsRepository.setMediaButtonPerNext(intent.value) }
            }
            is ReadBookIntent.SetReadAloudByPage -> {
                viewModelScope.launch { readAloudSettingsRepository.setReadAloudByPage(intent.value) }
                if (intent.value) postEvent(EventBus.MEDIA_BUTTON, false)
            }
            is ReadBookIntent.SetReadAloudSystemMediaCompat -> {
                viewModelScope.launch { readAloudSettingsRepository.setSystemMediaControlCompatibilityChange(intent.value) }
            }
            is ReadBookIntent.SetReadAloudStreamAudio -> {
                viewModelScope.launch { readAloudSettingsRepository.setStreamReadAloudAudio(intent.value) }
                if (intent.value) postEvent(EventBus.MEDIA_BUTTON, false)
            }
            is ReadBookIntent.ReadAloudPrevParagraph -> ReadAloud.prevParagraph(context)
            is ReadBookIntent.ReadAloudNextParagraph -> ReadAloud.nextParagraph(context)
            is ReadBookIntent.ReadAloudTogglePause -> _effects.tryEmit(ReadBookEffect.ToggleReadAloud)
            is ReadBookIntent.ReadAloudStop -> {
                ReadAloud.stop(context)
                _uiState.update { it.copy(isReadAloudRunning = false, isReadAloudPaused = false) }
            }
            is ReadBookIntent.ReadAloudPrevChapter -> {
                if (BaseReadAloudService.isRun || ReadAloud.isLocalSessionRunning) {
                    ReadAloud.prevChapter(context)
                } else {
                    ReadBook.moveToPrevChapter(
                        upContent = true,
                        toLast = false,
                    )
                }
            }
            is ReadBookIntent.ReadAloudNextChapter -> {
                if (BaseReadAloudService.isRun || ReadAloud.isLocalSessionRunning) {
                    ReadAloud.nextChapter(context)
                } else {
                    ReadBook.moveToNextChapter(true)
                }
            }
            is ReadBookIntent.SetReadAloudTtsTimer -> setReadAloudTtsTimer(intent.value)
            is ReadBookIntent.SetReadAloudTtsFollowSys -> {
                viewModelScope.launch { readAloudSettingsRepository.setTtsFollowSys(intent.value) }
                _uiState.update { it.copy(readAloudTtsFollowSys = intent.value) }
            }
            is ReadBookIntent.SetReadAloudTtsSpeechRate -> setReadAloudTtsSpeechRate(intent.value)
            is ReadBookIntent.SetReadAloudTtsPitch -> setReadAloudTtsPitch(intent.value)
            is ReadBookIntent.SetReadAloudTtsBgmEnabled -> {
                val isRunning = _uiState.value.isReadAloudRunning && !_uiState.value.isReadAloudPaused
                io.legado.app.model.audio.TtsBgmPlayer.setEnabled(context, intent.value, isRunning)
                _uiState.update { it.copy(readAloudTtsBgmEnabled = intent.value) }
            }
            is ReadBookIntent.SetReadAloudTtsBgmVolume -> {
                io.legado.app.model.audio.TtsBgmPlayer.setVolume(intent.value)
                _uiState.update { it.copy(readAloudTtsBgmVolume = intent.value) }
            }
            is ReadBookIntent.OpenSystemTtsSettings -> {
                _effects.tryEmit(ReadBookEffect.OpenSystemTtsSettings)
            }
            is ReadBookIntent.OpenTtsWordReplace -> {
                _uiState.update { it.copy(activeSheet = null) }
                _effects.tryEmit(ReadBookEffect.OpenTtsWordReplace)
            }
            is ReadBookIntent.ClearTtsCache -> {
                io.legado.app.utils.TTSCacheUtils.clearTtsCache()
                _effects.tryEmit(ReadBookEffect.TtsCacheCleared(context.getString(R.string.clear_cache_success)))
            }

            is ReadBookIntent.SelectFont -> selectFont(intent.path)
            is ReadBookIntent.SelectTitleFont -> selectTitleFont(intent.path)
            is ReadBookIntent.SelectTitleSystemTypeface -> {
                ReadConfig.systemTypefaces = intent.index
                ReadBookConfig.titleFont = ""
                _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                    setOf(ConfigUpdateAction.UpdateStyle, ConfigUpdateAction.ReloadContent)
                ))
            }
            is ReadBookIntent.SelectSystemTypeface -> {
                ReadConfig.systemTypefaces = intent.index
                ReadBookConfig.textFont = ""
                _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                    setOf(ConfigUpdateAction.UpdateStyle, ConfigUpdateAction.ReloadContent)
                ))
            }

            is ReadBookIntent.ColorSelected -> colorSelected(intent.dialogId, intent.color)
            is ReadBookIntent.ShowPageAnimConfig -> {
                _uiState.update { it.copy(activeSheet = ReadBookSheet.PageAnim) }
            }

            is ReadBookIntent.OpenReplaceEditor -> _effects.tryEmit(
                ReadBookEffect.OpenReplaceEditor(
                    intent.id,
                    intent.pattern
                )
            )

            is ReadBookIntent.ReplaceRuleChanged -> replaceRuleChanged()
            is ReadBookIntent.OpenFontFolderPicker -> _effects.tryEmit(ReadBookEffect.OpenFontFolderPicker)
            is ReadBookIntent.OpenFontFilePicker -> _effects.tryEmit(
                ReadBookEffect.OpenFontFilePicker(intent.isTitleFont)
            )
            is ReadBookIntent.OpenReadStyleImagePicker -> {
                _effects.tryEmit(ReadBookEffect.OpenReadStyleImagePicker)
            }
            is ReadBookIntent.OpenReadStyleImagePickerForMode -> {
                _effects.tryEmit(ReadBookEffect.OpenReadStyleImagePickerForMode(intent.isNight))
            }
            is ReadBookIntent.OpenReadStyleImport -> {
                _effects.tryEmit(ReadBookEffect.OpenReadStyleImport)
            }
            is ReadBookIntent.OpenReadStyleExport -> {
                _effects.tryEmit(ReadBookEffect.OpenReadStyleExport)
            }
            is ReadBookIntent.ReadStyleImageSelected -> {
                applyReadStyleBackgroundImage(intent.uri)
            }
            is ReadBookIntent.ReadStyleImageSelectedForMode -> {
                applyReadStyleBackgroundImageForMode(intent.uri, intent.isNight)
            }
            is ReadBookIntent.ReadStyleConfigImportSelected -> {
                importReadStyleConfig(intent.uri)
            }
            is ReadBookIntent.ReadStyleConfigExportSelected -> {
                exportReadStyleConfig(intent.uri)
            }
            is ReadBookIntent.SaveReadStyleConfig -> {
                readBookStyleConfigRepository.save()
            }
            is ReadBookIntent.AddReadStyleConfig -> {
                val newIndex = readBookStyleConfigRepository.addStyle()
                handleConfigUpdate(ConfigUpdate.StyleSelect(newIndex))
            }
            is ReadBookIntent.DeleteCurrentReadStyleConfig -> {
                if (readBookStyleConfigRepository.deleteCurrentStyle()) {
                    _uiState.update {
                        it.copy(
                            styleConfig = buildStyleConfig(),
                            activeSheet = null,
                        )
                    }
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(
                            ConfigUpdateAction.UpdateBackground,
                            ConfigUpdateAction.UpdateStyle,
                            ConfigUpdateAction.ReloadContent,
                            ConfigUpdateAction.UpdatePageAnim
                        )
                    ))
                }
            }
            is ReadBookIntent.ApplyPresetTheme -> {
                val presets = DefaultData.readConfigs
                val preset = presets.getOrNull(intent.presetIndex) ?: return@onIntent
                ReadBookConfig.durConfig =
                    GSON.fromJsonObject<ReadBookConfig.Config>(GSON.toJson(preset)).getOrNull()
                        ?: return@onIntent
                readBookStyleConfigRepository.save()
                _uiState.update { it.copy(styleConfig = buildStyleConfig()) }
                _effects.tryEmit(
                    ReadBookEffect.UpdateReadViewConfig(
                        setOf(
                            ConfigUpdateAction.UpdateBackground,
                            ConfigUpdateAction.UpdateBackgroundAlpha,
                            ConfigUpdateAction.UpdateStyle,
                            ConfigUpdateAction.UpdateSystemUi,
                            ConfigUpdateAction.ReloadContent,
                            ConfigUpdateAction.UpdatePageAnim
                        )
                    )
                )
            }
            is ReadBookIntent.OpenBgTextConfig -> {
                ReadBookConfig.styleSelect = intent.index
                viewModelScope.launch {
                    readSettingsRepository.setStyleSelect(ReadBookConfig.isComic, intent.index)
                }
                _uiState.update { it.copy(activeSheet = ReadBookSheet.BgTextConfig) }
            }

            is ReadBookIntent.ToggleDayNight -> toggleDayNight()
            // Text action menu
            is ReadBookIntent.TextActionAloud -> {
                when (ReadConfig.contentSelectSpeakMod) {
                    1 -> intent.selectStartPos?.let {
                        _effects.tryEmit(ReadBookEffect.TextActionAloudSelect(it.copy()))
                    } ?: _effects.tryEmit(ReadBookEffect.TextActionSpeak(intent.text))
                    else -> _effects.tryEmit(ReadBookEffect.TextActionSpeak(intent.text))
                }
            }

            is ReadBookIntent.TextActionBookmark -> {
                _uiState.update {
                    it.copy(
                        menuState = ReadBookMenuState(),
                        activeSheet = ReadBookSheet.Bookmark(intent.bookmark),
                    )
                }
            }

            is ReadBookIntent.TextActionReplace -> {
                _effects.tryEmit(
                    ReadBookEffect.TextActionReplace(
                        text = intent.text,
                        bookName = ReadBook.book?.name,
                        bookSourceUrl = ReadBook.bookSource?.bookSourceUrl,
                    )
                )
            }

            is ReadBookIntent.OpenAddTtsPronounce -> {
                _uiState.update { it.copy(activeDialog = ReadBookDialog.AddTtsPronounce(intent.word)) }
            }

            is ReadBookIntent.SaveTtsPronounce -> {
                viewModelScope.launch(IO) {
                    val rule = io.legado.app.data.entities.TtsWordReplace(
                        ruleName = "Phát âm: ${intent.pattern.take(20)}",
                        pattern = intent.pattern,
                        replacement = intent.replacement,
                        isEnabled = true,
                        isRegex = false,
                    )
                    appDb.ttsWordReplaceDao.insert(rule)
                    _effects.tryEmit(ReadBookEffect.ShowToast("Đã thêm phát âm: ${intent.pattern} -> ${intent.replacement}"))
                }
            }

            is ReadBookIntent.QuickCleanSpam -> {
                _uiState.update { it.copy(activeDialog = ReadBookDialog.ConfirmQuickCleanSpam(intent.text)) }
            }

            is ReadBookIntent.SaveQuickCleanSpam -> {
                viewModelScope.launch(IO) {
                    val currentBook = ReadBook.book
                    val scopes = if (intent.isGlobal) null else {
                        val s = mutableListOf<String>()
                        currentBook?.name?.let { s.add(it) }
                        ReadBook.bookSource?.bookSourceUrl?.let { s.add(it) }
                        s.joinToString(";").ifBlank { null }
                    }
                    val rule = io.legado.app.data.entities.ReplaceRule(
                        name = "Lọc rác: ${intent.text.take(15)}",
                        pattern = intent.text,
                        replacement = "",
                        scope = scopes,
                        scopeTitle = false,
                        scopeContent = true,
                        isEnabled = true,
                        isRegex = false,
                    )
                    appDb.replaceRuleDao.insert(rule)
                    ReadBook.loadContent(resetPageOffset = false)
                    _effects.tryEmit(ReadBookEffect.ShowToast("Đã thêm quy tắc lọc rác và làm mới trang"))
                }
            }

            is ReadBookIntent.TextActionSearchContent -> {
                _uiState.update { it.copy(searchContentQuery = intent.text) }
                ReadBook.book?.bookUrl?.let { bookUrl ->
                    _effects.tryEmit(ReadBookEffect.OpenSearchActivity(intent.text, bookUrl))
                }
            }

            is ReadBookIntent.TextActionDict -> {
                _uiState.update { it.copy(activeSheet = ReadBookSheet.Dict(intent.text)) }
            }

            is ReadBookIntent.OpenAiTextClean -> {
                openAiTextClean(
                    text = intent.text,
                    chapterIndex = intent.chapterIndex,
                    chapterPosition = intent.chapterPosition,
                )
            }

            is ReadBookIntent.RetryAiTextClean -> retryAiTextClean()
            is ReadBookIntent.ConfirmAiTextClean -> confirmAiTextClean()

            is ReadBookIntent.OpenAiTextRewrite -> {
                openAiTextRewrite(
                    text = intent.text,
                    chapterIndex = intent.chapterIndex,
                    chapterPosition = intent.chapterPosition,
                )
            }

            is ReadBookIntent.ApplySimulatedReading -> {
                ReadBook.clearTextChapter()
                execute {
                    ReadBook.book?.let { initBook(it) }
                }
            }

            is ReadBookIntent.PageAnimChanged -> {
                _effects.tryEmit(ReadBookEffect.PageAnimChanged)
            }

            is ReadBookIntent.DownloadChapters -> {
                _effects.tryEmit(ReadBookEffect.DownloadChapters(intent.start, intent.end))
            }

            is ReadBookIntent.SaveChapterContent -> {
                ReadBook.book?.let {
                    saveContent(it, intent.content, intent.chapterIndex)
                }
            }

            is ReadBookIntent.OnResume -> handleOnResume()
            is ReadBookIntent.OnPause -> handleOnPause()
            is ReadBookIntent.OnDispose -> handleOnDispose()
            is ReadBookIntent.CloseReadBook -> closeReadBook(intent.keepReadAloud)
            is ReadBookIntent.OpenBooksDirPicker -> requestBooksDirPicker(reloadChapterList = false)
            is ReadBookIntent.BooksDirSelected -> onBooksDirSelected(intent.uri)
        }
    }

    // --- Lifecycle handlers (migrated from ReadBookController) ---

    private fun handleOnResume() {
        // Read time tracking
        ReadBook.isUiActive = true
        ReadBook.startReadSession()

        val dictionaryRevision = quickDictionaryGateway.currentRevision
        if (dictionaryRevision != observedQuickDictionaryRevision) {
            observedQuickDictionaryRevision = dictionaryRevision
            ReadBook.book?.let { book ->
                TranslationManager.clearChapterState(
                    bookUrl = book.bookUrl,
                    chapterIndex = ReadBook.durChapterIndex,
                )
                ReadBook.loadContent(
                    index = ReadBook.durChapterIndex,
                    resetPageOffset = false,
                )
            }
        }

        // Web book progress sync
        ReadBook.webBookProgress?.let {
            ReadBook.setProgress(it)
            ReadBook.webBookProgress = null
        }

        // View-layer operations via effects
        _effects.tryEmit(ReadBookEffect.UpSystemUiVisibility)
        _effects.tryEmit(ReadBookEffect.UpTime)
        _effects.tryEmit(ReadBookEffect.UpScreenTimeOut)

        // Activity-level operations
        _effects.tryEmit(ReadBookEffect.RegisterTimeBatteryReceiver)
        _effects.tryEmit(ReadBookEffect.RegisterNetworkListener)
    }

    private var justInitData = false

    private fun handleOnPause() {
        backupJob?.cancel()
        _effects.tryEmit(ReadBookEffect.StopAutoPage)

        // Read time tracking
        ReadBook.isUiActive = false
        ReadBook.saveRead()
        if (!BaseReadAloudService.isPlay()) {
            ReadBook.stopAutoSaveSession()
            ReadBook.commitReadSession()
        }
        ReadBook.cancelPreDownloadTask()

        // View-layer
        _effects.tryEmit(ReadBookEffect.UpSystemUiVisibility)

        // Activity-level operations
        _effects.tryEmit(ReadBookEffect.UnregisterTimeBatteryReceiver)
        _effects.tryEmit(ReadBookEffect.UnregisterNetworkListener)

        if (!BuildConfig.DEBUG) {
            if (ReadConfig.syncBookProgressPlus) {
                ReadBook.syncProgress()
            } else {
                ReadBook.uploadProgress()
            }
            _effects.tryEmit(ReadBookEffect.BackupNow)
        }
        justInitData = false
    }

    private fun handleOnDispose() {
        backupJob?.cancel()
        ReadBook.cancelPreDownloadTask()
    }

    private fun showSpeakEngineConfig() {
        loadTtsEngineItems {
            _uiState.update { it.copy(activeSheet = ReadBookSheet.SpeakEngineConfig) }
        }
    }

    private fun loadTtsEngineItems(onSuccess: (() -> Unit)? = null) {
        execute {
            buildList {
                add(ReadBookTtsEngineItem(context.getString(R.string.system_tts), null))
                sysEngines.forEach { engine ->
                    add(
                        ReadBookTtsEngineItem(
                            title = engine.label,
                            value = GSON.toJson(SelectItem(engine.label, engine.name)),
                        )
                    )
                }
                LocalTtsModelRegistry(context).list().forEach { model ->
                    model.voices.forEach { voice ->
                        add(
                            ReadBookTtsEngineItem(
                                title = "${model.name} · ${voice.name}",
                                value = model.engineValue(voice.id),
                                localModelId = model.id,
                            )
                        )
                    }
                }
                appDb.httpTTSDao.all.forEach { httpTts ->
                    add(
                        ReadBookTtsEngineItem(
                            title = httpTts.name,
                            value = httpTts.id.toString(),
                            loginUrl = httpTts.loginUrl,
                        )
                    )
                }
            }
        }.onSuccess { items ->
            _uiState.update {
                it.copy(
                    ttsEngineItems = items.toImmutableList(),
                    selectedTtsEngine = ReadAloud.ttsEngine,
                )
            }
            onSuccess?.invoke()
        }
    }

    private fun importHttpTtsSource(text: String) {
        _uiState.update {
            it.copy(httpTtsImportState = BaseImportUiState.Loading)
        }
        execute {
            val list = importHttpTtsSourceAwait(text.trim())
            val items = list.map { httpTTS ->
                val old = appDb.httpTTSDao.get(httpTTS.id)
                val status = when {
                    old == null -> ImportStatus.New
                    httpTTS.lastUpdateTime > old.lastUpdateTime -> ImportStatus.Update
                    else -> ImportStatus.Existing
                }
                ImportItemWrapper(
                    data = httpTTS,
                    oldData = old,
                    status = status,
                    isSelected = status != ImportStatus.Existing,
                )
            }
            if (items.isEmpty()) {
                throw NoStackTraceException(context.getString(R.string.wrong_format))
            }
            BaseImportUiState.Success(
                source = text,
                items = items,
            )
        }.onSuccess { importState ->
            _uiState.update {
                it.copy(httpTtsImportState = importState)
            }
        }.onError {
            AppLog.put("导入朗读引擎失败\n${it.localizedMessage}", it, true)
            _uiState.update { state ->
                state.copy(
                    httpTtsImportState = BaseImportUiState.Error(
                        it.localizedMessage ?: context.getString(R.string.wrong_format)
                    )
                )
            }
        }
    }

    private suspend fun importHttpTtsSourceAwait(text: String): List<HttpTTS> {
        return when {
            text.isHttpTtsImportUri() -> {
                val src = Uri.parse(text).getQueryParameter("src")
                    ?: throw NoStackTraceException(context.getString(R.string.wrong_format))
                importHttpTtsSourceAwait(src)
            }
            text.isJsonObject() -> listOf(HttpTTS.fromJson(text).getOrThrow())
            text.isJsonArray() -> HttpTTS.fromJsonArray(text).getOrThrow()
            text.isDataUrl() -> {
                val data = AppPattern.dataUriRegex.find(text)?.groupValues?.getOrNull(1)
                    ?: throw NoStackTraceException(context.getString(R.string.wrong_format))
                val body = Base64.decode(data, Base64.DEFAULT).toString(Charsets.UTF_8)
                importHttpTtsSourceAwait(body)
            }
            text.isAbsUrl() -> {
                val body = okHttpClient.newCallResponseBody {
                    if (text.endsWith("#requestWithoutUA")) {
                        url(text.substringBeforeLast("#requestWithoutUA"))
                        header(AppConst.UA_NAME, "null")
                    } else {
                        url(text)
                    }
                }.decompressed().text()
                importHttpTtsSourceAwait(body)
            }
            else -> throw NoStackTraceException(context.getString(R.string.wrong_format))
        }
    }

    private fun cancelHttpTtsImport() {
        _uiState.update {
            it.copy(
                httpTtsImportState = BaseImportUiState.Idle,
                activeSheet = ReadBookSheet.SpeakEngineConfig,
            )
        }
    }

    private fun toggleHttpTtsImportSelection(index: Int) {
        val importState = _uiState.value.httpTtsImportState
            as? BaseImportUiState.Success<HttpTTS> ?: return
        if (index !in importState.items.indices) return
        val items = importState.items.toMutableList()
        val item = items[index]
        items[index] = item.copy(isSelected = !item.isSelected)
        _uiState.update {
            it.copy(httpTtsImportState = importState.copy(items = items))
        }
    }

    private fun toggleHttpTtsImportAll(isSelected: Boolean) {
        val importState = _uiState.value.httpTtsImportState
            as? BaseImportUiState.Success<HttpTTS> ?: return
        _uiState.update {
            it.copy(
                httpTtsImportState = importState.copy(
                    items = importState.items.map { item ->
                        item.copy(isSelected = isSelected)
                    }
                )
            )
        }
    }

    private fun updateHttpTtsImportItem(index: Int, httpTTS: HttpTTS) {
        val importState = _uiState.value.httpTtsImportState
            as? BaseImportUiState.Success<HttpTTS> ?: return
        if (index !in importState.items.indices) return
        val items = importState.items.toMutableList()
        items[index] = items[index].copy(data = httpTTS)
        _uiState.update {
            it.copy(
                httpTtsImportState = importState.copy(
                    items = items,
                    version = importState.version + 1,
                )
            )
        }
    }

    private fun saveImportedHttpTts() {
        val importState = _uiState.value.httpTtsImportState
            as? BaseImportUiState.Success<HttpTTS> ?: return
        val selected = importState.items
            .filter { it.isSelected }
            .map { it.data }
        if (selected.isEmpty()) return
        execute {
            val resultingIds = appDb.httpTTSDao.all.map(HttpTTS::id).toSet() +
                selected.map(HttpTTS::id)
            accountEntitlementUseCase.requireTtsModelCountAllowed(resultingIds.size)
            appDb.httpTTSDao.insert(*selected.toTypedArray())
        }.onSuccess {
            loadTtsEngineItems()
            _uiState.update {
                it.copy(
                    httpTtsImportState = BaseImportUiState.Idle,
                    activeSheet = ReadBookSheet.SpeakEngineConfig,
                )
            }
            _effects.tryEmit(ReadBookEffect.ShowToast(context.getString(R.string.success)))
        }.onError {
            AppLog.put("保存朗读引擎失败\n${it.localizedMessage}", it, true)
            _uiState.update { state ->
                state.copy(
                    httpTtsImportState = BaseImportUiState.Error(
                        it.localizedMessage ?: context.getString(R.string.wrong_format)
                    )
                )
            }
        }
    }

    private fun installedUserLocalTtsModelCount(): Int = LocalTtsModelRegistry(context)
        .list()
        .count { it.id != LocalTtsModelRegistry.BUNDLED_DEBUG_ID }

    private fun exportHttpTtsJson(): String {
        return GSON.toJson(appDb.httpTTSDao.all)
    }

    private fun computeSpeakEngineName(): String {
        val ttsEngine = ReadAloud.ttsEngine
            ?: return context.getString(R.string.system_tts)
        parseLocalTtsEngine(ttsEngine)?.let { reference ->
            LocalTtsModelRegistry(context).get(reference.modelId)?.let { model ->
                val voice = model.voices.firstOrNull { it.id == reference.voiceId }
                return "${model.name} · ${voice?.name ?: reference.voiceId}"
            }
        }
        if (StringUtils.isNumeric(ttsEngine)) {
            return appDb.httpTTSDao.getName(ttsEngine.toLong())
                ?: context.getString(R.string.system_tts)
        }
        return GSON.fromJsonObject<SelectItem<String>>(ttsEngine)
            .getOrNull()?.title
            ?: context.getString(R.string.system_tts)
    }

    /**
     * Called from the network changed listener (registered by route).
     */
    fun onNetworkChanged() {
        if (ReadConfig.syncBookProgressPlus && NetworkUtils.isAvailable() && !justInitData) {
            ReadBook.syncProgress(newProgressAction = { progress ->
                sureNewProgress(progress)
            })
        }
    }

    /**
     * Start the auto-backup job (called on page change).
     */
    fun startBackupJob() {
        backupJob?.cancel()
        backupJob = viewModelScope.launch(IO) {
            delay(5 * 60 * 1000) // 5 minutes
            ReadBook.book?.let { book ->
                uploadBookProgress(book)
                coroutineContext.ensureActive()
                _effects.tryEmit(ReadBookEffect.BackupNow)
            }
        }
    }

    private var backupJob: Job? = null

    private fun handleChangeSource() {
        viewModelScope.launch {
            if (ReadConfig.defaultSourceChangeAll) {
                _uiState.update { it.copy(activeSheet = ReadBookSheet.ChangeBookSource) }
            } else {
                val book = ReadBook.book ?: return@launch
                val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, ReadBook.durChapterIndex)
                    ?: return@launch
                _uiState.update {
                    it.copy(
                        activeSheet = ReadBookSheet.ChangeChapterSource(
                            chapter.index, chapter.title
                        )
                    )
                }
            }
        }
    }

    private fun handleChapterChangeSource() {
        viewModelScope.launch {
            val book = ReadBook.book ?: return@launch
            val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, ReadBook.durChapterIndex)
                ?: return@launch
            _uiState.update {
                it.copy(
                    activeSheet = ReadBookSheet.ChangeChapterSource(
                        chapter.index, chapter.title
                    )
                )
            }
        }
    }

    private fun handleAddBookmark() {
        viewModelScope.launch(IO) {
            val book = ReadBook.book ?: return@launch
            val chapter = ReadBook.curTextChapter ?: return@launch
            val page = chapter.pages.getOrNull(ReadBook.durPageIndex) ?: return@launch
            val bookmark = Bookmark(
                bookName = book.name,
                bookAuthor = book.author,
                chapterIndex = chapter.chapter.index,
                chapterName = chapter.title,
                chapterPos = ReadBook.durPageIndex,
                bookText = page.text,
                content = "",
            )
            withContext(Main) {
                _uiState.update {
                    it.copy(
                        menuState = ReadBookMenuState(),
                        activeSheet = ReadBookSheet.Bookmark(bookmark),
                    )
                }
            }
        }
    }

    // --- ReadBook.CallBack Implementation ---

    override fun upMenuView() {
        _uiState.update { syncFromReadBook(it) }
    }

    override fun loadChapterList(book: Book) {
        ReadBook.upMsg(context.getString(R.string.toc_updateing))
        doLoadChapterList(book)
    }

    override fun upContent(
        relativePosition: Int,
        resetPageOffset: Boolean,
        success: (() -> Unit)?
    ) {
        _uiState.update { syncFromReadBook(it) }
        scheduleCurrentChapterTitleTranslation()
        scheduleBookNameTranslation()
        scheduleBookSourceTranslation()
        _effects.tryEmit(
            ReadBookEffect.UpContent(relativePosition, resetPageOffset, success)
        )
    }

    override suspend fun upContentAwait(
        relativePosition: Int,
        resetPageOffset: Boolean,
        success: (() -> Unit)?
    ) {
        withContext(Main.immediate) {
            _uiState.update { syncFromReadBook(it) }
            scheduleCurrentChapterTitleTranslation()
            scheduleBookNameTranslation()
            scheduleBookSourceTranslation()
            _effects.tryEmit(
                ReadBookEffect.UpContent(relativePosition, resetPageOffset, success)
            )
        }
    }

    override fun pageChanged() {
        _uiState.update { syncFromReadBook(it) }
        _effects.tryEmit(ReadBookEffect.PageChanged)
    }

    override fun contentLoadFinish() {
        _uiState.update { syncFromReadBook(it).copy(isInitFinish = true) }
        scheduleCurrentChapterTitleTranslation()
        scheduleBookNameTranslation()
        scheduleBookSourceTranslation()
        _effects.tryEmit(ReadBookEffect.ContentLoadFinish)
        maybeStartAutoTranslationQueue()
        maybeStartAutoRewriteQueue()
    }

    override fun upPageAnim(upRecorder: Boolean) {
        _effects.tryEmit(ReadBookEffect.UpPageAnim(upRecorder))
    }

    override fun notifyBookChanged() {
        _uiState.update { syncFromReadBook(it) }
        if (!ReadBook.inBookshelf) {
            removeFromBookshelf { _effects.tryEmit(ReadBookEffect.Finish) }
        }
    }

    override fun sureNewProgress(progress: BookProgress) {
        _uiState.update {
            it.copy(activeDialog = ReadBookDialog.ConfirmRestoreProgress(progress))
        }
    }

    override fun cancelSelect() {
        _effects.tryEmit(ReadBookEffect.CancelSelect)
    }

    // LayoutProgressListener
    override fun onLayoutPageCompleted(index: Int, page: TextPage) {
        _uiState.update { syncFromReadBook(it) }
        _effects.tryEmit(ReadBookEffect.LayoutPageCompleted(index, page))
    }

    override fun onLayoutCompleted() {
        _uiState.update { syncFromReadBook(it) }
    }

    override fun onLayoutException(e: Throwable) {
        // no-op: ReadView handles this internally
    }

    // --- EventBus Bridge ---

    private inline fun <reified T> eventFlow(tag: String) = callbackFlow {
        val obs = androidx.lifecycle.Observer<T> { trySend(it) }
        com.jeremyliao.liveeventbus.LiveEventBus.get<T>(tag).observeForever(obs)
        awaitClose {
            com.jeremyliao.liveeventbus.LiveEventBus.get<T>(tag).removeObserver(obs)
        }
    }

    private inline fun <reified T> eventFlowSticky(tag: String) = callbackFlow {
        val obs = androidx.lifecycle.Observer<T> { trySend(it) }
        com.jeremyliao.liveeventbus.LiveEventBus.get<T>(tag).observeStickyForever(obs)
        awaitClose {
            com.jeremyliao.liveeventbus.LiveEventBus.get<T>(tag).removeObserver(obs)
        }
    }

    private fun collectEventBus() {
        viewModelScope.launch {
            eventFlow<String>(EventBus.TIME_CHANGED).collect { time ->
                _uiState.update { it.copy(time = time) }
                _effects.tryEmit(ReadBookEffect.UpTime)
            }
        }
        viewModelScope.launch {
            eventFlow<Int>(EventBus.BATTERY_CHANGED).collect { level ->
                _uiState.update { it.copy(battery = level) }
                _effects.tryEmit(ReadBookEffect.UpBattery(level))
            }
        }
        viewModelScope.launch {
            eventFlow<ArrayList<Int>>(EventBus.UP_CONFIG).collect { values ->
                _uiState.update {
                    it.copy(styleConfig = buildStyleConfig())
                }
                // Convert legacy integer codes to ConfigUpdateAction set
                val actions = values.mapNotNull { code ->
                    when (code) {
                        0 -> ConfigUpdateAction.UpdateSystemUi
                        1 -> ConfigUpdateAction.UpdateBackground
                        2 -> ConfigUpdateAction.UpdateStyle
                        3 -> ConfigUpdateAction.UpdateBackgroundAlpha
                        4 -> ConfigUpdateAction.UpdatePageSlopSquare
                        5 -> ConfigUpdateAction.ReloadContent
                        6 -> ConfigUpdateAction.UpdateContent
                        8 -> ConfigUpdateAction.UpdateChapterStyle
                        9 -> ConfigUpdateAction.InvalidateTextPage
                        10 -> ConfigUpdateAction.UpdateLayout
                        11 -> ConfigUpdateAction.SubmitRenderTask
                        12 -> ConfigUpdateAction.RelayoutContent
                        else -> null
                    }
                }.toSet()
                if (actions.isNotEmpty()) {
                    emitEffectWhenSubscribed(ReadBookEffect.UpdateReadViewConfig(actions))
                }
            }
        }
        viewModelScope.launch {
            eventFlow<Int>(EventBus.ALOUD_STATE).collect { state ->
                _uiState.update {
                    it.copy(
                        isReadAloudRunning = state != Status.STOP,
                        isReadAloudPaused = state == Status.PAUSE,
                    )
                }
                if (state == Status.STOP || state == Status.PAUSE) {
                    _readAloudProgress.value = null
                    _effects.tryEmit(ReadBookEffect.UpAloudState)
                }
                if (state == Status.PAUSE) {
                    _effects.tryEmit(
                        ReadBookEffect.ShowToast(context.getString(R.string.read_aloud_pause))
                    )
                }
            }
        }
        viewModelScope.launch {
            eventFlow<Int>(EventBus.READ_ALOUD_DS).collect { minute ->
                _uiState.update { it.copy(readAloudTtsTimer = minute.coerceAtLeast(0)) }
            }
        }
        viewModelScope.launch {
            @Suppress("UNCHECKED_CAST")
            eventFlow<List<SearchResult>>(EventBus.SEARCH_RESULT).collect { results ->
                _uiState.update { it.copy(searchResultList = results.toImmutableList()) }
            }
        }
        viewModelScope.launch {
            eventFlow<Boolean>(EventBus.UP_SEEK_BAR).collect {
                _uiState.update { syncFromReadBook(it) }
                _effects.tryEmit(ReadBookEffect.UpSeekBar)
            }
        }
        viewModelScope.launch {
            eventFlow<Boolean>(EventBus.REFRESH_BOOK_CONTENT).collect {
                _effects.tryEmit(ReadBookEffect.RefreshBookContent)
            }
        }
        viewModelScope.launch {
            eventFlow<Boolean>(EventBus.MEDIA_BUTTON).collect { play ->
                if (play) {
                    _effects.tryEmit(ReadBookEffect.ToggleReadAloud)
                } else {
                    ReadBook.readAloud(!BaseReadAloudService.pause)
                }
            }
        }
        viewModelScope.launch {
            eventFlowSticky<Int>(EventBus.TTS_PROGRESS).collect { chapterStart ->
                updateReadAloudProgress(chapterStart)
            }
        }
    }

    private fun updateReadAloudProgress(chapterStart: Int) {
        val localPlaying = ReadAloud.isLocalSessionRunning && !ReadAloud.isLocalSessionPaused
        if ((BaseReadAloudService.isPlay() || localPlaying) && chapterStart > 0) {
            _readAloudProgress.value = chapterStart
        }
    }

    private fun collectReadPreferences() {
        viewModelScope.launch {
            var previous: ReadPreferences? = null
            readSettingsRepository.preferences.collect { preferences ->
                val old = previous
                previous = preferences
                ReadConfig.syncReadPreferences(preferences)
                ReadBookConfig.readMenuPaletteStyle = preferences.readMenuPaletteStyle
                _readPreferences.value = preferences
                _uiState.update { syncFromReadBook(it) }
                if (!preferences.hasMenuClickArea()) {
                    ReadConfig.detectClickArea()
                    readSettingsRepository.setClickAction(PreferKey.clickActionMC, 0)
                }
                if (old != null && old.keepLight != preferences.keepLight) {
                    _effects.tryEmit(ReadBookEffect.UpScreenTimeOut)
                }
                if (old != null && old.screenOrientation != preferences.screenOrientation) {
                    _effects.tryEmit(ReadBookEffect.SetOrientation)
                }
            }
        }
    }

    private suspend fun syncReadPreferencesSnapshot() {
        val preferences = readSettingsRepository.preferences.first()
        ReadConfig.syncReadPreferences(preferences)
        _readPreferences.value = preferences
    }

    private fun collectReadAloudPreferences() {
        viewModelScope.launch {
            readAloudSettingsRepository.preferences.collect { prefs ->
                _uiState.update {
                    it.copy(
                        readAloudIgnoreAudioFocus = prefs.ignoreAudioFocus,
                        readAloudPauseOnPhoneCall = prefs.pauseReadAloudWhilePhoneCalls,
                        readAloudWakeLock = prefs.readAloudWakeLock,
                        readAloudMediaButtonPerNext = prefs.mediaButtonPerNext,
                        readAloudByPage = prefs.readAloudByPage,
                        readAloudSystemMediaCompat = prefs.systemMediaControlCompatibilityChange,
                        readAloudStreamAudio = prefs.streamReadAloudAudio,
                        readAloudTtsFollowSys = prefs.ttsFollowSys,
                        readAloudTtsSpeechRate = prefs.ttsSpeechRate,
                        readAloudTtsPitch = prefs.ttsPitch,
                        readAloudTtsTimer = prefs.ttsTimer,
                        readAloudTtsBgmEnabled = ReadConfig.ttsBgmEnabled,
                        readAloudTtsBgmVolume = ReadConfig.ttsBgmVolume,
                    )
                }
            }
        }
    }

    private fun toggleReadAloudPause() {
        if (_uiState.value.isReadAloudPaused) {
            ReadAloud.resume(context)
            _uiState.update { it.copy(isReadAloudPaused = false) }
        } else {
            ReadAloud.pause(context)
            _uiState.update { it.copy(isReadAloudPaused = true) }
        }
    }

    private fun setReadAloudTtsTimer(value: Int) {
        val timer = PlaybackTimer.normalize(value)
        ReadAloud.setTimer(context, timer)
        viewModelScope.launch { readAloudSettingsRepository.setTtsTimer(timer) }
        _uiState.update { it.copy(readAloudTtsTimer = timer) }
    }

    private fun setReadAloudTtsSpeechRate(value: Int) {
        viewModelScope.launch {
            readAloudSettingsRepository.setTtsSpeechRate(value)
            ReadAloud.upTtsSpeechRate(context)
        }
        _uiState.update { it.copy(readAloudTtsSpeechRate = value) }
    }

    private fun setReadAloudTtsPitch(value: Int) {
        viewModelScope.launch {
            readAloudSettingsRepository.setTtsPitch(value)
            ReadAloud.upTtsPitch(context)
        }
        _uiState.update { it.copy(readAloudTtsPitch = value) }
    }

    fun setFontFolder(value: String) {
        viewModelScope.launch {
            readSettingsRepository.setFontFolder(value)
        }
    }

    private fun ReadPreferences.hasMenuClickArea(): Boolean {
        return clickActionTL * clickActionTC * clickActionTR *
                clickActionML * clickActionMC * clickActionMR *
                clickActionBL * clickActionBC * clickActionBR == 0
    }

    // --- State Sync ---

    private fun buildStyleConfig(): ReadBookStyleConfig {
        val config = ReadBookConfig
        val actualConfig = config.config
        val dur = config.durConfig
        return ReadBookStyleConfig(
            styleSelect = config.styleSelect,
            styleName = dur.name.ifBlank { context.getString(R.string.text) },
            bgAlpha = config.bgAlpha.toFloat(),
            bgType = dur.bgType,
            bgStr = dur.bgStr,
            darkStatusIcon = dur.getDarkStatusIcon(),
            bgTypeNight = dur.bgTypeNight,
            bgStrNight = dur.bgStrNight,
            darkStatusIconNight = dur.getDarkStatusIconNight(),
            bgTypeEInk = dur.bgTypeEInk,
            bgStrEInk = dur.bgStrEInk,
            darkStatusIconEInk = dur.getDarkStatusIconEInk(),
            textSize = config.textSize,
            textColor = dur.getTextColor(),
            textColorNight = dur.getTextColorNight(),
            textColorEInk = dur.getTextColorEInk(),
            textFont = config.textFont,
            titleFont = config.titleFont,
            pageAnim = actualConfig.getPageAnim(),
            pageAnimEInk = actualConfig.getPageAnimEInk(),
            shareLayout = config.shareLayout,
            configCount = config.configList.size,
        )
    }

    private fun syncFromReadBook(current: ReadBookUiState): ReadBookUiState {
        val book = ReadBook.book
        val textChapter = ReadBook.curTextChapter
        val rawChapterTitle = textChapter?.title.orEmpty()
        val titleKey = book?.let {
            DynamicChapterTitleKey(
                bookUrl = it.bookUrl,
                chapterIndex = textChapter?.chapter?.index ?: ReadBook.durChapterIndex,
                rawTitle = rawChapterTitle,
                dictionaryRevision = quickDictionaryGateway.currentRevision,
            )
        }
        return current.copy(
            book = book,
            bookSource = ReadBook.bookSource,
            dynamicSourceDisplayName = dynamicSourceDisplayName,
            bookName = ReadBook.dynamicBookName ?: book?.name ?: "",
            chapterName = dynamicChapterTitle
                ?.takeIf { dynamicChapterTitleKey == titleKey }
                ?: rawChapterTitle,
            chapterUrl = textChapter?.chapter?.url ?: "",
            chapterSize = ReadBook.chapterSize,
            durChapterIndex = ReadBook.durChapterIndex,
            durChapterPos = ReadBook.durChapterPos,
            durPageIndex = ReadBook.durPageIndex,
            isLocalBook = ReadBook.isLocalBook,
            msg = ReadBook.msg,
            curTextChapter = textChapter,
            seekProgress = calculateSeekProgress(),
            seekMax = calculateSeekMax(),
            replaceRuleEnabled = book?.getUseReplaceRule() ?: false,
            effectiveReplaceCount = textChapter?.effectiveReplaceRules?.size ?: 0,
            effectiveContentProcessCount = textChapter?.effectiveContentProcesses?.size ?: 0,
            translationMode = book?.getTranslationMode() ?: false,
            readerContentMode = book?.getReaderContentMode(providerReaderContentMode())
                ?: ReaderContentMode.RAW,
            availableReaderContentModes = availableReaderContentModes().toImmutableList(),
            isLocalTxt = book?.isLocalTxt == true,
            isEpub = book?.isEpub == true,
            useReplaceRule = book?.getUseReplaceRule() ?: false,
            reSegment = book?.getReSegment() ?: false,
            delRubyTag = book?.getDelTag(Book.rubyTag) ?: false,
            delHTag = book?.getDelTag(Book.hTag) ?: false,
            sameTitleRemoved = textChapter?.sameTitleRemoved ?: false,
            isReadingProgressSyncConfigured = isReadingProgressSyncConfigured(),
            styleConfig = buildStyleConfig(),
            menuConfig = ReadMenuConfig(
                titleBarIconPosition = ReadBookConfig.titleBarIconPosition,
                showTitleBarIcons = ReadBookConfig.showTitleBarIcons,
                readMenuFloatingBottomBar = ReadBookConfig.readMenuFloatingBottomBar,
                readMenuBottomCornerRadius = ReadBookConfig.readMenuBottomCornerRadius,
                readMenuIconItemsPerRow = ReadBookConfig.readMenuIconItemsPerRow,
                readMenuIconRowCount = ReadBookConfig.readMenuIconRowCount,
                readMenuBorderWidth = ReadBookConfig.readMenuBorderWidth,
                readMenuBorderColor = ReadBookConfig.readMenuBorderColor,
                readMenuBorderColorNight = ReadBookConfig.readMenuBorderColorNight,
                readMenuTextColor = ReadBookConfig.readMenuTextColor,
                readMenuTextColorNight = ReadBookConfig.readMenuTextColorNight,
                readMenuBlurAlpha = ReadBookConfig.readMenuBlurAlpha,
                readMenuBlurColor = ReadBookConfig.readMenuBlurColor,
                readMenuBlurColorNight = ReadBookConfig.readMenuBlurColorNight,
                readMenuPaletteStyle = ReadBookConfig.readMenuPaletteStyle,
                readMenuBlurRadius = ReadBookConfig.readMenuBlurRadius,
                readMenuLensRadius = ReadBookConfig.readMenuLensRadius,
                readMenuTopBarBlurMode = ReadBookConfig.readMenuTopBarBlurMode,
                readMenuBottomBarBlurMode = ReadBookConfig.readMenuBottomBarBlurMode,
                readMenuTopBarLiquidGlassButtons = ReadBookConfig.readMenuTopBarLiquidGlassButtons,
                readMenuTopBarTitleCapsule = ReadBookConfig.readMenuTopBarTitleCapsule,
                readMenuBottomBarLiquidGlassButtons = ReadBookConfig.readMenuBottomBarLiquidGlassButtons,
                readMenuTopBarBlurStyle = ReadBookConfig.readMenuTopBarBlurStyle,
                readMenuBottomBarBlurStyle = ReadBookConfig.readMenuBottomBarBlurStyle,
                readMenuIconStyle = ReadBookConfig.readMenuIconStyle,
                readMenuIconShowText = ReadBookConfig.readMenuIconShowText,
                readSliderMode = ReadBookConfig.readSliderMode,
                titleBarCustomIcons = ReadBookConfig.titleBarCustomIcons.toImmutableMap(),
                readMenuCustomIcons = ReadBookConfig.readMenuCustomIcons.toImmutableMap(),
                titleBarButtons = current.menuConfig.titleBarButtons,
                bottomBarButtons = current.menuConfig.bottomBarButtons,
                showBrightnessView = ReadBookConfig.showBrightnessView,
                brightnessVwPos = ReadBookConfig.brightnessVwPos,
                readBrightness = ReadBookConfig.readBrightness,
                brightnessAuto = ReadBookConfig.brightnessAuto,
                showMenuIcon = ReadBookConfig.showMenuIcon,
            ),
        )
    }

    private fun scheduleCurrentChapterTitleTranslation() {
        val book = ReadBook.book ?: return
        val textChapter = ReadBook.curTextChapter ?: return
        val rawTitle = textChapter.title
        if (!TranslationConfig.dynamicUiTranslationEnabled || rawTitle.isBlank()) {
            dynamicChapterTitleJob?.cancel()
            dynamicChapterTitleKey = null
            dynamicChapterTitle = null
            return
        }
        val key = DynamicChapterTitleKey(
            bookUrl = book.bookUrl,
            chapterIndex = textChapter.chapter.index,
            rawTitle = rawTitle,
            dictionaryRevision = quickDictionaryGateway.currentRevision,
        )
        if (dynamicChapterTitleKey == key &&
            (dynamicChapterTitle != null || dynamicChapterTitleJob?.isActive == true)
        ) {
            return
        }
        dynamicChapterTitleJob?.cancel()
        dynamicChapterTitleKey = key
        dynamicChapterTitle = null
        dynamicChapterTitleJob = viewModelScope.launch(IO) {
            val translated = translateChapterUseCase.executeDynamicChapterTitle(
                scopeKey = "chapter-title:${book.bookUrl}",
                originalText = rawTitle,
                book = book,
                chapterIndex = textChapter.chapter.index,
                contextText = rawTitle,
            ).getOrElse { rawTitle }
            val currentChapter = ReadBook.curTextChapter
            val currentKey = currentChapter?.let {
                DynamicChapterTitleKey(
                    bookUrl = ReadBook.book?.bookUrl.orEmpty(),
                    chapterIndex = it.chapter.index,
                    rawTitle = it.title,
                    dictionaryRevision = quickDictionaryGateway.currentRevision,
                )
            }
            if (currentKey == key) {
                dynamicChapterTitle = translated
                ReadBook.setDynamicChapterTitle(book.bookUrl, textChapter.chapter.index, translated)
                _uiState.update { it.copy(chapterName = translated) }
                if (translated != rawTitle && ReadBook.curTextChapter?.title == rawTitle) {
                    // The title is part of TextChapterLayout, not merely the toolbar. Rebuild the
                    // current cached layout so the first page uses the translated title too.
                    withContext(Main.immediate) {
                        ReadBook.clearTextChapter()
                        ReadBook.loadContent(resetPageOffset = false)
                    }
                }
            }
        }
    }

    private fun scheduleBookNameTranslation() {
        val book = ReadBook.book ?: return
        val rawName = book.name
        if (!TranslationConfig.dynamicUiTranslationEnabled || !rawName.containsCjk()) {
            dynamicBookNameJob?.cancel()
            dynamicBookNameKey = null
            ReadBook.dynamicBookName = null
            return
        }
        val key = "${book.bookUrl}#$rawName#${quickDictionaryGateway.currentRevision}"
        if (dynamicBookNameKey == key &&
            (ReadBook.dynamicBookName != null || dynamicBookNameJob?.isActive == true)
        ) {
            return
        }
        dynamicBookNameJob?.cancel()
        dynamicBookNameKey = key
        dynamicBookNameJob = viewModelScope.launch(IO) {
            val translated = translateChapterUseCase.executeDynamicBookName(
                scopeKey = "reader-book-name:${book.bookUrl}",
                originalText = rawName,
                book = book,
            ).getOrElse { rawName }
            if (ReadBook.book?.bookUrl == book.bookUrl && dynamicBookNameKey == key) {
                if (translated != rawName) {
                    ReadBook.dynamicBookName = translated
                    withContext(Main.immediate) {
                        _uiState.update { it.copy(bookName = translated) }
                        ReadBook.loadContent(resetPageOffset = false)
                    }
                }
            }
        }
    }

    private fun scheduleBookSourceTranslation() {
        val source = ReadBook.bookSource ?: run {
            dynamicSourceNameJob?.cancel()
            dynamicSourceNameKey = null
            dynamicSourceDisplayName = null
            _uiState.update { it.copy(dynamicSourceDisplayName = null) }
            return
        }
        val rawName = source.bookSourceName
        if (!TranslationConfig.dynamicUiTranslationEnabled || !rawName.containsCjk()) {
            dynamicSourceNameJob?.cancel()
            dynamicSourceNameKey = null
            dynamicSourceDisplayName = null
            _uiState.update { it.copy(dynamicSourceDisplayName = null) }
            return
        }
        val key = "${source.bookSourceUrl}#$rawName#${quickDictionaryGateway.currentRevision}"
        if (dynamicSourceNameKey == key &&
            (dynamicSourceDisplayName != null || dynamicSourceNameJob?.isActive == true)
        ) {
            return
        }
        dynamicSourceNameJob?.cancel()
        dynamicSourceNameKey = key
        dynamicSourceNameJob = viewModelScope.launch(IO) {
            val translated = translateChapterUseCase.executeDynamicUiText(
                scopeKey = "reader-source-name:${source.bookSourceUrl}",
                originalText = rawName,
                book = ReadBook.book,
            ).getOrElse { rawName }
            if (ReadBook.bookSource?.bookSourceUrl == source.bookSourceUrl && dynamicSourceNameKey == key) {
                dynamicSourceDisplayName = translated
                withContext(Main.immediate) {
                    _uiState.update { it.copy(dynamicSourceDisplayName = translated) }
                }
            }
        }
    }

    private fun refreshButtonConfigs() {
        val titleBarButtons = loadButtonConfig(TITLE_BAR_ICON_PREFS, TITLE_BAR_ICON_KEY)
        val bottomBarButtons = loadButtonConfig(TOOL_BUTTON_PREFS, TOOL_BUTTON_KEY)
        _uiState.update {
            it.copy(
                menuConfig = it.menuConfig.copy(
                    titleBarButtons = titleBarButtons.toImmutableList(),
                    bottomBarButtons = bottomBarButtons.toImmutableList(),
                ),
            )
        }
    }

    private fun saveTitleBarButtonConfig(items: List<ReadBookButtonConfigItem>) {
        val normalized = normalizeButtonConfig(items)
        saveButtonConfig(TITLE_BAR_ICON_PREFS, TITLE_BAR_ICON_KEY, normalized)
        _uiState.update {
            it.copy(
                menuConfig = it.menuConfig.copy(
                    titleBarButtons = normalized.toImmutableList(),
                ),
            )
        }
    }

    private fun saveMenuButtonConfig(items: List<ReadBookButtonConfigItem>) {
        val normalized = normalizeButtonConfig(items)
        saveButtonConfig(TOOL_BUTTON_PREFS, TOOL_BUTTON_KEY, normalized)
        _uiState.update {
            it.copy(
                menuConfig = it.menuConfig.copy(
                    bottomBarButtons = normalized.toImmutableList(),
                ),
            )
        }
    }

    private fun loadButtonConfig(
        preferenceName: String,
        key: String,
    ): List<ReadBookButtonConfigItem> {
        val prefs = context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
        val raw = prefs.getString(key, null)
            ?.split(";")
            ?.mapNotNull { token ->
                val parts = token.split(",")
                val id = parts.getOrNull(0)?.takeIf { it in ReadBookButtonIds }
                val enabled = parts.getOrNull(1)?.toBooleanStrictOrNull()
                if (id != null && enabled != null) {
                    ReadBookButtonConfigItem(id, enabled)
                } else {
                    null
                }
            }
            ?: emptyList()

        return if (raw.isEmpty()) {
            ReadBookButtonIds.map { id ->
                ReadBookButtonConfigItem(
                    id = id,
                    enabled = id in DEFAULT_ENABLED_BUTTON_IDS ||
                            (preferenceName == TOOL_BUTTON_PREFS && id in DEFAULT_AI_TOOL_BUTTON_IDS),
                )
            }
        } else {
            normalizeButtonConfig(raw) { id ->
                preferenceName == TOOL_BUTTON_PREFS && id in DEFAULT_AI_TOOL_BUTTON_IDS
            }
        }
    }

    private fun saveButtonConfig(
        preferenceName: String,
        key: String,
        items: List<ReadBookButtonConfigItem>,
    ) {
        val value = items.joinToString(";") { "${it.id},${it.enabled}" }
        context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
            .edit()
            .putString(key, value)
            .apply()
    }

    private fun normalizeButtonConfig(
        items: List<ReadBookButtonConfigItem>,
        defaultEnabled: (String) -> Boolean = { false },
    ): List<ReadBookButtonConfigItem> {
        val seen = mutableSetOf<String>()
        val normalized = items.mapNotNull { item ->
            val id = item.id
            if (id in ReadBookButtonIds && seen.add(id)) {
                ReadBookButtonConfigItem(id, item.enabled)
            } else {
                null
            }
        }.toMutableList()
        ReadBookButtonIds.forEach { id ->
            if (seen.add(id)) {
                val item = ReadBookButtonConfigItem(id, defaultEnabled(id))
                if (id in DEFAULT_AI_TOOL_BUTTON_IDS && item.enabled) {
                    normalized.add(0, item)
                } else {
                    normalized.add(item)
                }
            }
        }
        return normalized
    }

    private fun calculateSeekProgress(): Int {
        return when (ReadConfig.progressBarBehavior) {
            "page" -> ReadBook.durPageIndex
            else -> ReadBook.durChapterIndex
        }
    }

    private fun calculateSeekMax(): Int {
        return when (ReadConfig.progressBarBehavior) {
            "page" -> (ReadBook.curTextChapter?.pages?.size ?: 1) - 1
            else -> ReadBook.chapterSize - 1
        }
    }

    // --- Business Logic (migrated from Activity / kept from old ViewModel) ---

    fun initReadBookConfig(intent: Intent) {
        val bookUrl = intent.getStringExtra("bookUrl")
        val book = when {
            bookUrl.isNullOrEmpty() -> appDb.bookDao.lastReadBook
            else -> appDb.bookDao.getBook(bookUrl)
        } ?: return
        ReadBook.upReadBookConfig(book)
    }

    fun initData(intent: Intent, success: (() -> Unit)? = null) {
        execute {
            syncReadPreferencesSnapshot()
            ReadBook.inBookshelf = intent.getBooleanExtra("inBookshelf", true)
            ReadBook.chapterChanged = intent.getBooleanExtra("chapterChanged", false)
            val bookUrl = intent.getStringExtra("bookUrl")
            val book = when {
                bookUrl.isNullOrEmpty() -> appDb.bookDao.lastReadBook
                else -> appDb.bookDao.getBook(bookUrl)
            } ?: ReadBook.book
            when {
                book != null -> initBook(book)
                else -> {
                    ReadBook.upMsg(context.getString(R.string.no_book))
                    AppLog.put("未找到书籍\nbookUrl:$bookUrl")
                }
            }
            val index = intent.getIntExtra("index", -1)
            val chapterPos = intent.getIntExtra("chapterPos", -1)
            if (index >= 0 && chapterPos >= 0) {
                ReadBook.saveCurrentBookProgress()
                openChapter(index, chapterPos)
            }
        }.onSuccess {
            success?.invoke()
        }.onError {
            val msg = context.getString(
                R.string.initialization_failed,
                it.localizedMessage.orEmpty(),
            )
            ReadBook.upMsg(msg)
            AppLog.put(msg, it)
        }.onFinally {
            ReadBook.saveRead()
        }
    }

    fun markJustInitData() {
        justInitData = true
    }

    private suspend fun initBook(book: Book) {
        val isSameBook = ReadBook.book?.bookUrl == book.bookUrl
        if (isSameBook) {
            ReadBook.upData(book)
        } else {
            ReadBook.resetData(book)
        }
        scheduleBookNameTranslation()
        _uiState.update { it.copy(isInitFinish = true) }
        if (!book.isLocal && book.tocUrl.isEmpty() && !loadBookInfo(book)) {
            return
        }
        if (book.isLocal && !checkLocalBookFileExist(book)) {
            return
        }
        val hasLegacyFileTitles = book.isEpub && withContext(IO) {
            appDb.bookChapterDao.getChapterList(book.bookUrl, 0, 5).any {
                it.title.endsWith(".xhtml", ignoreCase = true) || it.title.endsWith(".html", ignoreCase = true)
            }
        }
        if ((ReadBook.chapterSize == 0 || book.isLocalModified() || hasLegacyFileTitles) && !loadChapterListAwait(book)) {
            return
        }
        ReadBook.upMsg(null)

        if (!isSameBook) {
            ReadBook.loadContent(resetPageOffset = true) {
                ReadBook.bookSource?.let {
                    SourceCallBack.callBackBook(
                        SourceCallBack.START_READ,
                        it,
                        book,
                        ReadBook.curTextChapter?.chapter
                    )
                }
            }
        } else {
            ReadBook.loadOrUpContent {
                ReadBook.bookSource?.let {
                    SourceCallBack.callBackBook(
                        SourceCallBack.START_READ,
                        it,
                        book,
                        ReadBook.curTextChapter?.chapter
                    )
                }
            }
        }
        if (ReadBook.chapterChanged) {
            ReadBook.chapterChanged = false
        } else if (!(isSameBook && BaseReadAloudService.isRun) && ReadBook.inBookshelf) {
            if (ReadConfig.syncBookProgressPlus) {
                ReadBook.syncProgress({ progress -> sureNewProgress(progress) })
            } else {
                syncBookProgress(book)
            }
        }
        if (!book.isLocal && ReadBook.bookSource == null) {
            autoChangeSource(book.name, book.author)
            return
        }
    }

    private fun checkLocalBookFileExist(book: Book): Boolean {
        try {
            LocalBook.getBookInputStream(book)
            return true
        } catch (e: Throwable) {
            ReadBook.upMsg(context.getString(
                R.string.open_local_book_failed,
                e.localizedMessage.orEmpty(),
            ))
            if (e is SecurityException || e is FileNotFoundException) {
                if (!io.legado.app.help.permission.StoragePermissionUtils.hasStoragePermission(context)) {
                    io.legado.app.help.permission.StoragePermissionUtils.requestStoragePermission(context)
                } else {
                    requestBooksDirPicker(reloadChapterList = false)
                }
            }
            return false
        }
    }

    private suspend fun loadBookInfo(book: Book): Boolean {
        val source = ReadBook.bookSource ?: return true
        try {
            WebBook.getBookInfoAwait(source, book, canReName = false)
            return true
        } catch (e: Throwable) {
            coroutineContext.ensureActive()
            ReadBook.upMsg(context.getString(
                R.string.book_detail_failed,
                e.localizedMessage.orEmpty(),
            ))
            return false
        }
    }

    private fun doLoadChapterList(book: Book) {
        execute {
            if (loadChapterListAwait(book)) {
                ReadBook.upMsg(null)
            }
        }
    }

    private suspend fun loadChapterListAwait(book: Book): Boolean {
        if (book.isLocal) {
            kotlin.runCatching {
                LocalBook.getChapterList(book).let {
                    appDb.bookChapterDao.delByBook(book.bookUrl)
                    appDb.bookChapterDao.insert(*it.toTypedArray())
                    appDb.bookDao.update(book)
                    ReadBook.onChapterListUpdated(book)
                }
                return true
            }.onFailure {
                when (it) {
                    is SecurityException, is FileNotFoundException -> {
                        requestBooksDirPicker(reloadChapterList = true)
                    }
                    else -> {
                        AppLog.put("LoadTocError:${it.localizedMessage}", it)
                        ReadBook.upMsg("LoadTocError:${it.localizedMessage}")
                    }
                }
                return false
            }
        } else {
            ReadBook.bookSource?.let {
                val oldBook = book.copy()
                WebBook.getChapterListAwait(it, book, true)
                    .onSuccess { cList ->
                        if (oldBook.bookUrl == book.bookUrl) {
                            appDb.bookDao.update(book)
                        } else {
                            appDb.bookDao.replace(oldBook, book)
                            BookHelp.updateCacheFolder(oldBook, book)
                        }
                        appDb.bookChapterDao.delByBook(oldBook.bookUrl)
                        appDb.bookChapterDao.insert(*cList.toTypedArray())
                        ReadBook.onChapterListUpdated(book)
                        return true
                    }.onFailure {
                        coroutineContext.ensureActive()
                        ReadBook.upMsg(context.getString(R.string.error_load_toc))
                        return false
                    }
            }
        }
        return true
    }

    fun syncBookProgress(
        book: Book,
        alertSync: ((progress: BookProgress) -> Unit)? = null
    ) {
        if (!ReadConfig.syncBookProgress) return
        execute {
            getReadingProgressUseCase.execute(book.name, book.author)?.toBookProgress()
        }.onError {
            AppLog.put("拉取阅读进度失败《${book.name}》\n${it.localizedMessage}", it)
        }.onSuccess { progress ->
            progress ?: return@onSuccess
            if (progress.durChapterIndex < book.durChapterIndex ||
                (progress.durChapterIndex == book.durChapterIndex
                        && progress.durChapterPos < book.durChapterPos)
            ) {
                alertSync?.invoke(progress)
            } else if (progress.durChapterIndex < book.simulatedTotalChapterNum()) {
                ReadBook.setProgress(progress)
                AppLog.put("自动同步阅读进度成功《${book.name}》 ${progress.durChapterTitle}")
            }
        }
    }

    fun isReadingProgressSyncConfigured(): Boolean {
        return getReadingProgressUseCase.isConfigured
    }

    suspend fun uploadBookProgress(book: Book) {
        uploadReadingProgressUseCase.execute(book.toReadingProgress())?.let { uploadTime ->
            book.syncTime = uploadTime
            appDb.bookDao.update(book)
        }
    }

    private fun Book.toReadingProgress() = ReadingProgress(
        name = name,
        author = author,
        durChapterIndex = durChapterIndex,
        durChapterPos = durChapterPos,
        durChapterTime = durChapterTime,
        durChapterTitle = durChapterTitle
    )

    private fun ReadingProgress.toBookProgress() = BookProgress(
        name = name,
        author = author,
        durChapterIndex = durChapterIndex,
        durChapterPos = durChapterPos,
        durChapterTime = durChapterTime,
        durChapterTitle = durChapterTitle
    )

    fun changeTo(book: Book, toc: List<BookChapter>) {
        changeSourceCoroutine?.cancel()
        changeSourceCoroutine = execute {
            ReadBook.upMsg(context.getString(R.string.loading))
            applyChangeSource(book, toc)
        }.onSuccess {
            postEvent(EventBus.SOURCE_CHANGED, book.bookUrl)
        }.onError {
            AppLog.put("换源失败\n$it", it, true)
            ReadBook.upMsg(null)
        }
    }

    fun changeTo(book: Book) {
        changeSourceCoroutine?.cancel()
        changeSourceCoroutine = execute {
            ReadBook.upMsg(context.getString(R.string.loading))
            val source = appDb.bookSourceDao.getBookSource(book.origin)
                ?: throw NoStackTraceException(context.getString(R.string.source_not_exist))
            if (book.tocUrl.isEmpty()) {
                WebBook.getBookInfoAwait(source, book)
            }
            val toc = WebBook.getChapterListAwait(source, book).getOrThrow()
            applyChangeSource(book, toc)
        }.onSuccess {
            postEvent(EventBus.SOURCE_CHANGED, book.bookUrl)
        }.onError {
            AppLog.put("换源失败\n$it", it, true)
            ReadBook.upMsg(null)
        }
    }

    private suspend fun applyChangeSource(book: Book, toc: List<BookChapter>) {
        if (toc.isEmpty()) {
            throw NoStackTraceException(context.getString(R.string.chapter_list_empty))
        }
        val oldBook = ReadBook.book ?: throw NoStackTraceException(
            context.getString(R.string.book_not_found)
        )
        changeBookSourceUseCase.changeTo(
            oldBook = oldBook,
            newBook = book,
            chapters = toc,
            options = ChangeSourceConfig.getMigrationOptions(),
        )
        ReadBook.resetData(book)
        ReadBook.upMsg(null)
        ReadBook.loadContent(resetPageOffset = true)
    }

    private fun autoChangeSource(name: String, author: String) {
        if (!ReadConfig.autoChangeSource) return
        execute {
            val sources = appDb.bookSourceDao.allTextEnabledPart
            flow {
                for (source in sources) {
                    source.getBookSource()?.let {
                        emit(it)
                    }
                }
            }.onStart {
                ReadBook.upMsg(context.getString(R.string.source_auto_changing))
            }.mapParallelSafe(OtherConfig.threadCount) { source ->
                val book = WebBook.preciseSearchAwait(source, name, author).getOrThrow()
                if (book.tocUrl.isEmpty()) {
                    WebBook.getBookInfoAwait(source, book)
                }
                val toc = WebBook.getChapterListAwait(source, book).getOrThrow()
                val chapter = toc.getOrElse(book.durChapterIndex) {
                    toc.last()
                }
                val nextChapter = toc.getOrElse(chapter.index) {
                    toc.first()
                }
                WebBook.getContentAwait(
                    bookSource = source,
                    book = book,
                    bookChapter = chapter,
                    nextChapterUrl = nextChapter.url
                )
                book to toc
            }.take(1).onEach { (book, toc) ->
                changeTo(book, toc)
            }.onEmpty {
                throw NoStackTraceException(context.getString(R.string.no_suitable_source))
            }.onCompletion {
                ReadBook.upMsg(null)
            }.catch {
                AppLog.put("自动换源失败\n${it.localizedMessage}", it)
                context.toastOnUi(context.getString(
                    R.string.auto_change_source_failed_with_error,
                    it.localizedMessage.orEmpty(),
                ))
            }.collect()
        }
    }

    fun openChapter(index: Int, durChapterPos: Int = 0, success: (() -> Unit)? = null) {
        ReadBook.openChapter(index, durChapterPos, success = success)
    }

    fun removeFromBookshelf(success: (() -> Unit)? = null) {
        val book = ReadBook.book
        Coroutine.async {
            book?.delete()
        }.onSuccess {
            success?.invoke()
        }
    }

    private var closeReadBookKeepReadAloud = false

    private fun closeReadBook(keepReadAloud: Boolean = false) {
        closeReadBookKeepReadAloud = keepReadAloud
        val book = ReadBook.book
        if (!ReadBook.inBookshelf && book != null && OtherConfig.showAddToShelfAlert) {
            _uiState.update {
                it.copy(activeDialog = ReadBookDialog.ConfirmAddToBookshelf(book.name))
            }
        } else if (!ReadBook.inBookshelf) {
            removeCurrentNotShelfBookAndFinish()
        } else {
            stopReadAloudForClose()
            _effects.tryEmit(ReadBookEffect.Finish)
        }
    }

    private fun stopReadAloudForClose() {
        if (closeReadBookKeepReadAloud || !BaseReadAloudService.isRun) {
            return
        }
        ReadAloud.stop(context)
        _uiState.update { it.copy(isReadAloudRunning = false, isReadAloudPaused = false) }
    }

    private fun addCurrentBookToBookshelfAndFinish() {
        val book = ReadBook.book ?: return removeCurrentNotShelfBookAndFinish()
        execute {
            val toc = appDb.bookChapterDao.getChapterList(book.bookUrl)
            book.removeType(BookType.notShelf)
            if (book.order == 0) {
                book.order = appDb.bookDao.minOrder - 1
            }
            appDb.bookDao.insert(book)
            if (toc.isNotEmpty()) {
                appDb.bookChapterDao.insert(*toc.toTypedArray())
            }
            ReadBook.inBookshelf = true
        }.onSuccess {
            _uiState.update { it.copy(activeDialog = null) }
            stopReadAloudForClose()
            _effects.tryEmit(ReadBookEffect.Finish)
        }.onError {
            AppLog.put("添加书籍到书架失败", it)
            context.toastOnUi(R.string.add_book_failed)
        }
    }

    private fun removeCurrentNotShelfBookAndFinish() {
        _uiState.update { it.copy(activeDialog = null) }
        removeFromBookshelf {
            stopReadAloudForClose()
            _effects.tryEmit(ReadBookEffect.Finish)
        }
    }

    fun upBookSource(success: (() -> Unit)? = null) {
        execute {
            ReadBook.book?.let { book ->
                ReadBook.bookSource = appDb.bookSourceDao.getBookSource(book.origin)
            }
        }.onSuccess {
            scheduleBookSourceTranslation()
            success?.invoke()
        }
    }

    private fun refreshCurrentChapter() {
        execute {
            ReadBook.book?.let { book ->
                appDb.bookChapterDao.getChapter(book.bookUrl, ReadBook.durChapterIndex)
                    ?.let { chapter ->
                        BookHelp.delContent(book, chapter)
                        io.legado.app.model.translation.TranslationManager.deleteTranslationCache(book, chapter)
                        ReadBook.loadContent(ReadBook.durChapterIndex, resetPageOffset = false)
                    }
            }
        }
    }

    // Backward-compatible alias for Activity
    fun refreshContentDur(book: Book) {
        refreshCurrentChapter()
    }

    private fun refreshContentAfter() {
        execute {
            ReadBook.book?.let { book ->
                appDb.bookChapterDao.getChapterList(
                    book.bookUrl,
                    ReadBook.durChapterIndex,
                    book.totalChapterNum
                ).forEach { chapter ->
                    BookHelp.delContent(book, chapter)
                }
                ReadBook.loadContent(false)
            }
        }
    }

    // Backward-compatible alias for Activity
    fun refreshContentAfter(book: Book) {
        refreshContentAfter()
    }

    private fun refreshAllChapters() {
        execute {
            ReadBook.book?.let { book ->
                BookHelp.clearCache(book)
                ReadBook.loadContent(false)
            }
        }
    }

    private fun openChapterSummary() {
        val book = ReadBook.book ?: return
        val chapterIndex = ReadBook.durChapterIndex
        val chapterTitle = _uiState.value.chapterName
        closeReadMenu()
        _uiState.update {
            it.copy(
                activeSheet = ReadBookSheet.ChapterSummary,
                chapterSummary = ChapterSummaryUiState(
                    bookUrl = book.bookUrl,
                    chapterIndex = chapterIndex,
                    chapterTitle = chapterTitle,
                    isLoading = true,
                ),
            )
        }
        generateChapterSummary(book.bookUrl, chapterIndex)
    }

    private fun retryChapterSummary() {
        val summary = _uiState.value.chapterSummary
        if (summary.bookUrl.isBlank() || summary.chapterIndex < 0) return
        _uiState.update {
            it.copy(
                chapterSummary = summary.copy(
                    isLoading = true,
                    summary = "",
                    reasoningText = "",
                    thinkingDuration = 0,
                    errorMessage = null,
                )
            )
        }
        generateChapterSummary(summary.bookUrl, summary.chapterIndex)
    }

    private fun generateChapterSummary(bookUrl: String, chapterIndex: Int) {
        chapterSummaryJob?.cancel()
        chapterSummaryJob = viewModelScope.launch {
            val book = ReadBook.book
            if (book == null || book.bookUrl != bookUrl) {
                updateChapterSummaryError(
                    bookUrl,
                    chapterIndex,
                    context.getString(R.string.ai_chapter_changed),
                )
                return@launch
            }
            val chapter = withContext(IO) {
                appDb.bookChapterDao.getChapter(bookUrl, chapterIndex)
            }
            if (chapter == null) {
                updateChapterSummaryError(
                    bookUrl,
                    chapterIndex,
                    context.getString(R.string.no_chapter),
                )
                return@launch
            }
            val content = withContext(IO) {
                getEffectiveChapterContent(book, chapter)
            }
            if (content.isBlank()) {
                updateChapterSummaryError(
                    bookUrl,
                    chapterIndex,
                    context.getString(R.string.ai_chapter_content_unavailable),
                )
                return@launch
            }
            try {
                val fullSummary = StringBuilder()
                val fullReasoning = StringBuilder()
                var thinkingStartTime = 0L
                generateChapterSummaryUseCase.executeStream(
                    book = book,
                    bookChapter = chapter,
                    contentOverride = content,
                ).collect { event ->
                    if (!isCurrentChapterSummary(bookUrl, chapterIndex)) return@collect
                    when (event) {
                        is GenerateChapterSummaryUseCase.StreamEvent.Content -> {
                            if (fullSummary.isEmpty() && thinkingStartTime > 0L) {
                                val duration =
                                    ((System.currentTimeMillis() - thinkingStartTime) / 1000).toInt()
                                _uiState.update {
                                    it.copy(
                                        chapterSummary = it.chapterSummary.copy(
                                            thinkingDuration = duration,
                                        )
                                    )
                                }
                            }
                            fullSummary.append(event.text)
                            _uiState.update {
                                it.copy(
                                    chapterSummary = it.chapterSummary.copy(
                                        summary = fullSummary.toString(),
                                        errorMessage = null,
                                    )
                                )
                            }
                        }

                        is GenerateChapterSummaryUseCase.StreamEvent.Reasoning -> {
                            if (thinkingStartTime == 0L) {
                                thinkingStartTime = System.currentTimeMillis()
                            }
                            fullReasoning.append(event.text)
                            _uiState.update {
                                it.copy(
                                    chapterSummary = it.chapterSummary.copy(
                                        reasoningText = fullReasoning.toString(),
                                    )
                                )
                            }
                        }

                        is GenerateChapterSummaryUseCase.StreamEvent.Done -> {
                            _uiState.update {
                                it.copy(
                                    chapterSummary = it.chapterSummary.copy(
                                        isLoading = false,
                                        summary = event.text,
                                        reasoningText = event.reasoning.ifBlank {
                                            fullReasoning.toString()
                                        },
                                        errorMessage = null,
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                updateChapterSummaryError(
                    bookUrl,
                    chapterIndex,
                    aiErrorMessage(error),
                )
            }
        }
    }

    private suspend fun getEffectiveChapterContent(book: Book, chapter: BookChapter): String {
        val originalContent = BookHelp.getContent(book, chapter) ?: return ""
        val mode = book.getReaderContentMode(providerReaderContentMode())
        val sourceContent = if (mode == ReaderContentMode.TRANSLATION) {
            TranslationManager.getPreferredCachedTranslation(
                book = book,
                chapter = chapter,
                targetLanguage = TranslationConfig.llmTargetLanguage,
            )?.content
        } else {
            mode.translationCacheIdentity(TranslationConfig.llmTargetLanguage)
                ?.let { identity ->
                    TranslationManager.getCachedTranslation(
                        book = book,
                        chapter = chapter,
                        provider = identity.provider,
                        targetLanguage = identity.targetLanguage,
                    )
                }
        } ?: originalContent
        return ContentProcessor.get(book)
            .getContent(book, chapter, sourceContent, includeTitle = false)
            .toString()
    }

    private fun isCurrentChapterSummary(bookUrl: String, chapterIndex: Int): Boolean {
        val state = _uiState.value
        return state.activeSheet is ReadBookSheet.ChapterSummary &&
                state.chapterSummary.bookUrl == bookUrl &&
                state.chapterSummary.chapterIndex == chapterIndex
    }

    private fun updateChapterSummaryError(
        bookUrl: String,
        chapterIndex: Int,
        message: String,
    ) {
        if (!isCurrentChapterSummary(bookUrl, chapterIndex)) return
        _uiState.update {
            it.copy(
                chapterSummary = it.chapterSummary.copy(
                    isLoading = false,
                    errorMessage = message,
                )
            )
        }
    }

    private fun openAiTextClean(
        text: String,
        chapterIndex: Int,
        chapterPosition: Int,
    ) {
        val book = ReadBook.book ?: return
        if (text.isBlank()) {
            _effects.tryEmit(
                ReadBookEffect.ShowToast(context.getString(R.string.ai_text_clean_empty_selection))
            )
            return
        }
        if (chapterIndex != ReadBook.durChapterIndex) {
            _effects.tryEmit(
                ReadBookEffect.ShowToast(context.getString(R.string.ai_chapter_changed))
            )
            return
        }
        val chapterTitle = _uiState.value.chapterName
        val visibleContent = ReadBook.curTextChapter?.getContent().orEmpty()
        val (contextBefore, contextAfter) = buildSelectionContext(
            content = visibleContent,
            selectedText = text,
            approximatePosition = chapterPosition,
        )
        val request = PendingAiTextCleanRequest(
            bookUrl = book.bookUrl,
            chapterIndex = chapterIndex,
            chapterTitle = chapterTitle,
            chapterPosition = chapterPosition,
            originalText = text,
            contextBefore = contextBefore,
            contextAfter = contextAfter,
        )
        pendingAiTextCleanRequest = request
        closeReadMenu()
        _uiState.update {
            it.copy(
                activeSheet = ReadBookSheet.AiTextClean,
                aiTextClean = AiTextCleanUiState(
                    bookUrl = request.bookUrl,
                    chapterIndex = request.chapterIndex,
                    chapterTitle = request.chapterTitle,
                    isLoading = true,
                    originalText = request.originalText,
                ),
            )
        }
        generateAiTextClean(request)
    }

    private fun retryAiTextClean() {
        val request = pendingAiTextCleanRequest ?: return
        _uiState.update {
            it.copy(
                aiTextClean = it.aiTextClean.copy(
                    isLoading = true,
                    replacementText = "",
                    streamingText = "",
                    reasoningText = "",
                    thinkingDuration = 0,
                    errorMessage = null,
                )
            )
        }
        generateAiTextClean(request)
    }

    private fun generateAiTextClean(request: PendingAiTextCleanRequest) {
        aiTextCleanJob?.cancel()
        aiTextCleanJob = viewModelScope.launch {
            try {
                val rawText = StringBuilder()
                val fullReasoning = StringBuilder()
                var thinkingStartTime = 0L
                cleanSelectedTextUseCase.executeStream(
                    bookUrl = request.bookUrl,
                    chapterIndex = request.chapterIndex,
                    chapterTitle = request.chapterTitle,
                    selectedText = request.originalText,
                    contextBefore = request.contextBefore,
                    contextAfter = request.contextAfter,
                ).collect { event ->
                    if (!isCurrentAiTextClean(request)) return@collect
                    when (event) {
                        is CleanSelectedTextUseCase.StreamEvent.Content -> {
                            if (rawText.isEmpty() && thinkingStartTime > 0L) {
                                val duration =
                                    ((System.currentTimeMillis() - thinkingStartTime) / 1000).toInt()
                                _uiState.update {
                                    it.copy(
                                        aiTextClean = it.aiTextClean.copy(
                                            thinkingDuration = duration,
                                        )
                                    )
                                }
                            }
                            rawText.append(event.text)
                            _uiState.update {
                                it.copy(
                                    aiTextClean = it.aiTextClean.copy(
                                        streamingText = rawText.toString(),
                                        errorMessage = null,
                                    )
                                )
                            }
                        }

                        is CleanSelectedTextUseCase.StreamEvent.Reasoning -> {
                            if (thinkingStartTime == 0L) {
                                thinkingStartTime = System.currentTimeMillis()
                            }
                            fullReasoning.append(event.text)
                            _uiState.update {
                                it.copy(
                                    aiTextClean = it.aiTextClean.copy(
                                        reasoningText = fullReasoning.toString(),
                                    )
                                )
                            }
                        }

                        is CleanSelectedTextUseCase.StreamEvent.Done -> {
                            _uiState.update {
                                it.copy(
                                    aiTextClean = it.aiTextClean.copy(
                                        isLoading = false,
                                        replacementText = event.replacement,
                                        streamingText = "",
                                        reasoningText = event.reasoning.ifBlank {
                                            fullReasoning.toString()
                                        },
                                        errorMessage = null,
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (isCurrentAiTextClean(request)) {
                    _uiState.update {
                        it.copy(
                            aiTextClean = it.aiTextClean.copy(
                                isLoading = false,
                                errorMessage = aiErrorMessage(error),
                            )
                        )
                    }
                }
            }
        }
    }

    private fun confirmAiTextClean() {
        val cleanState = _uiState.value.aiTextClean
        val book = ReadBook.book ?: return
        if (cleanState.isLoading || cleanState.isApplying || cleanState.errorMessage != null) return
        if (book.bookUrl != cleanState.bookUrl ||
            ReadBook.durChapterIndex != cleanState.chapterIndex
        ) {
            _uiState.update {
                it.copy(
                    aiTextClean = it.aiTextClean.copy(
                        errorMessage = context.getString(R.string.ai_chapter_changed)
                    )
                )
            }
            return
        }
        val pattern = normalizeAiReplacementText(cleanState.originalText)
        val replacement = normalizeAiReplacementText(cleanState.replacementText)
        if (pattern.isBlank()) {
            _uiState.update {
                it.copy(
                    aiTextClean = it.aiTextClean.copy(
                        errorMessage = context.getString(R.string.ai_text_clean_empty_selection)
                    )
                )
            }
            return
        }
        if (pattern == replacement) {
            _uiState.update {
                it.copy(
                    aiTextClean = it.aiTextClean.copy(
                        errorMessage = context.getString(R.string.ai_text_clean_no_change)
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(aiTextClean = it.aiTextClean.copy(isApplying = true))
        }
        viewModelScope.launch {
            try {
                saveBookContentProcessUseCase.saveReplacement(
                    bookUrl = cleanState.bookUrl,
                    chapterIndex = cleanState.chapterIndex,
                    chapterPosition = pendingAiTextCleanRequest?.chapterPosition ?: 0,
                    selectedText = pattern,
                    contextBefore = pendingAiTextCleanRequest?.contextBefore.orEmpty(),
                    contextAfter = pendingAiTextCleanRequest?.contextAfter.orEmpty(),
                    replacementText = replacement,
                ).getOrThrow()
                reloadCurrentChapterAfterContentProcessChanged(
                    bookUrl = cleanState.bookUrl,
                    chapterIndex = cleanState.chapterIndex,
                )
                pendingAiTextCleanRequest = null
                _uiState.update {
                    it.copy(
                        activeSheet = null,
                        aiTextClean = AiTextCleanUiState(),
                    )
                }
                _effects.tryEmit(
                    ReadBookEffect.ShowToast(
                        context.getString(R.string.ai_text_clean_rule_created)
                    )
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        aiTextClean = it.aiTextClean.copy(
                            isApplying = false,
                            errorMessage = error.localizedMessage
                                ?: context.getString(R.string.error),
                        )
                    )
                }
            }
        }
    }

    private fun openAiCurrentChapterRewrite() {
        val book = ReadBook.book ?: return
        val chapter = ReadBook.curTextChapter?.chapter ?: return
        viewModelScope.launch {
            val text = withContext(IO) {
                getEffectiveChapterContent(book, chapter).trim()
            }
            if (text.isBlank()) {
                _effects.tryEmit(
                    ReadBookEffect.ShowToast(context.getString(R.string.ai_chapter_content_unavailable))
                )
                return@launch
            }
            openAiTextRewrite(
                text = text,
                chapterIndex = ReadBook.durChapterIndex,
                chapterPosition = 0,
                isWholeChapterMode = true,
            )
        }
    }

    private fun openAiTextRewrite(
        text: String,
        chapterIndex: Int,
        chapterPosition: Int,
        isWholeChapterMode: Boolean = false,
    ) {
        val book = ReadBook.book ?: return
        val chapterTitle = appDb.bookChapterDao.getChapter(book.bookUrl, chapterIndex)?.title
            ?: _uiState.value.chapterName
        val visibleContent = ReadBook.curTextChapter?.getContent().orEmpty()
        val (contextBefore, contextAfter) = buildSelectionContext(
            content = visibleContent,
            selectedText = text,
            approximatePosition = chapterPosition,
        )
        val presets = loadAiRewritePresets()
        val selectedPresetId = _uiState.value.aiTextRewrite.selectedPresetId
            .takeIf { id -> presets.any { it.id == id } }
            ?: presets.firstOrNull()?.id.orEmpty()
        val request = PendingAiTextRewriteRequest(
            bookUrl = book.bookUrl,
            chapterIndex = chapterIndex,
            chapterTitle = chapterTitle,
            chapterPosition = chapterPosition,
            originalText = text,
            sourceContentHash = buildAiRewriteSourceContentHash(text),
            contextBefore = contextBefore,
            contextAfter = contextAfter,
            isWholeChapterMode = isWholeChapterMode,
        )
        pendingAiTextRewriteRequest = request
        closeReadMenu()
        val currentRewriteState = _uiState.value.aiTextRewrite
        val isSameRewriteTarget = currentRewriteState.bookUrl == request.bookUrl &&
                currentRewriteState.chapterIndex == request.chapterIndex &&
                currentRewriteState.originalText == request.originalText
        if (!isSameRewriteTarget) {
            aiTextRewriteJob?.cancel()
        }
        _uiState.update {
            it.copy(
                activeSheet = ReadBookSheet.AiTextRewrite,
                aiTextRewrite = if (isSameRewriteTarget) {
                    it.aiTextRewrite.copy(
                        chapterTitle = request.chapterTitle,
                        selectedPresetId = selectedPresetId,
                        presets = presets.toImmutableList(),
                        isWholeChapterMode = isWholeChapterMode,
                        autoRewriteEnabled = TranslationConfig.autoRewriteEnabled,
                        autoRewriteNextChapters = TranslationConfig.autoRewriteNextChapters,
                    )
                } else {
                    AiTextRewriteUiState(
                        bookUrl = request.bookUrl,
                        chapterIndex = request.chapterIndex,
                        chapterTitle = request.chapterTitle,
                        originalText = request.originalText,
                        selectedPresetId = selectedPresetId,
                        presets = presets.toImmutableList(),
                        isWholeChapterMode = isWholeChapterMode,
                        autoRewriteEnabled = TranslationConfig.autoRewriteEnabled,
                        autoRewriteNextChapters = TranslationConfig.autoRewriteNextChapters,
                    )
                },
            )
        }
        loadAiRewriteHistory(request, selectLatest = !isSameRewriteTarget)
    }

    private fun selectAiRewritePreset(presetId: String) {
        _uiState.update {
            it.copy(
                aiTextRewrite = it.aiTextRewrite.copy(
                    selectedPresetId = presetId,
                    errorMessage = null,
                )
            )
        }
    }

    private fun setAiRewriteTemporaryInstruction(instruction: String) {
        _uiState.update {
            it.copy(
                aiTextRewrite = it.aiTextRewrite.copy(
                    temporaryInstruction = instruction,
                    errorMessage = null,
                )
            )
        }
    }

    private fun selectAiRewriteHistory(artifactId: String) {
        val historyItem = _uiState.value.aiTextRewrite.history
            .firstOrNull { it.artifactId == artifactId }
            ?: return
        _uiState.update {
            it.copy(
                aiTextRewrite = it.aiTextRewrite.copy(
                    rewrittenText = historyItem.text,
                    reasoningText = "",
                    thinkingDuration = 0,
                    errorMessage = null,
                )
            )
        }
    }

    private fun loadAiRewriteHistory(
        request: PendingAiTextRewriteRequest,
        selectLatest: Boolean,
    ) {
        viewModelScope.launch {
            val history = withContext(IO) {
                aiArtifactGateway.getArtifactsByContentHash(
                    bookUrl = request.bookUrl,
                    chapterIndex = request.chapterIndex,
                    taskType = AiTaskType.REWRITE_TEXT,
                    contentHash = request.sourceContentHash,
                ).mapNotNull { artifact ->
                    val text = artifact.output?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    AiRewriteHistoryUi(
                        artifactId = artifact.id,
                        text = text,
                        timeText = formatAiRewriteHistoryTime(artifact.updatedAt),
                    )
                }
            }
            val latest = history.firstOrNull()
            _uiState.update { state ->
                if (
                    state.aiTextRewrite.bookUrl != request.bookUrl ||
                    state.aiTextRewrite.chapterIndex != request.chapterIndex ||
                    state.aiTextRewrite.originalText != request.originalText
                ) {
                    state
                } else {
                    state.copy(
                        aiTextRewrite = state.aiTextRewrite.copy(
                            history = history.toImmutableList(),
                            rewrittenText = if (
                                selectLatest &&
                                !state.aiTextRewrite.isLoading &&
                                state.aiTextRewrite.rewrittenText.isBlank() &&
                                latest != null
                            ) {
                                latest.text
                            } else {
                                state.aiTextRewrite.rewrittenText
                            },
                        )
                    )
                }
            }
        }
    }

    private fun formatAiRewriteHistoryTime(timestamp: Long): String {
        val date = Date(timestamp)
        val dateText = android.text.format.DateFormat.getDateFormat(context).format(date)
        val timeText = android.text.format.DateFormat.getTimeFormat(context).format(date)
        return "$dateText $timeText"
    }

    private fun buildAiRewriteSourceContentHash(text: String): String {
        return MD5Utils.md5Encode(normalizeAiReplacementText(text))
    }

    private fun generateSelectedAiTextRewrite() {
        val state = _uiState.value.aiTextRewrite
        val preset = state.presets.firstOrNull { it.id == state.selectedPresetId }
        if (preset == null) {
            _uiState.update {
                it.copy(
                    aiTextRewrite = it.aiTextRewrite.copy(
                        errorMessage = context.getString(R.string.ai_rewrite_no_preset)
                    )
                )
            }
            return
        }
        val request = pendingAiTextRewriteRequest ?: return
        generateAiTextRewrite(
            request = request,
            preset = preset,
            temporaryInstruction = state.temporaryInstruction,
        )
    }

    private fun retryAiTextRewrite() {
        _uiState.update {
            it.copy(
                aiTextRewrite = it.aiTextRewrite.copy(
                    isLoading = false,
                    rewrittenText = "",
                    reasoningText = "",
                    thinkingDuration = 0,
                    referenceCount = 0,
                    errorMessage = null,
                )
            )
        }
        generateSelectedAiTextRewrite()
    }

    private fun generateAiTextRewrite(
        request: PendingAiTextRewriteRequest,
        preset: AiRewritePresetUi,
        temporaryInstruction: String,
    ) {
        aiTextRewriteJob?.cancel()
        _uiState.update {
            it.copy(
                aiTextRewrite = it.aiTextRewrite.copy(
                    isLoading = true,
                    rewrittenText = "",
                    reasoningText = "",
                    thinkingDuration = 0,
                    referenceCount = 0,
                    errorMessage = null,
                )
            )
        }
        aiTextRewriteJob = viewModelScope.launch {
            try {
                val referenceContext = buildAiRewriteReferenceContext(request)
                val fullText = StringBuilder()
                val fullReasoning = StringBuilder()
                var thinkingStartTime = 0L
                aiTextFactoryUseCase.executeStream(
                    AiTextFactoryUseCase.Request(
                        bookUrl = request.bookUrl,
                        chapterIndex = request.chapterIndex,
                        chapterTitle = request.chapterTitle,
                        inputText = request.originalText,
                        taskType = AiTaskType.REWRITE_TEXT,
                        userInstruction = buildAiRewriteInstruction(
                            preset.instruction,
                            temporaryInstruction,
                        ),
                        referenceText = referenceContext.text,
                        skipCache = true,
                        artifactContentHash = request.sourceContentHash,
                    )
                ).collect { event ->
                    if (!isCurrentAiTextRewrite(request)) return@collect
                    when (event) {
                        is AiTextFactoryUseCase.StreamEvent.Content -> {
                            if (fullText.isEmpty() && thinkingStartTime > 0L) {
                                val duration =
                                    ((System.currentTimeMillis() - thinkingStartTime) / 1000).toInt()
                                _uiState.update {
                                    it.copy(
                                        aiTextRewrite = it.aiTextRewrite.copy(
                                            thinkingDuration = duration,
                                        )
                                    )
                                }
                            }
                            fullText.append(event.text)
                            _uiState.update {
                                it.copy(
                                    aiTextRewrite = it.aiTextRewrite.copy(
                                        rewrittenText = fullText.toString(),
                                        referenceCount = referenceContext.count,
                                        errorMessage = null,
                                    )
                                )
                            }
                        }

                        is AiTextFactoryUseCase.StreamEvent.Reasoning -> {
                            if (thinkingStartTime == 0L) {
                                thinkingStartTime = System.currentTimeMillis()
                            }
                            fullReasoning.append(event.text)
                            _uiState.update {
                                it.copy(
                                    aiTextRewrite = it.aiTextRewrite.copy(
                                        reasoningText = fullReasoning.toString(),
                                        referenceCount = referenceContext.count,
                                    )
                                )
                            }
                        }

                        is AiTextFactoryUseCase.StreamEvent.Done -> {
                            val normalized = normalizeVietnameseProsePunctuation(event.text)
                            val withoutRogueNames = VietnameseTranslationPostProcessor.cleanRogueNameQuestionMarks(normalized)
                            val fixedDialogue = VietnameseTranslationPostProcessor.fixContradictoryDialoguePronouns(withoutRogueNames)
                            val fixedForeign = VietnameseTranslationPostProcessor.fixRogueForeignHanVietNames(fixedDialogue)
                            val cleaned = VietnameseTranslationPostProcessor.cleanRogueBooleanLiterals(fixedForeign)
                            val capitalized = VietnameseTranslationPostProcessor.capitalizeSentences(cleaned)
                            val finalRewrittenText = VietnameseTranslationPostProcessor.indentNarrativeParagraphs(capitalized)
                            _uiState.update {
                                it.copy(
                                    aiTextRewrite = it.aiTextRewrite.copy(
                                        isLoading = false,
                                        rewrittenText = finalRewrittenText,
                                        reasoningText = event.reasoning.ifBlank {
                                            fullReasoning.toString()
                                        },
                                        referenceCount = referenceContext.count,
                                        errorMessage = null,
                                    )
                                )
                            }
                            loadAiRewriteHistory(request, selectLatest = false)

                            val isWholeChapter = request.isWholeChapterMode ||
                                _uiState.value.aiTextRewrite.isWholeChapterMode
                            if (isWholeChapter && finalRewrittenText.isNotBlank()) {
                                try {
                                    val book = ReadBook.book
                                    val chapter = ReadBook.curTextChapter?.chapter
                                        ?: withContext(IO) {
                                            appDb.bookChapterDao.getChapter(request.bookUrl, request.chapterIndex)
                                        }
                                    if (book != null && chapter != null) {
                                        saveRewriteToTranslationCache(
                                            book = book,
                                            chapter = chapter,
                                            rewrittenContent = finalRewrittenText,
                                            originalText = request.originalText,
                                        )
                                        if (book.getReaderContentMode(providerReaderContentMode()) == ReaderContentMode.REWRITE ||
                                            _uiState.value.readerContentMode == ReaderContentMode.REWRITE
                                        ) {
                                            ReadBook.clearTextChapter()
                                            ReadBook.loadContent(false)
                                        }
                                        _effects.tryEmit(
                                            ReadBookEffect.ShowToast(
                                                context.getString(R.string.ai_text_rewrite_saved)
                                            )
                                        )
                                    }
                                } catch (e: Exception) {
                                    AppLog.put("Failed to auto-save rewrite result", e)
                                }
                            }
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (isCurrentAiTextRewrite(request)) {
                    _uiState.update {
                        it.copy(
                            aiTextRewrite = it.aiTextRewrite.copy(
                                isLoading = false,
                                errorMessage = aiErrorMessage(error),
                            )
                        )
                    }
                }
            }
        }
    }

    private fun confirmAiTextRewrite() {
        val rewriteState = _uiState.value.aiTextRewrite
        val book = ReadBook.book ?: return
        if (rewriteState.isLoading || rewriteState.isApplying || rewriteState.errorMessage != null) return
        if (book.bookUrl != rewriteState.bookUrl ||
            ReadBook.durChapterIndex != rewriteState.chapterIndex
        ) {
            _uiState.update {
                it.copy(
                    aiTextRewrite = it.aiTextRewrite.copy(
                        errorMessage = context.getString(R.string.ai_chapter_changed)
                    )
                )
            }
            return
        }
        val pattern = normalizeAiReplacementText(rewriteState.originalText)
        val replacement = normalizeAiReplacementText(rewriteState.rewrittenText)
        if (pattern.isBlank()) {
            _uiState.update {
                it.copy(
                    aiTextRewrite = it.aiTextRewrite.copy(
                        errorMessage = context.getString(R.string.ai_text_clean_empty_selection)
                    )
                )
            }
            return
        }
        if (replacement.isBlank()) {
            _uiState.update {
                it.copy(
                    aiTextRewrite = it.aiTextRewrite.copy(
                        errorMessage = context.getString(R.string.ai_rewrite_empty_result)
                    )
                )
            }
            return
        }
        if (pattern == replacement) {
            _uiState.update {
                it.copy(
                    aiTextRewrite = it.aiTextRewrite.copy(
                        errorMessage = context.getString(R.string.ai_text_clean_no_change)
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(aiTextRewrite = it.aiTextRewrite.copy(isApplying = true))
        }
        viewModelScope.launch {
            try {
                if (rewriteState.isWholeChapterMode) {
                    val chapter = ReadBook.curTextChapter?.chapter
                        ?: withContext(IO) {
                            appDb.bookChapterDao.getChapter(rewriteState.bookUrl, rewriteState.chapterIndex)
                        }
                    if (chapter != null) {
                        saveRewriteToTranslationCache(
                            book = book,
                            chapter = chapter,
                            rewrittenContent = replacement,
                            originalText = pattern,
                        )
                        if (book.getReaderContentMode(providerReaderContentMode()) == ReaderContentMode.REWRITE ||
                            _uiState.value.readerContentMode == ReaderContentMode.REWRITE
                        ) {
                            ReadBook.clearTextChapter()
                            ReadBook.loadContent(false)
                        }
                    }
                } else {
                    saveBookContentProcessUseCase.saveReplacement(
                        bookUrl = rewriteState.bookUrl,
                        chapterIndex = rewriteState.chapterIndex,
                        chapterPosition = pendingAiTextRewriteRequest?.chapterPosition ?: 0,
                        selectedText = pattern,
                        contextBefore = pendingAiTextRewriteRequest?.contextBefore.orEmpty(),
                        contextAfter = pendingAiTextRewriteRequest?.contextAfter.orEmpty(),
                        replacementText = replacement,
                        kind = BookContentProcess.KIND_AI_REWRITE,
                    ).getOrThrow()
                    reloadCurrentChapterAfterContentProcessChanged(
                        bookUrl = rewriteState.bookUrl,
                        chapterIndex = rewriteState.chapterIndex,
                    )
                }
                pendingAiTextRewriteRequest = null
                _uiState.update {
                    it.copy(
                        activeSheet = null,
                        aiTextRewrite = AiTextRewriteUiState(),
                    )
                }
                _effects.tryEmit(
                    ReadBookEffect.ShowToast(
                        context.getString(R.string.ai_text_rewrite_saved)
                    )
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        aiTextRewrite = it.aiTextRewrite.copy(
                            isApplying = false,
                            errorMessage = error.localizedMessage
                                ?: context.getString(R.string.error),
                        )
                    )
                }
            }
        }
    }

    private suspend fun saveRewriteToTranslationCache(
        book: Book,
        chapter: BookChapter,
        rewrittenContent: String,
        originalText: String,
    ) = withContext(IO) {
        val originalContent = BookHelp.getContent(book, chapter) ?: originalText
        val rawContentHash = translationCacheGateway.computeContentHash(originalContent)
        val dictionaryRevision = quickDictionaryGateway.getEffectiveRevision(book, originalContent)
        val dictionaryContentHash = dictionaryAwareContentHash(
            originalContentHash = rawContentHash,
            provider = TranslationConstants.PROVIDER_REWRITE,
            dictionaryRevision = dictionaryRevision,
            quickTranslationPackVersion = quickTranslationGateway.packVersionFor(
                book.getQuickTranslationPronounModeOverride(),
            ),
        )
        val contentHash = applyProviderConfigurationRevision(
            contentHash = dictionaryContentHash,
            providerConfigurationRevision =
                translateChapterUseCase.currentProviderConfigurationRevision(TranslationConstants.PROVIDER_REWRITE, book),
            computeHash = translationCacheGateway::computeContentHash,
        )
        translationCacheGateway.writeTranslation(
            book = book,
            bookChapter = chapter,
            targetLanguage = TranslationConstants.TARGET_VIETNAMESE,
            content = rewrittenContent,
            originalContentHash = contentHash,
            provider = TranslationConstants.PROVIDER_REWRITE,
            revisionStatus = TranslationRevisionStatus.MACHINE_DRAFT,
            actor = "user_rewrite",
            rawContentHash = rawContentHash,
            dictionaryRevision = dictionaryRevision.cacheToken,
        )
    }

    private fun openAiRewritePresetConfig() {
        val presets = loadAiRewritePresets()
        _uiState.update {
            it.copy(
                activeSheet = ReadBookSheet.AiRewritePresetConfig,
                aiRewritePresetConfig = it.aiRewritePresetConfig.copy(
                    editing = false,
                    presets = presets.toImmutableList(),
                    errorMessage = null,
                ),
            )
        }
    }

    private fun closeAiRewritePresetConfig() {
        val nextSheet = if (pendingAiTextRewriteRequest != null) {
            ReadBookSheet.AiTextRewrite
        } else {
            null
        }
        _uiState.update {
            it.copy(
                activeSheet = nextSheet,
                aiRewritePresetConfig = AiRewritePresetConfigUiState(),
            )
        }
    }

    private fun startAddAiRewritePreset() {
        _uiState.update {
            it.copy(
                aiRewritePresetConfig = it.aiRewritePresetConfig.copy(
                    editing = true,
                    editingPresetId = null,
                    editingName = "",
                    editingInstruction = "",
                    errorMessage = null,
                )
            )
        }
    }

    private fun startEditAiRewritePreset(preset: AiRewritePresetUi) {
        _uiState.update {
            it.copy(
                aiRewritePresetConfig = it.aiRewritePresetConfig.copy(
                    editing = true,
                    editingPresetId = preset.id,
                    editingName = preset.name,
                    editingInstruction = preset.instruction,
                    errorMessage = null,
                )
            )
        }
    }

    private fun saveAiRewritePreset() {
        val config = _uiState.value.aiRewritePresetConfig
        val name = config.editingName.trim()
        val instruction = config.editingInstruction.trim()
        if (name.isBlank() || instruction.isBlank()) {
            _uiState.update {
                it.copy(
                    aiRewritePresetConfig = it.aiRewritePresetConfig.copy(
                        errorMessage = context.getString(R.string.ai_rewrite_preset_empty)
                    )
                )
            }
            return
        }
        val editingId = config.editingPresetId
        val savedPresets = if (editingId == null) {
            config.presets + AiRewritePresetUi(
                id = UUID.randomUUID().toString(),
                name = name,
                instruction = instruction,
            )
        } else {
            config.presets.map { preset ->
                if (preset.id == editingId) {
                    preset.copy(name = name, instruction = instruction)
                } else {
                    preset
                }
            }
        }
        saveAiRewritePresets(savedPresets)
        syncAiRewritePresets(savedPresets)
        clearAiRewritePresetDraft()
    }

    private fun clearAiRewritePresetDraft() {
        _uiState.update {
            it.copy(
                aiRewritePresetConfig = it.aiRewritePresetConfig.copy(
                    editing = false,
                    editingPresetId = null,
                    editingName = "",
                    editingInstruction = "",
                    errorMessage = null,
                )
            )
        }
    }

    private fun deleteAiRewritePreset() {
        val deletePreset = _uiState.value.aiRewritePresetConfig.deletePreset ?: return
        val savedPresets = _uiState.value.aiRewritePresetConfig.presets
            .filterNot { it.id == deletePreset.id }
        aiPromptPresetGateway.deletePresetSync(deletePreset.id)
        syncAiRewritePresets(savedPresets)
        _uiState.update {
            it.copy(
                aiRewritePresetConfig = it.aiRewritePresetConfig.copy(deletePreset = null)
            )
        }
    }

    private fun syncAiRewritePresets(presets: List<AiRewritePresetUi>) {
        val selected = _uiState.value.aiTextRewrite.selectedPresetId
            .takeIf { id -> presets.any { it.id == id } }
            ?: presets.firstOrNull()?.id.orEmpty()
        _uiState.update {
            it.copy(
                aiTextRewrite = it.aiTextRewrite.copy(
                    presets = presets.toImmutableList(),
                    selectedPresetId = selected,
                    rewrittenText = "",
                    reasoningText = "",
                    thinkingDuration = 0,
                    referenceCount = 0,
                    errorMessage = null,
                ),
                aiRewritePresetConfig = it.aiRewritePresetConfig.copy(
                    presets = presets.toImmutableList(),
                ),
            )
        }
    }

    private fun loadAiRewritePresets(): List<AiRewritePresetUi> {
        val defaults = defaultAiRewritePresets()
        if (aiPromptPresetGateway.countByTaskTypeSync(AiTaskType.REWRITE_TEXT) == 0) {
            aiPromptPresetGateway.savePresetsSync(
                defaults.mapIndexed { index, preset ->
                    preset.toAiPromptPreset(index)
                }
            )
        } else {
            val existing = aiPromptPresetGateway.getEnabledByTaskType(AiTaskType.REWRITE_TEXT)
            val defaultsMap = defaults.associateBy { it.id }
            var changed = false
            val updated = existing.map { preset ->
                if (preset.builtIn && defaultsMap.containsKey(preset.id)) {
                    val defaultPreset = defaultsMap[preset.id]!!
                    if (preset.instruction != defaultPreset.instruction || preset.name != defaultPreset.name) {
                        changed = true
                        preset.copy(
                            name = defaultPreset.name,
                            instruction = defaultPreset.instruction,
                            updatedAt = System.currentTimeMillis(),
                        )
                    } else {
                        preset
                    }
                } else {
                    preset
                }
            }
            if (changed) {
                aiPromptPresetGateway.savePresetsSync(updated)
            }
        }
        return aiPromptPresetGateway.getEnabledByTaskType(AiTaskType.REWRITE_TEXT)
            .map { it.toAiRewritePresetUi() }
    }

    private fun saveAiRewritePresets(presets: List<AiRewritePresetUi>) {
        aiPromptPresetGateway.savePresetsSync(
            presets.mapIndexed { index, preset ->
                preset.toAiPromptPreset(index)
            }
        )
    }

    private fun defaultAiRewritePresets(): List<AiRewritePresetUi> {
        return listOf(
            AiRewritePresetUi(
                id = "default_polish",
                name = context.getString(R.string.ai_rewrite_preset_polish_name),
                instruction = context.getString(R.string.ai_rewrite_preset_polish_instruction),
            ),
            AiRewritePresetUi(
                id = "default_convert",
                name = context.getString(R.string.ai_rewrite_preset_convert_name),
                instruction = context.getString(R.string.ai_rewrite_preset_convert_instruction),
            ),
            AiRewritePresetUi(
                id = "default_dialogue",
                name = context.getString(R.string.ai_rewrite_preset_dialogue_name),
                instruction = context.getString(R.string.ai_rewrite_preset_dialogue_instruction),
            ),
            AiRewritePresetUi(
                id = "default_action",
                name = context.getString(R.string.ai_rewrite_preset_action_name),
                instruction = context.getString(R.string.ai_rewrite_preset_action_instruction),
            ),
            AiRewritePresetUi(
                id = "default_concise",
                name = context.getString(R.string.ai_rewrite_preset_concise_name),
                instruction = context.getString(R.string.ai_rewrite_preset_concise_instruction),
            ),
        )
    }

    private fun AiRewritePresetUi.toAiPromptPreset(sortNumber: Int): AiPromptPreset {
        val now = System.currentTimeMillis()
        return AiPromptPreset(
            id = id,
            taskType = AiTaskType.REWRITE_TEXT,
            name = name,
            instruction = instruction,
            builtIn = id.startsWith("default_"),
            sortNumber = sortNumber,
            createdAt = now,
            updatedAt = now,
        )
    }

    private fun AiPromptPreset.toAiRewritePresetUi(): AiRewritePresetUi {
        return AiRewritePresetUi(
            id = id,
            name = name,
            instruction = instruction,
        )
    }

    private fun buildAiRewriteInstruction(
        presetInstruction: String,
        temporaryInstruction: String,
    ): String {
        val temporary = temporaryInstruction.trim()
        if (temporary.isBlank()) return presetInstruction
        return buildString {
            append(presetInstruction)
            append("\n\nTemporary instruction for this rewrite only:\n")
            append(temporary)
        }
    }

    private suspend fun buildAiRewriteReferenceContext(
        request: PendingAiTextRewriteRequest,
    ): AiRewriteReferenceContext = withContext(IO) {
        val book = ReadBook.book
            ?.takeIf { it.bookUrl == request.bookUrl }
            ?: return@withContext AiRewriteReferenceContext()
        val terms = extractAiRewriteReferenceTerms(request.originalText)
        if (terms.isEmpty()) return@withContext AiRewriteReferenceContext()

        val chapters = appDb.bookChapterDao.getChapterList(request.bookUrl)
            .asSequence()
            .filter { it.index != request.chapterIndex }
            .sortedWith(
                compareBy<BookChapter> { kotlin.math.abs(it.index - request.chapterIndex) }
                    .thenBy { it.index }
            )
            .take(AI_REWRITE_REFERENCE_SCAN_CHAPTERS)
            .toList()

        val excerpts = mutableListOf<String>()
        for (chapter in chapters) {
            coroutineContext.ensureActive()
            val content = BookHelp.getContent(book, chapter) ?: continue
            val term = terms.firstOrNull { term ->
                chapter.title.contains(term) || content.contains(term)
            } ?: continue
            val excerpt = extractAiRewriteReferenceExcerpt(content, term)
            if (excerpt.isBlank()) continue
            excerpts += buildString {
                append("Chapter ")
                append(chapter.index + 1)
                if (chapter.title.isNotBlank()) {
                    append(": ")
                    append(chapter.title)
                }
                append("\nKeyword: ")
                append(term)
                append("\n")
                append(excerpt)
            }
            if (excerpts.size >= AI_REWRITE_REFERENCE_MAX_EXCERPTS) break
        }

        if (excerpts.isEmpty()) {
            AiRewriteReferenceContext()
        } else {
            AiRewriteReferenceContext(
                text = excerpts.joinToString("\n\n---\n\n"),
                count = excerpts.size,
            )
        }
    }

    private fun extractAiRewriteReferenceTerms(text: String): List<String> {
        val stopWords = setOf(
            "自己", "他们", "她们", "你们", "我们", "这个", "那个", "什么", "只是", "没有",
            "不是", "已经", "知道", "起来", "一下", "心里", "眼前", "声音", "时候", "突然",
            "微微", "终于", "如果", "因为", "所以", "但是", "然后", "似乎", "仿佛", "开始",
        )
        val counts = linkedMapOf<String, Int>()
        fun addTerm(term: String) {
            val normalized = term.trim()
            if (normalized.length < 2 || normalized in stopWords) return
            counts[normalized] = (counts[normalized] ?: 0) + 1
        }

        Regex("""([\u4e00-\u9fa5]{2,4})(?:说|问|道|喊|叫|笑|答|叹|想|看|望|皱眉|点头|摇头)""")
            .findAll(text)
            .forEach { match -> addTerm(match.groupValues[1]) }
        Regex("""\b[A-Z][A-Za-z]{2,}\b""")
            .findAll(text)
            .forEach { match -> addTerm(match.value) }

        return counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
            .take(6)
    }

    private fun extractAiRewriteReferenceExcerpt(content: String, term: String): String {
        val paragraphs = content.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val paragraphIndex = paragraphs.indexOfFirst { it.contains(term) }
        if (paragraphIndex >= 0) {
            val start = (paragraphIndex - 1).coerceAtLeast(0)
            val end = (paragraphIndex + 2).coerceAtMost(paragraphs.size)
            return trimAiRewriteReferenceExcerpt(
                paragraphs.subList(start, end).joinToString("\n"),
                term,
            )
        }
        return trimAiRewriteReferenceExcerpt(content, term)
    }

    private fun trimAiRewriteReferenceExcerpt(text: String, term: String): String {
        if (text.length <= AI_REWRITE_REFERENCE_EXCERPT_CHARS) return text.trim()
        val index = text.indexOf(term).takeIf { it >= 0 } ?: 0
        val start = (index - AI_REWRITE_REFERENCE_EXCERPT_CHARS / 2).coerceAtLeast(0)
        val end = (start + AI_REWRITE_REFERENCE_EXCERPT_CHARS).coerceAtMost(text.length)
        return text.substring(start, end).trim()
    }

    private fun isCurrentAiTextClean(request: PendingAiTextCleanRequest): Boolean {
        val state = _uiState.value
        return state.activeSheet is ReadBookSheet.AiTextClean &&
                state.aiTextClean.bookUrl == request.bookUrl &&
                state.aiTextClean.chapterIndex == request.chapterIndex &&
                state.aiTextClean.originalText == request.originalText
    }

    private fun isCurrentAiTextRewrite(request: PendingAiTextRewriteRequest): Boolean {
        val state = _uiState.value
        return state.aiTextRewrite.bookUrl == request.bookUrl &&
                state.aiTextRewrite.chapterIndex == request.chapterIndex &&
                state.aiTextRewrite.originalText == request.originalText
    }

    private fun buildSelectionContext(
        content: String,
        selectedText: String,
        approximatePosition: Int,
    ): Pair<String, String> {
        if (content.isBlank()) return "" to ""
        val start = findClosestOccurrence(content, selectedText, approximatePosition)
        if (start < 0) return "" to ""
        val end = start + selectedText.length
        return content.substring((start - AI_TEXT_CONTEXT_CHARS).coerceAtLeast(0), start) to
                content.substring(end, (end + AI_TEXT_CONTEXT_CHARS).coerceAtMost(content.length))
    }

    private fun findClosestOccurrence(
        content: String,
        selectedText: String,
        approximatePosition: Int,
    ): Int {
        var match = content.indexOf(selectedText)
        if (match < 0) return -1
        var closest = match
        var closestDistance = kotlin.math.abs(match - approximatePosition)
        while (match >= 0) {
            val distance = kotlin.math.abs(match - approximatePosition)
            if (distance < closestDistance) {
                closest = match
                closestDistance = distance
            }
            match = content.indexOf(selectedText, match + 1)
        }
        return closest
    }

    private fun normalizeAiReplacementText(text: String): String {
        val indent = ReadBookConfig.paragraphIndent
        return text.lines()
            .joinToString("\n") { line -> line.removePrefix(indent).trim() }
            .trim()
    }

    private fun aiErrorMessage(error: Throwable): String {
        return when {
            error.message?.contains("No AI model configured", ignoreCase = true) == true ->
                context.getString(R.string.ai_model_not_configured)

            else -> error.localizedMessage ?: context.getString(R.string.error)
        }
    }

    // Backward-compatible alias for Activity
    fun refreshContentAll(book: Book) {
        refreshAllChapters()
    }

    fun saveContent(book: Book, content: String, chapterIndex: Int = ReadBook.durChapterIndex) {
        execute {
            appDb.bookChapterDao.getChapter(book.bookUrl, chapterIndex)
                ?.let { chapter ->
                    BookHelp.saveText(book, chapter, content)
                    ReadBook.loadContent(chapterIndex, resetPageOffset = false)
                }
        }
    }

    private fun openContentEdit() {
        pendingContentEditCursorOffset = currentContentEditOffset()
        pendingContentEditAnchor = currentContentEditAnchor()
        _uiState.update { it.copy(activeSheet = ReadBookSheet.ContentEdit) }
    }

    private fun currentContentEditPage(): TextPage? {
        return ReadBook.curTextChapter?.getPage(ReadBook.durPageIndex)
    }

    private fun currentContentEditOffset(): Int {
        val page = currentContentEditPage()
        return page?.lines
            ?.firstOrNull { !it.isTitle && it.text.isNotBlank() }
            ?.chapterPosition
            ?: page?.lines
                ?.firstOrNull { !it.isTitle }
                ?.chapterPosition
            ?: ReadBook.durChapterPos
    }

    private fun currentContentEditAnchor(): String? {
        return currentContentEditPage()
            ?.lines
            ?.firstOrNull { !it.isTitle && it.text.isNotBlank() }
            ?.text
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    private fun resolveContentEditCursorOffset(text: String): Int {
        if (text.isEmpty()) {
            clearPendingContentEditLocation()
            return 0
        }
        val preferred = (pendingContentEditCursorOffset ?: currentContentEditOffset())
            .coerceIn(0, text.length)
        val anchor = pendingContentEditAnchor ?: currentContentEditAnchor()
        clearPendingContentEditLocation()
        if (anchor.isNullOrBlank()) {
            return preferred
        }
        val startIndex = (preferred - 200).coerceAtLeast(0)
        val nearIndex = text.indexOf(anchor, startIndex = startIndex)
        if (nearIndex >= 0) {
            return nearIndex
        }
        val anyIndex = text.indexOf(anchor)
        return if (anyIndex >= 0) anyIndex else preferred
    }

    private fun clearPendingContentEditLocation() {
        pendingContentEditCursorOffset = null
        pendingContentEditAnchor = null
    }

    private fun loadContentEdit() {
        _uiState.update { it.copy(contentEditLoading = true, contentEditText = "") }
        execute {
            val book = ReadBook.book ?: return@execute
            val chapter = appDb.bookChapterDao
                .getChapter(book.bookUrl, ReadBook.durChapterIndex)
                ?: return@execute
            val title = chapter.getDisplayTitle()
            val contentProcessor = ContentProcessor.get(book.name, book.origin)
            val rawContent = BookHelp.getContent(book, chapter) ?: return@execute
            val text = contentProcessor.getContent(book, chapter, rawContent, includeTitle = false)
                .toString()
            val cursorOffset = resolveContentEditCursorOffset(text)
            _uiState.update {
                it.copy(
                    contentEditText = text,
                    contentEditTitle = title,
                    contentEditCursorOffset = cursorOffset,
                    contentEditIsLocalTxt = book.isLocalTxt,
                )
            }
        }.onFinally {
            _uiState.update { it.copy(contentEditLoading = false) }
        }
    }

    private fun saveContentEdit(content: String, saveToSource: Boolean) {
        execute {
            val book = ReadBook.book ?: return@execute
            val chapter = appDb.bookChapterDao
                .getChapter(book.bookUrl, ReadBook.durChapterIndex)
                ?: return@execute
            BookHelp.saveText(book, chapter, content, saveToSource)
            ReadBook.loadContent(ReadBook.durChapterIndex, resetPageOffset = false)
        }
    }

    private fun resetContentEdit() {
        _uiState.update { it.copy(contentEditLoading = true) }
        execute {
            val book = ReadBook.book ?: return@execute
            val chapter = appDb.bookChapterDao
                .getChapter(book.bookUrl, ReadBook.durChapterIndex)
                ?: return@execute
            BookHelp.delContent(book, chapter)
            if (!book.isLocal) {
                ReadBook.bookSource?.let { bookSource ->
                    WebBook.getContentAwait(bookSource, book, chapter)
                }
            }
            val contentProcessor = ContentProcessor.get(book.name, book.origin)
            val rawContent = BookHelp.getContent(book, chapter)
            val text = if (rawContent != null) {
                contentProcessor.getContent(book, chapter, rawContent, includeTitle = false)
                    .toString()
            } else {
                ""
            }
            val cursorOffset = resolveContentEditCursorOffset(text)
            _uiState.update {
                it.copy(
                    contentEditText = text,
                    contentEditCursorOffset = cursorOffset,
                    contentEditLoading = false,
                )
            }
            ReadBook.loadContent(ReadBook.durChapterIndex, resetPageOffset = false)
        }.onError {
            _uiState.update { it.copy(contentEditLoading = false) }
        }
    }

    fun reverseContent() {
        execute {
            val book = ReadBook.book ?: return@execute
            val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, ReadBook.durChapterIndex)
                ?: return@execute
            val content = BookHelp.getContent(book, chapter) ?: return@execute
            val stringBuilder = StringBuilder()
            content.toStringArray().forEach {
                stringBuilder.insert(0, it)
            }
            BookHelp.saveText(book, chapter, stringBuilder.toString())
            ReadBook.loadContent(ReadBook.durChapterIndex, resetPageOffset = false)
        }
    }

    // Backward-compatible overload for Activity
    fun reverseContent(book: Book) {
        reverseContent()
    }

    fun searchResultPositions(
        textChapter: TextChapter,
        searchResult: SearchResult,
        query: String = _uiState.value.searchContentQuery,
    ): Array<Int> {
        val pages = textChapter.pages
        val content = textChapter.getContent()
        if (pages.isEmpty()) return arrayOf(-1, 0, 0, 0, 0, 0)

        val match = findSearchResultMatch(content, searchResult, query)
            ?: return arrayOf(-1, 0, 0, 0, 0, 0)
        val contentPosition = match.first
        val queryLength = match.second
        if (contentPosition < 0 || queryLength <= 0) {
            return arrayOf(-1, 0, 0, 0, 0, 0)
        }

        val start = findSearchTextPoint(pages, contentPosition, preferPreviousLine = false)
            ?: return arrayOf(-1, 0, 0, 0, 0, 0)
        val end = findSearchTextPoint(
            pages,
            contentPosition + queryLength - 1,
            preferPreviousLine = true
        ) ?: start
        return arrayOf(
            start.pageIndex,
            start.lineIndex,
            start.charIndex,
            end.pageIndex - start.pageIndex,
            end.lineIndex,
            end.charIndex
        )
    }

    private fun findSearchResultMatch(
        content: String,
        searchResult: SearchResult,
        query: String,
    ): Pair<Int, Int>? {
        if (query.isEmpty()) return null
        val directLength = if (searchResult.matchLength > 0) searchResult.matchLength else query.length
        val directIndex = searchResult.queryIndexInChapter
        if (directIndex >= 0 && directIndex + directLength <= content.length) {
            val directMatch = if (searchResult.isRegex) {
                runCatching {
                    Regex(query).matches(content.substring(directIndex, directIndex + directLength))
                }.getOrDefault(false)
            } else {
                content.regionMatches(
                    directIndex,
                    query,
                    0,
                    query.length,
                    ignoreCase = false
                )
            }
            if (directMatch) {
                return directIndex to directLength
            }
        }
        if (searchResult.isRegex) {
            return runCatching {
                Regex(query).findAll(content)
                    .drop(searchResult.resultCountWithinChapter)
                    .firstOrNull()
                    ?.let { it.range.first to it.value.length }
            }.getOrNull()
        }

        var count = 0
        var index = content.indexOf(query)
        while (count != searchResult.resultCountWithinChapter && index >= 0) {
            index = content.indexOf(query, index + query.length)
            count += 1
        }
        return index.takeIf { it >= 0 }?.let { it to query.length }
    }

    private fun findSearchTextPoint(
        pages: List<TextPage>,
        contentPosition: Int,
        preferPreviousLine: Boolean,
    ): SearchTextPoint? {
        var fallback: SearchTextPoint? = null
        pages.forEachIndexed { pageIndex, page ->
            page.lines.forEachIndexed { lineIndex, line ->
                if (line.columns.isEmpty()) return@forEachIndexed
                val lineStart = line.chapterPosition
                val lineEndExclusive = lineStart + line.charSize
                if (contentPosition in lineStart until lineEndExclusive) {
                    return SearchTextPoint(
                        pageIndex = pageIndex,
                        lineIndex = lineIndex,
                        charIndex = (contentPosition - lineStart).coerceIn(0, line.columns.lastIndex)
                    )
                }
                if (preferPreviousLine && line.isParagraphEnd && contentPosition == lineEndExclusive) {
                    return SearchTextPoint(
                        pageIndex = pageIndex,
                        lineIndex = lineIndex,
                        charIndex = line.columns.lastIndex
                    )
                }
                if (contentPosition >= lineEndExclusive) {
                    fallback = SearchTextPoint(
                        pageIndex = pageIndex,
                        lineIndex = lineIndex,
                        charIndex = line.columns.lastIndex
                    )
                }
            }
        }
        return fallback
    }

    /**
     * Compute the search result position and emit [ReadBookEffect.NavigateToSearchResult]
     * so the Controller can navigate and highlight.
     */
    private fun navigateToSearchResult(result: SearchResult) {
        val query = _uiState.value.searchContentQuery
        if (query.isEmpty()) return
        val chapterIndex = result.chapterIndex
        val textChapter = ReadBook.curTextChapter
        if (textChapter != null && textChapter.chapter.index == chapterIndex) {
            val pos = searchResultPositions(textChapter, result, query)
            val lineIndex = pos[1]
            val charIndex = pos[2]
            val endRelativePage = pos[3]
            val endLineIndex = pos[4]
            val endCharIndex = pos[5]
            _effects.tryEmit(
                ReadBookEffect.NavigateToSearchResult(
                    result = result,
                    chapterIndex = chapterIndex,
                    pageIndex = pos[0],
                    lineIndex = lineIndex,
                    startCharIndex = charIndex,
                    endRelativePage = endRelativePage,
                    endLineIndex = endLineIndex,
                    endCharIndex = endCharIndex,
                )
            )
        } else {
            // Chapter not loaded — emit with -1 so the Controller knows to open the chapter first
            _effects.tryEmit(
                ReadBookEffect.NavigateToSearchResult(
                    result = result,
                    chapterIndex = chapterIndex,
                    pageIndex = -1,
                    lineIndex = 0,
                    startCharIndex = 0,
                    endRelativePage = 0,
                    endLineIndex = 0,
                    endCharIndex = 0,
                )
            )
        }
    }

    fun reverseRemoveSameTitle() {
        execute {
            val book = ReadBook.book ?: return@execute
            val textChapter = ReadBook.curTextChapter ?: return@execute
            BookHelp.setRemoveSameTitle(
                book, textChapter.chapter, !textChapter.sameTitleRemoved
            )
            ReadBook.loadContent(ReadBook.durChapterIndex)
        }
    }

    fun refreshImage(src: String) {
        execute {
            ReadBook.book?.let { book ->
                val vFile = BookHelp.getImage(book, src)
                ImageProvider.bitmapLruCache.remove(vFile.absolutePath)
                vFile.delete()
            }
        }.onFinally {
            ReadBook.loadContent(false)
        }
    }

    fun saveImage(src: String?) {
        src ?: return
        val book = ReadBook.book ?: return

        execute {
            val image = BookHelp.getImage(book, src)
            val byteArray = image.readBytes()
            val success = ImageSaveUtils.saveImageToGallery(
                context,
                byteArray,
                folderName = "Legado"
            )
            if (!success) throw NoStackTraceException(
                context.getString(R.string.save_image_failed)
            )
        }.onError {
            context.toastOnUi(context.getString(
                R.string.save_image_failed_with_error,
                it.localizedMessage.orEmpty(),
            ))
        }.onSuccess {
            context.toastOnUi(R.string.saved_to_gallery)
        }
    }

    fun replaceRuleChanged() {
        execute {
            ReadBook.book?.let {
                ContentProcessor.get(it.name, it.origin).upReplaceRules()
                ReadBook.loadContent(resetPageOffset = false)
            }
        }
    }

    private fun loadContentProcesses() {
        val book = ReadBook.book ?: return
        val chapterIndex = ReadBook.durChapterIndex
        _uiState.update {
            it.copy(
                contentProcessConfig = it.contentProcessConfig.copy(
                    isLoading = true,
                    errorMessage = null,
                )
            )
        }
        viewModelScope.launch(IO) {
            runCatching {
                bookContentProcessGateway.getForChapter(book.bookUrl, chapterIndex)
                    .mapNotNull { it.toContentProcessItemUi() }
                    .toImmutableList()
            }.onSuccess { items ->
                _uiState.update {
                    it.copy(
                        contentProcessConfig = it.contentProcessConfig.copy(
                            isLoading = false,
                            items = items,
                            errorMessage = null,
                        )
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        contentProcessConfig = it.contentProcessConfig.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: context.getString(R.string.error),
                        )
                    )
                }
            }
        }
    }

    private fun toggleContentProcess(id: String, enabled: Boolean) {
        viewModelScope.launch(IO) {
            runCatching {
                bookContentProcessGateway.setEnabled(id, enabled)
            }.onSuccess {
                reloadCurrentChapterAfterContentProcessChanged()
                loadContentProcesses()
            }.onFailure { error ->
                _effects.tryEmit(
                    ReadBookEffect.ShowToast(error.localizedMessage ?: context.getString(R.string.error))
                )
            }
        }
    }

    private fun deletePendingContentProcess() {
        val item = _uiState.value.contentProcessConfig.deleteItem ?: return
        viewModelScope.launch(IO) {
            runCatching {
                bookContentProcessGateway.delete(item.id)
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        contentProcessConfig = it.contentProcessConfig.copy(deleteItem = null)
                    )
                }
                reloadCurrentChapterAfterContentProcessChanged()
                loadContentProcesses()
            }.onFailure { error ->
                _effects.tryEmit(
                    ReadBookEffect.ShowToast(error.localizedMessage ?: context.getString(R.string.error))
                )
            }
        }
    }

    private fun reloadCurrentChapterAfterContentProcessChanged(
        bookUrl: String? = null,
        chapterIndex: Int = ReadBook.durChapterIndex,
    ) {
        val book = ReadBook.book ?: return
        if (bookUrl != null && book.bookUrl != bookUrl) return
        if (ReadBook.durChapterIndex != chapterIndex) return
        ReadBook.clearTextChapter()
        for (index in chapterIndex - 1..chapterIndex + 1) {
            ReadBook.removeLoading(index)
        }
        ReadBook.loadContent(resetPageOffset = false)
    }

    private fun BookContentProcess.toContentProcessItemUi(): ContentProcessItemUi? {
        val anchor = GSON.fromJsonObject<TextProcessAnchor>(anchorJson).getOrNull()
            ?: return null
        val action = GSON.fromJsonObject<TextProcessAction>(actionJson).getOrNull()
            ?: return null
        return ContentProcessItemUi(
            id = id,
            kind = kind,
            actionType = action.type,
            enabled = enabled && status == BookContentProcess.STATUS_ACTIVE,
            chapterIndex = chapterIndex ?: anchor.chapterIndex,
            selectedText = anchor.selectedText,
            replacementText = action.replacement ?: action.text.orEmpty(),
            createdAt = createdAt,
        )
    }

    private fun changeReplaceRule(enabled: Boolean) {
        ReadBook.book?.let {
            it.setUseReplaceRule(enabled)
            ReadBook.saveRead()
            _uiState.update { state ->
                state.copy(useReplaceRule = enabled, replaceRuleEnabled = enabled)
            }
            replaceRuleChanged()
        }
    }

    private fun saveBookmark(bookmark: Bookmark) {
        viewModelScope.launch(IO) {
            appDb.bookmarkDao.insert(bookmark)
            _uiState.update {
                it.copy(
                    activeSheet = null,
                    menuState = ReadBookMenuState(),
                )
            }
        }
    }

    private fun deleteBookmark(bookmark: Bookmark) {
        viewModelScope.launch(IO) {
            appDb.bookmarkDao.delete(bookmark)
            _uiState.update {
                it.copy(
                    activeSheet = null,
                    menuState = ReadBookMenuState(),
                )
            }
        }
    }

    private fun openReadMenuRoute(route: ReadBookMenuRoute) {
        _uiState.update {
            it.copy(
                menuState = ReadBookMenuState(
                    visible = true,
                    routeStack = kotlinx.collections.immutable.persistentListOf(
                        ReadBookMenuRoute.Main,
                        route,
                    ),
                ),
                readAloudTtsTimer = if (
                    route == ReadBookMenuRoute.ReadAloud && BaseReadAloudService.isRun
                ) {
                    BaseReadAloudService.timeMinute.coerceAtLeast(0)
                } else {
                    it.readAloudTtsTimer
                },
            )
        }
    }

    @Suppress("LongMethod")
    private fun handleConfigUpdate(update: ConfigUpdate) {
        when (update) {
            // --- Text style ---
            is ConfigUpdate.TextSize -> ReadBookConfig.textSize = update.value
            is ConfigUpdate.LetterSpacing -> ReadBookConfig.letterSpacing = update.value
            is ConfigUpdate.LineSpacing -> ReadBookConfig.lineSpacingExtra = update.value
            is ConfigUpdate.ParagraphSpacing -> ReadBookConfig.paragraphSpacing = update.value
            is ConfigUpdate.ParagraphIndent -> ReadBookConfig.paragraphIndent = update.value
            is ConfigUpdate.TextItalic -> ReadBookConfig.textItalic = update.value
            is ConfigUpdate.TextBold -> ReadBookConfig.textBold = update.value
            is ConfigUpdate.TextColor -> ReadBookConfig.durConfig.setCurTextColor(update.color)
            is ConfigUpdate.TextAccentColor -> ReadBookConfig.durConfig.setCurTextAccentColor(update.color)

            // --- Title style ---
            is ConfigUpdate.TitleMode -> ReadBookConfig.titleMode = update.value
            is ConfigUpdate.TitleBold -> ReadBookConfig.titleBold = update.value
            is ConfigUpdate.TitleSegScaling -> ReadBookConfig.titleSegScaling = update.value
            is ConfigUpdate.TitleLineSpacingExtra -> ReadBookConfig.titleLineSpacingExtra = update.value
            is ConfigUpdate.TitleLineSpacingSub -> ReadBookConfig.titleLineSpacingSub = update.value
            is ConfigUpdate.TitleSize -> ReadBookConfig.titleSize = update.value
            is ConfigUpdate.TitleTopSpacing -> ReadBookConfig.titleTopSpacing = update.value
            is ConfigUpdate.TitleBottomSpacing -> ReadBookConfig.titleBottomSpacing = update.value
            is ConfigUpdate.TitleColor -> ReadBookConfig.titleColor = update.color
            is ConfigUpdate.TitleColorNight -> ReadBookConfig.titleColorNight = update.color
            is ConfigUpdate.TitleFont -> ReadBookConfig.titleFont = update.path
            is ConfigUpdate.TitleSegType -> ReadBookConfig.titleSegType = update.value
            is ConfigUpdate.TitleSegDistance -> ReadBookConfig.titleSegDistance = update.value
            is ConfigUpdate.TitleSegFlag -> ReadBookConfig.titleSegFlag = update.value

            // --- Header / footer tips ---
            is ConfigUpdate.HeaderMode -> ReadBookConfig.headerMode = update.value
            is ConfigUpdate.FooterMode -> ReadBookConfig.footerMode = update.value
            is ConfigUpdate.TipHeaderLeft -> ReadBookConfig.tipHeaderLeft = update.value
            is ConfigUpdate.TipHeaderMiddle -> ReadBookConfig.tipHeaderMiddle = update.value
            is ConfigUpdate.TipHeaderRight -> ReadBookConfig.tipHeaderRight = update.value
            is ConfigUpdate.TipFooterLeft -> ReadBookConfig.tipFooterLeft = update.value
            is ConfigUpdate.TipFooterMiddle -> ReadBookConfig.tipFooterMiddle = update.value
            is ConfigUpdate.TipFooterRight -> ReadBookConfig.tipFooterRight = update.value
            is ConfigUpdate.HeaderFont -> ReadBookConfig.headerFont = update.path
            is ConfigUpdate.HeaderFontSize -> ReadBookConfig.headerFontSize = update.value
            is ConfigUpdate.TipHeaderColor -> ReadBookConfig.tipHeaderColor = update.color
            is ConfigUpdate.TipHeaderColorNight -> ReadBookConfig.tipHeaderColorNight = update.color
            is ConfigUpdate.TipFooterColor -> ReadBookConfig.tipFooterColor = update.color
            is ConfigUpdate.TipFooterColorNight -> ReadBookConfig.tipFooterColorNight = update.color
            is ConfigUpdate.TipDividerColor -> ReadBookConfig.tipDividerColor = update.color

            // --- Layout / style ---
            is ConfigUpdate.StyleSelect -> {
                ReadBookConfig.styleSelect = update.index
                viewModelScope.launch {
                    readSettingsRepository.setStyleSelect(ReadBookConfig.isComic, update.index)
                }
            }
            is ConfigUpdate.ShareLayout -> {
                ReadBookConfig.shareLayout = update.value
                viewModelScope.launch {
                    readSettingsRepository.setShareLayout(update.value)
                }
            }
            is ConfigUpdate.PageAnim -> ReadBookConfig.pageAnim = update.value

            // --- Menu appearance ---
            is ConfigUpdate.MenuBgColor -> {
                ReadBookConfig.readMenuBgColor = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBgColor(update.color)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }
            is ConfigUpdate.MenuAccentColor -> {
                ReadBookConfig.readMenuAccentColor = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuAccentColor(update.color)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }
            is ConfigUpdate.MenuContainerColor -> {
                ReadBookConfig.readMenuContainerColor = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuContainerColor(update.color)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }
            is ConfigUpdate.MenuBgColorNight -> {
                ReadBookConfig.readMenuBgColorNight = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBgColorNight(update.color)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }
            is ConfigUpdate.MenuAccentColorNight -> {
                ReadBookConfig.readMenuAccentColorNight = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuAccentColorNight(update.color)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }
            is ConfigUpdate.MenuContainerColorNight -> {
                ReadBookConfig.readMenuContainerColorNight = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuContainerColorNight(update.color)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }
            is ConfigUpdate.MenuTextColor -> {
                ReadBookConfig.readMenuTextColor = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuTextColor(update.color)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(readMenuTextColor = update.color))
                }
            }
            is ConfigUpdate.MenuTextColorNight -> {
                ReadBookConfig.readMenuTextColorNight = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuTextColorNight(update.color)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(readMenuTextColorNight = update.color))
                }
            }
            is ConfigUpdate.MenuColorMode -> {
                val value = update.value.coerceIn(0, 1)
                ReadBookConfig.readMenuColorMode = value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuColorMode(value)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }
            is ConfigUpdate.ReadBarStyle -> {
                val value = update.value.coerceIn(0, 2)
                ReadConfig.readBarStyle = value
                viewModelScope.launch {
                    readSettingsRepository.setReadBarStyle(value)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }

            // --- Menu bar border ---
            is ConfigUpdate.BorderWidth -> {
                ReadBookConfig.readMenuBorderWidth = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBorderWidth(update.value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuBorderWidth = update.value)) }
            }
            is ConfigUpdate.BorderColor -> {
                ReadBookConfig.readMenuBorderColor = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBorderColor(update.color)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuBorderColor = update.color)) }
            }
            is ConfigUpdate.BorderColorNight -> {
                ReadBookConfig.readMenuBorderColorNight = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBorderColorNight(update.color)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuBorderColorNight = update.color)) }
            }

            // --- Shadow ---
            is ConfigUpdate.TextShadow -> ReadBookConfig.textShadow = update.value
            is ConfigUpdate.ShadowRadius -> ReadBookConfig.shadowRadius = update.value
            is ConfigUpdate.ShadowDx -> ReadBookConfig.shadowDx = update.value
            is ConfigUpdate.ShadowDy -> ReadBookConfig.shadowDy = update.value
            is ConfigUpdate.ShadowColor -> ReadBookConfig.durConfig.setCurShadColor(update.color)

            // --- Underline ---
            is ConfigUpdate.Underline -> ReadBookConfig.underline = update.value
            is ConfigUpdate.DottedLine -> ReadBookConfig.dottedLine = update.value
            is ConfigUpdate.UnderlineExtend -> ReadBookConfig.underlineExtend = update.value
            is ConfigUpdate.UnderlineHeight -> ReadBookConfig.underlineHeight = update.value
            is ConfigUpdate.UnderlinePadding -> ReadBookConfig.underlinePadding = update.value
            is ConfigUpdate.DottedBase -> ReadBookConfig.durConfig.dottedBase = update.value
            is ConfigUpdate.DottedRatio -> ReadBookConfig.durConfig.dottedRatio = update.value
            is ConfigUpdate.UnderlineColor -> ReadBookConfig.durConfig.setUnderlineColor(update.color)

            // --- Body padding ---
            is ConfigUpdate.PaddingTop -> ReadBookConfig.paddingTop = update.value
            is ConfigUpdate.PaddingBottom -> ReadBookConfig.paddingBottom = update.value
            is ConfigUpdate.PaddingLeft -> ReadBookConfig.paddingLeft = update.value
            is ConfigUpdate.PaddingRight -> ReadBookConfig.paddingRight = update.value

            // --- Header padding ---
            is ConfigUpdate.HeaderPaddingTop -> ReadBookConfig.headerPaddingTop = update.value
            is ConfigUpdate.HeaderPaddingBottom -> ReadBookConfig.headerPaddingBottom = update.value
            is ConfigUpdate.HeaderPaddingLeft -> ReadBookConfig.headerPaddingLeft = update.value
            is ConfigUpdate.HeaderPaddingRight -> ReadBookConfig.headerPaddingRight = update.value
            is ConfigUpdate.ShowHeaderLine -> ReadBookConfig.showHeaderLine = update.value

            // --- Footer padding ---
            is ConfigUpdate.FooterPaddingTop -> ReadBookConfig.footerPaddingTop = update.value
            is ConfigUpdate.FooterPaddingBottom -> ReadBookConfig.footerPaddingBottom = update.value
            is ConfigUpdate.FooterPaddingLeft -> ReadBookConfig.footerPaddingLeft = update.value
            is ConfigUpdate.FooterPaddingRight -> ReadBookConfig.footerPaddingRight = update.value
            is ConfigUpdate.ShowFooterLine -> ReadBookConfig.showFooterLine = update.value

            // --- Background / display ---
            is ConfigUpdate.BgStr -> ReadBookConfig.durConfig.bgStr = update.value
            is ConfigUpdate.BgStrNight -> ReadBookConfig.durConfig.bgStrNight = update.value
            is ConfigUpdate.BgStrEInk -> ReadBookConfig.durConfig.bgStrEInk = update.value
            is ConfigUpdate.BgType -> ReadBookConfig.durConfig.bgType = update.value
            is ConfigUpdate.BgTypeNight -> ReadBookConfig.durConfig.bgTypeNight = update.value
            is ConfigUpdate.BgTypeEInk -> ReadBookConfig.durConfig.bgTypeEInk = update.value
            is ConfigUpdate.BgAlpha -> ReadBookConfig.bgAlpha = update.value
            is ConfigUpdate.StatusIconDark -> ReadBookConfig.durConfig.setCurStatusIconDark(update.value)
            is ConfigUpdate.StyleName -> ReadBookConfig.durConfig.name = update.value
            is ConfigUpdate.MenuIconShowText -> {
                ReadBookConfig.readMenuIconShowText = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuIconShowText(update.value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuIconShowText = update.value)) }
            }
            is ConfigUpdate.MenuIconStyle -> {
                val value = update.value.coerceIn(0, 2)
                ReadBookConfig.readMenuIconStyle = value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuIconStyle(value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuIconStyle = value)) }
            }
            is ConfigUpdate.MenuIconItemsPerRow -> {
                val value = update.value.coerceIn(2, 8)
                ReadBookConfig.readMenuIconItemsPerRow = value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuIconItemsPerRow(value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuIconItemsPerRow = value)) }
            }
            is ConfigUpdate.MenuIconRowCount -> {
                val value = update.value.coerceIn(1, 2)
                ReadBookConfig.readMenuIconRowCount = value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuIconRowCount(value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuIconRowCount = value)) }
            }
            is ConfigUpdate.MenuBottomCornerRadius -> {
                val value = update.value.coerceIn(0, 32)
                ReadBookConfig.readMenuBottomCornerRadius = value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBottomCornerRadius(value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuBottomCornerRadius = value)) }
            }
            is ConfigUpdate.FloatingBottomBar -> {
                ReadBookConfig.readMenuFloatingBottomBar = update.value
                val needsBlurFallback = !update.value &&
                        ReadBookConfig.readMenuBottomBarBlurMode == ReadMenuBlurMode.LiquidGlass
                if (needsBlurFallback) {
                    ReadBookConfig.readMenuBottomBarBlurMode = ReadMenuBlurMode.Haze
                }
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuFloatingBottomBar(update.value)
                    if (needsBlurFallback) {
                        readSettingsRepository.setReadMenuBottomBarBlurMode(ReadMenuBlurMode.Haze)
                    }
                }
                _uiState.update {
                    it.copy(
                        menuConfig = it.menuConfig.copy(
                            readMenuFloatingBottomBar = update.value,
                            readMenuBottomBarBlurMode = if (needsBlurFallback) ReadMenuBlurMode.Haze
                            else it.menuConfig.readMenuBottomBarBlurMode,
                        )
                    )
                }
            }
            is ConfigUpdate.ShowMenuIcon -> {
                ReadBookConfig.showMenuIcon = update.value
                viewModelScope.launch {
                    readSettingsRepository.setShowMenuIcon(update.value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(showMenuIcon = update.value)) }
            }
            is ConfigUpdate.MenuTopBarBlurMode -> {
                val mode = update.value.coerceIn(0, 2).let {
                    if (it == ReadMenuBlurMode.LiquidGlass) ReadMenuBlurMode.Haze else it
                }
                ReadBookConfig.readMenuTopBarBlurMode = mode
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuTopBarBlurMode(mode)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(readMenuTopBarBlurMode = mode))
                }
            }

            is ConfigUpdate.MenuBottomBarBlurMode -> {
                val mode = update.value.coerceIn(0, 2)
                ReadBookConfig.readMenuBottomBarBlurMode = mode
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBottomBarBlurMode(mode)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(readMenuBottomBarBlurMode = mode))
                }
            }

            is ConfigUpdate.MenuTopBarLiquidGlassButtons -> {
                ReadBookConfig.readMenuTopBarLiquidGlassButtons = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuTopBarLiquidGlassButtons(update.value)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(readMenuTopBarLiquidGlassButtons = update.value))
                }
            }

            is ConfigUpdate.MenuTopBarTitleCapsule -> {
                ReadBookConfig.readMenuTopBarTitleCapsule = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuTopBarTitleCapsule(update.value)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(readMenuTopBarTitleCapsule = update.value))
                }
            }

            is ConfigUpdate.MenuBottomBarLiquidGlassButtons -> {
                ReadBookConfig.readMenuBottomBarLiquidGlassButtons = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBottomBarLiquidGlassButtons(update.value)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(readMenuBottomBarLiquidGlassButtons = update.value))
                }
            }

            is ConfigUpdate.MenuTopBarBlurSelection -> {
                val mode = update.mode.coerceIn(0, 2).let {
                    if (it == ReadMenuBlurMode.LiquidGlass) ReadMenuBlurMode.Haze else it
                }
                val style = update.style.coerceIn(0, 1)
                ReadBookConfig.readMenuTopBarBlurMode = mode
                ReadBookConfig.readMenuTopBarBlurStyle = style
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuTopBarBlurMode(mode)
                    readSettingsRepository.setReadMenuTopBarBlurStyle(style)
                }
                _uiState.update {
                    it.copy(
                        menuConfig = it.menuConfig.copy(
                            readMenuTopBarBlurMode = mode,
                            readMenuTopBarBlurStyle = style,
                        )
                    )
                }
            }

            is ConfigUpdate.MenuBottomBarBlurStyle -> {
                val style = update.value.coerceIn(0, 1)
                ReadBookConfig.readMenuBottomBarBlurStyle = style
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBottomBarBlurStyle(style)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(readMenuBottomBarBlurStyle = style))
                }
            }
            is ConfigUpdate.MenuBlurRadius -> {
                ReadBookConfig.readMenuBlurRadius = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBlurRadius(update.value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuBlurRadius = update.value)) }
            }
            is ConfigUpdate.MenuBlurAlpha -> {
                ReadBookConfig.readMenuBlurAlpha = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBlurAlpha(update.value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuBlurAlpha = update.value)) }
            }
            is ConfigUpdate.MenuBlurColor -> {
                ReadBookConfig.readMenuBlurColor = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBlurColor(update.color)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuBlurColor = update.color)) }
            }
            is ConfigUpdate.MenuBlurColorNight -> {
                ReadBookConfig.readMenuBlurColorNight = update.color
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuBlurColorNight(update.color)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuBlurColorNight = update.color)) }
            }
            is ConfigUpdate.MenuPaletteStyle -> {
                ReadBookConfig.readMenuPaletteStyle = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuPaletteStyle(update.value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuPaletteStyle = update.value)) }
            }
            is ConfigUpdate.MenuLensRadius -> {
                ReadBookConfig.readMenuLensRadius = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuLensRadius(update.value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuLensRadius = update.value)) }
            }
            is ConfigUpdate.MenuCustomIcon -> {
                val icons = ReadBookConfig.readMenuCustomIcons.toMutableMap()
                if (update.path.isBlank()) {
                    icons.remove(update.id)?.let { path ->
                        runCatching { java.io.File(path).delete() }
                    }
                } else {
                    icons[update.id] = update.path
                }
                ReadBookConfig.readMenuCustomIcons = icons
                viewModelScope.launch {
                    readSettingsRepository.setReadMenuCustomIcons(
                        ReadBookConfig.encodeReadMenuCustomIcons(icons)
                    )
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(readMenuCustomIcons = icons.toImmutableMap())) }
            }
            is ConfigUpdate.TitleBarCustomIcon -> {
                val icons = ReadBookConfig.titleBarCustomIcons.toMutableMap()
                if (update.path.isBlank()) {
                    icons.remove(update.id)?.let { path ->
                        runCatching { java.io.File(path).delete() }
                    }
                } else {
                    icons[update.id] = update.path
                }
                ReadBookConfig.titleBarCustomIcons = icons
                viewModelScope.launch {
                    readSettingsRepository.setTitleBarCustomIcons(
                        ReadBookConfig.encodeReadMenuCustomIcons(icons)
                    )
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(titleBarCustomIcons = icons.toImmutableMap())) }
            }
            is ConfigUpdate.TitleBarIconPosition -> {
                ReadBookConfig.titleBarIconPosition = update.value
                viewModelScope.launch {
                    readSettingsRepository.setTitleBarIconPosition(update.value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(titleBarIconPosition = update.value)) }
            }
            is ConfigUpdate.ShowTitleBarIcons -> {
                ReadBookConfig.showTitleBarIcons = update.value
                viewModelScope.launch {
                    readSettingsRepository.setShowTitleBarIcons(update.value)
                }
                _uiState.update { it.copy(menuConfig = it.menuConfig.copy(showTitleBarIcons = update.value)) }
            }

            // --- System UI (also persists to DataStore) ---
            is ConfigUpdate.HideStatusBar -> {
                ReadBookConfig.hideStatusBar = update.value
                viewModelScope.launch {
                    readSettingsRepository.setHideStatusBar(update.value)
                }
            }
            is ConfigUpdate.HideNavigationBar -> {
                ReadBookConfig.hideNavigationBar = update.value
                viewModelScope.launch {
                    readSettingsRepository.setHideNavigationBar(update.value)
                }
            }

            // --- Display toggles ---
            is ConfigUpdate.PaddingDisplayCutouts -> {
                ReadConfig.paddingDisplayCutouts = update.value
                viewModelScope.launch {
                    readSettingsRepository.setPaddingDisplayCutouts(update.value)
                }
            }
            is ConfigUpdate.TitleBarMode -> {
                ReadConfig.titleBarMode = update.value
                viewModelScope.launch {
                    readSettingsRepository.setTitleBarMode(update.value)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }
            is ConfigUpdate.ReadBodyToLh -> {
                ReadBookConfig.readBodyToLh = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadBodyToLh(update.value)
                }
            }
            is ConfigUpdate.DefaultSourceChangeAll -> {
                ReadConfig.defaultSourceChangeAll = update.value
                viewModelScope.launch {
                    readSettingsRepository.setDefaultSourceChangeAll(update.value)
                }
            }
            is ConfigUpdate.TextFullJustify -> {
                ReadBookConfig.textFullJustify = update.value
                viewModelScope.launch {
                    readSettingsRepository.setTextFullJustify(update.value)
                }
            }
            is ConfigUpdate.TextBottomJustify -> {
                ReadBookConfig.textBottomJustify = update.value
                viewModelScope.launch {
                    readSettingsRepository.setTextBottomJustify(update.value)
                }
            }
            is ConfigUpdate.AdaptSpecialStyle -> {
                ReadConfig.adaptSpecialStyle = update.value
                viewModelScope.launch {
                    readSettingsRepository.setAdaptSpecialStyle(update.value)
                }
            }
            is ConfigUpdate.UseZhLayout -> {
                ReadBookConfig.useZhLayout = update.value
                viewModelScope.launch {
                    readSettingsRepository.setUseZhLayout(update.value)
                }
            }
            is ConfigUpdate.ShowBrightnessView -> {
                ReadBookConfig.showBrightnessView = update.value
                viewModelScope.launch {
                    readSettingsRepository.setShowBrightnessView(update.value)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(showBrightnessView = update.value))
                }
                postEvent(PreferKey.showBrightnessView, "")
            }

            is ConfigUpdate.BrightnessVwPos -> {
                ReadBookConfig.brightnessVwPos = update.value
                viewModelScope.launch {
                    readSettingsRepository.setBrightnessVwPos(update.value)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(brightnessVwPos = update.value))
                }
            }

            is ConfigUpdate.BrightnessAuto -> {
                ReadBookConfig.brightnessAuto = update.value
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(brightnessAuto = update.value))
                }
                viewModelScope.launch {
                    readSettingsRepository.setBrightnessAuto(update.value)
                }
                _effects.tryEmit(
                    ReadBookEffect.ToggleBrightnessAuto(
                        update.value,
                        _uiState.value.menuConfig.readBrightness
                    )
                )
            }
            is ConfigUpdate.UseUnderlineGlobal -> {
                ReadConfig.useUnderline = update.value
                viewModelScope.launch {
                    readSettingsRepository.setUseUnderline(update.value)
                }
            }
            is ConfigUpdate.ReadSliderMode -> {
                ReadBookConfig.readSliderMode = update.value
                viewModelScope.launch {
                    readSettingsRepository.setReadSliderMode(update.value)
                }
                _uiState.update {
                    it.copy(menuConfig = it.menuConfig.copy(readSliderMode = update.value))
                }
            }
            is ConfigUpdate.DoubleHorizontalPage -> {
                ReadConfig.doubleHorizontalPage = update.value
                viewModelScope.launch {
                    readSettingsRepository.setDoubleHorizontalPage(update.value)
                }
            }
            is ConfigUpdate.ProgressBarBehavior -> {
                ReadConfig.progressBarBehavior = update.value
                viewModelScope.launch {
                    readSettingsRepository.setProgressBarBehavior(update.value)
                }
                _uiState.update { it.copy(styleConfig = buildStyleConfig()) }
            }
            is ConfigUpdate.MouseWheelPage -> {
                ReadConfig.mouseWheelPage = update.value
                viewModelScope.launch {
                    readSettingsRepository.setMouseWheelPage(update.value)
                }
            }
            is ConfigUpdate.VolumeKeyPage -> {
                ReadConfig.volumeKeyPage = update.value
                viewModelScope.launch {
                    readSettingsRepository.setVolumeKeyPage(update.value)
                }
            }
            is ConfigUpdate.VolumeKeyPageOnPlay -> {
                ReadConfig.volumeKeyPageOnPlay = update.value
                viewModelScope.launch {
                    readSettingsRepository.setVolumeKeyPageOnPlay(update.value)
                }
            }
            is ConfigUpdate.KeyPageOnLongPress -> {
                ReadConfig.keyPageOnLongPress = update.value
                viewModelScope.launch {
                    readSettingsRepository.setKeyPageOnLongPress(update.value)
                }
            }
            is ConfigUpdate.SliderVibrator -> {
                ReadConfig.sliderVibrator = update.value
                viewModelScope.launch {
                    readSettingsRepository.setSliderVibrator(update.value)
                }
            }
            is ConfigUpdate.SelectVibrator -> {
                ReadConfig.selectVibrator = update.value
                viewModelScope.launch {
                    readSettingsRepository.setSelectVibrator(update.value)
                }
            }
            is ConfigUpdate.AutoChangeSource -> {
                ReadConfig.autoChangeSource = update.value
                viewModelScope.launch {
                    readSettingsRepository.setAutoChangeSource(update.value)
                }
            }
            is ConfigUpdate.AutoSuggestDayNight -> {
                ReadConfig.autoSuggestDayNight = update.value
                if (update.value) {
                    hasDismissedDarkReminder = false
                    hasDismissedLightReminder = false
                }
                viewModelScope.launch {
                    readSettingsRepository.setAutoSuggestDayNight(update.value)
                }
            }
            is ConfigUpdate.SelectText -> {
                ReadConfig.selectText = update.value
                viewModelScope.launch {
                    readSettingsRepository.setSelectText(update.value)
                }
                _effects.tryEmit(ReadBookEffect.UpTextSelectAble(update.value))
            }
            is ConfigUpdate.NoAnimScrollPage -> {
                ReadConfig.noAnimScrollPage = update.value
                viewModelScope.launch {
                    readSettingsRepository.setNoAnimScrollPage(update.value)
                }
                _effects.tryEmit(ReadBookEffect.UpPageAnim(upRecorder = false))
            }
            is ConfigUpdate.OptimizeRender -> {
                ReadConfig.optimizeRender = update.value
                viewModelScope.launch {
                    readSettingsRepository.setOptimizeRender(update.value)
                }
            }
            is ConfigUpdate.ClickImgWay -> {
                ReadConfig.clickImgWay = update.value
                viewModelScope.launch {
                    readSettingsRepository.setClickImgWay(update.value)
                }
            }
            is ConfigUpdate.DisableReturnKey -> {
                ReadConfig.disableReturnKey = update.value
                viewModelScope.launch {
                    readSettingsRepository.setDisableReturnKey(update.value)
                }
            }
            is ConfigUpdate.ExpandTextMenu -> {
                ReadConfig.expandTextMenu = update.value
                viewModelScope.launch {
                    readSettingsRepository.setExpandTextMenu(update.value)
                }
            }
            is ConfigUpdate.ShowSelectMenuIcon -> {
                ReadConfig.showSelectMenuIcon = update.value
                viewModelScope.launch {
                    readSettingsRepository.setShowSelectMenuIcon(update.value)
                }
            }
            is ConfigUpdate.ShowReadTitleAddition -> {
                ReadConfig.showReadTitleAddition = update.value
                viewModelScope.launch {
                    readSettingsRepository.setShowReadTitleAddition(update.value)
                }
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }

            // --- Auto read ---
            is ConfigUpdate.AutoReadSpeed -> {
                ReadBookConfig.autoReadSpeed = update.value
                viewModelScope.launch {
                    readSettingsRepository.setAutoReadSpeed(update.value)
                }
            }

            // --- Chinese converter ---
            is ConfigUpdate.ChineseConverterType -> {
                ReadConfig.chineseConverterType = update.value
                viewModelScope.launch {
                    readSettingsRepository.setChineseConverterType(update.value)
                }
            }
        }

        // Notify rendering layer
        if (update.actions.isNotEmpty()) {
            _uiState.update { it.copy(styleConfig = buildStyleConfig()) }
            _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(update.actions))
        } else {
            _uiState.update { it.copy(styleConfig = buildStyleConfig()) }
        }
    }

    private fun moveHighlightRule(from: Int, to: Int) {
        val rules = _uiState.value.highlightRuleConfig.rules
        if (from !in rules.indices || to !in rules.indices) return
        val reordered = rules.toMutableList().apply {
            add(to, removeAt(from))
        }
        _uiState.update {
            it.copy(
                highlightRuleConfig = it.highlightRuleConfig.copy(
                    rules = reordered.toImmutableList()
                )
            )
        }
    }

    private fun importHighlightRuleSource(text: String) {
        _uiState.update {
            it.copy(
                highlightRuleConfig = it.highlightRuleConfig.copy(
                    importState = BaseImportUiState.Loading
                )
            )
        }
        execute {
            val importedRules = importHighlightRuleSourceAwait(text.trim())
                .map(highlightRuleRepository::sanitizeRule)
            if (importedRules.isEmpty()) {
                throw NoStackTraceException(context.getString(R.string.wrong_format))
            }
            val oldRules = highlightRuleRepository.load(ReadBookConfig.durConfig.name)
                .associateBy { it.id }
            BaseImportUiState.Success(
                source = text,
                items = importedRules.map { rule ->
                    val oldRule = oldRules[rule.id]
                    val status = when {
                        oldRule == null -> ImportStatus.New
                        oldRule != rule -> ImportStatus.Update
                        else -> ImportStatus.Existing
                    }
                    ImportItemWrapper(
                        data = rule,
                        oldData = oldRule,
                        status = status,
                        isSelected = status != ImportStatus.Existing,
                    )
                }
            )
        }.onSuccess { importState ->
            _uiState.update {
                it.copy(
                    highlightRuleConfig = it.highlightRuleConfig.copy(
                        importState = importState
                    )
                )
            }
        }.onError {
            AppLog.put("导入高亮规则失败\n${it.localizedMessage}", it, true)
            _uiState.update { state ->
                state.copy(
                    highlightRuleConfig = state.highlightRuleConfig.copy(
                        importState = BaseImportUiState.Error(
                            it.localizedMessage ?: context.getString(R.string.wrong_format)
                        )
                    )
                )
            }
        }
    }

    private suspend fun importHighlightRuleSourceAwait(text: String): List<HighlightRule> {
        return when {
            text.isJsonArray() -> GSON.fromJsonArray<HighlightRule>(text).getOrThrow()
            text.isJsonObject() -> listOf(
                GSON.fromJsonObject<HighlightRule>(text).getOrThrow()
            )
            text.isAbsUrl() -> {
                val body = okHttpClient.newCallResponseBody {
                    if (text.endsWith("#requestWithoutUA")) {
                        url(text.substringBeforeLast("#requestWithoutUA"))
                        header(AppConst.UA_NAME, "null")
                    } else {
                        url(text)
                    }
                }.decompressed().text()
                importHighlightRuleSourceAwait(body)
            }
            else -> throw NoStackTraceException(context.getString(R.string.wrong_format))
        }
    }

    private fun importHighlightRuleFile(uri: Uri) {
        execute<String?> {
            context.contentResolver.openInputStream(uri)?.use {
                it.reader().readText()
            }
        }.onSuccess { text ->
            if (text.isNullOrBlank()) {
                _uiState.update { state ->
                    state.copy(
                        highlightRuleConfig = state.highlightRuleConfig.copy(
                            importState = BaseImportUiState.Error(
                                context.getString(R.string.wrong_format)
                            )
                        )
                    )
                }
            } else {
                importHighlightRuleSource(text)
            }
        }.onError {
            _uiState.update { state ->
                state.copy(
                    highlightRuleConfig = state.highlightRuleConfig.copy(
                        importState = BaseImportUiState.Error(
                            it.localizedMessage ?: context.getString(R.string.wrong_format)
                        )
                    )
                )
            }
        }
    }

    private fun cancelHighlightRuleImport() {
        _uiState.update {
            it.copy(
                highlightRuleConfig = it.highlightRuleConfig.copy(
                    importState = BaseImportUiState.Idle
                )
            )
        }
    }

    private fun toggleHighlightRuleImportSelection(index: Int) {
        val importState = _uiState.value.highlightRuleConfig.importState
            as? BaseImportUiState.Success<HighlightRule> ?: return
        if (index !in importState.items.indices) return
        val items = importState.items.toMutableList()
        val item = items[index]
        items[index] = item.copy(isSelected = !item.isSelected)
        _uiState.update {
            it.copy(
                highlightRuleConfig = it.highlightRuleConfig.copy(
                    importState = importState.copy(items = items)
                )
            )
        }
    }

    private fun toggleHighlightRuleImportAll(isSelected: Boolean) {
        val importState = _uiState.value.highlightRuleConfig.importState
            as? BaseImportUiState.Success<HighlightRule> ?: return
        _uiState.update {
            it.copy(
                highlightRuleConfig = it.highlightRuleConfig.copy(
                    importState = importState.copy(
                        items = importState.items.map { item ->
                            item.copy(isSelected = isSelected)
                        }
                    )
                )
            )
        }
    }

    private fun updateHighlightRuleImportItem(index: Int, rule: HighlightRule) {
        val importState = _uiState.value.highlightRuleConfig.importState
            as? BaseImportUiState.Success<HighlightRule> ?: return
        if (index !in importState.items.indices) return
        val items = importState.items.toMutableList()
        items[index] = items[index].copy(data = rule)
        _uiState.update {
            it.copy(
                highlightRuleConfig = it.highlightRuleConfig.copy(
                    importState = importState.copy(
                        items = items,
                        version = importState.version + 1,
                    )
                )
            )
        }
    }

    private fun saveImportedHighlightRules() {
        val state = _uiState.value.highlightRuleConfig
        val importState = state.importState
            as? BaseImportUiState.Success<HighlightRule> ?: return
        val importedRules = importState.items
            .filter { it.isSelected }
            .map { highlightRuleRepository.sanitizeRule(it.data) }
        if (importedRules.isEmpty()) return
        val importedById = importedRules.associateBy { it.id }
        val mergedRules = state.rules.map { importedById[it.id] ?: it } +
                importedRules.filter { imported -> state.rules.none { it.id == imported.id } }
        saveHighlightRules(mergedRules)
        cancelHighlightRuleImport()
    }

    private fun exportHighlightRules(uri: Uri) {
        val rules = _uiState.value.highlightRuleConfig.rules
        execute {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.bufferedWriter().use { writer ->
                    writer.write(GSON.toJson(rules))
                }
            } ?: throw NoStackTraceException(context.getString(R.string.error))
        }.onSuccess {
            _effects.tryEmit(ReadBookEffect.ShowToast(context.getString(R.string.export_success)))
        }.onError {
            _effects.tryEmit(
                ReadBookEffect.ShowToast(
                    it.localizedMessage ?: context.getString(R.string.error)
                )
            )
        }
    }

    private fun exportHighlightRulesAsUrl() {
        val rules = _uiState.value.highlightRuleConfig.rules
        execute {
            uploadRepository.upload(
                fileName = HighlightRuleRepository.backupFileName,
                file = GSON.toJson(rules),
                contentType = "application/json",
            )
        }.onSuccess { url ->
            context.sendToClip(url)
            _effects.tryEmit(ReadBookEffect.ShowToast(context.getString(R.string.copy_url)))
        }
    }

    private fun loadHighlightRules() {
        val configName = ReadBookConfig.durConfig.name
        _uiState.update {
            it.copy(
                highlightRuleConfig = it.highlightRuleConfig.copy(
                    rules = highlightRuleRepository.load(configName).toImmutableList(),
                    editingRule = null,
                    showNewRule = false,
                    deleteRule = null,
                    importState = BaseImportUiState.Idle,
                ),
            )
        }
    }

    private fun saveHighlightRules(rules: List<HighlightRule>) {
        val configName = ReadBookConfig.durConfig.name
        val sanitizedRules = rules.map(highlightRuleRepository::sanitizeRule)
        highlightRuleRepository.save(configName, sanitizedRules)
        TextChapterLayout.invalidateRegexCache()
        _uiState.update {
            it.copy(
                highlightRuleConfig = it.highlightRuleConfig.copy(
                    rules = highlightRuleRepository.load(configName).toImmutableList(),
                    editingRule = null,
                    showNewRule = false,
                    deleteRule = null,
                ),
            )
        }
        _effects.tryEmit(
            ReadBookEffect.UpdateReadViewConfig(
                setOf(ConfigUpdateAction.UpdateChapterStyle, ConfigUpdateAction.ReloadContent)
            )
        )
    }

    private fun deletePendingHighlightRule() {
        val rule = _uiState.value.highlightRuleConfig.deleteRule ?: return
        val configName = ReadBookConfig.durConfig.name
        highlightRuleRepository.delete(rule)
        TextChapterLayout.invalidateRegexCache()
        _uiState.update {
            it.copy(
                highlightRuleConfig = it.highlightRuleConfig.copy(
                    rules = highlightRuleRepository.load(configName).toImmutableList(),
                    deleteRule = null,
                ),
            )
        }
        _effects.tryEmit(
            ReadBookEffect.UpdateReadViewConfig(
                setOf(ConfigUpdateAction.UpdateChapterStyle, ConfigUpdateAction.ReloadContent)
            )
        )
    }

    private fun saveMenuCustomIcon(id: String, uri: Uri) {
        execute {
            val iconFile = java.io.File(context.filesDir, "read_menu_icons/$id.png")
            iconFile.parentFile?.mkdirs()
            context.contentResolver.openInputStream(uri)?.use { input ->
                iconFile.outputStream().use { output -> input.copyTo(output) }
            }
            handleConfigUpdate(ConfigUpdate.MenuCustomIcon(id, iconFile.absolutePath))
        }
    }

    private fun saveTitleBarCustomIcon(id: String, uri: Uri) {
        execute {
            val iconFile = java.io.File(context.filesDir, "title_bar_icons/$id.png")
            iconFile.parentFile?.mkdirs()
            context.contentResolver.openInputStream(uri)?.use { input ->
                iconFile.outputStream().use { output -> input.copyTo(output) }
            }
            handleConfigUpdate(ConfigUpdate.TitleBarCustomIcon(id, iconFile.absolutePath))
        }
    }

    private fun selectFont(path: String) {
        ReadBookConfig.textFont = path
        _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
            setOf(ConfigUpdateAction.UpdateChapterStyle, ConfigUpdateAction.ReloadContent, ConfigUpdateAction.UpdateStyle)
        ))
    }

    private fun selectTitleFont(path: String) {
        ReadBookConfig.titleFont = path
        _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
            setOf(ConfigUpdateAction.UpdateChapterStyle, ConfigUpdateAction.ReloadContent, ConfigUpdateAction.UpdateStyle)
        ))
    }

    private fun importReaderFont(uri: Uri, isTitleFont: Boolean) {
        viewModelScope.launch(IO) {
            importFontFile(context, uri).onSuccess { font ->
                _uiState.update { it.copy(activeSheet = null) }
                if (isTitleFont) {
                    selectTitleFont(font.uri.toString())
                } else {
                    selectFont(font.uri.toString())
                }
                _effects.tryEmit(
                    ReadBookEffect.ShowToast(context.getString(R.string.font_imported, font.name))
                )
            }.onFailure { error ->
                _effects.tryEmit(
                    ReadBookEffect.ShowToast(
                        context.getString(
                            R.string.font_import_failed,
                            error.localizedMessage ?: context.getString(R.string.unknown_error),
                        )
                    )
                )
            }
        }
    }

    private fun toggleDayNight() {
        lastSwitchDayNightReminderTime = System.currentTimeMillis()
        hasDismissedDarkReminder = false
        hasDismissedLightReminder = false
        val nextMode = if (ReadConfig.isNightTheme) "1" else "2"
        ThemeConfig.themeMode = nextMode
        _uiState.update {
            val newActiveReminder = if (it.activeReminder?.type is ReminderType.DayNightReminder) {
                null
            } else {
                it.activeReminder
            }
            it.copy(
                activeReminder = newActiveReminder,
                styleConfig = buildStyleConfig()
            )
        }
        reminderQueue.removeAll { it.type is ReminderType.DayNightReminder }
        _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
            setOf(
                ConfigUpdateAction.UpdateBackground,
                ConfigUpdateAction.UpdateStyle,
                ConfigUpdateAction.UpdateContent,
                ConfigUpdateAction.UpdateSystemUi
            )
        ))
        postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
    }

    private fun applyReadStyleBackgroundImage(uri: Uri) {
        viewModelScope.launch(IO) {
            runCatching {
                val name = queryDisplayName(uri)
                val path = context.contentResolver.openInputStream(uri)?.use {
                    readBookStyleConfigRepository.saveBackgroundImage(it, name)
                } ?: throw FileNotFoundException(uri.toString())
                readBookStyleConfigRepository.setCurrentBackgroundImage(path)
                _uiState.update { it.copy(styleConfig = buildStyleConfig()) }
                _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                    setOf(ConfigUpdateAction.UpdateBackground)
                ))
                context.getString(R.string.success)
            }.onSuccess { message ->
                _effects.tryEmit(ReadBookEffect.ShowToast(message))
            }.onFailure { throwable ->
                AppLog.put("选择阅读背景图失败", throwable)
                _effects.tryEmit(ReadBookEffect.LongToast(throwable.localizedMessage ?: context.getString(R.string.error)))
            }
        }
    }

    private fun applyReadStyleBackgroundImageForMode(uri: Uri, isNight: Boolean) {
        viewModelScope.launch(IO) {
            runCatching {
                val name = queryDisplayName(uri)
                val path = context.contentResolver.openInputStream(uri)?.use {
                    readBookStyleConfigRepository.saveBackgroundImage(it, name)
                } ?: throw FileNotFoundException(uri.toString())
                readBookStyleConfigRepository.setCurrentBackgroundImageForMode(path, isNight)
                _uiState.update { it.copy(styleConfig = buildStyleConfig()) }
                _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                    setOf(ConfigUpdateAction.UpdateBackground)
                ))
                context.getString(R.string.success)
            }.onSuccess { message ->
                _effects.tryEmit(ReadBookEffect.ShowToast(message))
            }.onFailure { throwable ->
                AppLog.put("选择阅读背景图失败", throwable)
                _effects.tryEmit(ReadBookEffect.LongToast(throwable.localizedMessage ?: context.getString(R.string.error)))
            }
        }
    }

    private fun importReadStyleConfig(uri: Uri) {
        viewModelScope.launch(IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw FileNotFoundException(uri.toString())
                readBookStyleConfigRepository.importCurrentStyle(bytes)
                _uiState.update { it.copy(styleConfig = buildStyleConfig()) }
                _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                    setOf(
                        ConfigUpdateAction.UpdateBackground,
                        ConfigUpdateAction.UpdateStyle,
                        ConfigUpdateAction.ReloadContent,
                        ConfigUpdateAction.UpdatePageAnim
                    )
                ))
                context.getString(R.string.success)
            }.onSuccess { message ->
                _effects.tryEmit(ReadBookEffect.ShowToast(message))
            }.onFailure { throwable ->
                AppLog.put("导入阅读样式失败", throwable)
                _effects.tryEmit(ReadBookEffect.LongToast(throwable.localizedMessage ?: context.getString(R.string.error)))
            }
        }
    }

    private fun exportReadStyleConfig(uri: Uri) {
        viewModelScope.launch(IO) {
            runCatching {
                val bytes = readBookStyleConfigRepository.exportCurrentStyle()
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: throw FileNotFoundException(uri.toString())
                context.getString(R.string.export_success)
            }.onSuccess { message ->
                _effects.tryEmit(ReadBookEffect.ShowToast(message))
            }.onFailure { throwable ->
                AppLog.put("导出阅读样式失败", throwable)
                _effects.tryEmit(ReadBookEffect.LongToast(throwable.localizedMessage ?: context.getString(R.string.error)))
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }

    private fun colorSelected(dialogId: Int, color: Int) {
        ReadBookConfig.durConfig.apply {
            when (dialogId) {
                ReadBookColorPickerIds.SHADOW_COLOR -> {
                    setCurShadColor(color)
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(ConfigUpdateAction.UpdateStyle, ConfigUpdateAction.UpdateContent, ConfigUpdateAction.InvalidateTextPage, ConfigUpdateAction.SubmitRenderTask)
                    ))
                }

                ReadBookColorPickerIds.TEXT_COLOR -> {
                    setCurTextColor(color)
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(ConfigUpdateAction.UpdateStyle, ConfigUpdateAction.UpdateContent, ConfigUpdateAction.InvalidateTextPage, ConfigUpdateAction.SubmitRenderTask)
                    ))
                    if (ReadConfig.readBarStyleFollowPage) {
                        postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
                    }
                }

                ReadBookColorPickerIds.TEXT_ACCENT_COLOR -> {
                    setCurTextAccentColor(color)
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(ConfigUpdateAction.UpdateStyle, ConfigUpdateAction.UpdateContent, ConfigUpdateAction.InvalidateTextPage, ConfigUpdateAction.SubmitRenderTask)
                    ))
                    if (ReadConfig.readBarStyleFollowPage) {
                        postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
                    }
                }

                ReadBookColorPickerIds.BG_COLOR -> {
                    setCurBg(0, "#${color.hexString}")
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(ConfigUpdateAction.UpdateBackground)
                    ))
                    if (ReadConfig.readBarStyleFollowPage) {
                        postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
                    }
                }

                ReadBookColorPickerIds.TIP_HEADER_COLOR -> {
                    ReadBookConfig.tipHeaderColor = color
                    postEvent(EventBus.TIP_COLOR, "")
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(ConfigUpdateAction.UpdateStyle)
                    ))
                }

                ReadBookColorPickerIds.TIP_FOOTER_COLOR -> {
                    ReadBookConfig.tipFooterColor = color
                    postEvent(EventBus.TIP_COLOR, "")
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(ConfigUpdateAction.UpdateStyle)
                    ))
                }

                ReadBookColorPickerIds.TIP_DIVIDER_COLOR -> {
                    ReadBookConfig.tipDividerColor = color
                    postEvent(EventBus.TIP_COLOR, "")
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(ConfigUpdateAction.UpdateStyle)
                    ))
                }

                ReadBookColorPickerIds.TITLE_COLOR -> {
                    ReadBookConfig.titleColor = color
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(ConfigUpdateAction.UpdateChapterStyle, ConfigUpdateAction.ReloadContent)
                    ))
                }

                ReadBookColorPickerIds.MENU_BG_COLOR -> {
                    ReadBookConfig.readMenuBgColor = color
                    viewModelScope.launch {
                        readSettingsRepository.setReadMenuBgColor(color)
                    }
                    postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
                }

                ReadBookColorPickerIds.MENU_ACCENT_COLOR -> {
                    ReadBookConfig.readMenuAccentColor = color
                    viewModelScope.launch {
                        readSettingsRepository.setReadMenuAccentColor(color)
                    }
                    postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
                }

                ReadBookColorPickerIds.UNDERLINE_COLOR -> {
                    setUnderlineColor(color)
                    _effects.tryEmit(ReadBookEffect.UpdateReadViewConfig(
                        setOf(ConfigUpdateAction.UpdateStyle, ConfigUpdateAction.UpdateContent, ConfigUpdateAction.InvalidateTextPage, ConfigUpdateAction.SubmitRenderTask)
                    ))
                }
            }
        }
    }

    private fun openQuickDictionary(
        selectedText: String,
        chapterIndex: Int? = null,
        chapterPosition: Int? = null,
    ) {
        if (!_uiState.value.readerContentMode.supportsQuickDictionaryEditing()) return
        val fallbackRaw = selectedText.trim()
        if (fallbackRaw.isEmpty()) return
        val requestGeneration = ++quickDictionaryRequestGeneration
        pendingQuickDictionaryAnchor = null
        pendingQuickDictionaryAlternatives = emptyList()
        _uiState.update {
            it.copy(
                activeSheet = ReadBookSheet.QuickDictionary,
                quickDictionary = QuickDictionaryUiState(
                    providerOptions = quickDictionaryProviderOptions(),
                ),
            )
        }
        val displayContent = ReadBook.curTextChapter?.getContent().orEmpty()
        viewModelScope.launch(IO) {
            val resolution = resolveQuickDictionarySelection(
                selectedText = selectedText,
                chapterIndex = chapterIndex,
                chapterPosition = chapterPosition,
                displayText = displayContent,
            )
            if (requestGeneration != quickDictionaryRequestGeneration) return@launch
            val anchor = resolution.anchor ?: resolution.alternatives.firstOrNull()
            val raw = anchor?.rawText.orEmpty().ifBlank { selectedText.trim() }
            val hanViet = raw.takeIf(String::isNotBlank)
                ?.let(quickTranslationGateway::hanViet)
                .orEmpty()
            val universes = quickDictionaryGateway.getUniverses()
            val book = ReadBook.book
            val resolvedChapterIndex = chapterIndex ?: ReadBook.durChapterIndex
            val chapter = book?.let {
                appDb.bookChapterDao.getChapter(it.bookUrl, resolvedChapterIndex)
            }
            val sourceLocation = if (book != null && chapter != null) {
                context.getString(
                    R.string.quick_dictionary_source_location_value,
                    book.name,
                    chapter.index + 1,
                    chapter.title,
                    (chapterPosition ?: 0).coerceAtLeast(0),
                )
            } else {
                book?.name.orEmpty()
            }
            val initialSuggestion = raw.takeIf(String::isNotBlank)?.let { source ->
                runCatching {
                    quickTranslationGateway.translate(source)
                }.getOrNull()?.takeIf(String::isNotBlank) ?: translateChapterUseCase.executeSuggestion(
                    text = source,
                    provider = TranslationConstants.PROVIDER_QUICK_TRANSLATOR,
                    book = book,
                    previousContext = anchor?.contextBefore.orEmpty(),
                    nextContext = anchor?.contextAfter.orEmpty(),
                ).getOrNull().orEmpty()
            }.orEmpty()
            pendingQuickDictionaryAnchor = anchor
            pendingQuickDictionaryAlternatives = resolution.alternatives
            _uiState.update {
                if (requestGeneration != quickDictionaryRequestGeneration) it else it.copy(
                    quickDictionary = it.quickDictionary.copy(
                        raw = raw,
                        hanViet = hanViet,
                        target = initialSuggestion,
                        contextBefore = anchor?.contextBefore.orEmpty(),
                        contextAfter = anchor?.contextAfter.orEmpty(),
                        sourceLocation = sourceLocation,
                        sourceUrl = chapter?.url.orEmpty(),
                        suggestions = withHanVietSuggestion(
                            initialSuggestion.takeIf(String::isNotBlank)
                                ?.let { suggestion ->
                                    persistentListOf(
                                        QuickDictionarySuggestionUi(
                                            provider = TranslationConstants.PROVIDER_QUICK_TRANSLATOR,
                                            providerLabel = quickDictionaryProviderLabel(
                                                TranslationConstants.PROVIDER_QUICK_TRANSLATOR
                                            ),
                                            text = suggestion,
                                        )
                                    )
                                }
                                ?: persistentListOf(),
                            hanViet,
                        ),
                        availableUniverses = universes.toImmutableList(),
                        canExpandSelectionLeft = anchor?.canExpandLeft == true,
                        canExpandSelectionRight = anchor?.canExpandRight == true,
                        canShrinkSelectionLeft = anchor?.canShrinkLeft == true,
                        canShrinkSelectionRight = anchor?.canShrinkRight == true,
                        selectionAlternatives = resolution.alternatives.map { alternative ->
                            QuickDictionarySelectionAlternativeUi(
                                raw = alternative.rawText,
                                contextBefore = alternative.contextBefore,
                                contextAfter = alternative.contextAfter,
                            )
                        }.toImmutableList(),
                        showSelectionChooser = resolution.requiresConfirmation && raw.isBlank(),
                        errorMessage = if (anchor == null && raw.isBlank()) {
                            context.getString(R.string.quick_dictionary_mapping_confirmation_required)
                        } else {
                            null
                        },
                    ),
                )
            }
        }
    }

    private suspend fun resolveQuickDictionarySelection(
        selectedText: String,
        chapterIndex: Int?,
        chapterPosition: Int?,
        displayText: String,
    ): QuickDictionarySelectionResolution {
        val book = ReadBook.book ?: return QuickDictionarySelectionResolution(null)
        val resolvedChapterIndex = chapterIndex ?: ReadBook.durChapterIndex
        val resolvedChapterPosition = chapterPosition
            ?: displayText.indexOf(selectedText.trim()).takeIf { it >= 0 }
            ?: 0
        val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, resolvedChapterIndex)
            ?: return QuickDictionarySelectionResolution(null)
        val cachedContent = BookHelp.getContent(book, chapter)?.takeIf { it.isNotBlank() }
            ?: return QuickDictionarySelectionResolution(null)
        val rawBodyContent = ContentProcessor.get(book.name, book.origin)
            .getContent(book, chapter, cachedContent, includeTitle = false)
            .toString()
            .takeIf(String::isNotBlank)
            ?: return QuickDictionarySelectionResolution(null)
        val displayTitle = ReadBook.curTextChapter?.title.orEmpty().trim()
        val rawTitle = chapter.title.trim()
        val titleIsVisible = ReadBookConfig.titleMode != 2 || chapter.isVolume
        val rawContent = if (
            titleIsVisible &&
            displayTitle.isNotBlank() &&
            displayText.trimStart().startsWith(displayTitle)
        ) {
            "${rawTitle.ifBlank { displayTitle }}\n$rawBodyContent"
        } else {
            rawBodyContent
        }
        val effectiveEntries = quickDictionaryGateway.getEffectiveEntries(book, rawContent)
        val scopedTerms = effectiveEntries.mapNotNull { it.toQuickTranslationPair() }
        val scopedPhonetics = effectiveEntries.mapNotNull { it.toQuickPhoneticPair() }
        val translationTerms = (scopedTerms + dictionaryGateway.getBookDictionaries(book).pairs)
            .distinctBy { it.original.trim() }
        val selectionStart = resolvedChapterPosition.coerceAtLeast(0)
        val resolvedDisplayText = displayText.ifBlank { rawContent }
        val currentContentMode = _uiState.value.readerContentMode
        val mappedDisplayText = if (currentContentMode == ReaderContentMode.QUICK_TRANSLATOR) {
            val cacheKey = MappedTranslationCacheKey(
                chapterUrl = chapter.url,
                rawContentHash = rawContent.hashCode(),
                revision = quickDictionaryGateway.currentRevision,
            )
            val mappedTranslation = synchronized(mappedTranslationCache) {
                mappedTranslationCache.getOrPut(cacheKey) {
                    quickTranslationGateway.translateMapped(
                        text = rawContent,
                        projectTerms = translationTerms,
                        customPhonetics = scopedPhonetics,
                        pronounMode = book.getQuickTranslationPronounModeOverride(),
                    )
                }
            }
            if (mappedTranslation.segments.isNotEmpty()) {
                MappedDisplayText(
                    sourceText = rawContent,
                    displayText = mappedTranslation.text,
                    engine = "quick_translator",
                    segments = mappedTranslation.segments,
                ).rebaseDisplayText(resolvedDisplayText)
            } else {
                alignedParagraphMapping(
                    sourceText = rawContent,
                    displayText = resolvedDisplayText,
                    engine = "reader",
                )
            }
        } else {
            alignedParagraphMapping(
                sourceText = rawContent,
                displayText = resolvedDisplayText,
                engine = "reader",
            )
        }
        val snapshot = ReaderContentSnapshot(
            rawText = rawContent,
            displayText = resolvedDisplayText,
            mappedDisplayText = mappedDisplayText,
        )
        val request = QuickDictionaryRequest(
            bookUrl = book.bookUrl,
            selectedText = selectedText,
            sourceText = snapshot.rawText,
            displayText = snapshot.displayText,
            selectionStart = selectionStart,
            selectionEnd = selectionStart + selectedText.length,
            sourceLocation = "",
            mappedDisplayText = snapshot.mappedDisplayText,
        )
        return resolveQuickDictionarySelectionResult(
            request = request,
            quickTranslationGateway = quickTranslationGateway,
            candidateTranslator = { candidate ->
                quickTranslationGateway.translate(candidate, translationTerms, scopedPhonetics)
            },
            candidatePhoneticReader = { candidate ->
                quickTranslationGateway.hanViet(candidate, scopedPhonetics)
            },
        )
    }

    private fun setQuickDictionaryRaw(value: String) {
        pendingQuickDictionaryAnchor = null
        pendingQuickDictionaryAlternatives = emptyList()
        updateQuickDictionary {
            copy(
                raw = value,
                target = "",
                contextBefore = "",
                contextAfter = "",
                suggestions = persistentListOf(),
                canExpandSelectionLeft = false,
                canExpandSelectionRight = false,
                canShrinkSelectionLeft = false,
                canShrinkSelectionRight = false,
                selectionAlternatives = persistentListOf(),
                showSelectionChooser = false,
            )
        }
    }

    private fun selectQuickDictionaryMappingAlternative(index: Int) {
        val anchor = pendingQuickDictionaryAlternatives.getOrNull(index) ?: return
        pendingQuickDictionaryAlternatives = emptyList()
        pendingQuickDictionaryAnchor = anchor
        val raw = anchor.rawText
        _uiState.update {
            it.copy(
                quickDictionary = it.quickDictionary.copy(
                    raw = raw,
                    hanViet = "",
                    target = "",
                    contextBefore = anchor.contextBefore,
                    contextAfter = anchor.contextAfter,
                    suggestions = persistentListOf(),
                    canExpandSelectionLeft = anchor.canExpandLeft,
                    canExpandSelectionRight = anchor.canExpandRight,
                    canShrinkSelectionLeft = anchor.canShrinkLeft,
                    canShrinkSelectionRight = anchor.canShrinkRight,
                    selectionAlternatives = persistentListOf(),
                    showSelectionChooser = false,
                    errorMessage = null,
                )
            )
        }
        viewModelScope.launch(IO) {
            val hanViet = quickTranslationGateway.hanViet(raw)
            _uiState.update { current ->
                if (current.quickDictionary.raw != raw) current else current.copy(
                    quickDictionary = current.quickDictionary.copy(hanViet = hanViet)
                )
            }
        }
        requestQuickDictionarySuggestion(TranslationConstants.PROVIDER_QUICK_TRANSLATOR)
    }

    private fun dismissQuickDictionaryMappingAlternatives() {
        pendingQuickDictionaryAlternatives = emptyList()
        _uiState.update {
            it.copy(
                quickDictionary = it.quickDictionary.copy(
                    selectionAlternatives = persistentListOf(),
                    showSelectionChooser = false,
                    errorMessage = context.getString(
                        R.string.quick_dictionary_mapping_confirmation_required
                    ),
                )
            )
        }
    }

    private fun adjustQuickDictionarySelection(action: QuickDictionarySelectionAction) {
        val anchor = pendingQuickDictionaryAnchor ?: return
        val adjusted = when (action) {
            QuickDictionarySelectionAction.EXPAND_LEFT -> anchor.expandLeft()
            QuickDictionarySelectionAction.EXPAND_RIGHT -> anchor.expandRight()
            QuickDictionarySelectionAction.SHRINK_LEFT -> anchor.shrinkLeft()
            QuickDictionarySelectionAction.SHRINK_RIGHT -> anchor.shrinkRight()
        } ?: return
        pendingQuickDictionaryAnchor = adjusted
        val raw = adjusted.rawText
        _uiState.update {
            it.copy(
                quickDictionary = it.quickDictionary.copy(
                    raw = raw,
                    hanViet = "",
                    target = "",
                    contextBefore = adjusted.contextBefore,
                    contextAfter = adjusted.contextAfter,
                    suggestions = persistentListOf(),
                    canExpandSelectionLeft = adjusted.canExpandLeft,
                    canExpandSelectionRight = adjusted.canExpandRight,
                    canShrinkSelectionLeft = adjusted.canShrinkLeft,
                    canShrinkSelectionRight = adjusted.canShrinkRight,
                    errorMessage = null,
                )
            )
        }
        viewModelScope.launch(IO) {
            val hanViet = quickTranslationGateway.hanViet(raw)
            _uiState.update {
                if (it.quickDictionary.raw != raw) it else it.copy(
                    quickDictionary = it.quickDictionary.copy(
                        hanViet = hanViet,
                        suggestions = withHanVietSuggestion(it.quickDictionary.suggestions, hanViet),
                    )
                )
            }
        }
        requestQuickDictionarySuggestion(TranslationConstants.PROVIDER_QUICK_TRANSLATOR)
    }

    private fun requestQuickDictionarySuggestion(provider: String) {
        if (provider !in TranslationConstants.providerValues) return
        val raw = _uiState.value.quickDictionary.raw.trim()
        if (raw.isEmpty()) return
        _uiState.update {
            it.copy(
                quickDictionary = it.quickDictionary.copy(
                    selectedProvider = provider,
                    isSuggesting = true,
                    errorMessage = null,
                )
            )
        }
        val anchor = pendingQuickDictionaryAnchor
        val book = ReadBook.book
        viewModelScope.launch(IO) {
            translateChapterUseCase.executeSuggestion(
                text = raw,
                provider = provider,
                book = book,
                previousContext = anchor?.contextBefore.orEmpty(),
                nextContext = anchor?.contextAfter.orEmpty(),
            ).onSuccess { translated ->
                _uiState.update { current ->
                    val form = current.quickDictionary
                    if (form.raw.trim() != raw || form.selectedProvider != provider) current
                    else {
                        val suggestion = QuickDictionarySuggestionUi(
                            provider = provider,
                            providerLabel = quickDictionaryProviderLabel(provider),
                            text = translated,
                        )
                        val updatedSuggestions = (form.suggestions.filterNot {
                            it.provider == provider
                        } + suggestion)
                        current.copy(
                            quickDictionary = form.copy(
                                target = translated,
                                suggestions = withHanVietSuggestion(updatedSuggestions, form.hanViet),
                                isSuggesting = false,
                            )
                        )
                    }
                }
            }.onFailure { error ->
                _uiState.update { current ->
                    val form = current.quickDictionary
                    if (form.raw.trim() != raw || form.selectedProvider != provider) current
                    else current.copy(
                        quickDictionary = form.copy(
                            isSuggesting = false,
                            errorMessage = error.localizedMessage
                                ?: context.getString(R.string.quick_dictionary_suggestion_failed),
                        )
                    )
                }
            }
        }
    }

    private fun requestQuickDictionaryMlKitPairSuggestion(pair: io.legado.app.domain.model.MlKitLanguagePair) {
        val raw = _uiState.value.quickDictionary.raw.trim()
        if (raw.isEmpty()) return
        _uiState.update {
            it.copy(
                quickDictionary = it.quickDictionary.copy(
                    selectedProvider = TranslationConstants.PROVIDER_ML_KIT,
                    isSuggesting = true,
                    errorMessage = null,
                )
            )
        }
        val anchor = pendingQuickDictionaryAnchor
        val book = ReadBook.book
        viewModelScope.launch(IO) {
            translateChapterUseCase.executeSuggestion(
                text = raw,
                provider = TranslationConstants.PROVIDER_ML_KIT,
                book = book,
                previousContext = anchor?.contextBefore.orEmpty(),
                nextContext = anchor?.contextAfter.orEmpty(),
                targetLanguage = pair.targetLang,
                sourceLanguage = pair.sourceLang,
            ).onSuccess { translated ->
                _uiState.update { current ->
                    val form = current.quickDictionary
                    if (form.raw.trim() != raw) current
                    else {
                        val suggestion = QuickDictionarySuggestionUi(
                            provider = "${TranslationConstants.PROVIDER_ML_KIT}_${pair.id}",
                            providerLabel = "ML Kit (${pair.shortTag})",
                            text = translated,
                        )
                        val updatedSuggestions = (form.suggestions.filterNot {
                            it.provider == suggestion.provider
                        } + suggestion)
                        current.copy(
                            quickDictionary = form.copy(
                                target = translated,
                                suggestions = withHanVietSuggestion(updatedSuggestions, form.hanViet),
                                isSuggesting = false,
                            )
                        )
                    }
                }
            }.onFailure { error ->
                _uiState.update { current ->
                    val form = current.quickDictionary
                    if (form.raw.trim() != raw) current
                    else current.copy(
                        quickDictionary = form.copy(
                            isSuggesting = false,
                            errorMessage = error.localizedMessage
                                ?: context.getString(R.string.quick_dictionary_suggestion_failed),
                        )
                    )
                }
            }
        }
    }

    private fun quickDictionaryProviderOptions(): ImmutableList<QuickDictionaryProviderUi> =
        TranslationConstants.providerValues
            .zip(TranslationConstants.providerDisplayNames)
            .map { (value, label) -> QuickDictionaryProviderUi(value, label) }
            .toImmutableList()

    private fun quickDictionaryProviderLabel(provider: String): String =
        quickDictionaryProviderOptions().firstOrNull { it.value == provider }?.label ?: provider

    private fun selectQuickDictionaryUniverse(key: String) {
        updateQuickDictionary {
            val universe = availableUniverses.firstOrNull { it.key == key }
            if (universe == null) {
                copy(universeKey = "", universeName = "", contextMarkers = "")
            } else {
                copy(
                    universeKey = universe.key,
                    universeName = universe.name,
                    contextMarkers = universe.contextMarkers.joinToString("\n"),
                )
            }
        }
    }

    private fun updateQuickDictionary(
        update: QuickDictionaryUiState.() -> QuickDictionaryUiState,
    ) {
        _uiState.update {
            it.copy(quickDictionary = it.quickDictionary.update().copy(errorMessage = null))
        }
    }

    private fun saveQuickDictionary() {
        val book = ReadBook.book ?: return
        val form = _uiState.value.quickDictionary
        val requiresValue = form.type != QuickDictionaryType.IGNORE
        if (form.raw.isBlank()) {
            _uiState.update {
                it.copy(
                    quickDictionary = it.quickDictionary.copy(
                        errorMessage = context.getString(
                            R.string.quick_dictionary_mapping_confirmation_required
                        ),
                    )
                )
            }
            return
        }
        if (requiresValue && form.hanViet.isBlank() && form.target.isBlank()) {
            _uiState.update {
                it.copy(
                    quickDictionary = it.quickDictionary.copy(
                        errorMessage = context.getString(R.string.quick_dictionary_required_error),
                    )
                )
            }
            return
        }
        val universeMarkers = form.contextMarkers.lineSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
            .toList()
        val universeKey = if (form.scope == QuickDictionaryScope.UNIVERSE) {
            form.universeKey.ifBlank { quickDictionaryUniverseKey(form.universeName) }
        } else {
            ""
        }
        if (
            form.scope == QuickDictionaryScope.UNIVERSE &&
            (universeKey.isBlank() || form.universeName.isBlank() || universeMarkers.isEmpty())
        ) {
            _uiState.update {
                it.copy(
                    quickDictionary = it.quickDictionary.copy(
                        errorMessage = context.getString(R.string.quick_dictionary_universe_required_error),
                    )
                )
            }
            return
        }
        _uiState.update { it.copy(quickDictionary = it.quickDictionary.copy(isSaving = true)) }
        viewModelScope.launch(IO) {
            runCatching {
                if (form.scope == QuickDictionaryScope.UNIVERSE) {
                    quickDictionaryGateway.saveUniverse(
                        QuickDictionaryUniverse(
                            key = universeKey,
                            name = form.universeName,
                            contextMarkers = universeMarkers,
                        )
                    )
                }
                quickDictionaryGateway.save(
                    QuickDictionaryEntry(
                        raw = form.raw,
                        hanViet = form.hanViet,
                        target = if (form.type == QuickDictionaryType.IGNORE) "" else form.target,
                        type = form.type,
                        scope = form.scope,
                        scopeKey = form.scope.keyFor(book, universeKey),
                    )
                )
                if (form.saveToTranslationMemory) {
                    translationStoryMemoryUseCase.addQuickDictionaryEntry(
                        book = book,
                        raw = form.raw,
                        target = form.target,
                        type = form.type,
                        memoryCategory = form.memoryCategory.name,
                        description = form.memoryDescription,
                    )
                }
            }.onSuccess {
                _uiState.update { it.copy(activeSheet = null, quickDictionary = QuickDictionaryUiState()) }
                observedQuickDictionaryRevision = quickDictionaryGateway.currentRevision
                TranslationManager.clearChapterState(
                    bookUrl = book.bookUrl,
                    chapterIndex = ReadBook.durChapterIndex,
                )
                ReadBook.loadContent(
                    index = ReadBook.durChapterIndex,
                    resetPageOffset = false,
                )
                _effects.tryEmit(ReadBookEffect.ShowToast(context.getString(R.string.quick_dictionary_saved)))
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        quickDictionary = it.quickDictionary.copy(
                            isSaving = false,
                            errorMessage = error.localizedMessage,
                        )
                    )
                }
            }
        }
    }

    private fun toggleTranslation() {
        val book = ReadBook.book ?: return
        val providerMode = providerReaderContentMode()
        val nextMode = nextProviderTranslationDisplayMode(
            currentMode = book.getReaderContentMode(providerMode),
            providerMode = providerMode,
        )
        selectReaderContentMode(nextMode)
    }

    private fun toggleBilingualMode() {
        val book = ReadBook.book ?: return
        val newMode = !book.getBilingualMode()
        book.setBilingualMode(newMode)
        book.save()
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    bilingualMode = newMode,
                    bilingualStyle = book.getBilingualStyle(),
                )
            )
        }
        ReadBook.clearTextChapter()
        ReadBook.loadContent(false)
        context.toastOnUi(if (newMode) R.string.bilingual_mode_enabled else R.string.bilingual_mode_disabled)
    }

    private fun setBilingualStyle(style: String) {
        val book = ReadBook.book ?: return
        book.setBilingualStyle(style)
        book.save()
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(bilingualStyle = style)
            )
        }
        ReadBook.clearTextChapter()
        ReadBook.loadContent(false)
    }

    private fun selectReaderContentMode(mode: ReaderContentMode) {
        val book = ReadBook.book ?: return
        if (mode !in availableReaderContentModes()) return
        book.setReaderContentMode(mode)
        book.save()
        _uiState.update {
            it.copy(
                translationMode = mode != ReaderContentMode.RAW,
                readerContentMode = mode,
                availableReaderContentModes = availableReaderContentModes().toImmutableList(),
            )
        }
        ReadBook.clearTextChapter()
        ReadBook.loadContent(false)
        if (mode == ReaderContentMode.REWRITE) {
            maybeStartAutoRewriteQueue()
        } else if (mode != ReaderContentMode.RAW) {
            maybeStartAutoTranslationQueue()
        }
    }

    private fun providerReaderContentMode(): ReaderContentMode = when (TranslationConfig.llmProvider) {
        TranslationConstants.PROVIDER_GOOGLE -> ReaderContentMode.GOOGLE
        TranslationConstants.PROVIDER_ML_KIT -> ReaderContentMode.ML_KIT
        TranslationConstants.PROVIDER_QUICK_TRANSLATOR -> ReaderContentMode.QUICK_TRANSLATOR
        TranslationConstants.PROVIDER_LOCAL_AI -> ReaderContentMode.LOCAL_AI
        TranslationConstants.PROVIDER_NMT -> ReaderContentMode.NMT
        TranslationConstants.PROVIDER_VBOOK_TRANSLATOR -> ReaderContentMode.VBOOK_TRANSLATOR
        else -> ReaderContentMode.AI
    }

    private fun availableReaderContentModes(): List<ReaderContentMode> {
        val book = ReadBook.book ?: return listOf(ReaderContentMode.RAW)
        val isVietnamese = book.isVietnameseSource()
        return buildList {
            add(ReaderContentMode.RAW)
            if (isVietnamese) {
                add(ReaderContentMode.REWRITE)
            } else {
                add(ReaderContentMode.TRANSLATION)
                add(ReaderContentMode.HAN_VIET)
                add(ReaderContentMode.QUICK_TRANSLATOR)
                val providerMode = providerReaderContentMode()
                if (providerMode != ReaderContentMode.QUICK_TRANSLATOR &&
                    providerMode != ReaderContentMode.HAN_VIET
                ) {
                    add(providerMode)
                }
                if (providerMode != ReaderContentMode.VBOOK_TRANSLATOR &&
                    io.legado.app.help.vbook.VbookTranslatorEngine.listInstalled(splitties.init.appCtx).isNotEmpty()
                ) {
                    add(ReaderContentMode.VBOOK_TRANSLATOR)
                }
            }
        }.distinct()
    }

    private fun openTranslationRevision() {
        val book = ReadBook.book ?: return
        closeReadMenu()
        viewModelScope.launch {
            val chapter = appDb.bookChapterDao.getChapter(
                book.bookUrl,
                ReadBook.durChapterIndex,
            )
            val resolved = chapter?.takeIf {
                book.getReaderContentMode(providerReaderContentMode()) == ReaderContentMode.TRANSLATION
            }?.let {
                TranslationManager.getPreferredCachedTranslation(
                    book = book,
                    chapter = it,
                    targetLanguage = TranslationConfig.llmTargetLanguage,
                )
            }
            _effects.tryEmit(
                ReadBookEffect.OpenTranslationRevision(
                    bookUrl = book.bookUrl,
                    chapterIndex = ReadBook.durChapterIndex,
                    targetLanguage = resolved?.targetLanguage ?: TranslationConfig.llmTargetLanguage,
                    provider = resolved?.provider ?: TranslationConfig.llmProvider,
                )
            )
        }
    }

    private fun openChapterContextCopy() {
        val book = ReadBook.book ?: run {
            context.toastOnUi(R.string.chapter_context_copy_empty)
            return
        }
        val chapterIndex = ReadBook.durChapterIndex
        _uiState.update {
            it.copy(
                activeSheet = ReadBookSheet.ChapterContextCopy,
                chapterContextCopy = ChapterContextCopyUiState(
                    chapterTitle = ReadBook.curTextChapter?.chapter?.title.orEmpty(),
                    isLoading = true,
                ),
            )
        }
        viewModelScope.launch {
            val chapter = ReadBook.curTextChapter?.chapter
                ?: appDb.bookChapterDao.getChapter(book.bookUrl, chapterIndex)
            if (chapter == null) {
                _uiState.update {
                    it.copy(
                        chapterContextCopy = it.chapterContextCopy.copy(
                            isLoading = false,
                        )
                    )
                }
                return@launch
            }

            val targetLanguage = TranslationConfig.llmTargetLanguage
            val versions = withContext(IO) {
                val list = mutableListOf<ChapterContextVersionUi>()

                // 1. Raw Chinese source
                val rawContent = BookHelp.getContent(book, chapter)
                    ?.let(TranslationContentSanitizer::sanitize)
                    ?.takeIf(String::isNotBlank)
                if (rawContent != null) {
                    list.add(
                        ChapterContextVersionUi(
                            id = "raw",
                            title = context.getString(R.string.chapter_context_copy_raw),
                            provider = null,
                            charCount = rawContent.length,
                            statusDescription = null,
                            isAvailable = true,
                            previewText = rawContent.take(120).replace("\n", " ").trim(),
                        )
                    )
                }

                // 2. Discover provider caches
                val cachedList = TranslationManager.listProviderCachesForChapter(book, chapter, targetLanguage)
                val seenProviders = mutableSetOf<String>()

                cachedList.forEach { cacheInfo ->
                    val providerIndex = TranslationConstants.providerValues.indexOf(cacheInfo.provider)
                    val providerName = if (providerIndex >= 0) {
                        TranslationConstants.providerDisplayNames[providerIndex]
                    } else {
                        cacheInfo.provider
                    }
                    seenProviders.add(cacheInfo.provider)

                    val statusDesc = when {
                        cacheInfo.hasUserEdits -> context.getString(R.string.chapter_context_status_user_edited)
                        cacheInfo.isStale -> context.getString(R.string.chapter_context_status_stale)
                        else -> null
                    }

                    val preview = TranslationManager.getCachedTranslation(book, chapter, cacheInfo.provider, targetLanguage)
                        ?.take(120)?.replace("\n", " ")?.trim().orEmpty()

                    list.add(
                        ChapterContextVersionUi(
                            id = "provider:${cacheInfo.provider}",
                            title = providerName,
                            provider = cacheInfo.provider,
                            charCount = cacheInfo.charCount,
                            statusDescription = statusDesc,
                            isAvailable = cacheInfo.charCount > 0,
                            previewText = preview,
                        )
                    )
                }

                // 3. Fallback check for any other providers with cache (e.g. rewrite or unindexed caches)
                for (provider in TranslationConstants.providerValues) {
                    if (provider !in seenProviders) {
                        val content = TranslationManager.getCachedTranslation(book, chapter, provider, targetLanguage)
                        if (!content.isNullOrBlank()) {
                            val pIndex = TranslationConstants.providerValues.indexOf(provider)
                            val providerName = if (pIndex >= 0) {
                                TranslationConstants.providerDisplayNames[pIndex]
                            } else {
                                provider
                            }
                            list.add(
                                ChapterContextVersionUi(
                                    id = "provider:$provider",
                                    title = providerName,
                                    provider = provider,
                                    charCount = content.length,
                                    statusDescription = null,
                                    isAvailable = true,
                                    previewText = content.take(120).replace("\n", " ").trim(),
                                )
                            )
                        }
                    }
                }

                list.toImmutableList()
            }

            _uiState.update {
                it.copy(
                    chapterContextCopy = ChapterContextCopyUiState(
                        chapterTitle = chapter.title,
                        versions = versions,
                        isLoading = false,
                    )
                )
            }
        }
    }

    private fun copyChapterContext(versionId: String) {
        val book = ReadBook.book ?: return
        val chapterIndex = ReadBook.durChapterIndex
        viewModelScope.launch {
            val chapter = ReadBook.curTextChapter?.chapter
                ?: appDb.bookChapterDao.getChapter(book.bookUrl, chapterIndex)
                ?: return@launch

            val targetLanguage = TranslationConfig.llmTargetLanguage
            val content = withContext(IO) {
                when {
                    versionId == "raw" -> {
                        BookHelp.getContent(book, chapter)
                            ?.let(TranslationContentSanitizer::sanitize)
                    }
                    versionId.startsWith("provider:") -> {
                        val provider = versionId.removePrefix("provider:")
                        TranslationManager.getCachedTranslation(book, chapter, provider, targetLanguage)
                    }
                    versionId == "rewrite" -> {
                        TranslationManager.getCachedTranslation(
                            book,
                            chapter,
                            TranslationConstants.PROVIDER_REWRITE,
                            targetLanguage,
                        )
                    }
                    else -> null
                }
            }

            if (content.isNullOrBlank()) {
                context.toastOnUi(R.string.chapter_context_copy_empty)
            } else {
                context.sendToClip(content)
            }
        }
    }

    private fun setQuickTranslationPronounModeForBook(mode: String) {
        val book = ReadBook.book ?: return
        val selected = mode
            .takeIf(String::isNotBlank)
            ?.takeIf { QuickTranslationPronounMode.from(it).value == it }
        stopAutoTranslationQueue()
        viewModelScope.launch {
            val updated = withContext(IO) {
                val current = appDb.bookDao.getBook(book.bookUrl) ?: book
                current.putQuickTranslationPronounModeOverride(selected)
                appDb.bookDao.update(current)
                current
            }
            if (ReadBook.book?.bookUrl == updated.bookUrl) {
                ReadBook.book = updated
            }
            openTranslationSheet()
            maybeStartAutoTranslationQueue()
        }
    }

    private fun setMlKitSourceLanguageForBook(lang: String) {
        val book = ReadBook.book ?: return
        val selected = lang.takeIf(String::isNotBlank)?.takeIf { it != "auto" }
        stopAutoTranslationQueue()
        viewModelScope.launch {
            val updated = withContext(IO) {
                val current = appDb.bookDao.getBook(book.bookUrl) ?: book
                current.setMlKitSourceLanguage(selected)
                appDb.bookDao.update(current)
                current
            }
            if (ReadBook.book?.bookUrl == updated.bookUrl) {
                ReadBook.book = updated
            }
            openTranslationSheet()
            maybeStartAutoTranslationQueue()
        }
    }

    private fun setMlKitTargetLanguageForBook(lang: String) {
        val book = ReadBook.book ?: return
        val selected = lang.takeIf(String::isNotBlank)
        stopAutoTranslationQueue()
        viewModelScope.launch {
            val updated = withContext(IO) {
                val current = appDb.bookDao.getBook(book.bookUrl) ?: book
                current.setMlKitTargetLanguage(selected)
                appDb.bookDao.update(current)
                current
            }
            if (ReadBook.book?.bookUrl == updated.bookUrl) {
                ReadBook.book = updated
            }
            openTranslationSheet()
            maybeStartAutoTranslationQueue()
        }
    }

    private fun setPerBookAiModel(modelProfileId: String?) {
        val book = ReadBook.book ?: return
        val selected = modelProfileId?.takeIf(String::isNotBlank)
        stopAutoTranslationQueue()
        viewModelScope.launch {
            val updated = withContext(IO) {
                val current = appDb.bookDao.getBook(book.bookUrl) ?: book
                current.setTranslationModelProfileId(selected)
                appDb.bookDao.update(current)
                current
            }
            if (ReadBook.book?.bookUrl == updated.bookUrl) {
                ReadBook.book = updated
            }
            openTranslationSheet()
            maybeStartAutoTranslationQueue()
        }
    }

    private fun setPerBookAiCombo(routeProfileId: String?) {
        val book = ReadBook.book ?: return
        val selected = routeProfileId?.takeIf(String::isNotBlank)
        stopAutoTranslationQueue()
        viewModelScope.launch {
            val updated = withContext(IO) {
                val current = appDb.bookDao.getBook(book.bookUrl) ?: book
                current.setTranslationRouteProfileId(selected)
                appDb.bookDao.update(current)
                current
            }
            if (ReadBook.book?.bookUrl == updated.bookUrl) {
                ReadBook.book = updated
            }
            openTranslationSheet()
            maybeStartAutoTranslationQueue()
        }
    }

    private fun quickTranslationPronounModeOptions(): kotlinx.collections.immutable.ImmutableList<TranslationOptionUi> {
        val inheritedMode = QuickTranslationPronounMode.from(TranslationConfig.quickTranslationPronounMode)
        return listOf(
            TranslationOptionUi(
                "",
                context.getString(
                    R.string.quick_translation_pronoun_mode_inherit,
                    quickTranslationPronounModeLabel(inheritedMode),
                ),
            ),
            TranslationOptionUi(
                QuickTranslationPronounMode.AUTO.value,
                quickTranslationPronounModeLabel(QuickTranslationPronounMode.AUTO),
            ),
            TranslationOptionUi(
                QuickTranslationPronounMode.ANCIENT.value,
                quickTranslationPronounModeLabel(QuickTranslationPronounMode.ANCIENT),
            ),
            TranslationOptionUi(
                QuickTranslationPronounMode.MODERN.value,
                quickTranslationPronounModeLabel(QuickTranslationPronounMode.MODERN),
            ),
            TranslationOptionUi(
                QuickTranslationPronounMode.WESTERN.value,
                quickTranslationPronounModeLabel(QuickTranslationPronounMode.WESTERN),
            ),
            TranslationOptionUi(
                QuickTranslationPronounMode.OFF.value,
                quickTranslationPronounModeLabel(QuickTranslationPronounMode.OFF),
            ),
        ).toImmutableList()
    }

    private fun quickTranslationPronounModeLabel(mode: QuickTranslationPronounMode): String =
        context.getString(
            when (mode) {
                QuickTranslationPronounMode.AUTO -> R.string.quick_translation_pronoun_mode_auto
                QuickTranslationPronounMode.ANCIENT -> R.string.quick_translation_pronoun_mode_ancient
                QuickTranslationPronounMode.MODERN -> R.string.quick_translation_pronoun_mode_modern
                QuickTranslationPronounMode.WESTERN -> R.string.quick_translation_pronoun_mode_western
                QuickTranslationPronounMode.OFF -> R.string.quick_translation_pronoun_mode_off
            }
        )

    private fun openTranslationSheet() {
        val book = ReadBook.book ?: return
        viewModelScope.launch {
            val chapter = appDb.bookChapterDao.getChapter(
                book.bookUrl,
                ReadBook.durChapterIndex,
            ) ?: return@launch
            val taskFlow = TranslationManager.getChapterStateFlow(book.bookUrl, chapter.index)
            val hasCache = TranslationManager.hasTranslatedCache(book, chapter)
            val currentRevision = TranslationManager.getCurrentRevision(book, chapter)
            val aiSelection = currentAiTranslationSelection()
            val availableAiModels = buildAvailableAiModels()
            val availableAiCombos = buildAvailableAiCombos()
            val translatedChapterTitle = ReadBook.getDynamicChapterTitle(book.bookUrl, chapter.index)
                ?: translateChapterUseCase.executeDynamicChapterTitle(
                    scopeKey = "reader-chapter-title:${book.bookUrl}:${chapter.index}",
                    originalText = chapter.title,
                    book = book,
                    chapterIndex = chapter.index,
                ).getOrNull()
                ?: chapter.getDisplayTitle()
            _uiState.update {
                it.copy(
                    activeSheet = ReadBookSheet.Translation,
                    translationProgress = TranslationProgressUiState(
                        chapterTitle = translatedChapterTitle,
                        provider = TranslationConfig.llmProvider,
                        aiSelectionLabel = aiSelection.first,
                        aiSelectionIsCombo = aiSelection.second,
                        targetLanguage = TranslationConfig.llmTargetLanguage,
                        providerOptions = TranslationConstants.providerValues
                            .zip(TranslationConstants.providerDisplayNames)
                            .map { (value, label) -> TranslationOptionUi(value, label) }
                            .toImmutableList(),
                        targetLanguageOptions = TranslationConstants
                            .targetLanguagesForProvider(TranslationConfig.llmProvider)
                            .map { (value, label) -> TranslationOptionUi(value, label) }
                            .toImmutableList(),
                        perBookModelProfileId = book.getTranslationModelProfileId(),
                        perBookRouteProfileId = book.getTranslationRouteProfileId(),
                        availableAiModels = availableAiModels,
                        availableAiCombos = availableAiCombos,
                        quickTranslationPronounMode = book.getQuickTranslationPronounModeOverrideValue(),
                        quickTranslationPronounModeOptions = quickTranslationPronounModeOptions(),
                        mlKitSourceLanguage = book.getMlKitSourceLanguage() ?: "auto",
                        mlKitSourceLanguageOptions = TranslationConfig.mlKitSourceLanguages
                            .map { (value, label) -> TranslationOptionUi(value, label) }
                            .toImmutableList(),
                        mlKitTargetLanguage = book.getMlKitTargetLanguage() ?: "vi",
                        mlKitTargetLanguageOptions = TranslationConfig.mlKitTargetLanguages
                            .map { (value, label) -> TranslationOptionUi(value, label) }
                            .toImmutableList(),
                        status = if (hasCache) {
                            TranslationUiStatus.COMPLETED
                        } else {
                            TranslationUiStatus.IDLE
                        },
                        hasCachedTranslation = hasCache,
                        bilingualMode = book.getBilingualMode(),
                        bilingualStyle = book.getBilingualStyle(),
                        revisionStatus = currentRevision?.sourceStatus,
                        revisionStale = currentRevision?.isStale == true,
                        displayTranslation = isProviderTranslationDisplayed(
                            currentMode = book.getReaderContentMode(providerReaderContentMode()),
                            providerMode = providerReaderContentMode(),
                        ),
                        autoTranslateEnabled = TranslationConfig.autoTranslateEnabled,
                        autoTranslateWifiOnly = TranslationConfig.autoTranslateWifiOnly,
                        autoTranslateNextChapters = TranslationConfig.autoTranslateNextChapters,
                        autoTranslateQueueRunning = it.translationProgress.autoTranslateQueueRunning,
                        autoTranslateCompletedChapters = it.translationProgress
                            .autoTranslateCompletedChapters,
                        autoTranslateTotalChapters = it.translationProgress.autoTranslateTotalChapters,
                        autoTranslateCurrentChapter = it.translationProgress.autoTranslateCurrentChapter,
                        autoTranslateMessage = it.translationProgress.autoTranslateMessage,
                        inheritSeriesMemory = book.getInheritSeriesMemory(),
                        perBookPromptEnabled = book.hasPerBookTranslationPrompt(),
                        perBookPromptText = book.getCustomTranslationPrompt().orEmpty(),
                        perBookPromptSourcePresetId = book.getTranslationPromptSourcePresetId(),
                        perBookPromptSourcePresetName = book.getTranslationPromptSourcePresetId()
                            ?.let { AiPromptCatalog.findById(it)?.name }.orEmpty(),
                        perBookPromptModified = isPerBookPromptModified(book),
                        availablePromptPresets = loadAvailablePromptPresets(),
                        activeGlobalPromptName = resolveGlobalPromptName(),
                        perBookRewritePromptEnabled = book.hasPerBookRewritePrompt(),
                        perBookRewritePromptText = book.getCustomRewritePrompt().orEmpty(),
                        perBookRewritePromptSourcePresetId = book.getRewritePromptSourcePresetId(),
                        perBookRewritePromptSourcePresetName = book.getRewritePromptSourcePresetId()
                            ?.let { AiPromptCatalog.findById(it)?.name }.orEmpty(),
                        perBookRewritePromptModified = isPerBookRewritePromptModified(book),
                        availableRewritePromptPresets = loadAvailableRewritePromptPresets(),
                        activeGlobalRewritePromptName = resolveGlobalRewritePromptName(),
                    )
                )
            }
            taskFlow?.let(::observeTranslationTask)
            if (taskFlow?.value?.status != TranslationChapterStatus.Translating) {
                maybeStartAutoTranslationQueue()
                maybeStartAutoRewriteQueue()
            }
        }
    }

    private fun loadAvailablePromptPresets(): ImmutableList<PromptPresetOptionUi> {
        return AiPromptCatalog.templates
            .filter {
                it.taskType == AiTaskType.TRANSLATE_CHAPTER
            }
            .map { PromptPresetOptionUi(id = it.id, name = it.name, prompt = it.prompt) }
            .toImmutableList()
    }

    private fun loadAvailableRewritePromptPresets(): ImmutableList<PromptPresetOptionUi> {
        return AiPromptCatalog.templates
            .filter {
                it.taskType == AiTaskType.REWRITE_TEXT
            }
            .map { PromptPresetOptionUi(id = it.id, name = it.name, prompt = it.prompt) }
            .toImmutableList()
    }

    private fun resolveGlobalPromptName(): String {
        return "Mặc định (AI Task)"
    }

    private fun resolveGlobalRewritePromptName(): String {
        val customPrompt = TranslationConfig.rewriteCustomPrompt.trim()
        if (customPrompt.isNotBlank()) return "Tùy chỉnh"
        return AiPromptCatalog.findById(TranslationConfig.rewritePresetId)?.name ?: "Mặc định"
    }

    private fun isPerBookPromptModified(book: Book): Boolean {
        val prompt = book.getCustomTranslationPrompt() ?: return false
        val sourceId = book.getTranslationPromptSourcePresetId() ?: return prompt.isNotBlank()
        val originalPrompt = AiPromptCatalog.findById(sourceId)?.prompt ?: return true
        return prompt.trim() != originalPrompt.trim()
    }

    private fun isPerBookRewritePromptModified(book: Book): Boolean {
        val prompt = book.getCustomRewritePrompt() ?: return false
        val sourceId = book.getRewritePromptSourcePresetId() ?: return prompt.isNotBlank()
        val originalPrompt = AiPromptCatalog.findById(sourceId)?.prompt ?: return true
        return prompt.trim() != originalPrompt.trim()
    }

    private fun togglePerBookTranslationPrompt(enabled: Boolean) {
        val book = ReadBook.book ?: return
        if (!enabled) {
            book.clearPerBookTranslationPrompt()
            saveBookConfig(book)
        }
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookPromptEnabled = enabled,
                    perBookPromptText = if (enabled) it.translationProgress.perBookPromptText else "",
                    perBookPromptSourcePresetId = if (enabled) it.translationProgress.perBookPromptSourcePresetId else null,
                    perBookPromptSourcePresetName = if (enabled) it.translationProgress.perBookPromptSourcePresetName else "",
                    perBookPromptModified = false,
                )
            )
        }
    }

    private fun loadPresetIntoPerBookPrompt(presetId: String) {
        val preset = AiPromptCatalog.findById(presetId) ?: return
        val book = ReadBook.book ?: return
        book.setCustomTranslationPrompt(preset.prompt, sourcePresetId = presetId)
        saveBookConfig(book)
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookPromptEnabled = true,
                    perBookPromptText = preset.prompt,
                    perBookPromptSourcePresetId = presetId,
                    perBookPromptSourcePresetName = preset.name,
                    perBookPromptModified = false,
                )
            )
        }
        emitPromptChangedWarning()
    }

    private fun updatePerBookPromptText(text: String) {
        val sourcePresetId = _uiState.value.translationProgress.perBookPromptSourcePresetId
        val originalPrompt = sourcePresetId?.let { AiPromptCatalog.findById(it)?.prompt }
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookPromptText = text,
                    perBookPromptModified = originalPrompt?.let { orig ->
                        text.trim() != orig.trim()
                    } ?: text.isNotBlank(),
                )
            )
        }
    }

    private fun savePerBookPrompt() {
        val book = ReadBook.book ?: return
        val state = _uiState.value.translationProgress
        val promptText = state.perBookPromptText.trim()
        if (promptText.isBlank()) {
            book.clearPerBookTranslationPrompt()
        } else {
            book.setCustomTranslationPrompt(
                prompt = promptText,
                sourcePresetId = state.perBookPromptSourcePresetId,
            )
        }
        saveBookConfig(book)
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookPromptText = promptText,
                    perBookPromptEnabled = promptText.isNotBlank(),
                    perBookPromptModified = false,
                )
            )
        }
        if (promptText.isNotBlank()) {
            context.toastOnUi(R.string.per_book_prompt_saved)
        }
    }

    private fun clearPerBookTranslationPrompt() {
        val book = ReadBook.book ?: return
        book.clearPerBookTranslationPrompt()
        saveBookConfig(book)
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookPromptEnabled = false,
                    perBookPromptText = "",
                    perBookPromptSourcePresetId = null,
                    perBookPromptSourcePresetName = "",
                    perBookPromptModified = false,
                )
            )
        }
    }

    private fun togglePerBookRewritePrompt(enabled: Boolean) {
        val book = ReadBook.book ?: return
        if (!enabled) {
            book.clearPerBookRewritePrompt()
            saveBookConfig(book)
        }
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookRewritePromptEnabled = enabled,
                    perBookRewritePromptText = if (enabled) it.translationProgress.perBookRewritePromptText else "",
                    perBookRewritePromptSourcePresetId = if (enabled) it.translationProgress.perBookRewritePromptSourcePresetId else null,
                    perBookRewritePromptSourcePresetName = if (enabled) it.translationProgress.perBookRewritePromptSourcePresetName else "",
                    perBookRewritePromptModified = false,
                )
            )
        }
    }

    private fun loadPresetIntoPerBookRewritePrompt(presetId: String) {
        val preset = AiPromptCatalog.findById(presetId) ?: return
        val book = ReadBook.book ?: return
        book.setCustomRewritePrompt(preset.prompt, sourcePresetId = presetId)
        saveBookConfig(book)
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookRewritePromptEnabled = true,
                    perBookRewritePromptText = preset.prompt,
                    perBookRewritePromptSourcePresetId = presetId,
                    perBookRewritePromptSourcePresetName = preset.name,
                    perBookRewritePromptModified = false,
                )
            )
        }
        emitPromptChangedWarning()
    }

    private fun updatePerBookRewritePromptText(text: String) {
        val sourcePresetId = _uiState.value.translationProgress.perBookRewritePromptSourcePresetId
        val originalPrompt = sourcePresetId?.let { AiPromptCatalog.findById(it)?.prompt }
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookRewritePromptText = text,
                    perBookRewritePromptModified = originalPrompt?.let { orig ->
                        text.trim() != orig.trim()
                    } ?: text.isNotBlank(),
                )
            )
        }
    }

    private fun savePerBookRewritePrompt() {
        val book = ReadBook.book ?: return
        val state = _uiState.value.translationProgress
        val promptText = state.perBookRewritePromptText.trim()
        if (promptText.isBlank()) {
            book.clearPerBookRewritePrompt()
        } else {
            book.setCustomRewritePrompt(
                prompt = promptText,
                sourcePresetId = state.perBookRewritePromptSourcePresetId,
            )
        }
        saveBookConfig(book)
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookRewritePromptText = promptText,
                    perBookRewritePromptEnabled = promptText.isNotBlank(),
                    perBookRewritePromptModified = false,
                )
            )
        }
        if (promptText.isNotBlank()) {
            context.toastOnUi(R.string.per_book_prompt_saved)
        }
    }

    private fun clearPerBookRewritePrompt() {
        val book = ReadBook.book ?: return
        book.clearPerBookRewritePrompt()
        saveBookConfig(book)
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    perBookRewritePromptEnabled = false,
                    perBookRewritePromptText = "",
                    perBookRewritePromptSourcePresetId = null,
                    perBookRewritePromptSourcePresetName = "",
                    perBookRewritePromptModified = false,
                )
            )
        }
    }

    private fun emitPromptChangedWarning() {
        context.toastOnUi(R.string.per_book_prompt_changed_warning)
    }

    private fun saveBookConfig(book: Book) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            appDb.bookDao.update(book)
        }
    }

    private suspend fun buildAvailableAiModels(): ImmutableList<TranslationOptionUi> {
        val defaultOption = TranslationOptionUi("", context.getString(R.string.per_book_ai_default))
        val models = runCatching {
            aiProfileGateway.observeActiveModels().first().map { profile ->
                TranslationOptionUi(
                    value = profile.id,
                    label = profile.displayName
                )
            }
        }.getOrDefault(emptyList())
        val result = ArrayList<TranslationOptionUi>(models.size + 1)
        result.add(defaultOption)
        result.addAll(models)
        return result.toImmutableList()
    }

    private suspend fun buildAvailableAiCombos(): ImmutableList<TranslationOptionUi> {
        val defaultOption = TranslationOptionUi("", context.getString(R.string.per_book_ai_default))
        val noComboOption = TranslationOptionUi("none", context.getString(R.string.per_book_ai_no_combo))
        val combos = runCatching {
            aiRouterGateway.observeSnapshot().first().routes
                .filter { it.enabled }
                .map { route ->
                    TranslationOptionUi(
                        value = route.id,
                        label = route.name
                    )
                }
        }.getOrDefault(emptyList())
        val result = ArrayList<TranslationOptionUi>(combos.size + 2)
        result.add(defaultOption)
        result.add(noComboOption)
        result.addAll(combos)
        return result.toImmutableList()
    }

    private suspend fun currentAiTranslationSelection(): Pair<String, Boolean> {
        if (TranslationConfig.llmProvider != TranslationConstants.PROVIDER_APP_AI) {
            return "" to false
        }
        val book = ReadBook.book
        val perBookRouteId = book?.getTranslationRouteProfileId()
        val perBookModelId = book?.getTranslationModelProfileId()

        if (!perBookRouteId.isNullOrBlank()) {
            if (perBookRouteId == "none") {
                if (!perBookModelId.isNullOrBlank()) {
                    val modelConfig = aiProfileGateway.getModelConfig(perBookModelId)
                    if (modelConfig != null) {
                        val label = listOf(modelConfig.provider.name, modelConfig.displayName)
                            .filter(String::isNotBlank)
                            .joinToString(" · ")
                        return "$label (${context.getString(R.string.per_book_ai_model)})" to false
                    }
                }
            } else {
                val routeName = runCatching {
                    aiRouterGateway.observeSnapshot().first().routes
                        .firstOrNull { it.id == perBookRouteId }?.name
                }.getOrNull()
                if (!routeName.isNullOrBlank()) return "$routeName (${context.getString(R.string.per_book_ai_combo)})" to true
            }
        }

        if (!perBookModelId.isNullOrBlank()) {
            val modelConfig = aiProfileGateway.getModelConfig(perBookModelId)
            if (modelConfig != null) {
                val label = listOf(modelConfig.provider.name, modelConfig.displayName)
                    .filter(String::isNotBlank)
                    .joinToString(" · ")
                return "$label (${context.getString(R.string.per_book_ai_model)})" to false
            }
        }

        val preset = aiProfileGateway.getTaskPreset(AiTaskType.TRANSLATE_CHAPTER)
            ?: return "" to false
        val routeId = preset.runtimeOptions.routeProfileId
        if (routeId.isNotBlank()) {
            val routeName = runCatching {
                aiRouterGateway.observeSnapshot().first().routes
                    .firstOrNull { it.id == routeId }?.name
            }.getOrNull()
            if (!routeName.isNullOrBlank()) return routeName to true
        }
        return listOf(preset.model.provider.name, preset.model.displayName)
            .filter(String::isNotBlank)
            .joinToString(" · ") to false
    }

    private fun startCurrentChapterTranslation(forceRetranslate: Boolean = false) {
        val book = ReadBook.book ?: return
        viewModelScope.launch {
            val chapter = appDb.bookChapterDao.getChapter(
                book.bookUrl,
                ReadBook.durChapterIndex,
            ) ?: return@launch
            ensureOriginalChapterCached(book, chapter)
            val taskFlow = TranslationManager.startTranslation(
                book = book,
                chapter = chapter,
                forceRetranslate = forceRetranslate,
            )
            if (taskFlow == null) {
                val cached = TranslationManager.hasTranslatedCache(book, chapter)
                if (cached) {
                    enableTranslationDisplay(book)
                    _uiState.update {
                        it.copy(
                            translationProgress = it.translationProgress.copy(
                                status = TranslationUiStatus.COMPLETED,
                                hasCachedTranslation = true,
                                displayTranslation = true,
                                errorMessage = null,
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            translationProgress = it.translationProgress.copy(
                                status = TranslationUiStatus.FAILED,
                                errorMessage = context.getString(R.string.translation_source_not_downloaded),
                            )
                        )
                    }
                }
                return@launch
            }
            observeTranslationTask(taskFlow)
        }
    }

    private fun observeTranslationTask(
        taskFlow: kotlinx.coroutines.flow.StateFlow<TranslationChapterState>,
    ) {
        translationUiJob?.cancel()
        translationUiJob = viewModelScope.launch {
            var terminalState: TranslationChapterState? = null
            taskFlow.takeWhile { taskState ->
                applyTranslationTaskState(taskState)
                val isTerminal = taskState.status == TranslationChapterStatus.Translated ||
                    taskState.status == TranslationChapterStatus.Failed ||
                    taskState.status == TranslationChapterStatus.Cancelled
                if (isTerminal) terminalState = taskState
                !isTerminal
            }.collect { }
            if (terminalState?.status == TranslationChapterStatus.Translated) {
                ReadBook.book?.let { book ->
                    enableTranslationDisplay(book)
                    startFollowingChapterTranslations(book, ReadBook.durChapterIndex)
                }
            }
        }
    }

    private fun applyTranslationTaskState(taskState: TranslationChapterState) {
        val uiStatus = when (taskState.status) {
            TranslationChapterStatus.Idle -> TranslationUiStatus.IDLE
            TranslationChapterStatus.Translating -> TranslationUiStatus.TRANSLATING
            TranslationChapterStatus.Translated -> TranslationUiStatus.COMPLETED
            TranslationChapterStatus.Failed -> TranslationUiStatus.FAILED
            TranslationChapterStatus.Cancelled -> TranslationUiStatus.CANCELLED
        }
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    status = uiStatus,
                    currentChunk = taskState.currentChunk,
                    totalChunks = taskState.totalChunks,
                    errorMessage = taskState.errorMessage,
                    logs = taskState.logs
                        .map(::translationLogText)
                        .toImmutableList(),
                    hasCachedTranslation = taskState.status == TranslationChapterStatus.Translated ||
                        it.translationProgress.hasCachedTranslation,
                )
            )
        }
    }

    private fun translationLogText(entry: TranslationLogEntry): String = when (entry.type) {
        TranslationLogType.TASK_CREATED -> context.getString(R.string.translation_log_task_created)
        TranslationLogType.CONFIGURATION -> context.getString(
            R.string.translation_log_configuration,
            entry.provider,
            entry.targetLanguage,
        )
        TranslationLogType.PIPELINE_STAGE -> "Pipeline: ${entry.detail}"
        TranslationLogType.MEMORY_COMMITTED -> "Story memory đã lưu: ${entry.detail}"
        TranslationLogType.MEMORY_WARNING -> "Cảnh báo story memory: ${entry.detail}"
        TranslationLogType.CHUNK_COMPLETED -> context.getString(
            R.string.translation_log_chunk_completed,
            entry.currentChunk,
            entry.totalChunks,
        )
        TranslationLogType.COMPLETED -> context.getString(R.string.translation_log_completed)
        TranslationLogType.CANCELLED -> context.getString(R.string.translation_log_cancelled)
        TranslationLogType.FAILED -> context.getString(
            R.string.translation_log_failed,
            entry.detail,
        )
    }

    private fun enableTranslationDisplay(book: Book) {
        val mode = providerReaderContentMode()
        book.setReaderContentMode(mode)
        book.save()
        _uiState.update {
            it.copy(
                translationMode = true,
                readerContentMode = mode,
                availableReaderContentModes = availableReaderContentModes().toImmutableList(),
                translationProgress = it.translationProgress.copy(displayTranslation = true),
            )
        }
        ReadBook.clearTextChapter()
        ReadBook.loadContent(false)
    }

    private fun cancelCurrentChapterTranslation() {
        val book = ReadBook.book ?: return
        val progress = _uiState.value.translationProgress
        TranslationManager.cancelTranslation(
            bookUrl = book.bookUrl,
            chapterIndex = ReadBook.durChapterIndex,
            provider = progress.provider,
            targetLanguage = progress.targetLanguage,
        )
    }

    private fun maybeStartAutoTranslationQueue() {
        if (!TranslationConfig.autoTranslateEnabled) return
        if (_uiState.value.translationProgress.status == TranslationUiStatus.TRANSLATING) return
        val book = ReadBook.book ?: return
        if (TranslationManager.getChapterTaskStateFlow(
                bookUrl = book.bookUrl,
                chapterIndex = ReadBook.durChapterIndex,
            ) != null
        ) {
            return
        }
        val request = AutoTranslationRequest(
            bookUrl = book.bookUrl,
            currentChapterIndex = ReadBook.durChapterIndex,
            provider = TranslationConfig.llmProvider,
            targetLanguage = TranslationConfig.llmTargetLanguage,
            nextChapterCount = TranslationConfig.autoTranslateNextChapters,
        )
        if (_uiState.value.translationProgress.autoTranslateQueueRunning ||
            lastAutoTranslationRequest == request
        ) {
            return
        }
        startFollowingChapterTranslations(book, ReadBook.durChapterIndex)
    }

    private fun startFollowingChapterTranslations(book: Book, currentChapterIndex: Int) {
        if (!TranslationConfig.autoTranslateEnabled) return
        val provider = TranslationConfig.llmProvider
        val targetLanguage = TranslationConfig.llmTargetLanguage
        if (TranslationConfig.autoTranslateWifiOnly &&
            TranslationConstants.requiresNetworkTranslation(provider) &&
            !context.isWifiConnect
        ) {
            stopAutoTranslationQueue(
                message = context.getString(R.string.translation_auto_waiting_wifi)
            )
            return
        }
        val count = TranslationConfig.autoTranslateNextChapters
        val lastChapterIndex = (currentChapterIndex + count)
            .coerceAtMost((ReadBook.chapterSize - 1).coerceAtLeast(currentChapterIndex))
        if (count <= 0 || lastChapterIndex <= currentChapterIndex) {
            stopAutoTranslationQueue()
            return
        }

        stopAutoTranslationQueue(resetProgress = false, clearLastRequest = false)
        lastAutoTranslationRequest = AutoTranslationRequest(
            bookUrl = book.bookUrl,
            currentChapterIndex = currentChapterIndex,
            provider = provider,
            targetLanguage = targetLanguage,
            nextChapterCount = count,
        )
        val generation = ++autoTranslationGeneration
        val total = lastChapterIndex - currentChapterIndex
        updateAutoTranslationQueue(generation) {
            copy(
                autoTranslateQueueRunning = true,
                autoTranslateCompletedChapters = 0,
                autoTranslateTotalChapters = total,
                autoTranslateCurrentChapter = "",
                autoTranslateMessage = null,
            )
        }
        autoTranslationJob = viewModelScope.launch {
            try {
                var completed = 0
                for (index in (currentChapterIndex + 1)..lastChapterIndex) {
                    val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, index) ?: break
                    updateAutoTranslationQueue(generation) {
                        copy(
                            autoTranslateCurrentChapter = chapter.title,
                        )
                    }

                    if (TranslationManager.hasTranslatedCache(
                            book,
                            chapter,
                            provider,
                            targetLanguage,
                        )
                    ) {
                        completed += 1
                        updateAutoTranslationQueue(generation) {
                            copy(autoTranslateCompletedChapters = completed)
                        }
                        continue
                    }

                    if (!ensureOriginalChapterCached(book, chapter)) {
                        completed += 1
                        updateAutoTranslationQueue(generation) {
                            copy(
                                autoTranslateCompletedChapters = completed,
                                autoTranslateMessage = context.getString(
                                    R.string.translation_auto_source_failed,
                                    chapter.title,
                                ),
                            )
                        }
                        continue
                    }

                    val flow = TranslationManager.startTranslation(
                        book = book,
                        chapter = chapter,
                        provider = provider,
                        targetLanguage = targetLanguage,
                    )
                    if (flow == null) {
                        completed += 1
                        updateAutoTranslationQueue(generation) {
                            copy(autoTranslateCompletedChapters = completed)
                        }
                        continue
                    }
                    autoTranslationTaskKey = flow.value.key
                    val terminalState = withTimeoutOrNull(
                        AUTO_TRANSLATION_CHAPTER_TIMEOUT_MILLIS
                    ) {
                        flow.first { state ->
                            state.status == TranslationChapterStatus.Translated ||
                                state.status == TranslationChapterStatus.Failed ||
                                state.status == TranslationChapterStatus.Cancelled
                        }
                    }
                    if (terminalState == null) {
                        val key = autoTranslationTaskKey
                        if (key != null) {
                            TranslationManager.cancelTranslation(
                                bookUrl = key.bookUrl,
                                chapterIndex = key.chapterIndex,
                                provider = key.provider,
                                targetLanguage = key.targetLanguage,
                            )
                        }
                        autoTranslationTaskKey = null
                        updateAutoTranslationQueue(generation) {
                            copy(
                                autoTranslateMessage = context.getString(
                                    R.string.translation_auto_chapter_timeout,
                                    chapter.title,
                                ),
                            )
                        }
                        break
                    }
                    autoTranslationTaskKey = null
                    val pauseQueue = terminalState.failure?.kind in setOf(
                        AiFailureKind.ROUTE_UNAVAILABLE,
                        AiFailureKind.AUTHENTICATION,
                        AiFailureKind.QUOTA,
                        AiFailureKind.CONFIGURATION,
                    )
                    if (pauseQueue) {
                        updateAutoTranslationQueue(generation) {
                            copy(
                                autoTranslateMessage = terminalState.errorMessage
                                    ?: terminalState.failure?.userMessage,
                            )
                        }
                        break
                    }
                    completed += 1
                    updateAutoTranslationQueue(generation) {
                        copy(
                            autoTranslateCompletedChapters = completed,
                            autoTranslateMessage = terminalState.errorMessage?.let { error ->
                                context.getString(
                                    R.string.translation_auto_chapter_failed,
                                    chapter.title,
                                    error,
                                )
                            } ?: autoTranslateMessage,
                        )
                    }
                }
            } finally {
                autoTranslationTaskKey = null
                updateAutoTranslationQueue(generation) {
                    copy(
                        autoTranslateQueueRunning = false,
                        autoTranslateCurrentChapter = "",
                    )
                }
            }
        }
    }

    private suspend fun ensureOriginalChapterCached(
        book: Book,
        chapter: BookChapter,
    ): Boolean {
        if (BookHelp.getContent(book, chapter) != null) return true
        val source = ReadBook.bookSource ?: return false
        CacheBook.getOrCreate(source, book).downloadAwait(chapter)
        return BookHelp.getContent(book, chapter) != null
    }

    private fun stopAutoTranslationQueue(
        resetProgress: Boolean = true,
        message: String? = null,
        clearLastRequest: Boolean = true,
    ) {
        autoTranslationGeneration += 1
        autoTranslationJob?.cancel()
        autoTranslationJob = null
        autoTranslationTaskKey?.let { key ->
            TranslationManager.cancelTranslation(
                bookUrl = key.bookUrl,
                chapterIndex = key.chapterIndex,
                provider = key.provider,
                targetLanguage = key.targetLanguage,
            )
        }
        autoTranslationTaskKey = null
        if (clearLastRequest) {
            lastAutoTranslationRequest = null
        }
        _uiState.update {
            it.copy(
                translationProgress = it.translationProgress.copy(
                    autoTranslateQueueRunning = false,
                    autoTranslateCompletedChapters = if (resetProgress) {
                        0
                    } else {
                        it.translationProgress.autoTranslateCompletedChapters
                    },
                    autoTranslateTotalChapters = if (resetProgress) {
                        0
                    } else {
                        it.translationProgress.autoTranslateTotalChapters
                    },
                    autoTranslateCurrentChapter = "",
                    autoTranslateMessage = message,
                )
            )
        }
    }

    private inline fun updateAutoTranslationQueue(
        generation: Long,
        transform: TranslationProgressUiState.() -> TranslationProgressUiState,
    ) {
        if (generation != autoTranslationGeneration) return
        _uiState.update {
            it.copy(translationProgress = transform(it.translationProgress))
        }
    }

    private fun maybeStartAutoRewriteQueue() {
        if (!TranslationConfig.autoRewriteEnabled) return
        val book = ReadBook.book ?: return
        if (!book.isVietnameseSource()) return
        if (TranslationManager.getChapterTaskStateFlow(
                bookUrl = book.bookUrl,
                chapterIndex = ReadBook.durChapterIndex,
            ) != null
        ) {
            return
        }
        val request = AutoTranslationRequest(
            bookUrl = book.bookUrl,
            currentChapterIndex = ReadBook.durChapterIndex,
            provider = TranslationConstants.PROVIDER_REWRITE,
            targetLanguage = TranslationConstants.TARGET_VIETNAMESE,
            nextChapterCount = TranslationConfig.autoRewriteNextChapters,
        )
        if (_uiState.value.aiTextRewrite.autoRewriteQueueRunning ||
            lastAutoRewriteRequest == request
        ) {
            return
        }
        startFollowingChapterRewrites(book, ReadBook.durChapterIndex)
    }

    private fun startFollowingChapterRewrites(book: Book, currentChapterIndex: Int) {
        if (!TranslationConfig.autoRewriteEnabled) return
        val provider = TranslationConstants.PROVIDER_REWRITE
        val targetLanguage = TranslationConstants.TARGET_VIETNAMESE
        val count = TranslationConfig.autoRewriteNextChapters
        val lastChapterIndex = (currentChapterIndex + count)
            .coerceAtMost((ReadBook.chapterSize - 1).coerceAtLeast(currentChapterIndex))
        if (count <= 0 || lastChapterIndex <= currentChapterIndex) {
            stopAutoRewriteQueue()
            return
        }

        stopAutoRewriteQueue(resetProgress = false, clearLastRequest = false)
        lastAutoRewriteRequest = AutoTranslationRequest(
            bookUrl = book.bookUrl,
            currentChapterIndex = currentChapterIndex,
            provider = provider,
            targetLanguage = targetLanguage,
            nextChapterCount = count,
        )
        val generation = ++autoRewriteGeneration
        val total = lastChapterIndex - currentChapterIndex
        updateAutoRewriteQueue(generation) {
            copy(
                autoRewriteQueueRunning = true,
                autoRewriteCompletedChapters = 0,
                autoRewriteTotalChapters = total,
                autoRewriteCurrentChapter = "",
                autoRewriteMessage = null,
            )
        }
        autoRewriteJob = viewModelScope.launch {
            try {
                var completed = 0
                for (index in (currentChapterIndex + 1)..lastChapterIndex) {
                    val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, index) ?: break
                    updateAutoRewriteQueue(generation) {
                        copy(
                            autoRewriteCurrentChapter = chapter.title,
                        )
                    }

                    if (TranslationManager.hasTranslatedCache(
                            book,
                            chapter,
                            provider,
                            targetLanguage,
                        )
                    ) {
                        completed += 1
                        updateAutoRewriteQueue(generation) {
                            copy(autoRewriteCompletedChapters = completed)
                        }
                        continue
                    }

                    if (!ensureOriginalChapterCached(book, chapter)) {
                        completed += 1
                        updateAutoRewriteQueue(generation) {
                            copy(
                                autoRewriteCompletedChapters = completed,
                                autoRewriteMessage = context.getString(
                                    R.string.translation_auto_source_failed,
                                    chapter.title,
                                ),
                            )
                        }
                        continue
                    }

                    val flow = TranslationManager.startRewrite(
                        book = book,
                        chapter = chapter,
                    )
                    if (flow == null) {
                        completed += 1
                        updateAutoRewriteQueue(generation) {
                            copy(autoRewriteCompletedChapters = completed)
                        }
                        continue
                    }
                    autoRewriteTaskKey = flow.value.key
                    val terminalState = withTimeoutOrNull(
                        AUTO_TRANSLATION_CHAPTER_TIMEOUT_MILLIS
                    ) {
                        flow.first { state ->
                            state.status == TranslationChapterStatus.Translated ||
                                state.status == TranslationChapterStatus.Failed ||
                                state.status == TranslationChapterStatus.Cancelled
                        }
                    }
                    if (terminalState == null) {
                        val key = autoRewriteTaskKey
                        if (key != null) {
                            TranslationManager.cancelTranslation(
                                bookUrl = key.bookUrl,
                                chapterIndex = key.chapterIndex,
                                provider = key.provider,
                                targetLanguage = key.targetLanguage,
                            )
                        }
                        autoRewriteTaskKey = null
                        updateAutoRewriteQueue(generation) {
                            copy(
                                autoRewriteMessage = context.getString(
                                    R.string.translation_auto_chapter_timeout,
                                    chapter.title,
                                ),
                            )
                        }
                        break
                    }
                    autoRewriteTaskKey = null
                    val pauseQueue = terminalState.failure?.kind in setOf(
                        AiFailureKind.ROUTE_UNAVAILABLE,
                        AiFailureKind.AUTHENTICATION,
                        AiFailureKind.QUOTA,
                        AiFailureKind.CONFIGURATION,
                    )
                    if (pauseQueue) {
                        updateAutoRewriteQueue(generation) {
                            copy(
                                autoRewriteMessage = terminalState.errorMessage
                                    ?: terminalState.failure?.userMessage,
                            )
                        }
                        break
                    }
                    completed += 1
                    updateAutoRewriteQueue(generation) {
                        copy(
                            autoRewriteCompletedChapters = completed,
                            autoRewriteMessage = terminalState.errorMessage?.let { error ->
                                context.getString(
                                    R.string.translation_auto_chapter_failed,
                                    chapter.title,
                                    error,
                                )
                            } ?: autoRewriteMessage,
                        )
                    }
                }
            } finally {
                autoRewriteTaskKey = null
                updateAutoRewriteQueue(generation) {
                    copy(
                        autoRewriteQueueRunning = false,
                        autoRewriteCurrentChapter = "",
                    )
                }
            }
        }
    }

    private fun stopAutoRewriteQueue(
        resetProgress: Boolean = true,
        message: String? = null,
        clearLastRequest: Boolean = true,
    ) {
        autoRewriteGeneration += 1
        autoRewriteJob?.cancel()
        autoRewriteJob = null
        autoRewriteTaskKey?.let { key ->
            TranslationManager.cancelTranslation(
                bookUrl = key.bookUrl,
                chapterIndex = key.chapterIndex,
                provider = key.provider,
                targetLanguage = key.targetLanguage,
            )
        }
        autoRewriteTaskKey = null
        if (clearLastRequest) {
            lastAutoRewriteRequest = null
        }
        _uiState.update {
            it.copy(
                aiTextRewrite = it.aiTextRewrite.copy(
                    autoRewriteQueueRunning = false,
                    autoRewriteCompletedChapters = if (resetProgress) {
                        0
                    } else {
                        it.aiTextRewrite.autoRewriteCompletedChapters
                    },
                    autoRewriteTotalChapters = if (resetProgress) {
                        0
                    } else {
                        it.aiTextRewrite.autoRewriteTotalChapters
                    },
                    autoRewriteCurrentChapter = "",
                    autoRewriteMessage = message,
                )
            )
        }
    }

    private inline fun updateAutoRewriteQueue(
        generation: Long,
        transform: AiTextRewriteUiState.() -> AiTextRewriteUiState,
    ) {
        if (generation != autoRewriteGeneration) return
        _uiState.update {
            it.copy(aiTextRewrite = transform(it.aiTextRewrite))
        }
    }

    private fun retranslateCurrentChapter() {
        startCurrentChapterTranslation(forceRetranslate = true)
    }

    fun disableSource() {
        execute {
            ReadBook.bookSource?.let {
                it.enabled = false
                appDb.bookSourceDao.update(it)
            }
        }
    }

    private fun openChapterUrl() {
        if (ReadBook.isLocalBook) return
        val book = ReadBook.book ?: return
        val chapter = ReadBook.curTextChapter?.chapter
            ?: appDb.bookChapterDao.getChapter(book.bookUrl, ReadBook.durChapterIndex)
            ?: return
        val url = chapter.getAbsoluteURL()
        if (url.isBlank()) return
        viewModelScope.launch {
            val useBrowser = localPreferencesRepository
                .getPreference(LocalPreferencesKeys.READ_URL_IN_BROWSER, false)
                .first()
            if (useBrowser) {
                context.openUrl(url.substringBefore(",{"))
            } else {
                val bookSource = ReadBook.bookSource
                _effects.tryEmit(
                    ReadBookEffect.OpenWebView(
                        title = chapter.title,
                        url = url,
                        sourceOrigin = bookSource?.bookSourceUrl,
                        sourceName = bookSource?.bookSourceName,
                        sourceType = bookSource?.getSourceType(),
                    )
                )
            }
        }
    }

    private fun toggleReadUrlInBrowser() {
        viewModelScope.launch {
            val current = localPreferencesRepository
                .getPreference(LocalPreferencesKeys.READ_URL_IN_BROWSER, false)
                .first()
            val newValue = !current
            localPreferencesRepository.updatePreference(
                LocalPreferencesKeys.READ_URL_IN_BROWSER, newValue
            )
            context.toastOnUi(
                if (newValue) R.string.open_by_browser else R.string.open_by_webview
            )
        }
    }

    private fun showPayDialog() {
        val book = ReadBook.book ?: return
        if (book.isLocal) return
        val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, ReadBook.durChapterIndex)
        if (chapter == null) {
            context.toastOnUi(R.string.no_chapter)
            return
        }
        _uiState.update { it.copy(activeDialog = ReadBookDialog.ConfirmChapterPay(chapter.title)) }
    }

    private fun openEditChapterTitleDialog(requestedChapterIndex: Int? = null) {
        val curChapter = ReadBook.curTextChapter
        val index = requestedChapterIndex ?: curChapter?.chapter?.index ?: ReadBook.durChapterIndex
        val currentTitle = _uiState.value.chapterName.ifBlank { curChapter?.title.orEmpty() }
        _uiState.update { it.copy(activeDialog = ReadBookDialog.EditChapterTitle(index, currentTitle)) }
    }

    private fun saveUserChapterTitle(chapterIndex: Int, newTitle: String) {
        val trimmedTitle = newTitle.trim()
        if (trimmedTitle.isBlank()) return
        viewModelScope.launch(IO) {
            val book = ReadBook.book ?: return@launch
            val curChapter = ReadBook.curTextChapter
            val rawTitle = if (curChapter?.chapter?.index == chapterIndex) {
                curChapter.chapter.title
            } else {
                appDb.bookChapterDao.getChapter(book.bookUrl, chapterIndex)?.title ?: trimmedTitle
            }
            translateChapterUseCase.saveUserChapterTitle(
                bookUrl = book.bookUrl,
                chapterIndex = chapterIndex,
                originalText = rawTitle,
                userTitle = trimmedTitle,
            )
            dynamicChapterTitle = trimmedTitle
            ReadBook.setDynamicChapterTitle(book.bookUrl, chapterIndex, trimmedTitle)
            _uiState.update { it.copy(chapterName = trimmedTitle) }
            withContext(Main.immediate) {
                ReadBook.clearTextChapter()
                ReadBook.loadContent(resetPageOffset = false)
            }
        }
    }

    private fun confirmPayAction() {
        val book = ReadBook.book ?: return
        if (book.isLocal) return
        execute {
            val source = ReadBook.bookSource ?: throw NoStackTraceException("no book source")
            val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, ReadBook.durChapterIndex)
                ?: throw NoStackTraceException(context.getString(R.string.no_chapter))
            val payAction = source.getContentRule().payAction
            if (payAction.isNullOrBlank()) {
                throw NoStackTraceException("no pay action")
            }
            val analyzeRule = AnalyzeRule(book, source)
            analyzeRule.setCoroutineContext(coroutineContext)
            analyzeRule.setBaseUrl(chapter.url)
            analyzeRule.setChapter(chapter)
            analyzeRule.evalJS(payAction).toString() to chapter
        }.onSuccess(IO) { (result, chapter) ->
            if (result.isAbsUrl()) {
                _effects.tryEmit(
                    ReadBookEffect.OpenWebView(
                        title = context.getString(R.string.chapter_pay),
                        url = result,
                        sourceOrigin = ReadBook.bookSource?.bookSourceUrl,
                        sourceName = ReadBook.bookSource?.bookSourceName,
                        sourceType = ReadBook.bookSource?.getSourceType(),
                    )
                )
            } else if (result.isTrue()) {
                BookHelp.delContent(book, chapter)
                loadChapterList(book)
            }
        }.onError {
            AppLog.put("执行购买操作出错\n${it.localizedMessage}", it, true)
        }
    }

    private fun requestBooksDirPicker(reloadChapterList: Boolean) {
        pendingBooksDirReloadChapterList = reloadChapterList
        _effects.tryEmit(ReadBookEffect.OpenBooksDirPicker)
    }

    private fun onBooksDirSelected(uri: Uri) {
        OtherConfig.defaultBookTreeUri = uri.toString()
        val reloadChapterList = pendingBooksDirReloadChapterList
        pendingBooksDirReloadChapterList = false
        val book = ReadBook.book ?: return
        if (reloadChapterList) {
            doLoadChapterList(book)
        } else {
            execute { initBook(book) }
        }
    }

    private fun exitSearch() {
        _uiState.update {
            it.copy(
                isShowingSearchResult = false,
                searchMenuVisible = false,
                activeDialog = if (ReadBook.lastBookProgress != null) {
                    ReadBookDialog.RestoreLastBookProgress
                } else {
                    it.activeDialog
                }
            )
        }
        _effects.tryEmit(ReadBookEffect.ExitSearch)
    }

    private fun navigateSearchResultByOffset(offset: Int) {
        val state = _uiState.value
        val currentIndex = state.searchResultIndex.coerceSearchResultIndex(
            state.searchResultList.size
        )
        val targetIndex = currentIndex + offset
        val result = state.searchResultList.getOrNull(targetIndex) ?: return
        ReadBook.saveCurrentBookProgress()
        _uiState.update { it.copy(searchResultIndex = targetIndex) }
        navigateToSearchResult(result)
    }

    override fun onCleared() {
        if (BaseReadAloudService.isRun && BaseReadAloudService.pause) {
            ReadAloud.stop(context)
        }
        translationUiJob?.cancel()
        stopAutoTranslationQueue()
        ReadBook.unregister(this)
    }

    fun addToBookshelf(book: Book, toc: List<BookChapter>, success: (() -> Unit)? = null) {
        execute {
            book.removeType(BookType.notShelf)
            if (book.order == 0) {
                book.order = appDb.bookDao.minOrder - 1
            }
            appDb.bookDao.insert(book)
            appDb.bookChapterDao.insert(*toc.toTypedArray())
        }.onSuccess {
            success?.invoke()
        }.onError {
            AppLog.put("添加书籍到书架失败", it)
            context.toastOnUi(R.string.add_book_failed)
        }
    }

    private var lastSwitchDayNightReminderTime: Long = 0L
    private val reminderQueue = ArrayDeque<ReminderUiState>()
    private var hasDismissedDarkReminder = false
    private var hasDismissedLightReminder = false

    fun isDayNightSwitchCoolingDown(): Boolean {
        return System.currentTimeMillis() - lastSwitchDayNightReminderTime < REMINDER_COOLDOWN_MS
    }

    private fun showReminder(reminder: ReminderUiState) {
        if (_uiState.value.activeReminder == null && reminderQueue.isEmpty()) {
            _uiState.update { it.copy(activeReminder = reminder) }
        } else {
            reminderQueue.addLast(reminder)
        }
    }

    private fun isReadBgLight(colorInt: Int): Boolean {
        // io.legado.app.utils.ColorUtils.isColorLight 判断条件是 >= 0.5
        // 实际很多肉眼觉得亮的颜色会被判断为false，例如 0xFFC5B098
        return AndroidColorUtils.calculateLuminance(colorInt) >= LIGHT_LUMINANCE_THRESHOLD
    }

    private fun checkSwitchDayNight(lux: Float) {
        if (!ReadConfig.autoSuggestDayNight || isDayNightSwitchCoolingDown()) return
        val isNight = ReadConfig.isNightTheme
        val styleConfig = _uiState.value.styleConfig
        if (!isNight && lux <= DARK_LUX_THRESHOLD) {
            if (hasDismissedDarkReminder) return
            val bgType = styleConfig.bgType
            val isLightBg = if (bgType == 0) {
                val colorInt = runCatching { styleConfig.bgStr.toColorInt() }.getOrDefault(0xFFEEEEEE.toInt())
                isReadBgLight(colorInt)
            } else {
                val meanColor = ReadBookConfig.bgMeanColor
                if (meanColor != 0) isReadBgLight(meanColor) else true
            }
            if (isLightBg) {
                lastSwitchDayNightReminderTime = System.currentTimeMillis()
                showReminder(
                    ReminderUiState(
                        message = context.getString(R.string.switch_to_dark_mode_tip),
                        actionText = context.getString(R.string.switch_action),
                        actionIntent = ReadBookIntent.ToggleDayNight,
                        type = ReminderType.DayNightReminder(targetIsNight = true),
                    )
                )
            }
        } else if (isNight && lux >= BRIGHT_LUX_THRESHOLD) {
            if (hasDismissedLightReminder) return
            val bgTypeNight = styleConfig.bgTypeNight
            val isDarkBg = if (bgTypeNight == 0) {
                val colorInt = runCatching { styleConfig.bgStrNight.toColorInt() }.getOrDefault(0xFF000000.toInt())
                !isReadBgLight(colorInt)
            } else {
                val meanColor = ReadBookConfig.bgMeanColor
                if (meanColor != 0) !isReadBgLight(meanColor) else true
            }
            if (isDarkBg) {
                lastSwitchDayNightReminderTime = System.currentTimeMillis()
                showReminder(
                    ReminderUiState(
                        message = context.getString(R.string.switch_to_light_mode_tip),
                        actionText = context.getString(R.string.switch_action),
                        actionIntent = ReadBookIntent.ToggleDayNight,
                        type = ReminderType.DayNightReminder(targetIsNight = false),
                    )
                )
            }
        }
    }

    private fun dismissReminder() {
        val currentReminder = _uiState.value.activeReminder
        if (currentReminder != null) {
            when (val type = currentReminder.type) {
                is ReminderType.DayNightReminder -> {
                    if (type.targetIsNight) {
                        hasDismissedDarkReminder = true
                    } else {
                        hasDismissedLightReminder = true
                    }
                }
                else -> {}
            }
        }
        _uiState.update { it.copy(activeReminder = null) }
        if (reminderQueue.isNotEmpty()) {
            viewModelScope.launch {
                //延迟一下，让上一个提醒的动画结束
                delay(500.milliseconds)
                if (_uiState.value.activeReminder == null && reminderQueue.isNotEmpty()) {
                    val next = reminderQueue.removeFirst()
                    _uiState.update { it.copy(activeReminder = next) }
                }
            }
        }
    }
}

internal fun nextProviderTranslationDisplayMode(
    currentMode: ReaderContentMode,
    providerMode: ReaderContentMode,
): ReaderContentMode = if (currentMode == providerMode) {
    ReaderContentMode.RAW
} else {
    providerMode
}

internal fun isProviderTranslationDisplayed(
    currentMode: ReaderContentMode,
    providerMode: ReaderContentMode,
): Boolean = currentMode == providerMode || currentMode == ReaderContentMode.TRANSLATION

private data class AutoTranslationRequest(
    val bookUrl: String,
    val currentChapterIndex: Int,
    val provider: String,
    val targetLanguage: String,
    val nextChapterCount: Int,
)

private const val TITLE_BAR_ICON_PREFS = "title_bar_icons"
private const val TITLE_BAR_ICON_KEY = "icons"
private const val TOOL_BUTTON_PREFS = "tool_button_config"
private const val TOOL_BUTTON_KEY = "tool_buttons"
private const val AI_TEXT_CONTEXT_CHARS = 1000
private const val AI_REWRITE_REFERENCE_SCAN_CHAPTERS = 80
private const val AI_REWRITE_REFERENCE_MAX_EXCERPTS = 6
private const val AI_REWRITE_REFERENCE_EXCERPT_CHARS = 600
private val DEFAULT_ENABLED_BUTTON_IDS = setOf(
    "setting",
    "translate",
    "auto_page",
    "read_aloud",
    "entity_analyzer",
)
private val DEFAULT_AI_TOOL_BUTTON_IDS = setOf(
    "entity_analyzer",
)

private const val DARK_LUX_THRESHOLD = 8f
private const val BRIGHT_LUX_THRESHOLD = 100f
private const val LIGHT_LUMINANCE_THRESHOLD = 0.35
private const val REMINDER_COOLDOWN_MS = 10 * 60 * 1000L

private data class SearchTextPoint(
    val pageIndex: Int,
    val lineIndex: Int,
    val charIndex: Int,
)

private data class PendingAiTextCleanRequest(
    val bookUrl: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val chapterPosition: Int,
    val originalText: String,
    val contextBefore: String,
    val contextAfter: String,
)

private data class PendingAiTextRewriteRequest(
    val bookUrl: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val chapterPosition: Int,
    val originalText: String,
    val sourceContentHash: String,
    val contextBefore: String,
    val contextAfter: String,
    val isWholeChapterMode: Boolean = false,
)

internal fun normalizeVietnameseProsePunctuation(text: String): String {
    if (text.isBlank()) return text
    var result = text.replace("\r\n", "\n").replace("\r", "\n")

    // 1. Space between adjacent closing and opening quotes: à?!""Em -> à?!" "Em
    result = result.replace(Regex("([\"”»])([\"“«])")) { match ->
        "${match.groupValues[1]} ${match.groupValues[2]}"
    }

    // 2. Space before opening quotes: mộng.«Dị -> mộng. «Dị
    result = result.replace(Regex("([.?!,;:]+)([«“])")) { match ->
        "${match.groupValues[1]} ${match.groupValues[2]}"
    }

    // 3. Space after closing quotes: »open -> » open, ”Một -> ” Một
    result = result.replace(Regex("([»”])([\\p{L}\\d«“])")) { match ->
        "${match.groupValues[1]} ${match.groupValues[2]}"
    }

    // 4. Quotes with straight double-quote:
    // a) Ellipsis or colon followed by opening quote: lại...."Vẫn -> lại.... "Vẫn, nói:"Em -> nói: "Em
    result = result.replace(Regex("(\\.{2,}|[,;:])(\")([\\p{L}\\d])")) { match ->
        "${match.groupValues[1]} \"${match.groupValues[3]}"
    }
    // b) Sentence-ending punctuation followed by closing quote and next word: đấy!"Một -> đấy!" Một
    result = result.replace(Regex("([.?!]+)(\")([\\p{L}\\d«“])")) { match ->
        "${match.groupValues[1]}\" ${match.groupValues[3]}"
    }

    // 5. Sentence-ending punctuation followed directly by capital letter or digit (excluding decimals): nặng.Một -> nặng. Một
    result = result.replace(Regex("([.?!]+)([\\p{Lu}\\d])")) { match ->
        val punct = match.groupValues[1]
        val next = match.groupValues[2]
        if (punct == "." && match.range.first > 0 && result[match.range.first - 1].isDigit() && next.first().isDigit()) {
            match.value
        } else {
            "$punct $next"
        }
    }

    // 6. Comma, semicolon, colon followed directly by letter or digit: thế,suy -> thế, suy
    result = result.replace(Regex("([,;:])([\\p{L}\\d])")) { match ->
        "${match.groupValues[1]} ${match.groupValues[2]}"
    }

    return result.lines().joinToString("\n") { line ->
        line.trimEnd()
    }
}

private data class AiRewriteReferenceContext(
    val text: String = "",
    val count: Int = 0,
)

private data class DynamicChapterTitleKey(
    val bookUrl: String,
    val chapterIndex: Int,
    val rawTitle: String,
    val dictionaryRevision: Long,
)

private fun Int.coerceSearchResultIndex(resultSize: Int): Int {
    return if (resultSize <= 0) 0 else coerceIn(0, resultSize - 1)
}

private fun String.isHttpTtsImportUri(): Boolean {
    val uri = runCatching { Uri.parse(this) }.getOrNull() ?: return false
    return uri.scheme in setOf("legado", "yuedu")
            && uri.host == "import"
            && uri.path.equals("/httpTTS", ignoreCase = true)
}
