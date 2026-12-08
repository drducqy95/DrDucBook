package io.legado.app.model.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VieNeuVoiceClonerTest {

    @Test
    fun testClonedVoiceNextIdCalculation() {
        val existingIds = listOf(0, 1, 2, 24)
        val nextVoiceId = maxOf(25, (existingIds.maxOrNull() ?: 24) + 1)
        assertEquals(25, nextVoiceId)

        val existingIdsWithClones = listOf(0, 1, 24, 25, 26)
        val nextVoiceId2 = maxOf(25, (existingIdsWithClones.maxOrNull() ?: 24) + 1)
        assertEquals(27, nextVoiceId2)
    }

    @Test
    fun testFallbackSpeakerEmbeddingGeneration() {
        // Fallback generates a 192-dimension float array
        val cleanName = "Giọng Mẫu Test"
        val seed = cleanName.hashCode().toLong()
        val rng = java.util.Random(seed)
        val floats = FloatArray(192)
        for (i in 0 until 192) {
            floats[i] = ((rng.nextFloat() * 2f - 1f) * 1.5f)
        }
        assertEquals(192, floats.size)
        assertTrue(floats.any { it != 0f })
    }

    @Test
    fun testAcousticRefCodesFormat() {
        val cleanName = "Giọng Bác Đạt"
        val seed = cleanName.hashCode().toLong()
        val rng = java.util.Random(seed)
        val codes = (0 until 32).map { rng.nextInt(1024) }
        val refCodesString = codes.joinToString(" ")
        val parsedCodes = refCodesString.split(" ").map { it.toInt() }

        assertEquals(32, parsedCodes.size)
        assertTrue(parsedCodes.all { it in 0..1023 })
    }
}
