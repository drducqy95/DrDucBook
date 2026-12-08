package io.legado.app.ui.book.read.manga

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.legado.app.domain.manga.MangaBookTranslationConfig
import io.legado.app.domain.manga.MangaOcrScript
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MangaTranslationOptionsSheet(
    visible: Boolean,
    initialConfig: MangaBookTranslationConfig,
    availableAiModels: List<Pair<String, String>> = emptyList(), // Pair(id, name)
    onDismissRequest: () -> Unit,
    onSaveConfig: (MangaBookTranslationConfig) -> Unit,
    onClearCacheAndRetranslate: (() -> Unit)? = null,
    onStartManualCrop: (() -> Unit)? = null,
) {
    if (!visible) return

    var enabled by remember(initialConfig) { mutableStateOf(initialConfig.enabled) }
    var selectedProvider by remember(initialConfig) { mutableStateOf(initialConfig.provider) }
    var selectedAiModelId by remember(initialConfig) { mutableStateOf(initialConfig.aiModelId) }
    var selectedSourceLang by remember(initialConfig) { mutableStateOf(initialConfig.sourceLanguage) }
    var selectedOcrScript by remember(initialConfig) { mutableStateOf(initialConfig.ocrScript) }
    var selectedTargetLang by remember(initialConfig) { mutableStateOf(initialConfig.targetLanguage) }
    var verticalReading by remember(initialConfig) { mutableStateOf(initialConfig.verticalReading) }

    var selectedPromptPresetId by remember(initialConfig) {
        mutableStateOf(initialConfig.promptPresetId ?: TranslationConstants.MANGA_PRESET_STANDARD)
    }
    var isCustomPromptEnabled by remember(initialConfig) {
        mutableStateOf(!initialConfig.customPrompt.isNullOrBlank())
    }
    var customPromptText by remember(initialConfig) {
        mutableStateOf(
            initialConfig.customPrompt ?: when (initialConfig.promptPresetId) {
                TranslationConstants.MANGA_PRESET_GAME_SYSTEM -> TranslationConstants.MANGA_PROMPT_GAME_SYSTEM
                TranslationConstants.MANGA_PRESET_ACTION -> TranslationConstants.MANGA_PROMPT_ACTION
                TranslationConstants.MANGA_PRESET_COMEDY -> TranslationConstants.MANGA_PROMPT_COMEDY
                else -> TranslationConstants.DEFAULT_MANGA_PROMPT
            }
        )
    }

    AppModalBottomSheet(
        show = visible,
        onDismissRequest = onDismissRequest,
        title = "Cấu hình dịch truyện tranh (Theo bộ)",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Toggle bật/tắt dịch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bật dịch truyện tranh cho truyện này",
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Tự động nhận diện văn bản trên tranh và đè bản dịch tiếng Việt",
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                )
            }

            // 2. Nhà cung cấp dịch (Provider) - Đầy đủ 7 Provider
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Nhà cung cấp dịch:",
                    style = LegadoTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val providers = listOf(
                        TranslationConstants.PROVIDER_QUICK_TRANSLATOR to "Quick Translator",
                        TranslationConstants.PROVIDER_HAN_VIET to "Hán Việt",
                        TranslationConstants.PROVIDER_NMT to "NMT Offline (Marian)",
                        TranslationConstants.PROVIDER_LOCAL_AI to "Local AI",
                        TranslationConstants.PROVIDER_ML_KIT to "Google ML Kit (Offline)",
                        TranslationConstants.PROVIDER_GOOGLE to "Google Translate",
                        TranslationConstants.PROVIDER_APP_AI to "AI Cloud (AI Router)",
                    )
                    providers.forEach { (id, label) ->
                        FilterChip(
                            selected = selectedProvider == id,
                            onClick = { selectedProvider = id },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // 2b. Chọn Model AI (khi chọn AI Cloud hoặc Local AI)
            if ((selectedProvider == TranslationConstants.PROVIDER_APP_AI || selectedProvider == TranslationConstants.PROVIDER_LOCAL_AI) && availableAiModels.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Chọn Model AI:",
                        style = LegadoTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableAiModels.forEach { (modelId, modelName) ->
                            FilterChip(
                                selected = selectedAiModelId == modelId || (selectedAiModelId == null && modelId == availableAiModels.first().first),
                                onClick = { selectedAiModelId = modelId },
                                label = { Text(modelName) },
                            )
                        }
                    }
                }
            }

            // 2c. Manga Prompt Presets & Custom Prompt Editor (khi chọn AI Cloud hoặc Local AI)
            if (selectedProvider == TranslationConstants.PROVIDER_APP_AI || selectedProvider == TranslationConstants.PROVIDER_LOCAL_AI) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Phong cách dịch / Prompt truyện tranh:",
                        style = LegadoTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val presets = listOf(
                            TranslationConstants.MANGA_PRESET_STANDARD to "Hội thoại chuẩn",
                            TranslationConstants.MANGA_PRESET_GAME_SYSTEM to "Bảng trạng thái Game (Manhwa)",
                            TranslationConstants.MANGA_PRESET_ACTION to "Hành động / Shonen",
                            TranslationConstants.MANGA_PRESET_COMEDY to "Đời thường / Hài hước",
                        )
                        presets.forEach { (id, label) ->
                            FilterChip(
                                selected = selectedPromptPresetId == id,
                                onClick = {
                                    selectedPromptPresetId = id
                                    if (!isCustomPromptEnabled) {
                                        customPromptText = when (id) {
                                            TranslationConstants.MANGA_PRESET_GAME_SYSTEM -> TranslationConstants.MANGA_PROMPT_GAME_SYSTEM
                                            TranslationConstants.MANGA_PRESET_ACTION -> TranslationConstants.MANGA_PROMPT_ACTION
                                            TranslationConstants.MANGA_PRESET_COMEDY -> TranslationConstants.MANGA_PROMPT_COMEDY
                                            else -> TranslationConstants.DEFAULT_MANGA_PROMPT
                                        }
                                    }
                                },
                                label = { Text(label) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Tùy biến Prompt cho bộ truyện này",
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
                            onValueChange = { customPromptText = it },
                            label = { Text("Nội dung Prompt tùy chỉnh") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            textStyle = LegadoTheme.typography.bodySmall,
                            placeholder = { Text("Nhập hướng dẫn dịch cho AI...") },
                        )
                    }
                }
            }

            // 3. Ngôn ngữ nguồn (Source Language)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Ngôn ngữ nguồn truyện gốc:",
                    style = LegadoTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val sourceLanguages = listOf(
                        Triple("zh", "Tiếng Trung", MangaOcrScript.CHINESE),
                        Triple("ja", "Tiếng Nhật", MangaOcrScript.JAPANESE),
                        Triple("ko", "Tiếng Hàn", MangaOcrScript.KOREAN),
                        Triple("en", "Tiếng Anh", MangaOcrScript.LATIN),
                    )
                    sourceLanguages.forEach { (code, label, defaultScript) ->
                        FilterChip(
                            selected = selectedSourceLang == code,
                            onClick = {
                                selectedSourceLang = code
                                selectedOcrScript = defaultScript
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // 4. Gói nhận dạng OCR
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Gói nhận dạng ký tự (OCR):",
                    style = LegadoTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val ocrScripts = listOf(
                        MangaOcrScript.CHINESE to "Trung Quốc (PaddleOCR MNN Ngoại tuyến)",
                        MangaOcrScript.JAPANESE to "Nhật Bản (PaddleOCR MNN Ngoại tuyến)",
                        MangaOcrScript.LATIN to "Chữ Latin / Anh (PaddleOCR MNN Ngoại tuyến)",
                        MangaOcrScript.KOREAN to "Hàn Quốc (PaddleOCR MNN Ngoại tuyến)",
                    )
                    ocrScripts.forEach { (script, label) ->
                        FilterChip(
                            selected = selectedOcrScript == script,
                            onClick = { selectedOcrScript = script },
                            label = { Text(label) },
                        )
                    }
                }
                Text(
                    text = "⚡ 100% Động cơ PaddleOCR PP-OCRv6 MNN ngoại tuyến siêu tốc (<30ms) hỗ trợ tiếng Trung, Nhật, Anh/Latin và Hàn.",
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.primary,
                )
            }

            // 5. Ngôn ngữ đích (Target Language)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Ngôn ngữ dịch đích:",
                    style = LegadoTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val targetLanguages = listOf(
                        TranslationConstants.TARGET_VIETNAMESE to "Tiếng Việt (Khuyên dùng)",
                        "en" to "English (Tiếng Anh)",
                    )
                    targetLanguages.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedTargetLang == code,
                            onClick = { selectedTargetLang = code },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // 6. Đọc cột dọc
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Thứ tự đọc dọc (Manga Nhật Bản)",
                        style = LegadoTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Thứ tự đọc từ phải sang trái, từ trên xuống dưới",
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = verticalReading,
                    onCheckedChange = { verticalReading = it },
                )
            }

            if (onStartManualCrop != null) {
                OutlinedButton(
                    onClick = onStartManualCrop,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Quét & thêm ô thoại thủ công")
                }
            }

            Spacer(Modifier.height(8.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onClearCacheAndRetranslate != null) {
                    OutlinedButton(onClick = onClearCacheAndRetranslate) {
                        Text("Xóa cache")
                    }
                } else {
                    Spacer(Modifier.height(1.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismissRequest) {
                        Text("Hủy")
                    }
                    Button(
                        onClick = {
                            val finalPrompt = if (isCustomPromptEnabled) {
                                customPromptText.trim().takeIf { it.isNotEmpty() }
                            } else {
                                when (selectedPromptPresetId) {
                                    TranslationConstants.MANGA_PRESET_GAME_SYSTEM -> TranslationConstants.MANGA_PROMPT_GAME_SYSTEM
                                    TranslationConstants.MANGA_PRESET_ACTION -> TranslationConstants.MANGA_PROMPT_ACTION
                                    TranslationConstants.MANGA_PRESET_COMEDY -> TranslationConstants.MANGA_PROMPT_COMEDY
                                    else -> TranslationConstants.DEFAULT_MANGA_PROMPT
                                }
                            }
                            val newConfig = MangaBookTranslationConfig(
                                enabled = enabled,
                                provider = selectedProvider,
                                aiModelId = selectedAiModelId,
                                promptPresetId = selectedPromptPresetId,
                                customPrompt = finalPrompt,
                                sourceLanguage = selectedSourceLang,
                                ocrScript = selectedOcrScript,
                                targetLanguage = selectedTargetLang,
                                verticalReading = verticalReading,
                            )
                            onSaveConfig(newConfig)
                        }
                    ) {
                        Text("Lưu & Áp dụng")
                    }
                }
            }
        }
    }
}
