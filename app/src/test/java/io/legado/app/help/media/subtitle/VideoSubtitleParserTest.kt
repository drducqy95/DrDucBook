package io.legado.app.help.media.subtitle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSubtitleParserTest {

    @Test
    fun parseSrtFormatCuesCorrectly() {
        val srtContent = """
            1
            00:00:01,000 --> 00:00:04,500
            Hello <i>world</i>!
            
            2
            00:01:10,200 --> 00:01:15,800
            <font color="#ff0000">Second subtitle line</font>
        """.trimIndent()

        val cues = VideoSubtitleParser.parse(srtContent, SubtitleFormat.SRT)
        assertEquals(2, cues.size)

        val first = cues[0]
        assertEquals(1, first.index)
        assertEquals(1000L, first.startTimeMs)
        assertEquals(4500L, first.endTimeMs)
        assertEquals("Hello world!", first.originalText)

        val second = cues[1]
        assertEquals(2, second.index)
        assertEquals(70200L, second.startTimeMs)
        assertEquals(75800L, second.endTimeMs)
        assertEquals("Second subtitle line", second.originalText)
    }

    @Test
    fun parseWebVttFormatCuesCorrectly() {
        val vttContent = """
            WEBVTT
            
            00:05.100 --> 00:08.900
            Short mm:ss WebVTT line
            
            01:02:03.456 --> 01:02:07.890
            <v Speaker>Full timestamp line</v>
        """.trimIndent()

        val cues = VideoSubtitleParser.parse(vttContent, SubtitleFormat.WEBVTT)
        assertEquals(2, cues.size)

        assertEquals(5100L, cues[0].startTimeMs)
        assertEquals(8900L, cues[0].endTimeMs)
        assertEquals("Short mm:ss WebVTT line", cues[0].originalText)

        val expectedSecondStart = 1 * 3600000L + 2 * 60000L + 3456L
        val expectedSecondEnd = 1 * 3600000L + 2 * 60000L + 7890L
        assertEquals(expectedSecondStart, cues[1].startTimeMs)
        assertEquals(expectedSecondEnd, cues[1].endTimeMs)
        assertEquals("Full timestamp line", cues[1].originalText)
    }

    @Test
    fun testToWebVttStringWithOffsetAndBilingualMode() {
        val cues = listOf(
            SubtitleCue(
                index = 1,
                startTimeMs = 2000L,
                endTimeMs = 5000L,
                originalText = "Hello world",
                translatedText = "Xin chào thế giới",
            )
        )

        // 1. Vietnamese only
        val viOnly = VideoSubtitleParser.toWebVttString(
            cues = cues,
            mode = SubtitleDisplayMode.VIETNAMESE_ONLY,
            offsetMs = 0L,
        )
        assertTrue(viOnly.startsWith("WEBVTT"))
        assertTrue(viOnly.contains("00:00:02.000 --> 00:00:05.000"))
        assertTrue(viOnly.contains("Xin chào thế giới"))

        // 2. Bilingual mode
        val bilingual = VideoSubtitleParser.toWebVttString(
            cues = cues,
            mode = SubtitleDisplayMode.BILINGUAL,
            offsetMs = 0L,
        )
        assertTrue(bilingual.contains("Hello world\nXin chào thế giới"))

        // 3. Offset +1500ms
        val shifted = VideoSubtitleParser.toWebVttString(
            cues = cues,
            mode = SubtitleDisplayMode.ORIGINAL_ONLY,
            offsetMs = 1500L,
        )
        assertTrue(shifted.contains("00:00:03.500 --> 00:00:06.500"))
        assertTrue(shifted.contains("Hello world"))
    }

    @Test
    fun timestampConversionRoundtrip() {
        val originalMs = 3661234L // 1h 1m 1s 234ms
        val formatted = VideoSubtitleParser.formatTimestampVtt(originalMs)
        assertEquals("01:01:01.234", formatted)
        val parsed = VideoSubtitleParser.parseTimestamp(formatted)
        assertEquals(originalMs, parsed)
    }

    @Test
    fun parseWebVttWithMarkdownCodeFences() {
        val aiFencedContent = """
            ```vtt
            WEBVTT

            00:00:01.000 --> 00:00:04.000
            Transcription line 1

            00:00:05.000 --> 00:00:08.500
            Transcription line 2
            ```
        """.trimIndent()

        val cues = VideoSubtitleParser.parse(aiFencedContent, SubtitleFormat.AUTO)
        assertEquals(2, cues.size)
        assertEquals("Transcription line 1", cues[0].originalText)
        assertEquals(1000L, cues[0].startTimeMs)
        assertEquals(4000L, cues[0].endTimeMs)
    }
}