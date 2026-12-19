package io.legado.app.model.localBook

import me.ag2s.epublib.domain.EpubBook
import me.ag2s.epublib.epub.EpubReader
import me.ag2s.epublib.epub.PackageDocumentReader
import me.ag2s.epublib.epub.ResourcesLoader
import me.ag2s.epublib.util.zip.ZipFileWrapper
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class EpubReaderTest {
    @Test
    fun testReadHangXomEpub() {
        val file = File("tools/hang_xom.epub").takeIf { it.exists() }
            ?: File("../tools/hang_xom.epub").takeIf { it.exists() }
            ?: File("d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/tools/hang_xom.epub")
        assumeTrue("Skipping: local fixture tools/hang_xom.epub not present", file.exists())
        val zipFile = ZipFile(file)
        val resources = ResourcesLoader.loadResources(ZipFileWrapper(zipFile), "utf-8")
        val packageResource = resources.getByIdOrHref("OEBPS/content.opf")
            ?: resources.getByIdOrHref("content.opf")
        println("packageResource: $packageResource")
        val reader = EpubReader()
        val book = reader.readEpubLazy(zipFile, "utf-8")
        println("Book title: ${book.title}")
        println("Resources total: ${book.resources.size()}")
        val coverRes = book.resources.getByHref("images/cover.jpg")
            ?: book.resources.getByHref("OEBPS/images/cover.jpg")
            ?: book.coverImage
        println("coverRes: $coverRes")
        if (coverRes != null) {
            val bytes = coverRes.data
            println("coverRes bytes length via data: ${bytes?.size}")
            val streamBytes = coverRes.inputStream.use { it.readBytes() }
            println("coverRes bytes length via inputStream: ${streamBytes.size}")
        }
        val endpaperRes = book.resources.getByHref("images/endpaper.jpg")
            ?: book.resources.getByHref("OEBPS/images/endpaper.jpg")
        println("endpaperRes: $endpaperRes")
        if (endpaperRes != null) {
            val bytes = endpaperRes.data
            println("endpaperRes bytes length: ${bytes?.size}")
        }

        // Test formatted content of chapters
        val coverResDoc = book.resources.getByHref("cover.xhtml") ?: book.resources.getByHref("OEBPS/cover.xhtml")
        if (coverResDoc != null) {
            val doc = org.jsoup.Jsoup.parse(String(coverResDoc.data, Charsets.UTF_8))
            println("--- cover.xhtml formatted ---")
            val formatted = EpubReaderContentFormatter.format(doc.select("body"))
            println(formatted)
        }
        val endpaperResDoc = book.resources.getByHref("endpaper.xhtml") ?: book.resources.getByHref("OEBPS/endpaper.xhtml")
        if (endpaperResDoc != null) {
            val doc = org.jsoup.Jsoup.parse(String(endpaperResDoc.data, Charsets.UTF_8))
            println("--- endpaper.xhtml formatted ---")
            val formatted = EpubReaderContentFormatter.format(doc.select("body"))
            println(formatted)
        }
        val tocResDoc = book.resources.getByHref("toc.xhtml") ?: book.resources.getByHref("OEBPS/toc.xhtml")
        if (tocResDoc != null) {
            val doc = org.jsoup.Jsoup.parse(String(tocResDoc.data, Charsets.UTF_8))
            println("--- toc.xhtml formatted ---")
            val formatted = EpubReaderContentFormatter.format(doc.select("body"))
            println(formatted.take(300))
        }
        val ch1ResDoc = book.resources.getByHref("chapter-01.xhtml") ?: book.resources.getByHref("OEBPS/chapter-01.xhtml")
        if (ch1ResDoc != null) {
            val doc = org.jsoup.Jsoup.parse(String(ch1ResDoc.data, Charsets.UTF_8))
            println("--- chapter-01.xhtml formatted ---")
            val formatted = EpubReaderContentFormatter.format(doc.select("body"))
            println(formatted.take(500))
        }
    }
}

