package io.legado.app.data.repository.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DeepSeekWebHandlerTest {

    private val handler = DeepSeekWebHandler()

    @Test
    fun parseDeepSeekContentDelta() {
        val json = """{"choices":[{"delta":{"content":"Đây là bản dịch tiếng Việt."}}]}"""
        val delta = handler.parseDeepSeekChunk(json)
        assertNotNull(delta)
        assertEquals("Đây là bản dịch tiếng Việt.", delta?.content)
        assertNull(delta?.reasoning)
    }

    @Test
    fun parseDeepSeekReasoningOnlyDelta() {
        val json = """{"choices":[{"delta":{"reasoning_content":"Suy nghĩ logic..."}}]}"""
        val delta = handler.parseDeepSeekChunk(json)
        assertNotNull(delta)
        assertNull(delta?.content)
        assertEquals("Suy nghĩ logic...", delta?.reasoning)
    }

    @Test
    fun parseDeepSeekBothContentAndReasoning() {
        val json = """{"choices":[{"delta":{"content":"Câu trả lời","reasoning_content":"Tư duy sâu"}}]}"""
        val delta = handler.parseDeepSeekChunk(json)
        assertNotNull(delta)
        assertEquals("Câu trả lời", delta?.content)
        assertEquals("Tư duy sâu", delta?.reasoning)
    }

    @Test(expected = Exception::class)
    fun parseDeepSeekErrorChunkThrows() {
        val json = """{"code":40003,"msg":"INVALID_TOKEN","data":null}"""
        handler.parseDeepSeekChunk(json)
    }

    @Test
    fun parseDeepSeekTextFormatChunk() {
        val json = """{"text":"Nội dung từ trường text"}"""
        val delta = handler.parseDeepSeekChunk(json)
        assertNotNull(delta)
        assertEquals("Nội dung từ trường text", delta?.content)
    }

    @Test
    fun parseDeepSeekResponseFormatChunk() {
        val json = """{"response":"Nội dung từ trường response"}"""
        val delta = handler.parseDeepSeekChunk(json)
        assertNotNull(delta)
        assertEquals("Nội dung từ trường response", delta?.content)
    }

    private fun createTestModelConfig(): io.legado.app.domain.model.AiModelConfig {
        val provider = io.legado.app.domain.model.AiProviderConfig(
            id = "test",
            name = "Test",
            protocol = "deepseek_web",
            baseUrl = "https://chat.deepseek.com",
            apiKey = "token"
        )
        return io.legado.app.domain.model.AiModelConfig(
            id = "deepseek-chat",
            provider = provider,
            displayName = "DeepSeek Chat",
            modelId = "deepseek-chat"
        )
    }

    @Test
    fun buildWebPromptSingleUser() {
        val req = io.legado.app.domain.model.AiGenerateRequest(
            model = createTestModelConfig(),
            messages = listOf(
                io.legado.app.domain.model.AiMessage(role = io.legado.app.domain.model.AiMessageRole.USER, content = "Xin chào")
            )
        )
        val prompt = handler.buildWebPrompt(req)
        assertEquals("Xin chào", prompt)
    }

    @Test
    fun buildWebPromptSystemAndUser() {
        val req = io.legado.app.domain.model.AiGenerateRequest(
            model = createTestModelConfig(),
            messages = listOf(
                io.legado.app.domain.model.AiMessage(role = io.legado.app.domain.model.AiMessageRole.SYSTEM, content = "Dịch truyện"),
                io.legado.app.domain.model.AiMessage(role = io.legado.app.domain.model.AiMessageRole.USER, content = "Đoạn 1")
            )
        )
        val prompt = handler.buildWebPrompt(req)
        assertEquals("Dịch truyện\n\nĐoạn 1", prompt)
    }

    @Test
    fun testSanitizeJsonResponseFenced() {
        val input = """
            Dưới đây là kết quả trích xuất:
            ```json
            {"entities":[{"name":"Tiêu Viêm","type":"PERSON"}],"relations":[],"timeline":[]}
            ```
            Hy vọng thông tin hữu ích!
        """.trimIndent()
        val sanitized = handler.sanitizeJsonResponse(input)
        assertEquals("""{"entities":[{"name":"Tiêu Viêm","type":"PERSON"}],"relations":[],"timeline":[]}""", sanitized)
    }

    @Test
    fun testSanitizeJsonResponseArray() {
        val input = """
            ```
            [{"name":"Vân Lam Tông","type":"ORGANIZATION"}]
            ```
        """.trimIndent()
        val sanitized = handler.sanitizeJsonResponse(input)
        assertEquals("""[{"name":"Vân Lam Tông","type":"ORGANIZATION"}]""", sanitized)
    }

    @Test
    fun testSanitizeJsonResponseCleanReplacement() {
        val input = """{"replacement":"Văn bản đã làm sạch quảng cáo"}"""
        val sanitized = handler.sanitizeJsonResponse(input)
        assertEquals("""{"replacement":"Văn bản đã làm sạch quảng cáo"}""", sanitized)
    }

    @Test
    fun testParseDeepSeekChunkWithJsonNullFields() {
        val chunk1 = """{"choices":[{"delta":{"content":null,"reasoning_content":"Đang suy nghĩ..."}}]}"""
        val delta1 = handler.parseDeepSeekChunk(chunk1)
        assertNotNull(delta1)
        assertNull(delta1?.content)
        assertEquals("Đang suy nghĩ...", delta1?.reasoning)

        val chunk2 = """{"choices":[{"delta":{"content":"Xin chào bạn","reasoning_content":null}}]}"""
        val delta2 = handler.parseDeepSeekChunk(chunk2)
        assertNotNull(delta2)
        assertEquals("Xin chào bạn", delta2?.content)
        assertNull(delta2?.reasoning)

        val chunk3 = """{"choices":[{"delta":{"content":null,"reasoning_content":null}}]}"""
        val delta3 = handler.parseDeepSeekChunk(chunk3)
        assertNull(delta3)
    }

    @Test
    fun testParseDeepSeekChunkWithVObject() {
        val chunkV1 = """{"v":{"response":{"content":"Chào bạn từ v object"}}}"""
        val deltaV1 = handler.parseDeepSeekChunk(chunkV1)
        assertNotNull(deltaV1)
        assertEquals("Chào bạn từ v object", deltaV1?.content)

        val chunkV2 = """{"v":{"response":{"reasoning_content":"Tư duy trong v"}}}"""
        val deltaV2 = handler.parseDeepSeekChunk(chunkV2)
        assertNotNull(deltaV2)
        assertEquals("Tư duy trong v", deltaV2?.reasoning)

        val chunkV3 = """{"v":"Nội dung chuỗi trực tiếp trong v"}"""
        val deltaV3 = handler.parseDeepSeekChunk(chunkV3)
        assertNotNull(deltaV3)
        assertEquals("Nội dung chuỗi trực tiếp trong v", deltaV3?.content)
    }

    @Test
    fun testParseDeepSeekFragmentArrayFirstToken() {
        val chunk = """{"p":"response/fragments","o":"APPEND","v":[{"type":"RESPONSE","content":"Ch"}]}"""
        val delta = handler.parseDeepSeekChunk(chunk)
        assertNotNull(delta)
        assertEquals("Ch", delta?.content)
        assertNull(delta?.reasoning)
    }

    @Test
    fun testParseDeepSeekFragmentArrayThinkToken() {
        val chunk = """{"p":"response/fragments","o":"APPEND","v":[{"type":"THINK","content":"Suy nghĩ mở đầu"}]}"""
        val delta = handler.parseDeepSeekChunk(chunk)
        assertNotNull(delta)
        assertNull(delta?.content)
        assertEquals("Suy nghĩ mở đầu", delta?.reasoning)
    }

    @Test
    fun testParseDeepSeekSubsequentPathContent() {
        val chunk = """{"p":"response/fragments/-1/content","o":"APPEND","v":"ào bạn!"}"""
        val delta = handler.parseDeepSeekChunk(chunk)
        assertNotNull(delta)
        assertEquals("ào bạn!", delta?.content)
        assertNull(delta?.reasoning)
    }

    @Test
    fun testParseDeepSeekStatusFinishedFilteredOut() {
        val chunk = """{"p":"response/status","v":"FINISHED"}"""
        val delta = handler.parseDeepSeekChunk(chunk)
        assertNull(delta)
    }

    @Test
    fun testParseDeepSeekSessionTitleFilteredOut() {
        val chunk = """{"p":"session/title","v":"Hỏi thăm sức khỏe"}"""
        val delta = handler.parseDeepSeekChunk(chunk)
        assertNull(delta)
    }

    @Test
    fun testParseDeepSeekAccumulatedUsageFilteredOut() {
        val chunk = """{"p":"response/accumulated_token_usage","v":250}"""
        val delta = handler.parseDeepSeekChunk(chunk)
        assertNull(delta)
    }
}

