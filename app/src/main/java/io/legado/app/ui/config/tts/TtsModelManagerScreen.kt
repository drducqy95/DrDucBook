package io.legado.app.ui.config.tts

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.legado.app.ui.widget.components.card.NormalCard
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drducbook.app.R
import io.legado.app.domain.model.LocalTtsImportStage
import io.legado.app.help.IntentHelp
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.model.ModelItemRow
import io.legado.app.ui.widget.components.model.ModelItemStatus
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.PrecisionStepperSettingItem
import io.legado.app.ui.widget.components.settingItem.SwitchSettingItem
import kotlin.math.roundToInt
import io.legado.app.ui.widget.components.settingItem.TinyClickableSettingItem
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.FilteredOpenDocumentContract
import io.legado.app.utils.openUrl
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

@Composable
fun TtsModelManagerRouteScreen(
    onBackClick: () -> Unit,
    onNavigateToTtsWordReplace: () -> Unit = {},
    onNavigateToAssetDelivery: (String) -> Unit = {},
    viewModel: TtsModelManagerViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onIntent(TtsModelManagerIntent.Refresh)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val importPicker = rememberLauncherForActivityResult(
        contract = FilteredOpenDocumentContract(
            primaryMimeType = "application/zip",
            persistableAccess = false,
        ),
    ) { uri ->
        uri?.let { viewModel.onIntent(TtsModelManagerIntent.ImportFile(it)) }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                TtsModelManagerEffect.PickImportFile -> importPicker.launch(
                    arrayOf(
                        "application/zip",
                        "application/x-zip-compressed",
                        "application/octet-stream",
                    )
                )
                is TtsModelManagerEffect.OpenUrl -> context.openUrl(effect.url)
                is TtsModelManagerEffect.ShowMessage -> context.toastOnUi(effect.message)
                TtsModelManagerEffect.OpenSystemTtsSettings -> IntentHelp.openTTSSetting()
                is TtsModelManagerEffect.NavigateToAssetDelivery -> onNavigateToAssetDelivery(effect.category ?: "TTS")
            }
        }
    }

    TtsModelManagerScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onBackClick = onBackClick,
        onNavigateToTtsWordReplace = onNavigateToTtsWordReplace,
    )
}

