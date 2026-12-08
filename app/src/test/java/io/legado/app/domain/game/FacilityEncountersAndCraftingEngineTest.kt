package io.legado.app.domain.game

import io.legado.app.domain.game.core.engine.FacilityEncountersEngine
import io.legado.app.ui.game.CaveDwellingTier
import io.legado.app.ui.game.DiceBetType
import io.legado.app.ui.game.PleasureCompanionRank
import io.legado.app.ui.game.PleasureServiceType
import org.junit.Assert.*
import org.junit.Test

class FacilityEncountersAndCraftingEngineTest {

    @Test
    fun testPleasureCompanionsPriceUpfrontAndBlindReward() {
        val seed = 123456L
        val companions = FacilityEncountersEngine.generateCompanionsForTown(seed, "Vạn Tiên Thành")

        assertTrue("Danh sách mỹ nhân không được rỗng", companions.isNotEmpty())

        companions.forEach { companion ->
            // Ràng buộc 1: Giá cả hiển thị công khai từ đầu và > 0
            assertTrue("Giá nghe nhạc phải > 0", companion.musicPrice > 0L)
            assertTrue("Giá song tu phải > 0", companion.dualCultivationPrice > 0L)
            assertTrue("Giá mật tân phải > 0", companion.secretPrice > 0L)

            // Ràng buộc giá dao động theo phẩm cấp
            when (companion.rank) {
                PleasureCompanionRank.HUA_KUI_HOA_KHOI -> {
                    assertTrue("Hoa Khôi song tu phải có giá cao hơn danh cơ thường", companion.dualCultivationPrice >= 200L)
                }
                PleasureCompanionRank.TALENTED -> {
                    assertTrue("Danh cơ song tu giá vừa phải", companion.dualCultivationPrice >= 80L)
                }
                PleasureCompanionRank.ORDINARY -> {
                    assertTrue("Kỹ nữ phổ thông giá bình dân", companion.dualCultivationPrice in 20L..150L)
                }
            }

            // Ràng buộc 2: Phần thưởng trước tương tác luôn bị ẩn che giấu với dấu ???
            assertTrue("Phần thưởng phải bị ẩn với ???", companion.rewardMysteryHint.contains("???"))
        }

        // Test giải mã phần thưởng sau khi tương tác
        val testCompanion = companions.first()
        val result = FacilityEncountersEngine.resolvePleasureService(testCompanion, PleasureServiceType.DUAL_CULTIVATION, playerFortune = 25)
        assertNotNull("Kết quả tương tác không được null", result)
        assertTrue("Sau tương tác phải có tường thuật chi tiết", result.narrative.isNotBlank())
        assertTrue("Song tu thành công phải nhận được tu vi EXP", result.gainedExp > 0L)
    }

    @Test
    fun testGamblingDenDiceAndStoneOres() {
        // 1. Test Xúc Xắc Đạo Lục Cửu
        val dice = FacilityEncountersEngine.rollDice()
        val (d1, d2, d3) = dice
        assertTrue("Điểm mỗi viên xí ngầu từ 1 đến 6", d1 in 1..6 && d2 in 1..6 && d3 in 1..6)

        val total = d1 + d2 + d3
        val isTriple = (d1 == d2 && d2 == d3)

        val smallResult = FacilityEncountersEngine.resolveDiceBet(DiceBetType.SMALL, 500L, dice)
        if (total in 4..10 && !isTriple) {
            assertTrue("Cược Tiểu phải thắng", smallResult.isSuccess)
            assertEquals("Thắng ăn x2.0", 1000L, smallResult.gainedSpiritStones)
        } else {
            assertFalse("Cược Tiểu phải thua", smallResult.isSuccess)
            assertEquals("Thua không nhận được gì", 0L, smallResult.gainedSpiritStones)
        }

        // 2. Test Đổ Thạch Giám Bảo
        val ores = FacilityEncountersEngine.generateStoneOresForTown(8888L)
        assertTrue("Danh sách quặng đá không được rỗng", ores.isNotEmpty())

        ores.forEach { ore ->
            // Ràng buộc giá niêm yết công khai từ đầu
            assertTrue("Giá phôi thạch phải > 0", ore.priceSpiritStones > 0L)
            // Ràng buộc thưởng ẩn trước khi cắt
            assertTrue("Phần thưởng khoáng sản phải ẩn với ???", ore.rewardMysteryHint.contains("???"))
        }

        val testOre = ores.first()
        val cutResult = FacilityEncountersEngine.resolveStoneCut(testOre, playerFortune = 30)
        assertNotNull("Kết quả cắt đá không được null", cutResult)
        assertTrue("Phải có diễn biến cắt đá", cutResult.narrative.isNotBlank())
    }

