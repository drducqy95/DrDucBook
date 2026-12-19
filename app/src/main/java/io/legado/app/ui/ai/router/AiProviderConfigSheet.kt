package io.legado.app.ui.ai.router

import kotlinx.coroutines.launch
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.legado.app.domain.model.AiConnectionStatus
import io.legado.app.domain.model.AiProviderAuthType
import io.legado.app.domain.model.AiProviderCatalog
import io.legado.app.domain.model.AiProtocol
import io.legado.app.ui.config.ai.AiModelPickerOptionUi
import io.legado.app.ui.config.ai.AiModelPickerSheet
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.DropdownListSettingItem
import io.legado.app.ui.widget.components.settingItem.SettingItem
import io.legado.app.utils.CookieJsonParser
import io.legado.app.utils.toastOnUi
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun ProviderConfigEditor(
    editor: AiRouterEditor.ProviderConfig,
    credentials: List<AiRouterCredentialUi>,
    saving: Boolean,
    onChange: (AiRouterEditor.ProviderConfig) -> Unit,
    onTest: () -> Unit,
    onOpenCredential: (String) -> Unit,
    onAddCredential: () -> Unit,
    onOpenWebLogin: ((protocol: String, isAddingAccount: Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    val ioScope = androidx.compose.runtime.rememberCoroutineScope()
    val jsonCookiePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            ioScope.launch {
                runCatching {
                    val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }
                    val resolved = CookieJsonParser.resolveCredentialForProtocol(editor.protocol, text)
                    val parsed = CookieJsonParser.parse(text)
                    if (!resolved.isNullOrBlank()) {
                        onChange(
                            editor.copy(
                                apiKey = resolved,
                                testStatus = AiConnectionStatus.UNVERIFIED,
                            )
                        )
                        val count = parsed?.count ?: 1
                        context.toastOnUi("Đã nạp thành công $count cookies/token từ file JSON")
                    } else {
                        context.toastOnUi("Không tìm thấy cookies hoặc token hợp lệ trong file JSON đã chọn")
                    }
                }.onFailure {
                    context.toastOnUi("Lỗi đọc file: ${it.localizedMessage}")
                }
            }
        }
    }
    var showModelPicker by remember(editor.catalogId, editor.providerProfileId) { mutableStateOf(false) }
    var showAdvanced by remember(editor.catalogId, editor.providerProfileId) { mutableStateOf(false) }
    val modelOptions = editor.discoveredModels.map { option ->
        AiModelPickerOptionUi(
            id = option.id,
            providerName = editor.familyName.ifBlank { editor.name },
            modelName = option.name.ifBlank { option.id },
            modelId = option.id,
            contextWindow = option.contextWindow,
            maxOutputTokens = option.maxOutputTokens,
        )
    }.toImmutableList()
    val selectedModelMissing = editor.modelId.isNotBlank() &&
        modelOptions.none { it.id == editor.modelId }
    val pickerOptions = if (selectedModelMissing) {
        (modelOptions + AiModelPickerOptionUi(
            id = editor.modelId,
            providerName = editor.familyName.ifBlank { editor.name },
            modelName = editor.modelName.ifBlank { editor.modelId },
            modelId = editor.modelId,
            contextWindow = editor.contextWindow.toIntOrNull() ?: 0,
            maxOutputTokens = editor.maxOutputTokens.toIntOrNull() ?: 0,
            isMissing = true,
        )).toImmutableList()
    } else {
        modelOptions
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppTextField(
            value = editor.name,
            onValueChange = { onChange(editor.copy(name = it, testStatus = AiConnectionStatus.UNVERIFIED)) },
            modifier = Modifier.fillMaxWidth(),
            label = "Tên provider",
            singleLine = true,
        )
        if (editor.notice.isNotBlank()) {
            SettingItem(
                title = "Ghi chú",
                description = editor.notice,
            )
        }
        AppTextField(
            value = editor.baseUrl,
            onValueChange = { rawNewBaseUrl ->
                val newBaseUrl = rawNewBaseUrl.trim()
                val catalogEntry = AiProviderCatalog.byId(editor.catalogId)
                val newProtocol = catalogEntry?.let { entry ->
                    protocolForRebasedEndpoint(
                        currentProtocol = editor.protocol,
                        previousBaseUrl = entry.baseUrl,
                        newBaseUrl = newBaseUrl,
                    )
                } ?: editor.protocol
                val clearSelectedModel = catalogEntry?.let { entry ->
                    shouldClearCatalogModelForEndpoint(
                        catalogProtocol = entry.protocol,
                        catalogBaseUrl = entry.baseUrl,
                        newBaseUrl = newBaseUrl,
                        selectedModelId = editor.modelId,
                        catalogModelIds = entry.models.map { it.id }.toSet(),
                    )
                } ?: false
                onChange(
                    editor.copy(
                        baseUrl = newBaseUrl,
                        protocol = newProtocol,
                        modelsUrl = rebaseDerivedModelsUrl(
                            previousBaseUrl = editor.baseUrl,
                            newBaseUrl = newBaseUrl,
                            currentModelsUrl = editor.modelsUrl,
                        ),
                        modelId = if (clearSelectedModel) "" else editor.modelId,
                        modelName = if (clearSelectedModel) "" else editor.modelName,
                        testStatus = AiConnectionStatus.UNVERIFIED,
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
            label = "Base URL",
            singleLine = true,
        )
        DropdownListSettingItem(
            title = "Loại xác thực",
            selectedValue = editor.authType,
            displayEntries = arrayOf("Không cần key", "Bearer token", "Header key"),
            entryValues = arrayOf(
                AiProviderAuthType.NONE,
                AiProviderAuthType.BEARER,
                AiProviderAuthType.HEADER,
            ),
            onValueChange = { onChange(editor.copy(authType = it, testStatus = AiConnectionStatus.UNVERIFIED)) },
        )
        val isWebProtocol = CookieJsonParser.isWebProtocol(editor.protocol) || CookieJsonParser.isWebProvider(editor.catalogId, editor.protocol)
        if (isWebProtocol) {
            if (onOpenWebLogin != null) {
                val webDesc = when (editor.protocol) {
                    AiProtocol.GEMINI_WEB -> "Mở WebView đăng nhập Google để tự động lấy Cookie"
                    AiProtocol.CHATGPT_WEB -> "Mở WebView đăng nhập ChatGPT để tự động lấy Token"
                    AiProtocol.DEEPSEEK_WEB -> "Mở WebView đăng nhập DeepSeek để tự động lấy User Token"
                    else -> "Mở WebView đăng nhập để tự động lấy Token / Cookie"
                }
                ClickableSettingItem(
                    title = "🌐 Đăng nhập qua trình duyệt (WebView)",
                    description = webDesc,
                    onClick = { onOpenWebLogin(editor.protocol, false) },
                )
            }
            ClickableSettingItem(
                title = "📁 Nạp Cookies / Token từ file JSON (máy tính)",
                description = "Nạp file JSON xuất từ EditThisCookie, Cookie-Editor, J2TEAM hoặc DevTools",
                onClick = {
                    runCatching {
                        jsonCookiePickerLauncher.launch("*/*")
                    }.onFailure {
                        context.toastOnUi("Không thể mở trình chọn file: ${it.localizedMessage}")
                    }
                },
            )
        }
        if (editor.authType != AiProviderAuthType.NONE) {
            val credentialLabel = when (editor.protocol) {
                AiProtocol.GEMINI_WEB -> if (editor.hasStoredSecret) {
                    "Cookie mới (để trống để giữ Đã lưu)"
                } else {
                    "Google Cookie (__Secure-1PSID) hoặc nạp JSON"
                }
                AiProtocol.CHATGPT_WEB -> if (editor.hasStoredSecret) {
                    "Token/Cookie mới (để trống để giữ Đã lưu)"
                } else {
                    "Access Token (eyJ...) hoặc Session Cookie"
                }
                AiProtocol.DEEPSEEK_WEB -> if (editor.hasStoredSecret) {
                    "Token/Cookie mới (để trống để giữ Đã lưu)"
                } else {
                    "User Token hoặc Cookie DeepSeek Web"
                }
                else -> if (editor.hasStoredSecret) {
                    "Token mới (để trống để giữ Đã lưu)"
                } else {
                    "API key/token"
                }
            }
            AppTextField(
                value = editor.apiKey,
                onValueChange = {
                    onChange(editor.copy(apiKey = it, testStatus = AiConnectionStatus.UNVERIFIED))
                },
                modifier = Modifier.fillMaxWidth(),
                label = credentialLabel,
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
            )
            if (editor.protocol == AiProtocol.GEMINI_WEB) {
                Text(
                    text = "💡 Gemini Web hỗ trợ Chế độ Miễn phí 100% không cần Cookie hay đăng nhập. Bạn có thể để trống ô trên, hoặc dán/nạp Cookie JSON nếu muốn đồng bộ tài khoản cá nhân.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                )
            } else if (editor.protocol == AiProtocol.CHATGPT_WEB) {
                Text(
                    text = "💡 Đăng nhập ChatGPT qua WebView ở trên, hoặc nạp file JSON Cookies / dán Access Token (bắt đầu bằng eyJ...).",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (editor.protocol == AiProtocol.DEEPSEEK_WEB) {
                Text(
                    text = "💡 Nạp file JSON Cookies từ máy tính hoặc dán trực tiếp User Token (userToken).",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ProviderConnectionTest(
                saving = saving,
                testStatus = editor.testStatus,
                testMessage = editor.testMessage,
                testLatencyMs = editor.testLatencyMs,
                discoveredModelCount = editor.discoveredModels.size,
                isWebProtocol = isWebProtocol,
                onTest = onTest,
            )
        }
        if (editor.authType == AiProviderAuthType.NONE) {
            ProviderConnectionTest(
                saving = saving,
                testStatus = editor.testStatus,
                testMessage = editor.testMessage,
                testLatencyMs = editor.testLatencyMs,
                discoveredModelCount = editor.discoveredModels.size,
                isWebProtocol = isWebProtocol,
                onTest = onTest,
            )
        }
        val showCredentialPool = editor.authType != AiProviderAuthType.NONE || isWebProtocol
        if (showCredentialPool) {
            SettingItem(
                title = if (isWebProtocol) "Danh sách tài khoản (Account pool)" else "API key pool",
                description = if (isWebProtocol) {
                    if (credentials.isEmpty()) {
                        "Chưa có tài khoản lưu riêng; router đang dùng phiên mặc định/Zero-Auth."
                    } else {
                        "${credentials.size} tài khoản đang lưu; router sẽ tự xoay vòng tài khoản khi gọi AI."
                    }
                } else {
                    if (credentials.isEmpty()) {
                        "Chưa có API key riêng cho provider này."
                    } else {
                        "${credentials.size} API key đang lưu; router sẽ tự xoay khi combo dùng model của provider này."
                    }
                },
            )
            credentials.forEach { credential ->
                ClickableSettingItem(
                    title = credential.label,
                    description = buildString {
                        append(if (isWebProtocol) "Session / Cookie" else credential.kind)
                        if (credential.consecutiveFailures > 0) {
                            append(" · ").append(credential.consecutiveFailures).append(" lỗi liên tiếp")
                        }
                    },
                    option = providerCredentialStatusOption(credential),
                    onClick = { onOpenCredential(credential.id) },
                )
            }
            ClickableSettingItem(
                title = if (isWebProtocol) "+ Thêm tài khoản web" else "+ Thêm API key/token",
                description = if (isWebProtocol) {
                    "Mở đăng nhập hoặc dán Session Token / Cookie để thêm tài khoản vào pool."
                } else {
                    "Thêm key vào pool của provider hiện tại."
                },
                onClick = {
                    if (isWebProtocol && onOpenWebLogin != null) {
                        onOpenWebLogin(editor.protocol, true)
                    } else {
                        onAddCredential()
                    }
                },
            )
        }
        if (pickerOptions.isNotEmpty()) {
            ClickableSettingItem(
                title = "Model (${editor.discoveredModels.size} model từ provider)",
                description = pickerOptions.firstOrNull { it.id == editor.modelId }
                    ?.let { it.modelName.ifBlank { it.modelId } }
                    ?: "Chưa chọn model",
                onClick = { showModelPicker = true },
            )
        }
        AppTextField(
            value = editor.modelId,
            onValueChange = { onChange(editor.copy(modelId = it, testStatus = AiConnectionStatus.UNVERIFIED)) },
            modifier = Modifier.fillMaxWidth(),
            label = "Nhập model ID thủ công",
            singleLine = true,
        )
        AppTextField(
            value = editor.modelName,
            onValueChange = { onChange(editor.copy(modelName = it, testStatus = AiConnectionStatus.UNVERIFIED)) },
            modifier = Modifier.fillMaxWidth(),
            label = "Tên hiển thị model",
            singleLine = true,
        )
        ClickableSettingItem(
            title = if (showAdvanced) "Ẩn cấu hình nâng cao" else "Hiện cấu hình nâng cao",
            description = "Models URL, đường dẫn giao thức và giới hạn token.",
            onClick = { showAdvanced = !showAdvanced },
        )
        if (showAdvanced) {
            DropdownListSettingItem(
                title = "Giao thức API",
                selectedValue = editor.protocol,
                displayEntries = arrayOf(
                    "OpenAI Chat Completions",
                    "OpenAI Responses",
                    "Anthropic Messages",
                    "Google Gemini",
                    "Google Gemini (Web)",
                    "ChatGPT (Web)",
                ),
                entryValues = arrayOf(
                    AiProtocol.OPENAI_CHAT_COMPLETIONS,
                    AiProtocol.OPENAI_RESPONSES,
                    AiProtocol.ANTHROPIC_MESSAGES,
                    AiProtocol.GEMINI_GENERATE_CONTENT,
                    AiProtocol.GEMINI_WEB,
                    AiProtocol.CHATGPT_WEB,
                ),
                onValueChange = {
                    onChange(editor.copy(protocol = it, testStatus = AiConnectionStatus.UNVERIFIED))
                },
            )
            AppTextField(
                value = editor.modelsUrl,
                onValueChange = { onChange(editor.copy(modelsUrl = it, testStatus = AiConnectionStatus.UNVERIFIED)) },
                modifier = Modifier.fillMaxWidth(),
                label = "Models URL",
                singleLine = true,
            )
            AppTextField(
                value = editor.chatPath,
                onValueChange = { onChange(editor.copy(chatPath = it, testStatus = AiConnectionStatus.UNVERIFIED)) },
                modifier = Modifier.fillMaxWidth(),
                label = "Chat path",
                singleLine = true,
            )
            AppTextField(
                value = editor.responsesPath,
                onValueChange = { onChange(editor.copy(responsesPath = it, testStatus = AiConnectionStatus.UNVERIFIED)) },
                modifier = Modifier.fillMaxWidth(),
                label = "Responses path",
                singleLine = true,
            )
            AppTextField(
                value = editor.messagesPath,
                onValueChange = { onChange(editor.copy(messagesPath = it, testStatus = AiConnectionStatus.UNVERIFIED)) },
                modifier = Modifier.fillMaxWidth(),
                label = "Messages path",
                singleLine = true,
            )
            AppTextField(
                value = editor.modelsPath,
                onValueChange = { onChange(editor.copy(modelsPath = it, testStatus = AiConnectionStatus.UNVERIFIED)) },
                modifier = Modifier.fillMaxWidth(),
                label = "Models path",
                singleLine = true,
            )
        }
        if (showAdvanced) AppTextField(
            value = editor.contextWindow,
            onValueChange = {
                onChange(editor.copy(contextWindow = it.filter(Char::isDigit), testStatus = AiConnectionStatus.UNVERIFIED))
            },
            modifier = Modifier.fillMaxWidth(),
            label = "Context limit",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
        )
        if (showAdvanced) AppTextField(
            value = editor.maxOutputTokens,
            onValueChange = {
                onChange(
                    editor.copy(
                        maxOutputTokens = it.filter(Char::isDigit),
                        testStatus = AiConnectionStatus.UNVERIFIED,
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
            label = "Output limit",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
        )
    }
    AiModelPickerSheet(
        show = showModelPicker,
        title = "Chọn model",
        selectedModelId = editor.modelId,
        models = pickerOptions,
        onDismissRequest = { showModelPicker = false },
        onSelect = { model ->
            onChange(
                editor.copy(
                    modelId = model.id,
                    modelName = model.modelName,
                    contextWindow = model.contextWindow.takeIf { it > 0 }?.toString()
                        ?: editor.contextWindow,
                    maxOutputTokens = model.maxOutputTokens.takeIf { it > 0 }?.toString()
                        ?: editor.maxOutputTokens,
                    testStatus = AiConnectionStatus.UNVERIFIED,
                )
            )
        },
    )
}

internal fun rebaseDerivedModelsUrl(
    previousBaseUrl: String,
    newBaseUrl: String,
    currentModelsUrl: String,
): String {
    val previousBase = previousBaseUrl.trimEnd('/')
    if (previousBase.isBlank() || !currentModelsUrl.startsWith(previousBase)) {
        return currentModelsUrl
    }
    val suffix = currentModelsUrl.removePrefix(previousBase)
    if (suffix.isNotEmpty() && !suffix.startsWith('/') && !suffix.startsWith('?')) {
        return currentModelsUrl
    }
    return newBaseUrl.trimEnd('/').let { newBase ->
        if (newBase.isBlank()) "" else newBase + suffix
    }
}

internal fun protocolForRebasedEndpoint(
    currentProtocol: String,
    previousBaseUrl: String,
    newBaseUrl: String,
): String {
    if (currentProtocol != AiProtocol.OPENAI_RESPONSES) return currentProtocol
    val movedAwayFromOpenAi = isOfficialOpenAiEndpoint(previousBaseUrl) &&
        !isOfficialOpenAiEndpoint(newBaseUrl)
    return if (movedAwayFromOpenAi) {
        AiProtocol.OPENAI_CHAT_COMPLETIONS
    } else {
        currentProtocol
    }
}

internal fun shouldClearCatalogModelForEndpoint(
    catalogProtocol: String,
    catalogBaseUrl: String,
    newBaseUrl: String,
    selectedModelId: String,
    catalogModelIds: Set<String>,
): Boolean =
    selectedModelId in catalogModelIds &&
        protocolForRebasedEndpoint(
            currentProtocol = catalogProtocol,
            previousBaseUrl = catalogBaseUrl,
            newBaseUrl = newBaseUrl,
        ) != catalogProtocol

private fun isOfficialOpenAiEndpoint(baseUrl: String): Boolean =
    runCatching { java.net.URI(baseUrl.trim()).host }
        .getOrNull()
        ?.equals("api.openai.com", ignoreCase = true) == true

@Composable
private fun ProviderConnectionTest(
    saving: Boolean,
    testStatus: String,
    testMessage: String,
    testLatencyMs: Long?,
    discoveredModelCount: Int,
    isWebProtocol: Boolean = false,
    onTest: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(enabled = !saving, onClick = onTest) {
            Text(
                if (saving) "Đang kiểm tra…"
                else if (isWebProtocol) "Kiểm tra kết nối & lấy model"
                else "Kiểm tra API key & lấy model"
            )
        }
    }
    if (testMessage.isNotBlank()) {
        ClickableSettingItem(
            title = statusLabel(testStatus),
            description = buildString {
                append(testMessage)
                testLatencyMs?.let { append(" · ").append(it).append(" ms") }
                if (discoveredModelCount > 0) {
                    append(" · ").append(discoveredModelCount).append(" model")
                }
            },
            onClick = {},
        )
    }
}

private fun providerCredentialStatusOption(credential: AiRouterCredentialUi): String = when {
    !credential.enabled -> "Tắt"
    credential.status == "relogin_required" -> "Cần đăng nhập"
    credential.status == "refreshing" -> "Đang làm mới"
    !credential.hasSecret -> "Thiếu token"
    credential.lastFailureKind != null -> credential.lastFailureKind
    else -> "Sẵn sàng"
}
