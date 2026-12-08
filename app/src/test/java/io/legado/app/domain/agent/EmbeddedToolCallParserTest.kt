package io.legado.app.domain.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmbeddedToolCallParserTest {

    @Test
    fun extractXmlTagToolCall() {
        val text = """
            Mình sẽ tìm sách "Luân hồi" cho bạn ngay. Trước tiên mình kiểm tra trên các nguồn truyện đã cài trong app.

            <tool_call>
            {"name": "search_online_books", "arguments": {"query": "Luân hồi"}}
            </tool_call>
        """.trimIndent()

        val results = EmbeddedToolCallParser.extract(text)
        assertEquals(1, results.size)
        val extracted = results[0]
        assertEquals("search_online_books", extracted.toolCall.name)
        assertTrue(extracted.toolCall.arguments.contains("Luân hồi"))
        assertTrue(extracted.rawBlock.startsWith("<tool_call>"))
        assertTrue(extracted.rawBlock.endsWith("</tool_call>"))
    }

    @Test
    fun extractMarkdownFenceToolCall() {
        val text = """
            Here is the tool call:
            ```tool_call
            {"name": "get_ai_runtime_status", "arguments": {}}
            ```
        """.trimIndent()

        val results = EmbeddedToolCallParser.extract(text)
        assertEquals(1, results.size)
        val extracted = results[0]
        assertEquals("get_ai_runtime_status", extracted.toolCall.name)
        assertEquals("{}", extracted.toolCall.arguments)
        assertTrue(extracted.rawBlock.contains("```tool_call"))
    }

    @Test
    fun extractMultipleToolCalls() {
        val text = """
            <tool_call>
            {"name": "search_online_books", "arguments": {"query": "Luân Hồi Lạc Viên"}}
            </tool_call>
            Some intermediate thoughts
            <tool_call>
            {"name": "get_ai_quota_status", "arguments": {}}
            </tool_call>
        """.trimIndent()

        val results = EmbeddedToolCallParser.extract(text)
        assertEquals(2, results.size)
        assertEquals("search_online_books", results[0].toolCall.name)
        assertEquals("get_ai_quota_status", results[1].toolCall.name)
    }

    @Test
    fun extractNoToolCallsInNormalText() {
        val text = "Chào bạn! Mình là trợ lý AI đọc sách. Rất vui được hỗ trợ bạn."
        val results = EmbeddedToolCallParser.extract(text)
        assertTrue(results.isEmpty())
    }

    @Test
    fun extractMalformedJsonIgnoredSafely() {
        val text = "<tool_call>This is not json</tool_call>"
        val results = EmbeddedToolCallParser.extract(text)
        assertTrue(results.isEmpty())
    }
}
