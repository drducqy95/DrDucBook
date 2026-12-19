package io.legado.app.help.media.subtitle

import io.legado.app.help.media.subtitle.VideoHardsubOcrExtractor.Companion.DetectedFrame
import io.legado.app.help.media.subtitle.VideoHardsubOcrExtractor.Companion.cleanCjkText
import io.legado.app.help.media.subtitle.VideoHardsubOcrExtractor.Companion.hasCjkCharacters
import io.legado.app.help.media.subtitle.VideoHardsubOcrExtractor.Companion.isGarbageOcrNoise
import io.legado.app.help.media.subtitle.VideoHardsubOcrExtractor.Companion.isSimilarSubtitle
import io.legado.app.help.media.subtitle.VideoHardsubOcrExtractor.Companion.isWatermarkOrNoise
import io.legado.app.help.media.subtitle.VideoHardsubOcrExtractor.Companion.mergeDetectionsIntoCues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoHardsubOcrExtractorTest {

    @Test
    fun detectsCjkCharactersProperly() {
        assertTrue(hasCjkCharacters("我连夜拿着药"))
        assertTrue(hasCjkCharacters("Chú Cao nói: 这药有什么问题"))
        assertFalse(hasCjkCharacters("English only subtitle"))
        assertFalse(hasCjkCharacters("1234567890"))
    }

    @Test
    fun cleansCjkSpacingCorrectly() {
        assertEquals("我连夜拿着药", cleanCjkText("我 连 夜 拿 着 药"))
        assertEquals("光吃止痛粉能顶什么用", cleanCjkText("光吃  止痛粉  能顶什么用"))
        assertEquals("Hello world", cleanCjkText("Hello world"))
    }

    @Test
    fun identifiesWatermarksAndNoise() {
        assertTrue(isWatermarkOrNoise("kuaishou_watermark"))
        assertTrue(isWatermarkOrNoise("https://hongguoduanju.com/video"))
        assertFalse(isWatermarkOrNoise("你说啥"))
        assertFalse(isWatermarkOrNoise("娘的药涨价了"))
    }

    @Test
    fun preservesValidSingleCjkExclamationsWhileRejectingNoise() {
        // Single character spoken dialog in CJK must NOT be treated as garbage
        assertFalse(isGarbageOcrNoise("对"))
        assertFalse(isGarbageOcrNoise("好！"))
        assertFalse(isGarbageOcrNoise("不？"))
        assertFalse(isGarbageOcrNoise("走"))
        assertFalse(isGarbageOcrNoise("谁？"))
        assertFalse(isGarbageOcrNoise("快！"))

        // Noise with random symbols or garbage formatting should still be rejected
        assertTrue(isGarbageOcrNoise("   "))
        assertTrue(isGarbageOcrNoise("~_a"))
        assertTrue(isGarbageOcrNoise("$$100"))
        assertTrue(isGarbageOcrNoise("foo/bar"))
    }

    @Test
    fun calculatesSubtitleSimilarityRobustly() {
        // Exact match
        assertTrue(isSimilarSubtitle("拖久了血脉不活", "拖久了血脉不活"))
        // Minor OCR typo / missing char
        assertTrue(isSimilarSubtitle("拖久了血脉不活", "拖久血脉不活"))
        // Different lines
        assertFalse(isSimilarSubtitle("我连夜拿着药", "跑去卫生所"))
    }

    @Test
    fun mergesConsecutiveDetectedFramesIntoAccurateCues() {
        val detections = listOf(
            DetectedFrame(timeMs = 700L, text = "我连夜拿着药"),
            DetectedFrame(timeMs = 1400L, text = "我连夜拿着药"),
            DetectedFrame(timeMs = 2100L, text = "跑去卫生所"),
            DetectedFrame(timeMs = 2800L, text = "高叔只看了一眼"),
            DetectedFrame(timeMs = 3500L, text = "高叔只看了一眼"),
            DetectedFrame(timeMs = 4200L, text = "脸就沉了"),
        )

        val cues = mergeDetectionsIntoCues(detections, stepMs = 700L)
        assertEquals(4, cues.size)

        // Cue 1: 我连夜拿着药 (700ms -> 2100ms)
        assertEquals(1, cues[0].index)
        assertEquals(700L, cues[0].startTimeMs)
        assertEquals(2100L, cues[0].endTimeMs)
        assertEquals("我连夜拿着药", cues[0].originalText)

        // Cue 2: 跑去卫生所 (2100ms -> 2800ms)
        assertEquals(2, cues[1].index)
        assertEquals(2100L, cues[1].startTimeMs)
        assertEquals(2800L, cues[1].endTimeMs)
        assertEquals("跑去卫生所", cues[1].originalText)

        // Cue 3: 高叔只看了一眼 (2800ms -> 4200ms)
        assertEquals(3, cues[2].index)
        assertEquals(2800L, cues[2].startTimeMs)
        assertEquals(4200L, cues[2].endTimeMs)
        assertEquals("高叔只看了一眼", cues[2].originalText)

        // Cue 4: 脸就沉了 (4200ms -> 5000ms due to 800ms minimum cue duration)
        assertEquals(4, cues[3].index)
        assertEquals(4200L, cues[3].startTimeMs)
        assertEquals(5000L, cues[3].endTimeMs)
        assertEquals("脸就沉了", cues[3].originalText)
    }
}
