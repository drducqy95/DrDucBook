package io.legado.app.help.dict

import io.legado.app.constant.AppLog
import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URLEncoder

/**
 * Han-Viet character detail extractor.
 * Provides deep character decomposition: stroke count, Kangxi radical, Cangjie code,
 * Unicode codepoint, frequency rating, multiple readings (Mandarin pinyin, Nom, Onyomi/Kunyomi, Korean, Cantonese),
 * classical poem citations, and authoritative dictionary definitions (Thieu Chuu, Tran Van Chanh).
 */
object HanVietCharacterHelper {

    fun isSingleHanChar(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length != 1) return false
        val code = trimmed[0].code
        return (code in 0x4E00..0x9FFF) || (code in 0x3400..0x4DBF) || (code in 0x20000..0x2A6DF) || (code in 0xF900..0xFAFF)
    }

    suspend fun fetchHanCharacterDetails(character: String): String? = withContext(Dispatchers.IO) {
        val clean = character.trim()
        if (clean.isEmpty()) return@withContext null
        val targetChar = clean.take(1)

        // Attempt online lookup from Thi Vien Han Viet Tu Dien
        val onlineResult = runCatching {
            val encoded = URLEncoder.encode(targetChar, "UTF-8")
            val url = "https://hvdic.thivien.net/whv/$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36")
                .build()

            val response = okHttpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val html = response.body.string()
                parseThiVienHtml(targetChar, html)
            } else null
        }.getOrNull()

        if (!onlineResult.isNullOrBlank()) {
            return@withContext onlineResult
        }

        // Offline lookup from unified offline dictionary (Thieu Chuu / Trich Dan / Lac Viet)
        val offlineCharResult = DictdManager.lookupSingleCharacter(targetChar)
        if (offlineCharResult != null) {
            val code = targetChar[0].code
            val hexCode = "U+" + Integer.toHexString(code).uppercase()
            val combinedHtml = """
                <div style="font-size: 15px; line-height: 1.6;">
                    <div style="text-align: center; margin-bottom: 12px;">
                        <span style="font-size: 42px; font-weight: bold; color: #b71c1c;">$targetChar</span>
                    </div>
                    <div style="background-color: #f5f5f5; border-radius: 8px; padding: 8px 12px; margin-bottom: 12px;">
                        <p style="margin: 2px 0;"><b>Unicode:</b> <span style="color: #0d47a1;">$hexCode</span> (Dec: $code)</p>
                        <p style="margin: 2px 0;"><b>Nguồn từ điển:</b> <span style="color: #2e7d32; font-weight: 500;">${offlineCharResult.title} (Offline)</span></p>
                    </div>
                    ${offlineCharResult.formattedHtml}
                </div>
            """.trimIndent()
            return@withContext combinedHtml
        }

        // Final minimal offline fallback
        return@withContext buildOfflineHanFallback(targetChar)
    }

    private fun parseThiVienHtml(ch: String, html: String): String {
        val doc = Jsoup.parse(html)
        val content = doc.selectFirst(".hvdic-wrapper, .info, .meaning, #content, .content") ?: doc.body()

        // Clean unwanted ads, scripts, headers
        content.select("script, style, iframe, .ads, .footer, header, nav, #header").remove()

        val sb = StringBuilder()
        sb.append("<div style=\"font-size: 15px; line-height: 1.6;\">")

        // Main character display
        sb.append("<div style=\"text-align: center; margin-bottom: 12px;\">")
        sb.append("<span style=\"font-size: 42px; font-weight: bold; color: #b71c1c;\">").append(ch).append("</span>")
        sb.append("</div>")

        // Parse key-value table or meta info
        val metaRows = content.select(".info-row, tr, p, div")
        for (row in metaRows) {
            val text = row.text().trim()
            if (text.startsWith("Âm Hán Việt:") || text.startsWith("Tổng nét:") ||
                text.startsWith("Bộ:") || text.startsWith("Lục thư:") ||
                text.startsWith("Nét bút:") || text.startsWith("Thương Hiệt:") ||
                text.startsWith("Unicode:") || text.startsWith("Độ thông dụng") ||
                text.startsWith("Âm Quan thoại:") || text.startsWith("Âm Nôm:") ||
                text.startsWith("Âm Nhật") || text.startsWith("Âm Hàn:") ||
                text.startsWith("Âm Quảng Đông:") || text.startsWith("Dị thể")
            ) {
                sb.append("<p style=\"margin: 2px 0; color: #333333;\"><b>")
                val colonIdx = text.indexOf(':')
                if (colonIdx > 0) {
                    sb.append(escapeHtml(text.substring(0, colonIdx + 1)))
                    sb.append("</b> ")
                    sb.append("<span style=\"color: #0d47a1;\">")
                    sb.append(escapeHtml(text.substring(colonIdx + 1).trim()))
                    sb.append("</span>")
                } else {
                    sb.append(escapeHtml(text))
                    sb.append("</b>")
                }
                sb.append("</p>")
            }
        }

        // Parse definitions and dictionaries
        val defSections = content.select(".dict-item, .entry, .panel, h2, h3, h4, ol, ul")
        for (sec in defSections) {
            val text = sec.text().trim()
            if (text.isNotBlank() && (text.contains("Từ điển") || text.contains("Một số bài thơ"))) {
                sb.append("<hr style=\"border: none; border-top: 1px solid #e0e0e0; margin: 12px 0;\"/>")
                sb.append("<h4 style=\"color: #e65100; margin: 6px 0;\">").append(escapeHtml(text)).append("</h4>")
            } else if (sec.tagName() == "ol" || sec.tagName() == "ul") {
                sb.append("<div style=\"margin-left: 12px;\">")
                for (li in sec.select("li")) {
                    sb.append("<p style=\"margin: 4px 0;\">• ").append(escapeHtml(li.text())).append("</p>")
                }
                sb.append("</div>")
            }
        }

        sb.append("</div>")

        val result = sb.toString()
        return if (result.length > 100) result else content.html()
    }

    private fun buildOfflineHanFallback(ch: String): String {
        val code = ch[0].code
        val hexCode = "U+" + Integer.toHexString(code).uppercase()

        return """
            <div style="font-size: 15px; line-height: 1.6;">
                <div style="text-align: center; margin-bottom: 12px;">
                    <span style="font-size: 42px; font-weight: bold; color: #b71c1c;">$ch</span>
                </div>
                <p><b>Unicode:</b> <span style="color: #0d47a1;">$hexCode</span></p>
                <p><b>Thập phân:</b> <span style="color: #0d47a1;">$code</span></p>
                <p><b>Hán ngữ cổ:</b> <span style="color: #2e7d32;">Tra cứu bổ sung qua tab Trung - Việt</span></p>
            </div>
        """.trimIndent()
    }

    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
