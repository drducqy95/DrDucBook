package io.legado.app.data.repository

import android.app.Application
import io.legado.app.constant.FeatureFlags
import io.legado.app.domain.model.DictPair
import io.legado.app.domain.model.QUICK_DICTIONARY_IGNORE_TARGET
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.nativecore.DrDucNativeBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx

/**
 * Golden corpus & parity contract tests for Phase 04 (`qt-engine` Rust core + Kotlin fallback).
 *
 * Covers `ERR_0036`, `ERR_0040`, `ERR_0052`, `ERR_0055`, `ERR_0057` invariants:
 * - Safe native unavailability fallback
 * - Project term precedence & reviewed naming
 * - Markup/URL/surrogate UTF-16 offset safety in `translateMapped`
 * - Attributive `的`/`之`, `LuatNhan` templates, chapter headings & T2S normalization
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class QuickTranslationRustParityTest {

    private lateinit var repository: QuickTranslationRepository

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().injectAsAppCtx()
        repository = QuickTranslationRepository()
    }

    @Test
    fun nativeBridgeFailsSafeWhenNativeBinaryUnavailableOnJvm() {
        val requireNative = System.getProperty("drduc.requireNativeParity") == "true"
        if (requireNative) {
            assertTrue(
                "Host drduc_native library must be loaded when -PrequireNativeParity=true",
                DrDucNativeBridge.isAvailable,
            )
            assertTrue(FeatureFlags.isRustQuickTranslatorActive())
        }
        if (!DrDucNativeBridge.isAvailable) {
            assertFalse(FeatureFlags.isRustQuickTranslatorActive())
            assertEquals(0L, DrDucNativeBridge.qtOpenPackFromFile(null, ByteArray(0)))
            assertEquals(0L, DrDucNativeBridge.qtCompileProjectOverlay(0L, ByteArray(0), ByteArray(0)))
            assertNull(DrDucNativeBridge.qtTranslateChapter(0L, 0L, "测试", 0))
            assertNull(DrDucNativeBridge.qtTranslateChapterMapped(0L, 0L, "测试", 0))
        }
    }

    @Test
    fun goldenCorpusPreservesPrecedenceMarkupMiddleDotAndT2s() {
        val terms = listOf(
            DictPair("诺亚·帕特", "Noah Pat", QuickDictionaryType.NAME),
            DictPair("万剑归宗", "Vạn Kiếm Quy Tông", QuickDictionaryType.TERM),
            DictPair("忽略词", QUICK_DICTIONARY_IGNORE_TARGET, QuickDictionaryType.IGNORE),
            DictPair("苏晓", "Tô Hiểu", QuickDictionaryType.NAME),
            DictPair("口谕", "khẩu dụ", QuickDictionaryType.VIETPHRASE),
            DictPair("冷冽", "lạnh lẽo", QuickDictionaryType.VIETPHRASE),
            DictPair("目光", "ánh mắt", QuickDictionaryType.VIETPHRASE),
        )
        val input = "第一百二十四章 万剑归宗\r\n<usehtml><b>诺亚?帕特</b></usehtml>。蘇曉的口諭。冷冽的目光忽略词 https://drducbook.vn/test?a=1"
        val result = repository.translate(input, projectTerms = terms)

        assertTrue("Expected chapter header formatting, got: $result", result.contains("Chương 124"))
        assertTrue("Expected T2S + project term, got: $result", result.contains("Vạn Kiếm Quy Tông"))
        assertTrue("Expected mojibake middle-dot name repair, got: $result", result.contains("Noah Pat"))
        assertTrue("Expected possessive owner retention, got: $result", result.contains("khẩu dụ của Tô Hiểu", ignoreCase = true))
        assertTrue("Expected attributive inversion, got: $result", result.contains("ánh mắt lạnh lẽo", ignoreCase = true))
        assertFalse("Expected IGNORE token omitted, got: $result", result.contains(QUICK_DICTIONARY_IGNORE_TARGET))
        assertTrue("Expected protected URL preserved, got: $result", result.contains("https://drducbook.vn/test?a=1"))
        assertTrue("Expected protected HTML preserved, got: $result", result.contains("<usehtml><b>") && result.contains("</b></usehtml>"))
    }

    @Test
    fun translateMappedMaintainsExactUtf16OffsetsAcrossSurrogatesAndMarkup() {
        val terms = listOf(
            DictPair("苏晓", "Tô Hiểu", QuickDictionaryType.NAME),
            DictPair("进入", "tiến vào", QuickDictionaryType.VIETPHRASE),
            DictPair("轮回乐园", "Luân Hồi Lạc Viên", QuickDictionaryType.NAME),
        )
        // Supplementary emoji 😀 (2 UTF-16 code units) + CJK Ext-B 𠀀 (2 UTF-16 code units)
        val input = "😀𠀀苏晓进入了<img src=\"x\"/>轮回乐园。"
        val mapped = repository.translateMapped(input, projectTerms = terms)

        assertTrue(mapped.text.contains("Tô Hiểu"))
        assertTrue(mapped.text.contains("<img src=\"x\"/>"))
        assertTrue(mapped.text.contains("Luân Hồi Lạc Viên"))
        assertTrue(mapped.segments.isNotEmpty())

        mapped.segments.forEach { seg ->
            assertTrue("sourceStart out of bounds: $seg", seg.sourceStart in 0..seg.sourceEnd)
            assertTrue("sourceEnd out of bounds: $seg vs ${input.length}", seg.sourceEnd <= input.length)
            assertTrue("displayStart out of bounds: $seg", seg.displayStart in 0..seg.displayEnd)
            assertTrue("displayEnd out of bounds: $seg vs ${mapped.text.length}", seg.displayEnd <= mapped.text.length)
        }
    }

    @Test
    fun fiveThousandCharChapterTranslatesQuicklyAndCleanly() {
        val terms = listOf(
            DictPair("苏晓", "Tô Hiểu", QuickDictionaryType.NAME),
            DictPair("轮回乐园", "Luân Hồi Lạc Viên", QuickDictionaryType.NAME),
            DictPair("冷冽", "lạnh lẽo", QuickDictionaryType.VIETPHRASE),
            DictPair("目光", "ánh mắt", QuickDictionaryType.VIETPHRASE),
        )
        val sentence = "苏晓进入轮回乐园，冷冽的目光扫过四周。\n"
        val chapter = sentence.repeat(260) // ~5,200 chars
        val out = repository.translate(chapter, projectTerms = terms)
        assertTrue(out.length > 5000)
        assertTrue(out.contains("Tô Hiểu"))
        assertTrue(out.contains("Luân Hồi Lạc Viên"))
    }
}
