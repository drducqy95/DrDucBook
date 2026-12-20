package io.legado.app.help.vbook

import android.app.Application
import android.net.Uri
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class VbookTranslatorEngineTest {

    private val application: Application
        get() = RuntimeEnvironment.getApplication()

    private val pluginRoot: File
        get() = File(application.filesDir, "vbook_plugins")

    @Before
    fun setup() {
        application.injectAsAppCtx()
        pluginRoot.deleteRecursively()
    }

    @After
    fun tearDown() {
        pluginRoot.deleteRecursively()
    }

    @Test
    fun parseTranslatorResponseHandlesPlainStringAndJsonPayloads() {
        assertEquals("Xin chào", VbookTranslatorEngine.parseTranslatorResponse("  Xin chào  "))
        assertEquals("Xin chào", VbookTranslatorEngine.parseTranslatorResponse("""{"code":0,"data":"Xin chào"}"""))
        assertEquals("Bản dịch", VbookTranslatorEngine.parseTranslatorResponse("""{"code":0,"data":{"text":"Bản dịch"}}"""))
        assertEquals("Kết quả", VbookTranslatorEngine.parseTranslatorResponse("""{"code":0,"data":{"translation":"Kết quả"}}"""))
    }

    @Test
    fun splitByLineBoundaryRespectsMaxChunkSizeWithoutBreakingShortLines() {
        val text = (1..10).joinToString("\n") { "Dòng thứ $it có nội dung dài." }
        val chunks = VbookTranslatorEngine.splitByLineBoundary(text, 70)
        assertTrue(chunks.size > 1)
        assertEquals(text, chunks.joinToString("\n"))
        assertTrue(chunks.all { it.length <= 70 })
    }

    @Test
    fun importListTranslateAndRemoveTranslatorPluginEndToEnd() = runBlocking {
        val zip = createTranslatorZip(
            name = "Test Translator",
            source = "https://translator.example.test",
            script = """
                function execute(text, src, dst) {
                  return Response.success("[" + dst + "] " + text);
                }
            """.trimIndent(),
        )
        val uri = Uri.fromFile(zip)
        assertEquals(
            io.legado.app.domain.model.VbookPluginKind.TRANSLATOR,
            VbookPluginImporter.peekPluginKind(application, uri),
        )

        val installed = VbookTranslatorEngine.importPlugin(application, uri)
        assertEquals("Test Translator", installed.name)
        assertEquals(1, VbookTranslatorEngine.listInstalled(application).size)

        val translated = VbookTranslatorEngine.translateText(
            context = application,
            pluginId = installed.pluginId,
            text = "你好",
            sourceLanguage = "zh",
            targetLanguage = "vi",
        ).getOrThrow()
        assertEquals("[vi] 你好", translated)

        assertTrue(VbookTranslatorEngine.removePlugin(application, installed.pluginId))
        assertTrue(VbookTranslatorEngine.listInstalled(application).isEmpty())
        assertFalse(VbookTranslatorEngine.removePlugin(application, "../evil"))
    }

    private fun createTranslatorZip(name: String, source: String, script: String): File {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("plugin.json"))
            zip.write(
                """
                {
                  "metadata": {
                    "name": "$name",
                    "author": "Test",
                    "version": 1,
                    "source": "$source",
                    "type": "translator",
                    "description": "Unit test translator"
                  },
                  "script": {
                    "translate": "translate.js"
                  }
                }
                """.trimIndent().toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("src/translate.js"))
            zip.write(script.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return File(application.cacheDir, "vbook_translator_test.zip").apply {
            writeBytes(out.toByteArray())
        }
    }
}
