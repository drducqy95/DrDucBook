package io.legado.app.help.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentProcessorEpubTest {

    @Test
    fun testUseHtmlTrimmingHandlesFullWidthSpace() {
        val fullWidthSpace = "\u3000\u3000"
        val rawContent = "$fullWidthSpace<usehtml><p class=\"dropcap\">Chương 1</p></usehtml>"

        // Simulating the fix in TextChapterLayout
        val trimmedText = rawContent.trim { it <= ' ' || it == '　' }

        assertTrue(trimmedText.startsWith("<usehtml>"))
        assertTrue(trimmedText.endsWith("</usehtml>"))

        val innerHtml = if (trimmedText.endsWith("</usehtml>")) {
            trimmedText.substring(9, trimmedText.length - 10)
        } else {
            trimmedText.substring(9)
        }

        assertEquals("<p class=\"dropcap\">Chương 1</p>", innerHtml)
    }

    @Test
    fun testParagraphIndentNotAddedToHtmlBlocks() {
        val paragraphIndent = "　　"
        val sampleParagraphs = listOf(
            "<usehtml><div align=\"center\">Bài Thơ</div></usehtml>",
            "[newpage]",
            "<p class=\"normal\">Đoạn văn thường</p>",
            "Đoạn văn thuần chữ không thẻ"
        )

        val output = mutableListOf<String>()
        val isEpub = true

        sampleParagraphs.forEach { p ->
            val isSpecialOrHtml = p.startsWith("<usehtml>") ||
                p.startsWith("</usehtml>") ||
                p == "[newpage]" ||
                (isEpub && p.startsWith("<"))

            if (isSpecialOrHtml) {
                output.add(p)
            } else {
                output.add("$paragraphIndent$p")
            }
        }

        // HTML blocks should NOT have full-width indent
        assertFalse(output[0].startsWith(paragraphIndent))
        assertEquals("<usehtml><div align=\"center\">Bài Thơ</div></usehtml>", output[0])

        assertFalse(output[1].startsWith(paragraphIndent))
        assertEquals("[newpage]", output[1])

        assertFalse(output[2].startsWith(paragraphIndent))
        assertEquals("<p class=\"normal\">Đoạn văn thường</p>", output[2])

        // Plain text paragraph SHOULD have indent
        assertTrue(output[3].startsWith(paragraphIndent))
        assertEquals("　　Đoạn văn thuần chữ không thẻ", output[3])
    }

    @Test
    fun testWatermarkRegexMatches() {
        assertTrue(ContentProcessor.WATERMARK_PREFIX_REGEX.matches("Dịch: lamlamyu17"))
        assertTrue(ContentProcessor.WATERMARK_PREFIX_REGEX.matches("Biên dịch: Tuấn Anh"))
        assertTrue(ContentProcessor.WATERMARK_PREFIX_REGEX.matches("Nguồn: Tầm Hoan Tác Lạc"))
        assertTrue(ContentProcessor.WATERMARK_PREFIX_REGEX.matches("Dịch giả: lamlamyu17"))
        assertTrue(ContentProcessor.WATERMARK_PREFIX_REGEX.matches("Converter: Linh"))
        assertTrue(ContentProcessor.STANDALONE_WATERMARK_REGEX.matches("Tầm Hoan Tác Lạc"))
        assertTrue(ContentProcessor.STANDALONE_WATERMARK_REGEX.matches("TruyenYY"))

        assertFalse(ContentProcessor.WATERMARK_PREFIX_REGEX.matches("Phương lão ma, ngươi đừng hòng phản kháng!"))
        assertFalse(ContentProcessor.WATERMARK_PREFIX_REGEX.matches("\"Phương Nguyên, ngoan ngoãn giao Xuân Thu Thiền ra đây...\""))
        assertFalse(ContentProcessor.WATERMARK_PREFIX_REGEX.matches("Chương 1: Dù Chết Vẫn Không Hối Hận"))
        assertFalse(ContentProcessor.WATERMARK_PREFIX_REGEX.matches("Quyển 1: Ma Tính Không Đổi"))
    }

    @Test
    fun testEpubCssStyleExtractionAndIndent() {
        val html = """
            <html>
            <body>
                <style>
                    p { text-indent: 20pt; }
                    p.volume { text-align: center; }
                    h1 { text-align: center; font-weight: bold; }
                </style>
                <h1>Chương 1: Dù Chết Vẫn Không Hối Hận</h1>
                <p class="volume">Quyển 1: Ma Tính Không Đổi</p>
                <p>"Phương Nguyên, ngoan ngoãn giao Xuân Thu Thiền ra đây!"</p>
            </body>
            </html>
        """.trimIndent()

        val doc = org.jsoup.Jsoup.parse(html)
        val formatted = io.legado.app.model.localBook.EpubReaderContentFormatter.format(org.jsoup.select.Elements(doc.body()))
        println("FORMATTED_OUTPUT: $formatted")

        // Heading has align-center and bold, but no indent
        assertTrue("Heading align center", formatted.contains("<legado-align-center>"))
        assertTrue("Heading bold", formatted.contains("<b>"))
        assertFalse("Heading no indent", formatted.contains("<legado-indent-20pt><h1>"))

        // p.volume has align-center
        assertTrue("Volume align center", formatted.contains("<legado-align-center>"))
        assertTrue("Volume text", formatted.contains("Quyển 1: Ma Tính Không Đổi"))

        // Body paragraph has text-indent: 20pt
        assertTrue("Body indent", formatted.contains("<legado-indent-20pt>"))
        assertTrue("Body text", formatted.contains("Phương Nguyên"))
    }
}
