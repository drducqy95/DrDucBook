package io.legado.app.ui.config.tts.replace

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import io.legado.app.help.text.TtsPacingSuggester
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.data.entities.TtsWordReplace
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.card.SettingCard
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel

@Composable
fun TtsWordReplaceRouteScreen(
    onBack: () -> Unit,
    viewModel: TtsWordReplaceViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is TtsWordReplaceEffect.ShowToast -> context.toastOnUi(effect.message)
            }
        }
    }

    TtsWordReplaceScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onBack = onBack,
    )
}

@Composable
fun TtsWordReplaceScreen(
    state: TtsWordReplaceUiState,
    onIntent: (TtsWordReplaceIntent) -> Unit,
    onBack: () -> Unit,
) {
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onIntent(TtsWordReplaceIntent.ImportRulesFromUri(uri))
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onIntent(TtsWordReplaceIntent.ExportRulesToUri(uri))
        }
    }

    AppScaffold(
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = "Từ điển phát âm & Lọc rác",
                scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior(),
                navigationIcon = { TopBarNavigationButton(onBack) },
                actions = {
                    TopBarActionButton(
                        imageVector = Icons.Default.FileUpload,
                        contentDescription = "Nhập từ điển (JSON/TXT/MD)",
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                    )
                    TopBarActionButton(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Xuất JSON",
                        onClick = { exportLauncher.launch("tts_rules_${System.currentTimeMillis()}.json") },
                    )
                    TopBarActionButton(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Khôi phục mặc định",
                        onClick = { onIntent(TtsWordReplaceIntent.RequestResetToDefault) },
                    )
                    TopBarActionButton(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Thêm quy tắc",
                        onClick = { onIntent(TtsWordReplaceIntent.OpenAddRuleDialog) },
                    )
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onIntent(TtsWordReplaceIntent.OpenAddRuleDialog) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Thêm quy tắc mới")
            }
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            // Search Bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { onIntent(TtsWordReplaceIntent.UpdateSearchQuery(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Tìm kiếm quy tắc, từ gốc, thay thế...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Tìm kiếm") },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onIntent(TtsWordReplaceIntent.UpdateSearchQuery("")) }) {
                            Icon(Icons.Default.Clear, contentDescription = "Xóa tìm kiếm")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
            )

            // Category Chips Row
            if (state.availableGroups.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.availableGroups.forEach { group ->
                        FilterChip(
                            selected = state.selectedGroup == group,
                            onClick = { onIntent(TtsWordReplaceIntent.SelectGroup(group)) },
                            label = { Text(group) },
                        )
                    }
                }
            }

            // Rules List
            if (state.filteredRules.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Không tìm thấy quy tắc phát âm phù hợp",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = state.filteredRules,
                        key = { it.id },
                    ) { rule ->
                        TtsWordReplaceItemCard(
                            rule = rule,
                            onToggle = { enabled ->
                                onIntent(TtsWordReplaceIntent.ToggleRule(rule.id, enabled))
                            },
                            onEdit = {
                                onIntent(TtsWordReplaceIntent.OpenEditRuleDialog(rule))
                            },
                            onDelete = {
                                onIntent(TtsWordReplaceIntent.RequestDeleteRule(rule))
                            },
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Dialog
    if (state.editingRule != null) {
        RuleEditDialog(
            initialRule = state.editingRule,
            isNew = state.isNewRule,
            previewSample = state.previewSampleText,
            previewResult = state.previewResultText,
            onDismiss = { onIntent(TtsWordReplaceIntent.DismissRuleDialog) },
            onSave = { onIntent(TtsWordReplaceIntent.SaveRule(it)) },
            onSampleChange = { onIntent(TtsWordReplaceIntent.UpdatePreviewSample(it)) },
        )
    }

    // Confirm Delete Dialog
    if (state.deleteConfirmRule != null) {
        AppAlertDialog(
            show = true,
            onDismissRequest = { onIntent(TtsWordReplaceIntent.DismissDeleteConfirm) },
            title = "Xóa quy tắc",
            text = "Bạn có chắc chắn muốn xóa quy tắc \"${state.deleteConfirmRule.ruleName}\"?",
            confirmText = "Xóa",
            onConfirm = { onIntent(TtsWordReplaceIntent.ConfirmDeleteRule) },
            dismissText = "Hủy",
            onDismiss = { onIntent(TtsWordReplaceIntent.DismissDeleteConfirm) },
        )
    }

    // Confirm Reset Dialog
    if (state.showResetConfirmDialog) {
        AppAlertDialog(
            show = true,
            onDismissRequest = { onIntent(TtsWordReplaceIntent.DismissResetConfirm) },
            title = "Khôi phục mặc định",
            text = "Khôi phục toàn bộ danh sách quy tắc phát âm và lọc rác về bộ mặc định tiếng Việt chuẩn?",
            confirmText = "Khôi phục",
            onConfirm = { onIntent(TtsWordReplaceIntent.ConfirmResetToDefault) },
            dismissText = "Hủy",
            onDismiss = { onIntent(TtsWordReplaceIntent.DismissResetConfirm) },
        )
    }
}

@Composable
private fun TtsWordReplaceItemCard(
    rule: TtsWordReplace,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    SettingCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            // Header: Name, Group badge, Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = rule.ruleName.ifBlank { "Quy tắc không tên" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    rule.group?.takeIf { it.isNotBlank() }?.let { groupName ->
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = groupName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (rule.isRegex) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = "Regex",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Body: Pattern & Replacement
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Gốc: ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = rule.pattern,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Đọc thành: ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (rule.replacement.isEmpty()) "(Xóa bỏ / Lọc rác)" else rule.replacement,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (rule.replacement.isEmpty()) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Footer: Edit & Delete buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Sửa quy tắc",
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Xóa quy tắc",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleEditDialog(
    initialRule: TtsWordReplace,
    isNew: Boolean,
    previewSample: String,
    previewResult: String,
    onDismiss: () -> Unit,
    onSave: (TtsWordReplace) -> Unit,
    onSampleChange: (String) -> Unit,
) {
    var selectedCategory by remember {
        mutableStateOf(
            when (initialRule.group) {
                "Viết tắt VN" -> TtsPacingSuggester.RuleWizardCategory.VIETNAMESE_ABBR
                "Đánh vần EN" -> TtsPacingSuggester.RuleWizardCategory.INITIALISM_EN
                "Đọc từ (Acronym)" -> TtsPacingSuggester.RuleWizardCategory.ACRONYM_EN
                "Đơn vị đo" -> TtsPacingSuggester.RuleWizardCategory.UNITS
                "Lọc rác" -> TtsPacingSuggester.RuleWizardCategory.TRASH_FILTER
                else -> TtsPacingSuggester.RuleWizardCategory.CUSTOM
            }
        )
    }

    var ruleName by remember { mutableStateOf(initialRule.ruleName) }
    var group by remember { mutableStateOf(initialRule.group ?: "Tùy chỉnh") }
    var pattern by remember { mutableStateOf(initialRule.pattern) }
    var replacement by remember { mutableStateOf(initialRule.replacement) }
    var isRegex by remember { mutableStateOf(initialRule.isRegex) }
    var isEnabled by remember { mutableStateOf(initialRule.isEnabled) }

    val acronymCandidate = remember(pattern) {
        val clean = pattern.removePrefix("(?i)").removePrefix("""\b""").removeSuffix("""\b""").trim()
        if (TtsPacingSuggester.isAcronymCandidate(clean)) clean else null
    }

    AppAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = if (isNew) "Thêm quy tắc phát âm (Form Wizard)" else "Chỉnh sửa quy tắc",
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Form Wizard Template Selector
                Text(
                    text = "Mẫu quy tắc (Wizard):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TtsPacingSuggester.RuleWizardCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = (selectedCategory == cat),
                            onClick = {
                                selectedCategory = cat
                                group = cat.defaultGroup
                                val generated = TtsPacingSuggester.createWizardRule(cat, pattern, replacement)
                                if (generated.pattern.isNotBlank()) pattern = generated.pattern
                                if (generated.replacement.isNotBlank()) replacement = generated.replacement
                                if (generated.ruleName.isNotBlank()) ruleName = generated.ruleName
                                isRegex = generated.isRegex
                                onSampleChange(previewSample)
                            },
                            label = { Text(cat.title, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                // Initialism Assist Chip if acronym candidate detected
                if (acronymCandidate != null) {
                    val pacingSuggestion = remember(acronymCandidate) {
                        TtsPacingSuggester.suggestInitialismPacing(acronymCandidate)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gợi ý đánh vần: $pacingSuggestion",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "Đệm khoảng lặng _ chuẩn Piper",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                )
                            }
                            IconButton(
                                onClick = {
                                    replacement = pacingSuggestion
                                    group = "Đánh vần EN"
                                    isRegex = true
                                    pattern = TtsPacingSuggester.formatWordBoundaryPattern(acronymCandidate, caseInsensitive = true)
                                    ruleName = "$acronymCandidate -> $pacingSuggestion"
                                    onSampleChange(previewSample)
                                },
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "Áp dụng gợi ý",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = ruleName,
                    onValueChange = { ruleName = it },
                    label = { Text("Tên quy tắc (ví dụ: API -> Ây _ Pi _ Ai)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = { Text("Nhóm (Lọc rác, Viết tắt VN, Đánh vần EN...)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                OutlinedTextField(
                    value = pattern,
                    onValueChange = {
                        pattern = it
                        onSampleChange(previewSample)
                    },
                    label = { Text("Cụm từ gốc (Pattern)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                OutlinedTextField(
                    value = replacement,
                    onValueChange = {
                        replacement = it
                        onSampleChange(previewSample)
                    },
                    label = { Text("Thay thế bằng (Để trống nếu muốn xóa)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Dùng biểu thức chính quy (Regex)",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = isRegex,
                        onCheckedChange = {
                            isRegex = it
                            onSampleChange(previewSample)
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Kích hoạt quy tắc",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it },
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Real-time Preview Section
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Thử nghiệm trực tiếp:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = previewSample,
                            onValueChange = onSampleChange,
                            label = { Text("Câu văn mẫu") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Kết quả sau xử lý:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = previewResult.ifEmpty { "(Không thay đổi)" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmText = "Lưu",
        onConfirm = {
            onSave(
                initialRule.copy(
                    ruleName = ruleName.trim(),
                    group = group.trim(),
                    pattern = pattern.trim(),
                    replacement = replacement,
                    isRegex = isRegex,
                    isEnabled = isEnabled,
                )
            )
        },
        dismissText = "Hủy",
        onDismiss = onDismiss,
    )
}
