package io.legado.app.help.config

import io.legado.app.constant.PreferKey
import io.legado.app.domain.model.QuickTranslationPronounMode
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.model.translation.HachimiOnnxModelRegistry
import io.legado.app.help.config.prefDelegate

object TranslationConfig {

    var llmTranslateEnabled by prefDelegate(
        PreferKey.llmTranslateEnabled,
        false
    )

    private var storedLlmProvider by prefDelegate(
        PreferKey.llmProvider,
        "google"
    )

    var llmProvider: String
        get() = when (storedLlmProvider) {
            TranslationConstants.PROVIDER_OPENAI -> TranslationConstants.PROVIDER_APP_AI
            else -> storedLlmProvider
        }
        set(value) {
            storedLlmProvider = value
        }

    var llmBaseUrl by prefDelegate(
        PreferKey.llmBaseUrl,
        ""
    )

    var llmApiKey by prefDelegate(
        PreferKey.llmApiKey,
        ""
    )

    var llmModel by prefDelegate(
        PreferKey.llmModel,
        ""
    )

    var llmTargetLanguage by prefDelegate(
        PreferKey.llmTargetLanguage,
        TranslationConstants.TARGET_VIETNAMESE
    )

    var mlKitSourceLanguage by prefDelegate(
        PreferKey.mlKitSourceLanguage,
        "auto"
    )

    val mlKitSourceLanguages: List<Pair<String, String>> by lazy {
        val vietnamese = java.util.Locale.forLanguageTag("vi")
        val autoOption = listOf("auto" to "Tự động nhận diện")
        val commonLanguages = listOf(
            "zh" to "Tiếng Trung (Trung Quốc)",
            "vi" to "Tiếng Việt",
            "en" to "Tiếng Anh (English)",
            "ja" to "Tiếng Nhật (日本語)",
            "ko" to "Tiếng Hàn (한국어)",
            "fr" to "Tiếng Pháp (Français)",
            "de" to "Tiếng Đức (Deutsch)",
            "es" to "Tiếng Tây Ban Nha (Español)",
            "ru" to "Tiếng Nga (Русский)",
        )
        val others = com.google.mlkit.nl.translate.TranslateLanguage.getAllLanguages()
            .distinct()
            .filterNot { lang -> commonLanguages.any { it.first == lang } }
            .map { lang ->
                lang to java.util.Locale.forLanguageTag(lang)
                    .getDisplayName(vietnamese)
                    .replaceFirstChar { it.titlecase(vietnamese) }
            }
            .sortedBy { it.second }
        autoOption + commonLanguages + others
    }

    val mlKitTargetLanguages: List<Pair<String, String>> by lazy {
        mlKitSourceLanguages.filterNot { it.first == "auto" }
    }

    private var storedLlmMaxCharsPerChunk by prefDelegate(
        PreferKey.llmMaxCharsPerChunk,
        1000
    )
    private var llmChunkTuningVersion by prefDelegate(
        PreferKey.llmChunkTuningVersion,
        0,
    )
    var llmMaxCharsPerChunk: Int
        get() {
            if (llmChunkTuningVersion < CURRENT_LLM_CHUNK_TUNING_VERSION) {
                if (storedLlmMaxCharsPerChunk == 10000) storedLlmMaxCharsPerChunk = 1000
                llmChunkTuningVersion = CURRENT_LLM_CHUNK_TUNING_VERSION
            }
            return storedLlmMaxCharsPerChunk.coerceIn(MIN_CHUNK_CHARS, MAX_CHUNK_CHARS)
        }
        set(value) {
            storedLlmMaxCharsPerChunk = value.coerceIn(MIN_CHUNK_CHARS, MAX_CHUNK_CHARS)
            llmChunkTuningVersion = CURRENT_LLM_CHUNK_TUNING_VERSION
        }

    var llmConcurrentChunks by prefDelegate(
        PreferKey.llmConcurrentChunks,
        2
    )

