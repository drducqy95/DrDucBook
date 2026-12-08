package io.legado.app.ui.media.player

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.constant.AppLog
import io.legado.app.constant.FeatureFlags
import io.legado.app.domain.gateway.MediaPlaybackGateway
import io.legado.app.domain.gateway.MediaDownloadGateway
import io.legado.app.domain.model.MediaDownloadRequest
import io.legado.app.domain.model.MediaPlaybackRequest
import io.legado.app.domain.model.MediaPlaybackSnapshot
import io.legado.app.domain.model.ResolvedBookMedia
import io.legado.app.domain.model.ResolvedSubtitleTrack
import io.legado.app.domain.usecase.ResolveBookMediaUseCase
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.MediaPlayerConfig
import io.legado.app.help.config.MediaPlayerConfigSnapshot
import io.legado.app.help.media.subtitle.SttEngineMode
import io.legado.app.help.media.subtitle.SubtitleCue
import io.legado.app.help.media.subtitle.SubtitleDisplayMode
import io.legado.app.help.media.subtitle.VideoHardsubOcrExtractor
import io.legado.app.help.media.subtitle.VideoSpeechToTextGenerator
import io.legado.app.help.media.subtitle.VideoSubtitleParser
import io.legado.app.help.media.subtitle.VideoSubtitleTranslator
import io.legado.app.help.media.subtitle.VideoRealtimeSubtitlePipeliner
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.fromJsonObject
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class MediaPlayerViewModel(
    private val context: Context,
    private val resolveBookMediaUseCase: ResolveBookMediaUseCase,
    private val playbackGateway: MediaPlaybackGateway,
    private val mediaDownloadGateway: MediaDownloadGateway,
    private val subtitleTranslator: VideoSubtitleTranslator,
    private val sttGenerator: VideoSpeechToTextGenerator,
    private val hardsubOcrExtractor: VideoHardsubOcrExtractor,
    private val aiProfileGateway: io.legado.app.domain.gateway.AiProfileGateway,
    private val realtimePipeliner: VideoRealtimeSubtitlePipeliner,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MediaPlayerUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<MediaPlayerEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private var current: ResolvedBookMedia? = null
    private var initializedKey: Pair<String, Int?>? = null
    private var handledEndedKey: Pair<String, Int>? = null
    private var speedBeforeBoost = 1f
    private var resolveJob: Job? = null
    private var sttJob: Job? = null
    private var translateJob: Job? = null
    private var stopExitRequested = false

    init {
        syncConfigToState()
        _uiState.update {
            it.copy(
                selectedSubtitleAiModelId = MediaPlayerConfig.subtitleTranslationAiModelId,
                selectedSubtitleCustomPrompt = MediaPlayerConfig.subtitleTranslationCustomPrompt,
                selectedSubtitlePromptPresetId = MediaPlayerConfig.subtitleTranslationPromptPresetId,
            )
        }
        viewModelScope.launch {
            playbackGateway.playbackState.collect(::updatePlayerSnapshot)
        }
        viewModelScope.launch {
            aiProfileGateway.observeModels().collect { models ->
                val enabledPairs = models.filter { it.enabled }.map { Pair(it.id, it.displayName) }
                val prioritized = enabledPairs.sortedWith(
                    compareByDescending<Pair<String, String>> {
                        val idLower = it.first.lowercase()
                        idLower.contains("transcribe") || idLower.contains("stt")
                    }.thenByDescending {
                        it.first.lowercase().contains("gemini")
                    }
                )
                _uiState.update { state ->
                    val defaultModel = prioritized.firstOrNull { it.first.lowercase().contains("transcribe") }?.first
                        ?: state.selectedSttAiModelId
                        ?: prioritized.firstOrNull()?.first
                    state.copy(
                        availableAiModels = prioritized.toImmutableList(),
                        selectedSttAiModelId = state.selectedSttAiModelId ?: defaultModel,
                    )
                }
            }
        }
    }

    private fun updateConfig(block: () -> Unit) {
        block()
        syncConfigToState()
    }

    private fun syncConfigToState() {
        val config = MediaPlayerConfig.snapshot()
        _uiState.update { it.withConfig(config) }
    }

    private fun MediaPlayerUiState.withConfig(config: MediaPlayerConfigSnapshot): MediaPlayerUiState {
        return copy(
            autoPlay = config.autoPlay,
            autoNext = config.autoNext,
            autoEnterPipOnExit = config.autoEnterPipOnExit,
            resumePosition = config.resumePosition,
            seekForwardSeconds = config.seekForwardSeconds,
            seekBackwardSeconds = config.seekBackwardSeconds,
            keepScreenOn = config.keepScreenOn,
            brightnessAuto = config.brightnessAuto,
            muted = config.muted,
            volume = config.defaultVolume,
            showSubtitles = config.showSubtitles,
            subtitleTextColor = config.subtitleTextColor,
            subtitleBackgroundColor = config.subtitleBackgroundColor,
            subtitleBackgroundOpacity = config.subtitleBackgroundOpacity,
            subtitleFontScale = config.subtitleFontScale,
            subtitleBottomPaddingDp = config.subtitleBottomPaddingDp,
            subtitleFontWeight = config.subtitleFontWeight,
            autoRealtimeSubtitles = config.autoRealtimeSubtitles,
        )
    }

    private fun applyConfiguredVolume() {
        val state = _uiState.value
        _effects.tryEmit(MediaPlayerEffect.SetVolume(if (state.muted) 0f else state.volume))
    }

    fun onIntent(intent: MediaPlayerIntent) {
        when (intent) {
            is MediaPlayerIntent.Initialize -> initialize(intent.bookUrl, intent.chapterIndex)
            MediaPlayerIntent.Retry -> reload()
            MediaPlayerIntent.Back -> handleBack()
            MediaPlayerIntent.PictureInPictureEntered -> Unit
            MediaPlayerIntent.PictureInPictureRequestFailed -> stopAndExit()
            MediaPlayerIntent.PictureInPictureClosed -> stopAndExit()
            MediaPlayerIntent.TogglePlayback -> togglePlayback()
            MediaPlayerIntent.Previous -> loadAdjacent(previous = true)
            MediaPlayerIntent.Next -> loadAdjacent(previous = false)
            MediaPlayerIntent.PlaybackEnded -> {
                if (MediaPlayerConfig.autoNext) {
                    loadAdjacent(previous = false, playWhenReady = MediaPlayerConfig.autoPlay)
                }
            }
            MediaPlayerIntent.EnterPictureInPicture ->
                _effects.tryEmit(MediaPlayerEffect.EnterPictureInPicture)
            MediaPlayerIntent.DownloadCurrent -> downloadCurrent()
            MediaPlayerIntent.OpenDownloads -> {
                if (FeatureFlags.mediaDownload) {
                    _effects.tryEmit(MediaPlayerEffect.OpenDownloads)
                } else {
                    featureDisabled()
                }
            }
            is MediaPlayerIntent.SelectVariant -> selectVariant(intent.id)
            is MediaPlayerIntent.SeekTo -> seekTo(intent.positionMs)
            is MediaPlayerIntent.SeekBy -> seekTo(_uiState.value.positionMs + intent.deltaMs)
            is MediaPlayerIntent.SetPlaybackSpeed -> setPlaybackSpeed(intent.speed)
            is MediaPlayerIntent.SelectSubtitle -> selectSubtitle(intent.id)
            is MediaPlayerIntent.SelectAudioTrack -> selectAudioTrack(intent.id)
            MediaPlayerIntent.ShowChapters -> _uiState.update { it.copy(showChapterSheet = true) }
            MediaPlayerIntent.HideChapters -> _uiState.update { it.copy(showChapterSheet = false) }
            MediaPlayerIntent.ShowSettings -> _uiState.update { it.copy(showSettingsSheet = true) }
            MediaPlayerIntent.HideSettings -> _uiState.update { it.copy(showSettingsSheet = false) }
            is MediaPlayerIntent.SelectChapter -> {
                _uiState.update { it.copy(showChapterSheet = false) }
                load(_uiState.value.bookUrl, intent.index, playWhenReady = MediaPlayerConfig.autoPlay)
            }
            MediaPlayerIntent.ToggleControlsLock -> _uiState.update {
                it.copy(controlsLocked = !it.controlsLocked)
            }
            MediaPlayerIntent.ToggleFullscreen -> toggleFullscreen()
            is MediaPlayerIntent.SetAutoPlay -> updateConfig {
                MediaPlayerConfig.autoPlay = intent.enabled
            }
            is MediaPlayerIntent.SetAutoNext -> updateConfig {
                MediaPlayerConfig.autoNext = intent.enabled
            }
            is MediaPlayerIntent.SetAutoEnterPipOnExit -> updateConfig {
                MediaPlayerConfig.autoEnterPipOnExit = intent.enabled
            }
            is MediaPlayerIntent.SetAutoRealtimeSubtitles -> {
                updateConfig {
                    MediaPlayerConfig.autoRealtimeSubtitles = intent.enabled
                }
                if (intent.enabled) {
                    startRealtimeSubtitlePipeline()
                } else {
                    stopRealtimeSubtitlePipeline()
                }
            }
            is MediaPlayerIntent.SetResumePosition -> updateConfig {
                MediaPlayerConfig.resumePosition = intent.enabled
            }
            is MediaPlayerIntent.SetSeekForwardSeconds -> updateConfig {
                MediaPlayerConfig.seekForwardSeconds =
                    MediaPlayerConfig.normalizeSeekSeconds(intent.seconds)
            }
            is MediaPlayerIntent.SetSeekBackwardSeconds -> updateConfig {
                MediaPlayerConfig.seekBackwardSeconds =
                    MediaPlayerConfig.normalizeSeekSeconds(intent.seconds)
            }
            is MediaPlayerIntent.SetKeepScreenOn -> updateConfig {
                MediaPlayerConfig.keepScreenOn = intent.enabled
            }
            is MediaPlayerIntent.SetBrightnessAuto -> {
                updateConfig {
                    MediaPlayerConfig.brightnessAuto = intent.enabled
                }
                if (intent.enabled) {
                    _effects.tryEmit(MediaPlayerEffect.SetBrightnessAuto)
                } else {
                    _effects.tryEmit(MediaPlayerEffect.SetBrightness(_uiState.value.brightness))
                }
            }
            is MediaPlayerIntent.SetMuted -> {
                updateConfig { MediaPlayerConfig.muted = intent.muted }
                applyConfiguredVolume()
            }
            is MediaPlayerIntent.SetDefaultVolume -> {
                updateConfig {
                    MediaPlayerConfig.defaultVolume = intent.volume.coerceIn(0f, 1f)
                    MediaPlayerConfig.muted = false
                }
                applyConfiguredVolume()
            }
            is MediaPlayerIntent.SetShowSubtitles -> updateConfig {
                MediaPlayerConfig.showSubtitles = intent.enabled
            }
            is MediaPlayerIntent.SetSubtitleTextColor -> updateConfig {
                MediaPlayerConfig.subtitleTextColor = intent.color
            }
            is MediaPlayerIntent.SetSubtitleBackgroundColor -> updateConfig {
                MediaPlayerConfig.subtitleBackgroundColor = intent.color
            }
            is MediaPlayerIntent.SetSubtitleBackgroundOpacity -> updateConfig {
                MediaPlayerConfig.subtitleBackgroundOpacity = intent.opacity.coerceIn(0f, 1f)
            }
            is MediaPlayerIntent.SetSubtitleFontScale -> updateConfig {
                MediaPlayerConfig.subtitleFontScale = intent.scale.coerceIn(0.7f, 1.6f)
            }
            is MediaPlayerIntent.SetSubtitleBottomPadding -> updateConfig {
                MediaPlayerConfig.subtitleBottomPaddingDp = intent.paddingDp.coerceIn(0, 120)
            }
            is MediaPlayerIntent.SetSubtitleFontWeight -> updateConfig {
                MediaPlayerConfig.subtitleFontWeight = intent.weight
            }
            is MediaPlayerIntent.AdjustBrightness -> adjustBrightness(intent.delta)
            is MediaPlayerIntent.AdjustVolume -> adjustVolume(intent.delta)
            MediaPlayerIntent.BeginSpeedBoost -> beginSpeedBoost()
            MediaPlayerIntent.EndSpeedBoost -> endSpeedBoost()
            MediaPlayerIntent.ClearGestureIndicator -> _uiState.update {
                it.copy(gestureIndicator = null)
            }
            is MediaPlayerIntent.PlayerSnapshot -> updatePlayerSnapshot(intent)
            is MediaPlayerIntent.PlayerFailed -> {
                _uiState.update {
                    it.copy(
                        errorMessage = intent.message,
                        isBuffering = false,
                        isPlaying = false,
                    )
                }
            }
            is MediaPlayerIntent.LoadCustomSubtitle -> loadCustomSubtitle(intent.uri)
            is MediaPlayerIntent.ShowSttOptionsSheet -> {
                AppLog.put("MediaPlayerViewModel: ShowSttOptionsSheet ${intent.show}")
                _uiState.update { it.copy(showSttOptionsSheet = intent.show) }
            }
            is MediaPlayerIntent.SelectSttEngine -> _uiState.update { it.copy(selectedSttEngine = intent.engine) }
            is MediaPlayerIntent.SelectSttLanguage -> _uiState.update { it.copy(selectedSttLanguage = intent.langCode) }
            is MediaPlayerIntent.SelectSttAiModel -> _uiState.update { it.copy(selectedSttAiModelId = intent.modelId) }
            is MediaPlayerIntent.StartSttGeneration -> startSttGeneration(intent.autoTranslate)
            MediaPlayerIntent.CancelSttGeneration -> cancelSttGeneration()
            is MediaPlayerIntent.ShowSubtitleTranslationSheet -> _uiState.update { it.copy(showSubtitleTranslationSheet = intent.show) }
            is MediaPlayerIntent.SelectSubtitleTargetLanguage -> _uiState.update { it.copy(selectedSubtitleTargetLanguage = intent.targetLang) }
            is MediaPlayerIntent.SelectSubtitleTranslationProvider -> _uiState.update { it.copy(selectedSubtitleProvider = intent.provider) }
            is MediaPlayerIntent.SelectSubtitleAiModel -> {
                MediaPlayerConfig.subtitleTranslationAiModelId = intent.modelId
                _uiState.update { it.copy(selectedSubtitleAiModelId = intent.modelId) }
            }
            is MediaPlayerIntent.SetSubtitleCustomPrompt -> {
                MediaPlayerConfig.subtitleTranslationCustomPrompt = intent.prompt
                _uiState.update { it.copy(selectedSubtitleCustomPrompt = intent.prompt) }
            }
            is MediaPlayerIntent.SelectSubtitlePromptPreset -> {
                MediaPlayerConfig.subtitleTranslationPromptPresetId = intent.presetId
                _uiState.update { it.copy(selectedSubtitlePromptPresetId = intent.presetId) }
            }
            is MediaPlayerIntent.TranslateCurrentSubtitleWithOptions -> translateCurrentSubtitle(
                targetLanguage = intent.targetLanguage,
                provider = intent.provider,
                aiModelId = intent.aiModelId ?: _uiState.value.selectedSubtitleAiModelId,
                customPrompt = intent.customPrompt ?: _uiState.value.selectedSubtitleCustomPrompt,
            )
            MediaPlayerIntent.TranslateCurrentSubtitle -> translateCurrentSubtitle()
            is MediaPlayerIntent.SetSubtitleDisplayMode -> setSubtitleDisplayMode(intent.mode)
            is MediaPlayerIntent.AdjustSubtitleSyncOffset -> adjustSubtitleSyncOffset(intent.deltaMs)
            MediaPlayerIntent.ResetSubtitleSyncOffset -> resetSubtitleSyncOffset()
            MediaPlayerIntent.RequestPickSubtitleFile -> _effects.tryEmit(MediaPlayerEffect.PickSubtitleFile)
            MediaPlayerIntent.ForceRestartRealtimeSubtitles -> forceRestartRealtimeSubtitles()
        }
    }

    private fun initialize(bookUrl: String, chapterIndex: Int?) {
        val key = bookUrl to chapterIndex
        if (initializedKey == key) return
        initializedKey = key
        stopExitRequested = false
        load(bookUrl, chapterIndex, playWhenReady = MediaPlayerConfig.autoPlay)
    }

    private fun handleBack() {
        val state = _uiState.value
        if (state.isVideo && state.isPlaying && state.autoEnterPipOnExit) {
            _effects.tryEmit(MediaPlayerEffect.EnterPictureInPicture)
        } else {
            stopAndExit()
        }
    }

    private fun stopAndExit() {
        if (stopExitRequested) return
        stopExitRequested = true
        viewModelScope.launch {
            runCatching { playbackGateway.stop() }
                .onFailure { error ->
                    _effects.tryEmit(
                        MediaPlayerEffect.ShowMessage(
                            error.localizedMessage.orEmpty().ifBlank { "Không thể dừng trình phát" }
                        )
                    )
                }
            _effects.tryEmit(MediaPlayerEffect.ExitAfterStop)
        }
    }

    private fun reload() {
        val state = _uiState.value
        if (state.bookUrl.isBlank()) return
        load(state.bookUrl, current?.chapterIndex, playWhenReady = state.isPlaying)
    }

    private fun load(
        bookUrl: String,
        chapterIndex: Int?,
        playWhenReady: Boolean,
    ) {
        realtimePipeliner.stop()
        resolveJob?.cancel()
        if (sttJob?.isActive == true) {
            sttJob?.cancel()
            sttJob = null
        }
        resolveJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    bookUrl = bookUrl,
                    isLoading = true,
                    errorMessage = null,
                    isBuffering = false,
                    positionMs = 0L,
                    durationMs = 0L,
                    activeSubtitleCues = persistentListOf(),
                    customSubtitleLabel = null,
                    subtitleSyncOffsetMs = 0L,
                    isGeneratingStt = false,
                    isTranslatingSubtitles = false,
                    isRealtimePipelining = false,
                )
            }
            try {
                val resolved = resolveBookMediaUseCase.execute(bookUrl, chapterIndex).getOrThrow()
                current = resolved
                val selected = preferredVariant(resolved)
                _uiState.update {
                    it.copy(
                        bookUrl = resolved.bookUrl,
                        bookTitle = resolved.bookTitle,
                        episodeTitle = resolved.media.title,
                        coverUrl = resolved.coverUrl,
                        isVideo = resolved.isVideo,
                        isLoading = false,
                        variants = resolved.media.variants.map { variant ->
                            MediaVariantUi(
                                id = variant.id,
                                title = variant.title,
                                contentKind = variant.contentKind,
                                protocol = variant.protocol,
                                mimeType = variant.mimeType,
                                downloadSupported = variant.downloadSupported,
                                externalPlayerRequired = variant.externalPlayerRequired,
                            )
                        }.toImmutableList(),
                        selectedVariantId = selected.id,
                        chapterIndex = resolved.chapterIndex,
                        chapterCount = resolved.chapterCount,
                        hasPrevious = resolved.previousChapterIndex != null,
                        hasNext = resolved.nextChapterIndex != null,
                        chapters = resolved.chapters.map { chapter ->
                            MediaChapterUi(chapter.index, chapter.title, chapter.isOffline)
                        }.toImmutableList(),
                        subtitleTracks = resolved.media.subtitles.map { track ->
                            MediaTrackUi(track.id, track.label, track.language)
                        }.toImmutableList(),
                        audioTracks = resolved.media.audioTracks.map { track ->
                            MediaTrackUi(track.id, track.label, track.language)
                        }.toImmutableList(),
                        errorMessage = null,
                    )
                }
                val cachedSubtitles = loadCachedEpisodeSubtitles(
                    bookUrl = resolved.bookUrl,
                    chapterIndex = resolved.chapterIndex,
                    episodeTitle = resolved.media.title,
                    videoUri = selected.uri
                )
                if (!cachedSubtitles.isNullOrEmpty() && cachedSubtitles.size >= 3) {
                    _uiState.update {
                        it.copy(
                            activeSubtitleCues = cachedSubtitles.toImmutableList(),
                            customSubtitleLabel = "Phụ đề đã lưu",
                            selectedSubtitleId = CUSTOM_SUBTITLE_TRACK_ID,
                        )
                    }
                    refreshPlayerSubtitles()
                }
                if (resolved.isVideo && _uiState.value.autoRealtimeSubtitles) {
                    startRealtimeSubtitlePipeline()
                }
                if (!selected.externalPlayerRequired) {
                    playbackGateway.prepare(
                        resolved.toPlaybackRequest(
                            variant = selected,
                            playWhenReady = playWhenReady,
                        )
                    )
                    applyConfiguredVolume()
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = error.localizedMessage.orEmpty(),
                    )
                }
            }
        }
    }

    override fun onCleared() {
        detachVideoFrameProvider()
        realtimePipeliner.stop()
        resolveJob?.cancel()
        sttJob?.cancel()
        translateJob?.cancel()
        super.onCleared()
    }

    fun attachVideoFrameProvider(
        frameProvider: (suspend () -> android.graphics.Bitmap?)?,
        positionProvider: (suspend () -> Long)? = null,
        isPlayingProvider: (suspend () -> Boolean)? = null,
    ) {
        realtimePipeliner.attachLiveFrameProvider(frameProvider, positionProvider, isPlayingProvider)
        val resolved = current
        if (frameProvider != null && resolved != null && resolved.isVideo && _uiState.value.autoRealtimeSubtitles && !_uiState.value.isRealtimePipelining) {
            startRealtimeSubtitlePipeline()
        }
    }

    fun detachVideoFrameProvider() {
        realtimePipeliner.attachLiveFrameProvider(null, null, null)
    }

    private fun loadCustomSubtitle(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: throw IllegalStateException("Không thể đọc tệp phụ đề")
                val cues = VideoSubtitleParser.parse(content)
                if (cues.isEmpty()) {
                    _effects.tryEmit(MediaPlayerEffect.ShowMessage("Không tìm thấy dòng phụ đề hợp lệ"))
                    return@launch
                }
                val fileName = getFileName(uri) ?: "Phụ đề ngoài"
                val cached = subtitleTranslator.getCachedTranslation(cues, "vi")
                val activeCues = cached ?: cues

                _uiState.update {
                    it.copy(
                        activeSubtitleCues = activeCues.toImmutableList(),
                        customSubtitleLabel = fileName,
                        selectedSubtitleId = CUSTOM_SUBTITLE_TRACK_ID,
                        subtitleSyncOffsetMs = 0L,
                    )
                }
                refreshPlayerSubtitles()
                _effects.tryEmit(MediaPlayerEffect.ShowMessage("Đã nạp phụ đề: $fileName (${cues.size} câu)"))
            } catch (e: Exception) {
                _effects.tryEmit(MediaPlayerEffect.ShowMessage("Lỗi đọc phụ đề: ${e.message}"))
            }
        }
    }

    private fun startSttGeneration(autoTranslate: Boolean) {
        if (_uiState.value.isGeneratingStt) {
            AppLog.put("MediaPlayerViewModel: Bỏ qua startSttGeneration vì tác vụ STT/OCR đang chạy")
            return
        }
        val resolved = current ?: return
        val targetBookUrl = resolved.bookUrl
        val targetChapterIndex = resolved.chapterIndex ?: _uiState.value.chapterIndex
        val variant = resolved.media.variants.firstOrNull { it.id == _uiState.value.selectedVariantId }
            ?: preferredVariant(resolved)
        val videoUri = Uri.parse(variant.uri)

        val requestHeaders = variant.headers.toMutableMap()
        if (variant.referer.isNotBlank() && !requestHeaders.keys.any { it.equals("Referer", ignoreCase = true) }) {
            requestHeaders["Referer"] = variant.referer
        }
        if (!requestHeaders.keys.any { it.equals("User-Agent", ignoreCase = true) }) {
            requestHeaders["User-Agent"] = AppConfig.userAgent
        }

        val isOcr = _uiState.value.selectedSttEngine == SttEngineMode.VIDEO_OCR
        _uiState.update {
            it.copy(
                showSttOptionsSheet = false,
                isGeneratingStt = true,
                sttStatusMessage = if (isOcr) "Đang chuẩn bị bóc tách phụ đề..." else "Đang trích xuất âm thanh...",
            )
        }

        sttJob?.cancel()
        sttJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val engine = _uiState.value.selectedSttEngine
                val lang = _uiState.value.selectedSttLanguage
                val cues = if (engine == SttEngineMode.VIDEO_OCR) {
                    hardsubOcrExtractor.extractCues(
                        videoUri = videoUri,
                        languageCode = if (lang == "auto") "zh" else lang,
                        headers = requestHeaders,
                        bookUrl = targetBookUrl,
                        chapterIndex = targetChapterIndex,
                        onProgress = { msg, _ ->
                            _uiState.update { it.copy(sttStatusMessage = msg) }
                        }
                    )
                } else {
                    sttGenerator.generate(
                        videoUri = videoUri,
                        engine = engine,
                        sourceLanguage = lang,
                        headers = requestHeaders,
                        selectedAiModelId = _uiState.value.selectedSttAiModelId,
                        onStatusUpdate = { msg, _ ->
                            _uiState.update { it.copy(sttStatusMessage = msg) }
                        }
                    )
                }

                var effectiveCues = cues
                var effectiveEngine = engine

                if (effectiveCues.isEmpty() && engine == SttEngineMode.VIDEO_OCR) {
                    AppLog.put("MediaPlayerViewModel: Video OCR không tìm thấy phụ đề in sẵn, tự động fallback sang STT Audio")
                    _uiState.update { it.copy(sttStatusMessage = "Không thấy phụ đề cứng, đang chuyển sang nhận dạng âm thanh...") }
                    effectiveEngine = SttEngineMode.AUTO
                    effectiveCues = runCatching {
                        sttGenerator.generate(
                            videoUri = videoUri,
                            engine = SttEngineMode.AUTO,
                            sourceLanguage = lang,
                            headers = requestHeaders,
                            selectedAiModelId = _uiState.value.selectedSttAiModelId,
                            onStatusUpdate = { msg, _ ->
                                _uiState.update { it.copy(sttStatusMessage = msg) }
                            }
                        )
                    }.getOrDefault(emptyList())
                }

                if (effectiveCues.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isGeneratingStt = false,
                            sttStatusMessage = null,
                        )
                    }
                    _effects.tryEmit(MediaPlayerEffect.ShowMessage("Không nhận dạng được phụ đề nào từ video"))
                    return@launch
                }

                var finalCues = effectiveCues
                if (autoTranslate) {
                    _uiState.update {
                        it.copy(
                            sttStatusMessage = "Đang dịch phụ đề sang tiếng Việt: 0%",
                            isTranslatingSubtitles = true,
                            subtitleTranslationProgress = 0f,
                        )
                    }
                    finalCues = subtitleTranslator.translate(
                        cues = effectiveCues,
                        sourceLanguage = if (lang == "auto") "zh" else lang,
                        targetLanguage = "vi",
                        onProgress = { prog ->
                            val pct = (prog * 100).toInt()
                            _uiState.update {
                                it.copy(
                                    sttStatusMessage = "Đang dịch phụ đề sang tiếng Việt: $pct%",
                                    subtitleTranslationProgress = prog
                                )
                            }
                        }
                    )
                }

                val label = if (effectiveEngine == SttEngineMode.VIDEO_OCR) "OCR (Tiếng Trung)" else "STT (${effectiveEngine.label})"
                saveEpisodeSubtitles(targetBookUrl, targetChapterIndex, resolved.media.title, variant.uri, finalCues)

                if (_uiState.value.bookUrl == targetBookUrl && _uiState.value.chapterIndex == targetChapterIndex) {
                    _uiState.update {
                        it.copy(
                            isGeneratingStt = false,
                            sttStatusMessage = null,
                            isTranslatingSubtitles = false,
                            activeSubtitleCues = finalCues.toImmutableList(),
                            customSubtitleLabel = label,
                            selectedSubtitleId = CUSTOM_SUBTITLE_TRACK_ID,
                            subtitleSyncOffsetMs = 0L,
                        )
                    }
                    refreshPlayerSubtitles()
                } else {
                    _uiState.update {
                        it.copy(
                            isGeneratingStt = false,
                            sttStatusMessage = null,
                            isTranslatingSubtitles = false,
                        )
                    }
                }
                val successMessage = if (effectiveEngine == SttEngineMode.VIDEO_OCR) {
                    "Đã bóc tách xong ${finalCues.size} câu phụ đề OCR"
                } else {
                    "Đã tạo xong phụ đề STT (${finalCues.size} câu)"
                }
                _effects.tryEmit(MediaPlayerEffect.ShowMessage(successMessage))
            } catch (e: CancellationException) {
                _uiState.update {
                    it.copy(
                        isGeneratingStt = false,
                        sttStatusMessage = null,
                        isTranslatingSubtitles = false,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGeneratingStt = false,
                        sttStatusMessage = null,
                        isTranslatingSubtitles = false,
                    )
                }
                _effects.tryEmit(MediaPlayerEffect.ShowMessage("Lỗi tạo phụ đề STT: ${e.message}"))
            }
        }
    }

    private fun cancelSttGeneration() {
        sttJob?.cancel()
        sttJob = null
        _uiState.update {
            it.copy(
                isGeneratingStt = false,
                sttStatusMessage = null,
                isTranslatingSubtitles = false,
            )
        }
    }

    private fun translateCurrentSubtitle(
        targetLanguage: String = _uiState.value.selectedSubtitleTargetLanguage,
        provider: String = _uiState.value.selectedSubtitleProvider,
        aiModelId: String? = _uiState.value.selectedSubtitleAiModelId,
        customPrompt: String? = _uiState.value.selectedSubtitleCustomPrompt,
    ) {
        val cues = _uiState.value.activeSubtitleCues
        if (cues.isEmpty()) {
            _effects.tryEmit(MediaPlayerEffect.ShowMessage("Chưa có phụ đề nào để dịch"))
            return
        }
        translateJob?.cancel()
        translateJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isTranslatingSubtitles = true,
                    subtitleTranslationProgress = 0f,
                    showSubtitleTranslationSheet = false,
                )
            }
            try {
                val translated = subtitleTranslator.translate(
                    cues = cues,
                    targetLanguage = targetLanguage,
                    provider = provider,
                    aiModelId = aiModelId,
                    customPrompt = customPrompt,
                    onProgress = { prog ->
                        _uiState.update { it.copy(subtitleTranslationProgress = prog) }
                    }
                )
                _uiState.update {
                    it.copy(
                        isTranslatingSubtitles = false,
                        activeSubtitleCues = translated.toImmutableList(),
                    )
                }
                refreshPlayerSubtitles()
                _effects.tryEmit(MediaPlayerEffect.ShowMessage("Đã dịch xong ${translated.size} câu phụ đề"))
            } catch (e: Exception) {
                _uiState.update { it.copy(isTranslatingSubtitles = false) }
                _effects.tryEmit(MediaPlayerEffect.ShowMessage("Lỗi dịch phụ đề: ${e.message}"))
            }
        }
    }

    private fun setSubtitleDisplayMode(mode: SubtitleDisplayMode) {
        _uiState.update { it.copy(subtitleDisplayMode = mode) }
        if (_uiState.value.activeSubtitleCues.isNotEmpty()) {
            refreshPlayerSubtitles()
        }
    }

    private fun adjustSubtitleSyncOffset(deltaMs: Long) {
        val newOffset = (_uiState.value.subtitleSyncOffsetMs + deltaMs).coerceIn(-60_000L, 60_000L)
        _uiState.update { it.copy(subtitleSyncOffsetMs = newOffset) }
        if (_uiState.value.activeSubtitleCues.isNotEmpty()) {
            refreshPlayerSubtitles()
        }
    }

    private fun resetSubtitleSyncOffset() {
        _uiState.update { it.copy(subtitleSyncOffsetMs = 0L) }
        if (_uiState.value.activeSubtitleCues.isNotEmpty()) {
            refreshPlayerSubtitles()
        }
    }

    private fun createActiveCustomSubtitleTrack(): ResolvedSubtitleTrack? {
        val state = _uiState.value
        if (state.activeSubtitleCues.isEmpty()) return null
        return try {
            val vttContent = VideoSubtitleParser.toWebVttString(
                cues = state.activeSubtitleCues,
                mode = state.subtitleDisplayMode,
                offsetMs = state.subtitleSyncOffsetMs,
            )
            val subtitleDir = File(context.cacheDir, "subtitles").apply { mkdirs() }
            val vttFile = File(subtitleDir, "active_sub.vtt")
            vttFile.writeText(vttContent, Charsets.UTF_8)
            ResolvedSubtitleTrack(
                id = CUSTOM_SUBTITLE_TRACK_ID,
                label = state.customSubtitleLabel ?: "Phụ đề tùy chỉnh",
                language = "vi",
                uri = vttFile.toURI().toString(),
                mimeType = "text/vtt",
                headers = emptyMap(),
                isDefault = true,
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun refreshPlayerSubtitles() {
        val resolved = current ?: return
        val customTrack = createActiveCustomSubtitleTrack()

        val allSubtitles = mutableListOf<ResolvedSubtitleTrack>()
        customTrack?.let { allSubtitles.add(it) }
        allSubtitles.addAll(resolved.media.subtitles)

        _uiState.update {
            it.copy(
                subtitleTracks = allSubtitles.map { track ->
                    MediaTrackUi(track.id, track.label, track.language)
                }.toImmutableList(),
                selectedSubtitleId = customTrack?.id ?: it.selectedSubtitleId,
                showSubtitles = true,
            )
        }
        MediaPlayerConfig.showSubtitles = true
    }

    private fun getFileName(uri: Uri): String? {
        var name: String? = null
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index != -1) {
                            name = cursor.getString(index)
                        }
                    }
                }
            }
        }
        if (name == null) {
            name = uri.path?.let { File(it).name }
        }
        return name
    }

    companion object {
        const val CUSTOM_SUBTITLE_TRACK_ID = "custom_sub"
    }

    private fun preferredVariant(resolved: ResolvedBookMedia): io.legado.app.domain.model.ResolvedMediaVariant {
        return resolved.media.variants.firstOrNull { !it.externalPlayerRequired }
            ?: resolved.media.variants.first()
    }

    private fun togglePlayback() {
        val resolved = current ?: return
        val selected = resolved.media.variants
            .firstOrNull { it.id == _uiState.value.selectedVariantId }
            ?: return
        if (selected.externalPlayerRequired) {
            _effects.tryEmit(
                MediaPlayerEffect.ShowMessage(
                    "Nguồn này cần trình phát ngoài; DrDucBook không tự mở trình duyệt."
                )
            )
        } else {
            viewModelScope.launch {
                if (_uiState.value.isPlaying) {
                    playbackGateway.pause()
                } else {
                    val resolved = current
                    val duration = _uiState.value.durationMs
                    val pos = _uiState.value.positionMs
                    val isAtEnd = duration > 0L && pos >= duration - 500L
                    if (resolved != null && (duration <= 0L || _uiState.value.selectedVariantId != selected.id)) {
                        playbackGateway.prepare(
                            resolved.toPlaybackRequest(
                                variant = selected,
                                playWhenReady = true,
                                startPositionMs = if (isAtEnd) 0L else pos,
                            )
                        )
                    } else {
                        if (isAtEnd) {
                            playbackGateway.seekTo(0L)
                        }
                        playbackGateway.play()
                    }
                }
            }
        }
    }

    private fun selectVariant(id: String) {
        val resolved = current ?: return
        val variant = resolved.media.variants.firstOrNull { it.id == id } ?: return
        val shouldResume = _uiState.value.isPlaying
        val currentPosition = _uiState.value.positionMs
        _uiState.update {
            it.copy(
                selectedVariantId = id,
                isBuffering = !variant.externalPlayerRequired,
                errorMessage = null,
            )
        }
        if (variant.externalPlayerRequired) return
        viewModelScope.launch {
            playbackGateway.prepare(
                resolved.toPlaybackRequest(
                    variant = variant,
                    playWhenReady = shouldResume,
                    startPositionMs = currentPosition,
                )
            )
        }
    }

    private fun loadAdjacent(previous: Boolean, playWhenReady: Boolean = true) {
        val resolved = current ?: return
        val target = if (previous) {
            resolved.previousChapterIndex
        } else {
            resolved.nextChapterIndex
        } ?: return
        load(
            bookUrl = resolved.bookUrl,
            chapterIndex = target,
            playWhenReady = playWhenReady,
        )
    }

    private fun seekTo(positionMs: Long) {
        val bounded = positionMs.coerceIn(0L, _uiState.value.durationMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = bounded) }
        viewModelScope.launch { playbackGateway.seekTo(bounded) }
        if (_uiState.value.isRealtimePipelining) {
            realtimePipeliner.onSeek(
                newPositionMs = bounded,
                scope = viewModelScope,
                targetLanguage = _uiState.value.selectedSubtitleTargetLanguage,
                onCueEmitted = { newCue ->
                    handleRealtimeCueEmitted(newCue)
                }
            )
        }
    }

    private fun startRealtimeSubtitlePipeline() {
        val resolved = current ?: return
        if (!resolved.isVideo) return
        val selected = preferredVariant(resolved)
        val uri = Uri.parse(selected.uri)
        val requestHeaders = selected.headers.toMutableMap()
        if (selected.referer.isNotBlank()) {
            requestHeaders["Referer"] = selected.referer
        }

        _uiState.update { it.copy(isRealtimePipelining = true) }

        viewModelScope.launch {
            realtimePipeliner.start(
                scope = viewModelScope,
                videoUri = uri,
                headers = requestHeaders,
                bookUrl = resolved.bookUrl,
                chapterIndex = resolved.chapterIndex,
                knownDurationMs = _uiState.value.durationMs,
                targetLanguage = _uiState.value.selectedSubtitleTargetLanguage,
                onCueEmitted = { newCue ->
                    handleRealtimeCueEmitted(newCue)
                },
                onStatusUpdate = { status ->
                    _uiState.update { it.copy(sttStatusMessage = status) }
                }
            )
        }
    }

    private fun handleRealtimeCueEmitted(newCue: SubtitleCue) {
        _uiState.update { state ->
            val currentCues = state.activeSubtitleCues.toMutableList()
            val existingIndex = currentCues.indexOfFirst {
                it.startTimeMs == newCue.startTimeMs && it.originalText == newCue.originalText
            }
            if (existingIndex >= 0) {
                currentCues[existingIndex] = newCue
            } else {
                currentCues.add(newCue)
                currentCues.sortBy { it.startTimeMs }
            }
            state.copy(
                activeSubtitleCues = currentCues.toImmutableList(),
                showSubtitles = true,
                isRealtimePipelining = true,
                selectedSubtitleId = CUSTOM_SUBTITLE_TRACK_ID,
                customSubtitleLabel = "Phụ đề AI Realtime ⚡",
            )
        }
        refreshPlayerSubtitles()
        current?.let { resolved ->
            val selected = preferredVariant(resolved)
            saveEpisodeSubtitles(
                bookUrl = resolved.bookUrl,
                chapterIndex = resolved.chapterIndex,
                episodeTitle = resolved.media.title,
                videoUri = selected.uri,
                cues = _uiState.value.activeSubtitleCues
            )
        }
    }

    private fun stopRealtimeSubtitlePipeline() {
        realtimePipeliner.stop()
        _uiState.update { it.copy(isRealtimePipelining = false) }
    }

    private fun forceRestartRealtimeSubtitles() {
        val resolved = current ?: return
        val selected = preferredVariant(resolved)
        realtimePipeliner.stop()
        val cacheFile = getEpisodeSubtitleCacheFile(
            bookUrl = resolved.bookUrl,
            chapterIndex = resolved.chapterIndex,
            episodeTitle = resolved.media.title,
            videoUri = selected.uri
        )
        runCatching {
            if (cacheFile.exists()) {
                cacheFile.delete()
            }
        }
        _uiState.update {
            it.copy(
                activeSubtitleCues = persistentListOf(),
                customSubtitleLabel = null,
                selectedSubtitleId = null,
                isRealtimePipelining = false,
            )
        }
        refreshPlayerSubtitles()
        startRealtimeSubtitlePipeline()
        _effects.tryEmit(MediaPlayerEffect.ShowMessage("Đang quét lại bằng AI Realtime (MNN)..."))
    }

    private fun setPlaybackSpeed(speed: Float) {
        val bounded = speed.coerceIn(0.5f, 3f)
        _uiState.update { it.copy(playbackSpeed = bounded) }
        viewModelScope.launch { playbackGateway.setPlaybackSpeed(bounded) }
    }

    private fun selectSubtitle(id: String?) {
        _uiState.update { it.copy(selectedSubtitleId = id) }
        viewModelScope.launch { playbackGateway.selectSubtitle(id) }
    }

    private fun selectAudioTrack(id: String?) {
        _uiState.update { it.copy(selectedAudioTrackId = id) }
        viewModelScope.launch { playbackGateway.selectAudioTrack(id) }
    }

    private fun toggleFullscreen() {
        val enabled = !_uiState.value.isFullscreen
        _uiState.update { it.copy(isFullscreen = enabled) }
        _effects.tryEmit(MediaPlayerEffect.SetFullscreen(enabled))
    }

    private fun adjustBrightness(delta: Float) {
        if (MediaPlayerConfig.brightnessAuto) {
            MediaPlayerConfig.brightnessAuto = false
            syncConfigToState()
        }
        val value = (_uiState.value.brightness + delta).coerceIn(0.02f, 1f)
        _uiState.update {
            it.copy(brightness = value, gestureIndicator = MediaGestureIndicator.BRIGHTNESS)
        }
        _effects.tryEmit(MediaPlayerEffect.SetBrightness(value))
    }

    private fun adjustVolume(delta: Float) {
        val value = (_uiState.value.volume + delta).coerceIn(0f, 1f)
        MediaPlayerConfig.defaultVolume = value
        MediaPlayerConfig.muted = value <= 0.01f
        _uiState.update {
            it.copy(
                volume = value,
                muted = MediaPlayerConfig.muted,
                gestureIndicator = MediaGestureIndicator.VOLUME,
            )
        }
        _effects.tryEmit(MediaPlayerEffect.SetVolume(value))
    }

    private fun beginSpeedBoost() {
        if (_uiState.value.gestureIndicator == MediaGestureIndicator.SPEED) return
        speedBeforeBoost = _uiState.value.playbackSpeed
        _uiState.update { it.copy(gestureIndicator = MediaGestureIndicator.SPEED) }
        viewModelScope.launch { playbackGateway.setPlaybackSpeed(2f) }
    }

    private fun endSpeedBoost() {
        if (_uiState.value.gestureIndicator != MediaGestureIndicator.SPEED) return
        _uiState.update { it.copy(gestureIndicator = null) }
        viewModelScope.launch { playbackGateway.setPlaybackSpeed(speedBeforeBoost) }
    }

    private fun downloadCurrent() {
        if (!FeatureFlags.mediaDownload) {
            featureDisabled()
            return
        }
        val resolved = current ?: return
        val variant = resolved.media.variants
            .firstOrNull { it.id == _uiState.value.selectedVariantId }
            ?: return
        if (!variant.downloadSupported || variant.externalPlayerRequired) {
            _effects.tryEmit(MediaPlayerEffect.ShowMessage("Biến thể này không hỗ trợ tải ngoại tuyến"))
            return
        }
        viewModelScope.launch {
            runCatching {
                mediaDownloadGateway.enqueue(
                    MediaDownloadRequest(
                        bookUrl = resolved.bookUrl,
                        bookTitle = resolved.bookTitle,
                        coverUrl = resolved.coverUrl,
                        chapterIndex = resolved.chapterIndex,
                        episodeTitle = resolved.media.title,
                        variant = variant,
                    )
                )
            }.onSuccess {
                _effects.tryEmit(MediaPlayerEffect.StartDownloadService)
                _effects.tryEmit(MediaPlayerEffect.ShowMessage("Đã thêm tập vào hàng đợi tải"))
            }.onFailure { error ->
                _effects.tryEmit(MediaPlayerEffect.ShowMessage(error.localizedMessage.orEmpty()))
            }
        }
    }

    private fun featureDisabled() {
        _effects.tryEmit(MediaPlayerEffect.ShowMessage("Offline media download is disabled in Lab settings"))
    }

    private fun updatePlayerSnapshot(snapshot: MediaPlayerIntent.PlayerSnapshot) {
        _uiState.update {
            it.copy(
                isPlaying = snapshot.isPlaying,
                isBuffering = snapshot.isBuffering,
                positionMs = snapshot.positionMs.coerceAtLeast(0L),
                durationMs = snapshot.durationMs.coerceAtLeast(0L),
            )
        }
    }

    private fun updatePlayerSnapshot(snapshot: MediaPlaybackSnapshot) {
        val state = _uiState.value
        if (snapshot.bookUrl.isNotBlank() &&
            (snapshot.bookUrl != state.bookUrl || snapshot.chapterIndex != state.chapterIndex)
        ) return
        _uiState.update {
            it.copy(
                isPlaying = snapshot.isPlaying,
                isBuffering = snapshot.isBuffering,
                positionMs = snapshot.positionMs,
                durationMs = snapshot.durationMs,
                playbackSpeed = snapshot.playbackSpeed,
                subtitleTracks = snapshot.subtitleTracks.map {
                    MediaTrackUi(it.id, it.label, it.language)
                }.toImmutableList(),
                audioTracks = snapshot.audioTracks.map {
                    MediaTrackUi(it.id, it.label, it.language)
                }.toImmutableList(),
                selectedSubtitleId = if (it.selectedSubtitleId == CUSTOM_SUBTITLE_TRACK_ID && it.activeSubtitleCues.isNotEmpty()) {
                    CUSTOM_SUBTITLE_TRACK_ID
                } else {
                    snapshot.selectedSubtitleId
                },
                selectedAudioTrackId = snapshot.selectedAudioTrackId,
                errorMessage = snapshot.errorMessage ?: it.errorMessage,
            )
        }
        if (snapshot.ended && MediaPlayerConfig.autoNext) {
            val endedKey = snapshot.bookUrl to snapshot.chapterIndex
            if (handledEndedKey != endedKey) {
                handledEndedKey = endedKey
                loadAdjacent(previous = false, playWhenReady = MediaPlayerConfig.autoPlay)
            }
        } else if (snapshot.bookUrl.isNotBlank()) {
            handledEndedKey = null
        }
    }

    private fun ResolvedBookMedia.toPlaybackRequest(
        variant: io.legado.app.domain.model.ResolvedMediaVariant,
        playWhenReady: Boolean,
        startPositionMs: Long = 0L,
    ): MediaPlaybackRequest {
        val allSubtitles = mutableListOf<ResolvedSubtitleTrack>()
        createActiveCustomSubtitleTrack()?.let { allSubtitles.add(it) }
        allSubtitles.addAll(media.subtitles)
        return MediaPlaybackRequest(
            bookUrl = bookUrl,
            bookTitle = bookTitle,
            chapterIndex = chapterIndex,
            episodeTitle = media.title,
            coverUrl = coverUrl,
            variant = variant,
            subtitles = allSubtitles,
            audioTracks = media.audioTracks,
            playWhenReady = playWhenReady,
            startPositionMs = startPositionMs,
            resumeStoredPosition = MediaPlayerConfig.resumePosition && startPositionMs <= 0L,
            clipStartMs = clipStartMs,
            clipEndMs = clipEndMs,
        )
    }

    private fun computeSubtitleCacheKey(
        bookUrl: String,
        chapterIndex: Int?,
        episodeTitle: String?,
        videoUri: String?
    ): String {
        val cleanUri = videoUri?.substringBefore("?")?.trim().orEmpty()
        val raw = "${bookUrl.trim()}|${chapterIndex ?: 0}|${episodeTitle?.trim().orEmpty()}|$cleanUri"
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val digest = md.digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun getEpisodeSubtitleCacheFile(
        bookUrl: String,
        chapterIndex: Int?,
        episodeTitle: String? = null,
        videoUri: String? = null
    ): File {
        val dir = File(context.cacheDir, "vbook_subtitles").apply { mkdirs() }
        val key = computeSubtitleCacheKey(bookUrl, chapterIndex, episodeTitle, videoUri)
        return File(dir, "sub_${key}.json")
    }

    private fun saveEpisodeSubtitles(
        bookUrl: String,
        chapterIndex: Int?,
        episodeTitle: String?,
        videoUri: String?,
        cues: List<SubtitleCue>
    ) {
        if (cues.isEmpty()) return
        runCatching {
            val file = getEpisodeSubtitleCacheFile(bookUrl, chapterIndex, episodeTitle, videoUri)
            val envelope = EpisodeSubtitleCacheEnvelope(
                version = 1,
                bookUrl = bookUrl,
                chapterIndex = chapterIndex,
                episodeTitle = episodeTitle,
                videoUri = videoUri,
                cachedAt = System.currentTimeMillis(),
                cues = cues
            )
            val json = GSON.toJson(envelope)
            file.writeText(json, Charsets.UTF_8)
        }
    }

    private fun loadCachedEpisodeSubtitles(
        bookUrl: String,
        chapterIndex: Int?,
        episodeTitle: String?,
        videoUri: String?
    ): List<SubtitleCue>? {
        return runCatching {
            val file = getEpisodeSubtitleCacheFile(bookUrl, chapterIndex, episodeTitle, videoUri)
            if (!file.exists() || file.length() <= 0L) return null
            val json = file.readText(Charsets.UTF_8)
            val envelope = runCatching { GSON.fromJsonObject<EpisodeSubtitleCacheEnvelope>(json).getOrNull() }.getOrNull()
            if (envelope != null && envelope.cues.isNotEmpty()) {
                val expectedCleanUri = videoUri?.substringBefore("?")?.trim().orEmpty()
                val cachedCleanUri = envelope.videoUri?.substringBefore("?")?.trim().orEmpty()
                if (expectedCleanUri.isNotEmpty() && cachedCleanUri.isNotEmpty() && expectedCleanUri != cachedCleanUri) {
                    android.util.Log.w("VRealtimeSub", "Bỏ qua cache phụ đề vì videoUri không khớp với video đang phát")
                    return null
                }
                return envelope.cues
            }
            null
        }.getOrNull()
    }
}

@androidx.annotation.Keep
data class EpisodeSubtitleCacheEnvelope(
    val version: Int = 1,
    val bookUrl: String = "",
    val chapterIndex: Int? = null,
    val episodeTitle: String? = null,
    val videoUri: String? = null,
    val cachedAt: Long = System.currentTimeMillis(),
    val cues: List<SubtitleCue> = emptyList(),
)
