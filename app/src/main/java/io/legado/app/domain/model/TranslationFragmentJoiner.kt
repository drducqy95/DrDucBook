package io.legado.app.domain.model

import java.util.Locale

/** Joins provider fragments while restoring a missing word boundary only at known seams. */
object TranslationFragmentJoiner {

    fun join(fragments: Iterable<String>, targetLanguage: String): String = buildString {
        fragments.forEach { fragment ->
            appendFragment(
                output = this,
                fragment = fragment,
                targetLanguage = targetLanguage,
                insertMissingSeparator = true,
            )
        }
    }

    fun appendFragment(
        output: StringBuilder,
        fragment: String,
        targetLanguage: String,
        insertMissingSeparator: Boolean,
    ) {
        if (fragment.isEmpty()) return
        if (insertMissingSeparator && needsSeparator(output, fragment, targetLanguage)) {
            output.append(' ')
        }
        output.append(fragment)
    }

    private fun needsSeparator(output: StringBuilder, fragment: String, targetLanguage: String): Boolean {
        if (!targetLanguageUsesWordSpaces(targetLanguage) || output.isEmpty()) return false
        val left = output.last()
        val right = fragment.first()
        if (left.isWhitespace() || right.isWhitespace()) return false
        if (!right.isLetterOrDigit()) return false
        return left.isLetterOrDigit() || left in WORD_END_PUNCTUATION
    }

    private fun targetLanguageUsesWordSpaces(language: String): Boolean {
        val baseLanguage = language
            .lowercase(Locale.ROOT)
            .substringBefore('-')
            .substringBefore('_')
        return baseLanguage !in LANGUAGES_WITHOUT_INTER_WORD_SPACES
    }

    private val WORD_END_PUNCTUATION = setOf(
        '.', ',', ';', ':', '!', '?', '…', '。', '，', '；', '：', '！', '？', '、',
        '”', '’', '»', ')', ']', '}', '"', '\'', '》', '〉', '›',
    )

    private val LANGUAGES_WITHOUT_INTER_WORD_SPACES = setOf(
        "zh", "ja", "ko", "th", "lo", "km", "my",
    )
}
