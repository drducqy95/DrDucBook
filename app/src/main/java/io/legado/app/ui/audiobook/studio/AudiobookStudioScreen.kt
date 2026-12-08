package io.legado.app.ui.audiobook.studio

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.domain.model.AudiobookChapterDisplayItem
import io.legado.app.domain.model.AudiobookSummaryItem
import io.legado.app.domain.model.ChapterAudioFilter
import io.legado.app.ui.config.tts.clone.VoiceCloningDialog
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.share
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AudiobookStudioScreen(
    state: AudiobookStudioUiState,
    onIntent: (AudiobookStudioIntent) -> Unit,
    effects: Flow<AudiobookStudioEffect>,
    onBack: () -> Unit,
    onPlayAudiobook: (bookUrl: String) -> Unit,
) {
    val context = LocalContext.current
    var exportTargetBook by remember { mutableStateOf<String?>(null) }
    var singleExportTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val safExportFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        val bookName = exportTargetBook
        if (uri != null && bookName != null) {
            onIntent(AudiobookStudioIntent.ExportAudiobookSaf(bookName, uri))
        }
    }

    val safSingleExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mpeg")
    ) { uri: Uri? ->
        val target = singleExportTarget
        if (uri != null && target != null) {
            onIntent(AudiobookStudioIntent.ExportSingleChapterSaf(target.first, target.second, uri))
        }
    }

    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is AudiobookStudioEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                is AudiobookStudioEffect.NavigateToAudioPlayer -> {
                    onPlayAudiobook(effect.bookUrl)
                }
                is AudiobookStudioEffect.ShareAudioFile -> {
                    context.share(effect.file, "audio/*")
                }
            }
        }
    }

    AppScaffold(
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = "Studio Sách Nói",
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBack)
                },
                actions = {
                    TopBarActionButton(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Tạo giọng nói AI",
                        onClick = { onIntent(AudiobookStudioIntent.OpenVoiceCloning(true)) },
                    )
                    TopBarActionButton(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Làm mới",
                        onClick = { onIntent(AudiobookStudioIntent.Refresh) },
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            TabRow(selectedTabIndex = state.selectedTab) {
                Tab(
                    selected = state.selectedTab == 0,
                    onClick = { onIntent(AudiobookStudioIntent.SelectTab(0)) },
                    text = { AppText("Thư Viện Sách Nói (${state.audiobooks.size})") },
                )
                Tab(
                    selected = state.selectedTab == 1,
                    onClick = { onIntent(AudiobookStudioIntent.SelectTab(1)) },
                    text = { AppText("Xuất Sách Nói Mới") },
                )
            }

            if (state.isExporting) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        AppText(
                            text = "Đang xuất: ${state.exportStatusText}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (state.exportProgressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        MediumTonalButton(
                            text = "Hủy tiến trình",
                            onClick = { onIntent(AudiobookStudioIntent.CancelBatchExport) },
                            modifier = Modifier.align(Alignment.End),
                        )
                    }
                }
            }

            when (state.selectedTab) {
                0 -> LibraryTab(
                    modifier = Modifier.weight(1f),
                    state = state,
                    onPlay = onPlayAudiobook,
                    onOpenChapters = { bookName ->
                        onIntent(AudiobookStudioIntent.SelectBookForChapters(bookName))
                    },
                    onExportSaf = { bookName ->
                        exportTargetBook = bookName
                        safExportFolderLauncher.launch(null)
                    },
                    onDelete = { onIntent(AudiobookStudioIntent.DeleteAudiobook(it)) },
                    onOpenWizard = { onIntent(AudiobookStudioIntent.SelectTab(1)) },
                    onCancelExport = { onIntent(AudiobookStudioIntent.CancelBatchExport) },
                    onIntent = onIntent,
                )
                1 -> WizardTab(
                    modifier = Modifier.weight(1f),
                    state = state,
                    onIntent = onIntent,
                )
            }

            if (state.playbackPlayingIndex != null) {
                StudioMiniPlayerBar(
                    state = state,
                    onIntent = onIntent,
                )
            }
        }
    }

    VoiceCloningDialog(
        show = state.showVoiceCloningDialog,
        onDismissRequest = { onIntent(AudiobookStudioIntent.OpenVoiceCloning(false)) },
        onVoiceCloned = { voiceId, voiceName ->
            onIntent(AudiobookStudioIntent.VoiceCloned(voiceId))
            Toast.makeText(context, "Đã thêm giọng $voiceName vào studio!", Toast.LENGTH_SHORT).show()
        },
    )

    // Chapter Browser Sheet (Displays Full Table of Contents)
    if (state.selectedBookForChapters != null) {
        AudiobookChapterBrowserSheet(
            state = state,
            onDismiss = { onIntent(AudiobookStudioIntent.SelectBookForChapters(null)) },
            onFilterChange = { onIntent(AudiobookStudioIntent.SetChapterFilter(it)) },
            onExportAllSaf = { bookName ->
                exportTargetBook = bookName
                safExportFolderLauncher.launch(null)
            },
            onExportSingleSaf = { bookName, fileName ->
                singleExportTarget = Pair(bookName, fileName)
                safSingleExportLauncher.launch(fileName)
            },
            onShareSingle = { bookName, fileName ->
                onIntent(AudiobookStudioIntent.ShareChapterAudio(bookName, fileName))
            },
            onGenerateSingle = { bookName, chapterIndex, forceRegenerate ->
                onIntent(AudiobookStudioIntent.GenerateSingleChapter(bookName, chapterIndex, forceRegenerate))
            },
            onGenerateMissing = { bookName ->
                onIntent(AudiobookStudioIntent.GenerateMissingChapters(bookName))
            },
            onRegenerateAll = { bookName ->
                onIntent(AudiobookStudioIntent.RegenerateAllChapters(bookName))
            },
            onPlayBook = { bookUrl ->
                onPlayAudiobook(bookUrl)
            },
            onIntent = onIntent,
        )
    }
}