    private var storedAiMaxCharsPerChunk by prefDelegate(
        PreferKey.aiTranslationMaxCharsPerChunk,
        OPTIMIZED_AI_CHUNK_CHARS,
    )
    private var aiChunkTuningVersion by prefDelegate(
        PreferKey.aiTranslationChunkTuningVersion,
        0,
    )
    var aiMaxCharsPerChunk: Int
        get() {
            if (aiChunkTuningVersion < CURRENT_AI_CHUNK_TUNING_VERSION) {
                if (storedAiMaxCharsPerChunk == LEGACY_AI_CHUNK_CHARS) {
                    storedAiMaxCharsPerChunk = OPTIMIZED_AI_CHUNK_CHARS
                }
                aiChunkTuningVersion = CURRENT_AI_CHUNK_TUNING_VERSION
            }
            return storedAiMaxCharsPerChunk.coerceIn(MIN_CHUNK_CHARS, MAX_CHUNK_CHARS)
        }
        set(value) {
            storedAiMaxCharsPerChunk = value.coerceIn(MIN_CHUNK_CHARS, MAX_CHUNK_CHARS)
            aiChunkTuningVersion = CURRENT_AI_CHUNK_TUNING_VERSION
        }

    private var storedAiConcurrentChunks by prefDelegate(
        PreferKey.aiTranslationConcurrentChunks,
        1,
    )
    var aiConcurrentChunks: Int
        get() {
            if (aiChunkTuningVersion < CURRENT_AI_CHUNK_TUNING_VERSION) {
                aiChunkTuningVersion = CURRENT_AI_CHUNK_TUNING_VERSION
            }
            return storedAiConcurrentChunks.coerceIn(1, 4)
        }
        set(value) {
            storedAiConcurrentChunks = value.coerceIn(1, 4)
        }

    var llmRetryCount by prefDelegate(
        PreferKey.llmRetryCount,
        2
    )

    private var storedLlmTemperature by prefDelegate(
        PreferKey.llmTemperature,
        TranslationConstants.DEFAULT_TEMPERATURE
    )

    var llmTemperature: Float
        get() = storedLlmTemperature.coerceIn(MIN_TEMPERATURE, MAX_TEMPERATURE)
        set(value) {
            storedLlmTemperature = value.coerceIn(MIN_TEMPERATURE, MAX_TEMPERATURE)
        }

    var llmPrompt by prefDelegate(
        PreferKey.llmPrompt,
        TranslationConstants.DEFAULT_PROMPT
    )

    var autoTranslateEnabled by prefDelegate(
        PreferKey.translationAutoEnabled,
        false,
    )

    var autoTranslateWifiOnly by prefDelegate(
        PreferKey.translationAutoWifiOnly,
        true,
    )

    var dynamicUiTranslationEnabled by prefDelegate(
        PreferKey.translationDynamicUiEnabled,
        true,
    )

    var quickTranslationPronounMode by prefDelegate(
        PreferKey.quickTranslationPronounMode,
        QuickTranslationPronounMode.default.value,
    )

    var promptPipelineInitialized by prefDelegate(
        PreferKey.translationPromptPipelineInitialized,
        false,
    )

    private var storedNmtMaxCharsPerChunk by prefDelegate(
        PreferKey.nmtMaxCharsPerChunk,
        512,
    )
    private var nmtChunkTuningVersion by prefDelegate(
        PreferKey.nmtChunkTuningVersion,
        0,
    )
    var nmtMaxCharsPerChunk: Int
        get() {
            migrateNmtTuning()
            return storedNmtMaxCharsPerChunk.coerceIn(NMT_MIN_CHUNK_CHARS, NMT_MAX_CHUNK_CHARS)
        }
        set(value) {
            storedNmtMaxCharsPerChunk = value.coerceIn(NMT_MIN_CHUNK_CHARS, NMT_MAX_CHUNK_CHARS)
            nmtChunkTuningVersion = CURRENT_NMT_CHUNK_TUNING_VERSION
        }

    private var storedNmtSourceTokenBudget by prefDelegate(
        PreferKey.nmtSourceTokenBudget,
        64,
    )
    var nmtSourceTokenBudget: Int
        get() {
            migrateNmtTuning()
            return storedNmtSourceTokenBudget.coerceIn(32, 320)
        }
        set(value) {
            storedNmtSourceTokenBudget = value.coerceIn(32, 320)
            nmtChunkTuningVersion = CURRENT_NMT_CHUNK_TUNING_VERSION
        }

    var nmtSourcePrompt by prefDelegate(
        PreferKey.nmtSourcePrompt,
        "",
    )

