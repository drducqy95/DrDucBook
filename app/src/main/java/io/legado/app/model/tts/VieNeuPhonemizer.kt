package io.legado.app.model.tts

import io.legado.app.constant.FeatureFlags
import io.legado.app.nativecore.DrDucNativeBridge
import java.util.Locale

/**
 * Pure Kotlin rule-based Grapheme-to-Phoneme (G2P) engine for VieNeu TTS v3 Nano.
 * Converts Vietnamese text to IPA phonemes and tone symbols matching VieNeu's 81-token vocabulary:
 * - Tones: Ngang (1 -> none), Huyền (2 -> "2"), Sắc (3 -> "ɜ"), Hỏi (4 -> "4"), Ngã (5 -> "5"), Nặng (6 -> "6")
 * - Consonants: đ -> ɗ, ng/ngh -> ŋ, nh -> ɲ, ch/tr -> tʃ, th -> t, t -> t̪, kh -> x, ph -> f, qu -> kw, g/gh -> ɣ, d/gi -> z, r -> ɹ
 * - Vowels & Diphthongs: iê/yê/ia/ya -> iɛ, uô/ua -> uə, ươ/ưa -> yə, a -> aː, ă -> a, â -> ə, e -> ɛ, ê -> e, o -> ɔ, ô -> o, ơ -> əː, u -> u, ư -> y
 * - Primary stress 'ˈ' attached before the nucleus vowel.
 * - 0 MB external dependency footprint (preserves APK size).
 */
object VieNeuPhonemizer {

    private val NUMBERS_VI = arrayOf(
        "không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"
    )

    private val TONE_MAP = mapOf(
        'a' to Pair('a', 1), 'à' to Pair('a', 2), 'á' to Pair('a', 3), 'ả' to Pair('a', 4), 'ã' to Pair('a', 5), 'ạ' to Pair('a', 6),
        'ă' to Pair('ă', 1), 'ằ' to Pair('ă', 2), 'ắ' to Pair('ă', 3), 'ẳ' to Pair('ă', 4), 'ẵ' to Pair('ă', 5), 'ặ' to Pair('ă', 6),
        'â' to Pair('â', 1), 'ầ' to Pair('â', 2), 'ấ' to Pair('â', 3), 'ẩ' to Pair('â', 4), 'ẫ' to Pair('â', 5), 'ậ' to Pair('â', 6),
        'e' to Pair('e', 1), 'è' to Pair('e', 2), 'é' to Pair('e', 3), 'ẻ' to Pair('e', 4), 'ẽ' to Pair('e', 5), 'ẹ' to Pair('e', 6),
        'ê' to Pair('ê', 1), 'ề' to Pair('ê', 2), 'ế' to Pair('ê', 3), 'ể' to Pair('ê', 4), 'ễ' to Pair('ê', 5), 'ệ' to Pair('ê', 6),
        'i' to Pair('i', 1), 'ì' to Pair('i', 2), 'í' to Pair('i', 3), 'ỉ' to Pair('i', 4), 'ĩ' to Pair('i', 5), 'ị' to Pair('i', 6),
        'o' to Pair('o', 1), 'ò' to Pair('o', 2), 'ó' to Pair('o', 3), 'ỏ' to Pair('o', 4), 'õ' to Pair('o', 5), 'ọ' to Pair('o', 6),
        'ô' to Pair('ô', 1), 'ồ' to Pair('ô', 2), 'ố' to Pair('ô', 3), 'ổ' to Pair('ô', 4), 'ỗ' to Pair('ô', 5), 'ộ' to Pair('ô', 6),
        'ơ' to Pair('ơ', 1), 'ờ' to Pair('ơ', 2), 'ớ' to Pair('ơ', 3), 'ở' to Pair('ơ', 4), 'ỡ' to Pair('ơ', 5), 'ợ' to Pair('ơ', 6),
        'u' to Pair('u', 1), 'ù' to Pair('u', 2), 'ú' to Pair('u', 3), 'ủ' to Pair('u', 4), 'ũ' to Pair('u', 5), 'ụ' to Pair('u', 6),
        'ư' to Pair('ư', 1), 'ừ' to Pair('ư', 2), 'ứ' to Pair('ư', 3), 'ử' to Pair('ư', 4), 'ữ' to Pair('ư', 5), 'ự' to Pair('ư', 6),
        'y' to Pair('y', 1), 'ỳ' to Pair('y', 2), 'ý' to Pair('y', 3), 'ỷ' to Pair('y', 4), 'ỹ' to Pair('y', 5), 'ỵ' to Pair('y', 6)
    )

