package io.legado.app.data.repository

internal object QuickTranslationGrammarPolish {
    private val CUA_EXCESSIVE_REGEX = Regex(
        """(?iu)(?<![\p{L}\p{N}])của\s+(muốn|say rượu|phát hành|sống sót|bất hạnh|bất công|ngột ngạt|đáng ngờ|sụp đổ|phí sức|nổi bật|táo bạo|yêu thích|hi vọng|kỳ vọng)(?![\p{L}\p{N}])"""
    )
    private val INVERTED_CONVERT_PATTERNS = listOf(
        Regex("""(?iu)(?<![\p{L}\p{N}])ngồi dậy của phí sức(?![\p{L}\p{N}])""") to "phí sức ngồi dậy",
        Regex("""(?iu)(?<![\p{L}\p{N}])đã cừu nhân của say rượu(?![\p{L}\p{N}])""") to "cừu nhân đã say rượu",
        Regex("""(?iu)(?<![\p{L}\p{N}])vì ngươi mở(?![\p{L}\p{N}])""") to "mở ra cho ngươi",
        Regex("""(?iu)(?<![\p{L}\p{N}])vì bạn mở(?![\p{L}\p{N}])""") to "mở ra cho ngươi",
        Regex("""(?iu)(?<![\p{L}\p{N}])vận chuyển ống giảm thanh giới(?![\p{L}\p{N}])""") to "gắn ống giảm thanh",
        Regex("""(?iu)(?<![\p{L}\p{N}])vận chuyển cách âm dụng cụ(?![\p{L}\p{N}])""") to "gắn thiết bị giảm thanh",
        Regex("""(?iu)(?<![\p{L}\p{N}])thương cầm bảo vệ\s*ngực\s*an(?![\p{L}\p{N}])""") to "ngực bảo an cầm súng",
        Regex("""(?iu)(?<![\p{L}\p{N}])thương cầm bảo vệ an(?![\p{L}\p{N}])""") to "bảo an cầm súng",
        Regex("""(?iu)(?<![\p{L}\p{N}])bị thương đánh(?![\p{L}\p{N}])""") to "bị trúng đạn",
        Regex("""(?iu)(?<![\p{L}\p{N}])chiếc thương(?![\p{L}\p{N}])""") to "khẩu súng",
        Regex("""(?iu)(?<![\p{L}\p{N}])đó kinh nghiệm của bất hạnh(?![\p{L}\p{N}])""") to "kinh nghiệm bất hạnh đó",
        Regex("""(?iu)(?<![\p{L}\p{N}])tuổi của bây giờ(?![\p{L}\p{N}])""") to "tuổi bây giờ",
        Regex("""(?iu)(?<![\p{L}\p{N}])bắt đầu của sống về đêm(?![\p{L}\p{N}])""") to "bắt đầu cuộc sống về đêm",
        Regex("""(?iu)(?<![\p{L}\p{N}])người trung niên của men say(?![\p{L}\p{N}])""") to "người trung niên say rượu",
        Regex("""(?iu)(?<![\p{L}\p{N}])bảo đảm an ninh công cộng(?![\p{L}\p{N}])""") to "nhân viên bảo an",
        Regex("""(?iu)(?<![\p{L}\p{N}])thân phận của (?:ngươi|bạn) (liệp sát giả|kẻ săn đuổi)(?![\p{L}\p{N}])""") to "thân phận $1 của ngươi",
        Regex("""(?iu)(?<![\p{L}\p{N}])thân phận (?:ngươi|bạn) (liệp sát giả|kẻ săn đuổi)(?![\p{L}\p{N}])""") to "thân phận $1 của ngươi",
        Regex("""(?iu)(?<![\p{L}\p{N}])(đao|trường đao|thương|súng|đoản đao|vũ khí|vật|đồ vật) của trong tay(?![\p{L}\p{N}])""") to "$1 trong tay",
        Regex("""(?iu)(?<![\p{L}\p{N}])của trong tay(?![\p{L}\p{N}])""") to "trong tay",
        Regex("""(?iu)(?<![\p{L}\p{N}])trong mắt của(?![\p{L}\p{N}])""") to "trong mắt",
        Regex("""(?iu)(?<![\p{L}\p{N}])(cấp bậc|thời gian|Ouka|Hank|Mia|thủ đô|tình huống|trạng thái) của bây giờ(?![\p{L}\p{N}])""") to "$1 hiện tại",
        Regex("""(?iu)(?<![\p{L}\p{N}])của bây giờ(?![\p{L}\p{N}])""") to "hiện tại",
        Regex("""(?iu)(?<![\p{L}\p{N}])niệm của chỉ(?![\p{L}\p{N}])""") to "kỷ vật duy nhất",
        Regex("""(?iu)(?<![\p{L}\p{N}])dũng tâm của dám(?![\p{L}\p{N}])""") to "trái tim dũng cảm",
        Regex("""(?iu)(?<![\p{L}\p{N}])đã đồ đạc của tới tay(?![\p{L}\p{N}])""") to "đồ vật đã tới tay",
        Regex("""(?iu)(?<![\p{L}\p{N}])thứ (?:1|nhất) (?:giờ giữa|thì gian)(?![\p{L}\p{N}])""") to "ngay lập tức",
        Regex("""(?iu)(?<![\p{L}\p{N}])này 1 giờ(?![\p{L}\p{N}])""") to "điểm này",
        Regex("""(?iu)(?<![\p{L}\p{N}])Rót:(?![\p{L}\p{N}])""") to "Ghi chú:",
        Regex("""(?iu)(?<![\p{L}\p{N}])Chỉ ra:(?![\p{L}\p{N}])""") to "Nhắc nhở:",
        Regex("""(?iu)(?<![\p{L}\p{N}])pháp lực giá trị(?![\p{L}\p{N}])""") to "điểm pháp lực",
        Regex("""(?iu)(?<![\p{L}\p{N}])ở ở(?![\p{L}\p{N}])""") to "ở",
        Regex("""(?iu)(?<![\p{L}\p{N}])nguy nguy hiểm(?![\p{L}\p{N}])""") to "nguy hiểm",
        Regex("""(?iu)(?<![\p{L}\p{N}])lý do mà N P làm như vậy(?![\p{L}\p{N}])""") to "sở dĩ làm như vậy",
        Regex("""(?iu)(?<![\p{L}\p{N}])nhỏ bé như hạt bụi(?![\p{L}\p{N}])""") to "hơi lớn",
    )

