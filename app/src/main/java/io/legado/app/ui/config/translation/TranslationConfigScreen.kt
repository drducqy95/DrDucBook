package io.legado.app.ui.config.translation

import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drducbook.app.R
import io.legado.app.data.appDb
import io.legado.app.domain.gateway.AiProfileGateway
import io.legado.app.domain.gateway.AiRouterGateway
import io.legado.app.domain.gateway.QuickDictionaryGateway
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.model.AiRouterSnapshot
import io.legado.app.domain.model.AiRouteProfileDraft
import io.legado.app.domain.model.AiTaskPresetDraft
import io.legado.app.domain.model.AiTaskRuntimeOptions
import io.legado.app.domain.model.AiTaskType
import io.legado.app.domain.model.QuickDictionaryEntry
import io.legado.app.domain.model.QuickDictionaryScope
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.domain.model.QuickDictionaryUniverse
import io.legado.app.domain.model.ExternalAssetCatalog
import io.legado.app.domain.model.QuickTranslationPronounMode
import io.legado.app.domain.model.quickDictionaryUniverseKey
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.usecase.TranslateChapterUseCase
import io.legado.app.help.book.isNotShelf
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import io.legado.app.domain.model.AiPromptCatalog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import io.legado.app.data.repository.GoogleTranslateWebClient
import io.legado.app.data.repository.ai.AiAccountPoolManager
import io.legado.app.domain.model.AccountStatus
import io.legado.app.ui.ai.router.AccountMatrixSheet
import io.legado.app.model.translation.HachimiOnnxImportPhase
import io.legado.app.model.translation.HachimiOnnxImportProgress
import io.legado.app.model.translation.HachimiOnnxModelImporter
import io.legado.app.model.translation.HachimiOnnxModelRegistry
import io.legado.app.model.translation.HachimiOnnxRuntimeCoordinator
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.config.ai.AiComboModelPickerItemUi
import io.legado.app.ui.config.ai.AiComboModelPickerSheet
import io.legado.app.ui.config.ai.prompt.AI_PROMPT_SELECTION_MODEL_PREFIX
import io.legado.app.ui.config.ai.prompt.AI_PROMPT_SELECTION_ROUTE_PREFIX
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import kotlinx.collections.immutable.toImmutableList
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.settingItem.SettingItem
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.DropdownListSettingItem
import io.legado.app.ui.widget.components.settingItem.InputSettingItem
import io.legado.app.ui.widget.components.settingItem.SliderSettingItem
import io.legado.app.ui.widget.components.settingItem.SwitchSettingItem
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.openUrl
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.takePersistablePermissionSafely
import io.legado.app.utils.GSON
import io.legado.app.utils.FilteredOpenDocumentContract
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

