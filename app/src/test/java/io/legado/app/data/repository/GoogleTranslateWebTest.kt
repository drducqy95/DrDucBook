package io.legado.app.data.repository

import io.legado.app.domain.model.MlKitGrammarPostProcessor
import io.legado.app.domain.model.MlKitPronounNeutralizer
import io.legado.app.domain.model.QuickTranslationPronounMode
import io.legado.app.domain.model.VietnameseTranslationPostProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleTranslateWebTest {

    @Test
    fun neutralPronounAncientPipeline() {
        // Raw Google translate output for: 他看着她，心想你不可能知道。
        // Raw Google: "Anh ấy nhìn cô ấy, thầm nghĩ bạn không thể biết."
        val rawGoogle = "Anh ấy nhìn cô ấy, thầm nghĩ bạn không thể biết."
        val originalCjk = "他看着她，心想你不可能知道。"

        // 1. Grammar post processor
        val healed = MlKitGrammarPostProcessor.process(
            text = rawGoogle,
            sourceCjk = originalCjk,
            pronounMode = QuickTranslationPronounMode.ANCIENT
        )

        // 2. Capitalization
        val capitalized = VietnameseTranslationPostProcessor.capitalizeSentences(healed)

        // 3. Pronoun neutralization to QT style
        val neutralized = MlKitPronounNeutralizer.neutralize(
            text = capitalized,
            mode = QuickTranslationPronounMode.ANCIENT
        )

        // Verify "Anh ấy" -> "Hắn", "cô ấy" -> "nàng", "bạn" narrative leak neutralized
        assertTrue(neutralized.contains("Hắn"))
        assertTrue(neutralized.contains("nàng"))
        assertEquals("Hắn nhìn nàng, thầm nghĩ hắn không thể biết.", neutralized)
    }

    @Test
    fun neutralPronounPluralPipeline() {
        val raw = "Các anh ấy đã đến đây từ sớm."
        val neutralized = MlKitPronounNeutralizer.neutralize(raw, QuickTranslationPronounMode.ANCIENT)
        assertTrue(neutralized.startsWith("Bọn họ"))
    }
}
