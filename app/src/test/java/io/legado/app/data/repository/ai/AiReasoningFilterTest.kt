package io.legado.app.data.repository.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class AiReasoningFilterTest {

    @Test
    fun stripReasoningStatic() {
        val raw = "<think>Đoạn này là lời độc thoại của nhân vật, cần dịch xưng hô hắn.</think>Hắn khẽ mỉm cười."
        val (clean, reasoning) = AiReasoningFilter.stripReasoning(raw)
        assertEquals("Hắn khẽ mỉm cười.", clean)
        assertEquals("Đoạn này là lời độc thoại của nhân vật, cần dịch xưng hô hắn.", reasoning)
    }

    @Test
    fun filterStreamingChunksAcrossTagBoundaries() {
        val filter = AiReasoningFilter()

        val chunks = listOf(
            "Lời mở đầu: ",
            "<th",
            "ink>\nPhân tích ngữ cảnh kiếm hiệp...",
            "\nQuyết định dịch 'nàng'.",
            "</think>",
            "\nNàng quay đầu nhìn lại."
        )

        val cleanAccumulator = StringBuilder()
        val reasoningAccumulator = StringBuilder()

        for (c in chunks) {
            val res = filter.processChunk(c)
            cleanAccumulator.append(res.cleanText)
            reasoningAccumulator.append(res.reasoningDelta)
        }
        val flushed = filter.flush()
        cleanAccumulator.append(flushed.cleanText)
        reasoningAccumulator.append(flushed.reasoningDelta)

        assertEquals("Lời mở đầu: \nNàng quay đầu nhìn lại.", cleanAccumulator.toString())
        assertEquals("\nPhân tích ngữ cảnh kiếm hiệp...\nQuyết định dịch 'nàng'.", reasoningAccumulator.toString())
    }

    @Test
    fun cleanTextWithoutThinkingTags() {
        val filter = AiReasoningFilter()
        val text = "Trời xanh mây trắng, gió nhẹ thổi qua rặng liễu."
        val res = filter.processChunk(text)
        val flushed = filter.flush()
        assertEquals(text, res.cleanText + flushed.cleanText)
        assertEquals("", filter.getFullReasoning())
    }
}
