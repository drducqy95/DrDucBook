package io.legado.app.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChineseStopWordsTest {

    @Test
    fun stopsCommonChinesePronounsAndDialogueVerbs() {
        assertTrue(ChineseStopWords.isStopWord("他们"))
        assertTrue(ChineseStopWords.isStopWord("自己"))
        assertTrue(ChineseStopWords.isStopWord("说道"))
        assertTrue(ChineseStopWords.isStopWord("笑道"))
        assertTrue(ChineseStopWords.isStopWord("突然"))
        assertTrue(ChineseStopWords.isStopWord("虽然"))
        assertTrue(ChineseStopWords.isStopWord("但是"))
        assertTrue(ChineseStopWords.isStopWord("一个"))
        assertTrue(ChineseStopWords.isStopWord("没有"))
    }

    @Test
    fun detectsBoundaryFunctionalParticles() {
        assertTrue(ChineseStopWords.hasBoundaryParticle("的他"))
        assertTrue(ChineseStopWords.hasBoundaryParticle("走过"))
        assertTrue(ChineseStopWords.hasBoundaryParticle("看了"))
        assertTrue(ChineseStopWords.hasBoundaryParticle("在城"))
        assertFalse(ChineseStopWords.hasBoundaryParticle("白小纯"))
        assertFalse(ChineseStopWords.hasBoundaryParticle("林动"))
        assertFalse(ChineseStopWords.hasBoundaryParticle("萧炎"))
        assertFalse(ChineseStopWords.hasBoundaryParticle("青云门"))
    }

    @Test
    fun validatesLikelyChinesePersonNames() {
        assertTrue(ChineseStopWords.isLikelyChinesePersonName("白小纯"))
        assertTrue(ChineseStopWords.isLikelyChinesePersonName("林动"))
        assertTrue(ChineseStopWords.isLikelyChinesePersonName("萧炎"))
        assertTrue(ChineseStopWords.isLikelyChinesePersonName("方源"))
        assertTrue(ChineseStopWords.isLikelyChinesePersonName("韩立"))
        assertTrue(ChineseStopWords.isLikelyChinesePersonName("诸葛亮"))
        assertTrue(ChineseStopWords.isLikelyChinesePersonName("欧阳克"))

        // False for stop words or words not starting with surnames
        assertFalse(ChineseStopWords.isLikelyChinesePersonName("可以"))
        assertFalse(ChineseStopWords.isLikelyChinesePersonName("什么"))
        assertFalse(ChineseStopWords.isLikelyChinesePersonName("说道"))
        assertFalse(ChineseStopWords.isLikelyChinesePersonName("走过的"))
    }
}