@SuppressLint("RememberReturnType")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslationConfigScreen(
    onBackClick: () -> Unit,
    onNavigateToAi: () -> Unit,
    onNavigateToAiPromptEditor: () -> Unit,
    onNavigateToPrompts: () -> Unit,
    onNavigateToQuickDictionary: (requestImportFile: Boolean) -> Unit,
    onNavigateToMlKitModels: () -> Unit = {},
    onNavigateToAssetDelivery: (String) -> Unit = {},
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val translateChapterUseCase: TranslateChapterUseCase = koinInject()
    val quickDictionaryGateway: QuickDictionaryGateway = koinInject()
    val quickTranslationGateway: QuickTranslationGateway = koinInject()
    val aiProfileGateway: AiProfileGateway = koinInject()
    val aiRouterGateway: AiRouterGateway = koinInject()
    val localAiEngineGateway: io.legado.app.domain.gateway.LocalAiEngineGateway = koinInject()
    val localAiTranslationGateway: io.legado.app.domain.gateway.LocalAiTranslationGateway = koinInject()
    val aiPresets by aiProfileGateway.observePresets().collectAsState(initial = emptyList())
    val aiProviders by aiProfileGateway.observeProviders().collectAsState(initial = emptyList())
    val aiModels by aiProfileGateway.observeModels().collectAsState(initial = emptyList())
    val aiRouterSnapshot by aiRouterGateway.observeSnapshot().collectAsState(
        initial = AiRouterSnapshot()
    )
    var isTestingLocalAi by remember { mutableStateOf(false) }
    var testLocalAiResult by remember { mutableStateOf("") }
    var localAiModelPath by remember { mutableStateOf(TranslationConfig.localAiModelPath) }
    var localAiMetadata by remember { mutableStateOf<io.legado.app.domain.gateway.LocalAiModelMetadata?>(null) }
    var installedLocalAiModels by remember { mutableStateOf<List<io.legado.app.domain.gateway.LocalAiModelMetadata>>(emptyList()) }
    var showLocalAiModelSelectorDialog by remember { mutableStateOf(false) }
    var isImportingLocalAi by remember { mutableStateOf(false) }
    var localAiMaxCharsPerChunk by remember { mutableIntStateOf(TranslationConfig.localAiMaxCharsPerChunk) }
    var localAiTemperature by remember { mutableFloatStateOf(TranslationConfig.localAiTemperature) }
    var localAiTopP by remember { mutableFloatStateOf(TranslationConfig.localAiTopP) }
    var localAiTopK by remember { mutableIntStateOf(TranslationConfig.localAiTopK) }
    var localAiRepetitionPenalty by remember { mutableFloatStateOf(TranslationConfig.localAiRepetitionPenalty) }

    LaunchedEffect(localAiModelPath) {
        withContext(Dispatchers.IO) {
            val models = localAiEngineGateway.listInstalledModels()
            withContext(Dispatchers.Main.immediate) {
                installedLocalAiModels = models
            }
        }
        val candidatePath = withContext(Dispatchers.IO) {
            if (localAiModelPath.isNotBlank() && java.io.File(localAiModelPath).exists()) {
                localAiModelPath
            } else {
                val candidateDirs = listOfNotNull(
                    context.getExternalFilesDir(null)?.let { java.io.File(it, "local-ai/models") },
                    java.io.File(context.filesDir, "local-ai/models"),
                    context.getExternalFilesDir(null)?.let { java.io.File(it, "asset_delivery/local_ai") },
                    java.io.File(context.filesDir, "asset_delivery/local_ai"),
                )
                candidateDirs.firstNotNullOfOrNull { dir ->
                    dir.takeIf { it.exists() }?.listFiles()?.firstOrNull { it.isFile && it.extension.equals("gguf", ignoreCase = true) }?.absolutePath
                }.orEmpty()
            }
        }
        if (candidatePath.isNotBlank()) {
            if (TranslationConfig.localAiModelPath != candidatePath) {
                TranslationConfig.localAiModelPath = candidatePath
            }
            if (localAiModelPath != candidatePath) {
                localAiModelPath = candidatePath
            }
            withContext(Dispatchers.IO) {
                localAiEngineGateway.inspectModel(candidatePath).onSuccess {
                    localAiMetadata = it
                }
            }
        }
    }
    val translationAiPresets = aiPresets.filter {
        it.taskType == AiTaskType.TRANSLATE_CHAPTER && it.enabled
    }
    val translationAiTargetsByRoute = aiRouterSnapshot.targets
        .filter { it.enabled }
        .groupBy { it.routeProfileId }
    val translationAiRoutes = aiRouterSnapshot.routes.filter {
        it.taskType == AiTaskType.TRANSLATE_CHAPTER &&
            it.enabled &&
            translationAiTargetsByRoute[it.id].orEmpty().isNotEmpty()
    }
    val selectedTranslationPreset = translationAiPresets
        .firstOrNull { it.isDefault }
        ?: translationAiPresets.firstOrNull()
    val selectedPresetRouteId = selectedTranslationPreset?.chunkPolicyJson
        ?.let { json ->
            runCatching { GSON.fromJson(json, AiTaskRuntimeOptions::class.java) }
                .getOrNull()
                ?.routeProfileId
        }
        .orEmpty()
    val enabledAiProviderNames = aiProviders
        .filter { it.enabled }
        .associate { it.id to it.name }
    val translationAiModels = aiModels.filter {
        it.enabled && it.providerId in enabledAiProviderNames
    }
    val selectedPresetModelId = selectedTranslationPreset?.modelProfileId.orEmpty()
    val nmtModelRegistry = remember(context) { HachimiOnnxModelRegistry(context) }
    var installedNmtModels by remember { mutableStateOf(nmtModelRegistry.listInstalledModels()) }
    var installedVbookTranslators by remember(context) {
        mutableStateOf(io.legado.app.help.vbook.VbookTranslatorEngine.listInstalled(context))
    }
    var activeVbookTranslatorId by remember {
        mutableStateOf(TranslationConfig.vbookTranslatorPluginId)
    }
    var vbookTranslatorTestResult by remember { mutableStateOf<String?>(null) }
    var activeNmtModelId by remember {
        val initialInstalled = nmtModelRegistry.listInstalledModels()
        val configured = TranslationConfig.nmtActiveModelId
        val chosen = if (initialInstalled.isNotEmpty() && initialInstalled.none { it.id == configured }) {
            initialInstalled.first().id.also {
                TranslationConfig.nmtActiveModelId = it
                HachimiOnnxRuntimeCoordinator.setActiveModelId(it)
            }
        } else configured
        mutableStateOf(chosen)
    }
    var showNmtModelSelectorDialog by remember { mutableStateOf(false) }
    var isNmtModelInstalled by remember(installedNmtModels, activeNmtModelId) {
        mutableStateOf(nmtModelRegistry.isInstalled(activeNmtModelId) || installedNmtModels.isNotEmpty())
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                installedVbookTranslators = io.legado.app.help.vbook.VbookTranslatorEngine.listInstalled(context)
                activeVbookTranslatorId = TranslationConfig.vbookTranslatorPluginId
                val currentInstalled = nmtModelRegistry.listInstalledModels()
                installedNmtModels = currentInstalled
                var curId = TranslationConfig.nmtActiveModelId
                if (currentInstalled.isNotEmpty() && currentInstalled.none { it.id == curId }) {
                    curId = currentInstalled.first().id
                    TranslationConfig.nmtActiveModelId = curId
                    HachimiOnnxRuntimeCoordinator.setActiveModelId(curId)
                }
                activeNmtModelId = curId
                isNmtModelInstalled = currentInstalled.isNotEmpty()
                coroutineScope.launch {
                    val models = withContext(Dispatchers.IO) {
                        localAiEngineGateway.listInstalledModels()
                    }
                    withContext(Dispatchers.Main.immediate) {
                        installedLocalAiModels = models
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var isImportingNmtModel by remember { mutableStateOf(false) }
    var nmtImportProgress by remember { mutableStateOf<HachimiOnnxImportProgress?>(null) }
    var nmtImportJob by remember { mutableStateOf<Job?>(null) }
    var showQuickDictionaryImport by remember { mutableStateOf(false) }
    var showNmtPromptEditor by remember { mutableStateOf(false) }
    var rewritePresetId by remember { mutableStateOf(TranslationConfig.rewritePresetId) }
    var rewriteCustomPrompt by remember { mutableStateOf(TranslationConfig.rewriteCustomPrompt) }
    var autoRewriteEnabled by remember { mutableStateOf(TranslationConfig.autoRewriteEnabled) }
    var autoRewriteNextChapters by remember { mutableStateOf(TranslationConfig.autoRewriteNextChapters) }
    val rewritePresets = remember { AiPromptCatalog.getRewritePresets() }
    var showGooglePoolSheet by remember { mutableStateOf(false) }
    var googleTestStatus by remember { mutableStateOf<String?>(null) }
    var isTestingGoogle by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (TranslationConfig.llmProvider.shouldWarmQuickTranslation()) {
            withContext(Dispatchers.IO) {
                runCatching(quickTranslationGateway::warmUp)
            }
        }
    }
    val nmtModelImportPicker = rememberLauncherForActivityResult(
        contract = FilteredOpenDocumentContract(
            primaryMimeType = "application/zip",
            persistableAccess = true,
        ),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        uri.takePersistablePermissionSafely(
            context,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        nmtImportJob?.cancel()
        nmtImportJob = coroutineScope.launch {
            isImportingNmtModel = true
            nmtImportProgress = HachimiOnnxImportProgress(HachimiOnnxImportPhase.PREPARING)
            try {
                withContext(Dispatchers.IO) {
                    HachimiOnnxModelImporter.import(context, uri) { progress ->
                        withContext(Dispatchers.Main.immediate) {
                            nmtImportProgress = progress
                        }
                    }
                }
                installedNmtModels = nmtModelRegistry.listInstalledModels()
                activeNmtModelId = TranslationConfig.nmtActiveModelId
                isNmtModelInstalled = installedNmtModels.isNotEmpty()
                context.toastOnUi(R.string.nmt_model_imported)
            } catch (_: CancellationException) {
                context.toastOnUi(R.string.nmt_model_import_cancelled)
            } catch (error: Throwable) {
                context.toastOnUi(
                    resources.getString(
                        R.string.nmt_model_import_failed,
                        error.localizedMessage ?: error.javaClass.simpleName,
                    )
                )
            } finally {
                isImportingNmtModel = false
                nmtImportProgress = null
                nmtImportJob = null
            }
        }
    }

    val vbookTranslatorZipPicker = rememberLauncherForActivityResult(
        contract = FilteredOpenDocumentContract(
            primaryMimeType = "application/zip",
            persistableAccess = true,
        ),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        coroutineScope.launch {
            runCatching {
                io.legado.app.help.vbook.VbookTranslatorEngine.importPlugin(context, uri)
            }.onSuccess { plugin ->
                installedVbookTranslators = withContext(Dispatchers.IO) {
                    io.legado.app.help.vbook.VbookTranslatorEngine.listInstalled(context)
                }
                TranslationConfig.vbookTranslatorPluginId = plugin.pluginId
                activeVbookTranslatorId = plugin.pluginId
                context.toastOnUi(resources.getString(R.string.vbook_plugin_imported, plugin.name))
            }.onFailure { error ->
                context.toastOnUi(
                    resources.getString(
                        R.string.vbook_plugin_import_failed,
                        error.localizedMessage ?: error.javaClass.simpleName,
                    )
                )
            }
        }
    }

    val localGgufModelPicker = rememberLauncherForActivityResult(
        contract = FilteredOpenDocumentContract(
            primaryMimeType = "*/*",
            persistableAccess = true,
        ),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        uri.takePersistablePermissionSafely(
            context,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        coroutineScope.launch {
            isImportingLocalAi = true
            context.toastOnUi("Đang nhập model GGUF...")
            val result = localAiEngineGateway.importModel(uri.toString())
            result.fold(
                onSuccess = { meta ->
                    TranslationConfig.localAiModelPath = meta.path
                    localAiModelPath = meta.path
                    localAiMetadata = meta
                    val models = withContext(Dispatchers.IO) {
                        localAiEngineGateway.listInstalledModels()
                    }
                    installedLocalAiModels = models
                    context.toastOnUi("Đã nhập model: ${meta.name}")
                },
                onFailure = { err ->
                    context.toastOnUi("Lỗi nhập model: ${err.message}")
                }
            )
            isImportingLocalAi = false
        }
    }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.translation_config),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBackClick)
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = adaptiveContentPadding(
                top = paddingValues.calculateTopPadding(),
                bottom = 120.dp
            )
        ) {
            item {
                SplicedColumnGroup(title = stringResource(R.string.translation_provider)) {
                    DropdownListSettingItem(
                        title = stringResource(R.string.llm_provider),
                        selectedValue = TranslationConfig.llmProvider,
                        displayEntries = TranslationConfig.providerDisplayNames.toTypedArray(),
                        entryValues = TranslationConfig.providerValues.toTypedArray(),
                        onValueChange = {
                            TranslationConfig.llmProvider = it
                            if (it == TranslationConstants.PROVIDER_QUICK_TRANSLATOR ||
                                it == TranslationConstants.PROVIDER_NMT
                            ) {
                                TranslationConfig.llmTargetLanguage = TranslationConstants.TARGET_VIETNAMESE
                            }
                            if (it.shouldWarmQuickTranslation()) {
                                coroutineScope.launch(Dispatchers.IO) {
                                    runCatching(quickTranslationGateway::warmUp)
                                }
                            }
                            if (it == TranslationConstants.PROVIDER_NMT && installedNmtModels.isEmpty()) {
                                context.toastOnUi("Chưa có mô hình NMT ngoại tuyến. Bạn có thể tải tại Gói dữ liệu ngoại tuyến.")
                            } else if (it == TranslationConfig.PROVIDER_LOCAL_AI && installedLocalAiModels.isEmpty() && localAiModelPath.isBlank()) {
                                context.toastOnUi("Chưa có mô hình GGUF ngoại tuyến. Bạn có thể tải tại Gói dữ liệu ngoại tuyến.")
                            }
                        }
                    )
                }
            }

            item {
                SplicedColumnGroup(title = stringResource(R.string.translation_options)) {
                    val availableLanguages = TranslationConstants.targetLanguagesForProvider(
                        TranslationConfig.llmProvider
                    )
                    val languageEntries = availableLanguages.map { it.second }.toTypedArray()
                    val languageValues = availableLanguages.map { it.first }.toTypedArray()
                    DropdownListSettingItem(
                        title = stringResource(R.string.llm_target_language),
                        selectedValue = TranslationConfig.llmTargetLanguage,
                        displayEntries = languageEntries,
                        entryValues = languageValues,
                        onValueChange = { TranslationConfig.llmTargetLanguage = it }
                    )

                    if (TranslationConfig.llmProvider == TranslationConstants.PROVIDER_ML_KIT) {
                        val sourceLanguages = TranslationConfig.mlKitSourceLanguages
                        val sourceLanguageEntries = sourceLanguages.map { it.second }.toTypedArray()
                        val sourceLanguageValues = sourceLanguages.map { it.first }.toTypedArray()
                        DropdownListSettingItem(
                            title = stringResource(R.string.mlkit_source_language),
                            description = stringResource(R.string.mlkit_source_language_summary),
                            selectedValue = TranslationConfig.mlKitSourceLanguage,
                            displayEntries = sourceLanguageEntries,
                            entryValues = sourceLanguageValues,
                            onValueChange = { TranslationConfig.mlKitSourceLanguage = it }
                        )
                        ClickableSettingItem(
                            title = stringResource(R.string.mlkit_decoding_fixed_notice_title),
                            description = stringResource(R.string.mlkit_decoding_fixed_notice_summary),
                            onClick = {},
                        )
                        ClickableSettingItem(
                            title = "Quản lý gói ngôn ngữ Google ML Kit ngoại tuyến ➜",
                            description = "Tải về hoặc gỡ cài đặt các gói mô hình dịch Google ML Kit ngoại tuyến.",
                            onClick = { onNavigateToMlKitModels() },
                        )
                    }




                    SwitchSettingItem(
                        title = stringResource(R.string.dynamic_ui_translation),
                        description = stringResource(R.string.dynamic_ui_translation_summary),
                        checked = TranslationConfig.dynamicUiTranslationEnabled,
                        onCheckedChange = { TranslationConfig.dynamicUiTranslationEnabled = it },
                    )

                    ClickableSettingItem(
                        title = stringResource(R.string.retranslate_dynamic_ui),
                        description = stringResource(R.string.retranslate_dynamic_ui_summary),
                        onClick = {
                            coroutineScope.launch {
                                translateChapterUseCase.clearDynamicUiTranslationCache()
                                context.toastOnUi(R.string.dynamic_ui_translation_cache_cleared)
                            }
                        },
                    )

                }
            }

            item {
                SplicedColumnGroup(title = stringResource(R.string.quick_dictionary_settings)) {
                    ClickableSettingItem(
                        title = stringResource(R.string.quick_dictionary_manager),
                        description = stringResource(R.string.quick_dictionary_manager_summary),
                        onClick = { onNavigateToQuickDictionary(false) },
                    )
                }
            }

            item {
                SplicedColumnGroup(title = stringResource(R.string.offline_translation_models)) {
                    ClickableSettingItem(
                        title = "Kho Dữ Liệu Ngoại Tuyến (Từ Điển, NMT, NLP) ➜",
                        description = "Mở Gói dữ liệu ngoại tuyến để tải bộ từ điển QT2025, model dịch Hachimi ONNX, EnViT5 và DrDuc MiniRBT NER (11.9 MB) chỉ với 1-chạm.",
                        onClick = { onNavigateToAssetDelivery("TRANSLATION") },
                    )
                    if (installedNmtModels.isNotEmpty()) {
                        val currentNmtModelName = installedNmtModels.firstOrNull { it.id == activeNmtModelId }?.name
                            ?: activeNmtModelId
                        ClickableSettingItem(
                            title = stringResource(R.string.nmt_active_model),
                            description = currentNmtModelName,
                            onClick = { showNmtModelSelectorDialog = true },
                        )
                    }
                    ClickableSettingItem(
                        title = stringResource(
                            if (isImportingNmtModel) {
                                R.string.nmt_cancel_import_model
                            } else {
                                R.string.nmt_import_model
                            }
                        ),
                        description = if (isImportingNmtModel) {
                            when (nmtImportProgress?.phase) {
                                HachimiOnnxImportPhase.WAITING_FOR_RUNTIME ->
                                    stringResource(R.string.nmt_model_waiting_for_runtime)
                                HachimiOnnxImportPhase.INSTALLING ->
                                    stringResource(R.string.nmt_model_installing)
                                else -> nmtImportProgress?.percent?.let { percent ->
                                    stringResource(
                                        R.string.nmt_model_import_progress,
                                        percent,
                                        nmtImportProgress?.currentFile.orEmpty(),
                                    )
                                } ?: stringResource(R.string.nmt_model_importing)
                            }
                        } else if (isNmtModelInstalled) {
                            stringResource(R.string.nmt_model_installed_summary)
                        } else {
                            stringResource(R.string.nmt_model_missing_summary)
                        },
                        onClick = {
                            if (isImportingNmtModel) {
                                nmtImportJob?.cancel()
                            } else {
                                nmtModelImportPicker.launch(
                                    arrayOf(
                                        "application/zip",
                                        "application/x-zip-compressed",
                                        "application/octet-stream",
                                    )
                                )
                            }
                        },
                    )
                }
            }

            if (TranslationConfig.llmProvider == TranslationConstants.PROVIDER_GOOGLE) {
                item {
                    SplicedColumnGroup(title = "Google Translate (Web Pool 20 Keys & Singleflight)") {
                        val pool = remember(showGooglePoolSheet) {
                            AiAccountPoolManager.getPool("google_translate_web")
                        }
                        val activeCount = pool.accounts.count { it.status == AccountStatus.ACTIVE }
                        val cooldownCount = pool.accounts.count { it.status == AccountStatus.COOLING_DOWN }
                        val poolSummary = if (pool.accounts.isNotEmpty()) {
                            "Pool: ${pool.accounts.size} tài khoản (🟢 $activeCount active | 🟡 $cooldownCount cooldown)"
                        } else {
                            "Pool: 20 Web Client Keys mặc định (<300ms, Singleflight Coalescing)"
                        }

                        SettingItem(
                            title = "Dịch máy NMT chất lượng cao",
                            description = "• Tốc độ phản hồi <300ms với cơ chế gom tải singleflight.\n" +
                                          "• Xưng hô trung tính chuẩn QT (Quick Translator) cho truyện dịch.\n" +
                                          "• $poolSummary",
                        )

                        if (googleTestStatus != null) {
                            SettingItem(
                                title = "Kết quả kiểm tra kết nối",
                                description = googleTestStatus.orEmpty(),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                onClick = { showGooglePoolSheet = true },
                            ) {
                                Text("🔑 Quản lý Pool Key")
                            }
                            Button(
                                modifier = Modifier.weight(1f),
                                enabled = !isTestingGoogle,
                                onClick = {
                                    isTestingGoogle = true
                                    googleTestStatus = "Đang kiểm tra kết nối Google Translate..."
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val start = System.currentTimeMillis()
                                        val res = GoogleTranslateWebClient.translate("你好，世界！", "vi")
                                        val latency = System.currentTimeMillis() - start
                                        withContext(Dispatchers.Main) {
                                            isTestingGoogle = false
                                            googleTestStatus = res.fold(
                                                onSuccess = { translated ->
                                                    "✅ Thành công (${latency}ms): \"$translated\""
                                                },
                                                onFailure = { err ->
                                                    "❌ Lỗi (${latency}ms): ${err.message}"
                                                }
                                            )
                                        }
                                    }
                                },
                            ) {
                                if (isTestingGoogle) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Text("⚡ Test kết nối")
                                }
                            }
                        }
                    }
                }
            }

            if (TranslationConfig.llmProvider == TranslationConfig.PROVIDER_NMT) {
                item {
                    SplicedColumnGroup(title = stringResource(R.string.nmt_decode_config)) {
                        ClickableSettingItem(
                            title = stringResource(R.string.nmt_source_prompt),
                            description = stringResource(R.string.nmt_source_prompt_summary),
                            onClick = { showNmtPromptEditor = true },
                        )
                        InputSettingItem(
                            title = stringResource(R.string.nmt_max_chars_per_chunk),
                            value = TranslationConfig.nmtMaxCharsPerChunk.toString(),
                            defaultValue = "512",
                            description = stringResource(R.string.translation_chunk_input_summary),
                            onConfirm = { input ->
                                input.trim().toIntOrNull()
                                    ?.takeIf {
                                        it in TranslationConfig.NMT_MIN_CHUNK_CHARS..TranslationConfig.NMT_MAX_CHUNK_CHARS
                                    }?.let {
                                    TranslationConfig.nmtMaxCharsPerChunk = it
                                } ?: context.toastOnUi(
                                    resources.getString(
                                        R.string.input_value_range,
                                        TranslationConfig.NMT_MIN_CHUNK_CHARS,
                                        TranslationConfig.NMT_MAX_CHUNK_CHARS,
                                    )
                                )
                            },
                        )
                        SliderSettingItem(
                            title = stringResource(R.string.nmt_source_token_budget),
                            value = TranslationConfig.nmtSourceTokenBudget.toFloat(),
                            defaultValue = 64f,
                            valueRange = 32f..320f,
                            steps = 17,
                            description = stringResource(
                                R.string.nmt_source_token_budget_summary,
                                TranslationConfig.nmtSourceTokenBudget,
                            ),
                            onValueChange = { TranslationConfig.nmtSourceTokenBudget = it.toInt() },
                        )
                        SliderSettingItem(
                            title = stringResource(R.string.nmt_max_new_tokens),
                            value = TranslationConfig.nmtMaxNewTokens.toFloat(),
                            defaultValue = 192f,
                            valueRange = 32f..256f,
                            steps = 15,
                            description = TranslationConfig.nmtMaxNewTokens.toString(),
                            onValueChange = { TranslationConfig.nmtMaxNewTokens = it.toInt() },
                        )
                        SliderSettingItem(
                            title = stringResource(R.string.nmt_repetition_penalty),
                            value = TranslationConfig.nmtRepetitionPenalty,
                            defaultValue = 1.2f,
                            valueRange = 1f..2f,
                            steps = 9,
                            description = "%.1f".format(TranslationConfig.nmtRepetitionPenalty),
                            onValueChange = { TranslationConfig.nmtRepetitionPenalty = it },
                        )
                        SliderSettingItem(
                            title = stringResource(R.string.nmt_beam_width),
                            value = TranslationConfig.nmtBeamWidth.toFloat(),
                            defaultValue = 4f,
                            valueRange = 1f..8f,
                            steps = 6,
                            description = if (TranslationConfig.nmtBeamWidth == 1) {
                                stringResource(R.string.nmt_beam_width_greedy)
                            } else {
                                stringResource(
                                    R.string.nmt_beam_width_desc,
                                    TranslationConfig.nmtBeamWidth,
                                )
                            },
                            onValueChange = { TranslationConfig.nmtBeamWidth = it.toInt() },
                        )
                        val isQtModel = (activeNmtModelId == HachimiOnnxModelRegistry.HACHIMI_QT_MODEL_ID)
                        SwitchSettingItem(
                            title = stringResource(R.string.nmt_no_repeat_bigram),
                            description = if (isQtModel) {
                                stringResource(R.string.nmt_no_repeat_bigram_qt_note)
                            } else null,
                            checked = if (isQtModel) false else TranslationConfig.nmtNoRepeatBigram,
                            onCheckedChange = {
                                if (!isQtModel) {
                                    TranslationConfig.nmtNoRepeatBigram = it
                                }
                            },
                        )
                        SwitchSettingItem(
                            title = stringResource(R.string.nmt_retry_missing_terms),
                            description = stringResource(R.string.nmt_retry_missing_terms_summary),
                            checked = TranslationConfig.nmtRetryMissingTerms,
                            onCheckedChange = { TranslationConfig.nmtRetryMissingTerms = it },
                        )
                    }
                }
            }

            if (TranslationConfig.llmProvider == TranslationConfig.PROVIDER_APP_AI) {
                item {
                    SplicedColumnGroup(title = stringResource(R.string.ai_config)) {
                        ClickableSettingItem(
                            title = stringResource(R.string.translation_app_ai_provider),
                            description = stringResource(R.string.translation_app_ai_provider_summary),
                            onClick = onNavigateToAi
                        )

                        val selectedRoute = translationAiRoutes
                            .firstOrNull { it.id == selectedPresetRouteId }
                        val selectedModel = translationAiModels
                            .firstOrNull { it.id == selectedPresetModelId }
                        val selectedTargetValue = when {
                            selectedRoute != null ->
                                AI_PROMPT_SELECTION_ROUTE_PREFIX + selectedRoute.id
                            selectedModel != null ->
                                AI_PROMPT_SELECTION_MODEL_PREFIX + selectedModel.id
                            else -> ""
                        }

                        var showComboModelPicker by remember { mutableStateOf(false) }

                        val comboModelDescription = selectedRoute?.let { route ->
                            stringResource(
                                R.string.translation_ai_fallback_combo_summary,
                                translationAiTargetsByRoute[route.id].orEmpty().size,
                                route.maxAttempts,
                            )
                        } ?: selectedModel?.let { model ->
                            "${enabledAiProviderNames[model.providerId].orEmpty()} · ${model.displayName}"
                        } ?: stringResource(R.string.ai_prompt_editor_model_required)

                        val selectedLabel = selectedRoute?.let { route ->
                            val targetCount = translationAiTargetsByRoute[route.id].orEmpty().size
                            "Combo · ${route.name} ($targetCount)"
                        } ?: selectedModel?.let { model ->
                            val providerName = enabledAiProviderNames[model.providerId].orEmpty()
                            resources.getString(
                                R.string.ai_prompt_editor_model_entry,
                                "$providerName · ${model.displayName} (${model.modelId})",
                            )
                        }

                        ClickableSettingItem(
                            title = stringResource(R.string.ai_prompt_editor_model_or_combo),
                            description = comboModelDescription,
                            option = selectedLabel,
                            onClick = {
                                if (translationAiRoutes.isNotEmpty() || translationAiModels.isNotEmpty()) {
                                    showComboModelPicker = true
                                } else {
                                    onNavigateToAi()
                                }
                            },
                        )

                        fun applySelection(selection: String) {
                            coroutineScope.launch {
                                runCatching {
                                    val preset = aiProfileGateway.getTaskPreset(
                                        AiTaskType.TRANSLATE_CHAPTER
                                    ) ?: error(
                                        resources.getString(
                                            R.string.ai_prompt_editor_model_required
                                        )
                                    )
                                    val routeId = selection
                                        .takeIf {
                                            it.startsWith(
                                                AI_PROMPT_SELECTION_ROUTE_PREFIX
                                            )
                                        }
                                        ?.removePrefix(AI_PROMPT_SELECTION_ROUTE_PREFIX)
                                        .orEmpty()
                                    val selectedModelProfileId = if (routeId.isNotBlank()) {
                                        translationAiTargetsByRoute[routeId]
                                            .orEmpty()
                                            .sortedWith(
                                                compareBy<io.legado.app.domain.model.AiRouteTargetConfig> {
                                                    it.priority
                                                }.thenBy { it.sortNumber }
                                                    .thenBy { it.id }
                                            )
                                            .firstOrNull()
                                            ?.modelProfileId
                                            ?: error(
                                                resources.getString(
                                                    R.string.translation_ai_fallback_combo_empty
                                                )
                                            )
                                    } else {
                                        selection.removePrefix(
                                            AI_PROMPT_SELECTION_MODEL_PREFIX
                                        ).takeIf { modelId ->
                                            translationAiModels.any { it.id == modelId }
                                        } ?: error(
                                            resources.getString(
                                                R.string.ai_prompt_editor_model_required
                                            )
                                        )
                                    }
                                    aiProfileGateway.saveTaskPreset(
                                        AiTaskPresetDraft(
                                            presetId = preset.id,
                                            taskType = preset.taskType,
                                            name = preset.name,
                                            description = preset.description,
                                            modelProfileId = selectedModelProfileId,
                                            promptTemplate = preset.promptTemplate,
                                            params = preset.params,
                                            runtimeOptions = preset.runtimeOptions.copy(
                                                routeProfileId = routeId
                                            ),
                                            enabled = true,
                                            makeDefault = true,
                                            sortNumber = selectedTranslationPreset
                                                ?.sortNumber
                                                ?: 0,
                                        )
                                    )
                                    if (routeId.isNotBlank()) {
                                        translationAiRoutes.firstOrNull { it.id == routeId }?.let { targetRoute ->
                                            aiRouterGateway.saveRoute(
                                                AiRouteProfileDraft(
                                                    id = targetRoute.id,
                                                    name = targetRoute.name,
                                                    taskType = targetRoute.taskType,
                                                    strategy = targetRoute.strategy,
                                                    maxAttempts = targetRoute.maxAttempts,
                                                    stickySession = targetRoute.stickySession,
                                                    enabled = true,
                                                    makeDefault = true,
                                                    sortNumber = targetRoute.sortNumber,
                                                )
                                            )
                                        }
                                    }
                                }.onFailure { error ->
                                    context.toastOnUi(
                                        error.localizedMessage
                                            ?: resources.getString(R.string.error)
                                    )
                                }
                            }
                        }

                        val pickerCombos = remember(translationAiRoutes, translationAiTargetsByRoute) {
                            translationAiRoutes.map { route ->
                                val targets = translationAiTargetsByRoute[route.id].orEmpty()
                                AiComboModelPickerItemUi.ComboItem(
                                    id = route.id,
                                    displayName = route.name,
                                    targetCount = targets.size,
                                    maxAttempts = route.maxAttempts,
                                    taskType = route.taskType,
                                )
                            }.toImmutableList()
                        }
                        val pickerModels = remember(translationAiModels, enabledAiProviderNames) {
                            translationAiModels.map { model ->
                                val providerName = enabledAiProviderNames[model.providerId].orEmpty()
                                AiComboModelPickerItemUi.ModelItem(
                                    id = model.id,
                                    displayName = "${model.displayName} (${model.modelId})",
                                    providerName = providerName,
                                    modelName = model.displayName,
                                    modelId = model.modelId,
                                    contextWindow = model.contextWindow,
                                    maxOutputTokens = model.maxOutputTokens,
                                )
                            }.toImmutableList()
                        }

                        AiComboModelPickerSheet(
                            show = showComboModelPicker,
                            title = stringResource(R.string.ai_prompt_editor_model_or_combo),
                            selectedId = selectedTargetValue,
                            combos = pickerCombos,
                            models = pickerModels,
                            onDismissRequest = { showComboModelPicker = false },
                            onSelectCombo = { combo ->
                                applySelection(AI_PROMPT_SELECTION_ROUTE_PREFIX + combo.id)
                            },
                            onSelectModel = { model ->
                                applySelection(AI_PROMPT_SELECTION_MODEL_PREFIX + model.id)
                            },
                        )
                        ClickableSettingItem(
                            title = stringResource(R.string.ai_prompt_editor_title),
                            description = stringResource(R.string.ai_prompt_editor_summary),
                            onClick = onNavigateToAiPromptEditor,
                        )
                        if (selectedTranslationPreset != null) {
                            DropdownListSettingItem(
                                title = stringResource(R.string.translation_ai_prompt),
                                selectedValue = selectedTranslationPreset.id,
                                displayEntries = translationAiPresets
                                    .map { it.name }
                                    .toTypedArray(),
                                entryValues = translationAiPresets
                                    .map { it.id }
                                    .toTypedArray(),
                                onValueChange = { presetId ->
                                    coroutineScope.launch {
                                        runCatching {
                                            aiProfileGateway.setDefaultTaskPreset(presetId)
                                        }.onFailure { error ->
                                            context.toastOnUi(
                                                error.localizedMessage
                                                    ?: resources.getString(R.string.error)
                                            )
                                        }
                                    }
                                },
                            )
                        } else {
                            ClickableSettingItem(
                                title = stringResource(R.string.translation_ai_prompt),
                                description = stringResource(
                                    R.string.translation_ai_prompt_empty
                                ),
                                onClick = onNavigateToAiPromptEditor,
                            )
                        }
                        ClickableSettingItem(
                            title = stringResource(R.string.translation_prompt_pipeline),
                            description = stringResource(R.string.translation_prompt_pipeline_summary),
                            onClick = onNavigateToPrompts,
                        )
                        InputSettingItem(
                            title = stringResource(R.string.ai_max_chars_per_chunk),
                            value = TranslationConfig.aiMaxCharsPerChunk.toString(),
                            defaultValue = "1000",
                            description = stringResource(R.string.ai_translation_chunk_summary),
                            onConfirm = { input ->
                                parseTranslationChunkSize(input)?.let {
                                    TranslationConfig.aiMaxCharsPerChunk = it
                                } ?: context.toastOnUi(
                                    resources.getString(
                                        R.string.input_value_range,
                                        TranslationConfig.MIN_CHUNK_CHARS,
                                        TranslationConfig.MAX_CHUNK_CHARS,
                                    )
                                )
                            },
                        )
                        var geminiWebMultiTurn by remember {
                            mutableStateOf(TranslationConfig.geminiWebMultiTurnEnabled)
                        }
                        SwitchSettingItem(
                            title = stringResource(R.string.gemini_web_multiturn_title),
                            description = stringResource(R.string.gemini_web_multiturn_summary),
                            checked = geminiWebMultiTurn,
                            onCheckedChange = {
                                geminiWebMultiTurn = it
                                TranslationConfig.geminiWebMultiTurnEnabled = it
                            },
                        )
                    }
                }
            }

            if (TranslationConfig.llmProvider == TranslationConfig.PROVIDER_LOCAL_AI) {
                item {
                    SplicedColumnGroup(title = "Cấu hình Local AI (Model GGUF / ONNX)") {
                        val am = remember { context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager }
                        val memInfo = remember {
                            val mi = android.app.ActivityManager.MemoryInfo()
                            am?.getMemoryInfo(mi)
                            mi
                        }
                        val totalRamGb = remember(memInfo) {
                            val mb = (memInfo?.totalMem ?: 0L) / (1024 * 1024)
                            (mb / 1024.0)
                        }
                        val isLowRam = totalRamGb < 6.0
                        ClickableSettingItem(
                            title = "Hardware Memory Advisor (~%.1f GB RAM)".format(totalRamGb),
                            description = if (isLowRam) {
                                "💡 RWKV-7 G1d Translate 0.4B dùng gói Q8_0 GGUF khoảng 478 MiB, chạy CPU trên thiết bị Android arm64; khuyến nghị thiết bị có từ 4 GB RAM."
                            } else {
                                "💡 Thiết bị >=6GB RAM: Khuyến nghị dùng Qwen2.5 0.5B ONNX (Transformer song song, suy luận sâu Timeline, World Building và phân tích quan hệ)."
                            },
                            onClick = {},
                        )
                        ClickableSettingItem(
                            title = "Tải mô hình Local AI GGUF (Hy-MT2, Qwen 2.5) ➜",
                            description = "Mở Gói dữ liệu ngoại tuyến để tải các mô hình Local AI GGUF tối ưu cho dịch thuật và phân tích.",
                            onClick = { onNavigateToAssetDelivery("LOCAL_AI") },
                        )
                        val currentLocalAiModelName = installedLocalAiModels.firstOrNull { it.path == localAiModelPath }?.name
                            ?: if (localAiModelPath.isNotBlank()) java.io.File(localAiModelPath).name else "Chưa chọn tệp model .gguf"
                        ClickableSettingItem(
                            title = "Model Local AI đang dùng",
                            description = currentLocalAiModelName,
                            onClick = {
                                coroutineScope.launch {
                                    val models = withContext(Dispatchers.IO) {
                                        localAiEngineGateway.listInstalledModels()
                                    }
                                    installedLocalAiModels = models
                                    if (models.isEmpty()) {
                                        context.toastOnUi("Chưa có model GGUF nào trong danh sách. Vui lòng nhập tệp model.")
                                    } else {
                                        showLocalAiModelSelectorDialog = true
                                    }
                                }
                            },
                        )
                        ClickableSettingItem(
                            title = "Nhập thêm tệp model GGUF...",
                            description = if (isImportingLocalAi) {
                                "Đang nhập model..."
                            } else {
                                "Chọn tệp .gguf từ thiết bị để thêm vào danh sách model"
                            },
                            onClick = {
                                localGgufModelPicker.launch(
                                    arrayOf("application/octet-stream", "application/x-gguf", "*/*")
                                )
                            },
                        )
                        localAiMetadata?.let { meta ->
                            ClickableSettingItem(
                                title = "Thông tin Model",
                                description = "Tên: ${meta.name}\n" +
                                    "Dung lượng: ${meta.sizeBytes / (1024 * 1024)} MB · GGUF v${meta.ggufVersion}\n" +
                                    "Ngữ cảnh: ${meta.contextWindow} tokens · RAM: ${meta.totalMemoryMb} MB",
                                onClick = {},
                            )
                        }
                        InputSettingItem(
                            title = "Kích thước mỗi đoạn (ký tự)",
                            value = localAiMaxCharsPerChunk.toString(),
                            defaultValue = "640",
                            description = "Độ dài tối đa mỗi đoạn gửi vào model GGUF.",
                            onConfirm = { input ->
                                parseTranslationChunkSize(input)?.let {
                                    TranslationConfig.localAiMaxCharsPerChunk = it
                                    localAiMaxCharsPerChunk = it
                                } ?: context.toastOnUi(
                                    resources.getString(
                                        R.string.input_value_range,
                                        TranslationConfig.MIN_CHUNK_CHARS,
                                        TranslationConfig.MAX_CHUNK_CHARS,
                                    )
                                )
                            },
                        )
                        SliderSettingItem(
                            title = "Nhiệt độ (Temperature)",
                            value = localAiTemperature,
                            defaultValue = 0.7f,
                            valueRange = 0f..2f,
                            steps = 19,
                            description = "%.2f".format(localAiTemperature),
                            onValueChange = {
                                localAiTemperature = it
                                TranslationConfig.localAiTemperature = it
                            },
                        )
                        SliderSettingItem(
                            title = "Top-P (Nucleus Sampling)",
                            value = localAiTopP,
                            defaultValue = 0.6f,
                            valueRange = 0f..1f,
                            steps = 19,
                            description = "%.2f".format(localAiTopP),
                            onValueChange = {
                                localAiTopP = it
                                TranslationConfig.localAiTopP = it
                            },
                        )
                        SliderSettingItem(
                            title = "Top-K",
                            value = localAiTopK.toFloat(),
                            defaultValue = 20f,
                            valueRange = 1f..100f,
                            steps = 98,
                            description = localAiTopK.toString(),
                            onValueChange = {
                                localAiTopK = it.toInt()
                                TranslationConfig.localAiTopK = it.toInt()
                            },
                        )
                        SliderSettingItem(
                            title = "Phạt lặp từ (Repetition Penalty)",
                            value = localAiRepetitionPenalty,
                            defaultValue = 1.05f,
                            valueRange = 1f..2f,
                            steps = 19,
                            description = "%.2f".format(localAiRepetitionPenalty),
                            onValueChange = {
                                localAiRepetitionPenalty = it
                                TranslationConfig.localAiRepetitionPenalty = it
                            },
                        )
                        ClickableSettingItem(
                            title = if (isTestingLocalAi) "Đang thử nghiệm..." else "Kiểm tra / Dịch thử",
                            description = if (testLocalAiResult.isNotBlank()) "Kết quả: $testLocalAiResult" else "Dịch thử một câu mẫu để xác nhận model hoạt động tốt.",
                            onClick = {
                                if (!isTestingLocalAi) {
                                    isTestingLocalAi = true
                                    testLocalAiResult = ""
                                    coroutineScope.launch {
                                        try {
                                            testLocalAiResult = "Đang nạp model và chạy thử..."
                                            val res = localAiTranslationGateway.translate(
                                                text = "这是一个本地大模型离线翻译测试句子。",
                                                targetLanguage = "vi",
                                            )
                                            if (localAiModelPath != TranslationConfig.localAiModelPath) {
                                                localAiModelPath = TranslationConfig.localAiModelPath
                                            }
                                            testLocalAiResult = res.text
                                            context.toastOnUi("Thành công: ${res.text}")
                                        } catch (e: Throwable) {
                                            testLocalAiResult = "Lỗi: ${e.message}"
                                            context.toastOnUi("Lỗi dịch thử: ${e.message}")
                                        } finally {
                                            isTestingLocalAi = false
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }

            if (TranslationConfig.llmProvider == TranslationConfig.PROVIDER_APP_AI) {
                // Already handled above
            }

            if (TranslationConfig.llmProvider == TranslationConstants.PROVIDER_REWRITE) {
                item {
                    SplicedColumnGroup(
                        title = stringResource(R.string.translation_rewrite_preset_section)
                    ) {
                        rewritePresets.forEach { preset ->
                            val isSelected = rewritePresetId == preset.id
                            ClickableSettingItem(
                                title = preset.name,
                                description = preset.description,
                                trailingContent = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                        )
                                    }
                                } else null,
                                onClick = {
                                    rewritePresetId = preset.id
                                    TranslationConfig.rewritePresetId = preset.id
                                },
                            )
                        }
                    }
                }

                item {
                    SplicedColumnGroup(
                        title = stringResource(R.string.translation_rewrite_custom_prompt_title)
                    ) {
                        val activeTemplate = remember(rewritePresetId) {
                            AiPromptCatalog.findById(rewritePresetId)
                        }
                        AppTextField(
                            value = rewriteCustomPrompt,
                            onValueChange = {
                                rewriteCustomPrompt = it
                                TranslationConfig.rewriteCustomPrompt = it
                            },
                            label = stringResource(R.string.translation_rewrite_custom_prompt_title),
                            placeholder = {
                                AppText(activeTemplate?.prompt ?: stringResource(R.string.translation_rewrite_custom_prompt_hint))
                            },
                            minLines = 3,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        if (rewriteCustomPrompt.isNotBlank()) {
                            ClickableSettingItem(
                                title = stringResource(R.string.translation_rewrite_reset_prompt),
                                onClick = {
                                    rewriteCustomPrompt = ""
                                    TranslationConfig.rewriteCustomPrompt = ""
                                },
                            )
                        }
                    }
                }

                item {
                    SplicedColumnGroup(
                        title = stringResource(R.string.translation_rewrite_auto_title)
                    ) {
                        SwitchSettingItem(
                            title = stringResource(R.string.translation_rewrite_auto_title),
                            description = stringResource(R.string.translation_rewrite_auto_summary),
                            checked = autoRewriteEnabled,
                            onCheckedChange = {
                                autoRewriteEnabled = it
                                TranslationConfig.autoRewriteEnabled = it
                            },
                        )
                        if (autoRewriteEnabled) {
                            SliderSettingItem(
                                title = stringResource(R.string.translation_rewrite_auto_chapters, autoRewriteNextChapters),
                                value = autoRewriteNextChapters.toFloat(),
                                defaultValue = 3f,
                                valueRange = 1f..20f,
                                steps = 18,
                                description = autoRewriteNextChapters.toString(),
                                onValueChange = {
                                    autoRewriteNextChapters = it.toInt()
                                    TranslationConfig.autoRewriteNextChapters = it.toInt()
                                },
                            )
                        }
                    }
                }
            }

            if (TranslationConfig.llmProvider == TranslationConstants.PROVIDER_VBOOK_TRANSLATOR) {
                item {
                    SplicedColumnGroup(title = "VBook Translator Extension") {
                        ClickableSettingItem(
                            title = "Nhập extension dịch VBook (.zip)",
                            description = "Cài đặt plugin type=\"translator\" chạy trong sandbox Rhino an toàn.",
                            onClick = {
                                vbookTranslatorZipPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                            },
                        )
                        if (installedVbookTranslators.isEmpty()) {
                            ClickableSettingItem(
                                title = "Chưa cài đặt VBook Translator nào",
                                description = "Nhấn mục trên để nhập tệp .zip plugin translator.",
                                onClick = {},
                            )
                        } else {
                            installedVbookTranslators.forEach { plugin ->
                                val isSelected = activeVbookTranslatorId == plugin.pluginId ||
                                    (activeVbookTranslatorId.isBlank() && installedVbookTranslators.firstOrNull()?.pluginId == plugin.pluginId)
                                ClickableSettingItem(
                                    title = if (isSelected) "✓ ${plugin.name}" else plugin.name,
                                    description = buildString {
                                        append("v").append(plugin.version)
                                        if (plugin.author.isNotBlank()) append(" · ").append(plugin.author)
                                        if (plugin.description.isNotBlank()) append(" — ").append(plugin.description)
                                    },
                                    onClick = {
                                        TranslationConfig.vbookTranslatorPluginId = plugin.pluginId
                                        activeVbookTranslatorId = plugin.pluginId
                                        vbookTranslatorTestResult = null
                                    },
                                )
                            }
                            ClickableSettingItem(
                                title = "Thử dịch nhanh plugin đang chọn",
                                description = vbookTranslatorTestResult ?: "Gửi câu mẫu '你好，世界！' để kiểm tra script translate.js.",
                                onClick = {
                                    coroutineScope.launch {
                                        vbookTranslatorTestResult = "Đang thử nghiệm..."
                                        val targetId = activeVbookTranslatorId.ifBlank {
                                            installedVbookTranslators.first().pluginId
                                        }
                                        val res = io.legado.app.help.vbook.VbookTranslatorEngine.translateText(
                                            context = context,
                                            pluginId = targetId,
                                            text = "你好，世界！",
                                            sourceLanguage = "zh",
                                            targetLanguage = TranslationConfig.llmTargetLanguage,
                                        )
                                        vbookTranslatorTestResult = res.fold(
                                            onSuccess = { "OK: $it" },
                                            onFailure = { "Lỗi: ${it.localizedMessage ?: it.javaClass.simpleName}" },
                                        )
                                    }
                                },
                            )
                            ClickableSettingItem(
                                title = "Gỡ plugin đang chọn",
                                description = "Xóa thư mục extension khỏi thiết bị.",
                                onClick = {
                                    val targetId = activeVbookTranslatorId.ifBlank {
                                        installedVbookTranslators.first().pluginId
                                    }
                                    coroutineScope.launch {
                                        val removed = withContext(Dispatchers.IO) {
                                            io.legado.app.help.vbook.VbookTranslatorEngine.removePlugin(context, targetId)
                                        }
                                        if (removed) {
                                            installedVbookTranslators = withContext(Dispatchers.IO) {
                                                io.legado.app.help.vbook.VbookTranslatorEngine.listInstalled(context)
                                            }
                                            val nextId = installedVbookTranslators.firstOrNull()?.pluginId.orEmpty()
                                            TranslationConfig.vbookTranslatorPluginId = nextId
                                            activeVbookTranslatorId = nextId
                                            vbookTranslatorTestResult = null
                                            context.toastOnUi("Đã gỡ VBook Translator.")
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            if (TranslationConfig.llmProvider != TranslationConfig.PROVIDER_NMT &&
                TranslationConfig.llmProvider != TranslationConfig.PROVIDER_APP_AI &&
                TranslationConfig.llmProvider != TranslationConfig.PROVIDER_LOCAL_AI
            ) {
                item {
                    SplicedColumnGroup(
                        title = stringResource(R.string.translation_standard_chunk_config)
                    ) {
                        InputSettingItem(
                            title = stringResource(R.string.llm_max_chars_per_chunk),
                            value = TranslationConfig.llmMaxCharsPerChunk.toString(),
                            defaultValue = "10000",
                            description = stringResource(R.string.translation_chunk_input_summary),
                            onConfirm = { input ->
                                parseTranslationChunkSize(input)?.let {
                                    TranslationConfig.llmMaxCharsPerChunk = it
                                } ?: context.toastOnUi(
                                    resources.getString(
                                        R.string.input_value_range,
                                        TranslationConfig.MIN_CHUNK_CHARS,
                                        TranslationConfig.MAX_CHUNK_CHARS,
                                    )
                                )
                            },
                        )
                        SliderSettingItem(
                            title = stringResource(R.string.llm_concurrent_chunks),
                            value = TranslationConfig.llmConcurrentChunks.toFloat(),
                            defaultValue = 1f,
                            valueRange = 1f..4f,
                            steps = 2,
                            description = TranslationConfig.llmConcurrentChunks.toString(),
                            onValueChange = {
                                TranslationConfig.llmConcurrentChunks = it.toInt()
                            },
                        )
                    }
                }
            }
        }
    }

    if (showLocalAiModelSelectorDialog) {
        AppAlertDialog(
            show = showLocalAiModelSelectorDialog,
            onDismissRequest = { showLocalAiModelSelectorDialog = false },
            title = "Chọn Model Local AI (GGUF)",
            content = {
                Column {
                    installedLocalAiModels.forEach { model ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    localAiModelPath = model.path
                                    TranslationConfig.localAiModelPath = model.path
                                    localAiMetadata = model
                                    showLocalAiModelSelectorDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = (model.path == localAiModelPath),
                                onClick = null,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(model.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "${model.sizeBytes / (1024 * 1024)} MB · Context ${model.contextWindow} tokens · GGUF v${model.ggufVersion}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmText = stringResource(android.R.string.ok),
            onConfirm = { showLocalAiModelSelectorDialog = false },
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { showLocalAiModelSelectorDialog = false },
        )
    }

    if (showNmtModelSelectorDialog) {
        AppAlertDialog(
            show = showNmtModelSelectorDialog,
            onDismissRequest = { showNmtModelSelectorDialog = false },
            title = stringResource(R.string.nmt_active_model),
            content = {
                Column {
                    installedNmtModels.forEach { model ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    TranslationConfig.nmtActiveModelId = model.id
                                    activeNmtModelId = model.id
                                    HachimiOnnxRuntimeCoordinator.setActiveModelId(model.id)
                                    showNmtModelSelectorDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = (model.id == activeNmtModelId),
                                onClick = null,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(model.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    model.attribution,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmText = stringResource(android.R.string.ok),
            onConfirm = { showNmtModelSelectorDialog = false },
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { showNmtModelSelectorDialog = false },
        )
    }

    NmtSourcePromptDialog(
        show = showNmtPromptEditor,
        initialPrompt = TranslationConfig.nmtSourcePrompt,
        onDismissRequest = { showNmtPromptEditor = false },
        onSave = { prompt ->
            TranslationConfig.nmtSourcePrompt = prompt.trim()
            showNmtPromptEditor = false
        },
    )

    QuickDictionaryImportDialog(
        show = showQuickDictionaryImport,
        onDismissRequest = { showQuickDictionaryImport = false },
        onImport = { text, type, scope, universeName, contextMarkers, projectKey ->
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        importQuickDictionaryEntries(
                            gateway = quickDictionaryGateway,
                            text = text,
                            type = type,
                            scope = scope,
                            universeName = universeName,
                            contextMarkers = contextMarkers,
                            projectKey = projectKey,
                        )
                    }
                }
                result.onSuccess { importResult ->
                    showQuickDictionaryImport = false
                    context.toastOnUi(
                        resources.getString(
                            R.string.quick_dictionary_imported,
                            importResult.importedEntries,
                            importResult.duplicateLines,
                        )
                    )
                }.onFailure { error ->
                    context.toastOnUi(error.localizedMessage ?: resources.getString(R.string.error))
                }
            }
        },
    )

    if (showGooglePoolSheet) {
        AccountMatrixSheet(
            show = true,
            providerId = "google_translate_web",
            providerName = "Google Translate Web Pool (20 Keys)",
            onDismissRequest = { showGooglePoolSheet = false },
        )
    }
}

private fun String.shouldWarmQuickTranslation(): Boolean =
    this == TranslationConstants.PROVIDER_QUICK_TRANSLATOR

@Composable
private fun NmtSourcePromptDialog(
    show: Boolean,
    initialPrompt: String,
    onDismissRequest: () -> Unit,
    onSave: (String) -> Unit,
) {
    var prompt by remember(show, initialPrompt) { mutableStateOf(initialPrompt) }
    AppAlertDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.nmt_source_prompt),
        confirmText = stringResource(R.string.save),
        onConfirm = { onSave(prompt) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismissRequest,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppText(stringResource(R.string.nmt_source_prompt_hint))
                AppTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = stringResource(R.string.nmt_source_prompt),
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 8,
                )
            }
        },
    )
}

@Composable
private fun QuickDictionaryImportDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onImport: (
        text: String,
        type: QuickDictionaryType,
        scope: QuickDictionaryScope,
        universeName: String,
        contextMarkers: String,
        projectKey: String,
    ) -> Unit,
) {
    var text by remember(show) { mutableStateOf("") }
    var type by remember(show) { mutableStateOf(QuickDictionaryType.VIETPHRASE) }
    var scope by remember(show) { mutableStateOf(QuickDictionaryScope.GLOBAL) }
    var universeName by remember(show) { mutableStateOf("") }
    var contextMarkers by remember(show) { mutableStateOf("") }
    var projectKey by remember(show) { mutableStateOf("") }
    var projectOptions by remember(show) { mutableStateOf(emptyList<QuickDictionaryProjectOption>()) }
    var isLoadingProjects by remember(show) { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (!show) return@LaunchedEffect
        isLoadingProjects = true
        projectOptions = runCatching {
            withContext(Dispatchers.IO) {
                appDb.bookDao.getAll()
                    .asSequence()
                    .filterNot { it.isNotShelf }
                    .filter { it.bookUrl.isNotBlank() }
                    .distinctBy { it.bookUrl }
                    .sortedWith(compareBy({ it.name }, { it.author }))
                    .map { book ->
                        QuickDictionaryProjectOption(
                            key = book.bookUrl,
                            label = buildString {
                                append(book.name.ifBlank { book.bookUrl })
                                if (book.author.isNotBlank()) {
                                    append(" — ").append(book.author)
                                }
                            },
                        )
                    }
                    .toList()
            }
        }.getOrDefault(emptyList())
        isLoadingProjects = false
        if (projectOptions.none { it.key == projectKey }) {
            projectKey = projectOptions.firstOrNull()?.key.orEmpty()
        }
    }

    LaunchedEffect(scope, projectOptions) {
        if (scope == QuickDictionaryScope.PROJECT &&
            projectOptions.none { it.key == projectKey }
        ) {
            projectKey = projectOptions.firstOrNull()?.key.orEmpty()
        }
    }

    AppAlertDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.quick_dictionary_import),
        confirmText = stringResource(R.string.confirm),
        onConfirm = {
            onImport(text, type, scope, universeName, contextMarkers, projectKey)
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismissRequest,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppText(stringResource(R.string.quick_dictionary_type))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickDictionaryImportTypes.forEach { candidate ->
                        FilterChip(
                            selected = candidate == type,
                            onClick = { type = candidate },
                            label = { AppText(stringResource(candidate.labelResource())) },
                        )
                    }
                }

                AppText(stringResource(R.string.quick_dictionary_scope))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickDictionaryScope.entries.forEach { candidate ->
                        FilterChip(
                            selected = candidate == scope,
                            onClick = { scope = candidate },
                            label = { AppText(stringResource(candidate.labelResource())) },
                        )
                    }
                }

                if (scope == QuickDictionaryScope.UNIVERSE) {
                    AppTextField(
                        value = universeName,
                        onValueChange = { universeName = it },
                        label = stringResource(R.string.quick_dictionary_universe_name),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    AppTextField(
                        value = contextMarkers,
                        onValueChange = { contextMarkers = it },
                        label = stringResource(R.string.quick_dictionary_context_markers),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                    )
                }

                if (scope == QuickDictionaryScope.PROJECT) {
                    if (isLoadingProjects) {
                        AppText(stringResource(R.string.quick_dictionary_project_loading))
                    } else if (projectOptions.isEmpty()) {
                        AppText(stringResource(R.string.quick_dictionary_project_empty))
                    } else {
                        DropdownListSettingItem(
                            title = stringResource(R.string.quick_dictionary_project),
                            selectedValue = projectKey,
                            displayEntries = projectOptions.map { it.label }.toTypedArray(),
                            entryValues = projectOptions.map { it.key }.toTypedArray(),
                            onValueChange = { projectKey = it },
                        )
                    }
                }

                AppTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = stringResource(R.string.quick_dictionary_import_data),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 360.dp),
                    minLines = 8,
                    maxLines = 18,
                )
                AppText(stringResource(R.string.quick_dictionary_import_format_hint))
            }
        },
    )
}

private val quickDictionaryImportTypes = listOf(
    QuickDictionaryType.NAME,
    QuickDictionaryType.VIETPHRASE,
    QuickDictionaryType.PHONETIC,
    QuickDictionaryType.PRONOUN,
    QuickDictionaryType.LUAT_NHAN,
    QuickDictionaryType.IGNORE,
)

private data class QuickDictionaryProjectOption(
    val key: String,
    val label: String,
)

private data class QuickDictionaryInlineImportResult(
    val importedEntries: Int,
    val duplicateLines: Int,
)

private suspend fun importQuickDictionaryEntries(
    gateway: QuickDictionaryGateway,
    text: String,
    type: QuickDictionaryType,
    scope: QuickDictionaryScope,
    universeName: String,
    contextMarkers: String,
    projectKey: String,
): QuickDictionaryInlineImportResult {
    val normalizedUniverseName = universeName.trim()
    val markers = contextMarkers.lineSequence()
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinct()
        .toList()
    val universeKey = if (scope == QuickDictionaryScope.UNIVERSE) {
        quickDictionaryUniverseKey(normalizedUniverseName)
    } else {
        ""
    }
    val scopeKey = when (scope) {
        QuickDictionaryScope.GLOBAL -> ""
        QuickDictionaryScope.UNIVERSE -> {
            require(universeKey.isNotBlank() && markers.isNotEmpty()) {
                "Universe cần tên và ít nhất một marker ngữ cảnh"
            }
            gateway.saveUniverse(
                QuickDictionaryUniverse(
                    key = universeKey,
                    name = normalizedUniverseName,
                    contextMarkers = markers,
                )
            )
            universeKey
        }
        QuickDictionaryScope.PROJECT -> projectKey.trim().also {
            require(it.isNotBlank()) { "Vui lòng chọn dự án/truyện cho từ điển cấp Project" }
        }
    }

    val parsedEntries = parseQuickDictionaryImportLines(text, type)
    val uniqueEntries = parsedEntries.distinctBy { it.first }
    var count = 0
    uniqueEntries.forEach { (raw, hanViet, target) ->
        gateway.save(
            QuickDictionaryEntry(
                raw = raw,
                hanViet = hanViet,
                target = target,
                type = type,
                scope = scope,
                scopeKey = scopeKey,
            )
        )
        count += 1
    }
    require(count > 0) { "Không có dòng từ điển hợp lệ để nhập" }
    return QuickDictionaryInlineImportResult(
        importedEntries = count,
        duplicateLines = parsedEntries.size - uniqueEntries.size,
    )
}

private fun parseQuickDictionaryImportLines(
    text: String,
    type: QuickDictionaryType,
): List<Triple<String, String, String>> {
    return text.lineSequence()
        .map(String::trim)
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .mapNotNull { line -> parseQuickDictionaryImportLine(line, type) }
        .toList()
}

private fun parseQuickDictionaryImportLine(
    line: String,
    type: QuickDictionaryType,
): Triple<String, String, String>? {
    val parts = splitQuickDictionaryImportLine(line)
    val raw = parts.getOrNull(0)?.trim().orEmpty()
    if (raw.isBlank()) return null
    if (type == QuickDictionaryType.IGNORE) {
        return Triple(raw, "", "")
    }
    val value = parts.getOrNull(1)?.trim().orEmpty()
    if (value.isBlank()) return null
    val extra = parts.getOrNull(2)?.trim().orEmpty()
    return if (type == QuickDictionaryType.PHONETIC) {
        Triple(raw, value, extra)
    } else {
        Triple(raw, extra, value)
    }
}

private fun splitQuickDictionaryImportLine(line: String): List<String> {
    val separators = listOf("\t", "=>", "→", "=", "|", ":")
    val separator = separators.firstOrNull { line.contains(it) }
        ?: return listOf(line)
    return line.split(separator, limit = 3)
}

private fun QuickDictionaryType.labelResource(): Int = when (this) {
    QuickDictionaryType.TERM -> R.string.quick_dictionary_type_term
    QuickDictionaryType.NAME -> R.string.quick_dictionary_type_name
    QuickDictionaryType.VIETPHRASE -> R.string.quick_dictionary_type_vietphrase
    QuickDictionaryType.PRONOUN -> R.string.quick_dictionary_type_pronoun
    QuickDictionaryType.PHONETIC -> R.string.quick_dictionary_type_phonetic
    QuickDictionaryType.LUAT_NHAN -> R.string.quick_dictionary_type_luat_nhan
    QuickDictionaryType.IGNORE -> R.string.quick_dictionary_type_ignore
}

private fun QuickDictionaryScope.labelResource(): Int = when (this) {
    QuickDictionaryScope.GLOBAL -> R.string.quick_dictionary_scope_global
    QuickDictionaryScope.UNIVERSE -> R.string.quick_dictionary_scope_universe
    QuickDictionaryScope.PROJECT -> R.string.quick_dictionary_scope_project
}

internal fun parseTranslationChunkSize(input: String): Int? =
    input.trim().toIntOrNull()?.takeIf {
        it in TranslationConfig.MIN_CHUNK_CHARS..TranslationConfig.MAX_CHUNK_CHARS
    }
