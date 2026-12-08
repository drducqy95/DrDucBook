package io.legado.app.model.localBook

import io.legado.app.utils.HtmlFormatter
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.select.Elements

/** Converts EPUB XHTML into bounded reader blocks while retaining meaningful inline layout. */
internal object EpubReaderContentFormatter {

    private const val maxAtomicBlockLength = 32_000
    private val containerTags = setOf("body", "html", "main", "article", "section", "div", "nav", "ol", "ul", "dl")
    private val blockTags = setOf(
        "address", "article", "aside", "blockquote", "div", "dl", "figure", "figcaption",
        "footer", "form", "h1", "h2", "h3", "h4", "h5", "h6", "header", "hr", "li",
        "main", "nav", "ol", "p", "pre", "section", "table", "ul"
    )
    private val richTags = setOf(
        "big", "small", "b", "strong", "i", "em", "u", "font", "a", "ruby", "rt", "sub", "sup"
    )
    private val explicitDropCapClasses = setOf(
        "dropcap", "drop-cap", "drop_cap", "initial", "initial-letter", "first-letter",
        "lettrine", "legado-dropcap",
    )

    fun format(elements: Elements): String {
        applyCssStyles(elements)
        applyDropCaps(elements)
        elements.select("script, style, link[rel=stylesheet]").remove()
        val blocks = buildList {
            elements.forEach { element -> emitContainer(element, this) }
        }
        return blocks.asSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .joinToString("\n")
    }

    private fun applyCssStyles(elements: Elements) {
        val css = elements.select("style").joinToString("\n") { it.data() + it.html() }
        cssRules(css).forEach { (selectorText, declarations) ->
            val alignment = textAlignment(declarations)
            val indent = textIndent(declarations)
            val isBold = hasBoldWeight(declarations)
            val isItalic = hasItalicStyle(declarations)
            val color = textColor(declarations)

            if (alignment == null && indent == null && !isBold && !isItalic && color == null) {
                return@forEach
            }

            selectorText.split(',').forEach { rawSelector ->
                val selector = rawSelector.trim()
                if (selector.isEmpty() || ':' in selector) return@forEach
                runCatching { elements.select(selector) }.getOrNull()?.forEach { element ->
                    alignment?.let {
                        element.attr("data-legado-align", it)
                        if (it == "center") {
                            element.removeAttr("data-legado-indent")
                        }
                    }
                    if (indent != null && !isHeading(element) && element.attr("data-legado-align") != "center") {
                        element.attr("data-legado-indent", indent)
                    }
                    if (isBold) element.attr("data-legado-bold", "true")
                    if (isItalic) element.attr("data-legado-italic", "true")
                    color?.let { element.attr("data-legado-color", it) }
                }
            }
        }

        elements.select("*").forEach { element ->
            val inline = element.attr("style")
            val inlineAlign = textAlignment(inline)
            val inlineIndent = textIndent(inline)
            val inlineBold = hasBoldWeight(inline)
            val inlineItalic = hasItalicStyle(inline)
            val inlineColor = textColor(inline)

            val inheritedAlign = element.parents().firstOrNull {
                it.hasAttr("data-legado-align")
            }?.attr("data-legado-align")

            val alignment = inlineAlign
                ?: element.attr("data-legado-align").takeIf(String::isNotBlank)
                ?: inheritedAlign

            if (alignment != null && isBlock(element)) {
                element.attr("data-legado-align", alignment)
                if (alignment == "center") {
                    element.removeAttr("data-legado-indent")
                }
            }
            if (inlineIndent != null && !isHeading(element) && alignment != "center") {
                element.attr("data-legado-indent", inlineIndent)
            }
            if (inlineBold) element.attr("data-legado-bold", "true")
            if (inlineItalic) element.attr("data-legado-italic", "true")
            if (inlineColor != null) element.attr("data-legado-color", inlineColor)
        }

        elements.select(".subheading, h3.subheading, [class*=subheading]").forEach { element ->
            element.attr("data-legado-align", "left")
            element.attr("data-legado-bold", "true")
            element.removeAttr("data-legado-indent")
        }

        // Định dạng mục lục chuẩn xuất bản: căn giữa tiêu đề Mục Lục
        elements.select("nav[epub\\:type=toc], body[data-he2-role=TOC], #toc").forEach { tocNav ->
            tocNav.select("h1, h2, h3").forEach { heading ->
                heading.attr("data-legado-align", "center")
                heading.attr("data-legado-bold", "true")
                heading.removeAttr("data-legado-indent")
            }
        }
    }

