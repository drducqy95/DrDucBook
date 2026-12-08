package io.legado.app.domain.manga

import androidx.compose.runtime.Stable
import io.legado.app.domain.model.TranslationConstants
import kotlinx.serialization.Serializable

@Stable
@Serializable
data class MangaBookTranslationConfig(
    val enabled: Boolean = true,
    val provider: String = TranslationConstants.PROVIDER_QUICK_TRANSLATOR,
    val aiModelId: String? = null,
    val promptPresetId: String? = null,
    val customPrompt: String? = null,
    val temperature: Float? = null,
    val sourceLanguage: String = "zh",
    val ocrScript: MangaOcrScript = MangaOcrScript.CHINESE,
    val targetLanguage: String = TranslationConstants.TARGET_VIETNAMESE,
    val verticalReading: Boolean = false,
)