    @Test
    fun testRentalCaveDwellingTiersAndMeditation() {
        val tiers = CaveDwellingTier.values()
        assertEquals(4, tiers.size)

        // Kiểm tra cấp bậc tăng dần giá và nồng độ linh khí
        assertTrue(CaveDwellingTier.HEAVEN.monthlyPrice > CaveDwellingTier.EARTH.monthlyPrice)
        assertTrue(CaveDwellingTier.EARTH.monthlyPrice > CaveDwellingTier.MYSTIC.monthlyPrice)
        assertTrue(CaveDwellingTier.MYSTIC.monthlyPrice > CaveDwellingTier.YELLOW.monthlyPrice)

        assertTrue(CaveDwellingTier.HEAVEN.expMultiplier > CaveDwellingTier.YELLOW.expMultiplier)

        // Bế quan tu luyện trong động phủ
        val meditationResult = FacilityEncountersEngine.resolveCaveMeditation(CaveDwellingTier.HEAVEN, months = 3, playerFortune = 20)
        assertTrue("Bế quan Thiên Cấp Động Phủ phải nhận được nhiều tu vi", meditationResult.gainedExp > 500L)
    }

    @Test
    fun testFourArtsCraftingRecipes() {
        // 1. Luyện Khí (Khí Vận cao >= 300 để đảm bảo 100% vượt ngưỡng roll >= 20)
        val forgeRecipes = FacilityEncountersEngine.generateForgingRecipes()
        assertTrue(forgeRecipes.isNotEmpty())
        forgeRecipes.forEach {
            assertTrue(it.costSpiritStones > 0L)
            assertTrue(it.rewardMysteryHint.contains("???"))
        }
        val forgeResult = FacilityEncountersEngine.resolveForging(forgeRecipes.first(), playerFortune = 300)
        assertTrue("Khí vận siêu phàm phải rèn đúc thành công", forgeResult.isSuccess)
        assertNotNull(forgeResult.gainedItemName)

        // 2. Chế Phù (Khí Vận cao >= 300)
        val talismanRecipes = FacilityEncountersEngine.generateTalismanRecipes()
        assertTrue(talismanRecipes.isNotEmpty())
        talismanRecipes.forEach {
            assertTrue(it.costSpiritStones > 0L)
            assertTrue(it.rewardMysteryHint.contains("???"))
        }
        val talismanResult = FacilityEncountersEngine.resolveTalisman(talismanRecipes.first(), playerFortune = 300)
        assertTrue("Khí vận siêu phàm phải vẽ phù thành công", talismanResult.isSuccess)
        assertNotNull(talismanResult.gainedItemName)

        // 3. Trận Pháp (Khí Vận cao >= 300)
        val arrayFormations = FacilityEncountersEngine.generateArrayFormations()
        assertTrue(arrayFormations.isNotEmpty())
        arrayFormations.forEach {
            assertTrue(it.costSpiritStones > 0L)
            assertTrue(it.rewardMysteryHint.contains("???"))
        }
        val arrayResult = FacilityEncountersEngine.resolveArrayCrafting(arrayFormations.first(), playerFortune = 300)
        assertTrue("Khí vận siêu phàm phải khắc trận thành công", arrayResult.isSuccess)
        assertNotNull(arrayResult.gainedItemName)
    }
}
