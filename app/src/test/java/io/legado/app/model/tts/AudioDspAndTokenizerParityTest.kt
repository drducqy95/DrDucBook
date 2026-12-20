package io.legado.app.model.tts

import io.legado.app.model.audiobook.AudiobookEncoder
import io.legado.app.model.nlp.BertWordPieceTokenizer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class AudioDspAndTokenizerParityTest {

    @Test
    fun melSpectrogramMatchesKotlinReferenceWithinTolerance() {
        val sampleRate = 16000
        val samples = FloatArray(3200) { i ->
            (0.6 * sin(2.0 * PI * 440.0 * i / sampleRate) +
                0.3 * sin(2.0 * PI * 1000.0 * i / sampleRate)).toFloat()
        }

        val ktMel = AudioFeatureExtractor.computeMelSpectrogramKotlin(samples, sampleRate)
        val activeMel = AudioFeatureExtractor.computeMelSpectrogram(samples, sampleRate)

        assertEquals(ktMel.numFrames, activeMel.numFrames)
        assertEquals(ktMel.nMels, activeMel.nMels)
        assertEquals(ktMel.melData.size, activeMel.melData.size)

        var maxDiff = 0f
        for (i in ktMel.melData.indices) {
            val diff = abs(ktMel.melData[i] - activeMel.melData[i])
            if (diff > maxDiff) maxDiff = diff
        }
        // Host Rust f32 FFT/log vs Kotlin Double trig/log differs by ~1.32e-4f across 80 Mel bins.
        assertTrue("Max Mel diff $maxDiff exceeds 2e-4f", maxDiff < 2e-4f)

        val emptyMel = AudioFeatureExtractor.computeMelSpectrogram(FloatArray(0), sampleRate)
        assertEquals(1, emptyMel.numFrames)
        assertEquals(80, emptyMel.melData.size)
    }

    @Test
    fun audiobookPcmNormalizationAndWavHeaderMatchParity() {
        val samples = floatArrayOf(0.0f, 0.5f, -0.5f, 2.0f, -2.0f, Float.NaN)
        val ktShorts = AudiobookEncoder.normalizePcmToShortsKotlin(samples)
        assertEquals(8191.toShort(), ktShorts[1])
        assertEquals(0.toShort(), ktShorts[5])
        val activeShorts = AudiobookEncoder.normalizePcmToShorts(samples)
        assertArrayEquals(ktShorts, activeShorts)

        val ktBytes = AudiobookEncoder.normalizePcmToLeBytesKotlin(samples)
        val activeBytes = AudiobookEncoder.normalizePcmToLeBytes(samples)
        assertArrayEquals(ktBytes, activeBytes)

        val wavFile = File.createTempFile("audiobook_pcm_parity_", ".wav")
        try {
            AudiobookEncoder.encodeToWav(floatArrayOf(0f, 0.25f, -0.25f, 1.5f), 24000, wavFile)
            val all = wavFile.readBytes()
            assertEquals(44 + 8, all.size)
            assertEquals("RIFF", String(all, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(all, 8, 4, Charsets.US_ASCII))
            val rate = ByteBuffer.wrap(all, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int
            assertEquals(24000, rate)
        } finally {
            wavFile.delete()
        }
    }

    @Test
    fun zeroTtsBpeTokenizerMatchesKotlinReferenceAndHandlesNfc() {
        val tokenizerJson = """
            {
              "model": {
                "vocab": {
                  "<unk>": 8,
                  "x": 10,
                  "i": 11,
                  "n": 12,
                  "xi": 20,
                  "xin": 21,
                  " ": 30,
                  "!": 31,
                  "c": 40,
                  "h": 41,
                  "à": 42,
                  "o": 43,
                  "ch": 44,
                  "chà": 45,
                  "chào": 46
                },
                "merges": [
                  ["x", "i"],
                  ["xi", "n"],
                  ["c", "h"],
                  "ch à",
                  "chà o"
                ]
              }
            }
        """.trimIndent()

        ZeroTtsBpeTokenizer.fromJsonString(tokenizerJson).use { tok ->
            // Decomposed 'a' + combining grave '\u0300' should normalize to NFC 'à' -> "chào" (46)
            val decomposedInput = "  xin   cha\u0300o !  "
            val ktIds = tok.encodeKotlin(decomposedInput, maxLength = 64)
            val activeIds = tok.encode(decomposedInput, maxLength = 64)

            assertArrayEquals(ktIds, activeIds)
            assertArrayEquals(longArrayOf(1L, 21L, 30L, 46L, 30L, 31L, 2L), activeIds)
        }
    }

    @Test
    fun bertWordPieceTokenizerMatchesKotlinOffsetsIncludingSurrogates() {
        val vocab = "[PAD]\n[UNK]\n[CLS]\n[SEP]\n[MASK]\n萧\n炎\nhello\n师\n徒\n"
        BertWordPieceTokenizer.load(ByteArrayInputStream(vocab.toByteArray())).use { tok ->
            val surrogatePrefix = "\uD840\uDC00" // CJK Ext-B (2 UTF-16 code units)
            val text = "${surrogatePrefix}萧炎 Hello"
            val ktSingle = tok.encodeKotlin(text, maxSeqLen = 64)
            val activeSingle = tok.encode(text, maxSeqLen = 64)

            assertArrayEquals(ktSingle.inputIds, activeSingle.inputIds)
            assertArrayEquals(ktSingle.tokenTypeIds, activeSingle.tokenTypeIds)
            assertArrayEquals(ktSingle.attentionMask, activeSingle.attentionMask)
            assertEquals(ktSingle.textTokenOffsets, activeSingle.textTokenOffsets)
            assertEquals("萧炎", text.substring(activeSingle.textTokenOffsets[1].first, activeSingle.textTokenOffsets[2].second))

            val ktPair = tok.encodePairKotlin("萧炎师徒", text, maxSeqLen = 64)
            val activePair = tok.encodePair("萧炎师徒", text, maxSeqLen = 64)
            assertArrayEquals(ktPair.inputIds, activePair.inputIds)
            assertArrayEquals(ktPair.tokenTypeIds, activePair.tokenTypeIds)
            assertEquals(ktPair.promptLength, activePair.promptLength)
            assertEquals(ktPair.textTokenOffsets, activePair.textTokenOffsets)
        }
    }

    @Test
    fun vieNeuPhonemizerRuleFallbackMatchesKotlinReference() {
        val samples = listOf(
            "Chương 1: Liên tục [cười] Tăng 10% tỷ lệ 1/14.",
            "Chuyện gì... thế? Thuở bé chơi FLAG cùng BOSS ở công ty EXP.",
            "Hokage Jin Uchiha!",
        )
        for (sample in samples) {
            val ktOut = VieNeuPhonemizer.phonemizeRuleBasedKotlin(sample)
            val activeOut = VieNeuPhonemizer.phonemize(sample, dictFile = null)
            assertEquals(ktOut, activeOut)
            assertTrue("Must not emit secondary stress ˌ", !activeOut.contains('ˌ'))
        }
    }
}
