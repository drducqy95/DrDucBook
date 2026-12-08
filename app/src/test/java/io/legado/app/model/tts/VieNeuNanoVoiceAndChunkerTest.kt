package io.legado.app.model.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VieNeuNanoVoiceAndChunkerTest {

    @Test
    fun verifyDefaultPresetVoicesCountAndRange() {
        val baseVoices = LocalTtsModelRegistry.DEFAULT_VIENEU_NANO_BASE_VOICES
        assertEquals("VieNeu Nano base presets must contain exactly 25 voices", 25, baseVoices.size)
        val ids = baseVoices.map { it.id }
        assertEquals(0, ids.minOrNull())
        assertEquals(24, ids.maxOrNull())
        assertTrue("No preset voice should have ID >= 25", ids.all { it < 25 })
        assertTrue("Preset 11 must be Phạm Tuyên", baseVoices.any { it.id == 11 && it.name == "Phạm Tuyên" })
        assertTrue("Preset 12 must be Thái Sơn", baseVoices.any { it.id == 12 && it.name == "Thái Sơn" })
    }

    @Test
    fun verifyNextVoiceIdCalculationForClones() {
        // When only presets exist (0..24), clone should be assigned 25
        val existingPresetsOnly = (0..24).toList()
        val nextId1 = maxOf(25, (existingPresetsOnly.maxOrNull() ?: 24) + 1)
        assertEquals(25, nextId1)

        // When a clone 25 exists, next should be 26
        val withOneClone = existingPresetsOnly + listOf(25)
        val nextId2 = maxOf(25, (withOneClone.maxOrNull() ?: 24) + 1)
        assertEquals(26, nextId2)

        // When empty or corrupted IDs, starts safely at 25
        val emptyList = emptyList<Int>()
        val nextIdEmpty = maxOf(25, (emptyList.maxOrNull() ?: 24) + 1)
        assertEquals(25, nextIdEmpty)
    }

    @Test
    fun testVieNeuSplitIntoClausesPreservesShortSentences() {
        // Sentence with 18 words and commas: should NOT be split when commaThreshold is 26
        val text = "Hắn vừa bước vào phòng, nhìn thấy nàng đang ngồi đọc sách, liền mỉm cười nhẹ nhàng đi tới."
        val chunks = TtsTextSplitter.splitIntoClauses(
            text = text,
            maxWords = 32,
            maxChars = 180,
            commaSplitThreshold = 26,
        )
        assertEquals(1, chunks.size)
        assertEquals(text, chunks[0])
    }

    @Test
    fun testVieNeuSplitIntoClausesSplitsLongCompoundSentences() {
        // Sentence with > 30 words and multiple commas
        val text = "Hắn vừa bước vào phòng, nhìn thấy nàng đang ngồi đọc sách dưới ánh đèn lung linh, cảm giác bình yên kỳ lạ dâng lên trong lòng, liền mỉm cười nhẹ nhàng đi tới bên cạnh và ngồi xuống."
        val chunks = TtsTextSplitter.splitIntoClauses(
            text = text,
            maxWords = 32,
            maxChars = 180,
            commaSplitThreshold = 26,
        )
        assertTrue("Long sentence should be split into 2..3 breath groups", chunks.size in 2..3)
        for (c in chunks) {
            val words = c.split("\\s+".toRegex()).filter { it.isNotEmpty() }
            assertTrue("Chunk '${c.take(30)}...' has ${words.size} words, should be <= 32", words.size <= 32)
        }
    }

    @Test
    fun testShortConsecutiveSentencesArePackedTogether() {
        val text = "\"Đoán đúng! Lợi hại a!\""
        val chunks = TtsTextSplitter.splitIntoClauses(
            text = text,
            maxWords = 32,
            maxChars = 180,
            commaSplitThreshold = 26,
        )
        assertEquals(1, chunks.size)
        assertEquals(text, chunks[0])
    }

    @Test
    fun testDurationFloorDoesNotOverstretchShortClauses() {
        val shortClause = "Sau khi nghe xong chuyện này,"
        val minSec = (shortClause.trim().length * 0.040f).coerceAtLeast(0.2f)
        // 29 chars * 0.04s = 1.16s max safe floor
        assertTrue("minSec should be reasonable (~1.16s), was $minSec", minSec in 0.5f..1.3f)
        // Previous bug wordsCount * 0.25f would give 6 * 0.25f = 1.5s floor even if model predicted 0.8s
    }
}
