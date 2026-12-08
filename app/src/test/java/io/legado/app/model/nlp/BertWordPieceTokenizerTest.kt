package io.legado.app.model.nlp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class BertWordPieceTokenizerTest {

    private val sampleVocab = """
        [PAD]
        [UNK]
        [CLS]
        [SEP]
        [MASK]
        人
        物
        势
        力
        萧
        炎
        药
        老
        纳
        兰
        嫣
        然
        师
        徒
        的
        深
        吸
        了
        一
        口
        气
    """.trimIndent()

    @Test
    fun testBertWordPieceTokenizerEncoding() {
        val tokenizer = BertWordPieceTokenizer.load(ByteArrayInputStream(sampleVocab.toByteArray()))

        val text = "萧炎深吸了一口气"
        val encoded = tokenizer.encode(text, maxSeqLen = 64)

        // inputIds: [CLS] 萧 炎 深 吸 了 一 口 气 [SEP]
        assertEquals(tokenizer.clsId, encoded.inputIds[0])
        assertEquals("萧", sampleVocab.lines()[encoded.inputIds[1].toInt()])
        assertEquals("炎", sampleVocab.lines()[encoded.inputIds[2].toInt()])
        assertEquals(tokenizer.sepId, encoded.inputIds.last())

        // tokenTypeIds: all 0 for single sentence
        assertEquals(0L, encoded.tokenTypeIds[0])
        assertEquals(0L, encoded.tokenTypeIds[1])

        // Text offsets
        assertEquals(8, encoded.textTokenOffsets.size)
        val firstOffset = encoded.textTokenOffsets[0]
        assertEquals(0, firstOffset.first)
        assertEquals(1, firstOffset.second)
        assertEquals("萧", text.substring(firstOffset.first, firstOffset.second))

        val secondOffset = encoded.textTokenOffsets[1]
        assertEquals(1, secondOffset.first)
        assertEquals(2, secondOffset.second)
        assertEquals("炎", text.substring(secondOffset.first, secondOffset.second))
    }

    @Test
    fun testSpanOffsetsReconstruction() {
        val tokenizer = BertWordPieceTokenizer.load(ByteArrayInputStream(sampleVocab.toByteArray()))
        val text = "萧炎深吸了一口气"
        val encoded = tokenizer.encode(text)

        // Phục hồi span thực thể từ offsets
        val startTokenIdx = 0
        val endTokenIdx = 1

        val startChar = encoded.textTokenOffsets[startTokenIdx].first
        val endChar = encoded.textTokenOffsets[endTokenIdx].second

        val extractedName = text.substring(startChar, endChar)
        assertEquals("萧炎", extractedName)
    }

    @Test
    fun testPairEncoding() {
        val tokenizer = BertWordPieceTokenizer.load(ByteArrayInputStream(sampleVocab.toByteArray()))
        val head = "萧炎"
        val prompt = "${head}的师徒"
        val text = "药老在一旁微笑"

        val encoded = tokenizer.encodePair(prompt, text)
        assertNotNull(encoded)
        assertEquals(tokenizer.clsId, encoded.inputIds[0])
        assertTrue(encoded.inputIds.contains(tokenizer.sepId))
    }
}
