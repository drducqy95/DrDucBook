package io.legado.app.model.tts.piper

import android.content.Context
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import org.json.JSONObject
import splitties.init.appCtx
import java.io.InputStreamReader

/**
 * High-performance Multilingual Cascading G2P Frontend for Piper and Valtec.
 *
 * Tier 1: Korean CJK syllables (K-names, K-pop, K-drama terms)
 * Tier 2: Japanese Hepburn Romaji (Morae decomposition)
 * Tier 3: English lexicon & Western Latin phonetic rules (French/German/Italian)
 * Tier 4: Native Vietnamese phonemizer (Onset + Nucleus + Coda + Tone)
 */
class CascadingG2pFrontend(context: Context? = null) {

    private val safeContext: Context? by lazy {
        context ?: runCatching { appCtx }.getOrNull()
    }

    private val koMap: Map<String, List<String>> by lazy {
        loadMapFromAsset(safeContext, "tts/g2p/ko_cjk.json")
    }

    private val jaMap: Map<String, List<String>> by lazy {
        loadMapFromAsset(safeContext, "tts/g2p/ja_hepburn.json")
    }

    private val enMap: Map<String, List<String>> by lazy {
        loadMapFromAsset(safeContext, "tts/g2p/en_lexicon.json")
    }

    private val latinDigraphs: Map<String, List<String>> by lazy {
        loadLatinDigraphs(safeContext)
    }

    // Vietnamese G2P tables (Aligned with eSpeak NG / Piper: 1=ngang, 2=huyền, 3=sắc, 4=hỏi, 5=ngã, 6=nặng)
    private val viToneCharacters = mapOf(
        'à' to 2, 'ằ' to 2, 'ầ' to 2, 'è' to 2, 'ề' to 2, 'ì' to 2, 'ò' to 2,
        'ồ' to 2, 'ờ' to 2, 'ù' to 2, 'ừ' to 2, 'ỳ' to 2,
        'á' to 3, 'ắ' to 3, 'ấ' to 3, 'é' to 3, 'ế' to 3, 'í' to 3, 'ó' to 3,
        'ố' to 3, 'ớ' to 3, 'ú' to 3, 'ứ' to 3, 'ý' to 3,
        'ả' to 4, 'ẳ' to 4, 'ẩ' to 4, 'ẻ' to 4, 'ể' to 4, 'ỉ' to 4, 'ỏ' to 4,
        'ổ' to 4, 'ở' to 4, 'ủ' to 4, 'ử' to 4, 'ỷ' to 4,
        'ã' to 5, 'ẵ' to 5, 'ẫ' to 5, 'ẽ' to 5, 'ễ' to 5, 'ĩ' to 5, 'õ' to 5,
        'ỗ' to 5, 'ỡ' to 5, 'ũ' to 5, 'ữ' to 5, 'ỹ' to 5,
        'ạ' to 6, 'ặ' to 6, 'ậ' to 6, 'ẹ' to 6, 'ệ' to 6, 'ị' to 6, 'ọ' to 6,
        'ộ' to 6, 'ợ' to 6, 'ụ' to 6, 'ự' to 6, 'ỵ' to 6,
    )

    private val viOnsetMappings = mapOf(
        "ngh" to listOf("ŋ"), "ng" to listOf("ŋ"), "nh" to listOf("ɲ"), "ch" to listOf("c"), "tr" to listOf("ʈ"),
        "th" to listOf("t", "ʰ"), "ph" to listOf("f"), "kh" to listOf("x"), "gh" to listOf("ɣ"), "gi" to listOf("z"),
        "qu" to listOf("k", "w"), "đ" to listOf("d"), "c" to listOf("k"), "d" to listOf("z"), "g" to listOf("ɣ"),
        "b" to listOf("b"), "h" to listOf("h"), "k" to listOf("k"), "l" to listOf("l"), "m" to listOf("m"),
        "n" to listOf("n"), "p" to listOf("p"), "r" to listOf("r"), "s" to listOf("s"), "t" to listOf("t"),
        "v" to listOf("v"), "x" to listOf("s")
    )

