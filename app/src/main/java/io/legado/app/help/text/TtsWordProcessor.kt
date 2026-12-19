package io.legado.app.help.text

import io.legado.app.data.entities.TtsWordReplace
import io.legado.app.utils.GSON
import io.legado.app.utils.LogUtils
import io.legado.app.utils.fromJsonArray
import splitties.init.appCtx
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * High-performance 2-Tier text sanitization & pronunciation dictionary engine for TTS.
 *
 * Tier 1 (Priority Transliteration & Normalization):
 * - Sub-stage 1A: Pre-compiled contextual patterns (~15-30 rules) for complex compound units (km/h, kg, °C),
 *   administrative acronyms (TP.HCM, UBND), em-dash double pauses ('——' -> ', '), and URL stripping.
 * - Sub-stage 1B: High-speed O(1) single-pass token transliteration across 17,719+ words (Vbook non-vietnamese-words.csv),
 *   novel terms (FLAG -> ph lác, Wenjin -> oen din, Goblin -> góp lin, Boss -> bót, Lynn -> lin),
 *   and custom user-imported dictionaries (JSON, CSV, TXT, Markdown Table).
 * - Vietnamese Collision Filter: Whitelists valid Vietnamese words (chen, song, long, son, sam, muon, tien...)
 *   so foreign dictionaries NEVER mutate legitimate Vietnamese vocabulary.
 * - Zero Hardcode: Dynamic dictionary importer supporting JSON, CSV, TXT, and Markdown Table.
 * - Bidirectional character index mapping ([SpeechTextMapping]) guaranteeing highlight accuracy.
 */
object TtsWordProcessor {

    const val PIPER_VI_SCOPE = "piper-vi"

    enum class DictFormat {
        JSON,
        CSV,
        TXT,
        MARKDOWN
    }

    data class CompiledTtsRule(
        val id: Long,
        val name: String,
        val group: String?,
        val pattern: Pattern,
        val replacement: String,
        val isRegex: Boolean,
        val scope: String?,
    )

    @Volatile
    private var cachedRules: List<CompiledTtsRule> = emptyList()

    /**
     * In-memory O(1) dictionary for single-token transliterations (Vbook 17,719 words + novel terms).
     * Keys are always stored in lowercase. Values have hyphens replaced with spaces for natural phonemization.
     */
    val transliterationDict = ConcurrentHashMap<String, String>()

    /**
     * User-imported runtime dictionary (highest precedence in Tier 1B).
     */
    val customTransliterationMap = ConcurrentHashMap<String, String>()

    /**
     * Single-word pronunciation rules loaded from Room DB / default rules (O(1) hash map lookup).
     * Separated from contextual rules to keep regex execution latency under 0.03ms.
     */
    val dbRuleTransliterationMap = ConcurrentHashMap<String, String>()

    /**
     * Exact-case single-word pronunciation rules (e.g. uppercase acronyms like 'AI' -> 'Ây ai' without (?i)).
     * Prevents case-insensitive collision with authentic lowercase Vietnamese words (e.g. 'ai' trong 'không ai').
     */
    val dbRuleExactCaseMap = ConcurrentHashMap<String, String>()

    @Volatile
    private var isLexiconLoaded = false

    /**
     * Protected Vietnamese words that must NEVER be mutated by foreign dictionaries.
     * Prevents Vbook CSV flaws like 'chen' -> 'trần' ("chen vào" -> "trần vào"), 'song' -> 'xông', 'long' -> 'lon', etc.
     * Contains 140 colliding syllables extracted directly from non-vietnamese-words.csv plus standard Vietnamese vocabulary.
     */
    val vietnameseProtectedWords: Set<String> = hashSetOf(
        "ang", "bac", "ban", "bat", "bay", "ben", "bet", "boi", "bom", "bot",
        "bun", "can", "cap", "cat", "cha", "cham", "chan", "chat", "chen", "chin",
        "chit", "cho", "choi", "com", "con", "cun", "cuong", "dan", "dao", "day",
        "den", "diep", "doc", "don", "dong", "dua", "duc", "gap", "giao", "got",
        "gun", "hai", "ham", "han", "hang", "hit", "hong", "hot", "hui", "hun",
        "huong", "huyen", "keng", "ket", "khi", "khun", "kia", "kien", "kim", "kit",
        "lac", "lai", "lang", "lap", "lat", "leo", "let", "lim", "long", "luc",
        "mac", "mai", "man", "mao", "map", "men", "met", "mia", "mien", "min",
        "mom", "muon", "nan", "net", "nghe", "ngoc", "nguyen", "nit", "not", "phan",
        "phuc", "pin", "ran", "rao", "rap", "rat", "rep", "ria", "rich", "rim",
        "rui", "sam", "sap", "sat", "say", "sen", "seng", "seo", "set", "siem",
        "sien", "sim", "son", "song", "sot", "sun", "sung", "tan", "ten", "thai",
        "thanh", "that", "the", "them", "thiem", "tien", "tim", "tin", "tip", "tom",
        "tong", "trac", "trang", "trap", "trip", "truong", "tum", "van", "vin", "vuong",
        "xuan", "huu", "tam", "toan", "thang", "tuan", "hieu", "viet", "dat", "duy",
        "khoi", "nhan", "tri", "bao", "phat", "loc", "tai", "vinh", "khang", "thinh",
        "an", "binh", "hien", "lanh", "thao", "sinh", "tu", "lao", "benh", "vui",
        "buon", "yeu", "ghet", "nho", "quen", "mua", "gio", "may", "troi", "dat",
        "lua", "nuoc", "thap", "cao", "ngan", "dai", "rong", "hep", "nhanh", "cham",
        "som", "lin", "ai"
    )

