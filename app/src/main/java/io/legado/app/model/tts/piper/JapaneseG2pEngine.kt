package io.legado.app.model.tts.piper

/**
 * Japanese G2P Engine supporting both native Kana (Hiragana & Katakana)
 * and extended Hepburn Romaji.
 */
object JapaneseG2pEngine {

    private val KANA_COMPOUNDS = mapOf(
        // Hiragana compounds
        "きゃ" to listOf("kʲ", "a"), "きゅ" to listOf("kʲ", "u"), "きょ" to listOf("kʲ", "o"),
        "しゃ" to listOf("ɕ", "a"), "しゅ" to listOf("ɕ", "u"), "しょ" to listOf("ɕ", "o"),
        "ちゃ" to listOf("tɕ", "a"), "ちゅ" to listOf("tɕ", "u"), "ちょ" to listOf("tɕ", "o"),
        "にゃ" to listOf("ɲ", "a"), "にゅ" to listOf("ɲ", "u"), "にょ" to listOf("ɲ", "o"),
        "ひゃ" to listOf("ç", "a"), "ひゅ" to listOf("ç", "u"), "ひょ" to listOf("ç", "o"),
        "みゃ" to listOf("mʲ", "a"), "みゅ" to listOf("mʲ", "u"), "みょ" to listOf("mʲ", "o"),
        "りゃ" to listOf("ɾʲ", "a"), "りゅ" to listOf("ɾʲ", "u"), "りょ" to listOf("ɾʲ", "o"),
        "ぎゃ" to listOf("ɡʲ", "a"), "ぎゅ" to listOf("ɡʲ", "u"), "ぎょ" to listOf("ɡʲ", "o"),
        "じゃ" to listOf("dʑ", "a"), "じゅ" to listOf("dʑ", "u"), "じょ" to listOf("dʑ", "o"),
        "びゃ" to listOf("bʲ", "a"), "びゅ" to listOf("bʲ", "u"), "びょ" to listOf("bʲ", "o"),
        "ぴゃ" to listOf("pʲ", "a"), "ぴゅ" to listOf("pʲ", "u"), "ぴょ" to listOf("pʲ", "o"),

        // Katakana compounds
        "キャ" to listOf("kʲ", "a"), "キュ" to listOf("kʲ", "u"), "キョ" to listOf("kʲ", "o"),
        "シャ" to listOf("ɕ", "a"), "シュ" to listOf("ɕ", "u"), "ショ" to listOf("ɕ", "o"),
        "チャ" to listOf("tɕ", "a"), "チュ" to listOf("tɕ", "u"), "チョ" to listOf("tɕ", "o"),
        "ニャ" to listOf("ɲ", "a"), "ニュ" to listOf("ɲ", "u"), "ニョ" to listOf("ɲ", "o"),
        "ヒャ" to listOf("ç", "a"), "ヒュ" to listOf("ç", "u"), "ヒョ" to listOf("ç", "o"),
        "ミャ" to listOf("mʲ", "a"), "ミュ" to listOf("mʲ", "u"), "ミョ" to listOf("mʲ", "o"),
        "リャ" to listOf("ɾʲ", "a"), "リュ" to listOf("ɾʲ", "u"), "リョ" to listOf("ɾʲ", "o"),
        "ギャ" to listOf("ɡʲ", "a"), "ギュ" to listOf("ɡʲ", "u"), "ギョ" to listOf("ɡʲ", "o"),
        "ジャ" to listOf("dʑ", "a"), "ジュ" to listOf("dʑ", "u"), "ジョ" to listOf("dʑ", "o"),
        "ビャ" to listOf("bʲ", "a"), "ビュ" to listOf("bʲ", "u"), "ビョ" to listOf("bʲ", "o"),
        "ピャ" to listOf("pʲ", "a"), "ピュ" to listOf("pʲ", "u"), "ピョ" to listOf("pʲ", "o"),

        // Extended Katakana compounds
        "ティ" to listOf("t", "i"), "ディ" to listOf("d", "i"),
        "トゥ" to listOf("t", "u"), "ドゥ" to listOf("d", "u"),
        "ファ" to listOf("ɸ", "a"), "フィ" to listOf("ɸ", "i"), "フェ" to listOf("ɸ", "e"), "フォ" to listOf("ɸ", "o"),
        "ウィ" to listOf("w", "i"), "ウェ" to listOf("w", "e"), "ウォ" to listOf("w", "o"),
        "ヴァ" to listOf("b", "a"), "ヴィ" to listOf("b", "i"), "ヴェ" to listOf("b", "e"), "ヴォ" to listOf("b", "o"),
        "チェ" to listOf("tɕ", "e"), "シェ" to listOf("ɕ", "e"), "ジェ" to listOf("dʑ", "e"),
    )