@Composable
private fun LibraryTab(
    modifier: Modifier = Modifier,
    state: AudiobookStudioUiState,
    onPlay: (bookUrl: String) -> Unit,
    onOpenChapters: (bookName: String) -> Unit,
    onExportSaf: (bookName: String) -> Unit,
    onDelete: (bookName: String) -> Unit,
    onOpenWizard: () -> Unit,
    onCancelExport: () -> Unit,
    onIntent: (AudiobookStudioIntent) -> Unit,
) {
    val audiobooks = state.audiobooks

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Active Export Live Progress Banner
        if (state.isExporting) {
            item(key = "active_export_banner") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                AppText(
                                    text = "Đang tổng hợp sách nói...",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            MediumTonalButton(
                                text = "Hủy",
                                onClick = onCancelExport,
                            )
                        }
                        AppText(
                            text = state.exportStatusText.ifBlank { "Đang xử lý nội dung..." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LinearProgressIndicator(
                            progress = { (state.exportProgressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        AppText(
                            text = "Tiến độ: ${state.exportProgressPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        if (audiobooks.isEmpty() && !state.isExporting) {
            item(key = "empty_library") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        AppText(
                            text = "Chưa có sách nói nào được lưu.",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        AppText(
                            text = "Khi bạn nghe đọc truyện bằng TTS hoặc tạo từ Tab 2, file sách nói sẽ được lưu tại đây.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        MediumTonalButton(
                            text = "Tạo sách nói ngay",
                            onClick = onOpenWizard,
                        )
                    }
                }
            }
        }

        items(audiobooks, key = { it.bookName }) { item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenChapters(item.bookName) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = item.displayBookName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            AppText(
                                text = "Đã có ${item.completedChapters} chương • ${item.format.uppercase()} • Giọng: ${item.voiceName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Xem mục lục chương",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(
                            text = "Bấm để xem danh mục toàn bộ chương",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onDelete(item.bookName) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Xóa sách nói", tint = MaterialTheme.colorScheme.error)
                            }
                            IconButton(onClick = { onExportSaf(item.bookName) }) {
                                Icon(Icons.Default.FolderZip, contentDescription = "Xuất ra bộ nhớ ngoài")
                            }
                            if (item.completedChapters > 0) {
                                val isBookPlaying = state.playbackPlayingIndex != null && state.playbackIsPlaying
                                IconButton(onClick = {
                                    if (isBookPlaying) {
                                        onIntent(AudiobookStudioIntent.TogglePlayPause)
                                    } else {
                                        onIntent(AudiobookStudioIntent.PlayAllChapters(item.bookName))
                                    }
                                }) {
                                    Icon(
                                        imageVector = if (isBookPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Phát sách nói",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            } else if (item.bookUrl.isNotBlank()) {
                                IconButton(onClick = { onPlay(item.bookUrl) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Phát sách nói", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudiobookChapterBrowserSheet(
    state: AudiobookStudioUiState,
    onDismiss: () -> Unit,
    onFilterChange: (ChapterAudioFilter) -> Unit,
    onExportAllSaf: (bookName: String) -> Unit,
    onExportSingleSaf: (bookName: String, fileName: String) -> Unit,
    onShareSingle: (bookName: String, fileName: String) -> Unit,
    onGenerateSingle: (bookName: String, chapterIndex: Int, forceRegenerate: Boolean) -> Unit,
    onGenerateMissing: (bookName: String) -> Unit,
    onRegenerateAll: (bookName: String) -> Unit,
    onPlayBook: (bookUrl: String) -> Unit,
    onIntent: (AudiobookStudioIntent) -> Unit,
) {
    val book = state.selectedBookForChapters ?: return
    val manifest = state.selectedBookManifest
    val items = state.chapterDisplayItems

    val filteredItems = remember(items, state.chapterFilter) {
        when (state.chapterFilter) {
            ChapterAudioFilter.ALL -> items
            ChapterAudioFilter.HAS_AUDIO -> items.filter { it.hasAudioFile }
            ChapterAudioFilter.NO_AUDIO -> items.filter { !it.hasAudioFile }
        }
    }

    val hasAudioCount = remember(items) { items.count { it.hasAudioFile } }
    val noAudioCount = remember(items) { items.count { !it.hasAudioFile } }

    val dispTitle = state.translatedBookNames[book.bookUrl] ?: book.name
    val dispAuthor = state.translatedBookAuthors[book.bookUrl] ?: AudiobookStudioViewModel.sanitizeAuthor(book.author)

    AppModalBottomSheet(
        show = true,
        onDismissRequest = onDismiss,
        title = "Mục Lục: $dispTitle",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header summary
            AppText(
                text = "Tác giả: $dispAuthor • Giọng đọc: ${manifest?.voiceName?.ifBlank { "Mặc định" } ?: "Chưa có"} • $hasAudioCount/${items.size} chương đã có file",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Quick Batch Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasAudioCount > 0) {
                    MediumTonalButton(
                        text = "Phát tất cả",
                        onClick = { onIntent(AudiobookStudioIntent.PlayAllChapters(book.name)) },
                    )
                }
                MediumTonalButton(
                    text = "Xuất toàn bộ thư mục",
                    onClick = { onExportAllSaf(book.name) },
                )
                if (noAudioCount > 0) {
                    MediumTonalButton(
                        text = "Tạo $noAudioCount chương còn thiếu",
                        onClick = { onGenerateMissing(book.name) },
                    )
                }
                MediumTonalButton(
                    text = "Tạo lại tất cả (giọng mới)",
                    onClick = { onRegenerateAll(book.name) },
                )
                if (book.bookUrl.isNotBlank() && hasAudioCount > 0) {
                    MediumTonalButton(
                        text = "Phát sách nói",
                        onClick = { onPlayBook(book.bookUrl) },
                    )
                }
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.chapterFilter == ChapterAudioFilter.ALL,
                    onClick = { onFilterChange(ChapterAudioFilter.ALL) },
                    label = { AppText("Tất cả (${items.size})") },
                )
                FilterChip(
                    selected = state.chapterFilter == ChapterAudioFilter.HAS_AUDIO,
                    onClick = { onFilterChange(ChapterAudioFilter.HAS_AUDIO) },
                    label = { AppText("Đã có audio ($hasAudioCount)") },
                )
                FilterChip(
                    selected = state.chapterFilter == ChapterAudioFilter.NO_AUDIO,
                    onClick = { onFilterChange(ChapterAudioFilter.NO_AUDIO) },
                    label = { AppText("Chưa tạo ($noAudioCount)") },
                )
            }

            if (state.isChapterBrowserLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (filteredItems.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppText("Không có chương nào trong bộ lọc này", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    items(filteredItems, key = { it.index }) { ch ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (ch.hasAudioFile)
                                    MaterialTheme.colorScheme.surfaceVariant
                                else
                                    MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    AppText(
                                        text = ch.displayTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (ch.hasAudioFile) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    if (ch.hasAudioFile) {
                                        AppText(
                                            text = "Đã có audio • ${formatDuration(ch.durationMs)} • ${formatFileSize(ch.sizeBytes)} • ${ch.format.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        AppText(
                                            text = "Chưa có audio • ${if (ch.isTextCached) "Đã tải text" else "Chưa tải text"} • ${if (ch.isTranslated) "Đã dịch" else "Chưa dịch"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (ch.hasAudioFile) {
                                        val isCurrentPlaying = state.playbackPlayingIndex == ch.index && state.playbackIsPlaying
                                        val isCurrentLoaded = state.playbackPlayingIndex == ch.index
                                        IconButton(
                                            onClick = {
                                                if (isCurrentLoaded) {
                                                    onIntent(AudiobookStudioIntent.TogglePlayPause)
                                                } else {
                                                    onIntent(AudiobookStudioIntent.PlayChapterAudio(book.name, ch.index, true))
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (isCurrentPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isCurrentPlaying) "Tạm dừng" else "Nghe thử",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }

                                        // Export single chapter
                                        IconButton(
                                            onClick = { onExportSingleSaf(book.name, ch.fileName ?: "Chương_${ch.index + 1}.${ch.format}") }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Download,
                                                contentDescription = "Xuất riêng file chương",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        // Share single chapter
                                        IconButton(
                                            onClick = { onShareSingle(book.name, ch.fileName ?: "") }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Chia sẻ file",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        // Regenerate with current/different voice
                                        IconButton(
                                            onClick = { onGenerateSingle(book.name, ch.index, true) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Tạo lại với giọng mới",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    } else {
                                        // Generate single chapter
                                        MediumTonalButton(
                                            text = "Tạo audio",
                                            onClick = { onGenerateSingle(book.name, ch.index, false) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.playbackPlayingIndex != null) {
                StudioMiniPlayerBar(state = state, onIntent = onIntent)
            }
        }
    }
}

@Composable
private fun StudioMiniPlayerBar(
    state: AudiobookStudioUiState,
    onIntent: (AudiobookStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playingIndex = state.playbackPlayingIndex ?: return
    val currentBookName = state.selectedBookForChapters?.name
        ?: state.audiobooks.firstOrNull { it.completedChapters > 0 }?.bookName.orEmpty()
    val playingChapter = state.chapterDisplayItems.firstOrNull { it.index == playingIndex }
    val title = playingChapter?.displayTitle ?: "Chương ${playingIndex + 1}"

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        AppText(
                            text = "${formatDuration(state.playbackProgressMs)} / ${formatDuration(state.playbackDurationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onIntent(AudiobookStudioIntent.PlayPreviousChapter(currentBookName)) }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Chương trước", modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = { onIntent(AudiobookStudioIntent.TogglePlayPause) }) {
                        Icon(
                            imageVector = if (state.playbackIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (state.playbackIsPlaying) "Tạm dừng" else "Tiếp tục",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    IconButton(onClick = { onIntent(AudiobookStudioIntent.PlayNextChapter(currentBookName)) }) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Chương tiếp theo", modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = { onIntent(AudiobookStudioIntent.StopPlayback) }) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng trình phát", modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (state.playbackDurationMs > 0L) {
                Slider(
                    value = (state.playbackProgressMs.toFloat() / state.playbackDurationMs.toFloat()).coerceIn(0f, 1f),
                    onValueChange = { fraction ->
                        val targetMs = (fraction * state.playbackDurationMs).toLong()
                        onIntent(AudiobookStudioIntent.SeekToPlayback(targetMs))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                )
            }
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSec = durationMs / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return if (min >= 60) {
        val hr = min / 60
        val remMin = min % 60
        "%d:%02d:%02d".format(hr, remMin, sec)
    } else {
        "%d:%02d".format(min, sec)
    }
}

private fun formatFileSize(sizeBytes: Long): String {
    if (sizeBytes <= 0) return "0 KB"
    val kb = sizeBytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        "%.2f MB".format(mb)
    } else {
        "%.1f KB".format(kb)
    }
}

@Composable
private fun WizardTab(
    modifier: Modifier = Modifier,
    state: AudiobookStudioUiState,
    onIntent: (AudiobookStudioIntent) -> Unit,
) {
    var showBookSelectionSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Step 1: Bookshelf Selection
        item {
            AppText("1. Chọn truyện cần xuất", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            if (state.bookshelfBooks.isEmpty()) {
                AppText("Giá sách trống. Hãy thêm truyện vào giá sách trước.", color = MaterialTheme.colorScheme.error)
            } else {
                val selectedBook = state.wizardSelectedBook
                if (selectedBook != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val translatedTitle = state.translatedBookNames[selectedBook.bookUrl] ?: selectedBook.name
                                val cleanAuthor = state.translatedBookAuthors[selectedBook.bookUrl] ?: AudiobookStudioViewModel.sanitizeAuthor(selectedBook.author)
                                AppText(
                                    text = translatedTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                AppText(
                                    text = "Tác giả: $cleanAuthor",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            MediumTonalButton(
                                text = "Đổi truyện",
                                onClick = { showBookSelectionSheet = true },
                            )
                        }
                    }
                } else {
                    MediumTonalButton(
                        text = "Chọn truyện từ giá sách",
                        onClick = { showBookSelectionSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Step 2: Chapter Range
        item {
            AppText("2. Phạm vi chương", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppTextField(
                    value = (state.wizardStartChapter + 1).toString(),
                    onValueChange = { str ->
                        str.toIntOrNull()?.let {
                            onIntent(AudiobookStudioIntent.WizardSetChapterRange((it - 1).coerceAtLeast(0), state.wizardEndChapter))
                        }
                    },
                    label = "Từ chương",
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = (state.wizardEndChapter + 1).toString(),
                    onValueChange = { str ->
                        str.toIntOrNull()?.let {
                            onIntent(AudiobookStudioIntent.WizardSetChapterRange(state.wizardStartChapter, (it - 1).coerceAtLeast(0)))
                        }
                    },
                    label = "Đến chương",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Step 3: Model and Voice Selection
        item {
            AppText("3. Chọn Model & Giọng đọc", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            // Models Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.availableModels.forEach { model ->
                    FilterChip(
                        selected = state.wizardSelectedModel?.id == model.id,
                        onClick = { onIntent(AudiobookStudioIntent.WizardSelectModel(model)) },
                        label = { AppText(model.name) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Voices Row
            val voices = state.wizardSelectedModel?.voices.orEmpty()
            if (voices.isNotEmpty()) {
                AppText("Giọng đọc:", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    voices.forEach { voice ->
                        FilterChip(
                            selected = state.wizardSelectedVoice?.id == voice.id,
                            onClick = { onIntent(AudiobookStudioIntent.WizardSelectVoice(voice)) },
                            label = { AppText(voice.name) },
                        )
                    }
                }
            }
        }

        // Step 4: Speed, Format, Bitrate
        item {
            AppText("4. Định dạng âm thanh & Tốc độ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.wizardFormat == "mp3",
                    onClick = { onIntent(AudiobookStudioIntent.WizardSetFormat("mp3", 128)) },
                    label = { AppText("MP3 (128 kbps)") },
                )
                FilterChip(
                    selected = state.wizardFormat == "m4a",
                    onClick = { onIntent(AudiobookStudioIntent.WizardSetFormat("m4a", 96)) },
                    label = { AppText("M4A / AAC (96 kbps)") },
                )
                FilterChip(
                    selected = state.wizardFormat == "wav",
                    onClick = { onIntent(AudiobookStudioIntent.WizardSetFormat("wav", 0)) },
                    label = { AppText("WAV (Không nén)") },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            AppText("Tốc độ đọc: ${"%.1f".format(state.wizardSpeed)}x")
            Slider(
                value = state.wizardSpeed,
                onValueChange = { onIntent(AudiobookStudioIntent.WizardSetSpeed(it)) },
                valueRange = 0.5f..2.0f,
                steps = 11,
            )
        }

        // Step 5: Start Export Button
        item {
            Spacer(modifier = Modifier.height(12.dp))
            MediumTonalButton(
                text = if (state.isExporting) "Đang xuất sách nói..." else "Bắt đầu xuất sách nói",
                onClick = { onIntent(AudiobookStudioIntent.StartBatchExport) },
                enabled = !state.isExporting && state.wizardSelectedBook != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            )
            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Modal Bottom Sheet for Searching and Selecting Books from Bookshelf
    if (showBookSelectionSheet) {
        var searchQuery by remember { mutableStateOf("") }
        val filteredBooks = remember(searchQuery, state.bookshelfBooks, state.translatedBookNames, state.translatedBookAuthors) {
            if (searchQuery.isBlank()) state.bookshelfBooks
            else state.bookshelfBooks.filter { book ->
                val title = state.translatedBookNames[book.bookUrl] ?: book.name
                val author = state.translatedBookAuthors[book.bookUrl] ?: book.author
                book.name.contains(searchQuery, ignoreCase = true) ||
                    book.author.contains(searchQuery, ignoreCase = true) ||
                    title.contains(searchQuery, ignoreCase = true) ||
                    author.contains(searchQuery, ignoreCase = true)
            }
        }

        AppModalBottomSheet(
            show = showBookSelectionSheet,
            onDismissRequest = { showBookSelectionSheet = false },
            title = "Chọn truyện từ giá sách (${state.bookshelfBooks.size})",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Tìm theo tên truyện hoặc tác giả...",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (filteredBooks.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppText("Không tìm thấy truyện phù hợp", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    items(filteredBooks, key = { it.bookUrl }) { book ->
                        val isSelected = state.wizardSelectedBook?.bookUrl == book.bookUrl
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onIntent(AudiobookStudioIntent.WizardSelectBook(book))
                                    showBookSelectionSheet = false
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val translatedTitle = state.translatedBookNames[book.bookUrl] ?: book.name
                                    val cleanAuthor = state.translatedBookAuthors[book.bookUrl] ?: AudiobookStudioViewModel.sanitizeAuthor(book.author)
                                    AppText(
                                        text = translatedTitle,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    AppText(
                                        text = "Tác giả: $cleanAuthor",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Đang chọn",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