    private val foreignOnsetMappings = mapOf(
        "ngh" to listOf("ŋ"), "ng" to listOf("ŋ"), "nh" to listOf("ɲ"), "ch" to listOf("c"), "tr" to listOf("ʈ"),
        "th" to listOf("t", "ʰ"), "ph" to listOf("f"), "kh" to listOf("x"), "gh" to listOf("g"), "gi" to listOf("z"),
        "qu" to listOf("k", "w"), "đ" to listOf("d"), "c" to listOf("k"), "d" to listOf("d"), "g" to listOf("g"),
        "b" to listOf("b"), "h" to listOf("h"), "k" to listOf("k"), "l" to listOf("l"), "m" to listOf("m"),
        "n" to listOf("n"), "p" to listOf("p"), "r" to listOf("r"), "s" to listOf("s"), "t" to listOf("t"),
        "v" to listOf("v"), "x" to listOf("s"), "j" to listOf("z"), "w" to listOf("w"), "z" to listOf("z"),
        "sh" to listOf("s"), "zh" to listOf("z"), "ts" to listOf("s"), "ps" to listOf("s"),
        "by" to listOf("b", "j"), "ky" to listOf("k", "j"), "ry" to listOf("r", "j"), "my" to listOf("m", "j"),
        "hy" to listOf("h", "j"), "ny" to listOf("n", "j"), "py" to listOf("p", "j"), "gy" to listOf("g", "j"),
        "kr" to listOf("k", "r"), "kl" to listOf("k", "l"), "cr" to listOf("k", "r"), "cl" to listOf("k", "l"),
        "pr" to listOf("p", "r"), "pl" to listOf("p", "l"), "br" to listOf("b", "r"), "bl" to listOf("b", "l"),
        "dr" to listOf("d", "r"), "fr" to listOf("f", "r"), "fl" to listOf("f", "l"), "gr" to listOf("g", "r"), "gl" to listOf("g", "l"),
        "sk" to listOf("s", "k"), "st" to listOf("s", "t"), "sp" to listOf("s", "p"), "sc" to listOf("s", "k"),
        "sm" to listOf("s", "m"), "sn" to listOf("s", "n"), "sw" to listOf("s", "w"), "tw" to listOf("t", "w")
    )

    private val viCodaMappings = mapOf(
        "ng" to "ŋ", "nh" to "ɲ", "ch" to "k", "c" to "k", "m" to "m",
        "n" to "n", "p" to "p", "t" to "t",
        "ck" to "k", "sh" to "s", "tch" to "c", "th" to "t",
        "s" to "s", "l" to "l", "r" to "r", "k" to "k", "d" to "t",
        "v" to "p", "b" to "p", "g" to "k", "f" to "f", "z" to "s", "x" to "s",
    )

    private val semivowelCodaMappings = mapOf(
        "ai" to Pair("a", "j"), "ay" to Pair("a", "j"), "ây" to Pair("ə", "j"),
        "ao" to Pair("a", "w"), "au" to Pair("a", "w"), "âu" to Pair("ə", "w"),
        "oi" to Pair("ɔ", "j"), "ôi" to Pair("o", "j"), "ơi" to Pair("ɤ", "j"),
        "ui" to Pair("u", "j"), "ưi" to Pair("ɯ", "j"),
        "eo" to Pair("ɛ", "w"), "êu" to Pair("e", "w"), "iu" to Pair("i", "w"), "ưu" to Pair("ɯ", "w"),
        "ươi" to Pair("ươ", "j"), "ươu" to Pair("ươ", "w"), "iêu" to Pair("iê", "w"), "yêu" to Pair("yê", "w"),
        "uôi" to Pair("uô", "j"),
    )

    private val viVowels = mapOf(
        'a' to "a", 'ă' to "a", 'â' to "ə", 'e' to "ɛ", 'ê' to "e", 'i' to "i",
        'y' to "i", 'o' to "ɔ", 'ô' to "o", 'ơ' to "ɤ", 'u' to "u", 'ư' to "ɯ",
    )

