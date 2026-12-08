package io.legado.app.help.media.subtitle

import io.legado.app.domain.model.TranslationConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSubtitleTranslatorTest {

    @Test
    fun detectCjkCharactersAccurately() {
        assertTrue(VideoSubtitleTranslator.hasCjkCharacters("你好世界"))
        assertTrue(VideoSubtitleTranslator.hasCjkCharacters("Câu thoại này có chữ 汉字 xen kẽ"))
        assertFalse(VideoSubtitleTranslator.hasCjkCharacters("Hello world, this is pure english!"))
        assertFalse(VideoSubtitleTranslator.hasCjkCharacters("Xin chào các bạn, đây là tiếng Việt chuẩn."))
    }

    @Test
    fun subtitleHashIsDeterministicAndDistinguishesContent() {
        val cuesA = listOf(
            SubtitleCue(1, 0L, 3000L, "Hello world"),
            SubtitleCue(2, 3000L, 6000L, "How are you?"),
        )
        val cuesB = listOf(
            SubtitleCue(1, 0L, 3000L, "Hello world"),
            SubtitleCue(2, 3000L, 6000L, "How are you?"),
        )
        val cuesC = listOf(
            SubtitleCue(1, 0L, 3000L, "Hello world"),
            SubtitleCue(2, 3000L, 6000L, "Different text"),
        )

        val hashA = VideoSubtitleTranslator.computeSubtitleHash(cuesA, "vi")
        val hashB = VideoSubtitleTranslator.computeSubtitleHash(cuesB, "vi")
        val hashC = VideoSubtitleTranslator.computeSubtitleHash(cuesC, "vi")
        val hashAEn = VideoSubtitleTranslator.computeSubtitleHash(cuesA, "en")

        assertEquals(hashA, hashB)
        assertNotEquals(hashA, hashC)
        assertNotEquals(hashA, hashAEn)
        assertEquals(64, hashA.length) // SHA-256 hex string length
    }

    @Test
    fun subtitleHashDistinguishesModelAndPrompt() {
        val cues = listOf(
            SubtitleCue(1, 0L, 3000L, "Hello world"),
        )
        val baseHash = VideoSubtitleTranslator.computeSubtitleHash(cues, "vi", "app_ai")
        val modelHash = VideoSubtitleTranslator.computeSubtitleHash(cues, "vi", "app_ai", aiModelId = "claude-3-5-sonnet")
        val promptHash = VideoSubtitleTranslator.computeSubtitleHash(cues, "vi", "app_ai", customPrompt = "Dịch phim hài")

        assertNotEquals(baseHash, modelHash)
        assertNotEquals(baseHash, promptHash)
        assertNotEquals(modelHash, promptHash)
    }

    @Test
    fun subtitlePromptPreservesNumberedFormattingRequirement() {
        val prompt = TranslationConstants.DEFAULT_SUBTITLE_PROMPT
        assertTrue(prompt.contains("1."))
        assertTrue(prompt.contains("phụ đề"))
        assertTrue(prompt.contains("đánh số"))
    }

    @Test
    fun mangaPromptsAndPresetsAreConfiguredCorrectly() {
        val defaultManga = TranslationConstants.DEFAULT_MANGA_PROMPT
        assertTrue(defaultManga.contains("truyện tranh"))
        assertTrue(defaultManga.contains("bóng thoại"))

        val gameSystemPrompt = TranslationConstants.MANGA_PROMPT_GAME_SYSTEM
        assertTrue(gameSystemPrompt.contains("bảng trạng thái") || gameSystemPrompt.contains("Game"))
        assertTrue(gameSystemPrompt.contains("Rank") || gameSystemPrompt.contains("Cấp bậc"))

        val actionPrompt = TranslationConstants.MANGA_PROMPT_ACTION
        assertTrue(actionPrompt.contains("chiêu thức") || actionPrompt.contains("khí thế"))

        val comedyPrompt = TranslationConstants.MANGA_PROMPT_COMEDY
        assertTrue(comedyPrompt.contains("hài hước") || comedyPrompt.contains("dí dỏm"))
    }
}
