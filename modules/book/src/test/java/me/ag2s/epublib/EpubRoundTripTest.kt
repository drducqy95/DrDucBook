package me.ag2s.epublib

import me.ag2s.epublib.epub.EpubReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EpubRoundTripTest {

    private fun buildMinimalEpub2(title: String, author: String, chapterBody: String): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun put(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }

            put("mimetype", "application/epub+zip")
            put(
                "META-INF/container.xml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
                """.trimIndent(),
            )
            put(
                "OEBPS/content.opf",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="2.0" unique-identifier="uid">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:identifier id="uid">urn:uuid:p205-test-0001</dc:identifier>
                    <dc:title>$title</dc:title>
                    <dc:creator>$author</dc:creator>
                    <dc:language>vi</dc:language>
                  </metadata>
                  <manifest>
                    <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
                    <item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
                  </manifest>
                  <spine toc="ncx">
                    <itemref idref="ch1"/>
                  </spine>
                </package>
                """.trimIndent(),
            )
            put(
                "OEBPS/toc.ncx",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
                  <head><meta name="dtb:uid" content="urn:uuid:p205-test-0001"/></head>
                  <docTitle><text>$title</text></docTitle>
                  <navMap>
                    <navPoint id="np1" playOrder="1">
                      <navLabel><text>Chapter 1</text></navLabel>
                      <content src="ch1.xhtml"/>
                    </navPoint>
                  </navMap>
                </ncx>
                """.trimIndent(),
            )
            put(
                "OEBPS/ch1.xhtml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <html xmlns="http://www.w3.org/1999/xhtml">
                  <head><title>Chapter 1</title></head>
                  <body><h1>Chapter 1</h1><p>$chapterBody</p></body>
                </html>
                """.trimIndent(),
            )
        }
        return out.toByteArray()
    }

    @Test
    fun readMinimalEpubPreservesMetadataTocAndChapterContent() {
        val bytes = buildMinimalEpub2(
            title = "P205 Test Book",
            author = "DrDuc Author",
            chapterBody = "Hello EPUB parser!",
        )

        val parsed = EpubReader().readEpub(ByteArrayInputStream(bytes))
        assertEquals("P205 Test Book", parsed.title)
        assertTrue("Author should parse", parsed.metadata.authors.isNotEmpty())
        assertEquals(1, parsed.contents.size)
        val chapterText = String(parsed.contents[0].data, StandardCharsets.UTF_8)
        assertTrue("Chapter text preserved", chapterText.contains("Hello EPUB parser!"))
        assertNotNull("TOC should have entry", parsed.tableOfContents.tocReferences.firstOrNull())
    }

    @Test
    fun readingCorruptStreamThrowsOrReturnsEmptyBookSafely() {
        val invalid = "not-a-zip-file".toByteArray(StandardCharsets.UTF_8)
        val result = runCatching { EpubReader().readEpub(ByteArrayInputStream(invalid)) }
        if (result.isSuccess) {
            assertTrue("Corrupt bytes must not yield valid chapters", result.getOrThrow().contents.isEmpty())
        }
    }
}
