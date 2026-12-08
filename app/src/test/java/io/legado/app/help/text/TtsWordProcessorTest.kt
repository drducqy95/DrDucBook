package io.legado.app.help.text

import io.legado.app.data.entities.TtsWordReplace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TtsWordProcessorTest {

    @Before
    fun setUp() {
        TtsWordProcessor.setRules(emptyList())
        TtsWordProcessor.customTransliterationMap.clear()
    }

    @Test
    fun testDefaultVietnameseRulesCompileSuccessfully() {
        val defaultRules = TtsWordProcessor.defaultVietnameseRules()
        assertTrue(defaultRules.isNotEmpty())
        TtsWordProcessor.setRules(defaultRules)

        // Test URL stripping
        val withUrl = "Đọc truyện tại https://truyenhdt.com/chapter-1 rất hay!"
        val processedUrl = TtsWordProcessor.process(withUrl)
        assertFalse(processedUrl.contains("https://"))
        assertFalse(processedUrl.contains("truyenhdt.com"))

        // Test Abbreviation Dr. -> Bác sĩ
        val withDr = "Dr. Minh đã tới bệnh viện."
        val processedDr = TtsWordProcessor.process(withDr)
        assertTrue(processedDr.startsWith("Bác sĩ Minh"))

        // Test Measurement unit km -> ki-lô-mét
        val withKm = "Anh ấy chạy được 10km mỗi sáng."
        val processedKm = TtsWordProcessor.process(withKm)
        assertTrue(processedKm.contains("10 ki lô mét") || processedKm.contains("10 ki-lô-mét"))
    }

    @Test
    fun testWordReplacementOffsetTracking() {
        val rules = listOf(
            TtsWordReplace(
                id = 1,
                ruleName = "Dr to Bac si",
                pattern = "Dr.",
                replacement = "Bác sĩ",
                isRegex = false,
                isEnabled = true,
            )
        )
        TtsWordProcessor.setRules(rules)

        val rawText = "Gặp Dr. Minh tại cổng."
        val baseOffset = 100
        val mapping = TtsWordProcessor.processWithMapping(rawText, baseOffset = baseOffset)

        assertEquals("Gặp Bác sĩ Minh tại cổng.", mapping.speechText)

        // "Gặp " is 4 characters (raw offsets 100..103)
        assertEquals(100, mapping.originalOffsetFor(0)) // 'G'
        assertEquals(103, mapping.originalOffsetFor(3)) // ' '

        // "Bác sĩ" starts at speech index 4. Replaced characters should map back to raw offset of "Dr." (index 4 in rawText -> 104)
        for (i in 4..9) {
            assertEquals("Char at speech index $i should map to raw offset 104", 104, mapping.originalOffsetFor(i))
        }

        // " Minh tại cổng." starts at speech index 10.
        // In rawText, " Minh..." starts at index 7 -> raw offset 107
        assertEquals(107, mapping.originalOffsetFor(10)) // ' '
        assertEquals(108, mapping.originalOffsetFor(11)) // 'M'
    }

    @Test
    fun testWatermarkDeletionOffsetTracking() {
        val rules = listOf(
            TtsWordReplace(
                id = 1,
                ruleName = "Delete URL",
                pattern = """https?://\S+""",
                replacement = "",
                isRegex = true,
                isEnabled = true,
            )
        )
        TtsWordProcessor.setRules(rules)

        val rawText = "Chương 1 https://junk.com/novel bắt đầu."
        val baseOffset = 0
        val mapping = TtsWordProcessor.processWithMapping(rawText, baseOffset = baseOffset)

        assertEquals("Chương 1 bắt đầu.", mapping.speechText)

        // "Chương 1 " is 9 chars (indices 0..8)
        assertEquals(0, mapping.originalOffsetFor(0)) // 'C'
        assertEquals(7, mapping.originalOffsetFor(7)) // '1'

        // "bắt đầu." starts at speech index 9. In rawText, "bắt đầu." starts after the URL at raw index 33
        val bOffset = mapping.originalOffsetFor(9)
        assertEquals('b', rawText[bOffset])
        val aOffset = mapping.originalOffsetFor(10)
        assertEquals('ắ', rawText[aOffset])
    }

    @Test
    fun testTestRulePreview() {
        val sample = "Tôi đi 50km về quê."
        val result = TtsWordProcessor.testRule(
            sampleText = sample,
            patternStr = """(\d+)\s*km""",
            replacementStr = "$1 ki-lô-mét",
            isRegex = true,
        )
        assertEquals("Tôi đi 50 ki-lô-mét về quê.", result)
    }

    @Test
    fun testSubStage1A_ContextualPatternsAndDifficultWords() {
        val rules = TtsWordProcessor.defaultVietnameseRules()
        TtsWordProcessor.setRules(rules)

        val rawText = "Xe chạy với tốc độ 80 km/h tại TP.HCM—— chở theo 50kg hàng hóa."
        val processed = TtsWordProcessor.process(rawText)

        assertTrue("80 km/h phải được phiên âm vận tốc", processed.contains("80 ki-lô-mét trên giờ") || processed.contains("80 ki lô mét trên giờ"))
        assertTrue("TP.HCM phải được mở rộng", processed.contains("Thành phố Hồ Chí Minh"))
        assertTrue("50kg phải được phiên âm khối lượng", processed.contains("50 ki-lô-gam") || processed.contains("50 ki lô gam"))
        assertTrue("Em-dash —— phải đổi thành dấu phẩy nghỉ nhịp", processed.contains(","))
    }

    @Test
    fun testVietnameseCollisionFilter() {
        TtsWordProcessor.loadLexiconIfNeeded()
        // Test that common Vietnamese words are protected from foreign transliterations
        val rawText = "Đồng hương chen vào dòng người hát bài song ca mặc long bào."
        val processed = TtsWordProcessor.process(rawText)

        assertTrue("chen vào phải được giữ nguyên (không bị Vbook đổi thành trần vào)", processed.contains("chen vào"))
        assertFalse("Không được biến chen thành trần", processed.contains("trần vào"))
        assertTrue("song ca phải được giữ nguyên (không bị Vbook đổi thành xông ca)", processed.contains("song ca"))
        assertTrue("long bào phải được giữ nguyên (không bị Vbook đổi thành lon bào)", processed.contains("long bào"))
    }

    @Test
    fun testSubStage1B_LexicalTransliteration() {
        TtsWordProcessor.loadLexiconIfNeeded()
        val rules = TtsWordProcessor.defaultVietnameseRules()
        TtsWordProcessor.setRules(rules)

        val rawText = "Lynn vừa cắm FLAG thì Goblin BOSS xuất hiện tại Wenjin Trấn."
        val processed = TtsWordProcessor.process(rawText)

        assertTrue("Lynn phải phiên âm thành Lin", processed.contains("Lin") || processed.contains("lin"))
        assertTrue("FLAG phải phiên âm thành ph lác", processed.contains("ph lác") || processed.contains("PH LÁC"))
        assertTrue("Goblin phải phiên âm thành Góp lin", processed.contains("Góp lin") || processed.contains("góp lin"))
        assertTrue("BOSS phải phiên âm thành bót", processed.contains("bót") || processed.contains("BÓT"))
        assertTrue("Wenjin phải phiên âm thành Oen din", processed.contains("Oen din") || processed.contains("oen din"))
    }

    @Test
    fun testMultiFormatDictionaryImport() {
        // 1. CSV
        val csv = "potion,bình máu\nelixir,tiên dược"
        val csvCount = TtsWordProcessor.importDictionary(csv, TtsWordProcessor.DictFormat.CSV)
        assertEquals(2, csvCount)
        assertEquals("bình máu", TtsWordProcessor.customTransliterationMap["potion"])

        // 2. TXT
        val txt = "weapon = vũ khí\narmor => áo giáp"
        val txtCount = TtsWordProcessor.importDictionary(txt, TtsWordProcessor.DictFormat.TXT)
        assertEquals(2, txtCount)
        assertEquals("vũ khí", TtsWordProcessor.customTransliterationMap["weapon"])
        assertEquals("áo giáp", TtsWordProcessor.customTransliterationMap["armor"])

        // 3. Markdown Table
        val md = """
            | Từ gốc | Phiên âm | Ghi chú |
            |---|---|---|
            | magic | ma pháp | phép |
            | shield | khiên chắn | thủ |
        """.trimIndent()
        val mdCount = TtsWordProcessor.importDictionary(md, TtsWordProcessor.DictFormat.MARKDOWN)
        assertEquals(2, mdCount)
        assertEquals("ma pháp", TtsWordProcessor.customTransliterationMap["magic"])

        // 4. JSON Map
        val jsonMap = """{"bow": "cung tên", "dagger": "dao găm"}"""
        val jsonCount = TtsWordProcessor.importDictionary(jsonMap, TtsWordProcessor.DictFormat.JSON)
        assertEquals(2, jsonCount)
        assertEquals("cung tên", TtsWordProcessor.customTransliterationMap["bow"])
        assertEquals("dao găm", TtsWordProcessor.customTransliterationMap["dagger"])

        // 5. Test live transformation with custom imported words
        val text = "Hero dùng weapon chém potion vỡ nát, sau đó dùng bow bắn hạ quái."
        val out = TtsWordProcessor.process(text)
        assertTrue("weapon phải thay bằng vũ khí", out.contains("vũ khí"))
        assertTrue("potion phải thay bằng bình máu", out.contains("bình máu"))
        assertTrue("bow phải thay bằng cung tên", out.contains("cung tên"))
    }

    @Test
    fun testNoWordDropping_mat() {
        TtsWordProcessor.loadLexiconIfNeeded()
        val rules = TtsWordProcessor.defaultVietnameseRules()
        TtsWordProcessor.setRules(rules)

        val rawText = "Nhìn thấy tất cả mọi người vào chỗ, thôn trưởng hài lòng mắt nhìn tất cả mọi người"
        val processed = TtsWordProcessor.process(rawText)

        // Verify no Vietnamese words are dropped
        assertTrue("'mắt' phải còn trong output, got: $processed", processed.contains("mắt"))
        assertTrue("'hài lòng' phải còn trong output", processed.contains("hài lòng"))
        assertTrue("'thôn trưởng' phải còn trong output", processed.contains("thôn trưởng"))
        assertTrue("'vào chỗ' phải còn trong output", processed.contains("vào chỗ"))

        // Test with mapping too
        val mapping = TtsWordProcessor.processWithMapping(rawText)
        assertTrue("mapping speech cũng phải chứa 'mắt', got: ${mapping.speechText}", mapping.speechText.contains("mắt"))
    }

    @Test
    fun testNoWordDropping_commonVietnamese() {
        TtsWordProcessor.loadLexiconIfNeeded()
        val rules = TtsWordProcessor.defaultVietnameseRules()
        TtsWordProcessor.setRules(rules)

        // Test various common Vietnamese words that might get accidentally transliterated
        val testCases = mapOf(
            "mắt" to "Đôi mắt sáng long lanh",
            "hát" to "Cô ấy hát rất hay",
            "mat" to "tấm mat trải sàn",
            "con" to "Con mèo nằm ngủ",
            "can" to "Anh ấy can đảm lắm",
            "van" to "Hắn van xin tha mạng",
            "ban" to "Ban đêm trời lạnh",
            "tan" to "Tan học rồi về nhà",
            "man" to "Bức man che kín",
            "ran" to "Tiếng sấm ran vang",
        )

        for ((word, sentence) in testCases) {
            val processed = TtsWordProcessor.process(sentence)
            assertTrue(
                "'$word' phải còn trong output của '$sentence', got: $processed",
                processed.contains(word, ignoreCase = true)
            )
        }
    }

    @Test
    fun testTier1BenchmarkLatency() {
        TtsWordProcessor.loadLexiconIfNeeded()
        val rules = TtsWordProcessor.defaultVietnameseRules()
        TtsWordProcessor.setRules(rules)

        val paragraph = "Chiếc xe chạy với vận tốc 80 km/h hướng về TP.HCM. Lynn gặp Goblin tại Wenjin Trấn —— cắm FLAG đợi BOSS."

        // Warm up for JIT compilation
        for (i in 0 until 200) {
            TtsWordProcessor.process(paragraph)
        }

        // Benchmark 1,000 runs
        val start = System.nanoTime()
        val runs = 1000
        for (i in 0 until runs) {
            TtsWordProcessor.process(paragraph)
        }
        val elapsedMs = (System.nanoTime() - start) / 1_000_000.0
        val avgMs = elapsedMs / runs

        println("Tier 1 Average Processing Latency: ${avgMs}ms per paragraph ($runs iterations in ${elapsedMs}ms)")
        assertTrue("Độ trễ trung bình Tầng 1 phải dưới 1.0ms (đo được: ${avgMs}ms)", avgMs < 1.0)
    }

    @Test
    fun testMultiWordAndExactCaseRuleProcessing() {
        TtsWordProcessor.loadLexiconIfNeeded()
        val rules = listOf(
            TtsWordReplace(
                id = 1,
                ruleName = "Đọc từ viết tắt",
                pattern = "River Plate",
                replacement = "Ri Vơ Bờ Lết",
                isRegex = true,
                isEnabled = true,
            ),
            TtsWordReplace(
                id = 2,
                ruleName = "Tên riêng",
                pattern = "Shoichi",
                replacement = "Sô I Chi",
                isRegex = false,
                isEnabled = true,
            ),
            TtsWordReplace(
                id = 3,
                ruleName = "Từ viết tắt exact case",
                pattern = "AI",
                replacement = "Ây Ai",
                isRegex = false,
                isEnabled = true,
            ),
        )
        TtsWordProcessor.setRules(rules)

        // 1. Verify multi-word rule in process()
        val sentence1 = "Trận đấu giữa River Plate và Boca Juniors rất căng thẳng."
        val processed1 = TtsWordProcessor.process(sentence1)
        assertTrue("Phải thay River Plate thành 'Ri Vơ Bờ Lết', got: $processed1", processed1.contains("Ri Vơ Bờ Lết"))

        // 2. Verify single-word exact case rule in process()
        val sentence2 = "Nhân vật Shoichi xuất hiện cùng công nghệ AI hiện đại."
        val processed2 = TtsWordProcessor.process(sentence2)
        assertTrue("Phải thay Shoichi thành 'Sô I Chi', got: $processed2", processed2.contains("Sô I Chi"))
        assertTrue("Phải thay AI thành 'Ây Ai', got: $processed2", processed2.contains("Ây Ai"))

        // 3. Verify collision protection: lowercase 'ai' trong tiếng Việt không bị đổi
        val sentence3 = "Không ai biết trước điều gì."
        val processed3 = TtsWordProcessor.process(sentence3)
        assertTrue("Chữ 'ai' tiếng Việt không bị đổi thành 'Ây Ai', got: $processed3", processed3.contains("Không ai"))
    }

    @Test
    fun testDialogueEllipsisNormalizationToPause() {
        val testCases = mapOf(
            "“Tôi...” cô ấy ngập ngừng." to "“Tôi,” cô ấy ngập ngừng.",
            "“Tôi……” cô ấy ngập ngừng." to "“Tôi,” cô ấy ngập ngừng.",
            "“Tôi.....” cô ấy ngập ngừng." to "“Tôi,” cô ấy ngập ngừng.",
            "Anh... em không thể... làm như vậy." to "Anh, em không thể, làm như vậy.",
            "Chuyện này…… rốt cuộc là sao?" to "Chuyện này, rốt cuộc là sao?",
            "Thật sao...?" to "Thật sao?",
            "Không thể nào...!" to "Không thể nào!",
            "Nghĩ đến đây..... Orochimaru thở dài." to "Nghĩ đến đây, Orochimaru thở dài.",
            "Được... được rồi..." to "Được, được rồi,",
            "“Anh Shoichi... ngươi đừng hiểu lầm...”" to "“Anh Shoichi, ngươi đừng hiểu lầm,”"
        )

        for ((input, expected) in testCases) {
            val normalized = TtsWordProcessor.normalizeEllipsisToPause(input)
            assertEquals("Normalized ellipsis must match expected soft pause", expected, normalized)
            val processed = TtsWordProcessor.process(input)
            assertFalse("Output không được chứa dấu ba chấm '...': $processed", processed.contains("..."))
            assertFalse("Output không được chứa ký tự ba chấm '…': $processed", processed.contains("…"))
        }
    }
}