    private var storedNmtMaxNewTokens by prefDelegate(
        PreferKey.nmtMaxNewTokens,
        192,
    )
    var nmtMaxNewTokens: Int
        get() {
            migrateNmtTuning()
            return storedNmtMaxNewTokens.coerceIn(32, 256)
        }
        set(value) {
            storedNmtMaxNewTokens = value.coerceIn(32, 256)
            nmtChunkTuningVersion = CURRENT_NMT_CHUNK_TUNING_VERSION
        }

    private var storedNmtRepetitionPenalty by prefDelegate(
        PreferKey.nmtRepetitionPenalty,
        1.2f,
    )
    var nmtRepetitionPenalty: Float
        get() = storedNmtRepetitionPenalty.coerceIn(1f, 2f)
        set(value) { storedNmtRepetitionPenalty = value.coerceIn(1f, 2f) }

    var nmtNoRepeatBigram by prefDelegate(
        PreferKey.nmtNoRepeatBigram,
        true,
    )

    var nmtRetryMissingTerms by prefDelegate(
        PreferKey.nmtRetryMissingTerms,
        true,
    )

    var nmtActiveModelId by prefDelegate(
        PreferKey.nmtActiveModelId,
        HachimiOnnxModelRegistry.DEFAULT_MODEL_ID,
    )

    private var storedNmtBeamWidth by prefDelegate(
        PreferKey.nmtBeamWidth,
        4,
    )
    var nmtBeamWidth: Int
        get() = storedNmtBeamWidth.coerceIn(1, 8)
        set(value) {
            storedNmtBeamWidth = value.coerceIn(1, 8)
        }

    private var storedQuickTranslationBeamWidth by prefDelegate(
        PreferKey.quickTranslationBeamWidth,
        3,
    )
    var quickTranslationBeamWidth: Int
        get() = storedQuickTranslationBeamWidth.coerceIn(1, 5)
        set(value) {
            storedQuickTranslationBeamWidth = value.coerceIn(1, 5)
        }

    var localAiModelPath by prefDelegate(
        PreferKey.localAiModelPath,
        "",
    )

    var vbookTranslatorPluginId by prefDelegate(
        PreferKey.vbookTranslatorPluginId,
        "",
    )

    private var storedLocalAiTemperature by prefDelegate(
        PreferKey.localAiTemperature,
        0.7f,
    )
    var localAiTemperature: Float
        get() = storedLocalAiTemperature.coerceIn(MIN_TEMPERATURE, MAX_TEMPERATURE)
        set(value) {
            storedLocalAiTemperature = value.coerceIn(MIN_TEMPERATURE, MAX_TEMPERATURE)
        }

    private var storedLocalAiTopP by prefDelegate(
        PreferKey.localAiTopP,
        0.6f,
    )
    var localAiTopP: Float
        get() = storedLocalAiTopP.coerceIn(0f, 1f)
        set(value) {
            storedLocalAiTopP = value.coerceIn(0f, 1f)
        }

    private var storedLocalAiTopK by prefDelegate(
        PreferKey.localAiTopK,
        20,
    )
    var localAiTopK: Int
        get() = storedLocalAiTopK.coerceIn(1, 100)
        set(value) {
            storedLocalAiTopK = value.coerceIn(1, 100)
        }

    private var storedLocalAiRepetitionPenalty by prefDelegate(
        PreferKey.localAiRepetitionPenalty,
        1.05f,
    )
    var localAiRepetitionPenalty: Float
        get() = storedLocalAiRepetitionPenalty.coerceIn(1f, 2f)
        set(value) {
            storedLocalAiRepetitionPenalty = value.coerceIn(1f, 2f)
        }

    private var storedLocalAiMaxCharsPerChunk by prefDelegate(
        PreferKey.localAiMaxCharsPerChunk,
        640,
    )
    var localAiMaxCharsPerChunk: Int
        get() = storedLocalAiMaxCharsPerChunk.coerceIn(MIN_CHUNK_CHARS, MAX_CHUNK_CHARS)
        set(value) {
            storedLocalAiMaxCharsPerChunk = value.coerceIn(MIN_CHUNK_CHARS, MAX_CHUNK_CHARS)
        }

    private var storedLocalAiPrompt by prefDelegate(
        PreferKey.localAiPrompt,
        "",
    )
    var localAiPrompt: String
        get() = storedLocalAiPrompt
        set(value) {
            storedLocalAiPrompt = value.trim()
        }

