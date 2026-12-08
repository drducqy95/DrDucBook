package io.legado.app.help.dict

import io.legado.app.help.book.BilingualContentHelper
import io.legado.app.ui.widget.image.OrientalCoverRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class OrientalCoverAndDictTest {

    @Test
    fun testDictdBase64Decoder() {
        // In Dictd MIME Base64:
        // 'A' = 0, 'B' = 1, 'Z' = 25, 'a' = 26, '0' = 52, '+' = 62, '/' = 63
        assertEquals(0L, DictdManager.b64DecodeInt("A"))
        assertEquals(1L, DictdManager.b64DecodeInt("B"))
        assertEquals(63L, DictdManager.b64DecodeInt("/"))
        assertEquals(64L, DictdManager.b64DecodeInt("BA")) // 1 * 64 + 0 = 64
        assertEquals(4095L, DictdManager.b64DecodeInt("//")) // 63 * 64 + 63 = 4095
    }

    @Test
    fun testAudioPronouncerLanguageDetection() {
        assertEquals(Locale.CHINESE, DictAudioPronouncer.detectLocale("一"))
        assertEquals(Locale.CHINESE, DictAudioPronouncer.detectLocale("古真人"))
        assertEquals(Locale.US, DictAudioPronouncer.detectLocale("hello"))
        assertEquals(Locale.US, DictAudioPronouncer.detectLocale("my book"))
        assertEquals(Locale("vi", "VN"), DictAudioPronouncer.detectLocale("Cổ Chân Nhân"))
        assertEquals(Locale("vi", "VN"), DictAudioPronouncer.detectLocale("bác sĩ"))
    }

    @Test
    fun testBilingualSentenceSplitting() {
        val cjk = "第一章：穿越。今天天气很好！你准备好了吗？"
        val cjkSentences = BilingualContentHelper.splitSentences(cjk)
        assertEquals(3, cjkSentences.size)
        assertEquals("第一章：穿越。", cjkSentences[0])
        assertEquals("今天天气很好！", cjkSentences[1])
        assertEquals("你准备好了吗？", cjkSentences[2])

        val latin = "Chương 1: Xuyên không. Hôm nay thời tiết rất tốt! Bạn đã sẵn sàng chưa?"
        val latinSentences = BilingualContentHelper.splitSentences(latin)
        assertEquals(3, latinSentences.size)
        assertEquals("Chương 1: Xuyên không.", latinSentences[0])
        assertEquals("Hôm nay thời tiết rất tốt!", latinSentences[1])
        assertEquals("Bạn đã sẵn sàng chưa?", latinSentences[2])

        val floatText = "Điểm số là 3.14 điểm. Kết thúc."
        val floatSentences = BilingualContentHelper.splitSentences(floatText)
        assertEquals(2, floatSentences.size)
        assertEquals("Điểm số là 3.14 điểm.", floatSentences[0])
        assertEquals("Kết thúc.", floatSentences[1])
    }

    @Test
    fun testBilingualContentInterlinearHtml() {
        val orig = "<p>第一章：穿越。今天天气很好。</p>"
        val trans = "<p>Chương 1: Xuyên không. Hôm nay thời tiết rất tốt.</p>"
        val html = BilingualContentHelper.buildInterlinearBilingualHtml(orig, trans)
        assertTrue(html.contains("第一章：穿越。"))
        assertTrue(html.contains("Chương 1: Xuyên không."))
    }

    @Test
    fun testThieuChuuJsoupParsing() {
        val bingFile = File("tools/hvdic_bing.html").takeIf { it.exists() }
            ?: File("../tools/hvdic_bing.html")
        if (bingFile.exists()) {
            val html = bingFile.readText()
            val jsoup = org.jsoup.Jsoup.parse(html)
            jsoup.select("script, style, form, #LookupForm, .vbtn-group, .main-form-row, .ads-col, ins, header, footer, .adsense-unit, #dark-mode-selector").remove()
            val elements = jsoup.select(".info, .hvres, .multi-words-list")
            val output = elements.outerHtml()
            println("Bing elements count: ${elements.size}")
            println("Bing output length: ${output.length}")
            println("Bing preview:\n${output.take(500)}")
        }
        val xzFile = File("tools/hvdic_xiuzhen.html").takeIf { it.exists() }
            ?: File("../tools/hvdic_xiuzhen.html")
        if (xzFile.exists()) {
            val html = xzFile.readText()
            val jsoup = org.jsoup.Jsoup.parse(html)
            jsoup.select("script, style, form, #LookupForm, .vbtn-group, .main-form-row, .ads-col, ins, header, footer, .adsense-unit, #dark-mode-selector").remove()
            val elements = jsoup.select(".info, .hvres, .multi-words-list")
            val output = elements.outerHtml()
            println("XZ elements count: ${elements.size}")
            println("XZ output length: ${output.length}")
            println("XZ preview:\n${output.take(500)}")
        }
    }

    @Test
    fun testInterlinearBilingualHtml() {
        val orig = "<p>第一章：穿越。今天天气很好。</p>"
        val trans = "<p>Chương 1: Xuyên không. Hôm nay thời tiết rất tốt.</p>"
        val html = BilingualContentHelper.buildInterlinearBilingualHtml(orig, trans)

        assertTrue(html.startsWith("<usehtml>"))
        assertTrue(html.endsWith("</usehtml>"))
        assertTrue(html.contains("<font color=\"#78909c\"><small>第一章：穿越。"))
        assertTrue(html.contains("Chương 1: Xuyên không."))
        assertFalse(html.contains("&lt;p&gt;"))
    }

    @Test
    fun testHanCharDetection() {
        assertTrue(HanVietCharacterHelper.isSingleHanChar("一"))
        assertTrue(HanVietCharacterHelper.isSingleHanChar("道"))
        assertTrue(HanVietCharacterHelper.isSingleHanChar("魔"))
        assertFalse(HanVietCharacterHelper.isSingleHanChar("A"))
        assertFalse(HanVietCharacterHelper.isSingleHanChar("anh"))
        assertFalse(HanVietCharacterHelper.isSingleHanChar("Cổ"))
    }

    @Test
    fun testOrientalCoverRendererInnerSafeRatios() {
        // Safe inner box coordinates must be strictly within the template image bounds
        assertTrue(OrientalCoverRenderer.TITLE_BOX_LEFT_RATIO > 0.60f)
        assertTrue(OrientalCoverRenderer.TITLE_BOX_RIGHT_RATIO < 0.83f)
        assertTrue(OrientalCoverRenderer.TITLE_BOX_TOP_RATIO > 0.10f)
        assertTrue(OrientalCoverRenderer.TITLE_BOX_BOTTOM_RATIO < 0.61f)

        assertTrue(OrientalCoverRenderer.AUTHOR_BOX_LEFT_RATIO > 0.85f)
        assertTrue(OrientalCoverRenderer.AUTHOR_BOX_RIGHT_RATIO < 0.95f)
        assertTrue(OrientalCoverRenderer.AUTHOR_BOX_TOP_RATIO > 0.52f)
        assertTrue(OrientalCoverRenderer.AUTHOR_BOX_BOTTOM_RATIO < 0.81f)

        // Effective display name resolution
        assertEquals("Cổ Chân Nhân", OrientalCoverRenderer.getEffectiveDisplayName("  Cổ Chân Nhân  "))
        assertEquals("Đạo", OrientalCoverRenderer.getEffectiveDisplayName("Đạo"))
    }

    @Test
    fun testDefaultDictRulesIntegrity() {
        val file = File("src/main/assets/defaultData/dictRules.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/defaultData/dictRules.json")
        assertTrue("dictRules.json must exist", file.exists())
        val json = file.readText(Charsets.UTF_8)
        assertTrue(json.contains("VDict Tiếng Việt"))
        assertTrue(json.contains("Hán Việt Thiều Chửu"))
        assertTrue(json.contains("VDict Anh - Việt"))
        assertTrue(json.contains("百度汉语"))
        assertTrue(json.contains("海词英文"))
    }
}
