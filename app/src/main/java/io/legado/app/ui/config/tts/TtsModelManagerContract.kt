package io.legado.app.ui.config.tts

import android.net.Uri
import androidx.compose.runtime.Stable
import io.legado.app.domain.model.LocalTtsImportProgress
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
data class TtsVoiceItemUi(
    val id: Int,
    val name: String,
)

@Stable
data class TtsModelItemUi(
    val id: String,
    val name: String,
    val engine: String,
    val language: String,
    val sampleRate: Int,
    val voices: ImmutableList<TtsVoiceItemUi>,
    val selectedVoiceId: Int,
    val isDefault: Boolean,
    val attribution: String,
    val license: String,
    val checksum: String,
    val sizeBytes: Long,
    val runtimeReady: Boolean,
)

@Stable
data class HttpTtsItemUi(
    val id: Long,
    val name: String,
    val url: String,
    val isVbook: Boolean,
    val isDefault: Boolean,
)


@Stable
data class TtsModelManagerUiState(
    val loading: Boolean = false,
    val importing: Boolean = false,
    val importProgress: LocalTtsImportProgress? = null,
    val testingModelId: String? = null,
    val deletingModelId: String? = null,
    val deletingHttpTtsId: Long? = null,
    val models: ImmutableList<TtsModelItemUi> = persistentListOf(),
    val showVoiceCloningDialog: Boolean = false,
    val httpTtsItems: ImmutableList<HttpTtsItemUi> = persistentListOf(),
    // Reader config parity
    val ttsSpeechRate: Int = 5,
    val ttsPitch: Int = 10,
    val ttsFollowSys: Boolean = true,
    val ignoreAudioFocus: Boolean = false,
    val pauseReadAloudWhilePhoneCalls: Boolean = false,
    val readAloudWakeLock: Boolean = false,
    val mediaButtonPerNext: Boolean = false,
    val readAloudByPage: Boolean = false,
    val systemMediaControlCompatibilityChange: Boolean = true,
    val streamReadAloudAudio: Boolean = false,
    val audioPreDownloadNum: Int = 10,
    val ttsParagraphInterval: Int = 0,
    val audioCacheCleanTimeOrgin: Int = 10,
    val selectedEngineValue: String? = null,
    // BGM parity
    val bgmEnabled: Boolean = false,
    val bgmVolume: Int = 30,
    val bgmTrackName: String = "",
    val bgmTracks: ImmutableList<io.legado.app.model.audio.BgmTrack> = persistentListOf(),
    val showBgmSheet: Boolean = false,
)

sealed interface TtsModelManagerIntent {
    data object Refresh : TtsModelManagerIntent
    data object PickImportFile : TtsModelManagerIntent
    data class ImportFile(val uri: Uri) : TtsModelManagerIntent
    data object CancelImport : TtsModelManagerIntent
    data object OpenCatalog : TtsModelManagerIntent
    data class OpenVoiceCloning(val show: Boolean) : TtsModelManagerIntent
    data class SelectVoice(val modelId: String, val voiceId: Int) : TtsModelManagerIntent
    data class TestModel(val modelId: String) : TtsModelManagerIntent
    data class SetDefault(val modelId: String) : TtsModelManagerIntent
    data class RequestDelete(val modelId: String) : TtsModelManagerIntent
    data object ConfirmDelete : TtsModelManagerIntent
    data object DismissDelete : TtsModelManagerIntent

    // Extension actions
    data class SetHttpTtsDefault(val id: Long) : TtsModelManagerIntent
    data class RequestDeleteHttpTts(val id: Long) : TtsModelManagerIntent
    data object ConfirmDeleteHttpTts : TtsModelManagerIntent
    data object DismissDeleteHttpTts : TtsModelManagerIntent
    data object SelectSystemTts : TtsModelManagerIntent

    // Playback settings
    data class SetSpeechRate(val rate: Int) : TtsModelManagerIntent
    data class SetPitch(val pitch: Int) : TtsModelManagerIntent
    data class SetFollowSys(val follow: Boolean) : TtsModelManagerIntent
    data class SetIgnoreAudioFocus(val value: Boolean) : TtsModelManagerIntent
    data class SetPauseReadAloudWhilePhoneCalls(val value: Boolean) : TtsModelManagerIntent
    data class SetReadAloudWakeLock(val value: Boolean) : TtsModelManagerIntent
    data class SetMediaButtonPerNext(val value: Boolean) : TtsModelManagerIntent
    data class SetReadAloudByPage(val value: Boolean) : TtsModelManagerIntent
    data class SetSystemMediaCompat(val value: Boolean) : TtsModelManagerIntent
    data class SetStreamAudio(val value: Boolean) : TtsModelManagerIntent
    data class SetAudioPreDownloadNum(val value: Int) : TtsModelManagerIntent
    data class SetParagraphInterval(val value: Int) : TtsModelManagerIntent
    data class SetAudioCacheCleanTime(val value: Int) : TtsModelManagerIntent
    data object ClearTtsCache : TtsModelManagerIntent
    data object OpenSystemTtsSettings : TtsModelManagerIntent

    // BGM settings
    data class SetBgmEnabled(val enabled: Boolean) : TtsModelManagerIntent
    data class SetBgmVolume(val volume: Int) : TtsModelManagerIntent
    data class ShowBgmSheet(val show: Boolean) : TtsModelManagerIntent
    data class SelectBgmTrack(val path: String) : TtsModelManagerIntent
    data class DeleteBgmTrack(val path: String) : TtsModelManagerIntent
    data class AddBgmTrack(val uri: Uri) : TtsModelManagerIntent
    data class PreviewBgmTrack(val path: String) : TtsModelManagerIntent
    data object StopPreviewBgm : TtsModelManagerIntent
}

sealed interface TtsModelManagerEffect {
    data object PickImportFile : TtsModelManagerEffect
    data class OpenUrl(val url: String) : TtsModelManagerEffect
    data class ShowMessage(val message: String) : TtsModelManagerEffect
    data object OpenSystemTtsSettings : TtsModelManagerEffect
    data class NavigateToAssetDelivery(val category: String? = "TTS") : TtsModelManagerEffect
}
