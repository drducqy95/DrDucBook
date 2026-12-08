package io.legado.app.model.localBook

import org.jsoup.Jsoup

internal data class EpubResolvedTitle(
    val value: String,
    val derivedFromBody: Boolean = false,
)

internal object EpubTitleResolver {

    private val placeholders = setOf(
        "unknown",
        "untitled",
        "no title",
        "null",
        "undefined",
        "n/a",
    )

    fun resolve(resourceTitle: String?, html: String, fallback: String): EpubResolvedTitle {
        resourceTitle.meaningfulTitle()?.let { return EpubResolvedTitle(it) }
        val document = runCatching { Jsoup.parse(html) }.getOrNull()
            ?: return EpubResolvedTitle(fallback)

        // 1. Thử lấy từ thẻ tiêu đề trong nội dung trước (h1..h6) nếu có
        document.selectFirst("h1, h2, h3, h4, h5, h6")
            ?.text()
            ?.meaningfulTitle()
            ?.take(160)
            ?.let { return EpubResolvedTitle(it, derivedFromBody = true) }

        // 2. Thử lấy từ thẻ <title> nếu có giá trị thực sự (không phải tên file xhtml)
        document.title().meaningfulTitle()?.let { return EpubResolvedTitle(it) }

        // 3. Nhận diện các trang tiêu chuẩn theo ngữ cảnh semantic
        val bodyRole = document.body()?.attr("data-he2-role")?.uppercase().orEmpty()
        val bodyClass = document.body()?.className()?.lowercase().orEmpty()
        when {
            bodyRole == "COVER" || bodyClass.contains("cover") || document.select(".coverpage, img[src*=cover]").isNotEmpty() -> {
                return EpubResolvedTitle("Bìa sách", derivedFromBody = true)
            }
            bodyRole == "ENDPAPER" || bodyClass.contains("endpaper") || document.select(".endpaperpage, img[src*=endpaper]").isNotEmpty() -> {
                return EpubResolvedTitle("Tờ gác", derivedFromBody = true)
            }
            bodyRole == "TOC" || document.select("nav[epub\\:type=toc], #toc").isNotEmpty() -> {
                return EpubResolvedTitle("Mục lục", derivedFromBody = true)
            }
            bodyRole == "CHARACTER_LIST" || document.select("#characters").isNotEmpty() -> {
                return EpubResolvedTitle("Danh sách nhân vật", derivedFromBody = true)
            }
        }

        return EpubResolvedTitle(fallback)
    }

    private fun String?.meaningfulTitle(): String? {
        val value = this?.trim().orEmpty()
        if (value.isEmpty() || value.lowercase() in placeholders) return null
        val lower = value.lowercase()
        if (lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm") || lower.endsWith(".xml") || lower.endsWith(".opf")) {
            return null
        }
        return value
    }
}
