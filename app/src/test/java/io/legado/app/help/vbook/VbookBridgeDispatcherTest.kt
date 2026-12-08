package io.legado.app.help.vbook

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class VbookBridgeDispatcherTest {

    @Test
    fun `html elements first and last return null on empty selection instead of dummy node`() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        app.injectAsAppCtx()

        val dummyDir = File(app.cacheDir, "test_vbook_plugin").apply { mkdirs() }
        val client = OkHttpClient()
        val fetchEngine = VbookExecutor.FetchEngine(client, "test-ua")
        val scriptLoader = VbookExecutor.ScriptLoader(dummyDir)

        val dispatcher = VbookBridgeDispatcher(
            androidContext = app,
            sourceId = "test_plugin",
            sourceDir = dummyDir,
            configUrl = "",
            configValues = emptyMap(),
            client = client,
            fetchEngine = fetchEngine,
            scriptLoader = scriptLoader
        )
        val html = "<html><body><div class='content'>Hello World</div></body></html>"
        val docId = dispatcher.dispatch("HtmlDocument_parse", arrayOf(html)) as String
        assertNotNull(docId)

        // Select non-existent elements
        val emptyElemsId = dispatcher.dispatch("HtmlElement_select", arrayOf(docId, ".non_existent")) as String
        val size = dispatcher.dispatch("HtmlElements_size", arrayOf(emptyElemsId)) as Int
        assertEquals(0, size)

        // first, last, get should return null
        val firstResult = dispatcher.dispatch("HtmlElements_first", arrayOf(emptyElemsId))
        assertNull("first() on empty elements must be null", firstResult)

        val lastResult = dispatcher.dispatch("HtmlElements_last", arrayOf(emptyElemsId))
        assertNull("last() on empty elements must be null", lastResult)

        val getResult = dispatcher.dispatch("HtmlElements_get", arrayOf(emptyElemsId, 0))
        assertNull("get(0) on empty elements must be null", getResult)

        // Select existing elements
        val contentElemsId = dispatcher.dispatch("HtmlElement_select", arrayOf(docId, ".content")) as String
        val contentSize = dispatcher.dispatch("HtmlElements_size", arrayOf(contentElemsId)) as Int
        assertEquals(1, contentSize)

        val validFirstId = dispatcher.dispatch("HtmlElements_first", arrayOf(contentElemsId)) as? String
        assertNotNull(validFirstId)
        val text = dispatcher.dispatch("HtmlElement_text", arrayOf(validFirstId)) as String
        assertEquals("Hello World", text)
    }
}