    /**
     * Converts Vietnamese text into VieNeu IPA phoneme stream.
     * When [dictFile] is provided and sea_g2p native library is available, uses the official
     * Sea-G2P Rust C-ABI engine directly. Falls back to pure Kotlin rules when native is unavailable.
     */
    fun phonemize(text: String, dictFile: java.io.File? = null): String {
        if (text.isBlank()) return ""

        if (dictFile != null && dictFile.isFile) {
            if (SeaG2PNative.ensureInitialized(dictFile)) {
                val nativeResult = SeaG2PNative.phonemizeText(text)
                if (!nativeResult.isNullOrBlank()) {
                    // Normalizing secondary stress 'ˌ' to primary stress 'ˈ' for Vietnamese tonal speech.
                    // In neural flow-matching models (VieNeu/NeuTTS), 'ˌ' forces acoustic latent duration
                    // to collapse into 1-2 frames, causing words like "bởi", "vì", "từ", "khi", "là" to sound rushed or swallowed.
                    return nativeResult.replace('ˌ', 'ˈ')
                }
            }
        }

        if (FeatureFlags.isRustNativeActive()) {
            val nativeRuleResult = DrDucNativeBridge.vieNeuPhonemizeRuleBased(text)
            if (!nativeRuleResult.isNullOrBlank()) {
                return nativeRuleResult.replace('ˌ', 'ˈ')
            }
        }

        return phonemizeRuleBasedKotlin(text)
    }

    internal fun phonemizeRuleBasedKotlin(text: String): String {
        if (text.isBlank()) return ""

        // 1. Normalize emotion tags
        var s = text
            .replace("[cười]", "①")
            .replace("[chuckle]", "①")
            .replace("[thở dài]", "②")
            .replace("[sigh]", "②")
            .replace("[hắng giọng]", "③")
            .replace("[clear throat]", "③")
            .replace("<|emotion_1|>", "①")
            .replace("<|emotion_2|>", "②")
            .replace("<|emotion_3|>", "③")

        // 2. Normalize numbers, percentages, decimals, symbols and acronyms to Vietnamese words
        s = s.replace(Regex("(\\d+)\\s*%"), "$1 phần trăm")
            .replace(Regex("(\\d+)/(\\d+)"), "$1 trên $2")
            .replace(Regex("(?i)Chương\\s+(\\d+)\\s*:"), "Chương $1, ")
            .replace(Regex("(\\d+)\\s*[.,]\\s*(\\d+)"), "$1 phẩy $2")
        s = expandNumbers(s)
        s = expandAcronyms(s)

        // 3. Normalize punctuation and compound separators:
        // Convert dialogue ellipsis (..., ....., …, ……) into natural soft pause comma ',' instead of hard period '.'
        s = s.replace(Regex("""(?:\s*\.\s*){2,}|\u2026+"""), ", ")
            .replace(Regex(""",\s*([!?.;:—–])"""), "$1")
            .replace(Regex("""([!?.;:—–])\s*,"""), "$1")
            .replace(Regex("""(?:\s*,\s*){2,}"""), ", ")
            .replace("—", " - ")
            .replace("–", " - ")
            .replace("·", ", ")
            .replace("•", ", ")
            .replace("_", " ")
            .replace(Regex("(?<=\\p{L})-(?=\\p{L})"), " ")
            .replace("“", "\"")
            .replace("”", "\"")
            .replace("‘", "'")
            .replace("’", "'")
            .replace(Regex("[\"']"), " ")
            .replace(Regex("[;:]"), ", ")
            .replace(Regex("[()\\[\\]{}]"), ", ")

        // 4. Tokenize and phonemize word by word
        val words = s.split(Regex("\\s+"))
        val outList = ArrayList<String>(words.size)

        for (rawWord in words) {
            if (rawWord.isEmpty()) continue

            // Separate leading punctuation
            var w = rawWord
            var prefix = ""
            var suffix = ""

            while (w.isNotEmpty() && isPunctuation(w.first())) {
                prefix += w.first()
                w = w.substring(1)
            }
            while (w.isNotEmpty() && isPunctuation(w.last())) {
                suffix = w.last() + suffix
                w = w.substring(0, w.length - 1)
            }

            if (prefix.isNotEmpty()) outList.add(prefix)

            if (w.isNotEmpty()) {
                if (w == "①" || w == "②" || w == "③" || w == "-" || w == "." || w == "," || w == "!" || w == "?") {
                    outList.add(w)
                } else {
                    outList.add(phonemizeWord(w.lowercase(Locale.ROOT)))
                }
            }

            if (suffix.isNotEmpty()) outList.add(suffix)
        }

        // 5. Clean up redundant spaces around punctuation
        val result = outList.joinToString(" ")
            .replace(" .", ".")
            .replace(" ,", ",")
            .replace(" !", "!")
            .replace(" ?", "?")
            .replace(Regex("\\s+"), " ")
            .trim()
        try {
            android.util.Log.d("VieNeuNano", "phonemize: in='${text.take(80)}' → out='${result.take(80)}'")
        } catch (_: Throwable) {
            // JVM unit tests fallback
        }
        return result.replace('ˌ', 'ˈ')
    }

