package io.legado.app.model.tts

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class PiperModelsIntegrationTest {

    private fun resolveProjectFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val parentRel = File("..", relativePath)
        if (parentRel.exists()) return parentRel
        return direct
    }

    @Test
    fun testVbookSourcePiperZipsIntegrity() {
        val models = listOf(
            "ngocngan3701.zip",
            "ngochuyennew.zip",
            "adam1.zip",
        )
        for (m in models) {
            val file = resolveProjectFile("tools/Vbook/vbook-settings-ai-tts/tts/models/$m")
            assumeTrue("Skipping: local Piper model $m not present in CI", file.isFile)
            assertTrue("Vbook zip file $m phải có kích thước > 50MB", file.length() > 50_000_000L)

            ZipFile(file).use { zip ->
                val onnxEntry = zip.getEntry("model.onnx")
                assertNotNull("File $m phải chứa model.onnx", onnxEntry)
                assertTrue("model.onnx trong $m phải có kích thước > 60MB", onnxEntry.size > 60_000_000L)

                val tokensEntry = zip.getEntry("tokens.txt")
                assertNotNull("File $m phải chứa tokens.txt", tokensEntry)
                val tokenLines = zip.getInputStream(tokensEntry).bufferedReader(Charsets.UTF_8).readLines()
                assertEquals("tokens.txt trong $m phải có đủ 161 dòng", 161, tokenLines.size)
            }
        }
    }

    @Test
    fun testPreparedPiperModelsManifestAndConfig() {
        val preparedRoot = resolveProjectFile("scratch/piper_prepared")
        if (!preparedRoot.isDirectory) return

        val expectedModels = listOf(
            Triple(LocalTtsModelRegistry.PIPER_MODEL_NGOCNGAN_ID, "Ngọc Ngạn (Piper)", "Ngọc Ngạn"),
            Triple(LocalTtsModelRegistry.PIPER_MODEL_NGOCHUYEN_ID, "Ngọc Huyền mới (Piper)", "Ngọc Huyền (mới)"),
            Triple(LocalTtsModelRegistry.PIPER_MODEL_ADAM_ID, "Adam (Piper)", "Adam"),
        )

        for ((id, expectedName, voiceName) in expectedModels) {
            val dir = File(preparedRoot, id)
            assertTrue("Thư mục model $id phải tồn tại trong scratch/piper_prepared", dir.isDirectory)

            val manifestFile = File(dir, LocalTtsModelRegistry.MANIFEST_FILE)
            assertTrue("File manifest tts-model.json phải tồn tại trong $id", manifestFile.isFile)
            val manifestJson = Json.parseToJsonElement(manifestFile.readText()).jsonObject
            assertEquals(id, manifestJson["id"]?.jsonPrimitive?.content)
            assertEquals(expectedName, manifestJson["name"]?.jsonPrimitive?.content)
            assertEquals(LocalTtsModelRegistry.ENGINE_PIPER_VITS, manifestJson["engine"]?.jsonPrimitive?.content)
            assertEquals("vi", manifestJson["language"]?.jsonPrimitive?.content)
            assertEquals(22050, manifestJson["sampleRate"]?.jsonPrimitive?.intOrNull)

            val configFile = File(dir, LocalTtsModelRegistry.PIPER_CONFIG_FILE)
            assertTrue("File model.onnx.json phải tồn tại trong $id", configFile.isFile)
            val configJson = Json.parseToJsonElement(configFile.readText()).jsonObject
            val idMap = configJson["phoneme_id_map"]?.jsonObject
            assertNotNull("phoneme_id_map trong model.onnx.json không được null", idMap)
            assertTrue("phoneme_id_map phải có ít nhất 150 tokens", idMap!!.size >= 150)
            assertTrue("phoneme_id_map phải có pad token _", idMap.containsKey("_"))
            assertTrue("phoneme_id_map phải có bos token ^", idMap.containsKey("^"))
            assertTrue("phoneme_id_map phải có eos token $", idMap.containsKey("$"))
            assertTrue("phoneme_id_map phải có space token", idMap.containsKey(" "))

            val modelFile = File(dir, LocalTtsModelRegistry.PIPER_MODEL_FILE)
            assertTrue("model.onnx phải tồn tại trong $id", modelFile.isFile)
            assertTrue("model.onnx kích thước phải > 60MB", modelFile.length() > 60_000_000L)
        }
    }

    @Test
    fun testPreservedModelIdsSetContainsAllThreePiperModels() {
        assertTrue(LocalTtsModelRegistry.PIPER_MODEL_NGOCNGAN_ID in LocalTtsModelRegistry.PRESERVED_MODEL_IDS)
        assertTrue(LocalTtsModelRegistry.PIPER_MODEL_NGOCHUYEN_ID in LocalTtsModelRegistry.PRESERVED_MODEL_IDS)
        assertTrue(LocalTtsModelRegistry.PIPER_MODEL_ADAM_ID in LocalTtsModelRegistry.PRESERVED_MODEL_IDS)
    }
}
