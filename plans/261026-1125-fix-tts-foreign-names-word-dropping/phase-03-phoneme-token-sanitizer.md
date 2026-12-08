# Phase 03: Universal Pronunciation & Acronym Dictionary Engine (JSON / TXT / MD)

Status: 🟡 Planned
Owner: VieNeu TTS Audio Specialist & UI Engineer
Dependencies: Phase 01, Phase 02

## 1. Mục tiêu
1. Vận dụng hệ thống thay thế từ (`TtsWordProcessor` & `TtsWordReplace`) sẵn có của Legado để phiên âm mọi từ nước ngoài (Anh, Nhật, v.v.) và từ viết tắt sang tiếng Việt chuẩn ngữ âm có dấu.
2. Xóa bỏ hoàn toàn các rule tĩnh hardcode trong Kotlin code (`builtInPronunciationRules` `Jiraiya → Di rai da` trong `TtsWordProcessor.kt`).
3. Xây dựng bộ parser `TtsDictionaryParser` hỗ trợ nhập file từ điển dưới cả 3 định dạng:
   - `JSON`: Cả dạng danh sách `TtsWordReplace[]` và dạng Map Key-Value `{"Uchiha": "U chi ha"}`.
   - `TXT`: Dạng `Key = Value` kết hợp tiêu đề nhóm `[Group Name]` và comment `#`.
   - `MD`: Dạng bảng Markdown `| Từ gốc | Phiên âm | Nhóm |`.
4. Cập nhật `TtsWordReplaceViewModel.kt` và `TtsWordReplaceScreen.kt` để người dùng có thể nạp từ điển một chạm từ bất kỳ file nào.
5. Cập nhật file asset mặc định `default_tts_rules.json` bổ sung các từ viết tắt (`USA`, `FBI`, `CIA`, `NATO`, `DNA`, `AI`) và tên riêng phổ biến.

## 2. Chi tiết Kỹ thuật Triển khai

### 2.1. Xây dựng `TtsDictionaryParser.kt`
Hàm phân tích cú pháp đa định dạng:
```kotlin
object TtsDictionaryParser {

    fun parse(inputStream: InputStream, fileName: String? = null): List<TtsWordReplace> {
        val content = inputStream.bufferedReader(Charsets.UTF_8).readText().trim()
        if (content.isEmpty()) return emptyList()

        return when {
            content.startsWith("[") || content.startsWith("{") -> parseJson(content)
            content.contains("|") && content.lines().any { it.contains("---") } -> parseMarkdownTable(content)
            else -> parseTxt(content)
        }
    }

    private fun parseJson(content: String): List<TtsWordReplace> {
        // Hỗ trợ cả 2 dạng: List<TtsWordReplace> hoặc Map<String, String>
        return runCatching {
            GSON.fromJsonArray<TtsWordReplace>(content).getOrThrow()
        }.getOrElse {
            val mapType = object : TypeToken<Map<String, String>>() {}.type
            val map: Map<String, String> = GSON.fromJson(content, mapType)
            map.map { (key, value) ->
                TtsWordReplace(
                    ruleName = "$key → $value",
                    pattern = "\\b$key\\b",
                    replacement = value,
                    group = "Phiên âm ngoại ngữ",
                    isRegex = true,
                    isEnabled = true,
                )
            }
        }
    }

    private fun parseTxt(content: String): List<TtsWordReplace> {
        val rules = mutableListOf<TtsWordReplace>()
        var currentGroup = "Tên riêng & Viết tắt"
        var order = 100

        content.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) return@forEach

            // Nhóm [Group Name]
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                currentGroup = trimmed.substring(1, trimmed.length - 1).trim()
                return@forEach
            }

            // Tách Key = Value (hỗ trợ =, =>, ->, :)
            val delimiter = when {
                trimmed.contains("=>") -> "=>"
                trimmed.contains("->") -> "->"
                trimmed.contains("=") -> "="
                trimmed.contains(":") -> ":"
                else -> null
            } ?: return@forEach

            val parts = trimmed.split(delimiter, limit = 2)
            val key = parts[0].trim()
            val value = parts[1].trim()

            if (key.isNotEmpty() && value.isNotEmpty()) {
                rules.add(
                    TtsWordReplace(
                        ruleName = "$key → $value",
                        pattern = if (key.all { it.isLetterOrDigit() || it == '_' }) "\\b$key\\b" else key,
                        replacement = value,
                        group = currentGroup,
                        isRegex = true,
                        isEnabled = true,
                        order = order += 5,
                    )
                )
            }
        }
        return rules
    }

    private fun parseMarkdownTable(content: String): List<TtsWordReplace> {
        val rules = mutableListOf<TtsWordReplace>()
        var order = 100
        content.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (!trimmed.startsWith("|") || !trimmed.endsWith("|")) return@forEach
            if (trimmed.contains("---")) return@forEach // Dòng separator

            val cols = trimmed.split("|").map { it.trim() }.filter { it.isNotEmpty() }
            if (cols.size >= 2) {
                val key = cols[0]
                val value = cols[1]
                val group = if (cols.size >= 3) cols[2] else "Phiên âm ngoại ngữ"

                if (key.equals("Từ gốc", ignoreCase = true) || key.equals("Pattern", ignoreCase = true)) {
                    return@forEach // Header
                }

                rules.add(
                    TtsWordReplace(
                        ruleName = "$key → $value",
                        pattern = "\\b$key\\b",
                        replacement = value,
                        group = group,
                        isRegex = true,
                        isEnabled = true,
                        order = order += 5,
                    )
                )
            }
        }
        return rules
    }
}
```

### 2.2. Xóa bỏ hoàn toàn hardcode trong `TtsWordProcessor.kt`
- Xóa `builtInPronunciationRules` chứa `"Jiraiya → Di rai da"`.
- `TtsWordProcessor` chỉ nạp và thực thi các rules từ database `TtsWordReplaceRepository`.

### 2.3. Cập nhật `TtsWordReplaceViewModel.kt` & `TtsWordReplaceScreen.kt`
- Hàm `importRules(uri: Uri)` dùng `TtsDictionaryParser.parse(stream, fileName)`.
- Thông báo Toast hiển thị chi tiết: `"Đã nhập thành công ${rules.size} quy tắc từ file"`.
- Nút bấm trên TopBar hiển thị `"Nhập từ điển (JSON/TXT/MD)"`.

## 3. Tiêu chí Hoàn thành
- Nhập thành công cả file `.json`, `.txt`, `.md` không phát sinh lỗi.
- Không còn bất kỳ từ ngoại ngữ nào bị hardcode trong mã nguồn Kotlin.
- Văn bản sau khi qua `TtsWordProcessor` đều trở thành tiếng Việt thuần túy, có dấu, giữ nguyên highlight mapping.
