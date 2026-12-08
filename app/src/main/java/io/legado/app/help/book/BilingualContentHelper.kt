package io.legado.app.help.book

import java.util.Locale

/**
 * Universal Bilingual Content Helper.
 * Supports multi-language pair interlinear and ruby-style presentation:
 * - Ruby Flow (Ruby Cụm / Dàn đều)
 * - Ruby Line (Ruby Từng Dòng)
 * - Parallel Column (Đối Chiếu 2 Khối Song Song)
 * - Block Card (Đối Chiếu Khối Đoạn / Card)
 * - Target Only (Thuần Bản Dịch)
 *
 * Fully compliant with Android ART/ICU runtime: Zero Look-Behind linear tokenizer.
 */
object BilingualContentHelper {

    enum class BilingualStyle(val id: String) {
        RUBY_FLOW("RUBY_FLOW"),
        RUBY_LINE("RUBY_LINE"),
        PARALLEL_COLUMN("PARALLEL_COLUMN"),
        BLOCK_CARD("BLOCK_CARD"),
        TARGET_ONLY("TARGET_ONLY");

        companion object {
            fun fromId(id: String?): BilingualStyle {
                return entries.firstOrNull { it.id.equalsIgnoreCase(id) } ?: RUBY_FLOW
            }
        }
    }

    enum class BlockType {
        HEADING,
        DIALOGUE,
        SCENE_BREAK,
        PARAGRAPH
    }

    data class BilingualSegment(
        val src: String,
        val tgt: String,
        val type: BlockType = BlockType.PARAGRAPH,
    )

    private val ENGLISH_ABBREVIATIONS = setOf(
        "mr", "mrs", "ms", "dr", "prof", "sr", "jr", "st",
        "vs", "etc", "eg", "ie", "no", "vol", "us", "u.s", "ok"
    )

    /**
     * Splits text into sentences using safe linear scanning (No look-behind regex).
     */
    fun splitSentences(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val list = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        val len = text.length
        while (i < len) {
            val c = text[i]
            current.append(c)
            val isSentenceEnd = when (c) {
                '。', '！', '？', '；', '!', '?', ';' -> true
                '.' -> isPeriodSentenceTerminator(text, i, current)
                '\n' -> true
                else -> false
            }
            if (isSentenceEnd) {
                // Consume trailing quotes and brackets
                while (i + 1 < len && isClosingQuoteOrBracket(text[i + 1])) {
                    i++
                    current.append(text[i])
                }
                while (i + 1 < len && text[i + 1].isWhitespace() && text[i + 1] != '\n') {
                    i++
                }
                val s = current.toString().trim()
                if (s.isNotEmpty()) {
                    list.add(s)
                }
                current.clear()
            }
            i++
        }
        val remainder = current.toString().trim()
        if (remainder.isNotEmpty()) {
            list.add(remainder)
        }
        return list
    }

    /**
     * Splits text into smaller clauses/phrases (at commas, semicolons, colons, dashes).
     */
    fun splitClauses(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val list = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        val len = text.length
        while (i < len) {
            val c = text[i]
            current.append(c)
            val isClauseEnd = when (c) {
                '。', '！', '？', '；', '，', '、', '：', '!', '?', ';', ':' -> true
                '，' -> true
                ',' -> isCommaClauseTerminator(text, i)
                '.' -> isPeriodSentenceTerminator(text, i, current)
                '—', '–' -> {
                    // Split at em-dash or en-dash when surrounded by space or clause
                    (i > 0 && text[i - 1].isWhitespace()) || (i + 1 < len && text[i + 1].isWhitespace())
                }
                '・', '〜' -> true // Japanese clause separators
                '،', '؛', '؟' -> true // Arabic / Persian
                '\n' -> true
                else -> false
            }
            if (isClauseEnd) {
                while (i + 1 < len && isClosingQuoteOrBracket(text[i + 1])) {
                    i++
                    current.append(text[i])
                }
                while (i + 1 < len && text[i + 1].isWhitespace() && text[i + 1] != '\n') {
                    i++
                }
                val s = current.toString().trim()
                if (s.isNotEmpty()) {
                    list.add(s)
                }
                current.clear()
            }
            i++
        }
        val remainder = current.toString().trim()
        if (remainder.isNotEmpty()) {
            list.add(remainder)
        }
        return list
    }

