package io.legado.app.ui.audiobook.studio

import io.legado.app.domain.model.AudiobookChapterDisplayItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudiobookStudioPlaybackTest {

    @Test
    fun testSanitizeAuthor_normal() {
        assertEquals("Nam Cao", AudiobookStudioViewModel.sanitizeAuthor("Nam Cao"))
        assertEquals("Nguyễn Nhật Ánh", AudiobookStudioViewModel.sanitizeAuthor(" Nguyễn Nhật Ánh "))
    }

    @Test
    fun testSanitizeAuthor_isoDateTime() {
        assertEquals("Không rõ", AudiobookStudioViewModel.sanitizeAuthor("2026-11-03T15:23:55.083Z"))
        assertEquals("Không rõ", AudiobookStudioViewModel.sanitizeAuthor("2026-11-04T00:02:10Z"))
        assertEquals("Không rõ", AudiobookStudioViewModel.sanitizeAuthor("2024-01-01T12:00:00+07:00"))
    }

    @Test
    fun testSanitizeAuthor_blankOrNull() {
        assertEquals("Không rõ", AudiobookStudioViewModel.sanitizeAuthor(null))
        assertEquals("Không rõ", AudiobookStudioViewModel.sanitizeAuthor(""))
        assertEquals("Không rõ", AudiobookStudioViewModel.sanitizeAuthor("   "))
    }

    @Test
    fun testSequentialPlaybackNextResolution() {
        val chapters = listOf(
            AudiobookChapterDisplayItem(index = 0, title = "Chương 1", hasAudioFile = true),
            AudiobookChapterDisplayItem(index = 1, title = "Chương 2", hasAudioFile = false),
            AudiobookChapterDisplayItem(index = 2, title = "Chương 3", hasAudioFile = true),
            AudiobookChapterDisplayItem(index = 3, title = "Chương 4", hasAudioFile = false),
        )

        // After playing index 0, next should be index 2 (skipping 1 which has no audio)
        val currentIndex = 0
        val nextItem = chapters.firstOrNull { it.index > currentIndex && it.hasAudioFile }
        assertEquals(2, nextItem?.index)

        // After playing index 2, next should be null (index 3 has no audio)
        val nextAfter2 = chapters.firstOrNull { it.index > 2 && it.hasAudioFile }
        assertNull(nextAfter2)
    }

    @Test
    fun testSequentialPlaybackPrevResolution() {
        val chapters = listOf(
            AudiobookChapterDisplayItem(index = 0, title = "Chương 1", hasAudioFile = true),
            AudiobookChapterDisplayItem(index = 1, title = "Chương 2", hasAudioFile = false),
            AudiobookChapterDisplayItem(index = 2, title = "Chương 3", hasAudioFile = true),
        )

        val currentIndex = 2
        val prevItem = chapters.lastOrNull { it.index < currentIndex && it.hasAudioFile }
        assertEquals(0, prevItem?.index)
    }
}
