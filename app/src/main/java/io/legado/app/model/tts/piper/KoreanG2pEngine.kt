package io.legado.app.model.tts.piper

/**
 * Mathematical Korean Hangul G2P Engine.
 *
 * Algorithmically decomposes all 11,172 Korean syllables (U+AC00 to U+D7A3)
 * into Choseong (initial), Jungseong (vowel), and Jongseong (final batchim) IPA phonemes
 * with 0MB asset overhead.
 */
object KoreanG2pEngine {

    private const val HANGUL_BASE = 0xAC00
    private const val HANGUL_LAST = 0xD7A3

    // 19 Initial consonants (Choseong)
    private val CHOSEONG_IPA = listOf(
        listOf("k"),       // ㄱ
        listOf("k"),       // ㄲ
        listOf("n"),       // ㄴ
        listOf("t"),       // ㄷ
        listOf("t"),       // ㄸ
        listOf("ɾ"),       // ㄹ
        listOf("m"),       // ㅁ
        listOf("p"),       // ㅂ
        listOf("p"),       // ㅃ
        listOf("s"),       // ㅅ
        listOf("s"),       // ㅆ
        emptyList(),       // ㅇ (silent in onset)
        listOf("tɕ"),      // ㅈ
        listOf("tɕ"),      // ㅉ
        listOf("tɕʰ"),     // ㅊ
        listOf("kʰ"),      // ㅋ
        listOf("tʰ"),      // ㅌ
        listOf("pʰ"),      // ㅍ
        listOf("h"),       // ㅎ
    )

    // 21 Vowels (Jungseong)
    private val JUNGSEONG_IPA = listOf(
        listOf("a"),            // ㅏ
        listOf("ɛ"),            // ㅐ
        listOf("j", "a"),       // ㅑ
        listOf("j", "ɛ"),       // ㅒ
        listOf("ə"),            // ㅓ
        listOf("e"),            // ㅔ
        listOf("j", "ə"),       // ㅕ
        listOf("j", "e"),       // ㅖ
        listOf("o"),            // ㅗ
        listOf("w", "a"),       // ㅘ
        listOf("w", "ɛ"),       // ㅙ
        listOf("w", "e"),       // ㅚ
        listOf("j", "o"),       // ㅛ
        listOf("u"),            // ㅜ
        listOf("w", "ə"),       // ㅝ
        listOf("w", "e"),       // ㅞ
        listOf("w", "i"),       // ㅟ
        listOf("j", "u"),       // ㅠ
        listOf("ɯ"),            // ㅡ
        listOf("ɯ", "j"),       // ㅢ
        listOf("i"),            // ㅣ
    )

    // 28 Final consonants (Jongseong / Batchim)
    private val JONGSEONG_IPA = listOf(
        emptyList(),            // None
        listOf("k"),            // ㄱ
        listOf("k"),            // ㄲ
        listOf("k"),            // ㄳ
        listOf("n"),            // ㄴ
        listOf("n"),            // ㄵ
        listOf("n"),            // ㄶ
        listOf("t"),            // ㄷ
        listOf("l"),            // ㄹ
        listOf("k"),            // ㄺ
        listOf("m"),            // ㄻ
        listOf("p"),            // ㄼ
        listOf("l"),            // ㄽ
        listOf("t"),            // ㄾ
        listOf("p"),            // ㄿ
        listOf("l"),            // ㅀ
        listOf("m"),            // ㅁ
        listOf("p"),            // ㅂ
        listOf("p"),            // ㅄ
        listOf("t"),            // ㅅ
        listOf("t"),            // ㅆ
        listOf("ŋ"),            // ㅇ
        listOf("t"),            // ㅈ
        listOf("t"),            // ㅊ
        listOf("k"),            // ㅋ
        listOf("t"),            // ㅌ
        listOf("p"),            // ㅍ
        listOf("t"),            // ㅎ
    )

    fun isHangul(char: Char): Boolean =
        char.code in HANGUL_BASE..HANGUL_LAST

    fun containsHangul(text: String): Boolean =
        text.any { isHangul(it) }

    fun phonemizeHangul(text: String): List<String>? {
        if (!containsHangul(text)) return null
        val result = mutableListOf<String>()

        for (char in text) {
            val code = char.code
            if (code in HANGUL_BASE..HANGUL_LAST) {
                val s = code - HANGUL_BASE
                val choIndex = s / 588
                val jungIndex = (s % 588) / 28
                val jongIndex = s % 28

                result.addAll(CHOSEONG_IPA[choIndex])
                result.addAll(JUNGSEONG_IPA[jungIndex])
                result.addAll(JONGSEONG_IPA[jongIndex])
            }
        }
        return result.takeIf { it.isNotEmpty() }
    }

    /**
     * Converts Hangul text to romanized form for ZeroTTS BPE Tokenizer.
     */
    fun hangulToRomanized(text: String): String {
        if (!containsHangul(text)) return text
        val sb = StringBuilder()
        for (char in text) {
            val code = char.code
            if (code in HANGUL_BASE..HANGUL_LAST) {
                val s = code - HANGUL_BASE
                val choIndex = s / 588
                val jungIndex = (s % 588) / 28
                val jongIndex = s % 28

                val cho = listOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")[choIndex]
                val jung = listOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")[jungIndex]
                val jong = listOf("", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "p", "l", "t", "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")[jongIndex]

                sb.append(cho).append(jung).append(jong).append(" ")
            } else {
                sb.append(char)
            }
        }
        return sb.toString().trim()
    }
}
