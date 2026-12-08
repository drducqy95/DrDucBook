package io.legado.app.ui.media.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeUp
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.help.media.subtitle.SttEngineMode
import io.legado.app.help.media.subtitle.SubtitleDisplayMode
import io.legado.app.ui.media.player.component.FloatingSubtitleOverlay
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.drducbook.app.R
import io.legado.app.constant.AppLog
import io.legado.app.constant.FeatureFlags
import io.legado.app.domain.model.MediaProtocol
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.AppSlider
import io.legado.app.ui.widget.components.button.AppIconButton
import io.legado.app.ui.widget.components.progressIndicator.AppCircularProgressIndicator
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MediaPlayerScreen(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
    mediaSurface: @Composable () -> Unit,
    isInPipMode: Boolean = false,
) {
    var controlsVisible by remember(state.bookUrl, state.chapterIndex) { mutableStateOf(true) }
    val showTopBar = !isInPipMode && (!state.isVideo || (controlsVisible && !state.controlsLocked))

    LaunchedEffect(
        state.isVideo,
        state.isPlaying,
        state.controlsLocked,
        state.showChapterSheet,
        state.showSettingsSheet,
        state.showSttOptionsSheet,
        state.showSubtitleTranslationSheet,
        controlsVisible,
        isInPipMode,
    ) {
        if (
            !isInPipMode &&
            state.isVideo &&
            state.isPlaying &&
            controlsVisible &&
            !state.controlsLocked &&
            !state.showChapterSheet &&
            !state.showSettingsSheet &&
            !state.showSttOptionsSheet &&
            !state.showSubtitleTranslationSheet
        ) {
            delay(VideoControlsAutoHideDelayMs)
            controlsVisible = false
        }
    }

    LaunchedEffect(state.showChapterSheet, state.showSettingsSheet, state.showSttOptionsSheet, state.showSubtitleTranslationSheet) {
        if (state.showChapterSheet || state.showSettingsSheet || state.showSttOptionsSheet || state.showSubtitleTranslationSheet) {
            controlsVisible = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppScaffold(
            alwaysDrawBehindBars = state.isVideo,
            disableHazeSource = state.isVideo,
            topBar = {
                if (showTopBar) GlassMediumFlexibleTopAppBar(
                    title = state.bookTitle.ifBlank { stringResource(R.string.media_player_title) },
                    subtitle = state.episodeTitle,
                    navigationIcon = {
                        TopBarNavigationButton(
                            onClick = { onIntent(MediaPlayerIntent.Back) }
                        )
                    },
                    actions = {
                        TopBarActionButton(
                            imageVector = Icons.Default.PlaylistPlay,
                            contentDescription = stringResource(R.string.media_chapter_list),
                            onClick = { onIntent(MediaPlayerIntent.ShowChapters) },
                        )
                        TopBarActionButton(
                            imageVector = Icons.Default.Subtitles,
                            contentDescription = stringResource(R.string.media_subtitles),
                            onClick = {
                                if (state.activeSubtitleCues.isNotEmpty()) {
                                    onIntent(MediaPlayerIntent.SetShowSubtitles(!state.showSubtitles))
                                } else {
                                    onIntent(MediaPlayerIntent.ShowSttOptionsSheet(true))
                                }
                            },
                        )
                        TopBarActionButton(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.media_player_settings),
                            onClick = { onIntent(MediaPlayerIntent.ShowSettings) },
                        )
                        if (FeatureFlags.mediaDownload) {
                            TopBarActionButton(
                                imageVector = Icons.Default.DownloadForOffline,
                                contentDescription = stringResource(R.string.media_downloads_title),
                                onClick = { onIntent(MediaPlayerIntent.OpenDownloads) },
                            )
                            if (state.variants.firstOrNull { it.id == state.selectedVariantId }?.downloadSupported == true) {
                                TopBarActionButton(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = stringResource(R.string.media_download_current),
                                    onClick = { onIntent(MediaPlayerIntent.DownloadCurrent) },
                                )
                            }
                        }
                        if (state.isVideo) {
                            TopBarActionButton(
                                imageVector = Icons.Default.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.media_picture_in_picture),
                                onClick = { onIntent(MediaPlayerIntent.EnterPictureInPicture) },
                            )
                        }
                    },
                )
            },
        ) {
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppCircularProgressIndicator()
                    }
                }

                state.errorMessage != null -> {
                    MediaPlayerError(
                        message = state.errorMessage,
                        onRetry = { onIntent(MediaPlayerIntent.Retry) },
                    )
                }

                else -> {
                    MediaPlayerContent(
                        state = state,
                        onIntent = onIntent,
                        mediaSurface = mediaSurface,
                        controlsVisible = controlsVisible,
                        onToggleControls = {
                            controlsVisible = !controlsVisible
                        },
                        onShowControls = {
                            controlsVisible = true
                        },
                        isInPipMode = isInPipMode,
                    )
                }
            }
        }
        if (!isInPipMode) {
            MediaChapterSheet(state, onIntent)
            MediaPlayerSettingsSheet(state, onIntent)
            SttOptionsSheet(state, onIntent)
            SubtitleTranslationOptionsSheet(state, onIntent)
            if (state.isGeneratingStt) {
                SttGeneratingProgressOverlay(state, onIntent)
            }
        }
    }
}

@Composable
private fun MediaPlayerContent(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
    mediaSurface: @Composable () -> Unit,
    controlsVisible: Boolean,
    onToggleControls: () -> Unit,
    onShowControls: () -> Unit,
    isInPipMode: Boolean = false,
) {
    if (state.isVideo) {
        VideoPlayerContent(
            state = state,
            onIntent = onIntent,
            mediaSurface = mediaSurface,
            controlsVisible = controlsVisible,
            onToggleControls = onToggleControls,
            onShowControls = onShowControls,
            isInPipMode = isInPipMode,
        )
    } else {
        AudioPlayerContent(
            state = state,
            onIntent = onIntent,
        )
    }
}