    private fun isPunctuation(ch: Char): Boolean =
        ch == '.' || ch == ',' || ch == '!' || ch == '?' || ch == '-' || ch == '·' || ch == '•'

    /**
     * Expands digits into natural spoken Vietnamese words (handles units, tens, hundreds, thousands, millions, billions).
     */
    private fun expandNumbers(text: String): String {
        return text.replace(Regex("\\b\\d+\\b")) { match ->
            val numStr = match.value
            val num = numStr.toLongOrNull() ?: return@replace numStr
            naturalNumberToVi(num)
        }
    }

    private fun naturalNumberToVi(num: Long): String {
        if (num == 0L) return "không"
        if (num in 1..9) return NUMBERS_VI[num.toInt()]
        if (num in 10..99) {
            val chuc = (num / 10).toInt()
            val donVi = (num % 10).toInt()
            val chucStr = if (chuc == 1) "mười" else "${NUMBERS_VI[chuc]} mươi"
            val donViStr = when (donVi) {
                0 -> ""
                1 -> if (chuc > 1) "mốt" else "một"
                4 -> if (chuc > 1) "tư" else "bốn"
                5 -> "lăm"
                else -> NUMBERS_VI[donVi]
            }
            return if (donViStr.isEmpty()) chucStr else "$chucStr $donViStr"
        }

        // >= 100
        val groups = mutableListOf<Int>()
        var n = num
        while (n > 0L) {
            groups.add((n % 1000L).toInt())
            n /= 1000L
        }

        val scales = arrayOf("", "nghìn", "triệu", "tỷ", "nghìn tỷ")
        val resultParts = mutableListOf<String>()

        for (idx in groups.indices.reversed()) {
            val g = groups[idx]
            if (g > 0) {
                val gStr = readThreeDigits(g, isHighest = (idx == groups.lastIndex))
                val scale = scales.getOrElse(idx) { "" }
                if (scale.isNotEmpty()) {
                    resultParts.add("$gStr $scale")
                } else {
                    resultParts.add(gStr)
                }
            }
        }
        return resultParts.joinToString(" ").trim().ifEmpty { num.toString() }
    }

    private fun readThreeDigits(num: Int, isHighest: Boolean): String {
        val c = num / 100
        val b = (num % 100) / 10
        val a = num % 10
        val parts = mutableListOf<String>()

        if (c > 0 || !isHighest) {
            parts.add("${NUMBERS_VI[c]} trăm")
        }

        if (b > 1) {
            parts.add("${NUMBERS_VI[b]} mươi")
            when (a) {
                1 -> parts.add("mốt")
                4 -> parts.add("tư")
                5 -> parts.add("lăm")
                in 2..3, in 6..9 -> parts.add(NUMBERS_VI[a])
            }
        } else if (b == 1) {
            parts.add("mười")
            if (a == 5) parts.add("lăm")
            else if (a > 0) parts.add(NUMBERS_VI[a])
        } else if (b == 0) {
            if (c > 0 && a > 0) {
                parts.add("lẻ")
                parts.add(NUMBERS_VI[a])
            } else if (a > 0 && isHighest && c == 0) {
                parts.add(NUMBERS_VI[a])
            }
        }
        return parts.joinToString(" ").trim()
    }

