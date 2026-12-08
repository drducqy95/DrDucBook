package io.legado.app.ui.config.tts

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drducbook.app.R
import io.legado.app.domain.gateway.LocalTtsModelGateway
import io.legado.app.domain.model.LocalTtsModelInfo
import io.legado.app.domain.usecase.TestLocalTtsModelUseCase
import io.legado.app.domain.usecase.AccountEntitlementUseCase
import io.legado.app.model.tts.LocalTtsModelRegistry
import io.legado.app.data.appDb
import io.legado.app.help.vbook.VbookTtsEngine
import io.legado.app.model.ReadAloud
import io.legado.app.model.ReadBook
import io.legado.app.model.audio.TtsBgmPlayer
import io.legado.app.service.BaseReadAloudService
import io.legado.app.ui.config.readConfig.ReadConfig
import io.legado.app.ui.config.readConfig.ReadTtsConfig
import io.legado.app.utils.TTSCacheUtils
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TtsModelManagerViewModel(
    private val context: Context,
    private val gateway: LocalTtsModelGateway,
    private val testModel: TestLocalTtsModelUseCase,
    private val accountEntitlement: AccountEntitlementUseCase,
) : ViewModel() {

    private var importJob: Job? = null

    private val _uiState = MutableStateFlow(TtsModelManagerUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<TtsModelManagerEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            gateway.observeModels().collect { models ->
                val previousVoices = _uiState.value.models.associate { it.id to it.selectedVoiceId }
                val uiModels = models.map { model ->
                    model.toUi(previousVoices[model.id])
                }.toImmutableList()
                _uiState.update { state ->
                    state.copy(
                        models = uiModels,
                    )
                }
            }
        }
        viewModelScope.launch {
            appDb.httpTTSDao.flowAll().collect { list ->
                val currentTtsEngine = ReadConfig.ttsEngine
                _uiState.update { state ->
                    state.copy(
                        httpTtsItems = list.map { tts ->
                            HttpTtsItemUi(
                                id = tts.id,
                                name = tts.name,
                                url = tts.url,
                                isVbook = tts.url.startsWith(VbookTtsEngine.URI_SCHEME),
                                isDefault = currentTtsEngine == tts.id.toString(),
                            )
                        }.toImmutableList(),
                        selectedEngineValue = currentTtsEngine,
                    )
                }
            }
        }
        refresh()
    }

    fun onIntent(intent: TtsModelManagerIntent) {
        when (intent) {
            TtsModelManagerIntent.Refresh -> refresh()
            TtsModelManagerIntent.PickImportFile -> requestImportFile()
            TtsModelManagerIntent.OpenCatalog ->
                _effects.tryEmit(TtsModelManagerEffect.NavigateToAssetDelivery("TTS"))
            is TtsModelManagerIntent.OpenVoiceCloning ->
                _uiState.update { it.copy(showVoiceCloningDialog = intent.show) }
            is TtsModelManagerIntent.ImportFile -> importModel(intent.uri)
            TtsModelManagerIntent.CancelImport -> cancelImport()
            is TtsModelManagerIntent.SelectVoice -> selectVoice(intent.modelId, intent.voiceId)
            is TtsModelManagerIntent.TestModel -> test(intent.modelId)
            is TtsModelManagerIntent.SetDefault -> setDefault(intent.modelId)
            is TtsModelManagerIntent.RequestDelete ->
                _uiState.update { it.copy(deletingModelId = intent.modelId) }
            TtsModelManagerIntent.ConfirmDelete -> deleteSelected()
            TtsModelManagerIntent.DismissDelete ->
                _uiState.update { it.copy(deletingModelId = null) }

            // Extension actions
            is TtsModelManagerIntent.SetHttpTtsDefault -> setHttpTtsDefault(intent.id)
            is TtsModelManagerIntent.RequestDeleteHttpTts ->
                _uiState.update { it.copy(deletingHttpTtsId = intent.id) }
            TtsModelManagerIntent.ConfirmDeleteHttpTts -> deleteHttpTtsSelected()
            TtsModelManagerIntent.DismissDeleteHttpTts ->
                _uiState.update { it.copy(deletingHttpTtsId = null) }
            TtsModelManagerIntent.SelectSystemTts -> selectSystemTts()

            // Playback settings
            is TtsModelManagerIntent.SetSpeechRate -> {
                ReadTtsConfig.ttsSpeechRate = intent.rate
                ReadAloud.upTtsSpeechRate(context)
                _uiState.update { it.copy(ttsSpeechRate = intent.rate) }
            }
            is TtsModelManagerIntent.SetPitch -> {
                ReadTtsConfig.ttsPitch = intent.pitch
                ReadAloud.upTtsPitch(context)
                _uiState.update { it.copy(ttsPitch = intent.pitch) }
            }
            is TtsModelManagerIntent.SetFollowSys -> {
                ReadTtsConfig.ttsFollowSys = intent.follow
                ReadAloud.upReadAloudClass()
                _uiState.update { it.copy(ttsFollowSys = intent.follow) }
            }
            is TtsModelManagerIntent.SetIgnoreAudioFocus -> {
                ReadTtsConfig.ignoreAudioFocus = intent.value
                _uiState.update { it.copy(ignoreAudioFocus = intent.value) }
            }
            is TtsModelManagerIntent.SetPauseReadAloudWhilePhoneCalls -> {
                ReadTtsConfig.pauseReadAloudWhilePhoneCalls = intent.value
                _uiState.update { it.copy(pauseReadAloudWhilePhoneCalls = intent.value) }
            }
            is TtsModelManagerIntent.SetReadAloudWakeLock -> {
                ReadTtsConfig.readAloudWakeLock = intent.value
                _uiState.update { it.copy(readAloudWakeLock = intent.value) }
            }
            is TtsModelManagerIntent.SetMediaButtonPerNext -> {
                ReadTtsConfig.mediaButtonPerNext = intent.value
                _uiState.update { it.copy(mediaButtonPerNext = intent.value) }
            }
            is TtsModelManagerIntent.SetReadAloudByPage -> {
                ReadTtsConfig.readAloudByPage = intent.value
                _uiState.update { it.copy(readAloudByPage = intent.value) }
            }
            is TtsModelManagerIntent.SetSystemMediaCompat -> {
                ReadTtsConfig.systemMediaControlCompatibilityChange = intent.value
                _uiState.update { it.copy(systemMediaControlCompatibilityChange = intent.value) }
            }
            is TtsModelManagerIntent.SetStreamAudio -> {
                ReadTtsConfig.streamReadAloudAudio = intent.value
                _uiState.update { it.copy(streamReadAloudAudio = intent.value) }
            }
            is TtsModelManagerIntent.SetAudioPreDownloadNum -> {
                ReadTtsConfig.audioPreDownloadNum = intent.value
                _uiState.update { it.copy(audioPreDownloadNum = intent.value) }
            }
            is TtsModelManagerIntent.SetParagraphInterval -> {
                ReadTtsConfig.ttsParagraphInterval = intent.value
                _uiState.update { it.copy(ttsParagraphInterval = intent.value) }
            }
            is TtsModelManagerIntent.SetAudioCacheCleanTime -> {
                ReadTtsConfig.audioCacheCleanTimeOrgin = intent.value
                _uiState.update { it.copy(audioCacheCleanTimeOrgin = intent.value) }
            }
            TtsModelManagerIntent.ClearTtsCache -> {
                TTSCacheUtils.clearTtsCache()
                _effects.tryEmit(TtsModelManagerEffect.ShowMessage(context.getString(R.string.clear_cache_success)))
            }
            TtsModelManagerIntent.OpenSystemTtsSettings -> {
                _effects.tryEmit(TtsModelManagerEffect.OpenSystemTtsSettings)
            }

            // BGM settings
            is TtsModelManagerIntent.SetBgmEnabled -> {
                val isTtsPlaying = BaseReadAloudService.isPlay() || (ReadAloud.isLocalSessionRunning && !ReadAloud.isLocalSessionPaused)
                TtsBgmPlayer.setEnabled(context, intent.enabled, isTtsPlaying)
                _uiState.update { it.copy(bgmEnabled = intent.enabled) }
            }
            is TtsModelManagerIntent.SetBgmVolume -> {
                TtsBgmPlayer.setVolume(intent.volume)
                _uiState.update { it.copy(bgmVolume = intent.volume) }
            }
            is TtsModelManagerIntent.ShowBgmSheet -> {
                if (!intent.show) {
                    val isTtsPlaying = BaseReadAloudService.isPlay() || (ReadAloud.isLocalSessionRunning && !ReadAloud.isLocalSessionPaused)
                    TtsBgmPlayer.stopPreview(context, isTtsPlaying)
                }
                _uiState.update { it.copy(showBgmSheet = intent.show) }
            }
            is TtsModelManagerIntent.SelectBgmTrack -> {
                TtsBgmPlayer.selectTrack(context, intent.path)
                val tracks = TtsBgmPlayer.getTracks(context).toImmutableList()
                val selected = tracks.firstOrNull { it.isSelected } ?: tracks.firstOrNull()
                _uiState.update {
                    it.copy(
                        bgmTracks = tracks,
                        bgmTrackName = selected?.name.orEmpty(),
                    )
                }
            }
            is TtsModelManagerIntent.DeleteBgmTrack -> {
                TtsBgmPlayer.removeTrack(context, intent.path)
                val tracks = TtsBgmPlayer.getTracks(context).toImmutableList()
                val selected = tracks.firstOrNull { it.isSelected } ?: tracks.firstOrNull()
                _uiState.update {
                    it.copy(
                        bgmTracks = tracks,
                        bgmTrackName = selected?.name.orEmpty(),
                    )
                }
            }
            is TtsModelManagerIntent.AddBgmTrack -> {
                val newTrack = TtsBgmPlayer.addTrack(context, intent.uri)
                if (newTrack != null) {
                    val tracks = TtsBgmPlayer.getTracks(context).toImmutableList()
                    val selected = tracks.firstOrNull { it.isSelected } ?: tracks.firstOrNull()
                    _uiState.update {
                        it.copy(
                            bgmTracks = tracks,
                            bgmTrackName = selected?.name.orEmpty(),
                        )
                    }
                    _effects.tryEmit(TtsModelManagerEffect.ShowMessage("Đã thêm: ${newTrack.name}"))
                } else {
                    _effects.tryEmit(TtsModelManagerEffect.ShowMessage("Không thể thêm bài nhạc"))
                }
            }
            is TtsModelManagerIntent.PreviewBgmTrack -> {
                TtsBgmPlayer.preview(context, intent.path)
            }
            TtsModelManagerIntent.StopPreviewBgm -> {
                val isTtsPlaying = BaseReadAloudService.isPlay() || (ReadAloud.isLocalSessionRunning && !ReadAloud.isLocalSessionPaused)
                TtsBgmPlayer.stopPreview(context, isTtsPlaying)
            }
        }
    }

    private fun setHttpTtsDefault(id: Long) {
        val targetEngine = id.toString()
        ReadConfig.ttsEngine = targetEngine
        ReadBook.book?.setTtsEngine(null)
        ReadAloud.upReadAloudClass()
        _uiState.update { state ->
            state.copy(
                selectedEngineValue = targetEngine,
                httpTtsItems = state.httpTtsItems.map { item ->
                    item.copy(isDefault = item.id.toString() == targetEngine)
                }.toImmutableList(),
            )
        }
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { appDb.httpTTSDao.getName(id) } ?: id.toString()
            _effects.tryEmit(TtsModelManagerEffect.ShowMessage("Đã chọn $name làm công cụ đọc"))
        }
        refresh()
    }

    private fun deleteHttpTtsSelected() {
        val id = _uiState.value.deletingHttpTtsId ?: return
        _uiState.update { it.copy(deletingHttpTtsId = null) }
        viewModelScope.launch(Dispatchers.IO) {
            appDb.httpTTSDao.get(id)?.let { tts ->
                appDb.httpTTSDao.delete(tts)
                if (ReadConfig.ttsEngine == id.toString()) {
                    ReadConfig.ttsEngine = null
                    ReadAloud.upReadAloudClass()
                }
            }
        }
    }

    private fun selectSystemTts() {
        ReadConfig.ttsEngine = null
        ReadBook.book?.setTtsEngine(null)
        ReadAloud.upReadAloudClass()
        _uiState.update { state ->
            state.copy(
                selectedEngineValue = null,
                httpTtsItems = state.httpTtsItems.map { it.copy(isDefault = false) }.toImmutableList(),
            )
        }
        refresh()
        _effects.tryEmit(TtsModelManagerEffect.ShowMessage(context.getString(R.string.system_tts)))
    }

    private fun requestImportFile() {
        viewModelScope.launch {
            runCatching {
                accountEntitlement.requireLocalTtsImportAllowed(installedUserModelCount())
            }.onSuccess {
                _effects.tryEmit(TtsModelManagerEffect.PickImportFile)
            }.onFailure(::showError)
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            val currentEngine = ReadConfig.ttsEngine
            val tracks = TtsBgmPlayer.getTracks(context).toImmutableList()
            val selectedTrack = tracks.firstOrNull { it.isSelected } ?: tracks.firstOrNull()
            _uiState.update {
                it.copy(
                    loading = true,
                    ttsSpeechRate = ReadTtsConfig.ttsSpeechRate,
                    ttsPitch = ReadTtsConfig.ttsPitch,
                    ttsFollowSys = ReadTtsConfig.ttsFollowSys,
                    ignoreAudioFocus = ReadTtsConfig.ignoreAudioFocus,
                    pauseReadAloudWhilePhoneCalls = ReadTtsConfig.pauseReadAloudWhilePhoneCalls,
                    readAloudWakeLock = ReadTtsConfig.readAloudWakeLock,
                    mediaButtonPerNext = ReadTtsConfig.mediaButtonPerNext,
                    readAloudByPage = ReadTtsConfig.readAloudByPage,
                    systemMediaControlCompatibilityChange = ReadTtsConfig.systemMediaControlCompatibilityChange,
                    streamReadAloudAudio = ReadTtsConfig.streamReadAloudAudio,
                    audioPreDownloadNum = ReadTtsConfig.audioPreDownloadNum,
                    ttsParagraphInterval = ReadTtsConfig.ttsParagraphInterval,
                    audioCacheCleanTimeOrgin = ReadTtsConfig.audioCacheCleanTimeOrgin,
                    selectedEngineValue = currentEngine,
                    httpTtsItems = it.httpTtsItems.map { item ->
                        item.copy(isDefault = item.id.toString() == currentEngine)
                    }.toImmutableList(),
                    bgmEnabled = ReadConfig.ttsBgmEnabled,
                    bgmVolume = ReadConfig.ttsBgmVolume,
                    bgmTrackName = selectedTrack?.name.orEmpty(),
                    bgmTracks = tracks,
                )
            }
            runCatching {
                VbookTtsEngine.syncInstalledPlugins(context)
                gateway.refresh()
            }.onFailure(::showError)
            _uiState.update { it.copy(loading = false) }
        }
    }

    private fun importModel(uri: android.net.Uri) {
        if (importJob?.isActive == true) return
        importJob = viewModelScope.launch {
            _uiState.update { it.copy(importing = true, importProgress = null) }
            runCatching {
                accountEntitlement.requireLocalTtsImportAllowed(installedUserModelCount())
                gateway.importModel(uri) { progress ->
                    _uiState.update { it.copy(importProgress = progress) }
                }
            }
                .onSuccess { model ->
                    _effects.tryEmit(
                        TtsModelManagerEffect.ShowMessage(
                            context.getString(R.string.local_tts_model_imported, model.name)
                        )
                    )
                }
                .onFailure { error ->
                    if (error !is CancellationException) showError(error)
                }
            _uiState.update { it.copy(importing = false, importProgress = null) }
        }
    }

    private fun cancelImport() {
        importJob?.cancel()
        importJob = null
        _uiState.update { it.copy(importing = false, importProgress = null) }
        _effects.tryEmit(
            TtsModelManagerEffect.ShowMessage(context.getString(R.string.local_tts_import_cancelled))
        )
    }

    private fun selectVoice(modelId: String, voiceId: Int) {
        _uiState.update { state ->
            state.copy(
                models = state.models.map { model ->
                    if (model.id == modelId) model.copy(selectedVoiceId = voiceId) else model
                }.toImmutableList(),
            )
        }
        val targetModel = _uiState.value.models.firstOrNull { it.id == modelId }
        if (targetModel != null && targetModel.isDefault) {
            viewModelScope.launch {
                runCatching {
                    gateway.selectDefaultModel(modelId, voiceId)
                }.onSuccess {
                    ReadBook.book?.setTtsEngine(null)
                    ReadAloud.upReadAloudClass()
                    _uiState.update { state ->
                        state.copy(selectedEngineValue = ReadConfig.ttsEngine)
                    }
                }
            }
        }
    }

    private fun test(modelId: String) {
        val model = _uiState.value.models.firstOrNull { it.id == modelId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(testingModelId = modelId) }
            val result = testModel(modelId, model.selectedVoiceId)
            val message = if (result.success) {
                context.getString(
                    R.string.local_tts_test_passed,
                    result.frameCount,
                    result.sampleRate,
                )
            } else {
                context.getString(R.string.local_tts_test_failed, result.message)
            }
            _effects.tryEmit(TtsModelManagerEffect.ShowMessage(message))
            _uiState.update { it.copy(testingModelId = null) }
        }
    }

    private fun setDefault(modelId: String) {
        val model = _uiState.value.models.firstOrNull { it.id == modelId } ?: return
        viewModelScope.launch {
            runCatching {
                gateway.selectDefaultModel(modelId, model.selectedVoiceId)
            }.onSuccess {
                ReadBook.book?.setTtsEngine(null)
                ReadAloud.upReadAloudClass()
                val currentEngine = ReadConfig.ttsEngine
                _uiState.update { state ->
                    state.copy(
                        selectedEngineValue = currentEngine,
                        httpTtsItems = state.httpTtsItems.map { item ->
                            item.copy(isDefault = item.id.toString() == currentEngine)
                        }.toImmutableList(),
                    )
                }
                _effects.tryEmit(
                    TtsModelManagerEffect.ShowMessage(
                        context.getString(R.string.local_tts_default_selected, model.name)
                    )
                )
            }.onFailure(::showError)
        }
    }

    private fun deleteSelected() {
        val modelId = _uiState.value.deletingModelId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingModelId = null) }
            runCatching { gateway.deleteModel(modelId) }
                .onSuccess {
                    _effects.tryEmit(
                        TtsModelManagerEffect.ShowMessage(
                            context.getString(R.string.local_tts_model_deleted)
                        )
                    )
                }
                .onFailure(::showError)
        }
    }

    private fun showError(error: Throwable) {
        _effects.tryEmit(
            TtsModelManagerEffect.ShowMessage(
                error.localizedMessage ?: context.getString(R.string.unknown_error)
            )
        )
    }

    private fun installedUserModelCount(): Int = _uiState.value.models.count {
        it.id != LocalTtsModelRegistry.BUNDLED_DEBUG_ID
    }

    private fun LocalTtsModelInfo.toUi(previousVoiceId: Int?): TtsModelItemUi {
        val voiceId = previousVoiceId
            ?.takeIf { candidate -> voices.any { it.id == candidate } }
            ?: selectedVoiceId
            ?: defaultVoiceId
        return TtsModelItemUi(
            id = id,
            name = name,
            engine = engine,
            language = language,
            sampleRate = sampleRate,
            voices = voices.map { TtsVoiceItemUi(it.id, it.name) }.toImmutableList(),
            selectedVoiceId = voiceId,
            isDefault = selectedVoiceId != null,
            attribution = attribution,
            license = license,
            checksum = checksum,
            sizeBytes = sizeBytes,
            runtimeReady = runtimeReady,
        )
    }

    override fun onCleared() {
        super.onCleared()
        val isTtsPlaying = BaseReadAloudService.isPlay() || (ReadAloud.isLocalSessionRunning && !ReadAloud.isLocalSessionPaused)
        TtsBgmPlayer.stopPreview(context, isTtsPlaying)
    }
}
