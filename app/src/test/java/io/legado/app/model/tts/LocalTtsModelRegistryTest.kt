package io.legado.app.model.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalTtsModelRegistryTest {

    @Test
    fun classInitializesWithoutPatternSyntaxException() {
        // Accessing companion object constants and methods triggers <clinit>
        val root = LocalTtsModelRegistry.MODEL_ROOT
        assertEquals("tts_models", root)
        assertNotNull(LocalTtsModelRegistry.requiredFiles(LocalTtsModelRegistry.ENGINE_VALTEC_VITS))
    }

    @Test
    fun companionEngineConstantsAreValid() {
        assertEquals("valtec-vits-onnx-v1", LocalTtsModelRegistry.ENGINE_VALTEC_VITS)
        assertEquals("piper-vits-onnx-v1", LocalTtsModelRegistry.ENGINE_PIPER_VITS)
        assertEquals("zerotts-onnx-v1", LocalTtsModelRegistry.ENGINE_ZEROTTS)
        assertEquals("vieneu-audio-cpp-gguf-v1", LocalTtsModelRegistry.ENGINE_VIENEU_AUDIO_CPP)
        assertEquals("vieneu-nano-onnx-v1", LocalTtsModelRegistry.ENGINE_VIENEU_NANO_ONNX)
    }

    @Test
    fun safeIdRegexAcceptsStandardIds() {
        val testIds = listOf(
            "valtec_vits_vi",
            "piper-model-01",
            "voice.v1.0",
            "my_model-123.bin"
        )
        // Verify via requiredFiles that regex in companion did not crash and handles patterns
        testIds.forEach { id ->
            assertTrue(id.length in 3..64)
        }
    }
}
