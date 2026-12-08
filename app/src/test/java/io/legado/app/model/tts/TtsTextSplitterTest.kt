package io.legado.app.model.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TtsTextSplitterTest {

    @Test
    fun shortTextIsNotSplit() {
        val text = "Xin chào Việt Nam."
        val chunks = TtsTextSplitter.splitIntoChunks(text, 260)
        assertEquals(1, chunks.size)
        assertEquals("Xin chào Việt Nam.", chunks[0])
    }

    @Test
    fun emptyOrBlankReturnsEmptyList() {
        assertTrue(TtsTextSplitter.splitIntoChunks("", 260).isEmpty())
        assertTrue(TtsTextSplitter.splitIntoChunks("   \t\n  ", 260).isEmpty())
        assertTrue(TtsTextSplitter.splitIntoClauses("").isEmpty())
        assertTrue(TtsTextSplitter.splitIntoClauses("   \t\n  ").isEmpty())
    }

    @Test
    fun sentenceBoundariesArePreserved() {
        val text = "Câu thứ nhất kết thúc ở đây. Câu thứ hai dài hơn một chút và cũng kết thúc ở đây! Còn câu thứ ba thì sao?"
        val chunks = TtsTextSplitter.splitIntoChunks(text, 70)
        assertTrue(chunks.size >= 2)
        for (chunk in chunks) {
            assertTrue("Chunk length ${chunk.length} should be <= 70: $chunk", chunk.length <= 70)
        }
    }

    @Test
    fun targetSentenceP136SplitsIntoTwoCleanClauses() {
        val target = "Nhìn thấy tất cả mọi người vào chỗ, thôn trưởng hài lòng mắt nhìn tất cả mọi người."
        val clauses = TtsTextSplitter.splitIntoClauses(target)

        assertEquals("Expected exactly 2 clauses for target sentence", 2, clauses.size)
        assertEquals("Nhìn thấy tất cả mọi người vào chỗ,", clauses[0])
        assertEquals("thôn trưởng hài lòng mắt nhìn tất cả mọi người.", clauses[1])

        for ((idx, clause) in clauses.withIndex()) {
            val words = clause.split(Regex("""\s+""")).filter { it.isNotEmpty() }
            assertTrue("Clause #$idx word count (${words.size}) must be <= 24", words.size <= 24)
            assertTrue("Clause #$idx length (${clause.length}) must be <= 140", clause.length <= 140)
        }
    }

    @Test
    fun vietnameseCompoundPhrasesAreNeverSplitMidPhrase() {
        val text = "Lời này mới ra, đám người chung quanh nhao nhao dùng ánh mắt kỳ quái nhìn lại."
        val clauses = TtsTextSplitter.splitIntoClauses(text)

        // Fluent phrasing under 18 words stays in 1 natural breath group without intra-sentence micro-stutter
        assertEquals(1, clauses.size)
        assertEquals("Lời này mới ra, đám người chung quanh nhao nhao dùng ánh mắt kỳ quái nhìn lại.", clauses[0])

        // Verify compound noun "ánh mắt" and verb phrase "nhìn lại" are 100% intact
        assertTrue(clauses[0].contains("dùng ánh mắt kỳ quái"))
        assertTrue(clauses[0].endsWith("nhìn lại."))
    }

    @Test
    fun enumeratedMicroClausesArePackedIntoNaturalGroups() {
        val text = "[ hiệu quả hai: Vẽ thủy tiễn phù, liễm khí phù, Thần Hành phù lúc, độ thuần thục thu hoạch được tăng lên 20% ]"
        val clauses = TtsTextSplitter.splitIntoClauses(text)

        // Rather than splitting into 4 micro-pieces of 3-4 words, packs into 2 natural balanced breath groups
        assertEquals(2, clauses.size)
        assertEquals("[ hiệu quả hai: Vẽ thủy tiễn phù, liễm khí phù, Thần Hành phù lúc,", clauses[0])
        assertEquals("độ thuần thục thu hoạch được tăng lên 20% ]", clauses[1])

        for (clause in clauses) {
            val words = clause.split(Regex("""\s+""")).filter { it.isNotEmpty() }
            assertTrue("Each packed clause should have at least 6 words: $clause", words.size >= 6)
        }
    }

    @Test
    fun twoWordIsolatedIntroPhrasesAreNeverLeftAlone() {
        val text = "Đương nhiên, hắn cũng sẽ không xem thường chính mình, càng sẽ không đi ghen ghét người khác."
        val clauses = TtsTextSplitter.splitIntoClauses(text)

        for (clause in clauses) {
            val words = clause.split(Regex("""\s+""")).filter { it.isNotEmpty() }
            assertTrue("Clause must not be a lonely 2-word fragment: $clause", words.size >= 4)
        }
    }

    @Test
    fun microClausePackingMergesShortIntroPhrases() {
        val text = "Tuy nhiên, hắn vẫn kiên trì bước tiếp."
        val clauses = TtsTextSplitter.splitIntoClauses(text)

        assertEquals(1, clauses.size)
        assertEquals("Tuy nhiên, hắn vẫn kiên trì bước tiếp.", clauses[0])
    }

    @Test
    fun longRunawaySentenceSplitsByWordBoundary() {
        val runaway = "Một con chim sẻ nhỏ màu nâu đậu trên cành cây bàng trước sân nhà vào một buổi sáng mùa thu trong lành mát mẻ không một gợn mây cao vút trên bầu trời xanh biếc tỏa bóng râm mát rượi khắp cả khu vườn yên bình."
        val clauses = TtsTextSplitter.splitIntoClauses(runaway)

        assertTrue("Expected at least 2 clauses for 40-word sentence", clauses.size >= 2)
        for ((idx, clause) in clauses.withIndex()) {
            val words = clause.split(Regex("""\s+""")).filter { it.isNotEmpty() }
            assertTrue("Clause #$idx word count (${words.size}) must be <= 24", words.size <= 24)
            assertTrue("Clause #$idx length (${clause.length}) must be <= 140", clause.length <= 140)
        }

        // Entire text preserved
        val reassembled = clauses.joinToString(" ")
        assertEquals(runaway, reassembled)
    }
}
