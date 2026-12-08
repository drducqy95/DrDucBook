package io.legado.app.model.tts.piper

/**
 * Dual-layer phonetic harmonizer for Piper and Valtec acoustic models.
 *
 * Ensures that foreign IPA phonemes from English, French, German, Italian,
 * Japanese (Hepburn Romaji), and Korean (CJK) are smoothly adapted into the
 * target model's symbol vocabulary (phoneme_id_map) without emitting UNK tokens
 * or causing silent skips.
 */
object PiperPhonemeHarmonizer {

    private val PHONETIC_FALLBACK_MAP = mapOf(
        // English / Germanic Dental & Fricatives
        "θ" to "t",
        "ð" to "d",
        "ʃ" to "s",
        "ʒ" to "z",
        "tʃ" to "c",
        "dʒ" to "z",
        // Japanese Morae & Affricates
        "tɕ" to "c",
        "tɕʰ" to "c",
        "dʑ" to "z",
        "ɕ" to "s",
        "ɸ" to "f",
        "ç" to "h",
        "ɾ" to "r",
        "ɾʲ" to "r",
        "ts" to "s",
        "kʲ" to "k",
        "mʲ" to "m",
        "bʲ" to "b",
        "pʲ" to "p",
        "ɡʲ" to "k",
        // Voiced velar plosive
        "ɡ" to "k",
        "g" to "k",
        // Foreign & English Vowels
        "æ" to "a",
        "ʌ" to "ə",
        "ɑ" to "a",
        "ɒ" to "ɔ",
        "ʊ" to "u",
        "ɜ" to "ə",
        "ə" to "ə",
        "ø" to "e",
        "y" to "i",
        "œ" to "ɛ",
        // Long vowels
        "aː" to "a",
        "iː" to "i",
        "uː" to "u",
        "eː" to "e",
        "oː" to "o",
        "ɔː" to "ɔ",
        // Korean specific
        "ɯ" to "u",
        "pʰ" to "p",
        "tʰ" to "t",
        "kʰ" to "k",
        // French uvular r
        "ʁ" to "r",
        "ʀ" to "r",
    )

    /**
     * Resolves an IPA phoneme symbol into a valid token ID in the model's vocabulary.
     * 1. Checks exact match in [symbolToId].
     * 2. Checks fallback phonetic adaptation in [PHONETIC_FALLBACK_MAP].
     * 3. Falls back to base character or silence token (0) instead of throwing UNK.
     */
    fun resolvePhonemeId(
        phoneme: String,
        symbolToId: Map<String, Int>,
        defaultFallbackId: Int = 0,
    ): Int {
        // 1. Direct match
        symbolToId[phoneme]?.let { return it }

        // 2. Fallback adaptation
        val adapted = PHONETIC_FALLBACK_MAP[phoneme]
        if (adapted != null) {
            symbolToId[adapted]?.let { return it }
        }

        // 3. Normalized single character check
        if (phoneme.length > 1) {
            val firstChar = phoneme.first().toString()
            symbolToId[firstChar]?.let { return it }
        }

        // 4. Default safe fallback (silence/blank)
        return symbolToId["_"] ?: defaultFallbackId
    }

    /**
     * Maps a list of raw IPA phonemes to a list of integer token IDs using the target model's map.
     */
    fun harmonizePhonemesToIds(
        phonemes: List<String>,
        symbolToId: Map<String, Int>,
    ): List<Int> {
        val result = ArrayList<Int>(phonemes.size)
        for (phone in phonemes) {
            if (phone.isEmpty()) continue
            if (phone.all { it.isDigit() } && !symbolToId.containsKey(phone)) {
                continue
            }
            val id = resolvePhonemeId(phone, symbolToId)
            result.add(id)
        }
        return result
    }
}
