package io.legado.app.model.tts.piper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CascadingG2pComprehensiveTest {

    private val mockSymbolToId = mapOf(
        "_" to 0,
        "^" to 1,
        "$" to 2,
        " " to 3,
        "a" to 4,
        "b" to 5,
        "c" to 6,
        "d" to 7,
        "e" to 8,
        "i" to 9,
        "k" to 10,
        "l" to 11,
        "m" to 12,
        "n" to 13,
        "o" to 14,
        "p" to 15,
        "r" to 16,
        "s" to 17,
        "t" to 18,
        "u" to 19,
        "v" to 20,
        "x" to 21,
        "z" to 22,
        "ə" to 23,
        "ɛ" to 24,
        "ɔ" to 25,
        "ŋ" to 26,
        "ɲ" to 27,
        "tʰ" to 28,
        "w" to 29,
        "j" to 30,
        "." to 31,
        "," to 32,
    )

    @Test
    fun testPhonemeHarmonizerDirectAndFallback() {
        // Direct match
        assertEquals(4, PiperPhonemeHarmonizer.resolvePhonemeId("a", mockSymbolToId))
        assertEquals(17, PiperPhonemeHarmonizer.resolvePhonemeId("s", mockSymbolToId))

        // English dental 'θ' falls back to 't' (id 18)
        assertEquals(18, PiperPhonemeHarmonizer.resolvePhonemeId("θ", mockSymbolToId))

        // English 'ð' falls back to 'd' (id 7)
        assertEquals(7, PiperPhonemeHarmonizer.resolvePhonemeId("ð", mockSymbolToId))

        // English 'ʃ' (sh) falls back to 's' (id 17)
        assertEquals(17, PiperPhonemeHarmonizer.resolvePhonemeId("ʃ", mockSymbolToId))

        // English vowel 'æ' falls back to 'a' (id 4)
        assertEquals(4, PiperPhonemeHarmonizer.resolvePhonemeId("æ", mockSymbolToId))

        // English vowel 'ʌ' falls back to 'ə' (id 23)
        assertEquals(23, PiperPhonemeHarmonizer.resolvePhonemeId("ʌ", mockSymbolToId))

        // Japanese 'ɕ' falls back to 's' (id 17)
        assertEquals(17, PiperPhonemeHarmonizer.resolvePhonemeId("ɕ", mockSymbolToId))

        // Japanese 'ɸ' falls back to 'f' -> fallback to single char or '_'
        val id = PiperPhonemeHarmonizer.resolvePhonemeId("ɸ", mockSymbolToId)
        assertTrue(id >= 0)
    }

    @Test
    fun testHarmonizePhonemesToIdsNoCrash() {
        val mixedPhones = listOf("θ", "i", "ŋ", "k", "æ", "n", "d", "ɕ", "i", "m", "a")
        val ids = PiperPhonemeHarmonizer.harmonizePhonemesToIds(mixedPhones, mockSymbolToId)
        assertEquals(mixedPhones.size, ids.size)
        assertTrue(ids.all { it >= 0 })
    }

    @Test
    fun testPaddedTokensStructure() {
        val phones = listOf("k", "i", "m")
        val ids = PiperPhonemeHarmonizer.harmonizePhonemesToIds(phones, mockSymbolToId)

        // Simulate textToPaddedTokens interleaving
        val padded = ArrayList<Long>()
        padded.add(1L) // bos
        padded.add(0L) // pad
        for (id in ids) {
            padded.add(id.toLong())
            padded.add(0L) // pad
        }
        padded.add(2L) // eos

        // Expected: [bos(1), pad(0), k(10), pad(0), i(9), pad(0), m(12), pad(0), eos(2)]
        assertEquals(9, padded.size)
        assertEquals(1L, padded[0])
        assertEquals(0L, padded[1])
        assertEquals(10L, padded[2])
        assertEquals(0L, padded[3])
        assertEquals(9L, padded[4])
        assertEquals(0L, padded[5])
        assertEquals(12L, padded[6])
        assertEquals(0L, padded[7])
        assertEquals(2L, padded[8])
    }

    @Test
    fun testLatinSyllabificationForForeignNames() {
        // Japanese anime / light novel character names
        assertEquals(listOf("na", "ru", "to"), CascadingG2pFrontend.syllabifyLatinWord("Naruto"))
        assertEquals(listOf("mi", "na", "to"), CascadingG2pFrontend.syllabifyLatinWord("Minato"))
        assertEquals(listOf("ji", "rai", "ya"), CascadingG2pFrontend.syllabifyLatinWord("Jiraiya"))
        assertEquals(listOf("cha", "kra"), CascadingG2pFrontend.syllabifyLatinWord("Chakra"))
        assertEquals(listOf("ra", "sen", "gan"), CascadingG2pFrontend.syllabifyLatinWord("Rasengan"))
        assertEquals(listOf("ka", "ka", "shi"), CascadingG2pFrontend.syllabifyLatinWord("Kakashi"))
        assertEquals(listOf("sa", "su", "ke"), CascadingG2pFrontend.syllabifyLatinWord("Sasuke"))

        // Western & fantasy names
        assertEquals(listOf("god", "zil", "la"), CascadingG2pFrontend.syllabifyLatinWord("Godzilla"))
        assertEquals(listOf("med", "ve", "dev"), CascadingG2pFrontend.syllabifyLatinWord("Medvedev"))

        // Native Vietnamese words with accents should NOT be split
        assertEquals(listOf("tiếng"), CascadingG2pFrontend.syllabifyLatinWord("tiếng"))
        assertEquals(listOf("người"), CascadingG2pFrontend.syllabifyLatinWord("người"))
        assertEquals(listOf("được"), CascadingG2pFrontend.syllabifyLatinWord("được"))
    }

    @Test
    fun testVietnameseLinguisticEnginePhonology() {
        val frontend = CascadingG2pFrontend()

        // Medial glide w + rhyme
        assertEquals(listOf("h", "w", "a", "2", "ŋ"), frontend.phonemizeSyllable("hoàng", false))
        assertEquals(listOf("t", "w", "a", "2", "n"), frontend.phonemizeSyllable("toàn", false))
        assertEquals(listOf("l", "w", "a", "6", "n"), frontend.phonemizeSyllable("loạn", false))
        assertEquals(listOf("ʈ", "w", "i", "ə", "6", "n"), frontend.phonemizeSyllable("truyện", false))

        // Diphthongs and triphthongs with semivowels (Tone AFTER off-glide j/w per eSpeak-NG rules)
        assertEquals(listOf("ŋ", "ɯ", "ə", "j", "2"), frontend.phonemizeSyllable("người", false))
        assertEquals(listOf("d", "ə", "w", "2"), frontend.phonemizeSyllable("đầu", false))
        assertEquals(listOf("ʈ", "i", "ə", "w", "6"), frontend.phonemizeSyllable("triệu", false))
        assertEquals(listOf("m", "a", "j", "2"), frontend.phonemizeSyllable("mày", false))
        assertEquals(listOf("t", "ʰ", "ə", "j", "3"), frontend.phonemizeSyllable("thấy", false))

        // Consonant codas (Tone BEFORE consonant coda)
        assertEquals(listOf("t", "i", "ə", "3", "ŋ"), frontend.phonemizeSyllable("tiếng", false))
        assertEquals(listOf("t", "ʰ", "ə", "6", "t"), frontend.phonemizeSyllable("thật", false))
        assertEquals(listOf("d", "ɯ", "ə", "6", "k"), frontend.phonemizeSyllable("được", false))
    }

    @Test
    fun testForeignProperNamesPhonology() {
        val frontend = CascadingG2pFrontend()

        // Japanese names
        assertEquals(listOf("n", "a", "1", " ", "r", "u", "1", " ", "t", "o", "1"), frontend.phonemizeWord("Naruto"))
        assertEquals(listOf("m", "i", "1", " ", "n", "a", "1", " ", "t", "o", "1"), frontend.phonemizeWord("Minato"))
        assertEquals(listOf("s", "a", "1", " ", "s", "u", "1", " ", "k", "e", "1"), frontend.phonemizeWord("Sasuke"))
        assertEquals(listOf("z", "i", "1", " ", "r", "a", "j", "1", " ", "j", "a", "1"), frontend.phonemizeWord("Jiraiya"))
        assertEquals(listOf("k", "o", "1", " ", "n", "a", "1", "n"), frontend.phonemizeWord("Konan"))
        assertEquals(listOf("n", "a", "1", " ", "g", "a", "1", " ", "t", "o", "1"), frontend.phonemizeWord("Nagato"))

        // Monosyllabic foreign names & terms
        assertEquals(listOf("p", "e", "1", "n"), frontend.phonemizeWord("Pain"))
        assertEquals(listOf("d", "a", "1", "n"), frontend.phonemizeWord("Dan"))

        // Hard consonants and stop codas with tone 3 law
        assertEquals(listOf("m", "a", "1", " ", "d", "a", "1", " ", "r", "a", "1"), frontend.phonemizeWord("Madara"))
        assertEquals(listOf("g", "o", "3", "t", " ", "z", "i", "1", "l", " ", "l", "a", "1"), frontend.phonemizeWord("Godzilla"))
        assertEquals(listOf("m", "e", "3", "t", " ", "v", "e", "1", " ", "d", "e", "3", "p"), frontend.phonemizeWord("Medvedev"))
    }
}