@Composable
private fun VideoPlayerContent(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
    mediaSurface: @Composable () -> Unit,
    controlsVisible: Boolean,
    onToggleControls: () -> Unit,
    onShowControls: () -> Unit,
    isInPipMode: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        mediaSurface()

        if (!isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(state.seekBackwardSeconds, state.seekForwardSeconds, state.controlsLocked) {
                        detectTapGestures(
                            onTap = {
                                AppLog.put("MediaPlayer: Tap gesture detected -> toggling controls")
                                if (state.controlsLocked) {
                                    onShowControls()
                                } else {
                                    onToggleControls()
                                }
                            },
                            onDoubleTap = { offset ->
                                AppLog.put("MediaPlayer: Double tap detected at x=${offset.x}")
                                onShowControls()
                                if (!state.controlsLocked) {
                                    onIntent(
                                        MediaPlayerIntent.SeekBy(
                                            if (offset.x < size.width / 2f) {
                                                -state.seekBackwardSeconds * 1_000L
                                            } else {
                                                state.seekForwardSeconds * 1_000L
                                            }
                                        )
                                    )
                                }
                            },
                        )
                    }
            ) {
                if (!state.controlsLocked) {
                    // Left edge for brightness vertical drag
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.3f)
                            .align(Alignment.CenterStart)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { onShowControls() },
                                    onVerticalDrag = { change, amount ->
                                        change.consume()
                                        val delta = -amount / size.height.coerceAtLeast(1).toFloat()
                                        onIntent(MediaPlayerIntent.AdjustBrightness(delta))
                                    },
                                    onDragEnd = { onIntent(MediaPlayerIntent.ClearGestureIndicator) },
                                    onDragCancel = { onIntent(MediaPlayerIntent.ClearGestureIndicator) },
                                )
                            }
                    )
                    // Right edge for volume vertical drag
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.3f)
                            .align(Alignment.CenterEnd)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { onShowControls() },
                                    onVerticalDrag = { change, amount ->
                                        change.consume()
                                        val delta = -amount / size.height.coerceAtLeast(1).toFloat()
                                        onIntent(MediaPlayerIntent.AdjustVolume(delta))
                                    },
                                    onDragEnd = { onIntent(MediaPlayerIntent.ClearGestureIndicator) },
                                    onDragCancel = { onIntent(MediaPlayerIntent.ClearGestureIndicator) },
                                )
                            }
                    )
                }
            }
        }

        if (state.isBuffering) {
            AppCircularProgressIndicator()
        }

        if (!isInPipMode && (controlsVisible || state.controlsLocked)) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppIconButton(
                    onClick = {
                        onShowControls()
                        onIntent(MediaPlayerIntent.ToggleControlsLock)
                    },
                ) {
                    Icon(
                        if (state.controlsLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        stringResource(R.string.media_lock_controls),
                        tint = Color.White,
                    )
                }
                if (!state.controlsLocked) {
                    AppIconButton(
                        onClick = {
                            onShowControls()
                            onIntent(MediaPlayerIntent.ToggleFullscreen)
                        },
                    ) {
                        Icon(
                            if (state.isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            stringResource(R.string.media_fullscreen),
                            tint = Color.White,
                        )
                    }
                }
            }
        }

        if (!isInPipMode && controlsVisible && !state.controlsLocked) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                VideoBottomControlPanel(state = state, onIntent = onIntent)
            }
        }

        FloatingSubtitleOverlay(
            state = state,
            controlsVisible = !isInPipMode && controlsVisible && !state.controlsLocked,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (!isInPipMode) {
            MediaGestureOverlay(state, Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun AudioPlayerContent(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .height(320.dp),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = state.coverUrl,
                contentDescription = state.bookTitle,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
            if (state.isBuffering) {
                AppCircularProgressIndicator()
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MediaControlPanel(state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun VideoBottomControlPanel(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Row 1: Episode title + Chapter progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.episodeTitle,
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        R.string.media_episode_progress,
                        state.chapterIndex + 1,
                        state.chapterCount,
                    ),
                    style = LegadoTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }

            // Row 2: Playback SeekBar
            PlaybackSeekBar(state = state, onIntent = onIntent)

            // Row 3: Playback Controls (Previous, -10s, Play/Pause, +10s, Next)
            PlaybackControls(state = state, onIntent = onIntent)

            // Row 4: Quick Action Chips Row (Compact & horizontal)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Quick Toggle AI Realtime
                item {
                    FilterChip(
                        selected = state.isRealtimePipelining || state.isGeneratingStt,
                        onClick = {
                            if (state.isGeneratingStt) {
                                onIntent(MediaPlayerIntent.ShowSttOptionsSheet(true))
                            } else {
                                onIntent(MediaPlayerIntent.SetAutoRealtimeSubtitles(!state.isRealtimePipelining))
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (state.isRealtimePipelining) Icons.Default.Bolt else Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                when {
                                    state.isRealtimePipelining -> "AI Realtime ⚡ (Bật)"
                                    state.isGeneratingStt -> "Đang STT..."
                                    else -> "Bật AI Realtime ⚡"
                                }
                            )
                        },
                    )
                }

                // AI Options (Model selection, Provider)
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onIntent(MediaPlayerIntent.ShowSttOptionsSheet(true)) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text("Tùy chọn AI") },
                    )
                }

                // Quét lại từ đầu
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onIntent(MediaPlayerIntent.ForceRestartRealtimeSubtitles) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Replay10,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text("Quét lại") },
                    )
                }

                // Subtitle Translation Sheet
                item {
                    FilterChip(
                        selected = state.isTranslatingSubtitles,
                        onClick = { onIntent(MediaPlayerIntent.ShowSubtitleTranslationSheet(true)) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Translate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                if (state.isTranslatingSubtitles) "Đang dịch..." else "Dịch phụ đề"
                            )
                        },
                    )
                }

                // Speed Quick Cycle
                item {
                    FilterChip(
                        selected = state.playbackSpeed != 1.0f,
                        onClick = {
                            val nextSpeed = when {
                                state.playbackSpeed < 1.0f -> 1.0f
                                state.playbackSpeed < 1.25f -> 1.25f
                                state.playbackSpeed < 1.5f -> 1.5f
                                state.playbackSpeed < 2.0f -> 2.0f
                                else -> 1.0f
                            }
                            onIntent(MediaPlayerIntent.SetPlaybackSpeed(nextSpeed))
                        },
                        label = { Text("${state.playbackSpeed}x") },
                    )
                }

                // Subtitle Track / Toggle
                if (state.subtitleTracks.isNotEmpty()) {
                    item {
                        FilterChip(
                            selected = state.selectedSubtitleId != null,
                            onClick = {
                                if (state.selectedSubtitleId != null) {
                                    onIntent(MediaPlayerIntent.SelectSubtitle(null))
                                } else {
                                    state.subtitleTracks.firstOrNull()?.let {
                                        onIntent(MediaPlayerIntent.SelectSubtitle(it.id))
                                    }
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Subtitles,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    if (state.selectedSubtitleId != null) "Phụ đề: Bật" else "Phụ đề: Tắt"
                                )
                            },
                        )
                    }
                }

                // Full Settings Sheet
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onIntent(MediaPlayerIntent.ShowSettings) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text("Cài đặt thêm") },
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaControlPanel(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    CompositionLocalProvider(
        LocalContentColor provides if (state.isVideo) Color.White else LegadoTheme.colorScheme.onSurface
    ) {
        Text(
            text = state.episodeTitle,
            style = LegadoTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = if (state.isVideo) Color.White else Color.Unspecified,
        )
        Text(
            text = stringResource(
                R.string.media_episode_progress,
                state.chapterIndex + 1,
                state.chapterCount,
            ),
            style = LegadoTheme.typography.bodySmall,
            color = if (state.isVideo) Color.White.copy(alpha = 0.78f)
            else LegadoTheme.colorScheme.onSurfaceVariant,
        )
        PlaybackSeekBar(state = state, onIntent = onIntent)
        PlaybackControls(state = state, onIntent = onIntent)
        DownloadCurrentButton(state = state, onIntent = onIntent)
        VariantSelector(state = state, onIntent = onIntent)
        SubtitleSelector(state = state, onIntent = onIntent)
        AudioTrackSelector(state = state, onIntent = onIntent)
        PlaybackSpeedSelector(state = state, onIntent = onIntent)
    }
}

