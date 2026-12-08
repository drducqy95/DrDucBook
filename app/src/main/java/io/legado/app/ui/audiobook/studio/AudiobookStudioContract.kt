package io.legado.app.ui.audiobook.studio

import android.net.Uri
import androidx.compose.runtime.Stable
import io.legado.app.data.entities.Book
import io.legado.app.domain.model.AudiobookBookManifest
import io.legado.app.domain.model.AudiobookChapterDisplayItem
import io.legado.app.domain.model.AudiobookSummaryItem
import io.legado.app.domain.model.ChapterAudioFilter
import io.legado.app.model.tts.LocalTtsModel
import io.legado.app.model.tts.LocalTtsVoice
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import java.io.File

@Stable
data class AudiobookStudioUiState(
    val isLoading: Boolean = true,
    val audiobooks: ImmutableList<AudiobookSummaryItem> = persistentListOf(),
    val bookshelfBooks: ImmutableList<Book> = persistentListOf(),
    val translatedBookNames: ImmutableMap<String, String> = persistentMapOf(),
    val translatedBookAuthors: ImmutableMap<String, String> = persistentMapOf(),
    val availableModels: ImmutableList<LocalTtsModel> = persistentListOf(),
    val selectedTab: Int = 0,
    val showVoiceCloningDialog: Boolean = false,
    val showExportDialogForBook: AudiobookSummaryItem? = null,
    val wizardSelectedBook: Book? = null,
    val wizardStartChapter: Int = 0,
    val wizardEndChapter: Int = 0,
    val wizardSelectedModel: LocalTtsModel? = null,
    val wizardSelectedVoice: LocalTtsVoice? = null,
    val wizardSpeed: Float = 1.0f,
    val wizardFormat: String = "mp3",
    val wizardBitrateKbps: Int = 128,
    val isExporting: Boolean = false,
    val exportProgressPercent: Int = 0,
    val exportStatusText: String = "",

    // Chapter Browser Sheet State
    val selectedBookForChapters: Book? = null,
    val selectedBookManifest: AudiobookBookManifest? = null,
    val chapterDisplayItems: ImmutableList<AudiobookChapterDisplayItem> = persistentListOf(),
    val chapterFilter: ChapterAudioFilter = ChapterAudioFilter.ALL,
    val isChapterBrowserLoading: Boolean = false,

    // Playback State
    val playbackPlayingIndex: Int? = null,
    val playbackIsPlaying: Boolean = false,
    val playbackProgressMs: Long = 0L,
    val playbackDurationMs: Long = 0L,
    val playbackAutoPlayNext: Boolean = true,
)

sealed interface AudiobookStudioIntent {
    data object Refresh : AudiobookStudioIntent
    data class VoiceCloned(val voiceId: Int) : AudiobookStudioIntent
    data class SelectTab(val tab: Int) : AudiobookStudioIntent
    data class OpenVoiceCloning(val show: Boolean) : AudiobookStudioIntent
    data class DeleteAudiobook(val bookName: String) : AudiobookStudioIntent
    data class OpenExportDialog(val item: AudiobookSummaryItem?) : AudiobookStudioIntent
    data class ExportAudiobookSaf(val bookName: String, val treeUri: Uri) : AudiobookStudioIntent
    data class WizardSelectBook(val book: Book) : AudiobookStudioIntent
    data class WizardSetChapterRange(val start: Int, val end: Int) : AudiobookStudioIntent
    data class WizardSelectModel(val model: LocalTtsModel) : AudiobookStudioIntent
    data class WizardSelectVoice(val voice: LocalTtsVoice) : AudiobookStudioIntent
    data class WizardSetSpeed(val speed: Float) : AudiobookStudioIntent
    data class WizardSetFormat(val format: String, val bitrate: Int) : AudiobookStudioIntent
    data object StartBatchExport : AudiobookStudioIntent
    data object CancelBatchExport : AudiobookStudioIntent

    // Chapter Browser & Single/Folder Export Intents
    data class SelectBookForChapters(val bookName: String?) : AudiobookStudioIntent
    data class SetChapterFilter(val filter: ChapterAudioFilter) : AudiobookStudioIntent
    data class GenerateSingleChapter(val bookName: String, val chapterIndex: Int, val forceRegenerate: Boolean) : AudiobookStudioIntent
    data class GenerateMissingChapters(val bookName: String) : AudiobookStudioIntent
    data class RegenerateAllChapters(val bookName: String) : AudiobookStudioIntent
    data class ExportSingleChapterSaf(val bookName: String, val fileName: String, val targetUri: Uri) : AudiobookStudioIntent
    data class ShareChapterAudio(val bookName: String, val fileName: String) : AudiobookStudioIntent

    // Playback Intents
    data class PlayChapterAudio(val bookName: String, val chapterIndex: Int, val autoPlayNext: Boolean = true) : AudiobookStudioIntent
    data object TogglePlayPause : AudiobookStudioIntent
    data class SeekToPlayback(val positionMs: Long) : AudiobookStudioIntent
    data object StopPlayback : AudiobookStudioIntent
    data class PlayNextChapter(val bookName: String) : AudiobookStudioIntent
    data class PlayPreviousChapter(val bookName: String) : AudiobookStudioIntent
    data class PlayAllChapters(val bookName: String) : AudiobookStudioIntent
}

sealed interface AudiobookStudioEffect {
    data class ShowToast(val message: String) : AudiobookStudioEffect
    data class NavigateToAudioPlayer(val bookUrl: String) : AudiobookStudioEffect
    data class ShareAudioFile(val file: File, val title: String) : AudiobookStudioEffect
}
