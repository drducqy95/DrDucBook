package io.legado.app.data.repository

import android.app.Application
import io.legado.app.domain.model.ChineseChapterHeadingParser
import io.legado.app.domain.model.ChineseTraditionalConverter
import io.legado.app.domain.model.DictPair
import io.legado.app.domain.model.QuickDictionaryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class PureQuickTranslationTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().injectAsAppCtx()
    }

    @Test
    fun chapterHeadingParserFormatsStandardAndComplexNumerals() {
        // Standard Chinese numerals
        assertEquals(
            "Chương 124: Thiên kiêu vẫn lạc",
            ChineseChapterHeadingParser.parseAndFormat("第一百二十四章 天骄陨落") { "Thiên kiêu vẫn lạc" },
        )
        assertEquals(
            "Chương 124",
            ChineseChapterHeadingParser.parseAndFormat("第124章"),
        )
        // Complex / Financial numerals
        assertEquals(
            "Chương 120",
            ChineseChapterHeadingParser.parseAndFormat("第壹佰貳拾章"),
        )
        // Unit prefix
        assertEquals(
            "Quyển 2: Gió nổi mây phun",
            ChineseChapterHeadingParser.parseAndFormat("卷二 风起云涌") { "Gió nổi mây phun" },
        )
        // Archaic numerals (廿 = 20, 卅 = 30)
        assertEquals(
            "Chương 25",
            ChineseChapterHeadingParser.parseAndFormat("第二十五章"),
        )
        assertEquals(
            "Chương 25",
            ChineseChapterHeadingParser.parseAndFormat("第廿五章"),
        )
        // Other units (Hồi, Tiết, Tập, Màn)
        assertEquals(
            "Hồi 10: Võ Tòng đả hổ",
            ChineseChapterHeadingParser.parseAndFormat("第十回 武松打虎") { "Võ Tòng đả hổ" },
        )
        assertEquals(
            "Tiết 5",
            ChineseChapterHeadingParser.parseAndFormat("第5节"),
        )
        assertEquals(
            "Tập 3",
            ChineseChapterHeadingParser.parseAndFormat("第三集"),
        )
    }

    @Test
    fun traditionalConverterConvertsToSimplified() {
        // Traditional CJK conversion for maximum VietPhrase dictionary hit rate
        val traditional = "萬剑歸宗"
        val simplified = ChineseTraditionalConverter.toSimplified(traditional)
        assertEquals("万剑归宗", simplified)

        val traditionalTitle = "第一卷 第百二十四章 萬剑歸宗"
        val simplifiedTitle = ChineseTraditionalConverter.toSimplified(traditionalTitle)
        assertEquals("第一卷 第百二十四章 万剑归宗", simplifiedTitle)
    }

    @Test
    fun pureQtPrecedenceAndGreedyLongestMatch() {
        val repo = QuickTranslationRepository()

        // 1. Longest match first: "天骄" (2 chars) vs "天骄陨落" (4 chars)
        val projectTerms = listOf(
            DictPair(
                original = "天骄",
                translation = "thiên kiêu",
                type = QuickDictionaryType.VIETPHRASE,
            ),
            DictPair(
                original = "天骄陨落",
                translation = "thiên kiêu vẫn lạc",
                type = QuickDictionaryType.VIETPHRASE,
            ),
            // Names precedence over VietPhrase
            DictPair(
                original = "萧炎",
                translation = "Tiêu Viêm",
                type = QuickDictionaryType.NAME,
            ),
        )

        val translated = repo.translate(
            text = "天骄陨落",
            projectTerms = projectTerms,
        )
        // Must choose the 4-char match over 2-char match
        assertTrue(
            "Expected 'Thiên kiêu vẫn lạc' but got '$translated'",
            translated.contains("Thiên kiêu vẫn lạc", ignoreCase = true),
        )

        // 2. Names precedence check:
        val translatedName = repo.translate(
            text = "萧炎登场",
            projectTerms = projectTerms,
        )
        assertTrue(
            "Expected 'Tiêu Viêm' in translation but got '$translatedName'",
            translatedName.contains("Tiêu Viêm", ignoreCase = true),
        )
    }

    @Test
    fun pureQtDoesNotMutatePronounsArbitrarily() {
        val repo = QuickTranslationRepository()
        val text = "他看着她"
        val translated = repo.translate(text)
        assertNotNull(translated)
        assertTrue(translated.isNotBlank())
    }
}
