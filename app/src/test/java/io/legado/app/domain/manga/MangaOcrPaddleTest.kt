package io.legado.app.domain.manga

import android.app.Application
import io.legado.app.data.repository.MangaOcrRepository
import io.legado.app.help.media.subtitle.SubtitleCue
import io.legado.app.help.media.subtitle.VideoHardsubOcrExtractor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class MangaOcrPaddleTest {

    @After
    fun tearDown() {
        runCatching { org.koin.core.context.GlobalContext.stopKoin() }
    }

    @Test
    fun testParsePaddleJsonBoundingBoxAndOrientation() {
        val repository = MangaOcrRepository(null)

        // Simulated PaddleOCR JSON output for a vertical manga speech bubble and horizontal narration box
        val simulatedJson = """
            [
              {
                "box": [100.0, 50.0, 140.0, 50.0, 140.0, 200.0, 100.0, 200.0],
                "text": "何をしているの？",
                "score": 0.98,
                "vertical": true
              },
              {
                "box": [300.0, 400.0, 500.0, 400.0, 500.0, 430.0, 300.0, 430.0],
                "text": "那个时候...",
                "score": 0.95,
                "vertical": false
              }
            ]
        """.trimIndent()

        val result = repository.parsePaddleJson(
            jsonString = simulatedJson,
            originalWidth = 1000,
            originalHeight = 1500,
            scaleX = 1.0f,
            scaleY = 1.0f,
            script = MangaOcrScript.JAPANESE,
        )

        assertEquals(2, result.blocks.size)

        // Block 1: Vertical speech bubble
        val block1 = result.blocks[0]
        assertEquals("何をしているの？", block1.text)
        assertEquals(MangaTextOrientation.VERTICAL, block1.orientation)
        assertEquals(0.98f, block1.confidence, 0.01f)
        assertEquals(100, block1.boundingBox.left)
        assertEquals(50, block1.boundingBox.top)
        assertEquals(140, block1.boundingBox.right)
        assertEquals(200, block1.boundingBox.bottom)
        assertEquals(4, block1.polygon.size)

        // Block 2: Horizontal narration
        val block2 = result.blocks[1]
        assertEquals("那个时候...", block2.text)
        assertEquals(MangaTextOrientation.HORIZONTAL, block2.orientation)
        assertEquals(0.95f, block2.confidence, 0.01f)
    }

    @Test
    fun testVideoHardsubPaddleJsonToText() {
        val simulatedJson = """
            [
              {"box": [10.0, 20.0, 80.0, 20.0, 80.0, 40.0, 10.0, 40.0], "text": "王妈在顾家当保姆后", "score": 0.96},
              {"box": [10.0, 50.0, 90.0, 50.0, 90.0, 70.0, 10.0, 70.0], "text": "全家只会搞笑了", "score": 0.94}
            ]
        """.trimIndent()

        val extractedText = VideoHardsubOcrExtractor.parsePaddleJsonToText(simulatedJson)
        val expected = "王妈在顾家当保姆后\n全家只会搞笑了"
        assertEquals(expected, extractedText)
    }

    @Test
    fun testSenseVoiceTimestampExtraction() {
        // Simulated SenseVoice native response:
        // results[0] = LongArray(start_0, end_0, start_1, end_1)
        // results[1] = Array<String>
        // results[2] = Array<String> (emotions)
        val timestamps = longArrayOf(500L, 2100L, 2500L, 4800L)
        val texts = arrayOf("你好", "欢迎来到这里")
        val emotions = arrayOf("NEUTRAL", "HAPPY")

        val results = arrayOf<Any?>(timestamps, texts, emotions)

        val timeArr = results.getOrNull(0) as? LongArray
        val textArr = results.getOrNull(1) as? Array<*>

        assertNotNull(timeArr)
        assertNotNull(textArr)

        val cues = mutableListOf<SubtitleCue>()
        var cueIdx = 1
        val count = textArr!!.size

        for (i in 0 until count) {
            val startMs = timeArr!!.getOrNull(i * 2) ?: (i * 2000L)
            val endMs = timeArr.getOrNull(i * 2 + 1) ?: (startMs + 2000L)
            val text = textArr.getOrNull(i)?.toString()?.trim().orEmpty()
            if (text.isNotBlank()) {
                cues.add(
                    SubtitleCue(
                        index = cueIdx++,
                        startTimeMs = startMs,
                        endTimeMs = endMs,
                        originalText = text,
                    )
                )
            }
        }

        assertEquals(2, cues.size)
        assertEquals(500L, cues[0].startTimeMs)
        assertEquals(2100L, cues[0].endTimeMs)
        assertEquals("你好", cues[0].originalText)

        assertEquals(2500L, cues[1].startTimeMs)
        assertEquals(4800L, cues[1].endTimeMs)
        assertEquals("欢迎来到这里", cues[1].originalText)
    }
}
