package io.legado.app.help.text

import com.google.gson.reflect.TypeToken
import io.legado.app.data.entities.TtsWordReplace
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import java.io.InputStream

/**
 * Universal pronunciation dictionary parser supporting:
 * 1. JSON: TtsWordReplace[] array OR key-value map {"Uchiha": "U chi ha", "USA": "U Ét A"}
 * 2. TXT: [Group Name] headers, '#' comments, and "Word = Pronunciation" (also =>, ->, :)
 * 3. MD: Markdown table "| Word | Pronunciation | Group |"
 */
object TtsDictionaryParser {

    fun parse(inputStream: InputStream, fileNameOrExtension: String? = null): List<TtsWordReplace> {
        val content = inputStream.bufferedReader(Charsets.UTF_8).readText().trim()
        if (content.isEmpty()) return emptyList()

        val ext = fileNameOrExtension?.substringAfterLast('.', "")?.lowercase() ?: ""
        return when {
            ext == "json" -> parseJson(content)
            ext == "md" || ext == "markdown" -> parseMarkdownTable(content)
            ext == "txt" -> parseTxt(content)
            content.startsWith("[{") || (content.startsWith("[") && content.contains("\"")) || (content.startsWith("{") && content.contains("\"")) -> {
                parseJson(content)
            }
            content.contains("|") && content.lines().any { it.contains("---") } -> {
                parseMarkdownTable(content)
            }
            else -> {
                parseTxt(content)
            }
        }
    }

    private fun parseJson(content: String): List<TtsWordReplace> {
        // 1. Try standard TtsWordReplace array
        val arrayResult = runCatching {
            GSON.fromJsonArray<TtsWordReplace>(content).getOrThrow()
        }
        if (arrayResult.isSuccess) {
            val list = arrayResult.getOrNull()
            if (!list.isNullOrEmpty()) return list
        }

        // 2. Try Key-Value map: {"Uchiha": "U chi ha", "USA": "U Ét A"}
        return runCatching {
            val mapType = object : TypeToken<Map<String, String>>() {}.type
            val map: Map<String, String> = GSON.fromJson(content, mapType)
            var order = 100
            map.map { (key, value) ->
                order += 5
                val trimmedKey = key.trim()
                val isSimpleWord = trimmedKey.all { it.isLetterOrDigit() || it == '_' }
                TtsWordReplace(
                    id = 0,
                    ruleName = "$trimmedKey → ${value.trim()}",
                    pattern = if (isSimpleWord) "\\b$trimmedKey\\b" else trimmedKey,
                    replacement = value.trim(),
                    group = "Phiên âm ngoại ngữ",
                    isRegex = isSimpleWord,
                    isEnabled = true,
                    order = order,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun parseTxt(content: String): List<TtsWordReplace> {
        val rules = mutableListOf<TtsWordReplace>()
        var currentGroup = "Tên riêng & Viết tắt"
        var order = 100

        content.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) return@forEach

            // Check group header: [Anime Hokage]
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                currentGroup = trimmed.substring(1, trimmed.length - 1).trim()
                return@forEach
            }

            // Split delimiter: =>, ->, =, :
            val delimiter = when {
                trimmed.contains("=>") -> "=>"
                trimmed.contains("->") -> "->"
                trimmed.contains("=") -> "="
                trimmed.contains(":") && !trimmed.startsWith("http") -> ":"
                else -> null
            } ?: return@forEach

            val parts = trimmed.split(delimiter, limit = 2)
            val key = parts[0].trim()
            val value = parts[1].trim()

            if (key.isNotEmpty() && value.isNotEmpty()) {
                order += 5
                val isSimpleWord = key.all { it.isLetterOrDigit() || it == '_' }
                rules.add(
                    TtsWordReplace(
                        id = 0,
                        ruleName = "$key → $value",
                        pattern = if (isSimpleWord) "\\b$key\\b" else key,
                        replacement = value,
                        group = currentGroup,
                        isRegex = isSimpleWord,
                        isEnabled = true,
                        order = order,
                    )
                )
            }
        }
        return rules
    }

    private fun parseMarkdownTable(content: String): List<TtsWordReplace> {
        val rules = mutableListOf<TtsWordReplace>()
        var order = 100

        content.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (!trimmed.startsWith("|") || !trimmed.endsWith("|")) return@forEach
            if (trimmed.contains("---")) return@forEach // Separator row

            val cols = trimmed.split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            if (cols.size >= 2) {
                val key = cols[0]
                val value = cols[1]
                val group = if (cols.size >= 3 && cols[2].isNotBlank()) cols[2] else "Phiên âm ngoại ngữ"

                // Ignore table header row
                if (key.equals("Từ gốc", ignoreCase = true) ||
                    key.equals("Pattern", ignoreCase = true) ||
                    key.equals("Word", ignoreCase = true) ||
                    key.equals("Từ", ignoreCase = true)) {
                    return@forEach
                }

                order += 5
                val isSimpleWord = key.all { it.isLetterOrDigit() || it == '_' }
                rules.add(
                    TtsWordReplace(
                        id = 0,
                        ruleName = "$key → $value",
                        pattern = if (isSimpleWord) "\\b$key\\b" else key,
                        replacement = value,
                        group = group,
                        isRegex = isSimpleWord,
                        isEnabled = true,
                        order = order,
                    )
                )
            }
        }
        return rules
    }
}
