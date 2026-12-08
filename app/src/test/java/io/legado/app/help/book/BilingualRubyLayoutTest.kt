package io.legado.app.help.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BilingualRubyLayoutTest {

    @Test
    fun testSplitSentences_englishWithAbbreviationsAndNumbers() {
        val text = "Mr. Holmes and Dr. Watson arrived at 221B Baker St. at 10.30 a.m. Did they find the clue? Yes, they did!"
        val sentences = BilingualContentHelper.splitSentences(text)
        assertEquals(3, sentences.size)
        assertEquals("Mr. Holmes and Dr. Watson arrived at 221B Baker St. at 10.30 a.m.", sentences[0])
        assertEquals("Did they find the clue?", sentences[1])
        assertEquals("Yes, they did!", sentences[2])
    }

    @Test
    fun testSplitClauses_chinese() {
        val zh = "看著屏幕上母親發來的消息，張羽默默收起手機，深吸一口氣，閉上了眼睛，靜靜地等待著。"
        val clauses = BilingualContentHelper.splitClauses(zh)
        assertEquals(5, clauses.size)
        assertEquals("看著屏幕上母親發來的消息，", clauses[0])
        assertEquals("張羽默默收起手機，", clauses[1])
        assertEquals("深吸一口氣，", clauses[2])
        assertEquals("閉上了眼睛，", clauses[3])
        assertEquals("靜靜地等待著。", clauses[4])
    }

    @Test
    fun testSplitClauses_englishAndNumbers() {
        val en = "He deposited $1,000 in the bank, took his receipt, and walked out."
        val clauses = BilingualContentHelper.splitClauses(en)
        assertEquals(3, clauses.size)
        assertEquals("He deposited $1,000 in the bank,", clauses[0])
        assertEquals("took his receipt,", clauses[1])
        assertEquals("and walked out.", clauses[2])
    }

    @Test
    fun testDetectSourceLanguage() {
        assertEquals("zh", BilingualContentHelper.detectSourceLanguage("看著屏幕上母親發來的消息，張羽默默收起手機"))
        assertEquals("ja", BilingualContentHelper.detectSourceLanguage("これはテストです。日本語の文章をチェックします。"))
        assertEquals("ko", BilingualContentHelper.detectSourceLanguage("안녕하세요. 한국어 텍스트를 테스트합니다."))
        assertEquals("ru", BilingualContentHelper.detectSourceLanguage("Это тестовый текст на русском языке."))
        assertEquals("vi", BilingualContentHelper.detectSourceLanguage("Nhìn tin nhắn mẹ gửi đến trên màn hình, Trương Vũ lặng lẽ cất điện thoại"))
        assertEquals("en", BilingualContentHelper.detectSourceLanguage("This is an English sentence for universal bilingual testing."))
    }

    @Test
    fun testAlignParagraph_hierarchical() {
        // Perfect clause match (5 clauses vs 5 clauses)
        val zh = "看著屏幕上母親發來的消息，張羽默默收起手機，深吸一口氣，閉上了眼睛，靜靜地等待著。"
        val vi = "Nhìn tin nhắn mẹ gửi đến trên màn hình, Trương Vũ lặng lẽ cất điện thoại, hít sâu một hơi, rồi nhắm mắt lại, yên lặng chờ đợi."
        val alignedClauses = BilingualContentHelper.alignParagraph(zh, vi, BilingualContentHelper.BlockType.PARAGRAPH)
        assertEquals(5, alignedClauses.size)
        assertEquals("看著屏幕上母親發來的消息，", alignedClauses[0].src)
        assertEquals("Nhìn tin nhắn mẹ gửi đến trên màn hình,", alignedClauses[0].tgt)

        // Asymmetric clauses but matching sentences (1 sentence vs 1 sentence)
        val enOne = "Although he was extremely tired, he stayed awake to study."
        val viOne = "Mặc dù anh ấy vô cùng mệt mỏi nhưng anh ấy vẫn thức để học bài."
        val alignedSentences = BilingualContentHelper.alignParagraph(enOne, viOne, BilingualContentHelper.BlockType.PARAGRAPH)
        assertFalse(alignedSentences.isEmpty())
        assertEquals(enOne, alignedSentences[0].src)
        assertEquals(viOne, alignedSentences[0].tgt)
    }

    @Test
    fun testBuildBilingualHtml_allFiveStyles() {
        val zh = "「到了嗎？」\n\n看著屏幕上母親發來的消息，張羽默默收起手機。"
        val vi = "「Đã đến nơi chưa con?」\n\nNhìn tin nhắn mẹ gửi đến trên màn hình, Trương Vũ lặng lẽ cất điện thoại."

        // Style 1: RUBY_FLOW
        val rubyFlow = BilingualContentHelper.buildBilingualHtml(zh, vi, BilingualContentHelper.BilingualStyle.RUBY_FLOW)
        assertTrue(rubyFlow.startsWith("<usehtml>"))
        assertTrue(rubyFlow.endsWith("</usehtml>"))
        assertTrue(rubyFlow.contains("<font color=\"#78909c\"><small>"))
        assertTrue(rubyFlow.contains("「到了嗎？」"))
        assertTrue(rubyFlow.contains("「Đã đến nơi chưa con?」"))

        // Style 2: RUBY_LINE
        val rubyLine = BilingualContentHelper.buildBilingualHtml(zh, vi, BilingualContentHelper.BilingualStyle.RUBY_LINE)
        assertTrue(rubyLine.contains("<p style=\"margin-bottom: 8px;\">"))
        assertTrue(rubyLine.contains("<b>「Đã đến nơi chưa con?」</b>"))

        // Style 3: PARALLEL_COLUMN
        val parallel = BilingualContentHelper.buildBilingualHtml(zh, vi, BilingualContentHelper.BilingualStyle.PARALLEL_COLUMN)
        assertTrue(parallel.contains("【Nguyên tác】"))
        assertTrue(parallel.contains("【Bản dịch】"))

        // Style 4: BLOCK_CARD
        val blockCard = BilingualContentHelper.buildBilingualHtml(zh, vi, BilingualContentHelper.BilingualStyle.BLOCK_CARD)
        assertTrue(blockCard.contains("<p style=\"margin-bottom: 12px;\">"))

        // Style 5: TARGET_ONLY
        val targetOnly = BilingualContentHelper.buildBilingualHtml(zh, vi, BilingualContentHelper.BilingualStyle.TARGET_ONLY)
        assertFalse(targetOnly.contains("看著屏幕上母親發來的消息"))
        assertTrue(targetOnly.contains("Nhìn tin nhắn mẹ gửi đến trên màn hình"))
    }

    @Test
    fun testSceneBreakAndHeading() {
        val sceneZh = "……"
        val sceneVi = "……"
        val sceneHtml = BilingualContentHelper.buildBilingualHtml(sceneZh, sceneVi)
        assertTrue(sceneHtml.contains("❖ ❖ ❖"))

        val headZh = "第1章 面試"
        val headVi = "Chương 1: Phỏng vấn"
        val headHtml = BilingualContentHelper.buildBilingualHtml(headZh, headVi)
        assertTrue(headHtml.contains("<h3 align=\"center\">"))
        assertTrue(headHtml.contains("第1章 面試"))
        assertTrue(headHtml.contains("Chương 1: Phỏng vấn"))
    }

    @Test
    fun testEmptyOrBlankFallback() {
        val raw = "Hello world"
        assertEquals(raw, BilingualContentHelper.buildBilingualHtml(raw, ""))
        assertEquals(raw, BilingualContentHelper.buildBilingualHtml("", raw))
    }
}