    private var storedAutoTranslateNextChapters by prefDelegate(
        PreferKey.translationAutoNextChapters,
        3,
    )

    var autoTranslateNextChapters: Int
        get() = storedAutoTranslateNextChapters.coerceIn(0, 20)
        set(value) {
            storedAutoTranslateNextChapters = value.coerceIn(0, 20)
        }

    var autoRewriteEnabled by prefDelegate(
        PreferKey.rewriteAutoEnabled,
        false,
    )

    private var storedAutoRewriteNextChapters by prefDelegate(
        PreferKey.rewriteAutoNextChapters,
        3,
    )

    var autoRewriteNextChapters: Int
        get() = storedAutoRewriteNextChapters.coerceIn(0, 20)
        set(value) {
            storedAutoRewriteNextChapters = value.coerceIn(0, 20)
        }

    var rewritePresetId by prefDelegate(
        PreferKey.rewritePresetId,
        "default_polish",
    )

    var rewriteCustomPrompt by prefDelegate(
        PreferKey.rewriteCustomPrompt,
        "",
    )

    var geminiWebMultiTurnEnabled by prefDelegate(
        PreferKey.geminiWebMultiTurnEnabled,
        true,
    )

    // Delegate constants to domain layer
    const val PROVIDER_OPENAI = TranslationConstants.PROVIDER_OPENAI
    const val PROVIDER_APP_AI = TranslationConstants.PROVIDER_APP_AI
    const val PROVIDER_LOCAL_AI = TranslationConstants.PROVIDER_LOCAL_AI
    const val PROVIDER_GOOGLE = TranslationConstants.PROVIDER_GOOGLE
    const val PROVIDER_QUICK_TRANSLATOR = TranslationConstants.PROVIDER_QUICK_TRANSLATOR
    const val PROVIDER_NMT = TranslationConstants.PROVIDER_NMT
    const val PROVIDER_ML_KIT = TranslationConstants.PROVIDER_ML_KIT
    val providerDisplayNames get() = TranslationConstants.providerDisplayNames
    val providerValues get() = TranslationConstants.providerValues
    val targetLanguages get() = TranslationConstants.targetLanguages
    const val MIN_TEMPERATURE = TranslationConstants.MIN_TEMPERATURE
    const val MAX_TEMPERATURE = TranslationConstants.MAX_TEMPERATURE
    const val DEFAULT_TEMPERATURE = TranslationConstants.DEFAULT_TEMPERATURE
    const val DEFAULT_PROMPT = TranslationConstants.DEFAULT_PROMPT
    const val OUTPUT_FORMAT = TranslationConstants.OUTPUT_FORMAT
    const val MIN_CHUNK_CHARS = 10
    const val MAX_CHUNK_CHARS = 10000
    const val NMT_MIN_CHUNK_CHARS = 256
    const val NMT_MAX_CHUNK_CHARS = 2000
    private const val LEGACY_AI_CHUNK_CHARS = 6000
    private const val OPTIMIZED_AI_CHUNK_CHARS = 1000
    private const val CURRENT_AI_CHUNK_TUNING_VERSION = 2
    private const val CURRENT_LLM_CHUNK_TUNING_VERSION = 1
    private const val CURRENT_NMT_CHUNK_TUNING_VERSION = 1
    private fun migrateNmtTuning() {
        if (nmtChunkTuningVersion >= CURRENT_NMT_CHUNK_TUNING_VERSION) return
        if (storedNmtMaxCharsPerChunk == 1000) storedNmtMaxCharsPerChunk = 512
        if (storedNmtSourceTokenBudget == 96) storedNmtSourceTokenBudget = 64
        if (storedNmtMaxNewTokens == 240) storedNmtMaxNewTokens = 192
        storedNmtMaxCharsPerChunk = storedNmtMaxCharsPerChunk.coerceIn(NMT_MIN_CHUNK_CHARS, NMT_MAX_CHUNK_CHARS)
        storedNmtSourceTokenBudget = storedNmtSourceTokenBudget.coerceIn(32, 320)
        storedNmtMaxNewTokens = storedNmtMaxNewTokens.coerceIn(32, 256)
        nmtChunkTuningVersion = CURRENT_NMT_CHUNK_TUNING_VERSION
    }
}