    private val SINGLE_KANA = mapOf(
        // Hiragana
        'あ' to listOf("a"), 'い' to listOf("i"), 'う' to listOf("u"), 'え' to listOf("e"), 'お' to listOf("o"),
        'か' to listOf("k", "a"), 'き' to listOf("k", "i"), 'く' to listOf("k", "u"), 'け' to listOf("k", "e"), 'こ' to listOf("k", "o"),
        'さ' to listOf("s", "a"), 'し' to listOf("ɕ", "i"), 'す' to listOf("s", "u"), 'せ' to listOf("s", "e"), 'そ' to listOf("s", "o"),
        'た' to listOf("t", "a"), 'ち' to listOf("tɕ", "i"), 'つ' to listOf("ts", "u"), 'て' to listOf("t", "e"), 'と' to listOf("t", "o"),
        'な' to listOf("n", "a"), 'に' to listOf("ɲ", "i"), 'ぬ' to listOf("n", "u"), 'ね' to listOf("n", "e"), 'の' to listOf("n", "o"),
        'は' to listOf("h", "a"), 'ひ' to listOf("ç", "i"), 'ふ' to listOf("ɸ", "u"), 'へ' to listOf("h", "e"), 'ほ' to listOf("h", "o"),
        'ま' to listOf("m", "a"), 'み' to listOf("m", "i"), 'む' to listOf("m", "u"), 'め' to listOf("m", "e"), 'も' to listOf("m", "o"),
        'や' to listOf("j", "a"), 'ゆ' to listOf("j", "u"), 'よ' to listOf("j", "o"),
        'ら' to listOf("ɾ", "a"), 'り' to listOf("ɾ", "i"), 'る' to listOf("ɾ", "u"), 'れ' to listOf("ɾ", "e"), 'ろ' to listOf("ɾ", "o"),
        'わ' to listOf("w", "a"), 'を' to listOf("o"), 'ん' to listOf("n"),
        'が' to listOf("ɡ", "a"), 'ぎ' to listOf("ɡ", "i"), 'ぐ' to listOf("ɡ", "u"), 'げ' to listOf("ɡ", "e"), 'ご' to listOf("ɡ", "o"),
        'ざ' to listOf("z", "a"), 'じ' to listOf("dʑ", "i"), 'ず' to listOf("z", "u"), 'ぜ' to listOf("z", "e"), 'ぞ' to listOf("z", "o"),
        'だ' to listOf("d", "a"), 'ぢ' to listOf("dʑ", "i"), 'づ' to listOf("z", "u"), 'で' to listOf("d", "e"), 'ど' to listOf("d", "o"),
        'ば' to listOf("b", "a"), 'び' to listOf("b", "i"), 'ぶ' to listOf("b", "u"), 'べ' to listOf("b", "e"), 'ぼ' to listOf("b", "o"),
        'ぱ' to listOf("p", "a"), 'ぴ' to listOf("p", "i"), 'ぷ' to listOf("p", "u"), 'ぺ' to listOf("p", "e"), 'ぽ' to listOf("p", "o"),

        // Katakana
        'ア' to listOf("a"), 'イ' to listOf("i"), 'ウ' to listOf("u"), 'エ' to listOf("e"), 'オ' to listOf("o"),
        'カ' to listOf("k", "a"), 'キ' to listOf("k", "i"), 'ク' to listOf("k", "u"), 'ケ' to listOf("k", "e"), 'コ' to listOf("k", "o"),
        'サ' to listOf("s", "a"), 'シ' to listOf("ɕ", "i"), 'ス' to listOf("s", "u"), 'セ' to listOf("s", "e"), 'ソ' to listOf("s", "o"),
        'タ' to listOf("t", "a"), 'チ' to listOf("tɕ", "i"), 'ツ' to listOf("ts", "u"), 'テ' to listOf("t", "e"), 'ト' to listOf("t", "o"),
        'ナ' to listOf("n", "a"), 'ニ' to listOf("ɲ", "i"), 'ヌ' to listOf("n", "u"), 'ネ' to listOf("n", "e"), 'ノ' to listOf("n", "o"),
        'ハ' to listOf("h", "a"), 'ヒ' to listOf("ç", "i"), 'フ' to listOf("ɸ", "u"), 'ヘ' to listOf("h", "e"), 'ホ' to listOf("h", "o"),
        'マ' to listOf("m", "a"), 'ミ' to listOf("m", "i"), 'ム' to listOf("m", "u"), 'メ' to listOf("m", "e"), 'モ' to listOf("m", "o"),
        'ヤ' to listOf("j", "a"), 'ユ' to listOf("j", "u"), 'ヨ' to listOf("j", "o"),
        'ラ' to listOf("ɾ", "a"), 'リ' to listOf("ɾ", "i"), 'ル' to listOf("ɾ", "u"), 'レ' to listOf("ɾ", "e"), 'ロ' to listOf("ɾ", "o"),
        'ワ' to listOf("w", "a"), 'ヲ' to listOf("o"), 'ン' to listOf("n"),
        'ガ' to listOf("ɡ", "a"), 'ギ' to listOf("ɡ", "i"), 'グ' to listOf("ɡ", "u"), 'ゲ' to listOf("ɡ", "e"), 'ゴ' to listOf("ɡ", "o"),
        'ザ' to listOf("z", "a"), 'ジ' to listOf("dʑ", "i"), 'ズ' to listOf("z", "u"), 'ゼ' to listOf("z", "e"), 'ゾ' to listOf("z", "o"),
        'ダ' to listOf("d", "a"), 'ヂ' to listOf("dʑ", "i"), 'ヅ' to listOf("z", "u"), 'デ' to listOf("d", "e"), 'ド' to listOf("d", "o"),
        'バ' to listOf("b", "a"), 'ビ' to listOf("b", "i"), 'ブ' to listOf("b", "u"), 'ベ' to listOf("b", "e"), 'ボ' to listOf("b", "o"),
        'パ' to listOf("p", "a"), 'ピ' to listOf("p", "i"), 'プ' to listOf("p", "u"), 'ペ' to listOf("p", "e"), 'ポ' to listOf("p", "o"),
    )