    /**
     * Converts raw text into a sequence of IPA phoneme strings.
     */
    fun textToPhonemes(text: String): List<String> {
        val tokens = text.lowercase().split(Regex("\\s+"))
        val result = mutableListOf<String>()

        for (token in tokens) {
            if (token.isEmpty()) continue
            val word = token.trimEnd(*PUNCTUATION_CHARS)
            val punctuation = token.drop(word.length)

            if (word.isNotEmpty()) {
                if (result.isNotEmpty() && result.last() != " ") {
                    result.add(" ")
                }
                val phones = phonemizeWord(word)
                result.addAll(phones)
            }

            for (p in punctuation) {
                result.add(p.toString())
                result.add(" ")
            }
        }

        while (result.isNotEmpty() && result.last() == " ") {
            result.removeAt(result.lastIndex)
        }

        return result
    }

    /**
     * Phonemizes a single word through the 5-tier cascading logic.
     */
    fun phonemizeWord(word: String): List<String> {
        // Tier 1a: Native Korean Hangul mathematical check (all 11,172 syllables)
        KoreanG2pEngine.phonemizeHangul(word)?.let { return it }

        // Tier 1b: Korean CJK / Romanized terms check
        koMap[word]?.let { return it }

        // Tier 2a: Native Japanese Kana check (Hiragana & Katakana)
        JapaneseG2pEngine.phonemizeKana(word)?.let { return it }

        val cleanWord = word.lowercase().trim()
        val isForeign = isForeignWord(cleanWord)

        // Tier 2b: Foreign Latin proper names & terms (Japanese Romaji, English, Western & fantasy names)
        if (isForeign) {
            val syllables = syllabifyLatinWord(cleanWord)
            if (syllables.size > 1) {
                val result = mutableListOf<String>()
                for (syllable in syllables) {
                    if (result.isNotEmpty() && result.last() != " ") {
                        result.add(" ")
                    }
                    val sylPhones = phonemizeSyllable(syllable, isForeign = true)
                    result.addAll(sylPhones)
                }
                if (result.isNotEmpty()) return result
            } else {
                return phonemizeSyllable(cleanWord, isForeign = true)
            }
        }

        // Tier 3: Static English lexicon check for single-syllable terms
        enMap[word]?.let { return it }

        // Tier 4: Native Vietnamese syllable or monosyllabic loanword
        return phonemizeSyllable(word, isForeign = false)
    }

    private data class RhymeDecomposition(
        val medial: List<String>,
        val nucleus: List<String>,
        val semivowelCoda: String?,
        val consonantCoda: String?,
    )