@Composable
private fun PlaybackSeekBar(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    val duration = state.durationMs.coerceAtLeast(1L)
    var dragging by remember { mutableStateOf(false) }
    var sliderValue by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(state.positionMs, duration, dragging) {
        if (!dragging) {
            sliderValue = (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
        }
    }
    AppSlider(
        value = sliderValue,
        onValueChange = {
            dragging = true
            sliderValue = it
        },
        onValueChangeFinished = {
            dragging = false
            onIntent(MediaPlayerIntent.SeekTo((duration * sliderValue).toLong()))
        },
        enabled = state.durationMs > 0,
        accessibilityLabel = stringResource(R.string.media_seek),
        accessibilityValue = formatDuration((duration * sliderValue).toLong()),
        modifier = Modifier.fillMaxWidth(),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = formatDuration(if (dragging) (duration * sliderValue).toLong() else state.positionMs),
            style = LegadoTheme.typography.labelMedium,
            color = if (state.isVideo) Color.White.copy(alpha = 0.88f) else Color.Unspecified,
        )
        Text(
            text = formatDuration(state.durationMs),
            style = LegadoTheme.typography.labelMedium,
            color = if (state.isVideo) Color.White.copy(alpha = 0.88f) else Color.Unspecified,
        )
    }
}

@Composable
private fun PlaybackControls(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    val selected = state.variants.firstOrNull { it.id == state.selectedVariantId }
    val iconTint = if (state.isVideo) Color.White else LocalContentColor.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerControlButton(
            enabled = state.hasPrevious,
            isVideo = state.isVideo,
            icon = {
                Icon(
                    Icons.Default.SkipPrevious,
                    stringResource(R.string.previous_chapter),
                    tint = iconTint,
                )
            },
            onClick = { onIntent(MediaPlayerIntent.Previous) },
        )
        PlayerControlButton(
            isVideo = state.isVideo,
            icon = {
                Icon(
                    Icons.Default.Replay10,
                    stringResource(R.string.media_rewind_seconds, state.seekBackwardSeconds),
                    tint = iconTint,
                )
            },
            onClick = { onIntent(MediaPlayerIntent.SeekBy(-state.seekBackwardSeconds * 1_000L)) },
        )
        PlayerControlButton(
            modifier = Modifier.size(64.dp),
            isVideo = state.isVideo,
            icon = {
                Icon(
                    imageVector = when {
                        selected?.externalPlayerRequired == true -> Icons.Default.OpenInBrowser
                        state.isPlaying -> Icons.Default.Pause
                        else -> Icons.Default.PlayArrow
                    },
                    contentDescription = when {
                        selected?.externalPlayerRequired == true ->
                            stringResource(R.string.media_open_external)
                        state.isPlaying -> stringResource(R.string.pause)
                        else -> stringResource(R.string.audio_play)
                    },
                    tint = iconTint,
                    modifier = Modifier.size(36.dp),
                )
            },
            onClick = { onIntent(MediaPlayerIntent.TogglePlayback) },
        )
        PlayerControlButton(
            isVideo = state.isVideo,
            icon = {
                Icon(
                    Icons.Default.Forward10,
                    stringResource(R.string.media_forward_seconds, state.seekForwardSeconds),
                    tint = iconTint,
                )
            },
            onClick = { onIntent(MediaPlayerIntent.SeekBy(state.seekForwardSeconds * 1_000L)) },
        )
        PlayerControlButton(
            enabled = state.hasNext,
            isVideo = state.isVideo,
            icon = {
                Icon(
                    Icons.Default.SkipNext,
                    stringResource(R.string.next_chapter),
                    tint = iconTint,
                )
            },
            onClick = { onIntent(MediaPlayerIntent.Next) },
        )
    }
}