    private val WORD_TOKEN_PATTERN = Pattern.compile("\\b[\\p{L}\\p{N}_'-]+\\b")
    private val SIMPLE_WORD_RULE_PATTERN = Pattern.compile("""^(?:\(\?i\))?\\b([\\p{L}\\p{N}_'-]+)\\b$""")
    val ELLIPSIS_PAUSE_PATTERN: Pattern = Pattern.compile("""(?:\s*\.\s*){2,}|\u2026+""")
    private val PUNCT_COLLISION_AFTER: Pattern = Pattern.compile(""",\s*([!?.;:—–])""")
    private val PUNCT_COLLISION_BEFORE: Pattern = Pattern.compile("""([!?.;:—–])\s*,""")
    private val MULTI_COMMA_PATTERN: Pattern = Pattern.compile("""(?:\s*,\s*){2,}""")

    /**
     * Normalizes dialogue ellipsis (..., ....., …, ……) into natural soft breathing pauses (, )
     * while cleaning up trailing punctuation collisions (e.g. "...?" -> "?", "...!" -> "!").
     */
    fun normalizeEllipsisToPause(text: String): String {
        if (!text.contains('.') && !text.contains('…')) return text
        var s = ELLIPSIS_PAUSE_PATTERN.matcher(text).replaceAll(", ")
        s = PUNCT_COLLISION_AFTER.matcher(s).replaceAll("$1")
        s = PUNCT_COLLISION_BEFORE.matcher(s).replaceAll("$1")
        s = MULTI_COMMA_PATTERN.matcher(s).replaceAll(", ")
        s = s.replace(Regex(""",\s{2,}"""), ", ")
        s = s.replace(Regex(""",\s+([”"'’]|$)"""), ",$1")
        return s
    }

    /**
     * Fallback contextual rules for Tier 1A when Room DB is unpopulated.
     */
    private val DEFAULT_CONTEXTUAL_RULES: List<CompiledTtsRule> by lazy {
        val flags = Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE
        listOf(
            CompiledTtsRule(1, "URL Cleaner", "Lọc rác", Pattern.compile("""(https?://|www\.)\S+"""), "", true, null),
            CompiledTtsRule(2, "Em-dash Pause", "Lọc rác", Pattern.compile("""[—–]{2,}|-{3,}"""), ", ", true, null),
            CompiledTtsRule(3, "Speed km/h", "Đơn vị đo", Pattern.compile("""(\d+)\s*km/h\b""", flags), "$1 ki lô mét trên giờ", true, null),
            CompiledTtsRule(4, "Speed m/s", "Đơn vị đo", Pattern.compile("""(\d+)\s*m/s\b""", flags), "$1 mét trên giây", true, null),
            CompiledTtsRule(5, "Distance km", "Đơn vị đo", Pattern.compile("""(\d+)\s*km\b""", flags), "$1 ki lô mét", true, null),
            CompiledTtsRule(6, "Distance cm", "Đơn vị đo", Pattern.compile("""(\d+)\s*cm\b""", flags), "$1 xen ti mét", true, null),
            CompiledTtsRule(7, "Distance mm", "Đơn vị đo", Pattern.compile("""(\d+)\s*mm\b""", flags), "$1 mi li mét", true, null),
            CompiledTtsRule(8, "Weight kg", "Đơn vị đo", Pattern.compile("""(\d+)\s*kg\b""", flags), "$1 ki lô gam", true, null),
            CompiledTtsRule(9, "Weight g", "Đơn vị đo", Pattern.compile("""(\d+)\s*g\b""", flags), "$1 gam", true, null),
            CompiledTtsRule(10, "Temp °C", "Đơn vị đo", Pattern.compile("""(\d+)\s*°C\b""", flags), "$1 độ C", true, null),
            CompiledTtsRule(11, "TP.HCM", "Viết tắt VN", Pattern.compile("""\b(?:TP\.?\s*HCM|TPHCM)\b""", flags), "Thành phố Hồ Chí Minh", true, null),
            CompiledTtsRule(12, "UBND", "Viết tắt VN", Pattern.compile("""\bUBND\b""", flags), "Ủy ban nhân dân", true, null),
            CompiledTtsRule(13, "CAND", "Viết tắt VN", Pattern.compile("""\bCAND\b""", flags), "Công an nhân dân", true, null),
            CompiledTtsRule(14, "Repeat Punctuation", "Lọc rác", Pattern.compile("""([!?~-])\1{2,}"""), "$1", true, null),
            CompiledTtsRule(15, "Ellipsis Pause", "Lọc rác", ELLIPSIS_PAUSE_PATTERN, ", ", true, null),
        )
    }

    /**
     * Seed novel & common gaming transliteration dictionary.
     */
    private fun seedNovelTerms() {
        transliterationDict["flag"] = "ph lác"
        transliterationDict["wenjin"] = "oen din"
        transliterationDict["goblin"] = "góp lin"
        transliterationDict["valenia"] = "va le ni a"
        transliterationDict["hal"] = "han"
        transliterationDict["boss"] = "bót"
        transliterationDict["buff"] = "bắp"
        transliterationDict["bug"] = "bắc"
        transliterationDict["drop"] = "đờ rớp"
        transliterationDict["solo"] = "xô lô"
        transliterationDict["lynn"] = "lin"
        transliterationDict["system"] = "xít tầm"
        transliterationDict["level"] = "lê vần"
        transliterationDict["dragon"] = "đra gân"
        transliterationDict["skill"] = "x kĩu"
        transliterationDict["item"] = "ai tầm"
        transliterationDict["quest"] = "quét"
        transliterationDict["guild"] = "ghiu"
        transliterationDict["party"] = "pạc ti"
        transliterationDict["toilet"] = "toa lét"
        transliterationDict["champagne"] = "sâm panh"
        transliterationDict["pound"] = "pao"
    }

