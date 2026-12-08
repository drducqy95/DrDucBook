package io.legado.app.help.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class TtsDictionaryParserTest {

    @Test
    fun testParseTxtDictionary() {
        val txtContent = """
            # Từ điển tên riêng truyện Hokage
            [Anime Hokage]
            Uchiha = U chi ha
            Jin = Zin
            Konoha => Cô nô ha
            Hokage -> Hô ca gê
            
            [Quốc tế]
            USA = U Ét A
            Zombie: Zôm bi
        """.trimIndent()

        val rules = TtsDictionaryParser.parse(ByteArrayInputStream(txtContent.toByteArray(Charsets.UTF_8)), "dict.txt")
        assertEquals(6, rules.size)

        val uchiha = rules.find { it.ruleName.contains("Uchiha") }
        assertTrue(uchiha != null)
        assertEquals("U chi ha", uchiha?.replacement)
        assertEquals("Anime Hokage", uchiha?.group)
        assertTrue(uchiha?.pattern?.contains("Uchiha") == true)

        val usa = rules.find { it.ruleName.contains("USA") }
        assertTrue(usa != null)
        assertEquals("U Ét A", usa?.replacement)
        assertEquals("Quốc tế", usa?.group)
    }

    @Test
    fun testParseMarkdownTableDictionary() {
        val mdContent = """
            # Danh mục từ điển truyện
            
            | Từ gốc | Phiên âm | Nhóm |
            | :--- | :--- | :--- |
            | Uchiha | U chi ha | Anime |
            | Jin | Zin | Anime |
            | Madison | Ma đi xơn | Phương Tây |
            | USA | U Ét A | Viết tắt |
        """.trimIndent()

        val rules = TtsDictionaryParser.parse(ByteArrayInputStream(mdContent.toByteArray(Charsets.UTF_8)), "novel.md")
        assertEquals(4, rules.size)

        val jin = rules.find { it.ruleName.contains("Jin") }
        assertEquals("Zin", jin?.replacement)
        assertEquals("Anime", jin?.group)

        val madison = rules.find { it.ruleName.contains("Madison") }
        assertEquals("Ma đi xơn", madison?.replacement)
        assertEquals("Phương Tây", madison?.group)
    }

    @Test
    fun testParseJsonKeyValueDictionary() {
        val jsonContent = """
            {
                "Uchiha": "U chi ha",
                "Jin": "Zin",
                "USA": "U Ét A"
            }
        """.trimIndent()

        val rules = TtsDictionaryParser.parse(ByteArrayInputStream(jsonContent.toByteArray(Charsets.UTF_8)), "terms.json")
        assertEquals(3, rules.size)
        assertTrue(rules.any { it.replacement == "U chi ha" })
        assertTrue(rules.any { it.replacement == "Zin" })
        assertTrue(rules.any { it.replacement == "U Ét A" })
    }

    @Test
    fun testTtsWordProcessorIntegration() {
        val txtContent = """
            [Hokage]
            Uchiha = U chi ha
            Jin = Zin
            USA = U Ét A
        """.trimIndent()

        val rules = TtsDictionaryParser.parse(ByteArrayInputStream(txtContent.toByteArray(Charsets.UTF_8)), "rules.txt")
        TtsWordProcessor.setRules(rules)

        val input = "Đội Cảnh Vệ Uchiha đội và Jin tại USA."
        val mapping = TtsWordProcessor.processWithMapping(input)

        assertEquals("Đội Cảnh Vệ U chi ha đội và Zin tại U Ét A.", mapping.speechText)
        assertTrue("Mapping phải giữ nguyên liên kết offset", mapping.originalOffsetFor(0) == 0)
    }
}