@Composable
private fun DownloadCurrentButton(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    if (!FeatureFlags.mediaDownload) return
    val selected = state.variants.firstOrNull { it.id == state.selectedVariantId }
    val canDownload = selected?.downloadSupported == true && !selected.externalPlayerRequired
    Button(
        onClick = { onIntent(MediaPlayerIntent.DownloadCurrent) },
        enabled = canDownload,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Default.Download, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(
                if (canDownload) R.string.media_download_current
                else R.string.media_download_not_supported
            )
        )
    }
}

@Composable
private fun PlayerControlButton(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isVideo: Boolean = false,
) {
    AppIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = if (isVideo) {
            IconButtonDefaults.iconButtonColors(
                contentColor = Color.White,
                disabledContentColor = Color.White.copy(alpha = 0.38f),
            )
        } else {
            IconButtonDefaults.iconButtonColors()
        },
    ) {
        icon()
    }
}

@Composable
private fun VariantSelector(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    if (state.variants.size <= 1) return
    Text(
        text = stringResource(R.string.media_quality),
        style = LegadoTheme.typography.titleSmall,
        color = if (state.isVideo) Color.White else Color.Unspecified,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.variants, key = { it.id }) { variant ->
            FilterChip(
                selected = variant.id == state.selectedVariantId,
                onClick = { onIntent(MediaPlayerIntent.SelectVariant(variant.id)) },
                label = {
                    Text(
                        text = buildString {
                            append(variant.title)
                            append(" · ")
                            append(protocolLabel(variant.protocol))
                        }
                    )
                },
            )
        }
    }
}

@Composable
private fun PlaybackSpeedSelector(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    Text(
        text = stringResource(R.string.media_playback_speed),
        style = LegadoTheme.typography.titleSmall,
        color = if (state.isVideo) Color.White else Color.Unspecified,
    )
    AppSlider(
        value = state.playbackSpeed,
        onValueChange = { value ->
            onIntent(MediaPlayerIntent.SetPlaybackSpeed((value * 10f).roundToInt() / 10f))
        },
        valueRange = 0.5f..3f,
        steps = 24,
        accessibilityLabel = stringResource(R.string.media_playback_speed),
        accessibilityValue = "${state.playbackSpeed}x",
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        "${state.playbackSpeed}x",
        style = LegadoTheme.typography.labelMedium,
        color = if (state.isVideo) Color.White else Color.Unspecified,
    )
}

@Composable
private fun SubtitleSelector(state: MediaPlayerUiState, onIntent: (MediaPlayerIntent) -> Unit) {
    if (!state.isVideo && state.subtitleTracks.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.media_subtitles),
                style = LegadoTheme.typography.titleSmall,
                color = if (state.isVideo) Color.White else Color.Unspecified,
            )
            if (state.isRealtimePipelining) {
                Text(
                    "⚡ Đang chạy AI Realtime",
                    style = LegadoTheme.typography.labelSmall,
                    color = Color(0xFFFFD54F),
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item {
                FilterChip(
                    selected = state.isRealtimePipelining || state.isGeneratingStt,
                    onClick = {
                        if (state.isGeneratingStt) {
                            onIntent(MediaPlayerIntent.ShowSttOptionsSheet(true))
                        } else {
                            onIntent(MediaPlayerIntent.SetAutoRealtimeSubtitles(!state.isRealtimePipelining))
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (state.isRealtimePipelining) Icons.Default.Bolt else Icons.Default.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = {
                        Text(
                            when {
                                state.isRealtimePipelining -> "AI Realtime ⚡ (Bật)"
                                state.isGeneratingStt -> "Đang STT..."
                                else -> "Bật AI Realtime ⚡"
                            }
                        )
                    },
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = { onIntent(MediaPlayerIntent.ShowSttOptionsSheet(true)) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Tùy chọn AI") },
                )
            }
            if (state.isVideo) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onIntent(MediaPlayerIntent.ForceRestartRealtimeSubtitles) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Replay10,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text("Quét lại từ đầu") },
                    )
                }
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = { onIntent(MediaPlayerIntent.RequestPickSubtitleFile) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Nạp file phụ đề") },
                )
            }
        }

        if (state.subtitleTracks.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    FilterChip(
                        selected = state.selectedSubtitleId == null,
                        onClick = { onIntent(MediaPlayerIntent.SelectSubtitle(null)) },
                        label = { Text(stringResource(R.string.disable)) },
                    )
                }
                items(state.subtitleTracks, key = MediaTrackUi::id) { track ->
                    FilterChip(
                        selected = state.selectedSubtitleId == track.id,
                        onClick = { onIntent(MediaPlayerIntent.SelectSubtitle(track.id)) },
                        leadingIcon = { Icon(Icons.Default.Subtitles, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(track.label) },
                    )
                }
            }
        }

        if (state.activeSubtitleCues.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.isTranslatingSubtitles) {
                    item {
                        FilterChip(
                            selected = true,
                            onClick = {},
                            label = { Text("Đang dịch: ${(state.subtitleTranslationProgress * 100).roundToInt()}%") },
                        )
                    }
                } else {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { onIntent(MediaPlayerIntent.ShowSubtitleTranslationSheet(true)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text("Dịch phụ đề") },
                        )
                    }
                }

                items(SubtitleDisplayMode.entries) { mode ->
                    FilterChip(
                        selected = state.subtitleDisplayMode == mode,
                        onClick = { onIntent(MediaPlayerIntent.SetSubtitleDisplayMode(mode)) },
                        label = { Text(mode.label) },
                    )
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    Text(
                        "Độ lệch: ${if (state.subtitleSyncOffsetMs >= 0) "+" else ""}${state.subtitleSyncOffsetMs}ms",
                        style = LegadoTheme.typography.bodySmall,
                        color = if (state.isVideo) Color.White.copy(alpha = 0.8f) else Color.Unspecified,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onIntent(MediaPlayerIntent.AdjustSubtitleSyncOffset(-1000L)) },
                        label = { Text("-1s") },
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onIntent(MediaPlayerIntent.AdjustSubtitleSyncOffset(-250L)) },
                        label = { Text("-250ms") },
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onIntent(MediaPlayerIntent.AdjustSubtitleSyncOffset(250L)) },
                        label = { Text("+250ms") },
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onIntent(MediaPlayerIntent.AdjustSubtitleSyncOffset(1000L)) },
                        label = { Text("+1s") },
                    )
                }
                if (state.subtitleSyncOffsetMs != 0L) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { onIntent(MediaPlayerIntent.ResetSubtitleSyncOffset) },
                            label = { Text("Đặt lại") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioTrackSelector(state: MediaPlayerUiState, onIntent: (MediaPlayerIntent) -> Unit) {
    if (state.audioTracks.size <= 1) return
    Text(
        stringResource(R.string.media_audio_tracks),
        style = LegadoTheme.typography.titleSmall,
        color = if (state.isVideo) Color.White else Color.Unspecified,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.audioTracks, key = MediaTrackUi::id) { track ->
            FilterChip(
                selected = state.selectedAudioTrackId == track.id,
                onClick = { onIntent(MediaPlayerIntent.SelectAudioTrack(track.id)) },
                label = { Text(track.label) },
            )
        }
    }
}