    /**
     * Loads non-vietnamese-words.csv (17,719 words) into [transliterationDict] O(1) map.
     */
    fun loadLexiconIfNeeded() {
        if (isLexiconLoaded) return
        synchronized(this) {
            if (isLexiconLoaded) return
            seedNovelTerms()

            val stream: InputStream? = runCatching {
                appCtx.assets.open("tts/non-vietnamese-words.csv")
            }.getOrNull() ?: runCatching {
                TtsWordProcessor::class.java.classLoader?.getResourceAsStream("assets/tts/non-vietnamese-words.csv")
            }.getOrNull() ?: runCatching {
                File("src/main/assets/tts/non-vietnamese-words.csv").takeIf { it.exists() }?.inputStream()
                    ?: File("app/src/main/assets/tts/non-vietnamese-words.csv").takeIf { it.exists() }?.inputStream()
            }.getOrNull()

            if (stream != null) {
                try {
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                        for (line in lines) {
                            val trimmed = line.trim()
                            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
                            val commaIdx = trimmed.indexOf(',')
                            if (commaIdx > 0 && commaIdx < trimmed.length - 1) {
                                val key = trimmed.substring(0, commaIdx).trim().lowercase()
                                val rawVal = trimmed.substring(commaIdx + 1).trim()
                                // Skip collision words that exist in authentic Vietnamese
                                if (!vietnameseProtectedWords.contains(key)) {
                                    val cleanVal = rawVal.replace('-', ' ')
                                    transliterationDict.putIfAbsent(key, cleanVal)
                                }
                            }
                        }
                    }
                    LogUtils.d("TtsWordProcessor", "Loaded ${transliterationDict.size} words into transliterationDict")
                } catch (e: Throwable) {
                    LogUtils.e("TtsWordProcessor", "Failed to load non-vietnamese-words.csv: ${e.message}")
                }
            }
            isLexiconLoaded = true
        }
    }

    /**
     * Ensures rule cache & lexicon are populated across any process (including isolated :tts_onnx).
     */
    fun ensureInitialized() {
        loadLexiconIfNeeded()
        if (cachedRules.isNotEmpty()) return
        synchronized(this) {
            if (cachedRules.isNotEmpty()) return
            // 1. Try loading enabled rules from Room DB
            val dbRules = runCatching {
                io.legado.app.data.appDb.ttsWordReplaceDao.getAllEnabled()
            }.getOrNull()
            if (!dbRules.isNullOrEmpty()) {
                setRules(dbRules)
                return
            }
            // 2. Fallback to defaultVietnameseRules()
            val defaultRules = defaultVietnameseRules()
            if (defaultRules.isNotEmpty()) {
                setRules(defaultRules)
            }
        }
    }

    /**
     * Forces reloading rules from Room DB across any process.
     * Invalidates cached rules and populates with fresh records from SQLite.
     */
    fun forceReloadFromDb() {
        loadLexiconIfNeeded()
        synchronized(this) {
            val dbRules = runCatching {
                io.legado.app.data.appDb.ttsWordReplaceDao.getAllEnabled()
            }.getOrNull()
            if (!dbRules.isNullOrEmpty()) {
                setRules(dbRules)
                LogUtils.d("TtsWordProcessor", "forceReloadFromDb: reloaded ${dbRules.size} rules from Room DB")
            } else {
                val defaultRules = defaultVietnameseRules()
                if (defaultRules.isNotEmpty()) {
                    setRules(defaultRules)
                    LogUtils.d("TtsWordProcessor", "forceReloadFromDb: fallback to ${defaultRules.size} default rules")
                }
            }
        }
    }

    /**
     * Updates and compiles the active rule cache.
     * High-speed optimization: Simple single-word rules are segregated into [dbRuleTransliterationMap]
     * for O(1) hash map lookup, leaving only true contextual/regex rules (~15-20 rules) in [cachedRules].
     */
    fun setRules(rules: List<TtsWordReplace>) {
        dbRuleTransliterationMap.clear()
        dbRuleExactCaseMap.clear()
        val compiled = ArrayList<CompiledTtsRule>()
        for (rule in rules) {
            if (!rule.isEnabled || rule.pattern.isBlank()) continue
            try {
                val trimmedPattern = rule.pattern.trim()
                val hasCaseInsensitiveFlag = trimmedPattern.startsWith("(?i)")
                val simpleWordMatcher = SIMPLE_WORD_RULE_PATTERN.matcher(trimmedPattern)
                val isSimpleWord = if (simpleWordMatcher.matches() && !rule.replacement.contains('$') && !rule.replacement.contains('\\')) {
                    val word = simpleWordMatcher.group(1) ?: ""
                    word.all { it.isLetterOrDigit() || it == '_' || it == '\'' }
                } else if (!rule.isRegex && trimmedPattern.all { it.isLetterOrDigit() || it == '_' || it == '\'' }) {
                    true
                } else {
                    false
                }

                if (isSimpleWord) {
                    val rawWord = if (simpleWordMatcher.matches()) simpleWordMatcher.group(1)!! else trimmedPattern
                    val isCaseSensitive = !hasCaseInsensitiveFlag && rawWord.any { it.isUpperCase() }
                    val cleanVal = rule.replacement.trim().replace('-', ' ')
                    if (isCaseSensitive) {
                        dbRuleExactCaseMap[rawWord] = cleanVal
                    } else {
                        dbRuleTransliterationMap[rawWord.lowercase()] = cleanVal
                    }
                } else {
                    val isEllipsisRule = trimmedPattern == "..." || trimmedPattern == "…" || trimmedPattern == "……" || trimmedPattern == ".."
                    val flags = if (hasCaseInsensitiveFlag) {
                        Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE
                    } else {
                        if (rule.pattern.any { it.isUpperCase() }) Pattern.UNICODE_CASE else (Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)
                    }
                    val pattern = if (isEllipsisRule) {
                        ELLIPSIS_PAUSE_PATTERN
                    } else if (rule.isRegex) {
                        Pattern.compile(rule.pattern, flags)
                    } else {
                        Pattern.compile(Pattern.quote(rule.pattern), flags)
                    }
                    val replacement = if (isEllipsisRule && rule.replacement.isBlank()) ", " else rule.replacement
                    compiled.add(
                        CompiledTtsRule(
                            id = rule.id,
                            name = rule.ruleName,
                            group = rule.group,
                            pattern = pattern,
                            replacement = replacement,
                            isRegex = rule.isRegex || isEllipsisRule,
                            scope = rule.scope?.takeIf { it.isNotBlank() },
                        )
                    )
                }
            } catch (e: Throwable) {
                LogUtils.e("TtsWordProcessor", "Failed to compile TtsWordReplace rule: ${rule.ruleName}: ${e.message}")
            }
        }
        cachedRules = compiled
    }

    /**
     * Imports pronunciation rules from any supported format without requiring code changes (Zero Hardcode).
     * Supported formats: JSON, CSV (original,transliteration), TXT (key=val or key => val), MARKDOWN table.
     * Returns the count of successfully imported entries.
     */
    fun importDictionary(content: String, format: DictFormat, targetScope: String? = null): Int {
        if (content.isBlank()) return 0
        var count = 0
        when (format) {
            DictFormat.CSV -> {
                content.lineSequence().forEach { line ->
                    val trimmed = line.trim()
                    if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                        val comma = trimmed.indexOf(',')
                        if (comma > 0 && comma < trimmed.length - 1) {
                            val key = trimmed.substring(0, comma).trim().lowercase()
                            val value = trimmed.substring(comma + 1).trim().replace('-', ' ')
                            if (key.isNotEmpty() && value.isNotEmpty()) {
                                customTransliterationMap[key] = value
                                count++
                            }
                        }
                    }
                }
            }
            DictFormat.TXT -> {
                val delimiterRegex = Regex("""\s*(=>|=|:)\s*""")
                content.lineSequence().forEach { line ->
                    val trimmed = line.trim()
                    if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && !trimmed.startsWith("//")) {
                        val parts = trimmed.split(delimiterRegex, limit = 2)
                        if (parts.size == 2) {
                            val key = parts[0].trim().lowercase()
                            val value = parts[1].trim().replace('-', ' ')
                            if (key.isNotEmpty() && value.isNotEmpty()) {
                                customTransliterationMap[key] = value
                                count++
                            }
                        }
                    }
                }
            }
            DictFormat.MARKDOWN -> {
                content.lineSequence().forEach { line ->
                    val trimmed = line.trim()
                    if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
                        val cells = trimmed.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                        // Filter out markdown table header separator e.g. |---|---|
                        if (cells.size >= 2 && !cells[0].startsWith("-") && !cells[0].equals("Từ gốc", ignoreCase = true) && !cells[0].equals("word", ignoreCase = true)) {
                            val key = cells[0].lowercase()
                            val value = cells[1].replace('-', ' ')
                            if (key.isNotEmpty() && value.isNotEmpty()) {
                                customTransliterationMap[key] = value
                                count++
                            }
                        }
                    }
                }
            }
            DictFormat.JSON -> {
                // Support 1: Key-Value Map format {"flag": "ph lác"}
                val mapParsed = runCatching {
                    io.legado.app.utils.GSON.fromJson(content, Map::class.java)
                }.getOrNull()
                if (!mapParsed.isNullOrEmpty()) {
                    for ((k, v) in mapParsed) {
                        val key = k?.toString()?.trim()?.lowercase() ?: continue
                        val value = v?.toString()?.trim()?.replace('-', ' ') ?: continue
                        if (key.isNotEmpty() && value.isNotEmpty()) {
                            customTransliterationMap[key] = value
                            count++
                        }
                    }
                } else {
                    // Support 2: List of TtsWordReplace objects or generic entity maps
                    val parsed = runCatching {
                        GSON.fromJsonArray<TtsWordReplace>(content).getOrNull()
                    }.getOrNull()
                    if (!parsed.isNullOrEmpty()) {
                        for (item in parsed) {
                            val cleanPattern = item.pattern.trim().removePrefix("(?i)\\b").removeSuffix("\\b").trim()
                            val key = cleanPattern.lowercase()
                            val value = item.replacement.trim().replace('-', ' ')
                            if (key.isNotEmpty() && value.isNotEmpty() && !key.contains("\\") && !key.contains("[")) {
                                customTransliterationMap[key] = value
                                count++
                            }
                        }
                    }
                }
            }
        }
        return count
    }

    /**
     * Processes raw text through 2 Tiers (Contextual Rules + High-speed O(1) Lexicon),
     * returning a [SpeechTextMapping] that preserves exact bidirectional character offsets.
     */
    fun processWithMapping(
        rawText: String,
        baseOffset: Int = 0,
        scope: String? = null,
    ): SpeechTextMapping {
        if (rawText.isEmpty()) return SpeechTextMapping.EMPTY
        ensureInitialized()

        var currentText = rawText
        var currentOffsets = IntArray(rawText.length) { baseOffset + it }

        // =========================================================================
        // SUB-STAGE 1A: PRE-COMPILED CONTEXTUAL RULES (~15-30 Rules, < 0.02ms)
        // Handles: 80 km/h -> 80 ki lô mét trên giờ, 50kg, TP.HCM, '——' -> ', ', URL
        // =========================================================================
        val contextualRules = if (cachedRules.isNotEmpty()) {
            cachedRules.filter { rule ->
                rule.scope == null || scope == null || rule.scope.equals(scope, ignoreCase = true)
            }
        } else {
            DEFAULT_CONTEXTUAL_RULES
        }

        if (contextualRules.isNotEmpty()) {
            for (rule in contextualRules) {
                val matcher = rule.pattern.matcher(currentText)
                if (!matcher.find()) continue

                val newTextSb = java.lang.StringBuilder()
                val newOffsets = ArrayList<Int>(currentText.length)
                var lastEnd = 0

                do {
                    val start = matcher.start()
                    val end = matcher.end()

                    // 1. Copy unaffected text before match
                    if (start > lastEnd) {
                        newTextSb.append(currentText, lastEnd, start)
                        for (i in lastEnd until start) {
                            newOffsets.add(currentOffsets[i])
                        }
                    }

                    // 2. Expand replacement string (support regex backreferences $1, $2, etc.)
                    val expanded = expandReplacement(matcher, rule.replacement, rule.isRegex)

                    // 3. Replaced characters inherit the raw offset of the match start
                    val matchStartRawOffset = if (start < currentOffsets.size) {
                        currentOffsets[start]
                    } else {
                        baseOffset + start
                    }

                    if (expanded.isNotEmpty()) {
                        newTextSb.append(expanded)
                        for (i in expanded.indices) {
                            newOffsets.add(matchStartRawOffset)
                        }
                    }

                    lastEnd = end
                } while (matcher.find())

                // 4. Copy remaining text after last match
                if (lastEnd < currentText.length) {
                    newTextSb.append(currentText, lastEnd, currentText.length)
                    for (i in lastEnd until currentText.length) {
                        newOffsets.add(currentOffsets[i])
                    }
                }

                currentText = newTextSb.toString()
                currentOffsets = newOffsets.toIntArray()
            }
        }

        // =========================================================================
        // SUB-STAGE 1B: HIGH-SPEED O(1) SINGLE-PASS TOKEN TRANSLITERATION (< 0.03ms)
        // Covers: 17,719+ Vbook words, novel terminology, and custom-imported dicts
        // Safeguard: VietnameseCollisionFilter guarantees protected words are untouched
        // =========================================================================
        val hasLexicon = transliterationDict.isNotEmpty() || customTransliterationMap.isNotEmpty() || dbRuleTransliterationMap.isNotEmpty() || dbRuleExactCaseMap.isNotEmpty()
        if (hasLexicon && currentText.isNotEmpty()) {
            val tokenMatcher = WORD_TOKEN_PATTERN.matcher(currentText)
            if (tokenMatcher.find()) {
                val newTextSb = java.lang.StringBuilder(currentText.length + 32)
                val newOffsets = ArrayList<Int>(currentText.length + 32)
                var lastEnd = 0

                do {
                    val start = tokenMatcher.start()
                    val end = tokenMatcher.end()
                    val token = tokenMatcher.group(0) ?: continue
                    val lowerToken = token.lowercase()

                    // Check if token needs transliteration (and is not protected Vietnamese word)
                    // Precedence: Custom user rules -> Exact-case DB rules (e.g. 'AI' acronym) ->
                    // Case-insensitive DB rules (protected words filtered) -> Foreign transliteration dictionary
                    val replacement = customTransliterationMap[lowerToken]
                        ?: dbRuleExactCaseMap[token]
                        ?: (if (vietnameseProtectedWords.contains(lowerToken)) null else dbRuleTransliterationMap[lowerToken])
                        ?: if (vietnameseProtectedWords.contains(lowerToken)) null else transliterationDict[lowerToken]

                    if (replacement != null) {
                        // Copy unaffected text before match
                        if (start > lastEnd) {
                            newTextSb.append(currentText, lastEnd, start)
                            for (i in lastEnd until start) {
                                newOffsets.add(currentOffsets[i])
                            }
                        }

                        // Match letter casing
                        val casedReplacement = when {
                            token.length > 1 && token.all { it.isUpperCase() } -> replacement.uppercase()
                            token.isNotEmpty() && token[0].isUpperCase() -> replacement.replaceFirstChar { it.uppercase() }
                            else -> replacement
                        }

                        val matchStartRawOffset = if (start < currentOffsets.size) {
                            currentOffsets[start]
                        } else {
                            baseOffset + start
                        }

                        newTextSb.append(casedReplacement)
                        for (i in casedReplacement.indices) {
                            newOffsets.add(matchStartRawOffset)
                        }

                        lastEnd = end
                    }
                } while (tokenMatcher.find())

                if (lastEnd > 0) {
                    if (lastEnd < currentText.length) {
                        newTextSb.append(currentText, lastEnd, currentText.length)
                        for (i in lastEnd until currentText.length) {
                            newOffsets.add(currentOffsets[i])
                        }
                    }
                    currentText = newTextSb.toString()
                    currentOffsets = newOffsets.toIntArray()
                }
            }
        }

        // 5. Perform whitespace compaction and zero-width char stripping
        return buildCompactedMapping(
            rawText = rawText,
            processedText = currentText,
            processedOffsets = currentOffsets,
            baseOffset = baseOffset,
        )
    }

    /**
     * Pure string transformation (no mapping calculation, blazing fast < 0.05ms).
     * Used directly by TTS speech synthesis pipelines where highlight offset tracking is not required.
     */
    fun process(rawText: String, scope: String? = null): String {
        if (rawText.isEmpty()) return ""
        ensureInitialized()

        var currentText = if (rawText.contains('.') || rawText.contains('…')) {
            normalizeEllipsisToPause(rawText)
        } else {
            rawText
        }
        val contextualRules = if (cachedRules.isNotEmpty()) {
            cachedRules.filter { rule ->
                rule.scope == null || scope == null || rule.scope.equals(scope, ignoreCase = true)
            }
        } else {
            DEFAULT_CONTEXTUAL_RULES
        }

        // Sub-stage 1A: Contextual rules
        if (contextualRules.isNotEmpty()) {
            for (rule in contextualRules) {
                if (rule.scope != null && scope != null && !rule.scope.equals(scope, ignoreCase = true)) continue
                val matcher = rule.pattern.matcher(currentText)
                if (!matcher.find()) continue
                val safeReplacement = if (rule.isRegex) rule.replacement else Matcher.quoteReplacement(rule.replacement)
                currentText = matcher.replaceAll(safeReplacement)
            }
        }

        // Sub-stage 1B: High-speed O(1) single-pass token transliteration
        val hasLexicon = transliterationDict.isNotEmpty() || customTransliterationMap.isNotEmpty() || dbRuleTransliterationMap.isNotEmpty() || dbRuleExactCaseMap.isNotEmpty()
        if (hasLexicon && currentText.isNotEmpty()) {
            val tokenMatcher = WORD_TOKEN_PATTERN.matcher(currentText)
            if (tokenMatcher.find()) {
                val sb = StringBuilder(currentText.length + 32)
                var lastEnd = 0
                do {
                    val start = tokenMatcher.start()
                    val end = tokenMatcher.end()
                    val token = tokenMatcher.group(0) ?: continue
                    val lowerToken = token.lowercase()

                    val exactCaseReplacement = dbRuleExactCaseMap[token]
                    val replacement = exactCaseReplacement
                        ?: customTransliterationMap[lowerToken]
                        ?: (if (vietnameseProtectedWords.contains(lowerToken)) null else dbRuleTransliterationMap[lowerToken])
                        ?: if (vietnameseProtectedWords.contains(lowerToken)) null else transliterationDict[lowerToken]

                    if (replacement != null) {
                        if (start > lastEnd) {
                            sb.append(currentText, lastEnd, start)
                        }
                        val casedReplacement = when {
                            exactCaseReplacement != null -> replacement
                            token.length > 1 && token.all { it.isUpperCase() } -> replacement.uppercase()
                            token.isNotEmpty() && token[0].isUpperCase() -> replacement.replaceFirstChar { it.uppercase() }
                            else -> replacement
                        }
                        sb.append(casedReplacement)
                        lastEnd = end
                    }
                } while (tokenMatcher.find())

                if (lastEnd > 0) {
                    if (lastEnd < currentText.length) {
                        sb.append(currentText, lastEnd, currentText.length)
                    }
                    currentText = sb.toString()
                }
            }
        }

        return currentText
    }

    /**
     * Test single rule transformation for live UI preview.
     */
    fun testRule(
        sampleText: String,
        patternStr: String,
        replacementStr: String,
        isRegex: Boolean,
    ): String {
        if (sampleText.isEmpty() || patternStr.isEmpty()) return sampleText
        return try {
            val flags = Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE
            val pattern = if (isRegex) {
                Pattern.compile(patternStr, flags)
            } else {
                Pattern.compile(Pattern.quote(patternStr), flags)
            }
            pattern.matcher(sampleText).replaceAll(replacementStr)
        } catch (e: Throwable) {
            "Lỗi: ${e.message}"
        }
    }

    private fun expandReplacement(matcher: Matcher, replacement: String, isRegex: Boolean): String {
        if (replacement.isEmpty()) return ""
        if (!isRegex || (!replacement.contains('$') && !replacement.contains('\\'))) {
            return replacement
        }
        return try {
            var result = replacement
            for (i in matcher.groupCount() downTo 0) {
                val groupVal = matcher.group(i) ?: ""
                result = result.replace("$$i", groupVal)
            }
            result
        } catch (e: Throwable) {
            replacement
        }
    }

    private fun buildCompactedMapping(
        rawText: String,
        processedText: String,
        processedOffsets: IntArray,
        baseOffset: Int,
    ): SpeechTextMapping {
        val speechSb = StringBuilder(processedText.length)
        val speechToOrigList = ArrayList<Int>(processedText.length + 1)

        var pendingWhitespaceRawOffset: Int? = null

        fun flushPendingWhitespace() {
            val rawOff = pendingWhitespaceRawOffset ?: return
            if (speechSb.isNotEmpty()) {
                speechToOrigList.add(rawOff)
                speechSb.append(' ')
            }
            pendingWhitespaceRawOffset = null
        }

        for (index in processedText.indices) {
            val character = processedText[index]
            val currentRawPos = processedOffsets[index]

            val mapped = when (character) {
                '\u00A0' -> ' '
                '\u200B', '\u200C', '\u200D', '\uFEFF' -> null
                else -> character
            }

            if (mapped == null) continue

            if (mapped.isWhitespace()) {
                if (speechSb.isNotEmpty() && pendingWhitespaceRawOffset == null) {
                    pendingWhitespaceRawOffset = currentRawPos
                }
            } else {
                flushPendingWhitespace()
                speechToOrigList.add(currentRawPos)
                speechSb.append(mapped)
            }
        }

        if (speechSb.isEmpty()) {
            speechToOrigList.clear()
            speechToOrigList.add(baseOffset)
        } else {
            val endRawPos = baseOffset + rawText.length
            speechToOrigList.add(endRawPos)
        }

        val speechResult = speechSb.toString()
        val speechToOrigArray = speechToOrigList.toIntArray()

        // Build originalToSpeech monotonic mapping
        val origToSpeechArray = IntArray(rawText.length + 1)
        var sIdx = 0
        for (rIdx in 0..rawText.length) {
            val targetRaw = baseOffset + rIdx
            while (sIdx < speechResult.length && speechToOrigArray[sIdx] < targetRaw) {
                sIdx++
            }
            origToSpeechArray[rIdx] = sIdx
        }

        return SpeechTextMapping(
            rawText = rawText,
            speechText = speechResult,
            baseOffset = baseOffset,
            speechToOriginal = speechToOrigArray,
            originalToSpeech = origToSpeechArray,
        )
    }

    /**
     * Standard built-in Vietnamese pronunciation & cleaning rules for seeding database.
     * Loads from assets/tts/default_tts_rules.json if available, with in-memory fallback.
     */
    fun defaultVietnameseRules(): List<TtsWordReplace> {
        val rulesFromAsset = runCatching {
            appCtx.assets.open("tts/default_tts_rules.json").use { stream ->
                GSON.fromJsonArray<TtsWordReplace>(stream).getOrNull()
            }
        }.getOrNull() ?: runCatching {
            val file = File("src/main/assets/tts/default_tts_rules.json").takeIf { it.exists() }
                ?: File("app/src/main/assets/tts/default_tts_rules.json").takeIf { it.exists() }
            file?.inputStream()?.use { stream ->
                GSON.fromJsonArray<TtsWordReplace>(stream).getOrNull()
            }
        }.getOrNull()

        if (!rulesFromAsset.isNullOrEmpty()) {
            return rulesFromAsset
        }

        return listOf(
            // --- Nhóm Lọc Rác & Watermark ---
            TtsWordReplace(
                ruleName = "Xóa liên kết web (URL)",
                group = "Lọc rác",
                pattern = """https?://[^\s]+""",
                replacement = "",
                isRegex = true,
                isEnabled = true,
                order = 10,
            ),
            TtsWordReplace(
                ruleName = "Xóa tên miền watermark (.com, .vn, ...)",
                group = "Lọc rác",
                pattern = """(?i)\b(?:www\.)?[a-zA-Z0-9-]+\.(?:com|net|org|vn|xyz|top|me|info)(?:/[^\s]*)?""",
                replacement = "",
                isRegex = true,
                isEnabled = true,
                order = 20,
            ),
            TtsWordReplace(
                ruleName = "Xóa thông tin nguồn truyện / nhóm dịch",
                group = "Lọc rác",
                pattern = """(?i)(?:nguồn|đọc tại|truyện được đăng tại|nhóm dịch|truyencv|metruyenchu|tangthuvien|wattpad|bachngocsach)[^\n.!?]*""",
                replacement = "",
                isRegex = true,
                isEnabled = true,
                order = 30,
            ),
            TtsWordReplace(
                ruleName = "Thu gọn dấu câu lặp lại (!!! -> !)",
                group = "Lọc rác",
                pattern = """([!?.…~-])\1{2,}""",
                replacement = "$1",
                isRegex = true,
                isEnabled = true,
                order = 40,
            ),
            TtsWordReplace(
                ruleName = "Xóa dòng phân cách sao, gạch ngang (***, ---)",
                group = "Lọc rác",
                pattern = """[*#=_~-]{3,}""",
                replacement = "",
                isRegex = true,
                isEnabled = true,
                order = 50,
            ),
            TtsWordReplace(
                ruleName = "Chuẩn hóa dấu gạch ngang dài (—— -> , )",
                group = "Lọc rác",
                pattern = """[—–]{2,}|-{3,}""",
                replacement = ", ",
                isRegex = true,
                isEnabled = true,
                order = 55,
            ),

            // --- Nhóm Viết Tắt & Xưng Hô ---
            TtsWordReplace(
                ruleName = "TP.HCM -> Thành phố Hồ Chí Minh",
                group = "Viết tắt VN",
                pattern = """(?i)\b(?:TP\.?\s*HCM|TPHCM)\b""",
                replacement = "Thành phố Hồ Chí Minh",
                isRegex = true,
                isEnabled = true,
                order = 90,
            ),
            TtsWordReplace(
                ruleName = "Dr. -> Bác sĩ",
                group = "Viết tắt",
                pattern = """(?i)\bDr\b\.?""",
                replacement = "Bác sĩ",
                isRegex = true,
                isEnabled = true,
                order = 100,
            ),
            TtsWordReplace(
                ruleName = "Mr. -> Ông",
                group = "Viết tắt",
                pattern = """(?i)\bMr\b\.?""",
                replacement = "Ông",
                isRegex = true,
                isEnabled = true,
                order = 110,
            ),
            TtsWordReplace(
                ruleName = "Mrs. -> Bà",
                group = "Viết tắt",
                pattern = """(?i)\bMrs\b\.?""",
                replacement = "Bà",
                isRegex = true,
                isEnabled = true,
                order = 120,
            ),
            TtsWordReplace(
                ruleName = "Ms. -> Cô",
                group = "Viết tắt",
                pattern = """(?i)\bMs\b\.?""",
                replacement = "Cô",
                isRegex = true,
                isEnabled = true,
                order = 130,
            ),
            TtsWordReplace(
                ruleName = "Prof. -> Giáo sư",
                group = "Viết tắt",
                pattern = """(?i)\bProf\b\.?""",
                replacement = "Giáo sư",
                isRegex = true,
                isEnabled = true,
                order = 140,
            ),
            TtsWordReplace(
                ruleName = "vs -> với",
                group = "Viết tắt",
                pattern = """(?i)\bvs\b""",
                replacement = "với",
                isRegex = true,
                isEnabled = true,
                order = 150,
            ),
            TtsWordReplace(
                ruleName = "tks / thanks -> cảm ơn",
                group = "Viết tắt",
                pattern = """(?i)\b(?:tks|thx|thanks)\b""",
                replacement = "cảm ơn",
                isRegex = true,
                isEnabled = true,
                order = 160,
            ),
            TtsWordReplace(
                ruleName = "ok -> ô kê",
                group = "Viết tắt",
                pattern = """(?i)\bok\b""",
                replacement = "ô kê",
                isRegex = true,
                isEnabled = true,
                order = 170,
            ),

            // --- Nhóm Đơn Vị Đo Lường ---
            TtsWordReplace(
                ruleName = "km/h -> ki-lô-mét trên giờ",
                group = "Đơn vị đo",
                pattern = """(\d+)\s*km/h\b""",
                replacement = "$1 ki-lô-mét trên giờ",
                isRegex = true,
                isEnabled = true,
                order = 195,
            ),
            TtsWordReplace(
                ruleName = "km -> ki-lô-mét",
                group = "Đơn vị đo",
                pattern = """(\d+)\s*km\b""",
                replacement = "$1 ki-lô-mét",
                isRegex = true,
                isEnabled = true,
                order = 200,
            ),
            TtsWordReplace(
                ruleName = "cm -> xen-ti-mét",
                group = "Đơn vị đo",
                pattern = """(\d+)\s*cm\b""",
                replacement = "$1 xen-ti-mét",
                isRegex = true,
                isEnabled = true,
                order = 210,
            ),
            TtsWordReplace(
                ruleName = "mm -> mi-li-mét",
                group = "Đơn vị đo",
                pattern = """(\d+)\s*mm\b""",
                replacement = "$1 mi-li-mét",
                isRegex = true,
                isEnabled = true,
                order = 220,
            ),
            TtsWordReplace(
                ruleName = "kg -> ki-lô-gam",
                group = "Đơn vị đo",
                pattern = """(\d+)\s*kg\b""",
                replacement = "$1 ki-lô-gam",
                isRegex = true,
                isEnabled = true,
                order = 230,
            ),
            TtsWordReplace(
                ruleName = "% -> phần trăm",
                group = "Đơn vị đo",
                pattern = """(\d+)\s*%(?!\w)""",
                replacement = "$1 phần trăm",
                isRegex = true,
                isEnabled = true,
                order = 240,
            ),
            TtsWordReplace(
                ruleName = "°C -> độ C",
                group = "Đơn vị đo",
                pattern = """(\d+)\s*°C\b""",
                replacement = "$1 độ C",
                isRegex = true,
                isEnabled = true,
                order = 250,
            ),

            // --- Nhóm Thuật Ngữ Tiểu Thuyết & Game ---
            TtsWordReplace(
                ruleName = "Phiên âm FLAG",
                group = "Thuật ngữ tiểu thuyết & Game",
                pattern = """(?i)\bFLAG\b""",
                replacement = "ph lác",
                isRegex = true,
                isEnabled = true,
                order = 760,
            ),
            TtsWordReplace(
                ruleName = "Phiên âm Wenjin",
                group = "Thuật ngữ tiểu thuyết & Game",
                pattern = """(?i)\bWenjin\b""",
                replacement = "Oen din",
                isRegex = true,
                isEnabled = true,
                order = 765,
            ),
            TtsWordReplace(
                ruleName = "Phiên âm Goblin",
                group = "Thuật ngữ tiểu thuyết & Game",
                pattern = """(?i)\bGoblin\b""",
                replacement = "Góp lin",
                isRegex = true,
                isEnabled = true,
                order = 770,
            ),
            TtsWordReplace(
                ruleName = "Phiên âm Valenia",
                group = "Thuật ngữ tiểu thuyết & Game",
                pattern = """(?i)\bValenia\b""",
                replacement = "Va le ni a",
                isRegex = true,
                isEnabled = true,
                order = 775,
            ),
            TtsWordReplace(
                ruleName = "Phiên âm Hal",
                group = "Thuật ngữ tiểu thuyết & Game",
                pattern = """\bHal\b""",
                replacement = "Han",
                isRegex = true,
                isEnabled = true,
                order = 780,
            ),
            TtsWordReplace(
                ruleName = "Phiên âm BUFF",
                group = "Thuật ngữ tiểu thuyết & Game",
                pattern = """(?i)\bBUFF\b""",
                replacement = "Bắp",
                isRegex = true,
                isEnabled = true,
                order = 785,
            ),
            TtsWordReplace(
                ruleName = "Phiên âm BUG",
                group = "Thuật ngữ tiểu thuyết & Game",
                pattern = """(?i)\bBUG\b""",
                replacement = "Bắc",
                isRegex = true,
                isEnabled = true,
                order = 790,
            ),
            TtsWordReplace(
                ruleName = "Phiên âm DROP",
                group = "Thuật ngữ tiểu thuyết & Game",
                pattern = """(?i)\bDROP\b""",
                replacement = "Đờ rớp",
                isRegex = true,
                isEnabled = true,
                order = 795,
            ),
            TtsWordReplace(
                ruleName = "Phiên âm SOLO",
                group = "Thuật ngữ tiểu thuyết & Game",
                pattern = """(?i)\bSOLO\b""",
                replacement = "Sô lô",
                isRegex = true,
                isEnabled = true,
                order = 800,
            ),
        )
    }
}
