package io.legado.app.help.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TtsPacingSuggesterTest {

    @Test
    fun testSuggestInitialismPacing() {
        assertEquals("Ây _ Pi _ Ai", TtsPacingSuggester.suggestInitialismPacing("API"))
        assertEquals("U _ Ai", TtsPacingSuggester.suggestInitialismPacing("UI"))
        assertEquals("Pi _ Đi _ Ép", TtsPacingSuggester.suggestInitialismPacing("PDF"))
        assertEquals("U _ Ích", TtsPacingSuggester.suggestInitialismPacing("UX"))
        assertEquals("Xi _ Pi _ U", TtsPacingSuggester.suggestInitialismPacing("CPU"))
    }

    @Test
    fun testIsAcronymCandidate() {
        assertTrue(TtsPacingSuggester.isAcronymCandidate("API"))
        assertTrue(TtsPacingSuggester.isAcronymCandidate("UI"))
        assertTrue(TtsPacingSuggester.isAcronymCandidate("NASA"))
        assertTrue(TtsPacingSuggester.isAcronymCandidate("COVID"))

        assertFalse(TtsPacingSuggester.isAcronymCandidate("A")) // single char
        assertFalse(TtsPacingSuggester.isAcronymCandidate("Hello")) // mixed case
        assertFalse(TtsPacingSuggester.isAcronymCandidate("abc")) // lowercase
        assertFalse(TtsPacingSuggester.isAcronymCandidate("VERYLONGSENTENCETHATISNOTACRONYM"))
    }

    @Test
    fun testCreateWizardRule() {
        val ruleApi = TtsPacingSuggester.createWizardRule(
            category = TtsPacingSuggester.RuleWizardCategory.INITIALISM_EN,
            inputPattern = "API",
        )
        assertEquals("Ây _ Pi _ Ai", ruleApi.replacement)
        assertTrue(ruleApi.isRegex)
        assertEquals("Đánh vần EN", ruleApi.group)

        val ruleVi = TtsPacingSuggester.createWizardRule(
            category = TtsPacingSuggester.RuleWizardCategory.VIETNAMESE_ABBR,
            inputPattern = "TP.HCM",
            inputReplacement = "Thành phố Hồ Chí Minh",
        )
        assertEquals("Thành phố Hồ Chí Minh", ruleVi.replacement)
        assertEquals("Viết tắt VN", ruleVi.group)

        val ruleTrash = TtsPacingSuggester.createWizardRule(
            category = TtsPacingSuggester.RuleWizardCategory.TRASH_FILTER,
            inputPattern = "truyencv.com",
        )
        assertEquals("", ruleTrash.replacement)
        assertEquals("Lọc rác", ruleTrash.group)
    }

    @Test
    fun testRuleReplacementPreview() {
        val sample = "Lập trình ứng dụng gọi API và thiết kế UI người dùng."
        val ruleApi = TtsPacingSuggester.createWizardRule(
            category = TtsPacingSuggester.RuleWizardCategory.INITIALISM_EN,
            inputPattern = "API",
        )

        val processed = TtsWordProcessor.testRule(
            sampleText = sample,
            patternStr = ruleApi.pattern,
            replacementStr = ruleApi.replacement,
            isRegex = ruleApi.isRegex,
        )

        assertEquals("Lập trình ứng dụng gọi Ây _ Pi _ Ai và thiết kế UI người dùng.", processed)
    }
}
