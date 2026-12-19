package io.legado.app.model.tts

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class VieNeuNanoVoicesTest {

    @Test
    fun testVieNeuNano25VoicesAssetsIntegrity() {
        val jsonFile = File("src/main/assets/tts_models/vieneu_nano/voices_v3_nano.json")
        assumeTrue("Skipping: local asset voices_v3_nano.json not present in CI", jsonFile.isFile)

        val rootElement = Json.parseToJsonElement(jsonFile.readText()).jsonObject
        val presets = rootElement["presets"]?.jsonObject
        assertNotNull("Presets không được null", presets)

        val baseVoices = LocalTtsModelRegistry.DEFAULT_VIENEU_NANO_BASE_VOICES
        assertEquals("Phải có đủ 25 giọng đọc cơ bản chuẩn", 25, baseVoices.size)

        // Verify distinct IDs from 0 to 24
        val ids = baseVoices.map { it.id }.toSet()
        assertEquals(25, ids.size)
        assertTrue((0..24).all { it in ids })

        for (voice in baseVoices) {
            assertTrue("Tên giọng không được rỗng: ${voice.id}", voice.name.isNotBlank())
            val preset = presets?.get(voice.name)?.jsonObject
            assertNotNull("Phải tìm thấy preset cho '${voice.name}'", preset)

            val emb = preset!!["speaker_emb"]?.jsonArray
            assertNotNull("Speaker emb của '${voice.name}' không được null", emb)
            assertEquals("Speaker emb của '${voice.name}' phải đủ 192 chiều", 192, emb!!.size)

            for (i in 0 until 192) {
                val v = emb[i].jsonPrimitive.double.toFloat()
                assertFalse("Giá trị embedding không được NaN", v.isNaN())
                assertFalse("Giá trị embedding không được Infinite", v.isInfinite())
            }

            val gender = preset["gender"]?.jsonPrimitive?.content ?: ""
            assertTrue("Giới tính phải là male hoặc female: '$gender'", gender == "male" || gender == "female")
        }
    }

    @Test
    fun testKnownVoicesAlignmentWithRegistry() {
        val registryVoices = LocalTtsModelRegistry.DEFAULT_VIENEU_NANO_BASE_VOICES
        val importerKnown = LocalTtsModelImporter.VIENEU_KNOWN_VOICES

        assertEquals(25, registryVoices.size)
        assertEquals(25, importerKnown.size)

        for (v in registryVoices) {
            val knownName = importerKnown[v.id]
            assertEquals("Tên giọng ID ${v.id} phải khớp tuyệt đối giữa Registry và Importer", v.name, knownName)
        }
    }
}