@Composable
fun TtsModelManagerScreen(
    state: TtsModelManagerUiState,
    onIntent: (TtsModelManagerIntent) -> Unit,
    onBackClick: () -> Unit,
    onNavigateToTtsWordReplace: () -> Unit = {},
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val context = LocalContext.current
    var showGuide by remember { mutableStateOf(false) }
    var selectedModelForVoicePicker by remember { mutableStateOf<TtsModelItemUi?>(null) }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.tts_setting),
                navigationIcon = { TopBarNavigationButton(onClick = onBackClick) },
                actions = {
                    TopBarActionButton(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Tạo giọng nói AI",
                        onClick = { onIntent(TtsModelManagerIntent.OpenVoiceCloning(true)) },
                    )
                    TopBarActionButton(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.refresh),
                        onClick = { onIntent(TtsModelManagerIntent.Refresh) },
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = adaptiveContentPadding(
                top = paddingValues.calculateTopPadding(),
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── Section 1: Cấu hình phát & Tốc độ đọc (Reader Config Parity) ──
            item(key = "playback_config") {
                SplicedColumnGroup(title = stringResource(R.string.tts_playback_config)) {
                    SwitchSettingItem(
                        title = stringResource(R.string.flow_sys),
                        checked = state.ttsFollowSys,
                        onCheckedChange = { onIntent(TtsModelManagerIntent.SetFollowSys(it)) },
                    )

                    if (!state.ttsFollowSys) {
                        PrecisionStepperSettingItem(
                            title = stringResource(R.string.read_aloud_speed),
                            value = (state.ttsSpeechRate + 5) / 10f,
                            valueRange = 0.5f..8.5f,
                            stepSize = 0.1f,
                            defaultValue = 1.0f,
                            onValueChange = { newMultiplier ->
                                val rate = ((newMultiplier * 10f) - 5f).roundToInt().coerceIn(0, 80)
                                onIntent(TtsModelManagerIntent.SetSpeechRate(rate))
                            },
                        )

                        PrecisionStepperSettingItem(
                            title = stringResource(R.string.read_aloud_pitch),
                            value = state.ttsPitch / 10f,
                            valueRange = 0.5f..2.0f,
                            stepSize = 0.1f,
                            defaultValue = 1.0f,
                            onValueChange = { newPitch ->
                                val pitch = (newPitch * 10f).roundToInt().coerceIn(5, 20)
                                onIntent(TtsModelManagerIntent.SetPitch(pitch))
                            },
                        )
                    }

                    SwitchSettingItem(
                        title = stringResource(R.string.ignore_audio_focus_title),
                        description = stringResource(R.string.ignore_audio_focus_summary),
                        checked = state.ignoreAudioFocus,
                        onCheckedChange = { onIntent(TtsModelManagerIntent.SetIgnoreAudioFocus(it)) },
                    )

                    SwitchSettingItem(
                        title = stringResource(R.string.pause_read_aloud_while_phone_calls_title),
                        description = stringResource(R.string.pause_read_aloud_while_phone_calls_summary),
                        checked = state.pauseReadAloudWhilePhoneCalls,
                        enabled = state.ignoreAudioFocus,
                        onCheckedChange = { onIntent(TtsModelManagerIntent.SetPauseReadAloudWhilePhoneCalls(it)) },
                    )

                    SwitchSettingItem(
                        title = stringResource(R.string.read_aloud_wake_lock),
                        description = stringResource(R.string.read_aloud_wake_lock_summary),
                        checked = state.readAloudWakeLock,
                        onCheckedChange = { onIntent(TtsModelManagerIntent.SetReadAloudWakeLock(it)) },
                    )

                    SwitchSettingItem(
                        title = stringResource(R.string.pref_media_button_per_next),
                        description = stringResource(R.string.pref_media_button_per_next_summary),
                        checked = state.mediaButtonPerNext,
                        onCheckedChange = { onIntent(TtsModelManagerIntent.SetMediaButtonPerNext(it)) },
                    )

                    SwitchSettingItem(
                        title = stringResource(R.string.read_aloud_by_page),
                        description = stringResource(R.string.read_aloud_by_page_summary),
                        checked = state.readAloudByPage,
                        onCheckedChange = { onIntent(TtsModelManagerIntent.SetReadAloudByPage(it)) },
                    )

                    SwitchSettingItem(
                        title = stringResource(R.string.system_media_control_compatibility_change),
                        description = stringResource(R.string.system_media_control_compatibility_change_summary),
                        checked = state.systemMediaControlCompatibilityChange,
                        onCheckedChange = { onIntent(TtsModelManagerIntent.SetSystemMediaCompat(it)) },
                    )

                    SwitchSettingItem(
                        title = stringResource(R.string.stream_read_aloud_audio),
                        description = stringResource(R.string.stream_read_aloud_audio_summary),
                        checked = state.streamReadAloudAudio,
                        onCheckedChange = { onIntent(TtsModelManagerIntent.SetStreamAudio(it)) },
                    )

                    ClickableSettingItem(
                        title = "Từ điển phát âm & Lọc rác",
                        description = "Tùy chỉnh phát âm, từ viết tắt và làm sạch văn bản khi đọc TTS",
                        onClick = onNavigateToTtsWordReplace,
                    )

                    ClickableSettingItem(
                        title = stringResource(R.string.sys_tts_config),
                        description = stringResource(R.string.system_tts),
                        onClick = { onIntent(TtsModelManagerIntent.OpenSystemTtsSettings) },
                    )

                    ClickableSettingItem(
                        title = stringResource(R.string.clear_cache),
                        description = stringResource(R.string.clear_cache_success),
                        onClick = { onIntent(TtsModelManagerIntent.ClearTtsCache) },
                    )
                }
            }

            // ── Section 2: Nhạc nền thư giãn (Ambient BGM & Audio Ducking) ──
            item(key = "bgm_config") {
                SplicedColumnGroup(title = stringResource(R.string.tts_background_music)) {
                    SwitchSettingItem(
                        title = stringResource(R.string.tts_background_music),
                        description = "Phát nhạc hoặc âm thanh ambient (mưa rơi, sóng biển...) lặp mượt mà và tự động hạ âm lượng khi đọc",
                        checked = state.bgmEnabled,
                        onCheckedChange = { onIntent(TtsModelManagerIntent.SetBgmEnabled(it)) },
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
                                onIntent(TtsModelManagerIntent.SetBgmVolume(newVol.roundToInt()))
                            },
                        )

                        ClickableSettingItem(
                            title = stringResource(R.string.tts_background_music_manager),
                            description = state.bgmTrackName.ifBlank { stringResource(R.string.tts_background_music_empty) },
                            onClick = { onIntent(TtsModelManagerIntent.ShowBgmSheet(true)) },
                        )
                    }
                }
            }

            // ── Section 3: Động cơ hệ thống (System TTS Default) ──
            item(key = "system_tts_default") {
                val isSysSelected = state.selectedEngineValue.isNullOrBlank()
                SplicedColumnGroup(title = stringResource(R.string.speak_engine)) {
                    ModelItemRow(
                        title = stringResource(R.string.system_tts),
                        badgeText = "SYS",
                        tags = listOf("Android", if (isSysSelected) "Đang dùng" else "Mặc định"),
                        subtitle = if (isSysSelected) "Động cơ đọc mặc định của thiết bị (Đang hoạt động)" else "Nhấn để kích hoạt giọng đọc hệ thống Android",
                        status = if (isSysSelected) ModelItemStatus.DEFAULT else ModelItemStatus.INSTALLED,
                        selected = isSysSelected,
                        onClick = { onIntent(TtsModelManagerIntent.SelectSystemTts) },
                        onSetDefaultClick = if (!isSysSelected) {
                            { onIntent(TtsModelManagerIntent.SelectSystemTts) }
                        } else null,
                    )
                }
            }

            // ── Section 3: TTS Extension (VBook & Nguồn mạng) ──
            item(key = "vbook_extensions_header") {
                AppText(
                    text = stringResource(R.string.vbook_tts_extensions),
                    style = LegadoTheme.typography.titleMedium,
                    color = LegadoTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            if (state.httpTtsItems.isEmpty()) {
                item(key = "vbook_extensions_empty") {
                    AppText(
                        text = stringResource(R.string.vbook_tts_no_extensions),
                        style = LegadoTheme.typography.bodyMedium,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            } else {
                items(
                    items = state.httpTtsItems,
                    key = { "http_tts_${it.id}" },
                    contentType = { "http-tts" },
                ) { item ->
                    val isDefault = state.selectedEngineValue == item.id.toString()
                    val badge = if (item.isVbook) "EXT" else "WEB"
                    val tags = listOf(
                        if (item.isVbook) "Online TTS" else "HttpTTS",
                        if (isDefault) "Đang dùng" else "Sẵn sàng",
                    )
                    val subtitle = if (item.isVbook) "Extension • Tích hợp JSBridge" else item.url

                    ModelItemRow(
                        title = item.name,
                        badgeText = badge,
                        tags = tags,
                        subtitle = subtitle,
                        status = if (isDefault) ModelItemStatus.DEFAULT else ModelItemStatus.INSTALLED,
                        selected = isDefault,
                        onClick = { onIntent(TtsModelManagerIntent.SetHttpTtsDefault(item.id)) },
                        onSetDefaultClick = if (!isDefault) {
                            { onIntent(TtsModelManagerIntent.SetHttpTtsDefault(item.id)) }
                        } else null,
                        onDeleteClick = {
                            onIntent(TtsModelManagerIntent.RequestDeleteHttpTts(item.id))
                        },
                    )
                }
            }

            // ── Section 4: Model TTS Cục Bộ (Piper, ZeroTTS, Valtec) ──
            item(key = "local_models_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppText(
                        text = stringResource(R.string.local_tts_models_section),
                        style = LegadoTheme.typography.titleMedium,
                        color = LegadoTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onIntent(TtsModelManagerIntent.PickImportFile) },
                            enabled = !state.importing,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            AppText(
                                stringResource(R.string.local_tts_import_short),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                        OutlinedButton(
                            onClick = { onIntent(TtsModelManagerIntent.OpenCatalog) },
                            modifier = Modifier.weight(1f),
                        ) {
                            AppText(stringResource(R.string.local_tts_catalog_short))
                        }
                    }
                    OutlinedButton(
                        onClick = { onIntent(TtsModelManagerIntent.OpenVoiceCloning(true)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null)
                        AppText("Tạo giọng nói AI (VieNeu Voice Cloning)", modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(
                        onClick = { showGuide = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppText(stringResource(R.string.local_tts_model_guide_short))
                    }
                    if (state.loading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (state.importing) {
                        val fraction = state.importProgress?.fraction
                        if (fraction == null) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = importStageText(state.importProgress?.stage),
                                modifier = Modifier.weight(1f),
                                style = LegadoTheme.typography.bodySmall,
                            )
                            OutlinedButton(
                                onClick = { onIntent(TtsModelManagerIntent.CancelImport) },
                            ) {
                                AppText(stringResource(android.R.string.cancel))
                            }
                        }
                    }
                }
            }

            if (!state.loading && state.models.isEmpty()) {
                item(key = "local_models_empty") {
                    NormalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppText(
                                text = "Chưa có mô hình TTS ngoại tuyến nào",
                                style = LegadoTheme.typography.titleMedium,
                                color = LegadoTheme.colorScheme.onSurface,
                            )
                            AppText(
                                text = "Tải về các mô hình giọng đọc AI chất lượng cao (VieNeu 48kHz, Piper Việt Nam, ZeroTTS) từ Gói dữ liệu ngoại tuyến chỉ với 1-chạm.",
                                style = LegadoTheme.typography.bodyMedium,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = { onIntent(TtsModelManagerIntent.OpenCatalog) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                AppText("Mở Gói Dữ Liệu Ngoại Tuyến (TTS) ➜", modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            } else {
                items(
                    items = state.models,
                    key = { "local_tts_${it.id}" },
                    contentType = { "tts-model" },
                ) { model ->
                    val badge = model.language.take(2).uppercase().ifEmpty { "VI" }
                    val engineTag = when {
                        model.engine.contains("piper", ignoreCase = true) -> "Piper"
                        model.engine.contains("zerotts", ignoreCase = true) -> "ZeroTTS"
                        model.engine.contains("valtec", ignoreCase = true) -> "Valtec"
                        model.engine.contains("vieneu", ignoreCase = true) -> "VieNeu"
                        else -> model.engine.substringBefore(" ").ifEmpty { "TTS" }
                    }
                    val tags = listOf(
                        engineTag,
                        if (model.runtimeReady) "Offline" else "Lỗi"
                    )
                    val currentVoiceName = model.voices.firstOrNull { it.id == model.selectedVoiceId }?.name
                    val voiceSummary = when {
                        model.voices.size > 1 && currentVoiceName != null ->
                            "${model.voices.size} giọng (${currentVoiceName}) • ${formatTtsSize(model.sizeBytes)}"
                        currentVoiceName != null ->
                            "$currentVoiceName • ${formatTtsSize(model.sizeBytes)}"
                        else ->
                            "${model.voices.size} giọng • ${formatTtsSize(model.sizeBytes)}"
                    }

                    ModelItemRow(
                        title = model.name,
                        badgeText = badge,
                        tags = tags,
                        subtitle = voiceSummary,
                        status = if (model.isDefault) ModelItemStatus.DEFAULT else ModelItemStatus.INSTALLED,
                        selected = model.isDefault,
                        onClick = if (model.voices.size > 1) {
                            { selectedModelForVoicePicker = model }
                        } else null,
                        onPlayClick = if (model.runtimeReady && state.testingModelId == null) {
                            { onIntent(TtsModelManagerIntent.TestModel(model.id)) }
                        } else null,
                        onSetDefaultClick = if (model.runtimeReady && !model.isDefault) {
                            { onIntent(TtsModelManagerIntent.SetDefault(model.id)) }
                        } else null,
                        onDeleteClick = {
                            onIntent(TtsModelManagerIntent.RequestDelete(model.id))
                        },
                    )
                }

                item(key = "tts_hub_shortcut") {
                    OutlinedButton(
                        onClick = { onIntent(TtsModelManagerIntent.OpenCatalog) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        AppText(
                            "Tải thêm giọng đọc ngoại tuyến tại Gói dữ liệu ngoại tuyến ➜",
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }

    selectedModelForVoicePicker?.let { model ->
        AppAlertDialog(
            show = true,
            onDismissRequest = { selectedModelForVoicePicker = null },
            title = model.name,
            text = stringResource(R.string.speak_engine),
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    model.voices.forEach { voice ->
                        TinyClickableSettingItem(
                            title = voice.name,
                            description = if (voice.id == model.selectedVoiceId) stringResource(R.string.default_version) else null,
                            onClick = {
                                onIntent(TtsModelManagerIntent.SelectVoice(model.id, voice.id))
                                selectedModelForVoicePicker = null
                            },
                        )
                    }
                }
            },
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { selectedModelForVoicePicker = null },
        )
    }

    AppAlertDialog(
        show = state.deletingHttpTtsId != null,
        onDismissRequest = { onIntent(TtsModelManagerIntent.DismissDeleteHttpTts) },
        title = stringResource(R.string.delete),
        text = stringResource(R.string.sure_del),
        confirmText = stringResource(android.R.string.ok),
        onConfirm = { onIntent(TtsModelManagerIntent.ConfirmDeleteHttpTts) },
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = { onIntent(TtsModelManagerIntent.DismissDeleteHttpTts) },
    )

    AppAlertDialog(
        show = state.deletingModelId != null,
        onDismissRequest = { onIntent(TtsModelManagerIntent.DismissDelete) },
        title = stringResource(R.string.delete),
        text = stringResource(R.string.local_tts_delete_confirm),
        confirmText = stringResource(android.R.string.ok),
        onConfirm = { onIntent(TtsModelManagerIntent.ConfirmDelete) },
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = { onIntent(TtsModelManagerIntent.DismissDelete) },
    )

    AppAlertDialog(
        show = showGuide,
        onDismissRequest = { showGuide = false },
        title = stringResource(R.string.local_tts_model_guide),
        text = stringResource(R.string.local_tts_model_guide_text),
        dismissText = stringResource(android.R.string.ok),
        onDismiss = { showGuide = false },
    )

    io.legado.app.ui.config.tts.bgm.TtsBgmSettingSheet(
        show = state.showBgmSheet,
        tracks = state.bgmTracks,
        onDismissRequest = { onIntent(TtsModelManagerIntent.ShowBgmSheet(false)) },
        onSelectTrack = { onIntent(TtsModelManagerIntent.SelectBgmTrack(it)) },
        onPreviewTrack = { onIntent(TtsModelManagerIntent.PreviewBgmTrack(it)) },
        onDeleteTrack = { onIntent(TtsModelManagerIntent.DeleteBgmTrack(it)) },
        onAddTrack = { onIntent(TtsModelManagerIntent.AddBgmTrack(it)) },
    )

    io.legado.app.ui.config.tts.clone.VoiceCloningDialog(
        show = state.showVoiceCloningDialog,
        onDismissRequest = { onIntent(TtsModelManagerIntent.OpenVoiceCloning(false)) },
        onVoiceCloned = { voiceId, voiceName ->
            onIntent(TtsModelManagerIntent.Refresh)
            onIntent(TtsModelManagerIntent.SelectVoice(io.legado.app.model.tts.VieNeuVoiceCloner.NANO_MODEL_ID, voiceId))
            context.toastOnUi("Đã thêm giọng $voiceName (ID #$voiceId) vào VieNeu TTS!")
        },
    )
}

private fun formatTtsSize(bytes: Long): String =
    String.format(Locale.US, "%.1f MiB", bytes / 1024f / 1024f)

@Composable
private fun importStageText(stage: LocalTtsImportStage?): String = stringResource(
    when (stage) {
        LocalTtsImportStage.PREPARING -> R.string.local_tts_import_preparing
        LocalTtsImportStage.EXTRACTING -> R.string.local_tts_import_extracting
        LocalTtsImportStage.VALIDATING -> R.string.local_tts_import_validating
        LocalTtsImportStage.PROBING -> R.string.local_tts_import_probing
        LocalTtsImportStage.INSTALLING -> R.string.local_tts_import_installing
        null -> R.string.importing_local_tts_model
    }
)
