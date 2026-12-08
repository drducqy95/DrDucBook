package io.legado.app.help.vbook

import android.app.Application
import com.script.rhino.RhinoScriptEngine
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class VbookHostHandlersTest {

    private lateinit var context: Application

    private lateinit var sampleBase64Image: String

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.injectAsAppCtx()
        RhinoScriptEngine.hashCode()

        val bmp = android.graphics.Bitmap.createBitmap(2, 2, android.graphics.Bitmap.Config.ARGB_8888)
        val baos = java.io.ByteArrayOutputStream()
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, baos)
        sampleBase64Image = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
    }

    @Test
    fun `Graphics2D creates canvas, loads image and captures data URI`() {
        val client = OkHttpClient()
        val result = execute(
            pluginId = "graphics-basic",
            client = client,
            script = """
                function execute() {
                    var img = Graphics.createImage("$sampleBase64Image");
                    var canvas = Graphics.createCanvas(10, 10);
                    canvas.drawImage(img, 0, 0, 2, 2, 0, 0, 10, 10);
                    var captured = canvas.capture();
                    return Response.success({
                        captured: captured,
                        width: img.width,
                        height: img.height
                    });
                }
            """.trimIndent()
        )

        assertEquals(0, result.getInt("code"))
        val data = result.getJSONObject("data")
        assertEquals(2, data.getInt("width"))
        assertEquals(2, data.getInt("height"))
        val captured = data.getString("captured")
        assertTrue("Capture should return data URI", captured.startsWith("data:image/"))
        assertTrue("Capture should contain base64", captured.contains("base64,"))
    }

    @Test
    fun `Graphics2D stitches manga puzzle tiles into composite canvas`() {
        val client = OkHttpClient()
        val result = execute(
            pluginId = "manga-stitching",
            client = client,
            script = """
                function execute() {
                    var tile = Graphics.createImage("$sampleBase64Image");
                    var canvas = Graphics.createCanvas(20, 20);
                    // Draw 4 tiles into 4 quadrants
                    canvas.drawImage(tile, 0, 0, 10, 10);
                    canvas.drawImage(tile, 10, 0, 10, 10);
                    canvas.drawImage(tile, 0, 10, 10, 10);
                    canvas.drawImage(tile, 10, 10, 10, 10);
                    var output = canvas.capture();
                    return Response.success({
                        output: output
                    });
                }
            """.trimIndent()
        )

        assertEquals(0, result.getInt("code"))
        val output = result.getJSONObject("data").getString("output")
        assertTrue(output.startsWith("data:image/"))
    }

    @Test
    fun `LocalDatabase persists and queries key-value data with SQLite`() {
        val client = OkHttpClient()
        val result = execute(
            pluginId = "db-test-plugin",
            client = client,
            script = """
                function execute() {
                    var bookId = "b1001";
                    localDatabase.upsert(bookId, "settings", "zoom", "150");
                    localDatabase.upsert(bookId, "settings", "theme", "dark");
                    
                    var zoom = localDatabase.get(bookId, "settings", "zoom");
                    var countBefore = localDatabase.count(bookId, "settings");

                    localDatabase.upsertAll(bookId, "bookmarks", {
                        "ch1": "p5",
                        "ch2": "p12",
                        "ch3": "p1"
                    });
                    var bmCount = localDatabase.count(bookId, "bookmarks");
                    var bmList = localDatabase.list(bookId, "bookmarks", 0, 10);
                    var searchRes = localDatabase.search(bookId, "bookmarks", "ch2", 0, 10);

                    localDatabase.delete(bookId, "settings", "zoom");
                    var zoomAfter = localDatabase.get(bookId, "settings", "zoom");

                    localDatabase.clear(bookId, "bookmarks");
                    var bmCountAfter = localDatabase.count(bookId, "bookmarks");

                    return Response.success({
                        zoom: zoom,
                        countBefore: countBefore,
                        bmCount: bmCount,
                        bmListSize: bmList.length,
                        searchKey: searchRes[0].key,
                        searchValue: searchRes[0].value,
                        zoomAfter: zoomAfter,
                        bmCountAfter: bmCountAfter
                    });
                }
            """.trimIndent()
        )

        assertEquals(0, result.getInt("code"))
        val data = result.getJSONObject("data")
        assertEquals("150", data.getString("zoom"))
        assertEquals(2, data.getInt("countBefore"))
        assertEquals(3, data.getInt("bmCount"))
        assertEquals(3, data.getInt("bmListSize"))
        assertEquals("ch2", data.getString("searchKey"))
        assertEquals("p12", data.getString("searchValue"))
        assertTrue(data.isNull("zoomAfter") || data.getString("zoomAfter").isEmpty())
        assertEquals(0, data.getInt("bmCountAfter"))
    }

    @Test
    fun `LocalDatabase isolates data across different bookIds`() {
        val client = OkHttpClient()
        val result = execute(
            pluginId = "db-isolation-plugin",
            client = client,
            script = """
                function execute() {
                    localDatabase.upsert("book_A", "cfg", "font", "serif");
                    localDatabase.upsert("book_B", "cfg", "font", "sans-serif");

                    return Response.success({
                        fontA: localDatabase.get("book_A", "cfg", "font"),
                        fontB: localDatabase.get("book_B", "cfg", "font")
                    });
                }
            """.trimIndent()
        )

        assertEquals(0, result.getInt("code"))
        val data = result.getJSONObject("data")
        assertEquals("serif", data.getString("fontA"))
        assertEquals("sans-serif", data.getString("fontB"))
    }

    @Test
    fun `Browser manages headless session, blocked rules, and URL waiting`() {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val url = chain.request().url.toString()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(
                        """
                        <html>
                            <head><title>Manga Ch1</title></head>
                            <body>
                                <div id="content">Page loaded successfully</div>
                            </body>
                        </html>
                        """.trimIndent().toResponseBody("text/html".toMediaType())
                    )
                    .build()
            }
            .build()

        val result = execute(
            pluginId = "browser-test-plugin",
            client = client,
            script = """
                function execute() {
                    var b = Engine.newBrowser();
                    b.setUserAgent("DrDucMangaReader/1.0");
                    b.block(["ads\\.js", "\\.png$"]);
                    var doc = b.launch("https://reader.example.test/chapter-1");
                    var urls = b.urls();
                    var matched = b.waitUrl("chapter-1");
                    b.close();

                    return Response.success({
                        title: doc.select("title").text(),
                        content: doc.select("#content").text(),
                        urls: urls,
                        matched: matched
                    });
                }
            """.trimIndent()
        )

        assertEquals(0, result.getInt("code"))
        val data = result.getJSONObject("data")
        assertEquals("Manga Ch1", data.getString("title"))
        assertEquals("Page loaded successfully", data.getString("content"))
        assertEquals("https://reader.example.test/chapter-1", data.getString("matched"))
    }

    @Test
    fun `HttpResponse readLine reads multi-line streaming SSE content until EOF`() {
        val ssePayload = "data: {\"token\": \"DrDuc\"}\ndata: {\"token\": \"Book\"}\ndata: [DONE]\n"
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(ssePayload.toResponseBody("text/event-stream".toMediaType()))
                    .build()
            }
            .build()

        val result = execute(
            pluginId = "sse-stream-plugin",
            client = client,
            script = """
                function execute() {
                    var resp = fetch("https://reader.example.test/sse");
                    var lines = [];
                    var line = resp.readLine();
                    while (line !== null) {
                        lines.push(line);
                        line = resp.readLine();
                    }
                    return Response.success({
                        lines: lines
                    });
                }
            """.trimIndent()
        )

        assertEquals(0, result.getInt("code"))
        val lines = result.getJSONObject("data").getJSONArray("lines")
        assertEquals(3, lines.length())
        assertEquals("data: {\"token\": \"DrDuc\"}", lines.getString(0))
        assertEquals("data: {\"token\": \"Book\"}", lines.getString(1))
        assertEquals("data: [DONE]", lines.getString(2))
    }

    @Test
    fun `LocalBook facade executes safely without errors`() {
        val client = OkHttpClient()
        val result = execute(
            pluginId = "local-book-plugin",
            client = client,
            script = """
                function execute() {
                    var info = localBook.getInfo();
                    var toc = localBook.getTableOfContent();
                    var names = localBook.getNames();
                    var added = localBook.addName("Test", "KiemTra", true);
                    return Response.success({
                        info: info,
                        tocLength: toc.length,
                        added: added
                    });
                }
            """.trimIndent()
        )

        assertEquals(0, result.getInt("code"))
        val data = result.getJSONObject("data")
        assertNotNull(data.getJSONObject("info"))
        assertEquals(0, data.getInt("tocLength"))
        assertTrue(data.getBoolean("added"))
    }

    private fun execute(
        pluginId: String,
        client: OkHttpClient,
        script: String,
        pluginName: String = "HostHandlerTest",
        pluginSource: String = "https://reader.example.test",
    ): JSONObject {
        createPlugin(pluginId, pluginName, pluginSource, script)

        val raw = VbookExecutor(context, pluginId, client).executeScript(
            scriptName = "home.js",
            functionName = "execute",
            args = emptyArray(),
            configUrl = "",
            configValues = emptyMap(),
        )
        return JSONObject(raw)
    }

    private fun createPlugin(
        pluginId: String,
        pluginName: String,
        pluginSource: String,
        script: String,
    ) {
        val plugin = File(context.filesDir, "vbook_plugins/$pluginId")
        File(plugin, "src").mkdirs()
        File(plugin, "plugin.json").writeText(
            """
            {
              "metadata": {
                "name": "$pluginName",
                "author": "Test",
                "version": 1,
                "source": "$pluginSource",
                "type": "novel"
              },
              "script": {"home": "home.js"}
            }
            """.trimIndent(),
        )
        File(plugin, "src/home.js").writeText(script)
    }
}
