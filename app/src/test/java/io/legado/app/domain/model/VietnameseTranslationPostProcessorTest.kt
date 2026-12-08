package io.legado.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class VietnameseTranslationPostProcessorTest {

    @Test
    fun capitalizesParagraphAndSentenceStartsWithoutChangingLayout() {
        val input = "  xin chào. “bạn khỏe chứ?”\r\n\tđây là đoạn hai!  vẫn tiếp tục."

        assertEquals(
            "  Xin chào. “Bạn khỏe chứ?”\r\n\tĐây là đoạn hai!  Vẫn tiếp tục.",
            VietnameseTranslationPostProcessor.capitalizeSentences(input),
        )
    }

    @Test
    fun doesNotTreatDecimalPointAsSentenceBoundary() {
        assertEquals(
            "Giá là 1.5 triệu. 1 cái bánh.",
            VietnameseTranslationPostProcessor.capitalizeSentences("giá là 1.5 triệu. 1 cái bánh."),
        )
    }

    @Test
    fun separatesDirectDialogueButKeepsQuotedTermsInline() {
        assertEquals(
            "Anh nói:\n“Đi thôi.”\nCô gật đầu.",
            VietnameseTranslationPostProcessor.formatDialogueAsLines(
                "Anh nói: “Đi thôi.” Cô gật đầu."
            ),
        )
        assertEquals(
            "Thuật ngữ “chakra” được nhắc đến trong câu.",
            VietnameseTranslationPostProcessor.formatDialogueAsLines(
                "Thuật ngữ “chakra” được nhắc đến trong câu."
            ),
        )
    }

    @Test
    fun dialogueFormattingIsIdempotentAndSupportsAsciiQuotes() {
        val input = "Cậu hỏi: \"Bạn là ai?\" Cô im lặng."
        val expected = "Cậu hỏi:\n\"Bạn là ai?\"\nCô im lặng."
        val once = VietnameseTranslationPostProcessor.formatDialogueAsLines(input)
        assertEquals(expected, once)
        assertEquals(expected, VietnameseTranslationPostProcessor.formatDialogueAsLines(once))
    }

    @Test
    fun separatesDashDialogueAfterSentenceOrSpeechMarker() {
        assertEquals(
            "Anh nói:\n— Đừng đi. Cô đáp:\n— Tôi sẽ ở lại.",
            VietnameseTranslationPostProcessor.formatDialogueAsLines(
                "Anh nói: — Đừng đi. Cô đáp: — Tôi sẽ ở lại."
            ),
        )
        assertEquals(
            "Hắn nhìn con đường — rồi quay đi.",
            VietnameseTranslationPostProcessor.formatDialogueAsLines(
                "Hắn nhìn con đường — rồi quay đi."
            ),
        )
    }

    @Test
    fun capitalizesAfterCjkPunctuationAndUnicodeParagraphBreaks() {
        assertEquals(
            "Câu một。 Câu hai！ Câu ba？\u2029Đoạn mới.",
            VietnameseTranslationPostProcessor.capitalizeSentences(
                "câu một。 câu hai！ câu ba？\u2029đoạn mới."
            ),
        )
    }

    @Test
    fun skipsMarkupBeforeCapitalizingVisibleText() {
        assertEquals(
            "<em>Xin chào.</em> <strong>Bạn khỏe?</strong>\n\t— Đoạn mới.",
            VietnameseTranslationPostProcessor.capitalizeSentences(
                "<em>xin chào.</em> <strong>bạn khỏe?</strong>\n\t— đoạn mới."
            ),
        )
    }

    @Test
    fun indentsNarrativeParagraphsTwoSpacesAndPreservesDialogueLines() {
        val input = """
            Trời vừa rạng sáng, Diệp Trường Sinh bước ra khỏi động phủ.
            — Ngươi muốn đi đâu?
            Một giọng nói vang lên từ phía sau.
            "Ta đi hái thuốc."
            — Cẩn thận một chút, sơn cốc dạo này không yên ổn.
            Gió núi thổi qua tà áo hắn, mang theo hơi lạnh buổi sớm.
        """.trimIndent()

        val expected = """
              Trời vừa rạng sáng, Diệp Trường Sinh bước ra khỏi động phủ.
            — Ngươi muốn đi đâu?
              Một giọng nói vang lên từ phía sau.
            "Ta đi hái thuốc."
            — Cẩn thận một chút, sơn cốc dạo này không yên ổn.
              Gió núi thổi qua tà áo hắn, mang theo hơi lạnh buổi sớm.
        """.trimIndent()

        assertEquals(
            expected,
            VietnameseTranslationPostProcessor.indentNarrativeParagraphs(input),
        )
    }

    @Test
    fun preservesBlankLinesAndNormalizesExistingNarrativeIndentation() {
        val input = "    Đoạn một có thụt 4 space.\n\n— Lời thoại không thụt.\n\nĐoạn hai không có thụt."
        val expected = "  Đoạn một có thụt 4 space.\n\n— Lời thoại không thụt.\n\n  Đoạn hai không có thụt."

        assertEquals(
            expected,
            VietnameseTranslationPostProcessor.indentNarrativeParagraphs(input),
        )
    }

    @Test
    fun removesRogueQuestionMarksEmbeddedInNames() {
        val input = "Gia tộc Noah? Pat hùng mạnh. Cậu có biết Angel? Pat không? Thật sao?"
        val expected = "Gia tộc Noah Pat hùng mạnh. Cậu có biết Angel Pat không? Thật sao?"
        assertEquals(expected, VietnameseTranslationPostProcessor.cleanRogueNameQuestionMarks(input))
    }

    @Test
    fun fixesContradictoryDialoguePronouns() {
        val input = "\"Em trai thân yêu của tôi, Angel. Nghe giọng điệu của anh, chẳng lẽ anh biết hôm nay tôi sẽ đến sao?\" Lyon cười nói."
        val expected = "\"Em trai thân yêu của anh, Angel. Nghe giọng điệu của em, chẳng lẽ em biết hôm nay anh sẽ đến sao?\" Lyon cười nói."
        assertEquals(expected, VietnameseTranslationPostProcessor.fixContradictoryDialoguePronouns(input))

        val input2 = "\"Anh trai thân yêu của tôi, Lyon...\""
        val expected2 = "\"Anh trai thân yêu của em, Lyon...\""
        assertEquals(expected2, VietnameseTranslationPostProcessor.fixContradictoryDialoguePronouns(input2))
    }

    @Test
    fun stripsRogueReplacementAndZeroWidthCharacters() {
        val input = "Noah\uFFFD Pat\u200B hùng\u200C mạnh\uFEFF."
        val expected = "Noah Pat hùng mạnh."
        assertEquals(expected, VietnameseTranslationPostProcessor.stripRogueCharacters(input))
    }

    @Test
    fun cleansRogueReplacementCharMojibakeInNames() {
        val input = "Gia tộc Noah\uFFFD Pat và Harry?Potter."
        val expected = "Gia tộc Noah Pat và Harry Potter."
        assertEquals(expected, VietnameseTranslationPostProcessor.cleanRogueNameQuestionMarks(input))
    }
}