    fun polish(text: String): String {
        if (text.isBlank()) return text
        var output = text
        for ((pattern, replacement) in INVERTED_CONVERT_PATTERNS) {
            output = pattern.replace(output, replacement)
        }
        output = CUA_EXCESSIVE_REGEX.replace(output) { match ->
            match.groupValues[1]
        }
        return output
    }
}

internal object QuickTranslationTextPostProcessor {

    private const val PROTECTED_TOKEN_START = '\uE600'
    private const val PROTECTED_TOKEN_END = '\uE601'
    private val sentenceTerminators = setOf('.', '!', '?', '…', '。', '！', '？', '\n', '\r')
    private val inlineTerminators = setOf(
        ',', '.', ';', ':', '!', '?', '|', '+', '…',
        '，', '。', '；', '：', '！', '？', '·', '•', '、', '~', '～',
    )
    private val closingPunctuation = setOf(
        '”', '’', '」', '』', ')', '）', ']', '】', '}', '>', '»', '》', '〉', '›',
    )
    private val openingPunctuation = setOf(
        '“', '‘', '「', '『', '(', '（', '[', '【', '{', '<', '«', '《', '〈', '‹',
    )
    private val dialogueDashes = setOf('-', '—', '–')

    internal fun needsWordSeparator(
        previous: Char?,
        next: Char,
        charBeforePrevious: Char? = null,
    ): Boolean {
        if (previous == null || previous == '\n' || previous == '\r' || previous.isWhitespace()) {
            return false
        }
        if (next == '\n' || next == '\r' || next.isWhitespace()) {
            return false
        }

        val prevIsWord = previous.isLetterOrDigit() || previous.code in 0x3400..0x9FFF
        val nextIsWord = next.isLetterOrDigit() || next.code in 0x3400..0x9FFF

        // 1. Word to Word
        if (prevIsWord && nextIsWord) return true

        // 2. Terminator to Word
        if ((previous in inlineTerminators || previous in sentenceTerminators) && nextIsWord) return true

        // 3. Closing punctuation to Word
        if (previous in closingPunctuation && nextIsWord) return true

        // 4. Word to Opening punctuation
        if (prevIsWord && next in openingPunctuation) return true

        // 5. Terminator/Closing to Opening punctuation
        if ((previous in inlineTerminators || previous in sentenceTerminators || previous in closingPunctuation) &&
            next in openingPunctuation
        ) return true

        // 6. Dialogue dash to Word
        if (previous in dialogueDashes && nextIsWord) return true

        // 7. Word to Dialogue dash
        if (prevIsWord && next in dialogueDashes) return true

        // 8. Straight quote handling (ASCII '"' or '\'')
        if (previous == '"' || previous == '\'') {
            if (nextIsWord && charBeforePrevious != null &&
                (charBeforePrevious.isLetterOrDigit() || charBeforePrevious in inlineTerminators ||
                    charBeforePrevious in sentenceTerminators || charBeforePrevious in closingPunctuation)
            ) {
                return true
            }
        }
        if (next == '"' || next == '\'') {
            if (prevIsWord || previous in inlineTerminators || previous in sentenceTerminators || previous in closingPunctuation) {
                return true
            }
        }

        return false
    }