    /**
     * Decomposes rhyme into medial glide, nucleus vowel, and codas (semivowel off-glide vs consonant).
     */
    private fun decomposeRhyme(
        rhymeStr: String,
        isForeign: Boolean,
    ): RhymeDecomposition {
        var r = rhymeStr.lowercase()
        val medial = mutableListOf<String>()
        var semivowelCoda: String? = null
        var consonantCoda: String? = null

        if (isForeign) {
            // 1. Check foreign consonant codas first
            for (len in 3 downTo 1) {
                if (r.length > len) {
                    val end = r.takeLast(len)
                    val mapped = viCodaMappings[end]
                    if (mapped != null) {
                        consonantCoda = mapped
                        r = r.dropLast(len)
                        break
                    }
                }
            }

            // 2. Foreign vowel nuclei & off-glides
            val nucleus = when {
                r in listOf("ee", "ea", "ie") -> listOf("i")
                r in listOf("oo", "ue", "ou") -> listOf("u")
                r in listOf("ei", "ey") -> listOf("e")
                r == "ai" -> {
                    if (consonantCoda == "n") {
                        listOf("e") // pain, rain, main -> /peɪn/
                    } else {
                        semivowelCoda = "j"
                        listOf("a")
                    }
                }
                r == "ay" -> {
                    semivowelCoda = "j"
                    listOf("a")
                }
                r in listOf("oi", "oy") -> {
                    semivowelCoda = "j"
                    listOf("o")
                }
                r in listOf("au", "aw") -> {
                    semivowelCoda = "w"
                    listOf("a")
                }
                r == "e" -> listOf("e") // Close /e/ (token 18)
                r == "o" -> listOf("o") // Close /o/ (token 27)
                r in listOf("i", "y") -> listOf("i")
                r == "u" -> listOf("u")
                r == "a" -> listOf("a")
                r.isNotEmpty() -> listOf(r.first().toString())
                else -> listOf("a")
            }

            return RhymeDecomposition(medial, nucleus, semivowelCoda, consonantCoda)
        }

        // Native Vietnamese decomposition:
        // 1. Medial glide (o / u)
        if (r.length >= 2) {
            when {
                r.startsWith("uyê") || r.startsWith("uyên") || r.startsWith("uyêt") || r.startsWith("uyệt") -> {
                    medial.add("w")
                    r = "iê" + r.drop(3)
                }
                r.startsWith("uya") -> {
                    medial.add("w")
                    r = "ia" + r.drop(3)
                }
                r.startsWith("uy") -> {
                    medial.add("w")
                    r = "i" + r.drop(2)
                }
                r.startsWith("oa") || r.startsWith("oă") || r.startsWith("oe") -> {
                    medial.add("w")
                    r = r.drop(1)
                }
                r.startsWith("uâ") || r.startsWith("uê") || r.startsWith("uơ") -> {
                    medial.add("w")
                    r = r.drop(1)
                }
            }
        }

        // 2. Consonant codas
        for (len in 2 downTo 1) {
            if (r.length > len) {
                val end = r.takeLast(len)
                val mapped = viCodaMappings[end]
                if (mapped != null) {
                    consonantCoda = mapped
                    r = r.dropLast(len)
                    break
                }
            }
        }

        // 3. Semivowel off-glides (j, w) if no consonant coda
        if (consonantCoda == null) {
            val semi = semivowelCodaMappings[r]
            if (semi != null) {
                r = semi.first
                semivowelCoda = semi.second
            }
        }

        // 4. Nucleus Vowels
        val nucleus = when (r) {
            "a", "ă" -> listOf("a")
            "â" -> listOf("ə")
            "e" -> listOf("ɛ")
            "ê" -> listOf("e")
            "i", "y" -> listOf("i")
            "o" -> listOf("ɔ")
            "ô" -> listOf("o")
            "ơ" -> listOf("ɤ")
            "u" -> listOf("u")
            "ư" -> listOf("ɯ")
            "ia", "iê", "yê" -> listOf("i", "ə")
            "ua", "uô" -> listOf("u", "ə")
            "ưa", "ươ" -> listOf("ɯ", "ə")
            else -> r.map { viVowels[it] ?: it.toString() }
        }

        return RhymeDecomposition(medial, nucleus, semivowelCoda, consonantCoda)
    }

    /**
     * Syllable decomposition adhering to eSpeak-NG Vietnamese tone placement law:
     * Onset + Medial + Nucleus + Off-glide (j/w) + Tone + Consonant Coda.
     */
    fun phonemizeSyllable(syllable: String, isForeign: Boolean = false): List<String> {
        var tone = syllable.firstNotNullOfOrNull { viToneCharacters[it] } ?: 1
        val clean = syllable.map(::removeTone).joinToString("")
        val onsetsTable = if (isForeign) foreignOnsetMappings else viOnsetMappings
        val onset = mutableListOf<String>()
        var rem = clean

        if (isForeign && clean.startsWith("y") && clean.length > 1 && clean[1] in "aou") {
            onset.add("j")
            rem = clean.drop(1)
        } else {
            for (len in 3 downTo 1) {
                if (rem.length >= len) {
                    val candidate = rem.take(len)
                    val mapped = onsetsTable[candidate]
                    if (mapped != null) {
                        onset.addAll(mapped)
                        rem = rem.drop(len)
                        break
                    }
                }
            }
        }

        val (medial, nucleus, semivowelCoda, consonantCoda) = decomposeRhyme(rem, isForeign)

        // Phonological law for foreign stop codas: p, t, k, c take Tone 3!
        if (isForeign && consonantCoda != null && consonantCoda in setOf("p", "t", "k", "c")) {
            tone = 3
        }

        // LINGUISTIC ORDER LAW OF ESPEAK-NG VIETNAMESE:
        // 1. Onset
        // 2. Medial (w)
        // 3. Nucleus
        // 4. Semivowel Off-glide (j / w) -- ALWAYS BEFORE TONE!
        // 5. Tone Digit (1-6)
        // 6. Consonant Coda (n, m, p, t, k, c, ŋ, ɲ) -- ALWAYS AFTER TONE!
        val result = mutableListOf<String>()
        result.addAll(onset)
        result.addAll(medial)
        result.addAll(nucleus)
        if (semivowelCoda != null) {
            result.add(semivowelCoda)
        }
        result.add(tone.toString())
        if (consonantCoda != null) {
            result.add(consonantCoda)
        }
        return if (result.isNotEmpty()) result else listOf(syllable)
    }

