package io.legado.app.ui.book.entity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drducbook.app.R
import io.legado.app.domain.model.EntityAnalysisRange
import io.legado.app.domain.model.EntityAnalysisRangeType
import io.legado.app.domain.model.EntityCategory
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.menuItem.RoundDropdownMenu
import io.legado.app.ui.widget.components.menuItem.RoundDropdownMenuItem
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun EntityAnalyzerRouteScreen(
    bookUrl: String,
    onBack: () -> Unit,
    viewModel: EntityAnalyzerViewModel = koinViewModel(
        key = "EntityAnalyzer:$bookUrl",
        parameters = { parametersOf(bookUrl) },
    ),
) {
    EntityAnalyzerScreen(
        state = viewModel.uiState.collectAsStateWithLifecycle().value,
        effects = viewModel.effects,
        onIntent = viewModel::onIntent,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntityAnalyzerScreen(
    state: EntityAnalyzerUiState,
    effects: Flow<EntityAnalyzerEffect>,
    onIntent: (EntityAnalyzerIntent) -> Unit,
    onBack: () -> Unit,
) {
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()

    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is EntityAnalyzerEffect.ShowMessage -> {
                    val message = effect.count?.let {
                        resources.getString(effect.messageRes, it)
                    } ?: resources.getString(effect.messageRes)
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    AppScaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.entity_analyzer_title),
                subtitle = state.bookName.ifBlank {
                    stringResource(R.string.entity_analyzer_downloaded_only)
                },
                scrollBehavior = scrollBehavior,
                navigationIcon = { TopBarNavigationButton(onClick = onBack) },
                actions = {
                    if (state.aiEnrichAvailable && !state.analyzing && !state.aiEnriching) {
                        TopBarActionButton(
                            onClick = { onIntent(EntityAnalyzerIntent.EnrichWithAi) },
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = stringResource(R.string.entity_analyzer_ai_enrich),
                        )
                    }
                    TopBarActionButton(
                        onClick = { onIntent(EntityAnalyzerIntent.Analyze) },
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.entity_analyzer_analyze_again),
                    )
                },
            )
        },
        bottomBar = {
            Surface(
                color = LegadoTheme.colorScheme.surfaceContainer,
                tonalElevation = 3.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val allSelected = state.selectedCount == state.candidateCount && state.candidateCount > 0
                    OutlinedButton(
                        onClick = {
                            if (allSelected) {
                                onIntent(EntityAnalyzerIntent.ClearSelection)
                            } else {
                                onIntent(EntityAnalyzerIntent.SelectAll)
                            }
                        },
                        enabled = state.candidateCount > 0 && !state.importing,
                        modifier = Modifier.weight(1f),
                    ) {
                        AppText(
                            if (allSelected) {
                                stringResource(R.string.entity_analyzer_clear_selection)
                            } else {
                                stringResource(R.string.entity_analyzer_select_all)
                            }
                        )
                    }
                    Button(
                        onClick = { onIntent(EntityAnalyzerIntent.RequestImport) },
                        enabled = state.selectedCount > 0 &&
                            !state.analyzing &&
                            !state.importing,
                        modifier = Modifier.weight(1.5f),
                    ) {
                        AppText(
                            if (state.importing) {
                                stringResource(R.string.entity_analyzer_importing)
                            } else {
                                stringResource(
                                    R.string.entity_analyzer_batch_import_btn,
                                    state.selectedCount,
                                )
                            }
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = adaptiveContentPadding(
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(contentType = "status") {
                AnalysisStatus(
                    state = state,
                    onIntent = onIntent,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            item(contentType = "filters") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { onIntent(EntityAnalyzerIntent.Search(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                        label = { AppText(stringResource(R.string.entity_analyzer_search)) },
                    )

                    // 9-Category filter chips row
                    val categoryScrollState = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(categoryScrollState),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = state.selectedCategory == null,
                            onClick = { onIntent(EntityAnalyzerIntent.SetCategoryFilter(null)) },
                            label = { AppText(stringResource(R.string.entity_analyzer_category_all)) },
                        )
                        EntityCategory.entries.forEach { category ->
                            FilterChip(
                                selected = state.selectedCategory == category,
                                onClick = {
                                    val newCategory = if (state.selectedCategory == category) null else category
                                    onIntent(EntityAnalyzerIntent.SetCategoryFilter(newCategory))
                                },
                                label = { AppText(category.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(category.badgeColor).copy(alpha = 0.2f),
                                    selectedLabelColor = Color(category.badgeColor),
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(
                            text = stringResource(
                                R.string.entity_analyzer_candidate_summary,
                                state.candidateCount,
                                state.selectedCount,
                            ),
                            style = LegadoTheme.typography.bodyMedium,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = { onIntent(EntityAnalyzerIntent.SelectVisible) },
                            enabled = state.candidates.isNotEmpty() && !state.importing,
                        ) {
                            AppText(stringResource(R.string.entity_analyzer_select_visible))
                        }
                    }
                }
            }

            if (!state.analyzing && state.candidates.isEmpty()) {
                item(contentType = "empty") {
                    AppText(
                        text = state.errorRes?.let { stringResource(it) }
                            ?: stringResource(R.string.entity_analyzer_no_candidates),
                        modifier = Modifier.padding(24.dp),
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(
                items = state.candidates,
                key = EntityCandidateUi::raw,
                contentType = { "candidate" },
            ) { candidate ->
                CandidateRow(
                    candidate = candidate,
                    onToggle = {
                        onIntent(EntityAnalyzerIntent.ToggleCandidate(candidate.raw))
                    },
                    onRemove = {
                        onIntent(EntityAnalyzerIntent.RemoveCandidate(candidate.raw))
                    },
                    onUpdateTarget = { newTarget ->
                        onIntent(EntityAnalyzerIntent.UpdateCandidateTarget(candidate.raw, newTarget))
                    },
                    onUpdateCategory = { newCategory ->
                        onIntent(EntityAnalyzerIntent.UpdateCandidateCategory(candidate.raw, newCategory))
                    },
                    onRequestSuggestion = { raw, provider ->
                        onIntent(EntityAnalyzerIntent.RequestCandidateSuggestion(raw, provider))
                    },
                    onApplySuggestion = { text ->
                        onIntent(EntityAnalyzerIntent.ApplyCandidateSuggestion(candidate.raw, text))
                    },
                    onEdit = {
                        onIntent(EntityAnalyzerIntent.EditCandidate(candidate.raw))
                    },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
    }

    EntityAnalyzerDialogs(state.dialog, onIntent)
}

@Composable
private fun AnalysisStatus(
    state: EntityAnalyzerUiState,
    onIntent: (EntityAnalyzerIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = LegadoTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(
                text = stringResource(R.string.entity_analyzer_downloaded_only),
                style = LegadoTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )

            // Engine Mode Selection (Tier 1 DrDuc MiniRBT NER vs Tier 2 Qwen/RWKV)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EntityAnalysisEngineMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.engineMode == mode,
                        onClick = {
                            if (!state.analyzing) {
                                onIntent(EntityAnalyzerIntent.SetEngineMode(mode))
                            }
                        },
                        label = { AppText(mode.label) },
                    )
                }
            }

            // Chapter range selection chips
            val rangeScrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rangeScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    EntityAnalysisRangeType.CHAPTERS_10 to stringResource(R.string.entity_analyzer_range_10),
                    EntityAnalysisRangeType.CHAPTERS_20 to stringResource(R.string.entity_analyzer_range_20),
                    EntityAnalysisRangeType.CHAPTERS_50 to stringResource(R.string.entity_analyzer_range_50),
                    EntityAnalysisRangeType.CHAPTERS_100 to stringResource(R.string.entity_analyzer_range_100),
                    EntityAnalysisRangeType.ALL to stringResource(R.string.entity_analyzer_range_all),
                ).forEach { (rangeType, label) ->
                    FilterChip(
                        selected = state.range.type == rangeType,
                        onClick = {
                            if (!state.analyzing) {
                                onIntent(
                                    EntityAnalyzerIntent.SetRange(
                                        EntityAnalysisRange(
                                            type = rangeType,
                                            chapterCount = when (rangeType) {
                                                EntityAnalysisRangeType.CHAPTERS_10 -> 10
                                                EntityAnalysisRangeType.CHAPTERS_20 -> 20
                                                EntityAnalysisRangeType.CHAPTERS_50 -> 50
                                                EntityAnalysisRangeType.CHAPTERS_100 -> 100
                                                else -> Int.MAX_VALUE
                                            }
                                        )
                                    )
                                )
                            }
                        },
                        label = { AppText(label) },
                    )
                }
            }

            if (state.analyzing) {
                val progress = if (state.targetChapterCount > 0) {
                    state.scannedChapters.toFloat() / state.targetChapterCount.toFloat()
                } else {
                    0f
                }
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(
                        text = if (state.currentChapterTitle.isNotBlank()) {
                            "Đang quét: ${state.currentChapterTitle} (${state.scannedChapters}/${state.targetChapterCount}) · ${state.trackedCandidates} ứng viên" +
                                (if (state.relationshipsCount > 0) " · ${state.relationshipsCount} quan hệ" else "")
                        } else {
                            stringResource(
                                R.string.entity_analyzer_progress,
                                state.scannedChapters,
                                state.targetChapterCount,
                                state.downloadedChapters,
                                state.trackedCandidates,
                            ) + (if (state.relationshipsCount > 0) " · ${state.relationshipsCount} quan hệ" else "")
                        },
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onIntent(EntityAnalyzerIntent.CancelAnalysis) }) {
                        AppText(stringResource(R.string.entity_analyzer_cancel))
                    }
                }
            } else {
                AppText(
                    text = stringResource(
                        R.string.entity_analyzer_progress,
                        state.scannedChapters,
                        state.totalChapters,
                        state.downloadedChapters,
                        state.trackedCandidates,
                    ) + (if (state.relationshipsCount > 0) " · ${state.relationshipsCount} quan hệ" else ""),
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
                if (state.aiEnriching) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        AppText(
                            text = stringResource(R.string.entity_analyzer_ai_enriching, state.aiEnrichProgress),
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onIntent(EntityAnalyzerIntent.CancelAiEnrich) }) {
                            AppText(stringResource(R.string.entity_analyzer_cancel))
                        }
                    }
                }
            }
        }
    }
}

private val PROVIDER_OPTIONS = listOf(
    TranslationConstants.PROVIDER_QUICK_TRANSLATOR to "Quick Translator",
    TranslationConstants.PROVIDER_HAN_VIET to "Hán Việt",
    TranslationConstants.PROVIDER_APP_AI to "AI Provider",
    TranslationConstants.PROVIDER_LOCAL_AI to "Local AI",
    TranslationConstants.PROVIDER_GOOGLE to "Google Translate",
    TranslationConstants.PROVIDER_ML_KIT to "Google ML Kit",
)

@Composable
private fun CandidateRow(
    candidate: EntityCandidateUi,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
    onUpdateTarget: (String) -> Unit,
    onUpdateCategory: (EntityCategory) -> Unit,
    onRequestSuggestion: (String, String) -> Unit,
    onApplySuggestion: (String) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (candidate.selected) {
            LegadoTheme.colorScheme.secondaryContainer
        } else {
            LegadoTheme.colorScheme.surfaceContainerLow
        },
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AppText(
                        text = candidate.raw,
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    // Interactive Category Badge with Dropdown
                    var categoryMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(candidate.category.badgeColor).copy(alpha = 0.15f),
                            modifier = Modifier.clickable { categoryMenuExpanded = true },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                AppText(
                                    text = candidate.category.label,
                                    style = LegadoTheme.typography.labelSmall,
                                    color = Color(candidate.category.badgeColor),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = "Đổi phân loại",
                                    modifier = Modifier.size(16.dp),
                                    tint = Color(candidate.category.badgeColor),
                                )
                            }
                        }
                        RoundDropdownMenu(
                            expanded = categoryMenuExpanded,
                            onDismissRequest = { categoryMenuExpanded = false },
                        ) { dismiss ->
                            EntityCategory.entries.forEach { category ->
                                RoundDropdownMenuItem(
                                    text = category.label,
                                    color = Color(category.badgeColor),
                                    isSelected = candidate.category == category,
                                    onClick = {
                                        dismiss()
                                        onUpdateCategory(category)
                                    },
                                )
                            }
                        }
                    }
                    if (candidate.origin != "unknown" && candidate.origin != "han") {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LegadoTheme.colorScheme.primaryContainer,
                        ) {
                            AppText(
                                text = when (candidate.origin) {
                                    "japanese" -> "Nhật"
                                    "korean" -> "Hàn"
                                    "western" -> "Tây"
                                    else -> candidate.origin
                                },
                                style = LegadoTheme.typography.labelSmall,
                                color = LegadoTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            },
            supportingContent = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    if (candidate.hanViet.isNotBlank()) {
                        AppText(
                            text = "Hán-Việt: ${candidate.hanViet}",
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.primary,
                        )
                    }

                    // Direct inline target editing with Provider Translation dropdown button
                    OutlinedTextField(
                        value = candidate.target,
                        onValueChange = onUpdateTarget,
                        label = { AppText("Bản dịch") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (candidate.isSuggesting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .padding(end = 4.dp),
                                        strokeWidth = 2.dp,
                                    )
                                }
                                var suggestionMenuExpanded by remember { mutableStateOf(false) }
                                Box {
                                    IconButton(
                                        onClick = { suggestionMenuExpanded = true },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Translate,
                                            contentDescription = "Gợi ý dịch theo provider",
                                            modifier = Modifier.size(20.dp),
                                            tint = LegadoTheme.colorScheme.primary,
                                        )
                                    }
                                    RoundDropdownMenu(
                                        expanded = suggestionMenuExpanded,
                                        onDismissRequest = { suggestionMenuExpanded = false },
                                    ) { dismiss ->
                                        val availableSuggestions = buildList {
                                            if (candidate.hanViet.isNotBlank()) {
                                                add("Hán Việt" to candidate.hanViet)
                                            }
                                            candidate.suggestions.forEach {
                                                add(it.providerLabel to it.text)
                                            }
                                        }.distinctBy { it.second }

                                        if (availableSuggestions.isNotEmpty()) {
                                            RoundDropdownMenuItem(
                                                text = "— Đề xuất có sẵn —",
                                                isSelected = false,
                                                enabled = false,
                                                color = LegadoTheme.colorScheme.primary,
                                                trailingIcon = {},
                                                onClick = {},
                                            )
                                            availableSuggestions.forEach { (label, text) ->
                                                RoundDropdownMenuItem(
                                                    text = "$label: $text",
                                                    isSelected = candidate.target == text,
                                                    onClick = {
                                                        dismiss()
                                                        onApplySuggestion(text)
                                                    },
                                                )
                                            }
                                        }

                                        RoundDropdownMenuItem(
                                            text = "— Dịch theo Provider —",
                                            isSelected = false,
                                            enabled = false,
                                            color = LegadoTheme.colorScheme.primary,
                                            trailingIcon = {},
                                            onClick = {},
                                        )
                                        PROVIDER_OPTIONS.forEach { (provider, label) ->
                                            RoundDropdownMenuItem(
                                                text = label,
                                                isSelected = false,
                                                onClick = {
                                                    dismiss()
                                                    onRequestSuggestion(candidate.raw, provider)
                                                },
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = onEdit,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.entity_analyzer_edit),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        },
                    )

                    if (candidate.aiValid == false) {
                        FilterChip(
                            selected = false,
                            onClick = {},
                            label = { AppText(stringResource(R.string.entity_analyzer_false_positive)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = LegadoTheme.colorScheme.errorContainer,
                                labelColor = LegadoTheme.colorScheme.onErrorContainer,
                            ),
                        )
                    }
                    if (candidate.aiDescription.isNotBlank()) {
                        AppText(
                            text = candidate.aiDescription,
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AppText(
                        text = stringResource(
                            R.string.entity_analyzer_stats,
                            candidate.occurrences,
                            candidate.chapterCount,
                            candidate.firstChapterTitle,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                    AppText(
                        text = candidate.context,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )

                    if (candidate.relationships.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            candidate.relationships.forEach { rel ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = LegadoTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                ) {
                                    AppText(
                                        text = rel,
                                        style = LegadoTheme.typography.labelSmall,
                                        color = LegadoTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            leadingContent = {
                Checkbox(checked = candidate.selected, onCheckedChange = { onToggle() })
            },
            trailingContent = {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.entity_analyzer_remove_candidate),
                        tint = LegadoTheme.colorScheme.error,
                    )
                }
            },
        )
    }
}

@Composable
private fun EntityAnalyzerDialogs(
    dialog: EntityAnalyzerDialog?,
    onIntent: (EntityAnalyzerIntent) -> Unit,
) {
    when (dialog) {
        is EntityAnalyzerDialog.Edit -> {
            AppAlertDialog(
                show = true,
                onDismissRequest = { onIntent(EntityAnalyzerIntent.DismissDialog) },
                title = stringResource(R.string.entity_analyzer_edit_title, dialog.raw),
                confirmText = stringResource(R.string.entity_analyzer_save),
                onConfirm = { onIntent(EntityAnalyzerIntent.SaveEdit) },
                dismissText = stringResource(R.string.entity_analyzer_cancel),
                onDismiss = { onIntent(EntityAnalyzerIntent.DismissDialog) },
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = dialog.hanViet,
                            onValueChange = {
                                onIntent(EntityAnalyzerIntent.UpdateEditHanViet(it))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { AppText(stringResource(R.string.quick_dictionary_han_viet)) },
                        )
                        OutlinedTextField(
                            value = dialog.target,
                            onValueChange = {
                                onIntent(EntityAnalyzerIntent.UpdateEditTarget(it))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { AppText(stringResource(R.string.quick_dictionary_target)) },
                        )

                        AppText(
                            text = "Danh mục thực thể:",
                            style = LegadoTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val catScrollState = rememberScrollState()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(catScrollState),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            EntityCategory.entries.forEach { category ->
                                FilterChip(
                                    selected = dialog.category == category,
                                    onClick = {
                                        onIntent(EntityAnalyzerIntent.UpdateEditCategory(category))
                                    },
                                    label = { AppText(category.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(category.badgeColor).copy(alpha = 0.2f),
                                        selectedLabelColor = Color(category.badgeColor),
                                    ),
                                )
                            }
                        }

                        AppText(
                            text = "Loại từ điển:",
                            style = LegadoTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                QuickDictionaryType.NAME to R.string.entity_analyzer_type_name,
                                QuickDictionaryType.TERM to R.string.entity_analyzer_type_term,
                            ).forEach { (type, labelRes) ->
                                FilterChip(
                                    selected = dialog.type == type,
                                    onClick = {
                                        onIntent(EntityAnalyzerIntent.UpdateEditType(type))
                                    },
                                    label = { AppText(stringResource(labelRes)) },
                                )
                            }
                        }
                    }
                },
            )
        }

        is EntityAnalyzerDialog.ConfirmImport -> {
            AppAlertDialog(
                show = true,
                onDismissRequest = { onIntent(EntityAnalyzerIntent.DismissDialog) },
                title = stringResource(R.string.entity_analyzer_confirm_title),
                text = stringResource(R.string.entity_analyzer_confirm_text, dialog.count),
                confirmText = stringResource(R.string.entity_analyzer_confirm),
                onConfirm = { onIntent(EntityAnalyzerIntent.ConfirmImport) },
                dismissText = stringResource(R.string.entity_analyzer_cancel),
                onDismiss = { onIntent(EntityAnalyzerIntent.DismissDialog) },
            )
        }

        null -> Unit
    }
}
