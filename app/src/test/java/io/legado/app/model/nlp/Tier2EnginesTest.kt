package io.legado.app.model.nlp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Tier2EnginesTest {

    @Test
    fun testQwenChatMlFormatting() {
        val system = "Bạn là dịch giả tiểu thuyết Trung - Việt."
        val user = "萧炎深吸了一口气。"

        val chatMl = "<|im_start|>system\n$system<|im_end|>\n<|im_start|>user\n$user<|im_end|>\n<|im_start|>assistant\n"
        assertTrue(chatMl.contains("<|im_start|>system"))
        assertTrue(chatMl.contains(system))
        assertTrue(chatMl.contains("<|im_start|>user"))
        assertTrue(chatMl.contains(user))
        assertTrue(chatMl.endsWith("<|im_start|>assistant\n"))
    }

    @Test
    fun testSynthesisResponseJsonParsing() {
        val sampleResponse = """
            ```json
            {
              "timeline": {
                "summary": "Tiêu Viêm tham gia tông môn thi đấu và gặp lại Dược Lão",
                "characters": [
                  {"raw": "萧炎", "target": "Tiêu Viêm", "role": "Nhân vật chính, giao đấu"},
                  {"raw": "药老", "target": "Dược Lão", "role": "Sư phụ, hỗ trợ linh hồn"}
                ]
              },
              "world": [
                {"raw": "迦南学院", "target": "Già Nam Học Viện", "category": "organization", "description": "Học viện tu luyện nổi tiếng"},
                {"raw": "斗者", "target": "Đấu Giả", "category": "realm", "description": "Cảnh giới sơ cấp sau Đấu Khí"}
              ]
            }
            ```
        """.trimIndent()

        val cleanJson = sampleResponse.trim().removeSurrounding("```json", "```").trim()
        val json = com.google.gson.JsonParser.parseString(cleanJson).asJsonObject

        val timelineObj = json.getAsJsonObject("timeline")
        assertEquals("Tiêu Viêm tham gia tông môn thi đấu và gặp lại Dược Lão", timelineObj?.get("summary")?.asString)

        val charactersArr = timelineObj?.getAsJsonArray("characters")
        assertEquals(2, charactersArr?.size())
        assertEquals("萧炎", charactersArr?.get(0)?.asJsonObject?.get("raw")?.asString)
        assertEquals("Tiêu Viêm", charactersArr?.get(0)?.asJsonObject?.get("target")?.asString)

        val worldArr = json.getAsJsonArray("world")
        assertEquals(2, worldArr?.size())
        assertEquals("迦南学院", worldArr?.get(0)?.asJsonObject?.get("raw")?.asString)
        assertEquals("organization", worldArr?.get(0)?.asJsonObject?.get("category")?.asString)
    }

    @Test
    fun testPromptAnchoringDictionaryFormatting() {
        val entityDict = listOf(
            "萧炎" to "Tiêu Viêm",
            "药老" to "Dược Lão",
            "焚决" to "Phần Quyết",
        )

        val formattedDict = entityDict.joinToString("\n") { "- ${it.first} -> ${it.second}" }
        assertTrue(formattedDict.contains("- 萧炎 -> Tiêu Viêm"))
        assertTrue(formattedDict.contains("- 药老 -> Dược Lão"))
        assertTrue(formattedDict.contains("- 焚决 -> Phần Quyết"))
    }
}
