package io.legado.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentChunkerTest {

    @Test
    fun singleParagraphRejectsProviderOutputThatAddsParagraphs() {
        val chunk = ContentChunker.chunk("Một đoạn duy nhất.").single()

        assertNull(ContentChunker.restoreLayout(chunk, "Đoạn một.\n\nĐoạn hai ngoài ý muốn."))
    }

    @Test
    fun streamingAssemblyKeepsChunkOrderWithoutPersistingPreview() {
        val chunks = ContentChunker.chunk("Một.\n\nHai.", maxCharsPerChunk = 4)

        val preview = PartialTranslationAssembler.assembleStreaming(
            originalChunks = chunks,
            translatedMap = emptyMap(),
            partialMap = mapOf(chunks.first().index to "One."),
        )

        assertEquals("One.\n\nHai.", preview)
    }

    @Test
    fun restoresExactSourceWhitespaceAroundTranslatedParagraphs() {
        val source = "  Đoạn một  \r\n \r\n\tĐoạn hai\n\n\nĐoạn ba  "
        val chunk = ContentChunker.chunk(source, maxCharsPerChunk = 1_000).single()

        val restored = ContentChunker.restoreLayout(
            chunk,
            "Paragraph one\n\nParagraph two\n\nParagraph three",
        )

        assertEquals(
            "  Paragraph one  \r\n \r\n\tParagraph two\n\n\nParagraph three  ",
            restored,
        )
    }

    @Test
    fun chunkMergeDoesNotInventBlankLinesAtChunkBoundaries() {
        val source = "\n\n第一句。第二句。\n \n第三句。\n\n"
        val chunks = ContentChunker.chunk(source, maxCharsPerChunk = 4)
        assertTrue(chunks.size > 1)

        val translatedChunks = chunks.map { chunk ->
            chunk.copy(
                content = requireNotNull(
                    ContentChunker.restoreLayout(chunk, chunk.content.uppercase())
                )
            )
        }

        assertEquals(source.uppercase(), ContentChunker.merge(translatedChunks))
    }

    @Test
    fun treatsEverySourceLineAsStructuralAndRestoresExactSeparators() {
        val source = "  Line one  \r\n\tLine two\n\n  Line three  "
        val chunk = ContentChunker.chunk(source, 1_000).single()

        val restored = ContentChunker.restoreLayout(
            chunk,
            "Translated one\nTranslated two\nTranslated three",
        )

        assertEquals(
            "  Translated one  \r\n\tTranslated two\n\n  Translated three  ",
            restored,
        )
    }

    @Test
    fun streamingPreviewKeepsUntranslatedParagraphsAndExactSeparators() {
        val source = "  Source one.  \r\n \r\n\tSource two.\n\n\nSource three.  "
        val chunk = ContentChunker.chunk(source, 1_000).single()

        val preview = ContentChunker.previewWithLayout(chunk, "One.\n\nTwo in progress")

        assertEquals(
            "  One.  \r\n \r\n\tTwo in progress\n\n\nSource three.  ",
            preview,
        )
    }

    @Test
    fun rejectsProviderOutputThatLostAParagraph() {
        val chunk = ContentChunker.chunk("Đoạn một\n\nĐoạn hai", 1_000).single()

        assertNull(ContentChunker.restoreLayout(chunk, "Chỉ còn một đoạn"))
    }

    @Test
    fun translatedOversizedChunksGetWordSeparatorAtSentenceBoundary() {
        val chunks = ContentChunker.chunk("第一句。第二句。", maxCharsPerChunk = 4)
        val translated = chunks.associate { chunk ->
            chunk.index to requireNotNull(
                ContentChunker.restoreLayout(
                    chunk,
                    if (chunk.index == 0) "Câu đầu tiên." else "Câu thứ hai.",
                )
            )
        }

        assertEquals(
            "Câu đầu tiên. Câu thứ hai.",
            ContentChunker.mergeTranslated(chunks, translated, targetLanguage = "vi"),
        )
    }

    @Test
    fun oversizedLatinParagraphSplitsAtExistingWordBoundary() {
        val chunks = ContentChunker.chunk("four words", maxCharsPerChunk = 6)

        assertEquals(listOf("four", "words"), chunks.map(TextChunk::content))
        assertEquals("four words", chunks.joinToString("") { ContentChunker.sourceWithLayout(it) })
    }

    @Test
    fun translatedOversizedChunksKeepSourceSpacesAndDoNotAddSpaceForChineseTarget() {
        val sourceWithSpace = ContentChunker.chunk("Một câu. Câu hai.", maxCharsPerChunk = 9)
        val translatedWithSpace = sourceWithSpace.associate { chunk ->
            chunk.index to requireNotNull(
                ContentChunker.restoreLayout(chunk, if (chunk.index == 0) "Câu một." else "Câu hai.")
            )
        }
        assertEquals(
            "Câu một. Câu hai.",
            ContentChunker.mergeTranslated(sourceWithSpace, translatedWithSpace, targetLanguage = "vi"),
        )

        val sourceWithoutSpace = ContentChunker.chunk("第一句。第二句。", maxCharsPerChunk = 4)
        val translatedWithoutSpace = sourceWithoutSpace.associate { chunk ->
            chunk.index to requireNotNull(
                ContentChunker.restoreLayout(chunk, if (chunk.index == 0) "第一句。" else "第二句。")
            )
        }
        assertEquals(
            "第一句。第二句。",
            ContentChunker.mergeTranslated(sourceWithoutSpace, translatedWithoutSpace, targetLanguage = "zh"),
        )
    }
}
