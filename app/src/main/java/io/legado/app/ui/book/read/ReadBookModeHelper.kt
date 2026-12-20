package io.legado.app.ui.book.read

import android.net.Uri
import androidx.core.graphics.ColorUtils as AndroidColorUtils
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.model.ReaderContentMode

internal const val LIGHT_LUMINANCE_THRESHOLD = 0.35

internal fun resolveProviderReaderContentMode(llmProvider: String): ReaderContentMode =
    when (llmProvider) {
        TranslationConstants.PROVIDER_GOOGLE -> ReaderContentMode.GOOGLE
        TranslationConstants.PROVIDER_ML_KIT -> ReaderContentMode.ML_KIT
        TranslationConstants.PROVIDER_QUICK_TRANSLATOR -> ReaderContentMode.QUICK_TRANSLATOR
        TranslationConstants.PROVIDER_LOCAL_AI -> ReaderContentMode.LOCAL_AI
        TranslationConstants.PROVIDER_NMT -> ReaderContentMode.NMT
        TranslationConstants.PROVIDER_VBOOK_TRANSLATOR -> ReaderContentMode.VBOOK_TRANSLATOR
        else -> ReaderContentMode.AI
    }

internal fun resolveAvailableReaderContentModes(
    isVietnamese: Boolean,
    llmProvider: String,
    hasInstalledVbookTranslator: Boolean,
): List<ReaderContentMode> = buildList {
    add(ReaderContentMode.RAW)
    if (isVietnamese) {
        add(ReaderContentMode.REWRITE)
    } else {
        add(ReaderContentMode.TRANSLATION)
        add(ReaderContentMode.HAN_VIET)
        add(ReaderContentMode.QUICK_TRANSLATOR)
        val providerMode = resolveProviderReaderContentMode(llmProvider)
        if (providerMode != ReaderContentMode.QUICK_TRANSLATOR &&
            providerMode != ReaderContentMode.HAN_VIET
        ) {
            add(providerMode)
        }
        if (providerMode != ReaderContentMode.VBOOK_TRANSLATOR && hasInstalledVbookTranslator) {
            add(ReaderContentMode.VBOOK_TRANSLATOR)
        }
    }
}.distinct()

internal fun isReadBgLightColor(colorInt: Int): Boolean {
    // io.legado.app.utils.ColorUtils.isColorLight uses >= 0.5, which misclassifies
    // warm light backgrounds such as 0xFFC5B098 as dark.
    return AndroidColorUtils.calculateLuminance(colorInt) >= LIGHT_LUMINANCE_THRESHOLD
}

internal fun Int.coerceSearchResultIndex(resultSize: Int): Int {
    return if (resultSize <= 0) 0 else coerceIn(0, resultSize - 1)
}

internal fun String.isHttpTtsImportUri(): Boolean {
    val uri = runCatching { Uri.parse(this) }.getOrNull() ?: return false
    return uri.scheme in setOf("legado", "yuedu") &&
        uri.host == "import" &&
        uri.path.equals("/httpTTS", ignoreCase = true)
}