    private fun removeTone(c: Char): Char = when (c) {
        'à', 'á', 'ả', 'ã', 'ạ' -> 'a'
        'ằ', 'ắ', 'ẳ', 'ẵ', 'ặ' -> 'ă'
        'ầ', 'ấ', 'ẩ', 'ẫ', 'ậ' -> 'â'
        'è', 'é', 'ẻ', 'ẽ', 'ẹ' -> 'e'
        'ề', 'ế', 'ể', 'ễ', 'ệ' -> 'ê'
        'ì', 'í', 'ỉ', 'ĩ', 'ị' -> 'i'
        'ò', 'ó', 'ỏ', 'õ', 'ọ' -> 'o'
        'ồ', 'ố', 'ổ', 'ỗ', 'ộ' -> 'ô'
        'ờ', 'ớ', 'ở', 'ỡ', 'ợ' -> 'ơ'
        'ù', 'ú', 'ủ', 'ũ', 'ụ' -> 'u'
        'ừ', 'ứ', 'ử', 'ữ', 'ự' -> 'ư'
        'ỳ', 'ý', 'ỷ', 'ỹ', 'ỵ' -> 'y'
        else -> c
    }

    /**
     * Converts raw text directly into padded token IDs matching Piper ONNX input tensor format:
     * `^`, `_`, `token1`, `_`, `token2`, `_`, ..., `$`
     */
    fun textToPaddedTokens(
        text: String,
        symbolToId: Map<String, Int>,
        padId: Int = 0,
        bosId: Int = 1,
        eosId: Int = 2,
    ): LongArray {
        val phonemes = textToPhonemes(text)
        val rawIds = PiperPhonemeHarmonizer.harmonizePhonemesToIds(phonemes, symbolToId)

        // Calculate interleaved size: bos + pad + (id + pad)*size + eos
        val paddedList = ArrayList<Long>(rawIds.size * 2 + 3)
        paddedList.add(bosId.toLong())
        paddedList.add(padId.toLong())

        for (id in rawIds) {
            paddedList.add(id.toLong())
            paddedList.add(padId.toLong())
        }

        paddedList.add(eosId.toLong())
        return paddedList.toLongArray()
    }

