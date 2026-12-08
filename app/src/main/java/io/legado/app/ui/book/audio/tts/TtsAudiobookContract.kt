package io.legado.app.ui.book.audio.tts

import androidx.compose.runtime.Stable
import io.legado.app.data.entities.BookChapter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class AudiobookDisplayMode {
    DISC_COVER,
    LYRICS_TEXT,
}

@Stable
data class ParagraphItemUi(
    val index: Int,
    val text: String,
    val chapterPosition: Int,
    val isCurrent: Boolean = false,
)

@Stable
data class AudiobookChapterItemUi(
    val index: Int,
    val title: String,
    val isCurrent: Boolean = false,
)

@Stable
data class TtsAudiobookUiState(
    val bookUrl: String = "",
    val bookTitle: String = "",
    val bookAuthor: String = "",
    val coverUrl: String? = null,
    val chapterTitle: String = "",
    val chapterIndex: Int = 0,
    val chapterSize: Int = 0,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val displayMode: AudiobookDisplayMode = AudiobookDisplayMode.DISC_COVER,
    val paragraphs: ImmutableList<ParagraphItemUi> = persistentListOf(),
    val currentParagraphIndex: Int = 0,
    val timerMinute: Int = 0,
    val speechRate: Int = 5,
    val pitch: Int = 10,
    val followSys: Boolean = false,
    val showSpeedPitchDialog: Boolean = false,
    val showTimerMenu: Boolean = false,
    val showChapterSheet: Boolean = false,
    val chapterList: ImmutableList<AudiobookChapterItemUi> = persistentListOf(),
    val progressPercent: Float = 0f,
    val currentChapterPos: Int = 0,
    val totalChapterLength: Int = 0,
    val bgmEnabled: Boolean = false,
    val bgmVolume: Int = 30,
    val bgmTrackName: String = "",
    val bgmTracks: ImmutableList<io.legado.app.model.audio.BgmTrack> = persistentListOf(),
    val showBgmSheet: Boolean = false,
    val ttsEngineTitle: String = "",
    val currentModelId: String? = null,
    val currentVoiceId: Int? = null,
    val isSystemTts: Boolean = false,
    val availableModels: ImmutableList<io.legado.app.domain.model.LocalTtsModelInfo> = persistentListOf(),
    val paragraphInterval: Int = 0,
    val audioCacheSizeBytes: Long = 0L,
    val showVoicePickerSheet: Boolean = false,
)

sealed interface TtsAudiobookIntent {
    data object TogglePlayPause : TtsAudiobookIntent
    data object PrevParagraph : TtsAudiobookIntent
    data object NextParagraph : TtsAudiobookIntent
    data object PrevChapter : TtsAudiobookIntent
    data object NextChapter : TtsAudiobookIntent
    data class JumpToParagraph(val paragraphIndex: Int) : TtsAudiobookIntent
    data object ToggleDisplayMode : TtsAudiobookIntent
    data class SetDisplayMode(val mode: AudiobookDisplayMode) : TtsAudiobookIntent
    data class SetTimer(val minute: Int) : TtsAudiobookIntent
    data class ShowTimerSheet(val show: Boolean) : TtsAudiobookIntent
    data class SetSpeechRate(val rate: Int) : TtsAudiobookIntent
    data class SetPitch(val pitch: Int) : TtsAudiobookIntent
    data class SetFollowSys(val follow: Boolean) : TtsAudiobookIntent
    data class ShowSpeedPitchDialog(val show: Boolean) : TtsAudiobookIntent
    data class ShowChapterSheet(val show: Boolean) : TtsAudiobookIntent
    data class SelectChapter(val index: Int) : TtsAudiobookIntent
    data class SetBgmEnabled(val enabled: Boolean) : TtsAudiobookIntent
    data class SetBgmVolume(val volume: Int) : TtsAudiobookIntent
    data class ShowBgmSheet(val show: Boolean) : TtsAudiobookIntent
    data class SelectBgmTrack(val path: String) : TtsAudiobookIntent
    data class DeleteBgmTrack(val path: String) : TtsAudiobookIntent
    data class AddBgmTrack(val uri: android.net.Uri) : TtsAudiobookIntent
    data class PreviewBgmTrack(val path: String) : TtsAudiobookIntent
    data object StopPreviewBgm : TtsAudiobookIntent
    data class SelectLocalVoice(val modelId: String, val voiceId: Int) : TtsAudiobookIntent
    data object SelectSystemTts : TtsAudiobookIntent
    data class SetParagraphInterval(val intervalMs: Int) : TtsAudiobookIntent
    data object ClearAudioCache : TtsAudiobookIntent
    data class ShowVoicePickerSheet(val show: Boolean) : TtsAudiobookIntent
    data object BackToReader : TtsAudiobookIntent
}

sealed interface TtsAudiobookEffect {
    data class ShowToast(val message: String) : TtsAudiobookEffect
    data object NavigateBackToReader : TtsAudiobookEffect
    data object NavigateToTtsModelManager : TtsAudiobookEffect
    data class ScrollToParagraph(val index: Int) : TtsAudiobookEffect
}