    fun isKana(char: Char): Boolean =
        (char in '\u3040'..'\u309F') || (char in '\u30A0'..'\u30FF') || char == 'ー'

    fun containsKana(text: String): Boolean =
        text.any { isKana(it) }

    fun phonemizeKana(text: String): List<String>? {
        if (!containsKana(text)) return null
        val result = mutableListOf<String>()
        var i = 0
        var lastVowel = "a"

        while (i < text.length) {
            // Check compounds (2 chars)
            if (i + 1 < text.length) {
                val pair = text.substring(i, i + 2)
                val compPhones = KANA_COMPOUNDS[pair]
                if (compPhones != null) {
                    result.addAll(compPhones)
                    lastVowel = compPhones.last()
                    i += 2
                    continue
                }
            }

            val c = text[i]
            when (c) {
                'っ', 'ッ' -> {
                    // Sokuon: insert brief silence/geminate pause
                    result.add("_")
                }
                'ー' -> {
                    // Chouon: prolong vowel
                    result.add(lastVowel)
                }
                else -> {
                    val phones = SINGLE_KANA[c]
                    if (phones != null) {
                        result.addAll(phones)
                        lastVowel = phones.last()
                    }
                }
            }
            i++
        }
        return result.takeIf { it.isNotEmpty() }
    }

    /**
     * Converts Kana text into romanized Latin string suitable for ZeroTTS BPE Tokenizer.
     */
    fun kanaToRomaji(text: String): String {
        if (!containsKana(text)) return text
        val sb = StringBuilder()
        var i = 0
        while (i < text.length) {
            // Check compounds (2 chars)
            if (i + 1 < text.length) {
                val pair = text.substring(i, i + 2)
                val compPhones = KANA_COMPOUNDS[pair]
                if (compPhones != null) {
                    val rom = compPhones.joinToString("")
                        .replace("kʲ", "ky")
                        .replace("ɕ", "sh")
                        .replace("tɕ", "ch")
                        .replace("ɲ", "ny")
                        .replace("ç", "hy")
                        .replace("mʲ", "my")
                        .replace("ɾʲ", "ry")
                        .replace("ɡʲ", "gy")
                        .replace("dʑ", "j")
                        .replace("bʲ", "by")
                        .replace("pʲ", "py")
                        .replace("ɸ", "f")
                    sb.append(rom)
                    i += 2
                    continue
                }
            }

            val c = text[i]
            val phones = SINGLE_KANA[c]
            if (phones != null) {
                val rom = phones.joinToString("")
                    .replace("ɕ", "sh")
                    .replace("tɕ", "ch")
                    .replace("ts", "ts")
                    .replace("ɲ", "ni")
                    .replace("ç", "h")
                    .replace("ɸ", "f")
                    .replace("ɾ", "r")
                    .replace("ɡ", "g")
                    .replace("dʑ", "j")
                sb.append(rom)
            } else if (c == 'っ' || c == 'ッ') {
                sb.append(" ")
            } else if (c == 'ー') {
                // prolong
            } else {
                sb.append(c)
            }
            i++
        }
        return sb.toString()
    }
}
