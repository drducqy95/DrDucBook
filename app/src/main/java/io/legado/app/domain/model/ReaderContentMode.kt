package io.legado.app.domain.model

enum class ReaderContentMode {
    RAW,
    TRANSLATION,
    HAN_VIET,
    QUICK_TRANSLATOR,
    GOOGLE,
    ML_KIT,
    AI,
    LOCAL_AI,
    NMT,
    REWRITE,
    VBOOK_TRANSLATOR,
}

data class ReaderTranslationCacheIdentity(
    val provider: String,
    val targetLanguage: String,
)

fun ReaderContentMode.translationCacheIdentity(
    selectedTargetLanguage: String,
    vbookTranslatorPluginId: String = "",
): ReaderTranslationCacheIdentity? = when (this) {
    ReaderContentMode.RAW -> null
    ReaderContentMode.TRANSLATION -> null
    ReaderContentMode.HAN_VIET -> ReaderTranslationCacheIdentity(
        provider = TranslationConstants.PROVIDER_HAN_VIET,
        targetLanguage = TranslationConstants.TARGET_VIETNAMESE,
    )
    ReaderContentMode.QUICK_TRANSLATOR -> ReaderTranslationCacheIdentity(
        provider = TranslationConstants.PROVIDER_QUICK_TRANSLATOR,
        targetLanguage = TranslationConstants.TARGET_VIETNAMESE,
    )
    ReaderContentMode.GOOGLE -> ReaderTranslationCacheIdentity(
        provider = TranslationConstants.PROVIDER_GOOGLE,
        targetLanguage = selectedTargetLanguage,
    )
    ReaderContentMode.ML_KIT -> ReaderTranslationCacheIdentity(
        provider = TranslationConstants.PROVIDER_ML_KIT,
        targetLanguage = selectedTargetLanguage,
    )
    ReaderContentMode.AI -> ReaderTranslationCacheIdentity(
        provider = TranslationConstants.PROVIDER_APP_AI,
        targetLanguage = selectedTargetLanguage,
    )
    ReaderContentMode.LOCAL_AI -> ReaderTranslationCacheIdentity(
        provider = TranslationConstants.PROVIDER_LOCAL_AI,
        targetLanguage = selectedTargetLanguage,
    )
    ReaderContentMode.NMT -> ReaderTranslationCacheIdentity(
        provider = TranslationConstants.PROVIDER_NMT,
        targetLanguage = TranslationConstants.TARGET_VIETNAMESE,
    )
    ReaderContentMode.REWRITE -> ReaderTranslationCacheIdentity(
        provider = TranslationConstants.PROVIDER_REWRITE,
        targetLanguage = TranslationConstants.TARGET_VIETNAMESE,
    )
    ReaderContentMode.VBOOK_TRANSLATOR -> ReaderTranslationCacheIdentity(
        provider = if (vbookTranslatorPluginId.isNotBlank()) {
            "${TranslationConstants.PROVIDER_VBOOK_TRANSLATOR}:$vbookTranslatorPluginId"
        } else {
            TranslationConstants.PROVIDER_VBOOK_TRANSLATOR
        },
        targetLanguage = selectedTargetLanguage,
    )
}

fun ReaderContentMode.displaysTranslationProvider(
    provider: String,
    selectedTargetLanguage: String,
    vbookTranslatorPluginId: String = "",
): Boolean = when (this) {
    ReaderContentMode.TRANSLATION -> TranslationConstants.preferredContentProviders(
        selectedTargetLanguage
    ).any { it.provider == provider }
    ReaderContentMode.VBOOK_TRANSLATOR -> if (vbookTranslatorPluginId.isNotBlank()) {
        provider == "${TranslationConstants.PROVIDER_VBOOK_TRANSLATOR}:$vbookTranslatorPluginId" ||
            provider == TranslationConstants.PROVIDER_VBOOK_TRANSLATOR
    } else {
        provider == TranslationConstants.PROVIDER_VBOOK_TRANSLATOR ||
            provider.startsWith("${TranslationConstants.PROVIDER_VBOOK_TRANSLATOR}:")
    }
    else -> translationCacheIdentity(selectedTargetLanguage)?.provider == provider
}

fun ReaderContentMode.supportsQuickDictionaryEditing(): Boolean = true
