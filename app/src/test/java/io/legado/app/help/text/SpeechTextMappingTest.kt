package io.legado.app.help.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechTextMappingTest {

    @Test
    fun testEmptyAndWhitespaceOnly() {
        val emptyMapping = SpeechTextMapping.build("", 0)
        assertTrue(emptyMapping.isEmpty)
        assertEquals(0, emptyMapping.length)
        assertEquals(0, emptyMapping.originalOffsetFor(0))
        assertEquals(0, emptyMapping.originalOffsetFor(10))
        assertEquals(0, emptyMapping.speechOffsetFor(0))

        val whitespaceMapping = SpeechTextMapping.build("   \n\t  \r  ", 50)
        assertTrue(whitespaceMapping.isEmpty)
        assertEquals(0, whitespaceMapping.length)
        assertEquals(50, whitespaceMapping.originalOffsetFor(0))
    }

    @Test
    fun testNormalTextOneToOne() {
        val raw = "Trần Trường An"
        val mapping = SpeechTextMapping.build(raw, baseOffset = 100)

        assertEquals("Trần Trường An", mapping.speechText)
        assertEquals(raw.length, mapping.length)

        // Character 'T' at index 0
        assertEquals(100, mapping.originalOffsetFor(0))
        assertEquals(0, mapping.speechOffsetFor(100))

        // Space at index 4
        assertEquals(104, mapping.originalOffsetFor(4))
        assertEquals(4, mapping.speechOffsetFor(104))

        // Last character 'n' at index 13
        assertEquals(113, mapping.originalOffsetFor(13))
        assertEquals(13, mapping.speechOffsetFor(113))

        // End of string boundary
        assertEquals(114, mapping.originalOffsetFor(14))
        assertEquals(14, mapping.speechOffsetFor(114))
    }

    @Test
    fun testWhitespaceCollapsingAndNewlineHandling() {
        // Multiple consecutive spaces, newlines, and tabs
        val raw = "Thi Tiên,   \n\n\t   Thi Thánh!"
        val mapping = SpeechTextMapping.build(raw, baseOffset = 0)

        // Compacted speech text should turn consecutive whitespace into a single space
        assertEquals("Thi Tiên, Thi Thánh!", mapping.speechText)

        // "Thi Tiên," is 9 chars (indices 0..8)
        assertEquals(0, mapping.originalOffsetFor(0))
        assertEquals(8, mapping.originalOffsetFor(8))

        // Space at index 9 in speech text should map to the whitespace boundary in raw text
        val spaceRawOffset = mapping.originalOffsetFor(9)
        assertTrue("Space raw offset should be between 9 and 22, was $spaceRawOffset", spaceRawOffset in 9..22)

        // "Thi Thánh!" starts at index 10 in speech text
        val tCharSpeechIndex = 10
        val tCharRawOffset = mapping.originalOffsetFor(tCharSpeechIndex)
        assertEquals('T', raw[tCharRawOffset])
    }

    @Test
    fun testZeroWidthAndNonBreakingSpaceStripping() {
        // Zero-width space \u200B and NBSP \u00A0
        val raw = "Chương\u00A01:\u200B \uFEFFKhởi đầu"
        val mapping = SpeechTextMapping.build(raw, baseOffset = 500)

        assertEquals("Chương 1: Khởi đầu", mapping.speechText)

        // Verify all characters in speechText map to valid corresponding chars in raw
        for (i in mapping.speechText.indices) {
            val rawOffset = mapping.originalOffsetFor(i) - 500
            val speechChar = mapping.speechText[i]
            val rawChar = raw[rawOffset]
            if (speechChar == ' ') {
                assertTrue(rawChar.isWhitespace() || rawChar == '\u00A0')
            } else {
                assertEquals(speechChar, rawChar)
            }
        }
    }

    @Test
    fun testClampingAndSafety() {
        val raw = "Đoạn văn thử nghiệm"
        val mapping = SpeechTextMapping.build(raw, baseOffset = 200)

        // Underflow clamped to first
        assertEquals(200, mapping.originalOffsetFor(-10))
        assertEquals(0, mapping.speechOffsetFor(150))

        // Overflow clamped to last
        assertEquals(200 + raw.length, mapping.originalOffsetFor(9999))
        assertEquals(mapping.speechText.length, mapping.speechOffsetFor(9999))
    }

    @Test
    fun testMixedCjkAndPunctuation() {
        val raw = "  「Thiên Đạo」: “Thiên địa bất nhân, 以萬物為芻狗！” \n\n "
        val mapping = SpeechTextMapping.build(raw, baseOffset = 0)

        assertEquals("「Thiên Đạo」: “Thiên địa bất nhân, 以萬物為芻狗！”", mapping.speechText)

        // Verify CJK character mapping
        val yiIndex = mapping.speechText.indexOf("以")
        assertTrue(yiIndex >= 0)
        val yiRawOffset = mapping.originalOffsetFor(yiIndex)
        assertEquals('以', raw[yiRawOffset])

        // Verify trailing punctuation
        val quoteIndex = mapping.speechText.indexOf("”")
        assertTrue(quoteIndex >= 0)
        val quoteRawOffset = mapping.originalOffsetFor(quoteIndex)
        assertEquals('”', raw[quoteRawOffset])
    }

    @Test
    fun testConsecutiveParagraphOffsetsCalculation() {
        // Simulate 50 paragraphs with varying lengths, whitespace, and Unicode artifacts
        val paragraphs = (1..50).map { i ->
            "   Đoạn thứ $i: Nội dung kiểm tra không bị trôi lệch tích lũy. \n\t "
        }

        // Expected absolute positions if accumulated manually
        var runningOffset = 0
        val offsets = paragraphs.map { p ->
            val pos = runningOffset
            runningOffset += p.length + 1
            pos
        }

        // Verify every paragraph mapping anchors strictly at offsets[i]
        for (i in paragraphs.indices) {
            val pText = paragraphs[i]
            val pBase = offsets[i]
            val mapping = SpeechTextMapping.build(pText, baseOffset = pBase)

            // Starting speech character must resolve to a valid index >= pBase
            val startRaw = mapping.originalOffsetFor(0)
            assertTrue("Paragraph $i startRaw ($startRaw) must be >= pBase ($pBase)", startRaw >= pBase)
            assertTrue("Paragraph $i startRaw ($startRaw) must be < pBase + pText.length (${pBase + pText.length})", startRaw < pBase + pText.length)

            // End boundary must equal pBase + pText.length
            val endRaw = mapping.originalOffsetFor(mapping.length)
            assertEquals(pBase + pText.length, endRaw)
        }
    }
}