    private val ACRONYM_SPELLOUT = mapOf(
        'A' to "Ây", 'B' to "Bi", 'C' to "Xi", 'D' to "Đi", 'E' to "I",
        'F' to "Ép", 'G' to "Gi", 'H' to "Hắt", 'I' to "Ai", 'J' to "Dây",
        'K' to "Cây", 'L' to "E lờ", 'M' to "Em", 'N' to "En", 'O' to "Ô",
        'P' to "Pi", 'Q' to "Quy", 'R' to "A", 'S' to "Ét", 'T' to "Ti",
        'U' to "U", 'V' to "Vê", 'W' to "Đớp lưu", 'X' to "Ích", 'Y' to "I",
        'Z' to "Dét"
    )

    private val READ_AS_WORD_ACRONYMS = setOf(
        "FLAG", "BOSS", "BUFF", "BUG", "DROP", "SOLO", "VIP", "PRO",
        "TOP", "MID", "BOT", "MAP", "GAME", "AUTO", "LYNN"
    )

    /**
     * Vietnamese function/grammatical words de-stressed with secondary stress 'ˌ' in Sea-G2P.
     * Content words (nouns, verbs, adjectives) retain primary stress 'ˈ' for prosodic prominence.
     */
    private val FUNCTION_WORDS_SEC_STRESS = setOf(
        "bị", "bởi", "cho", "chưa", "chẳng", "các", "còn", "của", "dù", "hoặc", "khi", "không", "là", "lúc",
        "mà", "mọi", "mỗi", "như", "nhưng", "những", "nên", "nếu", "phải", "sẽ", "thì", "tới", "từ", "và",
        "vì", "vẫn", "với", "đang", "đã", "được", "đến", "để"
    )

    private fun expandAcronyms(text: String): String {
        return text.replace(Regex("\\b[A-Z]{2,5}\\b")) { match ->
            val acronym = match.value
            if (READ_AS_WORD_ACRONYMS.contains(acronym.uppercase())) {
                acronym
            } else {
                acronym.mapNotNull { ACRONYM_SPELLOUT[it] }.joinToString(" ")
            }
        }
    }

