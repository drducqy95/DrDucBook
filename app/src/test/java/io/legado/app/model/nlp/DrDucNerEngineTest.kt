package io.legado.app.model.nlp

import io.legado.app.domain.model.EntityCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class DrDucNerEngineTest {

    private val sampleVocab = """
        [PAD]
        [UNK]
        [CLS]
        [SEP]
        [MASK]
        萧
        炎
        在
        乌
        坦
        城
        拜
        药
        老
        为
        师
        修
        炼
        斗
        气
        和
        玄
        重
        尺
    """.trimIndent()

    @Test
    fun testNerLabelsMapping() {
        assertEquals(19, DrDucNerOnnxEngine.LABELS.size)
        assertEquals("O", DrDucNerOnnxEngine.LABELS[0])
        assertEquals("B-PER", DrDucNerOnnxEngine.LABELS[1])
        assertEquals("I-PER", DrDucNerOnnxEngine.LABELS[2])
        assertEquals("B-FOR", DrDucNerOnnxEngine.LABELS[3])
        assertEquals("I-FOR", DrDucNerOnnxEngine.LABELS[4])
        assertEquals("B-FAC", DrDucNerOnnxEngine.LABELS[5])
        assertEquals("I-FAC", DrDucNerOnnxEngine.LABELS[6])
        assertEquals("B-LOC", DrDucNerOnnxEngine.LABELS[7])
        assertEquals("I-LOC", DrDucNerOnnxEngine.LABELS[8])
        assertEquals("B-RLM", DrDucNerOnnxEngine.LABELS[9])
        assertEquals("I-RLM", DrDucNerOnnxEngine.LABELS[10])
        assertEquals("B-SKI", DrDucNerOnnxEngine.LABELS[11])
        assertEquals("I-SKI", DrDucNerOnnxEngine.LABELS[12])
        assertEquals("B-ART", DrDucNerOnnxEngine.LABELS[13])
        assertEquals("I-ART", DrDucNerOnnxEngine.LABELS[14])
        assertEquals("B-ITM", DrDucNerOnnxEngine.LABELS[15])
        assertEquals("I-ITM", DrDucNerOnnxEngine.LABELS[16])
        assertEquals("B-TRM", DrDucNerOnnxEngine.LABELS[17])
        assertEquals("I-TRM", DrDucNerOnnxEngine.LABELS[18])
    }

    @Test
    fun testTokenizerOffsetsForNovelText() {
        val tokenizer = BertWordPieceTokenizer.load(ByteArrayInputStream(sampleVocab.toByteArray()))
        val text = "萧炎在乌坦城"
        val encoded = tokenizer.encode(text = text, maxSeqLen = 64)

        // Kiểm tra [CLS] và [SEP]
        assertEquals(tokenizer.clsId, encoded.inputIds[0])
        assertEquals(6, encoded.textTokenOffsets.size)

        // Offset token 0: "萧" [0, 1)
        val offset0 = encoded.textTokenOffsets[0]
        assertEquals(0, offset0.first)
        assertEquals(1, offset0.second)
        assertEquals("萧", text.substring(offset0.first, offset0.second))

        // Offset token 1: "炎" [1, 2)
        val offset1 = encoded.textTokenOffsets[1]
        assertEquals(1, offset1.first)
        assertEquals(2, offset1.second)
        assertEquals("炎", text.substring(offset1.first, offset1.second))

        // Reconstruct "萧炎"
        val reconstructedPerson = text.substring(offset0.first, offset1.second)
        assertEquals("萧炎", reconstructedPerson)
    }

    @Test
    fun testEntityCategoryCharacteristics() {
        val personCat = EntityCategory.PERSON
        assertTrue(personCat.isCharacter)
        assertEquals("person", personCat.code)

        val realmCat = EntityCategory.REALM
        assertFalse(realmCat.isCharacter)
        assertEquals("realm", realmCat.code)

        val artifactCat = EntityCategory.WEAPON_ARTIFACT
        assertFalse(artifactCat.isCharacter)
        assertEquals("artifact", artifactCat.code)

        val skillCat = EntityCategory.SKILL
        assertFalse(skillCat.isCharacter)
        assertEquals("skill", skillCat.code)
    }
}