    private fun isHeading(element: Element): Boolean =
        element.normalName() in setOf("h1", "h2", "h3", "h4", "h5", "h6")

    private fun textAlignment(declarations: String): String? {
        return Regex(
            "(?i)(?:^|;)\\s*text-align\\s*:\\s*(left|right|center|start|end|justify)\\b"
        ).find(declarations)?.groupValues?.get(1)?.lowercase()
    }

    private fun textIndent(declarations: String): String? {
        val raw = Regex(
            "(?i)(?:^|;)\\s*text-indent\\s*:\\s*([^;]+)"
        ).find(declarations)?.groupValues?.get(1)?.trim()?.lowercase() ?: return null
        return raw.replace("\"", "").replace("'", "")
    }

    private fun hasBoldWeight(declarations: String): Boolean {
        return Regex(
            "(?i)(?:^|;)\\s*font-weight\\s*:\\s*(bold|bolder|[7-9]00)\\b"
        ).containsMatchIn(declarations)
    }

    private fun hasItalicStyle(declarations: String): Boolean {
        return Regex(
            "(?i)(?:^|;)\\s*font-style\\s*:\\s*(italic|oblique)\\b"
        ).containsMatchIn(declarations)
    }

    private fun textColor(declarations: String): String? {
        val color = Regex(
            "(?i)(?:^|;)\\s*color\\s*:\\s*([^;]+)"
        ).find(declarations)?.groupValues?.get(1)?.trim() ?: return null
        if (color.equals("inherit", ignoreCase = true) || color.equals("initial", ignoreCase = true)) {
            return null
        }
        return color
    }

    private fun applyDropCaps(elements: Elements) {
        val selectors = linkedSetOf<String>()
        elements.select("style").forEach { style ->
            cssRules(style.data() + style.html()).forEach { (selectorText, declarations) ->
                val hasLargeType = declarations.contains("font-size", ignoreCase = true)
                val hasFloat = declarations.replace(" ", "")
                    .contains("float:left", ignoreCase = true)
                selectorText.split(',').forEach { rawSelector ->
                    val selector = rawSelector.trim()
                    when {
                        selector.contains("first-letter", ignoreCase = true) && hasLargeType -> {
                            selectors += selector
                                .replace("::first-letter", "", ignoreCase = true)
                                .replace(":first-letter", "", ignoreCase = true)
                                .trim()
                                .ifEmpty { "p" }
                        }

                        hasLargeType && hasFloat -> selectors += selector
                    }
                }
            }
        }

        elements.select("*").forEach { element ->
            val classes = element.classNames().map(String::lowercase)
            val style = element.attr("style").replace(" ", "")
            if (classes.any(explicitDropCapClasses::contains) ||
                (style.contains("float:left", ignoreCase = true) &&
                    style.contains("font-size", ignoreCase = true))
            ) {
                wrapElementAsDropCap(element)
            }
        }
        elements.select(".first > .initial, p.first strong.initial, strong.initial, span.initial").forEach { el ->
            wrapElementAsDropCap(el)
        }
        selectors.forEach { selector ->
            runCatching { elements.select(selector) }
                .getOrNull()
                ?.forEach(::wrapFirstVisibleCharacter)
        }
    }

    private fun cssRules(css: String): Sequence<Pair<String, String>> = sequence {
        val cleanCss = css.replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
        var cursor = 0
        while (cursor < cleanCss.length) {
            val open = cleanCss.indexOf('{', cursor)
            if (open < 0) break
            val close = cleanCss.indexOf('}', open + 1)
            if (close < 0) break
            val selector = cleanCss.substring(cursor, open).trim()
            val declarations = cleanCss.substring(open + 1, close)
            if (selector.isNotEmpty()) yield(selector to declarations)
            cursor = close + 1
        }
    }

