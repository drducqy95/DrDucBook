package io.legado.app.model.localBook

import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.regex.Pattern

class TxtTocRuleVietnameseTest {

    private val vietnameseChapterRegex = Pattern.compile(
        "^[ \\t　]{0,4}(?:[Cc]hương|[Hh]ồi|[Qq]uyển|[Pp]hần|[Tt]iết|[Tt]ập|[Mm]ục)\\s{0,4}(?:[\\d〇零一二两三四五六七八九十百千万壹贰叁肆伍陆柒捌玖拾佰仟IVXLCDMivxlcdm]+|[Mm]ột|[Hh]ai|[Bb]a|[Bb]ốn|[Tt]ư|[Nn]ăm|[Ss]áu|[Bb]ảy|[Tt]ám|[Cc]hín|[Mm]ười)(?:[.:\\-— ]{1,3}.{0,50})?$",
        Pattern.MULTILINE
    )

    private val vietnameseSpecialSectionRegex = Pattern.compile(
        "^[ \\t　]{0,4}(?:[Mm]ở đầu|[Ll]ời mở đầu|[Ll]ời nói đầu|[Ll]ời tựa|[Dd]ẫn nhập|[Tt]iết tử|[Vv]ĩ thanh|[Hh]ậu ký|[Kk]ết thúc|[Nn]goại truyện|[Pp]hiên ngoại|[Đđ]ặc biệt)(?:[.:\\-— ]{1,3}.{0,50})?$",
        Pattern.MULTILINE
    )

    @Test
    fun matchesStandardVietnameseChapters() {
        val testCases = listOf(
            "Chương 1: Khởi đầu mới",
            "Chương 102 - Biến cố tại kinh đô",
            "Chương một: Cuộc gặp gỡ",
            "Chương IV: Ma pháp quyết đấu",
            "Hồi 12 - Đại chiến Xích Bích",
            "Quyển 3: Tân Thế Giới",
            "Phần 1: Lịch sử hình thành",
            "Tiết 5. Phép thuật cơ bản",
            "Tập 2: Thức tỉnh",
            "Mục 1 - Khảo sát ban đầu",
            "  Chương 999: Đỉnh phong",
        )

        for (tc in testCases) {
            assertTrue("Should match: $tc", vietnameseChapterRegex.matcher(tc).matches())
        }
    }

    @Test
    fun matchesVietnameseSpecialSections() {
        val testCases = listOf(
            "Lời mở đầu",
            "Mở đầu: Ngày tận thế",
            "Lời nói đầu",
            "Lời tựa",
            "Dẫn nhập",
            "Tiết tử",
            "Vĩ thanh: Trở về quê hương",
            "Hậu ký",
            "Kết thúc",
            "Ngoại truyện: Ký ức tuổi thơ",
            "Phiên ngoại 1 - Đám cưới",
            "Đặc biệt: Phỏng vấn tác giả",
        )

        for (tc in testCases) {
            assertTrue("Should match special section: $tc", vietnameseSpecialSectionRegex.matcher(tc).matches())
        }
    }
}
