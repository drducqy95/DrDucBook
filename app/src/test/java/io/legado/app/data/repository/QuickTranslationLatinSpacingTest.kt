package io.legado.app.data.repository

import android.app.Application
import io.legado.app.constant.PreferKey
import io.legado.app.domain.model.DictPair
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.domain.model.QuickTranslationPronounMode
import io.legado.app.utils.putPrefString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class QuickTranslationLatinSpacingTest {

    @Before
    fun setUpAppCtx() {
        val app = RuntimeEnvironment.getApplication()
        app.injectAsAppCtx()
        app.putPrefString(
            PreferKey.quickTranslationPronounMode,
            QuickTranslationPronounMode.AUTO.value,
        )
    }

    @Test
    fun englishWordsAreNotSplitWithSpaces() {
        val repo = QuickTranslationRepository()

        // 1. Single English word "Scour"
        val translatedScour = repo.translate("Scour")
        assertEquals("Scour", translatedScour.trim())
        assertFalse(
            "Word 'Scour' must not be split into 'S c o u r'",
            translatedScour.contains("S c o u r"),
        )

        // 2. Suffix / subword "ify"
        val translatedIfy = repo.translate("ify")
        assertEquals("ify", translatedIfy.trim())
        assertFalse(
            "Word 'ify' must not be split into 'i f y'",
            translatedIfy.contains("i f y"),
        )

        // 3. Hyphenated / dash compound: "Scour—g—ify"
        val translatedCompound = repo.translate("Scour—g—ify")
        assertTrue(
            "Compound word must preserve parts without rogue spaces, got: $translatedCompound",
            translatedCompound.contains("Scour") && translatedCompound.contains("ify"),
        )
        assertFalse(translatedCompound.contains("S c o u r"))
        assertFalse(translatedCompound.contains("i f y"))

        // 4. Acronyms & technical terms: "API" and "UI/UX"
        val translatedApi = repo.translate("API 2.0 UI/UX")
        assertTrue(
            "Acronyms must remain intact, got: $translatedApi",
            translatedApi.contains("API") && translatedApi.contains("UI"),
        )
        assertFalse(translatedApi.contains("A P I"))
        assertFalse(translatedApi.contains("U I"))

        // 5. English uppercase word
        val translatedUpper = repo.translate("GOOGLE CHROME")
        assertTrue(
            "Uppercase English words must remain intact, got: $translatedUpper",
            translatedUpper.contains("GOOGLE") && translatedUpper.contains("CHROME"),
        )
        assertFalse(translatedUpper.contains("G O O G L E"))
    }

    @Test
    fun mixedChineseAndEnglishMaintainsProperWordBoundaries() {
        val repo = QuickTranslationRepository()
        val terms = listOf(
            DictPair(original = "身材", translation = "dáng người", type = QuickDictionaryType.VIETPHRASE),
            DictPair(original = "型", translation = "hình", type = QuickDictionaryType.VIETPHRASE),
        )

        // "S型身材" -> S + hình + dáng người
        val translated = repo.translate("S型身材", projectTerms = terms)
        assertTrue(
            "Expected 'S' followed by word separator before 'hình', got: $translated",
            translated.startsWith("S ") || translated.contains("S hình"),
        )
    }

    @Test
    fun punctuationSpacingSeparatesQuotesAndBookTitlesFromAdjacentWords() {
        val repo = QuickTranslationRepository()
        val terms = listOf(
            DictPair(original = "他说", translation = "hắn nói", type = QuickDictionaryType.VIETPHRASE),
            DictPair(original = "你好", translation = "xin chào", type = QuickDictionaryType.VIETPHRASE),
            DictPair(original = "神话", translation = "Thần Thoại", type = QuickDictionaryType.VIETPHRASE),
            DictPair(original = "观看", translation = "xem", type = QuickDictionaryType.VIETPHRASE),
            DictPair(original = "宝刀", translation = "đao báu", type = QuickDictionaryType.VIETPHRASE),
            DictPair(original = "利剑", translation = "kiếm sắc", type = QuickDictionaryType.VIETPHRASE),
        )

        // 1. Dialogue quotes: 他说：“你好”
        val translatedDialogue = repo.translate("他说：“你好”", projectTerms = terms)
        assertFalse(
            "Words must not glue to opening quote, got: $translatedDialogue",
            translatedDialogue.contains("nói“") || translatedDialogue.contains("nói\""),
        )
        assertFalse(
            "Words must not glue to closing quote, got: $translatedDialogue",
            translatedDialogue.contains("”hắn") || translatedDialogue.contains("\"hắn"),
        )

        // 2. Book titles in 《...》: 观看《神话》 -> xem 《Thần Thoại》
        val translatedBook = repo.translate("观看《神话》", projectTerms = terms)
        assertTrue(
            "Expected space before 《 in book title, got: $translatedBook",
            translatedBook.contains("xem 《", ignoreCase = true) || translatedBook.contains("xem \"", ignoreCase = true),
        )

        // 3. Enumeration comma: 宝刀、利剑 -> đao báu, kiếm sắc
        val translatedEnum = repo.translate("宝刀、利剑", projectTerms = terms)
        assertTrue(
            "Expected comma with space between items, got: $translatedEnum",
            translatedEnum.contains(", kiếm sắc") || translatedEnum.contains("、 kiếm sắc"),
        )
    }
}
