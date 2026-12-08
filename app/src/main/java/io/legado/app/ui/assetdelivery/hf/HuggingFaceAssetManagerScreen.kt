package io.legado.app.ui.assetdelivery.hf

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.domain.model.asset.AssetPackageCategory
import io.legado.app.domain.model.asset.HuggingFacePackageInfo
import io.legado.app.domain.model.asset.HuggingFacePackageStatus
import io.legado.app.ui.config.translation.mlkit.MlKitModelsDialogHost
import io.legado.app.ui.config.translation.mlkit.MlKitModelsEffect
import io.legado.app.ui.config.translation.mlkit.MlKitModelsListContent
import io.legado.app.ui.config.translation.mlkit.MlKitModelsViewModel
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.tabRow.AppTabRow
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel

private data class HubTabItem(val key: String, val title: String)

private val HUB_TABS = listOf(
    HubTabItem("ALL", "Tất cả"),
    HubTabItem("TTS", "Giọng đọc (TTS)"),
    HubTabItem("TRANSLATION", "Dịch & Từ điển"),
    HubTabItem("LOCAL_AI", "Local AI (GGUF)"),
    HubTabItem("ML_KIT", "Google ML Kit"),
    HubTabItem("OCR", "OCR & ASR"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HuggingFaceAssetManagerScreen(
    state: HuggingFaceAssetUiState,
    onIntent: (HuggingFaceAssetIntent) -> Unit,
    effects: Flow<HuggingFaceAssetEffect>,
    onBack: () -> Unit,
    initialCategory: String? = null,
    mlKitViewModel: MlKitModelsViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    val initialIndex = remember(initialCategory) {
        val targetKey = when (initialCategory?.uppercase()) {
            "TTS" -> "TTS"
            "TRANSLATION", "NMT", "TRANSLATION_DICT" -> "TRANSLATION"
            "LOCAL_AI" -> "LOCAL_AI"
            "ML_KIT" -> "ML_KIT"
            "OCR", "ASR", "OCR_ASR" -> "OCR"
            else -> "ALL"
        }
        val idx = HUB_TABS.indexOfFirst { it.key == targetKey }
        if (idx >= 0) idx else 0
    }

    var selectedTabIndex by remember { mutableIntStateOf(initialIndex) }
    val currentTab = HUB_TABS.getOrElse(selectedTabIndex) { HUB_TABS[0] }

    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is HuggingFaceAssetEffect.ShowToast -> context.toastOnUi(effect.message)
            }
        }
    }

    val mlKitState by mlKitViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(mlKitViewModel) {
        mlKitViewModel.effects.collectLatest { effect ->
            when (effect) {
                is MlKitModelsEffect.ShowMessage -> context.toastOnUi(effect.message)
            }
        }
    }

    AppScaffold(
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = "Gói dữ liệu ngoại tuyến",
                scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior(),
                navigationIcon = { TopBarNavigationButton(onBack) },
                actions = {
                    TopBarActionButton(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Làm mới danh mục",
                        onClick = {
                            if (currentTab.key == "ML_KIT") {
                                mlKitViewModel.onIntent(io.legado.app.ui.config.translation.mlkit.MlKitModelsIntent.Refresh)
                            } else {
                                onIntent(HuggingFaceAssetIntent.LoadManifest)
                            }
                        },
                    )
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding()),
        ) {
            // Category Tab Bar
            AppTabRow(
                tabTitles = HUB_TABS.map { it.title },
                selectedTabIndex = selectedTabIndex,
                onTabSelected = { selectedTabIndex = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                isScrollable = true,
            )

            if (currentTab.key == "ML_KIT") {
                // Integrated Google ML Kit Language Models View
                MlKitModelsListContent(
                    state = mlKitState,
                    onIntent = mlKitViewModel::onIntent,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                )
            } else {
                // Hugging Face Assets View
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = adaptiveContentPadding(
                        top = 8.dp,
                        bottom = 120.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Group 1: Hugging Face Repository Config
                    item(key = "hf_repo_config") {
                        SplicedColumnGroup(title = "Kho Lưu Trữ Hugging Face Hub (Cá Nhân / Mặc Định)") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.repo.ifBlank { "Drduc/Legadofork" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val tokenDisplay = if (state.token.isNotBlank()) "Đã cấu hình Token cá nhân (Private): ****" else "Kho công khai (Public)"
                                        Text(
                                            text = tokenDisplay,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onIntent(HuggingFaceAssetIntent.ShowRepoDialog(true)) }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Sửa cấu hình kho",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Group 2: Packages by Category (Filtered by selected tab)
                    val allCategories = listOf(
                        AssetPackageCategory.LOCAL_AI to "🧠 Mô Hình Ngôn Ngữ Cục Bộ (Local AI GGUF)",
                        AssetPackageCategory.TTS to "🗣️ Giọng Đọc AI & Piper (Đã Tối Ưu, Lọc Trùng Lặp)",
                        AssetPackageCategory.TRANSLATION_DICT to "📖 Từ Điển Dịch Nhanh (QuickTranslator)",
                        AssetPackageCategory.NMT to "🌐 Dịch Máy NMT Offline (EnViT5, Hachimi)",
                        AssetPackageCategory.ASR to "🎙️ Nhận Dạng Giọng Nói (SenseVoice ASR)",
                        AssetPackageCategory.OCR to "🔍 Nhận Diện Chữ Truyện Tranh (PaddleOCR)",
                    )

                    val activeCategories = when (currentTab.key) {
                        "TTS" -> allCategories.filter { it.first == AssetPackageCategory.TTS }
                        "TRANSLATION" -> allCategories.filter { it.first == AssetPackageCategory.TRANSLATION_DICT || it.first == AssetPackageCategory.NMT }
                        "LOCAL_AI" -> allCategories.filter { it.first == AssetPackageCategory.LOCAL_AI }
                        "OCR" -> allCategories.filter { it.first == AssetPackageCategory.OCR || it.first == AssetPackageCategory.ASR }
                        else -> allCategories
                    }

                    for ((category, title) in activeCategories) {
                        val catPackages = state.packages.filter { it.category == category }
                        if (catPackages.isNotEmpty()) {
                            item(key = "cat_${category.name}") {
                                SplicedColumnGroup(title = title) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        catPackages.forEachIndexed { index, pkg ->
                                            val status = state.statuses[pkg.id] ?: HuggingFacePackageStatus.NotDownloaded
                                            HuggingFacePackageItem(
                                                pkg = pkg,
                                                status = status,
                                                onDownload = { onIntent(HuggingFaceAssetIntent.DownloadPackage(pkg)) },
                                                onDelete = { onIntent(HuggingFaceAssetIntent.ShowDeleteConfirmDialog(pkg)) },
                                            )
                                            if (index < catPackages.size - 1) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }

    // Google ML Kit Dialog Host
    MlKitModelsDialogHost(
        dialog = mlKitState.dialog,
        onIntent = mlKitViewModel::onIntent,
    )

    // Dialog: Edit Repo Config
    when (val dialog = state.activeDialog) {
        is HuggingFaceAssetDialog.EditRepoConfig -> {
            EditRepoConfigDialog(
                initialRepo = dialog.repo,
                initialToken = dialog.token,
                onSave = { repo, token -> onIntent(HuggingFaceAssetIntent.SaveRepoConfig(repo, token)) },
                onDismiss = { onIntent(HuggingFaceAssetIntent.DismissDialog) },
            )
        }
        is HuggingFaceAssetDialog.ConfirmDelete -> {
            ConfirmDeleteDialog(
                packageInfo = dialog.packageInfo,
                onConfirm = { onIntent(HuggingFaceAssetIntent.DeletePackage(dialog.packageInfo)) },
                onDismiss = { onIntent(HuggingFaceAssetIntent.DismissDialog) },
            )
        }
        null -> Unit
    }
}

@Composable
private fun HuggingFacePackageItem(
    pkg: HuggingFacePackageInfo,
    status: HuggingFacePackageStatus,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pkg.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                val compMB = "%.1f".format(pkg.sizeBytes / 1024f / 1024f)
                val uncompMB = "%.1f".format(pkg.uncompressedSizeBytes / 1024f / 1024f)
                Text(
                    text = "${pkg.description} • Tải: $compMB MB / Cài: $uncompMB MB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            when (status) {
                is HuggingFacePackageStatus.Installed -> {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Xóa",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                is HuggingFacePackageStatus.UpdateAvailable -> {
                    Button(onClick = onDownload) {
                        Text("Cập nhật")
                    }
                }
                is HuggingFacePackageStatus.Downloading -> {
                    Text(
                        text = "${(status.percent * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                is HuggingFacePackageStatus.Extracting -> {
                    Text(
                        text = "Giải nén...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                else -> {
                    Button(onClick = onDownload) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Tải",
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        Text("Tải")
                    }
                }
            }
        }

        if (status is HuggingFacePackageStatus.Downloading) {
            Spacer(modifier = Modifier.height(8.dp))
            val speedMB = "%.2f".format(status.speedBytesPerSec / 1024f / 1024f)
            val downloadedMB = "%.1f".format(status.bytesDownloaded / 1024f / 1024f)
            val totalMB = "%.1f".format(status.totalBytes / 1024f / 1024f)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "$downloadedMB / $totalMB MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                Text(
                    text = "$speedMB MB/s",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { status.percent },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EditRepoConfigDialog(
    initialRepo: String,
    initialToken: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var repo by remember { mutableStateOf(initialRepo) }
    val initialHasToken = initialToken.isNotBlank()
    var tokenInput by remember { mutableStateOf(if (initialHasToken) "****" else "") }
    var tokenModified by remember { mutableStateOf(false) }

    val realClipboard = LocalClipboardManager.current
    val antiCopyClipboard = remember(realClipboard) {
        object : ClipboardManager {
            override fun getText(): AnnotatedString? = realClipboard.getText()
            override fun setText(annotatedString: AnnotatedString) {
                realClipboard.setText(AnnotatedString("****"))
            }
            override fun hasText(): Boolean = realClipboard.hasText()
        }
    }

    AppAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = "Cấu Hình Kho Hugging Face Hub",
        content = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Nhập thông tin kho Dataset trên Hugging Face chứa các tệp gói nạp động của bạn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = repo,
                    onValueChange = { repo = it },
                    label = { Text("Dataset Repo (user/repo)") },
                    placeholder = { Text("Drduc/Legadofork") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                CompositionLocalProvider(LocalClipboardManager provides antiCopyClipboard) {
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = {
                            tokenInput = it
                            tokenModified = true
                        },
                        label = { Text("User Access Token (tùy chọn)") },
                        placeholder = { Text(if (initialHasToken) "****" else "hf_xxxxxxxxxxxxxx") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation('*'),
                        trailingIcon = {
                            if (tokenInput.isNotBlank()) {
                                IconButton(onClick = {
                                    tokenInput = ""
                                    tokenModified = true
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Xóa token",
                                        tint = MaterialTheme.colorScheme.outline,
                                    )
                                }
                            }
                        },
                        supportingText = {
                            Text(
                                text = if (initialHasToken && !tokenModified) {
                                    "Đã lưu token (hiển thị ****, chống copy). Nhập token mới hoặc bấm thùng rác để xóa."
                                } else if (tokenInput.isNotBlank()) {
                                    "Token được bảo vệ (chỉ copy dạng ****)"
                                } else {
                                    "Để trống nếu sử dụng kho công khai (Public dataset)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmText = "Lưu & Kết nối",
        onConfirm = {
            val finalToken = when {
                !tokenModified -> initialToken
                tokenInput == "****" -> initialToken
                else -> tokenInput.trim()
            }
            onSave(repo, finalToken)
        },
        dismissText = "Hủy",
        onDismiss = onDismiss,
    )
}

@Composable
private fun ConfirmDeleteDialog(
    packageInfo: HuggingFacePackageInfo,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = "Xác Nhận Xóa Gói Tài Nguyên",
        content = {
            Text(
                text = "Bạn có chắc chắn muốn xóa '${packageInfo.title}'? Các tệp mô hình sẽ được dọn sạch khỏi bộ nhớ máy và có thể tải lại bất kỳ lúc nào từ Hugging Face Hub.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmText = "Xóa Ngay",
        onConfirm = onConfirm,
        dismissText = "Hủy",
        onDismiss = onDismiss,
    )
}
