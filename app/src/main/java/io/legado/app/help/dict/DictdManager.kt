package io.legado.app.help.dict

import android.database.sqlite.SQLiteDatabase
import android.os.Environment
import io.legado.app.constant.AppLog
import splitties.init.appCtx
import java.io.File
import java.io.RandomAccessFile

/**
 * High-performance, zero-RAM offline dictionary engine.
 *
 * Connects to unified 'offline_dict.db' (SQLite B-Tree) and reads compressed '.dict.dz'
 * files on-demand using DictZip chunked decompression (< 0.15ms).
 *
 * Architecture:
 * - Table `dict_content`: stores definition directly for text-based dictionaries:
 *     - thieuchuu: Hán Việt Thiều Chửu (10,026 entries)
 *     - lacviet: Lạc Việt Trung - Việt (66,450 entries)
 *     - trichdan: Hán Việt Trích Dẫn (23,235 entries)
 * - Table `dict_entries`: stores (dict_id, word, offset, length) for chunked dictzip:
 *     - star_trungviet: Trung - Việt (161,194 entries) -> star_trungviet.dict.dz
 *     - spdict: Anh - Việt / Việt - Anh (513,876 entries) -> spdict_anh_viet.dict.dz
 *     - wikipedia: Bách Khoa Toàn Thư (218,181 entries) -> wikipedia.dict.dz
 *
 * Strictly zero RAM cache - definitions are returned to caller and discarded immediately.
 */
object DictdManager {

    private const val UNIFIED_DB_NAME = "offline_dict.db"
    private const val B64_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private val B64_MAP = IntArray(128) { -1 }.apply {
        for (i in B64_CHARS.indices) {
            this[B64_CHARS[i].code] = i
        }
    }

    fun b64DecodeInt(s: String): Long {
        var v = 0L
        for (i in 0 until s.length) {
            val c = s[i].code
            if (c in 0 until 128) {
                val d = B64_MAP[c]
                if (d >= 0) {
                    v = v * 64 + d
                }
            }
        }
        return v
    }

    @Volatile
    private var cachedDb: SQLiteDatabase? = null