@Composable
private fun MediaGestureOverlay(state: MediaPlayerUiState, modifier: Modifier = Modifier) {
    val indicator = state.gestureIndicator ?: return
    val value = when (indicator) {
        MediaGestureIndicator.BRIGHTNESS -> state.brightness
        MediaGestureIndicator.VOLUME -> state.volume
        MediaGestureIndicator.SPEED -> 2f / 3f
    }
    Column(
        modifier = modifier.fillMaxWidth(0.46f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = when (indicator) {
                MediaGestureIndicator.BRIGHTNESS -> Icons.Default.BrightnessMedium
                MediaGestureIndicator.VOLUME -> Icons.Default.VolumeUp
                MediaGestureIndicator.SPEED -> Icons.Default.Forward10
            },
            contentDescription = null,
            tint = Color.White,
        )
        Text(
            if (indicator == MediaGestureIndicator.SPEED) "2.0x" else "${(value * 100).roundToInt()}%",
            color = Color.White,
        )
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MediaChapterSheet(state: MediaPlayerUiState, onIntent: (MediaPlayerIntent) -> Unit) {
    AppModalBottomSheet(
        show = state.showChapterSheet,
        onDismissRequest = { onIntent(MediaPlayerIntent.HideChapters) },
        title = stringResource(R.string.media_chapter_list),
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.chapters, key = MediaChapterUi::index) { chapter ->
                FilterChip(
                    selected = chapter.index == state.chapterIndex,
                    onClick = { onIntent(MediaPlayerIntent.SelectChapter(chapter.index)) },
                    label = {
                        Text(
                            if (chapter.isOffline) "${chapter.title} · Ngoại tuyến" else chapter.title,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun MediaPlayerSettingsSheet(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    AppModalBottomSheet(
        show = state.showSettingsSheet,
        onDismissRequest = { onIntent(MediaPlayerIntent.HideSettings) },
        title = stringResource(R.string.media_player_settings),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsSection(title = stringResource(R.string.media_player_playback_settings)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.media_player_auto_play),
                    checked = state.autoPlay,
                    onCheckedChange = { onIntent(MediaPlayerIntent.SetAutoPlay(it)) },
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.media_player_auto_next),
                    checked = state.autoNext,
                    onCheckedChange = { onIntent(MediaPlayerIntent.SetAutoNext(it)) },
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.media_player_resume_position),
                    checked = state.resumePosition,
                    onCheckedChange = { onIntent(MediaPlayerIntent.SetResumePosition(it)) },
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.media_player_auto_pip_on_exit),
                    description = stringResource(R.string.media_player_auto_pip_on_exit_summary),
                    checked = state.autoEnterPipOnExit,
                    onCheckedChange = { onIntent(MediaPlayerIntent.SetAutoEnterPipOnExit(it)) },
                )
                SeekSecondsSelector(
                    title = stringResource(R.string.media_player_seek_forward),
                    selectedSeconds = state.seekForwardSeconds,
                    onSelect = { onIntent(MediaPlayerIntent.SetSeekForwardSeconds(it)) },
                )
                SeekSecondsSelector(
                    title = stringResource(R.string.media_player_seek_backward),
                    selectedSeconds = state.seekBackwardSeconds,
                    onSelect = { onIntent(MediaPlayerIntent.SetSeekBackwardSeconds(it)) },
                )
            }

            SettingsSection(title = stringResource(R.string.media_player_display_settings)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.media_player_keep_screen_on),
                    checked = state.keepScreenOn,
                    onCheckedChange = { onIntent(MediaPlayerIntent.SetKeepScreenOn(it)) },
                )
            }

            SettingsSection(title = stringResource(R.string.media_player_brightness_volume)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.media_player_auto_brightness),
                    checked = state.brightnessAuto,
                    onCheckedChange = { onIntent(MediaPlayerIntent.SetBrightnessAuto(it)) },
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.media_player_muted),
                    checked = state.muted,
                    onCheckedChange = { onIntent(MediaPlayerIntent.SetMuted(it)) },
                )
                SliderSettingRow(
                    title = stringResource(R.string.media_player_default_volume),
                    valueText = "${(state.volume * 100).roundToInt()}%",
                ) {
                    AppSlider(
                        value = state.volume,
                        onValueChange = { onIntent(MediaPlayerIntent.SetDefaultVolume(it)) },
                        valueRange = 0f..1f,
                        accessibilityLabel = stringResource(R.string.media_player_default_volume),
                        accessibilityValue = "${(state.volume * 100).roundToInt()}%",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.media_player_subtitle_settings)) {
                SubtitleSelector(state = state, onIntent = onIntent)
                Spacer(modifier = Modifier.height(12.dp))
                SettingsSwitchRow(
                    title = stringResource(R.string.media_player_show_subtitles),
                    checked = state.showSubtitles,
                    onCheckedChange = { onIntent(MediaPlayerIntent.SetShowSubtitles(it)) },
                )
                SettingsSwitchRow(
                    title = "Tự động tạo & dịch phụ đề Realtime (AI)",
                    description = "Bóc tách và dịch phụ đề song song khi video đang chạy bằng MNN & QuickTranslator",
                    checked = state.autoRealtimeSubtitles,
                    onCheckedChange = { onIntent(MediaPlayerIntent.SetAutoRealtimeSubtitles(it)) },
                )
                if (state.showSubtitles) {
                    ColorSwatchRow(
                        title = stringResource(R.string.media_player_subtitle_text_color),
                        selectedColor = state.subtitleTextColor,
                        colors = SubtitleTextColors,
                        onSelect = { onIntent(MediaPlayerIntent.SetSubtitleTextColor(it)) },
                    )
                    ColorSwatchRow(
                        title = stringResource(R.string.media_player_subtitle_background_color),
                        selectedColor = state.subtitleBackgroundColor,
                        colors = SubtitleBackgroundColors,
                        onSelect = { onIntent(MediaPlayerIntent.SetSubtitleBackgroundColor(it)) },
                    )
                    SubtitleFontWeightSelector(state, onIntent)
                    SliderSettingRow(
                        title = stringResource(R.string.media_player_subtitle_font_scale),
                        valueText = "${(state.subtitleFontScale * 100).roundToInt()}%",
                    ) {
                        AppSlider(
                            value = state.subtitleFontScale,
                            onValueChange = { onIntent(MediaPlayerIntent.SetSubtitleFontScale(it)) },
                            valueRange = 0.7f..1.6f,
                            steps = 8,
                            accessibilityLabel = stringResource(R.string.media_player_subtitle_font_scale),
                            accessibilityValue = "${(state.subtitleFontScale * 100).roundToInt()}%",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SliderSettingRow(
                        title = stringResource(R.string.media_player_subtitle_background_opacity),
                        valueText = "${(state.subtitleBackgroundOpacity * 100).roundToInt()}%",
                    ) {
                        AppSlider(
                            value = state.subtitleBackgroundOpacity,
                            onValueChange = {
                                onIntent(MediaPlayerIntent.SetSubtitleBackgroundOpacity(it))
                            },
                            valueRange = 0f..1f,
                            accessibilityLabel = stringResource(
                                R.string.media_player_subtitle_background_opacity
                            ),
                            accessibilityValue = "${(state.subtitleBackgroundOpacity * 100).roundToInt()}%",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SliderSettingRow(
                        title = stringResource(R.string.media_player_subtitle_bottom_padding),
                        valueText = "${state.subtitleBottomPaddingDp}dp",
                    ) {
                        AppSlider(
                            value = state.subtitleBottomPaddingDp.toFloat(),
                            onValueChange = {
                                onIntent(MediaPlayerIntent.SetSubtitleBottomPadding(it.roundToInt()))
                            },
                            valueRange = 0f..120f,
                            steps = 11,
                            accessibilityLabel = stringResource(
                                R.string.media_player_subtitle_bottom_padding
                            ),
                            accessibilityValue = "${state.subtitleBottomPaddingDp}dp",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LegadoTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = LegadoTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        content()
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = LegadoTheme.typography.bodyLarge)
            description?.let {
                Text(
                    text = it,
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SliderSettingRow(
    title: String,
    valueText: String,
    slider: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = LegadoTheme.typography.bodyLarge)
            Text(
                valueText,
                style = LegadoTheme.typography.bodyMedium,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
        }
        slider()
    }
}

@Composable
private fun SeekSecondsSelector(
    title: String,
    selectedSeconds: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = LegadoTheme.typography.bodyLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SeekSecondOptions, key = { it }) { seconds ->
                FilterChip(
                    selected = seconds == selectedSeconds,
                    onClick = { onSelect(seconds) },
                    label = { Text(stringResource(R.string.media_player_seconds, seconds)) },
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    selectedColor: Int,
    colors: List<Int>,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = LegadoTheme.typography.bodyLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(colors, key = { it }) { color ->
                val selected = color == selectedColor
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(color))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) {
                                LegadoTheme.colorScheme.primary
                            } else {
                                LegadoTheme.colorScheme.outline
                            },
                            shape = CircleShape,
                        )
                        .clickable { onSelect(color) },
                )
            }
        }
    }
}

@Composable
private fun SubtitleFontWeightSelector(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.media_player_subtitle_font_weight),
            style = LegadoTheme.typography.bodyLarge,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SubtitleFontWeights, key = { it }) { weight ->
                FilterChip(
                    selected = state.subtitleFontWeight == weight,
                    onClick = { onIntent(MediaPlayerIntent.SetSubtitleFontWeight(weight)) },
                    label = {
                        Text(
                            when (weight) {
                                0 -> stringResource(R.string.media_player_font_weight_normal)
                                2 -> stringResource(R.string.media_player_font_weight_bold)
                                else -> stringResource(R.string.media_player_font_weight_medium)
                            }
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun SttGeneratingProgressOverlay(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    Dialog(
        onDismissRequest = { /* Modal during generation */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(LegadoTheme.colorScheme.surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppCircularProgressIndicator()
            Text(
                state.sttStatusMessage ?: "Đang tạo phụ đề tự động...",
                style = LegadoTheme.typography.titleSmall,
                color = LegadoTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Button(onClick = { onIntent(MediaPlayerIntent.CancelSttGeneration) }) {
                Text("Hủy tạo phụ đề")
            }
        }
    }
}

@Composable
private fun SttOptionsSheet(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    AppModalBottomSheet(
        show = state.showSttOptionsSheet,
        onDismissRequest = { onIntent(MediaPlayerIntent.ShowSttOptionsSheet(false)) },
        title = "Tạo phụ đề tự động (STT & OCR)",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsSwitchRow(
                title = "Tự động phụ đề thời gian thực (Realtime)",
                description = "Bóc tách và dịch theo cửa sổ trượt ngay khi phát video với PaddleOCR MNN (<20ms)",
                checked = state.autoRealtimeSubtitles,
                onCheckedChange = { onIntent(MediaPlayerIntent.SetAutoRealtimeSubtitles(it)) },
            )

            Text(
                "Chọn công cụ nhận dạng:",
                style = LegadoTheme.typography.titleSmall,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SttEngineMode.entries.forEach { engine ->
                    val isSelected = state.selectedSttEngine == engine
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onIntent(MediaPlayerIntent.SelectSttEngine(engine)) },
                        containerColor = if (isSelected) LegadoTheme.colorScheme.primaryContainer else LegadoTheme.colorScheme.surfaceContainerLow,
                        contentColor = if (isSelected) LegadoTheme.colorScheme.onPrimaryContainer else LegadoTheme.colorScheme.onSurface,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                modifier = Modifier.weight(1f),
                                text = engine.label,
                                fontWeight = FontWeight.SemiBold,
                                style = LegadoTheme.typography.bodyMedium,
                            )
                            if (isSelected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = LegadoTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            if ((state.selectedSttEngine == SttEngineMode.AI_ROUTER || state.selectedSttEngine == SttEngineMode.AUTO) && state.availableAiModels.isNotEmpty()) {
                Text(
                    "Model AI Cloud (Khuyên dùng: Gemini 3.5 Transcribe):",
                    style = LegadoTheme.typography.titleSmall,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.availableAiModels) { (modelId, modelName) ->
                        val isTranscribe = modelId.lowercase().contains("transcribe")
                        FilterChip(
                            selected = state.selectedSttAiModelId == modelId || (state.selectedSttAiModelId == null && modelId == state.availableAiModels.first().first),
                            onClick = { onIntent(MediaPlayerIntent.SelectSttAiModel(modelId)) },
                            label = { Text(if (isTranscribe) "★ $modelName" else modelName) },
                        )
                    }
                }
            }

            Text(
                "Ngôn ngữ âm thanh trong video:",
                style = LegadoTheme.typography.titleSmall,
            )
            val languages = listOf(
                "auto" to "Tự động",
                "zh" to "Tiếng Trung",
                "en" to "Tiếng Anh",
                "ja" to "Tiếng Nhật",
                "ko" to "Tiếng Hàn",
                "vi" to "Tiếng Việt",
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(languages) { (code, label) ->
                    FilterChip(
                        selected = state.selectedSttLanguage == code,
                        onClick = { onIntent(MediaPlayerIntent.SelectSttLanguage(code)) },
                        label = { Text(label) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onIntent(MediaPlayerIntent.ShowSttOptionsSheet(false)) },
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Text("Đóng")
                }
                Button(
                    onClick = {
                        onIntent(MediaPlayerIntent.ShowSttOptionsSheet(false))
                        onIntent(MediaPlayerIntent.ForceRestartRealtimeSubtitles)
                    },
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Quét lại AI ⚡")
                }
                Button(
                    onClick = {
                        onIntent(MediaPlayerIntent.ShowSttOptionsSheet(false))
                        onIntent(MediaPlayerIntent.StartSttGeneration(autoTranslate = true))
                    },
                    enabled = !state.isGeneratingStt,
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isGeneratingStt) "Đang tạo..." else "Bắt đầu tạo & dịch")
                }
            }
        }
    }
}

@Composable
private fun SubtitleTranslationOptionsSheet(
    state: MediaPlayerUiState,
    onIntent: (MediaPlayerIntent) -> Unit,
) {
    var isCustomPromptEnabled by remember(state.showSubtitleTranslationSheet) {
        mutableStateOf(!state.selectedSubtitleCustomPrompt.isNullOrBlank())
    }
    var customPromptText by remember(state.showSubtitleTranslationSheet) {
        mutableStateOf(state.selectedSubtitleCustomPrompt ?: TranslationConstants.DEFAULT_SUBTITLE_PROMPT)
    }

    AppModalBottomSheet(
        show = state.showSubtitleTranslationSheet,
        onDismissRequest = { onIntent(MediaPlayerIntent.ShowSubtitleTranslationSheet(false)) },
        title = "Tùy chọn dịch phụ đề",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Ngôn ngữ đích:",
                style = LegadoTheme.typography.titleSmall,
            )
            val languages = listOf(
                "vi" to "Tiếng Việt",
                "en" to "English",
                "zh" to "简体中文",
                "ja" to "日本語",
                "ko" to "한국어",
                "fr" to "Français",
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(languages) { (code, label) ->
                    FilterChip(
                        selected = state.selectedSubtitleTargetLanguage == code,
                        onClick = { onIntent(MediaPlayerIntent.SelectSubtitleTargetLanguage(code)) },
                        label = { Text(label) },
                    )
                }
            }

            Text(
                "Công cụ / Provider dịch:",
                style = LegadoTheme.typography.titleSmall,
            )
            val providers = listOf(
                TranslationConstants.PROVIDER_QUICK_TRANSLATOR to ("Quick Translator" to "Ngoại tuyến, CJK sang Việt tức thì (< 50ms)"),
                TranslationConstants.PROVIDER_APP_AI to ("AI Provider (Cloud)" to "Dịch tự nhiên theo ngữ cảnh qua Router AI"),
                TranslationConstants.PROVIDER_LOCAL_AI to ("Local AI" to "Chạy AI nội bộ trên máy, hoàn toàn offline"),
                TranslationConstants.PROVIDER_NMT to ("NMT Offline" to "Mô hình Marian MT thần kinh offline"),
                TranslationConstants.PROVIDER_ML_KIT to ("Google ML Kit" to "Thư viện dịch ngôn ngữ trên thiết bị của Google"),
                TranslationConstants.PROVIDER_GOOGLE to ("Google Translate" to "Dịch máy trực tuyến Google"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                providers.forEach { (provKey, info) ->
                    val isSelected = state.selectedSubtitleProvider == provKey
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onIntent(MediaPlayerIntent.SelectSubtitleTranslationProvider(provKey)) },
                        containerColor = if (isSelected) LegadoTheme.colorScheme.primaryContainer else LegadoTheme.colorScheme.surfaceContainerLow,
                        contentColor = if (isSelected) LegadoTheme.colorScheme.onPrimaryContainer else LegadoTheme.colorScheme.onSurface,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info.first,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                    style = LegadoTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = info.second,
                                    style = LegadoTheme.typography.bodySmall,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isSelected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = LegadoTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // AI Model Picker & Subtitle Prompt (khi chọn AI Cloud hoặc Local AI)
            if ((state.selectedSubtitleProvider == TranslationConstants.PROVIDER_APP_AI || state.selectedSubtitleProvider == TranslationConstants.PROVIDER_LOCAL_AI) && state.availableAiModels.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Chọn Model AI:",
                        style = LegadoTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.availableAiModels) { (modelId, modelName) ->
                            FilterChip(
                                selected = state.selectedSubtitleAiModelId == modelId || (state.selectedSubtitleAiModelId == null && modelId == state.availableAiModels.first().first),
                                onClick = { onIntent(MediaPlayerIntent.SelectSubtitleAiModel(modelId)) },
                                label = { Text(modelName) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Tùy biến Prompt cho phụ đề",
                            style = LegadoTheme.typography.bodyMedium,
                        )
                        Switch(
                            checked = isCustomPromptEnabled,
                            onCheckedChange = { isCustomPromptEnabled = it },
                        )
                    }

                    if (isCustomPromptEnabled) {
                        OutlinedTextField(
                            value = customPromptText,
                            onValueChange = {
                                customPromptText = it
                                onIntent(MediaPlayerIntent.SetSubtitleCustomPrompt(it))
                            },
                            label = { Text("Prompt phụ đề (bảo toàn đánh số 1. 2. 3.)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            textStyle = LegadoTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onIntent(MediaPlayerIntent.ShowSubtitleTranslationSheet(false)) },
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Text("Đóng")
                }
                Button(
                    onClick = {
                        val effectivePrompt = if (isCustomPromptEnabled) customPromptText.takeIf { it.isNotBlank() } else null
                        val effectiveModel = state.selectedSubtitleAiModelId ?: state.availableAiModels.firstOrNull()?.first
                        onIntent(MediaPlayerIntent.ShowSubtitleTranslationSheet(false))
                        onIntent(
                            MediaPlayerIntent.TranslateCurrentSubtitleWithOptions(
                                targetLanguage = state.selectedSubtitleTargetLanguage,
                                provider = state.selectedSubtitleProvider,
                                aiModelId = effectiveModel,
                                customPrompt = effectivePrompt,
                            )
                        )
                    },
                    enabled = !state.isTranslatingSubtitles,
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isTranslatingSubtitles) "Đang dịch..." else "Bắt đầu dịch")
                }
            }
        }
    }
}

@Composable
private fun MediaPlayerError(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message.ifBlank { stringResource(R.string.media_resolve_failed) },
            color = LegadoTheme.colorScheme.error,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun protocolLabel(protocol: MediaProtocol): String = when (protocol) {
    MediaProtocol.DIRECT -> stringResource(R.string.media_protocol_direct)
    MediaProtocol.HLS -> "HLS"
    MediaProtocol.DASH -> "DASH"
    MediaProtocol.IFRAME -> stringResource(R.string.media_protocol_iframe)
    MediaProtocol.UNKNOWN -> stringResource(R.string.unknown_state)
}

private val SeekSecondOptions = listOf(5, 10, 15, 30)

private val SubtitleTextColors = listOf(
    0xFFFFFFFF.toInt(),
    0xFFFFEB3B.toInt(),
    0xFF00BCD4.toInt(),
    0xFFF06292.toInt(),
    0xFF8BC34A.toInt(),
    0xFFFFA726.toInt(),
)

private val SubtitleBackgroundColors = listOf(
    0xFF000000.toInt(),
    0xFF121018.toInt(),
    0xFF424242.toInt(),
    0xFFFFFFFF.toInt(),
)

private val SubtitleFontWeights = listOf(0, 1, 2)

private const val VideoControlsAutoHideDelayMs = 8_000L

private fun formatDuration(valueMs: Long): String {
    val totalSeconds = (valueMs.coerceAtLeast(0L) / 1_000L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
