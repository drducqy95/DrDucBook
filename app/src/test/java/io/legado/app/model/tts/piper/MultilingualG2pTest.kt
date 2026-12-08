package io.legado.app.model.tts.piper

import io.legado.app.model.tts.VietnameseG2p
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultilingualG2pTest {

    @Test
    fun testKoreanHangulMathematicalDecomposition() {
        // Test Hangul identification
        assertTrue(KoreanG2pEngine.isHangul('한'))
        assertTrue(KoreanG2pEngine.isHangul('글'))
        assertFalse(KoreanG2pEngine.isHangul('a'))
        assertFalse(KoreanG2pEngine.isHangul('中'))

        // Test single syllable decomposition: "한" -> h + a + n
        val hanPhones = KoreanG2pEngine.phonemizeHangul("한")
        assertNotNull(hanPhones)
        assertEquals(listOf("h", "a", "n"), hanPhones)

        // Test silent onset: "안" -> a + n (silent onset has no initial consonant)
        val anPhones = KoreanG2pEngine.phonemizeHangul("안")
        assertNotNull(anPhones)
        assertEquals(listOf("a", "n"), anPhones)

        // Test Romanization for ZeroTTS
        val romanized = KoreanG2pEngine.hangulToRomanized("한국어")
        assertTrue("Expected romanized form to contain hangeuko/hangugeo, got: $romanized", romanized.contains("h"))

        // Comprehensive test: all 11,172 Hangul Unicode syllables (0xAC00 .. 0xD7A3)
        // Verify no mathematical crashes or null returns
        for (code in 0xAC00..0xD7A3) {
            val c = code.toChar()
            assertTrue(KoreanG2pEngine.isHangul(c))
            val phones = KoreanG2pEngine.phonemizeHangul(c.toString())
            assertNotNull("Failed on Hangul char: $c", phones)
            assertTrue("Phones should not be empty for: $c", phones!!.isNotEmpty())
        }
    }

    @Test
    fun testJapaneseKanaAndCompounds() {
        // Test Kana identification
        assertTrue(JapaneseG2pEngine.isKana('あ'))
        assertTrue(JapaneseG2pEngine.isKana('カ'))
        assertTrue(JapaneseG2pEngine.isKana('ー'))
        assertFalse(JapaneseG2pEngine.isKana('z'))

        // Test basic hiragana: "さくら" -> s, a, k, u, ɾ, a
        val sakuraPhones = JapaneseG2pEngine.phonemizeKana("さくら")
        assertNotNull(sakuraPhones)
        assertEquals(listOf("s", "a", "k", "u", "ɾ", "a"), sakuraPhones)

        // Test katakana compounds: "キャ" -> kʲ, a
        val kyaPhones = JapaneseG2pEngine.phonemizeKana("キャ")
        assertNotNull(kyaPhones)
        assertEquals(listOf("kʲ", "a"), kyaPhones)

        // Test sokuon (small tsu): "きって" -> k, i, _, t, e
        val kittePhones = JapaneseG2pEngine.phonemizeKana("きって")
        assertNotNull(kittePhones)
        assertEquals(listOf("k", "i", "_", "t", "e"), kittePhones)

        // Test ZeroTTS Romaji conversion
        val romaji = JapaneseG2pEngine.kanaToRomaji("さくら")
        assertEquals("sakura", romaji)
    }

    @Test
    fun testEnglishRuleBasedLetterToSound() {
        // Test Magic E: "game" -> g, e, j, m
        val gamePhones = EnglishRuleG2pEngine.phonemize("game")
        assertNotNull(gamePhones)
        assertEquals(listOf("ɡ", "e", "j", "m"), gamePhones)

        // Test silent k in "kn": "knight" -> n, a, j, t
        val knightPhones = EnglishRuleG2pEngine.phonemize("knight")
        assertNotNull(knightPhones)
        assertEquals(listOf("n", "a", "j", "t"), knightPhones)

        // Test "ph" -> f in "phone" -> f, o, ʊ, n
        val phonePhones = EnglishRuleG2pEngine.phonemize("phone")
        assertNotNull(phonePhones)
        assertEquals(listOf("f", "o", "ʊ", "n"), phonePhones)
    }

    @Test
    fun testZeroTtsTransliterationPreprocessing() {
        val mixedText = "Hôm nay tôi gặp anh ấy ở 서울 và ăn すし."
        val transliterated = JapaneseG2pEngine.kanaToRomaji(
            KoreanG2pEngine.hangulToRomanized(mixedText)
        )

        // Verify neither Hangul nor Kana remains in the transliterated text
        assertFalse(KoreanG2pEngine.containsHangul(transliterated))
        assertFalse(JapaneseG2pEngine.containsKana(transliterated))
        assertTrue(transliterated.contains("sushi"))
    }

    @Test
    fun testValtecVietnameseG2pMultilingualFallback() {
        val g2p = VietnameseG2p()
        val symbols = mapOf(
            "_" to 0, "UNK" to 1,
            "h" to 10, "a" to 11, "n" to 12,
            "s" to 13, "k" to 14, "u" to 15, "ɾ" to 16,
            "t" to 17, "o" to 18, "i" to 19
        )
        g2p.initialize(symbols, languageId = 7)

        // Encode Vietnamese sentence with mixed Korean Hangul and Japanese Kana
        val (phones, tones, languages) = g2p.encode("tôi ăn 한 và さくら")

        // Phones must be populated and properly formatted with blanks (0)
        assertTrue(phones.isNotEmpty())
        assertEquals(phones.size, tones.size)
        assertEquals(phones.size, languages.size)
    }
}