    private fun isClosingQuoteOrBracket(c: Char): Boolean {
        return c == '”' || c == '"' || c == '’' || c == '\'' ||
                c == '』' || c == '」' || c == '»' || c == '›' ||
                c == ')' || c == '）' || c == ']' || c == '］'
    }

    private fun isCommaClauseTerminator(text: String, index: Int): Boolean {
        val len = text.length
        val prevIsDigit = (index > 0) && text[index - 1].isDigit()
        val nextIsDigit = (index + 1 < len) && text[index + 1].isDigit()
        // Do not split 1,000 or $5,000
        return !(prevIsDigit && nextIsDigit)
    }

    private fun isPeriodSentenceTerminator(text: String, index: Int, current: StringBuilder): Boolean {
        val len = text.length
        val prevIsDigit = (index > 0) && text[index - 1].isDigit()
        val nextIsDigit = (index + 1 < len) && text[index + 1].isDigit()
        if (prevIsDigit && nextIsDigit) return false // 3.14

        // Check English abbreviations: e.g. "Mr.", "Dr.", "etc."
        val strSoFar = current.toString()
        val lastWord = strSoFar.substringBeforeLast('.').trim().split(Regex("[^a-zA-Z]+")).lastOrNull()?.lowercase(Locale.ROOT)
        if (lastWord != null && ENGLISH_ABBREVIATIONS.contains(lastWord)) {
            return false
        }

        val nextIsSpaceOrEnd = (index + 1 >= len) || text[index + 1].isWhitespace() || isClosingQuoteOrBracket(text[index + 1])
        return nextIsSpaceOrEnd
    }

    fun isSceneBreak(text: String): Boolean {
        val t = text.trim()
        if (t.length > 20) return false
        return t == "……" || t == "… …" || t == "❖ ❖ ❖" || t == "❖" ||
                t.matches(Regex("""^[\*\-\~_—\s]{3,}$""")) ||
                t.matches(Regex("""^[・\s]{3,}$"""))
    }

    fun isHeading(text: String): Boolean {
        val t = text.trim()
        if (t.length > 60) return false
        val lower = t.lowercase(Locale.ROOT)
        return lower.startsWith("chapter") ||
                lower.startsWith("chương") ||
                lower.startsWith("hồi") ||
                lower.startsWith("tiết") ||
                t.matches(Regex("""^第[0-9零一二两三四五六七八九十百千万]+[章回节卷].*"""))
    }

    fun isDialogue(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return false
        val first = t.first()
        return first == '「' || first == '『' || first == '“' || first == '"' ||
                first == '‘' || first == '\'' || first == '«' || first == '—' ||
                first == '-' || t.contains("：") || t.contains(":")
    }

    fun detectSourceLanguage(text: String): String {
        var hanCount = 0
        var kanaCount = 0
        var hangulCount = 0
        var cyrillicCount = 0
        var vietnameseAccentCount = 0
        var latinCount = 0

        for (c in text) {
            when {
                c in '\u4e00'..'\u9fa5' -> hanCount++
                c in '\u3040'..'\u30ff' -> kanaCount++
                c in '\uac00'..'\ud7af' -> hangulCount++
                c in '\u0400'..'\u04ff' -> cyrillicCount++
                "àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđĐ".contains(c) -> vietnameseAccentCount++
                c in 'a'..'z' || c in 'A'..'Z' -> latinCount++
            }
        }

        return when {
            kanaCount > 5 -> "ja"
            hanCount > 10 -> "zh"
            hangulCount > 5 -> "ko"
            cyrillicCount > 10 -> "ru"
            vietnameseAccentCount > 5 -> "vi"
            latinCount > 10 -> "en"
            else -> "auto"
        }
    }