    /**
     * Phonemizes a single Vietnamese syllable or passes through foreign ASCII words.
     */
    private fun phonemizeWord(word: String): String {
        // If not a Vietnamese syllable, return foreign word syllabified with primary stress 'ˈ'
        if (!isVietnameseSyllable(word)) {
            return syllabifyForeignWord(word)
        }

        // Vietnamese is a syllable-timed language where every syllable possesses full lexical tone and duration.
        // Enforcing primary stress 'ˈ' uniformly ensures duration predictor & vector estimator do not compress
        // function words into 1-frame latents and swallow words like "bởi", "vì", "đã", "sẽ", "không", "phải", "các".
        val stressChar = 'ˈ'

        // 1. Extract tone and base characters
        var tone = 1
        val baseBuilder = StringBuilder(word.length)
        for (ch in word) {
            val mapping = TONE_MAP[ch]
            if (mapping != null) {
                baseBuilder.append(mapping.first)
                if (mapping.second > 1) {
                    tone = mapping.second
                }
            } else if (ch == 'đ') {
                baseBuilder.append('đ')
            } else {
                baseBuilder.append(ch)
            }
        }
        val base = baseBuilder.toString()
        if (base.isEmpty()) return word

        // 2. Parse Initial Consonant
        var initial = ""
        var rest = base

        when {
            rest.startsWith("ngh") -> { initial = "ŋ"; rest = rest.substring(3) }
            rest.startsWith("ng") -> { initial = "ŋ"; rest = rest.substring(2) }
            rest.startsWith("nh") -> { initial = "ɲ"; rest = rest.substring(2) }
            rest.startsWith("th") -> { initial = "t"; rest = rest.substring(2) }
            rest.startsWith("tr") -> { initial = "tʃ"; rest = rest.substring(2) }
            rest.startsWith("ch") -> { initial = "tʃ"; rest = rest.substring(2) }
            rest.startsWith("ph") -> { initial = "f"; rest = rest.substring(2) }
            rest.startsWith("kh") -> { initial = "x"; rest = rest.substring(2) }
            rest.startsWith("gh") -> { initial = "ɣ"; rest = rest.substring(2) }
            rest == "gi" -> { initial = "z"; rest = "" }
            rest.startsWith("giê") -> { initial = "z"; rest = rest.substring(1) }
            rest.startsWith("gi") && rest.length > 2 && isVowelChar(rest[2]) -> { initial = "z"; rest = rest.substring(2) }
            rest == "gin" || rest.startsWith("gin") -> { initial = "z"; rest = rest.substring(1) }
            rest.startsWith("qu") -> { initial = "kw"; rest = rest.substring(2) }
            rest.startsWith("đ") -> { initial = "ɗ"; rest = rest.substring(1) }
            rest.startsWith("g") -> { initial = "ɣ"; rest = rest.substring(1) }
            rest.startsWith("d") -> { initial = "z"; rest = rest.substring(1) }
            rest.startsWith("r") -> { initial = "ɹ"; rest = rest.substring(1) }
            rest.startsWith("t") -> { initial = "t̪"; rest = rest.substring(1) }
            rest.startsWith("x") -> { initial = "s"; rest = rest.substring(1) }
            rest.startsWith("s") -> { initial = "s"; rest = rest.substring(1) }
            rest.startsWith("c") || rest.startsWith("k") -> { initial = "k"; rest = rest.substring(1) }
            rest.isNotEmpty() && !isVowelChar(rest[0]) -> {
                initial = rest[0].toString()
                rest = rest.substring(1)
            }
        }

        // If no vowels remaining, check if word was "gi" (nucleus is 'i')
        if (rest.isEmpty()) {
            return if (initial == "z" && base.startsWith("gi")) {
                formatSyllable(initial, "i", "", tone, stressChar)
            } else {
                initial
            }
        }

        // 3. Parse Medial Glide, Nucleus Vowels, and Finals
        // Handle "anh", "ach", "oanh", "oach" special cases (matching Sea-G2P 'e-')
        if (rest == "anh") {
            return formatSyllable(initial, "e-", "ɲ", tone, stressChar)
        }
        if (rest == "ach") {
            return formatSyllable(initial, "e-", "c", tone, stressChar)
        }
        if (rest == "oanh") {
            return formatSyllable(initial + "w", "e-", "ɲ", tone, stressChar)
        }
        if (rest == "oach") {
            return formatSyllable(initial + "w", "e-", "c", tone, stressChar)
        }

        // Handle open syllables with glides (oa, oe, uê, uy, uơ)
        when (rest) {
            "oa" -> return formatSyllable(initial + "w", "aː", "", tone, stressChar)
            "oe" -> return formatSyllable(initial + "w", "ɛ", "", tone, stressChar)
            "uê" -> return formatSyllable(initial + "w", "e", "", tone, stressChar)
            "uy" -> return formatSyllable(initial + "w", "i", "", tone, stressChar)
            "uơ" -> return formatSyllable(initial + "w", "əː", "", tone, stressChar)
        }

        // Handle medial glides before remaining vowel + coda
        var glide = ""
        if ((rest.startsWith("oa") || rest.startsWith("oe") || rest.startsWith("oă") ||
             rest.startsWith("uê") || rest.startsWith("uy") || rest.startsWith("uâ")) &&
            rest.length >= 2) {
            glide = "w"
            rest = rest.substring(1)
        }

        // Match Nucleus Vowels
        var nucleus = ""
        var finalCons = ""

        when {
            rest.startsWith("iê") || rest.startsWith("yê") || rest.startsWith("ia") || rest.startsWith("ya") -> {
                nucleus = "iɛ"
                rest = rest.substring(2)
            }
            rest.startsWith("uô") || rest.startsWith("ua") -> {
                nucleus = "uə"
                rest = rest.substring(2)
            }
            rest.startsWith("ươ") || rest.startsWith("ưa") -> {
                nucleus = "yə"
                rest = rest.substring(2)
            }
            rest.startsWith("uơ") -> {
                nucleus = "əː"
                glide = "w"
                rest = rest.substring(2)
            }
            rest.startsWith("ai") -> { nucleus = "aː"; finalCons = "j"; rest = rest.substring(2) }
            rest.startsWith("ay") -> { nucleus = "a"; finalCons = "j"; rest = rest.substring(2) }
            rest.startsWith("ây") -> { nucleus = "əɪ"; rest = rest.substring(2) }
            rest.startsWith("ao") -> { nucleus = "aː"; finalCons = "w"; rest = rest.substring(2) }
            rest.startsWith("au") -> { nucleus = "a"; finalCons = "w"; rest = rest.substring(2) }
            rest.startsWith("âu") -> { nucleus = "ə"; finalCons = "w"; rest = rest.substring(2) }
            rest.startsWith("ơi") -> { nucleus = "əː"; finalCons = "j"; rest = rest.substring(2) }
            rest.startsWith("ôi") -> { nucleus = "o"; finalCons = "j"; rest = rest.substring(2) }
            rest.startsWith("ui") -> { nucleus = "u"; finalCons = "j"; rest = rest.substring(2) }
            rest.startsWith("ưi") -> { nucleus = "y"; finalCons = "j"; rest = rest.substring(2) }
            rest.startsWith("êu") -> { nucleus = "e"; finalCons = "w"; rest = rest.substring(2) }
            rest.startsWith("iu") -> { nucleus = "i"; finalCons = "w"; rest = rest.substring(2) }
            rest.startsWith("ă") -> { nucleus = "a"; rest = rest.substring(1) }
            rest.startsWith("â") -> { nucleus = "ə"; rest = rest.substring(1) }
            rest.startsWith("ê") -> { nucleus = "e"; rest = rest.substring(1) }
            rest.startsWith("ô") -> { nucleus = "o"; rest = rest.substring(1) }
            rest.startsWith("ơ") -> { nucleus = "əː"; rest = rest.substring(1) }
            rest.startsWith("ư") -> { nucleus = "y"; rest = rest.substring(1) }
            rest.startsWith("e") -> { nucleus = "ɛ"; rest = rest.substring(1) }
            rest.startsWith("oo") -> { nucleus = "ɔ"; rest = rest.substring(2) }
            rest.startsWith("o") -> { nucleus = "ɔ"; rest = rest.substring(1) }
            rest.startsWith("i") || rest.startsWith("y") -> { nucleus = "i"; rest = rest.substring(1) }
            rest.startsWith("u") -> { nucleus = "u"; rest = rest.substring(1) }
            rest.startsWith("a") -> {
                // 'a' in open syllable is lengthened aː, before finals it is aː or a
                nucleus = if (rest.length == 1) "aː" else "aː"
                rest = rest.substring(1)
            }
            rest.isNotEmpty() -> {
                nucleus = rest.take(1)
                rest = rest.substring(1)
            }
        }

        // Match Final Consonants if not matched yet
        if (finalCons.isEmpty() && rest.isNotEmpty()) {
            val validFinalsMap = mapOf(
                "nh" to "ɲ", "ng" to "ŋ", "ch" to "c",
                "c" to if (nucleus == "ɔ" || nucleus == "o") "k" else "c",
                "t" to "t̪", "p" to "p", "m" to "m", "n" to "n",
                "i" to "j", "y" to "j", "o" to "w", "u" to "w"
            )
            finalCons = validFinalsMap[rest] ?: ""
        }

        return formatSyllable(initial + glide, nucleus, finalCons, tone, stressChar)
    }

