package io.legado.app.model.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VieNeuTextIntegrityTest {

    @Test
    fun testDialogueWithQuotesIntegrity() {
        val paragraph = "　　\"Đúng vậy a, bằng vào Ennis trấn đã bị dẫn đi một nhóm lớn Zombie chuyện này, ta kỳ thật đều không ngại đi Ennis bên trong đi dạo, cho chúng ta tương lai nhất định khởi xướng thăm dò hành động tích lũy kinh nghiệm.\""
        val chunks = TtsTextSplitter.splitIntoChunks(paragraph, maxChars = 220)

        // Phải giữ nguyên từ và dấu ngoặc kép không bị xé lẻ
        val joined = chunks.joinToString(" ")
        val origWords = paragraph.trim().split(Regex("\\s+"))
        val joinedWords = joined.trim().split(Regex("\\s+"))

        // Số từ không được suy giảm
        assertEquals("Số lượng từ phải được bảo toàn trọn vẹn", origWords.size, joinedWords.size)
        assertEquals("Chữ đầu tiên phải giữ nguyên ngoặc kép và chữ", origWords.first(), joinedWords.first())
        assertEquals("Chữ cuối cùng phải giữ nguyên dấu câu và ngoặc kép", origWords.last(), joinedWords.last())
    }

    @Test
    fun testShortClausesDoNotOrphanQuotes() {
        val text = "\"Đi, Eugene, để William tự suy nghĩ một chút.\""
        val chunks = TtsTextSplitter.splitIntoChunks(text, maxChars = 220)
        assertEquals("Đoạn ngắn phải nằm trọn trong 1 chunk", 1, chunks.size)
        assertEquals(text, chunks.first())
    }

    @Test
    fun testPhonemizerRetainsDialogueAndPunctuation() {
        val input = "\"Kỳ thật chúng ta thật nên đi Ennis đi dạo, dù sao Ennis Zombie đã bị dẫn đi một nhóm lớn!\""
        val phonemes = VieNeuPhonemizer.phonemize(input)

        // Không được rỗng
        assertTrue("Chuỗi ngữ âm không được rỗng", phonemes.isNotBlank())
        // Dấu chấm than phải tồn tại
        assertTrue("Dấu chấm than phải được bảo tồn", phonemes.contains("!"))
        // Phải có dấu phẩy ngắt vế
        assertTrue("Dấu phẩy phải được bảo tồn", phonemes.contains(","))
        // Kiểm tra phiên âm của từ đầu 'Kỳ' -> kˈi2
        assertTrue("Từ đầu tiên 'Kỳ' phải được phiên âm đúng", phonemes.contains("kˈi2"))
    }

    @Test
    fun testUnvoicedConsonantsAtSentenceStart() {
        val sentence = "Thân cao thể trọng sáu mươi cân khi hắn thở dài."
        val phonemes = VieNeuPhonemizer.phonemize(sentence)
        // Thân -> tˈən, thể -> tˈe4
        assertTrue("Thân phải chứa phụ âm t và thanh ngang", phonemes.contains("tˈə"))
        // sáu -> sˈaɜw
        assertTrue("sáu phải chứa phụ âm s và sắc", phonemes.contains("sˈaɜw"))
        // khi -> xˌi (Sea-G2P function word uses secondary stress ˌ)
        assertTrue("khi phải chứa phụ âm x", phonemes.contains("xˌi") || phonemes.contains("xˈi"))
    }
}
