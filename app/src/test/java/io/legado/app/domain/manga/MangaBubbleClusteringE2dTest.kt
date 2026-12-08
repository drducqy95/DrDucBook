package io.legado.app.domain.manga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MangaBubbleClusteringE2dTest {

    @Test
    fun horizontalLinesWithLargeGapGroupTogetherUnderE2dStandard() {
        // High resolution manga page: line height = 50px, gap = 45px (which exceeds legacy 26px limit)
        // Under e2d standard: verticalGap <= refHeight * 1.8f = 90px -> Should group together!
        val line1 = MangaTextBlock(
            id = "line-1",
            text = "Xin chào các bạn",
            polygon = emptyList(),
            boundingBox = MangaRect(left = 100, top = 200, right = 400, bottom = 250), // height = 50
            confidence = 0.95f,
            orientation = MangaTextOrientation.HORIZONTAL,
            readingOrder = 0,
            script = MangaOcrScript.CHINESE,
        )
        val line2 = MangaTextBlock(
            id = "line-2",
            text = "mình là độc giả",
            polygon = emptyList(),
            boundingBox = MangaRect(left = 105, top = 295, right = 390, bottom = 345), // top 295 - bottom 250 = 45px gap
            confidence = 0.92f,
            orientation = MangaTextOrientation.HORIZONTAL,
            readingOrder = 1,
            script = MangaOcrScript.CHINESE,
        )

        val bubbles = MangaReadingOrder.groupIntoBubbles(listOf(line1, line2))

        assertEquals("Should group 2 lines into 1 bubble", 1, bubbles.size)
        val bubble = bubbles.first()
        assertEquals("Xin chào các bạn mình là độc giả", bubble.sourceText)
        assertEquals(listOf("line-1", "line-2"), bubble.blockIds)
    }

    @Test
    fun verticalMangaColumnsGroupAndReadRightToLeft() {
        // Japanese manga speech bubble: 2 vertical columns (tate-gaki), right column read before left column
        val rightCol = MangaTextBlock(
            id = "col-right",
            text = "これはテストです",
            polygon = emptyList(),
            boundingBox = MangaRect(left = 300, top = 100, right = 340, bottom = 400), // width = 40, height = 300
            confidence = 0.96f,
            orientation = MangaTextOrientation.VERTICAL,
            readingOrder = 0,
            script = MangaOcrScript.JAPANESE,
        )
        val leftCol = MangaTextBlock(
            id = "col-left",
            text = "第二行のテキスト",
            polygon = emptyList(),
            boundingBox = MangaRect(left = 240, top = 110, right = 280, bottom = 410), // width = 40, gap = 20px
            confidence = 0.94f,
            orientation = MangaTextOrientation.VERTICAL,
            readingOrder = 1,
            script = MangaOcrScript.JAPANESE,
        )

        val bubbles = MangaReadingOrder.groupIntoBubbles(listOf(rightCol, leftCol))

        assertEquals("Should group vertical columns into 1 bubble", 1, bubbles.size)
        val bubble = bubbles.first()
        // Right column should appear first in sourceText
        assertEquals("これはテストです 第二行のテキスト", bubble.sourceText)
    }

    @Test
    fun distantBlocksInDifferentPanelsDoNotGroup() {
        val panel1Block = MangaTextBlock(
            id = "panel-1",
            text = "Khối thoại trên",
            polygon = emptyList(),
            boundingBox = MangaRect(left = 100, top = 100, right = 300, bottom = 140),
            confidence = 0.95f,
            orientation = MangaTextOrientation.HORIZONTAL,
            readingOrder = 0,
            script = MangaOcrScript.CHINESE,
        )
        val panel2Block = MangaTextBlock(
            id = "panel-2",
            text = "Khối thoại panel dưới",
            polygon = emptyList(),
            boundingBox = MangaRect(left = 100, top = 500, right = 300, bottom = 540), // 360px gap!
            confidence = 0.95f,
            orientation = MangaTextOrientation.HORIZONTAL,
            readingOrder = 1,
            script = MangaOcrScript.CHINESE,
        )

        val bubbles = MangaReadingOrder.groupIntoBubbles(listOf(panel1Block, panel2Block))

        assertEquals("Distant blocks should remain separate bubbles", 2, bubbles.size)
        assertEquals("Khối thoại trên", bubbles[0].sourceText)
        assertEquals("Khối thoại panel dưới", bubbles[1].sourceText)
    }
}
