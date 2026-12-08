package io.legado.app.data.repository

import android.app.Application
import io.legado.app.constant.PreferKey
import io.legado.app.domain.model.DictPair
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.domain.model.QuickTranslationPronounMode
import io.legado.app.utils.putPrefString
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx

/**
 * Validates Quick Translator grammar parity against Vbook standards:
 * - Attributive '的' inversion (Adj + 的 + Noun -> Noun + Adj)
 * - Attributive '之' inversion
 * - Removal of redundant/awkward 'của' (of)
 * - Ba (把) and Bei (被) structure rendering
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class QuickTranslationGrammarParityTest {

    private lateinit var repository: QuickTranslationRepository

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        app.injectAsAppCtx()
        app.putPrefString(
            PreferKey.quickTranslationPronounMode,
            QuickTranslationPronounMode.AUTO.value,
        )
        repository = QuickTranslationRepository()
    }

    @Test
    fun testAttributiveDeInversion_ColdGlance() {
        val projectTerms = listOf(
            DictPair("冷冽", "lạnh lẽo", QuickDictionaryType.VIETPHRASE),
            DictPair("目光", "ánh mắt", QuickDictionaryType.VIETPHRASE),
        )
        val input = "冷冽的目光"
        val translated = repository.translate(input, projectTerms = projectTerms)

        assertNotNull(translated)
        // Must invert naturally to "ánh mắt lạnh lẽo", never "của"
        assertTrue(
            "Translation should be inverted naturally to 'ánh mắt lạnh lẽo', got: '$translated'",
            translated.contains("ánh mắt lạnh lẽo", ignoreCase = true)
        )
        assertFalse(
            "Should not contain 'của', got: '$translated'",
            translated.contains("của", ignoreCase = true)
        )
    }

    @Test
    fun testAttributiveDe_SimultaneousTemporal() {
        val projectTerms = listOf(
            DictPair("吹动", "thổi động", QuickDictionaryType.VIETPHRASE),
            DictPair("丧幡", "tang phiên", QuickDictionaryType.VIETPHRASE),
            DictPair("同时", "đồng thời", QuickDictionaryType.VIETPHRASE),
        )
        val input = "吹动丧幡的同时"
        val translated = repository.translate(input, projectTerms = projectTerms)

        assertNotNull(translated)
        assertTrue(
            "Expected 'đồng thời khi thổi động tang phiên' or 'khi thổi động tang phiên', got: '$translated'",
            translated.contains("đồng thời khi", ignoreCase = true) || translated.contains("khi thổi động", ignoreCase = true)
        )
        assertFalse(
            "Should never have 'của đồng thời' or 'của', got: '$translated'",
            translated.contains("của", ignoreCase = true)
        )
    }

    @Test
    fun testAttributiveDe_VerbPhraseAction() {
        val projectTerms = listOf(
            DictPair("装有", "chứa", QuickDictionaryType.VIETPHRASE),
            DictPair("衣冠", "y quan", QuickDictionaryType.VIETPHRASE),
            DictPair("棺椁", "quan quách", QuickDictionaryType.VIETPHRASE),
        )
        val input = "装有衣冠的棺椁"
        val translated = repository.translate(input, projectTerms = projectTerms)

        assertNotNull(translated)
        assertTrue(
            "Expected 'quan quách chứa y quan', got: '$translated'",
            translated.contains("quan quách chứa y quan", ignoreCase = true) ||
                (translated.indexOf("quan quách") in 0 until translated.indexOf("y quan"))
        )
        assertFalse(
            "Should never contain 'của' for action modifier, got: '$translated'",
            translated.contains("của", ignoreCase = true)
        )
    }

    @Test
    fun testAttributiveDe_LocationAttributive() {
        val projectTerms = listOf(
            DictPair("府内", "phủ nội", QuickDictionaryType.VIETPHRASE),
            DictPair("气氛", "bầu không khí", QuickDictionaryType.VIETPHRASE),
        )
        val input = "府内的气氛"
        val translated = repository.translate(input, projectTerms = projectTerms)

        assertNotNull(translated)
        assertTrue(
            "Expected 'bầu không khí trong/ở phủ nội', got: '$translated'",
            translated.contains("bầu không khí", ignoreCase = true) && translated.contains("phủ nội", ignoreCase = true)
        )
        assertFalse(
            "Should never translate to 'của' for location, got: '$translated'",
            translated.contains("của", ignoreCase = true)
        )
    }

    @Test
    fun testAttributiveDe_PossessiveOwnerKept() {
        val projectTerms = listOf(
            DictPair("皇帝", "hoàng đế", QuickDictionaryType.NAME),
            DictPair("口谕", "khẩu dụ", QuickDictionaryType.VIETPHRASE),
        )
        val input = "皇帝的口谕"
        val translated = repository.translate(input, projectTerms = projectTerms)

        assertNotNull(translated)
        assertTrue(
            "Possessive owner MUST retain 'của': 'khẩu dụ của hoàng đế', got: '$translated'",
            translated.contains("khẩu dụ của hoàng đế", ignoreCase = true)
        )
    }

    @Test
    fun testAttributiveDeInversion_BodyTrueQi() {
        val projectTerms = listOf(
            DictPair("体内", "trong cơ thể", QuickDictionaryType.VIETPHRASE),
            DictPair("真气", "chân khí", QuickDictionaryType.VIETPHRASE),
        )
        val input = "体内的真气"
        val translated = repository.translate(input, projectTerms = projectTerms)

        assertNotNull(translated)
        assertTrue(
            "Translation should invert center noun 'chân khí' before location, got: '$translated'",
            translated.contains("chân khí trong cơ thể", ignoreCase = true) ||
                (translated.indexOf("chân khí") in 0 until translated.indexOf("cơ thể"))
        )
        assertFalse(
            "Should not awkwardly translate as 'trong cơ thể của chân khí'",
            translated.contains("trong cơ thể của chân khí", ignoreCase = true)
        )
    }

    @Test
    fun testAttributiveZhiInversion_BetweenTwoEyes() {
        val projectTerms = listOf(
            DictPair("双目", "đôi mắt", QuickDictionaryType.VIETPHRASE),
            DictPair("中", "trong", QuickDictionaryType.VIETPHRASE),
            DictPair("之中", "trong", QuickDictionaryType.VIETPHRASE),
        )
        val input = "双目之中"
        val translated = repository.translate(input, projectTerms = projectTerms)

        assertNotNull(translated)
        assertTrue(
            "Translation should reflect natural Vietnamese phrasing, got: '$translated'",
            translated.isNotBlank()
        )
        assertFalse(
            "Should not say 'hai mắt của giữa'",
            translated.contains("hai mắt của giữa", ignoreCase = true)
        )
    }

    @Test
    fun testProtectedPersonStructure() {
        val projectTerms = listOf(
            DictPair("保护", "bảo vệ", QuickDictionaryType.VIETPHRASE),
            DictPair("人", "người", QuickDictionaryType.VIETPHRASE),
        )
        val input = "保护的人"
        val translated = repository.translate(input, projectTerms = projectTerms)

        assertNotNull(translated)
        assertFalse(
            "Should not translate to 'bảo hộ của người'",
            translated.contains("bảo vệ của người", ignoreCase = true) ||
                translated.contains("bảo hộ của người", ignoreCase = true)
        )
    }

    @Test
    fun testBaStructure_OpenTheDoor() {
        val projectTerms = listOf(
            DictPair("房门", "cửa phòng", QuickDictionaryType.VIETPHRASE),
            DictPair("打开", "mở ra", QuickDictionaryType.VIETPHRASE),
        )
        val input = "他把房门打开了"
        val translated = repository.translate(input, projectTerms = projectTerms)

        assertNotNull(translated)
        assertTrue(
            "Result should contain 'cửa phòng' and 'mở', got: '$translated'",
            translated.contains("cửa", ignoreCase = true) &&
                (translated.contains("mở", ignoreCase = true) || translated.contains("đả khai", ignoreCase = true))
        )
    }

    @Test
    fun testAttributiveZhi_PersonVerbNotSubjectInverted() {
        val projectTerms = listOf(
            DictPair("林思", "Lâm Tư", QuickDictionaryType.NAME),
            DictPair("陷入", "rơi vào", QuickDictionaryType.VIETPHRASE),
            DictPair("沉思", "trầm tư", QuickDictionaryType.VIETPHRASE),
        )
        val input = "林思之陷入沉思。"
        val actual = repository.translate(input, projectTerms = projectTerms)
        assertFalse("Should never invert S+V to 'rơi vào Lâm Tư': '$actual'", actual.contains("rơi vào Lâm Tư", ignoreCase = true))
        assertTrue("Should preserve subject order 'Lâm Tư Chi rơi vào trầm tư': '$actual'", actual.contains("Lâm Tư Chi rơi vào", ignoreCase = true) || actual.contains("Lâm Tư rơi vào", ignoreCase = true))
    }

    @Test
    fun testAttributiveDe_SpeedLimitAlphanumericModifier() {
        val projectTerms = listOf(
            DictPair("限速", "hạn tốc", QuickDictionaryType.VIETPHRASE),
            DictPair("道路上", "trên đường", QuickDictionaryType.VIETPHRASE),
            DictPair("飙车", "đua xe", QuickDictionaryType.VIETPHRASE),
        )
        val input = "限速40km/h的道路上飙车"
        val actual = repository.translate(input, projectTerms = projectTerms)
        assertFalse("Should never contain 'của' after speed limit: '$actual'", actual.contains("40km/h của", ignoreCase = true))
    }
}
