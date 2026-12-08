package io.legado.app.ui.assetdelivery

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drducbook.app.R
import io.legado.app.domain.model.ExternalAssetCatalog
import io.legado.app.ui.config.translation.mlkit.MlKitModelsDialogHost
import io.legado.app.ui.config.translation.mlkit.MlKitModelsEffect
import io.legado.app.ui.config.translation.mlkit.MlKitModelsIntent
import io.legado.app.ui.config.translation.mlkit.MlKitModelsListContent
import io.legado.app.ui.config.translation.mlkit.MlKitModelsUiState
import io.legado.app.ui.config.translation.mlkit.MlKitModelsViewModel
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.model.ModelItemRow
import io.legado.app.ui.widget.components.model.ModelItemStatus
import io.legado.app.ui.widget.components.settingItem.SettingItem
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.openFileUri
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File

@Composable
fun AssetDeliveryRouteScreen(
    rawUri: String,
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    viewModel: AssetDeliveryViewModel = koinViewModel(
        key = "AssetDelivery:$rawUri",
        parameters = { parametersOf(rawUri) },
    ),
    mlKitViewModel: MlKitModelsViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val latestOnOpenAccount = rememberUpdatedState(onOpenAccount)
    val mlKitState by mlKitViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(mlKitViewModel) {
        mlKitViewModel.effects.collectLatest { effect ->
            when (effect) {
                is MlKitModelsEffect.ShowMessage -> context.toastOnUi(effect.message)
            }
        }
    }

    AssetDeliveryScreen(
        state = viewModel.uiState.collectAsStateWithLifecycle().value,
        effects = viewModel.effects,
        onIntent = viewModel::onIntent,
        onBack = onBack,
        onOpenFile = { path, mimeType ->
            context.openFileUri(Uri.fromFile(File(path)), mimeType)
        },
        onOpenAccount = { latestOnOpenAccount.value() },
        mlKitState = mlKitState,
        onMlKitIntent = mlKitViewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDeliveryScreen(
    state: AssetDeliveryUiState,
    effects: Flow<AssetDeliveryEffect>,
    onIntent: (AssetDeliveryIntent) -> Unit,
    onBack: () -> Unit,
    onOpenFile: (String, String?) -> Unit,
    onOpenAccount: () -> Unit,
    mlKitState: MlKitModelsUiState? = null,
    onMlKitIntent: ((MlKitModelsIntent) -> Unit)? = null,
) {
    val isTranslationCatalog = state.rawUri.contains(ExternalAssetCatalog.translationCatalogId) ||
        state.rawUri.contains("translation")
    var selectedCatalogTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()

    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is AssetDeliveryEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
                is AssetDeliveryEffect.OpenFile -> onOpenFile(effect.path, effect.mimeType)
                AssetDeliveryEffect.OpenAccount -> onOpenAccount()
            }
        }
    }

    AppScaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = state.title.ifBlank { stringResource(R.string.asset_delivery_title) },
                subtitle = if (isTranslationCatalog && selectedCatalogTab == 1) {
                    stringResource(R.string.mlkit_language_models)
                } else {
                    state.selectedItem?.displayName
                },
                scrollBehavior = scrollBehavior,
                navigationIcon = { TopBarNavigationButton(onClick = onBack) },
                actions = {
                    TopBarActionButton(
                        onClick = {
                            if (isTranslationCatalog && selectedCatalogTab == 1 && onMlKitIntent != null) {
                                onMlKitIntent(MlKitModelsIntent.Refresh)
                            } else {
                                onIntent(AssetDeliveryIntent.Refresh)
                            }
                        },
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.retry),
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!isTranslationCatalog || selectedCatalogTab == 0) {
                AssetDeliveryBottomBar(
                    state = state,
                    onIntent = onIntent,
                )
            }
        },
    ) { paddingValues ->
        if (isTranslationCatalog) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding()),
            ) {
                SecondaryTabRow(
                    selectedTabIndex = selectedCatalogTab,
                    containerColor = LegadoTheme.colorScheme.surface,
                    contentColor = LegadoTheme.colorScheme.primary,
                ) {
                    Tab(
                        selected = selectedCatalogTab == 0,
                        onClick = { selectedCatalogTab = 0 },
                        text = { Text(stringResource(R.string.translation_tab_nmt_models)) },
                    )
                    Tab(
                        selected = selectedCatalogTab == 1,
                        onClick = { selectedCatalogTab = 1 },
                        text = { Text(stringResource(R.string.translation_tab_mlkit_models)) },
                    )
                }

                if (selectedCatalogTab == 0) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = adaptiveContentPadding(
                            top = 12.dp,
                            bottom = paddingValues.calculateBottomPadding() + 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            AssetDeliveryStatusSection(
                                state = state,
                                onIntent = onIntent,
                            )
                        }
                        if (state.items.isNotEmpty()) {
                            item {
                                AppText(
                                    text = stringResource(R.string.asset_delivery_packages),
                                    style = LegadoTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            items(
                                items = state.items,
                                key = AssetDeliveryItemUi::id,
                            ) { item ->
                                val isSelected = item.id == state.selectedArtifactId
                                AssetDeliveryItemRow(
                                    item = item,
                                    selected = isSelected,
                                    enabled = !state.downloading && item.downloadable,
                                    isDownloading = isSelected && state.downloading,
                                    isDownloaded = isSelected && (state.imported || state.verified),
                                    progress = state.progressFraction(),
                                    onClick = {
                                        onIntent(AssetDeliveryIntent.SelectArtifact(item.id))
                                    },
                                    onDownload = {
                                        onIntent(AssetDeliveryIntent.SelectArtifact(item.id))
                                        onIntent(AssetDeliveryIntent.DownloadSelected)
                                    },
                                )
                            }

                            item {
                                ModelItemRow(
                                    title = stringResource(R.string.mlkit_language_models),
                                    badgeText = "ML",
                                    tags = listOf("Google", "Offline", "Multilingual"),
                                    subtitle = stringResource(R.string.mlkit_language_models_summary),
                                    status = ModelItemStatus.NOT_DOWNLOADED,
                                    onClick = { selectedCatalogTab = 1 },
                                )
                            }
                        }
                    }
                } else {
                    if (mlKitState != null && onMlKitIntent != null) {
                        MlKitModelsListContent(
                            state = mlKitState,
                            onIntent = onMlKitIntent,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                        )
                    }
                }
            }

            if (mlKitState != null && onMlKitIntent != null) {
                MlKitModelsDialogHost(
                    dialog = mlKitState.dialog,
                    onIntent = onMlKitIntent,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = adaptiveContentPadding(
                    top = paddingValues.calculateTopPadding(),
                    bottom = paddingValues.calculateBottomPadding() + 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    AssetDeliveryStatusSection(
                        state = state,
                        onIntent = onIntent,
                    )
                }
                if (state.items.isNotEmpty()) {
                    item {
                        AppText(
                            text = stringResource(R.string.asset_delivery_packages),
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    items(
                        items = state.items,
                        key = AssetDeliveryItemUi::id,
                    ) { item ->
                        val isSelected = item.id == state.selectedArtifactId
                        AssetDeliveryItemRow(
                            item = item,
                            selected = isSelected,
                            enabled = !state.downloading && item.downloadable,
                            isDownloading = isSelected && state.downloading,
                            isDownloaded = isSelected && (state.imported || state.verified),
                            progress = state.progressFraction(),
                            onClick = {
                                onIntent(AssetDeliveryIntent.SelectArtifact(item.id))
                            },
                            onDownload = {
                                onIntent(AssetDeliveryIntent.SelectArtifact(item.id))
                                onIntent(AssetDeliveryIntent.DownloadSelected)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetDeliveryStatusSection(
    state: AssetDeliveryUiState,
    onIntent: (AssetDeliveryIntent) -> Unit,
) {
    SplicedColumnGroup(title = stringResource(R.string.asset_delivery_status)) {
        if (state.loading || state.downloading || state.importing) {
            val progress = state.progressFraction()
            if (progress == null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        when {
            !state.configured -> SettingItem(
                title = stringResource(R.string.asset_delivery_not_configured),
                description = stringResource(R.string.asset_delivery_not_configured_summary),
            )

            state.needsSignIn -> SettingItem(
                title = stringResource(R.string.asset_delivery_sign_in_required),
                description = stringResource(R.string.asset_delivery_sign_in_required_summary),
            )

            state.importing -> SettingItem(
                title = stringResource(R.string.asset_delivery_importing),
                description = state.selectedItem?.displayName.orEmpty(),
            )

            state.imported -> SettingItem(
                title = stringResource(R.string.asset_delivery_imported),
                description = state.downloadedPath.orEmpty(),
            )

            state.verified -> SettingItem(
                title = stringResource(R.string.asset_delivery_verified),
                description = state.downloadedPath.orEmpty(),
            )

            state.status == AssetDeliveryStatus.IMPORT_FAILED -> SettingItem(
                title = stringResource(R.string.asset_delivery_import_failed),
                description = state.errorMessage.orEmpty(),
            )

            state.downloading -> SettingItem(
                title = stringResource(R.string.asset_delivery_downloading),
                description = state.progressText(),
            )

            state.errorMessage != null -> SettingItem(
                title = stringResource(R.string.download_error),
                description = state.errorMessage,
            )

            state.items.isEmpty() && !state.loading -> SettingItem(
                title = stringResource(R.string.asset_delivery_no_packages),
                description = state.rawUri,
            )

            else -> SettingItem(
                title = stringResource(R.string.asset_delivery_ready),
                description = state.selectedItem?.displayName.orEmpty(),
            )
        }

        if (state.needsSignIn) {
            TextButton(
                onClick = { onIntent(AssetDeliveryIntent.OpenAccount) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                AppText(stringResource(R.string.asset_delivery_open_account))
            }
        }
    }
}

@Composable
private fun AssetDeliveryItemRow(
    item: AssetDeliveryItemUi,
    selected: Boolean,
    enabled: Boolean,
    isDownloading: Boolean,
    isDownloaded: Boolean,
    progress: Float?,
    onClick: () -> Unit,
    onDownload: () -> Unit,
) {
    val badge = resolveLanguageBadge(item.displayName, item.detail)
    val tags = resolveDrDucBookTags(item.displayName, item.detail)
    val status = when {
        isDownloading -> ModelItemStatus.DOWNLOADING
        isDownloaded -> ModelItemStatus.INSTALLED
        else -> ModelItemStatus.NOT_DOWNLOADED
    }

    ModelItemRow(
        title = item.displayName,
        badgeText = badge,
        tags = tags,
        subtitle = buildString {
            append(item.detail)
            append(" • ")
            append(item.sizeText)
            item.downloadUnavailableReason?.let { append(" • "); append(it) }
        },
        status = status,
        progress = if (isDownloading) progress else null,
        selected = selected,
        onClick = if (enabled) onClick else null,
        onDownloadClick = if (enabled) onDownload else null,
    )
}

private fun resolveLanguageBadge(name: String, detail: String): String {
    val combined = "$name $detail".lowercase()
    return when {
        Regex("\\b(zh|cn|chinese|trung|hán)\\b").containsMatchIn(combined) -> "ZH"
        Regex("\\b(en|english|anh)\\b").containsMatchIn(combined) -> "EN"
        Regex("\\b(ja|jp|japanese|nhật)\\b").containsMatchIn(combined) -> "JA"
        Regex("\\b(ko|korean|hàn)\\b").containsMatchIn(combined) -> "KO"
        else -> "VI"
    }
}

private fun resolveDrDucBookTags(name: String, detail: String): List<String> {
    val combined = "$name $detail".lowercase()
    val tags = mutableListOf<String>()
    when {
        "piper" in combined -> {
            tags.add("Piper")
            tags.add("Offline")
            if ("neural" in combined) tags.add("Neural")
        }
        "zerotts" in combined -> {
            tags.add("ZeroTTS")
            tags.add("Offline")
        }
        "valtec" in combined -> {
            tags.add("Valtec")
            tags.add("Offline")
        }
        "onnx" in combined -> {
            tags.add("ONNX")
            if ("qt" in combined || "hán việt" in combined || "translation" in combined || "dịch" in combined) {
                tags.add("NMT")
            } else {
                tags.add("Offline")
            }
        }
        "gguf" in combined || "local-ai" in combined -> {
            tags.add("GGUF")
            tags.add("AI Engine")
        }
        "clean" in combined || "vietphrase" in combined || "từ điển" in combined -> {
            tags.add("Zstd")
            tags.add("VietPhrase")
        }
        else -> {
            val firstWord = detail.substringBefore(" · ").substringBefore(" ").takeIf { it.isNotBlank() } ?: "Model"
            tags.add(firstWord)
            tags.add("Offline")
        }
    }
    return tags
}

@Composable
private fun AssetDeliveryBottomBar(
    state: AssetDeliveryUiState,
    onIntent: (AssetDeliveryIntent) -> Unit,
) {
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
            when {
                state.downloading -> {
                    OutlinedButton(
                        onClick = { onIntent(AssetDeliveryIntent.CancelDownload) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppText(stringResource(R.string.cancel))
                    }
                }

                state.status == AssetDeliveryStatus.IMPORT_FAILED -> {
                    Button(
                        onClick = { onIntent(AssetDeliveryIntent.RetryImport) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppText(stringResource(R.string.retry))
                    }
                }

                state.downloaded -> {
                    if (state.selectedItem?.openable == false) {
                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AppText(stringResource(R.string.asset_delivery_imported))
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onIntent(AssetDeliveryIntent.DownloadSelected) },
                            enabled = state.selectedArtifactId != null && state.configured,
                            modifier = Modifier.weight(1f),
                        ) {
                            AppText(stringResource(R.string.asset_delivery_download_again))
                        }
                        Button(
                            onClick = { onIntent(AssetDeliveryIntent.OpenDownloaded) },
                            modifier = Modifier.weight(1f),
                        ) {
                            AppText(stringResource(R.string.asset_delivery_open_file))
                        }
                    }
                }

                state.needsSignIn -> {
                    Button(
                        onClick = { onIntent(AssetDeliveryIntent.OpenAccount) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppText(stringResource(R.string.asset_delivery_open_account))
                    }
                }

                else -> {
                    Button(
                        onClick = { onIntent(AssetDeliveryIntent.DownloadSelected) },
                        enabled = state.selectedArtifactId != null &&
                            !state.loading &&
                            state.configured,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppText(stringResource(R.string.download))
                    }
                }
            }
        }
    }
}

private fun AssetDeliveryUiState.progressFraction(): Float? =
    totalBytes
        .takeIf { it > 0L }
        ?.let { (progressBytes.toFloat() / it.toFloat()).coerceIn(0f, 1f) }

private fun AssetDeliveryUiState.progressText(): String =
    if (totalBytes > 0L) {
        "${progressBytes.coerceAtMost(totalBytes)} / $totalBytes"
    } else {
        "$progressBytes"
    }
