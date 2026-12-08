package io.legado.app.model.tts.piper

/**
 * Rule-based Grapheme-to-Phoneme (Letter-to-Sound) Engine for English.
 *
 * Provides natural IPA pronunciation for novel character names, compound words,
 * and fantasy/gaming terms not present in the static lexicon.
 */
object EnglishRuleG2pEngine {

    private val SUFFIX_RULES = listOf(
        "tion" to listOf("ʃ", "ə", "n"),
        "sion" to listOf("ʒ", "ə", "n"),
        "ment" to listOf("m", "ə", "n", "t"),
        "ness" to listOf("n", "ə", "s"),
        "able" to listOf("ə", "b", "ə", "l"),
        "ible" to listOf("ə", "b", "ə", "l"),
        "less" to listOf("l", "ə", "s"),
        "ful" to listOf("f", "ʊ", "l"),
        "ing" to listOf("i", "ŋ"),
        "ed" to listOf("d"),
        "ly" to listOf("l", "i"),
        "er" to listOf("ər"),
        "or" to listOf("ər"),
        "est" to listOf("ə", "s", "t"),
    )

    private val DIGRAPHS = listOf(
        "ight" to listOf("a", "j", "t"),
        "eigh" to listOf("e", "j"),
        "tch" to listOf("tʃ"),
        "sch" to listOf("ʃ"),
        "th" to listOf("θ"),
        "sh" to listOf("ʃ"),
        "ch" to listOf("tʃ"),
        "ph" to listOf("f"),
        "wh" to listOf("w"),
        "ck" to listOf("k"),
        "ng" to listOf("ŋ"),
        "qu" to listOf("k", "w"),
        "wr" to listOf("r"),
        "kn" to listOf("n"),
        "ee" to listOf("i"),
        "ea" to listOf("i"),
        "oo" to listOf("u"),
        "ai" to listOf("e", "j"),
        "ay" to listOf("e", "j"),
        "oa" to listOf("o", "ʊ"),
        "ou" to listOf("a", "ʊ"),
        "ow" to listOf("a", "ʊ"),
        "oi" to listOf("ɔ", "j"),
        "oy" to listOf("ɔ", "j"),
        "au" to listOf("ɔ"),
        "aw" to listOf("ɔ"),
        "ar" to listOf("ɑ", "r"),
        "er" to listOf("ɜ", "r"),
        "ir" to listOf("ɜ", "r"),
        "ur" to listOf("ɜ", "r"),
        "or" to listOf("ɔ", "r"),
    )

    private val SINGLE_CONSONANTS = mapOf(
        'b' to listOf("b"), 'c' to listOf("k"), 'd' to listOf("d"),
        'f' to listOf("f"), 'g' to listOf("ɡ"), 'h' to listOf("h"),
        'j' to listOf("dʒ"), 'k' to listOf("k"), 'l' to listOf("l"),
        'm' to listOf("m"), 'n' to listOf("n"), 'p' to listOf("p"),
        'q' to listOf("k"), 'r' to listOf("r"), 's' to listOf("s"),
        't' to listOf("t"), 'v' to listOf("v"), 'w' to listOf("w"),
        'x' to listOf("k", "s"), 'z' to listOf("z"),
    )

    private val SHORT_VOWELS = mapOf(
        'a' to listOf("æ"),
        'e' to listOf("ɛ"),
        'i' to listOf("i"),
        'o' to listOf("ɑ"),
        'u' to listOf("ʌ"),
        'y' to listOf("a", "j"),
    )

    private val LONG_VOWELS = mapOf(
        'a' to listOf("e", "j"),
        'e' to listOf("i"),
        'i' to listOf("a", "j"),
        'o' to listOf("o", "ʊ"),
        'u' to listOf("u"),
        'y' to listOf("a", "j"),
    )

    fun phonemize(word: String): List<String>? {
        val clean = word.lowercase().trim()
        if (clean.isEmpty() || !clean.all { it in 'a'..'z' }) return null

        // 1. Check Magic E pattern at end of word (e.g. blade, strike, stone, cute)
        if (clean.length >= 4 && clean.endsWith("e")) {
            val base = clean.dropLast(1)
            val penultChar = base.last()
            val antepenultChar = base.dropLast(1).lastOrNull()
            if (penultChar !in "aeiouy" && antepenultChar != null && antepenultChar in "aeiouy") {
                val prefix = base.dropLast(2)
                val prefixPhones = if (prefix.isNotEmpty()) phonemizeChunk(prefix) else emptyList()
                val longVowel = LONG_VOWELS[antepenultChar] ?: listOf("ə")
                val consonantPhone = SINGLE_CONSONANTS[penultChar] ?: listOf("t")
                return prefixPhones + longVowel + consonantPhone
            }
        }

        // 2. Check suffix stripping
        for ((suffix, suffixPhones) in SUFFIX_RULES) {
            if (clean.endsWith(suffix) && clean.length > suffix.length + 1) {
                val stem = clean.substring(0, clean.length - suffix.length)
                val stemPhones = phonemizeChunk(stem)
                return stemPhones + suffixPhones
            }
        }

        // 3. Fallback to chunk rule-based decomposition
        return phonemizeChunk(clean)
    }

    private fun phonemizeChunk(text: String): List<String> {
        val result = mutableListOf<String>()
        var i = 0
        while (i < text.length) {
            // Check digraphs (len 4 downTo 2)
            var matched = false
            for ((digraph, phones) in DIGRAPHS) {
                if (text.startsWith(digraph, i)) {
                    result.addAll(phones)
                    i += digraph.length
                    matched = true
                    break
                }
            }
            if (matched) continue

            val char = text[i]
            val cons = SINGLE_CONSONANTS[char]
            if (cons != null) {
                result.addAll(cons)
            } else {
                val vow = SHORT_VOWELS[char] ?: listOf("ə")
                result.addAll(vow)
            }
            i++
        }
        return result
    }
}
