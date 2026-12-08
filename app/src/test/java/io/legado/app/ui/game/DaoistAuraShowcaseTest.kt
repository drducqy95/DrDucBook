package io.legado.app.ui.game

import androidx.compose.ui.graphics.Color
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.ui.game.asset.DaoistAuraEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DaoistAuraShowcaseTest {

    @Test
    fun testBaguaTrigramsAndRunes_haveEightSymbols() {
        assertEquals("Bát Quái phải có đúng 8 quẻ", 8, DaoistAuraEngine.BAGUA_TRIGRAMS.size)
        assertTrue("Quẻ Càn phải hiện diện", DaoistAuraEngine.BAGUA_TRIGRAMS.contains("☰"))
        assertTrue("Quẻ Khôn phải hiện diện", DaoistAuraEngine.BAGUA_TRIGRAMS.contains("☷"))
        assertTrue("Quẻ Ly phải hiện diện", DaoistAuraEngine.BAGUA_TRIGRAMS.contains("☲"))
        assertTrue("Quẻ Khảm phải hiện diện", DaoistAuraEngine.BAGUA_TRIGRAMS.contains("☵"))

        assertEquals("Vòng phù văn cổ phải có đúng 8 ký tự", 8, DaoistAuraEngine.ANCIENT_RUNES.size)
        assertTrue("Biểu tượng Thái Cực phải hiện diện", DaoistAuraEngine.ANCIENT_RUNES.contains("☯"))
    }

    @Test
    fun testAuraPalette_mortalAndLowerRealms_useCyanAndGreen() {
        val mortalPalette = DaoistAuraEngine.getAuraPalette(PowerTier.TIER_0_MORTAL, isHeresyMode = false)
        assertEquals(Color(0xFF38BDF8), mortalPalette.primary)

        val novicePalette = DaoistAuraEngine.getAuraPalette(PowerTier.TIER_1_SUPERHUMAN_NOVICE, isHeresyMode = false)
        assertEquals(Color(0xFF10B981), novicePalette.primary)

        val masterPalette = DaoistAuraEngine.getAuraPalette(PowerTier.TIER_2_TRANSCENDENT_MASTER, isHeresyMode = false)
        assertEquals(Color(0xFF10B981), masterPalette.primary)
    }

    @Test
    fun testAuraPalette_coreAndHigherRealms_useGoldPurpleAndRainbow() {
        val grandmasterPalette = DaoistAuraEngine.getAuraPalette(PowerTier.TIER_3_GRANDMASTER, isHeresyMode = false)
        assertEquals(Color(0xFFF59E0B), grandmasterPalette.primary)

        val sovereignPalette = DaoistAuraEngine.getAuraPalette(PowerTier.TIER_4_DOMAIN_SOVEREIGN, isHeresyMode = false)
        assertEquals(Color(0xFFA855F7), sovereignPalette.primary)

        val ascendedPalette = DaoistAuraEngine.getAuraPalette(PowerTier.TIER_6_ASCENDED_IMMORTAL, isHeresyMode = false)
        assertEquals(Color(0xFFFFD700), ascendedPalette.primary)
    }

    @Test
    fun testAuraPalette_heresyMode_alwaysUsesBloodRedAura() {
        // Bất kể cảnh giới nào, khi bật Ma Đạo (isShowPortraitHeresy = true), hào quang chuyển sang Huyết Sát đỏ tươi
        val mortalHeresy = DaoistAuraEngine.getAuraPalette(PowerTier.TIER_0_MORTAL, isHeresyMode = true)
        assertEquals(Color(0xFFEF4444), mortalHeresy.primary)
        assertEquals(Color(0xFF991B1B), mortalHeresy.secondary)

        val ascendedHeresy = DaoistAuraEngine.getAuraPalette(PowerTier.TIER_6_ASCENDED_IMMORTAL, isHeresyMode = true)
        assertEquals(Color(0xFFEF4444), ascendedHeresy.primary)
        assertEquals(Color(0xFF991B1B), ascendedHeresy.secondary)
    }

    @Test
    fun testCharacterPortraitShowcase_dialogStateAndDefaults() {
        val char = CharacterUi(
            name = "Vạn Cổ Kiếm Tiên",
            realm = EastRealm.QI_KIM_DAN
        )

        val showcaseDialog = GameDialog.CharacterPortraitShowcase(
            character = char,
            isHeresyMode = false
        )

        assertEquals("Vạn Cổ Kiếm Tiên", showcaseDialog.character.name)
        assertFalse("Mặc định khởi đầu là Tiên Đạo (Chính Đạo)", showcaseDialog.isHeresyMode)

        val toggled = showcaseDialog.copy(isHeresyMode = true)
        assertTrue("Sau khi chuyển đổi phải là Ma Đạo", toggled.isHeresyMode)
    }
}
