package io.legado.app.help.text

import io.legado.app.data.entities.TtsWordReplace
import java.util.Locale

/**
 * Intelligent letter-to-pacing suggester and rule template wizard for TTS.
 * Generates natural Vietnamese phonetic spell-out expansions with silence/pacing pauses (`_`),
 * matching Piper ONNX silence token representation.
 */
object TtsPacingSuggester {

    private val LETTER_PRONUNCIATION_MAP = mapOf(
        'A' to "Ây",
        'B' to "Bi",
        'C' to "Xi",
        'D' to "Đi",
        'E' to "I",
        'F' to "Ép",
        'G' to "Ji",
        'H' to "Hát",
        'I' to "Ai",
        'J' to "Giây",
        'K' to "Cay",
        'L' to "En-lờ",
        'M' to "Em-mờ",
        'N' to "En-nờ",
        'O' to "Ô",
        'P' to "Pi",
        'Q' to "Ciu",
        'R' to "A",
        'S' to "Ét",
        'T' to "Ti",
        'U' to "U",
        'V' to "Vi",
        'W' to "Đúp-liu",
        'X' to "Ích",
        'Y' to "Guai",
        'Z' to "Zét",
    )

    private val DIGIT_PRONUNCIATION_MAP = mapOf(
        '0' to "Không",
        '1' to "Một",
        '2' to "Hai",
        '3' to "Ba",
        '4' to "Bốn",
        '5' to "Năm",
        '6' to "Sáu",
        '7' to "Bảy",
        '8' to "Tám",
        '9' to "Chín",
    )

    /**
     * Converts an English initialism like "API", "UI", "PDF", "4G" into a paced
     * phonetic sequence e.g. "Ây _ Pi _ Ai", "U _ Ai", "Pi _ Đi _ Ép", "Bốn _ Ji".
     */
    fun suggestInitialismPacing(input: String): String {
        val clean = input.trim()
        if (clean.isEmpty()) return ""

        val tokens = mutableListOf<String>()
        for (ch in clean) {
            val upper = ch.uppercaseChar()
            when {
                LETTER_PRONUNCIATION_MAP.containsKey(upper) -> {
                    tokens.add(LETTER_PRONUNCIATION_MAP[upper]!!)
                }
                DIGIT_PRONUNCIATION_MAP.containsKey(ch) -> {
                    tokens.add(DIGIT_PRONUNCIATION_MAP[ch]!!)
                }
                ch == '.' || ch == '-' || ch == '/' -> {
                    // Skip or keep punctuation
                }
                ch.isWhitespace() -> {
                    // keep space separation
                }
            }
        }

        return tokens.joinToString(" _ ")
    }

    /**
     * Checks if the word is an acronym or initialism candidate (e.g. 2-6 letters, mostly uppercase).
     */
    fun isAcronymCandidate(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.length !in 2..8) return false
        val lettersOnly = trimmed.filter { it.isLetter() }
        if (lettersOnly.length < 2) return false
        return lettersOnly.all { it.isUpperCase() }
    }

    /**
     * Formats word boundary regex safely.
     */
    fun formatWordBoundaryPattern(word: String, caseInsensitive: Boolean = false): String {
        val escaped = Regex.escape(word.trim())
        val prefix = if (caseInsensitive) "(?i)" else ""
        return """$prefix\b$escaped\b"""
    }

    enum class RuleWizardCategory(val title: String, val defaultGroup: String) {
        CUSTOM("Tùy chỉnh", "Tùy chỉnh"),
        VIETNAMESE_ABBR("Viết tắt tiếng Việt", "Viết tắt VN"),
        INITIALISM_EN("Đánh vần EN (API -> Ây _ Pi _ Ai)", "Đánh vần EN"),
        ACRONYM_EN("Đọc từ EN (AI -> Ây ai, NASA -> Na sa)", "Đọc từ (Acronym)"),
        UNITS("Đơn vị đo lường (km, kg, ...)", "Đơn vị đo"),
        TRASH_FILTER("Lọc rác / Watermark", "Lọc rác"),
    }

    /**
     * Creates a pre-populated rule instance based on wizard category.
     */
    fun createWizardRule(
        category: RuleWizardCategory,
        inputPattern: String = "",
        inputReplacement: String = "",
    ): TtsWordReplace {
        val trimmed = inputPattern.trim()
        return when (category) {
            RuleWizardCategory.INITIALISM_EN -> {
                val pacing = suggestInitialismPacing(trimmed)
                val finalReplacement = if (inputReplacement.isNotBlank()) inputReplacement else pacing
                TtsWordReplace(
                    ruleName = if (trimmed.isNotBlank()) "$trimmed -> $finalReplacement" else "Đánh vần từ viết tắt",
                    group = category.defaultGroup,
                    pattern = if (trimmed.isNotBlank()) formatWordBoundaryPattern(trimmed, caseInsensitive = true) else "",
                    replacement = finalReplacement,
                    isRegex = true,
                    isEnabled = true,
                )
            }
            RuleWizardCategory.VIETNAMESE_ABBR -> {
                TtsWordReplace(
                    ruleName = if (trimmed.isNotBlank() && inputReplacement.isNotBlank()) "$trimmed -> $inputReplacement" else "Mở rộng viết tắt tiếng Việt",
                    group = category.defaultGroup,
                    pattern = if (trimmed.isNotBlank()) formatWordBoundaryPattern(trimmed, caseInsensitive = false) else "",
                    replacement = inputReplacement,
                    isRegex = true,
                    isEnabled = true,
                )
            }
            RuleWizardCategory.ACRONYM_EN -> {
                TtsWordReplace(
                    ruleName = if (trimmed.isNotBlank() && inputReplacement.isNotBlank()) "$trimmed -> $inputReplacement" else "Đọc từ viết tắt",
                    group = category.defaultGroup,
                    pattern = if (trimmed.isNotBlank()) formatWordBoundaryPattern(trimmed, caseInsensitive = true) else "",
                    replacement = inputReplacement,
                    isRegex = true,
                    isEnabled = true,
                )
            }
            RuleWizardCategory.UNITS -> {
                val pat = if (trimmed.isNotBlank()) """(\d+)\s*$trimmed\b""" else """(\d+)\s*đơn_vị\b"""
                val rep = if (inputReplacement.isNotBlank()) "$1 $inputReplacement" else "$1 đơn vị"
                TtsWordReplace(
                    ruleName = if (trimmed.isNotBlank()) "$trimmed -> $inputReplacement" else "Đọc đơn vị đo lường",
                    group = category.defaultGroup,
                    pattern = pat,
                    replacement = rep,
                    isRegex = true,
                    isEnabled = true,
                )
            }
            RuleWizardCategory.TRASH_FILTER -> {
                TtsWordReplace(
                    ruleName = if (trimmed.isNotBlank()) "Lọc bỏ $trimmed" else "Lọc bỏ cụm từ rác",
                    group = category.defaultGroup,
                    pattern = trimmed,
                    replacement = "",
                    isRegex = false,
                    isEnabled = true,
                )
            }
            RuleWizardCategory.CUSTOM -> {
                TtsWordReplace(
                    ruleName = "",
                    group = "Tùy chỉnh",
                    pattern = trimmed,
                    replacement = inputReplacement,
                    isRegex = false,
                    isEnabled = true,
                )
            }
        }
    }
}