    /**
     * Hierarchical alignment: Clause -> Sentence -> Paragraph block.
     */
    fun alignParagraph(origPara: String, transPara: String, blockType: BlockType): List<BilingualSegment> {
        val cleanOrig = origPara.trim()
        val cleanTrans = transPara.trim()
        if (cleanOrig.isEmpty() && cleanTrans.isEmpty()) return emptyList()
        if (cleanOrig.isEmpty()) return listOf(BilingualSegment("", cleanTrans, blockType))
        if (cleanTrans.isEmpty()) return listOf(BilingualSegment(cleanOrig, "", blockType))

        // Level 1: Clause alignment
        val origClauses = splitClauses(cleanOrig)
        val transClauses = splitClauses(cleanTrans)
        if (origClauses.size == transClauses.size && origClauses.isNotEmpty()) {
            return origClauses.indices.map { idx ->
                BilingualSegment(origClauses[idx], transClauses[idx], blockType)
            }
        }

        // Level 2: Sentence alignment
        val origSentences = splitSentences(cleanOrig)
        val transSentences = splitSentences(cleanTrans)
        if (origSentences.size == transSentences.size && origSentences.isNotEmpty()) {
            return origSentences.indices.map { idx ->
                BilingualSegment(origSentences[idx], transSentences[idx], blockType)
            }
        }

        // Level 3: Paragraph alignment
        return listOf(BilingualSegment(cleanOrig, cleanTrans, blockType))
    }

