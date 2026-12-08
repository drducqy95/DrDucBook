package io.legado.app.data.repository.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class KimiMimoWebHandlerTest {

    private val kimiHandler = KimiWebHandler()
    private val mimoHandler = MimoWebHandler()

    @Test
    fun parseKimiOpenAiFormat() {
        val json = """{"choices":[{"delta":{"content":"Kimi dịch thuật ngữ cảnh 200k tokens"}}]}"""
        val content = kimiHandler.parseKimiChunk(json)
        assertEquals("Kimi dịch thuật ngữ cảnh 200k tokens", content)
    }

    @Test
    fun parseKimiNativeTextFormat() {
        val json = """{"text":"Nội dung tiếp theo của chương truyện"}"""
        val content = kimiHandler.parseKimiChunk(json)
        assertEquals("Nội dung tiếp theo của chương truyện", content)
    }

    @Test
    fun parseMimoDeltaFormat() {
        val json = """{"choices":[{"delta":{"content":"Xiaomi MiMo dịch thuật mượt mà"}}]}"""
        val content = mimoHandler.parseMimoChunk(json)
        assertEquals("Xiaomi MiMo dịch thuật mượt mà", content)
    }
}
