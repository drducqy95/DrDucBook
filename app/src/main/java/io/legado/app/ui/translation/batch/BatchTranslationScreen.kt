package io.legado.app.ui.translation.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drducbook.app.R
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.model.translation.BatchTranslationStatus
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel

@Composable
fun BatchTranslationRouteScreen(
    onBack: () -> Unit,
    viewModel: BatchTranslationViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is BatchTranslationEffect.ShowToast -> context.toastOnUi(effect.message)
            }
        }
    }

    BatchTranslationScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchTranslationScreen(
    state: BatchTranslationUiState,
    onIntent: (BatchTranslationIntent) -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val isRunning = state.coordinatorState.status == BatchTranslationStatus.RUNNING
    val isPaused = state.coordinatorState.status == BatchTranslationStatus.PAUSED
    val isWorking = isRunning || isPaused

    AppScaffold(
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.batch_translation_title),
                navigationIcon = { TopBarNavigationButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = adaptiveContentPadding(
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Description card
            item(key = "desc_card") {
                NormalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LegadoTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = null,
                                    tint = LegadoTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = stringResource(R.string.batch_translation_title),
                                style = LegadoTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            AppText(
                                text = stringResource(R.string.batch_translation_desc),
                                style = LegadoTheme.typography.bodySmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Book Selection
            item(key = "book_select") {
                var expanded by remember { mutableStateOf(false) }
                val selectedBook = state.books.firstOrNull { it.bookUrl == state.selectedBookUrl }

                NormalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppText(
                            text = stringResource(R.string.batch_translation_book_label),
                            style = LegadoTheme.typography.labelMedium,
                            color = LegadoTheme.colorScheme.primary,
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { if (!isWorking) expanded = true },
                                enabled = !isWorking,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppText(
                                        text = selectedBook?.let { "${it.displayName} (${it.totalChapters} ch)" }
                                            ?: "Chọn truyện...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            }

                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                            ) {
                                state.books.forEach { book ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                AppText(book.displayName, fontWeight = FontWeight.Medium)
                                                AppText(
                                                    text = "${book.author} • ${book.totalChapters} chương",
                                                    style = LegadoTheme.typography.bodySmall,
                                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        onClick = {
                                            onIntent(BatchTranslationIntent.SelectBook(book.bookUrl))
                                            expanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Provider Selection
            item(key = "provider_select") {
                val providers = listOf(
                    TranslationConstants.PROVIDER_QUICK_TRANSLATOR to "Quick Translator",
                    TranslationConstants.PROVIDER_APP_AI to "App AI",
                    TranslationConstants.PROVIDER_LOCAL_AI to "Local AI",
                    TranslationConstants.PROVIDER_ML_KIT to "Google ML Kit",
                )

                NormalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppText(
                            text = stringResource(R.string.batch_translation_provider_label),
                            style = LegadoTheme.typography.labelMedium,
                            color = LegadoTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            providers.forEach { (value, label) ->
                                FilterChip(
                                    selected = state.selectedProvider == value,
                                    onClick = { if (!isWorking) onIntent(BatchTranslationIntent.SelectProvider(value)) },
                                    enabled = !isWorking,
                                    label = { AppText(label) },
                                )
                            }
                        }
                    }
                }
            }

            // Chapter Range Selection
            item(key = "range_select") {
                NormalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = stringResource(R.string.batch_translation_all_chapters),
                                style = LegadoTheme.typography.bodyMedium,
                            )
                            Switch(
                                checked = state.allChapters,
                                onCheckedChange = { if (!isWorking) onIntent(BatchTranslationIntent.ToggleAllChapters(it)) },
                                enabled = !isWorking,
                            )
                        }

                        if (!state.allChapters) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OutlinedTextField(
                                    value = (state.startChapterIndex + 1).toString(),
                                    onValueChange = {
                                        val idx = it.toIntOrNull()?.let { v -> v - 1 } ?: 0
                                        onIntent(BatchTranslationIntent.ChangeStartIndex(idx))
                                    },
                                    label = { AppText(stringResource(R.string.batch_translation_range_start)) },
                                    enabled = !isWorking,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = (state.endChapterIndex + 1).toString(),
                                    onValueChange = {
                                        val idx = it.toIntOrNull()?.let { v -> v - 1 } ?: state.totalChaptersInBook - 1
                                        onIntent(BatchTranslationIntent.ChangeEndIndex(idx))
                                    },
                                    label = { AppText(stringResource(R.string.batch_translation_range_end)) },
                                    enabled = !isWorking,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Progress Status Card
            if (state.coordinatorState.totalChapters > 0 || isWorking) {
                item(key = "progress_card") {
                    val coord = state.coordinatorState
                    val progressPercent = if (coord.totalChapters > 0) {
                        ((coord.completedChapters.toFloat() / coord.totalChapters) * 100).toInt()
                    } else 0

                    NormalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppText(
                                    text = when (coord.status) {
                                        BatchTranslationStatus.RUNNING -> stringResource(R.string.batch_translation_status_running)
                                        BatchTranslationStatus.PAUSED -> stringResource(R.string.batch_translation_status_paused)
                                        BatchTranslationStatus.COMPLETED -> stringResource(R.string.batch_translation_status_completed)
                                        BatchTranslationStatus.CANCELLED -> stringResource(R.string.batch_translation_status_cancelled)
                                        BatchTranslationStatus.IDLE -> stringResource(R.string.batch_translation_status_idle)
                                    },
                                    style = LegadoTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when (coord.status) {
                                        BatchTranslationStatus.RUNNING -> LegadoTheme.colorScheme.primary
                                        BatchTranslationStatus.COMPLETED -> LegadoTheme.colorScheme.primary
                                        BatchTranslationStatus.PAUSED -> LegadoTheme.colorScheme.tertiary
                                        else -> LegadoTheme.colorScheme.onSurface
                                    },
                                )
                                AppText(
                                    text = "$progressPercent%",
                                    style = LegadoTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            LinearProgressIndicator(
                                progress = { if (coord.totalChapters > 0) coord.completedChapters.toFloat() / coord.totalChapters else 0f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )

                            if (coord.currentChapterTitle.isNotBlank()) {
                                AppText(
                                    text = "Đang dịch: ${coord.currentChapterTitle}",
                                    style = LegadoTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                AppText(
                                    text = "Đã hoàn thành: ${coord.completedChapters}/${coord.totalChapters}",
                                    style = LegadoTheme.typography.bodySmall,
                                )
                                if (coord.skippedChapters > 0) {
                                    AppText(
                                        text = "Từ cache: ${coord.skippedChapters}",
                                        style = LegadoTheme.typography.bodySmall,
                                        color = LegadoTheme.colorScheme.primary,
                                    )
                                }
                                if (coord.failedChapters > 0) {
                                    AppText(
                                        text = "Lỗi: ${coord.failedChapters}",
                                        style = LegadoTheme.typography.bodySmall,
                                        color = LegadoTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons
            item(key = "actions") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!isWorking) {
                        Button(
                            onClick = { onIntent(BatchTranslationIntent.Start) },
                            enabled = state.selectedBookUrl.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            AppText(stringResource(R.string.batch_translation_start_btn))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isRunning) {
                                OutlinedButton(
                                    onClick = { onIntent(BatchTranslationIntent.Pause) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.Pause, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    AppText(stringResource(R.string.batch_translation_pause_btn))
                                }
                            } else {
                                Button(
                                    onClick = { onIntent(BatchTranslationIntent.Resume) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    AppText(stringResource(R.string.batch_translation_resume_btn))
                                }
                            }

                            Button(
                                onClick = { onIntent(BatchTranslationIntent.Cancel) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LegadoTheme.colorScheme.error,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                AppText(stringResource(R.string.batch_translation_cancel_btn))
                            }
                        }
                    }

                }
            }

            // Export Section
            item(key = "export_card") {
                NormalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Default.FileDownload,
                                contentDescription = null,
                                tint = LegadoTheme.colorScheme.primary,
                            )
                            AppText(
                                text = stringResource(R.string.batch_translation_export_ebook),
                                style = LegadoTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        AppText(
                            text = "Định dạng xuất (Khóa chặt với provider: ${state.selectedProvider}):",
                            style = LegadoTheme.typography.labelMedium,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.exportFormats.forEach { fmt ->
                                FilterChip(
                                    selected = state.exportFormat.equals(fmt, ignoreCase = true),
                                    onClick = { onIntent(BatchTranslationIntent.SelectExportFormat(fmt)) },
                                    label = {
                                        AppText(
                                            text = fmt.uppercase(),
                                            style = LegadoTheme.typography.labelMedium,
                                        )
                                    },
                                )
                            }
                        }

                        Button(
                            onClick = { onIntent(BatchTranslationIntent.ExportEbook) },
                            enabled = !state.isExporting && state.selectedBookUrl.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = LegadoTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.FileDownload, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            AppText("Xuất Ebook ${state.exportFormat.uppercase()}")
                        }
                    }
                }
            }
        }
    }
}
