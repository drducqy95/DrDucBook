package io.legado.app.domain.model

/**
 * Chinese chapter heading parser and normalizer for DrDucBook.
 * Converts Chinese numerals and unit markers (e.g. "第一百二十四章", "第124章", "卷二", "第壹佰貳拾章")
 * into clean Vietnamese format ("Chương 124", "Quyển 2", "Chương 120").
 */
object ChineseChapterHeadingParser {

    /**
     * Regex matching Chinese chapter headings with unit either after or before the numeral.
     * Captures:
     * - Group 1: Number when unit is after (e.g. "一百二十四" from "第一百二十四章" or "124" from "第124章")
     * - Group 2: Unit when unit is after (e.g. "章", "卷", "回", "节")
     * - Group 3: Unit when unit is before (e.g. "卷" from "卷二")
     * - Group 4: Number when unit is before (e.g. "二" from "卷二")
     * - Group 5: Separator punctuation/spaces
     * - Group 6: Remaining title body
     */
    val CHAPTER_HEADING_REGEX = Regex(
        """^(?:第?[\s\u3000]*([零〇一二两兩三四五六七八九十百千壹貳貮贰參叄参叁肆伍陸陆柒捌玖拾佰仟萬万億亿廿念卅卌圩圓圆進进枯樺桦皕]+|\d+)[\s\u3000]*([章卷集节節幕回折部篇])?|([章卷集节節幕回折部篇])[\s\u3000]*第?[\s\u3000]*([零〇一二两兩三四五六七八九十百千壹貳貮贰參叄参叁肆伍陸陆柒捌玖拾佰仟萬万億亿廿念卅卌圩圓圆進进枯樺桦皕]+|\d+))([,.:，。：．、\s\u3000]*)(.*)$"""
    )

    private val DIGIT_MAP = mapOf(
        '零' to 0L, '〇' to 0L, '圓' to 0L, '圆' to 0L,
        '一' to 1L, '壹' to 1L,
        '二' to 2L, '两' to 2L, '兩' to 2L, '贰' to 2L, '貳' to 2L, '貮' to 2L,
        '三' to 3L, '叁' to 3L, '叄' to 3L, '参' to 3L, '參' to 3L,
        '四' to 4L, '肆' to 4L,
        '五' to 5L, '伍' to 5L,
        '六' to 6L, '陆' to 6L, '陸' to 6L,
        '七' to 7L, '柒' to 7L,
        '八' to 8L, '捌' to 8L,
        '九' to 9L, '玖' to 9L,
    )

    private val SPECIAL_MAP = mapOf(
        '廿' to 20L, '念' to 20L,
        '卅' to 30L,
        '卌' to 40L,
        '皕' to 200L,
    )

    private val UNIT_MAP = mapOf(
        '十' to 10L, '拾' to 10L,
        '百' to 100L, '佰' to 100L,
        '千' to 1000L, '仟' to 1000L,
        '万' to 10000L, '萬' to 10000L,
        '亿' to 100000000L, '億' to 100000000L,
    )

    /**
     * Converts a Chinese numeral string or Arabic string into a Long integer.
     * Supports both standard/financial numerals, positional notation (e.g. "一二四" -> 124),
     * and special archaic numerals (e.g. "廿" -> 20, "卅" -> 30, "皕" -> 200).
     */
    fun parseChineseNumeral(numStr: String): Long? {
        val s = numStr.trim()
        if (s.isEmpty()) return null
        s.toLongOrNull()?.let { return it }

        // Positional digits only, e.g. "一二四" (124), "〇一二" (12)
        val hasMultipliers = s.any { it in UNIT_MAP || it in SPECIAL_MAP }
        if (!hasMultipliers && s.all { it in DIGIT_MAP }) {
            var value = 0L
            for (ch in s) {
                value = value * 10 + (DIGIT_MAP[ch] ?: 0L)
            }
            return value
        }

        var total = 0L
        var section = 0L
        var current = 0L

        for (ch in s) {
            when {
                ch in DIGIT_MAP -> {
                    current = DIGIT_MAP[ch] ?: 0L
                }
                ch in SPECIAL_MAP -> {
                    val v = SPECIAL_MAP[ch] ?: 0L
                    section += v
                    current = 0L
                }
                ch in UNIT_MAP -> {
                    val unit = UNIT_MAP[ch] ?: 1L
                    if (unit == 100000000L) { // 亿 / 億
                        section = (section + if (current == 0L && section == 0L) 1L else current) * unit
                        total += section
                        section = 0L
                        current = 0L
                    } else if (unit == 10000L) { // 万 / 萬
                        section = (section + if (current == 0L && section == 0L) 1L else current) * unit
                        total += section
                        section = 0L
                        current = 0L
                    } else { // 十 / 拾, 百 / 佰, 千 / 仟
                        if (current == 0L) {
                            current = 1L
                        }
                        section += current * unit
                        current = 0L
                    }
                }
            }
        }
        val result = total + section + current
        return if (result > 0L || s.contains('零') || s.contains('〇')) result else null
    }

    /**
     * Checks if a string is a valid Chinese chapter heading.
     * Must either start with "第" or have an explicit chapter unit (章, 卷, 集, 节, 幕, 回, 折, 部, 篇).
     * Must be a single line under 100 characters.
     */
    fun isChapterHeading(heading: String): Boolean {
        val trimmed = heading.trim()
        if (trimmed.isEmpty() || trimmed.length > 100 || trimmed.contains('\n')) return false
        val match = CHAPTER_HEADING_REGEX.find(trimmed) ?: return false
        val hasDi = trimmed.startsWith("第")
        val hasUnit = match.groupValues[2].isNotEmpty() || match.groupValues[3].isNotEmpty()
        return hasDi || hasUnit
    }

    /**
     * Parses a Chinese chapter title and formats it into Vietnamese.
     * E.g.:
     * - "第一百二十四章 天骄陨落" -> "Chương 124: Thiên kiêu vẫn lạc"
     * - "第124章" -> "Chương 124"
     * - "卷二 风起云涌" -> "Quyển 2: Gió nổi mây phun"
     */
    fun parseAndFormat(heading: String, translateBody: (String) -> String = { it }): String? {
        val trimmed = heading.trim()
        if (!isChapterHeading(trimmed)) return null
        val match = CHAPTER_HEADING_REGEX.find(trimmed) ?: return null
        val rawNum = if (match.groupValues[1].isNotEmpty()) match.groupValues[1] else match.groupValues[4]
        if (rawNum.isEmpty()) return null

        val unit = if (match.groupValues[2].isNotEmpty()) {
            match.groupValues[2]
        } else if (match.groupValues[3].isNotEmpty()) {
            match.groupValues[3]
        } else {
            "章"
        }
        val body = match.groupValues[6].trim()

        val arabic = parseChineseNumeral(rawNum)
        val unitVi = when (unit) {
            "卷" -> "Quyển"
            "集" -> "Tập"
            "节", "節" -> "Tiết"
            "幕" -> "Màn"
            "回" -> "Hồi"
            "部" -> "Bộ"
            "篇" -> "Thiên"
            "折" -> "Chiết"
            else -> "Chương"
        }
        val numStr = arabic?.toString() ?: rawNum
        val translatedBody = if (body.isNotBlank()) ": " + translateBody(body) else ""
        return "$unitVi $numStr$translatedBody"
    }
}