    private fun getDatabase(): SQLiteDatabase? {
        cachedDb?.let { if (it.isOpen) return it }

        synchronized(this) {
            cachedDb?.let { if (it.isOpen) return it }

            val dbFile = findDatabaseFile() ?: return null
            return runCatching {
                SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
                ).also { cachedDb = it }
            }.onFailure {
                AppLog.put("DictdManager failed to open $dbFile", it)
            }.getOrNull()
        }
    }

    private fun findDatabaseFile(): File? {
        val folders = findDictionaryFolders()
        for (folder in folders) {
            val dbFile = File(folder, UNIFIED_DB_NAME)
            if (dbFile.exists() && dbFile.length() > 0) {
                return dbFile
            }
        }
        val appDb = appCtx.getDatabasePath(UNIFIED_DB_NAME)
        if (appDb.exists() && appDb.length() > 0) {
            return appDb
        }
        return null
    }

    fun getDictRootDir(): File {
        val ext = appCtx.getExternalFilesDir("dict")
        if (ext != null && (ext.exists() || ext.mkdirs())) {
            return ext
        }
        val internalDir = File(appCtx.filesDir, "dict")
        internalDir.mkdirs()
        return internalDir
    }

    fun findDictionaryFolders(): List<File> {
        val folders = mutableListOf<File>()
        folders.add(getDictRootDir())
        folders.add(File(appCtx.filesDir, "dict"))
        runCatching {
            folders.add(File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Dict"))
            folders.add(File(Environment.getExternalStorageDirectory(), "Legado/Dict"))
        }
        val localRepoDict = File("D:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/tools/Dict")
        if (localRepoDict.exists() && localRepoDict.isDirectory) {
            folders.add(localRepoDict)
        }
        val relToolsDict = File("tools/Dict")
        if (relToolsDict.exists() && relToolsDict.isDirectory) {
            folders.add(relToolsDict)
        }
        return folders.filter { it.exists() && it.isDirectory }.distinctBy { it.absolutePath }
    }

    fun isReady(): Boolean {
        return findDatabaseFile() != null
    }

    fun ensureIndexed() {
        // Ready check
        getDatabase()
    }

    /**
     * Looks up word across all available offline dictionaries.
     * Total query time: < 0.2ms with zero RAM cache.
     */
    fun lookup(query: String): List<DictLookupResult> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()

        val db = getDatabase() ?: return emptyList()
        val results = mutableListOf<DictLookupResult>()

        // 1. Content table query (Thiều Chửu, Lạc Việt, Trích Dẫn)
        runCatching {
            val cursor = db.rawQuery(
                """
                SELECT dict_id, definition
                FROM dict_content
                WHERE word = ? COLLATE NOCASE
                ORDER BY dict_id ASC
                """.trimIndent(),
                arrayOf(clean)
            )
            cursor.use {
                while (it.moveToNext()) {
                    val dictId = it.getString(0)
                    val rawDefn = it.getString(1)
                    val parsed = parseContentDefinition(dictId, clean, rawDefn)
                    results.add(
                        DictLookupResult(
                            dictId = dictId,
                            title = resolveDictTitle(dictId),
                            word = clean,
                            rawDefinition = rawDefn,
                            formattedHtml = parsed.first,
                            phonetic = parsed.second,
                        )
                    )
                }
            }
        }.onFailure {
            AppLog.put("DictdManager content lookup error for $clean", it)
        }

        // 2. Entries table query (StarDict Trung-Việt, SPDict Anh-Việt, Wikipedia)
        runCatching {
            val cursor = db.rawQuery(
                """
                SELECT dict_id, offset, length
                FROM dict_entries
                WHERE word = ? COLLATE NOCASE
                ORDER BY dict_id ASC
                """.trimIndent(),
                arrayOf(clean)
            )
            cursor.use {
                while (it.moveToNext()) {
                    val dictId = it.getString(0)
                    val offset = it.getLong(1)
                    val length = it.getInt(2)

                    val rawText = readChunkedData(dictId, offset, length)
                    if (rawText.isNotBlank()) {
                        val parsed = parseDictDefinition(dictId, clean, rawText)
                        results.add(
                            DictLookupResult(
                                dictId = dictId,
                                title = resolveDictTitle(dictId),
                                word = clean,
                                rawDefinition = rawText,
                                formattedHtml = parsed.first,
                                phonetic = parsed.second,
                            )
                        )
                    }
                }
            }
        }.onFailure {
            AppLog.put("DictdManager entries lookup error for $clean", it)
        }

        // Sort by canonical display priority
        return results.sortedBy { getDictDisplayPriority(it.dictId) }
    }

    /**
     * Looks up single character card for Hán-Việt decomposition.
     */
    fun lookupSingleCharacter(ch: String): DictLookupResult? {
        val clean = ch.trim()
        if (clean.length != 1) return null

        val db = getDatabase() ?: return null

        return runCatching {
            val cursor = db.rawQuery(
                """
                SELECT dict_id, definition
                FROM dict_content
                WHERE word = ? COLLATE NOCASE
                ORDER BY CASE 
                    WHEN dict_id = 'thieuchuu' THEN 1
                    WHEN dict_id = 'trichdan' THEN 2
                    WHEN dict_id = 'lacviet' THEN 3
                    ELSE 4 END
                LIMIT 1
                """.trimIndent(),
                arrayOf(clean)
            )
            cursor.use {
                if (it.moveToNext()) {
                    val dictId = it.getString(0)
                    val rawDefn = it.getString(1)
                    val parsed = parseContentDefinition(dictId, clean, rawDefn)
                    DictLookupResult(
                        dictId = dictId,
                        title = resolveDictTitle(dictId),
                        word = clean,
                        rawDefinition = rawDefn,
                        formattedHtml = parsed.first,
                        phonetic = parsed.second,
                    )
                } else null
            }
        }.getOrNull()
    }

    private fun resolveDictTitle(dictId: String): String {
        return when (dictId.lowercase()) {
            "thieuchuu" -> "Thiều Chửu (Hán - Việt)"
            "lacviet" -> "Lạc Việt (Trung - Việt)"
            "trichdan" -> "Hán Việt Trích Dẫn"
            "star_trungviet" -> "StarDict (Trung - Việt)"
            "spdict" -> "Anh - Việt / Việt - Anh"
            "wikipedia" -> "Bách Khoa (Wikipedia)"
            else -> dictId
        }
    }

    private fun getDictDisplayPriority(dictId: String): Int {
        return when (dictId.lowercase()) {
            "thieuchuu" -> 1
            "lacviet" -> 2
            "star_trungviet" -> 3
            "spdict" -> 4
            "wikipedia" -> 5
            "trichdan" -> 6
            else -> 10
        }
    }

    private const val MAX_OPEN_DICTZIP_READERS = 4

    private data class CachedDictZipReader(
        val reader: DictZipReader,
        val lastModified: Long,
        val length: Long,
    )

    private val dictZipCacheLock = Any()
    private val dictZipCache = object : LinkedHashMap<String, CachedDictZipReader>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedDictZipReader>): Boolean {
            if (size > MAX_OPEN_DICTZIP_READERS) {
                runCatching { eldest.value.reader.close() }
                return true
            }
            return false
        }
    }

    fun closeAllReaders() {
        synchronized(dictZipCacheLock) {
            dictZipCache.values.forEach { runCatching { it.reader.close() } }
            dictZipCache.clear()
        }
    }

    private fun readChunkedData(dictId: String, offset: Long, length: Int): String {
        val file = findDictDataFile(dictId) ?: return ""
        if (file.name.endsWith(".dz", ignoreCase = true)) {
            return runCatching {
                val reader = getOrOpenDictZipReader(file)
                val bytes = reader.read(offset, length)
                String(bytes, Charsets.UTF_8)
            }.getOrDefault("")
        } else {
            return runCatching {
                RandomAccessFile(file, "r").use { raf ->
                    raf.seek(offset)
                    val bytes = ByteArray(length)
                    raf.readFully(bytes)
                    String(bytes, Charsets.UTF_8)
                }
            }.getOrDefault("")
        }
    }

    private fun getOrOpenDictZipReader(file: File): DictZipReader {
        val key = file.canonicalPath
        val lastMod = file.lastModified()
        val len = file.length()
        synchronized(dictZipCacheLock) {
            val existing = dictZipCache[key]
            if (existing != null && existing.lastModified == lastMod && existing.length == len) {
                return existing.reader
            }
            existing?.let {
                dictZipCache.remove(key)
                runCatching { it.reader.close() }
            }
            val opened = DictZipReader(file)
            dictZipCache[key] = CachedDictZipReader(opened, lastMod, len)
            return opened
        }
    }

    private fun findDictDataFile(dictId: String): File? {
        val candidates = when (dictId.lowercase()) {
            "star_trungviet" -> listOf("star_trungviet.dict.dz", "star_trungviet.dict")
            "spdict" -> listOf("spdict_anh_viet.dict.dz", "SPDict-Anh-Viet-Anh.dict", "spdict_anh_viet.dict")
            "wikipedia" -> listOf("wikipedia.dict.dz", "Wikipedia.dict")
            else -> listOf("$dictId.dict.dz", "$dictId.dict")
        }

        val folders = findDictionaryFolders()
        for (folder in folders) {
            for (name in candidates) {
                val f = File(folder, name)
                if (f.exists() && f.length() > 0) {
                    return f
                }
            }
        }
        return null
    }

    /**
     * Parses content dictionary text (ThieuChuu, LacViet, TrichDan) into clean HTML.
     */
    private fun parseContentDefinition(dictId: String, word: String, rawDefn: String): Pair<String, String?> {
        val sb = StringBuilder()
        var extractedPhonetic: String? = null

        sb.append("<div style=\"font-size: 15px; line-height: 1.6;\">")

        when (dictId.lowercase()) {
            "thieuchuu" -> {
                // Format: "nhất [yi1]\n\t1. Một... \n\t2. ..."
                val parts = rawDefn.split(Regex("\\\\n|\\n"))
                val header = parts.firstOrNull()?.trim().orEmpty()

                val pinyinMatch = Regex("\\[([^\\]]+)\\]").find(header)
                if (pinyinMatch != null) {
                    extractedPhonetic = pinyinMatch.groupValues[1]
                }
                val reading = header.substringBefore("[").trim()

                sb.append("<div style=\"margin-bottom: 8px;\">")
                if (reading.isNotBlank()) {
                    sb.append("<span style=\"font-size: 20px; font-weight: bold; color: #b71c1c;\">")
                        .append(escapeHtml(reading))
                        .append("</span> ")
                }
                if (!extractedPhonetic.isNullOrBlank()) {
                    sb.append("<span style=\"display: inline-block; padding: 2px 8px; border-radius: 4px; background-color: #e3f2fd; color: #0d47a1; font-weight: 500;\">")
                        .append(escapeHtml(extractedPhonetic))
                        .append("</span>")
                }
                sb.append("</div>")

                for (i in 1 until parts.size) {
                    val line = parts[i].trim().removePrefix("\\t").trim()
                    if (line.isEmpty()) continue
                    sb.append("<p style=\"margin: 4px 0 4px 8px;\">• ")
                        .append(escapeHtml(line))
                        .append("</p>")
                }
            }

            "lacviet" -> {
                // Format: "✚[ā] Hán Việt: A\n\t1. anh... \n\t2. ..."
                val parts = rawDefn.split(Regex("\\\\n|\\n"))
                val header = parts.firstOrNull()?.trim().orEmpty()

                val pinyinMatch = Regex("\\[([^\\]]+)\\]").find(header)
                if (pinyinMatch != null) {
                    extractedPhonetic = pinyinMatch.groupValues[1]
                }

                sb.append("<div style=\"margin-bottom: 8px;\">")
                if (!extractedPhonetic.isNullOrBlank()) {
                    sb.append("<span style=\"display: inline-block; padding: 2px 8px; border-radius: 4px; background-color: #e3f2fd; color: #0d47a1; font-weight: 500;\">")
                        .append(escapeHtml(extractedPhonetic))
                        .append("</span> ")
                }
                val hvIdx = header.indexOf("Hán Việt:")
                if (hvIdx >= 0) {
                    val hv = header.substring(hvIdx).trim()
                    sb.append("<span style=\"font-weight: bold; color: #b71c1c;\">")
                        .append(escapeHtml(hv))
                        .append("</span>")
                }
                sb.append("</div>")

                for (i in 1 until parts.size) {
                    val line = parts[i].trim().removePrefix("\\t").trim()
                    if (line.isEmpty()) continue
                    sb.append("<p style=\"margin: 4px 0 4px 8px;\">• ")
                        .append(escapeHtml(line))
                        .append("</p>")
                }
            }

            "trichdan" -> {
                // Format: "✚ 廬 Bộ 53 广 nghiễm [16, 19] U+5EEC廬 \n\t1. lư..."
                val parts = rawDefn.split(Regex("\\\\n|\\n"))
                val header = parts.firstOrNull()?.trim().orEmpty()

                sb.append("<div style=\"margin-bottom: 8px;\">")
                sb.append("<span style=\"color: #e65100; font-weight: bold;\">")
                    .append(escapeHtml(header))
                    .append("</span>")
                sb.append("</div>")

                for (i in 1 until parts.size) {
                    val line = parts[i].trim().removePrefix("\\t").trim()
                    if (line.isEmpty()) continue
                    sb.append("<p style=\"margin: 4px 0 4px 8px;\">• ")
                        .append(escapeHtml(line))
                        .append("</p>")
                }
            }

            else -> {
                sb.append("<p>").append(escapeHtml(rawDefn)).append("</p>")
            }
        }

        sb.append("</div>")
        return Pair(sb.toString(), extractedPhonetic)
    }

    /**
     * Parses chunked dictionary raw formatting (StarDict/SPDict/Wikipedia) into clean HTML.
     */
    private fun parseDictDefinition(dictId: String, word: String, rawText: String): Pair<String, String?> {
        val isWiki = dictId.equals("wikipedia", ignoreCase = true)
        val hasHtml = rawText.contains("<br") || rawText.contains("<ul") || rawText.contains("<h2") || rawText.contains("<p")

        if (isWiki || hasHtml) {
            // Content is already formatted HTML (e.g. Wikipedia articles) - never double escape or parse as plain text
            val cleanHtml = rawText
                .replace(Regex("""<h2[^>]*>(.*?)</h2>""", RegexOption.IGNORE_CASE)) {
                    """<h3 style="color: #1976d2; font-weight: bold; margin-top: 14px; margin-bottom: 6px;">${it.groupValues[1]}</h3>"""
                }
                .replace(Regex("""<h3[^>]*>(.*?)</h3>""", RegexOption.IGNORE_CASE)) {
                    """<h4 style="color: #0288d1; font-weight: bold; margin-top: 10px; margin-bottom: 4px;">${it.groupValues[1]}</h4>"""
                }
            val formatted = """<div style="font-size: 15px; line-height: 1.6;">$cleanHtml</div>"""
            return Pair(formatted, null)
        }

        // Plain text dictionaries (StarDict, SPDict):
        // 1. Extract phonetic safely: must NOT contain HTML angle brackets or line breaks, length <= 40
        var extractedPhonetic: String? = null
        val phoneticMatch = Regex("""/([^/<>\r\n]{1,40})/""").find(rawText)
        if (phoneticMatch != null) {
            extractedPhonetic = phoneticMatch.groupValues[1].trim()
        }

        // 2. Normalize inline markers (e.g. SPDict / StarDict with inline ' * ' or ' - ')
        val normalized = rawText
            .replace(Regex("""\s+\*\s+"""), "\n* ")
            .replace(Regex("""\s+-\s+"""), "\n- ")
            .replace(Regex("""\s+=\s+"""), "\n= ")
            .replace(Regex("""\s+!\s+"""), "\n! ")

        val lines = normalized.split(Regex("\\r?\\n"))
        val sb = StringBuilder()
        sb.append("<div style=\"font-size: 15px; line-height: 1.6;\">")

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            when {
                trimmed.startsWith("/") && trimmed.endsWith("/") -> {
                    val p = trimmed.removeSurrounding("/")
                    if (extractedPhonetic == null && p.length <= 40 && !p.contains("<") && !p.contains(">")) {
                        extractedPhonetic = p
                    }
                    sb.append("<p style=\"color: #0288d1; font-weight: bold;\">/${escapeHtml(p)}/</p>")
                }
                trimmed.startsWith("*") -> {
                    val part = trimmed.removePrefix("*").trim()
                    sb.append("<h4 style=\"color: #1976d2; margin-top: 10px; margin-bottom: 4px;\"><b>")
                        .append(escapeHtml(part))
                        .append("</b></h4>")
                }
                trimmed.startsWith("@") -> {
                    val domain = trimmed.removePrefix("@").trim()
                    sb.append("<p style=\"color: #7b1fa2; font-weight: 500; margin-top: 6px;\"><b>")
                        .append(escapeHtml(domain))
                        .append("</b></p>")
                }
                trimmed.startsWith("!") -> {
                    val idiom = trimmed.removePrefix("!").trim()
                    sb.append("<p style=\"color: #c2185b; margin-left: 8px; margin-top: 4px;\">💡 <i>")
                        .append(escapeHtml(idiom))
                        .append("</i></p>")
                }
                trimmed.startsWith("=") -> {
                    val example = trimmed.removePrefix("=").trim()
                    val parts = example.split("+")
                    val exOriginal = parts.getOrNull(0)?.trim().orEmpty()
                    val exTrans = parts.getOrNull(1)?.trim().orEmpty()
                    sb.append("<p style=\"margin-left: 12px; margin-top: 2px; color: #555555;\">• ")
                        .append(escapeHtml(exOriginal))
                    if (exTrans.isNotBlank()) {
                        sb.append(" : <span style=\"color: #2e7d32;\">").append(escapeHtml(exTrans)).append("</span>")
                    }
                    sb.append("</p>")
                }
                trimmed.startsWith("-") -> {
                    val meaning = trimmed.removePrefix("-").trim()
                    sb.append("<p style=\"margin-left: 6px; margin-top: 3px;\">• ")
                        .append(escapeHtml(meaning))
                        .append("</p>")
                }
                else -> {
                    sb.append("<p style=\"margin-top: 4px;\">")
                        .append(escapeHtml(trimmed))
                        .append("</p>")
                }
            }
        }

        sb.append("</div>")
        return Pair(sb.toString(), extractedPhonetic)
    }

    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}

data class DictLookupResult(
    val dictId: String,
    val title: String,
    val word: String,
    val rawDefinition: String,
    val formattedHtml: String,
    val phonetic: String? = null,
)
