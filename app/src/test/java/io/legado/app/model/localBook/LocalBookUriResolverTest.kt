package io.legado.app.model.localBook

import android.net.Uri
import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.help.book.getLocalUri
import io.legado.app.utils.isContentScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalBookUriResolverTest {

    @Test
    fun testSafContentUriPreservedWhenNoRawFileAccess() {
        val safUrl = "content://com.android.externalstorage.documents/tree/primary%3AAI%20Output/document/primary%3AAI%20Output%2FCo%20Chan%20Nhan%20-%20Co%20Chan%20Nhan.epub"
        val book = Book(
            type = BookType.text or BookType.local,
            bookUrl = safUrl,
            name = "Co Chan Nhan",
            originName = "Co Chan Nhan - Co Chan Nhan.epub"
        )

        val uri = book.getLocalUri()
        // When raw file cannot be read, getLocalUri must preserve the SAF content URI
        assertTrue("URI should be content scheme, got: $uri", uri.isContentScheme())
        assertEquals(safUrl, uri.toString())
    }

    @Test
    fun testRawFilePathPreservedForNormalFile() {
        val fileUrl = "file:///storage/emulated/0/Download/test_book.epub"
        val book = Book(
            type = BookType.text or BookType.local,
            bookUrl = fileUrl,
            name = "Test Book",
            originName = "test_book.epub"
        )

        val uri = book.getLocalUri()
        assertEquals("file", uri.scheme)
        assertTrue(uri.path?.endsWith("test_book.epub") == true)
    }
}
