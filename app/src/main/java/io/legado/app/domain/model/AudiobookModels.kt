package io.legado.app.domain.model

import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
data class AudiobookChapterInfo(
    val index: Int,
    val title: String,
    val fileName: String,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val ttsModelId: String = "",
    val voiceId: Int = 0,
    val format: String = "mp3",
)

@Stable
data class AudiobookBookManifest(
    val bookName: String,
    val bookAuthor: String = "",
    val bookUrl: String,
    val coverUrl: String = "",
    val ttsModelId: String = "",
    val voiceId: Int = 0,
    val voiceName: String = "",
    val speed: Float = 1.0f,
    val format: String = "mp3",
    val bitrateKbps: Int = 128,
    val totalChapters: Int = 0,
    val generatedAtEpochMillis: Long = System.currentTimeMillis(),
    val chapters: List<AudiobookChapterInfo> = emptyList(),
)

@Stable
data class AudiobookSummaryItem(
    val bookName: String,
    val bookAuthor: String,
    val bookUrl: String,
    val coverUrl: String,
    val completedChapters: Int,
    val totalChapters: Int,
    val totalSizeBytes: Long,
    val voiceName: String,
    val format: String,
    val directoryPath: String,
    val displayBookName: String = bookName,
    val displayAuthor: String = bookAuthor,
)

enum class ChapterAudioFilter {
    ALL,
    HAS_AUDIO,
    NO_AUDIO,
}

@Stable
data class AudiobookChapterDisplayItem(
    val index: Int,
    val title: String,
    val hasAudioFile: Boolean,
    val fileName: String? = null,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val voiceId: Int = 0,
    val voiceName: String = "",
    val format: String = "mp3",
    val isTextCached: Boolean = false,
    val isTranslated: Boolean = false,
    val displayTitle: String = title,
)