    private fun wrapElementAsDropCap(element: Element) {
        if (element.normalName() in setOf("h1", "h2", "h3", "h4", "h5", "h6") ||
            element.select("img").isNotEmpty() && element.text().isBlank()
        ) return
        if (element.tagName().equals("p", ignoreCase = true)) {
            wrapFirstVisibleCharacter(element)
            return
        }
        if (element.parents().any { it.hasAttr("data-legado-dropcap") }) return
        element.tagName("span")
        element.attr("data-legado-dropcap", "true")
    }

    private fun wrapFirstVisibleCharacter(element: Element) {
        if (element.normalName() in setOf("h1", "h2", "h3", "h4", "h5", "h6") ||
            element.select("img").isNotEmpty() && element.text().isBlank()
        ) return
        if (element.hasAttr("data-legado-dropcap") ||
            element.select("[data-legado-dropcap]").isNotEmpty()
        ) return
        val textNode = element.textNodesDeep().firstOrNull { node ->
            node.wholeText.any { !it.isWhitespace() }
        } ?: return
        val text = textNode.wholeText
        val start = firstDropCapIndex(text)
        if (start < 0) return
        val charLength = firstGraphemeEnd(text, start) - start
        val before = text.substring(0, start)
        val initial = text.substring(start, start + charLength)
        val after = text.substring(start + charLength)
        val outer = Element("span")
            .attr("data-legado-dropcap", "true")
            .text(initial)
        textNode.text(before)
        if (after.isNotEmpty()) textNode.after(TextNode(after))
        textNode.after(outer)
    }

    private fun firstDropCapIndex(text: String): Int {
        var index = text.indexOfFirst { !it.isWhitespace() }
        while (index in text.indices) {
            val codePoint = text.codePointAt(index)
            if (Character.isLetterOrDigit(codePoint)) return index
            index += Character.charCount(codePoint)
        }
        return -1
    }

    private fun firstGraphemeEnd(text: String, start: Int): Int {
        var end = start + Character.charCount(text.codePointAt(start))
        while (end < text.length) {
            val type = Character.getType(text.codePointAt(end))
            if (type != Character.NON_SPACING_MARK.toInt() &&
                type != Character.COMBINING_SPACING_MARK.toInt() &&
                type != Character.ENCLOSING_MARK.toInt()
            ) break
            end += Character.charCount(text.codePointAt(end))
        }
        return end
    }

    internal fun Element.textNodesDeep(): Sequence<TextNode> = sequence {
        childNodes().forEach { node ->
            when (node) {
                is TextNode -> yield(node)
                is Element -> yieldAll(node.textNodesDeep())
            }
        }
    }

    private fun emitContainer(container: Element, output: MutableList<String>) {
        val inlineNodes = arrayListOf<Node>()
        fun flushInline() {
            if (inlineNodes.isEmpty()) return
            val wrapper = Element("div")
            inlineNodes.forEach { wrapper.appendChild(it.clone()) }
            emitAtomic(wrapper, output)
            inlineNodes.clear()
        }

        val batchedBlocks = arrayListOf<Element>()
        fun flushBatchedBlocks() {
            if (batchedBlocks.isEmpty()) return
            if (batchedBlocks.size == 1) {
                emitAtomic(batchedBlocks[0], output)
            } else {
                val batchHtml = batchedBlocks.joinToString("") { renderBlockHtml(it) }
                output += "<usehtml><div>$batchHtml</div></usehtml>"
            }
            batchedBlocks.clear()
        }

        container.childNodes().forEach { node ->
            if (node is Element && isBlock(node)) {
                flushInline()
                if (isBatchableLinkBlock(node)) {
                    batchedBlocks += node
                    if (batchedBlocks.size >= 50) {
                        flushBatchedBlocks()
                    }
                } else {
                    flushBatchedBlocks()
                    if (node.normalName() in containerTags &&
                        (node.childNodes().any { it is Element && (isBlock(it) || it.normalName() == "br") } ||
                            node.select("a").size > 10 ||
                            node.outerHtml().length > maxAtomicBlockLength)
                    ) {
                        emitContainer(node, output)
                    } else {
                        emitAtomic(node, output)
                    }
                }
            } else if (node is Element && node.normalName() == "br") {
                flushBatchedBlocks()
                inlineNodes += node
                val linkCount = inlineNodes.count { it is Element && it.normalName() == "a" }
                if (linkCount >= 50 || (linkCount == 0 && inlineNodes.size >= 60)) {
                    flushInline()
                }
            } else {
                flushBatchedBlocks()
                inlineNodes += node
                val linkCount = inlineNodes.count { it is Element && it.normalName() == "a" }
                if (linkCount >= 50 || inlineNodes.size >= 100) {
                    flushInline()
                }
            }
        }
        flushInline()
        flushBatchedBlocks()
    }