    companion object {
        val LEGAL_ONSET_CLUSTERS = setOf(
            "bl", "br", "ch", "cl", "cr", "dr", "fl", "fr", "gh", "gl", "gr",
            "kl", "kr", "kh", "ph", "pl", "pr", "qu", "sc", "sh", "sk", "sl",
            "sm", "sn", "sp", "st", "sw", "th", "tr", "tw", "zh",
            "by", "ky", "ry", "my", "hy", "ny", "py", "gy"
        )

        /**
         * Determines if a word should be phonemized using the international phonetic adapter.
         */
        fun isForeignWord(word: String): Boolean {
            val w = word.lowercase().trim()
            if (w.isEmpty()) return false
            if (w.any { it in "àáảãạằắẳẵặầấẩẫậèéẻẽẹềếểễệìíỉĩịòóỏõọồốổỗộờớởỡợùúủũụừứửữựỳýỷỹỵđ" }) {
                return false
            }
            if (w.startsWith("p") && w.length > 1 && w[1] in "aeiouy") return true
            if (w.any { it in "fjwz" }) return true
            val foreignClusters = listOf("ee", "oo", "ea", "ou", "ei", "ey", "ie", "ue")
            if (foreignClusters.any { w.contains(it) }) return true
            val foreignOnsets = listOf(
                "bl", "br", "cl", "cr", "dr", "fl", "fr", "gl", "gr", "kl", "kr",
                "pl", "pr", "sk", "sl", "sm", "sn", "sp", "st", "sw", "tw", "sh", "zh", "ts", "ps",
                "by", "ky", "ry", "my", "hy", "ny", "py", "gy"
            )
            if (foreignOnsets.any { w.startsWith(it) }) return true
            val foreignCodas = listOf("ck", "sh", "tch", "th", "d", "b", "g", "f", "l", "r", "s", "z")
            if (foreignCodas.any { w.endsWith(it) } && !w.endsWith("ch") && !w.endsWith("nh")) return true
            val syls = syllabifyLatinWord(w)
            if (syls.size > 1) return true
            return false
        }

        /**
         * Decomposes multi-syllabic Latin words into pronounceable syllables using maximum onset principle.
         */
        fun syllabifyLatinWord(word: String): List<String> {
            val w = word.lowercase().trim()
            if (w.isEmpty()) return emptyList()
            if (w.any { it in "àáảãạằắẳẵặầấẩẫậèéẻẽẹềếểễệìíỉĩịòóỏõọồốổỗộờớởỡợùúủũụừứửữựỳýỷỹỵđ" }) {
                return listOf(w)
            }

            val pattern = Regex("(?:[aeiou]+|y(?![aeiou]))+")
            val matches = pattern.findAll(w).toList()
            if (matches.size <= 1) {
                return listOf(w)
            }

            val boundaries = mutableListOf(0)
            for (i in 0 until matches.size - 1) {
                val v1End = matches[i].range.last + 1
                val v2Start = matches[i + 1].range.first
                val consonants = w.substring(v1End, v2Start)

                val splitIdx = when {
                    consonants.isEmpty() -> v1End
                    consonants.length == 1 -> v1End
                    consonants.length == 2 -> {
                        if (LEGAL_ONSET_CLUSTERS.contains(consonants)) v1End else v1End + 1
                    }
                    consonants.length >= 3 -> {
                        if (LEGAL_ONSET_CLUSTERS.contains(consonants.substring(1))) v1End + 1 else v1End + 2
                    }
                    else -> v1End
                }
                boundaries.add(splitIdx)
            }
            boundaries.add(w.length)

            val syllables = mutableListOf<String>()
            for (i in 0 until boundaries.size - 1) {
                val s = w.substring(boundaries[i], boundaries[i + 1])
                if (s.isNotEmpty()) syllables.add(s)
            }
            return syllables
        }

        private val PUNCTUATION_CHARS = charArrayOf(
            '.', ',', '!', '?', ';', ':', '—', '–', '-', '…', '"', '\'', '(', ')', '[', ']', '{', '}'
        )

        private fun loadMapFromAsset(context: Context?, path: String): Map<String, List<String>> {
            if (context == null) return emptyMap()
            return runCatching {
                context.assets.open(path).use { stream ->
                    val reader = InputStreamReader(stream, Charsets.UTF_8)
                    val json = JSONObject(reader.readText())
                    val map = mutableMapOf<String, List<String>>()
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val arr = json.getJSONArray(key)
                        val list = mutableListOf<String>()
                        for (i in 0 until arr.length()) {
                            list.add(arr.getString(i))
                        }
                        map[key] = list
                    }
                    map
                }
            }.getOrDefault(emptyMap())
        }

        private fun loadLatinDigraphs(context: Context?): Map<String, List<String>> {
            if (context == null) return emptyMap()
            return runCatching {
                context.assets.open("tts/g2p/latin_rules.json").use { stream ->
                    val reader = InputStreamReader(stream, Charsets.UTF_8)
                    val json = JSONObject(reader.readText())
                    val digraphs = json.optJSONObject("digraphs") ?: return emptyMap()
                    val map = mutableMapOf<String, List<String>>()
                    val keys = digraphs.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val arr = digraphs.getJSONArray(key)
                        val list = mutableListOf<String>()
                        for (i in 0 until arr.length()) {
                            list.add(arr.getString(i))
                        }
                        map[key] = list
                    }
                    map
                }
            }.getOrDefault(emptyMap())
        }
    }
}