    private val ROGUE_BOOLEAN_REGEX = Regex("(?<=\\s|^)(?:true|false)(?=\\s|$|[.,!?;:\"'”’])", RegexOption.IGNORE_CASE)
    private val MULTI_SPACE_REGEX = Regex(" {2,}")
    private val COMMA_DIGIT_REGEX = Regex("(?<=\\d)[ \\t]*([,])[ \\t]*(?=\\d)")
    private val SPACE_DIGIT_REGEX = Regex("(?<=\\d)[ \\t]+(?=\\d)")
    private val HEADING_KEYWORDS = arrayOf(
        "Chương", "chương", "Quyển", "quyển", "Tiết", "tiết", "Phần", "phần",
        "Thiên", "thiên", "Tập", "tập", "Hồi", "hồi", "Màn", "màn", "Mùa", "mùa",
        "Chính văn", "chính văn", "Ngoại truyện", "ngoại truyện"
    )

    internal fun cleanRogueBooleanLiterals(text: String): String {
        if (text.isEmpty() || (!text.contains("true", ignoreCase = true) && !text.contains("false", ignoreCase = true))) {
            return text
        }
        return text.replace(ROGUE_BOOLEAN_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    internal fun normalizeNumericSpacing(value: String): String {
        return cleanRogueBooleanLiterals(
            collapseDecimalPointSpacing(
                dedupeRepeatedHeadings(value)
                    .replace(COMMA_DIGIT_REGEX, "$1")
            )
                .replace(SPACE_DIGIT_REGEX, "")
        )
    }

    internal fun cleanHeadingArtifacts(value: String): String = dedupeRepeatedHeadings(value)

    private fun collapseDecimalPointSpacing(value: String): String {
        val output = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '.' && index > 0 && value[index - 1].isDigit()) {
                var next = index + 1
                while (next < value.length && (value[next] == ' ' || value[next] == '\t')) {
                    next += 1
                }
                if (next > index + 1 && next < value.length && value[next].isDigit() &&
                    canCollapseDecimalPoint(output)
                ) {
                    output.append('.')
                    index = next
                    continue
                }
            }
            output.append(char)
            index += 1
        }
        return output.toString()
    }

    private fun canCollapseDecimalPoint(output: StringBuilder): Boolean {
        var cursor = output.length - 1
        while (cursor >= 0 && output[cursor].isDigit()) {
            cursor -= 1
        }
        return cursor < 0 || output[cursor] != '.'
    }

    private fun dedupeRepeatedHeadings(value: String): String {
        var hasHeadingKeyword = false
        for (kw in HEADING_KEYWORDS) {
            if (value.contains(kw)) {
                hasHeadingKeyword = true
                break
            }
        }
        if (!hasHeadingKeyword) return value

        var output = value
        repeatedHeadingLabelPatterns.forEach { pattern ->
            output = pattern.replace(output) { match ->
                match.groupValues[1] + match.groupValues[2] + " " + match.groupValues[3]
            }
        }
        output = repeatedSpecialHeadingPattern.replace(output) { match ->
            match.groupValues[1] + match.groupValues[2]
        }
        return output
    }

    /**
     * Capitalizes sentence and paragraph starts without trimming or normalizing any whitespace.
     * Protected markup tokens are copied byte-for-byte and do not consume the pending capital.
     */
    fun capitalizeSentenceStarts(value: String): String {
        if (value.isEmpty()) return value
        return buildString(value.length) {
            var offset = 0
            var capitalizeNext = true
            while (offset < value.length) {
                if (value[offset] == PROTECTED_TOKEN_START) {
                    val end = value.indexOf(PROTECTED_TOKEN_END, offset + 1)
                    if (end >= 0) {
                        append(value, offset, end + 1)
                        offset = end + 1
                        continue
                    }
                }

                val codePoint = value.codePointAt(offset)
                val source = String(Character.toChars(codePoint))
                if (capitalizeNext && Character.isLetter(codePoint)) {
                    append(source.replaceFirstChar { it.titlecaseChar() })
                    capitalizeNext = false
                } else {
                    append(source)
                    if (Character.isLetterOrDigit(codePoint)) {
                        capitalizeNext = false
                    }
                }
                if (source.length == 1 && source[0] in sentenceTerminators) {
                    capitalizeNext = true
                }
                offset += Character.charCount(codePoint)
            }
        }
    }

    private val repeatedHeadingLabelPatterns = listOf(
        Regex(
            "(^|\\s)(Chương|Quyển|Tiết|Phần|Thiên|Tập|Hồi|Màn|Mùa)\\s+" +
                "\\2\\s+([0-9]+)(?=\\s|$|[.,:;!?])",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            "(^|\\s)(Chương|Quyển|Tiết|Phần|Thiên|Tập|Hồi|Màn|Mùa)\\s+" +
                "([0-9]+)\\s+\\2\\s+\\3(?=\\s|$|[.,:;!?])",
            RegexOption.IGNORE_CASE,
        ),
    )
    private val repeatedSpecialHeadingPattern = Regex(
        "(^|\\s)(Chương mở đầu|Chương cuối|Chính văn|Ngoại truyện|" +
            "Quyển thượng|Quyển trung|Quyển hạ)\\s+\\2(?=\\s|$|[.,:;!?])",
        RegexOption.IGNORE_CASE,
    )
}
