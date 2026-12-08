package io.legado.app.model.localBook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EpubTitleResolverTest {

    @Test
    fun replacesUnknownPlaceholderWithVisibleHeading() {
        val result = EpubTitleResolver.resolve(
            resourceTitle = "Unknown",
            html = "<html><head><title>Unknown</title></head><body><h3>BÀN VỀ HAM MUỐN</h3></body></html>",
            fallback = "--卷首--",
        )

        assertEquals("BÀN VỀ HAM MUỐN", result.value)
        assertTrue(result.derivedFromBody)
    }

    @Test
    fun keepsMeaningfulNavigationTitle() {
        val result = EpubTitleResolver.resolve(
            resourceTitle = "Lời cảm ơn",
            html = "<h1>Duplicate body heading</h1>",
            fallback = "--卷首--",
        )

        assertEquals("Lời cảm ơn", result.value)
        assertFalse(result.derivedFromBody)
    }

    @Test
    fun rejectsXhtmlFilenameAndResolvesSemanticRoles() {
        val coverResult = EpubTitleResolver.resolve(
            resourceTitle = null,
            html = "<html><head><title>cover.xhtml</title></head><body data-he2-role=\"COVER\"><div class=\"coverpage\"><img src=\"images/cover.jpg\"/></div></body></html>",
            fallback = "--卷首--",
        )
        assertEquals("Bìa sách", coverResult.value)
        assertTrue(coverResult.derivedFromBody)

        val endpaperResult = EpubTitleResolver.resolve(
            resourceTitle = null,
            html = "<html><head><title>endpaper.xhtml</title></head><body data-he2-role=\"ENDPAPER\"><div class=\"endpaperpage\"><img src=\"images/endpaper.jpg\"/></div></body></html>",
            fallback = "--卷首--",
        )
        assertEquals("Tờ gác", endpaperResult.value)
        assertTrue(endpaperResult.derivedFromBody)

        val tocResult = EpubTitleResolver.resolve(
            resourceTitle = null,
            html = "<html><head><title>toc.xhtml</title></head><body data-he2-role=\"TOC\"><nav epub:type=\"toc\"><h1>Mục lục</h1></nav></body></html>",
            fallback = "--卷首--",
        )
        assertEquals("Mục lục", tocResult.value)
        assertTrue(tocResult.derivedFromBody)

        val charactersResult = EpubTitleResolver.resolve(
            resourceTitle = null,
            html = "<html><head><title>characters.xhtml</title></head><body data-he2-role=\"CHARACTER_LIST\"><section><h1>Danh sách nhân vật</h1></section></body></html>",
            fallback = "--卷首--",
        )
        assertEquals("Danh sách nhân vật", charactersResult.value)
        assertTrue(charactersResult.derivedFromBody)
    }
}
