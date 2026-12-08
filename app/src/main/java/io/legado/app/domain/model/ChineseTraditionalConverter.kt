package io.legado.app.domain.model

import io.legado.app.utils.ChineseUtils

/**
 * High-performance O(1) Traditional-to-Simplified Chinese converter for DrDucBook.
 * Converts Traditional Chinese characters to Simplified Chinese to ensure maximum
 * dictionary match rates against QuickTranslator VietPhrase and Names repositories.
 */
object ChineseTraditionalConverter {

    /**
     * Converts Traditional Chinese characters in [text] to Simplified Chinese.
     * If the input is already Simplified or empty, it returns with minimal overhead.
     */
    fun toSimplified(text: String): String {
        if (text.isEmpty()) return text
        return runCatching {
            ChineseUtils.t2s(text)
        }.getOrDefault(text)
    }

    /**
     * Converts Simplified Chinese characters in [text] to Traditional Chinese.
     */
    fun toTraditional(text: String): String {
        if (text.isEmpty()) return text
        return runCatching {
            ChineseUtils.s2t(text)
        }.getOrDefault(text)
    }
}