    private fun isVowelChar(ch: Char): Boolean =
        ch in "aăâeêioôơuưyáàảãạắằẳẵặấầẩẫậéèẻẽẹếềểễệíìỉĩịóòỏõọốồổỗộớờởỡợúùủũụứừửữựýỳỷỹỵ"

    private fun isVietnameseAccentedOrD(ch: Char): Boolean =
        ch in "áàảãạắằẳẵặấầẩẫậéèẻẽẹếềểễệíìỉĩịóòỏõọốồổỗộớờởỡợúùủũụứừửữựýỳỷỹỵđ"

    private fun isBasicVowel(ch: Char): Boolean =
        ch in "aăâeêioôơuưy"

    /**
     * Determines whether an input word conforms to Vietnamese syllable structure.
     */
    private fun isVietnameseSyllable(w: String): Boolean {
        if (w.isEmpty()) return false

        // 1. Letters not in Vietnamese alphabet or hyphenated tokens -> not a single Vietnamese syllable
        if (w.contains('-') || w.any { it == 'w' || it == 'f' || it == 'j' || it == 'z' }) return false

        // 2. Accented vowels or 'đ' -> definitely Vietnamese
        if (w.any { isVietnameseAccentedOrD(it) }) return true

        // 3. Count vowel clusters: Vietnamese is strictly monosyllabic per whitespace token
        var vowelClusters = 0
        var inVowel = false
        for (ch in w) {
            if (isBasicVowel(ch)) {
                if (!inVowel) {
                    vowelClusters++
                    inVowel = true
                }
            } else {
                inVowel = false
            }
        }
        if (vowelClusters != 1) return false

        // 4. Initial consonant check
        val leading = if (w.startsWith("qu") || w.startsWith("gi")) {
            w.take(2)
        } else {
            w.takeWhile { !isBasicVowel(it) }
        }
        val validInitials = setOf(
            "", "b", "c", "ch", "d", "g", "gh", "gi", "h", "k", "kh", "l",
            "m", "n", "ng", "ngh", "nh", "p", "ph", "qu", "r", "s", "t", "th", "tr", "v", "x"
        )
        if (leading !in validInitials) return false

        // 5. Final consonant check
        val trailing = w.takeLastWhile { !isBasicVowel(it) }
        val validFinals = setOf(
            "", "c", "ch", "m", "n", "ng", "nh", "p", "t"
        )
        if (trailing !in validFinals) return false

        return true
    }

