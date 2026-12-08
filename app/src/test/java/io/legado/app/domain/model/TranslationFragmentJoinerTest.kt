package io.legado.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationFragmentJoinerTest {

    @Test
    fun insertsMissingSpacesOnlyBetweenWordFragments() {
        assertEquals(
            "Xin chào, bạn khỏe không?",
            TranslationFragmentJoiner.join(listOf("Xin chào,", "bạn khỏe không?"), "vi"),
        )
        assertEquals(
            "Xin chào, bạn khỏe không?",
            TranslationFragmentJoiner.join(listOf("Xin chào, ", "bạn khỏe không?"), "vi"),
        )
    }

    @Test
    fun doesNotAddSpacesBeforePunctuationOrBetweenCjkFragments() {
        assertEquals(
            "Hello, world!",
            TranslationFragmentJoiner.join(listOf("Hello", ", world", "!"), "en"),
        )
        assertEquals(
            "你好。世界。",
            TranslationFragmentJoiner.join(listOf("你好。", "世界。"), "zh"),
        )
    }
}
