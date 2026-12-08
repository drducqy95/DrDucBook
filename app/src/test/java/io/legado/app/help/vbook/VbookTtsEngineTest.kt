package io.legado.app.help.vbook

import android.app.Application
import android.net.Uri
import io.legado.app.data.appDb
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class VbookTtsEngineTest {

    private val application: Application
        get() = RuntimeEnvironment.getApplication()

    private val pluginRoot: File
        get() = File(application.filesDir, "vbook_plugins")

    @Before
    fun setUp() {
        application.injectAsAppCtx()
        pluginRoot.deleteRecursively()
    }

    @After
    fun tearDown() {
        pluginRoot.deleteRecursively()
    }

    @Test
    fun importTtsPlugin_createsHttpTtsAndRegistersVoices() = runBlocking {
        val zipFile = File(application.cacheDir, "test_tts_plugin.zip")
        zipFile.writeBytes(createTtsPluginZip())

        val imported = VbookTtsEngine.importPlugin(application, Uri.fromFile(zipFile))

        assertEquals(2, imported.size)
        assertTrue(imported.any { it.name.contains("Test TTS") && it.name.contains("Hoài My") })
        assertTrue(imported.any { it.name.contains("Test TTS") && it.name.contains("Nam Minh") })

        val firstTts = imported.first()
        assertTrue(firstTts.url.startsWith("vbook-tts://"))

        val inDao = appDb.httpTTSDao.get(firstTts.id)
        assertNotNull(inDao)
        assertEquals(firstTts.name, inDao?.name)
    }

    @Test
    fun synthesize_returnsAudioStreamFromBase64Response() = runBlocking {
        val zipFile = File(application.cacheDir, "test_tts_synth.zip")
        zipFile.writeBytes(createTtsPluginZip())

        val imported = VbookTtsEngine.importPlugin(application, Uri.fromFile(zipFile))
        val firstTts = imported.first()

        val uri = Uri.parse(firstTts.url)
        val pluginId = uri.host ?: uri.path.orEmpty().trim('/')
        val voice = uri.getQueryParameter("voice").orEmpty()

        val stream = VbookTtsEngine.synthesize(
            context = application,
            pluginId = pluginId,
            voice = voice,
            text = "Thử nghiệm giọng đọc",
        )

        assertNotNull(stream)
        val bytes = stream.readBytes()
        assertTrue(bytes.isNotEmpty())
        assertEquals("fake_audio_mp3_payload", String(bytes))
    }

    private fun createTtsPluginZip(): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("plugin.json"))
            zip.write(
                """
                {
                  "metadata": {
                    "name": "Test TTS",
                    "author": "DrDuc",
                    "version": 1,
                    "source": "https://tts.example.com",
                    "type": "tts"
                  },
                  "script": {
                    "voice": "voice.js",
                    "tts": "tts.js"
                  },
                  "config": {
                    "max_length": 300
                  }
                }
                """.trimIndent().toByteArray(),
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("src/voice.js"))
            zip.write(
                """
                function execute() {
                    return Response.success([
                        { id: "vi-VN-HoaiMyNeural;Female", language: "vi-VN" },
                        { id: "vi-VN-NamMinhNeural;Male", language: "vi-VN" }
                    ]);
                }
                """.trimIndent().toByteArray(),
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("src/tts.js"))
            zip.write(
                """
                function execute(text, voice) {
                    var base64 = btoa("fake_audio_mp3_payload");
                    return Response.success(base64);
                }
                """.trimIndent().toByteArray(),
            )
            zip.closeEntry()
        }
        return output.toByteArray()
    }
}
