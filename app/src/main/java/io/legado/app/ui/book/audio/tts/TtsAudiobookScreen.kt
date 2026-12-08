package io.legado.app.ui.book.audio.tts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.drducbook.app.R
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.button.series.SmallOutlinedButton
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.progressIndicator.AppLinearProgressIndicator
import io.legado.app.ui.widget.components.settingItem.PrecisionStepperSettingItem
import io.legado.app.ui.widget.components.settingItem.TinySwitchSettingItem
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@Composable
fun TtsAudiobookScreen(
    state: TtsAudiobookUiState,
    onIntent: (TtsAudiobookIntent) -> Unit,
    effects: Flow<TtsAudiobookEffect>,
    onBack: () -> Unit,
    onNavigateToTtsWordReplace: () -> Unit = {},
    onNavigateToTtsModelManager: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is TtsAudiobookEffect.NavigateBackToReader -> onBack()
                is TtsAudiobookEffect.NavigateToTtsModelManager -> onNavigateToTtsModelManager()
                is TtsAudiobookEffect.ShowToast -> {
                    android.widget.Toast.makeText(context, effect.message, android.widget.Toast.LENGTH_SHORT).show()
                }
                is TtsAudiobookEffect.ScrollToParagraph -> { /* Handled in scroller */ }
            }
        }
    }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = state.bookTitle.ifBlank { stringResource(R.string.audiobook_mode) },
                subtitle = if (state.chapterSize > 0) {
                    "${state.bookAuthor.ifBlank { "TTS" }} • Chương ${state.chapterIndex + 1}/${state.chapterSize}"
                } else {
                    state.bookAuthor.ifBlank { "TTS" }
                },
                navigationIcon = {
                    TopBarNavigationButton(
                        onClick = { onIntent(TtsAudiobookIntent.BackToReader) },
                    )
                },
                actions = {
                    TopBarActionButton(
                        onClick = { onIntent(TtsAudiobookIntent.ToggleDisplayMode) },
                        imageVector = if (state.displayMode == AudiobookDisplayMode.DISC_COVER) {
                            Icons.Default.Subtitles
                        } else {
                            Icons.Default.Headphones
                        },
                        contentDescription = stringResource(
                            if (state.displayMode == AudiobookDisplayMode.DISC_COVER) {
                                R.string.audiobook_lyrics_mode
                            } else {
                                R.string.audiobook_cover_mode
                            }
                        ),
                    )
                    TopBarActionButton(
                        onClick = { onIntent(TtsAudiobookIntent.ShowTimerSheet(true)) },
                        imageVector = Icons.Default.Alarm,
                        contentDescription = stringResource(R.string.set_timer),
                    )
                    TopBarActionButton(
                        onClick = { onIntent(TtsAudiobookIntent.ShowSpeedPitchDialog(true)) },
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(R.string.aloud_config),
                    )
                    TopBarActionButton(
                        onClick = { onIntent(TtsAudiobookIntent.ShowChapterSheet(true)) },
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = stringResource(R.string.chapter_list),
                    )
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            // Main content area: Vinyl Disc or Synchronized Lyrics
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = state.displayMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "AudiobookDisplayModeTransition",
                ) { mode ->
                    when (mode) {
                        AudiobookDisplayMode.DISC_COVER -> {
                            val currentText = state.paragraphs.getOrNull(state.currentParagraphIndex)?.text.orEmpty()
                            AudiobookCoverDiscVisual(
                                coverUrl = state.coverUrl,
                                chapterTitle = state.chapterTitle,
                                currentParagraphText = currentText,
                                isPlaying = state.isPlaying && !state.isPaused,
                                onDiscClick = { onIntent(TtsAudiobookIntent.ToggleDisplayMode) },
                            )
                        }

                        AudiobookDisplayMode.LYRICS_TEXT -> {
                            AudiobookTextLyricScroller(
                                paragraphs = state.paragraphs,
                                currentParagraphIndex = state.currentParagraphIndex,
                                onJumpToParagraph = { idx -> onIntent(TtsAudiobookIntent.JumpToParagraph(idx)) },
                            )
                        }
                    }
                }
            }

            // Media control panel at bottom
            AudiobookMediaControlPanel(
                state = state,
                onIntent = onIntent,
            )
        }
    }

    // Speed & Pitch Sheet (0 sliders, precision steppers only)
    // Audio & Speech Settings Sheet (Speed, Pitch, BGM)
    if (state.showSpeedPitchDialog) {
        AppModalBottomSheet(
            show = state.showSpeedPitchDialog,
            onDismissRequest = { onIntent(TtsAudiobookIntent.ShowSpeedPitchDialog(false)) },
            title = stringResource(R.string.audio_and_speech_settings),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // TTS Engine & Voice Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .clickable { onIntent(TtsAudiobookIntent.ShowVoicePickerSheet(true)) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Mô hình & Giọng đọc",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = state.ttsEngineTitle.ifBlank { stringResource(R.string.system_tts) },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    SmallOutlinedButton(
                        onClick = { onIntent(TtsAudiobookIntent.ShowVoicePickerSheet(true)) },
                        text = "Đổi giọng",
                    )
                }

                TinySwitchSettingItem(
                    title = stringResource(R.string.flow_sys),
                    checked = state.followSys,
                    onCheckedChange = { onIntent(TtsAudiobookIntent.SetFollowSys(it)) },
                )

                if (!state.followSys) {
                    PrecisionStepperSettingItem(
                        title = stringResource(R.string.read_aloud_speed),
                        value = (state.speechRate + 5) / 10f,
                        valueRange = 0.5f..8.5f,
                        stepSize = 0.1f,
                        defaultValue = 1.0f,
                        onValueChange = { newMultiplier ->
                            val rate = ((newMultiplier * 10f) - 5f).roundToInt().coerceIn(0, 80)
                            onIntent(TtsAudiobookIntent.SetSpeechRate(rate))
                        },
                    )

                    PrecisionStepperSettingItem(
                        title = stringResource(R.string.read_aloud_pitch),
                        value = state.pitch / 10f,
                        valueRange = 0.5f..2.0f,
                        stepSize = 0.1f,
                        defaultValue = 1.0f,
                        onValueChange = { newPitch ->
                            val pitch = (newPitch * 10f).roundToInt().coerceIn(5, 20)
                            onIntent(TtsAudiobookIntent.SetPitch(pitch))
                        },
                    )
                }

                // Paragraph interval stepper
                PrecisionStepperSettingItem(
                    title = "Khoảng dừng",
                    value = state.paragraphInterval.toFloat(),
                    valueRange = 0f..2000f,
                    stepSize = 100f,
                    defaultValue = 0f,
                    valueFormat = {
                        if (it == 0f) "0 ms" else "${it.roundToInt()} ms"
                    },
                    onValueChange = { newInterval ->
                        onIntent(TtsAudiobookIntent.SetParagraphInterval(newInterval.roundToInt()))
                    },
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Audio Cache Management Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bộ nhớ đệm audio TTS",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                        Text(
                            text = "Dung lượng: ${io.legado.app.utils.ConvertUtils.formatFileSize(state.audioCacheSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SmallOutlinedButton(
                        onClick = { onIntent(TtsAudiobookIntent.ClearAudioCache) },
                        icon = Icons.Default.DeleteSweep,
                        text = "Xóa cache",
                    )
                }

                // Shortcut to TTS Models Manager
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onIntent(TtsAudiobookIntent.ShowSpeedPitchDialog(false))
                            onNavigateToTtsModelManager()
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quản lý & Tải thêm mô hình TTS",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                        Text(
                            text = "Tải VieNeu-TTS, Valtec, Piper hoặc nhập mô hình offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = "Quản lý mô hình TTS",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Background music (Nhạc nền)
                TinySwitchSettingItem(
                    title = stringResource(R.string.tts_background_music),
                    checked = state.bgmEnabled,
                    onCheckedChange = { onIntent(TtsAudiobookIntent.SetBgmEnabled(it)) },
                )

                if (state.bgmEnabled) {
                    PrecisionStepperSettingItem(
                        title = stringResource(R.string.tts_background_music_volume),
                        value = state.bgmVolume.toFloat(),
                        valueRange = 0f..100f,
                        stepSize = 5f,
                        defaultValue = 30f,
                        valueFormat = { "${it.roundToInt()}%" },
                        onValueChange = { newVol ->
                            onIntent(TtsAudiobookIntent.SetBgmVolume(newVol.roundToInt()))
                        },
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onIntent(TtsAudiobookIntent.ShowBgmSheet(true)) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.tts_background_music),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = state.bgmTrackName.ifBlank { stringResource(R.string.tts_background_music_empty) },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        SmallOutlinedButton(
                            onClick = { onIntent(TtsAudiobookIntent.ShowBgmSheet(true)) },
                            icon = Icons.Default.LibraryMusic,
                            text = stringResource(R.string.tts_background_music_manager),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Pronunciation & Junk cleaning entry
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onIntent(TtsAudiobookIntent.ShowSpeedPitchDialog(false))
                            onNavigateToTtsWordReplace()
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Từ điển phát âm & Lọc rác",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                        Text(
                            text = "Tùy chỉnh đọc từ viết tắt, phiên âm và lọc rác/watermark",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.FindReplace,
                        contentDescription = "Từ điển phát âm",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Background Music Manager Bottom Sheet
    io.legado.app.ui.config.tts.bgm.TtsBgmSettingSheet(
        show = state.showBgmSheet,
        tracks = state.bgmTracks,
        onDismissRequest = { onIntent(TtsAudiobookIntent.ShowBgmSheet(false)) },
        onSelectTrack = { onIntent(TtsAudiobookIntent.SelectBgmTrack(it)) },
        onPreviewTrack = { onIntent(TtsAudiobookIntent.PreviewBgmTrack(it)) },
        onDeleteTrack = { onIntent(TtsAudiobookIntent.DeleteBgmTrack(it)) },
        onAddTrack = { onIntent(TtsAudiobookIntent.AddBgmTrack(it)) },
    )

    // Model & Voice Picker Bottom Sheet
    ModelVoicePickerBottomSheet(
        show = state.showVoicePickerSheet,
        onDismissRequest = { onIntent(TtsAudiobookIntent.ShowVoicePickerSheet(false)) },
        isSystemTts = state.isSystemTts,
        currentModelId = state.currentModelId,
        currentVoiceId = state.currentVoiceId,
        availableModels = state.availableModels,
        onSelectSystemTts = { onIntent(TtsAudiobookIntent.SelectSystemTts) },
        onSelectLocalVoice = { modelId, voiceId ->
            onIntent(TtsAudiobookIntent.SelectLocalVoice(modelId, voiceId))
        },
        onNavigateToTtsModelManager = {
            onIntent(TtsAudiobookIntent.ShowVoicePickerSheet(false))
            onNavigateToTtsModelManager()
        },
    )

    // Sleep Timer Bottom Sheet
    if (state.showTimerMenu) {
        AppModalBottomSheet(
            show = state.showTimerMenu,
            onDismissRequest = { onIntent(TtsAudiobookIntent.ShowTimerSheet(false)) },
            title = stringResource(R.string.set_timer),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0, 5, 10, 15, 30, 45, 60, 90).forEach { minute ->
                    MediumTonalButton(
                        onClick = { onIntent(TtsAudiobookIntent.SetTimer(minute)) },
                        text = if (minute == 0) "Tắt hẹn giờ" else stringResource(R.string.timer_m, minute),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Chapter List TOC Bottom Sheet
    if (state.showChapterSheet) {
        AppModalBottomSheet(
            show = state.showChapterSheet,
            onDismissRequest = { onIntent(TtsAudiobookIntent.ShowChapterSheet(false)) },
            title = stringResource(R.string.chapter_list),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(450.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(
                    items = state.chapterList,
                    key = { it.index },
                ) { chapter ->
                    val isCurrent = chapter.index == state.chapterIndex
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isCurrent) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable { onIntent(TtsAudiobookIntent.SelectChapter(chapter.index)) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AudiobookCoverDiscVisual(
    coverUrl: String?,
    chapterTitle: String,
    currentParagraphText: String,
    isPlaying: Boolean,
    onDiscClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var rotationAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            var lastTime = withFrameNanos { it }
            while (isActive) {
                withFrameNanos { frameTime ->
                    val dt = (frameTime - lastTime) / 1_000_000_000f
                    lastTime = frameTime
                    rotationAngle = (rotationAngle + dt * 18f) % 360f
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Vinyl Disc Box with Ambient Glow
        Box(
            modifier = Modifier
                .size(260.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDiscClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Ambient glow
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                Color.Transparent,
                            )
                        )
                    )
            )

            // Outer Vinyl Disc
            Box(
                modifier = Modifier
                    .size(250.dp)
                    .rotate(rotationAngle)
                    .clip(CircleShape)
                    .background(Color(0xFF141416))
                    .border(3.dp, Color(0xFF2B2B30), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                // Vinyl grooves (subtle concentric rings)
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color(0xFF1E1E22), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(175.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color(0xFF1E1E22), CircleShape)
                )

                // Center Label with Cover Image
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(2.dp, Color(0xFF3C3C44), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!coverUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = coverUrl,
                            contentDescription = chapterTitle,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(54.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }

                    // Center Spindle Hole
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F0F12))
                            .border(2.dp, Color(0xFF6B6B76), CircleShape)
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // Chapter title
        Text(
            text = chapterTitle.ifBlank { stringResource(R.string.audiobook_mode) },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        Spacer(Modifier.height(8.dp))

        // Speaking sentence preview
        Text(
            text = currentParagraphText.ifBlank { stringResource(R.string.audiobook_reading_now) },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clickable { onDiscClick() },
        )
    }
}

@Composable
private fun AudiobookTextLyricScroller(
    paragraphs: ImmutableList<ParagraphItemUi>,
    currentParagraphIndex: Int,
    onJumpToParagraph: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(currentParagraphIndex) {
        if (paragraphs.isNotEmpty() && currentParagraphIndex in paragraphs.indices) {
            val targetScroll = (currentParagraphIndex - 1).coerceAtLeast(0)
            listState.animateScrollToItem(targetScroll)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 32.dp),
    ) {
        items(
            count = paragraphs.size,
            key = { index -> paragraphs[index].index },
        ) { index ->
            val item = paragraphs[index]
            val isCurrent = item.index == currentParagraphIndex

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            Color.Transparent
                        }
                    )
                    .clickable { onJumpToParagraph(item.index) }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isCurrent) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(20.dp)
                                .padding(top = 2.dp)
                        )
                    }

                    Text(
                        text = item.text,
                        style = if (isCurrent) {
                            MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        },
                        lineHeight = if (isCurrent) 26.sp else 22.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun AudiobookMediaControlPanel(
    state: TtsAudiobookUiState,
    onIntent: (TtsAudiobookIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Progress Row: current paragraph index and percentage
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (state.paragraphs.isNotEmpty()) {
                        "Đoạn ${state.currentParagraphIndex + 1} / ${state.paragraphs.size}"
                    } else {
                        ""
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${(state.progressPercent * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(4.dp))

            AppLinearProgressIndicator(
                progress = state.progressPercent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }

        // Main playback control row: [Prev Chapter] [Rewind 15s] [Big Play/Pause] [Forward 15s] [Next Chapter]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Prev Chapter
            IconButton(
                onClick = { onIntent(TtsAudiobookIntent.PrevChapter) },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = stringResource(R.string.previous_chapter),
                    modifier = Modifier.size(28.dp),
                )
            }

            // Prev Sentence (Câu trước)
            IconButton(
                onClick = { onIntent(TtsAudiobookIntent.PrevParagraph) },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.FastRewind,
                    contentDescription = stringResource(R.string.prev_sentence),
                    modifier = Modifier.size(32.dp),
                )
            }

            // Big Play/Pause prominent FAB
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { onIntent(TtsAudiobookIntent.TogglePlayPause) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (state.isPlaying && !state.isPaused) {
                        Icons.Default.Pause
                    } else {
                        Icons.Default.PlayArrow
                    },
                    contentDescription = stringResource(
                        if (state.isPlaying && !state.isPaused) R.string.pause else R.string.audio_play
                    ),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(36.dp),
                )
            }

            // Next Sentence (Câu sau)
            IconButton(
                onClick = { onIntent(TtsAudiobookIntent.NextParagraph) },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.FastForward,
                    contentDescription = stringResource(R.string.next_sentence),
                    modifier = Modifier.size(32.dp),
                )
            }

            // Next Chapter
            IconButton(
                onClick = { onIntent(TtsAudiobookIntent.NextChapter) },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = stringResource(R.string.next_chapter),
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        // Quick Tools Row: Speed, Timer, Display Mode, TOC
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val speedMultiplier = if (state.followSys) 1.0f else (state.speechRate + 5) / 10f
            SmallOutlinedButton(
                onClick = { onIntent(TtsAudiobookIntent.ShowSpeedPitchDialog(true)) },
                text = String.format(java.util.Locale.US, "%.1fx", speedMultiplier),
                icon = Icons.Default.Tune,
            )

            SmallOutlinedButton(
                onClick = { onIntent(TtsAudiobookIntent.ShowTimerSheet(true)) },
                text = if (state.timerMinute > 0) "${state.timerMinute}m" else "Hẹn giờ",
                icon = Icons.Default.Alarm,
            )

            SmallOutlinedButton(
                onClick = { onIntent(TtsAudiobookIntent.ToggleDisplayMode) },
                text = if (state.displayMode == AudiobookDisplayMode.DISC_COVER) "Lời chữ" else "Đĩa quay",
                icon = if (state.displayMode == AudiobookDisplayMode.DISC_COVER) {
                    Icons.Default.Subtitles
                } else {
                    Icons.Default.Headphones
                },
            )

            SmallOutlinedButton(
                onClick = { onIntent(TtsAudiobookIntent.ShowChapterSheet(true)) },
                text = "Mục lục",
                icon = Icons.AutoMirrored.Filled.List,
            )
        }
    }
}

@Composable
private fun ModelVoicePickerBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    isSystemTts: Boolean,
    currentModelId: String?,
    currentVoiceId: Int?,
    availableModels: ImmutableList<io.legado.app.domain.model.LocalTtsModelInfo>,
    onSelectSystemTts: () -> Unit,
    onSelectLocalVoice: (String, Int) -> Unit,
    onNavigateToTtsModelManager: () -> Unit,
) {
    if (!show) return
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = "Chọn giọng đọc TTS",
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
        ) {
            // System TTS option
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSystemTts) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        )
                        .clickable { onSelectSystemTts() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.system_tts),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSystemTts) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Công cụ TTS mặc định của hệ thống / Google TTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isSystemTts) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Local Models
            items(
                count = availableModels.size,
                key = { availableModels[it].id },
            ) { idx ->
                val model = availableModels[idx]
                val isModelActive = !isSystemTts && model.id == currentModelId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Model header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = model.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        val engineBadge = when (model.engine) {
                            io.legado.app.model.tts.LocalTtsModelRegistry.ENGINE_VIENEU_AUDIO_CPP -> "VieNeu GGUF"
                            io.legado.app.model.tts.LocalTtsModelRegistry.ENGINE_VALTEC_VITS -> "Valtec VITS"
                            io.legado.app.model.tts.LocalTtsModelRegistry.ENGINE_ZEROTTS -> "ZeroTTS ONNX"
                            io.legado.app.model.tts.LocalTtsModelRegistry.ENGINE_PIPER_VITS -> "Piper VITS"
                            else -> "Local"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = engineBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    // Voices in this model
                    model.voices.forEach { voice ->
                        val isVoiceSelected = isModelActive && (currentVoiceId == voice.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isVoiceSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                                )
                                .clickable { onSelectLocalVoice(model.id, voice.id) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${voice.name} (#${voice.id})",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isVoiceSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isVoiceSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                            if (isVoiceSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Footer link to manage models
            item {
                Spacer(Modifier.height(4.dp))
                MediumTonalButton(
                    onClick = onNavigateToTtsModelManager,
                    text = "Quản lý & Tải thêm mô hình TTS",
                    icon = Icons.Default.CloudDownload,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