    /**
     * Builds bilingual HTML representation for any language pair using the specified presentation style.
     */
    fun buildBilingualHtml(
        originalContent: String,
        translatedContent: String,
        style: BilingualStyle = BilingualStyle.RUBY_FLOW,
        originalColorHex: String = "#78909c",
        sourceLang: String? = null,
        targetLang: String? = null,
    ): String {
        val cleanOrig = cleanPlainText(originalContent)
        val cleanTrans = cleanPlainText(translatedContent)
        if (cleanOrig.isBlank()) return translatedContent
        if (cleanTrans.isBlank()) return originalContent

        val origParas = cleanOrig.split(Regex("\\r?\\n+")).map { it.trim() }.filter { it.isNotBlank() }
        val transParas = cleanTrans.split(Regex("\\r?\\n+")).map { it.trim() }.filter { it.isNotBlank() }

        val sb = StringBuilder("<usehtml>")
        val maxParas = maxOf(origParas.size, transParas.size)

        for (pIdx in 0 until maxParas) {
            val origPara = origParas.getOrNull(pIdx)?.trim().orEmpty()
            val transPara = transParas.getOrNull(pIdx)?.trim().orEmpty()

            if (origPara.isBlank() && transPara.isNotBlank()) {
                sb.append("<p>").append(escapeHtml(transPara)).append("</p>")
                continue
            }
            if (transPara.isBlank() && origPara.isNotBlank()) {
                sb.append("<p><font color=\"").append(originalColorHex).append("\"><small>")
                    .append(escapeHtml(origPara)).append("</small></font></p>")
                continue
            }

            // Determine block type
            val blockType = when {
                isSceneBreak(origPara) || isSceneBreak(transPara) -> BlockType.SCENE_BREAK
                isHeading(origPara) || isHeading(transPara) -> BlockType.HEADING
                isDialogue(origPara) || isDialogue(transPara) -> BlockType.DIALOGUE
                else -> BlockType.PARAGRAPH
            }

            if (blockType == BlockType.SCENE_BREAK) {
                sb.append("<p align=\"center\"><font color=\"#00acc1\"><b>❖ ❖ ❖</b></font></p>")
                continue
            }

            when (style) {
                BilingualStyle.TARGET_ONLY -> {
                    if (blockType == BlockType.HEADING) {
                        sb.append("<h3 align=\"center\"><b>").append(escapeHtml(transPara)).append("</b></h3>")
                    } else {
                        sb.append("<p>").append(escapeHtml(transPara)).append("</p>")
                    }
                }

                BilingualStyle.BLOCK_CARD -> {
                    val labelSrc = if (!sourceLang.isNullOrBlank()) "【$sourceLang】" else "【Nguyên tác】"
                    val labelTgt = if (!targetLang.isNullOrBlank()) "【$targetLang】" else "【Bản dịch】"
                    sb.append("<p style=\"margin-bottom: 12px;\">")
                    sb.append("<font color=\"").append(originalColorHex).append("\"><small>")
                        .append(labelSrc).append(" ").append(escapeHtml(origPara))
                        .append("</small></font><br/><br/>")
                    sb.append(labelTgt).append(" ").append(escapeHtml(transPara))
                    sb.append("</p>")
                }

                BilingualStyle.PARALLEL_COLUMN -> {
                    val labelSrc = if (!sourceLang.isNullOrBlank()) "【$sourceLang】" else "【Nguyên tác】"
                    val labelTgt = if (!targetLang.isNullOrBlank()) "【$targetLang】" else "【Bản dịch】"
                    sb.append("<p style=\"margin-bottom: 10px;\">")
                    sb.append("<font color=\"").append(originalColorHex).append("\"><i>")
                        .append(labelSrc).append(" ").append(escapeHtml(origPara))
                        .append("</i></font><br/>")
                    sb.append(labelTgt).append(" ").append(escapeHtml(transPara))
                    sb.append("</p>")
                }

                BilingualStyle.RUBY_LINE -> {
                    val segments = alignParagraph(origPara, transPara, blockType)
                    if (blockType == BlockType.HEADING) {
                        sb.append("<h3 align=\"center\"><font color=\"").append(originalColorHex).append("\"><small>")
                            .append(escapeHtml(origPara)).append("</small></font><br/><b>")
                            .append(escapeHtml(transPara)).append("</b></h3>")
                    } else {
                        for (seg in segments) {
                            sb.append("<p style=\"margin-bottom: 8px;\">")
                            sb.append("<font color=\"").append(originalColorHex).append("\"><small>")
                                .append(escapeHtml(seg.src))
                                .append("</small></font><br/>")
                                .append("<b>").append(escapeHtml(seg.tgt)).append("</b>")
                            sb.append("</p>")
                        }
                    }
                }

                BilingualStyle.RUBY_FLOW -> {
                    val segments = alignParagraph(origPara, transPara, blockType)
                    if (blockType == BlockType.HEADING) {
                        sb.append("<h3 align=\"center\"><font color=\"").append(originalColorHex).append("\"><small>")
                            .append(escapeHtml(origPara)).append("</small></font><br/><b>")
                            .append(escapeHtml(transPara)).append("</b></h3>")
                    } else {
                        sb.append("<p style=\"margin-bottom: 12px;\">")
                        for (sIdx in segments.indices) {
                            val seg = segments[sIdx]
                            sb.append("<font color=\"").append(originalColorHex).append("\"><small>")
                                .append(escapeHtml(seg.src))
                                .append("</small></font><br/>")
                                .append(escapeHtml(seg.tgt))
                            if (sIdx < segments.size - 1) {
                                sb.append("<br/><br/>")
                            }
                        }
                        sb.append("</p>")
                    }
                }
            }
        }

        sb.append("</usehtml>")
        return sb.toString()
    }

    /**
     * Backward-compatible overload for existing calls.
     */
    fun buildInterlinearBilingualHtml(
        originalContent: String,
        translatedContent: String,
        originalColorHex: String = "#78909c",
    ): String {
        return buildBilingualHtml(
            originalContent = originalContent,
            translatedContent = translatedContent,
            style = BilingualStyle.RUBY_FLOW,
            originalColorHex = originalColorHex,
        )
    }

    private fun String.equalsIgnoreCase(other: String?): Boolean {
        return this.equals(other, ignoreCase = true)
    }

    private fun cleanPlainText(text: String): String {
        var t = text.trim()
        if (t.startsWith("<usehtml>") && t.endsWith("</usehtml>")) {
            t = t.substring(9, t.length - 10)
        }
        return t.replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
    }

    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