    /**
     * Fallback syllabifier for foreign words (Latin, Romaji, loanwords) ensuring each syllable
     * receives primary stress 'ˈ' before its nucleus vowel so VieNeu OT-CFM Duration Predictor
     * does not collapse audio duration.
     */
    private fun syllabifyForeignWord(word: String): String {
        val clean = word.lowercase(Locale.ROOT)
            .replace("'", "")
            .replace("’", "")
            .replace("ck", "k")
            .replace(Regex("c([eiy])"), "s$1")
            .replace('g', 'ɡ')
            .replace('q', 'k')
            .replace("x", "ks")
        if (clean.isEmpty()) return ""

        val mapped = clean
            .replace("sh", "ʃ")
            .replace("ch", "tʃ")
            .replace("ph", "f")
            .replace("th", "t")
            .replace("j", "z")

        val vowels = setOf('a', 'e', 'i', 'o', 'u', 'y')
        val syllables = mutableListOf<String>()
        var curr = StringBuilder()

        for (ch in mapped) {
            curr.append(ch)
            if (ch in vowels) {
                syllables.add(curr.toString())
                curr = StringBuilder()
            }
        }
        if (curr.isNotEmpty()) {
            if (syllables.isNotEmpty()) {
                val last = syllables.removeAt(syllables.size - 1)
                syllables.add(last + curr.toString())
            } else {
                syllables.add(curr.toString())
            }
        }

        return syllables.joinToString(" ") { syl ->
            val vIdx = syl.indexOfFirst { it in vowels }
            if (vIdx >= 0) {
                val onset = syl.substring(0, vIdx)
                val nucleusAndCoda = syl.substring(vIdx)
                "${onset}ˈ$nucleusAndCoda"
            } else {
                syl
            }
        }
    }

    /**
     * Formats syllable components into VieNeu token string:
     * [initial] + [stressChar] + [nucleus] + [toneChar] + [final]
     */
    private fun formatSyllable(
        initial: String,
        nucleus: String,
        finalCons: String,
        tone: Int,
        stressChar: Char = 'ˈ',
    ): String {
        val toneStr = when (tone) {
            2 -> "2"
            3 -> "ɜ"
            4 -> "4"
            5 -> "5"
            6 -> "6"
            else -> ""
        }

        return StringBuilder().apply {
            append(initial)
            append(stressChar)
            append(nucleus)
            append(toneStr)
            append(finalCons)
        }.toString()
    }
}