    private fun isBatchableLinkBlock(element: Element): Boolean {
        if (element.normalName() !in setOf("p", "div", "li")) return false
        if (isHeading(element)) return false
        if (element.children().any { isBlock(it) }) return false
        if (element.select("img, image").isNotEmpty()) return false
        if (element.hasAttr("data-legado-dropcap") || element.select("[data-legado-dropcap]").isNotEmpty()) return false
        val links = element.select("a")
        if (links.isEmpty()) return false
        val text = element.text().trim()
        if (text.length > 250) return false
        val linkTextLen = links.sumOf { it.text().length }
        return linkTextLen >= text.length * 0.5 || text.length <= 60
    }

    private fun renderBlockHtml(element: Element): String {
        val normalName = element.normalName()
        var html = if (normalName == "li") {
            "<p>${element.html()}</p>".replace(Regex("[\\r\\n]+"), " ")
        } else {
            element.outerHtml().replace(Regex("[\\r\\n]+"), " ")
        }
        val alignment = element.attr("data-legado-align")
        val indent = element.attr("data-legado-indent")
        val isBold = element.attr("data-legado-bold") == "true"
        val isItalic = element.attr("data-legado-italic") == "true"
        val color = element.attr("data-legado-color")

        if (isItalic && !html.startsWith("<i>") && !html.startsWith("<em>")) {
            html = "<i>$html</i>"
        }
        if (isBold && !html.startsWith("<b>") && !html.startsWith("<strong>")) {
            html = "<b>$html</b>"
        }
        if (color.isNotBlank() && !html.startsWith("<font")) {
            html = "<font color=\"$color\">$html</font>"
        }
        if (indent.isNotBlank()) {
            val cleanIndent = indent.replace(" ", "")
            html = "<legado-indent-$cleanIndent>$html</legado-indent-$cleanIndent>"
        }
        if (alignment.isNotBlank()) {
            html = "<legado-align-$alignment>$html</legado-align-$alignment>"
        }
        return html
    }

    private fun emitAtomic(element: Element, output: MutableList<String>) {
        val images = element.select("img, image")
        if (!element.hasText() && images.isEmpty()) return
        if (images.isNotEmpty() && element.text().isBlank()) {
            images.forEach { img ->
                val src = img.attr("src")
                    .ifBlank { img.attr("xlink:href") }
                    .ifBlank { img.attr("href") }
                if (src.isNotBlank()) {
                    output += "<img src=\"$src\">"
                }
            }
            return
        }
        val normalName = element.normalName()
        val html = if (normalName == "li") {
            "<p>${element.html()}</p>".replace(Regex("[\\r\\n]+"), " ")
        } else {
            element.outerHtml().replace(Regex("[\\r\\n]+"), " ")
        }
        val hasRichLayout = images.isEmpty() && element.getAllElements().any { child ->
            child.normalName() in richTags ||
                child.hasAttr("data-legado-dropcap") ||
                child.hasAttr("data-legado-align") ||
                child.hasAttr("data-legado-indent") ||
                child.hasAttr("data-legado-bold") ||
                child.hasAttr("data-legado-italic") ||
                child.hasAttr("data-legado-color")
        }
        val rendered = if (hasRichLayout) {
            "<usehtml>${renderBlockHtml(element)}</usehtml>"
        } else {
            HtmlFormatter.formatKeepImg(html)
        }
        if (rendered.isNotBlank()) output += rendered
    }

    private fun isBlock(element: Element): Boolean =
        element.normalName() in blockTags || element.normalName() in containerTags
}
